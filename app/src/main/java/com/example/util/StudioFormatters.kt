package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object StudioFormatters {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthDisplayFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val shortMonthFormat = SimpleDateFormat("MMM", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)

    fun todayIso(): String = isoFormat.format(Date())

    fun currentMonthKey(): String = monthKeyFormat.format(Date())

    fun currentYearPrefix(): String = todayIso().take(4)

    fun formatPkr(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        return "Rs. ${formatter.format(amount)}"
    }

    fun formatCompactPkr(amount: Long): String {
        return when {
            amount >= 1_000_000L -> String.format(Locale.US, "Rs. %.1fM", amount / 1_000_000.0)
            amount >= 100_000L -> String.format(Locale.US, "Rs. %.0fk", amount / 1_000.0)
            else -> formatPkr(amount)
        }
    }

    fun formatDisplayDate(isoDate: String): String {
        return try {
            val parsed = isoFormat.parse(isoDate) ?: return isoDate
            displayDateFormat.format(parsed)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatMonthTitle(monthKey: String): String {
        return try {
            val parsed = monthKeyFormat.parse(monthKey) ?: return monthKey
            monthDisplayFormat.format(parsed)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        return try {
            val parsed = monthKeyFormat.parse(monthKey) ?: Date()
            val cal = Calendar.getInstance(Locale.US).apply {
                time = parsed
                add(Calendar.MONTH, deltaMonths)
            }
            monthKeyFormat.format(cal.time)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun calendarDaysForMonth(monthKey: String): Pair<Int, List<String>> {
        return try {
            val parsed = monthKeyFormat.parse(monthKey) ?: Date()
            val cal = Calendar.getInstance(Locale.US).apply {
                time = parsed
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val leadingBlanks = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val days = (1..daysInMonth).map { day ->
                String.format(Locale.US, "%s-%02d", monthKey, day)
            }
            leadingBlanks to days
        } catch (_: Exception) {
            0 to emptyList()
        }
    }

    fun isDateInCurrentWeek(isoDate: String): Boolean {
        return try {
            val target = isoFormat.parse(isoDate) ?: return false
            val now = Calendar.getInstance(Locale.US)
            val targetCal = Calendar.getInstance(Locale.US).apply { time = target }
            now.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
                now.get(Calendar.WEEK_OF_YEAR) == targetCal.get(Calendar.WEEK_OF_YEAR)
        } catch (_: Exception) {
            false
        }
    }

    fun recentSixMonthLabelsAndKeys(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        for (offset in -5..0) {
            val cal = Calendar.getInstance(Locale.US).apply {
                add(Calendar.MONTH, offset)
            }
            result.add(shortMonthFormat.format(cal.time) to monthKeyFormat.format(cal.time))
        }
        return result
    }
}
