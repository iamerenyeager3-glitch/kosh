package com.kosh.app

import com.kosh.app.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test
    fun fromInput_parsesDecimals() {
        assertEquals(123456L, Money.fromInput("1234.56"))
    }

    @Test
    fun fromInput_handlesCommas() {
        assertEquals(123456L, Money.fromInput("1,234.56"))
    }

    @Test
    fun fromInput_isAlwaysPositive() {
        assertEquals(35000L, Money.fromInput("350"))
        assertEquals(35000L, Money.fromInput("-350"))
    }

    @Test
    fun fromInput_ignoresGarbage() {
        assertEquals(0L, Money.fromInput("abc"))
        assertEquals(0L, Money.fromInput(""))
    }

    @Test
    fun toInput_roundTrips() {
        assertEquals("1234.56", Money.toInput(123456L))
        assertEquals("350", Money.toInput(35000L))
    }

    @Test
    fun compact_inrLakh() {
        val s = Money.compact(10_000_000L, "INR")
        assertTrue(s.startsWith(Money.symbol("INR")))
        assertTrue(s.endsWith("L"))
    }

    @Test
    fun compact_inrCrore() {
        val s = Money.compact(100_00_00_00L, "INR")
        assertTrue(s.endsWith("Cr"))
    }

    @Test
    fun compact_usdThousand() {
        val s = Money.compact(100_000L, "USD")
        assertTrue(s.endsWith("k"))
    }

    @Test
    fun compact_usdMillion() {
        val s = Money.compact(100_000_000L, "USD")
        assertTrue(s.endsWith("M"))
    }

    @Test
    fun compact_smallFallsBackToFull() {
        assertTrue(Money.compact(1000L, "USD").contains("10.00"))
    }

    @Test
    fun format_negative() {
        assertTrue(Money.formatSigned(-123456L, "INR").contains("1,234.56"))
        assertTrue(Money.formatSigned(-123456L, "INR").startsWith("-"))
    }
}
