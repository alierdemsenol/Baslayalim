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
import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AvTimer
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.ExpandableSubjectChipsRow
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.FloatingPillTab
import com.example.ui.components.FloatingVerticalPillRail
import com.example.ui.components.InteractiveTutorialOverlay
import com.example.ui.components.TutorialCatalog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.viewmodel.FocusModeTarget
import com.example.ui.viewmodel.PomodoroState
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.AppActionLogger
import com.example.util.AppHapticTone
import com.example.util.TranslationHelper
import com.example.util.performAppHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal fun computeFocusOverlayBrightness(
    lux: Float?,
    hasLightSensor: Boolean,
    isBatterySaver: Boolean,
    isAutoBrightnessEnabled: Boolean = true
): Float {
    if (isBatterySaver) return 0.02f
    if (!hasLightSensor || !isAutoBrightnessEnabled) return 0.05f
    val value = lux ?: return 0.14f
    return when {
        value <= 15f -> 0.03f
        value <= 100f -> 0.10f
        value <= 400f -> 0.24f
        value <= 1500f -> 0.40f
        else -> 0.55f
    }
}

data class AppTabItem(
    val route: String,
    val titleKey: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun YKSAppShell(
    viewModel: StudyViewModel,
    openAgendaTrigger: Int = 0,
    initialOpenAgenda: Boolean = false,
    openStopwatchTrigger: Int = 0,
    initialOpenStopwatch: Boolean = false
) {
    val isOnboarded by viewModel.isOnboarded.collectAsState()
    val userLanguage by viewModel.userLanguage.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val isParentPairingEnabled by viewModel.isParentPairingEnabled.collectAsState()
    val savedMainTab by viewModel.selectedMainTab.collectAsState()
    val focusLockedTarget by viewModel.focusLockedTarget.collectAsState()
    val pomodoroState by viewModel.pomodoroState.collectAsState()
    val timerIsRunning by viewModel.timerIsRunning.collectAsState()
    val timerIsPaused by viewModel.timerIsPaused.collectAsState()
    val stopwatchIsRunning by viewModel.stopwatchIsRunning.collectAsState()
    val stopwatchHasElapsed by remember(viewModel) {
        viewModel.stopwatchElapsedMillis.map { it > 0L }.distinctUntilChanged()
    }.collectAsState(initial = viewModel.stopwatchElapsedMillis.value > 0L)
    val isBatterySaverEnabled by viewModel.isBatterySaverEnabled.collectAsState()
    val widgetSubjectPickerTrigger by viewModel.openWidgetSubjectPickerTrigger.collectAsState()
    val pendingIncomingSync by viewModel.pendingIncomingSync.collectAsState()
    val animationsEnabled = LocalAnimationsEnabled.current && !isBatterySaverEnabled

    val completedTutorials by viewModel.completedTutorials.collectAsState()

    val initialTab = remember { if (initialOpenStopwatch) 4 else savedMainTab.coerceIn(0, 4) }
    var selectedTabItem by remember { mutableIntStateOf(initialTab) }
    var isBottomBarCollapsed by remember { mutableStateOf(initialTab != 0) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isAgendaOpen by remember { mutableStateOf(false) }
    var isTodoOpen by remember { mutableStateOf(false) }
    var isWeeklyPlanOpen by remember { mutableStateOf(false) }
    var isBookshelfOpen by remember { mutableStateOf(false) }
    var isStatsOpen by remember { mutableStateOf(false) }
    var isParentPairingOpen by remember { mutableStateOf(false) }

    LaunchedEffect(userRole, isParentPairingEnabled) {
        if (userRole == UserPreferences.ROLE_PARENT) {
            isAgendaOpen = false
            isTodoOpen = false
            isWeeklyPlanOpen = false
            isBookshelfOpen = false
            isStatsOpen = false
            isParentPairingOpen = false
        } else if (!isParentPairingEnabled) {
            isParentPairingOpen = false
        }
    }

    var lastHandledAgendaTrigger by remember { mutableIntStateOf(if (initialOpenAgenda) -1 else openAgendaTrigger) }
    LaunchedEffect(openAgendaTrigger, initialOpenAgenda, isOnboarded, userRole) {
        if (isOnboarded && userRole == UserPreferences.ROLE_STUDENT &&
            (openAgendaTrigger > lastHandledAgendaTrigger || (initialOpenAgenda && lastHandledAgendaTrigger == -1))
        ) {
            lastHandledAgendaTrigger = openAgendaTrigger
            isSettingsOpen = false
            isTodoOpen = false
            isWeeklyPlanOpen = false
            isBookshelfOpen = false
            isStatsOpen = false
            isParentPairingOpen = false
            isAgendaOpen = true
        }
    }

    var showDarkFocusOverlay by remember { mutableStateOf(false) }
    var darkFocusResetKey by remember { mutableIntStateOf(0) }

    val bottomTabs = remember {
        listOf(
            AppTabItem("main", "tab_main", Icons.Filled.Home, Icons.Outlined.Home),
            AppTabItem("agenda", "tab_agenda", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
            AppTabItem("countdown", "tab_countdown", Icons.Filled.HourglassBottom, Icons.Outlined.HourglassEmpty),
            AppTabItem("pomodoro", "tab_pomodoro", Icons.Filled.Timer, Icons.Outlined.Timer),
            AppTabItem("stopwatch", "tab_stopwatch", Icons.Filled.AvTimer, Icons.Outlined.AvTimer)
        )
    }

    val pagerState = rememberPagerState(initialPage = initialTab, pageCount = { bottomTabs.size })
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current

    var lastHandledStopwatchTrigger by remember { mutableIntStateOf(if (initialOpenStopwatch) -1 else openStopwatchTrigger) }
    LaunchedEffect(openStopwatchTrigger, initialOpenStopwatch, isOnboarded, userRole) {
        if (isOnboarded && userRole == UserPreferences.ROLE_STUDENT &&
            (openStopwatchTrigger > lastHandledStopwatchTrigger || (initialOpenStopwatch && lastHandledStopwatchTrigger == -1))
        ) {
            lastHandledStopwatchTrigger = openStopwatchTrigger
            isSettingsOpen = false
            isAgendaOpen = false
            isTodoOpen = false
            isWeeklyPlanOpen = false
            isBookshelfOpen = false
            isStatsOpen = false
            isParentPairingOpen = false
            selectedTabItem = 4
            viewModel.selectMainTab(4)
            pagerState.scrollToPage(4)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage in bottomTabs.indices) {
            selectedTabItem = pagerState.currentPage
            isBottomBarCollapsed = pagerState.currentPage != 0
            viewModel.selectMainTab(pagerState.currentPage)
        }
    }

    val isSubPageOpen = isSettingsOpen || isAgendaOpen || isTodoOpen || isWeeklyPlanOpen || isBookshelfOpen || isStatsOpen || isParentPairingOpen
    val isLockActive = isOnboarded &&
        userRole == UserPreferences.ROLE_STUDENT &&
        !isSubPageOpen &&
        when (focusLockedTarget) {
            FocusModeTarget.TIMER -> selectedTabItem == 2 && (timerIsRunning || timerIsPaused)
            FocusModeTarget.POMODORO -> selectedTabItem == 3 && (
                pomodoroState == PomodoroState.WORKING ||
                    pomodoroState == PomodoroState.WORK_PAUSED ||
                    pomodoroState == PomodoroState.BREAKING ||
                    pomodoroState == PomodoroState.BREAK_PAUSED
                )
            FocusModeTarget.STOPWATCH -> selectedTabItem == 4 && (stopwatchIsRunning || stopwatchHasElapsed)
            null -> false
        }

    LaunchedEffect(focusLockedTarget, isLockActive, darkFocusResetKey) {
        if (focusLockedTarget != null && isLockActive) {
            delay(5000L)
            showDarkFocusOverlay = true
        } else {
            showDarkFocusOverlay = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Handled gracefully */ }
    )

    LaunchedEffect(Unit) {
        viewModel.syncSystemLanguage()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val shouldKeepScreenOn = (focusLockedTarget != null && isLockActive) || showDarkFocusOverlay
    val activity = context as? Activity
    var ambientLux by remember { mutableStateOf<Float?>(null) }
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val lightSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    }

    val isAutoBrightnessEnabled = remember(context, showDarkFocusOverlay) {
        try {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Exception) {
            false
        }
    }

    DisposableEffect(showDarkFocusOverlay, isBatterySaverEnabled, isAutoBrightnessEnabled, sensorManager, lightSensor) {
        if (showDarkFocusOverlay && !isBatterySaverEnabled && isAutoBrightnessEnabled && sensorManager != null && lightSensor != null) {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    val v = event?.values?.firstOrNull() ?: return
                    ambientLux = v
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            try {
                sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
            } catch (_: Exception) {
            }
            onDispose {
                try {
                    sensorManager.unregisterListener(listener)
                } catch (_: Exception) {
                }
            }
        } else {
            ambientLux = null
            onDispose { }
        }
    }

    val focusTargetBrightness = computeFocusOverlayBrightness(
        lux = ambientLux,
        hasLightSensor = lightSensor != null,
        isBatterySaver = isBatterySaverEnabled,
        isAutoBrightnessEnabled = isAutoBrightnessEnabled
    )

    DisposableEffect(showDarkFocusOverlay, shouldKeepScreenOn, focusTargetBrightness) {
        val window = activity?.window
        if (window != null) {
            if (shouldKeepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            val lp = window.attributes
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (showDarkFocusOverlay) {
                lp.screenBrightness = focusTargetBrightness
                window.attributes = lp
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            } else {
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val win = activity?.window
            if (win != null) {
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = win.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                win.attributes = lp
                WindowCompat.getInsetsController(win, win.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isOnboarded) {
            OnboardingScreen(viewModel = viewModel)
        } else if (userRole == UserPreferences.ROLE_PARENT) {
            BackHandler(enabled = isSettingsOpen) {
                isSettingsOpen = false
            }
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isSettingsOpen) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onBack = { isSettingsOpen = false }
                        )
                    } else {
                        ParentDashboardScreen(
                            viewModel = viewModel,
                            onNavigateToSettings = {
                                AppActionLogger.logAction(context, "NAV", "open_parent_settings")
                                isSettingsOpen = true
                            }
                        )
                    }
                }
            }
        } else {
            BackHandler(enabled = !showDarkFocusOverlay && isSubPageOpen) {
                when {
                    isSettingsOpen -> isSettingsOpen = false
                    isAgendaOpen -> isAgendaOpen = false
                    isTodoOpen -> isTodoOpen = false
                    isWeeklyPlanOpen -> isWeeklyPlanOpen = false
                    isBookshelfOpen -> isBookshelfOpen = false
                    isStatsOpen -> isStatsOpen = false
                    isParentPairingOpen -> isParentPairingOpen = false
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (showDarkFocusOverlay) Modifier.clearAndSetSemantics {} else Modifier)
            ) {
                val useNavigationRail = (maxWidth > maxHeight || maxWidth >= 700.dp) && !isSubPageOpen
                val floatingTabs = remember(bottomTabs, userLanguage) {
                    bottomTabs.map { tab ->
                        FloatingPillTab(
                            route = tab.route,
                            label = TranslationHelper.getTranslation(tab.titleKey, userLanguage),
                            selectedIcon = tab.selectedIcon,
                            unselectedIcon = tab.unselectedIcon
                        )
                    }
                }

                if (useNavigationRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        if (!showDarkFocusOverlay) {
                            FloatingVerticalPillRail(
                                tabs = floatingTabs,
                                selectedIndex = selectedTabItem,
                                animationsEnabled = animationsEnabled,
                                onSelectTab = { index ->
                                    val tab = bottomTabs[index]
                                    selectedTabItem = index
                                    isBottomBarCollapsed = index != 0
                                    AppActionLogger.logAction(context, "NAV", "tab=${tab.route}")
                                    coroutineScope.launch {
                                        pagerState.scrollToPage(index)
                                    }
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 0,
                                flingBehavior = PagerDefaults.flingBehavior(
                                    state = pagerState,
                                    snapAnimationSpec = tween(
                                        durationMillis = if (animationsEnabled) 60 else 0,
                                        easing = FastOutSlowInEasing
                                    )
                                ),
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 820.dp)
                            ) { page ->
                                when (page) {
                                    0 -> MainDashboardScreen(
                                        viewModel = viewModel,
                                        onNavigateToSettings = {
                                            AppActionLogger.logAction(context, "NAV", "open_settings")
                                            isSettingsOpen = true
                                        },
                                        onNavigateToAgenda = {
                                            AppActionLogger.logAction(context, "NAV", "open_agenda")
                                            isAgendaOpen = true
                                        },
                                        onNavigateToTodo = {
                                            AppActionLogger.logAction(context, "NAV", "open_todo")
                                            isTodoOpen = true
                                        },
                                        onNavigateToWeeklyPlan = {
                                            AppActionLogger.logAction(context, "NAV", "open_weekly_plan")
                                            isWeeklyPlanOpen = true
                                        },
                                        onNavigateToBookshelf = {
                                            AppActionLogger.logAction(context, "NAV", "open_bookshelf")
                                            isBookshelfOpen = true
                                        },
                                        onNavigateToStats = {
                                            AppActionLogger.logAction(context, "NAV", "open_stats")
                                            isStatsOpen = true
                                        },
                                        isParentPairingEnabled = isParentPairingEnabled,
                                        onNavigateToParentPairing = {
                                            if (isParentPairingEnabled) {
                                                AppActionLogger.logAction(context, "NAV", "open_parent_pairing")
                                                isParentPairingOpen = true
                                            }
                                        },
                                        onScrollDirectionChange = { down -> isBottomBarCollapsed = down }
                                    )
                                    1 -> AgendaHubScreen(
                                        viewModel = viewModel,
                                        onNavigateToAgenda = {
                                            AppActionLogger.logAction(context, "NAV", "open_agenda")
                                            isAgendaOpen = true
                                        },
                                        onNavigateToTodo = {
                                            AppActionLogger.logAction(context, "NAV", "open_todo")
                                            isTodoOpen = true
                                        },
                                        onNavigateToWeeklyPlan = {
                                            AppActionLogger.logAction(context, "NAV", "open_weekly_plan")
                                            isWeeklyPlanOpen = true
                                        },
                                        onNavigateToBookshelf = {
                                            AppActionLogger.logAction(context, "NAV", "open_bookshelf")
                                            isBookshelfOpen = true
                                        },
                                        onNavigateToStats = {
                                            AppActionLogger.logAction(context, "NAV", "open_stats")
                                            isStatsOpen = true
                                        },
                                        bottomBarClearance = 8.dp
                                    )
                                    2 -> TimerScreen(viewModel = viewModel, bottomBarClearance = 12.dp)
                                    3 -> PomodoroScreen(viewModel = viewModel, bottomBarClearance = 12.dp)
                                    4 -> StopwatchScreen(viewModel = viewModel, bottomBarClearance = 12.dp)
                                }
                            }
                        }
                    }
                } else {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when {
                                isSettingsOpen -> {
                                    SettingsScreen(
                                        viewModel = viewModel,
                                        onBack = { isSettingsOpen = false }
                                    )
                                }
                                isAgendaOpen -> {
                                    AgendaScreen(
                                        viewModel = viewModel,
                                        onBack = { isAgendaOpen = false }
                                    )
                                }
                                isTodoOpen -> {
                                    TodoScreen(
                                        viewModel = viewModel,
                                        onBack = { isTodoOpen = false }
                                    )
                                }
                                isWeeklyPlanOpen -> {
                                    WeeklyPlanScreen(
                                        viewModel = viewModel,
                                        onBack = { isWeeklyPlanOpen = false }
                                    )
                                }
                                isBookshelfOpen -> {
                                    BookshelfScreen(
                                        viewModel = viewModel,
                                        onBack = { isBookshelfOpen = false }
                                    )
                                }
                                isStatsOpen -> {
                                    StatisticsScreen(
                                        viewModel = viewModel,
                                        onBack = { isStatsOpen = false }
                                    )
                                }
                                isParentPairingOpen && isParentPairingEnabled -> {
                                    ParentPairingScreen(
                                        viewModel = viewModel,
                                        onBack = { isParentPairingOpen = false }
                                    )
                                }
                                else -> {
                                    HorizontalPager(
                                        state = pagerState,
                                        beyondViewportPageCount = 0,
                                        flingBehavior = PagerDefaults.flingBehavior(
                                            state = pagerState,
                                            snapAnimationSpec = tween(
                                                durationMillis = if (animationsEnabled) 60 else 0,
                                                easing = FastOutSlowInEasing
                                            )
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    ) { page ->
                                        when (page) {
                                            0 -> MainDashboardScreen(
                                                viewModel = viewModel,
                                                onNavigateToSettings = {
                                                    AppActionLogger.logAction(context, "NAV", "open_settings")
                                                    isSettingsOpen = true
                                                },
                                                onNavigateToAgenda = {
                                                    AppActionLogger.logAction(context, "NAV", "open_agenda")
                                                    isAgendaOpen = true
                                                },
                                                onNavigateToTodo = {
                                                    AppActionLogger.logAction(context, "NAV", "open_todo")
                                                    isTodoOpen = true
                                                },
                                                onNavigateToWeeklyPlan = {
                                                    AppActionLogger.logAction(context, "NAV", "open_weekly_plan")
                                                    isWeeklyPlanOpen = true
                                                },
                                                onNavigateToBookshelf = {
                                                    AppActionLogger.logAction(context, "NAV", "open_bookshelf")
                                                    isBookshelfOpen = true
                                                },
                                                onNavigateToStats = {
                                                    AppActionLogger.logAction(context, "NAV", "open_stats")
                                                    isStatsOpen = true
                                                },
                                                isParentPairingEnabled = isParentPairingEnabled,
                                                onNavigateToParentPairing = {
                                                    if (isParentPairingEnabled) {
                                                        AppActionLogger.logAction(context, "NAV", "open_parent_pairing")
                                                        isParentPairingOpen = true
                                                    }
                                                },
                                                onScrollDirectionChange = { down -> isBottomBarCollapsed = down }
                                            )
                                            1 -> AgendaHubScreen(
                                                viewModel = viewModel,
                                                onNavigateToAgenda = {
                                                    AppActionLogger.logAction(context, "NAV", "open_agenda")
                                                    isAgendaOpen = true
                                                },
                                                onNavigateToTodo = {
                                                    AppActionLogger.logAction(context, "NAV", "open_todo")
                                                    isTodoOpen = true
                                                },
                                                onNavigateToWeeklyPlan = {
                                                    AppActionLogger.logAction(context, "NAV", "open_weekly_plan")
                                                    isWeeklyPlanOpen = true
                                                },
                                                onNavigateToBookshelf = {
                                                    AppActionLogger.logAction(context, "NAV", "open_bookshelf")
                                                    isBookshelfOpen = true
                                                },
                                                onNavigateToStats = {
                                                    AppActionLogger.logAction(context, "NAV", "open_stats")
                                                    isStatsOpen = true
                                                },
                                                bottomBarClearance = 104.dp
                                            )
                                            2 -> TimerScreen(viewModel = viewModel, bottomBarClearance = 104.dp)
                                            3 -> PomodoroScreen(viewModel = viewModel, bottomBarClearance = 104.dp)
                                            4 -> StopwatchScreen(viewModel = viewModel, bottomBarClearance = 104.dp)
                                        }
                                    }
                                }
                            }

                            if (!isSubPageOpen && !showDarkFocusOverlay) {
                                FloatingPillBottomBar(
                                    tabs = floatingTabs,
                                    selectedIndex = selectedTabItem,
                                    isCollapsed = isBottomBarCollapsed,
                                    animationsEnabled = animationsEnabled,
                                    onSelectTab = { index ->
                                        val tab = bottomTabs[index]
                                        selectedTabItem = index
                                        isBottomBarCollapsed = index != 0
                                        AppActionLogger.logAction(context, "NAV", "tab=${tab.route}")
                                        coroutineScope.launch {
                                            pagerState.scrollToPage(index)
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen AMOLED Focus Mode ("Odak Modu"): pure #000000 showing ONLY active counter
        // styled to match the active timer mode + its stats, with zero clickable clutter.
        if (showDarkFocusOverlay && userRole == UserPreferences.ROLE_STUDENT && focusLockedTarget != null) {
            DarkFocusFullscreenOverlay(
                viewModel = viewModel,
                target = focusLockedTarget ?: FocusModeTarget.POMODORO,
                animationsEnabled = animationsEnabled,
                onDismiss = {
                    showDarkFocusOverlay = false
                    darkFocusResetKey++
                    viewModel.clearFocusLock()
                }
            )
        }

        // Widget full-screen subject picker (only when not in locked focus overlay)
        if (!showDarkFocusOverlay && isOnboarded && userRole == UserPreferences.ROLE_STUDENT && widgetSubjectPickerTrigger > 0) {
            WidgetSubjectPickerFullscreenPage(
                viewModel = viewModel,
                lang = userLanguage,
                onDismiss = { viewModel.consumeWidgetSubjectPickerRequest() },
                onStartWithSelection = { stage, subject ->
                    viewModel.startStopwatchWithSubjectFromWidget(stage, subject)
                    selectedTabItem = 4
                    viewModel.selectMainTab(4)
                    coroutineScope.launch { pagerState.scrollToPage(4) }
                }
            )
        }

        // Incoming LAN transfer approval dialog (suppressed while locked in focus mode)
        if (!showDarkFocusOverlay) {
            pendingIncomingSync?.let { req ->
                AlertDialog(
                    onDismissRequest = { viewModel.respondToIncomingSync(false) },
                    title = {
                        Text(
                            text = TranslationHelper.getTranslation("sync_approval_title", userLanguage),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                TranslationHelper.getTranslation("sync_approval_desc_fmt", userLanguage),
                                req.senderIp
                            )
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.respondToIncomingSync(true) },
                            modifier = Modifier.testTag("sync_approval_accept_btn")
                        ) {
                            Text(TranslationHelper.getTranslation("sync_approve_btn", userLanguage))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { viewModel.respondToIncomingSync(false) },
                            modifier = Modifier.testTag("sync_approval_reject_btn")
                        ) {
                            Text(TranslationHelper.getTranslation("sync_reject_btn", userLanguage))
                        }
                    }
                )
            }
        }

        // Per-menu interactive tutorial overlay on first visit (persisted in backups)
        if (isOnboarded && userRole == UserPreferences.ROLE_STUDENT && widgetSubjectPickerTrigger <= 0 && pendingIncomingSync == null && !isParentPairingOpen) {
            val activeTutorialKey = if (showDarkFocusOverlay) {
                TutorialCatalog.KEY_FOCUS_MODE
            } else {
                when {
                    isSettingsOpen -> TutorialCatalog.KEY_SETTINGS
                    isAgendaOpen -> TutorialCatalog.KEY_AGENDA
                    isTodoOpen -> TutorialCatalog.KEY_TODO
                    isWeeklyPlanOpen -> TutorialCatalog.KEY_WEEKLY_PLAN
                    isBookshelfOpen -> TutorialCatalog.KEY_BOOKSHELF
                    isStatsOpen -> TutorialCatalog.KEY_STATS
                    selectedTabItem == 1 -> TutorialCatalog.KEY_AGENDA_HUB
                    selectedTabItem == 2 -> TutorialCatalog.KEY_COUNTDOWN
                    selectedTabItem == 3 -> TutorialCatalog.KEY_POMODORO
                    selectedTabItem == 4 -> TutorialCatalog.KEY_STOPWATCH
                    else -> TutorialCatalog.KEY_DASHBOARD
                }
            }
            if (!completedTutorials.contains(activeTutorialKey)) {
                InteractiveTutorialOverlay(
                    visible = true,
                    screenKey = activeTutorialKey,
                    lang = userLanguage,
                    onComplete = { viewModel.markTutorialSeen(activeTutorialKey) }
                )
            }
        }
    }
}

@Composable
private fun DarkFocusFullscreenOverlay(
    viewModel: StudyViewModel,
    target: FocusModeTarget,
    animationsEnabled: Boolean = true,
    onDismiss: () -> Unit
) {
    val lang by viewModel.userLanguage.collectAsState()
    val userTrack by viewModel.userTrack.collectAsState()
    val interactionSource = remember { MutableInteractionSource() }
    // 0 = pure black with zero unlock buttons; 1 = Lock button revealed on tap; 2 = Slide-to-unlock slider visible
    var unlockUiStage by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val view = LocalView.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var isMusicActive by remember { mutableStateOf(audioManager?.isMusicActive == true) }
    var keepMediaControlsUntilMs by remember { mutableLongStateOf(0L) }
    val clockFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var currentClockText by remember { mutableStateOf(clockFmt.format(Date())) }

    LaunchedEffect(audioManager) {
        while (true) {
            currentClockText = clockFmt.format(Date())
            val active = audioManager?.isMusicActive == true
            isMusicActive = active
            if (active) {
                keepMediaControlsUntilMs = System.currentTimeMillis() + 15_000L
            }
            delay(1000L)
        }
    }

    LaunchedEffect(unlockUiStage) {
        if (unlockUiStage > 0) {
            delay(8000L)
            unlockUiStage = 0
        }
    }

    BackHandler(enabled = true) {
        if (unlockUiStage == 0) {
            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
            unlockUiStage = 1
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val knobOffsetX = remember { Animatable(0f) }
    val triggerThresholdPx = with(density) { 20.dp.toPx() }
    val maxKnobDragPx = with(density) { 42.dp.toPx() }

    val clockCd = TranslationHelper.getTranslation("focus_digital_clock_cd", lang)

    @Composable
    fun FramelessFocusClock() {
        Text(
            text = currentClockText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.5.sp,
                fontSize = 20.sp
            ),
            color = Color.White,
            modifier = Modifier
                .padding(vertical = 2.dp)
                .semantics { contentDescription = "$clockCd $currentClockText" }
                .testTag("dark_focus_digital_clock")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("dark_focus_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        if (unlockUiStage == 0) {
                            performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                            unlockUiStage = 1
                        }
                    }
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Media controls ONLY when active (Prev/Next are strictly visual cues; only sliding center knob skips tracks, single tap toggles Play/Pause)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isMusicActive || System.currentTimeMillis() < keepMediaControlsUntilMs) {
                    val dragFraction = (knobOffsetX.value / triggerThresholdPx).coerceIn(-1f, 1f)
                    val prevActive = knobOffsetX.value <= -triggerThresholdPx
                    val nextActive = knobOffsetX.value >= triggerThresholdPx
                    val mediaDraggableState = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            val nextVal = (knobOffsetX.value + delta).coerceIn(-maxKnobDragPx, maxKnobDragPx)
                            knobOffsetX.snapTo(nextVal)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1A1518))
                            .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("dark_focus_media_controls"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val visibleTint = Color.White.copy(alpha = 0.94f)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("dark_focus_media_prev"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = TranslationHelper.getTranslation("focus_media_prev", lang),
                                tint = if (prevActive) MaterialTheme.colorScheme.primary else visibleTint.copy(alpha = (0.94f - dragFraction.coerceAtLeast(0f) * 0.25f)),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(knobOffsetX.value.roundToInt(), 0) }
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.50f), CircleShape)
                                .draggable(
                                    state = mediaDraggableState,
                                    orientation = Orientation.Horizontal,
                                    onDragStarted = {
                                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                                        keepMediaControlsUntilMs = System.currentTimeMillis() + 15_000L
                                    },
                                    onDragStopped = {
                                        val finalOffset = knobOffsetX.value
                                        when {
                                            finalOffset <= -triggerThresholdPx -> {
                                                performAppHaptic(view, AppHapticTone.CONFIRM)
                                                dispatchFocusMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                                keepMediaControlsUntilMs = System.currentTimeMillis() + 15_000L
                                            }
                                            finalOffset >= triggerThresholdPx -> {
                                                performAppHaptic(view, AppHapticTone.CONFIRM)
                                                dispatchFocusMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT)
                                                keepMediaControlsUntilMs = System.currentTimeMillis() + 15_000L
                                            }
                                        }
                                        coroutineScope.launch {
                                            knobOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }
                                )
                                .clickable {
                                    performAppHaptic(view, AppHapticTone.KEY_TAP)
                                    dispatchFocusMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                    isMusicActive = !isMusicActive
                                    keepMediaControlsUntilMs = System.currentTimeMillis() + 15_000L
                                }
                                .semantics {
                                    contentDescription = TranslationHelper.getTranslation("focus_media_play_pause", lang)
                                }
                                .testTag("dark_focus_media_play_pause"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMusicActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("dark_focus_media_next"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = TranslationHelper.getTranslation("focus_media_next", lang),
                                tint = if (nextActive) MaterialTheme.colorScheme.primary else visibleTint.copy(alpha = (0.94f - (-dragFraction).coerceAtLeast(0f) * 0.25f)),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Middle flexible container: counter + frameless white digital clock directly beneath counter + stat pills
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val availableHeight = maxHeight
                val adaptiveRingSize = minOf(208.dp, (availableHeight - 138.dp)).coerceAtLeast(124.dp)

                when (target) {
                    FocusModeTarget.TIMER -> {
                        val remainingSecs by viewModel.timerRemainingSeconds.collectAsState()
                        val totalSecs by viewModel.timerTotalSeconds.collectAsState()
                        val isDenemeMode by viewModel.isDenemeMode.collectAsState()
                        val denemeType by viewModel.denemeType.collectAsState()
                        val timerSubject by viewModel.timerSubject.collectAsState()
                        val timerStage by viewModel.timerExamStage.collectAsState()

                        val progress = if (totalSecs > 0) remainingSecs.toFloat() / totalSecs.toFloat() else 1f
                        val elapsedSecs = (totalSecs - remainingSecs).coerceAtLeast(0)

                        val h = remainingSecs / 3600
                        val m = (remainingSecs % 3600) / 60
                        val s = remainingSecs % 60
                        val timeText = if (h > 0) String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
                        else String.format(Locale.US, "%02d:%02d", m, s)

                        val baseLabel = if (isDenemeMode) {
                            TranslationHelper.localizeDenemeOption(denemeType, lang)
                        } else {
                            TranslationHelper.localizeSubject(timerSubject, lang, userTrack)
                        }
                        val fullLabel = if (timerStage.isNotBlank() && !isDenemeMode) "$baseLabel • $timerStage" else baseLabel
                        val ringColor = if (isDenemeMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Box(modifier = Modifier.size(adaptiveRingSize), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { 1f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = Color(0xFF1F1F1F),
                                    strokeWidth = 11.dp
                                )
                                CircularProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxSize(),
                                    color = ringColor,
                                    strokeWidth = 11.dp
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = timeText,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontWeight = FontWeight.Light,
                                            fontSize = if (h > 0) 32.sp else 42.sp
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.testTag("dark_focus_time_text")
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = fullLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ringColor,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            FramelessFocusClock()
                            Spacer(modifier = Modifier.height(12.dp))

                            FocusStatPillRow(
                                items = listOf(
                                    "${elapsedSecs / 60} ${TranslationHelper.getTranslation("min_short", lang)}" to TranslationHelper.getTranslation("focus_timer_elapsed_label", lang),
                                    "${totalSecs / 60} ${TranslationHelper.getTranslation("min_short", lang)}" to TranslationHelper.getTranslation("focus_timer_duration_label", lang)
                                )
                            )
                        }
                    }

                    FocusModeTarget.POMODORO -> {
                        val remainingSecs by viewModel.pomoRemainingSeconds.collectAsState()
                        val totalSecs by viewModel.pomoTotalSeconds.collectAsState()
                        val pomodoroState by viewModel.pomodoroState.collectAsState()
                        val pomoStage by viewModel.pomoExamStage.collectAsState()
                        val selectedSubject by viewModel.selectedSubject.collectAsState()
                        val completedBlocks by viewModel.currentSessionCompletedBlocks.collectAsState()
                        val totalWorkSecs by viewModel.currentSessionTotalWorkSeconds.collectAsState()

                        val progress = if (totalSecs > 0) remainingSecs.toFloat() / totalSecs.toFloat() else 1f
                        val isBreak = pomodoroState == PomodoroState.BREAKING || pomodoroState == PomodoroState.BREAK_PAUSED
                        val ringColor = if (isBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

                        val h = remainingSecs / 3600
                        val m = (remainingSecs % 3600) / 60
                        val s = remainingSecs % 60
                        val timeText = if (h > 0) String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
                        else String.format(Locale.US, "%02d:%02d", m, s)

                        val stateKey = when (pomodoroState) {
                            PomodoroState.IDLE -> "pomo_state_idle"
                            PomodoroState.WORKING -> "pomo_state_working"
                            PomodoroState.WORK_PAUSED -> "pomo_state_paused"
                            PomodoroState.BREAKING -> "pomo_state_breaking"
                            PomodoroState.BREAK_PAUSED -> "pomo_state_break_paused"
                            PomodoroState.BLOCK_FINISHED_PROMPT -> "pomo_state_block_done"
                            PomodoroState.LONG_BREAK_PROMPT -> "pomo_state_long_break"
                            PomodoroState.SESSION_FINISHED_DAILY_STATS -> "pomo_state_finished"
                        }
                        val stageSuffix = when {
                            pomoStage.equals("KARISIK", ignoreCase = true) -> " • ${TranslationHelper.getTranslation("stage_karisik", lang)}"
                            pomoStage.isNotBlank() -> " • $pomoStage"
                            else -> ""
                        }
                        val subjectDisplay = TranslationHelper.localizeSubject(selectedSubject, lang, userTrack)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Box(modifier = Modifier.size(adaptiveRingSize), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { 1f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = Color(0xFF1F1F1F),
                                    strokeWidth = 10.dp
                                )
                                CircularProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxSize(),
                                    color = ringColor,
                                    strokeWidth = 10.dp
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = timeText,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontWeight = FontWeight.Light,
                                            fontSize = if (h > 0) 32.sp else 42.sp
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.testTag("dark_focus_time_text")
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = TranslationHelper.getTranslation(stateKey, lang) + stageSuffix,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp
                                        ),
                                        color = ringColor,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            FramelessFocusClock()
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = subjectDisplay,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FocusStatPillRow(
                                items = listOf(
                                    "$completedBlocks" to TranslationHelper.getTranslation("badge_pomodoro", lang),
                                    "${totalWorkSecs / 60} ${TranslationHelper.getTranslation("min_short", lang)}" to TranslationHelper.getTranslation("stats_today_total", lang)
                                )
                            )
                        }
                    }

                    FocusModeTarget.STOPWATCH -> {
                        val elapsedMillis by viewModel.stopwatchElapsedMillis.collectAsState()
                        val subject by viewModel.stopwatchSubject.collectAsState()
                        val stage by viewModel.stopwatchExamStage.collectAsState()
                        val laps by viewModel.stopwatchLaps.collectAsState()

                        val totalSeconds = elapsedMillis / 1000
                        val hours = totalSeconds / 3600
                        val minutes = (totalSeconds % 3600) / 60
                        val seconds = totalSeconds % 60
                        val millis = (elapsedMillis % 1000) / 10
                        val timeText = if (hours > 0) {
                            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
                        } else {
                            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, millis)
                        }
                        val badgeText = when {
                            stage.equals("KARISIK", ignoreCase = true) -> TranslationHelper.getTranslation("stage_karisik", lang)
                            stage.isNotBlank() -> "$stage • ${TranslationHelper.localizeSubject(subject, lang, userTrack)}"
                            else -> TranslationHelper.localizeSubject(subject, lang, userTrack)
                        }
                        val lastLapStr = laps.lastOrNull()?.let { lap ->
                            val ls = lap.lapTimeMillis / 1000
                            String.format(Locale.US, "+%02d:%02d", ls / 60, ls % 60)
                        } ?: "--:--"

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color(0xFF0E0E0E))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                                    .padding(horizontal = 32.dp, vertical = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = timeText,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontWeight = FontWeight.Light,
                                        fontSize = if (hours > 0) 34.sp else 44.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.testTag("dark_focus_time_text")
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            FramelessFocusClock()
                            Spacer(modifier = Modifier.height(14.dp))
                            FocusStatPillRow(
                                items = listOf(
                                    "${laps.size}" to TranslationHelper.getTranslation("stopwatch_laps_title", lang),
                                    lastLapStr to TranslationHelper.getTranslation("stopwatch_lap", lang)
                                )
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            FocusLongPressLapButton(
                                label = TranslationHelper.getTranslation("stopwatch_lap", lang),
                                hint = TranslationHelper.getTranslation("focus_lap_hold_hint", lang),
                                onLapTriggered = {
                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                    viewModel.addStopwatchLap()
                                }
                            )
                        }
                    }
                }
            }

            // Reserved bottom slot for Unlock Tap Button / Slide-to-Unlock Slider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = unlockUiStage == 1,
                    enter = if (animationsEnabled) fadeIn(animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing)) else EnterTransition.None,
                    exit = if (animationsEnabled) fadeOut(animationSpec = tween(durationMillis = 60, easing = FastOutSlowInEasing)) else ExitTransition.None
                ) {
                    Button(
                        onClick = {
                            performAppHaptic(view, AppHapticTone.KEY_TAP)
                            unlockUiStage = 2
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dark_focus_unlock_btn"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1A1A20),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = TranslationHelper.getTranslation("focus_unlock_tap_btn", lang),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = TranslationHelper.getTranslation("focus_unlock_tap_btn", lang),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = unlockUiStage == 2,
                    enter = if (animationsEnabled) fadeIn(animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing)) else EnterTransition.None,
                    exit = if (animationsEnabled) fadeOut(animationSpec = tween(durationMillis = 60, easing = FastOutSlowInEasing)) else ExitTransition.None
                ) {
                    FocusSlideToUnlockBar(
                        labelText = TranslationHelper.getTranslation("focus_slide_to_unlock", lang),
                        onUnlocked = {
                            performAppHaptic(view, AppHapticTone.CONFIRM)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

private fun dispatchFocusMediaKey(audioManager: AudioManager?, keyCode: Int) {
    audioManager ?: return
    val eventTime = SystemClock.uptimeMillis()
    audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
    audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
}

@Composable
private fun FocusSlideToUnlockBar(
    labelText: String,
    onUnlocked: () -> Unit
) {
    val thumbSize = 48.dp
    val horizontalPad = 4.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF141418))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = horizontalPad)
            .testTag("dark_focus_unlock_slider"),
        contentAlignment = Alignment.CenterStart
    ) {
        val maxDragPx = with(density) {
            (maxWidth - (horizontalPad * 2) - thumbSize).toPx().coerceAtLeast(1f)
        }
        var dragOffsetPx by remember { mutableFloatStateOf(0f) }
        var unlockedTriggered by remember { mutableStateOf(false) }

        val progress = (dragOffsetPx / maxDragPx).coerceIn(0f, 1f)

        Text(
            text = labelText,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = Color.White.copy(alpha = (0.85f * (1f - progress * 1.15f)).coerceIn(0f, 0.85f)),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = thumbSize)
                .alpha((1f - progress).coerceIn(0f, 1f))
        )

        val dragState = rememberDraggableState { delta ->
            if (!unlockedTriggered) {
                dragOffsetPx = (dragOffsetPx + delta).coerceIn(0f, maxDragPx)
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        if (!unlockedTriggered) {
                            if (dragOffsetPx >= maxDragPx * 0.82f) {
                                unlockedTriggered = true
                                onUnlocked()
                            } else {
                                dragOffsetPx = 0f
                            }
                        }
                    }
                )
                .testTag("dark_focus_unlock_thumb"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (progress > 0.55f) Icons.Outlined.LockOpen else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = labelText,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun FocusLongPressLapButton(
    label: String,
    hint: String,
    onLapTriggered: () -> Unit
) {
    val holdDurationMs = 650L
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF101012))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(50))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var completed = false
                        val animJob = scope.launch {
                            progress.snapTo(0f)
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = holdDurationMs.toInt())
                            )
                            completed = true
                            onLapTriggered()
                            delay(150L)
                            progress.snapTo(0f)
                        }
                        performAppHaptic(view, AppHapticTone.SUBTLE_TICK)
                        waitForUpOrCancellation()
                        if (!completed) {
                            animJob.cancel()
                            scope.launch { progress.snapTo(0f) }
                        }
                    }
                }
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .semantics { contentDescription = hint }
                .testTag("dark_focus_long_press_lap_btn"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { progress.value },
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        trackColor = Color.White.copy(alpha = 0.12f),
                        strokeWidth = 2.dp
                    )
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.58f),
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.60f)
                )
            }
        }
    }
}

@Composable
private fun WidgetSubjectPickerFullscreenPage(
    viewModel: StudyViewModel,
    lang: String,
    onDismiss: () -> Unit,
    onStartWithSelection: (String, String) -> Unit
) {
    val userTrack by viewModel.userTrack.collectAsState()
    val examTarget by viewModel.examTarget.collectAsState()
    val ydtLanguage by viewModel.ydtLanguage.collectAsState()
    var selectedStage by remember { mutableStateOf(if (examTarget == "YKS") "TYT" else "") }
    val subjects = remember(userTrack, examTarget, selectedStage, ydtLanguage) {
        viewModel.getSubjectsForTrackAndStage(userTrack, examTarget, selectedStage.ifBlank { "TYT" }, ydtLanguage)
    }
    val view = LocalView.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("widget_subject_picker_page"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("widget_picker_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = TranslationHelper.getTranslation("back", lang)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = TranslationHelper.getTranslation("widget_pick_subject_title", lang),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = TranslationHelper.getTranslation("widget_pick_subject_desc", lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (examTarget == "YKS") {
                        ExamStageSelectorRow(
                            selectedStage = selectedStage,
                            userTrack = userTrack,
                            lang = lang,
                            tagPrefix = "widget_picker_stage",
                            includeMixed = true,
                            onSelectStage = { stage ->
                                selectedStage = stage
                                if (stage == "KARISIK") {
                                    performAppHaptic(view, AppHapticTone.CONFIRM)
                                    onStartWithSelection("KARISIK", "Karışık")
                                }
                            }
                        )
                    }

                    if (selectedStage != "KARISIK") {
                        ExpandableSubjectChipsRow(
                            subjects = subjects,
                            selectedSubject = null,
                            lang = lang,
                            tagPrefix = "widget_picker_subject",
                            useFlowLayout = true,
                            chipCornerRadiusDp = 16,
                            onSelectSubject = { subj ->
                                performAppHaptic(view, AppHapticTone.CONFIRM)
                                onStartWithSelection(selectedStage, subj)
                            }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("widget_picker_cancel_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(TranslationHelper.getTranslation("cancel", lang))
                }
            }
        }
    }
}

@Composable
private fun FocusStatPillRow(items: List<Pair<String, String>>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        items.forEach { (value, label) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF121212))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }
        }
    }
}
