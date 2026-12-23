package com.lakubekas.app.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Format tanggal sesuai SRS 6.4: "25 Nov 2026, 14.30 WIB", zona waktu Asia/Jakarta.
 * Server mengirim waktu ISO-8601 (contoh 2026-11-25T07:30:00.000Z).
 */
object DateFormats {

    val WIB: ZoneId = ZoneId.of("Asia/Jakarta")
    private val locale = Locale("id", "ID")
    private val dateTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm 'WIB'", locale)
    private val dateOnly = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    private val shortMonth = DateTimeFormatter.ofPattern("MMM", locale)
    private val timeOnly = DateTimeFormatter.ofPattern("HH.mm", locale)
    private val apiDate = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val sqlDateTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** Mengurai waktu dari server; mendukung ISO dengan zona maupun "yyyy-MM-dd HH:mm:ss" (dianggap WIB). */
    fun parse(value: String?): ZonedDateTime? {
        if (value.isNullOrBlank()) return null
        return runCatching { Instant.parse(value).atZone(WIB) }.getOrNull()
            ?: runCatching { ZonedDateTime.parse(value).withZoneSameInstant(WIB) }.getOrNull()
            ?: runCatching { LocalDateTime.parse(value, sqlDateTime).atZone(WIB) }.getOrNull()
    }

    fun dateTime(value: String?): String = parse(value)?.format(dateTime) ?: "-"
    fun date(value: String?): String = parse(value)?.format(dateOnly) ?: "-"
    fun time(value: String?): String = parse(value)?.format(timeOnly) ?: ""
    fun monthYear(value: String?): String = parse(value)?.format(monthYear) ?: "-"

    fun dateTime(value: ZonedDateTime): String = value.withZoneSameInstant(WIB).format(dateTime)
    fun date(value: LocalDate): String = value.format(dateOnly)

    /** "2026-06" -> "Jun" untuk grafik dashboard. */
    fun shortMonth(yearMonth: String): String =
        runCatching { LocalDate.parse("$yearMonth-01").format(shortMonth) }.getOrDefault(yearMonth)

    /** Tanggal untuk parameter API date_from/date_to. */
    fun apiDate(value: LocalDate): String = value.format(apiDate)

    /** Waktu yang dikirim ke server, misalnya 2026-11-28T14:30:00+07:00. */
    fun toIso(value: ZonedDateTime): String = value.withZoneSameInstant(WIB).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    fun now(): ZonedDateTime = ZonedDateTime.now(WIB)

    /** Selisih waktu relatif singkat untuk daftar notifikasi/pesan. */
    fun relative(value: String?): RelativeTime {
        val time = parse(value) ?: return RelativeTime.Unknown
        val minutes = ChronoUnit.MINUTES.between(time, now())
        return when {
            minutes < 1 -> RelativeTime.JustNow
            minutes < 60 -> RelativeTime.Minutes(minutes)
            minutes < 24 * 60 -> RelativeTime.Hours(minutes / 60)
            minutes < 7 * 24 * 60 -> RelativeTime.Days(minutes / (24 * 60))
            else -> RelativeTime.Date(time.format(dateOnly))
        }
    }
}

sealed interface RelativeTime {
    data object Unknown : RelativeTime
    data object JustNow : RelativeTime
    data class Minutes(val value: Long) : RelativeTime
    data class Hours(val value: Long) : RelativeTime
    data class Days(val value: Long) : RelativeTime
    data class Date(val text: String) : RelativeTime
}
