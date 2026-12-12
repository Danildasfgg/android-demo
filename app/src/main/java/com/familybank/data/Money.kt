package com.familybank.data

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object Money {
    private val fmt = NumberFormat.getIntegerInstance(Locale("ru", "RU"))

    fun format(kop: Long): String {
        val sign = if (kop < 0) "−" else ""
        val rub = abs(kop) / 100
        val k = abs(kop) % 100
        return "$sign${fmt.format(rub)},${k.toString().padStart(2, '0')} ₽"
    }

    fun parse(text: String): Long? {
        val cleaned = text.trim().replace(" ", "").replace(",", ".")
        val d = cleaned.toDoubleOrNull() ?: return null
        if (d < 0) return null
        return Math.round(d * 100)
    }
}
