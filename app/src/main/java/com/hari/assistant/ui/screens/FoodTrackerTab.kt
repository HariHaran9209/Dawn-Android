package com.hari.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hari.assistant.model.FoodHealthTag
import com.hari.assistant.model.FoodItem
import com.hari.assistant.model.MealSlot
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.components.GlassDialog
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.SectionCard
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.theme.DawnGlassColors
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodTrackerTab(
    uiState: FollowUpUiState,
    onAddFoodCatalogItem: (String, Int, Int, String, FoodHealthTag, Boolean) -> Unit,
    onToggleFoodCommon: (String) -> Unit,
    onDeleteFoodCatalogItem: (String) -> Unit,
    onLogFoodItem: (FoodItem, MealSlot, Float) -> Unit,
    onToggleSkipMeal: (MealSlot) -> Unit,
    onDeleteFoodLog: (String) -> Unit,
) {
    val todayIso = LocalDate.now().toString()
    var searchQuery by remember { mutableStateOf("") }
    var selectedMealSlot by remember { mutableStateOf(MealSlot.LUNCH) }
    var showAddFoodDialog by remember { mutableStateOf(false) }

    val todayLogs = uiState.data.foodLogs.filter { it.dateIso == todayIso }
    val eatenLogs = todayLogs.filter { !it.isSkipped }
    val skippedLogs = todayLogs.filter { it.isSkipped }

    val totalCalories = eatenLogs.sumOf { it.calories }
    val totalProtein = eatenLogs.sumOf { it.proteinGrams }
    val healthyCalories = eatenLogs.filter { it.healthTag == FoodHealthTag.HEALTHY }.sumOf { it.calories }
    val healthyCount = eatenLogs.count { it.healthTag == FoodHealthTag.HEALTHY }
    val unhealthyCalories = eatenLogs.filter { it.healthTag == FoodHealthTag.UNHEALTHY }.sumOf { it.calories }
    val unhealthyCount = eatenLogs.count { it.healthTag == FoodHealthTag.UNHEALTHY }
    val healthyRatio = if (totalCalories == 0) 1f else (healthyCalories.toFloat() / totalCalories.toFloat()).coerceIn(0f, 1f)

    val commonFoods = uiState.data.foodCatalog.filter { it.isCommonlyEaten }
    val filteredCatalog = uiState.data.foodCatalog.filter { item ->
        searchQuery.isBlank() ||
            item.name.contains(searchQuery, ignoreCase = true) ||
            item.servingLabel.contains(searchQuery, ignoreCase = true) ||
            item.healthTag.label.contains(searchQuery, ignoreCase = true)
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
        // 1. Daily Summary Card
        item {
            SectionCard(elevated = true) {
                SectionHeader(
                    title = "Today's Nutrition",
                    subtitle = "$totalCalories kcal • ${totalProtein}g protein",
                    trailing = {
                        StatusPill(text = "${eatenLogs.size} eaten • ${skippedLogs.size} skipped")
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = Color(0x14FFFFFF),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Healthy", style = MaterialTheme.typography.labelSmall, color = DawnGlassColors.TextMuted)
                            Text(
                                "$healthyCalories kcal",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text("$healthyCount item(s)", style = MaterialTheme.typography.labelSmall, color = DawnGlassColors.TextMuted)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = Color(0x14FFFFFF),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Unhealthy", style = MaterialTheme.typography.labelSmall, color = DawnGlassColors.TextMuted)
                            Text(
                                "$unhealthyCalories kcal",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text("$unhealthyCount item(s)", style = MaterialTheme.typography.labelSmall, color = DawnGlassColors.TextMuted)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = Color(0x14FFFFFF),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Skipped", style = MaterialTheme.typography.labelSmall, color = DawnGlassColors.TextMuted)
                            Text(
                                "${skippedLogs.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                skippedLogs.joinToString(", ") { it.mealSlot.label }.ifBlank { "None" },
                                style = MaterialTheme.typography.labelSmall,
                                color = DawnGlassColors.TextMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { healthyRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color.White,
                    trackColor = Color(0x22FFFFFF),
                )
                Text(
                    text = "Healthy share: ${(healthyRatio * 100).toInt()}% of today's calories",
                    style = MaterialTheme.typography.labelSmall,
                    color = DawnGlassColors.TextMuted,
                )

                Text("Skip a Meal Today", style = MaterialTheme.typography.labelMedium, color = DawnGlassColors.TextMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.DINNER).forEach { slot ->
                        val isSkipped = skippedLogs.any { it.mealSlot == slot }
                        FilterChip(
                            selected = isSkipped,
                            onClick = { onToggleSkipMeal(slot) },
                            label = {
                                Text(if (isSkipped) "${slot.label} Skipped ✓" else "Skip ${slot.label}")
                            },
                        )
                    }
                }
            }
        }

        // 2. Meal Slot & Commonly Eaten Quick Log
        item {
            SectionCard {
                SectionHeader(
                    title = "Commonly Eaten",
                    subtitle = "Tap a food to log it under ${selectedMealSlot.label}",
                    trailing = {
                        OutlinedButton(onClick = { showAddFoodDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Food")
                        }
                    },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedMealSlot == slot,
                            onClick = { selectedMealSlot = slot },
                            label = { Text(slot.label) },
                        )
                    }
                }

                if (commonFoods.isEmpty()) {
                    Text(
                        text = "Star any food below to pin it in Commonly Eaten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DawnGlassColors.TextMuted,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        commonFoods.forEach { food ->
                            Surface(
                                color = Color(0x16FFFFFF),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0x2BFFFFFF)),
                                modifier = Modifier.clickable { onLogFoodItem(food, selectedMealSlot, 1f) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "+ ${food.name}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${food.calories} kcal • ${food.healthTag.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DawnGlassColors.TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Search Bar & Pre-defined Food Catalog
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Search pre-defined foods to add...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        items(filteredCatalog, key = { it.id }) { food ->
            SectionCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = food.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "${food.calories} kcal • ${food.proteinGrams}g protein • ${food.servingLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DawnGlassColors.TextMuted,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = food.healthTag.label)
                            if (food.isCommonlyEaten) {
                                StatusPill(text = "Common")
                            }
                        }
                    }
                    IconButton(onClick = { onToggleFoodCommon(food.id) }) {
                        Icon(
                            imageVector = if (food.isCommonlyEaten) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Toggle Commonly Eaten",
                            tint = Color.White,
                        )
                    }
                    Button(
                        onClick = { onLogFoodItem(food, selectedMealSlot, 1f) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("Log")
                    }
                    IconButton(onClick = { onDeleteFoodCatalogItem(food.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete food",
                            tint = DawnGlassColors.TextMuted,
                        )
                    }
                }
            }
        }

        // 4. Today's Food Log
        item {
            SectionHeader(
                title = "Today's Food Log",
                subtitle = "${todayLogs.size} entry(ies) logged on $todayIso",
            )
        }

        if (todayLogs.isEmpty()) {
            item {
                SectionCard {
                    Text(
                        text = "Nothing logged yet today. Tap a Commonly Eaten food or search above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DawnGlassColors.TextMuted,
                    )
                }
            }
        } else {
            items(todayLogs, key = { it.id }) { entry ->
                SectionCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = entry.foodName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(text = entry.mealSlot.label)
                                StatusPill(
                                    text = if (entry.isSkipped) "Skipped" else "${entry.calories} kcal • ${entry.healthTag.label}",
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteFoodLog(entry.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Remove log",
                                tint = DawnGlassColors.TextMuted,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddFoodDialog) {
        AddFoodItemDialog(
            onDismiss = { showAddFoodDialog = false },
            onConfirm = { name, calories, protein, serving, tag, isCommon ->
                onAddFoodCatalogItem(name, calories, protein, serving, tag, isCommon)
                showAddFoodDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFoodItemDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Int, String, FoodHealthTag, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("0") }
    var servingLabel by remember { mutableStateOf("1 serving") }
    var healthTag by remember { mutableStateOf(FoodHealthTag.HEALTHY) }
    var isCommon by remember { mutableStateOf(true) }

    val calories = caloriesText.toIntOrNull()
    val protein = proteinText.toIntOrNull() ?: 0

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pre-define Food Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it },
                        label = { Text("Calories (kcal)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = servingLabel,
                    onValueChange = { servingLabel = it },
                    label = { Text("Serving size (e.g. 1 bowl, 2 pcs)") },
                    singleLine = true,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FoodHealthTag.entries.forEach { tag ->
                        FilterChip(
                            selected = healthTag == tag,
                            onClick = { healthTag = tag },
                            label = { Text(tag.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pin to Commonly Eaten", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isCommon, onCheckedChange = { isCommon = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (calories != null) {
                        onConfirm(name, calories, protein, servingLabel, healthTag, isCommon)
                    }
                },
                enabled = name.isNotBlank() && calories != null && calories >= 0,
            ) {
                Text("Save Food")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
