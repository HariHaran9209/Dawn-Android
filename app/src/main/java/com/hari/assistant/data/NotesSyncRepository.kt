package com.hari.assistant.data

import com.hari.assistant.model.FollowUpAppData
import com.hari.assistant.model.NoteDevice
import com.hari.assistant.model.NoteSyncStatus
import com.hari.assistant.model.SharedNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
private data class SyncNotesPayload(
    val notes: List<SharedNoteDto>,
    val deletedIds: List<String> = emptyList(),
)

@Serializable
private data class SharedNoteDto(
    val id: String,
    val title: String,
    val content: String = "",
    val subjectTag: String = "General",
    val sourceDevice: String = "PHONE",
    val syncStatus: String = "SYNCED",
    val isPinned: Boolean = false,
    val updatedAtLabel: String = "",
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
private data class SyncNotesResponse(
    val notes: List<SharedNoteDto> = emptyList(),
    val error: String? = null,
)

@Serializable
private data class LatestLocationDto(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val speedMps: Float? = null,
    val source: String = "WATCH",
)

@Serializable
private data class LatestLocationResponse(
    val reading: LatestLocationDto? = null,
    val error: String? = null,
)

sealed interface NotesSyncResult {
    data class Success(val notes: List<SharedNote>, val message: String) : NotesSyncResult
    data class Failure(val message: String) : NotesSyncResult
}

@Serializable
private data class SyncStateRequestDto(
    val payload: JsonObject,
    val deletedIds: Map<String, List<String>> = emptyMap(),
    val sectionUpdatedAt: Map<String, Long> = emptyMap(),
)

@Serializable
private data class SyncStateResponseDto(
    val ok: Boolean = false,
    val payload: JsonObject? = null,
    val sectionUpdatedAt: Map<String, Long> = emptyMap(),
    val updatedAtEpochMillis: Long = 0L,
    val error: String? = null,
)

sealed interface FullStateSyncResult {
    data class Success(
        val payload: JsonObject?,
        val sectionUpdatedAt: Map<String, Long>,
        val updatedAtEpochMillis: Long,
        val flushedDeletedIds: Map<String, List<String>>,
        val message: String,
    ) : FullStateSyncResult

    data class Failure(val message: String) : FullStateSyncResult
}

object NotesSyncRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val LOCAL_ONLY_KEYS = setOf(
        "backendUrl",
        "laptopSyncEndpoint",
        "appSecret",
        "lastSyncedLabel",
        "gpsAutoTrackingEnabled",
    )

    private val trackedIdExtractors: List<Pair<String, (FollowUpAppData) -> Set<String>>> = listOf(
        "subjects" to { it.subjects.mapTo(mutableSetOf()) { x -> x.id } },
        "periods" to { it.periods.mapTo(mutableSetOf()) { x -> x.id } },
        "routineBlocks" to { it.routineBlocks.mapTo(mutableSetOf()) { x -> x.id } },
        "exams" to { it.exams.mapTo(mutableSetOf()) { x -> x.id } },
        "calendarNotes" to { it.calendarNotes.mapTo(mutableSetOf()) { x -> x.id } },
        "todos" to { it.todos.mapTo(mutableSetOf()) { x -> x.id } },
        "dailyHabits" to { it.dailyHabits.mapTo(mutableSetOf()) { x -> x.id } },
        "foodCatalog" to { it.foodCatalog.mapTo(mutableSetOf()) { x -> x.id } },
        "foodLogs" to { it.foodLogs.mapTo(mutableSetOf()) { x -> x.id } },
        "workoutExercises" to { it.workoutExercises.mapTo(mutableSetOf()) { x -> x.id } },
        "timeLogs" to { it.timeLogs.mapTo(mutableSetOf()) { x -> x.id } },
        "sharedNotes" to { it.sharedNotes.mapTo(mutableSetOf()) { x -> x.id } },
        "journalEntries" to { it.journalEntries.mapTo(mutableSetOf()) { x -> x.id } },
        "expenseEntries" to { it.expenseEntries.mapTo(mutableSetOf()) { x -> x.id } },
        "contacts" to { it.classmates.mapTo(mutableSetOf()) { x -> x.id } },
    )

    private val trackedMapExtractors: List<Pair<String, (FollowUpAppData) -> Set<String>>> = listOf(
        "attendanceRecords" to { it.attendanceRecords.keys },
        "examGapSchedules" to { it.examGapSchedules.keys },
    )

    private val trackedSectionSelectors: List<Pair<String, (FollowUpAppData) -> Any?>> = listOf(
        "config" to { it.config },
        "subjects" to { it.subjects },
        "periods" to { it.periods },
        "routineBlocks" to { it.routineBlocks },
        "attendanceRecords" to { it.attendanceRecords },
        "exams" to { it.exams },
        "examGapSchedules" to { it.examGapSchedules },
        "calendarNotes" to { it.calendarNotes },
        "todos" to { it.todos },
        "dailyHabits" to { it.dailyHabits },
        "foodCatalog" to { it.foodCatalog },
        "foodLogs" to { it.foodLogs },
        "workoutExercises" to { it.workoutExercises },
        "workoutHistoryDates" to { it.workoutHistoryDates },
        "expenseEntries" to { it.expenseEntries },
        "expenseConfig" to { it.expenseConfig },
        "timeLogs" to { it.timeLogs },
        "activeTimer" to { it.activeTimer },
        "currentWidgetActivity" to { it.currentWidgetActivity },
        "syllabi" to { it.syllabi },
        "sharedNotes" to { it.sharedNotes },
        "journalEntries" to { it.journalEntries },
        "contacts" to { it.classmates },
        "activeLocation" to { it.activeLocation },
        "zonePoints" to { it.zonePoints },
        "locationTimeWindows" to { it.locationTimeWindows },
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun normalizeBaseUrl(rawUrl: String): String {
        return rawUrl.trim()
            .trimEnd('/')
            .replace(Regex("""/notes(/sync)?$""", RegexOption.IGNORE_CASE), "")
    }

    fun isConfiguredCloudEndpoint(rawUrl: String): Boolean {
        val base = normalizeBaseUrl(rawUrl)
        return base.isNotBlank() && !base.contains("your-app.onrender.com", ignoreCase = true)
    }

    fun recordLocalChanges(
        prev: FollowUpAppData,
        next: FollowUpAppData,
        existingMeta: SyncMeta,
        nowMs: Long = System.currentTimeMillis(),
    ): SyncMeta {
        val nextSecTs = existingMeta.sectionUpdatedAt.toMutableMap()
        val nextDeleted = existingMeta.deletedIds.mapValues { it.value.toMutableSet() }.toMutableMap()

        for ((section, selector) in trackedSectionSelectors) {
            if (selector(prev) != selector(next)) {
                val prevTs = nextSecTs[section] ?: 0L
                if (nowMs > prevTs) {
                    nextSecTs[section] = nowMs
                }
            }
        }

        for ((bucket, extractIds) in trackedIdExtractors + trackedMapExtractors) {
            val prevIds = extractIds(prev)
            val currIds = extractIds(next)
            val bucketSet = nextDeleted.getOrPut(bucket) { mutableSetOf() }
            bucketSet.removeAll(currIds)
            for (removed in prevIds) {
                if (removed !in currIds) {
                    bucketSet.add(removed)
                }
            }
            if (bucketSet.isEmpty()) {
                nextDeleted.remove(bucket)
            }
        }

        return SyncMeta(
            sectionUpdatedAt = nextSecTs,
            deletedIds = nextDeleted.mapValues { it.value.toList() },
        )
    }

    fun mergeSyncMetaFromCloud(
        currentMeta: SyncMeta,
        serverSectionUpdatedAt: Map<String, Long>,
        flushedDeletedIds: Map<String, List<String>>,
    ): SyncMeta {
        val nextDeleted = mutableMapOf<String, List<String>>()
        for ((bucket, ids) in currentMeta.deletedIds) {
            val flushedSet = flushedDeletedIds[bucket]?.toSet().orEmpty()
            val remaining = ids.filter { it !in flushedSet }
            if (remaining.isNotEmpty()) {
                nextDeleted[bucket] = remaining
            }
        }

        val nextSecTs = currentMeta.sectionUpdatedAt.toMutableMap()
        for ((section, ts) in serverSectionUpdatedAt) {
            if (ts > (nextSecTs[section] ?: 0L)) {
                nextSecTs[section] = ts
            }
        }

        return SyncMeta(sectionUpdatedAt = nextSecTs, deletedIds = nextDeleted)
    }

    fun applyCloudSnapshot(
        localData: FollowUpAppData,
        cloudPayload: JsonObject?,
        dirtySections: Set<String> = emptySet(),
    ): FollowUpAppData {
        if (cloudPayload == null || cloudPayload.isEmpty()) return localData

        return runCatching {
            val mergedMap = json.encodeToJsonElement(localData).jsonObject.toMutableMap()
            for ((key, value) in cloudPayload) {
                if (key in LOCAL_ONLY_KEYS || key == "contacts") continue
                if (key in dirtySections) continue
                mergedMap[key] = value
            }
            if ("contacts" !in dirtySections && !cloudPayload.containsKey("classmates")) {
                val webContacts = cloudPayload["contacts"]
                if (webContacts is JsonArray) {
                    mergedMap["classmates"] = webContacts
                }
            }
            val decoded = json.decodeFromJsonElement<FollowUpAppData>(JsonObject(mergedMap))
            decoded.copy(
                sharedNotes = if ("sharedNotes" in dirtySections) {
                    localData.sharedNotes
                } else {
                    decoded.sharedNotes.map { it.copy(syncStatus = NoteSyncStatus.SYNCED) }
                },
                laptopSyncEndpoint = localData.laptopSyncEndpoint,
                appSecret = localData.appSecret,
                lastSyncedLabel = localData.lastSyncedLabel,
                gpsAutoTrackingEnabled = localData.gpsAutoTrackingEnabled,
            )
        }.getOrElse { localData }
    }

    suspend fun testConnection(
        rawEndpoint: String,
        appSecret: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(rawEndpoint)
            if (base.isBlank()) error("Enter your Cloud / Render Backend URL (e.g. https://dawn-backend.onrender.com).")

            val healthReq = Request.Builder().url("$base/health").get().build()
            val healthRes = client.newCall(healthReq).execute()
            val storageHeader = healthRes.header("x-dawn-storage")
                ?: healthRes.header("x-followup-storage")
                ?: "ready"
            if (!healthRes.isSuccessful) {
                error("Health check failed (HTTP ${healthRes.code}) at $base")
            }

            val authReqBuilder = Request.Builder().url("$base/notes").get()
            if (appSecret.isNotBlank()) {
                authReqBuilder.header("x-app-secret", appSecret.trim())
            }
            val authRes = client.newCall(authReqBuilder.build()).execute()
            if (authRes.code == 401) {
                error("Server reached at $base, but App Secret was rejected (401). Check APP_SECRET.")
            }
            if (!authRes.isSuccessful) {
                error("Notes endpoint failed with HTTP ${authRes.code}")
            }
            "Connected to cloud backend $base ($storageHeader)"
        }
    }

    suspend fun syncNotes(
        rawEndpoint: String,
        appSecret: String,
        localNotes: List<SharedNote>,
        deletedIds: List<String> = emptyList(),
    ): NotesSyncResult = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(rawEndpoint)
        if (base.isBlank()) {
            return@withContext NotesSyncResult.Failure("Set Cloud / Render Backend URL before syncing.")
        }

        val payload = SyncNotesPayload(
            notes = localNotes.map { n ->
                SharedNoteDto(
                    id = n.id,
                    title = n.title,
                    content = n.content,
                    subjectTag = n.subjectTag,
                    sourceDevice = n.sourceDevice.name,
                    syncStatus = n.syncStatus.name,
                    isPinned = n.isPinned,
                    updatedAtLabel = n.updatedAtLabel,
                    updatedAtEpochMillis = n.updatedAtEpochMillis,
                )
            },
            deletedIds = deletedIds,
        )

        return@withContext try {
            val body = json.encodeToString(payload)
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val reqBuilder = Request.Builder()
                .url("$base/notes/sync")
                .post(body)
                .header("content-type", "application/json")

            if (appSecret.isNotBlank()) {
                reqBuilder.header("x-app-secret", appSecret.trim())
            }

            client.newCall(reqBuilder.build()).execute().use { res ->
                val rawBody = res.body?.string().orEmpty()
                if (res.code == 401) {
                    return@use NotesSyncResult.Failure("Sync rejected (401 Unauthorized) — check App Secret in Settings.")
                }
                if (!res.isSuccessful) {
                    val err = runCatching { json.decodeFromString<SyncNotesResponse>(rawBody).error }.getOrNull()
                    return@use NotesSyncResult.Failure(err ?: "Sync server returned HTTP ${res.code}")
                }
                val parsed = json.decodeFromString<SyncNotesResponse>(rawBody)
                val synced = parsed.notes.map { dto ->
                    SharedNote(
                        id = dto.id,
                        title = dto.title,
                        content = dto.content,
                        subjectTag = dto.subjectTag.ifBlank { "General" },
                        sourceDevice = if (dto.sourceDevice == "LAPTOP") NoteDevice.LAPTOP else NoteDevice.PHONE,
                        syncStatus = NoteSyncStatus.SYNCED,
                        isPinned = dto.isPinned,
                        updatedAtLabel = dto.updatedAtLabel.ifBlank { "${dto.sourceDevice} • Synced" },
                        updatedAtEpochMillis = dto.updatedAtEpochMillis,
                    )
                }
                NotesSyncResult.Success(synced, "Synced ${synced.size} note(s) with cloud backend.")
            }
        } catch (e: Exception) {
            NotesSyncResult.Failure("Backend unreachable at $base — notes kept locally as Pending Sync (${e.localizedMessage ?: "network error"}).")
        }
    }

    suspend fun fetchLatestWatchGps(
        rawEndpoint: String,
        appSecret: String,
    ): Result<GpsReading?> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(rawEndpoint)
            if (base.isBlank()) error("Set Cloud Backend URL in Settings first.")
            val reqBuilder = Request.Builder().url("$base/location/latest").get()
            if (appSecret.isNotBlank()) {
                reqBuilder.header("x-app-secret", appSecret.trim())
            }
            client.newCall(reqBuilder.build()).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) error("Watch GPS fetch failed (HTTP ${res.code})")
                val parsed = json.decodeFromString<LatestLocationResponse>(raw)
                parsed.reading?.let {
                    GpsReading(
                        latitude = it.latitude,
                        longitude = it.longitude,
                        accuracyMeters = it.accuracyMeters,
                        speedMps = it.speedMps,
                        source = it.source,
                    )
                }
            }
        }
    }

    suspend fun pullAppState(
        rawEndpoint: String,
        appSecret: String,
    ): FullStateSyncResult = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(rawEndpoint)
        if (!isConfiguredCloudEndpoint(base)) {
            return@withContext FullStateSyncResult.Failure("Set your Cloud / Render URL in Settings first.")
        }
        try {
            val reqBuilder = Request.Builder().url("$base/sync/state").get()
            if (appSecret.isNotBlank()) {
                reqBuilder.header("x-app-secret", appSecret.trim())
            }
            client.newCall(reqBuilder.build()).execute().use { res ->
                val rawBody = res.body?.string().orEmpty()
                if (res.code == 401) {
                    return@use FullStateSyncResult.Failure("Sync rejected (401 Unauthorized) — check App Secret in Settings.")
                }
                if (!res.isSuccessful) {
                    val err = runCatching { json.decodeFromString<SyncStateResponseDto>(rawBody).error }.getOrNull()
                    return@use FullStateSyncResult.Failure(err ?: "Cloud pull failed (HTTP ${res.code})")
                }
                val parsed = json.decodeFromString<SyncStateResponseDto>(rawBody)
                FullStateSyncResult.Success(
                    payload = parsed.payload,
                    sectionUpdatedAt = parsed.sectionUpdatedAt,
                    updatedAtEpochMillis = parsed.updatedAtEpochMillis,
                    flushedDeletedIds = emptyMap(),
                    message = "Pulled latest Dawn cloud state.",
                )
            }
        } catch (e: Exception) {
            FullStateSyncResult.Failure("Cloud unreachable (${e.localizedMessage ?: "network error"}).")
        }
    }

    suspend fun syncAppState(
        rawEndpoint: String,
        appSecret: String,
        data: FollowUpAppData,
        meta: SyncMeta,
    ): FullStateSyncResult = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(rawEndpoint)
        if (!isConfiguredCloudEndpoint(base)) {
            return@withContext FullStateSyncResult.Failure("Set your Cloud / Render URL in Settings first.")
        }
        val flushedDeleted = meta.deletedIds.mapValues { it.value.toList() }
        try {
            val rawObj = json.encodeToJsonElement(data).jsonObject
            val sanitizedPayload = JsonObject(rawObj.filterKeys { it !in LOCAL_ONLY_KEYS })
            val bodyJson = json.encodeToString(
                SyncStateRequestDto(
                    payload = sanitizedPayload,
                    deletedIds = flushedDeleted,
                    sectionUpdatedAt = meta.sectionUpdatedAt,
                ),
            )
            val reqBuilder = Request.Builder()
                .url("$base/sync/state")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            if (appSecret.isNotBlank()) {
                reqBuilder.header("x-app-secret", appSecret.trim())
            }
            client.newCall(reqBuilder.build()).execute().use { res ->
                val rawBody = res.body?.string().orEmpty()
                if (res.code == 401) {
                    return@use FullStateSyncResult.Failure("Sync rejected (401 Unauthorized) — check App Secret in Settings.")
                }
                if (!res.isSuccessful) {
                    val err = runCatching { json.decodeFromString<SyncStateResponseDto>(rawBody).error }.getOrNull()
                    return@use FullStateSyncResult.Failure(err ?: "Cloud sync server returned HTTP ${res.code}")
                }
                val parsed = json.decodeFromString<SyncStateResponseDto>(rawBody)
                if (!parsed.ok) {
                    return@use FullStateSyncResult.Failure(parsed.error ?: "Cloud sync returned failure status.")
                }
                FullStateSyncResult.Success(
                    payload = parsed.payload,
                    sectionUpdatedAt = parsed.sectionUpdatedAt,
                    updatedAtEpochMillis = parsed.updatedAtEpochMillis,
                    flushedDeletedIds = flushedDeleted,
                    message = "Synced all Dawn data with cloud.",
                )
            }
        } catch (e: Exception) {
            FullStateSyncResult.Failure("Backend unreachable at $base — changes saved locally (${e.localizedMessage ?: "network error"}).")
        }
    }
}
