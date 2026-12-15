package com.hari.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.ExamPauseMode
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.model.WIDGET_ACTIVITY_OPTIONS
import com.hari.assistant.ui.AttendanceSubTab
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.LocalDawnTopInset
import com.hari.assistant.ui.components.SectionCard
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.components.formatMinutesReadable
import com.hari.assistant.ui.components.liquidGlassBorder
import com.hari.assistant.ui.theme.DawnGlassColors
import androidx.compose.ui.graphics.Brush
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayDashboardScreen(
    uiState: FollowUpUiState,
    onOpenTodayTimetable: () -> Unit,
    onPinWidget: () -> Unit,
    onSelectWidgetActivity: (TimeCategory) -> Unit,
    onSelectExamPauseMode: (ExamPauseMode) -> Unit,
    onMarkTodayCollegeLeave: () -> Unit,
    onMarkTodayUnannouncedLeave: () -> Unit,
    onMarkTodayPresent: () -> Unit,
    onSelectLocation: (TaskLocation) -> Unit,
    onToggleGpsTracking: (Boolean) -> Unit,
    onTestLocationReminder: () -> Unit,
    onOpenGpsSetup: () -> Unit,
    onToggleTodo: (String) -> Unit,
    onToggleDailyHabit: (String) -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenFood: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenAttendance: (AttendanceSubTab) -> Unit,
    onOpenExams: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenTimeTracker: () -> Unit,
    onOpenCoachWithSummary: () -> Unit,
) {
    val today = LocalDate.now()
    val classNow = uiState.classStatusNow
    val todaySchedule = classNow.todaySchedule
    val attendance = uiState.attendanceSummary
    val subjectMap = uiState.data.subjects.associateBy { it.id }

    val todayStr = today.toString()
    val todayLogs = uiState.data.timeLogs.filter { it.dateIso == todayStr }
    val sleepMinutesToday = todayLogs.filter { it.category == TimeCategory.SLEEP }.sumOf { it.durationMinutes }
    val studyMinutesToday = todayLogs.filter { it.category == TimeCategory.STUDY }.sumOf { it.durationMinutes }
    val todayFoodLogs = uiState.data.foodLogs.filter { it.dateIso == todayStr }
    val todayCalories = todayFoodLogs.filter { !it.isSkipped }.sumOf { it.calories }
    val todayHealthyCalories = todayFoodLogs.filter { !it.isSkipped && it.healthTag == com.hari.assistant.model.FoodHealthTag.HEALTHY }.sumOf { it.calories }
    val todaySkippedMeals = todayFoodLogs.count { it.isSkipped }
    val workoutDoneCount = uiState.data.workoutExercises.count { it.completedDateIso == todayStr }
    val workoutTotalCount = uiState.data.workoutExercises.size
    val habitsDoneCount = uiState.data.dailyHabits.count { it.completedDateIso == todayStr }
    val expenseSummary = com.hari.assistant.domain.ExpenseEngine.computeExpenseSummary(
        uiState.data.expenseEntries,
        todayStr.take(7),
        todayStr,
    )

    val totalTopics = uiState.data.syllabi.sumOf { s -> s.units.sumOf { u -> u.topics.size } }
    val personalDone = uiState.data.syllabi.sumOf { s -> s.units.sumOf { u -> u.topics.count { it.isPersonalCompleted } } }
    val collegeDone = uiState.data.syllabi.sumOf { s -> s.units.sumOf { u -> u.topics.count { it.isCollegeCompleted } } }
    val personalPct = if (totalTopics == 0) 0 else (personalDone * 100) / totalTopics
    val collegePct = if (totalTopics == 0) 0 else (collegeDone * 100) / totalTopics

    val activeZone = uiState.data.activeLocation
    val matchingLocationTodos = uiState.data.todos.filter {
        !it.isCompleted && (it.location == activeZone || it.location == TaskLocation.ANYWHERE)
    }
    val configuredPlaces = uiState.data.zonePoints.count { it.isConfigured && it.location != TaskLocation.BUS }

    val upcomingReminders = uiState.data.calendarNotes.filter { note ->
        note.hasReminder && runCatching {
            val d = LocalDate.parse(note.dateIso)
            val diff = ChronoUnit.DAYS.between(today, d)
            diff in 0L..14L
        }.getOrDefault(false)
    }.sortedBy { it.dateIso }

    val activeOpt = WIDGET_ACTIVITY_OPTIONS.firstOrNull { it.category == uiState.data.currentWidgetActivity }
        ?: WIDGET_ACTIVITY_OPTIONS[1]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = LocalDawnTopInset.current,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Hero Home Widget Preview + Current & Next Class OR Interactive Activity
        item {
            SectionCard(
                modifier = Modifier.clickable(onClick = onOpenTodayTimetable),
                elevated = true,
                cornerRadius = 26.dp,
            ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val badgeText = when (todaySchedule.status) {
                            DayScheduleStatus.ACTIVE -> "DAY ${todaySchedule.dayOrder} ORDER"
                            DayScheduleStatus.EXAM_PAUSED -> todaySchedule.examOnDay?.let {
                                "EXAM • ${it.examType.label}"
                            } ?: if (todaySchedule.gapDayInfo?.mode == ExamGapMode.COACHING_CLASS) {
                                "COACHING CLASS"
                            } else {
                                "DAY CYCLE PAUSED"
                            }
                            DayScheduleStatus.COLLEGE_LEAVE -> "COLLEGE LEAVE"
                            DayScheduleStatus.WEEKEND -> "SUNDAY OFF"
                        }
                        val (badgeBg, badgeFg, badgeDot) = when (todaySchedule.status) {
                            DayScheduleStatus.ACTIVE -> Triple(Color(0x1EFFFFFF), Color.White, DawnGlassColors.Mint)
                            DayScheduleStatus.EXAM_PAUSED -> Triple(DawnGlassColors.PurpleGlass, DawnGlassColors.Purple, DawnGlassColors.Purple)
                            DayScheduleStatus.COLLEGE_LEAVE -> Triple(DawnGlassColors.IceBlueGlass, DawnGlassColors.IceBlue, DawnGlassColors.IceBlue)
                            DayScheduleStatus.WEEKEND -> Triple(Color(0x14FFFFFF), DawnGlassColors.TextMuted, null)
                        }
                        StatusPill(
                            text = badgeText,
                            containerColor = badgeBg,
                            contentColor = badgeFg,
                            dotColor = badgeDot,
                        )
                        Text(
                            text = "Tap for Today's Timetable →",
                            style = MaterialTheme.typography.labelSmall,
                            color = DawnGlassColors.TextMuted,
                        )
                    }

                    val current = classNow.currentClass
                    if (current != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CURRENT CLASS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DawnGlassColors.Mint,
                                )
                                Text(
                                    text = current.subject.name,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${current.period.startTime}–${current.period.endTime}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(DawnGlassColors.MintGlass)
                                    .border(1.dp, DawnGlassColors.MintBorder, RoundedCornerShape(16.dp)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = DayOrderEngine.formatDurationHms(classNow.remainingSecondsInCurrent),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = DawnGlassColors.Mint,
                                    )
                                    Text(
                                        text = "till ends",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DawnGlassColors.Mint.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { classNow.currentProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = DawnGlassColors.Mint,
                            trackColor = Color(0x1AFFFFFF),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = classNow.statusHeadline,
                                style = MaterialTheme.typography.labelSmall,
                                color = DawnGlassColors.TextMuted,
                            )
                            Text(
                                text = "${activeOpt.emoji} Currently: ${activeOpt.label}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (todaySchedule.gapDayInfo?.mode == ExamGapMode.COACHING_CLASS) {
                                    "Coaching: ${todaySchedule.gapDayInfo.coachingSubjectName}"
                                } else {
                                    "Tap what you are doing right now:"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                WIDGET_ACTIVITY_OPTIONS.forEach { opt ->
                                    FilterChip(
                                        selected = uiState.data.currentWidgetActivity == opt.category,
                                        onClick = { onSelectWidgetActivity(opt.category) },
                                        label = { Text("${opt.emoji} ${opt.label}", style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }
                    }

                    // Next Class row
                    Surface(
                        color = Color(0x0EFFFFFF),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val next = classNow.nextClass
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WHAT'S MY NEXT CLASS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (next != null) {
                                    val dayHint = if (next.date == uiState.effectiveNow.toLocalDate()) {
                                        "Today • Day ${next.dayOrder}"
                                    } else {
                                        "${next.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} • Day ${next.dayOrder}"
                                    }
                                    Text(
                                        text = next.subject.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "$dayHint • ${next.period.startTime}–${next.period.endTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    )
                                } else {
                                    Text(
                                        text = "No upcoming classes scheduled",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (next != null) {
                                Text(
                                    text = "in ${DayOrderEngine.formatDurationHms(classNow.secondsUntilNext)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onPinWidget,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pin Home Widget", style = MaterialTheme.typography.labelMedium)
                    }
            }
        }

        if (upcomingReminders.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader(
                        title = "Upcoming Personal Events",
                        subtitle = "Marked on your calendar so you won't forget",
                        trailing = {
                            TextButton(onClick = { onOpenAttendance(AttendanceSubTab.CALENDAR) }) {
                                Text("Calendar →")
                            }
                        },
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        upcomingReminders.take(4).forEach { note ->
                            val diff = ChronoUnit.DAYS.between(today, LocalDate.parse(note.dateIso))
                            val whenText = when (diff) {
                                0L -> "Today"
                                1L -> "Tomorrow"
                                else -> "In ${diff}d"
                            }
                            StatusPill(
                                text = "${note.category.emoji} $whenText: ${note.title}",
                                containerColor = DawnGlassColors.AmberGlass,
                                contentColor = DawnGlassColors.Amber,
                            )
                        }
                    }
                }
            }
        }

        // 2. Upcoming Day-th Order Rotation Strip
        item {
            SectionCard {
                SectionHeader(
                    title = "Upcoming Day-th Order Rotation",
                    subtitle = "6-Day Cycle (Mon–Sat working) • College leaves rotate • Exams & coaching shown",
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.upcomingRotation) { dayInfo ->
                        val isToday = dayInfo.date == today
                        val (chipBg, mainLabel, subLabel) = when (dayInfo.status) {
                            DayScheduleStatus.ACTIVE -> Triple(
                                if (isToday) DawnGlassColors.ActivePillFill else Color(0x10FFFFFF),
                                "D${dayInfo.dayOrder}",
                                "Order ${dayInfo.dayOrder}",
                            )
                            DayScheduleStatus.COLLEGE_LEAVE -> Triple(
                                DawnGlassColors.IceBlueGlass,
                                "Leave",
                                dayInfo.rotatedSlotOrder?.let { "D$it ↻" } ?: "Rotated",
                            )
                            DayScheduleStatus.EXAM_PAUSED -> {
                                val ex = dayInfo.examOnDay
                                val gap = dayInfo.gapDayInfo
                                when {
                                    ex != null -> Triple(
                                        DawnGlassColors.PurpleGlass,
                                        ex.customSubjectName.ifBlank { subjectMap[ex.subjectId]?.shortName ?: "Exam" },
                                        ex.examType.label,
                                    )
                                    gap?.mode == ExamGapMode.COACHING_CLASS -> Triple(
                                        DawnGlassColors.IceBlueGlass,
                                        subjectMap[gap.coachingSubjectId]?.shortName ?: "Coach",
                                        "Coaching",
                                    )
                                    else -> Triple(DawnGlassColors.PurpleGlass, "Pause", "Exam Gap")
                                }
                            }
                            DayScheduleStatus.WEEKEND -> Triple(
                                Color(0x08FFFFFF),
                                "Off",
                                "Sun",
                            )
                        }
                        Surface(
                            color = chipBg,
                            shape = RoundedCornerShape(16.dp),
                            border = if (isToday) {
                                BorderStroke(1.dp, DawnGlassColors.ActivePillBorder)
                            } else {
                                BorderStroke(1.dp, Color(0x1AFFFFFF))
                            },
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(78.dp)
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (isToday) "TODAY" else dayInfo.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                )
                                Text(
                                    text = "${dayInfo.date.dayOfMonth}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = mainLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = subLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Location-Aware Reminders
        item {
            SectionCard {
                SectionHeader(
                    title = "Location Reminders (${activeZone.reminderTitle})",
                    subtitle = when {
                        uiState.isOnLeaveToday -> "On leave today — location tracking paused"
                        configuredPlaces == 0 -> "Set Home & College coordinates in Hub → To-Do & GPS (or push from Watch)"
                        uiState.data.gpsAutoTrackingEnabled -> "$configuredPlaces coordinate zone(s) saved • GPS active"
                        else -> "$configuredPlaces coordinate zone(s) saved • tap a zone or enable GPS"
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        TaskLocation.HOME to Icons.Outlined.Home,
                        TaskLocation.OUTSIDE to Icons.Outlined.Explore,
                        TaskLocation.BUS to Icons.Outlined.DirectionsBus,
                        TaskLocation.COLLEGE to Icons.Outlined.School,
                    ).forEach { (loc, icon) ->
                        FilterChip(
                            selected = activeZone == loc,
                            onClick = { onSelectLocation(loc) },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(loc.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }

                if (matchingLocationTodos.isEmpty()) {
                    Text(
                        text = "No pending tasks tagged for ${activeZone.label}. Add one in Hub → To-Do.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingLocationTodos.take(4).forEach { todo ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleTodo(todo.id) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (todo.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = todo.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (todo.details.isNotBlank()) {
                                            Text(
                                                text = todo.details,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    StatusPill(
                                        text = todo.location.label,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onOpenGpsSetup) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (configuredPlaces == 0) "Set Home / College Coords" else "GPS & Watch Setup")
                    }
                    TextButton(onClick = onTestLocationReminder) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Notify Now")
                    }
                }
            }
        }

        // Constant Daily To-Dos (Habits)
        if (uiState.data.dailyHabits.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader(
                        title = "Constant Daily To-Dos",
                        subtitle = "$habitsDoneCount / ${uiState.data.dailyHabits.size} completed today • Auto-resets daily",
                        trailing = {
                            TextButton(onClick = onOpenGpsSetup) {
                                Text("Manage →")
                            }
                        },
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        uiState.data.dailyHabits.forEach { habit ->
                            val isDone = habit.completedDateIso == todayStr
                            Surface(
                                color = Color(0x12FFFFFF),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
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
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isDone) DawnGlassColors.TextMuted else Color.White,
                                        )
                                        if (habit.subtitle.isNotBlank()) {
                                            Text(
                                                text = habit.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DawnGlassColors.TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (habit.linkedFeature == "WORKOUT") {
                                        TextButton(onClick = onOpenWorkouts) {
                                            Text("Open")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Quick Exam Pause & Today's Leave Actions
        item {
            SectionCard {
                SectionHeader(
                    title = "Cycle & Today's Leave",
                    subtitle = "Pause Day-Order during CIA/Semester or log leave (pauses GPS)",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExamPauseMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.data.config.examPauseMode == mode,
                            onClick = { onSelectExamPauseMode(mode) },
                            leadingIcon = if (mode != ExamPauseMode.NONE) {
                                { Icon(Icons.Outlined.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = {
                                Text(
                                    when (mode) {
                                        ExamPauseMode.NONE -> "Regular Cycle"
                                        ExamPauseMode.CIA -> "CIA Ongoing (Pause)"
                                        ExamPauseMode.SEMESTER -> "Semester (Pause)"
                                    },
                                )
                            },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onMarkTodayPresent) {
                        Text("Working Day", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = onMarkTodayCollegeLeave) {
                        Icon(Icons.Outlined.EventBusy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("College Leave (Rotate)", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = onMarkTodayUnannouncedLeave) {
                        Text("Personal Leave", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 5. Key Metrics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenAttendance(AttendanceSubTab.TRACKER) },
                    title = "Attendance",
                    value = "${"%.0f".format(attendance.overallPercent)}%",
                    subtext = "Manual entry (Settings)",
                    accent = Color.White,
                )
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenExams),
                    title = "Next Exam",
                    value = uiState.nextExamCountdown?.let {
                        DayOrderEngine.formatDurationHms(it.remainingSeconds)
                    } ?: "None",
                    subtext = uiState.nextExamCountdown?.let {
                        val label = it.exam.customSubjectName.ifBlank { it.subject?.shortName ?: "" }
                        "${it.exam.examType.label} • $label"
                    } ?: "All clear",
                    accent = Color.White,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenSyllabus),
                    title = "Syllabus",
                    value = "$personalPct%",
                    subtext = "Personal $personalPct% • College $collegePct%",
                    accent = Color.White,
                )
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenTimeTracker),
                    title = "Tracked Today",
                    value = formatMinutesReadable(sleepMinutesToday + studyMinutesToday),
                    subtext = "Sleep ${formatMinutesReadable(sleepMinutesToday)} • Study ${formatMinutesReadable(studyMinutesToday)}",
                    accent = Color.White,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenFood),
                    title = "Today's Food",
                    value = "$todayCalories kcal",
                    subtext = "Healthy $todayHealthyCalories kcal • $todaySkippedMeals skipped",
                    accent = Color.White,
                )
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenWorkouts),
                    title = "Home Workouts",
                    value = "$workoutDoneCount/$workoutTotalCount",
                    subtext = if (workoutDoneCount == workoutTotalCount && workoutTotalCount > 0) "Completed today ✓" else "Tap to start routine",
                    accent = Color.White,
                )
            }
        }

        item {
            MetricTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenExpenses),
                title = "Money & Expenses (Dad: ${com.hari.assistant.domain.ExpenseEngine.formatRupees(expenseSummary.dadAllowanceThisMonth)}/mo)",
                value = "Have ${com.hari.assistant.domain.ExpenseEngine.formatRupees(expenseSummary.availableBalance)}",
                subtext = "Spent ${todayStr.take(7)}: ${com.hari.assistant.domain.ExpenseEngine.formatRupees(expenseSummary.monthSpent)} • Today: ${com.hari.assistant.domain.ExpenseEngine.formatRupees(expenseSummary.todaySpent)}",
                accent = if (expenseSummary.availableBalance >= 0.0) DawnGlassColors.Mint else DawnGlassColors.Coral,
            )
        }

        // 6. AI Discipline Coach Bridge
        item {
            SectionCard(
                modifier = Modifier.clickable(onClick = onOpenCoachWithSummary),
                elevated = true,
                cornerRadius = 22.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF07090D),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Check in with Discipline Coach",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Send today's schedule, pending tasks & exam countdown to Gemini Coach",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtext: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(DawnGlassColors.GlassFillTop, DawnGlassColors.GlassFillBottom),
                ),
                shape = shape,
            )
            .border(liquidGlassBorder(), shape),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
