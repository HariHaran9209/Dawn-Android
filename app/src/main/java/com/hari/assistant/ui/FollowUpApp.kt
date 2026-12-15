package com.hari.assistant.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.screens.AttendanceScreen
import com.hari.assistant.ui.screens.ClassmatesScreen
import com.hari.assistant.ui.screens.ProductivityHubScreen
import com.hari.assistant.ui.screens.SettingsDialog
import com.hari.assistant.ui.screens.TimetableScreen
import com.hari.assistant.ui.screens.TodayDashboardScreen
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowUpApp(
    viewModel: FollowUpViewModel = viewModel(),
    chatViewModel: ChatViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingPinSave by remember { mutableStateOf<Pair<TaskLocation, Float>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val locGranted = (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        if (locGranted) {
            val pinRequest = pendingPinSave
            if (pinRequest != null) {
                pendingPinSave = null
                viewModel.saveZoneFromCurrentGps(pinRequest.first, pinRequest.second)
            } else {
                viewModel.setGpsAutoTracking(true)
            }
        } else {
            pendingPinSave = null
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        viewModel.triggerLocationReminder()
    }

    val requestLocationAndEnableGps: (Boolean) -> Unit = { enable ->
        if (enable && !viewModel.locationManager.hasLocationPermission()) {
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
        } else {
            viewModel.setGpsAutoTracking(enable)
        }
    }

    val saveZoneWithPermission: (TaskLocation, Float) -> Unit = { loc, radius ->
        if (!viewModel.locationManager.hasLocationPermission()) {
            pendingPinSave = loc to radius
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }.toTypedArray()
            permissionLauncher.launch(perms)
        } else {
            viewModel.saveZoneFromCurrentGps(loc, radius)
        }
    }

    val triggerReminderWithPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !viewModel.locationManager.hasNotificationPermission()
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.triggerLocationReminder()
        }
    }

    val selectLocationWithPermission: (TaskLocation) -> Unit = { loc ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !viewModel.locationManager.hasNotificationPermission()
        ) {
            viewModel.setActiveLocation(loc, notifyUser = false)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setActiveLocation(loc, notifyUser = true)
        }
    }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    LaunchedEffect(uiState.coachPrefillPrompt) {
        val prompt = uiState.coachPrefillPrompt ?: return@LaunchedEffect
        chatViewModel.sendMessage(prompt)
        viewModel.consumeCoachPrefill()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Top,
        ),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Dawn",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            val dayText = when (uiState.classStatusNow.todaySchedule.status) {
                                DayScheduleStatus.ACTIVE -> "Day ${uiState.classStatusNow.todaySchedule.dayOrder}"
                                DayScheduleStatus.EXAM_PAUSED ->
                                    if (uiState.classStatusNow.todaySchedule.gapDayInfo?.mode == ExamGapMode.COACHING_CLASS) "Coaching"
                                    else "Exam"
                                DayScheduleStatus.COLLEGE_LEAVE -> "Leave"
                                DayScheduleStatus.WEEKEND -> "Off"
                            }
                            StatusPill(
                                text = dayText,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            StatusPill(
                                text = if (uiState.isOnLeaveToday) "GPS Off" else uiState.data.activeLocation.label,
                                containerColor = Color(0xFF133329),
                                contentColor = Color(0xFF6CE5B1),
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = viewModel::openSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { viewModel.openCoachSheet(prefillWithContext = false) }) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Open AI Discipline Coach",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = viewModel::resetPlaceholderData) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = "Reset data",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                val navItems = listOf(
                    Triple(AppTab.TODAY, "Today", Icons.Outlined.Dashboard),
                    Triple(AppTab.TIMETABLE, "Timetable", Icons.Outlined.Schedule),
                    Triple(AppTab.ATTENDANCE, "Calendar", Icons.Outlined.CalendarMonth),
                    Triple(AppTab.HUB, "Hub", Icons.Outlined.TaskAlt),
                    Triple(AppTab.CLASSMATES, "Contact", Icons.Outlined.Group),
                )
                navItems.forEach { (tab, label, icon) ->
                    NavigationBarItem(
                        selected = uiState.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(imageVector = icon, contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState.selectedTab) {
                AppTab.TODAY -> TodayDashboardScreen(
                    uiState = uiState,
                    onOpenTodayTimetable = viewModel::openTodayDayOrderTimetable,
                    onPinWidget = viewModel::requestPinHomeWidget,
                    onSelectWidgetActivity = viewModel::setWidgetActivity,
                    onSelectExamPauseMode = viewModel::setGlobalExamPauseMode,
                    onMarkTodayCollegeLeave = { viewModel.markCollegeLeave(LocalDate.now()) },
                    onMarkTodayUnannouncedLeave = { viewModel.markUnannouncedLeave(LocalDate.now()) },
                    onMarkTodayPresent = { viewModel.markAllPresent(LocalDate.now()) },
                    onSelectLocation = selectLocationWithPermission,
                    onToggleGpsTracking = requestLocationAndEnableGps,
                    onTestLocationReminder = triggerReminderWithPermission,
                    onOpenGpsSetup = { viewModel.selectHubSubTab(HubSubTab.TODOS) },
                    onToggleTodo = viewModel::toggleTodo,
                    onOpenAttendance = viewModel::selectAttendanceSubTab,
                    onOpenExams = { viewModel.selectTimetableSubTab(TimetableSubTab.EXAMS) },
                    onOpenSyllabus = { viewModel.selectHubSubTab(HubSubTab.SYLLABUS) },
                    onOpenTimeTracker = { viewModel.selectHubSubTab(HubSubTab.TIME) },
                    onOpenCoachWithSummary = { viewModel.openCoachSheet(prefillWithContext = true) },
                )

                AppTab.TIMETABLE -> TimetableScreen(
                    uiState = uiState,
                    onSelectSubTab = viewModel::selectTimetableSubTab,
                    onAddClassPeriod = viewModel::addClassPeriod,
                    onDeleteClassPeriod = viewModel::deleteClassPeriod,
                    onAddRoutineBlock = viewModel::addRoutineBlock,
                    onUpdateExamWindow = viewModel::updateExamWindow,
                    onAddExam = viewModel::addExam,
                    onBulkAddExams = viewModel::bulkAddExams,
                    onDeleteExam = viewModel::deleteExam,
                    onSetCollegeLeaveRule = viewModel::setCollegeLeaveRule,
                    onSetIncludeSaturday = viewModel::setIncludeSaturday,
                    onSetCycleLength = viewModel::setCycleLength,
                    onShowMessage = viewModel::showBannerMessage,
                )

                AppTab.ATTENDANCE -> AttendanceScreen(
                    uiState = uiState,
                    onSelectSubTab = viewModel::selectAttendanceSubTab,
                    onMarkCollegeLeave = viewModel::markCollegeLeave,
                    onMarkUnannouncedLeave = viewModel::markUnannouncedLeave,
                    onMarkUpcomingLeave = viewModel::markUpcomingLeave,
                    onMarkAllPresent = viewModel::markAllPresent,
                    onToggleExamPausedDay = viewModel::toggleExamPausedDay,
                    onSaveCalendarNote = viewModel::saveCalendarNote,
                    onDeleteCalendarNote = viewModel::deleteCalendarNote,
                )

                AppTab.HUB -> ProductivityHubScreen(
                    uiState = uiState,
                    onSelectSubTab = viewModel::selectHubSubTab,
                    onAddTodo = viewModel::addTodo,
                    onToggleTodo = viewModel::toggleTodo,
                    onDeleteTodo = viewModel::deleteTodo,
                    onSelectLocation = selectLocationWithPermission,
                    onToggleGpsTracking = requestLocationAndEnableGps,
                    onTestLocationReminder = triggerReminderWithPermission,
                    onSaveZoneFromCurrentGps = saveZoneWithPermission,
                    onSaveZoneManual = viewModel::saveZoneManual,
                    onClearZone = viewModel::clearZone,
                    onFetchWatchGps = viewModel::fetchWatchGpsFromBackend,
                    onSelectTimerCategory = viewModel::selectTimerCategory,
                    onToggleTimerRunning = viewModel::toggleTimerRunning,
                    onResetTimer = viewModel::resetTimer,
                    onSaveTimerSession = viewModel::saveTimerSession,
                    onAddManualTimeLog = viewModel::addManualTimeLog,
                    onToggleSyllabusTopic = viewModel::toggleSyllabusTopic,
                    onAddSyllabusTopic = viewModel::addSyllabusTopic,
                    onSaveSharedNote = viewModel::saveSharedNote,
                    onTogglePinNote = viewModel::togglePinNote,
                    onDeleteSharedNote = viewModel::deleteSharedNote,
                    onUpdateSyncConfig = viewModel::updateSyncConfig,
                    onTestNotesServer = viewModel::testNotesServerConnection,
                    onSyncNotesWithLaptop = viewModel::syncNotesWithLaptop,
                    onSaveJournalEntry = viewModel::saveJournalEntry,
                    onDeleteJournalEntry = viewModel::deleteJournalEntry,
                )

                AppTab.CLASSMATES -> ClassmatesScreen(
                    uiState = uiState,
                    onAddClassmate = viewModel::addClassmate,
                    onDeleteClassmate = viewModel::deleteClassmate,
                )
            }
        }
    }

    if (uiState.isSettingsOpen) {
        SettingsDialog(
            uiState = uiState,
            onDismiss = viewModel::closeSettings,
            onUpdateData = { transform -> viewModel.updateAppData(refreshWidgets = true, transform = transform) },
            onAddSyllabusUnit = viewModel::addSyllabusUnitWithConcepts,
            onTestCloud = viewModel::testNotesServerConnection,
            onSyncCloud = viewModel::syncNotesWithLaptop,
            onShowMessage = viewModel::showBannerMessage,
        )
    }

    if (uiState.isCoachSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeCoachSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ChatScreen(
                    viewModel = chatViewModel,
                    onClose = viewModel::closeCoachSheet,
                )
            }
        }
    }
}
