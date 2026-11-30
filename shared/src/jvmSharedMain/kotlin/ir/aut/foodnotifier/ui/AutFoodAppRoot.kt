package ir.aut.foodnotifier.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.aut.foodnotifier.data.local.PlatformTarget
import ir.aut.foodnotifier.data.remote.AppUpdateManager
import ir.aut.foodnotifier.ui.screens.CalendarScreen
import ir.aut.foodnotifier.ui.screens.GuideScreen
import ir.aut.foodnotifier.ui.screens.LoginScreen
import ir.aut.foodnotifier.ui.screens.MenuWatchScreen
import ir.aut.foodnotifier.ui.screens.SettingsScreen
import ir.aut.foodnotifier.util.JalaliCalendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutFoodAppRoot(
    controller: AutFoodController,
    state: MainUiState,
    updateState: UpdateUiState
) {
    var showGuideScreen by rememberSaveable { mutableStateOf(false) }

    if (!state.isLoggedIn) {
        Scaffold { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                    LoginScreen(
                        isLoading = state.isLoading,
                        errorMessage = state.errorMessage,
                        onLogin = controller::login
                    )
                }
            }
        }
    } else {
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val titles = listOf("دستیار امیرکبیر", "پایش و رزرو خودکار", "تنظیمات")
        val navItems: List<Pair<String, ImageVector>> = listOf(
            "تقویم" to Icons.Default.CalendarMonth,
            "خودکار" to Icons.Default.AutoAwesome,
            "تنظیمات" to Icons.Default.Settings
        )

        if (showGuideScreen) {
            GuideScreen(onBack = { showGuideScreen = false })
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 820.dp
                val mainScaffold: @Composable () -> Unit = {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        topBar = {
                            CenterAlignedTopAppBar(
                                title = {
                                    Text(
                                        text = titles[selectedTab],
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                        },
                        bottomBar = {
                            if (!isWide) {
                                NavigationBar {
                                    navItems.forEachIndexed { idx, (label, icon) ->
                                        NavigationBarItem(
                                            selected = selectedTab == idx,
                                            onClick = {
                                                controller.clearMessages()
                                                selectedTab = idx
                                            },
                                            icon = { Icon(icon, contentDescription = null) },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (selectedTab) {
                                0 -> CalendarScreen(
                                    state = state,
                                    onSelectDate = controller::selectDate,
                                    onChangeMonth = controller::changeMonth,
                                    onJumpToToday = controller::jumpToToday,
                                    onSetFilterMode = controller::setFilterMode,
                                    onRefresh = controller::refreshMenus,
                                    onOpenCreditTopUp = controller::openFoodCreditTopUpPage,
                                    onToggleReservation = controller::submitReservation,
                                    onAddManualEvent = controller::addManualEvent,
                                    onUpdateManualEvent = controller::updateManualEvent,
                                    onDeleteManualEvent = controller::deleteManualEvent
                                )
                                1 -> MenuWatchScreen(
                                    state = state,
                                    onRunWednesdayCheckNow = controller::runWednesdayCheckNow,
                                    onRunAutoReserveNow = controller::runAutoReserveNow,
                                    onSelectWednesdayInterval = controller::setWednesdayCheckInterval,
                                    onUpdateAutoCheckWindows = controller::updateAutoCheckWindows,
                                    onUpdateFoodAutoConfig = controller::updateFoodAutoConfig,
                                    onUpdateSportAutoConfig = controller::updateSportAutoConfig,
                                    onUpdateBreakfastAutoConfig = controller::updateBreakfastAutoConfig,
                                    onExecutePlannedCandidates = controller::executePlannedCandidates,
                                    onClearManualCancellations = controller::clearManualCancellations
                                )
                                2 -> SettingsScreen(
                                    state = state,
                                    updateState = updateState,
                                    onSelectThemeMode = controller::setThemeMode,
                                    onSelectThemePalette = controller::setThemePalette,
                                    onUpdateGender = controller::updateGender,
                                    onToggleCafeteria = controller::toggleCafeteriaEnabled,
                                    onToggleDailyNotification = controller::setDailyNotificationEnabled,
                                    onToggleDailyNotifyWhenEmpty = controller::setDailyNotifyWhenEmpty,
                                    onSelectDailyHour = controller::setDailyNotificationTime,
                                    onTestDailyNotification = controller::testDailyNotificationNow,
                                    onToggleWednesdayWatcher = controller::setWednesdayWatcherEnabled,
                                    onToggleCoursesSync = controller::setCoursesSyncEnabled,
                                    onRescanCoursesPdfs = controller::rescanCoursesPdfs,
                                    onCheckForUpdates = { controller.checkForUpdates(manual = true) },
                                    onOpenGuide = { showGuideScreen = true },
                                    onOpenChangelog = controller::openChangelogDialog,
                                    onLogout = controller::logout
                                )
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            navItems.forEachIndexed { idx, (label, icon) ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = {
                                        controller.clearMessages()
                                        selectedTab = idx
                                    },
                                    icon = { Icon(icon, contentDescription = null) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        VerticalDivider()
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            mainScaffold()
                        }
                    }
                } else {
                    mainScaffold()
                }
            }
        }
    }

    if (state.showChangelogDialog) {
        ChangelogDialog(
            entry = ChangelogCatalog.latest(controller.platform.buildInfo),
            onOpenGuide = {
                controller.dismissChangelogDialog()
                showGuideScreen = true
            },
            onDismiss = controller::dismissChangelogDialog
        )
    }

    updateState.availableRelease?.let { release ->
        val sizeBytes = AppUpdateManager.downloadSizeForPlatform(release, state.platformTarget)
        UpdateAvailableDialog(
            releaseTag = release.tagName,
            releaseNotes = release.releaseNotes,
            sizeBytes = sizeBytes,
            platformTarget = state.platformTarget,
            supportsInAppUpdate = controller.platform.supportsInAppUpdate,
            isDownloading = updateState.isDownloadingUpdate,
            statusMessage = updateState.statusMessage,
            errorMessage = updateState.errorMessage,
            onDownload = controller::startPlatformUpdate,
            onOpenInBrowser = controller::openUpdateInBrowser,
            onDismiss = controller::dismissUpdateDialog
        )
    }
}

@Composable
private fun UpdateAvailableDialog(
    releaseTag: String,
    releaseNotes: String,
    sizeBytes: Long,
    platformTarget: PlatformTarget,
    supportsInAppUpdate: Boolean,
    isDownloading: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onDownload: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizeMb = if (sizeBytes > 0L) {
        String.format("%.1f", sizeBytes / (1024.0 * 1024.0))
    } else null

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = {
            Text("نسخه جدید منتشر شد (${JalaliCalendar.toPersianDigits(releaseTag)})")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sizeMb != null) {
                    Text(
                        text = "حجم فایل (${platformTarget.labelFa}): ${JalaliCalendar.toPersianDigits(sizeMb)} مگابایت",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (isDownloading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    if (!statusMessage.isNullOrBlank()) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (releaseNotes.isNotBlank()) {
                    HorizontalDivider()
                    Text(
                        text = releaseNotes,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownload,
                enabled = !isDownloading
            ) {
                Text(
                    when {
                        isDownloading -> "در حال دانلود..."
                        platformTarget == PlatformTarget.WINDOWS && supportsInAppUpdate -> "دانلود و آپدیت خودکار"
                        platformTarget == PlatformTarget.ANDROID -> "دانلود فایل APK"
                        else -> "دانلود نسخه ${platformTarget.labelFa}"
                    }
                )
            }
        },
        dismissButton = {
            Column {
                TextButton(
                    onClick = onOpenInBrowser,
                    enabled = !isDownloading
                ) {
                    Text("صفحه ریلیز گیت‌هاب")
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !isDownloading
                ) {
                    Text("بعداً")
                }
            }
        }
    )
}

@Composable
private fun ChangelogDialog(
    entry: ChangelogReleaseEntry,
    onOpenGuide: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = entry.titleFa, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                entry.itemsFa.forEach { bullet ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("متوجه شدم")
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenGuide) {
                Text("مشاهده راهنمای کامل")
            }
        }
    )
}
