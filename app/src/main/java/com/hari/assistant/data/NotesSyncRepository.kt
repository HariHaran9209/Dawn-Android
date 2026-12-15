package com.hari.assistant.data

import com.hari.assistant.model.NoteDevice
import com.hari.assistant.model.NoteSyncStatus
import com.hari.assistant.model.SharedNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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

object NotesSyncRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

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
}
