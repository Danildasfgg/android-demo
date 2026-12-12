package com.familybank.sync

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
sealed class Msg {
    @Serializable
    @SerialName("hello")
    data class Hello(val phone: String) : Msg()

    @Serializable
    @SerialName("transfer")
    data class Transfer(
        val id: String,
        val fromPhone: String,
        val toPhone: String,
        val amount: Long,
        val note: String?,
        val timestamp: Long
    ) : Msg()

    @Serializable
    @SerialName("payreq")
    data class PayReq(
        val id: String,
        val fromPhone: String,
        val toPhone: String,
        val amount: Long,
        val note: String?,
        val timestamp: Long
    ) : Msg()

    @Serializable
    @SerialName("payresp")
    data class PayResp(
        val id: String,
        val fromPhone: String,
        val refId: String,
        val accepted: Boolean
    ) : Msg()

    @Serializable
    @SerialName("ack")
    data class Ack(val refId: String) : Msg()
}

val msgJson: Json = Json {
    ignoreUnknownKeys = true
    classDiscriminator = "type"
}
