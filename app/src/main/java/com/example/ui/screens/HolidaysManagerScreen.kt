package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HolidayEntity
import com.example.data.local.HolidayType
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.ShiftDate
import com.example.model.ShiftEngine
import com.example.ui.OilShiftUiState
import com.example.ui.components.ShiftDatePickerModal
import com.example.ui.theme.LocalShiftColors
import java.util.UUID

@Composable
fun HolidaysManagerScreen(
    state: OilShiftUiState,
    strings: AppStrings,
    onSaveHoliday: (HolidayEntity) -> Unit,
    onDeleteHoliday: (HolidayEntity) -> Unit,
    onShiftHoliday: (HolidayEntity, Int) -> Unit,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shiftColors = LocalShiftColors.current
    var selectedTypeFilter by remember { mutableStateOf("ALL") }
    var selectedYearFilter by remember { mutableIntStateOf(state.today.year) }
    var editingHoliday by remember { mutableStateOf<HolidayEntity?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    val availableYears = remember(state.holidays, state.today) {
        (state.holidays.mapNotNull { ShiftDate.parseIso(it.dateIso)?.year } + state.today.year)
            .distinct()
            .sorted()
    }

    val filteredHolidays = remember(state.holidays, selectedTypeFilter, selectedYearFilter) {
        state.holidays.filter { h ->
            val typeOk = selectedTypeFilter == "ALL" || h.type == selectedTypeFilter
            val parsed = ShiftDate.parseIso(h.dateIso)
            val yearOk = selectedYearFilter == 0 || parsed?.year == selectedYearFilter
            typeOk && yearOk
        }.sortedBy { it.dateIso }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.holidaysHeaderTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.holidaysHeaderSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            editingHoliday = null
                            showEditorDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("holidays_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addCustomEvent, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "ALL" to strings.filterAll,
                        HolidayType.RELIGIOUS to strings.filterReligious,
                        HolidayType.NATIONAL to strings.filterNational,
                        HolidayType.CUSTOM to strings.filterCustom
                    )
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedTypeFilter == key,
                            onClick = { selectedTypeFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("holiday_filter_$key")
                        )
                    }
                }
            }

            // Year Filter Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedYearFilter == 0,
                        onClick = { selectedYearFilter = 0 },
                        label = { Text(strings.filterAll) }
                    )
                    availableYears.forEach { yr ->
                        FilterChip(
                            selected = selectedYearFilter == yr,
                            onClick = { selectedYearFilter = yr },
                            label = { Text(yr.toString()) }
                        )
                    }
                }
            }

            // Holiday List
            items(filteredHolidays, key = { it.id }) { holiday ->
                val parsedDate = ShiftDate.parseIso(holiday.dateIso) ?: state.today
                val shiftStatus = ShiftEngine.getShiftStatus(state.profile, parsedDate)
                val daysUntil = state.today.daysUntil(parsedDate)
                val (accentColor, fillColor, icon) = when (holiday.type) {
                    HolidayType.RELIGIOUS -> Triple(shiftColors.religiousBadge, shiftColors.religiousFill, Icons.Outlined.Mosque)
                    HolidayType.NATIONAL -> Triple(shiftColors.nationalBadge, shiftColors.nationalFill, Icons.Outlined.Flag)
                    else -> Triple(shiftColors.customBadge, shiftColors.customFill, Icons.Outlined.Celebration)
                }

                val dutyBg = if (shiftStatus.isWork) shiftColors.workFill else shiftColors.leaveFill
                val dutyBorder = if (shiftStatus.isWork) shiftColors.workBorder else shiftColors.leaveBorder
                val dutyText = if (shiftStatus.isWork) shiftColors.workContent else shiftColors.leaveContent

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            editingHoliday = holiday
                            showEditorDialog = true
                        }
                        .testTag("holiday_card_${holiday.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, shiftColors.subtleDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = fillColor,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.holidayName(holiday, state.profile.language),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${strings.formatDateLong(parsedDate, state.profile.calendarType)} • ${strings.formatCountdown(daysUntil)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = dutyBg,
                                border = BorderStroke(1.dp, dutyBorder)
                            ) {
                                Text(
                                    text = if (shiftStatus.isWork) strings.onDutyBadge else strings.onLeaveBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dutyText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Quick ±1 day adjustment (crucial for lunar holidays) + Edit/Delete
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onShiftHoliday(holiday, -1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(strings.minusOneDay, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onShiftHoliday(holiday, 1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(strings.plusOneDay, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingHoliday = holiday
                                        showEditorDialog = true
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editAction, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteHoliday(holiday) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = strings.deleteAction,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Restore Default Holidays Button
            item {
                FilledTonalButton(
                    onClick = onRestoreDefaults,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 12.dp)
                        .testTag("holidays_restore_defaults")
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.restoreDefaultHolidays)
                }
            }
        }
    }

    if (showEditorDialog) {
        HolidayEditorDialog(
            existing = editingHoliday,
            language = state.profile.language,
            calendarType = state.profile.calendarType,
            strings = strings,
            onDismiss = { showEditorDialog = false },
            onSave = { entity ->
                onSaveHoliday(entity)
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun HolidayEditorDialog(
    existing: HolidayEntity?,
    language: AppLanguage,
    calendarType: com.example.model.CalendarType,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (HolidayEntity) -> Unit
) {
    var name by remember(existing) {
        mutableStateOf(
            if (existing == null) "" else strings.holidayName(existing, language)
        )
    }
    var selectedDate by remember(existing) {
        mutableStateOf(existing?.let { ShiftDate.parseIso(it.dateIso) } ?: ShiftDate.today())
    }
    var type by remember(existing) { mutableStateOf(existing?.type ?: HolidayType.CUSTOM) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) strings.addCustomEvent else strings.editHolidayTitle)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.holidayNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_name_input")
                )

                DateSelectorField(
                    label = strings.holidayDateLabel,
                    valueText = strings.formatDateField(selectedDate, calendarType),
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = { showDatePicker = true }
                )

                // Quick ±1 day helper inside dialog
                Text(
                    text = strings.shiftDateHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { selectedDate = selectedDate.plusDays(-1) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.minusOneDay)
                    }
                    OutlinedButton(
                        onClick = { selectedDate = selectedDate.plusDays(1) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.plusOneDay)
                    }
                }

                Text(
                    text = strings.holidayTypeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        HolidayType.RELIGIOUS to strings.filterReligious,
                        HolidayType.NATIONAL to strings.filterNational,
                        HolidayType.CUSTOM to strings.filterCustom
                    ).forEach { (cat, label) ->
                        FilterChip(
                            selected = type == cat,
                            onClick = { type = cat },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        val updated = if (existing != null) {
                            existing.copy(
                                dateIso = selectedDate.toIsoString(),
                                type = type,
                                nameAr = if (language == AppLanguage.AR) trimmed else existing.nameAr,
                                nameFr = if (language == AppLanguage.FR) trimmed else existing.nameFr,
                                nameEn = if (language == AppLanguage.EN) trimmed else existing.nameEn
                            )
                        } else {
                            HolidayEntity(
                                keyId = "custom_${UUID.randomUUID()}",
                                dateIso = selectedDate.toIsoString(),
                                type = type,
                                nameAr = trimmed,
                                nameFr = trimmed,
                                nameEn = trimmed,
                                isMajorConflict = type == HolidayType.RELIGIOUS
                            )
                        }
                        onSave(updated)
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("holiday_save_button")
            ) {
                Text(strings.saveAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )

    if (showDatePicker) {
        ShiftDatePickerModal(
            initialDate = selectedDate,
            strings = strings,
            onDismiss = { showDatePicker = false },
            onDateSelected = { picked ->
                selectedDate = picked
                showDatePicker = false
            }
        )
    }
}
