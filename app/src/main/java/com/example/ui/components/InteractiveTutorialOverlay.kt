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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import java.util.Locale

data class TutorialStepSpec(
    val icon: ImageVector,
    val titleKey: String,
    val descKey: String,
    val buttonHintKey: String? = null,
    val demoKind: String? = null
)

object TutorialCatalog {
    const val KEY_DASHBOARD = "dashboard"
    const val KEY_AGENDA_HUB = "agenda_hub"
    const val KEY_COUNTDOWN = "countdown"
    const val KEY_POMODORO = "pomodoro"
    const val KEY_TIMERS = "timers"
    const val KEY_STOPWATCH = "stopwatch"
    const val KEY_FOCUS_MODE = "focus_mode"
    const val KEY_AGENDA = "agenda"
    const val KEY_TODO = "todo"
    const val KEY_WEEKLY_PLAN = "weekly_plan"
    const val KEY_BOOKSHELF = "bookshelf"
    const val KEY_STATS = "stats"
    const val KEY_SETTINGS = "settings"
    const val KEY_BACKUP = "backup"

    fun stepsFor(screenKey: String): List<TutorialStepSpec> = when (screenKey) {
        KEY_DASHBOARD -> listOf(
            TutorialStepSpec(Icons.Filled.Home, "tut_dash_1_title", "tut_dash_1_desc", "tut_dash_1_hint"),
            TutorialStepSpec(Icons.Filled.Checklist, "tut_dash_2_title", "tut_dash_2_desc", "tut_dash_2_hint"),
            TutorialStepSpec(Icons.Filled.TouchApp, "tut_dash_3_title", "tut_dash_3_desc", "tut_dash_3_hint")
        )
        KEY_AGENDA_HUB -> listOf(
            TutorialStepSpec(Icons.Filled.CalendarMonth, "tut_agenda_hub_1_title", "tut_agenda_hub_1_desc", "tut_agenda_hub_1_hint")
        )
        KEY_COUNTDOWN -> listOf(
            TutorialStepSpec(Icons.Filled.HourglassBottom, "tut_countdown_1_title", "tut_countdown_1_desc", "tut_countdown_1_hint"),
            TutorialStepSpec(Icons.Filled.Lock, "tut_timers_2_title", "tut_timers_2_desc", "tut_timers_2_hint")
        )
        KEY_POMODORO -> listOf(
            TutorialStepSpec(Icons.Filled.Timer, "tut_pomo_1_title", "tut_pomo_1_desc", "tut_pomo_1_hint"),
            TutorialStepSpec(Icons.Filled.Lock, "tut_timers_2_title", "tut_timers_2_desc", "tut_timers_2_hint")
        )
        KEY_TIMERS -> listOf(
            TutorialStepSpec(Icons.Filled.Timer, "tut_timers_1_title", "tut_timers_1_desc", "tut_timers_1_hint"),
            TutorialStepSpec(Icons.Filled.Lock, "tut_timers_2_title", "tut_timers_2_desc", "tut_timers_2_hint")
        )
        KEY_STOPWATCH -> listOf(
            TutorialStepSpec(Icons.Filled.AvTimer, "tut_sw_1_title", "tut_sw_1_desc", "tut_sw_1_hint"),
            TutorialStepSpec(Icons.Filled.Lock, "tut_sw_2_title", "tut_sw_2_desc", "tut_sw_2_hint")
        )
        KEY_FOCUS_MODE -> listOf(
            TutorialStepSpec(Icons.Filled.MusicNote, "tut_focus_1_title", "tut_focus_1_desc", "tut_focus_1_hint", demoKind = "music_slide"),
            TutorialStepSpec(Icons.Filled.Flag, "tut_focus_2_title", "tut_focus_2_desc", "tut_focus_2_hint", demoKind = "lap_hold")
        )
        KEY_AGENDA -> listOf(
            TutorialStepSpec(Icons.Filled.CalendarMonth, "tut_agenda_1_title", "tut_agenda_1_desc", "tut_agenda_1_hint"),
            TutorialStepSpec(Icons.Filled.TouchApp, "tut_agenda_2_title", "tut_agenda_2_desc", "tut_agenda_2_hint")
        )
        KEY_TODO -> listOf(
            TutorialStepSpec(Icons.Filled.Checklist, "tut_todo_1_title", "tut_todo_1_desc", "tut_todo_1_hint")
        )
        KEY_WEEKLY_PLAN -> listOf(
            TutorialStepSpec(Icons.Filled.DateRange, "tut_plan_1_title", "tut_plan_1_desc", "tut_plan_1_hint")
        )
        KEY_BOOKSHELF -> listOf(
            TutorialStepSpec(Icons.AutoMirrored.Filled.MenuBook, "tut_book_1_title", "tut_book_1_desc", "tut_book_1_hint", demoKind = "book_drag_edit"),
            TutorialStepSpec(Icons.Filled.MoreVert, "tut_book_2_title", "tut_book_2_desc", "tut_book_2_hint")
        )
        KEY_STATS -> listOf(
            TutorialStepSpec(Icons.Filled.BarChart, "tut_stats_1_title", "tut_stats_1_desc", "tut_stats_1_hint")
        )
        KEY_SETTINGS -> listOf(
            TutorialStepSpec(Icons.Filled.Settings, "tut_settings_1_title", "tut_settings_1_desc", "tut_settings_1_hint")
        )
        KEY_BACKUP -> listOf(
            TutorialStepSpec(Icons.Filled.Save, "tut_backup_1_title", "tut_backup_1_desc", "tut_backup_1_hint"),
            TutorialStepSpec(Icons.Filled.Wifi, "tut_backup_2_title", "tut_backup_2_desc", "tut_backup_2_hint")
        )
        else -> emptyList()
    }
}

@Composable
fun InteractiveTutorialOverlay(
    visible: Boolean,
    screenKey: String,
    lang: String,
    onComplete: () -> Unit
) {
    val steps = remember(screenKey) { TutorialCatalog.stepsFor(screenKey) }
    val animationsEnabled = LocalAnimationsEnabled.current
    var stepIndex by remember(screenKey, visible) { mutableIntStateOf(0) }
    val view = LocalView.current

    if (!visible || steps.isEmpty()) return

    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val current = steps[safeIndex]
    val isLast = safeIndex == steps.lastIndex

    AnimatedVisibility(
        visible = visible,
        enter = if (animationsEnabled) fadeIn() + scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) else fadeIn(),
        exit = if (animationsEnabled) fadeOut() + scaleOut(targetScale = 0.96f) else fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* block tap-through until user skips or finishes */ }
                )
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .testTag("tutorial_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    TranslationHelper.getTranslation("tut_step_badge_fmt", lang),
                                    safeIndex + 1,
                                    steps.size
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        TextButton(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                onComplete()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tutorial_skip_btn")
                        ) {
                            Text(
                                text = TranslationHelper.getTranslation("tut_skip_btn", lang),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = safeIndex,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tutorial_step"
                    ) { idx ->
                        val spec = steps[idx.coerceIn(0, steps.lastIndex)]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            when (spec.demoKind) {
                                "music_slide" -> TutorialMusicSlideDemo(animationsEnabled = animationsEnabled)
                                "book_drag_edit" -> TutorialBookDragDemo(animationsEnabled = animationsEnabled)
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = spec.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = TranslationHelper.getTranslation(spec.titleKey, lang),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = TranslationHelper.getTranslation(spec.descKey, lang),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            spec.buttonHintKey?.let { hintKey ->
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = TranslationHelper.getTranslation(hintKey, lang),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (steps.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            steps.forEachIndexed { idx, _ ->
                                val active = idx == safeIndex
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 22.dp else 8.dp, 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (safeIndex > 0) {
                            TextButton(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    stepIndex = safeIndex - 1
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tutorial_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(TranslationHelper.getTranslation("onboarding_back_btn", lang))
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                performAppHaptic(view, if (isLast) AppHapticTone.CONFIRM else AppHapticTone.KEY_TAP)
                                if (isLast) {
                                    onComplete()
                                } else {
                                    stepIndex = safeIndex + 1
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tutorial_next_btn")
                        ) {
                            Text(
                                text = if (isLast) {
                                    TranslationHelper.getTranslation("tut_done_btn", lang)
                                } else {
                                    TranslationHelper.getTranslation("tut_next_btn", lang)
                                },
                                fontWeight = FontWeight.Bold
                            )
                            if (!isLast) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialMusicSlideDemo(animationsEnabled: Boolean) {
    val offsetX = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "tut_music_slide")
        transition.animateFloat(
            initialValue = -18f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "music_knob_dx"
        ).value
    } else 0f

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.SkipPrevious,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Pause,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun TutorialBookDragDemo(animationsEnabled: Boolean) {
    val liftY = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "tut_book_drag")
        transition.animateFloat(
            initialValue = 10f,
            targetValue = -12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "book_drag_dy"
        ).value
    } else 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Yayın • Kitap Adı",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Icon(
            imageVector = Icons.Filled.ArrowUpward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(0, liftY.roundToInt()) }
                .size(width = 30.dp, height = 42.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}
