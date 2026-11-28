package ir.aut.foodnotifier.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
                    .padding(innerPadding)
            ) {
                LoginScreen(
                    isLoading = state.isLoading,
                    errorMessage = state.errorMessage,
                    onLogin = controller::login
                )
            }
        }
    } else {
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val titles = listOf("دستیار امیرکبیر", "پایش و رزرو خودکار", "تنظیمات")

        if (showGuideScreen) {
            GuideScreen(onBack = { showGuideScreen = false })
        } else {
            Scaffold(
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
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = {
                                controller.clearMessages()
                                selectedTab = 0
                            },
                            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                            label = { Text("تقویم") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = {
                                controller.clearMessages()
                                selectedTab = 1
                            },
                            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                            label = { Text("خودکار") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = {
                                controller.clearMessages()
                                selectedTab = 2
                            },
                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            label = { Text("تنظیمات") }
                        )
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
                            onToggleReservation = controller::submitReservation,
                            onAddManualEvent = controller::addManualEvent,
                            onDeleteManualEvent = controller::deleteManualEvent
                        )
                        1 -> MenuWatchScreen(
                            state = state,
                            onRunWednesdayCheckNow = controller::runWednesdayCheckNow,
                            onSelectWednesdayInterval = controller::setWednesdayCheckInterval,
                            onUpdateFoodAutoConfig = controller::updateFoodAutoConfig,
                            onUpdateSportAutoConfig = controller::updateSportAutoConfig,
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
            onDownload = controller::downloadUpdateInBrowser,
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
    onDownload: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizeMb = if (sizeBytes > 0L) {
        String.format("%.1f", sizeBytes / (1024.0 * 1024.0))
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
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
            Button(onClick = onDownload) {
                Text(
                    if (platformTarget == PlatformTarget.ANDROID) {
                        "دانلود فایل APK"
                    } else {
                        "دانلود نسخه ${platformTarget.labelFa}"
                    }
                )
            }
        },
        dismissButton = {
            Column {
                TextButton(onClick = onOpenInBrowser) {
                    Text("صفحه ریلیز گیت‌هاب")
                }
                TextButton(onClick = onDismiss) {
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
