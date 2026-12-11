package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DayNoteEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.HolidayType
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.CalendarType
import com.example.model.HijriCalendarHelper
import com.example.model.HijriDate
import com.example.model.ShiftDate
import com.example.model.ShiftDayInfo
import com.example.model.ShiftEngine
import com.example.ui.ActiveAppointmentAlert
import com.example.ui.OilShiftUiState
import com.example.ui.components.CreditsFooterCard
import com.example.ui.components.OilShiftLogo
import com.example.ui.theme.LocalShiftColors
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDashboardScreen(
    state: OilShiftUiState,
    strings: AppStrings,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToMonthYear: (Int, Int) -> Unit,
    onJumpToDate: (ShiftDate) -> Unit,
    onJumpToToday: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onDayClick: (ShiftDate) -> Unit,
    onCloseDayDetail: () -> Unit,
    onSaveNote: (DayNoteEntity) -> Unit,
    onDeleteNote: (DayNoteEntity) -> Unit,
    onDismissAlert: (Long) -> Unit,
    onTestAlertBell: (ActiveAppointmentAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    val shiftColors = LocalShiftColors.current
    val todayStatus = remember(state.profile, state.today) {
        ShiftEngine.getShiftStatus(state.profile, state.today)
    }

    var showMonthYearPicker by remember { mutableStateOf(false) }

    // Upcoming major holidays (Ramadan, Eid El Fitr, Eid El Adha) for Conflict Checker
    val upcomingMajorHolidays = remember(state.holidays, state.today) {
        state.holidays
            .filter { it.isMajorConflict }
            .mapNotNull { h ->
                val date = ShiftDate.parseIso(h.dateIso) ?: return@mapNotNull null
                if (date >= state.today) h to date else null
            }
            .sortedBy { it.second }
            .take(4)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header with OilShift Logo, Worker Greeting, and Theme Quick Toggle
            item {
                DashboardHeader(
                    workerName = state.profile.fullName.ifBlank { strings.appTitle },
                    isDarkTheme = state.profile.isDarkTheme,
                    strings = strings,
                    onToggleTheme = onToggleDarkTheme
                )
            }

            // 2. Live "Relève" Dashboard Card with Circular Progress Bar
            item {
                LiveReleveDashboardCard(
                    status = todayStatus,
                    calendarType = state.profile.calendarType,
                    strings = strings
                )
            }

            // 3. Automated Multi-Stage Smart Alerts Banner (10d / 2d / Day-Of)
            if (state.activeAlerts.isNotEmpty()) {
                item {
                    ActiveAlertsCard(
                        alerts = state.activeAlerts,
                        calendarType = state.profile.calendarType,
                        strings = strings,
                        onOpenDate = onDayClick,
                        onTestBell = onTestAlertBell,
                        onDismiss = onDismissAlert
                    )
                }
            }

            // 4. Unlimited Interactive Calendar
            item {
                InteractiveCalendarCard(
                    state = state,
                    strings = strings,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onOpenYearPicker = { showMonthYearPicker = true },
                    onJumpToToday = onJumpToToday,
                    onDayClick = onDayClick
                )
            }

            // 5. Holiday Conflict Checker Card (Ramadan, Eid El Fitr, Eid El Adha)
            item {
                HolidayConflictCheckerCard(
                    majorHolidays = upcomingMajorHolidays,
                    state = state,
                    strings = strings,
                    onHolidayClick = { date ->
                        onJumpToDate(date)
                        onDayClick(date)
                    }
                )
            }

            // 6. Credits Footer
            item {
                CreditsFooterCard(strings = strings)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    // Month / Year Jump Picker Dialog
    if (showMonthYearPicker) {
        val isHijri = state.profile.calendarType == CalendarType.HIJRI
        MonthYearJumpDialog(
            currentYear = if (isHijri) state.displayedHijriYear else state.displayedYear,
            currentMonth = if (isHijri) state.displayedHijriMonth else state.displayedMonth,
            calendarType = state.profile.calendarType,
            strings = strings,
            onDismiss = { showMonthYearPicker = false },
            onSelect = { y, m ->
                onJumpToMonthYear(y, m)
                showMonthYearPicker = false
            }
        )
    }

    // Day Details Bottom Sheet (Shift Status, Holidays, Notes, Live Countdowns)
    val selectedDate = state.selectedDate
    if (selectedDate != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dayStatus = remember(state.profile, selectedDate) {
            ShiftEngine.getShiftStatus(state.profile, selectedDate)
        }
        val iso = selectedDate.toIsoString()
        val dayHolidays = state.holidaysByDate[iso].orEmpty()
        val dayNotes = state.notesByDate[iso].orEmpty()

        ModalBottomSheet(
            onDismissRequest = onCloseDayDetail,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            DayDetailBottomSheetContent(
                date = selectedDate,
                today = state.today,
                status = dayStatus,
                holidays = dayHolidays,
                notes = dayNotes,
                language = state.profile.language,
                calendarType = state.profile.calendarType,
                strings = strings,
                onSaveNote = onSaveNote,
                onDeleteNote = onDeleteNote
            )
        }
    }
}

@Composable
private fun DashboardHeader(
    workerName: String,
    isDarkTheme: Boolean,
    strings: AppStrings,
    onToggleTheme: () -> Unit
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> strings.greetingMorning
        in 12..17 -> strings.greetingAfternoon
        else -> strings.greetingEvening
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            OilShiftLogo(size = 46.dp)
            Column {
                Text(
                    text = "$greeting,",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = workerName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        FilledTonalIconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .size(48.dp)
                .testTag("header_theme_toggle")
        ) {
            Icon(
                imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = strings.darkModeLabel
            )
        }
    }
}

@Composable
private fun LiveReleveDashboardCard(
    status: ShiftDayInfo,
    calendarType: CalendarType,
    strings: AppStrings
) {
    val shiftColors = LocalShiftColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = status.progressFraction,
        animationSpec = tween(700),
        label = "releve_progress"
    )
    val accentColor = if (status.isWork) shiftColors.workAccent else shiftColors.leaveAccent
    val statusBadgeBg = if (status.isWork) shiftColors.workFill else shiftColors.leaveFill
    val statusBadgeContent = if (status.isWork) shiftColors.workContent else shiftColors.leaveContent

    val remainingText = when (status.daysRemainingUntilReleve) {
        0 -> strings.releveToday
        1 -> strings.releveTomorrow
        else -> String.format(strings.daysUntilReleve, status.daysRemainingUntilReleve)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("releve_dashboard_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(shiftColors.heroGradientStart, shiftColors.heroGradientEnd)
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Circular Progress Ring with explicit LTR fraction (e.g. "9 / 28")
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 9.5.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.14f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.testTag("releve_ring_fraction")
                        ) {
                            Text(
                                text = "${status.dayInPhase}",
                                fontSize = 24.sp,
                                lineHeight = 26.sp,
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = " / ${status.phaseLength}",
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = Color(0xFF94A3B8),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Right column status & Relève countdown
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusBadgeBg.copy(alpha = 0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (status.isWork) Icons.Outlined.Engineering else Icons.Outlined.BeachAccess,
                                contentDescription = null,
                                tint = statusBadgeContent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (status.isWork) strings.statusInWork else strings.statusInLeave,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusBadgeContent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = String.format(strings.dayOfFormat, status.dayInPhase, status.phaseLength),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = remainingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "${strings.nextReleveDateLabel}: ${strings.formatDateLong(status.nextRotationDate, calendarType)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBFD2E4)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveAlertsCard(
    alerts: List<ActiveAppointmentAlert>,
    calendarType: CalendarType,
    strings: AppStrings,
    onOpenDate: (ShiftDate) -> Unit,
    onTestBell: (ActiveAppointmentAlert) -> Unit,
    onDismiss: (Long) -> Unit
) {
    val shiftColors = LocalShiftColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_alerts_card"),
        shape = RoundedCornerShape(20.dp),
        color = shiftColors.workFill,
        border = BorderStroke(1.dp, shiftColors.workAccent.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = shiftColors.workAccent
                )
                Text(
                    text = strings.activeAlertsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = shiftColors.workContent,
                    fontWeight = FontWeight.Bold
                )
            }
            alerts.forEach { alert ->
                val stageBadge = when (alert.stageDays) {
                    10 -> strings.alertStage10Days
                    2 -> strings.alertStage2Days
                    else -> strings.alertStageToday
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDate(alert.targetDate) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stageBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = shiftColors.workAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = alert.note.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.formatDateLong(alert.targetDate, calendarType),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onTestBell(alert) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = strings.testBellAction,
                                    tint = shiftColors.workAccent
                                )
                            }
                            TextButton(onClick = { onDismiss(alert.note.id) }) {
                                Text(strings.dismissAction)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveCalendarCard(
    state: OilShiftUiState,
    strings: AppStrings,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenYearPicker: () -> Unit,
    onJumpToToday: () -> Unit,
    onDayClick: (ShiftDate) -> Unit
) {
    val shiftColors = LocalShiftColors.current
    val calendarType = state.profile.calendarType
    val isHijri = calendarType == CalendarType.HIJRI

    val displayYear = if (isHijri) state.displayedHijriYear else state.displayedYear
    val displayMonth = if (isHijri) state.displayedHijriMonth else state.displayedMonth

    val todayHijri = remember(state.today) { HijriCalendarHelper.toHijri(state.today) }
    val isCurrentMonth = if (isHijri) {
        displayYear == todayHijri.year && displayMonth == todayHijri.month
    } else {
        displayYear == state.today.year && displayMonth == state.today.month
    }

    val firstGregorianDay = remember(isHijri, displayYear, displayMonth) {
        if (isHijri) {
            HijriCalendarHelper.toGregorian(HijriDate(displayYear, displayMonth, 1))
        } else {
            ShiftDate(displayYear, displayMonth, 1)
        }
    }
    val leadingBlanks = remember(firstGregorianDay) { firstGregorianDay.dayOfWeekIso() - 1 } // Mon=0..Sun=6
    val daysInMonth = remember(isHijri, displayYear, displayMonth) {
        if (isHijri) {
            HijriCalendarHelper.lengthOfMonth(displayYear, displayMonth)
        } else {
            ShiftDate.daysInMonth(displayYear, displayMonth)
        }
    }
    val totalCells = leadingBlanks + daysInMonth
    val rows = (totalCells + 6) / 7

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("interactive_calendar_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, shiftColors.subtleDivider)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month navigation bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenYearPicker)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("calendar_month_year_button")
                ) {
                    Text(
                        text = strings.formatMonthYear(displayYear, displayMonth, calendarType),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isCurrentMonth) {
                        TextButton(
                            onClick = onJumpToToday,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.testTag("calendar_today_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.todayButton, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next month"
                        )
                    }
                }
            }

            // Weekday Headers (Mon..Sun)
            Row(modifier = Modifier.fillMaxWidth()) {
                strings.weekdayShort.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar Grid Rows
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - leadingBlanks + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellDate = if (isHijri) {
                                    firstGregorianDay.plusDays(dayNum - 1)
                                } else {
                                    ShiftDate(displayYear, displayMonth, dayNum)
                                }
                                val iso = cellDate.toIsoString()
                                val shiftInfo = ShiftEngine.getShiftStatus(state.profile, cellDate)
                                val cellHolidays = state.holidaysByDate[iso].orEmpty()
                                val hasNotes = state.notesByDate[iso].orEmpty().isNotEmpty()
                                val isToday = cellDate == state.today

                                CalendarDayCell(
                                    dayNum = dayNum,
                                    isWork = shiftInfo.isWork,
                                    isToday = isToday,
                                    holidays = cellHolidays,
                                    hasNotes = hasNotes,
                                    shortCode = if (shiftInfo.isWork) strings.workShortCode else strings.leaveShortCode,
                                    onClick = { onDayClick(cellDate) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 68.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = shiftColors.subtleDivider)

            // Eye-Friendly Legend Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(color = shiftColors.workAccent, label = strings.workLegend)
                LegendChip(color = shiftColors.leaveAccent, label = strings.leaveLegend)
                LegendChip(color = shiftColors.religiousBadge, label = strings.religiousLegend)
                LegendChip(color = shiftColors.nationalBadge, label = strings.nationalLegend)
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNum: Int,
    isWork: Boolean,
    isToday: Boolean,
    holidays: List<HolidayEntity>,
    hasNotes: Boolean,
    shortCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shiftColors = LocalShiftColors.current
    val hasReligious = holidays.any { it.type == HolidayType.RELIGIOUS }
    val hasNational = holidays.any { it.type == HolidayType.NATIONAL }
    val hasCustom = holidays.any { it.type == HolidayType.CUSTOM }

    val bgColor = if (isWork) shiftColors.workFill else shiftColors.leaveFill
    val badgeBg = if (isWork) shiftColors.workBadgeFill else shiftColors.leaveBadgeFill
    val badgeTextColor = if (isWork) shiftColors.workContent else shiftColors.leaveContent
    val numberColor = if (isToday) shiftColors.todayRing else MaterialTheme.colorScheme.onSurface
    val borderColor = when {
        isToday -> shiftColors.todayRing
        hasReligious -> shiftColors.religiousBadge
        hasNational -> shiftColors.nationalBadge
        else -> if (isWork) shiftColors.workBorder.copy(alpha = 0.55f) else shiftColors.leaveBorder.copy(alpha = 0.55f)
    }
    val borderWidth = when {
        isToday -> 2.2.dp
        hasReligious || hasNational -> 1.6.dp
        else -> 0.85.dp
    }

    Box(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Prominent bold day number (1-31) at top-center
            Text(
                text = dayNum.toString(),
                fontSize = 15.5.sp,
                lineHeight = 18.sp,
                color = numberColor,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )

            // Clean, compact shift badge ("عمل" / "راحة") underneath
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shortCode,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    color = badgeTextColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }

            // Holiday & note indicator dots cleanly spaced at bottom
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                if (hasReligious) {
                    Box(Modifier.size(5.dp).background(shiftColors.religiousBadge, CircleShape))
                }
                if (hasNational) {
                    Box(Modifier.size(5.dp).background(shiftColors.nationalBadge, CircleShape))
                }
                if (hasCustom) {
                    Box(Modifier.size(5.dp).background(shiftColors.customBadge, CircleShape))
                }
                if (hasNotes) {
                    Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HolidayConflictCheckerCard(
    majorHolidays: List<Pair<HolidayEntity, ShiftDate>>,
    state: OilShiftUiState,
    strings: AppStrings,
    onHolidayClick: (ShiftDate) -> Unit
) {
    val shiftColors = LocalShiftColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("holiday_conflict_checker_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, shiftColors.subtleDivider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(shiftColors.religiousFill, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mosque,
                        contentDescription = null,
                        tint = shiftColors.religiousBadge,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = strings.conflictCheckerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.conflictCheckerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (majorHolidays.isEmpty()) {
                Text(
                    text = strings.noUpcomingMajorHolidays,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                majorHolidays.forEach { (holiday, date) ->
                    val status = ShiftEngine.getShiftStatus(state.profile, date)
                    val daysUntil = state.today.daysUntil(date)
                    val badgeBg = if (status.isWork) shiftColors.workFill else shiftColors.leaveFill
                    val badgeBorder = if (status.isWork) shiftColors.workBorder else shiftColors.leaveBorder
                    val badgeText = if (status.isWork) shiftColors.workContent else shiftColors.leaveContent

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onHolidayClick(date) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.holidayName(holiday, state.profile.language),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${strings.formatDateLong(date, state.profile.calendarType)} • ${strings.formatCountdown(daysUntil)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeBg,
                                border = BorderStroke(1.dp, badgeBorder)
                            ) {
                                Text(
                                    text = if (status.isWork) strings.onDutyBadge else strings.onLeaveBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthYearJumpDialog(
    currentYear: Int,
    currentMonth: Int,
    calendarType: CalendarType,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSelect: (Int, Int) -> Unit
) {
    val isHijri = calendarType == CalendarType.HIJRI
    val minYear = if (isHijri) 1350 else 1970
    val maxYear = if (isHijri) 1550 else 2150
    val monthList = if (isHijri) strings.hijriMonthNames else strings.monthNames
    var selectedYear by remember(currentYear) { mutableIntStateOf(currentYear) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { selectedYear = (selectedYear - 1).coerceAtLeast(minYear) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous year")
                }
                Text(
                    text = if (isHijri) "$selectedYear ${strings.hijriEraSuffix}" else selectedYear.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { selectedYear = (selectedYear + 1).coerceAtMost(maxYear) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next year")
                }
            }
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(210.dp)
            ) {
                items((1..12).toList()) { m ->
                    val isSelected = selectedYear == currentYear && m == currentMonth
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(selectedYear, m) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = monthList.getOrElse(m - 1) { m.toString() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}

@Composable
private fun DayDetailBottomSheetContent(
    date: ShiftDate,
    today: ShiftDate,
    status: ShiftDayInfo,
    holidays: List<HolidayEntity>,
    notes: List<DayNoteEntity>,
    language: AppLanguage,
    calendarType: CalendarType,
    strings: AppStrings,
    onSaveNote: (DayNoteEntity) -> Unit,
    onDeleteNote: (DayNoteEntity) -> Unit
) {
    val shiftColors = LocalShiftColors.current
    var editingNote by remember { mutableStateOf<DayNoteEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val statusBg = if (status.isWork) shiftColors.workFill else shiftColors.leaveFill
    val statusBorder = if (status.isWork) shiftColors.workBorder else shiftColors.leaveBorder
    val statusContent = if (status.isWork) shiftColors.workContent else shiftColors.leaveContent
    val daysDiff = today.daysUntil(date)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Date & Shift Status Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.formatDateLong(date, calendarType),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.formatCountdown(daysDiff),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = statusBg,
                border = BorderStroke(1.dp, statusBorder)
            ) {
                Text(
                    text = if (status.isWork) {
                        String.format(strings.workDayNumber, status.dayInPhase, status.phaseLength)
                    } else {
                        String.format(strings.leaveDayNumber, status.dayInPhase, status.phaseLength)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = statusContent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Holidays on this day
        AnimatedVisibility(visible = holidays.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.holidaysOnThisDay,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                holidays.forEach { holiday ->
                    val hColor = when (holiday.type) {
                        HolidayType.RELIGIOUS -> shiftColors.religiousBadge
                        HolidayType.NATIONAL -> shiftColors.nationalBadge
                        else -> shiftColors.customBadge
                    }
                    val hFill = when (holiday.type) {
                        HolidayType.RELIGIOUS -> shiftColors.religiousFill
                        HolidayType.NATIONAL -> shiftColors.nationalFill
                        else -> shiftColors.customFill
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = hFill,
                        border = BorderStroke(1.dp, hColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.holidayName(holiday, language),
                                style = MaterialTheme.typography.titleSmall,
                                color = hColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.holidayTypeLabel(holiday.type),
                                style = MaterialTheme.typography.labelSmall,
                                color = hColor
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = shiftColors.subtleDivider)

        // Notes & Appointments Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.notesAndAppointments,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            FilledTonalButton(
                onClick = {
                    editingNote = null
                    showAddDialog = true
                },
                modifier = Modifier.testTag("day_add_note_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.addNoteOrAppointment, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (notes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.noNotesForDay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                notes.forEach { note ->
                    val countdownText = strings.formatCountdown(daysDiff)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                if (note.details.isNotBlank()) {
                                    Text(
                                        text = note.details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = countdownText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = shiftColors.workAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val alertSummary = buildList {
                                        if (note.alert10Days) add("-10d")
                                        if (note.alert2Days) add("-2d")
                                        if (note.alertDayOf) add("0d")
                                    }.joinToString(" • ")
                                    if (alertSummary.isNotEmpty()) {
                                        Text(
                                            text = "🔔 $alertSummary",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = {
                                editingNote = note
                                showAddDialog = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editAction)
                            }
                            IconButton(onClick = { onDeleteNote(note) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = strings.deleteAction,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        NoteEditorDialog(
            dateIso = date.toIsoString(),
            existing = editingNote,
            strings = strings,
            onDismiss = { showAddDialog = false },
            onSave = { saved ->
                onSaveNote(saved)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun NoteEditorDialog(
    dateIso: String,
    existing: DayNoteEntity?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (DayNoteEntity) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var details by remember(existing) { mutableStateOf(existing?.details ?: "") }
    var alert10 by remember(existing) { mutableStateOf(existing?.alert10Days ?: true) }
    var alert2 by remember(existing) { mutableStateOf(existing?.alert2Days ?: true) }
    var alertDay by remember(existing) { mutableStateOf(existing?.alertDayOf ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) strings.addNoteOrAppointment else strings.editNoteTitle)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.noteTitleLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(strings.noteDetailsLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.smartAlertsHeader,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                AlertCheckboxRow(
                    label = strings.alert10DaysLabel,
                    checked = alert10,
                    onCheckedChange = { alert10 = it }
                )
                AlertCheckboxRow(
                    label = strings.alert2DaysLabel,
                    checked = alert2,
                    onCheckedChange = { alert2 = it }
                )
                AlertCheckboxRow(
                    label = strings.alertDayOfLabel,
                    checked = alertDay,
                    onCheckedChange = { alertDay = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            (existing ?: DayNoteEntity(dateIso = dateIso, title = "")).copy(
                                dateIso = dateIso,
                                title = title.trim(),
                                details = details.trim(),
                                alert10Days = alert10,
                                alert2Days = alert2,
                                alertDayOf = alertDay
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("note_save_button")
            ) {
                Text(strings.saveAction)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}

@Composable
private fun AlertCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
