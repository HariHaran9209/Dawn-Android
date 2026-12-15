package com.hari.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ScheduleSend
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.model.CalendarEventCategory
import com.hari.assistant.model.CalendarNote
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.LeaveType
import com.hari.assistant.ui.AttendanceSubTab
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.components.GlassDialog
import com.hari.assistant.ui.components.GlassSegmentedTabs
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.LocalDawnTopInset
import com.hari.assistant.ui.components.SectionCard
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.theme.DawnGlassColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun AttendanceScreen(
    uiState: FollowUpUiState,
    onSelectSubTab: (AttendanceSubTab) -> Unit,
    onMarkCollegeLeave: (LocalDate, String) -> Unit,
    onMarkUnannouncedLeave: (LocalDate, String) -> Unit,
    onMarkUpcomingLeave: (LocalDate, String) -> Unit,
    onMarkAllPresent: (LocalDate) -> Unit,
    onToggleExamPausedDay: (LocalDate, Boolean, String) -> Unit,
    onSaveCalendarNote: (String?, String, String, String, String, CalendarEventCategory, Boolean) -> Unit,
    onDeleteCalendarNote: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(LocalDawnTopInset.current))
        GlassSegmentedTabs(
            labels = AttendanceSubTab.entries.map { it.label },
            selectedIndex = uiState.attendanceSubTab.ordinal,
            onSelect = { idx -> onSelectSubTab(AttendanceSubTab.entries[idx]) },
        )

        when (uiState.attendanceSubTab) {
            AttendanceSubTab.TRACKER -> AttendanceTrackerContent(
                uiState = uiState,
                onMarkCollegeLeave = onMarkCollegeLeave,
                onMarkUnannouncedLeave = onMarkUnannouncedLeave,
                onMarkUpcomingLeave = onMarkUpcomingLeave,
            )

            AttendanceSubTab.CALENDAR -> AttendanceCalendarContent(
                uiState = uiState,
                onMarkCollegeLeave = onMarkCollegeLeave,
                onMarkUnannouncedLeave = onMarkUnannouncedLeave,
                onMarkUpcomingLeave = onMarkUpcomingLeave,
                onMarkAllPresent = onMarkAllPresent,
                onToggleExamPausedDay = onToggleExamPausedDay,
                onSaveCalendarNote = onSaveCalendarNote,
                onDeleteCalendarNote = onDeleteCalendarNote,
            )
        }
    }
}

@Composable
private fun AttendanceTrackerContent(
    uiState: FollowUpUiState,
    onMarkCollegeLeave: (LocalDate, String) -> Unit,
    onMarkUnannouncedLeave: (LocalDate, String) -> Unit,
    onMarkUpcomingLeave: (LocalDate, String) -> Unit,
) {
    val summary = uiState.attendanceSummary
    var activeLeaveDialog by remember { mutableStateOf<LeaveType?>(null) }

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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "ATTENDANCE PERCENTAGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${"%.1f".format(summary.overallPercent)}%",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "Manual mode (defaults to 100%). Enter your official % in Settings whenever released.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                LinearProgressIndicator(
                    progress = { (summary.overallPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color.White,
                    trackColor = Color(0x1CFFFFFF),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        text = "${summary.collegeLeaveCount} College Leave",
                        containerColor = DawnGlassColors.IceBlueGlass,
                        contentColor = DawnGlassColors.IceBlue,
                    )
                    StatusPill(
                        text = "${summary.unannouncedLeaveCount} Personal Leave",
                        containerColor = DawnGlassColors.CoralGlass,
                        contentColor = DawnGlassColors.Coral,
                    )
                    StatusPill(
                        text = "${summary.upcomingLeaveCount} Upcoming",
                        containerColor = DawnGlassColors.AmberGlass,
                        contentColor = DawnGlassColors.Amber,
                    )
                }
            }
        }

        item {
            SectionCard {
                SectionHeader(
                    title = "Log Leave",
                    subtitle = "College leaves rotate Day-Order • Any leave pauses GPS tracking for that day",
                )
                LeaveOptionRow(
                    title = "1. College Leave (Rotates Day Cycle)",
                    subtitle = "Declared holiday / college off — rotates the Day-Order cycle & pauses GPS.",
                    icon = Icons.Outlined.EventBusy,
                    accent = Color.White,
                    onClick = { activeLeaveDialog = LeaveType.COLLEGE_LEAVE },
                )
                LeaveOptionRow(
                    title = "2. Personal Leave (Past & Present)",
                    subtitle = "Log today or a past absence — pauses location tracking.",
                    icon = Icons.Outlined.WarningAmber,
                    accent = Color.White,
                    onClick = { activeLeaveDialog = LeaveType.UNANNOUNCED_LEAVE },
                )
                LeaveOptionRow(
                    title = "3. Upcoming Leave (In Prior)",
                    subtitle = "Schedule a future leave in advance.",
                    icon = Icons.AutoMirrored.Outlined.ScheduleSend,
                    accent = Color.White,
                    onClick = { activeLeaveDialog = LeaveType.UPCOMING_LEAVE },
                )
            }
        }
    }

    activeLeaveDialog?.let { leaveType ->
        QuickLeaveDialog(
            leaveType = leaveType,
            onDismiss = { activeLeaveDialog = null },
            onConfirm = { date, note ->
                when (leaveType) {
                    LeaveType.COLLEGE_LEAVE -> onMarkCollegeLeave(date, note)
                    LeaveType.UNANNOUNCED_LEAVE -> onMarkUnannouncedLeave(date, note)
                    LeaveType.UPCOMING_LEAVE -> onMarkUpcomingLeave(date, note)
                }
                activeLeaveDialog = null
            },
        )
    }
}

@Composable
private fun LeaveOptionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendanceCalendarContent(
    uiState: FollowUpUiState,
    onMarkCollegeLeave: (LocalDate, String) -> Unit,
    onMarkUnannouncedLeave: (LocalDate, String) -> Unit,
    onMarkUpcomingLeave: (LocalDate, String) -> Unit,
    onMarkAllPresent: (LocalDate) -> Unit,
    onToggleExamPausedDay: (LocalDate, Boolean, String) -> Unit,
    onSaveCalendarNote: (String?, String, String, String, String, CalendarEventCategory, Boolean) -> Unit,
    onDeleteCalendarNote: (String) -> Unit,
) {
    val today = LocalDate.now()
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<CalendarNote?>(null) }

    val firstOfMonth = currentMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1)
    val totalDays = currentMonth.lengthOfMonth()
    val cells: List<LocalDate?> = buildList {
        repeat(leadingBlanks) { add(null) }
        for (day in 1..totalDays) add(currentMonth.atDay(day))
        while (size % 7 != 0) add(null)
    }

    val selectedSchedule = DayOrderEngine.resolveDaySchedule(uiState.data, selectedDate, today)
    val selectedRecord = uiState.data.attendanceRecords[selectedDate.toString()]
    val subjectMap = uiState.data.subjects.associateBy { it.id }
    val selectedDayNotes = uiState.data.calendarNotes.filter { it.dateIso == selectedDate.toString() }
    val upcomingNotes = uiState.data.calendarNotes
        .filter { runCatching { !LocalDate.parse(it.dateIso).isBefore(today) }.getOrDefault(false) }
        .sortedBy { it.dateIso }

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
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentMonth.year}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dayName ->
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }

                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        week.forEach { cellDate ->
                            if (cellDate == null) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(0.9f))
                            } else {
                                val schedule = DayOrderEngine.resolveDaySchedule(uiState.data, cellDate, today)
                                val record = uiState.data.attendanceRecords[cellDate.toString()]
                                val dayNotes = uiState.data.calendarNotes.filter { it.dateIso == cellDate.toString() }
                                val isSelected = cellDate == selectedDate
                                val isToday = cellDate == today

                                val orderLabel = when (schedule.status) {
                                    DayScheduleStatus.ACTIVE -> "D${schedule.dayOrder}"
                                    DayScheduleStatus.COLLEGE_LEAVE -> "CL"
                                    DayScheduleStatus.EXAM_PAUSED -> schedule.examOnDay?.let {
                                        subjectMap[it.subjectId]?.shortName?.take(4) ?: "EX"
                                    } ?: if (schedule.gapDayInfo?.mode == ExamGapMode.COACHING_CLASS) "CC" else "EX"
                                    DayScheduleStatus.WEEKEND -> ""
                                }

                                val dotColor = when {
                                    schedule.status == DayScheduleStatus.EXAM_PAUSED -> Color(0xFFCE93D8)
                                    record?.leaveType == LeaveType.COLLEGE_LEAVE -> Color(0xFF7AA7FF)
                                    record?.leaveType == LeaveType.UNANNOUNCED_LEAVE -> Color(0xFFFF7A90)
                                    record?.leaveType == LeaveType.UPCOMING_LEAVE -> Color(0xFFFFB86C)
                                    else -> Color.Transparent
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.84f)
                                        .clickable { selectedDate = cellDate },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        isToday -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> Color.Transparent
                                    },
                                    border = if (isToday && !isSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                    } else null,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${cellDate.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (schedule.status == DayScheduleStatus.WEEKEND) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                        if (orderLabel.isNotEmpty()) {
                                            Text(
                                                text = orderLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor),
                                            )
                                            if (dayNotes.isNotEmpty()) {
                                                Text(
                                                    text = dayNotes.first().category.emoji,
                                                    fontSize = 9.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LegendDot("College Leave", Color(0xFF7AA7FF))
                    LegendDot("Personal Leave", Color(0xFFFF7A90))
                    LegendDot("Upcoming", Color(0xFFFFB86C))
                    LegendDot("Exam / Coaching", Color(0xFFCE93D8))
                    Text("⭐ Personal Note", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Day Inspector + Personal Notes
        item {
            SectionCard {
                SectionHeader(
                    title = "$selectedDate • ${selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}",
                    subtitle = when (selectedSchedule.status) {
                        DayScheduleStatus.ACTIVE -> "Day ${selectedSchedule.dayOrder} Order"
                        DayScheduleStatus.COLLEGE_LEAVE -> "College Leave (Day ${selectedSchedule.rotatedSlotOrder ?: ""} rotated)"
                        DayScheduleStatus.EXAM_PAUSED -> selectedSchedule.examPauseReason ?: "Exam"
                        DayScheduleStatus.WEEKEND -> "Sunday Off"
                    },
                    trailing = {
                        OutlinedButton(onClick = {
                            editingNote = null
                            showNoteDialog = true
                        }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Day")
                        }
                    },
                )

                selectedSchedule.examOnDay?.let { ex ->
                    Surface(
                        color = DawnGlassColors.PurpleGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, DawnGlassColors.PurpleBorder),
                    ) {
                        val subjName = ex.customSubjectName.ifBlank { subjectMap[ex.subjectId]?.name ?: ex.subjectId }
                        Text(
                            text = "${ex.examType.label}: $subjName • ${ex.startTime}–${ex.endTime}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = DawnGlassColors.Purple,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Personal Notes & Markers (${selectedDayNotes.size})",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        if (selectedDayNotes.isEmpty()) {
                            Text(
                                text = "No personal events marked on this day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        } else {
                            selectedDayNotes.forEach { note ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(34.dp)
                                                .background(Color(note.category.colorHex), RoundedCornerShape(999.dp)),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${note.category.emoji} ${note.title}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                            val sub = listOfNotNull(
                                                note.time.takeIf { it.isNotBlank() },
                                                note.details.takeIf { it.isNotBlank() },
                                            ).joinToString(" • ")
                                            if (sub.isNotBlank()) {
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                )
                                            }
                                        }
                                        IconButton(onClick = {
                                            editingNote = note
                                            showNoteDialog = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit note", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteCalendarNote(note.id) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete note", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedRecord?.note?.isNotBlank() == true) {
                    StatusPill(
                        text = "${selectedRecord.leaveType?.title ?: "Note"}: ${selectedRecord.note}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { onMarkAllPresent(selectedDate) }) {
                        Icon(Icons.Outlined.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear Leave")
                    }
                    OutlinedButton(onClick = { onMarkCollegeLeave(selectedDate, "College Leave") }) {
                        Text("College Leave ↻")
                    }
                    if (!selectedDate.isAfter(today)) {
                        OutlinedButton(onClick = { onMarkUnannouncedLeave(selectedDate, "Personal Leave") }) {
                            Text("Personal Leave")
                        }
                    } else {
                        OutlinedButton(onClick = { onMarkUpcomingLeave(selectedDate, "Upcoming Leave (In Prior)") }) {
                            Text("Upcoming Leave")
                        }
                    }
                    val isPausedDay = selectedRecord?.isExamPausedDay == true
                    OutlinedButton(onClick = { onToggleExamPausedDay(selectedDate, !isPausedDay, "CIA / Semester Exam") }) {
                        Icon(Icons.Outlined.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPausedDay) "Unpause Exam Day" else "Exam Pause Day")
                    }
                }
            }
        }

        // Upcoming Personal Reminders strip
        item {
            SectionCard {
                SectionHeader(
                    title = "Upcoming Personal Events & Reminders",
                    subtitle = "Marked dates across your calendar",
                )
                if (upcomingNotes.isEmpty()) {
                    Text(
                        text = "No upcoming personal events marked yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                } else {
                    upcomingNotes.forEach { note ->
                        val noteDate = LocalDate.parse(note.dateIso)
                        val daysAway = ChronoUnit.DAYS.between(today, noteDate)
                        val awayLabel = when (daysAway) {
                            0L -> "Today"
                            1L -> "Tomorrow"
                            else -> "In ${daysAway}d"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDate = noteDate },
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                StatusPill(
                                    text = awayLabel,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${note.category.emoji} ${note.title}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        text = "${note.dateIso}${if (note.time.isNotBlank()) " • ${note.time}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        CalendarNoteDialog(
            existing = editingNote,
            defaultDateIso = selectedDate.toString(),
            onDismiss = { showNoteDialog = false },
            onConfirm = { dateIso, title, details, time, category, hasReminder ->
                onSaveCalendarNote(editingNote?.id, dateIso, title, details, time, category, hasReminder)
                showNoteDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarNoteDialog(
    existing: CalendarNote?,
    defaultDateIso: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, CalendarEventCategory, Boolean) -> Unit,
) {
    var dateIso by remember { mutableStateOf(existing?.dateIso ?: defaultDateIso) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var details by remember { mutableStateOf(existing?.details ?: "") }
    var time by remember { mutableStateOf(existing?.time ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: CalendarEventCategory.PERSONAL) }
    var hasReminder by remember { mutableStateOf(existing?.hasReminder ?: true) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Mark Day & Add Note" else "Edit Calendar Note") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") })
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event / Reminder title") },
                )
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (optional, e.g. 18:30)") })
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Details / Notes") },
                    minLines = 2,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarEventCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text("${cat.emoji} ${cat.label}") },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Show on Today dashboard", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = hasReminder, onCheckedChange = { hasReminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(dateIso, title, details, time, category, hasReminder) },
                enabled = title.isNotBlank() && dateIso.isNotBlank(),
            ) {
                Text("Save Note")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun QuickLeaveDialog(
    leaveType: LeaveType,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, String) -> Unit,
) {
    val today = LocalDate.now()
    val defaultDate = when (leaveType) {
        LeaveType.COLLEGE_LEAVE -> today
        LeaveType.UNANNOUNCED_LEAVE -> today
        LeaveType.UPCOMING_LEAVE -> today.plusDays(1)
    }
    var dateIso by remember { mutableStateOf(defaultDate.toString()) }
    var note by remember { mutableStateOf("") }

    val parsedDate = runCatching { LocalDate.parse(dateIso.trim()) }.getOrNull()
    val isValidDate = parsedDate != null && when (leaveType) {
        LeaveType.COLLEGE_LEAVE -> true
        LeaveType.UNANNOUNCED_LEAVE -> !parsedDate.isAfter(today)
        LeaveType.UPCOMING_LEAVE -> parsedDate.isAfter(today)
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(leaveType.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = leaveType.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (leaveType) {
                        LeaveType.COLLEGE_LEAVE -> {
                            FilterChip(selected = dateIso == today.toString(), onClick = { dateIso = today.toString() }, label = { Text("Today") })
                            FilterChip(selected = dateIso == today.plusDays(1).toString(), onClick = { dateIso = today.plusDays(1).toString() }, label = { Text("Tomorrow") })
                        }
                        LeaveType.UNANNOUNCED_LEAVE -> {
                            FilterChip(selected = dateIso == today.toString(), onClick = { dateIso = today.toString() }, label = { Text("Today") })
                            FilterChip(selected = dateIso == today.minusDays(1).toString(), onClick = { dateIso = today.minusDays(1).toString() }, label = { Text("Yesterday") })
                        }
                        LeaveType.UPCOMING_LEAVE -> {
                            FilterChip(selected = dateIso == today.plusDays(1).toString(), onClick = { dateIso = today.plusDays(1).toString() }, label = { Text("Tomorrow") })
                            FilterChip(selected = dateIso == today.plusDays(3).toString(), onClick = { dateIso = today.plusDays(3).toString() }, label = { Text("+3 Days") })
                        }
                    }
                }
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    isError = !isValidDate,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reason / Note") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedDate?.let { onConfirm(it, note) } },
                enabled = isValidDate,
            ) {
                Text("Confirm")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
