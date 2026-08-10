package com.kosh.app.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/** Money formatting helpers. All amounts are stored as Long paise (1/100 of a unit). */
object Money {

    fun symbol(currency: String): String = try {
        Currency.getInstance(currency).symbol
    } catch (e: Exception) {
        "$currency "
    }

    fun format(paise: Long, currency: String = "INR"): String {
        val amount = paise / 100.0
        return formatter(currency).format(amount)
    }

    fun formatSigned(paise: Long, currency: String = "INR"): String {
        val body = format(abs(paise), currency)
        return if (paise < 0) "-$body" else "+$body"
    }

    /**
     * Compact notation for big numbers:
     * INR → L (lakh) / Cr (crore), others → k / M / B.
     */
    fun compact(paise: Long, currency: String = "INR"): String {
        val absValue = abs(paise)
        val sym = symbol(currency)
        val sign = if (paise < 0) "-" else ""
        return when {
            currency == "INR" && absValue >= 100_00_00_00L -> sign + sym + trim1(absValue / 100_00_00_00.0) + "Cr"
            currency == "INR" && absValue >= 1_00_000L -> sign + sym + trim1(absValue / 1_00_000.0) + "L"
            absValue >= 1_000_000_00L -> sign + sym + trim1(absValue / 1_000_000_00.0) + "B"
            absValue >= 100_000L -> sign + sym + trim1(absValue / 100_000.0) + "M"
            absValue >= 1_000L -> sign + sym + trim1(absValue / 1000.0) + "k"
            else -> format(paise, currency)
        }
    }

    private fun trim1(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)

    /** Converts stored paise back to a clean input string (e.g. 123456 -> "1234.56"). */
    fun toInput(paise: Long): String {
        val v = paise / 100.0
        return if (v == v.toLong().toDouble()) {
            v.toLong().toString()
        } else {
            "%.2f".format(v).trimEnd('0').trimEnd('.')
        }
    }

    /** Parses user input like "1,234.56" or "350" into paise. */
    fun fromInput(raw: String): Long {
        val cleaned = raw.replace(",", "").trim()
        return ((cleaned.toDoubleOrNull() ?: 0.0) * 100).toLong()
    }

    private fun formatter(currency: String): NumberFormat {
        val locale = when (currency) {
            "INR" -> Locale("en", "IN")
            "USD" -> Locale.US
            "EUR" -> Locale.GERMANY
            "GBP" -> Locale.UK
            else -> Locale.getDefault()
        }
        return NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = try {
                Currency.getInstance(currency)
            } catch (e: Exception) {
                Currency.getInstance("INR")
            }
        }
    }
}
