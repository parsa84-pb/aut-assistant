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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.ui.screens.CalendarScreen
import ir.aut.foodnotifier.ui.screens.LoginScreen
import ir.aut.foodnotifier.ui.screens.MenuWatchScreen
import ir.aut.foodnotifier.ui.screens.SettingsScreen
import ir.aut.foodnotifier.ui.theme.AutFoodTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val state by viewModel.uiState.collectAsState()
            val darkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            AutFoodTheme(darkTheme = darkTheme, palette = state.themePalette) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AutFoodRoot(viewModel = viewModel, state = state)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutFoodRoot(
    viewModel: MainViewModel,
    state: MainUiState
) {
    val context = LocalContext.current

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
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val titles = listOf("دستیار امیرکبیر", "پایش چهارشنبه", "تنظیمات")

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
                    icon = { Icon(Icons.Default.NotificationsActive, contentDescription = null) },
                    label = { Text("چهارشنبه") }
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
                    onRunWednesdayCheckNow = viewModel::runWednesdayCheckNow
                )
                2 -> SettingsScreen(
                    state = state,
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
                    onLogout = viewModel::logout
                )
            }
        }
    }
}
