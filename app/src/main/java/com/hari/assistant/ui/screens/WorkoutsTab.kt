package com.hari.assistant.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.components.GlassDialog
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.SectionCard
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.theme.DawnGlassColors
import kotlinx.coroutines.delay
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutsTab(
    uiState: FollowUpUiState,
    onToggleExercise: (String) -> Unit,
    onCompleteWorkoutSession: () -> Unit,
    onAddExercise: (String, String, String, Boolean, Int) -> Unit,
    onDeleteExercise: (String) -> Unit,
) {
    val todayIso = LocalDate.now().toString()
    val exercises = uiState.data.workoutExercises
    val doneCount = exercises.count { it.completedDateIso == todayIso }
    val totalCount = exercises.size
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

    var plankTargetSec by remember { mutableIntStateOf(30) }
    var plankRemainingSec by remember { mutableIntStateOf(30) }
    var plankRunning by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(plankRunning, plankRemainingSec) {
        if (plankRunning && plankRemainingSec > 0) {
            delay(1000L)
            plankRemainingSec -= 1
        } else if (plankRunning && plankRemainingSec <= 0) {
            plankRunning = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Daily Workout Progress Card
        item {
            SectionCard(elevated = true) {
                SectionHeader(
                    title = "Home Workout Routine",
                    subtitle = "$doneCount of $totalCount exercises completed today • Synced with Daily Habits",
                    trailing = {
                        StatusPill(text = "${uiState.data.workoutHistoryDates.size} day(s)")
                    },
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color.White,
                    trackColor = Color(0x22FFFFFF),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onCompleteWorkoutSession,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (doneCount == totalCount && totalCount > 0) "Workout Done Today ✓" else "Complete Workout")
                    }
                    OutlinedButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        // 2. Built-in Plank Hold Countdown
        item {
            SectionCard {
                SectionHeader(
                    title = "Plank Hold Timer",
                    subtitle = "20-40s target (+5s each week)",
                    trailing = {
                        Text(
                            text = "${plankRemainingSec}s",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    },
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(20, 25, 30, 35, 40).forEach { sec ->
                        FilterChip(
                            selected = plankTargetSec == sec,
                            onClick = {
                                plankRunning = false
                                plankTargetSec = sec
                                plankRemainingSec = sec
                            },
                            label = { Text("${sec}s") },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (plankRemainingSec <= 0) plankRemainingSec = plankTargetSec
                        plankRunning = !plankRunning
                    }) {
                        Icon(
                            imageVector = if (plankRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (plankRunning) "Pause" else "Start Plank")
                    }
                    OutlinedButton(onClick = {
                        plankRunning = false
                        plankRemainingSec = plankTargetSec
                    }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }
        }

        // 3. Exercise Checklist
        items(exercises, key = { it.id }) { ex ->
            val isDone = ex.completedDateIso == todayIso
            SectionCard(
                modifier = Modifier.clickable { onToggleExercise(ex.id) },
                cornerRadius = 20.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isDone) DawnGlassColors.TextMuted else Color.White,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = ex.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (isDone) DawnGlassColors.TextMuted else Color.White,
                        )
                        Text(
                            text = ex.targetSpec,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        if (ex.notes.isNotBlank()) {
                            Text(
                                text = ex.notes,
                                style = MaterialTheme.typography.labelSmall,
                                color = DawnGlassColors.TextMuted,
                            )
                        }
                    }
                    IconButton(onClick = { onDeleteExercise(ex.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete exercise",
                            tint = DawnGlassColors.TextMuted,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddWorkoutExerciseDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, target, notes, isTimer, sec ->
                onAddExercise(name, target, notes, isTimer, sec)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddWorkoutExerciseDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Boolean, Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var targetSpec by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isTimer by remember { mutableStateOf(false) }
    var secondsText by remember { mutableStateOf("30") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Workout Exercise") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name") }, singleLine = true)
                OutlinedTextField(
                    value = targetSpec,
                    onValueChange = { targetSpec = it },
                    label = { Text("Target (e.g. 15 reps / 30 sec)") },
                    singleLine = true,
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Form notes (optional)") })
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Timer-based hold", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isTimer, onCheckedChange = { isTimer = it })
                }
                if (isTimer) {
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = { secondsText = it },
                        label = { Text("Default seconds") },
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, targetSpec, notes, isTimer, secondsText.toIntOrNull() ?: 30) },
                enabled = name.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
