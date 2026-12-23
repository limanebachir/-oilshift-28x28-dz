package com.example.model

import java.util.Calendar
import java.util.Locale

/**
 * Timezone-safe, API 24+ Gregorian calendar date using Howard Hinnant's civil-date algorithms.
 */
data class ShiftDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<ShiftDate> {

    fun toEpochDay(): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month.toLong()
        val doy = (153L * (m + if (m > 2) -3L else 9L) + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    fun plusDays(days: Long): ShiftDate = fromEpochDay(toEpochDay() + days)

    fun plusDays(days: Int): ShiftDate = plusDays(days.toLong())

    fun daysUntil(other: ShiftDate): Long = other.toEpochDay() - this.toEpochDay()

    /**
     * Returns 1 = Monday, 2 = Tuesday, ..., 6 = Saturday, 7 = Sunday.
     */
    fun dayOfWeekIso(): Int {
        val mod = ((toEpochDay() + 3L) % 7L + 7L) % 7L
        return mod.toInt() + 1
    }

    /**
     * Returns 0 = Sunday, 1 = Monday, ..., 6 = Saturday.
     */
    fun dayOfWeekSunZero(): Int {
        val mod = ((toEpochDay() + 4L) % 7L + 7L) % 7L
        return mod.toInt()
    }

    fun toIsoString(): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toDisplayString(): String =
        String.format(Locale.US, "%02d/%02d/%04d", day, month, year)

    fun toEpochMillisUtc(): Long = toEpochDay() * 86_400_000L

    override fun compareTo(other: ShiftDate): Int =
        this.toEpochDay().compareTo(other.toEpochDay())

    companion object {
        fun fromEpochDay(epochDay: Long): ShiftDate {
            val z = epochDay + 719468L
            val era = (if (z >= 0) z else z - 146096L) / 146097L
            val doe = z - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = doy - (153L * mp + 2L) / 5L + 1L
            val m = mp + if (mp < 10L) 3L else -9L
            val finalYear = y + if (m <= 2L) 1L else 0L
            return ShiftDate(finalYear.toInt(), m.toInt(), d.toInt())
        }

        fun fromEpochMillisUtc(millis: Long): ShiftDate {
            val day = Math.floorDiv(millis, 86_400_000L)
            return fromEpochDay(day)
        }

        fun parseIso(iso: String): ShiftDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            val maxDay = daysInMonth(y, m)
            if (d !in 1..maxDay) return null
            return ShiftDate(y, m, d)
        }

        fun today(): ShiftDate {
            val cal = Calendar.getInstance()
            return ShiftDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }
}

enum class AppLanguage(val code: String, val isRtl: Boolean, val nativeLabel: String) {
    AR("ar", true, "العربية"),
    FR("fr", false, "Français"),
    EN("en", false, "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class CalendarType(val code: String) {
    GREGORIAN("gregorian"),
    HIJRI("hijri");

    companion object {
        fun fromCode(code: String?): CalendarType =
            entries.firstOrNull { it.code == code } ?: GREGORIAN
    }
}

data class UserProfile(
    val isOnboarded: Boolean = false,
    val firstName: String = "",
    val lastName: String = "",
    val workStartDateIso: String = ShiftDate.today().toIsoString(),
    val workEndDateIso: String = ShiftDate.today().plusDays(28).toIsoString(),
    val workDays: Int = 28,
    val leaveDays: Int = 28,
    val language: AppLanguage = AppLanguage.AR,
    val isDarkTheme: Boolean = true,
    val calendarType: CalendarType = CalendarType.GREGORIAN,
    val careerServerUrl: String = ""
) {
    val fullName: String
        get() = listOf(firstName.trim(), lastName.trim()).filter { it.isNotEmpty() }.joinToString(" ")

    val startDate: ShiftDate
        get() = ShiftDate.parseIso(workStartDateIso) ?: ShiftDate.today()

    val endDate: ShiftDate
        get() = ShiftDate.parseIso(workEndDateIso) ?: startDate.plusDays(workDays.coerceAtLeast(1))
}

data class ShiftDayInfo(
    val date: ShiftDate,
    val isWork: Boolean,
    val dayInPhase: Int,
    val phaseLength: Int,
    val daysRemainingUntilReleve: Int,
    val nextRotationDate: ShiftDate
) {
    val progressFraction: Float
        get() = if (phaseLength <= 0) 0f else (dayInPhase.toFloat() / phaseLength.toFloat()).coerceIn(0f, 1f)
}

data class RotationPeriod(
    val isWork: Boolean,
    val startDate: ShiftDate,
    val endDate: ShiftDate,
    val lengthDays: Int
)

object ShiftEngine {

    /**
     * Exact day span between start and changeover/end date (End - Start, no +1 extra overlapping day).
     */
    fun calculateCycleLength(start: ShiftDate, end: ShiftDate): Int {
        val diff = start.daysUntil(end).toInt()
        return diff.coerceIn(1, 180)
    }

    /**
     * Computes exact changeover/end date from startDate + workDays (no +1 extra day).
     */
    fun calculateEndDate(start: ShiftDate, workDays: Int): ShiftDate =
        start.plusDays(workDays.coerceIn(1, 180))

    fun getShiftStatus(profile: UserProfile, targetDate: ShiftDate): ShiftDayInfo {
        val workLen = profile.workDays.coerceAtLeast(1)
        val leaveLen = profile.leaveDays.coerceAtLeast(1)
        val totalCycle = workLen + leaveLen
        val anchor = profile.startDate
        val delta = anchor.daysUntil(targetDate)
        val pos = (((delta % totalCycle) + totalCycle) % totalCycle).toInt()

        return if (pos < workLen) {
            val dayInPhase = pos + 1
            val remaining = workLen - pos
            ShiftDayInfo(
                date = targetDate,
                isWork = true,
                dayInPhase = dayInPhase,
                phaseLength = workLen,
                daysRemainingUntilReleve = remaining,
                nextRotationDate = targetDate.plusDays(remaining)
            )
        } else {
            val dayInPhase = (pos - workLen) + 1
            val remaining = totalCycle - pos
            ShiftDayInfo(
                date = targetDate,
                isWork = false,
                dayInPhase = dayInPhase,
                phaseLength = leaveLen,
                daysRemainingUntilReleve = remaining,
                nextRotationDate = targetDate.plusDays(remaining)
            )
        }
    }

    fun generateUpcomingRotations(
        profile: UserProfile,
        fromDate: ShiftDate,
        monthsAhead: Int = 6
    ): List<RotationPeriod> {
        val horizon = fromDate.plusDays(monthsAhead * 31L)
        val periods = mutableListOf<RotationPeriod>()
        var cursor = fromDate
        val firstStatus = getShiftStatus(profile, cursor)
        val phaseStart = cursor.plusDays(-(firstStatus.dayInPhase - 1))
        cursor = phaseStart

        while (cursor <= horizon && periods.size < 20) {
            val status = getShiftStatus(profile, cursor)
            val len = if (status.isWork) profile.workDays.coerceAtLeast(1) else profile.leaveDays.coerceAtLeast(1)
            val end = cursor.plusDays(len - 1)
            periods.add(
                RotationPeriod(
                    isWork = status.isWork,
                    startDate = cursor,
                    endDate = end,
                    lengthDays = len
                )
            )
            cursor = end.plusDays(1)
        }
        return periods
    }
}
