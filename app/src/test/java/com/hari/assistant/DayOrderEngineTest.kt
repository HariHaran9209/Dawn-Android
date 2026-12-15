package com.hari.assistant

import com.hari.assistant.data.FollowUpRepository
import com.hari.assistant.domain.DayOrderEngine
import com.hari.assistant.domain.DayScheduleStatus
import com.hari.assistant.domain.ExamTimetableParser
import com.hari.assistant.domain.ParsedExamDraft
import com.hari.assistant.domain.SeedDataFactory
import com.hari.assistant.model.CollegeLeaveCycleRule
import com.hari.assistant.model.DayAttendanceRecord
import com.hari.assistant.model.DayOrderConfig
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.ExamItem
import com.hari.assistant.model.ExamPauseMode
import com.hari.assistant.model.ExamType
import com.hari.assistant.model.LeaveType
import com.hari.assistant.model.TodoCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.LocalDate
import java.time.LocalDateTime

class DayOrderEngineTest {

    private fun cleanMondaySeed(): Pair<LocalDate, com.hari.assistant.model.FollowUpAppData> {
        val monday = LocalDate.of(2026, 11, 2) // Monday
        val base = SeedDataFactory.createDefaultData(monday).copy(
            config = DayOrderConfig(
                cycleLength = 6,
                anchorDateIso = monday.toString(),
                anchorDayOrder = 1,
                includeSaturday = true,
                collegeLeaveRule = CollegeLeaveCycleRule.ROTATE_ADVANCE,
                examPauseMode = ExamPauseMode.NONE,
                examStartDateIso = "",
                examEndDateIso = "",
                attendanceTargetPercent = 75,
                manualAttendancePercent = 100.0,
            ),
            attendanceRecords = emptyMap(),
            exams = emptyList(),
            examGapSchedules = emptyMap(),
        )
        return monday to base
    }

    @Test
    fun regularSixDayCycleIncludesSaturdaysAndSkipsSundays() {
        val (monday, data) = cleanMondaySeed()

        assertEquals(1, DayOrderEngine.resolveDaySchedule(data, monday, monday).dayOrder)
        assertEquals(2, DayOrderEngine.resolveDaySchedule(data, monday.plusDays(1), monday).dayOrder)
        assertEquals(5, DayOrderEngine.resolveDaySchedule(data, monday.plusDays(4), monday).dayOrder)
        // Saturday is working day (Day 6), Sunday is off
        assertEquals(6, DayOrderEngine.resolveDaySchedule(data, monday.plusDays(5), monday).dayOrder)
        assertEquals(DayScheduleStatus.WEEKEND, DayOrderEngine.resolveDaySchedule(data, monday.plusDays(6), monday).status)
        // Next Monday wraps around to Day 1
        assertEquals(1, DayOrderEngine.resolveDaySchedule(data, monday.plusDays(7), monday).dayOrder)
    }

    @Test
    fun collegeLeaveRotatesDayCycleAndCarryForwardPreservesSlot() {
        val (monday, base) = cleanMondaySeed()
        val tuesday = monday.plusDays(1)
        val wednesday = monday.plusDays(2)

        val withLeaveRotate = base.copy(
            attendanceRecords = mapOf(
                tuesday.toString() to DayAttendanceRecord(
                    dateIso = tuesday.toString(),
                    leaveType = LeaveType.COLLEGE_LEAVE,
                ),
            ),
        )
        val tueInfo = DayOrderEngine.resolveDaySchedule(withLeaveRotate, tuesday, monday)
        assertEquals(DayScheduleStatus.COLLEGE_LEAVE, tueInfo.status)
        assertEquals(2, tueInfo.rotatedSlotOrder)
        assertEquals(3, DayOrderEngine.resolveDaySchedule(withLeaveRotate, wednesday, monday).dayOrder)

        val withCarryForward = withLeaveRotate.copy(
            config = withLeaveRotate.config.copy(collegeLeaveRule = CollegeLeaveCycleRule.CARRY_FORWARD),
        )
        assertEquals(2, DayOrderEngine.resolveDaySchedule(withCarryForward, wednesday, monday).dayOrder)
    }

    @Test
    fun examGapDetectionAssignsNextExamCoachingOrRegularClass() {
        val (monday, base) = cleanMondaySeed()
        val exam1 = monday.plusDays(1)
        val gapDay = monday.plusDays(2)
        val exam2 = monday.plusDays(3)

        val drafts = listOf(
            ParsedExamDraft(subjectId = "mc", customSubjectName = "", title = "M&C", examType = ExamType.CIA_1, dateIso = exam1.toString(), startTime = "09:30", endTime = "11:00"),
            ParsedExamDraft(subjectId = "pfi", customSubjectName = "", title = "Physics", examType = ExamType.CIA_1, dateIso = exam2.toString(), startTime = "09:30", endTime = "11:00"),
        )
        val gaps = ExamTimetableParser.detectExamGaps(drafts, base.config, base.subjects)
        assertEquals(1, gaps.size)
        assertEquals(gapDay.toString(), gaps[0].dateIso)
        assertEquals(ExamGapMode.COACHING_CLASS, gaps[0].mode)
        assertEquals("pfi", gaps[0].coachingSubjectId)

        val withCoaching = base.copy(
            exams = listOf(
                ExamItem(id = "e1", subjectId = "mc", title = "M&C", examType = ExamType.CIA_1, dateIso = exam1.toString(), startTime = "09:30", endTime = "11:00"),
                ExamItem(id = "e2", subjectId = "pfi", title = "PFI", examType = ExamType.CIA_1, dateIso = exam2.toString(), startTime = "09:30", endTime = "11:00"),
            ),
            examGapSchedules = gaps.associateBy { it.dateIso },
        )
        val coachingSched = DayOrderEngine.resolveDaySchedule(withCoaching, gapDay, monday)
        assertEquals(DayScheduleStatus.EXAM_PAUSED, coachingSched.status)
        assertEquals("pfi", coachingSched.gapDayInfo?.coachingSubjectId)

        val withRegular = withCoaching.copy(
            examGapSchedules = mapOf(gapDay.toString() to gaps[0].copy(mode = ExamGapMode.REGULAR_CLASS)),
        )
        val regularSched = DayOrderEngine.resolveDaySchedule(withRegular, gapDay, monday)
        assertEquals(DayScheduleStatus.ACTIVE, regularSched.status)
        assertEquals(2, regularSched.dayOrder)
    }

    @Test
    fun classStatusNowResolvesPaavaiTimetableCountdown() {
        val (monday, data) = cleanMondaySeed()
        val inClassNow = LocalDateTime.of(monday, java.time.LocalTime.of(10, 20, 0))
        val status = DayOrderEngine.resolveClassStatusNow(data, inClassNow, monday)

        assertNotNull(status.currentClass)
        assertEquals("pfi", status.currentClass?.subject?.id)
        assertEquals(2, status.currentClass?.period?.periodNumber)
        assertEquals(2100L, status.remainingSecondsInCurrent)
        assertNotNull(status.nextClass)
        assertEquals("phycmlab", status.nextClass?.subject?.id)
        assertEquals(2700L, status.secondsUntilNext)
    }

    @Test
    fun attendanceDefaultsTo100AndUsesManualPercent() {
        val (monday, base) = cleanMondaySeed()
        assertEquals(100f, DayOrderEngine.computeAttendanceSummary(base, monday).overallPercent, 0.01f)
        val manual = base.copy(config = base.config.copy(manualAttendancePercent = 93.5))
        assertEquals(93.5f, DayOrderEngine.computeAttendanceSummary(manual, monday).overallPercent, 0.01f)
    }

    @Test
    fun seedDataStartsCleanAndContainsFullSyllabus() {
        val seed = SeedDataFactory.createDefaultData(LocalDate.of(2026, 12, 15))
        assertTrue(seed.calendarNotes.isEmpty())
        assertTrue(seed.todos.isEmpty())
        assertTrue(seed.classmates.isEmpty())
        assertTrue(seed.sharedNotes.isEmpty())
        assertTrue(seed.journalEntries.isEmpty())
        assertTrue(seed.exams.isEmpty())
        assertTrue(seed.config.includeSaturday)
        assertEquals(100.0, seed.config.manualAttendancePercent, 0.01)
        assertTrue(seed.syllabi.any { it.subjectId == "mc" && it.totalPeriods == 60 && it.units.size == 5 })
        assertTrue(seed.syllabi.any { it.subjectId == "csei" && it.units[0].title.isEmpty() })
        assertTrue(seed.syllabi.any { it.subjectId == "cseilab" && it.units[0].topics.size == 8 })
        assertTrue(seed.syllabi.any { it.subjectId == "progc" && it.totalPeriods == 45 && it.units.size == 5 })
        assertTrue(seed.syllabi.any { it.subjectId == "pfi" && it.totalPeriods == 45 && it.units.size == 5 })
        assertTrue(seed.syllabi.any { it.subjectId == "phylab" })
        assertTrue(seed.syllabi.any { it.subjectId == "egeblab" })
        assertEquals(listOf("Workouts", "Medications", "Nasal Spray"), seed.dailyHabits.map { it.title })
        assertEquals(5, seed.foodCatalog.size)
        assertTrue(seed.foodCatalog.any { it.isCommonlyEaten })
        assertEquals(6, seed.workoutExercises.size)
        assertTrue(seed.workoutExercises.any { it.name == "Squats" && it.targetSpec == "12-15 reps" })
        assertTrue(seed.workoutExercises.any { it.name == "Plank" })
    }

    @Test
    fun repositoryPersistsDataAndTodoCategoriesCleanly() {
        val tempDir = Files.createTempDirectory("followup_repo_test").toFile()
        val repo = FollowUpRepository(tempDir)
        val initial = repo.load()
        assertEquals(6, initial.config.cycleLength)
        assertTrue(initial.todos.all { it.category == TodoCategory.ACADEMIC })
        repo.save(initial.copy(config = initial.config.copy(manualAttendancePercent = 95.0)))
        assertEquals(95.0, repo.load().config.manualAttendancePercent, 0.01)
    }
}
