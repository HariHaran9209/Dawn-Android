package com.hari.assistant.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import java.util.UUID

object FlexibleColorLongSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleColorLong", PrimitiveKind.LONG)

    override fun deserialize(decoder: Decoder): Long {
        val jsonDecoder = decoder as? JsonDecoder
        if (jsonDecoder != null) {
            val element = jsonDecoder.decodeJsonElement()
            if (element is JsonPrimitive) {
                if (!element.isString) {
                    return element.content.toLongOrNull() ?: 0xFF7AA7FFL
                }
                val raw = element.content.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
                val normalized = if (raw.length == 6) "FF$raw" else raw
                return normalized.toLongOrNull(16) ?: 0xFF7AA7FFL
            }
        }
        return decoder.decodeLong()
    }

    override fun serialize(encoder: Encoder, value: Long) {
        encoder.encodeLong(value)
    }
}

@Serializable
enum class CollegeLeaveCycleRule {
    /** College leave rotates/advances the cycle so the next working day takes the following Day Order. */
    ROTATE_ADVANCE,

    /** College leave carries forward the skipped Day Order to the next working day. */
    CARRY_FORWARD,
}

@Serializable
enum class ExamPauseMode(val label: String) {
    NONE("Regular Classes"),
    CIA("CIA Exams Ongoing"),
    SEMESTER("Semester Exams Ongoing"),
}

@Serializable
enum class ExamGapMode(val label: String) {
    COACHING_CLASS("Coaching Class"),
    REGULAR_CLASS("Regular Class"),
    STUDY_HOLIDAY("Prep / Study Gap"),
}

@Serializable
data class ExamGapDay(
    val dateIso: String,
    val mode: ExamGapMode = ExamGapMode.COACHING_CLASS,
    val coachingSubjectId: String = "",
    val coachingSubjectName: String = "",
)

@Serializable
data class DayOrderConfig(
    val cycleLength: Int = 6,
    val anchorDateIso: String,
    val anchorDayOrder: Int = 1,
    val includeSaturday: Boolean = true,
    val collegeLeaveRule: CollegeLeaveCycleRule = CollegeLeaveCycleRule.ROTATE_ADVANCE,
    val examPauseMode: ExamPauseMode = ExamPauseMode.NONE,
    val examStartDateIso: String = "",
    val examEndDateIso: String = "",
    val attendanceTargetPercent: Int = 75,
    val manualAttendancePercent: Double = 100.0,
)

@Serializable
data class SubjectInfo(
    val id: String,
    val code: String,
    val name: String,
    val shortName: String,
    val faculty: String,
    val defaultRoom: String = "",
    val credits: Int = 4,
    @Serializable(with = FlexibleColorLongSerializer::class)
    val colorHex: Long = 0xFF7AA7FF,
    val baselineAttended: Int = 0,
    val baselineTotal: Int = 0,
)

@Serializable
data class ClassPeriod(
    val id: String = UUID.randomUUID().toString(),
    val dayOrder: Int,
    val periodNumber: Int,
    val subjectId: String,
    val startTime: String, // HH:mm
    val endTime: String,   // HH:mm
    val room: String = "",
    val isLab: Boolean = false,
)

@Serializable
data class RoutineBlock(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startTime: String, // HH:mm
    val endTime: String,   // HH:mm
    val category: TimeCategory,
    val locationHint: String = "",
)

@Serializable
enum class LeaveType(val title: String, val description: String) {
    COLLEGE_LEAVE(
        title = "College Leave",
        description = "Declared holiday / college off — rotates the day cycle and pauses location tracking",
    ),
    UNANNOUNCED_LEAVE(
        title = "Personal Leave",
        description = "Personal absence (past or present) — pauses location tracking",
    ),
    UPCOMING_LEAVE(
        title = "Upcoming Leave (In Prior)",
        description = "Planned future absence — pauses location tracking on that day",
    ),
}

@Serializable
enum class PeriodAttendanceStatus(val shortLabel: String) {
    PRESENT("Present"),
    ABSENT("Absent"),
    ON_DUTY("OD"),
    CANCELLED("Off"),
}

@Serializable
data class DayAttendanceRecord(
    val dateIso: String,
    val leaveType: LeaveType? = null,
    val isExamPausedDay: Boolean = false,
    val examNote: String = "",
    val note: String = "",
    val periodStatuses: Map<String, PeriodAttendanceStatus> = emptyMap(),
)

@Serializable
enum class ExamType(val label: String) {
    CIA_1("CIA-1"),
    CIA_2("CIA-2"),
    MODEL("CIA-3 / Model"),
    SEMESTER("End Semester"),
    LAB("Practical / Lab"),
}

@Serializable
data class ExamItem(
    val id: String = UUID.randomUUID().toString(),
    val subjectId: String,
    val customSubjectName: String = "",
    val title: String,
    val examType: ExamType,
    val dateIso: String,
    val startTime: String, // HH:mm
    val endTime: String,   // HH:mm
    val hall: String = "",
    val seat: String = "",
    val pausesDayCycle: Boolean = true,
)

@Serializable
enum class CalendarEventCategory(val label: String, val emoji: String, val colorHex: Long) {
    PERSONAL("Personal", "⭐", 0xFFFFD54F),
    FAMILY("Family / Event", "🎉", 0xFFFF8A65),
    MOVIE_ENTERTAINMENT("Movies / Fun", "🎬", 0xFFCE93D8),
    REMINDER("Reminder", "🔔", 0xFF64B5F6),
    DEADLINE("Deadline", "📌", 0xFFFF7A90),
}

@Serializable
data class CalendarNote(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val title: String,
    val details: String = "",
    val time: String = "",
    val category: CalendarEventCategory = CalendarEventCategory.PERSONAL,
    val hasReminder: Boolean = true,
)

@Serializable
enum class TaskLocation(
    val label: String,
    val reminderTitle: String,
) {
    HOME("Home", "At Home"),
    OUTSIDE("Outside", "Outside"),
    BUS("Bus", "In the Bus"),
    COLLEGE("College", "At College"),
    LIBRARY("Library", "At Library"),
    ANYWHERE("Anywhere", "Anywhere"),
}

@Serializable
enum class TodoCategory(val label: String) {
    ACADEMIC("Academic"),
    LAB_ASSIGNMENT("Lab / Record"),
    EXAM_PREP("Exam Prep"),
    PERSONAL("Personal"),
    MISCELLANEOUS("Miscellaneous"),
}

@Serializable
enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
}

@Serializable
data class TodoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val details: String = "",
    val location: TaskLocation = TaskLocation.ANYWHERE,
    val category: TodoCategory = TodoCategory.ACADEMIC,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val subjectId: String? = null,
    val dueDateIso: String? = null,
    val dueTime: String? = null,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
enum class TimeCategory(val label: String, val dailyGoalMinutes: Int, val colorHex: Long) {
    SLEEP("Sleep", 450, 0xFF8C9EFF),
    STUDY("Study", 240, 0xFF69F0AE),
    CLASS("Classes", 300, 0xFF64B5F6),
    COMMUTE("Bus / Commute", 90, 0xFFFFB74D),
    PROJECT("Coding / Projects", 90, 0xFFCE93D8),
    EXERCISE("Fitness", 45, 0xFFFF8A65),
    LEISURE("Personal / Break", 120, 0xFF80CBC4),
}

data class WidgetActivityOption(
    val category: TimeCategory,
    val label: String,
    val emoji: String,
)

val WIDGET_ACTIVITY_OPTIONS = listOf(
    WidgetActivityOption(TimeCategory.SLEEP, "Sleeping", "😴"),
    WidgetActivityOption(TimeCategory.STUDY, "Studying", "📚"),
    WidgetActivityOption(TimeCategory.PROJECT, "Coding", "💻"),
    WidgetActivityOption(TimeCategory.COMMUTE, "In Bus", "🚌"),
    WidgetActivityOption(TimeCategory.EXERCISE, "Fitness", "🏃"),
    WidgetActivityOption(TimeCategory.LEISURE, "Break / Free", "☕"),
)

@Serializable
data class TimeLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val category: TimeCategory,
    val label: String,
    val dateIso: String,
    val durationMinutes: Int,
    val startTime: String = "",
    val subjectId: String? = null,
)

@Serializable
data class ActiveTimerState(
    val category: TimeCategory = TimeCategory.STUDY,
    val label: String = "Studying",
    val subjectId: String? = null,
    val isRunning: Boolean = false,
    val accumulatedSeconds: Long = 0L,
    val startedAtEpochMillis: Long? = null,
)

@Serializable
data class SyllabusTopic(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isCompleted: Boolean = false,
    val isCollegeCompleted: Boolean = false,
    val isPersonalCompleted: Boolean = false,
    val examTag: String = "",
    val estimatedMinutes: Int = 45,
)

@Serializable
data class SyllabusUnit(
    val id: String = UUID.randomUUID().toString(),
    val unitNumber: Int,
    val title: String,
    val topics: List<SyllabusTopic>,
)

@Serializable
data class SubjectSyllabus(
    val subjectId: String,
    val courseTitle: String = "",
    val totalPeriods: Int = 0,
    val units: List<SyllabusUnit>,
)

@Serializable
enum class NoteDevice(val label: String) {
    LAPTOP("Web / Laptop"),
    PHONE("Phone"),
}

@Serializable
enum class NoteSyncStatus(val label: String) {
    SYNCED("Synced"),
    PENDING_UPLOAD("Pending Sync"),
}

@Serializable
data class SharedNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val subjectTag: String = "General",
    val sourceDevice: NoteDevice = NoteDevice.PHONE,
    val syncStatus: NoteSyncStatus = NoteSyncStatus.SYNCED,
    val isPinned: Boolean = false,
    val updatedAtLabel: String,
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
)

@Serializable
enum class JournalMood(val label: String, val emoji: String) {
    FOCUSED("Focused", "🎯"),
    ENERGIZED("Energized", "⚡"),
    CALM("Calm", "🌿"),
    TIRED("Tired", "😴"),
    STRESSED("Stressed", "🌊"),
    GRATEFUL("Grateful", "✨"),
}

@Serializable
data class JournalEntry(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val title: String,
    val mood: JournalMood,
    val highlights: String,
    val gratitude: String = "",
    val tomorrowFocus: String = "",
    val body: String,
)

@Serializable
data class Classmate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val rollNumber: String = "",
    val section: String = "",
    val roleTag: String = "Contact",
    val phone: String = "",
    val email: String = "",
    val commuteOrHostel: String = "",
    val strengths: String = "",
    val notes: String = "",
)

@Serializable
data class LocationZonePoint(
    val location: TaskLocation,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float = 300f,
    val isConfigured: Boolean = false,
)

@Serializable
data class LocationTimeWindows(
    val homeEveningStart: String = "18:30",
    val homeMorningEnd: String = "08:00",
    val morningBusStart: String = "08:00",
    val morningBusEnd: String = "09:00",
    val collegeStart: String = "09:00",
    val collegeEnd: String = "16:30",
    val eveningBusStart: String = "16:30",
    val eveningBusEnd: String = "19:00",
)

@Serializable
data class DailyHabit(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String = "",
    val location: TaskLocation = TaskLocation.HOME,
    val completedDateIso: String = "",
    val linkedFeature: String = "",
)

@Serializable
enum class FoodHealthTag(val label: String) {
    HEALTHY("Healthy"),
    UNHEALTHY("Unhealthy"),
}

@Serializable
enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack"),
}

@Serializable
data class FoodItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val calories: Int,
    val proteinGrams: Int = 0,
    val servingLabel: String = "1 serving",
    val healthTag: FoodHealthTag = FoodHealthTag.HEALTHY,
    val isCommonlyEaten: Boolean = true,
)

@Serializable
data class FoodLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val mealSlot: MealSlot = MealSlot.SNACK,
    val foodId: String = "",
    val foodName: String,
    val calories: Int = 0,
    val proteinGrams: Int = 0,
    val healthTag: FoodHealthTag = FoodHealthTag.HEALTHY,
    val servings: Float = 1f,
    val isSkipped: Boolean = false,
    val timestampEpochMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class WorkoutExercise(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetSpec: String,
    val notes: String = "",
    val isTimerBased: Boolean = false,
    val defaultSeconds: Int = 0,
    val completedDateIso: String = "",
)

@Serializable
enum class ExpenseEntryType(val label: String) {
    INCOME("Money In"),
    EXPENSE("Spent"),
}

@Serializable
enum class ExpenseCategory(val label: String, val emoji: String) {
    FOOD("Food & Snacks", "🍔"),
    MOVIES_FUN("Movies & Outings", "🎬"),
    TRAVEL_BUS("Travel / Bus", "🚌"),
    COLLEGE_SUPPLIES("College / Books", "📚"),
    SHOPPING("Shopping", "🛍️"),
    HEALTH_MEDS("Health / Meds", "💊"),
    BILLS_RECHARGE("Bills / Recharge", "📱"),
    OTHER("Other", "💸"),
}

val INCOME_SOURCE_PRESETS = listOf(
    "Dad",
    "Mom / Family",
    "Friend",
    "Pocket Cash / Gift",
    "Cashback / Refund",
    "Freelance / Gig",
)

@Serializable
data class ExpenseEntry(
    val id: String = UUID.randomUUID().toString(),
    val type: ExpenseEntryType = ExpenseEntryType.EXPENSE,
    val amount: Double = 0.0,
    val title: String,
    val moneySource: String = "Dad (Constant Monthly)",
    val category: ExpenseCategory = ExpenseCategory.FOOD,
    val dateIso: String,
    val monthKey: String = "",
    val note: String = "",
    val isConstantMonthly: Boolean = false,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class ExpenseConfig(
    val monthlyDadAllowance: Double = 1000.0,
    val dadAllowanceEnabled: Boolean = true,
    val creditedMonths: List<String> = emptyList(),
)

@Serializable
data class FollowUpAppData(
    val config: DayOrderConfig,
    val subjects: List<SubjectInfo>,
    val periods: List<ClassPeriod>,
    val routineBlocks: List<RoutineBlock>,
    val attendanceRecords: Map<String, DayAttendanceRecord> = emptyMap(),
    val exams: List<ExamItem> = emptyList(),
    val examGapSchedules: Map<String, ExamGapDay> = emptyMap(),
    val calendarNotes: List<CalendarNote> = emptyList(),
    val todos: List<TodoItem> = emptyList(),
    val dailyHabits: List<DailyHabit> = emptyList(),
    val foodCatalog: List<FoodItem> = emptyList(),
    val foodLogs: List<FoodLogEntry> = emptyList(),
    val workoutExercises: List<WorkoutExercise> = emptyList(),
    val workoutHistoryDates: List<String> = emptyList(),
    val expenseEntries: List<ExpenseEntry> = emptyList(),
    val expenseConfig: ExpenseConfig = ExpenseConfig(),
    val timeLogs: List<TimeLogEntry> = emptyList(),
    val activeTimer: ActiveTimerState = ActiveTimerState(),
    val currentWidgetActivity: TimeCategory = TimeCategory.STUDY,
    val syllabi: List<SubjectSyllabus> = emptyList(),
    val sharedNotes: List<SharedNote> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val classmates: List<Classmate> = emptyList(),
    val activeLocation: TaskLocation = TaskLocation.HOME,
    val gpsAutoTrackingEnabled: Boolean = false,
    val laptopSyncEndpoint: String = "https://your-app.onrender.com",
    val appSecret: String = "",
    val lastSyncedLabel: String = "Not synced with cloud backend yet",
    val zonePoints: List<LocationZonePoint> = emptyList(),
    val locationTimeWindows: LocationTimeWindows = LocationTimeWindows(),
)
