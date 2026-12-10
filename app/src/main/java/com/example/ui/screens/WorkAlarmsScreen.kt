package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorkAlarmEntity
import com.example.i18n.AppStrings
import com.example.model.ShiftEngine
import com.example.ui.OilShiftUiState
import com.example.ui.theme.LocalShiftColors
import java.util.Locale

@Composable
fun WorkAlarmsScreen(
    state: OilShiftUiState,
    strings: AppStrings,
    onToggleAlarm: (WorkAlarmEntity, Boolean) -> Unit,
    onSaveAlarm: (WorkAlarmEntity) -> Unit,
    onDeleteAlarm: (WorkAlarmEntity) -> Unit,
    onToggleTestSound: (Long, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val shiftColors = LocalShiftColors.current
    val todayStatus = remember(state.profile, state.today) {
        ShiftEngine.getShiftStatus(state.profile, state.today)
    }

    var editingAlarm by remember { mutableStateOf<WorkAlarmEntity?>(null) }
    var showAlarmEditor by remember { mutableStateOf(false) }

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
                            text = strings.alarmsHeaderTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.alarmsHeaderSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            editingAlarm = null
                            showAlarmEditor = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("alarms_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addAlarmButton, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Status Info Banner if currently on Leave
            if (!todayStatus.isWork) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = shiftColors.leaveFill,
                        border = BorderStroke(1.dp, shiftColors.leaveBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BeachAccess,
                                contentDescription = null,
                                tint = shiftColors.leaveAccent
                            )
                            Text(
                                text = strings.pausedOnLeaveHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = shiftColors.leaveContent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (state.alarms.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = strings.noAlarmsEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(state.alarms, key = { it.id }) { alarm ->
                    val isTesting = state.testingAlarmId == alarm.id
                    val timeText = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute)
                    val toneName = when (alarm.toneType) {
                        0 -> strings.toneRigBell
                        1 -> strings.toneRadarPulse
                        else -> strings.toneWarmChime
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                editingAlarm = alarm
                                showAlarmEditor = true
                            }
                            .testTag("alarm_card_${alarm.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (alarm.isEnabled) 1.4.dp else 1.dp,
                            color = if (alarm.isEnabled) shiftColors.workAccent.copy(alpha = 0.55f) else shiftColors.subtleDivider
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = timeText,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (alarm.isEnabled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        }
                                    )
                                    Text(
                                        text = alarm.label.ifBlank { strings.alarmsHeaderTitle },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = alarm.isEnabled,
                                    onCheckedChange = { onToggleAlarm(alarm, it) },
                                    modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                                )
                            }

                            // Badges: Work Shift Only + Tone
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (alarm.workShiftOnly) shiftColors.workFill else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (alarm.workShiftOnly) shiftColors.workBorder else shiftColors.subtleDivider
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (alarm.workShiftOnly) {
                                            Icon(
                                                imageVector = Icons.Outlined.Engineering,
                                                contentDescription = null,
                                                tint = shiftColors.workAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = if (alarm.workShiftOnly) strings.activeOnWorkDays else strings.activeEveryCycle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (alarm.workShiftOnly) shiftColors.workContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "♪ $toneName",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Weekday indicators + Test Sound + Delete
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    strings.weekdayLetter.forEachIndexed { idx, letter ->
                                        val active = (alarm.repeatDaysMask and (1 shl idx)) != 0
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .background(
                                                    color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = letter,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onToggleTestSound(alarm.id, alarm.toneType) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("alarm_test_${alarm.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isTesting) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isTesting) strings.stopSoundButton else strings.testSoundButton,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteAlarm(alarm) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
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
            }
        }
    }

    if (showAlarmEditor) {
        AlarmEditorDialog(
            existing = editingAlarm,
            strings = strings,
            onTestTone = { toneType -> onToggleTestSound(-99L, toneType) },
            onDismiss = { showAlarmEditor = false },
            onSave = { saved ->
                onSaveAlarm(saved)
                showAlarmEditor = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorDialog(
    existing: WorkAlarmEntity?,
    strings: AppStrings,
    onTestTone: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSave: (WorkAlarmEntity) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = existing?.hour ?: 5,
        initialMinute = existing?.minute ?: 30,
        is24Hour = true
    )
    var label by remember(existing) { mutableStateOf(existing?.label ?: "") }
    var workShiftOnly by remember(existing) { mutableStateOf(existing?.workShiftOnly ?: true) }
    var repeatMask by remember(existing) { mutableIntStateOf(existing?.repeatDaysMask ?: 127) }
    var toneType by remember(existing) { mutableIntStateOf(existing?.toneType ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editAlarmTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimeInput(state = timeState)
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(strings.alarmLabelHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alarm_label_input")
                )

                // Work Shift Only toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.workShiftOnlyLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.workShiftOnlyDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = workShiftOnly,
                            onCheckedChange = { workShiftOnly = it },
                            modifier = Modifier.testTag("alarm_work_only_switch")
                        )
                    }
                }

                // Repeat Days
                Text(
                    text = strings.repeatDaysLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    strings.weekdayLetter.forEachIndexed { idx, letter ->
                        val bit = 1 shl idx
                        val selected = (repeatMask and bit) != 0
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable {
                                    val next = repeatMask xor bit
                                    if (next != 0) repeatMask = next
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Built-in Ringtone Selector
                Text(
                    text = strings.alarmToneLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        0 to strings.toneRigBell,
                        1 to strings.toneRadarPulse,
                        2 to strings.toneWarmChime
                    ).forEach { (id, title) ->
                        FilterChip(
                            selected = toneType == id,
                            onClick = {
                                toneType = id
                                onTestTone(id)
                            },
                            label = { Text(title) },
                            leadingIcon = {
                                Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = (existing ?: WorkAlarmEntity(hour = 5, minute = 30, label = "")).copy(
                        hour = timeState.hour,
                        minute = timeState.minute,
                        label = label.trim().ifBlank { strings.alarmsHeaderTitle },
                        isEnabled = existing?.isEnabled ?: true,
                        workShiftOnly = workShiftOnly,
                        repeatDaysMask = repeatMask,
                        toneType = toneType
                    )
                    onSave(entity)
                },
                modifier = Modifier.testTag("alarm_save_button")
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
