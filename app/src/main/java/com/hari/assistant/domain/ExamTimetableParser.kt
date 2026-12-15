package com.hari.assistant.domain

import com.hari.assistant.model.DayOrderConfig
import com.hari.assistant.model.ExamGapDay
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.ExamType
import com.hari.assistant.model.SubjectInfo
import java.time.LocalDate
import java.util.UUID

data class ParsedExamDraft(
    val id: String = UUID.randomUUID().toString(),
    val subjectId: String,
    val customSubjectName: String,
    val title: String,
    val examType: ExamType,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val hall: String = "",
    val seat: String = "",
)

object ExamTimetableParser {

    private val months = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12,
    )

    private fun toIsoDateOrNull(year: Int, month: Int, day: Int): String? {
        val fullYear = if (year < 100) 2000 + year else year
        return runCatching { LocalDate.of(fullYear, month, day).toString() }.getOrNull()
    }

    fun extractDateIsoFromLine(line: String, fallbackYear: Int = LocalDate.now().year): String? {
        val isoRegex = Regex("""\b(20\d{2})[-/.](\d{1,2})[-/.](\d{1,2})\b""")
        isoRegex.find(line)?.let { m ->
            return toIsoDateOrNull(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        }

        val dmyRegex = Regex("""\b(\d{1,2})[-/.](\d{1,2})[-/.](\d{2,4})\b""")
        dmyRegex.find(line)?.let { m ->
            return toIsoDateOrNull(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
        }

        val dMonRegex = Regex("""\b(\d{1,2})\s+([a-zA-Z]{3,9})(?:\s*,?\s*(20\d{2}))?\b""")
        dMonRegex.find(line)?.let { m ->
            val mon = months[m.groupValues[2].lowercase()]
            if (mon != null) {
                val yr = m.groupValues[3].toIntOrNull() ?: fallbackYear
                return toIsoDateOrNull(yr, mon, m.groupValues[1].toInt())
            }
        }

        val monDRegex = Regex("""\b([a-zA-Z]{3,9})\s+(\d{1,2})(?:\s*,?\s*(20\d{2}))?\b""")
        monDRegex.find(line)?.let { m ->
            val mon = months[m.groupValues[1].lowercase()]
            if (mon != null) {
                val yr = m.groupValues[3].toIntOrNull() ?: fallbackYear
                return toIsoDateOrNull(yr, mon, m.groupValues[2].toInt())
            }
        }

        return null
    }

    private fun to24h(hourStr: String, minStr: String, meridiem: String): String {
        var h = hourStr.toIntOrNull() ?: 9
        val m = minStr.toIntOrNull() ?: 0
        when (meridiem.uppercase()) {
            "PM" -> if (h < 12) h += 12
            "AM" -> if (h == 12) h = 0
        }
        return "%02d:%02d".format(h.coerceIn(0, 23), m.coerceIn(0, 59))
    }

    fun extractTimeRangeFromLine(line: String, defaultExamType: ExamType): Pair<String, String> {
        val rangeRegex = Regex(
            """\b(\d{1,2})[:.](\d{2})\s*(AM|PM)?\s*(?:-|–|to)\s*(\d{1,2})[:.](\d{2})\s*(AM|PM)?\b""",
            RegexOption.IGNORE_CASE,
        )
        rangeRegex.find(line)?.let { m ->
            val endMer = m.groupValues[6].ifBlank { m.groupValues[3] }
            var startMer = m.groupValues[3]
            if (startMer.isBlank() && endMer.isNotBlank()) {
                val sh = m.groupValues[1].toIntOrNull() ?: 9
                val eh = m.groupValues[4].toIntOrNull() ?: 12
                startMer = if (sh <= eh) endMer else "AM"
            }
            return to24h(m.groupValues[1], m.groupValues[2], startMer) to
                to24h(m.groupValues[4], m.groupValues[5], endMer)
        }

        if (Regex("""\bAN\b|\bAFTERNOON\b""", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
            return "13:30" to "16:30"
        }
        if (Regex("""\bFN\b|\bFORENOON\b""", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
            return "09:30" to "12:30"
        }

        return if (defaultExamType == ExamType.SEMESTER) {
            "10:00" to "13:00"
        } else {
            "09:30" to "11:00"
        }
    }

    fun detectExamType(text: String, fallback: ExamType = ExamType.CIA_1): ExamType {
        val lower = text.lowercase()
        return when {
            Regex("""cia[\s-]*1""").containsMatchIn(lower) -> ExamType.CIA_1
            Regex("""cia[\s-]*2""").containsMatchIn(lower) -> ExamType.CIA_2
            Regex("""cia[\s-]*3|model""").containsMatchIn(lower) -> ExamType.MODEL
            Regex("""sem(ester)?|end\s*sem""").containsMatchIn(lower) -> ExamType.SEMESTER
            Regex("""practical|lab\s*exam""").containsMatchIn(lower) -> ExamType.LAB
            else -> fallback
        }
    }

    fun matchSubject(line: String, subjects: List<SubjectInfo>): SubjectInfo? {
        val normalized = line.lowercase()
        for (subj in subjects) {
            val codes = subj.code.split('/').map { it.trim().lowercase() }.filter { it.length >= 3 }
            if (codes.any { normalized.contains(it) }) return subj
        }
        for (subj in subjects) {
            val shortLower = subj.shortName.lowercase()
            if (shortLower.length >= 2 && normalized.contains(shortLower)) return subj
            when (subj.id) {
                "progc" -> if (normalized.contains("programming in c") || normalized.contains("c prog")) return subj
                "mc" -> if (normalized.contains("matrices") || normalized.contains("calculus")) return subj
                "pfi" -> if (normalized.contains("physics")) return subj
                "eg" -> if (normalized.contains("graphics")) return subj
                "csei" -> if (normalized.contains("communication")) return subj
                "tamil" -> if (normalized.contains("tamil") || normalized.contains("தமிழர்")) return subj
            }
        }
        return null
    }

    fun parseText(
        rawText: String,
        subjects: List<SubjectInfo>,
        defaultExamType: ExamType = ExamType.CIA_1,
    ): List<ParsedExamDraft> {
        val globalType = detectExamType(rawText, defaultExamType)
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val results = mutableListOf<ParsedExamDraft>()

        for (line in lines) {
            val dateIso = extractDateIsoFromLine(line) ?: continue
            val lineType = detectExamType(line, globalType)
            val (start, end) = extractTimeRangeFromLine(line, lineType)
            val matched = matchSubject(line, subjects)

            val cleaned = line
                .replace(Regex("""\b20\d{2}[-/.]\d{1,2}[-/.]\d{1,2}\b"""), "")
                .replace(Regex("""\b\d{1,2}[-/.]\d{1,2}[-/.]\d{2,4}\b"""), "")
                .replace(Regex("""\b\d{1,2}[:.]\d{2}\s*(AM|PM)?\s*(?:-|–|to)\s*\d{1,2}[:.]\d{2}\s*(AM|PM)?\b""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\b(FN|AN|FORENOON|AFTERNOON)\b""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""[|,]+"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()

            results += ParsedExamDraft(
                subjectId = matched?.id ?: "",
                customSubjectName = if (matched != null) "" else cleaned.ifBlank { "Exam Paper" },
                title = matched?.name ?: cleaned.ifBlank { "Scheduled Exam" },
                examType = lineType,
                dateIso = dateIso,
                startTime = start,
                endTime = end,
                hall = "",
                seat = "",
            )
        }

        return results
    }

    fun detectExamGaps(
        drafts: List<ParsedExamDraft>,
        config: DayOrderConfig,
        subjects: List<SubjectInfo> = emptyList(),
    ): List<ExamGapDay> {
        val subjectMap = subjects.associateBy { it.id }
        val sorted = drafts
            .mapNotNull { d ->
                runCatching { LocalDate.parse(d.dateIso) }.getOrNull()?.let { it to d }
            }
            .sortedBy { it.first }

        if (sorted.size < 2) return emptyList()

        val examDates = sorted.map { it.first }.toSet()
        val gaps = mutableListOf<ExamGapDay>()

        for (i in 0 until sorted.size - 1) {
            val (currDate, _) = sorted[i]
            val (nextDate, nextDraft) = sorted[i + 1]
            var cursor = currDate.plusDays(1)
            var guard = 0
            while (cursor.isBefore(nextDate) && guard < 60) {
                guard++
                if (!examDates.contains(cursor) && !DayOrderEngine.isWeekend(cursor, config)) {
                    val subj = subjectMap[nextDraft.subjectId]
                    val subjName = nextDraft.customSubjectName.ifBlank {
                        subj?.name ?: nextDraft.title.ifBlank { nextDraft.subjectId }
                    }
                    gaps += ExamGapDay(
                        dateIso = cursor.toString(),
                        mode = ExamGapMode.COACHING_CLASS,
                        coachingSubjectId = nextDraft.subjectId,
                        coachingSubjectName = subjName,
                    )
                }
                cursor = cursor.plusDays(1)
            }
        }
        return gaps
    }
}
