package com.familybank.sync

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import com.familybank.data.BankDao
import com.familybank.data.OutboxEntity
import com.familybank.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID

class SyncManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val dao: BankDao,
    private val prefs: Prefs,
    private val onMsg: suspend (Msg) -> Unit
) {
    companion object {
        const val TCP_PORT = 8971
        val BT_UUID: UUID = UUID.fromString("fa87c0d0-afac-11de-8a39-0800200c9a66")
        private const val BT_NAME = "BankSync"
    }

    data class PeerInfo(val phone: String, val transport: String)

    private val _peer = MutableStateFlow<PeerInfo?>(null)
    val peer: StateFlow<PeerInfo?> = _peer

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError

    private var link: MsgLink? = null
    private val linkMutex = Mutex()

    private interface MsgLink {
        suspend fun sendRaw(payload: String)
        suspend fun send(msg: Msg)
        fun close()
    }

    private inner class StreamLink(
        private val socket: Socket,
        private val writer: PrintWriter
    ) : MsgLink {
        private val mutex = Mutex()

        override suspend fun sendRaw(payload: String) {
            mutex.withLock {
                writer.println(payload)
                writer.flush()
                if (writer.checkError()) throw IOException("connection closed")
            }
        }

        override suspend fun send(msg: Msg) = sendRaw(msgJson.encodeToString(Msg.serializer(), msg))

        override fun close() {
            runCatching { socket.close() }
        }
    }

    private inner class BtLink(private val socket: android.bluetooth.BluetoothSocket) : MsgLink {
        private val writer = PrintWriter(
            BufferedWriter(OutputStreamWriter(socket.outputStream)),
            false
        )
        private val mutex = Mutex()

        override suspend fun sendRaw(payload: String) {
            mutex.withLock {
                writer.println(payload)
                writer.flush()
                if (writer.checkError()) throw IOException("connection closed")
            }
        }

        override suspend fun send(msg: Msg) = sendRaw(msgJson.encodeToString(Msg.serializer(), msg))

        override fun close() {
            runCatching { socket.close() }
        }
    }

    fun start() {
        scope.launch(Dispatchers.IO) { tcpServerLoop() }
        scope.launch(Dispatchers.IO) { btAcceptLoop() }
        scope.launch(Dispatchers.IO) { Discovery.responder(prefs) }
    }

    private suspend fun tcpServerLoop() {
        while (scope.isActive) {
            try {
                val server = ServerSocket(TCP_PORT)
                while (scope.isActive) {
                    val socket = server.accept()
                    scope.launch(Dispatchers.IO) {
                        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                        runLink(StreamLink(socket, writerFor(socket)), reader, "Wi-Fi")
                    }
                }
            } catch (e: Exception) {
                delay(3000)
            }
        }
    }

    private fun writerFor(socket: Socket): PrintWriter =
        PrintWriter(BufferedWriter(OutputStreamWriter(socket.getOutputStream())), false)

    @SuppressLint("MissingPermission")
    private suspend fun btAcceptLoop() {
        while (scope.isActive) {
            try {
                val adapter = btAdapter()
                if (adapter == null) {
                    delay(5000)
                    continue
                }
                val server = adapter.listenUsingRfcommWithServiceRecord(BT_NAME, BT_UUID)
                while (scope.isActive) {
                    val socket = server.accept()
                    scope.launch(Dispatchers.IO) {
                        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                        runLink(BtLink(socket), reader, "Bluetooth")
                    }
                }
            } catch (e: SecurityException) {
                return
            } catch (e: Exception) {
                delay(3000)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun btAdapter(): android.bluetooth.BluetoothAdapter? = runCatching {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        bm?.adapter?.takeIf { it.isEnabled }
    }.getOrNull()

    fun connectToIp(ip: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(ip.trim(), TCP_PORT), 5000)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                runLink(StreamLink(socket, writerFor(socket)), reader, "Wi-Fi")
            } catch (e: Exception) {
                _lastError.value = "Не удалось подключиться: ${e.message}"
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectBt(mac: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val adapter = btAdapter() ?: run {
                    _lastError.value = "Bluetooth выключен"
                    return@launch
                }
                val device = adapter.getRemoteDevice(mac)
                runCatching { adapter.cancelDiscovery() }
                val socket = device.createRfcommSocketToServiceRecord(BT_UUID)
                socket.connect()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                runLink(BtLink(socket), reader, "Bluetooth")
            } catch (e: Exception) {
                _lastError.value = "Bluetooth: ${e.message}"
            }
        }
    }

    private suspend fun runLink(newLink: MsgLink, reader: BufferedReader, transport: String) {
        linkMutex.withLock {
            link?.close()
            link = newLink
        }
        try {
            newLink.send(Msg.Hello(prefs.myPhone()))
            val first = reader.readLine() ?: throw IOException("no hello")
            val hello = runCatching { msgJson.decodeFromString(Msg.serializer(), first) }.getOrNull()
            if (hello !is Msg.Hello) throw IOException("bad hello")
            _peer.value = PeerInfo(hello.phone, transport)
            flush()
            while (true) {
                val line = reader.readLine() ?: throw IOException("eof")
                if (line.isBlank()) continue
                val msg = msgJson.decodeFromString(Msg.serializer(), line)
                onMsg(msg)
            }
        } catch (e: Exception) {
            _peer.value?.let {
                if (it.phone == _peer.value?.phone && link === newLink) {
                    _lastError.value = "Связь потеряна: ${it.transport}"
                }
            }
        } finally {
            linkMutex.withLock {
                if (link === newLink) {
                    link = null
                    _peer.value = null
                }
            }
            newLink.close()
        }
    }

    suspend fun flush() {
        val l = link ?: return
        val phone = _peer.value?.phone ?: return
        val rows = dao.outbox().filter { it.toPhone == phone }
        for (row in rows) {
            try {
                l.sendRaw(row.payload)
            } catch (e: Exception) {
                return
            }
        }
    }

    suspend fun sendDirect(msg: Msg, toPhone: String) {
        val l = link ?: return
        val phone = _peer.value?.phone ?: return
        if (phone != toPhone) return
        try {
            l.send(msg)
        } catch (e: Exception) {
        }
    }

    fun disconnect() {
        scope.launch {
            linkMutex.withLock {
                link?.close()
                link = null
                _peer.value = null
            }
        }
    }
}
