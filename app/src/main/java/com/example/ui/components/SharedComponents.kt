package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.ShiftDate
import com.example.ui.RingingPayload
import com.example.ui.theme.LocalShiftColors

data class RotationPreset(val workDays: Int, val leaveDays: Int) {
    val label: String get() = "${workDays}×${leaveDays}"
}

val DefaultRotationPresets = listOf(
    RotationPreset(28, 28),
    RotationPreset(21, 30),
    RotationPreset(14, 14),
    RotationPreset(42, 21)
)

/**
 * Directly editable amber Rotation Card ("نظام الدورة") with quick-select preset chips
 * (28×28, 21×30, 14×14, 42×21) and two numeric fields synced two-way with Shift Dates.
 */
@Composable
fun EditableRotationCard(
    workDaysText: String,
    leaveDaysText: String,
    strings: AppStrings,
    onWorkDaysTextChange: (String) -> Unit,
    onLeaveDaysTextChange: (String) -> Unit,
    onPresetSelected: (RotationPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val shiftColors = LocalShiftColors.current
    val currentWork = workDaysText.toIntOrNull()
    val currentLeave = leaveDaysText.toIntOrNull()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("editable_rotation_card"),
        shape = RoundedCornerShape(18.dp),
        color = shiftColors.workFill,
        border = BorderStroke(1.2.dp, shiftColors.workBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with icon + summary badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = null,
                        tint = shiftColors.workAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.rotationCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = shiftColors.workContent,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (currentWork != null && currentLeave != null && currentWork > 0 && currentLeave > 0) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = shiftColors.workAccent.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "${currentWork}×${currentLeave}",
                                style = MaterialTheme.typography.labelMedium,
                                color = shiftColors.workContent,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quick-select preset chips (28×28, 21×30, 14×14, 42×21)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DefaultRotationPresets.forEach { preset ->
                        val isSelected = currentWork == preset.workDays && currentLeave == preset.leaveDays
                        FilterChip(
                            selected = isSelected,
                            onClick = { onPresetSelected(preset) },
                            label = {
                                Text(
                                    text = preset.label,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = shiftColors.workAccent,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = shiftColors.workBorder,
                                selectedBorderColor = shiftColors.workAccent
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("preset_${preset.workDays}_${preset.leaveDays}")
                        )
                    }
                }
            }

            // Two clear numeric inputs: Work Days & Leave Days
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = workDaysText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        onWorkDaysTextChange(digits)
                    },
                    label = {
                        Text(
                            text = strings.workDaysLabel,
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = shiftColors.workAccent,
                        unfocusedBorderColor = shiftColors.workBorder,
                        focusedLabelColor = shiftColors.workContent,
                        unfocusedLabelColor = shiftColors.workContent.copy(alpha = 0.85f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rotation_work_days_input")
                )

                OutlinedTextField(
                    value = leaveDaysText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        onLeaveDaysTextChange(digits)
                    },
                    label = {
                        Text(
                            text = strings.leaveDaysLabel,
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = shiftColors.leaveAccent,
                        unfocusedBorderColor = shiftColors.workBorder,
                        focusedLabelColor = shiftColors.leaveAccent,
                        unfocusedLabelColor = shiftColors.workContent.copy(alpha = 0.85f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rotation_leave_days_input")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftDatePickerModal(
    initialDate: ShiftDate,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onDateSelected: (ShiftDate) -> Unit
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toEpochMillisUtc()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(ShiftDate.fromEpochMillisUtc(millis))
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("date_picker_confirm")
            ) {
                Text(strings.saveAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

/**
 * Prominent Limane Bachir credits footer used in Onboarding, Calendar footer, and Settings.
 */
@Composable
fun CreditsFooterCard(
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val shiftColors = LocalShiftColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("credits_footer_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, shiftColors.subtleDivider)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OilShiftLogo(size = 42.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = shiftColors.workAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = strings.creditsBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Active Ringing Modal with animated pulsing bell, Snooze (5m), and Dismiss actions.
 */
@Composable
fun RingingAlarmDialog(
    payload: RingingPayload,
    strings: AppStrings,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val shiftColors = LocalShiftColors.current
    val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val scale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bell_scale"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        icon = {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(scale)
                    .background(shiftColors.workAccent.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = strings.ringingNowTitle,
                    tint = shiftColors.workAccent,
                    modifier = Modifier.size(38.dp)
                )
            }
        },
        title = {
            Text(
                text = strings.ringingNowTitle,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = payload.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = payload.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = shiftColors.workAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("ringing_dismiss_button")
            ) {
                Icon(Icons.Outlined.AlarmOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.stopAlarmAction)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onSnooze,
                modifier = Modifier.testTag("ringing_snooze_button")
            ) {
                Icon(Icons.Outlined.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.snoozeAction)
            }
        }
    )
}
