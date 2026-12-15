package com.hari.assistant.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.ui.components.DawnAmbientBackdrop
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.LocalDawnTopInset
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.components.liquidGlassBorder
import com.hari.assistant.ui.screens.AttendanceScreen
import com.hari.assistant.ui.screens.ClassmatesScreen
import com.hari.assistant.ui.screens.ProductivityHubScreen
import com.hari.assistant.ui.screens.SettingsDialog
import com.hari.assistant.ui.screens.TimetableScreen
import com.hari.assistant.ui.screens.TodayDashboardScreen
import com.hari.assistant.ui.theme.DawnGlassColors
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

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentTopInset = statusTop + 76.dp
    val contentBottomInset = navBottom + 96.dp

    val dayText = when (uiState.classStatusNow.todaySchedule.status) {
        DayScheduleStatus.ACTIVE -> "Day ${uiState.classStatusNow.todaySchedule.dayOrder}"
        DayScheduleStatus.EXAM_PAUSED ->
            if (uiState.classStatusNow.todaySchedule.gapDayInfo?.mode == ExamGapMode.COACHING_CLASS) "Coaching"
            else "Exam"
        DayScheduleStatus.COLLEGE_LEAVE -> "Leave"
        DayScheduleStatus.WEEKEND -> "Off"
    }

    CompositionLocalProvider(
        LocalDawnTopInset provides contentTopInset,
        LocalDawnBottomInset provides contentBottomInset,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DawnAmbientBackdrop()

            // Main content flows edge-to-edge behind the floating glass header & navbar
            Box(modifier = Modifier.fillMaxSize()) {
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
                        onToggleDailyHabit = viewModel::toggleDailyHabit,
                        onOpenWorkouts = { viewModel.selectHubSubTab(HubSubTab.WORKOUTS) },
                        onOpenFood = { viewModel.selectHubSubTab(HubSubTab.FOOD) },
                        onOpenExpenses = { viewModel.selectHubSubTab(HubSubTab.EXPENSES) },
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
                        onToggleDailyHabit = viewModel::toggleDailyHabit,
                        onAddDailyHabit = viewModel::addDailyHabit,
                        onDeleteDailyHabit = viewModel::deleteDailyHabit,
                        onAddFoodCatalogItem = viewModel::addFoodCatalogItem,
                        onToggleFoodCommon = viewModel::toggleFoodCommonlyEaten,
                        onDeleteFoodCatalogItem = viewModel::deleteFoodCatalogItem,
                        onLogFoodItem = viewModel::logFoodItem,
                        onToggleSkipMeal = viewModel::toggleSkipMeal,
                        onDeleteFoodLog = viewModel::deleteFoodLog,
                        onAddExpense = viewModel::addExpenseEntry,
                        onAddIncome = viewModel::addIncomeEntry,
                        onUpdateExpenseConfig = viewModel::updateExpenseConfig,
                        onDeleteExpenseEntry = viewModel::deleteExpenseEntry,
                        onToggleWorkoutExercise = viewModel::toggleWorkoutExercise,
                        onCompleteWorkoutSession = viewModel::completeWorkoutSession,
                        onAddWorkoutExercise = viewModel::addWorkoutExercise,
                        onDeleteWorkoutExercise = viewModel::deleteWorkoutExercise,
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

            // Floating Liquid Glass Top Header
            FloatingLiquidTopBar(
                dayText = dayText,
                locationLabel = if (uiState.isOnLeaveToday) "GPS Off" else uiState.data.activeLocation.label,
                isOnLeave = uiState.isOnLeaveToday,
                onOpenSettings = viewModel::openSettings,
                onOpenCoach = { viewModel.openCoachSheet(prefillWithContext = false) },
                onResetData = viewModel::resetPlaceholderData,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )

            // Floating Snackbar above bottom glass capsule
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 92.dp),
            ) { snackbarData ->
                Snackbar(
                    shape = RoundedCornerShape(999.dp),
                    containerColor = Color(0xE0131418),
                    contentColor = Color.White,
                ) {
                    Text(
                        text = snackbarData.visuals.message,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }

            // Floating Instagram-style Liquid Glass Bottom Capsule
            FloatingLiquidBottomNav(
                selectedTab = uiState.selectedTab,
                onSelectTab = viewModel::selectTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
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
            containerColor = Color(0xFF090A0D),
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

@Composable
private fun FloatingLiquidTopBar(
    dayText: String,
    locationLabel: String,
    isOnLeave: Boolean,
    onOpenSettings: () -> Unit,
    onOpenCoach: () -> Unit,
    onResetData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(18.dp, barShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(barShape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(DawnGlassColors.ChromeFillTop, DawnGlassColors.ChromeFillBottom),
                ),
                shape = barShape,
            )
            .border(liquidGlassBorder(strong = true), barShape)
            .padding(start = 16.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = "Dawn",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                ),
                color = Color.White,
            )
            StatusPill(text = dayText)
            StatusPill(
                text = locationLabel,
                dotColor = if (isOnLeave) Color(0x66FFFFFF) else Color.White,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleAction(
                icon = Icons.Outlined.Settings,
                contentDescription = "Settings",
                onClick = onOpenSettings,
            )
            GlassCircleAction(
                icon = Icons.Outlined.AutoAwesome,
                contentDescription = "Open AI Discipline Coach",
                highlighted = true,
                onClick = onOpenCoach,
            )
            GlassCircleAction(
                icon = Icons.Outlined.RestartAlt,
                contentDescription = "Reset data",
                onClick = onResetData,
            )
        }
    }
}

@Composable
private fun GlassCircleAction(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
                if (highlighted) Color(0x28FFFFFF) else Color(0x12FFFFFF),
                CircleShape,
            )
            .border(
                1.dp,
                if (highlighted) Color(0x4DFFFFFF) else Color(0x1FFFFFFF),
                CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (highlighted) Color.White else DawnGlassColors.TextMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun FloatingLiquidBottomNav(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navItems = remember {
        listOf(
            Triple(AppTab.TODAY, "Today", Icons.Outlined.Dashboard),
            Triple(AppTab.TIMETABLE, "Timetable", Icons.Outlined.Schedule),
            Triple(AppTab.ATTENDANCE, "Calendar", Icons.Outlined.CalendarMonth),
            Triple(AppTab.HUB, "Hub", Icons.Outlined.TaskAlt),
            Triple(AppTab.CLASSMATES, "Contact", Icons.Outlined.Group),
        )
    }
    val capsuleShape = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(26.dp, capsuleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(capsuleShape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(DawnGlassColors.ChromeFillTop, DawnGlassColors.ChromeFillBottom),
                ),
                shape = capsuleShape,
            )
            .border(liquidGlassBorder(strong = true), capsuleShape)
            .padding(6.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navItems.forEach { (tab, label, icon) ->
            val selected = selectedTab == tab
            val pillColor by animateColorAsState(
                targetValue = if (selected) DawnGlassColors.ActivePillFill else Color.Transparent,
                label = "navPillFill",
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) Color.White else DawnGlassColors.TextMuted,
                label = "navContentTint",
            )
            val itemShape = RoundedCornerShape(999.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(itemShape)
                    .background(pillColor, itemShape)
                    .then(
                        if (selected) {
                            Modifier.border(1.dp, DawnGlassColors.ActivePillBorder, itemShape)
                        } else {
                            Modifier
                        },
                    )
                    .semantics {
                        this.selected = selected
                        role = Role.Tab
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectTab(tab) },
                    )
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
