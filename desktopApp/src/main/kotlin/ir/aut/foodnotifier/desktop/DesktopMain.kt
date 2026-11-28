package ir.aut.foodnotifier.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.data.remote.AutFoodClient
import ir.aut.foodnotifier.data.remote.CoursesClient
import ir.aut.foodnotifier.data.remote.CoursesRepository
import ir.aut.foodnotifier.data.remote.FoodRepository
import ir.aut.foodnotifier.ui.AutFoodAppRoot
import ir.aut.foodnotifier.ui.AutFoodController
import ir.aut.foodnotifier.ui.theme.AutFoodTheme
import java.awt.Color as AwtColor
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.image.BufferedImage

fun main() = application {
    val trayState = rememberTrayState()
    val appScope = rememberCoroutineScope()

    var schedulerRef: DesktopBackgroundScheduler? by remember { mutableStateOf(null) }
    val appBundle = remember {
        val prefs = DesktopPreferencesStore()
        val store = DesktopLocalStore()
        val autClient = AutFoodClient()
        val coursesClient = CoursesClient(DesktopPdfTextExtractor())
        val foodRepo = FoodRepository(store, prefs, autClient)
        val coursesRepo = CoursesRepository(store, prefs, coursesClient)
        val bridge = DesktopPlatformBridge(trayState) { schedulerRef }
        val scheduler = DesktopBackgroundScheduler(appScope, prefs, foodRepo, coursesRepo, bridge)
        schedulerRef = scheduler
        scheduler.start()
        val controller = AutFoodController(
            scope = appScope,
            prefs = prefs,
            repository = foodRepo,
            coursesRepository = coursesRepo,
            platform = bridge
        )
        controller to bridge
    }

    val controller = appBundle.first
    val state by controller.uiState.collectAsState()
    val updateState by controller.updateState.collectAsState()

    val appIcon = remember { createAutIconPainter() }
    val persianFontFamily = remember { loadDesktopPersianFont() }
    val isWindows = remember {
        System.getProperty("os.name").contains("Windows", ignoreCase = true)
    }
    var isWindowVisible by remember { mutableStateOf(true) }

    if (isTraySupported) {
        Tray(
            icon = appIcon,
            state = trayState,
            tooltip = if (isWindows) "AUT Assistant" else "دستیار امیرکبیر (AUT Assistant)",
            onAction = { isWindowVisible = true },
            menu = {
                Item("نمایش پنجره دستیار امیرکبیر") {
                    isWindowVisible = true
                }
                Item("همگام‌سازی فوری غذا و کورسز") {
                    controller.refreshMenus()
                }
                Item("بررسی هفته بعد و رزرو خودکار") {
                    controller.runWednesdayCheckNow()
                }
                Separator()
                Item("خروج کامل از برنامه") {
                    exitApplication()
                }
            }
        )
    }

    if (isWindowVisible) {
        Window(
            onCloseRequest = {
                if (isTraySupported && state.isLoggedIn && (state.wednesdayWatcherEnabled || state.dailyNotificationEnabled)) {
                    isWindowVisible = false
                } else {
                    exitApplication()
                }
            },
            title = "دستیار امیرکبیر | AUT Assistant",
            icon = appIcon,
            state = rememberWindowState(size = DpSize(1120.dp, 760.dp))
        ) {
            val darkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            AutFoodTheme(
                darkTheme = darkTheme,
                palette = state.themePalette,
                fontFamily = persianFontFamily
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AutFoodAppRoot(
                        controller = controller,
                        state = state,
                        updateState = updateState
                    )
                }
            }
        }
    }
}

private fun loadDesktopPersianFont(): FontFamily {
    return runCatching {
        FontFamily(
            Font(resource = "fonts/Vazirmatn-Regular.ttf", weight = FontWeight.Normal),
            Font(resource = "fonts/Vazirmatn-Bold.ttf", weight = FontWeight.Bold)
        )
    }.getOrDefault(FontFamily.SansSerif)
}

private fun createAutIconPainter(): Painter {
    val size = 64
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

    val paint = GradientPaint(0f, 0f, AwtColor(0x0F, 0x6B, 0x57), 64f, 64f, AwtColor(0x00, 0x4D, 0x40))
    g.paint = paint
    g.fillRoundRect(4, 4, size - 8, size - 8, 16, 16)

    // Calendar header strip + subtle accent square
    g.color = AwtColor(0xFF, 0xB8, 0x00)
    g.fillRoundRect(14, 14, size - 28, 10, 4, 4)

    g.color = AwtColor.WHITE
    g.fillRoundRect(16, 30, 12, 10, 3, 3)
    g.fillRoundRect(36, 30, 12, 10, 3, 3)
    g.fillRoundRect(16, 44, 32, 6, 3, 3)

    g.dispose()
    return BitmapPainter(img.toComposeImageBitmap())
}
