package com.hari.assistant.ui.screens

import android.content.Intent
import android.location.Location
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.model.ExpenseCategory
import com.hari.assistant.model.FoodHealthTag
import com.hari.assistant.model.FoodItem
import com.hari.assistant.model.JournalEntry
import com.hari.assistant.model.JournalMood
import com.hari.assistant.model.LocationZonePoint
import com.hari.assistant.model.MealSlot
import com.hari.assistant.model.NoteDevice
import com.hari.assistant.model.NoteSyncStatus
import com.hari.assistant.model.SharedNote
import com.hari.assistant.model.SubjectInfo
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.model.TaskPriority
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.model.TodoCategory
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.HubSubTab
import com.hari.assistant.ui.components.GlassDialog
import com.hari.assistant.ui.components.GlassSegmentedTabs
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.LocalDawnTopInset
import com.hari.assistant.ui.components.SectionCard
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.components.formatMinutesReadable
import com.hari.assistant.ui.theme.DawnGlassColors
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.rememberMarkdownState
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun ProductivityHubScreen(
    uiState: FollowUpUiState,
    onSelectSubTab: (HubSubTab) -> Unit,
    // Todos & Location
    onAddTodo: (String, String, TaskLocation, TodoCategory, TaskPriority, String?, String?, String?) -> Unit,
    onToggleTodo: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onToggleDailyHabit: (String) -> Unit,
    onAddDailyHabit: (String, String, TaskLocation) -> Unit,
    onDeleteDailyHabit: (String) -> Unit,
    onAddFoodCatalogItem: (String, Int, Int, String, FoodHealthTag, Boolean) -> Unit,
    onToggleFoodCommon: (String) -> Unit,
    onDeleteFoodCatalogItem: (String) -> Unit,
    onLogFoodItem: (FoodItem, MealSlot, Float) -> Unit,
    onToggleSkipMeal: (MealSlot) -> Unit,
    onDeleteFoodLog: (String) -> Unit,
    onAddExpense: (Double, String, ExpenseCategory, String, String, String) -> Unit,
    onAddIncome: (Double, String, String, String, String) -> Unit,
    onUpdateExpenseConfig: (Double?, Boolean?) -> Unit,
    onDeleteExpenseEntry: (String) -> Unit,
    onToggleWorkoutExercise: (String) -> Unit,
    onCompleteWorkoutSession: () -> Unit,
    onAddWorkoutExercise: (String, String, String, Boolean, Int) -> Unit,
    onDeleteWorkoutExercise: (String) -> Unit,
    onSelectLocation: (TaskLocation) -> Unit,
    onToggleGpsTracking: (Boolean) -> Unit,
    onTestLocationReminder: () -> Unit,
    onSaveZoneFromCurrentGps: (TaskLocation, Float) -> Unit,
    onSaveZoneManual: (TaskLocation, Double, Double, Float) -> Unit,
    onClearZone: (TaskLocation) -> Unit,
    onFetchWatchGps: () -> Unit,
    // Time
    onSelectTimerCategory: (TimeCategory, String, String?) -> Unit,
    onToggleTimerRunning: () -> Unit,
    onResetTimer: () -> Unit,
    onSaveTimerSession: () -> Unit,
    onAddManualTimeLog: (TimeCategory, String, Int, String?) -> Unit,
    // Syllabus
    onToggleSyllabusTopic: (String, String, String, Boolean) -> Unit,
    onAddSyllabusTopic: (String, String, String, String, Int) -> Unit,
    // Shared Notes
    onSaveSharedNote: (String?, String, String, String, Boolean) -> Unit,
    onTogglePinNote: (String) -> Unit,
    onDeleteSharedNote: (String) -> Unit,
    onUpdateSyncConfig: (String, String) -> Unit,
    onTestNotesServer: () -> Unit,
    onSyncNotesWithLaptop: () -> Unit,
    // Journal
    onSaveJournalEntry: (String?, String, String, JournalMood, String, String, String, String) -> Unit,
    onDeleteJournalEntry: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(LocalDawnTopInset.current))
        GlassSegmentedTabs(
            labels = HubSubTab.entries.map { it.label },
            selectedIndex = uiState.hubSubTab.ordinal,
            onSelect = { idx -> onSelectSubTab(HubSubTab.entries[idx]) },
        )

        when (uiState.hubSubTab) {
            HubSubTab.TODOS -> TodosAndLocationTab(
                uiState = uiState,
                onAddTodo = onAddTodo,
                onToggleTodo = onToggleTodo,
                onDeleteTodo = onDeleteTodo,
                onToggleDailyHabit = onToggleDailyHabit,
                onAddDailyHabit = onAddDailyHabit,
                onDeleteDailyHabit = onDeleteDailyHabit,
                onOpenWorkouts = { onSelectSubTab(HubSubTab.WORKOUTS) },
                onSelectLocation = onSelectLocation,
                onToggleGpsTracking = onToggleGpsTracking,
                onTestLocationReminder = onTestLocationReminder,
                onSaveZoneFromCurrentGps = onSaveZoneFromCurrentGps,
                onSaveZoneManual = onSaveZoneManual,
                onClearZone = onClearZone,
                onFetchWatchGps = onFetchWatchGps,
            )

            HubSubTab.WORKOUTS -> WorkoutsTab(
                uiState = uiState,
                onToggleExercise = onToggleWorkoutExercise,
                onCompleteWorkoutSession = onCompleteWorkoutSession,
                onAddExercise = onAddWorkoutExercise,
                onDeleteExercise = onDeleteWorkoutExercise,
            )

            HubSubTab.FOOD -> FoodTrackerTab(
                uiState = uiState,
                onAddFoodCatalogItem = onAddFoodCatalogItem,
                onToggleFoodCommon = onToggleFoodCommon,
                onDeleteFoodCatalogItem = onDeleteFoodCatalogItem,
                onLogFoodItem = onLogFoodItem,
                onToggleSkipMeal = onToggleSkipMeal,
                onDeleteFoodLog = onDeleteFoodLog,
            )

            HubSubTab.EXPENSES -> ExpenseManagerTab(
                uiState = uiState,
                onAddExpense = onAddExpense,
                onAddIncome = onAddIncome,
                onUpdateExpenseConfig = onUpdateExpenseConfig,
                onDeleteExpenseEntry = onDeleteExpenseEntry,
            )

            HubSubTab.TIME -> TimeManagementTab(
                uiState = uiState,
                onSelectTimerCategory = onSelectTimerCategory,
                onToggleTimerRunning = onToggleTimerRunning,
                onResetTimer = onResetTimer,
                onSaveTimerSession = onSaveTimerSession,
                onAddManualTimeLog = onAddManualTimeLog,
            )

            HubSubTab.SYLLABUS -> SyllabusTrackerTab(
                uiState = uiState,
                onToggleSyllabusTopic = onToggleSyllabusTopic,
                onAddSyllabusTopic = onAddSyllabusTopic,
            )

            HubSubTab.NOTES -> SharedNotesTab(
                uiState = uiState,
                onSaveSharedNote = onSaveSharedNote,
                onTogglePinNote = onTogglePinNote,
                onDeleteSharedNote = onDeleteSharedNote,
                onUpdateSyncConfig = onUpdateSyncConfig,
                onTestNotesServer = onTestNotesServer,
                onSyncNotesWithLaptop = onSyncNotesWithLaptop,
            )

            HubSubTab.JOURNAL -> JournalDiaryTab(
                uiState = uiState,
                onSaveJournalEntry = onSaveJournalEntry,
                onDeleteJournalEntry = onDeleteJournalEntry,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodosAndLocationTab(
    uiState: FollowUpUiState,
    onAddTodo: (String, String, TaskLocation, TodoCategory, TaskPriority, String?, String?, String?) -> Unit,
    onToggleTodo: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onToggleDailyHabit: (String) -> Unit,
    onAddDailyHabit: (String, String, TaskLocation) -> Unit,
    onDeleteDailyHabit: (String) -> Unit,
    onOpenWorkouts: () -> Unit,
    onSelectLocation: (TaskLocation) -> Unit,
    onToggleGpsTracking: (Boolean) -> Unit,
    onTestLocationReminder: () -> Unit,
    onSaveZoneFromCurrentGps: (TaskLocation, Float) -> Unit,
    onSaveZoneManual: (TaskLocation, Double, Double, Float) -> Unit,
    onClearZone: (TaskLocation) -> Unit,
    onFetchWatchGps: () -> Unit,
) {
    var filterLocation by remember { mutableStateOf<TaskLocation?>(null) }
    var filterCategory by remember { mutableStateOf<TodoCategory?>(null) }
    var showAddTodo by remember { mutableStateOf(false) }
    var showAddHabit by remember { mutableStateOf(false) }
    var showZoneSetup by remember { mutableStateOf(false) }
    var showWatchGuide by remember { mutableStateOf(false) }
    val todayIso = LocalDate.now().toString()
    var editingZone by remember { mutableStateOf<LocationZonePoint?>(null) }

    val activeZone = uiState.data.activeLocation
    val subjectMap = uiState.data.subjects.associateBy { it.id }
    val configuredCount = uiState.data.zonePoints.count { it.isConfigured && it.location != TaskLocation.BUS }
    val filteredTodos = uiState.data.todos.filter { todo ->
        (filterLocation == null || todo.location == filterLocation) &&
            (filterCategory == null || todo.category == filterCategory)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                SectionHeader(
                    title = "Location Tracker (${activeZone.reminderTitle})",
                    subtitle = if (uiState.isOnLeaveToday) {
                        "On leave today — location tracking is paused"
                    } else {
                        "$configuredCount/2 area coordinates saved (Home & College) • Time + Watch GPS aware"
                    },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("GPS", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = uiState.data.gpsAutoTrackingEnabled,
                                enabled = !uiState.isOnLeaveToday,
                                onCheckedChange = onToggleGpsTracking,
                            )
                        }
                    },
                )

                uiState.lastGpsReading?.let { gps ->
                    val speedText = gps.speedMps?.let { " • ${"%.1f".format(it * 3.6f)} km/h" } ?: ""
                    Text(
                        text = "Latest GPS (${gps.source}): ${"%.5f".format(gps.latitude)}, ${"%.5f".format(gps.longitude)}$speedText",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showZoneSetup = !showZoneSetup }) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showZoneSetup) "Hide Coords" else "Set Coords ($configuredCount/2)")
                    }
                    OutlinedButton(onClick = { showWatchGuide = !showWatchGuide }) {
                        Icon(Icons.Outlined.Watch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Smartwatch GPS")
                    }
                }

                if (showWatchGuide) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "How Smart Location & Smartwatch Export Works",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "• ${uiState.data.locationTimeWindows.homeEveningStart}–${uiState.data.locationTimeWindows.homeMorningEnd}: Inside Home coords → Home; Outside Home coords → Outside.\n" +
                                    "• ${uiState.data.locationTimeWindows.morningBusStart}–${uiState.data.locationTimeWindows.morningBusEnd} & ${uiState.data.locationTimeWindows.eveningBusStart}–${uiState.data.locationTimeWindows.eveningBusEnd}: Commute → Bus.\n" +
                                    "• ${uiState.data.locationTimeWindows.collegeStart}–${uiState.data.locationTimeWindows.collegeEnd}: Inside College coords → College.\n" +
                                    "• On Leave: Tracking paused automatically.\n" +
                                    "• Watch Export: POST ${uiState.data.laptopSyncEndpoint}/location with x-app-secret.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = onFetchWatchGps) {
                                Icon(Icons.Outlined.Watch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pull Watch GPS from Cloud")
                            }
                        }
                    }
                }

                if (showZoneSetup) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Save Home Area & College Campus coordinates (with radius covering your area).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            uiState.data.zonePoints.forEach { zone ->
                                val distMeters = if (zone.isConfigured && uiState.lastGpsReading != null) {
                                    val arr = FloatArray(1)
                                    Location.distanceBetween(
                                        uiState.lastGpsReading.latitude,
                                        uiState.lastGpsReading.longitude,
                                        zone.latitude,
                                        zone.longitude,
                                        arr,
                                    )
                                    arr[0].roundToInt()
                                } else {
                                    null
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = zone.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                            StatusPill(
                                                text = when {
                                                    zone.isConfigured -> "Saved"
                                                    zone.location == TaskLocation.BUS -> "Auto Time/Speed"
                                                    else -> "Not Set"
                                                },
                                                containerColor = if (zone.isConfigured) DawnGlassColors.MintGlass else DawnGlassColors.AmberGlass,
                                                contentColor = if (zone.isConfigured) DawnGlassColors.Mint else DawnGlassColors.Amber,
                                            )
                                        }
                                        Text(
                                            text = if (zone.isConfigured) {
                                                "${"%.5f".format(zone.latitude)}, ${"%.5f".format(zone.longitude)} • ${zone.radiusMeters.toInt()}m radius" +
                                                    (distMeters?.let { " • ${it}m away" } ?: "")
                                            } else if (zone.location == TaskLocation.BUS) {
                                                "Triggers in 08:00–09:00 & 16:30–19:00 or speed ≥ 18 km/h"
                                            } else {
                                                "No coordinates saved yet"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (zone.location != TaskLocation.BUS) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onSaveZoneFromCurrentGps(zone.location, zone.radiusMeters) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                ) {
                                                    Text("Use Current GPS", style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { editingZone = zone },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                ) {
                                                    Text("Manual", style = MaterialTheme.typography.labelSmall)
                                                }
                                                if (zone.isConfigured) {
                                                    TextButton(onClick = { onClearZone(zone.location) }) {
                                                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TaskLocation.HOME,
                        TaskLocation.OUTSIDE,
                        TaskLocation.BUS,
                        TaskLocation.COLLEGE,
                    ).forEach { loc ->
                        FilterChip(
                            selected = activeZone == loc,
                            onClick = { onSelectLocation(loc) },
                            label = { Text(loc.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val dueHere = uiState.data.todos.count { !it.isCompleted && it.location == activeZone }
                    Text(
                        text = "$dueHere pending reminder(s) for ${activeZone.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    TextButton(onClick = onTestLocationReminder) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Notify Now")
                    }
                }
            }
        }

        item {
            SectionCard {
                SectionHeader(
                    title = "Constant Daily To-Dos",
                    subtitle = "${uiState.data.dailyHabits.count { it.completedDateIso == todayIso }}/${uiState.data.dailyHabits.size} done today • Auto-resets daily",
                    trailing = {
                        OutlinedButton(onClick = { showAddHabit = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Constant")
                        }
                    },
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.data.dailyHabits.forEach { habit ->
                        val isDone = habit.completedDateIso == todayIso
                        Surface(
                            color = Color(0x12FFFFFF),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0x20FFFFFF)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleDailyHabit(habit.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isDone) DawnGlassColors.TextMuted else Color.White,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = habit.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        color = if (isDone) DawnGlassColors.TextMuted else Color.White,
                                    )
                                    if (habit.subtitle.isNotBlank()) {
                                        Text(
                                            text = habit.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DawnGlassColors.TextMuted,
                                        )
                                    }
                                    StatusPill(text = "Daily • ${habit.location.label}")
                                }
                                if (habit.linkedFeature == "WORKOUT") {
                                    TextButton(onClick = onOpenWorkouts) {
                                        Text("Open")
                                    }
                                }
                                IconButton(onClick = { onDeleteDailyHabit(habit.id) }) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete constant to-do",
                                        tint = DawnGlassColors.TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "To-Do List",
                subtitle = "${uiState.data.todos.count { !it.isCompleted }} pending",
                trailing = {
                    Button(onClick = { showAddTodo = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New To-Do")
                    }
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filterLocation == null,
                    onClick = { filterLocation = null },
                    label = { Text("All (${uiState.data.todos.size})") },
                )
                listOf(
                    TaskLocation.HOME,
                    TaskLocation.OUTSIDE,
                    TaskLocation.BUS,
                    TaskLocation.COLLEGE,
                    TaskLocation.ANYWHERE,
                ).forEach { loc ->
                    val count = uiState.data.todos.count { it.location == loc }
                    FilterChip(
                        selected = filterLocation == loc,
                        onClick = { filterLocation = loc },
                        label = { Text("${loc.label} ($count)") },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filterCategory == null,
                    onClick = { filterCategory = null },
                    label = { Text("All Categories") },
                )
                TodoCategory.entries.forEach { cat ->
                    val count = uiState.data.todos.count { it.category == cat }
                    FilterChip(
                        selected = filterCategory == cat,
                        onClick = { filterCategory = cat },
                        label = { Text("${cat.label} ($count)") },
                    )
                }
            }
        }

        items(filteredTodos, key = { it.id }) { todo ->
            val subj = todo.subjectId?.let { subjectMap[it] }
            val matchesActiveZone = !todo.isCompleted && todo.location == activeZone
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = if (matchesActiveZone) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) else null,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleTodo(todo.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (todo.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (todo.isCompleted) DawnGlassColors.TextMuted else Color.White,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = todo.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (todo.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurface,
                        )
                        if (todo.details.isNotBlank()) {
                            Text(
                                text = todo.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(
                                text = todo.location.label,
                                containerColor = if (matchesActiveZone) DawnGlassColors.ActivePillFill else Color(0x12FFFFFF),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                            StatusPill(
                                text = todo.category.label,
                                containerColor = DawnGlassColors.PurpleGlass,
                                contentColor = DawnGlassColors.Purple,
                            )
                            StatusPill(
                                text = todo.priority.label,
                                containerColor = when (todo.priority) {
                                    TaskPriority.HIGH -> DawnGlassColors.CoralGlass
                                    TaskPriority.MEDIUM -> DawnGlassColors.AmberGlass
                                    TaskPriority.LOW -> Color(0x12FFFFFF)
                                },
                                contentColor = when (todo.priority) {
                                    TaskPriority.HIGH -> DawnGlassColors.Coral
                                    TaskPriority.MEDIUM -> DawnGlassColors.Amber
                                    TaskPriority.LOW -> DawnGlassColors.TextMuted
                                },
                            )
                            if (subj != null) {
                                StatusPill(
                                    text = subj.shortName,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    IconButton(onClick = { onDeleteTodo(todo.id) }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete to-do",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }
    }

    if (showAddTodo) {
        AddTodoDialog(
            subjects = uiState.data.subjects,
            onDismiss = { showAddTodo = false },
            onConfirm = { title, details, loc, cat, priority, subjId, dueDate, dueTime ->
                onAddTodo(title, details, loc, cat, priority, subjId, dueDate, dueTime)
                showAddTodo = false
            },
        )
    }

    if (showAddHabit) {
        AddDailyHabitDialog(
            onDismiss = { showAddHabit = false },
            onConfirm = { title, subtitle, loc ->
                onAddDailyHabit(title, subtitle, loc)
                showAddHabit = false
            },
        )
    }

    editingZone?.let { zone ->
        ManualZoneDialog(
            zone = zone,
            onDismiss = { editingZone = null },
            onConfirm = { lat, lng, rad ->
                onSaveZoneManual(zone.location, lat, lng, rad)
                editingZone = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddDailyHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, TaskLocation) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var location by remember { mutableStateOf(TaskLocation.HOME) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Constant Daily To-Do") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Habit / To-Do Title") }, singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Note (optional)") }, singleLine = true)
                Text("Location Tag", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TaskLocation.HOME, TaskLocation.COLLEGE, TaskLocation.ANYWHERE).forEach { loc ->
                        FilterChip(
                            selected = location == loc,
                            onClick = { location = loc },
                            label = { Text(loc.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, subtitle, location) },
                enabled = title.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ManualZoneDialog(
    zone: LocationZonePoint,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double, Float) -> Unit,
) {
    var latText by remember { mutableStateOf(if (zone.isConfigured) zone.latitude.toString() else "") }
    var lngText by remember { mutableStateOf(if (zone.isConfigured) zone.longitude.toString() else "") }
    var radText by remember { mutableStateOf(zone.radiusMeters.toInt().toString()) }

    val lat = latText.toDoubleOrNull()
    val lng = lngText.toDoubleOrNull()
    val rad = radText.toFloatOrNull() ?: 300f

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set ${zone.name} Coordinates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Latitude (e.g. 11.4412)") })
                OutlinedTextField(value = lngText, onValueChange = { lngText = it }, label = { Text("Longitude (e.g. 78.1654)") })
                OutlinedTextField(value = radText, onValueChange = { radText = it }, label = { Text("Area Radius (meters)") })
            }
        },
        confirmButton = {
            Button(
                onClick = { if (lat != null && lng != null) onConfirm(lat, lng, rad) },
                enabled = lat != null && lng != null,
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeManagementTab(
    uiState: FollowUpUiState,
    onSelectTimerCategory: (TimeCategory, String, String?) -> Unit,
    onToggleTimerRunning: () -> Unit,
    onResetTimer: () -> Unit,
    onSaveTimerSession: () -> Unit,
    onAddManualTimeLog: (TimeCategory, String, Int, String?) -> Unit,
) {
    val todayStr = LocalDate.now().toString()
    val todayLogs = uiState.data.timeLogs.filter { it.dateIso == todayStr }
    val timer = uiState.data.activeTimer
    var showManualDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                SectionHeader(
                    title = "Live Time Tracker",
                    subtitle = "Track sleep, study, classes, commute & everything",
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = timer.category == cat,
                            onClick = { onSelectTimerCategory(cat, "${cat.label} Session", null) },
                            label = { Text(cat.label) },
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = DayOrderEngine.formatDurationHms(uiState.activeTimerElapsedSeconds),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(timer.category.colorHex),
                    )
                    Text(
                        text = timer.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onToggleTimerRunning) {
                            Icon(
                                imageVector = if (timer.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (timer.isRunning) "Pause" else "Start")
                        }
                        OutlinedButton(
                            onClick = onSaveTimerSession,
                            enabled = uiState.activeTimerElapsedSeconds > 0,
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log")
                        }
                        OutlinedButton(onClick = onResetTimer) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        item {
            SectionCard {
                SectionHeader(
                    title = "Today's Time Breakdown",
                    subtitle = "Total logged today: ${formatMinutesReadable(todayLogs.sumOf { it.durationMinutes })}",
                    trailing = {
                        OutlinedButton(onClick = { showManualDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Manual Log")
                        }
                    },
                )
                TimeCategory.entries.forEach { cat ->
                    val mins = todayLogs.filter { it.category == cat }.sumOf { it.durationMinutes }
                    val ratio = (mins.toFloat() / cat.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(cat.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = "${formatMinutesReadable(mins)} / ${formatMinutesReadable(cat.dailyGoalMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = Color(cat.colorHex),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Recent Activity Logs", subtitle = "${uiState.data.timeLogs.size} entries")
        }

        items(uiState.data.timeLogs.take(20), key = { it.id }) { entry ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .background(Color(entry.category.colorHex), RoundedCornerShape(999.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            text = "${entry.dateIso} • ${entry.category.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    }
                    Text(
                        text = formatMinutesReadable(entry.durationMinutes),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(entry.category.colorHex),
                    )
                }
            }
        }
    }

    if (showManualDialog) {
        AddManualTimeDialog(
            onDismiss = { showManualDialog = false },
            onConfirm = { cat, label, mins ->
                onAddManualTimeLog(cat, label, mins, null)
                showManualDialog = false
            },
        )
    }
}

@Composable
private fun SyllabusTrackerTab(
    uiState: FollowUpUiState,
    onToggleSyllabusTopic: (String, String, String, Boolean) -> Unit,
    onAddSyllabusTopic: (String, String, String, String, Int) -> Unit,
) {
    val subjectMap = uiState.data.subjects.associateBy { it.id }
    val totalTopics = uiState.data.syllabi.sumOf { s -> s.units.sumOf { u -> u.topics.size } }
    val collegeDone = uiState.data.syllabi.sumOf { s -> s.units.sumOf { u -> u.topics.count { it.isCollegeCompleted } } }
    val personalDone = uiState.data.syllabi.sumOf { s -> s.units.sumOf { u -> u.topics.count { it.isPersonalCompleted } } }

    var isCollegeTracker by remember { mutableStateOf(false) }
    val activeDone = if (isCollegeTracker) collegeDone else personalDone
    val overallPct = if (totalTopics == 0) 0f else (activeDone * 100f) / totalTopics

    var expandedCourseId by remember { mutableStateOf<String?>(null) }
    var expandedUnitId by remember { mutableStateOf<String?>(null) }
    var addTopicTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                SectionHeader(
                    title = if (isCollegeTracker) "College Completed Tracker" else "Personally Completed Tracker",
                    subtitle = "$activeDone of $totalTopics concepts (${"%.1f".format(overallPct)}%) • College $collegeDone • Personal $personalDone",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isCollegeTracker,
                        onClick = { isCollegeTracker = true },
                        label = { Text("College Completed") },
                    )
                    FilterChip(
                        selected = !isCollegeTracker,
                        onClick = { isCollegeTracker = false },
                        label = { Text("Personally Completed") },
                    )
                }
                LinearProgressIndicator(
                    progress = { (overallPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color.White,
                    trackColor = Color(0x1CFFFFFF),
                )
            }
        }

        // Level 1: List all Courses first
        items(uiState.data.syllabi, key = { it.subjectId }) { syllabus ->
            val subj = subjectMap[syllabus.subjectId]
            val courseName = syllabus.courseTitle.ifBlank { subj?.name ?: syllabus.subjectId }
            val subjTotal = syllabus.units.sumOf { it.topics.size }
            val subjDone = syllabus.units.sumOf { unit ->
                unit.topics.count { t -> if (isCollegeTracker) t.isCollegeCompleted else t.isPersonalCompleted }
            }
            val pct = if (subjTotal == 0) 0f else (subjDone * 100f) / subjTotal
            val isCourseExpanded = expandedCourseId == syllabus.subjectId

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedCourseId = if (isCourseExpanded) null else syllabus.subjectId
                                expandedUnitId = null
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = courseName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            val periodStr = if (syllabus.totalPeriods > 0) "${syllabus.totalPeriods} periods" else "Periods TBA (edit in Settings)"
                            Text(
                                text = if (subjTotal > 0) "$periodStr • $subjDone/$subjTotal (${"%.0f".format(pct)}%)" else "$periodStr • No units yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(subj?.colorHex ?: 0xFFA8C7FA),
                            )
                        }
                        Icon(
                            imageVector = if (isCourseExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (pct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Color(subj?.colorHex ?: 0xFFA8C7FA),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )

                    // Level 2: First dropdown = Units
                    if (isCourseExpanded) {
                        if (syllabus.units.isEmpty()) {
                            Text(
                                text = "No units added yet. Enter periods & syllabus in Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            syllabus.units.forEach { unit ->
                                val uDone = unit.topics.count { t ->
                                    if (isCollegeTracker) t.isCollegeCompleted else t.isPersonalCompleted
                                }
                                val isUnitExpanded = expandedUnitId == unit.id
                                val unitLabel = if (unit.title.isNotBlank()) {
                                    "Unit ${unit.unitNumber}: ${unit.title}"
                                } else {
                                    "Unit ${unit.unitNumber}"
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedUnitId = if (isUnitExpanded) null else unit.id
                                                },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "$unitLabel ($uDone/${unit.topics.size})",
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(
                                                onClick = { addTopicTarget = syllabus.subjectId to unit.id },
                                            ) {
                                                Text("+ Concept", style = MaterialTheme.typography.labelSmall)
                                            }
                                            Icon(
                                                imageVector = if (isUnitExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                contentDescription = null,
                                            )
                                        }

                                        // Level 3: Second dropdown = Concepts
                                        if (isUnitExpanded) {
                                            unit.topics.forEach { topic ->
                                                val checked = if (isCollegeTracker) topic.isCollegeCompleted else topic.isPersonalCompleted
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            onToggleSyllabusTopic(syllabus.subjectId, unit.id, topic.id, isCollegeTracker)
                                                        }
                                                        .padding(vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = {
                                                            onToggleSyllabusTopic(syllabus.subjectId, unit.id, topic.id, isCollegeTracker)
                                                        },
                                                    )
                                                    Text(
                                                        text = topic.title,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                                        ),
                                                        modifier = Modifier.weight(1f),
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
            }
        }
    }

    addTopicTarget?.let { (subjId, unitId) ->
        AddSyllabusTopicDialog(
            onDismiss = { addTopicTarget = null },
            onConfirm = { title, tag, mins ->
                onAddSyllabusTopic(subjId, unitId, title, tag, mins)
                addTopicTarget = null
            },
        )
    }
}

@Composable
private fun SharedNotesTab(
    uiState: FollowUpUiState,
    onSaveSharedNote: (String?, String, String, String, Boolean) -> Unit,
    onTogglePinNote: (String) -> Unit,
    onDeleteSharedNote: (String) -> Unit,
    onUpdateSyncConfig: (String, String) -> Unit,
    onTestNotesServer: () -> Unit,
    onSyncNotesWithLaptop: () -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var deviceFilter by remember { mutableStateOf<NoteDevice?>(null) }
    var editingNote by remember { mutableStateOf<SharedNote?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showEndpointField by remember { mutableStateOf(false) }

    val notes = uiState.data.sharedNotes
        .filter { note ->
            (deviceFilter == null || note.sourceDevice == deviceFilter) &&
                (searchQuery.isBlank() ||
                    note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true) ||
                    note.subjectTag.contains(searchQuery, ignoreCase = true))
        }
        .sortedByDescending { it.isPinned }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                SectionHeader(
                    title = "Cloud Sync & Shared Notes",
                    subtitle = uiState.data.lastSyncedLabel,
                    trailing = {
                        Button(onClick = onSyncNotesWithLaptop) {
                            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync All")
                        }
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${uiState.data.sharedNotes.count { it.syncStatus == NoteSyncStatus.PENDING_UPLOAD }} pending upload",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onTestNotesServer) {
                            Icon(Icons.Outlined.Wifi, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Test")
                        }
                        TextButton(onClick = { showEndpointField = !showEndpointField }) {
                            Text(if (showEndpointField) "Hide Config" else "Cloud Config")
                        }
                    }
                }
                if (showEndpointField) {
                    OutlinedTextField(
                        value = uiState.data.laptopSyncEndpoint,
                        onValueChange = { onUpdateSyncConfig(it, uiState.data.appSecret) },
                        label = { Text("Cloud / Render URL (e.g. https://dawn-backend.onrender.com)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = uiState.data.appSecret,
                        onValueChange = { onUpdateSyncConfig(uiState.data.laptopSyncEndpoint, it) },
                        label = { Text("App Secret (APP_SECRET)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Text(
                        text = "Deploy backend/ on Render with MONGODB_URI + APP_SECRET so Phone & Web stay synced 24/7 even when your laptop is off.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search notes or subjects") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Button(onClick = {
                    editingNote = null
                    showEditor = true
                }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Note")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = deviceFilter == null, onClick = { deviceFilter = null }, label = { Text("All") })
                FilterChip(
                    selected = deviceFilter == NoteDevice.LAPTOP,
                    onClick = { deviceFilter = NoteDevice.LAPTOP },
                    leadingIcon = { Icon(Icons.Outlined.Computer, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Web") },
                )
                FilterChip(
                    selected = deviceFilter == NoteDevice.PHONE,
                    onClick = { deviceFilter = NoteDevice.PHONE },
                    leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Phone") },
                )
            }
        }

        items(notes, key = { it.id }) { note ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = if (note.isPinned) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "${note.updatedAtLabel} • ${note.subjectTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        }
                        StatusPill(
                            text = note.syncStatus.label,
                            containerColor = if (note.syncStatus == NoteSyncStatus.SYNCED) DawnGlassColors.MintGlass else DawnGlassColors.AmberGlass,
                            contentColor = if (note.syncStatus == NoteSyncStatus.SYNCED) DawnGlassColors.Mint else DawnGlassColors.Amber,
                        )
                    }

                    val mdState = rememberMarkdownState(content = note.content)
                    Markdown(
                        markdownState = mdState,
                        colors = markdownColor(
                            text = MaterialTheme.colorScheme.onSurfaceVariant,
                            codeBackground = MaterialTheme.colorScheme.surfaceVariant,
                            inlineCodeBackground = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                        typography = markdownTypography(
                            text = MaterialTheme.typography.bodySmall,
                            paragraph = MaterialTheme.typography.bodySmall,
                        ),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(onClick = { onTogglePinNote(note.id) }) {
                            Icon(
                                Icons.Outlined.PushPin,
                                contentDescription = "Pin",
                                tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            )
                        }
                        IconButton(onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, note.title)
                                putExtra(Intent.EXTRA_TEXT, "# ${note.title}\n\n${note.content}")
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Note"))
                        }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share note")
                        }
                        IconButton(onClick = {
                            editingNote = note
                            showEditor = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { onDeleteSharedNote(note.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        SharedNoteEditorDialog(
            existing = editingNote,
            onDismiss = { showEditor = false },
            onConfirm = { title, content, tag, pinned ->
                onSaveSharedNote(editingNote?.id, title, content, tag, pinned)
                showEditor = false
            },
        )
    }
}

@Composable
private fun JournalDiaryTab(
    uiState: FollowUpUiState,
    onSaveJournalEntry: (String?, String, String, JournalMood, String, String, String, String) -> Unit,
    onDeleteJournalEntry: (String) -> Unit,
) {
    var selectedMoodFilter by remember { mutableStateOf<JournalMood?>(null) }
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = uiState.data.journalEntries.filter { entry ->
        selectedMoodFilter == null || entry.mood == selectedMoodFilter
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                SectionHeader(
                    title = "Journal & Daily Diary",
                    subtitle = "${uiState.data.journalEntries.size} reflections logged",
                    trailing = {
                        Button(onClick = {
                            editingEntry = null
                            showEditor = true
                        }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Write")
                        }
                    },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedMoodFilter == null,
                        onClick = { selectedMoodFilter = null },
                        label = { Text("All Moods") },
                    )
                    JournalMood.entries.forEach { mood ->
                        FilterChip(
                            selected = selectedMoodFilter == mood,
                            onClick = { selectedMoodFilter = mood },
                            label = { Text("${mood.emoji} ${mood.label}") },
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { entry ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.mood.emoji} ${entry.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "${entry.dateIso} • ${entry.mood.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                editingEntry = entry
                                showEditor = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit entry")
                            }
                            IconButton(onClick = { onDeleteJournalEntry(entry.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete entry")
                            }
                        }
                    }

                    if (entry.highlights.isNotBlank()) {
                        Text(
                            text = "Win: ${entry.highlights}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White,
                        )
                    }
                    if (entry.body.isNotBlank()) {
                        Text(
                            text = entry.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (entry.gratitude.isNotBlank()) {
                        Text(
                            text = "Grateful for: ${entry.gratitude}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                    if (entry.tomorrowFocus.isNotBlank()) {
                        Text(
                            text = "Tomorrow's Focus: ${entry.tomorrowFocus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        JournalEditorDialog(
            existing = editingEntry,
            onDismiss = { showEditor = false },
            onConfirm = { dateIso, title, mood, highlights, gratitude, focus, body ->
                onSaveJournalEntry(editingEntry?.id, dateIso, title, mood, highlights, gratitude, focus, body)
                showEditor = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTodoDialog(
    subjects: List<SubjectInfo>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, TaskLocation, TodoCategory, TaskPriority, String?, String?, String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var location by remember { mutableStateOf(TaskLocation.COLLEGE) }
    var category by remember { mutableStateOf(TodoCategory.ACADEMIC) }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var subjectId by remember { mutableStateOf<String?>(null) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Location-Aware To-Do") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task title") })
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Details (optional)") })

                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TodoCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }

                Text("Where should this remind you?", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TaskLocation.HOME,
                        TaskLocation.OUTSIDE,
                        TaskLocation.BUS,
                        TaskLocation.COLLEGE,
                        TaskLocation.ANYWHERE,
                    ).forEach { loc ->
                        FilterChip(
                            selected = location == loc,
                            onClick = { location = loc },
                            label = { Text(loc.label) },
                        )
                    }
                }

                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { pri ->
                        FilterChip(
                            selected = priority == pri,
                            onClick = { priority = pri },
                            label = { Text(pri.label) },
                        )
                    }
                }

                Text("Subject (optional)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { subj ->
                        FilterChip(
                            selected = subjectId == subj.id,
                            onClick = { subjectId = if (subjectId == subj.id) null else subj.id },
                            label = { Text(subj.shortName) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, details, location, category, priority, subjectId, null, null) },
                enabled = title.isNotBlank(),
            ) {
                Text("Add Task")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddManualTimeDialog(
    onDismiss: () -> Unit,
    onConfirm: (TimeCategory, String, Int) -> Unit,
) {
    var category by remember { mutableStateOf(TimeCategory.SLEEP) }
    var label by remember { mutableStateOf("Night Sleep") }
    var minsText by remember { mutableStateOf("450") }
    val mins = minsText.toIntOrNull() ?: 0

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Time Manually") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                label = cat.label
                            },
                            label = { Text(cat.label) },
                        )
                    }
                }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") })
                OutlinedTextField(value = minsText, onValueChange = { minsText = it }, label = { Text("Duration (minutes)") })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(category, label, mins) }, enabled = mins > 0) {
                Text("Save Log")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddSyllabusTopicDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var minsText by remember { mutableStateOf("45") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Concept") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Concept title") })
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Exam tag (optional)") })
                OutlinedTextField(value = minsText, onValueChange = { minsText = it }, label = { Text("Est. minutes") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, tag, minsText.toIntOrNull() ?: 45) },
                enabled = title.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SharedNoteEditorDialog(
    existing: SharedNote?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var tag by remember { mutableStateOf(existing?.subjectTag ?: "General") }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Shared Note" else "Edit Shared Note") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Subject / Tag") })
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Markdown content") },
                    minLines = 4,
                    maxLines = 8,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pin note")
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(title, content, tag, isPinned) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalEditorDialog(
    existing: JournalEntry?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, JournalMood, String, String, String, String) -> Unit,
) {
    var dateIso by remember { mutableStateOf(existing?.dateIso ?: LocalDate.now().toString()) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var mood by remember { mutableStateOf(existing?.mood ?: JournalMood.FOCUSED) }
    var highlights by remember { mutableStateOf(existing?.highlights ?: "") }
    var gratitude by remember { mutableStateOf(existing?.gratitude ?: "") }
    var focus by remember { mutableStateOf(existing?.tomorrowFocus ?: "") }
    var body by remember { mutableStateOf(existing?.body ?: "") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Write Journal Entry" else "Edit Journal Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Entry Title") })
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JournalMood.entries.forEach { m ->
                        FilterChip(
                            selected = mood == m,
                            onClick = { mood = m },
                            label = { Text("${m.emoji} ${m.label}") },
                        )
                    }
                }
                OutlinedTextField(value = highlights, onValueChange = { highlights = it }, label = { Text("Today's Win / Highlight") })
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Thoughts / Reflection") }, minLines = 3)
                OutlinedTextField(value = gratitude, onValueChange = { gratitude = it }, label = { Text("Grateful for") })
                OutlinedTextField(value = focus, onValueChange = { focus = it }, label = { Text("Tomorrow's #1 Focus") })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(dateIso, title, mood, highlights, gratitude, focus, body) }) {
                Text("Save Entry")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
