package ir.aut.foodnotifier.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.ui.screens.CalendarScreen
import ir.aut.foodnotifier.ui.screens.GuideScreen
import ir.aut.foodnotifier.ui.screens.LoginScreen
import ir.aut.foodnotifier.ui.screens.MenuWatchScreen
import ir.aut.foodnotifier.ui.screens.SettingsScreen
import ir.aut.foodnotifier.ui.theme.AutFoodTheme
import ir.aut.foodnotifier.util.JalaliCalendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val state by viewModel.uiState.collectAsState()
            val updateState by viewModel.updateState.collectAsState()
            val darkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            AutFoodTheme(darkTheme = darkTheme, palette = state.themePalette) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AutFoodRoot(
                        viewModel = viewModel,
                        state = state,
                        updateState = updateState
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutFoodRoot(
    viewModel: MainViewModel,
    state: MainUiState,
    updateState: UpdateUiState
) {
    val context = LocalContext.current
    var showGuideScreen by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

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
                    onLogin = viewModel::login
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
                                viewModel.clearMessages()
                                selectedTab = 0
                            },
                            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                            label = { Text("تقویم") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = {
                                viewModel.clearMessages()
                                selectedTab = 1
                            },
                            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                            label = { Text("خودکار") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = {
                                viewModel.clearMessages()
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
                            onSelectDate = viewModel::selectDate,
                            onChangeMonth = viewModel::changeMonth,
                            onJumpToToday = viewModel::jumpToToday,
                            onSetFilterMode = viewModel::setFilterMode,
                            onRefresh = viewModel::refreshMenus,
                            onToggleReservation = viewModel::submitReservation,
                            onAddManualEvent = viewModel::addManualEvent,
                            onDeleteManualEvent = viewModel::deleteManualEvent
                        )
                        1 -> MenuWatchScreen(
                            state = state,
                            onRunWednesdayCheckNow = viewModel::runWednesdayCheckNow,
                            onSelectWednesdayInterval = viewModel::setWednesdayCheckInterval,
                            onUpdateFoodAutoConfig = viewModel::updateFoodAutoConfig,
                            onUpdateSportAutoConfig = viewModel::updateSportAutoConfig,
                            onExecutePlannedCandidates = viewModel::executePlannedCandidates,
                            onClearManualCancellations = viewModel::clearManualCancellations
                        )
                        2 -> SettingsScreen(
                            state = state,
                            updateState = updateState,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onSelectThemePalette = viewModel::setThemePalette,
                            onUpdateGender = viewModel::updateGender,
                            onToggleCafeteria = viewModel::toggleCafeteriaEnabled,
                            onToggleDailyNotification = viewModel::setDailyNotificationEnabled,
                            onToggleDailyNotifyWhenEmpty = viewModel::setDailyNotifyWhenEmpty,
                            onSelectDailyHour = viewModel::setDailyNotificationTime,
                            onTestDailyNotification = viewModel::testDailyNotificationNow,
                            onToggleWednesdayWatcher = viewModel::setWednesdayWatcherEnabled,
                            onToggleCoursesSync = viewModel::setCoursesSyncEnabled,
                            onRescanCoursesPdfs = viewModel::rescanCoursesPdfs,
                            onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                            onOpenGuide = { showGuideScreen = true },
                            onOpenChangelog = viewModel::openChangelogDialog,
                            onLogout = viewModel::logout
                        )
                    }
                }
            }
        }
    }

    if (state.showChangelogDialog) {
        ChangelogDialog(
            entry = ChangelogCatalog.LATEST,
            onOpenGuide = {
                viewModel.dismissChangelogDialog()
                showGuideScreen = true
            },
            onDismiss = viewModel::dismissChangelogDialog
        )
    }

    updateState.availableRelease?.let { release ->
        UpdateAvailableDialog(
            releaseTag = release.tagName,
            releaseNotes = release.releaseNotes,
            sizeBytes = release.apkSizeBytes,
            onDownloadApk = viewModel::downloadUpdateInBrowser,
            onOpenInBrowser = viewModel::openUpdateInBrowser,
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}

@Composable
private fun UpdateAvailableDialog(
    releaseTag: String,
    releaseNotes: String,
    sizeBytes: Long,
    onDownloadApk: () -> Unit,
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
                        text = "حجم فایل: ${JalaliCalendar.toPersianDigits(sizeMb)} مگابایت",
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
            Button(onClick = onDownloadApk) {
                Text("دانلود فایل APK")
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
