package com.hari.assistant.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.hari.assistant.BuildConfig
import com.hari.assistant.domain.ExamTimetableParser
import com.hari.assistant.domain.ParsedExamDraft
import com.hari.assistant.model.ExamType
import com.hari.assistant.model.SubjectInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream

@Serializable
private data class GeminiOcrExamResponse(
    val examType: String = "CIA_1",
    val exams: List<GeminiOcrExamRow> = emptyList(),
)

@Serializable
private data class GeminiOcrExamRow(
    val dateIso: String = "",
    val subjectId: String = "",
    val subjectCode: String = "",
    val subjectName: String = "",
    val title: String = "",
    val examType: String = "CIA_1",
    val startTime: String = "09:30",
    val endTime: String = "11:00",
    val hall: String = "Exam Hall",
    val seat: String = "",
)

object ExamOcrHelper {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun extractFromImageUri(
        context: Context,
        uri: Uri,
        subjects: List<SubjectInfo>,
        defaultExamType: ExamType,
        api: GeminiApi = GeminiNetwork.createApi(),
    ): Result<List<ParsedExamDraft>> = withContext(Dispatchers.IO) {
        runCatching {
            if (BuildConfig.GEMINI_API_KEY.isBlank()) {
                error("Missing GEMINI_API_KEY in local.properties — paste timetable text below instead.")
            }

            val jpegBase64 = encodeUriToScaledBase64Jpeg(context, uri)
                ?: error("Could not read selected image.")

            val subjList = subjects.joinToString("\n") { s ->
                "- id: \"${s.id}\", code: \"${s.code}\", shortName: \"${s.shortName}\", name: \"${s.name}\""
            }

            val prompt = """
                Extract every exam row from this timetable image.
                Return ONLY valid JSON (no markdown) matching:
                {"examType":"CIA_1|CIA_2|MODEL|SEMESTER|LAB","exams":[{"dateIso":"YYYY-MM-DD","subjectId":"matching id or empty","subjectCode":"","subjectName":"","title":"","examType":"CIA_1|CIA_2|MODEL|SEMESTER|LAB","startTime":"HH:mm","endTime":"HH:mm","hall":"Exam Hall","seat":""}]}

                Known subjects:
                $subjList

                Rules:
                - Use YYYY-MM-DD for dateIso.
                - Use 24-hour HH:mm for times (default 09:30-11:00 for CIA, 10:00-13:00 for Semester; FN=09:30-12:30, AN=13:30-16:30).
                - Match subjectId to the closest known subject when possible.
            """.trimIndent()

            val request = GenerateContentRequest(
                systemInstruction = SystemInstructionDto(
                    parts = listOf(PartDto(text = "You are a precise OCR timetable extractor. Output valid JSON only.")),
                ),
                contents = listOf(
                    ContentDto(
                        role = "user",
                        parts = listOf(
                            PartDto(text = prompt),
                            PartDto(inlineData = InlineDataDto(mimeType = "image/jpeg", data = jpegBase64)),
                        ),
                    ),
                ),
            )

            var response = api.generateContent(request, model = GEMINI_MODEL)
            if (!response.isSuccessful && (response.code() == 429 || response.code() == 503)) {
                response = api.generateContent(request, model = GEMINI_FALLBACK_MODEL)
            }
            if (!response.isSuccessful) {
                error("OCR request failed (HTTP ${response.code()}). You can paste timetable text instead.")
            }

            val rawText = response.body()
                ?.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.firstOrNull { !it.text.isNullOrBlank() }
                ?.text
                ?: error("Empty OCR response from Gemini.")

            val match = Regex("""\{[\s\S]*\}""").find(rawText)
                ?: error("Could not parse structured timetable from OCR response.")

            val parsed = json.decodeFromString<GeminiOcrExamResponse>(match.value)
            val fallbackType = runCatching { ExamType.valueOf(parsed.examType) }.getOrDefault(defaultExamType)

            parsed.exams.mapNotNull { row ->
                if (row.dateIso.isBlank()) return@mapNotNull null
                val matched = subjects.firstOrNull { it.id == row.subjectId }
                    ?: ExamTimetableParser.matchSubject("${row.subjectCode} ${row.subjectName} ${row.title}", subjects)
                val rowType = runCatching { ExamType.valueOf(row.examType) }.getOrDefault(fallbackType)
                ParsedExamDraft(
                    subjectId = matched?.id ?: "",
                    customSubjectName = if (matched != null) "" else row.subjectName.ifBlank { row.subjectCode }.ifBlank { "Exam Paper" },
                    title = row.title.ifBlank { matched?.name ?: row.subjectName }.ifBlank { "Scheduled Exam" },
                    examType = rowType,
                    dateIso = row.dateIso,
                    startTime = row.startTime.ifBlank { "09:30" },
                    endTime = row.endTime.ifBlank { "11:00" },
                    hall = "",
                    seat = "",
                )
            }
        }
    }

    private fun encodeUriToScaledBase64Jpeg(context: Context, uri: Uri): String? {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        val maxDim = 1400
        val scale = minOf(1f, maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1))
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        target.compress(Bitmap.CompressFormat.JPEG, 85, out)
        if (target !== bitmap) target.recycle()
        bitmap.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
