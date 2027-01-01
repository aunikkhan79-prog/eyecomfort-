package com.example.util

import java.util.Locale

/**
 * Formats numbers, durations, times, and percentages cleanly in Bengali digits.
 */
object BengaliFormat {
    private val digits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun number(value: Int): String = toBengaliDigits(value.toString())
    fun number(value: Long): String = toBengaliDigits(value.toString())

    fun decimal(value: Float, decimals: Int = 1): String {
        val raw = String.format(Locale.US, "%.${decimals}f", value)
        return toBengaliDigits(raw)
    }

    fun percent(value: Int): String = "${number(value)}%"

    fun toBengaliDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            if (ch in '0'..'9') append(digits[ch - '0']) else append(ch)
        }
    }

    fun minutesToDuration(minutes: Long): String {
        val safe = minutes.coerceAtLeast(0L)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${number(hours)} ঘণ্টা ${number(mins)} মি."
            hours > 0 -> "${number(hours)} ঘণ্টা"
            else -> "${number(mins)} মি."
        }
    }

    fun millisToDuration(millis: Long): String = minutesToDuration(millis / 60_000L)

    fun secondsToClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        val mm = mins.toString().padStart(2, '0')
        val ss = secs.toString().padStart(2, '0')
        return toBengaliDigits("$mm:$ss")
    }

    fun time12h(hour24: Int, minute: Int): String {
        val hNorm = ((hour24 % 24) + 24) % 24
        val mNorm = minute.coerceIn(0, 59)
        val period = when (hNorm) {
            in 4..11 -> "সকাল"
            in 12..15 -> "দুপুর"
            in 16..18 -> "বিকাল"
            in 19..23 -> "রাত"
            else -> "রাত"
        }
        val h12 = when {
            hNorm == 0 -> 12
            hNorm > 12 -> hNorm - 12
            else -> hNorm
        }
        val mm = mNorm.toString().padStart(2, '0')
        return "$period ${toBengaliDigits("$h12:$mm")}"
    }

    fun minutesOfDayToTime12h(minutesOfDay: Int): String {
        val wrapped = ((minutesOfDay % 1440) + 1440) % 1440
        return time12h(wrapped / 60, wrapped % 60)
    }

    fun shortDayNameBn(dayOfWeekCalendar: Int): String = when (dayOfWeekCalendar) {
        java.util.Calendar.SUNDAY -> "রবি"
        java.util.Calendar.MONDAY -> "সোম"
        java.util.Calendar.TUESDAY -> "মঙ্গল"
        java.util.Calendar.WEDNESDAY -> "বুধ"
        java.util.Calendar.THURSDAY -> "বৃহ."
        java.util.Calendar.FRIDAY -> "শুক্র"
        java.util.Calendar.SATURDAY -> "শনি"
        else -> ""
    }
}
