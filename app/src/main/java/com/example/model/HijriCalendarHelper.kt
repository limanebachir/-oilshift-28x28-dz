package com.example.model

import android.os.Build
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

data class HijriDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..30
)

/**
 * 100% offline Gregorian <-> Hijri date conversion backed by Android's built-in
 * java.time.chrono.HijrahDate (Umm al-Qura) on API 26+, with a deterministic tabular
 * Islamic calendar fallback for API 24-25 or dates outside Umm al-Qura's table bounds.
 */
object HijriCalendarHelper {

    fun toHijri(date: ShiftDate): HijriDate {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val local = LocalDate.of(date.year, date.month, date.day)
                val h = HijrahDate.from(local)
                return HijriDate(
                    year = h.get(ChronoField.YEAR_OF_ERA),
                    month = h.get(ChronoField.MONTH_OF_YEAR),
                    day = h.get(ChronoField.DAY_OF_MONTH)
                )
            } catch (_: Exception) {
                // Fall back to tabular conversion if outside Umm al-Qura range
            }
        }
        return toHijriTabular(date)
    }

    fun toGregorian(hijri: HijriDate): ShiftDate {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val h = HijrahDate.of(hijri.year, hijri.month, hijri.day)
                val local = LocalDate.from(h)
                return ShiftDate(local.year, local.monthValue, local.dayOfMonth)
            } catch (_: Exception) {
                // Fall back to tabular conversion if outside Umm al-Qura range
            }
        }
        return toGregorianTabular(hijri)
    }

    fun lengthOfMonth(hYear: Int, hMonth: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                return HijrahDate.of(hYear, hMonth, 1).lengthOfMonth()
            } catch (_: Exception) {
                // Fall back to tabular month length
            }
        }
        return lengthOfMonthTabular(hYear, hMonth)
    }

    // Kuwaiti / Civil tabular Islamic calendar fallback (API 24-25 & extreme years)
    private fun toHijriTabular(date: ShiftDate): HijriDate {
        val jd = date.toEpochDay() + 2440588L
        val l0 = jd - 1948440L + 10632L
        val n = (l0 - 1L) / 10631L
        val l1 = l0 - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) +
            (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val m = (24L * l2) / 709L
        val d = l2 - (709L * m) / 24L
        val y = 30L * n + j - 30L
        return HijriDate(y.toInt(), m.toInt().coerceIn(1, 12), d.toInt().coerceIn(1, 30))
    }

    private fun toGregorianTabular(hijri: HijriDate): ShiftDate {
        val y = hijri.year.toLong()
        val m = hijri.month.toLong()
        val d = hijri.day.toLong()
        val jd = (11L * y + 3L) / 30L + 354L * y + 30L * m - (m - 1L) / 2L + d + 1948440L - 385L
        return ShiftDate.fromEpochDay(jd - 2440588L)
    }

    private fun lengthOfMonthTabular(hYear: Int, hMonth: Int): Int {
        if (hMonth % 2 == 1) return 30
        if (hMonth == 12 && isTabularLeapYear(hYear)) return 30
        return 29
    }

    private fun isTabularLeapYear(hYear: Int): Boolean {
        val mod = ((hYear % 30) + 30) % 30
        return mod in setOf(2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29)
    }
}
