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

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic

/**
 * Second tab ("Akış" / "Flow") hosting strictly:
 * 1. Yapılacaklar Listesi (badge = incomplete tasks)
 * 2. Kitaplık (badge = incomplete books)
 * 3. Ajandam
 * 4. Haftalık Planlama
 *
 * Clean, subtitle-free rows with header alignment identical to Countdown,
 * Pomodoro, and Stopwatch screens.
 */
@Composable
fun AgendaHubScreen(
    viewModel: StudyViewModel,
    onNavigateToAgenda: () -> Unit,
    onNavigateToTodo: () -> Unit,
    onNavigateToWeeklyPlan: () -> Unit,
    onNavigateToBookshelf: () -> Unit,
    onNavigateToStats: () -> Unit = {},
    bottomBarClearance: Dp = 0.dp
) {
    val lang by viewModel.userLanguage.collectAsState()
    val todoTasks by viewModel.todoTasks.collectAsState()
    val savedBooks by viewModel.savedBooks.collectAsState()
    val view = LocalView.current

    val pendingTodos = remember(todoTasks) { todoTasks.count { !it.isDone } }
    val incompleteBooks = remember(savedBooks) { savedBooks.count { !it.isCompleted } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("agenda_hub_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isLandscape = maxWidth > maxHeight
        val isCompactHeight = maxHeight < 640.dp
        val topPad = if (isCompactHeight) 8.dp else 12.dp
        val bottomPad = (if (isCompactHeight) 8.dp else 12.dp) + bottomBarClearance

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topPad,
                bottom = bottomPad
            ),
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 12.dp)
        ) {
            item(key = "agenda_hub_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.size(48.dp))
                    Text(
                        text = TranslationHelper.getTranslation("tab_agenda", lang),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("agenda_hub_title")
                    )
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            if (isLandscape) {
                item(key = "agenda_hub_landscape_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FlowHubTileCard(
                                icon = Icons.Filled.Checklist,
                                title = TranslationHelper.getTranslation("todo_title", lang),
                                badgeCount = pendingTodos,
                                badgeTag = "agenda_hub_todo_badge",
                                testTag = "agenda_hub_card_todo",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    onNavigateToTodo()
                                }
                            )
                            FlowHubTileCard(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                title = TranslationHelper.getTranslation("bookshelf_title", lang),
                                badgeCount = incompleteBooks,
                                badgeTag = "agenda_hub_bookshelf_badge",
                                testTag = "agenda_hub_card_bookshelf",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    onNavigateToBookshelf()
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FlowHubTileCard(
                                icon = Icons.Filled.CalendarMonth,
                                title = TranslationHelper.getTranslation("agenda_menu_title", lang),
                                badgeCount = null,
                                badgeTag = null,
                                testTag = "agenda_hub_card_agenda",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    onNavigateToAgenda()
                                }
                            )
                            FlowHubTileCard(
                                icon = Icons.Filled.DateRange,
                                title = TranslationHelper.getTranslation("weekly_plan_title", lang),
                                badgeCount = null,
                                badgeTag = null,
                                testTag = "agenda_hub_card_weekly_plan",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    onNavigateToWeeklyPlan()
                                }
                            )
                        }
                    }
                }
            } else {
                // 1. Yapılacaklar Listesi (incomplete count beside arrow)
                item(key = "agenda_hub_card_todo") {
                    FlowHubRowCard(
                        icon = Icons.Filled.Checklist,
                        title = TranslationHelper.getTranslation("todo_title", lang),
                        badgeCount = pendingTodos,
                        badgeTag = "agenda_hub_todo_badge",
                        testTag = "agenda_hub_card_todo",
                        onClick = {
                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                            onNavigateToTodo()
                        }
                    )
                }

                // 2. Kitaplık (incomplete books count beside arrow)
                item(key = "agenda_hub_card_bookshelf") {
                    FlowHubRowCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = TranslationHelper.getTranslation("bookshelf_title", lang),
                        badgeCount = incompleteBooks,
                        badgeTag = "agenda_hub_bookshelf_badge",
                        testTag = "agenda_hub_card_bookshelf",
                        onClick = {
                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                            onNavigateToBookshelf()
                        }
                    )
                }

                // 3. Ajandam
                item(key = "agenda_hub_card_agenda") {
                    FlowHubRowCard(
                        icon = Icons.Filled.CalendarMonth,
                        title = TranslationHelper.getTranslation("agenda_menu_title", lang),
                        badgeCount = null,
                        badgeTag = null,
                        testTag = "agenda_hub_card_agenda",
                        onClick = {
                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                            onNavigateToAgenda()
                        }
                    )
                }

                // 4. Haftalık Planlama
                item(key = "agenda_hub_card_weekly_plan") {
                    FlowHubRowCard(
                        icon = Icons.Filled.DateRange,
                        title = TranslationHelper.getTranslation("weekly_plan_title", lang),
                        badgeCount = null,
                        badgeTag = null,
                        testTag = "agenda_hub_card_weekly_plan",
                        onClick = {
                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                            onNavigateToWeeklyPlan()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowHubRowCard(
    icon: ImageVector,
    title: String,
    badgeCount: Int?,
    badgeTag: String?,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (badgeCount != null && badgeCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = if (badgeTag != null) Modifier.testTag(badgeTag) else Modifier
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FlowHubTileCard(
    icon: ImageVector,
    title: String,
    badgeCount: Int?,
    badgeTag: String?,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (badgeCount != null && badgeCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = if (badgeTag != null) Modifier.testTag(badgeTag) else Modifier
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
