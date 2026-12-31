package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Centralized calendar and date formatting utilities for Velon.
 *
 * Uses local calendar instances per call because [SimpleDateFormat] is not thread-safe.
 */
object VelonDateUtils {
    private const val ISO_PATTERN = "yyyy-MM-dd"
    private const val WEEKDAY_SHORT_PATTERN = "EEE"
    private const val SHORT_DATE_PATTERN = "MMM d"
    private const val DISPLAY_DATE_PATTERN = "MMM d, yyyy"
    private const val DAY_AND_DATE_PATTERN = "EEE, MMM d"
    private const val FULL_DAY_DATE_PATTERN = "EEEE, MMM d"

    fun todayIso(): String = formatCalendarIso(Calendar.getInstance())

    fun todayWeekdayShort(): String =
        SimpleDateFormat(WEEKDAY_SHORT_PATTERN, Locale.ENGLISH).format(Date()).take(3)

    fun formatIsoFromMillis(millis: Long): String =
        SimpleDateFormat(ISO_PATTERN, Locale.US).format(Date(millis))

    fun formatCalendarIso(cal: Calendar): String =
        "%04d-%02d-%02d".format(
            Locale.US,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )

    /**
     * Strictly parses an ISO `yyyy-MM-dd` date string into a midnight [Calendar],
     * returning `null` for malformed or out-of-range dates (e.g. `2026-02-31`).
     */
    fun parseIsoToCalendar(iso: String): Calendar? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1970..2100 || m !in 1..12 || d !in 1..31) return null

        return try {
            Calendar.getInstance().apply {
                clear()
                isLenient = false
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m - 1)
                set(Calendar.DAY_OF_MONTH, d)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                // Force strict validation of calendar fields (catches e.g. Feb 30/31)
                timeInMillis
            }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /**
     * Returns `[startOfTodayMillis, startOfTomorrowMillis)` in the device's local timezone.
     */
    fun todayBoundsMillis(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return start to cal.timeInMillis
    }

    fun recentDaysIso(count: Int = 7): List<String> {
        val safeCount = count.coerceAtLeast(1)
        val cal = Calendar.getInstance()
        return (safeCount - 1 downTo 0).map { offset ->
            val day = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            formatCalendarIso(day)
        }
    }

    fun formatIsoShort(iso: String): String {
        val cal = parseIsoToCalendar(iso) ?: return iso
        return SimpleDateFormat(SHORT_DATE_PATTERN, Locale.getDefault()).format(cal.time)
    }

    fun formatIsoDisplay(iso: String): String {
        val cal = parseIsoToCalendar(iso) ?: return iso
        return SimpleDateFormat(DISPLAY_DATE_PATTERN, Locale.getDefault()).format(cal.time)
    }

    fun formatWeekdayShort(cal: Calendar): String =
        SimpleDateFormat(WEEKDAY_SHORT_PATTERN, Locale.ENGLISH).format(cal.time).take(3)

    fun formatDayAndDate(cal: Calendar): String =
        SimpleDateFormat(DAY_AND_DATE_PATTERN, Locale.getDefault()).format(cal.time)

    fun formatTodayHeader(): String =
        SimpleDateFormat(FULL_DAY_DATE_PATTERN, Locale.getDefault()).format(Date())

    fun formatTodayShortHeader(): String =
        SimpleDateFormat(DAY_AND_DATE_PATTERN, Locale.getDefault()).format(Date())

    fun isoDaysAgo(daysBack: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysBack.coerceAtLeast(0))
        }
        return formatCalendarIso(cal)
    }

    fun isFutureDate(iso: String): Boolean {
        if (iso.isBlank()) return false
        return parseIsoToCalendar(iso) != null && iso > todayIso()
    }
}
