package com.hari.assistant.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hari.assistant.data.ExamOcrHelper
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.domain.ExamTimetableParser
import com.hari.assistant.domain.ParsedExamDraft
import com.hari.assistant.model.ClassPeriod
import com.hari.assistant.model.CollegeLeaveCycleRule
import com.hari.assistant.model.DayOrderConfig
import com.hari.assistant.model.ExamGapDay
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.ExamItem
import com.hari.assistant.model.ExamPauseMode
import com.hari.assistant.model.ExamType
import com.hari.assistant.model.RoutineBlock
import com.hari.assistant.model.SubjectInfo
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.TimetableSubTab
import com.hari.assistant.ui.components.GlassDialog
import com.hari.assistant.ui.components.GlassSegmentedTabs
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.LocalDawnTopInset
import com.hari.assistant.ui.components.SectionCard
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.theme.DawnGlassColors
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

private sealed interface DayTimelineEntry {
    val startTime: String

    data class CollegeClass(val period: ClassPeriod) : DayTimelineEntry {
        override val startTime: String get() = period.startTime
    }

    data class PersonalBlock(val block: RoutineBlock) : DayTimelineEntry {
        override val startTime: String get() = block.startTime
    }
}

@Composable
fun TimetableScreen(
    uiState: FollowUpUiState,
    onSelectSubTab: (TimetableSubTab) -> Unit,
    onAddClassPeriod: (dayOrder: Int, subjectId: String, startTime: String, endTime: String) -> Unit,
    onDeleteClassPeriod: (String) -> Unit,
    onAddRoutineBlock: (title: String, startTime: String, endTime: String, category: TimeCategory, locationHint: String) -> Unit,
    onUpdateExamWindow: (mode: ExamPauseMode, startDateIso: String, endDateIso: String) -> Unit,
    onAddExam: (subjectId: String, customSubjectName: String, title: String, examType: ExamType, dateIso: String, startTime: String, endTime: String, pausesDayCycle: Boolean) -> Unit,
    onBulkAddExams: (List<ExamItem>, List<ExamGapDay>) -> Unit,
    onDeleteExam: (String) -> Unit,
    onSetCollegeLeaveRule: (CollegeLeaveCycleRule) -> Unit,
    onSetIncludeSaturday: (Boolean) -> Unit,
    onSetCycleLength: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(LocalDawnTopInset.current))
        GlassSegmentedTabs(
            labels = TimetableSubTab.entries.map { tab ->
                if (tab == TimetableSubTab.ALL_DAYS) {
                    "All Days (1–${uiState.data.config.cycleLength})"
                } else {
                    tab.label
                }
            },
            selectedIndex = uiState.timetableSubTab.ordinal,
            onSelect = { idx -> onSelectSubTab(TimetableSubTab.entries[idx]) },
        )

        when (uiState.timetableSubTab) {
            TimetableSubTab.TODAY_DAY_TO_DAY -> TodayDayToDayContent(
                uiState = uiState,
                onAddRoutineBlock = onAddRoutineBlock,
            )

            TimetableSubTab.ALL_DAYS -> AllDaysTimetableContent(
                uiState = uiState,
                onAddClassPeriod = onAddClassPeriod,
                onDeleteClassPeriod = onDeleteClassPeriod,
                onSetCollegeLeaveRule = onSetCollegeLeaveRule,
                onSetIncludeSaturday = onSetIncludeSaturday,
                onSetCycleLength = onSetCycleLength,
            )

            TimetableSubTab.EXAMS -> ExamsTimetableContent(
                uiState = uiState,
                onUpdateExamWindow = onUpdateExamWindow,
                onAddExam = onAddExam,
                onBulkAddExams = onBulkAddExams,
                onDeleteExam = onDeleteExam,
                onShowMessage = onShowMessage,
            )
        }
    }
}

@Composable
private fun TodayDayToDayContent(
    uiState: FollowUpUiState,
    onAddRoutineBlock: (String, String, String, TimeCategory, String) -> Unit,
) {
    val today = LocalDate.now()
    var dayOffset by remember { mutableIntStateOf(0) }
    val selectedDate = today.plusDays(dayOffset.toLong())
    val schedule = DayOrderEngine.resolveDaySchedule(uiState.data, selectedDate, today)
    val subjectMap = uiState.data.subjects.associateBy { it.id }
    val dayRecord = uiState.data.attendanceRecords[selectedDate.toString()]

    var showAddRoutine by remember { mutableStateOf(false) }

    val timelineEntries = buildList {
        if (schedule.status == DayScheduleStatus.ACTIVE) {
            schedule.periods.forEach { add(DayTimelineEntry.CollegeClass(it)) }
        }
        uiState.data.routineBlocks.forEach { add(DayTimelineEntry.PersonalBlock(it)) }
    }.sortedBy { LocalTime.parse(it.startTime) }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (-1..4).forEach { offset ->
                    val d = today.plusDays(offset.toLong())
                    val info = DayOrderEngine.resolveDaySchedule(uiState.data, d, today)
                    val label = when (offset) {
                        -1 -> "Yesterday"
                        0 -> "Today"
                        1 -> "Tomorrow"
                        else -> "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${d.dayOfMonth}"
                    }
                    val orderTag = when (info.status) {
                        DayScheduleStatus.ACTIVE -> "D${info.dayOrder}"
                        DayScheduleStatus.COLLEGE_LEAVE -> "Leave"
                        DayScheduleStatus.EXAM_PAUSED -> info.examOnDay?.let {
                            subjectMap[it.subjectId]?.shortName ?: "Exam"
                        } ?: if (info.gapDayInfo?.mode == ExamGapMode.COACHING_CLASS) "Coaching" else "Exam"
                        DayScheduleStatus.WEEKEND -> "Off"
                    }
                    FilterChip(
                        selected = dayOffset == offset,
                        onClick = { dayOffset = offset },
                        label = { Text("$label • $orderTag") },
                    )
                }
            }
        }

        item {
            SectionCard {
                SectionHeader(
                    title = when (schedule.status) {
                        DayScheduleStatus.ACTIVE -> "Day ${schedule.dayOrder} Order + Personal Routine"
                        DayScheduleStatus.COLLEGE_LEAVE -> "College Leave (Day Cycle Rotated)"
                        DayScheduleStatus.EXAM_PAUSED -> schedule.examOnDay?.let {
                            "Exam Day • ${it.examType.label}"
                        } ?: if (schedule.gapDayInfo?.mode == ExamGapMode.COACHING_CLASS) {
                            "Exam Gap — Coaching Class"
                        } else {
                            "Day Cycle Paused (${schedule.examPauseReason ?: "Exams"})"
                        }
                        DayScheduleStatus.WEEKEND -> "Sunday Personal Routine"
                    },
                    subtitle = "${selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}, $selectedDate",
                    trailing = {
                        OutlinedButton(onClick = { showAddRoutine = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Routine")
                        }
                    },
                )
                schedule.examOnDay?.let { ex ->
                    Surface(
                        color = DawnGlassColors.PurpleGlass,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, DawnGlassColors.PurpleBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val subjName = ex.customSubjectName.ifBlank {
                                subjectMap[ex.subjectId]?.name ?: ex.subjectId
                            }
                            Text(
                                text = subjName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = DawnGlassColors.Purple,
                            )
                            Text(
                                text = "${ex.title} • ${ex.startTime}–${ex.endTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                schedule.gapDayInfo?.takeIf { it.mode == ExamGapMode.COACHING_CLASS }?.let { gap ->
                    Surface(
                        color = DawnGlassColors.ActivePillFill,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, DawnGlassColors.ActivePillBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Coaching Class: ${gap.coachingSubjectName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Assigned for next day's exam (edit in Settings)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (dayRecord?.leaveType != null) {
                    StatusPill(
                        text = "${dayRecord.leaveType.title}: ${dayRecord.note}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        items(timelineEntries) { entry ->
            when (entry) {
                is DayTimelineEntry.CollegeClass -> {
                    val period = entry.period
                    val subject = subjectMap[period.subjectId]
                    val currentId = uiState.classStatusNow.currentClass?.period?.id
                    val nextId = uiState.classStatusNow.nextClass?.period?.id
                    val isCurrent = selectedDate == uiState.effectiveNow.toLocalDate() && period.id == currentId
                    val isNext = selectedDate == uiState.effectiveNow.toLocalDate() && period.id == nextId

                    Surface(
                        color = if (isCurrent) Color(0x18FFFFFF) else Color(0x0DFFFFFF),
                        shape = RoundedCornerShape(20.dp),
                        border = when {
                            isCurrent -> BorderStroke(1.5.dp, DawnGlassColors.MintBorder)
                            isNext -> BorderStroke(1.dp, Color(0x38FFFFFF))
                            else -> BorderStroke(1.dp, Color(0x16FFFFFF))
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(48.dp)
                                    .background(
                                        Color(subject?.colorHex ?: 0xFF7AA7FF),
                                        RoundedCornerShape(999.dp),
                                    ),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "${period.startTime} – ${period.endTime}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (isCurrent) {
                                        StatusPill(
                                            text = "NOW • ${DayOrderEngine.formatDurationHms(uiState.classStatusNow.remainingSecondsInCurrent)} left",
                                            containerColor = DawnGlassColors.MintGlass,
                                            contentColor = DawnGlassColors.Mint,
                                        )
                                    } else if (isNext) {
                                        StatusPill(
                                            text = "NEXT",
                                            containerColor = DawnGlassColors.ActivePillFill,
                                            contentColor = Color.White,
                                        )
                                    }
                                    if (period.isLab) {
                                        StatusPill(
                                            text = "LAB",
                                            containerColor = DawnGlassColors.AmberGlass,
                                            contentColor = DawnGlassColors.Amber,
                                        )
                                    }
                                }
                                Text(
                                    text = subject?.name ?: period.subjectId,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val fac = subject?.faculty?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                                Text(
                                    text = "Period ${period.periodNumber}$fac",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                )
                            }
                        }
                    }
                }

                is DayTimelineEntry.PersonalBlock -> {
                    val block = entry.block
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(34.dp)
                                    .background(Color(block.category.colorHex), RoundedCornerShape(999.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${block.startTime} – ${block.endTime} • ${block.category.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(block.category.colorHex),
                                )
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (block.locationHint.isNotBlank()) {
                                StatusPill(
                                    text = block.locationHint,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRoutine) {
        AddRoutineDialog(
            onDismiss = { showAddRoutine = false },
            onConfirm = { title, start, end, category, loc ->
                onAddRoutineBlock(title, start, end, category, loc)
                showAddRoutine = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllDaysTimetableContent(
    uiState: FollowUpUiState,
    onAddClassPeriod: (Int, String, String, String) -> Unit,
    onDeleteClassPeriod: (String) -> Unit,
    onSetCollegeLeaveRule: (CollegeLeaveCycleRule) -> Unit,
    onSetIncludeSaturday: (Boolean) -> Unit,
    onSetCycleLength: (Int) -> Unit,
) {
    val cycleLen = uiState.data.config.cycleLength.coerceIn(1, 6)
    var selectedDayOrder by remember { mutableIntStateOf(uiState.classStatusNow.todaySchedule.dayOrder ?: 1) }
    var showAddPeriod by remember { mutableStateOf(false) }

    val subjectMap = uiState.data.subjects.associateBy { it.id }
    val dayPeriods = uiState.data.periods
        .filter { it.dayOrder == selectedDayOrder }
        .sortedBy { LocalTime.parse(it.startTime) }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (1..cycleLen).forEach { order ->
                    FilterChip(
                        selected = selectedDayOrder == order,
                        onClick = { selectedDayOrder = order },
                        label = { Text("Day $order") },
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Day $selectedDayOrder Timetable",
                subtitle = "${dayPeriods.size} college periods configured",
                trailing = {
                    OutlinedButton(onClick = { showAddPeriod = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Period")
                    }
                },
            )
        }

        items(dayPeriods, key = { it.id }) { period ->
            val subj = subjectMap[period.subjectId]
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(42.dp)
                            .background(Color(subj?.colorHex ?: 0xFF7AA7FF), RoundedCornerShape(999.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "P${period.periodNumber} • ${period.startTime} – ${period.endTime}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = subj?.name ?: period.subjectId,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        val fac = subj?.faculty?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                        Text(
                            text = "${subj?.code ?: ""}$fac",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    }
                    IconButton(onClick = { onDeleteClassPeriod(period.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete period",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }

        item {
            SectionCard {
                SectionHeader(
                    title = "Day-th Order Cycle Rules",
                    subtitle = "Paavai B.E-CSE-B uses a 6-day cycle (I–VI) with Saturdays included",
                )
                Text("Cycle Length: $cycleLen Days", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 5, 6).forEach { len ->
                        FilterChip(
                            selected = cycleLen == len,
                            onClick = { onSetCycleLength(len) },
                            label = { Text("$len Days") },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Include Saturdays as working days", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = uiState.data.config.includeSaturday,
                        onCheckedChange = onSetIncludeSaturday,
                    )
                }

                Text("On College Leave:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.data.config.collegeLeaveRule == CollegeLeaveCycleRule.ROTATE_ADVANCE,
                        onClick = { onSetCollegeLeaveRule(CollegeLeaveCycleRule.ROTATE_ADVANCE) },
                        label = { Text("Rotate / Advance Cycle") },
                    )
                    FilterChip(
                        selected = uiState.data.config.collegeLeaveRule == CollegeLeaveCycleRule.CARRY_FORWARD,
                        onClick = { onSetCollegeLeaveRule(CollegeLeaveCycleRule.CARRY_FORWARD) },
                        label = { Text("Carry Forward Day Order") },
                    )
                }
            }
        }
    }

    if (showAddPeriod) {
        AddPeriodDialog(
            subjects = uiState.data.subjects,
            dayOrder = selectedDayOrder,
            onDismiss = { showAddPeriod = false },
            onConfirm = { subjId, start, end ->
                onAddClassPeriod(selectedDayOrder, subjId, start, end)
                showAddPeriod = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamsTimetableContent(
    uiState: FollowUpUiState,
    onUpdateExamWindow: (ExamPauseMode, String, String) -> Unit,
    onAddExam: (String, String, String, ExamType, String, String, String, Boolean) -> Unit,
    onBulkAddExams: (List<ExamItem>, List<ExamGapDay>) -> Unit,
    onDeleteExam: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var showAddExam by remember { mutableStateOf(false) }
    var showImportBuilder by remember { mutableStateOf(false) }
    val subjectMap = uiState.data.subjects.associateBy { it.id }
    val now = LocalDateTime.now()
    val today = LocalDate.now()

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
            Surface(
                color = Color(0x12FFFFFF),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Timer, contentDescription = null, tint = Color.White)
                        Text(
                            text = "TIMER TILL NEXT EXAM",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = DawnGlassColors.TextMuted,
                        )
                    }

                    val nextExam = uiState.nextExamCountdown
                    if (nextExam != null) {
                        Text(
                            text = DayOrderEngine.formatDurationHms(nextExam.remainingSeconds),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val subjLabel = nextExam.exam.customSubjectName.ifBlank {
                            nextExam.subject?.name ?: nextExam.exam.subjectId
                        }
                        Text(
                            text = "${nextExam.exam.examType.label} • $subjLabel",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "${nextExam.exam.dateIso} • ${nextExam.exam.startTime}–${nextExam.exam.endTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "No upcoming exams on the calendar.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        item {
            SectionCard {
                SectionHeader(
                    title = "Exam Phase & Prior Start Date",
                    subtitle = "Set the initial exam start date even before the detailed timetable arrives.",
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExamPauseMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.data.config.examPauseMode == mode,
                            onClick = {
                                val nextStart = if (mode == ExamPauseMode.NONE) "" else uiState.data.config.examStartDateIso.ifBlank { today.plusDays(3).toString() }
                                val nextEnd = if (mode == ExamPauseMode.NONE) "" else uiState.data.config.examEndDateIso
                                onUpdateExamWindow(mode, nextStart, nextEnd)
                            },
                            leadingIcon = if (mode != ExamPauseMode.NONE) {
                                { Icon(Icons.Outlined.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(mode.label) },
                        )
                    }
                }
                if (uiState.data.config.examPauseMode != ExamPauseMode.NONE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = uiState.data.config.examStartDateIso,
                            onValueChange = {
                                onUpdateExamWindow(uiState.data.config.examPauseMode, it, uiState.data.config.examEndDateIso)
                            },
                            label = { Text("Start Date (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = uiState.data.config.examEndDateIso,
                            onValueChange = {
                                onUpdateExamWindow(uiState.data.config.examPauseMode, uiState.data.config.examStartDateIso, it)
                            },
                            label = { Text("End Date (Optional)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Exam Timetable",
                subtitle = "${uiState.data.exams.size} scheduled • OCR detects gaps (edit anytime in Settings)",
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showImportBuilder = true }) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("OCR / Bulk Entry")
                }
                Button(onClick = { showAddExam = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Exam")
                }
            }
        }

        if (uiState.data.examGapSchedules.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader(
                        title = "Exam Gap Day Assignments",
                        subtitle = "Edit any gap day later via Settings in the top bar",
                    )
                    uiState.data.examGapSchedules.values.sortedBy { it.dateIso }.forEach { gap ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(gap.dateIso, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (gap.mode == ExamGapMode.COACHING_CLASS) {
                                            "Coaching: ${gap.coachingSubjectName}"
                                        } else {
                                            gap.mode.label
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                StatusPill(
                                    text = gap.mode.label,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        items(uiState.data.exams.sortedBy { it.dateIso }, key = { it.id }) { exam ->
            val subj = subjectMap[exam.subjectId]
            val examStart = runCatching {
                LocalDateTime.of(LocalDate.parse(exam.dateIso), LocalTime.parse(exam.startTime))
            }.getOrNull()
            val secs = examStart?.let { Duration.between(now, it).seconds }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = exam.examType.label,
                                containerColor = DawnGlassColors.PurpleGlass,
                                contentColor = DawnGlassColors.Purple,
                            )
                            if (exam.pausesDayCycle) {
                                StatusPill(
                                    text = "Pauses Cycle",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        val displayName = exam.customSubjectName.ifBlank { subj?.name ?: exam.subjectId }
                        Text(
                            text = "$displayName ${subj?.code?.let { "($it)" } ?: ""}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = exam.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        )
                        Text(
                            text = "${exam.dateIso} • ${exam.startTime}–${exam.endTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (secs != null && secs > 0) {
                            Text(
                                text = "Countdown: ${DayOrderEngine.formatDurationHms(secs)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                        }
                    }
                    IconButton(onClick = { onDeleteExam(exam.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete exam",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
    }

    if (showAddExam) {
        AddExamDialog(
            subjects = uiState.data.subjects,
            onDismiss = { showAddExam = false },
            onConfirm = { subjId, customName, title, type, dateIso, start, end, pauses ->
                onAddExam(subjId, customName, title, type, dateIso, start, end, pauses)
                showAddExam = false
            },
        )
    }

    if (showImportBuilder) {
        ExamOcrAndBulkDialog(
            subjects = uiState.data.subjects,
            config = uiState.data.config,
            initialStartDate = uiState.data.config.examStartDateIso.ifBlank { today.plusDays(5).toString() },
            onDismiss = { showImportBuilder = false },
            onShowMessage = onShowMessage,
            onConfirmBulk = { items, gaps ->
                onBulkAddExams(items, gaps)
                showImportBuilder = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamOcrAndBulkDialog(
    subjects: List<SubjectInfo>,
    config: DayOrderConfig,
    initialStartDate: String,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onConfirmBulk: (List<ExamItem>, List<ExamGapDay>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var defaultType by remember { mutableStateOf(ExamType.CIA_1) }
    var rawText by remember { mutableStateOf("") }
    var isOcrBusy by remember { mutableStateOf(false) }

    val startDateParsed = runCatching { LocalDate.parse(initialStartDate) }.getOrElse { LocalDate.now().plusDays(5) }
    val drafts = remember {
        mutableStateListOf<ParsedExamDraft>().apply {
            subjects.filter { it.id != "lib" && !it.id.endsWith("lab") }.forEachIndexed { idx, s ->
                add(
                    ParsedExamDraft(
                        subjectId = s.id,
                        customSubjectName = "",
                        title = s.name,
                        examType = defaultType,
                        dateIso = startDateParsed.plusDays(idx.toLong()).toString(),
                        startTime = "09:30",
                        endTime = "11:00",
                    ),
                )
            }
        }
    }
    val gapOverrides = remember { mutableStateMapOf<String, ExamGapDay>() }
    val detectedGaps = ExamTimetableParser.detectExamGaps(drafts.toList(), config, subjects)
        .map { gapOverrides[it.dateIso] ?: it }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isOcrBusy = true
        scope.launch {
            val res = ExamOcrHelper.extractFromImageUri(context, uri, subjects, defaultType)
            isOcrBusy = false
            res.fold(
                onSuccess = { extracted ->
                    if (extracted.isNotEmpty()) {
                        drafts.clear()
                        drafts.addAll(extracted)
                        gapOverrides.clear()
                        val gaps = ExamTimetableParser.detectExamGaps(extracted, config, subjects)
                        onShowMessage(
                            if (gaps.isNotEmpty()) "OCR found ${extracted.size} exam(s) & ${gaps.size} gap day(s)."
                            else "OCR extracted ${extracted.size} exam(s). Review below.",
                        )
                    } else {
                        onShowMessage("OCR found no exam rows. Try clearer image or paste text.")
                    }
                },
                onFailure = { err ->
                    onShowMessage(err.message ?: "OCR failed.")
                },
            )
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("OCR & Bulk Exam Timetable") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExamType.entries.forEach { t ->
                        FilterChip(
                            selected = defaultType == t,
                            onClick = {
                                defaultType = t
                                for (i in drafts.indices) {
                                    drafts[i] = drafts[i].copy(examType = t)
                                }
                            },
                            label = { Text(t.label) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        enabled = !isOcrBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isOcrBusy) "Scanning..." else "Upload Photo")
                    }
                    OutlinedButton(
                        onClick = {
                            val parsed = ExamTimetableParser.parseText(rawText, subjects, defaultType)
                            if (parsed.isNotEmpty()) {
                                drafts.clear()
                                drafts.addAll(parsed)
                                gapOverrides.clear()
                                onShowMessage("Parsed ${parsed.size} row(s) from text.")
                            } else {
                                onShowMessage("No dates found in pasted text.")
                            }
                        },
                        enabled = rawText.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Parse Text")
                    }
                }

                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Or paste timetable text (offline parser)") },
                    placeholder = { Text("10/12/2026 MA23101 M&C 09:30-11:00") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Assigned Rows (${drafts.size})", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = {
                        drafts.add(
                            ParsedExamDraft(
                                subjectId = subjects.firstOrNull()?.id ?: "",
                                customSubjectName = "",
                                title = subjects.firstOrNull()?.name ?: "Exam",
                                examType = defaultType,
                                dateIso = drafts.lastOrNull()?.dateIso ?: initialStartDate,
                                startTime = "09:30",
                                endTime = "11:00",
                            ),
                        )
                    }) {
                        Text("+ Add Row")
                    }
                }

                drafts.forEachIndexed { idx, row ->
                    Surface(
                        color = Color(0x12FFFFFF),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Paper #${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                IconButton(
                                    onClick = { drafts.removeAt(idx) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                subjects.filter { it.id != "lib" }.forEach { s ->
                                    FilterChip(
                                        selected = row.subjectId == s.id,
                                        onClick = {
                                            drafts[idx] = row.copy(subjectId = s.id, title = s.name, customSubjectName = "")
                                        },
                                        label = { Text(s.shortName, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = row.dateIso,
                                onValueChange = { drafts[idx] = row.copy(dateIso = it) },
                                label = { Text("Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = row.startTime,
                                    onValueChange = { drafts[idx] = row.copy(startTime = it) },
                                    label = { Text("Start") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = row.endTime,
                                    onValueChange = { drafts[idx] = row.copy(endTime = it) },
                                    label = { Text("End") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (detectedGaps.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Exam Gap Days Detected (${detectedGaps.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Choose Coaching Class (auto-assigned to next day's exam) or Regular Class:",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            detectedGaps.forEach { gap ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (gap.mode == ExamGapMode.COACHING_CLASS) {
                                            "${gap.dateIso} • Coaching: ${gap.coachingSubjectName}"
                                        } else {
                                            "${gap.dateIso} • ${gap.mode.label}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        ExamGapMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = gap.mode == mode,
                                                onClick = { gapOverrides[gap.dateIso] = gap.copy(mode = mode) },
                                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = drafts.isNotEmpty(),
                onClick = {
                    val items = drafts
                        .filter { it.dateIso.isNotBlank() }
                        .map { d ->
                            ExamItem(
                                subjectId = d.subjectId,
                                customSubjectName = d.customSubjectName,
                                title = d.title.ifBlank { "Scheduled Exam" },
                                examType = d.examType,
                                dateIso = d.dateIso.trim(),
                                startTime = d.startTime.ifBlank { "09:30" },
                                endTime = d.endTime.ifBlank { "11:00" },
                                hall = "",
                                seat = "",
                                pausesDayCycle = true,
                            )
                        }
                    onConfirmBulk(items, detectedGaps)
                },
            ) {
                Text("Assign ${drafts.size}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRoutineDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, TimeCategory, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("19:30") }
    var endTime by remember { mutableStateOf("20:30") }
    var locationHint by remember { mutableStateOf("Home") }
    var selectedCategory by remember { mutableStateOf(TimeCategory.STUDY) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Routine Block") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity title") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(value = locationHint, onValueChange = { locationHint = it }, label = { Text("Location") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, startTime, endTime, selectedCategory, locationHint) },
                enabled = title.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddPeriodDialog(
    subjects: List<SubjectInfo>,
    dayOrder: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
) {
    var selectedSubjectId by remember { mutableStateOf(subjects.firstOrNull()?.id ?: "") }
    var startTime by remember { mutableStateOf("15:40") }
    var endTime by remember { mutableStateOf("16:30") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Period to Day $dayOrder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { subj ->
                        FilterChip(
                            selected = selectedSubjectId == subj.id,
                            onClick = { selectedSubjectId = subj.id },
                            label = { Text(subj.shortName) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedSubjectId, startTime, endTime) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExamDialog(
    subjects: List<SubjectInfo>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, ExamType, String, String, String, Boolean) -> Unit,
) {
    var selectedSubjectId by remember { mutableStateOf(subjects.firstOrNull()?.id ?: "") }
    var customSubjectName by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("Units 1-2 Syllabus") }
    var examType by remember { mutableStateOf(ExamType.CIA_1) }
    var dateIso by remember { mutableStateOf(LocalDate.now().plusDays(5).toString()) }
    var startTime by remember { mutableStateOf("09:30") }
    var endTime by remember { mutableStateOf("11:00") }
    var pausesCycle by remember { mutableStateOf(true) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Exam") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { subj ->
                        FilterChip(
                            selected = selectedSubjectId == subj.id,
                            onClick = {
                                selectedSubjectId = subj.id
                                customSubjectName = ""
                            },
                            label = { Text(subj.shortName) },
                        )
                    }
                    FilterChip(
                        selected = selectedSubjectId == "",
                        onClick = { selectedSubjectId = "" },
                        label = { Text("Custom") },
                    )
                }
                if (selectedSubjectId.isBlank()) {
                    OutlinedTextField(
                        value = customSubjectName,
                        onValueChange = { customSubjectName = it },
                        label = { Text("Custom Subject Name") },
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExamType.entries.forEach { type ->
                        FilterChip(
                            selected = examType == type,
                            onClick = { examType = type },
                            label = { Text(type.label) },
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Portions / Title") })
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pause Day Cycle on exam day", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = pausesCycle, onCheckedChange = { pausesCycle = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedSubjectId, customSubjectName, title, examType, dateIso, startTime, endTime, pausesCycle)
                },
            ) {
                Text("Add Exam")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
