package com.dedio.fretboardstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.ScaleType
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.UiStrings
import kotlin.math.cos
import kotlin.math.sin

private data class CircleKey(
    val major: Int,
    val minor: Int,
    val accidentals: Int,
    val sharp: Boolean,
)

/** Clockwise from C: each step is a perfect fifth up; the inner ring is its relative minor. */
private val CIRCLE_KEYS = listOf(
    CircleKey(major = 0, minor = 9, accidentals = 0, sharp = false),
    CircleKey(major = 7, minor = 4, accidentals = 1, sharp = true),
    CircleKey(major = 2, minor = 11, accidentals = 2, sharp = true),
    CircleKey(major = 9, minor = 6, accidentals = 3, sharp = true),
    CircleKey(major = 4, minor = 1, accidentals = 4, sharp = true),
    CircleKey(major = 11, minor = 8, accidentals = 5, sharp = true),
    CircleKey(major = 6, minor = 3, accidentals = 6, sharp = true),
    CircleKey(major = 1, minor = 10, accidentals = 5, sharp = false), // Db / Bbm
    CircleKey(major = 8, minor = 5, accidentals = 5, sharp = false),
    CircleKey(major = 3, minor = 0, accidentals = 4, sharp = false),
    CircleKey(major = 10, minor = 7, accidentals = 3, sharp = false),
    CircleKey(major = 5, minor = 2, accidentals = 2, sharp = false),
)

private val CIRCLE_SIZE = 248.dp
private val OUTER_RADIUS = 100.dp
private val INNER_RADIUS = 61.dp
private val OUTER_CHIP = 36.dp
private val INNER_CHIP = 30.dp

@Composable
fun CircleOfFifthsDialog(
    notation: NoteNotation,
    language: UiLanguage,
    selectedRoot: Pitch,
    selectedScale: ScaleType,
    onKeySelected: (Pitch, ScaleType) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = UiStrings(language)
    val activeKey = CIRCLE_KEYS.firstOrNull { key ->
        if (selectedScale == ScaleType.MINOR_NATURAL) {
            key.minor == selectedRoot.semitone
        } else {
            key.major == selectedRoot.semitone
        }
    } ?: CIRCLE_KEYS.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.circleOfFifths,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircleWheel(
                    notation = notation,
                    strings = strings,
                    selectedRoot = selectedRoot,
                    selectedScale = selectedScale,
                    activeKey = activeKey,
                    onKeySelected = onKeySelected,
                )
                Text(
                    text = strings.circleKeySignature(activeKey.accidentals, activeKey.sharp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.circleMajorHint, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(12.dp))
                    LegendDot(MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.circleMinorHint, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.circleOfFifthsDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.circleDone, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun LegendDot(color: Color) {
    Surface(
        shape = CircleShape,
        color = color,
        modifier = Modifier.size(8.dp),
    ) {}
}

@Composable
private fun CircleWheel(
    notation: NoteNotation,
    strings: UiStrings,
    selectedRoot: Pitch,
    selectedScale: ScaleType,
    activeKey: CircleKey,
    onKeySelected: (Pitch, ScaleType) -> Unit,
) {
    val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    Box(
        modifier = Modifier.size(CIRCLE_SIZE),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f - 14.dp.toPx()
            val innerRadius = outerRadius * 0.62f
            drawCircle(
                color = ringColor,
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(
                color = ringColor,
                radius = innerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            CIRCLE_KEYS.forEachIndexed { index, _ ->
                val point = circlePoint(index, outerRadius)
                val innerPoint = circlePoint(index, innerRadius)
                drawLine(
                    color = ringColor,
                    start = center + innerPoint,
                    end = center + point,
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }

        CIRCLE_KEYS.forEachIndexed { index, key ->
            val preferFlat = !key.sharp
            val majorName = Pitch(key.major).getDisplayName(notation, preferFlat)
            val minorName = Pitch(key.minor).getDisplayName(notation, preferFlat)
            CircleKeyChip(
                text = majorName,
                contentDescription = "$majorName ${strings.circleMajor}",
                selected = selectedRoot.semitone == key.major && selectedScale == ScaleType.MAJOR,
                selectedContainer = MaterialTheme.colorScheme.primary,
                selectedContent = MaterialTheme.colorScheme.onPrimary,
                unselectedContainer = MaterialTheme.colorScheme.surfaceVariant,
                unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                modifier = Modifier
                    .circleChipOffset(index, OUTER_RADIUS)
                    .size(OUTER_CHIP),
                onClick = { onKeySelected(Pitch(key.major), ScaleType.MAJOR) },
            )
            CircleKeyChip(
                text = "${minorName}m",
                contentDescription = "$minorName ${strings.circleMinor}",
                selected = selectedRoot.semitone == key.minor && selectedScale == ScaleType.MINOR_NATURAL,
                selectedContainer = MaterialTheme.colorScheme.tertiary,
                selectedContent = MaterialTheme.colorScheme.onTertiary,
                unselectedContainer = MaterialTheme.colorScheme.surface,
                unselectedContent = MaterialTheme.colorScheme.onSurface,
                fontSize = 8.sp,
                modifier = Modifier
                    .circleChipOffset(index, INNER_RADIUS)
                    .size(INNER_CHIP),
                onClick = { onKeySelected(Pitch(key.minor), ScaleType.MINOR_NATURAL) },
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 2.dp,
            modifier = Modifier.size(66.dp),
        ) {
            Column(
                modifier = Modifier.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = selectedRoot.getDisplayName(notation, preferFlat = !activeKey.sharp),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = if (selectedScale == ScaleType.MINOR_NATURAL) strings.circleMinor else strings.circleMajor,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CircleKeyChip(
    text: String,
    contentDescription: String,
    selected: Boolean,
    selectedContainer: Color,
    selectedContent: Color,
    unselectedContainer: Color,
    unselectedContent: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val container = if (selected) selectedContainer else unselectedContainer
    val content = if (selected) selectedContent else unselectedContent
    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content,
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = content,
                fontSize = fontSize,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

private fun circlePoint(index: Int, radiusPx: Float): Offset {
    val radians = Math.toRadians((-90 + index * 30).toDouble())
    return Offset(
        x = radiusPx * cos(radians).toFloat(),
        y = radiusPx * sin(radians).toFloat(),
    )
}

/** Offset from the Box centre: Box already centres each chip before applying the offset. */
private fun Modifier.circleChipOffset(index: Int, radius: Dp): Modifier {
    val radians = Math.toRadians((-90 + index * 30).toDouble())
    return offset(
        x = (radius.value * cos(radians).toFloat()).dp,
        y = (radius.value * sin(radians).toFloat()).dp,
    )
}
