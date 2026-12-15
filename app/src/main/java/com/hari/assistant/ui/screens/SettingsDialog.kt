package com.hari.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hari.assistant.model.ExamGapDay
import com.hari.assistant.model.ExamGapMode
import com.hari.assistant.model.FollowUpAppData
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.components.GlassDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    uiState: FollowUpUiState,
    onDismiss: () -> Unit,
    onUpdateData: ((FollowUpAppData) -> FollowUpAppData) -> Unit,
    onAddSyllabusUnit: (String, String, String) -> Unit,
    onTestCloud: () -> Unit,
    onSyncCloud: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val data = uiState.data
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf("Exam Gaps", "Cycle & %", "Labs", "GPS & Cloud")

    var manualPctText by remember(data.config.manualAttendancePercent) {
        mutableStateOf(data.config.manualAttendancePercent.toString())
    }
    var anchorDateText by remember(data.config.anchorDateIso) {
        mutableStateOf(data.config.anchorDateIso)
    }
    var anchorOrderText by remember(data.config.anchorDayOrder) {
        mutableStateOf(data.config.anchorDayOrder.toString())
    }

    var newGapDate by remember { mutableStateOf("") }
    var newGapSubjId by remember { mutableStateOf(data.subjects.firstOrNull()?.id ?: "mc") }

    var selectedLabId by remember { mutableStateOf("phylab") }
    var labPeriodsText by remember(selectedLabId) {
        mutableStateOf(
            (data.syllabi.firstOrNull { it.subjectId == selectedLabId }?.totalPeriods ?: 0).toString(),
        )
    }
    var newUnitTitle by remember { mutableStateOf("") }
    var newConceptsText by remember { mutableStateOf("") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings & Edit Controls") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sections.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedSection == idx,
                            onClick = { selectedSection = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                when (selectedSection) {
                    0 -> {
                        val gapList = data.examGapSchedules.values.sortedBy { it.dateIso }
                        Text(
                            text = "Edit Exam Gap Days (${gapList.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        if (gapList.isEmpty()) {
                            Text(
                                text = "No exam gap days recorded yet. Upload an Exam Timetable or add one below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            gapList.forEach { gap ->
                                Surface(
                                    color = androidx.compose.ui.graphics.Color(0x12FFFFFF),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0x22FFFFFF)),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(gap.dateIso, fontWeight = FontWeight.Bold)
                                            IconButton(
                                                onClick = {
                                                    onUpdateData { d ->
                                                        val next = d.examGapSchedules.toMutableMap()
                                                        next.remove(gap.dateIso)
                                                        d.copy(examGapSchedules = next)
                                                    }
                                                },
                                                modifier = Modifier.size(26.dp),
                                            ) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            ExamGapMode.entries.forEach { mode ->
                                                FilterChip(
                                                    selected = gap.mode == mode,
                                                    onClick = {
                                                        onUpdateData { d ->
                                                            val next = d.examGapSchedules.toMutableMap()
                                                            next[gap.dateIso] = gap.copy(mode = mode)
                                                            d.copy(examGapSchedules = next)
                                                        }
                                                    },
                                                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                                )
                                            }
                                        }
                                        if (gap.mode == ExamGapMode.COACHING_CLASS) {
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                data.subjects.filter { it.id != "lib" }.forEach { s ->
                                                    FilterChip(
                                                        selected = gap.coachingSubjectId == s.id,
                                                        onClick = {
                                                            onUpdateData { d ->
                                                                val next = d.examGapSchedules.toMutableMap()
                                                                next[gap.dateIso] = gap.copy(
                                                                    coachingSubjectId = s.id,
                                                                    coachingSubjectName = s.name,
                                                                )
                                                                d.copy(examGapSchedules = next)
                                                            }
                                                        },
                                                        label = { Text(s.shortName, style = MaterialTheme.typography.labelSmall) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = newGapDate,
                            onValueChange = { newGapDate = it },
                            label = { Text("Add / Override Gap Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            data.subjects.filter { it.id != "lib" }.forEach { s ->
                                FilterChip(
                                    selected = newGapSubjId == s.id,
                                    onClick = { newGapSubjId = s.id },
                                    label = { Text(s.shortName, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val subj = data.subjects.firstOrNull { it.id == newGapSubjId }
                                onUpdateData { d ->
                                    val next = d.examGapSchedules.toMutableMap()
                                    next[newGapDate.trim()] = ExamGapDay(
                                        dateIso = newGapDate.trim(),
                                        mode = ExamGapMode.COACHING_CLASS,
                                        coachingSubjectId = newGapSubjId,
                                        coachingSubjectName = subj?.name ?: newGapSubjId,
                                    )
                                    d.copy(examGapSchedules = next)
                                }
                                newGapDate = ""
                                onShowMessage("Added gap day coaching override.")
                            },
                            enabled = newGapDate.isNotBlank(),
                        ) {
                            Text("Save Gap Day Override")
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = manualPctText,
                            onValueChange = {
                                manualPctText = it
                                it.toDoubleOrNull()?.let { pct ->
                                    onUpdateData { d ->
                                        d.copy(config = d.config.copy(manualAttendancePercent = pct.coerceIn(0.0, 100.0)))
                                    }
                                }
                            },
                            label = { Text("Manual Attendance % (default 100)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = anchorDateText,
                            onValueChange = {
                                anchorDateText = it
                                if (it.length == 10) {
                                    onUpdateData { d -> d.copy(config = d.config.copy(anchorDateIso = it)) }
                                }
                            },
                            label = { Text("Day-Order Anchor Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = anchorOrderText,
                            onValueChange = {
                                anchorOrderText = it
                                it.toIntOrNull()?.let { ord ->
                                    onUpdateData { d ->
                                        d.copy(
                                            config = d.config.copy(
                                                anchorDayOrder = ord.coerceIn(1, d.config.cycleLength),
                                            ),
                                        )
                                    }
                                }
                            },
                            label = { Text("Anchor Day Order (1–${data.config.cycleLength})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Saturdays as working days", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = data.config.includeSaturday,
                                onCheckedChange = { inc ->
                                    onUpdateData { d -> d.copy(config = d.config.copy(includeSaturday = inc)) }
                                },
                            )
                        }
                    }

                    2 -> {
                        Text(
                            text = "Set Periods & Syllabus for Labs / Courses",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            data.syllabi.forEach { syl ->
                                FilterChip(
                                    selected = selectedLabId == syl.subjectId,
                                    onClick = {
                                        selectedLabId = syl.subjectId
                                        labPeriodsText = syl.totalPeriods.toString()
                                    },
                                    label = {
                                        Text(
                                            syl.courseTitle.ifBlank { syl.subjectId }.take(22),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = labPeriodsText,
                            onValueChange = {
                                labPeriodsText = it
                                it.toIntOrNull()?.let { p ->
                                    onUpdateData { d ->
                                        d.copy(
                                            syllabi = d.syllabi.map { s ->
                                                if (s.subjectId == selectedLabId) s.copy(totalPeriods = p.coerceAtLeast(0)) else s
                                            },
                                        )
                                    }
                                }
                            },
                            label = { Text("Total Periods") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newUnitTitle,
                            onValueChange = { newUnitTitle = it },
                            label = { Text("New Unit Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newConceptsText,
                            onValueChange = { newConceptsText = it },
                            label = { Text("Concepts (one per line or semicolon-separated)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                onAddSyllabusUnit(selectedLabId, newUnitTitle, newConceptsText)
                                newUnitTitle = ""
                                newConceptsText = ""
                            },
                            enabled = newConceptsText.isNotBlank(),
                        ) {
                            Text("Add Unit & Concepts")
                        }
                    }

                    3 -> {
                        Text("Location Time Windows (HH:mm)", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = data.locationTimeWindows.homeEveningStart,
                                onValueChange = { v ->
                                    onUpdateData { d ->
                                        d.copy(locationTimeWindows = d.locationTimeWindows.copy(homeEveningStart = v))
                                    }
                                },
                                label = { Text("Home Eve Start") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = data.locationTimeWindows.homeMorningEnd,
                                onValueChange = { v ->
                                    onUpdateData { d ->
                                        d.copy(
                                            locationTimeWindows = d.locationTimeWindows.copy(
                                                homeMorningEnd = v,
                                                morningBusStart = v,
                                            ),
                                        )
                                    }
                                },
                                label = { Text("Bus Start") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = data.locationTimeWindows.collegeStart,
                                onValueChange = { v ->
                                    onUpdateData { d ->
                                        d.copy(
                                            locationTimeWindows = d.locationTimeWindows.copy(
                                                collegeStart = v,
                                                morningBusEnd = v,
                                            ),
                                        )
                                    }
                                },
                                label = { Text("College Start") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = data.locationTimeWindows.collegeEnd,
                                onValueChange = { v ->
                                    onUpdateData { d ->
                                        d.copy(
                                            locationTimeWindows = d.locationTimeWindows.copy(
                                                collegeEnd = v,
                                                eveningBusStart = v,
                                            ),
                                        )
                                    }
                                },
                                label = { Text("College End") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Cloud / Render Backend", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = data.laptopSyncEndpoint,
                            onValueChange = { url -> onUpdateData { d -> d.copy(laptopSyncEndpoint = url) } },
                            label = { Text("Render / Cloud URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = data.appSecret,
                            onValueChange = { sec -> onUpdateData { d -> d.copy(appSecret = sec) } },
                            label = { Text("App Secret") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onTestCloud) { Text("Test Server") }
                            Button(onClick = onSyncCloud) { Text("Sync All Now") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
