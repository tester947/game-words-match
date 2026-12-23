package com.wordhunt.englishmaster.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** A calendar day in the player's own time zone, stored as days since 1 January 1970. */
@JvmInline
value class Day(val epochDay: Long) {
    val iso: String get() = format("yyyy-MM-dd", Locale.ROOT)
    val label: String get() = format("EEEE, d MMMM", Locale.ENGLISH)
    operator fun minus(days: Int) = Day(epochDay - days)

    private fun format(pattern: String, locale: Locale): String =
        SimpleDateFormat(pattern, locale).apply { timeZone = UTC }.format(Date(epochDay * MILLIS))

    companion object {
        private const val MILLIS = 86_400_000L
        private val UTC = TimeZone.getTimeZone("UTC")

        fun of(millis: Long, zone: TimeZone = TimeZone.getDefault()) = Day(Math.floorDiv(millis + zone.getOffset(millis), MILLIS))

        fun parse(iso: String): Day? = runCatching {
            Day(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = UTC; isLenient = false }.parse(iso)!!.time / MILLIS)
        }.getOrNull()
    }
}

/** Lets tests control the date. */
fun interface Clock {
    fun now(): Long
    fun today(): Day = Day.of(now())
}

fun formatTime(seconds: Int): String = "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
