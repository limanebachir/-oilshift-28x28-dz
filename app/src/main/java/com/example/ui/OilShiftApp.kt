package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GmailAuthManager
import com.example.i18n.OilShiftStrings
import com.example.ui.components.OilShiftLogo
import com.example.ui.components.RingingAlarmDialog
import com.example.ui.screens.CalendarDashboardScreen
import com.example.ui.screens.HolidaysManagerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RigCareerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkAlarmsScreen
import com.example.ui.theme.OilShiftTheme

private data class NavItemSpec(
    val tab: NavTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun OilShiftApp(
    viewModel: OilShiftViewModel = viewModel(),
    careerViewModel: CareerViewModel = viewModel(),
    onThemeModeChanged: (Boolean) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val careerState by careerViewModel.uiState.collectAsStateWithLifecycle()
    val strings = OilShiftStrings.forLanguage(state.profile.language)
    val layoutDirection = if (state.profile.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val appContext = LocalContext.current

    androidx.compose.runtime.LaunchedEffect(Unit) {
        careerViewModel.refreshGmailAuthState(GmailAuthManager(appContext))
        careerViewModel.refreshSavedCv(appContext)
    }

    androidx.compose.runtime.LaunchedEffect(state.profile.isDarkTheme) {
        onThemeModeChanged(state.profile.isDarkTheme)
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        OilShiftTheme(
            darkTheme = state.profile.isDarkTheme,
            language = state.profile.language
        ) {
        if (!state.isLoaded) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(contentAlignment = Alignment.Center) {
                    OilShiftLogo(size = 84.dp)
                }
            }
            return@OilShiftTheme
        }

        if (!state.profile.isOnboarded) {
            OnboardingScreen(
                initialProfile = state.profile,
                onLanguageChanged = viewModel::setLanguage,
                onComplete = { first, last, start, end, work, leave, lang ->
                    viewModel.saveProfile(first, last, start, end, work, leave, lang)
                }
            )
            return@OilShiftTheme
        }

        // Handle back press on secondary tabs -> return to Calendar tab
        if (state.currentTab != NavTab.CALENDAR) {
            BackHandler {
                viewModel.selectTab(NavTab.CALENDAR)
            }
        }

        val navItems = listOf(
            NavItemSpec(
                tab = NavTab.CALENDAR,
                label = strings.navCalendar,
                selectedIcon = Icons.Filled.CalendarMonth,
                unselectedIcon = Icons.Outlined.CalendarMonth,
                badgeCount = state.activeAlerts.size
            ),
            NavItemSpec(
                tab = NavTab.HOLIDAYS,
                label = strings.navHolidays,
                selectedIcon = Icons.Filled.Celebration,
                unselectedIcon = Icons.Outlined.Celebration
            ),
            NavItemSpec(
                tab = NavTab.ALARMS,
                label = strings.navAlarms,
                selectedIcon = Icons.Filled.Alarm,
                unselectedIcon = Icons.Outlined.Alarm
            ),
            NavItemSpec(
                tab = NavTab.CAREER,
                label = strings.navCareer,
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome
            ),
            NavItemSpec(
                tab = NavTab.SETTINGS,
                label = strings.navSettings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings
            )
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 720.dp

            if (useNavigationRail) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            OilShiftLogo(size = 40.dp)
                            Spacer(Modifier.height(18.dp))
                            navItems.forEach { item ->
                                val selected = state.currentTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = { NavItemIcon(item, selected) },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            TabContent(
                                state = state,
                                careerState = careerState,
                                strings = strings,
                                viewModel = viewModel,
                                careerViewModel = careerViewModel
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = state.currentTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = { NavItemIcon(item, selected) },
                                    label = {
                                        Text(
                                            text = item.label,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(top = 4.dp)
                    ) {
                        TabContent(
                            state = state,
                            careerState = careerState,
                            strings = strings,
                            viewModel = viewModel,
                            careerViewModel = careerViewModel
                        )
                    }
                }
            }
        }

        // Global Ringing Modal (Exact-day Appointments & Work Wake-Up Alarms)
        val ringing = state.ringingPayload
        if (ringing != null) {
            RingingAlarmDialog(
                payload = ringing,
                strings = strings,
                onSnooze = viewModel::snoozeRinging,
                onDismiss = viewModel::dismissRinging
            )
        }
        }
    }
}

@Composable
private fun NavItemIcon(item: NavItemSpec, selected: Boolean) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(item.badgeCount.toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = item.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = item.label)
    }
}

@Composable
private fun TabContent(
    state: OilShiftUiState,
    careerState: CareerUiState,
    strings: com.example.i18n.AppStrings,
    viewModel: OilShiftViewModel,
    careerViewModel: CareerViewModel
) {
    Crossfade(
        targetState = state.currentTab,
        label = "main_tab_crossfade"
    ) { tab ->
        when (tab) {
            NavTab.CALENDAR -> CalendarDashboardScreen(
                state = state,
                strings = strings,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onJumpToMonthYear = viewModel::jumpToMonthYear,
                onJumpToDate = viewModel::jumpToDate,
                onJumpToToday = viewModel::jumpToToday,
                onToggleDarkTheme = { viewModel.setDarkTheme(!state.profile.isDarkTheme) },
                onDayClick = viewModel::openDayDetail,
                onCloseDayDetail = viewModel::closeDayDetail,
                onSaveNote = viewModel::saveNote,
                onDeleteNote = viewModel::deleteNote,
                onDismissAlert = viewModel::dismissAppointmentAlert,
                onTestAlertBell = viewModel::testAppointmentBell
            )

            NavTab.HOLIDAYS -> HolidaysManagerScreen(
                state = state,
                strings = strings,
                onSaveHoliday = viewModel::saveHoliday,
                onDeleteHoliday = viewModel::deleteHoliday,
                onShiftHoliday = viewModel::shiftHolidayByDays,
                onRestoreDefaults = viewModel::restoreDefaultHolidays
            )

            NavTab.ALARMS -> WorkAlarmsScreen(
                state = state,
                strings = strings,
                onToggleAlarm = viewModel::toggleAlarm,
                onSaveAlarm = viewModel::saveAlarm,
                onDeleteAlarm = viewModel::deleteAlarm,
                onToggleTestSound = viewModel::toggleTestAlarmSound
            )

            NavTab.CAREER -> RigCareerScreen(
                careerState = careerState,
                workerFullName = state.profile.fullName,
                serverUrl = state.profile.careerServerUrl,
                strings = strings,
                viewModel = careerViewModel
            )

            NavTab.SETTINGS -> SettingsScreen(
                state = state,
                strings = strings,
                onSaveProfile = viewModel::saveProfile,
                onSetLanguage = viewModel::setLanguage,
                onSetDarkTheme = viewModel::setDarkTheme,
                onSetCalendarType = viewModel::setCalendarType,
                onSetCareerServerUrl = viewModel::setCareerServerUrl,
                gmailAuthStatus = careerState.gmailAuthStatus,
                onGmailAuthorized = careerViewModel::onGmailAuthorized,
                onGmailDisconnect = careerViewModel::disconnectGmail
            )
        }
    }
}
