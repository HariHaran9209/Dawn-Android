package com.hari.assistant.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hari.assistant.data.FollowUpRepository
import com.hari.assistant.data.FullStateSyncResult
import com.hari.assistant.data.GpsReading
import com.hari.assistant.data.LocationReminderManager
import com.hari.assistant.data.NotesSyncRepository
import com.hari.assistant.domain.AttendanceSummary
import com.hari.assistant.domain.ClassStatusNow
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.domain.DayScheduleInfo
import com.hari.assistant.domain.ExpenseEngine
import com.hari.assistant.domain.NextExamCountdown
import com.hari.assistant.model.ActiveTimerState
import com.hari.assistant.model.CalendarEventCategory
import com.hari.assistant.model.CalendarNote
import com.hari.assistant.model.ClassPeriod
import com.hari.assistant.model.Classmate
import com.hari.assistant.model.CollegeLeaveCycleRule
import com.hari.assistant.model.DailyHabit
import com.hari.assistant.model.DayAttendanceRecord
import com.hari.assistant.model.ExamGapDay
import com.hari.assistant.model.ExamItem
import com.hari.assistant.model.ExamPauseMode
import com.hari.assistant.model.ExamType
import com.hari.assistant.model.ExpenseCategory
import com.hari.assistant.model.ExpenseEntry
import com.hari.assistant.model.ExpenseEntryType
import com.hari.assistant.model.FollowUpAppData
import com.hari.assistant.model.FoodHealthTag
import com.hari.assistant.model.FoodItem
import com.hari.assistant.model.FoodLogEntry
import com.hari.assistant.model.JournalEntry
import com.hari.assistant.model.JournalMood
import com.hari.assistant.model.LeaveType
import com.hari.assistant.model.MealSlot
import com.hari.assistant.model.NoteDevice
import com.hari.assistant.model.NoteSyncStatus
import com.hari.assistant.model.RoutineBlock
import com.hari.assistant.model.SharedNote
import com.hari.assistant.model.SyllabusTopic
import com.hari.assistant.model.SyllabusUnit
import com.hari.assistant.model.TaskLocation
import com.hari.assistant.model.TaskPriority
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.model.TimeLogEntry
import com.hari.assistant.model.TodoCategory
import com.hari.assistant.model.TodoItem
import com.hari.assistant.model.WIDGET_ACTIVITY_OPTIONS
import com.hari.assistant.model.WorkoutExercise
import com.hari.assistant.widget.ClassWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
import kotlin.math.roundToInt

enum class AppTab(val label: String) {
    TODAY("Today"),
    TIMETABLE("Timetable"),
    ATTENDANCE("Calendar"),
    HUB("Hub"),
    CLASSMATES("Contact"),
}

enum class TimetableSubTab(val label: String) {
    TODAY_DAY_TO_DAY("Today"),
    ALL_DAYS("All Days"),
    EXAMS("Exams & Timer"),
}

enum class AttendanceSubTab(val label: String) {
    TRACKER("Leave & %"),
    CALENDAR("Calendar"),
}

enum class HubSubTab(val label: String) {
    TODOS("To-Do & GPS"),
    WORKOUTS("Workouts"),
    FOOD("Food"),
    EXPENSES("Expenses"),
    TIME("Time Log"),
    SYLLABUS("Syllabus"),
    NOTES("Shared Notes"),
    JOURNAL("Journal"),
}

data class FollowUpUiState(
    val data: FollowUpAppData,
    val selectedTab: AppTab = AppTab.TODAY,
    val timetableSubTab: TimetableSubTab = TimetableSubTab.TODAY_DAY_TO_DAY,
    val attendanceSubTab: AttendanceSubTab = AttendanceSubTab.TRACKER,
    val hubSubTab: HubSubTab = HubSubTab.TODOS,
    val effectiveNow: LocalDateTime = LocalDateTime.now(),
    val classStatusNow: ClassStatusNow,
    val upcomingRotation: List<DayScheduleInfo>,
    val attendanceSummary: AttendanceSummary,
    val nextExamCountdown: NextExamCountdown?,
    val isOnLeaveToday: Boolean = false,
    val activeTimerElapsedSeconds: Long = 0L,
    val lastGpsReading: GpsReading? = null,
    val bannerMessage: String? = null,
    val isCoachSheetOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val coachPrefillPrompt: String? = null,
)

class FollowUpViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FollowUpRepository(application)
    val locationManager = LocationReminderManager(application)
    private val syncMutex = Mutex()
    private var debouncedSyncJob: Job? = null

    @Volatile
    private var localRevision: Long = 0L

    private val _uiState = MutableStateFlow(buildInitialState(repository.load()))
    val uiState: StateFlow<FollowUpUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                refreshTick()
            }
        }
        viewModelScope.launch {
            syncAllWithCloud(showBannerOnResult = false)
            while (true) {
                delay(25_000L)
                syncAllWithCloud(showBannerOnResult = false)
            }
        }
        val initialData = _uiState.value.data
        val onLeave = DayOrderEngine.isDateOnLeave(initialData, LocalDate.now())
        if (initialData.gpsAutoTrackingEnabled && !onLeave && locationManager.hasLocationPermission()) {
            startGpsUpdates(initialData)
        }
    }

    private fun buildInitialState(data: FollowUpAppData): FollowUpUiState {
        val realToday = LocalDate.now()
        val now = LocalDateTime.now()
        return FollowUpUiState(
            data = data,
            effectiveNow = now,
            classStatusNow = DayOrderEngine.resolveClassStatusNow(data, now, realToday),
            upcomingRotation = DayOrderEngine.resolveUpcomingRotation(data, realToday, 10, realToday),
            attendanceSummary = DayOrderEngine.computeAttendanceSummary(data, realToday),
            nextExamCountdown = DayOrderEngine.resolveNextExam(data, now),
            isOnLeaveToday = DayOrderEngine.isDateOnLeave(data, realToday),
            activeTimerElapsedSeconds = computeTimerElapsedSeconds(data.activeTimer),
        )
    }

    private fun computeTimerElapsedSeconds(timer: ActiveTimerState): Long {
        if (!timer.isRunning || timer.startedAtEpochMillis == null) {
            return timer.accumulatedSeconds
        }
        val delta = ((System.currentTimeMillis() - timer.startedAtEpochMillis) / 1000L).coerceAtLeast(0L)
        return timer.accumulatedSeconds + delta
    }

    private fun refreshTick() {
        _uiState.update { state ->
            val realNow = LocalDateTime.now()
            val realToday = realNow.toLocalDate()
            state.copy(
                effectiveNow = realNow,
                classStatusNow = DayOrderEngine.resolveClassStatusNow(state.data, realNow, realToday),
                nextExamCountdown = DayOrderEngine.resolveNextExam(state.data, realNow),
                isOnLeaveToday = DayOrderEngine.isDateOnLeave(state.data, realToday),
                activeTimerElapsedSeconds = computeTimerElapsedSeconds(state.data.activeTimer),
            )
        }
    }

    fun updateAppData(
        refreshWidgets: Boolean = false,
        transform: (FollowUpAppData) -> FollowUpAppData,
    ) {
        updateData(refreshWidgets = refreshWidgets, transform = transform)
    }

    private fun updateData(
        refreshWidgets: Boolean = false,
        triggerSync: Boolean = true,
        transform: (FollowUpAppData) -> FollowUpAppData,
    ) {
        var prevSnapshot: FollowUpAppData? = null
        var nextSnapshot: FollowUpAppData? = null
        _uiState.update { current ->
            val updated = transform(current.data)
            prevSnapshot = current.data
            nextSnapshot = updated
            repository.save(updated)
            val realNow = LocalDateTime.now()
            val realToday = realNow.toLocalDate()
            current.copy(
                data = updated,
                effectiveNow = realNow,
                classStatusNow = DayOrderEngine.resolveClassStatusNow(updated, realNow, realToday),
                upcomingRotation = DayOrderEngine.resolveUpcomingRotation(updated, realToday, 10, realToday),
                attendanceSummary = DayOrderEngine.computeAttendanceSummary(updated, realToday),
                nextExamCountdown = DayOrderEngine.resolveNextExam(updated, realNow),
                isOnLeaveToday = DayOrderEngine.isDateOnLeave(updated, realToday),
                activeTimerElapsedSeconds = computeTimerElapsedSeconds(updated.activeTimer),
            )
        }
        val prev = prevSnapshot
        val next = nextSnapshot
        if (triggerSync && prev != null && next != null && prev != next) {
            val nextMeta = NotesSyncRepository.recordLocalChanges(prev, next, repository.loadSyncMeta())
            repository.saveSyncMeta(nextMeta)
            localRevision++
            if (NotesSyncRepository.isConfiguredCloudEndpoint(next.laptopSyncEndpoint)) {
                scheduleDebouncedCloudSync()
            }
        }
        if (refreshWidgets) {
            ClassWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    private fun applyCloudPayloadToState(
        cloudPayload: JsonObject?,
        dirtySections: Set<String>,
        stamp: String,
    ) {
        _uiState.update { current ->
            val merged = NotesSyncRepository.applyCloudSnapshot(
                localData = current.data,
                cloudPayload = cloudPayload,
                dirtySections = dirtySections,
            ).copy(lastSyncedLabel = stamp)
            repository.save(merged)
            val realNow = LocalDateTime.now()
            val realToday = realNow.toLocalDate()
            current.copy(
                data = merged,
                effectiveNow = realNow,
                classStatusNow = DayOrderEngine.resolveClassStatusNow(merged, realNow, realToday),
                upcomingRotation = DayOrderEngine.resolveUpcomingRotation(merged, realToday, 10, realToday),
                attendanceSummary = DayOrderEngine.computeAttendanceSummary(merged, realToday),
                nextExamCountdown = DayOrderEngine.resolveNextExam(merged, realNow),
                isOnLeaveToday = DayOrderEngine.isDateOnLeave(merged, realToday),
                activeTimerElapsedSeconds = computeTimerElapsedSeconds(merged.activeTimer),
            )
        }
        ClassWidgetProvider.updateAllWidgets(getApplication())
    }

    private fun scheduleDebouncedCloudSync() {
        debouncedSyncJob?.cancel()
        debouncedSyncJob = viewModelScope.launch {
            delay(1500L)
            syncAllWithCloud(showBannerOnResult = false)
        }
    }

    private suspend fun syncAllWithCloud(showBannerOnResult: Boolean) {
        syncMutex.withLock {
            val snapshot = _uiState.value.data
            if (!NotesSyncRepository.isConfiguredCloudEndpoint(snapshot.laptopSyncEndpoint)) {
                if (showBannerOnResult) {
                    showBanner("Set your real Cloud / Render URL in Settings first.")
                }
                return
            }
            val startRevision = localRevision
            val startTimeMs = System.currentTimeMillis()
            val meta = repository.loadSyncMeta()
            when (
                val result = NotesSyncRepository.syncAppState(
                    rawEndpoint = snapshot.laptopSyncEndpoint,
                    appSecret = snapshot.appSecret,
                    data = snapshot,
                    meta = meta,
                )
            ) {
                is FullStateSyncResult.Success -> {
                    val updatedMeta = NotesSyncRepository.mergeSyncMetaFromCloud(
                        currentMeta = repository.loadSyncMeta(),
                        serverSectionUpdatedAt = result.sectionUpdatedAt,
                        flushedDeletedIds = result.flushedDeletedIds,
                    )
                    repository.saveSyncMeta(updatedMeta)
                    val dirtySections = if (localRevision != startRevision) {
                        updatedMeta.sectionUpdatedAt
                            .filterValues { it >= startTimeMs }
                            .keys
                    } else {
                        emptySet()
                    }
                    val nowTime = LocalTime.now()
                    val stamp = "Synced all at %02d:%02d with Cloud".format(nowTime.hour, nowTime.minute)
                    applyCloudPayloadToState(result.payload, dirtySections, stamp)
                    if (showBannerOnResult) {
                        showBanner(result.message)
                    }
                }

                is FullStateSyncResult.Failure -> {
                    if (showBannerOnResult) {
                        updateData(triggerSync = false) { data ->
                            data.copy(lastSyncedLabel = result.message)
                        }
                        showBanner(result.message)
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectTimetableSubTab(subTab: TimetableSubTab) {
        _uiState.update { it.copy(selectedTab = AppTab.TIMETABLE, timetableSubTab = subTab) }
    }

    fun selectAttendanceSubTab(subTab: AttendanceSubTab) {
        _uiState.update { it.copy(selectedTab = AppTab.ATTENDANCE, attendanceSubTab = subTab) }
    }

    fun selectHubSubTab(subTab: HubSubTab) {
        _uiState.update { it.copy(selectedTab = AppTab.HUB, hubSubTab = subTab) }
    }

    fun openTodayDayOrderTimetable() {
        _uiState.update {
            it.copy(
                selectedTab = AppTab.TIMETABLE,
                timetableSubTab = TimetableSubTab.TODAY_DAY_TO_DAY,
            )
        }
    }

    fun openTodosFromNotification() {
        _uiState.update {
            it.copy(
                selectedTab = AppTab.HUB,
                hubSubTab = HubSubTab.TODOS,
            )
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun setWidgetActivity(category: TimeCategory) {
        updateData(refreshWidgets = true) { data ->
            data.copy(currentWidgetActivity = category)
        }
        val opt = WIDGET_ACTIVITY_OPTIONS.firstOrNull { it.category == category }
        showBanner("Activity set to ${opt?.label ?: category.label}.")
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun showBannerMessage(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    // --- Widget ---
    fun requestPinHomeWidget() {
        val context = getApplication<Application>()
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, ClassWidgetProvider::class.java)
        ClassWidgetProvider.updateAllWidgets(context)
        if (manager.isRequestPinAppWidgetSupported) {
            val requested = manager.requestPinAppWidget(provider, null, null)
            showBanner(
                if (requested) "Home screen widget pin prompt opened."
                else "Add the 'Dawn' widget from your launcher's widget picker.",
            )
        } else {
            showBanner("Launcher doesn't support direct pinning — add 'Dawn' via home screen Widgets.")
        }
    }

    // --- Leave & Day-Order Cycle Controls ---
    fun markCollegeLeave(date: LocalDate, note: String = "College Leave") {
        updateData(refreshWidgets = true) { data ->
            val key = date.toString()
            val next = data.attendanceRecords.toMutableMap()
            next[key] = DayAttendanceRecord(
                dateIso = key,
                leaveType = LeaveType.COLLEGE_LEAVE,
                note = note.ifBlank { "College Leave (Day cycle rotated)" },
            )
            data.copy(attendanceRecords = next)
        }
        if (date == LocalDate.now()) locationManager.stopGpsTracking()
        showBanner("Marked College Leave on $date — Day-Order rotated & GPS paused.")
    }

    fun markUnannouncedLeave(date: LocalDate, note: String = "Personal Leave") {
        if (date.isAfter(LocalDate.now())) {
            showBanner("Personal leaves apply to today or past dates. Use Upcoming Leave for future dates.")
            return
        }
        updateData(refreshWidgets = true) { data ->
            val key = date.toString()
            val next = data.attendanceRecords.toMutableMap()
            next[key] = DayAttendanceRecord(
                dateIso = key,
                leaveType = LeaveType.UNANNOUNCED_LEAVE,
                note = note.ifBlank { "Personal Leave" },
            )
            data.copy(attendanceRecords = next)
        }
        if (date == LocalDate.now()) locationManager.stopGpsTracking()
        showBanner("Logged Personal Leave for $date — location tracking paused.")
    }

    fun markUpcomingLeave(date: LocalDate, note: String = "Planned Leave") {
        if (!date.isAfter(LocalDate.now())) {
            showBanner("Upcoming leaves must be scheduled for a future date.")
            return
        }
        updateData(refreshWidgets = true) { data ->
            val key = date.toString()
            val next = data.attendanceRecords.toMutableMap()
            next[key] = DayAttendanceRecord(
                dateIso = key,
                leaveType = LeaveType.UPCOMING_LEAVE,
                note = note.ifBlank { "Planned Leave (In Prior)" },
            )
            data.copy(attendanceRecords = next)
        }
        showBanner("Planned Upcoming Leave on $date.")
    }

    fun markAllPresent(date: LocalDate) {
        updateData(refreshWidgets = true) { data ->
            val key = date.toString()
            val next = data.attendanceRecords.toMutableMap()
            next.remove(key)
            data.copy(attendanceRecords = next)
        }
        showBanner("Cleared leave status on $date.")
    }

    fun toggleExamPausedDay(date: LocalDate, paused: Boolean, reason: String = "CIA / Semester Exam") {
        updateData(refreshWidgets = true) { data ->
            val key = date.toString()
            val existing = data.attendanceRecords[key] ?: DayAttendanceRecord(dateIso = key)
            val next = data.attendanceRecords.toMutableMap()
            next[key] = existing.copy(
                isExamPausedDay = paused,
                examNote = if (paused) reason else "",
            )
            data.copy(attendanceRecords = next)
        }
        showBanner(
            if (paused) "Paused Day-Order cycle on $date ($reason)."
            else "Resumed regular Day-Order status on $date.",
        )
    }

    fun setGlobalExamPauseMode(mode: ExamPauseMode) {
        val todayStr = LocalDate.now().toString()
        updateData(refreshWidgets = true) { data ->
            data.copy(
                config = data.config.copy(
                    examPauseMode = mode,
                    examStartDateIso = if (mode == ExamPauseMode.NONE) "" else data.config.examStartDateIso.ifBlank { todayStr },
                    examEndDateIso = if (mode == ExamPauseMode.NONE) "" else data.config.examEndDateIso,
                ),
            )
        }
        showBanner(
            if (mode == ExamPauseMode.NONE) "Day-Order cycle resumed."
            else "${mode.label} window active — Day-Order pauses from start date.",
        )
    }

    fun updateExamWindow(mode: ExamPauseMode, startDateIso: String, endDateIso: String) {
        updateData(refreshWidgets = true) { data ->
            data.copy(
                config = data.config.copy(
                    examPauseMode = mode,
                    examStartDateIso = startDateIso.trim(),
                    examEndDateIso = endDateIso.trim(),
                ),
            )
        }
    }

    fun setCollegeLeaveRule(rule: CollegeLeaveCycleRule) {
        updateData(refreshWidgets = true) { data ->
            data.copy(config = data.config.copy(collegeLeaveRule = rule))
        }
    }

    fun setIncludeSaturday(include: Boolean) {
        updateData(refreshWidgets = true) { data ->
            data.copy(config = data.config.copy(includeSaturday = include))
        }
    }

    fun setCycleLength(length: Int) {
        updateData(refreshWidgets = true) { data ->
            data.copy(config = data.config.copy(cycleLength = length.coerceIn(1, 6)))
        }
    }

    // --- Calendar Personal Notes ---
    fun saveCalendarNote(
        existingId: String?,
        dateIso: String,
        title: String,
        details: String,
        time: String,
        category: CalendarEventCategory,
        hasReminder: Boolean,
    ) {
        if (title.isBlank() || dateIso.isBlank()) return
        updateData { data ->
            val updated = if (existingId != null) {
                data.calendarNotes.map { note ->
                    if (note.id == existingId) {
                        note.copy(
                            dateIso = dateIso.trim(),
                            title = title.trim(),
                            details = details.trim(),
                            time = time.trim(),
                            category = category,
                            hasReminder = hasReminder,
                        )
                    } else {
                        note
                    }
                }
            } else {
                data.calendarNotes + CalendarNote(
                    dateIso = dateIso.trim(),
                    title = title.trim(),
                    details = details.trim(),
                    time = time.trim(),
                    category = category,
                    hasReminder = hasReminder,
                )
            }
            data.copy(calendarNotes = updated)
        }
        showBanner("Saved calendar note on $dateIso.")
    }

    fun deleteCalendarNote(noteId: String) {
        updateData { data ->
            data.copy(calendarNotes = data.calendarNotes.filterNot { it.id == noteId })
        }
        showBanner("Deleted calendar note.")
    }

    // --- Timetable & Exams ---
    fun addClassPeriod(
        dayOrder: Int,
        subjectId: String,
        startTime: String,
        endTime: String,
    ) {
        updateData(refreshWidgets = true) { data ->
            val nextNum = (data.periods.filter { it.dayOrder == dayOrder }.maxOfOrNull { it.periodNumber } ?: 0) + 1
            val newPeriod = ClassPeriod(
                dayOrder = dayOrder,
                periodNumber = nextNum,
                subjectId = subjectId,
                startTime = startTime,
                endTime = endTime,
                room = "",
            )
            data.copy(periods = data.periods + newPeriod)
        }
        showBanner("Added class period to Day $dayOrder.")
    }

    fun deleteClassPeriod(periodId: String) {
        updateData(refreshWidgets = true) { data ->
            data.copy(periods = data.periods.filterNot { it.id == periodId })
        }
    }

    fun addRoutineBlock(
        title: String,
        startTime: String,
        endTime: String,
        category: TimeCategory,
        locationHint: String,
    ) {
        if (title.isBlank()) return
        updateData { data ->
            data.copy(
                routineBlocks = data.routineBlocks + RoutineBlock(
                    title = title.trim(),
                    startTime = startTime,
                    endTime = endTime,
                    category = category,
                    locationHint = locationHint.trim(),
                ),
            )
        }
        showBanner("Added personal routine block.")
    }

    fun addExam(
        subjectId: String,
        customSubjectName: String,
        title: String,
        examType: ExamType,
        dateIso: String,
        startTime: String,
        endTime: String,
        pausesDayCycle: Boolean,
    ) {
        updateData(refreshWidgets = true) { data ->
            data.copy(
                exams = data.exams + ExamItem(
                    subjectId = subjectId,
                    customSubjectName = customSubjectName.trim(),
                    title = title.trim(),
                    examType = examType,
                    dateIso = dateIso,
                    startTime = startTime,
                    endTime = endTime,
                    hall = "",
                    seat = "",
                    pausesDayCycle = pausesDayCycle,
                ),
            )
        }
        showBanner("Exam added to timetable.")
    }

    fun bulkAddExams(items: List<ExamItem>, gapDays: List<ExamGapDay> = emptyList()) {
        if (items.isEmpty()) return
        updateData(refreshWidgets = true) { data ->
            val updatedGaps = data.examGapSchedules.toMutableMap()
            gapDays.forEach { gap ->
                updatedGaps[gap.dateIso] = gap
            }
            data.copy(
                exams = data.exams + items,
                examGapSchedules = updatedGaps,
            )
        }
        showBanner(
            if (gapDays.isNotEmpty()) "Assigned ${items.size} exam(s) & ${gapDays.size} gap day rule(s)."
            else "Assigned ${items.size} exam(s) to Exam Timetable.",
        )
    }

    fun deleteExam(examId: String) {
        updateData(refreshWidgets = true) { data ->
            data.copy(exams = data.exams.filterNot { it.id == examId })
        }
    }

    // --- To-Dos & Location Reminders ---
    fun addTodo(
        title: String,
        details: String,
        location: TaskLocation,
        category: TodoCategory,
        priority: TaskPriority,
        subjectId: String?,
        dueDateIso: String?,
        dueTime: String?,
    ) {
        if (title.isBlank()) return
        updateData { data ->
            data.copy(
                todos = listOf(
                    TodoItem(
                        title = title.trim(),
                        details = details.trim(),
                        location = location,
                        category = category,
                        priority = priority,
                        subjectId = subjectId,
                        dueDateIso = dueDateIso?.takeIf { it.isNotBlank() },
                        dueTime = dueTime?.takeIf { it.isNotBlank() },
                    ),
                ) + data.todos,
            )
        }
        if (location == _uiState.value.data.activeLocation || location == TaskLocation.ANYWHERE) {
            triggerLocationReminder(location, showToastEvenIfEmpty = false)
        }
        showBanner("Added ${category.label} task tagged for ${location.reminderTitle}.")
    }

    fun toggleTodo(todoId: String) {
        updateData { data ->
            data.copy(
                todos = data.todos.map {
                    if (it.id == todoId) it.copy(isCompleted = !it.isCompleted) else it
                },
            )
        }
    }

    fun deleteTodo(todoId: String) {
        updateData(refreshWidgets = true) { data ->
            data.copy(todos = data.todos.filterNot { it.id == todoId })
        }
    }

    // --- Constant Daily To-Dos (Habits) ---
    fun toggleDailyHabit(habitId: String) {
        val todayIso = LocalDate.now().toString()
        updateData(refreshWidgets = true) { data ->
            data.copy(
                dailyHabits = data.dailyHabits.map { h ->
                    if (h.id == habitId) {
                        val nextDone = if (h.completedDateIso == todayIso) "" else todayIso
                        h.copy(completedDateIso = nextDone)
                    } else {
                        h
                    }
                },
            )
        }
    }

    fun addDailyHabit(title: String, subtitle: String, location: TaskLocation) {
        if (title.isBlank()) return
        updateData(refreshWidgets = true) { data ->
            data.copy(
                dailyHabits = data.dailyHabits + DailyHabit(
                    title = title.trim(),
                    subtitle = subtitle.trim(),
                    location = location,
                ),
            )
        }
        showBanner("Added constant daily to-do: ${title.trim()}.")
    }

    fun deleteDailyHabit(habitId: String) {
        updateData(refreshWidgets = true) { data ->
            data.copy(dailyHabits = data.dailyHabits.filterNot { it.id == habitId })
        }
    }

    // --- Food Tracker ---
    fun addFoodCatalogItem(
        name: String,
        calories: Int,
        proteinGrams: Int,
        servingLabel: String,
        healthTag: FoodHealthTag,
        isCommonlyEaten: Boolean,
    ) {
        if (name.isBlank() || calories < 0) return
        updateData { data ->
            data.copy(
                foodCatalog = listOf(
                    FoodItem(
                        name = name.trim(),
                        calories = calories,
                        proteinGrams = proteinGrams.coerceAtLeast(0),
                        servingLabel = servingLabel.trim().ifBlank { "1 serving" },
                        healthTag = healthTag,
                        isCommonlyEaten = isCommonlyEaten,
                    ),
                ) + data.foodCatalog,
            )
        }
        showBanner("Saved ${name.trim()} ($calories kcal) to Food catalog.")
    }

    fun toggleFoodCommonlyEaten(foodId: String) {
        updateData { data ->
            data.copy(
                foodCatalog = data.foodCatalog.map { item ->
                    if (item.id == foodId) item.copy(isCommonlyEaten = !item.isCommonlyEaten) else item
                },
            )
        }
    }

    fun deleteFoodCatalogItem(foodId: String) {
        updateData { data ->
            data.copy(foodCatalog = data.foodCatalog.filterNot { it.id == foodId })
        }
    }

    fun logFoodItem(food: FoodItem, mealSlot: MealSlot, servings: Float = 1f) {
        val todayIso = LocalDate.now().toString()
        val safeServings = servings.coerceIn(0.25f, 10f)
        val totalCals = (food.calories * safeServings).roundToInt()
        val totalProt = (food.proteinGrams * safeServings).roundToInt()
        updateData { data ->
            // Clear any skipped marker for this slot today if user logs food in it
            val filtered = data.foodLogs.filterNot {
                it.dateIso == todayIso && it.mealSlot == mealSlot && it.isSkipped
            }
            data.copy(
                foodLogs = listOf(
                    FoodLogEntry(
                        dateIso = todayIso,
                        mealSlot = mealSlot,
                        foodId = food.id,
                        foodName = food.name,
                        calories = totalCals,
                        proteinGrams = totalProt,
                        healthTag = food.healthTag,
                        servings = safeServings,
                        isSkipped = false,
                    ),
                ) + filtered,
            )
        }
        showBanner("Logged ${food.name} ($totalCals kcal • ${food.healthTag.label}).")
    }

    fun toggleSkipMeal(mealSlot: MealSlot) {
        val todayIso = LocalDate.now().toString()
        var markedSkipped = false
        updateData { data ->
            val existingSkip = data.foodLogs.firstOrNull {
                it.dateIso == todayIso && it.mealSlot == mealSlot && it.isSkipped
            }
            val nextLogs = if (existingSkip != null) {
                data.foodLogs.filterNot { it.id == existingSkip.id }
            } else {
                markedSkipped = true
                listOf(
                    FoodLogEntry(
                        dateIso = todayIso,
                        mealSlot = mealSlot,
                        foodName = "Skipped ${mealSlot.label}",
                        calories = 0,
                        proteinGrams = 0,
                        healthTag = FoodHealthTag.UNHEALTHY,
                        servings = 0f,
                        isSkipped = true,
                    ),
                ) + data.foodLogs
            }
            data.copy(foodLogs = nextLogs)
        }
        showBanner(
            if (markedSkipped) "Marked ${mealSlot.label} as skipped today."
            else "Removed skipped flag for ${mealSlot.label}.",
        )
    }

    fun deleteFoodLog(logId: String) {
        updateData { data ->
            data.copy(foodLogs = data.foodLogs.filterNot { it.id == logId })
        }
    }

    // --- Expense Manager ---
    fun addExpenseEntry(
        amount: Double,
        title: String,
        category: ExpenseCategory,
        moneySource: String,
        dateIso: String,
        note: String,
    ) {
        if (amount <= 0.0 || title.isBlank()) return
        val safeDate = dateIso.ifBlank { LocalDate.now().toString() }
        updateData { data ->
            data.copy(
                expenseEntries = listOf(
                    ExpenseEntry(
                        type = ExpenseEntryType.EXPENSE,
                        amount = amount,
                        title = title.trim(),
                        moneySource = moneySource.trim().ifBlank { "Dad (Monthly ₹1,000)" },
                        category = category,
                        dateIso = safeDate,
                        monthKey = safeDate.take(7),
                        note = note.trim(),
                    ),
                ) + data.expenseEntries,
            )
        }
        showBanner("Logged spend ${ExpenseEngine.formatRupees(amount)} on ${title.trim()}.")
    }

    fun addIncomeEntry(
        amount: Double,
        moneySource: String,
        title: String,
        dateIso: String,
        note: String,
    ) {
        if (amount <= 0.0 || moneySource.isBlank()) return
        val safeDate = dateIso.ifBlank { LocalDate.now().toString() }
        updateData { data ->
            data.copy(
                expenseEntries = listOf(
                    ExpenseEntry(
                        type = ExpenseEntryType.INCOME,
                        amount = amount,
                        title = title.trim().ifBlank { "Money from ${moneySource.trim()}" },
                        moneySource = moneySource.trim(),
                        category = ExpenseCategory.OTHER,
                        dateIso = safeDate,
                        monthKey = safeDate.take(7),
                        note = note.trim(),
                    ),
                ) + data.expenseEntries,
            )
        }
        showBanner("Added ${ExpenseEngine.formatRupees(amount)} from ${moneySource.trim()}.")
    }

    fun updateExpenseConfig(monthlyDadAllowance: Double?, dadAllowanceEnabled: Boolean?) {
        val today = LocalDate.now()
        updateData { data ->
            val updatedCfg = data.expenseConfig.copy(
                monthlyDadAllowance = monthlyDadAllowance ?: data.expenseConfig.monthlyDadAllowance,
                dadAllowanceEnabled = dadAllowanceEnabled ?: data.expenseConfig.dadAllowanceEnabled,
            )
            ExpenseEngine.ensureMonthlyDadAllowance(data.copy(expenseConfig = updatedCfg), today)
        }
        showBanner("Updated monthly Dad allowance settings.")
    }

    fun deleteExpenseEntry(entryId: String) {
        updateData { data ->
            data.copy(expenseEntries = data.expenseEntries.filterNot { it.id == entryId })
        }
    }

    // --- Home Workouts ---
    fun toggleWorkoutExercise(exerciseId: String) {
        val todayIso = LocalDate.now().toString()
        updateData(refreshWidgets = true) { data ->
            val nextExercises = data.workoutExercises.map { ex ->
                if (ex.id == exerciseId) {
                    val nextDone = if (ex.completedDateIso == todayIso) "" else todayIso
                    ex.copy(completedDateIso = nextDone)
                } else {
                    ex
                }
            }
            val allDoneToday = nextExercises.isNotEmpty() && nextExercises.all { it.completedDateIso == todayIso }
            val nextHabits = data.dailyHabits.map { h ->
                if (h.id == "habit_workouts" || h.linkedFeature == "WORKOUT") {
                    h.copy(completedDateIso = if (allDoneToday) todayIso else "")
                } else {
                    h
                }
            }
            val nextHistory = if (allDoneToday && todayIso !in data.workoutHistoryDates) {
                (data.workoutHistoryDates + todayIso).sortedDescending()
            } else {
                data.workoutHistoryDates
            }
            data.copy(
                workoutExercises = nextExercises,
                dailyHabits = nextHabits,
                workoutHistoryDates = nextHistory,
            )
        }
    }

    fun completeWorkoutSession() {
        val todayIso = LocalDate.now().toString()
        updateData(refreshWidgets = true) { data ->
            val nextExercises = data.workoutExercises.map { it.copy(completedDateIso = todayIso) }
            val nextHabits = data.dailyHabits.map { h ->
                if (h.id == "habit_workouts" || h.linkedFeature == "WORKOUT") {
                    h.copy(completedDateIso = todayIso)
                } else {
                    h
                }
            }
            val nextHistory = if (todayIso !in data.workoutHistoryDates) {
                (data.workoutHistoryDates + todayIso).sortedDescending()
            } else {
                data.workoutHistoryDates
            }
            val nextLogs = listOf(
                TimeLogEntry(
                    category = TimeCategory.EXERCISE,
                    label = "Home Workout Routine",
                    dateIso = todayIso,
                    durationMinutes = 20,
                ),
            ) + data.timeLogs
            data.copy(
                workoutExercises = nextExercises,
                dailyHabits = nextHabits,
                workoutHistoryDates = nextHistory,
                timeLogs = nextLogs,
            )
        }
        showBanner("Workout complete — marked Workouts daily habit done!")
    }

    fun addWorkoutExercise(
        name: String,
        targetSpec: String,
        notes: String,
        isTimerBased: Boolean,
        defaultSeconds: Int,
    ) {
        if (name.isBlank()) return
        updateData { data ->
            data.copy(
                workoutExercises = data.workoutExercises + WorkoutExercise(
                    name = name.trim(),
                    targetSpec = targetSpec.trim().ifBlank { "10-15 reps" },
                    notes = notes.trim(),
                    isTimerBased = isTimerBased,
                    defaultSeconds = if (isTimerBased) defaultSeconds.coerceAtLeast(10) else 0,
                ),
            )
        }
        showBanner("Added ${name.trim()} to Home Workouts.")
    }

    fun deleteWorkoutExercise(exerciseId: String) {
        updateData { data ->
            data.copy(workoutExercises = data.workoutExercises.filterNot { it.id == exerciseId })
        }
    }

    fun setActiveLocation(location: TaskLocation, notifyUser: Boolean = true) {
        updateData { data ->
            data.copy(activeLocation = location)
        }
        if (notifyUser) {
            triggerLocationReminder(location, showToastEvenIfEmpty = true)
        }
    }

    fun triggerLocationReminder(
        location: TaskLocation = _uiState.value.data.activeLocation,
        showToastEvenIfEmpty: Boolean = true,
    ) {
        val matching = _uiState.value.data.todos.filter {
            !it.isCompleted && (it.location == location || (location != TaskLocation.ANYWHERE && it.location == TaskLocation.ANYWHERE))
        }
        val exactMatching = _uiState.value.data.todos.filter {
            !it.isCompleted && it.location == location
        }
        if (exactMatching.isNotEmpty()) {
            val sent = locationManager.sendLocationReminderNotification(location, exactMatching)
            val suffix = if (sent) " (notification sent)" else ""
            showBanner("${location.reminderTitle}: ${exactMatching.size} reminder(s) due$suffix.")
        } else if (showToastEvenIfEmpty) {
            val msg = if (matching.isNotEmpty()) {
                "Location set to ${location.label}. ${matching.size} 'Anywhere' task(s) available."
            } else {
                "Location set to ${location.label}. No pending location tasks here."
            }
            showBanner(msg)
        }
    }

    fun setGpsAutoTracking(enabled: Boolean) {
        if (enabled && DayOrderEngine.isDateOnLeave(_uiState.value.data, LocalDate.now())) {
            showBanner("You are on leave today — location tracking stays paused.")
            return
        }
        if (enabled && !locationManager.hasLocationPermission()) {
            showBanner("Grant location permission to enable automatic GPS zone detection.")
            return
        }
        updateData { data ->
            data.copy(gpsAutoTrackingEnabled = enabled)
        }
        if (enabled) {
            startGpsUpdates(_uiState.value.data)
            showBanner("Live GPS zone tracking enabled.")
        } else {
            locationManager.stopGpsTracking()
            showBanner("Live GPS zone tracking paused.")
        }
    }

    fun saveZoneFromCurrentGps(location: TaskLocation, radiusMeters: Float) {
        locationManager.requestSingleFix(
            onFix = { reading ->
                _uiState.update { it.copy(lastGpsReading = reading) }
                saveZoneManual(location, reading.latitude, reading.longitude, radiusMeters)
                setActiveLocation(location, notifyUser = false)
            },
            onError = { errMsg ->
                showBanner(errMsg)
            },
        )
    }

    fun saveZoneManual(location: TaskLocation, latitude: Double, longitude: Double, radiusMeters: Float) {
        updateData { data ->
            val updatedZones = data.zonePoints.map { z ->
                if (z.location == location) {
                    z.copy(
                        latitude = latitude,
                        longitude = longitude,
                        radiusMeters = radiusMeters.coerceAtLeast(50f),
                        isConfigured = true,
                    )
                } else {
                    z
                }
            }
            data.copy(zonePoints = updatedZones)
        }
        val currentData = _uiState.value.data
        if (currentData.gpsAutoTrackingEnabled &&
            !DayOrderEngine.isDateOnLeave(currentData, LocalDate.now()) &&
            locationManager.hasLocationPermission()
        ) {
            startGpsUpdates(currentData)
        }
        showBanner("Saved ${location.label} coordinates (${"%.4f".format(latitude)}, ${"%.4f".format(longitude)}).")
    }

    fun clearZone(location: TaskLocation) {
        updateData { data ->
            data.copy(
                zonePoints = data.zonePoints.map { z ->
                    if (z.location == location) z.copy(latitude = 0.0, longitude = 0.0, isConfigured = false) else z
                },
            )
        }
        showBanner("Cleared ${location.label} coordinates.")
    }

    fun fetchWatchGpsFromBackend() {
        val current = _uiState.value.data
        if (DayOrderEngine.isDateOnLeave(current, LocalDate.now())) {
            showBanner("On leave today — smartwatch location evaluation paused.")
            return
        }
        viewModelScope.launch {
            val res = NotesSyncRepository.fetchLatestWatchGps(
                rawEndpoint = current.laptopSyncEndpoint,
                appSecret = current.appSecret,
            )
            res.fold(
                onSuccess = { reading ->
                    if (reading == null) {
                        showBanner("No watch GPS reading uploaded to cloud backend yet.")
                    } else {
                        _uiState.update { it.copy(lastGpsReading = reading) }
                        val detected = LocationReminderManager.evaluateSmartLocation(
                            latitude = reading.latitude,
                            longitude = reading.longitude,
                            speedMps = reading.speedMps,
                            zonePoints = current.zonePoints,
                            nowTime = LocalTime.now(),
                            timeWindows = current.locationTimeWindows,
                            isOnLeave = false,
                        )
                        if (detected != null) {
                            setActiveLocation(detected, notifyUser = true)
                        } else {
                            showBanner("Fetched ${reading.source} GPS (${"%.4f".format(reading.latitude)}, ${"%.4f".format(reading.longitude)}).")
                        }
                    }
                },
                onFailure = { err ->
                    showBanner(err.message ?: "Failed to fetch watch GPS.")
                },
            )
        }
    }

    private fun startGpsUpdates(data: FollowUpAppData) {
        locationManager.startGpsTracking(
            zonePoints = data.zonePoints,
            timeWindows = data.locationTimeWindows,
            isOnLeaveProvider = { DayOrderEngine.isDateOnLeave(_uiState.value.data, LocalDate.now()) },
            onReading = { reading ->
                _uiState.update { it.copy(lastGpsReading = reading) }
            },
            onZoneDetected = { detectedZone, _ ->
                if (_uiState.value.data.activeLocation != detectedZone) {
                    setActiveLocation(detectedZone, notifyUser = true)
                }
            },
        )
    }

    // --- Time Tracker ---
    fun selectTimerCategory(
        category: TimeCategory,
        label: String = "${category.label} Session",
        subjectId: String? = null,
    ) {
        updateData { data ->
            data.copy(
                activeTimer = data.activeTimer.copy(
                    category = category,
                    label = label,
                    subjectId = subjectId,
                ),
            )
        }
    }

    fun toggleTimerRunning() {
        updateData { data ->
            val current = data.activeTimer
            val nextTimer = if (current.isRunning) {
                val elapsed = computeTimerElapsedSeconds(current)
                current.copy(
                    isRunning = false,
                    accumulatedSeconds = elapsed,
                    startedAtEpochMillis = null,
                )
            } else {
                current.copy(
                    isRunning = true,
                    startedAtEpochMillis = System.currentTimeMillis(),
                )
            }
            data.copy(activeTimer = nextTimer)
        }
    }

    fun resetTimer() {
        updateData { data ->
            data.copy(
                activeTimer = data.activeTimer.copy(
                    isRunning = false,
                    accumulatedSeconds = 0L,
                    startedAtEpochMillis = null,
                ),
            )
        }
    }

    fun saveTimerSession() {
        val timer = _uiState.value.data.activeTimer
        val totalSecs = computeTimerElapsedSeconds(timer)
        val minutes = (totalSecs / 60f).roundToInt().coerceAtLeast(1)
        val nowTime = LocalTime.now()
        val timeStr = "%02d:%02d".format(nowTime.hour, nowTime.minute)

        updateData { data ->
            val entry = TimeLogEntry(
                category = timer.category,
                label = timer.label.ifBlank { timer.category.label },
                dateIso = LocalDate.now().toString(),
                durationMinutes = minutes,
                startTime = timeStr,
                subjectId = timer.subjectId,
            )
            data.copy(
                timeLogs = listOf(entry) + data.timeLogs,
                activeTimer = timer.copy(
                    isRunning = false,
                    accumulatedSeconds = 0L,
                    startedAtEpochMillis = null,
                ),
            )
        }
        showBanner("Logged ${minutes}m under ${timer.category.label}.")
    }

    fun addManualTimeLog(
        category: TimeCategory,
        label: String,
        durationMinutes: Int,
        subjectId: String? = null,
    ) {
        if (durationMinutes <= 0) return
        val nowTime = LocalTime.now()
        updateData { data ->
            data.copy(
                timeLogs = listOf(
                    TimeLogEntry(
                        category = category,
                        label = label.ifBlank { category.label },
                        dateIso = LocalDate.now().toString(),
                        durationMinutes = durationMinutes,
                        startTime = "%02d:%02d".format(nowTime.hour, nowTime.minute),
                        subjectId = subjectId,
                    ),
                ) + data.timeLogs,
            )
        }
        showBanner("Added ${durationMinutes}m ${category.label} log.")
    }

    // --- Syllabus ---
    fun toggleSyllabusTopic(
        subjectId: String,
        unitId: String,
        topicId: String,
        isCollegeMode: Boolean,
    ) {
        updateData { data ->
            data.copy(
                syllabi = data.syllabi.map { subj ->
                    if (subj.subjectId != subjectId) subj
                    else subj.copy(
                        units = subj.units.map { unit ->
                            if (unit.id != unitId) unit
                            else unit.copy(
                                topics = unit.topics.map { topic ->
                                    if (topic.id != topicId) topic
                                    else if (isCollegeMode) {
                                        topic.copy(isCollegeCompleted = !topic.isCollegeCompleted)
                                    } else {
                                        val nextPersonal = !topic.isPersonalCompleted
                                        topic.copy(isPersonalCompleted = nextPersonal, isCompleted = nextPersonal)
                                    }
                                },
                            )
                        },
                    )
                },
            )
        }
    }

    fun addSyllabusTopic(
        subjectId: String,
        unitId: String,
        title: String,
        examTag: String,
        estimatedMinutes: Int,
    ) {
        if (title.isBlank()) return
        updateData { data ->
            data.copy(
                syllabi = data.syllabi.map { subj ->
                    if (subj.subjectId != subjectId) subj
                    else subj.copy(
                        units = subj.units.map { unit ->
                            if (unit.id != unitId) unit
                            else unit.copy(
                                topics = unit.topics + SyllabusTopic(
                                    title = title.trim(),
                                    examTag = examTag.trim(),
                                    estimatedMinutes = estimatedMinutes.coerceAtLeast(10),
                                ),
                            )
                        },
                    )
                },
            )
        }
        showBanner("Added syllabus concept.")
    }

    fun addSyllabusUnitWithConcepts(
        subjectId: String,
        unitTitle: String,
        conceptsText: String,
    ) {
        val parts = conceptsText.split('\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return
        updateData { data ->
            data.copy(
                syllabi = data.syllabi.map { subj ->
                    if (subj.subjectId != subjectId) subj
                    else {
                        val unitNum = subj.units.size + 1
                        val unitId = "${subjectId}_u_${System.currentTimeMillis()}"
                        subj.copy(
                            units = subj.units + SyllabusUnit(
                                id = unitId,
                                unitNumber = unitNum,
                                title = unitTitle.trim(),
                                topics = parts.mapIndexed { idx, label ->
                                    SyllabusTopic(
                                        id = "${unitId}_t$idx",
                                        title = label,
                                    )
                                },
                            ),
                        )
                    }
                },
            )
        }
        showBanner("Added unit & ${parts.size} concept(s).")
    }

    // --- Shared Notes (Cloud / Render Sync) ---
    fun saveSharedNote(
        existingId: String?,
        title: String,
        content: String,
        subjectTag: String,
        isPinned: Boolean,
    ) {
        if (title.isBlank() && content.isBlank()) return
        val nowTime = LocalTime.now()
        val timeLabel = "Phone • %02d:%02d".format(nowTime.hour, nowTime.minute)
        updateData { data ->
            val updatedNotes = if (existingId != null) {
                data.sharedNotes.map { note ->
                    if (note.id == existingId) {
                        note.copy(
                            title = title.trim().ifBlank { "Untitled Note" },
                            content = content.trim(),
                            subjectTag = subjectTag.ifBlank { "General" },
                            sourceDevice = NoteDevice.PHONE,
                            syncStatus = NoteSyncStatus.PENDING_UPLOAD,
                            isPinned = isPinned,
                            updatedAtLabel = timeLabel,
                            updatedAtEpochMillis = System.currentTimeMillis(),
                        )
                    } else {
                        note
                    }
                }
            } else {
                listOf(
                    SharedNote(
                        title = title.trim().ifBlank { "Untitled Note" },
                        content = content.trim(),
                        subjectTag = subjectTag.ifBlank { "General" },
                        sourceDevice = NoteDevice.PHONE,
                        syncStatus = NoteSyncStatus.PENDING_UPLOAD,
                        isPinned = isPinned,
                        updatedAtLabel = timeLabel,
                    ),
                ) + data.sharedNotes
            }
            data.copy(sharedNotes = updatedNotes)
        }
        showBanner("Note saved on phone (Pending Sync).")
    }

    fun togglePinNote(noteId: String) {
        updateData { data ->
            data.copy(
                sharedNotes = data.sharedNotes.map {
                    if (it.id == noteId) {
                        it.copy(
                            isPinned = !it.isPinned,
                            syncStatus = NoteSyncStatus.PENDING_UPLOAD,
                            updatedAtEpochMillis = System.currentTimeMillis(),
                        )
                    } else {
                        it
                    }
                },
            )
        }
    }

    fun deleteSharedNote(noteId: String) {
        updateData { data ->
            data.copy(sharedNotes = data.sharedNotes.filterNot { it.id == noteId })
        }
    }

    fun updateSyncConfig(endpoint: String, appSecret: String) {
        updateData { data ->
            data.copy(
                laptopSyncEndpoint = endpoint.trim(),
                appSecret = appSecret.trim(),
            )
        }
    }

    fun testNotesServerConnection() {
        val current = _uiState.value.data
        viewModelScope.launch {
            val result = NotesSyncRepository.testConnection(
                rawEndpoint = current.laptopSyncEndpoint,
                appSecret = current.appSecret,
            )
            result.fold(
                onSuccess = { msg -> showBanner(msg) },
                onFailure = { err -> showBanner(err.message ?: "Connection test failed.") },
            )
        }
    }

    fun syncNotesWithLaptop() {
        debouncedSyncJob?.cancel()
        viewModelScope.launch {
            syncAllWithCloud(showBannerOnResult = true)
        }
    }

    // --- Journal Diary ---
    fun saveJournalEntry(
        existingId: String?,
        dateIso: String,
        title: String,
        mood: JournalMood,
        highlights: String,
        gratitude: String,
        tomorrowFocus: String,
        body: String,
    ) {
        if (title.isBlank() && body.isBlank()) return
        updateData { data ->
            val updated = if (existingId != null) {
                data.journalEntries.map { entry ->
                    if (entry.id == existingId) {
                        entry.copy(
                            dateIso = dateIso,
                            title = title.trim().ifBlank { "Daily Reflection" },
                            mood = mood,
                            highlights = highlights.trim(),
                            gratitude = gratitude.trim(),
                            tomorrowFocus = tomorrowFocus.trim(),
                            body = body.trim(),
                        )
                    } else {
                        entry
                    }
                }
            } else {
                listOf(
                    JournalEntry(
                        id = UUID.randomUUID().toString(),
                        dateIso = dateIso,
                        title = title.trim().ifBlank { "Daily Reflection" },
                        mood = mood,
                        highlights = highlights.trim(),
                        gratitude = gratitude.trim(),
                        tomorrowFocus = tomorrowFocus.trim(),
                        body = body.trim(),
                    ),
                ) + data.journalEntries
            }
            data.copy(journalEntries = updated.sortedByDescending { it.dateIso })
        }
        showBanner("Journal entry saved.")
    }

    fun deleteJournalEntry(entryId: String) {
        updateData { data ->
            data.copy(journalEntries = data.journalEntries.filterNot { it.id == entryId })
        }
    }

    // --- Contacts ---
    fun addClassmate(
        name: String,
        rollNumber: String,
        section: String,
        roleTag: String,
        phone: String,
        email: String,
        commuteOrHostel: String,
        strengths: String,
        notes: String,
    ) {
        if (name.isBlank()) return
        updateData { data ->
            data.copy(
                classmates = listOf(
                    Classmate(
                        name = name.trim(),
                        rollNumber = rollNumber.trim(),
                        section = section.trim(),
                        roleTag = roleTag.trim().ifBlank { "Contact" },
                        phone = phone.trim(),
                        email = email.trim(),
                        commuteOrHostel = commuteOrHostel.trim(),
                        strengths = strengths.trim(),
                        notes = notes.trim(),
                    ),
                ) + data.classmates,
            )
        }
        showBanner("Added ${name.trim()} to Contact.")
    }

    fun deleteClassmate(classmateId: String) {
        updateData { data ->
            data.copy(classmates = data.classmates.filterNot { it.id == classmateId })
        }
    }

    // --- Reset & AI Coach ---
    fun resetPlaceholderData() {
        debouncedSyncJob?.cancel()
        localRevision++
        val reset = repository.resetToSeedData()
        _uiState.update {
            buildInitialState(reset).copy(bannerMessage = "Reset all modules to clean defaults.")
        }
        ClassWidgetProvider.updateAllWidgets(getApplication())
    }

    fun openCoachSheet(prefillWithContext: Boolean = false) {
        val prompt = if (prefillWithContext) buildCoachSummaryPrompt() else null
        _uiState.update { it.copy(isCoachSheetOpen = true, coachPrefillPrompt = prompt) }
    }

    fun closeCoachSheet() {
        _uiState.update { it.copy(isCoachSheetOpen = false, coachPrefillPrompt = null) }
    }

    fun consumeCoachPrefill() {
        _uiState.update { it.copy(coachPrefillPrompt = null) }
    }

    private fun buildCoachSummaryPrompt(): String {
        val state = _uiState.value
        val att = state.attendanceSummary
        val pendingCount = state.data.todos.count { !it.isCompleted }
        val todayIso = LocalDate.now().toString()
        val expSummary = ExpenseEngine.computeExpenseSummary(state.data.expenseEntries, todayIso.take(7), todayIso)
        val nextExamText = state.nextExamCountdown?.let {
            val label = it.exam.customSubjectName.ifBlank { it.subject?.shortName ?: "" }
            "${it.exam.examType.label} $label in ${DayOrderEngine.formatDurationHms(it.remainingSeconds)}"
        } ?: "No upcoming exams"

        return """
            Hold me accountable based on my current status:
            - Today: ${state.classStatusNow.statusHeadline} (${state.classStatusNow.statusSubtext})
            - Attendance (Manual): ${"%.1f".format(att.overallPercent)}%
            - Next Exam: $nextExamText
            - Pending To-Dos: $pendingCount (currently at ${state.data.activeLocation.label})
            - Wallet Balance: ${ExpenseEngine.formatRupees(expSummary.availableBalance)} (Spent this month: ${ExpenseEngine.formatRupees(expSummary.monthSpent)})
            Give me 3 direct action items for today.
        """.trimIndent()
    }
}
