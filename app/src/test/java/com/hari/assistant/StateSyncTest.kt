package com.hari.assistant

import com.hari.assistant.data.NotesSyncRepository
import com.hari.assistant.data.SyncMeta
import com.hari.assistant.domain.SeedDataFactory
import com.hari.assistant.model.CalendarEventCategory
import com.hari.assistant.model.CalendarNote
import com.hari.assistant.model.Classmate
import com.hari.assistant.model.JournalEntry
import com.hari.assistant.model.JournalMood
import com.hari.assistant.model.TimeCategory
import com.hari.assistant.model.TimeLogEntry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StateSyncTest {

    @Test
    fun recordLocalChangesTracksSectionTimestampsAndDeletions() {
        val base = SeedDataFactory.createDefaultData(LocalDate.of(2026, 11, 2))
        val c1 = Classmate(id = "c_1", name = "Aarav", roleTag = "Friend")
        val initial = base.copy(classmates = listOf(c1))

        val addedTime = initial.copy(
            timeLogs = listOf(
                TimeLogEntry(
                    id = "tl_phone_1",
                    category = TimeCategory.STUDY,
                    label = "DSA Practice",
                    dateIso = "2026-11-02",
                    durationMinutes = 30,
                    startTime = "18:00",
                ),
            ),
            classmates = emptyList(),
        )

        val meta1 = NotesSyncRepository.recordLocalChanges(
            prev = initial,
            next = addedTime,
            existingMeta = SyncMeta(),
            nowMs = 5000L,
        )

        assertEquals(5000L, meta1.sectionUpdatedAt["timeLogs"])
        assertEquals(5000L, meta1.sectionUpdatedAt["contacts"])
        assertEquals(listOf("c_1"), meta1.deletedIds["contacts"])

        val mergedMeta = NotesSyncRepository.mergeSyncMetaFromCloud(
            currentMeta = meta1,
            serverSectionUpdatedAt = mapOf("timeLogs" to 6000L, "journalEntries" to 5500L),
            flushedDeletedIds = mapOf("contacts" to listOf("c_1")),
        )
        assertEquals(6000L, mergedMeta.sectionUpdatedAt["timeLogs"])
        assertEquals(5500L, mergedMeta.sectionUpdatedAt["journalEntries"])
        assertTrue(mergedMeta.deletedIds.isEmpty())
    }

    @Test
    fun applyCloudSnapshotDecodesWebPayloadWithHexColorStringAndContacts() {
        val local = SeedDataFactory.createDefaultData(LocalDate.of(2026, 11, 2)).copy(
            laptopSyncEndpoint = "https://dawn-backend.onrender.com",
            appSecret = "my-secret",
            gpsAutoTrackingEnabled = true,
        )

        val firstSubj = local.subjects.first()
        val cloudJson = Json.parseToJsonElement(
            """
            {
              "subjects": [
                {
                  "id": "${firstSubj.id}",
                  "code": "${firstSubj.code}",
                  "name": "${firstSubj.name}",
                  "shortName": "${firstSubj.shortName}",
                  "faculty": "${firstSubj.faculty}",
                  "defaultRoom": "${firstSubj.defaultRoom}",
                  "credits": ${firstSubj.credits},
                  "colorHex": "#69F0AE",
                  "baselineAttended": 0,
                  "baselineTotal": 0
                }
              ],
              "timeLogs": [
                {
                  "id": "tl_web_1",
                  "category": "STUDY",
                  "label": "OS Unit 2",
                  "dateIso": "2026-11-02",
                  "durationMinutes": 45,
                  "startTime": "20:00",
                  "subjectId": null
                }
              ],
              "calendarNotes": [
                {
                  "id": "cn_web_1",
                  "dateIso": "2026-11-03",
                  "title": "Lab Record Due",
                  "details": "Submit printout",
                  "time": "09:00",
                  "category": "DEADLINE",
                  "hasReminder": true
                }
              ],
              "journalEntries": [
                {
                  "id": "jr_web_1",
                  "dateIso": "2026-11-02",
                  "title": "Focused evening",
                  "mood": "FOCUSED",
                  "highlights": "Solved trees",
                  "gratitude": "Good tea",
                  "tomorrowFocus": "DBMS",
                  "body": "Studied 30m"
                }
              ],
              "contacts": [
                {
                  "id": "c_web_1",
                  "name": "Karthik",
                  "rollNumber": "22CS041",
                  "section": "CSE-A",
                  "roleTag": "Study Partner",
                  "phone": "9999999999",
                  "email": "",
                  "commuteOrHostel": "Bus 4",
                  "strengths": "Math",
                  "notes": ""
                }
              ],
              "laptopSyncEndpoint": "https://evil.example.com",
              "appSecret": "hacked",
              "gpsAutoTrackingEnabled": false
            }
            """.trimIndent(),
        ).jsonObject

        val applied = NotesSyncRepository.applyCloudSnapshot(
            localData = local,
            cloudPayload = cloudJson,
            dirtySections = setOf("journalEntries"),
        )

        assertEquals(0xFF69F0AEL, applied.subjects.first().colorHex)
        assertEquals(1, applied.timeLogs.size)
        assertEquals("tl_web_1", applied.timeLogs.first().id)
        assertEquals(1, applied.calendarNotes.size)
        assertEquals(CalendarEventCategory.DEADLINE, applied.calendarNotes.first().category)
        assertEquals(1, applied.classmates.size)
        assertEquals("Karthik", applied.classmates.first().name)
        // dirtySections protects in-flight journal edits from overwrite
        assertEquals(local.journalEntries, applied.journalEntries)
        // device-local settings preserved
        assertEquals("https://dawn-backend.onrender.com", applied.laptopSyncEndpoint)
        assertEquals("my-secret", applied.appSecret)
        assertTrue(applied.gpsAutoTrackingEnabled)
    }
}
