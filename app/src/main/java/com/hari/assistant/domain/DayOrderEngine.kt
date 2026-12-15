package com.hari.assistant.domain

import com.hari.assistant.model.ClassPeriod
import com.hari.assistant.model.CollegeLeaveCycleRule
import com.hari.assistant.model.DayOrderConfig
import com.hari.assistant.model.ExamGapDay
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.ExamItem
import com.hari.assistant.model.ExamPauseMode
import com.hari.assistant.model.ExamType
import com.hari.assistant.model.FollowUpAppData
import com.hari.assistant.model.LeaveType
import com.hari.assistant.model.SubjectInfo
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.max

enum class DayScheduleStatus(val label: String) {
    ACTIVE("Regular Day"),
    WEEKEND("Sunday Off"),
    COLLEGE_LEAVE("College Leave"),
    EXAM_PAUSED("Exam Paused"),
}

data class DayScheduleInfo(
    val date: LocalDate,
    val status: DayScheduleStatus,
    val dayOrder: Int?, // 1..cycleLength when ACTIVE
    val rotatedSlotOrder: Int?, // Day Order rotated/affected on COLLEGE_LEAVE
    val examPauseReason: String? = null,
    val examOnDay: ExamItem? = null,
    val gapDayInfo: ExamGapDay? = null,
    val leaveType: LeaveType? = null,
    val periods: List<ClassPeriod> = emptyList(),
)

data class ResolvedClassSlot(
    val period: ClassPeriod,
    val subject: SubjectInfo,
    val date: LocalDate,
    val dayOrder: Int,
) {
    val startDateTime: LocalDateTime
        get() = LocalDateTime.of(date, LocalTime.parse(period.startTime))

    val endDateTime: LocalDateTime
        get() = LocalDateTime.of(date, LocalTime.parse(period.endTime))
}

data class ClassStatusNow(
    val todaySchedule: DayScheduleInfo,
    val currentClass: ResolvedClassSlot?,
    val remainingSecondsInCurrent: Long,
    val currentProgressFraction: Float,
    val nextClass: ResolvedClassSlot?,
    val secondsUntilNext: Long,
    val statusHeadline: String,
    val statusSubtext: String,
)

data class SubjectAttendanceStat(
    val subject: SubjectInfo,
    val attended: Int,
    val total: Int,
    val projectedAttended: Int,
    val projectedTotal: Int,
    val safeToSkip: Int,
    val classesNeeded: Int,
    val overridePercent: Float = 100f,
) {
    val percent: Float
        get() = overridePercent

    val projectedPercent: Float
        get() = overridePercent
}

data class AttendanceSummary(
    val attended: Int,
    val total: Int,
    val projectedAttended: Int,
    val projectedTotal: Int,
    val targetPercent: Int,
    val subjectStats: List<SubjectAttendanceStat>,
    val unannouncedLeaveCount: Int,
    val collegeLeaveCount: Int,
    val upcomingLeaveCount: Int,
    val manualOverallPercent: Float = 100f,
) {
    val overallPercent: Float
        get() = manualOverallPercent

    val projectedPercent: Float
        get() = manualOverallPercent
}

data class NextExamCountdown(
    val exam: ExamItem,
    val subject: SubjectInfo?,
    val remainingSeconds: Long,
    val isOngoing: Boolean,
    val isPhaseStartPlaceholder: Boolean = false,
)

private data class ExamDetailMatch(
    val reason: String,
    val examOnDay: ExamItem? = null,
    val gapDayInfo: ExamGapDay? = null,
)

object DayOrderEngine {

    fun isWeekend(date: LocalDate, config: DayOrderConfig): Boolean {
        return date.dayOfWeek == DayOfWeek.SUNDAY ||
            (!config.includeSaturday && date.dayOfWeek == DayOfWeek.SATURDAY)
    }

    fun isDateOnLeave(data: FollowUpAppData, date: LocalDate): Boolean {
        if (isWeekend(date, data.config)) return true
        val record = data.attendanceRecords[date.toString()]
        return record?.leaveType == LeaveType.COLLEGE_LEAVE ||
            record?.leaveType == LeaveType.UNANNOUNCED_LEAVE ||
            record?.leaveType == LeaveType.UPCOMING_LEAVE
    }

    private fun examDetailForDate(
        date: LocalDate,
        data: FollowUpAppData,
        referenceToday: LocalDate,
        subjectMap: Map<String, SubjectInfo>,
    ): ExamDetailMatch? {
        val dateStr = date.toString()
        val examOnDay = data.exams.firstOrNull { it.pausesDayCycle && it.dateIso == dateStr }
        if (examOnDay != null) {
            val subjName = examOnDay.customSubjectName.ifBlank {
                subjectMap[examOnDay.subjectId]?.shortName
                    ?: subjectMap[examOnDay.subjectId]?.name
                    ?: examOnDay.subjectId
            }
            val titlePart = examOnDay.title.takeIf { it.isNotBlank() }?.let { " — $it" } ?: ""
            return ExamDetailMatch(
                reason = "${examOnDay.examType.label}: $subjName$titlePart",
                examOnDay = examOnDay,
            )
        }

        val gapEntry = data.examGapSchedules[dateStr]
        if (gapEntry != null) {
            return when (gapEntry.mode) {
                ExamGapMode.REGULAR_CLASS -> null
                ExamGapMode.COACHING_CLASS -> {
                    val subj = subjectMap[gapEntry.coachingSubjectId]
                    val label = gapEntry.coachingSubjectName.ifBlank {
                        subj?.name ?: subj?.shortName ?: "Exam Subject"
                    }
                    ExamDetailMatch(
                        reason = "Coaching Class: $label",
                        gapDayInfo = gapEntry,
                    )
                }
                ExamGapMode.STUDY_HOLIDAY -> ExamDetailMatch(
                    reason = "Exam Prep / Study Gap",
                    gapDayInfo = gapEntry,
                )
            }
        }

        val record = data.attendanceRecords[dateStr]
        if (record?.isExamPausedDay == true) {
            return ExamDetailMatch(
                reason = record.examNote.ifBlank { "Exam Day (Cycle Paused)" },
            )
        }

        if (data.config.examPauseMode != ExamPauseMode.NONE) {
            val startDate = runCatching {
                data.config.examStartDateIso.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
            }.getOrNull() ?: referenceToday
            val endDate = runCatching {
                data.config.examEndDateIso.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
            }.getOrNull()

            val afterOrOnStart = !date.isBefore(startDate)
            val beforeOrOnEnd = endDate == null || !date.isAfter(endDate)
            if (afterOrOnStart && beforeOrOnEnd) {
                val hasTimetableForPhase = data.exams.any { it.pausesDayCycle }
                val suffix = if (hasTimetableForPhase) " (Gap / Prep Day)" else " (Timetable TBA)"
                return ExamDetailMatch(reason = "${data.config.examPauseMode.label}$suffix")
            }
        }
        return null
    }

    private fun consumesCycle(
        date: LocalDate,
        data: FollowUpAppData,
        referenceToday: LocalDate,
        subjectMap: Map<String, SubjectInfo>,
    ): Boolean {
        val config = data.config
        if (isWeekend(date, config)) return false
        if (examDetailForDate(date, data, referenceToday, subjectMap) != null) return false
        val record = data.attendanceRecords[date.toString()]
        if (record?.leaveType == LeaveType.COLLEGE_LEAVE) {
            return config.collegeLeaveRule == CollegeLeaveCycleRule.ROTATE_ADVANCE
        }
        return true
    }

    fun resolveDaySchedule(
        data: FollowUpAppData,
        date: LocalDate,
        referenceToday: LocalDate = LocalDate.now(),
    ): DayScheduleInfo {
        val config = data.config
        val cycleLen = config.cycleLength.coerceIn(1, 6)
        val subjectMap = data.subjects.associateBy { it.id }
        val anchorDate = runCatching { LocalDate.parse(config.anchorDateIso) }
            .getOrElse { referenceToday }
        var pointer = ((config.anchorDayOrder - 1) % cycleLen + cycleLen) % cycleLen

        val daysDiff = ChronoUnit.DAYS.between(anchorDate, date)
        if (daysDiff > 0) {
            var cursor = anchorDate
            while (cursor.isBefore(date)) {
                if (consumesCycle(cursor, data, referenceToday, subjectMap)) {
                    pointer = (pointer + 1) % cycleLen
                }
                cursor = cursor.plusDays(1)
            }
        } else if (daysDiff < 0) {
            var cursor = anchorDate
            while (cursor.isAfter(date)) {
                cursor = cursor.minusDays(1)
                if (consumesCycle(cursor, data, referenceToday, subjectMap)) {
                    pointer = (pointer - 1 + cycleLen) % cycleLen
                }
            }
        }

        val record = data.attendanceRecords[date.toString()]
        val examDetail = examDetailForDate(date, data, referenceToday, subjectMap)

        if (isWeekend(date, config)) {
            return DayScheduleInfo(
                date = date,
                status = DayScheduleStatus.WEEKEND,
                dayOrder = null,
                rotatedSlotOrder = null,
                examOnDay = examDetail?.examOnDay,
                leaveType = record?.leaveType,
            )
        }

        if (examDetail != null) {
            return DayScheduleInfo(
                date = date,
                status = DayScheduleStatus.EXAM_PAUSED,
                dayOrder = null,
                rotatedSlotOrder = null,
                examPauseReason = examDetail.reason,
                examOnDay = examDetail.examOnDay,
                gapDayInfo = examDetail.gapDayInfo,
                leaveType = record?.leaveType,
            )
        }

        if (record?.leaveType == LeaveType.COLLEGE_LEAVE) {
            return DayScheduleInfo(
                date = date,
                status = DayScheduleStatus.COLLEGE_LEAVE,
                dayOrder = null,
                rotatedSlotOrder = pointer + 1,
                leaveType = LeaveType.COLLEGE_LEAVE,
            )
        }

        val resolvedOrder = pointer + 1
        val dayPeriods = data.periods
            .filter { it.dayOrder == resolvedOrder }
            .sortedBy { LocalTime.parse(it.startTime) }

        return DayScheduleInfo(
            date = date,
            status = DayScheduleStatus.ACTIVE,
            dayOrder = resolvedOrder,
            rotatedSlotOrder = null,
            leaveType = record?.leaveType,
            periods = dayPeriods,
        )
    }

    fun resolveUpcomingRotation(
        data: FollowUpAppData,
        startDate: LocalDate = LocalDate.now(),
        daysCount: Int = 10,
        referenceToday: LocalDate = startDate,
    ): List<DayScheduleInfo> {
        return (0 until daysCount).map { offset ->
            resolveDaySchedule(
                data = data,
                date = startDate.plusDays(offset.toLong()),
                referenceToday = referenceToday,
            )
        }
    }

    fun resolveClassStatusNow(
        data: FollowUpAppData,
        now: LocalDateTime,
        referenceToday: LocalDate = now.toLocalDate(),
    ): ClassStatusNow {
        val today = now.toLocalDate()
        val nowTime = now.toLocalTime()
        val todaySchedule = resolveDaySchedule(data, today, referenceToday)
        val subjectMap = data.subjects.associateBy { it.id }

        var currentSlot: ResolvedClassSlot? = null
        var remainingSeconds = 0L
        var progress = 0f
        var nextSlot: ResolvedClassSlot? = null
        var secondsUntilNext = 0L

        if (todaySchedule.status == DayScheduleStatus.ACTIVE && todaySchedule.dayOrder != null) {
            val activePeriods = todaySchedule.periods
            val currentPeriod = activePeriods.firstOrNull { period ->
                val start = LocalTime.parse(period.startTime)
                val end = LocalTime.parse(period.endTime)
                !nowTime.isBefore(start) && nowTime.isBefore(end)
            }

            if (currentPeriod != null) {
                val subj = subjectMap[currentPeriod.subjectId]
                if (subj != null) {
                    currentSlot = ResolvedClassSlot(
                        period = currentPeriod,
                        subject = subj,
                        date = today,
                        dayOrder = todaySchedule.dayOrder,
                    )
                    val endDt = currentSlot.endDateTime
                    val totalSecs = max(1L, Duration.between(currentSlot.startDateTime, endDt).seconds)
                    remainingSeconds = max(0L, Duration.between(now, endDt).seconds)
                    progress = ((totalSecs - remainingSeconds).toFloat() / totalSecs.toFloat()).coerceIn(0f, 1f)
                }
            }

            val laterPeriodToday = activePeriods.firstOrNull { period ->
                LocalTime.parse(period.startTime).isAfter(nowTime)
            }
            if (laterPeriodToday != null) {
                val subj = subjectMap[laterPeriodToday.subjectId]
                if (subj != null) {
                    nextSlot = ResolvedClassSlot(
                        period = laterPeriodToday,
                        subject = subj,
                        date = today,
                        dayOrder = todaySchedule.dayOrder,
                    )
                    secondsUntilNext = max(0L, Duration.between(now, nextSlot.startDateTime).seconds)
                }
            }
        }

        if (nextSlot == null) {
            for (offset in 1..21) {
                val futureDate = today.plusDays(offset.toLong())
                val futureSchedule = resolveDaySchedule(data, futureDate, referenceToday)
                if (futureSchedule.status == DayScheduleStatus.ACTIVE &&
                    futureSchedule.dayOrder != null &&
                    futureSchedule.periods.isNotEmpty()
                ) {
                    val first = futureSchedule.periods.first()
                    val subj = subjectMap[first.subjectId]
                    if (subj != null) {
                        nextSlot = ResolvedClassSlot(
                            period = first,
                            subject = subj,
                            date = futureDate,
                            dayOrder = futureSchedule.dayOrder,
                        )
                        secondsUntilNext = max(0L, Duration.between(now, nextSlot.startDateTime).seconds)
                        break
                    }
                }
            }
        }

        val (headline, subtext) = when {
            currentSlot != null -> {
                "Day ${todaySchedule.dayOrder} • In Class" to currentSlot.subject.shortName
            }
            todaySchedule.status == DayScheduleStatus.EXAM_PAUSED -> {
                val ex = todaySchedule.examOnDay
                val gap = todaySchedule.gapDayInfo
                if (ex != null) {
                    val subjLabel = ex.customSubjectName.ifBlank {
                        subjectMap[ex.subjectId]?.name ?: ex.subjectId
                    }
                    "Exam Day • ${ex.examType.label}" to "$subjLabel (${ex.startTime}–${ex.endTime})"
                } else if (gap?.mode == ExamGapMode.COACHING_CLASS) {
                    val subjLabel = gap.coachingSubjectName.ifBlank {
                        subjectMap[gap.coachingSubjectId]?.name ?: "Exam Subject"
                    }
                    "Coaching Class Day" to subjLabel
                } else {
                    "Day Cycle Paused" to (todaySchedule.examPauseReason ?: "Exams ongoing")
                }
            }
            todaySchedule.status == DayScheduleStatus.COLLEGE_LEAVE -> {
                val rotatedText = todaySchedule.rotatedSlotOrder?.let { " • D$it rotated" } ?: ""
                "College Leave$rotatedText" to "No classes today"
            }
            todaySchedule.status == DayScheduleStatus.WEEKEND -> {
                "Sunday Off" to "Cycle resumes next working day"
            }
            todaySchedule.leaveType == LeaveType.UNANNOUNCED_LEAVE -> {
                "Day ${todaySchedule.dayOrder} • On Leave" to "Marked Personal Leave today"
            }
            nextSlot != null && nextSlot.date == today -> {
                "Day ${todaySchedule.dayOrder} • Outside Class Hours" to
                    "Next: ${nextSlot.subject.shortName} at ${nextSlot.period.startTime}"
            }
            else -> {
                val dayTag = todaySchedule.dayOrder?.let { "Day $it • " } ?: ""
                "${dayTag}Outside Class Hours" to "Tap to set what you are doing right now"
            }
        }

        return ClassStatusNow(
            todaySchedule = todaySchedule,
            currentClass = currentSlot,
            remainingSecondsInCurrent = remainingSeconds,
            currentProgressFraction = progress,
            nextClass = nextSlot,
            secondsUntilNext = secondsUntilNext,
            statusHeadline = headline,
            statusSubtext = subtext,
        )
    }

    fun computeAttendanceSummary(
        data: FollowUpAppData,
        referenceToday: LocalDate = LocalDate.now(),
    ): AttendanceSummary {
        var unannouncedCount = 0
        var collegeLeaveCount = 0
        var upcomingLeaveCount = 0

        for (record in data.attendanceRecords.values) {
            val date = runCatching { LocalDate.parse(record.dateIso) }.getOrNull() ?: continue
            when (record.leaveType) {
                LeaveType.COLLEGE_LEAVE -> collegeLeaveCount++
                LeaveType.UNANNOUNCED_LEAVE -> if (!date.isAfter(referenceToday)) unannouncedCount++
                LeaveType.UPCOMING_LEAVE -> if (date.isAfter(referenceToday)) upcomingLeaveCount++
                null -> Unit
            }
        }

        val manualPct = data.config.manualAttendancePercent.coerceIn(0.0, 100.0).toFloat()
        val target = data.config.attendanceTargetPercent.coerceIn(50, 95)
        val subjectStats = data.subjects.map { subj ->
            SubjectAttendanceStat(
                subject = subj,
                attended = 0,
                total = 0,
                projectedAttended = 0,
                projectedTotal = 0,
                safeToSkip = 0,
                classesNeeded = 0,
                overridePercent = manualPct,
            )
        }

        return AttendanceSummary(
            attended = 0,
            total = 0,
            projectedAttended = 0,
            projectedTotal = 0,
            targetPercent = target,
            subjectStats = subjectStats,
            unannouncedLeaveCount = unannouncedCount,
            collegeLeaveCount = collegeLeaveCount,
            upcomingLeaveCount = upcomingLeaveCount,
            manualOverallPercent = manualPct,
        )
    }

    fun resolveNextExam(
        data: FollowUpAppData,
        now: LocalDateTime,
    ): NextExamCountdown? {
        val subjectMap = data.subjects.associateBy { it.id }
        val candidates = data.exams.mapNotNull { exam ->
            val date = runCatching { LocalDate.parse(exam.dateIso) }.getOrNull() ?: return@mapNotNull null
            val start = runCatching { LocalTime.parse(exam.startTime) }.getOrNull() ?: return@mapNotNull null
            val end = runCatching { LocalTime.parse(exam.endTime) }.getOrNull() ?: return@mapNotNull null
            val startDt = LocalDateTime.of(date, start)
            val endDt = LocalDateTime.of(date, end)
            if (now.isBefore(endDt)) {
                val ongoing = !now.isBefore(startDt) && now.isBefore(endDt)
                val targetDt = if (ongoing) endDt else startDt
                val secs = max(0L, Duration.between(now, targetDt).seconds)
                NextExamCountdown(
                    exam = exam,
                    subject = subjectMap[exam.subjectId],
                    remainingSeconds = secs,
                    isOngoing = ongoing,
                )
            } else {
                null
            }
        }

        val nearestExam = candidates.minByOrNull {
            LocalDateTime.of(
                LocalDate.parse(it.exam.dateIso),
                LocalTime.parse(it.exam.startTime),
            )
        }

        if (data.config.examPauseMode != ExamPauseMode.NONE && data.config.examStartDateIso.isNotBlank()) {
            val startDate = runCatching { LocalDate.parse(data.config.examStartDateIso) }.getOrNull()
            if (startDate != null) {
                val windowStartDt = LocalDateTime.of(startDate, LocalTime.of(9, 15))
                if (now.isBefore(windowStartDt)) {
                    val nearestStartDt = nearestExam?.let {
                        LocalDateTime.of(LocalDate.parse(it.exam.dateIso), LocalTime.parse(it.exam.startTime))
                    }
                    if (nearestStartDt == null || windowStartDt.isBefore(nearestStartDt)) {
                        val synthetic = ExamItem(
                            id = "exam_window_start",
                            subjectId = "",
                            customSubjectName = "${data.config.examPauseMode.label} Start Date",
                            title = "Detailed subject timetable TBA",
                            examType = if (data.config.examPauseMode == ExamPauseMode.CIA) ExamType.CIA_1 else ExamType.SEMESTER,
                            dateIso = startDate.toString(),
                            startTime = "09:15",
                            endTime = "12:15",
                            hall = "",
                            seat = "",
                            pausesDayCycle = true,
                        )
                        return NextExamCountdown(
                            exam = synthetic,
                            subject = null,
                            remainingSeconds = max(0L, Duration.between(now, windowStartDt).seconds),
                            isOngoing = false,
                            isPhaseStartPlaceholder = true,
                        )
                    }
                }
            }
        }

        return nearestExam
    }

    fun formatDurationHms(totalSeconds: Long): String {
        val clamped = max(0L, totalSeconds)
        val days = clamped / 86400
        val hours = (clamped % 86400) / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return when {
            days > 0 -> "${days}d ${hours}h ${minutes}m ${seconds}s"
            hours > 0 -> "%d:%02d:%02d".format(hours, minutes, seconds)
            else -> "%02d:%02d".format(minutes, seconds)
        }
    }
}
