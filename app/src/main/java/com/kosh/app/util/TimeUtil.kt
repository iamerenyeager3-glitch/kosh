package com.kosh.app.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

object TimeUtil {

    fun today(): LocalDate = LocalDate.now()

    fun epochDay(date: LocalDate): Long = date.toEpochDay()

    fun fromEpochDay(day: Long): LocalDate = LocalDate.ofEpochDay(day)

    fun monthKey(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("yyyy-MM"))

    fun currentMonthKey(): String = monthKey(today())

    fun greeting(): String = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }

    fun dayHeader(epochDay: Long): String {
        val date = fromEpochDay(epochDay)
        val today = today()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
        }
    }

    fun fullDate(epochDay: Long): String =
        fromEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))

    fun fromMillisUtc(millis: Long): LocalDate =
        java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate()

    fun toMillisUtc(date: LocalDate): Long =
        date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

    fun monthLabel(monthKey: String): String {
        return try {
            LocalDate.parse(monthKey + "-01").format(DateTimeFormatter.ofPattern("MMM yyyy"))
        } catch (e: Exception) {
            monthKey
        }
    }
}
