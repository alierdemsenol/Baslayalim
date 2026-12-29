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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.SavedBookEntry
import com.example.data.model.SavedBookHelper
import com.example.ui.components.ExpandableSubjectChipsRow
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BookshelfScreen(
    viewModel: StudyViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val lang by viewModel.userLanguage.collectAsState()
    val savedBooks by viewModel.savedBooks.collectAsState()
    val includeBooksInSync by viewModel.includeBooksInSync.collectAsState()
    val examTarget by viewModel.examTarget.collectAsState()
    val userTrack by viewModel.userTrack.collectAsState()
    val ydtLanguage by viewModel.ydtLanguage.collectAsState()
    val isBatterySaverEnabled by viewModel.isBatterySaverEnabled.collectAsState()
    val animationsEnabled = LocalAnimationsEnabled.current && !isBatterySaverEnabled
    val view = LocalView.current

    val isDilTrack = examTarget == "YKS" && userTrack.equals("Dil", ignoreCase = true)
    val activeBooks = remember(savedBooks) { savedBooks.filter { !it.isCompleted } }

    val topShelfBooks = remember(activeBooks, examTarget) {
        val filtered = when (examTarget) {
            "LGS" -> activeBooks.filter {
                it.examStage.equals("SÖZEL", ignoreCase = true) ||
                    it.examStage.equals("SOZEL", ignoreCase = true) ||
                    (it.examStage.isBlank() && !SavedBookHelper.isLgsNumericalSubject(it.subject))
            }
            "KPSS" -> activeBooks.filter {
                it.examStage.equals("GY-GK", ignoreCase = true) ||
                    (it.examStage.isBlank() && !SavedBookHelper.isKpssAlanSubject(it.subject))
            }
            else -> activeBooks.filter {
                it.examStage.equals("TYT", ignoreCase = true) || it.examStage.isBlank()
            }
        }
        SavedBookHelper.sortBooksByBranch(filtered)
    }

    val bottomShelfBooks = remember(activeBooks, examTarget, isDilTrack) {
        val filtered = when (examTarget) {
            "LGS" -> activeBooks.filter {
                it.examStage.equals("SAYISAL", ignoreCase = true) ||
                    (it.examStage.isBlank() && SavedBookHelper.isLgsNumericalSubject(it.subject))
            }
            "KPSS" -> activeBooks.filter {
                it.examStage.equals("ALAN", ignoreCase = true) ||
                    (it.examStage.isBlank() && SavedBookHelper.isKpssAlanSubject(it.subject))
            }
            else -> {
                if (isDilTrack) {
                    activeBooks.filter {
                        it.examStage.equals("YDT", ignoreCase = true) || it.examStage.equals("AYT", ignoreCase = true)
                    }
                } else {
                    activeBooks.filter {
                        it.examStage.equals("AYT", ignoreCase = true) || it.examStage.equals("YDT", ignoreCase = true)
                    }
                }
            }
        }
        SavedBookHelper.sortBooksByBranch(filtered)
    }

    var inspectedBook by remember { mutableStateOf<SavedBookEntry?>(null) }
    var isPullingToInspector by remember { mutableStateOf(false) }
    var isDropZoneTargeted by remember { mutableStateOf(false) }
    var isCompleteDropTargeted by remember { mutableStateOf(false) }
    var inspectorBounds by remember { mutableStateOf<Rect?>(null) }
    var completeZoneBounds by remember { mutableStateOf<Rect?>(null) }
    val spineBoundsMap = remember { mutableStateMapOf<SavedBookEntry, Rect>() }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<SavedBookEntry?>(null) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var mergeInitialSource by remember { mutableStateOf<SavedBookEntry?>(null) }

    val activeInspectedBook = remember(inspectedBook, activeBooks) {
        inspectedBook?.let { current ->
            activeBooks.firstOrNull {
                it.bookName == current.bookName &&
                    it.examStage == current.examStage &&
                    it.subject == current.subject
            }
        }
    }

    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.25f
    val pinkAccent = MaterialTheme.colorScheme.primary
    val roseSecondary = MaterialTheme.colorScheme.secondary
    val roseTertiary = MaterialTheme.colorScheme.tertiary

    val woodWarmBase = if (isDarkSurface) Color(0xFF2B2123) else Color(0xFFF3E2E6)
    val cabinetBg = lerp(woodWarmBase, pinkAccent, if (isDarkSurface) 0.14f else 0.12f)
    val cabinetTrimColor = if (isDarkSurface) {
        lerp(Color(0xFF473338), pinkAccent, 0.42f)
    } else {
        lerp(Color(0xFFD8B7C0), pinkAccent, 0.35f)
    }
    val alcoveBrush = Brush.verticalGradient(
        colors = if (isDarkSurface) {
            listOf(
                Color(0xFF141012),
                Color(0xFF1C1618),
                Color(0xFF241B1E)
            )
        } else {
            listOf(
                Color(0xFFE7D3D8),
                Color(0xFFF4E8EB),
                Color(0xFFFDF7F9)
            )
        }
    )
    val plankBrush = Brush.verticalGradient(
        colors = if (isDarkSurface) {
            listOf(
                lerp(Color(0xFF563C43), pinkAccent, 0.34f),
                lerp(Color(0xFF3E292F), roseSecondary, 0.20f),
                Color(0xFF291B1F)
            )
        } else {
            listOf(
                lerp(Color(0xFFF6D6E0), pinkAccent, 0.30f),
                lerp(Color(0xFFE4B9C6), roseSecondary, 0.24f),
                lerp(Color(0xFFCFA0AF), pinkAccent, 0.18f)
            )
        }
    )

    val inspectorBorderColor by animateColorAsState(
        targetValue = when {
            isDropZoneTargeted -> pinkAccent
            activeInspectedBook != null -> pinkAccent.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = if (animationsEnabled) 140 else 0),
        label = "inspectorBorder"
    )
    val inspectorBgColor by animateColorAsState(
        targetValue = when {
            isDropZoneTargeted -> MaterialTheme.colorScheme.primaryContainer
            activeInspectedBook != null -> lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primaryContainer, 0.28f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = if (animationsEnabled) 140 else 0),
        label = "inspectorBg"
    )

    fun handleSpineDragUpdate(rootPoint: Offset, draggedBook: SavedBookEntry?, hasPulledUp: Boolean) {
        val overBook = spineBoundsMap.entries.firstOrNull { (_, rect) ->
            rect.contains(rootPoint)
        }?.key ?: spineBoundsMap.entries.firstOrNull { (_, rect) ->
            rootPoint.x >= rect.left && rootPoint.x <= rect.right &&
                rootPoint.y >= rect.top - 24f && rootPoint.y <= rect.bottom + 24f
        }?.key

        if (!hasPulledUp && overBook != null && overBook != inspectedBook) {
            inspectedBook = overBook
            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
        } else if (draggedBook != null && inspectedBook != draggedBook && hasPulledUp) {
            inspectedBook = draggedBook
        } else if (inspectedBook == null && draggedBook != null) {
            inspectedBook = draggedBook
            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
        }

        val completeRect = completeZoneBounds
        val wasCompleteTargeted = isCompleteDropTargeted
        val hitComplete = hasPulledUp && completeRect != null &&
            rootPoint.y <= completeRect.bottom + 28f &&
            rootPoint.y >= completeRect.top - 28f &&
            rootPoint.x >= completeRect.left - 24f &&
            rootPoint.x <= completeRect.right + 24f

        val targetRect = inspectorBounds
        val wasTargeted = isDropZoneTargeted
        isPullingToInspector = hasPulledUp
        isCompleteDropTargeted = hitComplete
        isDropZoneTargeted = !hitComplete && hasPulledUp && targetRect != null &&
            rootPoint.y <= targetRect.bottom + 32f &&
            rootPoint.x >= targetRect.left - 24f &&
            rootPoint.x <= targetRect.right + 24f
        if (!wasCompleteTargeted && isCompleteDropTargeted) {
            performAppHaptic(view, AppHapticTone.KEY_TAP)
        } else if (!wasTargeted && isDropZoneTargeted) {
            performAppHaptic(view, AppHapticTone.KEY_TAP)
        }
    }

    fun handleSpineDragFinish() {
        val candidate = activeInspectedBook ?: inspectedBook
        val shouldComplete = isCompleteDropTargeted && candidate != null
        val shouldOpenEdit = !shouldComplete && isDropZoneTargeted && candidate != null
        isPullingToInspector = false
        isDropZoneTargeted = false
        isCompleteDropTargeted = false
        if (shouldComplete && candidate != null) {
            performAppHaptic(view, AppHapticTone.CONFIRM)
            viewModel.markBookCompleted(candidate)
            inspectedBook = null
        } else if (shouldOpenEdit && candidate != null) {
            performAppHaptic(view, AppHapticTone.CONFIRM)
            editingBook = candidate
        }
    }

    val completeBoxBg by animateColorAsState(
        targetValue = when {
            isCompleteDropTargeted -> MaterialTheme.colorScheme.primary
            isPullingToInspector -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        animationSpec = tween(durationMillis = if (animationsEnabled) 140 else 0),
        label = "completeBoxBg"
    )
    val completeBoxBorder by animateColorAsState(
        targetValue = when {
            isCompleteDropTargeted -> MaterialTheme.colorScheme.primary
            isPullingToInspector -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(durationMillis = if (animationsEnabled) 140 else 0),
        label = "completeBoxBorder"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("bookshelf_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                        onBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("bookshelf_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = TranslationHelper.getTranslation("back", lang),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Text(
                    text = TranslationHelper.getTranslation("bookshelf_title", lang),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    textAlign = TextAlign.Center
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val completeCd = TranslationHelper.getTranslation("bookshelf_complete_cd", lang)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .onGloballyPositioned { coords ->
                                completeZoneBounds = coords.boundsInRoot()
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(completeBoxBg)
                            .border(
                                width = if (isCompleteDropTargeted || isPullingToInspector) 2.dp else 1.dp,
                                color = completeBoxBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                val selected = activeInspectedBook
                                if (selected != null) {
                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                    viewModel.markBookCompleted(selected)
                                    inspectedBook = null
                                } else {
                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                }
                            }
                            .semantics { contentDescription = completeCd }
                            .testTag("bookshelf_complete_drop_zone"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Done,
                            contentDescription = completeCd,
                            tint = if (isCompleteDropTargeted) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box {
                        IconButton(
                            onClick = {
                                performAppHaptic(view, AppHapticTone.KEY_TAP)
                                showMoreMenu = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("bookshelf_more_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = TranslationHelper.getTranslation("more_options", lang),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(TranslationHelper.getTranslation("bookshelf_add_btn", lang)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    showMoreMenu = false
                                    showAddDialog = true
                                },
                                modifier = Modifier.testTag("bookshelf_add_btn")
                            )
                            if (savedBooks.size >= 2) {
                                DropdownMenuItem(
                                    text = { Text(TranslationHelper.getTranslation("bookshelf_merge_btn", lang)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.MergeType,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                                        showMoreMenu = false
                                        mergeInitialSource = activeInspectedBook
                                        showMergeDialog = true
                                    },
                                    modifier = Modifier.testTag("bookshelf_merge_menu_item")
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(TranslationHelper.getTranslation("bookshelf_sync_toggle", lang)) },
                                trailingIcon = {
                                    if (includeBooksInSync) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    viewModel.setIncludeBooksInSync(!includeBooksInSync)
                                    showMoreMenu = false
                                },
                                modifier = Modifier.testTag("bookshelf_sync_toggle_menu_item")
                            )
                        }
                    }
                }
            }

            // MINIMAL TOP BOOK INSPECTOR & UPWARD-DROP EDIT ZONE (UNIFIED PUBLISHER + BOOK NAME)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        inspectorBounds = coords.boundsInRoot()
                    }
                    .testTag("bookshelf_inspector_area"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = inspectorBgColor),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isDropZoneTargeted || activeInspectedBook != null) 2.dp else 1.dp,
                    color = inspectorBorderColor
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isDropZoneTargeted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPullingToInspector) Icons.Filled.KeyboardArrowUp else Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = if (isDropZoneTargeted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (activeInspectedBook != null) {
                        Text(
                            text = activeInspectedBook.displayFullTitle(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bookshelf_inspector_book_name")
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // FIXED 2-SHELF ARCHITECTURAL BOOKCASE (NO OUTER VERTICAL SCROLL)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .shadow(8.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(cabinetBg)
                    .border(2.5.dp, cabinetTrimColor, RoundedCornerShape(24.dp))
                    .testTag("bookshelf_bookcase")
            ) {
                // Top cornice molding strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    cabinetTrimColor,
                                    cabinetBg
                                )
                            )
                        )
                )

                val topShelfTitle = when (examTarget) {
                    "LGS" -> TranslationHelper.getTranslation("bookshelf_lgs_sozel_shelf_title", lang)
                    "KPSS" -> TranslationHelper.getTranslation("bookshelf_kpss_gygk_shelf_title", lang)
                    else -> TranslationHelper.getTranslation("bookshelf_tyt_shelf_title", lang)
                }
                val bottomShelfTitle = when (examTarget) {
                    "LGS" -> TranslationHelper.getTranslation("bookshelf_lgs_sayisal_shelf_title", lang)
                    "KPSS" -> TranslationHelper.getTranslation("bookshelf_kpss_alan_shelf_title", lang)
                    else -> if (isDilTrack) {
                        TranslationHelper.getTranslation("bookshelf_ydt_shelf_title", lang)
                    } else {
                        TranslationHelper.getTranslation("bookshelf_ayt_shelf_title", lang)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BookcaseShelfRow(
                        shelfKey = "tyt",
                        shelfTag = "bookshelf_tyt_shelf",
                        countTag = "bookshelf_tyt_count",
                        title = topShelfTitle,
                        books = topShelfBooks,
                        inspectedBook = activeInspectedBook,
                        lang = lang,
                        isDarkSurface = isDarkSurface,
                        primaryTint = pinkAccent,
                        secondaryTint = roseSecondary,
                        tertiaryTint = roseTertiary,
                        alcoveBrush = alcoveBrush,
                        plankBrush = plankBrush,
                        trimColor = cabinetTrimColor,
                        animationsEnabled = animationsEnabled,
                        spineBoundsMap = spineBoundsMap,
                        modifier = Modifier.weight(1f),
                        onSelectBook = { book ->
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            inspectedBook = book
                        },
                        onDragUpdate = { point, initialBook, pulledUp ->
                            handleSpineDragUpdate(point, initialBook, pulledUp)
                        },
                        onDragFinish = { handleSpineDragFinish() }
                    )

                    BookcaseShelfRow(
                        shelfKey = "ayt",
                        shelfTag = "bookshelf_ayt_shelf",
                        countTag = "bookshelf_ayt_count",
                        title = bottomShelfTitle,
                        books = bottomShelfBooks,
                        inspectedBook = activeInspectedBook,
                        lang = lang,
                        isDarkSurface = isDarkSurface,
                        primaryTint = pinkAccent,
                        secondaryTint = roseSecondary,
                        tertiaryTint = roseTertiary,
                        alcoveBrush = alcoveBrush,
                        plankBrush = plankBrush,
                        trimColor = cabinetTrimColor,
                        animationsEnabled = animationsEnabled,
                        spineBoundsMap = spineBoundsMap,
                        modifier = Modifier.weight(1f),
                        onSelectBook = { book ->
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            inspectedBook = book
                        },
                        onDragUpdate = { point, initialBook, pulledUp ->
                            handleSpineDragUpdate(point, initialBook, pulledUp)
                        },
                        onDragFinish = { handleSpineDragFinish() }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        val defaultStage = when (examTarget) {
            "YKS" -> "TYT"
            "LGS" -> "SÖZEL"
            "KPSS" -> "GY-GK"
            else -> ""
        }
        BookFormDialog(
            title = TranslationHelper.getTranslation("bookshelf_add_btn", lang),
            initialStage = defaultStage,
            initialSubject = viewModel.getSubjectsForTrackAndStage(
                userTrack,
                examTarget,
                defaultStage,
                ydtLanguage
            ).firstOrNull().orEmpty(),
            initialBookName = "",
            initialPublisher = "",
            isEditing = false,
            examTarget = examTarget,
            userTrack = userTrack,
            ydtLanguage = ydtLanguage,
            viewModel = viewModel,
            lang = lang,
            dialogTag = "bookshelf_add_dialog",
            nameInputTag = "bookshelf_add_name_input",
            confirmBtnTag = "bookshelf_confirm_add_btn",
            onDismiss = { showAddDialog = false },
            onDelete = null,
            onSave = { stage, subject, namesInput, publisherInput ->
                performAppHaptic(view, AppHapticTone.CONFIRM)
                viewModel.addBookToLibrary(namesInput, stage, subject, publisherInput)
                showAddDialog = false
            }
        )
    }

    editingBook?.let { target ->
        val fallbackStage = when (examTarget) {
            "YKS" -> target.examStage.ifBlank { "TYT" }
            "LGS" -> target.examStage.ifBlank {
                if (SavedBookHelper.isLgsNumericalSubject(target.subject)) "SAYISAL" else "SÖZEL"
            }
            "KPSS" -> target.examStage.ifBlank {
                if (SavedBookHelper.isKpssAlanSubject(target.subject)) "ALAN" else "GY-GK"
            }
            else -> ""
        }
        BookFormDialog(
            title = TranslationHelper.getTranslation("bookshelf_edit_title", lang),
            initialStage = fallbackStage,
            initialSubject = target.subject,
            initialBookName = target.bookName,
            initialPublisher = target.publisher,
            isEditing = true,
            examTarget = examTarget,
            userTrack = userTrack,
            ydtLanguage = ydtLanguage,
            viewModel = viewModel,
            lang = lang,
            dialogTag = "bookshelf_edit_dialog",
            nameInputTag = "bookshelf_edit_name_input",
            confirmBtnTag = "bookshelf_save_book_btn",
            onDismiss = { editingBook = null },
            onDelete = {
                performAppHaptic(view, AppHapticTone.CONFIRM)
                viewModel.deleteBookFromLibrary(target)
                if (inspectedBook == target) inspectedBook = null
                editingBook = null
            },
            onMergeRequest = if (savedBooks.size >= 2) {
                {
                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                    mergeInitialSource = target
                    editingBook = null
                    showMergeDialog = true
                }
            } else null,
            onSave = { stage, subject, updatedName, updatedPublisher ->
                performAppHaptic(view, AppHapticTone.CONFIRM)
                viewModel.updateBookInLibrary(
                    oldEntry = target,
                    newBookNameInput = updatedName,
                    newStage = stage,
                    newSubject = subject,
                    newPublisher = updatedPublisher
                )
                inspectedBook = null
                editingBook = null
            }
        )
    }

    if (showMergeDialog && savedBooks.size >= 2) {
        MergeBooksDialog(
            books = remember(savedBooks) { SavedBookHelper.sortBooksByBranch(savedBooks) },
            initialSource = mergeInitialSource,
            lang = lang,
            onDismiss = {
                showMergeDialog = false
                mergeInitialSource = null
            },
            onConfirmMerge = { source, target ->
                performAppHaptic(view, AppHapticTone.CONFIRM)
                viewModel.mergeBooks(source, target)
                if (inspectedBook != null && SavedBookHelper.isSameBookIdentity(inspectedBook!!, source)) {
                    inspectedBook = target
                }
                showMergeDialog = false
                mergeInitialSource = null
            }
        )
    }
}

@Composable
private fun BookcaseShelfRow(
    shelfKey: String,
    shelfTag: String,
    countTag: String,
    title: String,
    books: List<SavedBookEntry>,
    inspectedBook: SavedBookEntry?,
    lang: String,
    isDarkSurface: Boolean,
    primaryTint: Color,
    secondaryTint: Color,
    tertiaryTint: Color,
    alcoveBrush: Brush,
    plankBrush: Brush,
    trimColor: Color,
    animationsEnabled: Boolean,
    spineBoundsMap: MutableMap<SavedBookEntry, Rect>,
    modifier: Modifier = Modifier,
    onSelectBook: (SavedBookEntry) -> Unit,
    onDragUpdate: (Offset, SavedBookEntry?, Boolean) -> Unit,
    onDragFinish: () -> Unit
) {
    var shelfBoxRootOffset by remember { mutableStateOf(Offset.Zero) }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(shelfTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        TranslationHelper.getTranslation("bookshelf_book_count_fmt", lang),
                        books.size
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag(countTag)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Inner recessed cabinet compartment + left/right wood cabinet rails
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(alcoveBrush)
                .border(
                    width = 1.dp,
                    color = trimColor.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                )
                .onGloballyPositioned { coords ->
                    shelfBoxRootOffset = coords.positionInRoot()
                }
                .pointerInput(books, spineBoundsMap.keys.toList(), inspectedBook) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        val startRoot = shelfBoxRootOffset + startPos
                        val initialBook = spineBoundsMap.entries.firstOrNull { (_, r) ->
                            r.contains(startRoot)
                        }?.key ?: inspectedBook
                        var draggingStarted = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (draggingStarted) {
                                    onDragFinish()
                                }
                                break
                            }
                            val delta = change.position - startPos
                            if (!draggingStarted && (abs(delta.x) > 10f || abs(delta.y) > 10f)) {
                                draggingStarted = true
                            }
                            if (draggingStarted) {
                                val currentRoot = shelfBoxRootOffset + change.position
                                val pulledUp = delta.y < -32f || currentRoot.y < shelfBoxRootOffset.y
                                onDragUpdate(currentRoot, initialBook, pulledUp)
                                if (pulledUp || initialBook != null) {
                                    change.consume()
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.BottomStart
        ) {
            if (books.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = TranslationHelper.getTranslation("bookshelf_empty", lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    books.forEachIndexed { idx, book ->
                        BookSpineItem(
                            book = book,
                            index = idx,
                            shelfKey = shelfKey,
                            isSelected = inspectedBook == book,
                            isDarkSurface = isDarkSurface,
                            primaryTint = primaryTint,
                            secondaryTint = secondaryTint,
                            tertiaryTint = tertiaryTint,
                            animationsEnabled = animationsEnabled,
                            onBoundsChanged = { rect -> spineBoundsMap[book] = rect },
                            onDisposeBounds = { spineBoundsMap.remove(book) },
                            onClick = { onSelectBook(book) }
                        )
                    }
                }
            }
        }

        // Physical architectural shelf plank
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .shadow(4.dp, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(plankBrush)
                .border(
                    width = 1.dp,
                    color = primaryTint.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = if (isDarkSurface) 0.14f else 0.42f))
            )
        }

        // Bottom shelf horizontal scroll slider shown strictly when books exceed shelf width
        if (scrollState.maxValue > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            ShelfHorizontalRailSlider(
                shelfKey = shelfKey,
                lang = lang,
                scrollValue = scrollState.value,
                maxScrollValue = scrollState.maxValue,
                primaryTint = primaryTint,
                isDarkSurface = isDarkSurface,
                onScrollByFraction = { targetValue ->
                    coroutineScope.launch {
                        scrollState.scrollTo(targetValue)
                    }
                },
                onTickHaptic = { performAppHaptic(view, AppHapticTone.SUBTLE_TICK) }
            )
        }
    }
}

@Composable
private fun ShelfHorizontalRailSlider(
    shelfKey: String,
    lang: String,
    scrollValue: Int,
    maxScrollValue: Int,
    primaryTint: Color,
    isDarkSurface: Boolean,
    onScrollByFraction: (Int) -> Unit,
    onTickHaptic: () -> Unit
) {
    val railCd = TranslationHelper.getTranslation("bookshelf_scroll_rail_cd", lang)
    val trackBg = if (isDarkSurface) Color(0xFF1F191B) else Color(0xFFEAD4DA)
    val thumbWidth = 52.dp
    val density = LocalDensity.current
    var lastHapticBucket by remember { mutableIntStateOf(-1) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(50))
            .background(trackBg)
            .border(1.dp, primaryTint.copy(alpha = 0.32f), RoundedCornerShape(50))
            .padding(horizontal = 3.dp)
            .semantics { contentDescription = railCd }
            .testTag("bookshelf_${shelfKey}_scroll_slider"),
        contentAlignment = Alignment.CenterStart
    ) {
        val usablePx = with(density) { (maxWidth - 6.dp - thumbWidth).toPx().coerceAtLeast(1f) }
        val fraction = if (maxScrollValue > 0) (scrollValue.toFloat() / maxScrollValue.toFloat()).coerceIn(0f, 1f) else 0f
        val thumbOffsetPx = (fraction * usablePx).roundToInt()

        val dragState = rememberDraggableState { delta ->
            val currentOffsetPx = fraction * usablePx
            val nextFrac = ((currentOffsetPx + delta) / usablePx).coerceIn(0f, 1f)
            val nextScroll = (nextFrac * maxScrollValue).roundToInt().coerceIn(0, maxScrollValue)
            onScrollByFraction(nextScroll)
            val bucket = (nextFrac * 6f).toInt()
            if (bucket != lastHapticBucket) {
                lastHapticBucket = bucket
                onTickHaptic()
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetPx, 0) }
                .width(thumbWidth)
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(primaryTint.copy(alpha = 0.88f))
                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(50))
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.72f))
                    )
                }
            }
        }
    }
}

@Composable
private fun BookSpineItem(
    book: SavedBookEntry,
    index: Int,
    shelfKey: String,
    isSelected: Boolean,
    isDarkSurface: Boolean,
    primaryTint: Color,
    secondaryTint: Color,
    tertiaryTint: Color,
    animationsEnabled: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    onDisposeBounds: () -> Unit,
    onClick: () -> Unit
) {
    DisposableEffect(book) {
        onDispose { onDisposeBounds() }
    }

    val branchRank = SavedBookHelper.branchSortRank(book.subject)
    val palette = listOf(
        lerp(primaryTint, secondaryTint, 0.15f),
        lerp(secondaryTint, tertiaryTint, 0.30f),
        lerp(primaryTint, tertiaryTint, 0.50f),
        lerp(MaterialTheme.colorScheme.primaryContainer, primaryTint, 0.55f),
        lerp(MaterialTheme.colorScheme.tertiaryContainer, secondaryTint, 0.48f)
    )
    // Cluster book colors harmoniously by branch so side-by-side branches read visually as a set
    val baseColor = palette[abs(branchRank + abs(book.bookName.hashCode()) % 2) % palette.size]
    val spineColor = if (isDarkSurface) {
        lerp(baseColor, Color.Black, 0.22f)
    } else {
        lerp(baseColor, Color.White, 0.08f)
    }
    val spineHeightDp = 96 + (abs(book.bookName.hashCode()) % 22)
    val liftPadding by animateDpAsState(
        targetValue = if (isSelected) 10.dp else 0.dp,
        animationSpec = tween(durationMillis = if (animationsEnabled) 120 else 0),
        label = "spineLift"
    )
    val spineTag = "bookshelf_book_${shelfKey}_$index"

    // No book title text printed on spines — only realistic binding ribs & 3-letter branch code
    val subjectCode = remember(book.subject) {
        book.subject.trim()
            .replace("TYT ", "")
            .replace("LGS ", "")
            .replace("KPSS ", "")
            .take(3)
            .uppercase(Locale.forLanguageTag("tr"))
    }

    Box(
        modifier = Modifier
            .padding(bottom = liftPadding)
            .width(34.dp)
            .height(spineHeightDp.dp)
            .onGloballyPositioned { coords ->
                onBoundsChanged(coords.boundsInRoot())
            }
            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        lerp(spineColor, Color.White, 0.18f),
                        spineColor,
                        lerp(spineColor, Color.Black, 0.28f)
                    )
                )
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.28f),
                shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
            )
            .clickable(onClick = onClick)
            .testTag(spineTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.44f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.Black.copy(alpha = 0.16f))
                )
            }

            if (subjectCode.isNotBlank()) {
                Text(
                    text = subjectCode,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (spineColor.luminance() > 0.45f) Color.Black.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.92f),
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.Black.copy(alpha = 0.16f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color.White.copy(alpha = 0.34f))
                )
            }
        }
    }
}

@Composable
internal fun BookFormDialog(
    title: String,
    initialStage: String,
    initialSubject: String,
    initialBookName: String,
    initialPublisher: String,
    isEditing: Boolean,
    examTarget: String,
    userTrack: String,
    ydtLanguage: String,
    viewModel: StudyViewModel,
    lang: String,
    dialogTag: String,
    nameInputTag: String,
    confirmBtnTag: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onMergeRequest: (() -> Unit)? = null,
    onSave: (stage: String, subject: String, bookName: String, publisher: String) -> Unit
) {
    val view = LocalView.current
    var stage by remember {
        mutableStateOf(
            when (examTarget) {
                "YKS" -> viewModel.normalizeStageForTrack(initialStage, userTrack, examTarget).ifBlank { "TYT" }
                "LGS" -> if (initialStage.equals("SAYISAL", ignoreCase = true)) "SAYISAL" else "SÖZEL"
                "KPSS" -> if (initialStage.equals("ALAN", ignoreCase = true)) "ALAN" else "GY-GK"
                else -> ""
            }
        )
    }
    val subjectsForStage = remember(userTrack, examTarget, stage, ydtLanguage) {
        viewModel.getSubjectsForTrackAndStage(userTrack, examTarget, stage, ydtLanguage)
    }
    var selectedSubject by remember {
        mutableStateOf(
            if (initialSubject in subjectsForStage) initialSubject else subjectsForStage.firstOrNull().orEmpty()
        )
    }
    var bookNameInput by remember { mutableStateOf(initialBookName) }
    var publisherInput by remember { mutableStateOf(initialPublisher) }

    val availableStages = remember(examTarget, userTrack) {
        when (examTarget) {
            "YKS" -> listOf("TYT", if (userTrack.equals("Dil", ignoreCase = true)) "YDT" else "AYT")
            "LGS" -> listOf("SÖZEL", "SAYISAL")
            "KPSS" -> listOf("GY-GK", "ALAN")
            else -> emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 520.dp)
            .testTag(dialogTag),
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (availableStages.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableStages.forEach { st ->
                            val isSel = stage.equals(st, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                        stage = st
                                        val nextSubjects = viewModel.getSubjectsForTrackAndStage(userTrack, examTarget, st, ydtLanguage)
                                        if (selectedSubject !in nextSubjects) {
                                            selectedSubject = nextSubjects.firstOrNull().orEmpty()
                                        }
                                    }
                                    .testTag("bookshelf_form_stage_$st"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = st,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                ExpandableSubjectChipsRow(
                    subjects = subjectsForStage,
                    selectedSubject = selectedSubject,
                    lang = lang,
                    tagPrefix = "bookshelf_form_subj",
                    useFlowLayout = true,
                    onSelectSubject = { raw -> selectedSubject = raw },
                    chipFontSize = 11.sp,
                    chipCornerRadiusDp = 10
                )

                OutlinedTextField(
                    value = bookNameInput,
                    onValueChange = { bookNameInput = it },
                    label = { Text(TranslationHelper.getTranslation("agenda_book_label", lang)) },
                    placeholder = { Text(TranslationHelper.getTranslation("bookshelf_book_name_hint", lang)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(nameInputTag),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = publisherInput,
                    onValueChange = { publisherInput = it },
                    label = { Text(TranslationHelper.getTranslation("bookshelf_publisher_label", lang)) },
                    placeholder = { Text(TranslationHelper.getTranslation("bookshelf_publisher_hint", lang)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookshelf_publisher_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (isEditing && onMergeRequest != null) {
                    OutlinedButton(
                        onClick = onMergeRequest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bookshelf_merge_from_edit_btn")
                    ) {
                        Icon(Icons.Filled.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationHelper.getTranslation("bookshelf_merge_btn", lang), fontWeight = FontWeight.Bold)
                    }
                }

                if (isEditing && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bookshelf_delete_book_btn")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationHelper.getTranslation("delete", lang), fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = bookNameInput.isNotBlank() && selectedSubject.isNotBlank(),
                onClick = { onSave(stage, selectedSubject, bookNameInput, publisherInput) },
                modifier = Modifier.testTag(confirmBtnTag)
            ) {
                Text(TranslationHelper.getTranslation("save", lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(TranslationHelper.getTranslation("cancel", lang))
            }
        }
    )
}

@Composable
internal fun MergeBooksDialog(
    books: List<SavedBookEntry>,
    initialSource: SavedBookEntry?,
    lang: String,
    onDismiss: () -> Unit,
    onConfirmMerge: (source: SavedBookEntry, target: SavedBookEntry) -> Unit
) {
    val view = LocalView.current
    val selectBookHint = TranslationHelper.getTranslation("bookshelf_merge_select_book", lang)
    var selectedSource by remember(books, initialSource) {
        mutableStateOf(
            initialSource?.let { init -> books.firstOrNull { SavedBookHelper.isSameBookIdentity(it, init) } }
        )
    }
    val candidateTargets = remember(books, selectedSource) {
        val src = selectedSource
        if (src == null) books else books.filterNot { SavedBookHelper.isSameBookIdentity(it, src) }
    }
    var selectedTarget by remember(books, initialSource) {
        mutableStateOf<SavedBookEntry?>(null)
    }
    var sourceExpanded by remember { mutableStateOf(false) }
    var targetExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 520.dp)
            .testTag("bookshelf_merge_dialog"),
        title = {
            Text(
                text = TranslationHelper.getTranslation("bookshelf_merge_title", lang),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = TranslationHelper.getTranslation("bookshelf_merge_desc", lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = TranslationHelper.getTranslation("bookshelf_merge_source_label", lang),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            sourceExpanded = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bookshelf_merge_source_btn")
                    ) {
                        Text(
                            text = selectedSource?.let { "${it.displayFullTitle()} (${it.subject})" } ?: selectBookHint,
                            color = if (selectedSource != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DropdownMenu(
                        expanded = sourceExpanded,
                        onDismissRequest = { sourceExpanded = false }
                    ) {
                        books.forEach { b ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${b.displayFullTitle()} • ${b.examStage.ifBlank { b.subject }}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    selectedSource = b
                                    if (selectedTarget != null && SavedBookHelper.isSameBookIdentity(selectedTarget!!, b)) {
                                        selectedTarget = null
                                    }
                                    sourceExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = TranslationHelper.getTranslation("bookshelf_merge_target_label", lang),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            targetExpanded = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bookshelf_merge_target_btn")
                    ) {
                        Text(
                            text = selectedTarget?.let { "${it.displayFullTitle()} (${it.subject})" } ?: selectBookHint,
                            color = if (selectedTarget != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DropdownMenu(
                        expanded = targetExpanded,
                        onDismissRequest = { targetExpanded = false }
                    ) {
                        candidateTargets.forEach { b ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${b.displayFullTitle()} • ${b.examStage.ifBlank { b.subject }}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    selectedTarget = b
                                    targetExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedSource != null && selectedTarget != null &&
                    !SavedBookHelper.isSameBookIdentity(selectedSource!!, selectedTarget!!),
                onClick = {
                    val src = selectedSource ?: return@Button
                    val tgt = selectedTarget ?: return@Button
                    onConfirmMerge(src, tgt)
                },
                modifier = Modifier.testTag("bookshelf_merge_confirm_btn")
            ) {
                Text(TranslationHelper.getTranslation("bookshelf_merge_confirm", lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(TranslationHelper.getTranslation("cancel", lang))
            }
        }
    )
}
