package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.GmailAuthManager
import com.example.data.GmailAuthOutcome
import com.example.data.GmailAuthStatus
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.CalendarType
import com.example.model.RotationPeriod
import com.example.model.ShiftDate
import com.example.model.ShiftEngine
import com.example.model.UserProfile
import com.example.ui.OilShiftUiState
import com.example.ui.components.CreditsFooterCard
import com.example.ui.components.EditableRotationCard
import com.example.ui.components.ShiftDatePickerModal
import com.example.ui.theme.LocalShiftColors
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: OilShiftUiState,
    strings: AppStrings,
    onSaveProfile: (String, String, ShiftDate, ShiftDate, Int, Int, AppLanguage) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetCalendarType: (CalendarType) -> Unit,
    onSetCareerServerUrl: (String) -> Unit = {},
    gmailAuthStatus: GmailAuthStatus = GmailAuthStatus(),
    onGmailAuthorized: (GmailAuthManager, String, List<String>) -> Unit = { _, _, _ -> },
    onGmailDisconnect: (GmailAuthManager) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shiftColors = LocalShiftColors.current
    val coroutineScope = rememberCoroutineScope()
    val gmailAuthManager = remember(context) { GmailAuthManager(context) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var serverUrlDraft by remember(state.profile.careerServerUrl) {
        mutableStateOf(state.profile.careerServerUrl)
    }

    val gmailAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            when (val outcome = gmailAuthManager.parseAuthorizationResultFromIntent(activityResult.data)) {
                is GmailAuthOutcome.Authorized -> {
                    onGmailAuthorized(gmailAuthManager, outcome.accessToken, outcome.grantedScopes)
                    Toast.makeText(context, strings.gmailConnectedToast, Toast.LENGTH_SHORT).show()
                }
                is GmailAuthOutcome.Failed -> {
                    Toast.makeText(
                        context,
                        "${strings.gmailAuthFailedPrefix}: ${outcome.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
                is GmailAuthOutcome.NeedsResolution -> Unit
            }
        }
    }

    var hasNotifPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    val upcomingPeriods = remember(state.profile, state.today) {
        ShiftEngine.generateUpcomingRotations(state.profile, state.today, monthsAhead = 6)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. Prominent 3-Language Switcher at TOP (Arabic RTL, French LTR, English LTR)
            item {
                SettingsSectionCard(
                    title = strings.languageSection,
                    icon = Icons.Outlined.Language
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = state.profile.language == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onSetLanguage(lang) },
                                label = {
                                    Text(
                                        text = lang.nativeLabel,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_lang_${lang.code}")
                            )
                        }
                    }
                }
            }

            // 2. Profile & Rotation Card
            item {
                SettingsSectionCard(
                    title = strings.profileSection,
                    icon = Icons.Outlined.Person
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = state.profile.fullName.ifBlank { strings.appTitle },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(
                                strings.calculatedCycleFormat,
                                state.profile.workDays,
                                state.profile.leaveDays
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = shiftColors.workAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${strings.workStartLabel}: ${strings.formatDateLong(state.profile.startDate, state.profile.calendarType)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        FilledTonalButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_edit_profile_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.editProfileButton)
                        }
                    }
                }
            }

            // 3. Theme Switcher
            item {
                SettingsSectionCard(
                    title = strings.appearanceSection,
                    icon = Icons.Outlined.DarkMode
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.darkModeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.darkModeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = state.profile.isDarkTheme,
                            onCheckedChange = onSetDarkTheme,
                            modifier = Modifier.testTag("settings_dark_mode_switch")
                        )
                    }
                }
            }

            // 3b. Calendar Type Selector (Gregorian / Hijri)
            item {
                SettingsSectionCard(
                    title = strings.calendarTypeSection,
                    icon = Icons.Outlined.CalendarMonth
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val options = listOf(
                            CalendarType.GREGORIAN to strings.calendarGregorian,
                            CalendarType.HIJRI to strings.calendarHijri
                        )
                        options.forEach { (type, label) ->
                            val selected = state.profile.calendarType == type
                            FilterChip(
                                selected = selected,
                                onClick = { onSetCalendarType(type) },
                                label = {
                                    Text(
                                        text = label,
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
                                    .testTag("settings_calendar_${type.code}")
                            )
                        }
                    }
                }
            }

            // 3c. RigCareer AI Backend Server URL
            item {
                SettingsSectionCard(
                    title = strings.careerServerSection,
                    icon = Icons.Outlined.Cloud
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = serverUrlDraft,
                            onValueChange = { serverUrlDraft = it },
                            label = { Text(strings.careerServerLabel) },
                            placeholder = { Text(strings.careerServerHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_career_server_url_input")
                        )
                        Text(
                            text = strings.careerServerOfflineNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = {
                                onSetCareerServerUrl(serverUrlDraft.trim())
                                Toast.makeText(
                                    context,
                                    strings.careerServerSavedMsg,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_save_career_server_button")
                        ) {
                            Text(strings.careerServerSaveAction)
                        }
                    }
                }
            }

            // 3d. Google / Gmail OAuth Sign-In (gmail.readonly + gmail.send)
            item {
                SettingsSectionCard(
                    title = strings.gmailOAuthSection,
                    icon = Icons.Outlined.Email
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (gmailAuthStatus.isAuthorized) shiftColors.leaveFill else shiftColors.workFill,
                                border = BorderStroke(
                                    1.dp,
                                    if (gmailAuthStatus.isAuthorized) shiftColors.leaveBorder else shiftColors.workBorder
                                )
                            ) {
                                Text(
                                    text = if (gmailAuthStatus.isAuthorized) {
                                        strings.gmailConnectedBadge
                                    } else {
                                        strings.gmailNotConnectedBadge
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gmailAuthStatus.isAuthorized) {
                                        shiftColors.leaveContent
                                    } else {
                                        shiftColors.workContent
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (gmailAuthStatus.accountEmail.isNotBlank()) {
                                Text(
                                    text = gmailAuthStatus.accountEmail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }

                        Text(
                            text = strings.gmailOAuthDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = strings.gmailScopesLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    when (val outcome = gmailAuthManager.requestAuthorization()) {
                                        is GmailAuthOutcome.Authorized -> {
                                            onGmailAuthorized(
                                                gmailAuthManager,
                                                outcome.accessToken,
                                                outcome.grantedScopes
                                            )
                                            Toast.makeText(
                                                context,
                                                strings.gmailConnectedToast,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        is GmailAuthOutcome.NeedsResolution -> {
                                            val senderRequest = IntentSenderRequest.Builder(
                                                outcome.pendingIntent.intentSender
                                            ).build()
                                            gmailAuthLauncher.launch(senderRequest)
                                        }
                                        is GmailAuthOutcome.Failed -> {
                                            Toast.makeText(
                                                context,
                                                "${strings.gmailAuthFailedPrefix}: ${outcome.message}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_gmail_connect_button")
                        ) {
                            Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (gmailAuthStatus.isAuthorized) {
                                    strings.gmailReconnectAction
                                } else {
                                    strings.gmailConnectAction
                                }
                            )
                        }

                        if (gmailAuthStatus.isAuthorized) {
                            OutlinedButton(
                                onClick = {
                                    onGmailDisconnect(gmailAuthManager)
                                    Toast.makeText(
                                        context,
                                        strings.gmailDisconnectedToast,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_gmail_disconnect_button")
                            ) {
                                Text(strings.gmailDisconnectAction)
                            }
                        }
                    }
                }
            }

            // 4. Export / Share 6-Month Schedule
            item {
                SettingsSectionCard(
                    title = strings.scheduleExportSection,
                    icon = Icons.Outlined.Share
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.export6MonthDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showScheduleDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_schedule_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.export6MonthButton)
                        }
                    }
                }
            }

            // 5. System Notifications Permission
            item {
                SettingsSectionCard(
                    title = strings.notificationPermTitle,
                    icon = Icons.Outlined.NotificationsActive
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.notificationPermDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        if (hasNotifPerm) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = shiftColors.leaveFill,
                                border = BorderStroke(1.dp, shiftColors.leaveBorder)
                            ) {
                                Text(
                                    text = strings.notificationsEnabledBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = shiftColors.leaveContent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            FilledTonalButton(
                                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.testTag("settings_enable_notifications")
                            ) {
                                Text(strings.enableNotificationsAction)
                            }
                        }
                    }
                }
            }

            // 6. Prominent Credits / About Card (Limane Bachir)
            item {
                CreditsFooterCard(strings = strings)
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = state.profile,
            strings = strings,
            onDismiss = { showEditProfileDialog = false },
            onSave = { fn, ln, start, end, work, leave, lang ->
                onSaveProfile(fn, ln, start, end, work, leave, lang)
                showEditProfileDialog = false
            }
        )
    }

    if (showScheduleDialog) {
        ScheduleExportDialog(
            profile = state.profile,
            periods = upcomingPeriods,
            strings = strings,
            onDismiss = { showScheduleDialog = false },
            onShare = { summaryText ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "${strings.appTitle} — ${state.profile.fullName}")
                    putExtra(Intent.EXTRA_TEXT, summaryText)
                }
                context.startActivity(Intent.createChooser(shareIntent, strings.shareScheduleAction))
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    val shiftColors = LocalShiftColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, shiftColors.subtleDivider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, ShiftDate, ShiftDate, Int, Int, AppLanguage) -> Unit
) {
    var firstName by remember(profile) { mutableStateOf(profile.firstName) }
    var lastName by remember(profile) { mutableStateOf(profile.lastName) }
    var startDate by remember(profile) { mutableStateOf(profile.startDate) }
    var workDaysText by remember(profile) { mutableStateOf(profile.workDays.coerceIn(1, 180).toString()) }
    var leaveDaysText by remember(profile) { mutableStateOf(profile.leaveDays.coerceIn(1, 180).toString()) }
    var endDate by remember(profile) {
        mutableStateOf(ShiftEngine.calculateEndDate(profile.startDate, profile.workDays))
    }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val parsedWork = workDaysText.toIntOrNull()?.coerceIn(1, 180)
    val parsedLeave = leaveDaysText.toIntOrNull()?.coerceIn(1, 180)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(strings.editProfileButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text(strings.firstNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text(strings.lastNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                DateSelectorField(
                    label = strings.workStartLabel,
                    valueText = strings.formatDateLong(startDate, profile.calendarType),
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = { showStartPicker = true }
                )
                DateSelectorField(
                    label = strings.workEndLabel,
                    valueText = strings.formatDateLong(endDate, profile.calendarType),
                    icon = Icons.Outlined.DateRange,
                    onClick = { showEndPicker = true }
                )
                EditableRotationCard(
                    workDaysText = workDaysText,
                    leaveDaysText = leaveDaysText,
                    strings = strings,
                    onWorkDaysTextChange = { digits ->
                        workDaysText = digits
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed in 1..180) {
                            endDate = ShiftEngine.calculateEndDate(startDate, parsed)
                        }
                    },
                    onLeaveDaysTextChange = { digits ->
                        leaveDaysText = digits
                    },
                    onPresetSelected = { preset ->
                        workDaysText = preset.workDays.toString()
                        leaveDaysText = preset.leaveDays.toString()
                        endDate = ShiftEngine.calculateEndDate(startDate, preset.workDays)
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val workLen = parsedWork ?: profile.workDays
                    val leaveLen = parsedLeave ?: profile.leaveDays
                    onSave(
                        firstName.trim().ifBlank { profile.firstName },
                        lastName.trim().ifBlank { profile.lastName },
                        startDate,
                        if (endDate > startDate) endDate else ShiftEngine.calculateEndDate(startDate, workLen),
                        workLen,
                        leaveLen,
                        profile.language
                    )
                },
                enabled = firstName.isNotBlank() && lastName.isNotBlank() && endDate > startDate && parsedWork != null && parsedLeave != null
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

    if (showStartPicker) {
        ShiftDatePickerModal(
            initialDate = startDate,
            strings = strings,
            onDismiss = { showStartPicker = false },
            onDateSelected = { picked ->
                startDate = picked
                val workLen = workDaysText.toIntOrNull()?.coerceIn(1, 180) ?: profile.workDays
                endDate = ShiftEngine.calculateEndDate(picked, workLen)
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
                    workDaysText = ShiftEngine.calculateCycleLength(startDate, picked).toString()
                }
                showEndPicker = false
            }
        )
    }
}

@Composable
private fun ScheduleExportDialog(
    profile: UserProfile,
    periods: List<RotationPeriod>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onShare: (String) -> Unit
) {
    val shiftColors = LocalShiftColors.current
    val summaryText = remember(profile, periods, strings) {
        buildString {
            appendLine("${strings.appTitle} (${profile.workDays}x${profile.leaveDays})")
            appendLine(profile.fullName)
            appendLine("────────────────────")
            periods.forEach { p ->
                val tag = if (p.isWork) strings.onDutyBadge else strings.onLeaveBadge
                val startStr = strings.formatDateLong(p.startDate, profile.calendarType)
                val endStr = strings.formatDateLong(p.endDate, profile.calendarType)
                appendLine("• $tag: $startStr → $endStr (${p.lengthDays}d)")
            }
            appendLine("────────────────────")
            appendLine(strings.creditsBanner)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.schedulePreviewTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                periods.forEach { period ->
                    val bg = if (period.isWork) shiftColors.workFill else shiftColors.leaveFill
                    val fg = if (period.isWork) shiftColors.workContent else shiftColors.leaveContent
                    val border = if (period.isWork) shiftColors.workBorder else shiftColors.leaveBorder

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (period.isWork) strings.statusInWork else strings.statusInLeave,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fg,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${strings.formatDateLong(period.startDate, profile.calendarType)}  →  ${strings.formatDateLong(period.endDate, profile.calendarType)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg
                                )
                            }
                            Text(
                                text = "${period.lengthDays}d",
                                style = MaterialTheme.typography.titleSmall,
                                color = fg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                Text(
                    text = strings.creditsBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onShare(summaryText) },
                modifier = Modifier.testTag("schedule_share_confirm")
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.shareScheduleAction)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}
