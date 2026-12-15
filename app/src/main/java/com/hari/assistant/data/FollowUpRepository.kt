package com.hari.assistant.data

import android.content.Context
import com.hari.assistant.domain.ExpenseEngine
import com.hari.assistant.domain.SeedDataFactory
import com.hari.assistant.model.FollowUpAppData
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class SyncMeta(
    val sectionUpdatedAt: Map<String, Long> = emptyMap(),
    val deletedIds: Map<String, List<String>> = emptyMap(),
)

class FollowUpRepository(
    private val filesDir: File,
) {
    constructor(context: Context) : this(context.applicationContext.filesDir)

    private val dataFile: File
        get() = File(filesDir, FILE_NAME)

    private val syncMetaFile: File
        get() = File(filesDir, SYNC_META_FILE_NAME)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
        prettyPrint = false
    }

    @Synchronized
    fun load(): FollowUpAppData {
        val sourceFile = when {
            dataFile.exists() -> dataFile
            File(filesDir, LEGACY_FILE_NAME).exists() -> File(filesDir, LEGACY_FILE_NAME)
            else -> null
        }
        if (sourceFile == null) {
            val seed = SeedDataFactory.createDefaultData()
            save(seed)
            return seed
        }
        return runCatching {
            val raw = sourceFile.readText()
            val decoded = json.decodeFromString<FollowUpAppData>(raw)
            val preUpgraded = decoded.copy(
                dailyHabits = decoded.dailyHabits.ifEmpty { SeedDataFactory.createDefaultDailyHabits() },
                foodCatalog = decoded.foodCatalog.ifEmpty { SeedDataFactory.createDefaultFoodCatalog() },
                workoutExercises = decoded.workoutExercises.ifEmpty { SeedDataFactory.createDefaultWorkoutExercises() },
            )
            val upgraded = ExpenseEngine.ensureMonthlyDadAllowance(preUpgraded)
            if (sourceFile != dataFile || upgraded != decoded) save(upgraded)
            upgraded
        }.getOrElse {
            val seed = SeedDataFactory.createDefaultData()
            save(seed)
            seed
        }
    }

    @Synchronized
    fun save(data: FollowUpAppData) {
        val tempFile = File(filesDir, "$FILE_NAME.tmp")
        tempFile.writeText(json.encodeToString(data))
        if (!tempFile.renameTo(dataFile)) {
            dataFile.writeText(json.encodeToString(data))
            tempFile.delete()
        }
    }

    @Synchronized
    fun loadSyncMeta(): SyncMeta {
        if (!syncMetaFile.exists()) return SyncMeta()
        return runCatching {
            json.decodeFromString<SyncMeta>(syncMetaFile.readText())
        }.getOrElse { SyncMeta() }
    }

    @Synchronized
    fun saveSyncMeta(meta: SyncMeta) {
        val encoded = json.encodeToString(meta)
        val tempFile = File(filesDir, "$SYNC_META_FILE_NAME.tmp")
        tempFile.writeText(encoded)
        if (!tempFile.renameTo(syncMetaFile)) {
            syncMetaFile.writeText(encoded)
            tempFile.delete()
        }
    }

    @Synchronized
    fun resetToSeedData(): FollowUpAppData {
        val seed = SeedDataFactory.createDefaultData()
        save(seed)
        saveSyncMeta(SyncMeta())
        return seed
    }

    companion object {
        private const val FILE_NAME = "dawn_data_v2.json"
        private const val LEGACY_FILE_NAME = "followup_data_v2.json"
        private const val SYNC_META_FILE_NAME = "dawn_sync_meta_v1.json"
    }
}
