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
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalUserTrack
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import java.util.Locale

fun isMathFamilySubject(rawSubject: String): Boolean {
    val s = rawSubject.trim().lowercase(Locale.US)
    return s == "matematik" ||
        s == "problem" ||
        s == "geometri" ||
        s == "math" ||
        s == "mathematics" ||
        s == "word problems" ||
        s == "geometry" ||
        s == "lgs matematik" ||
        s == "lgs problem" ||
        s == "lgs geometri" ||
        s == "lgs math" ||
        s == "lgs word problems" ||
        s == "lgs geometry" ||
        s == "kpss matematik" ||
        s == "kpss problem" ||
        s == "kpss geometri" ||
        s == "kpss math" ||
        s == "kpss word problems" ||
        s == "kpss geometry"
}

fun isTurkishFamilySubject(rawSubject: String): Boolean {
    val s = TranslationHelper.canonicalSubject(rawSubject).trim().lowercase(Locale.forLanguageTag("tr"))
    return s == "tyt türkçe" ||
        s == "türkçe" ||
        s == "turkish" ||
        s == "paragraf" ||
        s == "lgs türkçe" ||
        s == "lgs paragraf" ||
        s == "kpss türkçe" ||
        s == "kpss paragraf"
}

private sealed class SubjectDisplaySlot {
    data class Single(val raw: String) : SubjectDisplaySlot()
    data class Group(val groupKey: String, val members: List<String>) : SubjectDisplaySlot()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandableSubjectChipsRow(
    subjects: List<String>,
    selectedSubject: String?,
    lang: String,
    tagPrefix: String,
    onSelectSubject: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useFlowLayout: Boolean = false,
    useTertiaryAccent: Boolean = false,
    leadingNoneLabel: String? = null,
    isNoneSelected: Boolean = false,
    onSelectNone: (() -> Unit)? = null,
    noneTag: String? = null,
    trailingOtherLabel: String? = null,
    isOtherSelected: Boolean = false,
    onSelectOther: (() -> Unit)? = null,
    otherTag: String? = null,
    chipFontSize: TextUnit = 12.sp,
    chipCornerRadiusDp: Int = 16,
    horizontalSpacingDp: Int = 6,
    mathToggleTagOverride: String? = null,
    turkishToggleTagOverride: String? = null,
    mathRowTag: String = "${tagPrefix}_math_chips_row",
    turkishRowTag: String = "${tagPrefix}_turkish_chips_row",
    mathSubchipTagProvider: ((Int, String) -> String)? = null,
    turkishSubchipTagProvider: ((Int, String) -> String)? = null,
    animationsEnabled: Boolean = LocalAnimationsEnabled.current
) {
    val mathMembers = remember(subjects) { subjects.filter { isMathFamilySubject(it) } }
    val turkishMembers = remember(subjects) { subjects.filter { isTurkishFamilySubject(it) } }

    val displaySlots = remember(subjects, mathMembers, turkishMembers) {
        val result = mutableListOf<SubjectDisplaySlot>()
        var addedMath = false
        var addedTurkish = false
        subjects.forEach { subj ->
            when {
                isTurkishFamilySubject(subj) -> {
                    if (turkishMembers.size > 1) {
                        if (!addedTurkish) {
                            addedTurkish = true
                            result.add(SubjectDisplaySlot.Group("TURKISH", turkishMembers))
                        }
                    } else {
                        result.add(SubjectDisplaySlot.Single(subj))
                    }
                }
                isMathFamilySubject(subj) -> {
                    if (mathMembers.size > 1) {
                        if (!addedMath) {
                            addedMath = true
                            result.add(SubjectDisplaySlot.Group("MATH", mathMembers))
                        }
                    } else {
                        result.add(SubjectDisplaySlot.Single(subj))
                    }
                }
                else -> result.add(SubjectDisplaySlot.Single(subj))
            }
        }
        result.toList()
    }

    var expandedGroup by remember(subjects) { mutableStateOf<String?>(null) }
    val userTrack = LocalUserTrack.current
    val view = LocalView.current

    val activeColor = if (useTertiaryAccent) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val onActiveColor = if (useTertiaryAccent) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary
    val unselectedBg = if (useTertiaryAccent) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
    val onUnselected = if (useTertiaryAccent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val expandedBoxBg = if (useTertiaryAccent) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }

    val isSubjectSelected: (String) -> Boolean = { raw ->
        if (isOtherSelected || selectedSubject.isNullOrBlank()) {
            false
        } else {
            val loc = TranslationHelper.localizeSubject(raw, lang, userTrack)
            val locDefault = TranslationHelper.localizeSubject(raw, lang)
            selectedSubject == raw || selectedSubject == loc || selectedSubject == locDefault
        }
    }

    @Composable
    fun RenderLeadingNone() {
        if (leadingNoneLabel != null && onSelectNone != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(chipCornerRadiusDp.dp))
                    .background(
                        if (isNoneSelected) MaterialTheme.colorScheme.secondaryContainer
                        else unselectedBg
                    )
                    .clickable(enabled = enabled) {
                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                        expandedGroup = null
                        onSelectNone()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .then(if (!noneTag.isNullOrBlank()) Modifier.testTag(noneTag) else Modifier)
            ) {
                Text(
                    text = leadingNoneLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = chipFontSize
                    ),
                    color = if (isNoneSelected) MaterialTheme.colorScheme.onSecondaryContainer else onUnselected,
                    maxLines = 1
                )
            }
        }
    }

    @Composable
    fun RenderSlot(slot: SubjectDisplaySlot) {
        when (slot) {
            is SubjectDisplaySlot.Single -> {
                val isSel = isSubjectSelected(slot.raw)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(chipCornerRadiusDp.dp))
                        .background(if (isSel) activeColor else unselectedBg)
                        .clickable(enabled = enabled) {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            expandedGroup = null
                            onSelectSubject(slot.raw)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("${tagPrefix}_${slot.raw}")
                ) {
                    Text(
                        text = TranslationHelper.localizeSubject(slot.raw, lang, userTrack),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = chipFontSize
                        ),
                        color = if (isSel) onActiveColor else onUnselected,
                        maxLines = 1
                    )
                }
            }

            is SubjectDisplaySlot.Group -> {
                val isGroupSelected = !isOtherSelected && slot.members.any { isSubjectSelected(it) }
                val baseRaw = slot.members.first()
                val baseLoc = TranslationHelper.localizeSubject(baseRaw, lang, userTrack)
                val selectedMemberRaw = slot.members.firstOrNull { isSubjectSelected(it) }
                val selectedMemberLoc = selectedMemberRaw?.let { TranslationHelper.localizeSubject(it, lang, userTrack) }
                val labelText = if (selectedMemberLoc != null && selectedMemberLoc != baseLoc) {
                    "$baseLoc ($selectedMemberLoc)"
                } else {
                    baseLoc
                }
                val isExpanded = expandedGroup == slot.groupKey
                val tag = when (slot.groupKey) {
                    "MATH" -> mathToggleTagOverride ?: "${tagPrefix}_$baseRaw"
                    else -> turkishToggleTagOverride ?: "${tagPrefix}_$baseRaw"
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(chipCornerRadiusDp.dp))
                        .background(if (isGroupSelected) activeColor else unselectedBg)
                        .clickable(enabled = enabled) {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            if (!isGroupSelected) {
                                onSelectSubject(baseRaw)
                            }
                            expandedGroup = if (isExpanded) null else slot.groupKey
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag(tag),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = chipFontSize
                        ),
                        color = if (isGroupSelected) onActiveColor else onUnselected,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = baseLoc,
                        tint = if (isGroupSelected) onActiveColor else onUnselected,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    @Composable
    fun RenderTrailingOther() {
        if (trailingOtherLabel != null && onSelectOther != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(chipCornerRadiusDp.dp))
                    .background(if (isOtherSelected) activeColor else unselectedBg)
                    .clickable(enabled = enabled) {
                        expandedGroup = null
                        onSelectOther()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .then(if (!otherTag.isNullOrBlank()) Modifier.testTag(otherTag) else Modifier)
            ) {
                Text(
                    text = trailingOtherLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = chipFontSize
                    ),
                    color = if (isOtherSelected) onActiveColor else onUnselected,
                    maxLines = 1
                )
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (useFlowLayout) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacingDp.dp),
                verticalArrangement = Arrangement.spacedBy(horizontalSpacingDp.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RenderLeadingNone()
                displaySlots.forEach { slot -> RenderSlot(slot) }
                RenderTrailingOther()
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacingDp.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (leadingNoneLabel != null && onSelectNone != null) {
                    item(key = "none") { RenderLeadingNone() }
                }
                items(
                    items = displaySlots,
                    key = {
                        when (it) {
                            is SubjectDisplaySlot.Single -> "s_${it.raw}"
                            is SubjectDisplaySlot.Group -> "g_${it.groupKey}"
                        }
                    }
                ) { slot ->
                    RenderSlot(slot)
                }
                if (trailingOtherLabel != null && onSelectOther != null) {
                    item(key = "other") { RenderTrailingOther() }
                }
            }
        }

        val activeGroupSlot = displaySlots
            .filterIsInstance<SubjectDisplaySlot.Group>()
            .firstOrNull { it.groupKey == expandedGroup }

        AnimatedVisibility(
            visible = activeGroupSlot != null && !isOtherSelected,
            enter = if (animationsEnabled) {
                fadeIn(tween(70, easing = FastOutSlowInEasing)) +
                    expandVertically(tween(70, easing = FastOutSlowInEasing))
            } else EnterTransition.None,
            exit = if (animationsEnabled) {
                fadeOut(tween(60, easing = FastOutSlowInEasing)) +
                    shrinkVertically(tween(60, easing = FastOutSlowInEasing))
            } else ExitTransition.None
        ) {
            activeGroupSlot?.let { group ->
                val baseRaw = group.members.first()
                val rowTag = if (group.groupKey == "MATH") mathRowTag else turkishRowTag
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(expandedBoxBg)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag(rowTag),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    group.members.forEachIndexed { idx, rawMember ->
                        val isSubSel = isSubjectSelected(rawMember)
                        val locName = TranslationHelper.localizeSubject(rawMember, lang, userTrack)
                        val subTag = when (group.groupKey) {
                            "MATH" -> mathSubchipTagProvider?.invoke(idx, rawMember)
                                ?: if (rawMember == baseRaw) "${tagPrefix}_sub_$rawMember" else "${tagPrefix}_$rawMember"
                            else -> turkishSubchipTagProvider?.invoke(idx, rawMember)
                                ?: if (rawMember == baseRaw) "${tagPrefix}_sub_$rawMember" else "${tagPrefix}_$rawMember"
                        }
                        val subUnselectedBg: Color = if (useTertiaryAccent) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        val subOnUnselected: Color = if (useTertiaryAccent) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSubSel) activeColor else subUnselectedBg)
                                .clickable(enabled = enabled) {
                                    performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                    onSelectSubject(rawMember)
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag(subTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = locName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSubSel) onActiveColor else subOnUnselected,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
