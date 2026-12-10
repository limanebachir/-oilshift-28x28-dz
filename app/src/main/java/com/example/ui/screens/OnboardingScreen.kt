package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.OilShiftStrings
import com.example.model.AppLanguage
import com.example.model.ShiftDate
import com.example.model.ShiftEngine
import com.example.model.UserProfile
import com.example.ui.components.CreditsFooterCard
import com.example.ui.components.EditableRotationCard
import com.example.ui.components.OilShiftLogo
import com.example.ui.components.SaharaRigBanner
import com.example.ui.components.ShiftDatePickerModal
import com.example.ui.theme.LocalShiftColors

@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    onLanguageChanged: (AppLanguage) -> Unit,
    onComplete: (
        firstName: String,
        lastName: String,
        startDate: ShiftDate,
        endDate: ShiftDate,
        workDays: Int,
        leaveDays: Int,
        language: AppLanguage
    ) -> Unit
) {
    var selectedLanguage by remember(initialProfile.language) { mutableStateOf(initialProfile.language) }
    val strings = OilShiftStrings.forLanguage(selectedLanguage)

    var firstName by remember { mutableStateOf(initialProfile.firstName) }
    var lastName by remember { mutableStateOf(initialProfile.lastName) }
    var startDate by remember { mutableStateOf(initialProfile.startDate) }
    var workDaysText by remember { mutableStateOf(initialProfile.workDays.coerceIn(1, 180).toString()) }
    var leaveDaysText by remember { mutableStateOf(initialProfile.leaveDays.coerceIn(1, 180).toString()) }
    var endDate by remember {
        mutableStateOf(ShiftEngine.calculateEndDate(initialProfile.startDate, initialProfile.workDays))
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                // Hero Banner with generous status-bar & display-cutout safe-area padding
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp)
                ) {
                    SaharaRigBanner(modifier = Modifier.fillMaxSize())
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OilShiftLogo(size = 54.dp)
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.appSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.40f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = strings.offlineReadyBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE68A),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Welcome heading
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.welcomeTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.welcomeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 1. Language Selector (instant live switch)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.preferredLanguageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = selectedLanguage == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedLanguage = lang
                                        onLanguageChanged(lang)
                                    },
                                    label = {
                                        Text(
                                            text = lang.nativeLabel,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("onboarding_lang_${lang.code}")
                                )
                            }
                        }
                    }

                    // 2. First & Last Name
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = {
                                firstName = it
                                errorMessage = null
                            },
                            label = { Text(strings.firstNameLabel) },
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_first_name")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = {
                                lastName = it
                                errorMessage = null
                            },
                            label = { Text(strings.lastNameLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_last_name")
                        )
                    }

                    // 3. Work Shift Start & End Date Pickers (Two-way synced with Rotation Card)
                    DateSelectorField(
                        label = strings.workStartLabel,
                        valueText = "${startDate.toDisplayString()}  (${strings.formatDateLong(startDate)})",
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = { showStartPicker = true },
                        modifier = Modifier.testTag("onboarding_start_date")
                    )

                    DateSelectorField(
                        label = strings.workEndLabel,
                        valueText = "${endDate.toDisplayString()}  (${strings.formatDateLong(endDate)})",
                        icon = Icons.Outlined.DateRange,
                        onClick = { showEndPicker = true },
                        modifier = Modifier.testTag("onboarding_end_date")
                    )

                    // 4. Directly Editable Amber Rotation Card ("نظام الدورة") + Quick Presets
                    EditableRotationCard(
                        workDaysText = workDaysText,
                        leaveDaysText = leaveDaysText,
                        strings = strings,
                        onWorkDaysTextChange = { digits ->
                            workDaysText = digits
                            errorMessage = null
                            val parsed = digits.toIntOrNull()
                            if (parsed != null && parsed in 1..180) {
                                endDate = ShiftEngine.calculateEndDate(startDate, parsed)
                            }
                        },
                        onLeaveDaysTextChange = { digits ->
                            leaveDaysText = digits
                            errorMessage = null
                        },
                        onPresetSelected = { preset ->
                            workDaysText = preset.workDays.toString()
                            leaveDaysText = preset.leaveDays.toString()
                            endDate = ShiftEngine.calculateEndDate(startDate, preset.workDays)
                            errorMessage = null
                        }
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Submit Button — Warm Solar Amber CTA with High-Contrast Dark Ink
                    Button(
                        onClick = {
                            val parsedWork = workDaysText.toIntOrNull()?.coerceIn(1, 180)
                            val parsedLeave = leaveDaysText.toIntOrNull()?.coerceIn(1, 180)
                            when {
                                firstName.isBlank() || lastName.isBlank() -> {
                                    errorMessage = strings.validationNameRequired
                                }
                                endDate <= startDate || parsedWork == null || parsedLeave == null -> {
                                    errorMessage = strings.validationDateOrder
                                }
                                else -> {
                                    onComplete(
                                        firstName.trim(),
                                        lastName.trim(),
                                        startDate,
                                        endDate,
                                        parsedWork,
                                        parsedLeave,
                                        selectedLanguage
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_start_button")
                    ) {
                        Text(
                            text = strings.startUsingApp,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    CreditsFooterCard(strings = strings)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showStartPicker) {
        ShiftDatePickerModal(
            initialDate = startDate,
            strings = strings,
            onDismiss = { showStartPicker = false },
            onDateSelected = { picked ->
                startDate = picked
                val workLen = workDaysText.toIntOrNull()?.coerceIn(1, 180) ?: 28
                endDate = ShiftEngine.calculateEndDate(picked, workLen)
                errorMessage = null
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        ShiftDatePickerModal(
            initialDate = endDate,
            strings = strings,
            onDismiss = { showEndPicker = false },
            onDateSelected = { picked ->
                endDate = picked
                if (picked > startDate) {
                    val computed = ShiftEngine.calculateCycleLength(startDate, picked)
                    workDaysText = computed.toString()
                    errorMessage = null
                } else {
                    errorMessage = strings.validationDateOrder
                }
                showEndPicker = false
            }
        )
    }
}

@Composable
fun DateSelectorField(
    label: String,
    valueText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shiftColors = LocalShiftColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, shiftColors.subtleDivider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
