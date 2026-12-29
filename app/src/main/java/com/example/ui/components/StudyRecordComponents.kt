/*
 * Başlayalım
 * Copyright (C) 2026 Ali Erdem Şenol
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.util.AppHapticTone
import com.example.util.performAppHaptic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared +/- stepper supporting single taps and press-and-hold auto-repeat
 * with subtle haptic feedback per tick. Disables the minus button strictly at [minValue].
 */
@Composable
fun RepeatingValueStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Int = 0,
    maxValue: Int = 9999,
    step: Int = 1,
    minusContentDescription: String = "Azalt",
    plusContentDescription: String = "Artır",
    testTagPrefix: String? = null,
    minusTestTag: String? = null,
    plusTestTag: String? = null,
    valueFormatter: (Int) -> String = { it.toString() },
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    centerContent: (@Composable () -> Unit)? = null
) {
    val canDecrement = value > minValue
    val canIncrement = value < maxValue

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        RepeatingStepButton(
            icon = Icons.Filled.Remove,
            enabled = canDecrement,
            contentDescription = minusContentDescription,
            testTag = minusTestTag ?: testTagPrefix?.let { "${it}_minus" },
            currentValue = value,
            stepDelta = -step,
            minValue = minValue,
            maxValue = maxValue,
            onValueChange = onValueChange
        )

        if (centerContent != null) {
            centerContent()
        } else {
            Text(
                text = valueFormatter(value),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 34.dp)
                    .padding(horizontal = 4.dp)
                    .let { base -> if (testTagPrefix != null) base.testTag("${testTagPrefix}_value") else base }
            )
        }

        RepeatingStepButton(
            icon = Icons.Filled.Add,
            enabled = canIncrement,
            contentDescription = plusContentDescription,
            testTag = plusTestTag ?: testTagPrefix?.let { "${it}_plus" },
            currentValue = value,
            stepDelta = step,
            minValue = minValue,
            maxValue = maxValue,
            onValueChange = onValueChange
        )
    }
}

@Composable
fun RepeatingStepButton(
    icon: ImageVector,
    enabled: Boolean,
    contentDescription: String,
    testTag: String?,
    currentValue: Int,
    stepDelta: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val latestValue by rememberUpdatedState(currentValue)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnChange by rememberUpdatedState(onValueChange)

    Box(
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.32f)
            .clip(CircleShape)
            .semantics {
                this.role = Role.Button
                this.contentDescription = contentDescription
                if (!enabled) this.disabled()
            }
            .let { base -> if (testTag != null) base.testTag(testTag) else base }
            .pointerInput(enabled, stepDelta, minValue, maxValue) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        val firstNext = (latestValue + stepDelta).coerceIn(minValue, maxValue)
                        if (firstNext != latestValue) {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            latestOnChange(firstNext)
                        }
                        val repeatJob = scope.launch {
                            delay(350L)
                            while (latestEnabled) {
                                val next = (latestValue + stepDelta).coerceIn(minValue, maxValue)
                                if (next == latestValue) break
                                performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                latestOnChange(next)
                                delay(85L)
                            }
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            repeatJob.cancel()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (enabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Uniform card container used across Agenda, Stopwatch, Pomodoro, and Timer recording panels.
 */
@Composable
fun StudyRecordCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/**
 * Uniform header row for recording panels (icon pill + title + optional trailing badge).
 */
@Composable
fun StudyRecordHeaderRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Uniform labeled row containing a [RepeatingValueStepper] for tests/questions/counts.
 */
@Composable
fun StudyRecordStepperRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    minValue: Int = 0,
    maxValue: Int = 9999,
    step: Int = 1,
    testTagPrefix: String? = null,
    valueFormatter: (Int) -> String = { it.toString() }
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            RepeatingValueStepper(
                value = value,
                onValueChange = onValueChange,
                minValue = minValue,
                maxValue = maxValue,
                step = step,
                testTagPrefix = testTagPrefix,
                valueFormatter = valueFormatter
            )
        }
    }
}

/**
 * Compact informational pill for recording panels (stage, duration, book, or exam label).
 */
@Composable
fun StudyRecordInfoPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
