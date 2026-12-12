package com.familybank.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.SocketTimeoutException

object Discovery {
    const val PORT = 8972

    data class Found(val ip: String, val phone: String)

    fun localIp(): String? = runCatching {
        val en = NetworkInterface.getNetworkInterfaces()
        while (en.hasMoreElements()) {
            val addrs = en.nextElement().inetAddresses
            while (addrs.hasMoreElements()) {
                val a = addrs.nextElement()
                if (!a.isLoopbackAddress && a is Inet4Address && a.isSiteLocalAddress) {
                    return a.hostAddress
                }
            }
        }
        null
    }.getOrNull()

    class Discoverer(private val onFound: (Found) -> Unit) {
        private var socket: DatagramSocket? = null
        private var thread: Thread? = null

        @Volatile
        var running = false
            private set

        fun start() {
            stop()
            val s = runCatching {
                DatagramSocket().apply { broadcast = true }
            }.getOrNull() ?: return
            socket = s
            running = true
            val targets = buildList {
                add(InetAddress.getByName("255.255.255.255"))
                localIp()?.let { ip ->
                    val base = ip.substringBeforeLast('.')
                    runCatching { add(InetAddress.getByName("$base.255")) }
                }
            }.distinct()
            thread = Thread {
                try {
                    val buf = "BANK_DISC".toByteArray()
                    for (t in targets) {
                        runCatching { s.send(DatagramPacket(buf, buf.size, t, PORT)) }
                    }
                    val rbuf = ByteArray(256)
                    val end = System.currentTimeMillis() + 5000
                    while (running && System.currentTimeMillis() < end) {
                        s.soTimeout = maxOf(200, (end - System.currentTimeMillis()).toInt())
                        val p = DatagramPacket(rbuf, rbuf.size)
                        try {
                            s.receive(p)
                        } catch (e: SocketTimeoutException) {
                            break
                        }
                        val text = String(p.data, 0, p.length)
                        if (text.startsWith("BANK_HERE")) {
                            val ip = p.address.hostAddress ?: continue
                            val phone = text.substringAfter('|', "")
                            onFound(Found(ip, phone))
                        }
                    }
                } catch (e: Exception) {
                } finally {
                    running = false
                    runCatching { s.close() }
                }
            }.also { it.start() }
        }

        fun stop() {
            running = false
            runCatching { socket?.close() }
            socket = null
            thread = null
        }
    }

    suspend fun responder(prefs: com.familybank.data.Prefs) = withContext(Dispatchers.IO) {
        while (kotlin.coroutines.coroutineContext.isActive) {
            try {
                val s = DatagramSocket(PORT)
                try {
                    val buf = ByteArray(64)
                    while (true) {
                        val p = DatagramPacket(buf, buf.size)
                        s.receive(p)
                        val text = String(p.data, 0, p.length)
                        if (text.startsWith("BANK_DISC")) {
                            val reply = "BANK_HERE|${prefs.myPhone()}".toByteArray()
                            s.send(DatagramPacket(reply, reply.size, p.address, p.port))
                        }
                    }
                } finally {
                    runCatching { s.close() }
                }
            } catch (e: Exception) {
                kotlinx.coroutines.delay(3000)
            }
        }
    }
}
