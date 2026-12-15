package com.hari.assistant.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hari.assistant.model.Classmate
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.components.GlassDialog
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.LocalDawnTopInset
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill

private val ROLE_PRESETS = listOf("Teacher / Faculty", "HOD", "Class Coordinator", "Classmate", "Lab Staff", "Other")

@Composable
fun ClassmatesScreen(
    uiState: FollowUpUiState,
    onAddClassmate: (
        name: String,
        rollNumber: String,
        section: String,
        roleTag: String,
        phone: String,
        email: String,
        commuteOrHostel: String,
        strengths: String,
        notes: String,
    ) -> Unit,
    onDeleteClassmate: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filterOptions = listOf("All", "Teachers / HOD", "Classmates", "Bus / Hostel")
    val contacts = uiState.data.classmates.filter { cm ->
        val matchesSearch = searchQuery.isBlank() ||
            cm.name.contains(searchQuery, ignoreCase = true) ||
            cm.rollNumber.contains(searchQuery, ignoreCase = true) ||
            cm.roleTag.contains(searchQuery, ignoreCase = true) ||
            cm.phone.contains(searchQuery, ignoreCase = true) ||
            cm.strengths.contains(searchQuery, ignoreCase = true) ||
            cm.commuteOrHostel.contains(searchQuery, ignoreCase = true)

        val roleLower = cm.roleTag.lowercase()
        val matchesFilter = when (groupFilter) {
            "Teachers / HOD" -> roleLower.contains("teacher") ||
                roleLower.contains("faculty") ||
                roleLower.contains("hod") ||
                roleLower.contains("coordinator") ||
                roleLower.contains("staff")
            "Classmates" -> roleLower.contains("classmate") ||
                roleLower.contains("student") ||
                roleLower.contains("rep")
            "Bus / Hostel" -> cm.commuteOrHostel.contains("bus", ignoreCase = true) ||
                cm.commuteOrHostel.contains("hostel", ignoreCase = true)
            else -> true
        }
        matchesSearch && matchesFilter
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = LocalDawnTopInset.current,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Contact",
                subtitle = "${uiState.data.classmates.size} contact(s) saved",
                trailing = {
                    Button(onClick = { showAddDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                },
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, role (HOD, Teacher, Classmate), or phone") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                singleLine = true,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filterOptions.forEach { opt ->
                    FilterChip(
                        selected = groupFilter == opt,
                        onClick = { groupFilter = opt },
                        label = { Text(opt) },
                    )
                }
            }
        }

        if (contacts.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = "No contacts saved yet. Tap + Add to save teachers, HODs, or classmates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                }
            }
        }

        items(contacts, key = { it.id }) { cm ->
            ContactCard(
                contact = cm,
                onCall = {
                    if (cm.phone.isNotBlank()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${cm.phone}")),
                            )
                        }
                    }
                },
                onEmail = {
                    if (cm.email.isNotBlank()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${cm.email}")),
                            )
                        }
                    }
                },
                onCopyPhone = {
                    if (cm.phone.isNotBlank()) {
                        clipboard.setText(AnnotatedString("${cm.name}: ${cm.phone}"))
                    }
                },
                onDelete = { onDeleteClassmate(cm.id) },
            )
        }
    }

    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, roll, sec, role, phone, email, commute, strengths, notes ->
                onAddClassmate(name, roll, sec, role, phone, email, commute, strengths, notes)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun ContactCard(
    contact: Classmate,
    onCall: () -> Unit,
    onEmail: () -> Unit,
    onCopyPhone: () -> Unit,
    onDelete: () -> Unit,
) {
    val initials = contact.name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    val subtitleParts = listOf(contact.rollNumber, contact.section, contact.commuteOrHostel)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    if (subtitleParts.isNotBlank()) {
                        Text(
                            text = subtitleParts,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        )
                    }
                }
                StatusPill(
                    text = contact.roleTag,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            if (contact.phone.isNotBlank()) {
                Text(
                    text = contact.phone,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (contact.strengths.isNotBlank()) {
                Text(
                    text = "Subject / Dept: ${contact.strengths}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (contact.notes.isNotBlank()) {
                Text(
                    text = contact.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (contact.phone.isNotBlank()) {
                        OutlinedButton(onClick = onCall, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (contact.email.isNotBlank()) {
                        OutlinedButton(onClick = onEmail, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Email", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (contact.phone.isNotBlank()) {
                        IconButton(onClick = onCopyPhone) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy phone", modifier = Modifier.size(17.dp))
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Delete contact",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var roll by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Teacher / Faculty") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var commute by remember { mutableStateOf("") }
    var strengths by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Contact") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ROLE_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = role == preset,
                            onClick = { role = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role / Designation") })
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") })
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional)") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("ID / Roll No") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Dept / Sec") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = strengths, onValueChange = { strengths = it }, label = { Text("Subject / Dept (optional)") })
                OutlinedTextField(value = commute, onValueChange = { commute = it }, label = { Text("Cabin / Bus / Hostel") })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, roll, section, role, phone, email, commute, strengths, notes) },
                enabled = name.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
