package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Sync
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
import androidx.compose.runtime.mutableIntStateOf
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
        leaveDays: Int,
        language: AppLanguage
    ) -> Unit
) {
    var selectedLanguage by remember(initialProfile.language) { mutableStateOf(initialProfile.language) }
    val strings = OilShiftStrings.forLanguage(selectedLanguage)
    val shiftColors = LocalShiftColors.current

    var firstName by remember { mutableStateOf(initialProfile.firstName) }
    var lastName by remember { mutableStateOf(initialProfile.lastName) }
    var startDate by remember { mutableStateOf(initialProfile.startDate) }
    var endDate by remember { mutableStateOf(initialProfile.endDate) }
    var leaveDays by remember { mutableIntStateOf(initialProfile.leaveDays) }
    var leaveDaysCustom by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val calculatedWorkDays = remember(startDate, endDate) {
        if (endDate >= startDate) ShiftEngine.calculateCycleLength(startDate, endDate) else 0
    }
    val effectiveLeaveDays = if (leaveDaysCustom) leaveDays else calculatedWorkDays.coerceAtLeast(1)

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
                // Hero Banner with Sahara Desert Rig & OilShift Logo
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    SaharaRigBanner(modifier = Modifier.fillMaxSize())
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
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
                            color = Color.Black.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = strings.offlineReadyBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFD580),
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

                    // 3. Work Shift Start & End Date Pickers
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

                    // Live Auto-Calculated Cycle Pill
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = shiftColors.workFill,
                        border = BorderStroke(1.dp, shiftColors.workBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                tint = shiftColors.workAccent
                            )
                            Text(
                                text = String.format(
                                    strings.calculatedCycleFormat,
                                    calculatedWorkDays.coerceAtLeast(1),
                                    effectiveLeaveDays
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = shiftColors.workContent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Submit Button
                    Button(
                        onClick = {
                            when {
                                firstName.isBlank() || lastName.isBlank() -> {
                                    errorMessage = strings.validationNameRequired
                                }
                                endDate < startDate -> {
                                    errorMessage = strings.validationDateOrder
                                }
                                else -> {
                                    onComplete(
                                        firstName.trim(),
                                        lastName.trim(),
                                        startDate,
                                        endDate,
                                        effectiveLeaveDays,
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
                // Automatically shift default end date to maintain 28-day cycle if user hasn't picked a later date
                if (endDate < picked || ShiftEngine.calculateCycleLength(startDate, endDate) == 28) {
                    endDate = picked.plusDays(27)
                }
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
                if (!leaveDaysCustom && picked >= startDate) {
                    leaveDays = ShiftEngine.calculateCycleLength(startDate, picked)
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
