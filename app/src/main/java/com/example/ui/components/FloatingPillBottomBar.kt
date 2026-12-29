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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.util.AppHapticTone
import com.example.util.performAppHaptic
import kotlinx.coroutines.delay

data class FloatingPillTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingPillBottomBar(
    tabs: List<FloatingPillTab>,
    selectedIndex: Int,
    isCollapsed: Boolean,
    animationsEnabled: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    var tooltipTabRoute by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tooltipTabRoute) {
        if (tooltipTabRoute != null) {
            delay(2000L)
            tooltipTabRoute = null
        }
    }

    val pillHorizontalPad by animateDpAsState(
        targetValue = if (isCollapsed) 6.dp else 10.dp,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "pill_h_pad"
    )
    val pillVerticalPad by animateDpAsState(
        targetValue = if (isCollapsed) 3.dp else 6.dp,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "pill_v_pad"
    )
    val tabSpacing by animateDpAsState(
        targetValue = if (isCollapsed) 2.dp else 6.dp,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "pill_tab_spacing"
    )
    val barTranslateY by animateDpAsState(
        targetValue = if (isCollapsed) 4.dp else 0.dp,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "pill_offset_y"
    )
    val activeChipWidth by animateDpAsState(
        targetValue = if (isCollapsed) 48.dp else 58.dp,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "pill_chip_w"
    )

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 14.dp, start = 12.dp, end = 12.dp)
            .offset { IntOffset(0, barTranslateY.roundToPx()) },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            shadowElevation = if (isCollapsed) 6.dp else 12.dp,
            border = BorderStroke(
                width = 1.2.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
            ),
            modifier = Modifier
                .widthIn(min = if (isCollapsed) 252.dp else 296.dp, max = 440.dp)
                .testTag("floating_pill_bottom_bar")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = pillHorizontalPad, vertical = pillVerticalPad),
                horizontalArrangement = Arrangement.spacedBy(tabSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = selectedIndex == index
                    val highlightColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        },
                        label = "pill_indicator"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "pill_icon_tint"
                    )

                    Box(contentAlignment = Alignment.Center) {
                        val chipWidth = if (isSelected) activeChipWidth else 48.dp
                        Box(
                            modifier = Modifier
                                .size(width = chipWidth, height = 48.dp)
                                .clip(CircleShape)
                                .background(highlightColor)
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true),
                                    onClick = {
                                        tooltipTabRoute = null
                                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                        onSelectTab(index)
                                    },
                                    onLongClick = {
                                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                                        tooltipTabRoute = tab.route
                                    }
                                )
                                .semantics {
                                    contentDescription = tab.label
                                    selected = isSelected
                                }
                                .testTag("nav_tab_${tab.route}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(if (isCollapsed) 21.dp else 24.dp)
                            )
                        }

                        if (tooltipTabRoute == tab.route) {
                            val popupOffsetY = with(density) { (-56).dp.roundToPx() }
                            Popup(
                                alignment = Alignment.TopCenter,
                                offset = IntOffset(0, popupOffsetY),
                                onDismissRequest = { tooltipTabRoute = null },
                                properties = PopupProperties(focusable = false)
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = true,
                                    enter = if (animationsEnabled) fadeIn() + scaleIn(initialScale = 0.88f) else fadeIn(),
                                    exit = if (animationsEnabled) fadeOut() + scaleOut(targetScale = 0.88f) else fadeOut()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.inverseSurface,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier.testTag("nav_tooltip_${tab.route}")
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.inverseOnSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vertical floating pill rail anchored on the LEFT side in landscape mode.
 * Keeps min 48.dp touch targets and scrolls gracefully on very short displays.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingVerticalPillRail(
    tabs: List<FloatingPillTab>,
    selectedIndex: Int,
    animationsEnabled: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    var tooltipTabRoute by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tooltipTabRoute) {
        if (tooltipTabRoute != null) {
            delay(2000L)
            tooltipTabRoute = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(
                width = 1.2.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
            ),
            modifier = Modifier.testTag("landscape_vertical_nav_rail")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = selectedIndex == index
                    val highlightColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        },
                        label = "rail_indicator"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "rail_icon_tint"
                    )

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(highlightColor)
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true),
                                    onClick = {
                                        tooltipTabRoute = null
                                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                        onSelectTab(index)
                                    },
                                    onLongClick = {
                                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                                        tooltipTabRoute = tab.route
                                    }
                                )
                                .semantics {
                                    contentDescription = tab.label
                                    selected = isSelected
                                }
                                .testTag("nav_tab_${tab.route}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        if (tooltipTabRoute == tab.route) {
                            val popupOffsetX = with(density) { 58.dp.roundToPx() }
                            Popup(
                                alignment = Alignment.CenterStart,
                                offset = IntOffset(popupOffsetX, 0),
                                onDismissRequest = { tooltipTabRoute = null },
                                properties = PopupProperties(focusable = false)
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = true,
                                    enter = if (animationsEnabled) fadeIn() + scaleIn(initialScale = 0.88f) else fadeIn(),
                                    exit = if (animationsEnabled) fadeOut() + scaleOut(targetScale = 0.88f) else fadeOut()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.inverseSurface,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier.testTag("nav_tooltip_${tab.route}")
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.inverseOnSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
