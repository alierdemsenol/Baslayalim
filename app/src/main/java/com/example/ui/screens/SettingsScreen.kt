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

import android.Manifest
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.ui.components.InteractiveTutorialOverlay
import com.example.ui.components.TutorialCatalog
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppHapticTone
import com.example.util.LocalSyncHelper
import com.example.util.TranslationHelper
import com.example.util.UpdateCheckResult
import com.example.util.UpdateCheckerHelper
import com.example.util.performAppHaptic
import com.example.widget.ExamWidgetUpdater
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
private fun SettingsWifiDiscoveryEffect(viewModel: StudyViewModel) {
    DisposableEffect(Unit) {
        viewModel.clearLanTransferStatus()
        viewModel.startLanDiscovery(mode = "TRANSFER")
        onDispose {
            viewModel.stopLanDiscovery()
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: StudyViewModel,
    onBack: (() -> Unit)? = null
) {
    val lang by viewModel.userLanguage.collectAsState()
    val currentName by viewModel.userName.collectAsState()
    val currentTrack by viewModel.userTrack.collectAsState()
    val currentExamTarget by viewModel.examTarget.collectAsState()
    val currentYdtLang by viewModel.ydtLanguage.collectAsState()
    val currentThemePalette by viewModel.themePalette.collectAsState()
    val currentThemeMode by viewModel.themeMode.collectAsState()
    val isEffectiveDark = com.example.ui.theme.LocalIsDarkThemeActive.current
    val currentSyncKey by viewModel.syncKey.collectAsState()
    val customTimers by viewModel.customTimers.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val deviceUniqueCode by viewModel.deviceUniqueCode.collectAsState()
    val isParentPairingEnabled by viewModel.isParentPairingEnabled.collectAsState()
    val isMotivationNotificationEnabled by viewModel.isMotivationNotificationEnabled.collectAsState()
    val isAgendaReminderEnabled by viewModel.isAgendaReminderEnabled.collectAsState()
    val motivationNotifHour by viewModel.motivationNotifHour.collectAsState()
    val motivationNotifMinute by viewModel.motivationNotifMinute.collectAsState()
    val agendaNotifHour by viewModel.agendaNotifHour.collectAsState()
    val agendaNotifMinute by viewModel.agendaNotifMinute.collectAsState()
    var versionTapCount by remember { mutableIntStateOf(0) }
    var devOptionsUnlocked by remember { mutableStateOf(false) }
    val savedTransferDevices by viewModel.savedTransferDevices.collectAsState()
    val discoveredPeers by viewModel.discoveredPeers.collectAsState()
    val lanTransferStatus by viewModel.lanTransferStatus.collectAsState()
    val toastEvent by viewModel.toastEvent.collectAsState()
    val completedTutorials by viewModel.completedTutorials.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Genel, 1 = Yedekleme

    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    var selectedTarget by remember(currentExamTarget) { mutableStateOf(currentExamTarget) }
    var selectedTrack by remember(currentTrack) { mutableStateOf(currentTrack) }
    var selectedYdtLang by remember(currentYdtLang) { mutableStateOf(currentYdtLang) }

    var showAddCustomTimerDialog by remember { mutableStateOf(false) }
    var showEditExamDialog by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportedJsonString by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonInput by remember { mutableStateOf("") }
    var showBugReportDialog by remember { mutableStateOf(false) }
    var bugReportText by remember { mutableStateOf("") }
    var bugReportFile by remember { mutableStateOf<File?>(null) }
    var showLegacyWifiMenu by remember { mutableStateOf(false) }
    var showLegacyWifiModal by remember { mutableStateOf(false) }
    var isProfileExpanded by remember { mutableStateOf(false) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateAvailableInfo by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }

    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val myHardware = remember { LocalSyncHelper.getDeviceBrandAndModel() }
    val isParent = userRole == UserPreferences.ROLE_PARENT

    fun openNotifTimePicker(initialHour: Int, initialMinute: Int, onPicked: (Int, Int) -> Unit) {
        performAppHaptic(view, AppHapticTone.KEY_TAP)
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                performAppHaptic(view, AppHapticTone.CONFIRM)
                onPicked(hourOfDay, minute)
            },
            initialHour,
            initialMinute,
            true
        ).show()
    }

    var pendingNotificationToggle by remember { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            val target = pendingNotificationToggle
            pendingNotificationToggle = null
            if (granted) {
                when (target) {
                    "MOTIVATION" -> viewModel.setMotivationNotificationEnabled(true)
                    "AGENDA" -> viewModel.setAgendaReminderEnabled(true)
                }
            } else {
                Toast.makeText(
                    context,
                    TranslationHelper.getTranslation("notif_permission_needed", lang),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    )

    fun onToggleMotivationNotification(enabled: Boolean) {
        if (!enabled) {
            viewModel.setMotivationNotificationEnabled(false)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingNotificationToggle = "MOTIVATION"
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setMotivationNotificationEnabled(true)
        }
    }

    fun onToggleAgendaReminder(enabled: Boolean) {
        if (!enabled) {
            viewModel.setAgendaReminderEnabled(false)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingNotificationToggle = "AGENDA"
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setAgendaReminderEnabled(true)
        }
    }

    LaunchedEffect(toastEvent) {
        toastEvent?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastEvent()
        }
    }

    if (selectedTab == 1) {
        SettingsWifiDiscoveryEffect(viewModel = viewModel)
    }

    val saveBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            uri?.let { targetUri ->
                try {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(exportedJsonString.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(
                        context,
                        TranslationHelper.getTranslation("backup_saved_toast", lang),
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "${TranslationHelper.getTranslation("file_read_error", lang)}: ${e.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    )

    val saveBugReportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
        onResult = { uri ->
            uri?.let { targetUri ->
                try {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(bugReportText.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(
                        context,
                        TranslationHelper.getTranslation("report_saved_toast", lang),
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "${TranslationHelper.getTranslation("file_read_error", lang)}: ${e.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    )

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            uri?.let { selectedUri ->
                try {
                    val inputStream = context.contentResolver.openInputStream(selectedUri)
                    val jsonString = inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                    if (jsonString.isNotBlank()) {
                        scope.launch {
                            val success = viewModel.importBackupJson(jsonString)
                            val msg = if (success) TranslationHelper.getTranslation("backup_loaded", lang)
                            else TranslationHelper.getTranslation("backup_invalid", lang)
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "${TranslationHelper.getTranslation("file_read_error", lang)}: ${e.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    )

    val tracks = remember { listOf("Sayısal", "Eşit Ağırlık", "Sözel", "Dil") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // HEADER
            item(key = "settings_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = TranslationHelper.getTranslation("back", lang),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Text(
                        text = TranslationHelper.getTranslation("settings_header", lang),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // FAST 2-TAB SEGMENTED SWITCHER (Genel | Yedek & Wi-Fi)
            item(key = "settings_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        0 to TranslationHelper.getTranslation("settings_tab_general", lang),
                        1 to TranslationHelper.getTranslation("settings_tab_sync_wifi", lang)
                    ).forEach { (tabIdx, tabLabel) ->
                        val isSel = selectedTab == tabIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    selectedTab = tabIdx
                                }
                                .testTag("settings_tab_$tabIdx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                // TAB 0: GENEL (Profile, Theme, Dark Focus Mode, Custom Timers, Exam Dates, About)
                item(key = "settings_profile") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        performAppHaptic(view, AppHapticTone.KEY_TAP)
                                        isProfileExpanded = !isProfileExpanded
                                    }
                                    .padding(horizontal = 4.dp)
                                    .testTag("profile_expand_header"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation("profile_info", lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = if (isProfileExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = if (isProfileExpanded) {
                                        TranslationHelper.getTranslation("close", lang)
                                    } else {
                                        TranslationHelper.getTranslation("profile_info", lang)
                                    },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isProfileExpanded) {
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text(TranslationHelper.getTranslation("your_name", lang)) },
                                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!isParent) {
                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = TranslationHelper.getTranslation("target_exam", lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                val examTargetsList = remember(lang) {
                                    listOf(
                                        Triple("YKS", "YKS", TranslationHelper.getTranslation("exam_yks_sub", lang)),
                                        Triple("LGS", "LGS", TranslationHelper.getTranslation("exam_lgs_sub", lang)),
                                        Triple("KPSS", "KPSS", TranslationHelper.getTranslation("exam_kpss_sub", lang))
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    examTargetsList.forEach { (target, code, sub) ->
                                        val isSelected = selectedTarget == target
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable { selectedTarget = target }
                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = code,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectedTarget == "YKS") {
                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = TranslationHelper.getTranslation("your_track_label", lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        tracks.forEach { rawTrack ->
                                            val isSelected = selectedTrack == rawTrack
                                            val locTrack = TranslationHelper.localizeTrack(rawTrack, lang)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(52.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                                    .border(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { selectedTrack = rawTrack }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = locTrack,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = if (locTrack.length > 8) 10.sp else 12.sp,
                                                        lineHeight = 13.sp
                                                    ),
                                                    textAlign = TextAlign.Center,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }

                                    if (selectedTrack == "Dil") {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = TranslationHelper.getTranslation("ydt_language_label", lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        val ydtLanguages = remember { listOf("İngilizce", "Almanca", "Fransızca", "Arapça", "Rusça") }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ydtLanguages.forEach { yLang ->
                                                val isLangSel = selectedYdtLang == yLang
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isLangSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                                        .clickable { selectedYdtLang = yLang }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = yLang,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isLangSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else if (selectedTarget == "KPSS") {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = TranslationHelper.getTranslation("kpss_info_box", lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                    val trackToSave = when (selectedTarget) {
                                        "LGS" -> "LGS Genel"
                                        "KPSS" -> "KPSS Genel"
                                        else -> selectedTrack
                                    }
                                    viewModel.saveUserProfile(
                                        name = nameInput.trim(),
                                        track = trackToSave,
                                        target = selectedTarget,
                                        ydtLanguage = selectedYdtLang,
                                        role = userRole
                                    )
                                    isProfileExpanded = false
                                    Toast.makeText(
                                        context,
                                        TranslationHelper.getTranslation("profile_updated", lang),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_profile_btn")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(TranslationHelper.getTranslation("save_changes", lang), fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                    val nextRole = if (isParent) UserPreferences.ROLE_STUDENT else UserPreferences.ROLE_PARENT
                                    viewModel.setUserRole(nextRole)
                                    onBack?.invoke()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_switch_role_btn")
                            ) {
                                Icon(Icons.Filled.SupervisorAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isParent) {
                                        TranslationHelper.getTranslation("switch_to_student", lang)
                                    } else {
                                        TranslationHelper.getTranslation("switch_to_parent", lang)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            }
                        }
                    }
                }

                if (!isParent) {
                    // STUDENT: PARENT PAIRING MENU SWITCH (directly below Profile)
                    item(key = "settings_parent_pairing_switch") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.SupervisorAccount,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = TranslationHelper.getTranslation("parent_pairing_switch_title", lang),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation("parent_pairing_switch_desc", lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isParentPairingEnabled,
                                    onCheckedChange = { viewModel.setParentPairingEnabled(it) },
                                    modifier = Modifier.testTag("settings_parent_pairing_switch")
                                )
                            }
                        }
                    }
                }



                // APP STYLE (UYGULAMA BİÇEMİ) & PURE BLACK DARK SWITCH & ACCENT COLOR CARD
                item(key = "settings_theme") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("theme_section_title", lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = TranslationHelper.getTranslation("theme_section_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = TranslationHelper.getTranslation("theme_palette_title", lang),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            val paletteSpecs = listOf(
                                UserPreferences.PALETTE_MATERIAL to Triple(
                                    TranslationHelper.getTranslation("theme_palette_material", lang),
                                    Color(0xFFE82555),
                                    listOf(Color(0xFFFFDCE6), Color(0xFF9A355A), Color(0xFF000000))
                                ),
                                UserPreferences.PALETTE_SUBYE to Triple(
                                    TranslationHelper.getTranslation("theme_palette_subye", lang),
                                    Color(0xFF7D5A44),
                                    listOf(Color(0xFFE6D8C5), Color(0xFF967861), Color(0xFF000000))
                                ),
                                UserPreferences.PALETTE_GOKCE to Triple(
                                    TranslationHelper.getTranslation("theme_palette_gokce", lang),
                                    Color(0xFF2E7BB8),
                                    listOf(Color(0xFFD3E8FA), Color(0xFF4F85A6), Color(0xFF000000))
                                ),
                                UserPreferences.PALETTE_AYDER to Triple(
                                    TranslationHelper.getTranslation("theme_palette_ayder", lang),
                                    Color(0xFF3B7A57),
                                    listOf(Color(0xFFCFE7D8), Color(0xFF547D64), Color(0xFF000000))
                                ),
                                UserPreferences.PALETTE_BOZKIR to Triple(
                                    TranslationHelper.getTranslation("theme_palette_bozkir", lang),
                                    Color(0xFFD97226),
                                    listOf(Color(0xFFEDD19E), Color(0xFFE5BF88), Color(0xFF000000))
                                )
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                paletteSpecs.forEach { (paletteKey, spec) ->
                                    val (title, primarySwatch, secondarySwatches) = spec
                                    val isSelected = currentThemePalette == paletteKey

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            )
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                performAppHaptic(view, AppHapticTone.KEY_TAP)
                                                viewModel.updateThemePalette(paletteKey)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("settings_palette_$paletteKey"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(primarySwatch)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(primarySwatch)
                                            )
                                            secondarySwatches.forEach { swatch ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch)
                                                        .border(
                                                            width = 1.dp,
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                                            shape = CircleShape
                                                        )
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = TranslationHelper.getTranslation("appearance_mode", lang),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val modeItems = listOf(
                                    "SYSTEM" to TranslationHelper.getTranslation("theme_system", lang),
                                    "LIGHT" to TranslationHelper.getTranslation("theme_light", lang),
                                    "DARK" to TranslationHelper.getTranslation("theme_dark", lang)
                                )
                                modeItems.forEach { (mode, label) ->
                                    val isSelected = currentThemeMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                performAppHaptic(view, AppHapticTone.KEY_TAP)
                                                viewModel.updateThemeMode(mode)
                                            }
                                            .testTag("settings_theme_mode_$mode"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // NOTIFICATION PREFERENCES CARD (Günün Motivasyonu & Akşam Ajandaya İşle Hatırlatması — Öğrenci için)
                if (!isParent) {
                    item(key = "settings_notifications") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_notifications_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation("settings_notif_title", lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("settings_notif_desc", lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                val pickTimeCd = TranslationHelper.getTranslation("notif_time_pick_cd", lang)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = TranslationHelper.getTranslation("notif_motivation_title", lang),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = TranslationHelper.getTranslation("notif_motivation_desc", lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                MaterialTheme.colorScheme.primaryContainer.copy(
                                                    alpha = if (isMotivationNotificationEnabled) 1f else 0.55f
                                                )
                                            )
                                            .clickable {
                                                openNotifTimePicker(motivationNotifHour, motivationNotifMinute) { h, m ->
                                                    viewModel.setMotivationNotificationTime(h, m)
                                                }
                                            }
                                            .semantics { contentDescription = pickTimeCd }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("settings_motivation_time_btn"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccessTime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", motivationNotifHour, motivationNotifMinute),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = isMotivationNotificationEnabled,
                                        onCheckedChange = {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            onToggleMotivationNotification(it)
                                        },
                                        modifier = Modifier.testTag("settings_motivation_notif_switch")
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = TranslationHelper.getTranslation("notif_agenda_title", lang),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = TranslationHelper.getTranslation("notif_agenda_desc", lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                MaterialTheme.colorScheme.primaryContainer.copy(
                                                    alpha = if (isAgendaReminderEnabled) 1f else 0.55f
                                                )
                                            )
                                            .clickable {
                                                openNotifTimePicker(agendaNotifHour, agendaNotifMinute) { h, m ->
                                                    viewModel.setAgendaReminderTime(h, m)
                                                }
                                            }
                                            .semantics { contentDescription = pickTimeCd }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("settings_agenda_time_btn"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccessTime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", agendaNotifHour, agendaNotifMinute),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = isAgendaReminderEnabled,
                                        onCheckedChange = {
                                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                                            onToggleAgendaReminder(it)
                                        },
                                        modifier = Modifier.testTag("settings_agenda_notif_switch")
                                    )
                                }
                            }
                        }
                    }
                }

                // EXAM DATES & CUSTOM COUNTDOWNS CARD (Filtered by Exam Target & Track)
                item(key = "settings_exam_dates") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_exam_dates_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation("edit_exam_dates_title", lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (!isParent) {
                                    IconButton(
                                        onClick = { showAddCustomTimerDialog = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("add_custom_timer_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = TranslationHelper.getTranslation("add_custom_timer", lang),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = TranslationHelper.getTranslation("edit_exam_dates_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            val isTr = lang == "TR"
                            val examsToDisplay = remember(isTr, currentExamTarget, currentTrack) {
                                when (currentExamTarget) {
                                    "LGS" -> if (isTr) {
                                        listOf(Triple("LGS", "LGS Sınavı", "6 Haziran 2027"))
                                    } else {
                                        listOf(Triple("LGS", "LGS High School Exam", "June 6, 2027"))
                                    }
                                    "KPSS" -> if (isTr) {
                                        listOf(Triple("KPSS", "KPSS Lisans", "18 Temmuz 2027"))
                                    } else {
                                        listOf(Triple("KPSS", "KPSS Civil Service", "July 18, 2027"))
                                    }
                                    else -> {
                                        val isDil = currentTrack == "Dil"
                                        if (isTr) {
                                            listOf(
                                                Triple("MSÜ", "MSÜ Askeri Sınav", "20 Mart 2027"),
                                                Triple("TYT", "TYT (YKS 1. Oturum)", "19 Haziran 2027"),
                                                if (isDil) Triple("YDT", "YDT (YKS 3. Oturum)", "20 Haziran 2027")
                                                else Triple("AYT", "AYT (YKS 2. Oturum)", "20 Haziran 2027")
                                            )
                                        } else {
                                            listOf(
                                                Triple("MSÜ", "MSÜ Military Exam", "March 20, 2027"),
                                                Triple("TYT", "TYT (YKS Session 1)", "June 19, 2027"),
                                                if (isDil) Triple("YDT", "YDT (YKS Session 3)", "June 20, 2027")
                                                else Triple("AYT", "AYT (YKS Session 2)", "June 20, 2027")
                                            )
                                        }
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                examsToDisplay.forEach { (code, title, defaultDate) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${TranslationHelper.getTranslation("default_prefix", lang)} $defaultDate",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { showEditExamDialog = code },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(TranslationHelper.getTranslation("edit", lang), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (!isParent && customTimers.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation("custom_timers_title", lang),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                val now = remember(customTimers) { System.currentTimeMillis() }
                                val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US) }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    customTimers.forEach { timer ->
                                        val diff = (timer.targetTimestamp - now).coerceAtLeast(0)
                                        val daysRemaining = diff / (24L * 3600L * 1000L)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Timer,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = timer.title,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = sdf.format(Date(timer.targetTimestamp)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = ExamWidgetUpdater.formatCountdownText(timer.title, daysRemaining, isTr),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(4.dp))
                                                IconButton(
                                                    onClick = {
                                                        viewModel.deleteCustomTimer(timer)
                                                        Toast.makeText(
                                                            context,
                                                            "\"${timer.title}\" ${TranslationHelper.getTranslation("timer_deleted", lang)}",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = TranslationHelper.getTranslation("delete", lang),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(20.dp)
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

                // ABOUT CARD (Update Check -> Releases -> Developer -> Footer w/ 7-tap dev unlock)
                item(key = "settings_about") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_about_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = TranslationHelper.getTranslation("about_title", lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            val aboutIconBg = if (isEffectiveDark) Color(0xFF0B080A) else Color(0xFF191216)
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(aboutIconBg)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.app_icon_pencil),
                                    contentDescription = "Başlayalım",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(60.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = TranslationHelper.getTranslation("app_name", lang),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = String.format(
                                    Locale.US,
                                    TranslationHelper.getTranslation("about_footer_fmt", lang),
                                    BuildConfig.VERSION_NAME
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                        if (!devOptionsUnlocked) {
                                            versionTapCount += 1
                                            if (versionTapCount >= 7) {
                                                devOptionsUnlocked = true
                                                performAppHaptic(view, AppHapticTone.CONFIRM)
                                                Toast.makeText(
                                                    context,
                                                    TranslationHelper.getTranslation("dev_options_unlocked", lang),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_license_footer")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (devOptionsUnlocked) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val (text, file) = viewModel.generatePrivacySafeBugReport()
                                            bugReportText = text
                                            bugReportFile = file
                                            showBugReportDialog = true
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("bug_report_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(TranslationHelper.getTranslation("bug_report_btn", lang), fontWeight = FontWeight.SemiBold)
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            OutlinedButton(
                                enabled = !isCheckingUpdates,
                                onClick = {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    isCheckingUpdates = true
                                    scope.launch {
                                        val result = UpdateCheckerHelper.checkForUpdates(BuildConfig.VERSION_NAME)
                                        isCheckingUpdates = false
                                        when (result) {
                                            is UpdateCheckResult.UpToDate -> {
                                                Toast.makeText(
                                                    context,
                                                    TranslationHelper.getTranslation("update_up_to_date", lang),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            is UpdateCheckResult.UpdateAvailable -> {
                                                updateAvailableInfo = result
                                            }
                                            is UpdateCheckResult.Error -> {
                                                Toast.makeText(
                                                    context,
                                                    TranslationHelper.getTranslation("update_error", lang),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("check_updates_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(TranslationHelper.getTranslation("update_checking", lang))
                                } else {
                                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(TranslationHelper.getTranslation("check_updates_btn", lang))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/alierdemsenol/Baslayalim/releases"))
                                    context.startActivity(intent)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("github_releases_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("github_releases", lang),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            FilledTonalButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/alierdemsenol"))
                                    context.startActivity(intent)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("developer_apps_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = TranslationHelper.getTranslation("developer_apps", lang),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                // TAB 1: YEDEKLEME (Auto LAN Discovery, Saved Devices, 3-Dot Legacy Sync, JSON Backup)
                item(key = "settings_wifi_sync") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Wifi,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation("sync_title", lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { showLegacyWifiMenu = true },
                                        modifier = Modifier.testTag("settings_wifi_legacy_menu_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = TranslationHelper.getTranslation("more_options", lang)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showLegacyWifiMenu,
                                        onDismissRequest = { showLegacyWifiMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(TranslationHelper.getTranslation("legacy_sync_menu_item", lang)) },
                                            leadingIcon = { Icon(Icons.Filled.Wifi, contentDescription = null) },
                                            onClick = {
                                                showLegacyWifiMenu = false
                                                showLegacyWifiModal = true
                                            },
                                            modifier = Modifier.testTag("settings_legacy_sync_item")
                                        )
                                    }
                                }
                            }

                            // Compact Device Identity (Brand Model • #12345)
                            val ownRoleLabel = if (userRole == UserPreferences.ROLE_PARENT) {
                                TranslationHelper.getTranslation("role_badge_parent", lang)
                            } else {
                                TranslationHelper.getTranslation("role_badge_student", lang)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$myHardware • #$deviceUniqueCode",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ownRoleLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (lanTransferStatus.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = lanTransferStatus,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }

                            // Nearby Discovered Devices on Same Wi-Fi (Saved online devices pinned to top)
                            Text(
                                text = TranslationHelper.getTranslation("nearby_devices_title", lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = TranslationHelper.getTranslation("nearby_devices_scanning", lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (discoveredPeers.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = TranslationHelper.getTranslation("nearby_devices_empty", lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (discoveredPeers.isNotEmpty()) {
                    val savedTransferIds = savedTransferDevices.map { it.id }.toSet()
                    val orderedTransferPeers = discoveredPeers.sortedByDescending { it.stableId in savedTransferIds }
                    itemsIndexed(orderedTransferPeers, key = { idx, p -> "swd_${idx}_${p.stableId}" }) { idx, peer ->
                        val isSaved = peer.stableId in savedTransferIds
                        val roleBadge = if (peer.role == UserPreferences.ROLE_PARENT) {
                            TranslationHelper.getTranslation("role_badge_parent", lang)
                        } else {
                            TranslationHelper.getTranslation("role_badge_student", lang)
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSaved) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Devices else Icons.Filled.Wifi,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = peer.compactSummary(),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isSaved) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = TranslationHelper.getTranslation("saved_device_online_badge", lang),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = roleBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSaved) {
                                        IconButton(
                                            onClick = { viewModel.removeTransferDevice(peer.stableId) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("remove_saved_transfer_peer_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = TranslationHelper.getTranslation("delete", lang),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { viewModel.saveTransferDevice(peer) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("save_transfer_peer_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.BookmarkAdd,
                                                contentDescription = TranslationHelper.getTranslation("save_device", lang),
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.syncWithPeerAuto(peer.ip, peer.port) { status ->
                                                Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("sync_discovered_peer_$idx")
                                    ) {
                                        Text(TranslationHelper.getTranslation("sync_now_btn", lang))
                                    }
                                }
                            }
                        }
                    }
                }

                // BACKUP & RESTORE CARD
                item(key = "settings_backup") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = TranslationHelper.getTranslation("backup_title", lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = TranslationHelper.getTranslation("backup_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            exportedJsonString = viewModel.exportBackupJson()
                                            showExportDialog = true
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("export_backup_btn"),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(TranslationHelper.getTranslation("export_backup", lang))
                                }

                                OutlinedButton(
                                    onClick = { showImportDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("import_backup_btn"),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(TranslationHelper.getTranslation("import_backup", lang))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == 1 && !isParent &&
            completedTutorials.contains(TutorialCatalog.KEY_SETTINGS) &&
            !completedTutorials.contains(TutorialCatalog.KEY_BACKUP)
        ) {
            InteractiveTutorialOverlay(
                visible = true,
                screenKey = TutorialCatalog.KEY_BACKUP,
                lang = lang,
                onComplete = { viewModel.markTutorialSeen(TutorialCatalog.KEY_BACKUP) }
            )
        }
    }

    if (showLegacyWifiModal) {
        SettingsLegacyWifiModal(
            lang = lang,
            currentSyncKey = currentSyncKey,
            onRefreshKey = {
                val newKey = LocalSyncHelper.generate4DigitKey()
                viewModel.updateSyncKey(newKey)
                Toast.makeText(
                    context,
                    "${TranslationHelper.getTranslation("new_key_generated", lang)}: $newKey",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showLegacyWifiModal = false },
            onPairSync = { ip, pin, onDone ->
                scope.launch {
                    LocalSyncHelper.connectAndSyncClient(context, ip, pin) { status ->
                        viewModel.refreshPreferencesState()
                        onDone(status)
                    }
                }
            }
        )
    }

    // Edit Exam Date Dialog
    showEditExamDialog?.let { targetExam ->
        var dInput by remember(targetExam) {
            mutableStateOf(
                when (targetExam) {
                    "MSÜ" -> "20"
                    "TYT" -> "19"
                    "AYT", "YDT" -> "20"
                    "LGS" -> "6"
                    "KPSS" -> "18"
                    else -> "20"
                }
            )
        }
        var mInput by remember(targetExam) {
            mutableStateOf(
                when (targetExam) {
                    "MSÜ" -> "3"
                    "KPSS" -> "7"
                    else -> "6"
                }
            )
        }
        var yInput by remember(targetExam) { mutableStateOf("2027") }

        AlertDialog(
            onDismissRequest = { showEditExamDialog = null },
            title = { Text("$targetExam ${TranslationHelper.getTranslation("edit_exam_dialog_suffix", lang)}") },
            text = {
                Column {
                    Text(TranslationHelper.getTranslation("enter_dmy", lang))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dInput,
                            onValueChange = { dInput = it.filter { c -> c.isDigit() } },
                            label = { Text(TranslationHelper.getTranslation("day", lang)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mInput,
                            onValueChange = { mInput = it.filter { c -> c.isDigit() } },
                            label = { Text(TranslationHelper.getTranslation("month", lang)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = yInput,
                            onValueChange = { yInput = it.filter { c -> c.isDigit() } },
                            label = { Text(TranslationHelper.getTranslation("year", lang)) },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val day = dInput.toIntOrNull() ?: 20
                        val month = (mInput.toIntOrNull() ?: 6) - 1
                        val year = yInput.toIntOrNull() ?: 2027
                        val cal = Calendar.getInstance().apply {
                            set(year, month, day, 9, 30, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        viewModel.updateExamDate(targetExam, cal.timeInMillis)
                        showEditExamDialog = null
                    }
                ) {
                    Text(TranslationHelper.getTranslation("save", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditExamDialog = null }) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(TranslationHelper.getTranslation("export_dialog_title", lang)) },
            text = {
                Column {
                    Text(
                        text = TranslationHelper.getTranslation("export_dialog_desc", lang),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = exportedJsonString,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            saveBackupFileLauncher.launch("baslayalim_backup_$stamp.json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationHelper.getTranslation("save_file_json", lang))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Baslayalim Backup", exportedJsonString)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(
                            context,
                            TranslationHelper.getTranslation("backup_copied", lang),
                            Toast.LENGTH_SHORT
                        ).show()
                        showExportDialog = false
                    }
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(TranslationHelper.getTranslation("copy_clipboard", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(TranslationHelper.getTranslation("close", lang))
                }
            }
        )
    }

    if (showBugReportDialog) {
        AlertDialog(
            onDismissRequest = { showBugReportDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp),
            title = { Text(TranslationHelper.getTranslation("bug_report_dialog_title", lang)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = TranslationHelper.getTranslation("bug_report_privacy_note", lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bugReportText,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val defaultName = bugReportFile?.name ?: "baslayalim_bug_report.txt"
                            saveBugReportFileLauncher.launch(defaultName)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationHelper.getTranslation("save_file_txt", lang))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/alierdemsenol/Baslayalim/issues")
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bug_report_github_btn")
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationHelper.getTranslation("bug_report_github_btn", lang))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetFile = bugReportFile
                        if (targetFile != null && targetFile.exists()) {
                            try {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    targetFile
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, "Başlayalım Hata Raporu (${targetFile.name})")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, TranslationHelper.getTranslation("share_report", lang)))
                            } catch (e: Exception) {
                                Toast.makeText(context, "${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(TranslationHelper.getTranslation("share_report", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBugReportDialog = false }) {
                    Text(TranslationHelper.getTranslation("close", lang))
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(TranslationHelper.getTranslation("import_dialog_title", lang)) },
            text = {
                Column {
                    Button(
                        onClick = {
                            showImportDialog = false
                            filePickerLauncher.launch("application/json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(TranslationHelper.getTranslation("choose_file_json", lang))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(TranslationHelper.getTranslation("paste_json_hint", lang), style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = importJsonInput,
                        onValueChange = { importJsonInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        placeholder = { Text("{ ... }") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (importJsonInput.isNotBlank()) {
                            scope.launch {
                                val success = viewModel.importBackupJson(importJsonInput)
                                val msg = if (success) TranslationHelper.getTranslation("backup_loaded", lang)
                                else TranslationHelper.getTranslation("backup_invalid", lang)
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (success) showImportDialog = false
                            }
                        }
                    }
                ) {
                    Text(TranslationHelper.getTranslation("restore_confirm", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        )
    }

    if (showAddCustomTimerDialog) {
        AddCustomTimerDialog(
            lang = lang,
            onDismiss = { showAddCustomTimerDialog = false },
            onAddTimer = { title, timestamp ->
                viewModel.addCustomTimer(title, timestamp)
                showAddCustomTimerDialog = false
                Toast.makeText(
                    context,
                    "\"$title\" ${TranslationHelper.getTranslation("timer_added", lang)}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    updateAvailableInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { updateAvailableInfo = null },
            title = { Text(TranslationHelper.getTranslation("update_available_title", lang)) },
            text = {
                Text(
                    String.format(
                        Locale.US,
                        TranslationHelper.getTranslation("update_available_desc_fmt", lang),
                        info.latestVersion,
                        BuildConfig.VERSION_NAME
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val candidateUrl = info.apkDownloadUrl ?: info.releaseUrl
                        val safeUrl = if (UpdateCheckerHelper.isSafeReleaseUrl(candidateUrl)) {
                            candidateUrl
                        } else {
                            UpdateCheckerHelper.RELEASES_PAGE_URL
                        }
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                        } catch (_: Exception) {
                            Toast.makeText(
                                context,
                                TranslationHelper.getTranslation("update_error", lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        updateAvailableInfo = null
                    },
                    modifier = Modifier.testTag("update_download_confirm_btn")
                ) {
                    Text(TranslationHelper.getTranslation("update_download_btn", lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { updateAvailableInfo = null }) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        )
    }
}

@Composable
private fun SettingsLegacyWifiModal(
    lang: String,
    currentSyncKey: String,
    onRefreshKey: () -> Unit,
    onDismiss: () -> Unit,
    onPairSync: (String, String, (String) -> Unit) -> Unit
) {
    val localIp = remember { LocalSyncHelper.getLocalIpAddress() }
    var targetIpInput by remember { mutableStateOf(localIp) }
    var targetKeyInput by remember { mutableStateOf("") }
    var isConnecting by remember { mutableStateOf(false) }
    var connectStatus by remember { mutableStateOf("") }
    val context = LocalContext.current

    BackHandler(enabled = !isConnecting) { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { if (!isConnecting) onDismiss() }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = TranslationHelper.getTranslation("legacy_sync_menu_item", lang),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = TranslationHelper.getTranslation("connect_dialog_desc", lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(TranslationHelper.getTranslation("sync_key_label", lang), style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = currentSyncKey,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${TranslationHelper.getTranslation("ip_label", lang)} $localIp",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(onClick = onRefreshKey) {
                        Text(TranslationHelper.getTranslation("refresh_key", lang))
                    }
                }

                OutlinedTextField(
                    value = targetIpInput,
                    onValueChange = { targetIpInput = it },
                    label = { Text(TranslationHelper.getTranslation("ip_hint", lang)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_legacy_ip_input")
                )
                OutlinedTextField(
                    value = targetKeyInput,
                    onValueChange = { targetKeyInput = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text(TranslationHelper.getTranslation("key_hint", lang)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_legacy_pin_input")
                )

                if (connectStatus.isNotBlank()) {
                    Text(
                        text = connectStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(enabled = !isConnecting, onClick = onDismiss) {
                        Text(TranslationHelper.getTranslation("close", lang))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isConnecting && targetIpInput.isNotBlank() && targetKeyInput.length == 4,
                        onClick = {
                            isConnecting = true
                            connectStatus = TranslationHelper.getTranslation("connecting_msg", lang)
                            onPairSync(targetIpInput.trim(), targetKeyInput.trim()) { status ->
                                connectStatus = status
                                isConnecting = false
                                if (status.contains("tamamlandı") || status.contains("başarıyla") ||
                                    status.contains("complete", ignoreCase = true) || status.contains("synced", ignoreCase = true)
                                ) {
                                    Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            }
                        }
                    ) {
                        Text(TranslationHelper.getTranslation("pair_sync_btn", lang))
                    }
                }
            }
        }
    }
}
