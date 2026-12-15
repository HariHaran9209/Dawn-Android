package com.hari.assistant.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hari.assistant.ui.theme.DawnGlassColors

val LocalDawnTopInset = compositionLocalOf { 84.dp }
val LocalDawnBottomInset = compositionLocalOf { 104.dp }

@Composable
fun DawnAmbientBackdrop(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(DawnGlassColors.Canvas),
    ) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x17FFFFFF), Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.10f),
                radius = size.maxDimension * 0.45f,
            ),
            radius = size.maxDimension * 0.45f,
            center = Offset(size.width * 0.14f, size.height * 0.10f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x149EC5FF), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.22f),
                radius = size.maxDimension * 0.42f,
            ),
            radius = size.maxDimension * 0.42f,
            center = Offset(size.width * 0.88f, size.height * 0.22f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x0F7EF0BF), Color.Transparent),
                center = Offset(size.width * 0.72f, size.height * 0.84f),
                radius = size.maxDimension * 0.48f,
            ),
            radius = size.maxDimension * 0.48f,
            center = Offset(size.width * 0.72f, size.height * 0.84f),
        )
    }
}

fun liquidGlassBorder(strong: Boolean = false): BorderStroke = BorderStroke(
    width = 1.dp,
    brush = Brush.linearGradient(
        colors = if (strong) {
            listOf(
                Color(0x52FFFFFF),
                Color(0x16FFFFFF),
                Color(0x2EFFFFFF),
            )
        } else {
            listOf(
                DawnGlassColors.BorderTop,
                DawnGlassColors.BorderMid,
                DawnGlassColors.BorderBottom,
            )
        },
    ),
)

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    elevated: Boolean = false,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val glassBrush = if (containerColor != Color.Unspecified &&
        containerColor != MaterialTheme.colorScheme.surface &&
        containerColor != MaterialTheme.colorScheme.surfaceVariant
    ) {
        Brush.verticalGradient(
            listOf(
                containerColor.copy(alpha = minOf(containerColor.alpha, 0.24f)),
                containerColor.copy(alpha = minOf(containerColor.alpha, 0.08f)),
            ),
        )
    } else if (elevated) {
        Brush.verticalGradient(
            listOf(DawnGlassColors.GlassElevatedTop, DawnGlassColors.GlassElevatedBottom),
        )
    } else {
        Brush.verticalGradient(
            listOf(DawnGlassColors.GlassFillTop, DawnGlassColors.GlassFillBottom),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush = glassBrush, shape = shape)
            .border(liquidGlassBorder(strong = elevated), shape),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = Color(0x18FFFFFF),
    contentColor: Color = DawnGlassColors.TextPrimary,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
) {
    val pillShape = RoundedCornerShape(999.dp)
    val normalizedFill = if (containerColor.alpha > 0.45f) {
        Color(0x18FFFFFF)
    } else {
        containerColor
    }
    Row(
        modifier = modifier
            .clip(pillShape)
            .background(normalizedFill, pillShape)
            .border(1.dp, Color(0x26FFFFFF), pillShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
        )
    }
}

@Composable
fun GlassSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(barShape)
            .background(Color(0xB80E1118), barShape)
            .border(liquidGlassBorder(), barShape)
            .horizontalScroll(rememberScrollState())
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val itemShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .clip(itemShape)
                    .then(
                        if (selected) {
                            Modifier
                                .background(DawnGlassColors.ActivePillFill, itemShape)
                                .border(1.dp, DawnGlassColors.ActivePillBorder, itemShape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) Color.White else DawnGlassColors.TextMuted,
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
            }
        }
        trailing?.invoke()
    }
}

fun formatMinutesReadable(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
        hours > 0 -> "${hours}h"
        else -> "${mins}m"
    }
}
