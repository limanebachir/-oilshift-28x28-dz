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
    fun infinite28x28CycleCalculationForwardAndBackward() {
        val start = ShiftDate(2026, 1, 1)
        val end = start.plusDays(27)
        assertEquals(28, ShiftEngine.calculateCycleLength(start, end))

        val profile = UserProfile(
            isOnboarded = true,
            firstName = "Bachir",
            lastName = "Limane",
            workStartDateIso = start.toIsoString(),
            workEndDateIso = end.toIsoString(),
            workDays = 28,
            leaveDays = 28
        )

        // Day 1 of Work
        val day1 = ShiftEngine.getShiftStatus(profile, start)
        assertTrue(day1.isWork)
        assertEquals(1, day1.dayInPhase)
        assertEquals(28, day1.daysRemainingUntilReleve)

        // Day 28 of Work
        val day28 = ShiftEngine.getShiftStatus(profile, end)
        assertTrue(day28.isWork)
        assertEquals(28, day28.dayInPhase)
        assertEquals(1, day28.daysRemainingUntilReleve)

        // Day 1 of Leave (day 29 from start)
        val leave1 = ShiftEngine.getShiftStatus(profile, start.plusDays(28))
        assertFalse(leave1.isWork)
        assertEquals(1, leave1.dayInPhase)
        assertEquals(28, leave1.daysRemainingUntilReleve)

        // 10 full cycles in the future (560 days later) -> Day 1 of Work again
        val futureCycle = ShiftEngine.getShiftStatus(profile, start.plusDays(560))
        assertTrue(futureCycle.isWork)
        assertEquals(1, futureCycle.dayInPhase)

        // Past date (-1 day before start) -> Last day (Day 28) of previous Leave
        val pastDay = ShiftEngine.getShiftStatus(profile, start.plusDays(-1))
        assertFalse(pastDay.isWork)
        assertEquals(28, pastDay.dayInPhase)
    }

    @Test
    fun upcomingSixMonthScheduleAlternatesWorkAndLeave() {
        val start = ShiftDate(2026, 12, 1)
        val profile = UserProfile(
            isOnboarded = true,
            workStartDateIso = start.toIsoString(),
            workEndDateIso = start.plusDays(27).toIsoString(),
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
}
