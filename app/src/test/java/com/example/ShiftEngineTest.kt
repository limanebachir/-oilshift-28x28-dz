package com.example

import com.example.model.ShiftDate
import com.example.model.ShiftEngine
import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShiftEngineTest {

    @Test
    fun shiftDateRoundTripAndLeapYearAccuracy() {
        val leapDate = ShiftDate(2028, 2, 29)
        assertEquals(leapDate, ShiftDate.fromEpochDay(leapDate.toEpochDay()))
        assertEquals(29, ShiftDate.daysInMonth(2028, 2))
        assertEquals(28, ShiftDate.daysInMonth(2027, 2))
        assertEquals("2028-02-29", leapDate.toIsoString())
        assertEquals(leapDate, ShiftDate.parseIso("2028-02-29"))
    }

    @Test
    fun twoWayDateSyncHasNoOffByOneOverlap() {
        val start = ShiftDate(2026, 12, 1)
        val end = ShiftEngine.calculateEndDate(start, 28)
        assertEquals(ShiftDate(2026, 12, 29), end)
        assertEquals(28, ShiftEngine.calculateCycleLength(start, end))

        val end21 = ShiftEngine.calculateEndDate(start, 21)
        assertEquals(ShiftDate(2026, 12, 22), end21)
        assertEquals(21, ShiftEngine.calculateCycleLength(start, end21))
    }

    @Test
    fun infinite28x28AndAsymmetric21x30CyclesAreExact() {
        val start = ShiftDate(2026, 1, 1)
        val end = ShiftEngine.calculateEndDate(start, 28) // 2026-01-29 changeover
        assertEquals(28, ShiftEngine.calculateCycleLength(start, end))

        val profile28 = UserProfile(
            isOnboarded = true,
            firstName = "Bachir",
            lastName = "Limane",
            workStartDateIso = start.toIsoString(),
            workEndDateIso = end.toIsoString(),
            workDays = 28,
            leaveDays = 28
        )

        // Day 1 of Work (28 days left until changeover on Jan 29)
        val day1 = ShiftEngine.getShiftStatus(profile28, start)
        assertTrue(day1.isWork)
        assertEquals(1, day1.dayInPhase)
        assertEquals(28, day1.phaseLength)
        assertEquals(28, day1.daysRemainingUntilReleve)
        assertEquals(end, day1.nextRotationDate)

        // Day 9 of Work (Jan 9 -> 20 days left until Jan 29)
        val day9 = ShiftEngine.getShiftStatus(profile28, start.plusDays(8))
        assertTrue(day9.isWork)
        assertEquals(9, day9.dayInPhase)
        assertEquals(28, day9.phaseLength)
        assertEquals(20, day9.daysRemainingUntilReleve)
        assertEquals(20L, start.plusDays(8).daysUntil(day9.nextRotationDate))

        // Day 28 of Work (Jan 28 -> 1 day left until Jan 29)
        val day28 = ShiftEngine.getShiftStatus(profile28, start.plusDays(27))
        assertTrue(day28.isWork)
        assertEquals(28, day28.dayInPhase)
        assertEquals(1, day28.daysRemainingUntilReleve)

        // Changeover Date (Jan 29 = Day 1 of Leave)
        val leave1 = ShiftEngine.getShiftStatus(profile28, end)
        assertFalse(leave1.isWork)
        assertEquals(1, leave1.dayInPhase)
        assertEquals(28, leave1.phaseLength)
        assertEquals(28, leave1.daysRemainingUntilReleve)

        // Asymmetric 21x30 cycle
        val profile21x30 = profile28.copy(
            workEndDateIso = ShiftEngine.calculateEndDate(start, 21).toIsoString(),
            workDays = 21,
            leaveDays = 30
        )
        val work21 = ShiftEngine.getShiftStatus(profile21x30, start.plusDays(20))
        assertTrue(work21.isWork)
        assertEquals(21, work21.dayInPhase)
        assertEquals(21, work21.phaseLength)

        val leave30 = ShiftEngine.getShiftStatus(profile21x30, start.plusDays(21))
        assertFalse(leave30.isWork)
        assertEquals(1, leave30.dayInPhase)
        assertEquals(30, leave30.phaseLength)
        assertEquals(30, leave30.daysRemainingUntilReleve)
    }

    @Test
    fun upcomingSixMonthScheduleAlternatesWorkAndLeave() {
        val start = ShiftDate(2026, 12, 1)
        val profile = UserProfile(
            isOnboarded = true,
            workStartDateIso = start.toIsoString(),
            workEndDateIso = ShiftEngine.calculateEndDate(start, 28).toIsoString(),
            workDays = 28,
            leaveDays = 28
        )
        val periods = ShiftEngine.generateUpcomingRotations(profile, ShiftDate(2026, 12, 10), monthsAhead = 6)
        assertTrue(periods.size >= 6)
        for (i in 1 until periods.size) {
            assertTrue(periods[i].isWork != periods[i - 1].isWork)
            assertEquals(periods[i - 1].endDate.plusDays(1), periods[i].startDate)
        }
    }

    @Test
    fun hijriRoundTripDoesNotAlterShiftSchedule() {
        val sample = ShiftDate(2026, 12, 10)
        val hijri = com.example.model.HijriCalendarHelper.toHijri(sample)
        assertTrue(hijri.year in 1447..1449)
        assertTrue(hijri.month in 1..12)
        assertTrue(hijri.day in 1..30)
        val roundTripped = com.example.model.HijriCalendarHelper.toGregorian(hijri)
        assertEquals(sample, roundTripped)

        val gregProfile = UserProfile(
            isOnboarded = true,
            workStartDateIso = "2026-12-01",
            workEndDateIso = "2026-12-29",
            workDays = 28,
            leaveDays = 28,
            calendarType = com.example.model.CalendarType.GREGORIAN
        )
        val hijriProfile = gregProfile.copy(calendarType = com.example.model.CalendarType.HIJRI)
        assertEquals(
            ShiftEngine.getShiftStatus(gregProfile, sample),
            ShiftEngine.getShiftStatus(hijriProfile, sample)
        )
    }
}
