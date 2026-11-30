package ir.aut.foodnotifier.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberDialogState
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
import java.awt.GraphicsEnvironment
import java.awt.MouseInfo
import java.awt.RenderingHints
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.util.concurrent.atomic.AtomicReference
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import kotlin.math.roundToInt
import kotlin.system.exitProcess

private val TRAY_MENU_WIDTH_DP = 264.dp
private val TRAY_MENU_HEIGHT_DP = 282.dp

fun main() {
    val instanceManager = SingleInstanceManager.acquireOrSignalExisting()
    if (instanceManager == null) {
        exitProcess(0)
    }

    application(exitProcessOnExit = false) {
        val appScope = rememberCoroutineScope()
        val trayIconRef = remember { AtomicReference<TrayIcon?>(null) }

        var schedulerRef: DesktopBackgroundScheduler? by remember { mutableStateOf(null) }
        var shutdownHandlerRef: (() -> Unit)? by remember { mutableStateOf(null) }
        val appBundle = remember {
            val prefs = DesktopPreferencesStore()
            val store = DesktopLocalStore()
            val autClient = AutFoodClient()
            val coursesClient = CoursesClient(DesktopPdfTextExtractor())
            val foodRepo = FoodRepository(store, prefs, autClient)
            val coursesRepo = CoursesRepository(store, prefs, coursesClient)
            val bridge = DesktopPlatformBridge(
                notifyDesktopHandler = { title, message ->
                    val trayIcon = trayIconRef.get()
                    if (trayIcon != null) {
                        SwingUtilities.invokeLater {
                            runCatching {
                                trayIcon.displayMessage(title, message, TrayIcon.MessageType.INFO)
                            }
                        }
                    }
                },
                requestAppShutdown = { shutdownHandlerRef?.invoke() },
                schedulerProvider = { schedulerRef }
            )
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

        val appIconImage = remember { loadDesktopIconImage() }
        val appIconPainter = remember(appIconImage) { BitmapPainter(appIconImage.toComposeImageBitmap()) }
        val persianFontFamily = remember { loadDesktopPersianFont() }
        val isWindows = remember {
            System.getProperty("os.name").contains("Windows", ignoreCase = true)
        }
        val traySupported = remember {
            runCatching { SystemTray.isSupported() }.getOrDefault(false)
        }

        val mainWindowState = rememberWindowState(size = DpSize(1120.dp, 760.dp))
        var isWindowVisible by remember { mutableStateOf(true) }
        var windowActivationTick by remember { mutableIntStateOf(0) }

        var isTrayMenuOpen by remember { mutableStateOf(false) }
        var trayMenuTriggerTick by remember { mutableIntStateOf(0) }
        var trayMenuPosition by remember { mutableStateOf(WindowPosition.Absolute(0.dp, 0.dp)) }

        val bringMainWindowToFront: () -> Unit = {
            isTrayMenuOpen = false
            isWindowVisible = true
            mainWindowState.isMinimized = false
            windowActivationTick++
        }

        val shutdownEverything: () -> Unit = {
            isTrayMenuOpen = false
            trayIconRef.getAndSet(null)?.let { icon ->
                runCatching { SystemTray.getSystemTray().remove(icon) }
            }
            instanceManager.close()
            exitApplication()
        }
        DisposableEffect(shutdownEverything) {
            shutdownHandlerRef = shutdownEverything
            onDispose {}
        }

        DisposableEffect(Unit) {
            instanceManager.setActivationCallback {
                SwingUtilities.invokeLater {
                    bringMainWindowToFront()
                }
            }
            onDispose {
                instanceManager.close()
            }
        }

        DisposableEffect(traySupported) {
            if (!traySupported) {
                return@DisposableEffect onDispose {}
            }
            val systemTray = runCatching { SystemTray.getSystemTray() }.getOrNull()
                ?: return@DisposableEffect onDispose {}
            val trayTooltip = if (isWindows) "AUT Assistant" else "دستیار امیرکبیر (AUT Assistant)"
            val trayIcon = TrayIcon(appIconImage, trayTooltip).apply {
                isImageAutoSize = true
                addMouseListener(object : MouseAdapter() {
                    override fun mouseClicked(e: MouseEvent) {
                        if (e.button == MouseEvent.BUTTON1 && !e.isPopupTrigger) {
                            SwingUtilities.invokeLater {
                                bringMainWindowToFront()
                            }
                        }
                    }

                    override fun mousePressed(e: MouseEvent) {
                        handleTrayPopupTrigger(e)
                    }

                    override fun mouseReleased(e: MouseEvent) {
                        handleTrayPopupTrigger(e)
                    }

                    private fun handleTrayPopupTrigger(e: MouseEvent) {
                        if (!(e.isPopupTrigger || e.button == MouseEvent.BUTTON3)) return
                        val pos = computeSafePopupPosition(
                            pointerLocation = runCatching { MouseInfo.getPointerInfo().location }.getOrNull()
                                ?: e.locationOnScreen,
                            menuWidthPx = TRAY_MENU_WIDTH_DP.value.roundToInt(),
                            menuHeightPx = TRAY_MENU_HEIGHT_DP.value.roundToInt()
                        )
                        SwingUtilities.invokeLater {
                            trayMenuPosition = pos
                            trayMenuTriggerTick++
                            isTrayMenuOpen = true
                        }
                    }
                })
            }

            runCatching {
                systemTray.add(trayIcon)
                trayIconRef.set(trayIcon)
            }

            onDispose {
                trayIconRef.compareAndSet(trayIcon, null)
                runCatching { systemTray.remove(trayIcon) }
            }
        }

        val darkTheme = when (state.themeMode) {
            AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK, AppThemeMode.AMOLED -> true
        }
        val amoledBlack = state.themeMode == AppThemeMode.AMOLED

        Window(
            visible = isWindowVisible,
            onCloseRequest = {
                if (traySupported && state.isLoggedIn && (state.wednesdayWatcherEnabled || state.dailyNotificationEnabled)) {
                    isWindowVisible = false
                } else {
                    shutdownEverything()
                }
            },
            title = "دستیار امیرکبیر | AUT Assistant",
            icon = appIconPainter,
            state = mainWindowState
        ) {
            LaunchedEffect(windowActivationTick) {
                if (windowActivationTick > 0) {
                    window.isVisible = true
                    window.extendedState = window.extendedState and java.awt.Frame.ICONIFIED.inv()
                    window.toFront()
                    window.requestFocus()
                }
            }

            AutFoodTheme(
                darkTheme = darkTheme,
                palette = state.themePalette,
                amoledBlack = amoledBlack,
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

        if (isTrayMenuOpen) {
            val menuDialogState = rememberDialogState(
                position = trayMenuPosition,
                size = DpSize(TRAY_MENU_WIDTH_DP, TRAY_MENU_HEIGHT_DP)
            )
            LaunchedEffect(trayMenuTriggerTick, trayMenuPosition) {
                menuDialogState.position = trayMenuPosition
            }

            DialogWindow(
                onCloseRequest = { isTrayMenuOpen = false },
                state = menuDialogState,
                visible = isTrayMenuOpen,
                title = "AUT Assistant Menu",
                undecorated = true,
                transparent = true,
                resizable = false,
                focusable = true,
                onKeyEvent = { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                        isTrayMenuOpen = false
                        true
                    } else {
                        false
                    }
                }
            ) {
                DisposableEffect(window) {
                    window.isAlwaysOnTop = true
                    val listener = object : WindowAdapter() {
                        override fun windowLostFocus(e: WindowEvent?) {
                            SwingUtilities.invokeLater {
                                isTrayMenuOpen = false
                            }
                        }
                    }
                    window.addWindowFocusListener(listener)
                    SwingUtilities.invokeLater {
                        window.toFront()
                        window.requestFocus()
                    }
                    onDispose {
                        window.removeWindowFocusListener(listener)
                    }
                }

                AutFoodTheme(
                    darkTheme = darkTheme,
                    palette = state.themePalette,
                    amoledBlack = amoledBlack,
                    fontFamily = persianFontFamily
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        TrayPopupMenuCard(
                            appIconPainter = appIconPainter,
                            versionLabel = ir.aut.foodnotifier.util.JalaliCalendar.toPersianDigits(
                                controller.platform.buildInfo.versionName
                            ),
                            userSubtitle = state.userFullName.ifBlank { "پایش هوشمند در پس‌زمینه" },
                            onClose = { isTrayMenuOpen = false },
                            onShowWindow = bringMainWindowToFront,
                            onRefresh = {
                                isTrayMenuOpen = false
                                controller.refreshMenus()
                            },
                            onCheckNextWeek = {
                                isTrayMenuOpen = false
                                controller.runWednesdayCheckNow()
                            },
                            onExit = shutdownEverything
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrayPopupMenuCard(
    appIconPainter: Painter,
    versionLabel: String,
    userSubtitle: String,
    onClose: () -> Unit,
    onShowWindow: () -> Unit,
    onRefresh: () -> Unit,
    onCheckNextWeek: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = appIconPainter,
                    contentDescription = null,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "دستیار امیرکبیر",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = versionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            TrayMenuActionRow(
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                label = "نمایش پنجره برنامه",
                tint = MaterialTheme.colorScheme.primary,
                onClick = onShowWindow
            )
            TrayMenuActionRow(
                icon = Icons.Default.Refresh,
                label = "بروزرسانی غذا و کورسز",
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onRefresh
            )
            TrayMenuActionRow(
                icon = Icons.Default.AutoAwesome,
                label = "بررسی هفته بعد و رزرو خودکار",
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onCheckNextWeek
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            TrayMenuActionRow(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                label = "خروج کامل از برنامه",
                tint = MaterialTheme.colorScheme.error,
                textColor = MaterialTheme.colorScheme.error,
                onClick = onExit
            )
        }
    }
}

@Composable
private fun TrayMenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun computeSafePopupPosition(
    pointerLocation: java.awt.Point,
    menuWidthPx: Int,
    menuHeightPx: Int
): WindowPosition.Absolute {
    val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
    val device = ge.screenDevices.firstOrNull { it.defaultConfiguration.bounds.contains(pointerLocation) }
        ?: ge.defaultScreenDevice
    val config = device.defaultConfiguration
    val bounds = config.bounds
    val insets = runCatching { Toolkit.getDefaultToolkit().getScreenInsets(config) }
        .getOrNull() ?: java.awt.Insets(0, 0, 48, 0)

    val minX = bounds.x + insets.left + 8
    val maxX = bounds.x + bounds.width - insets.right - menuWidthPx - 8
    val minY = bounds.y + insets.top + 8
    val maxY = bounds.y + bounds.height - insets.bottom - menuHeightPx - 8

    val preferredX = pointerLocation.x - menuWidthPx / 2
    val preferredY = pointerLocation.y - menuHeightPx - 10
    val x = preferredX.coerceIn(minX, maxOf(minX, maxX))
    val y = preferredY.coerceIn(minY, maxOf(minY, maxY))
    return WindowPosition.Absolute(x.dp, y.dp)
}

private fun loadDesktopPersianFont(): FontFamily {
    return runCatching {
        FontFamily(
            Font(resource = "fonts/Vazirmatn-Regular.ttf", weight = FontWeight.Normal),
            Font(resource = "fonts/Vazirmatn-Bold.ttf", weight = FontWeight.Bold)
        )
    }.getOrDefault(FontFamily.SansSerif)
}

private fun loadDesktopIconImage(): BufferedImage {
    val loaded = runCatching {
        Thread.currentThread().contextClassLoader
            .getResourceAsStream("icons/app_icon.png")
            ?.use { ImageIO.read(it) }
    }.getOrNull()
    if (loaded != null) return loaded
    return createAutFallbackIconImage(128)
}

private fun createAutFallbackIconImage(size: Int): BufferedImage {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

    val scale = size / 64f
    val paint = GradientPaint(0f, 0f, AwtColor(0x0F, 0x6B, 0x57), size.toFloat(), size.toFloat(), AwtColor(0x00, 0x4D, 0x40))
    g.paint = paint
    g.fillRoundRect((4 * scale).roundToInt(), (4 * scale).roundToInt(), (56 * scale).roundToInt(), (56 * scale).roundToInt(), (16 * scale).roundToInt(), (16 * scale).roundToInt())

    g.color = AwtColor(0xFF, 0xB8, 0x00)
    g.fillRoundRect((14 * scale).roundToInt(), (14 * scale).roundToInt(), (36 * scale).roundToInt(), (10 * scale).roundToInt(), (4 * scale).roundToInt(), (4 * scale).roundToInt())

    g.color = AwtColor.WHITE
    g.fillRoundRect((16 * scale).roundToInt(), (30 * scale).roundToInt(), (12 * scale).roundToInt(), (10 * scale).roundToInt(), (3 * scale).roundToInt(), (3 * scale).roundToInt())
    g.fillRoundRect((36 * scale).roundToInt(), (30 * scale).roundToInt(), (12 * scale).roundToInt(), (10 * scale).roundToInt(), (3 * scale).roundToInt(), (3 * scale).roundToInt())
    g.fillRoundRect((16 * scale).roundToInt(), (44 * scale).roundToInt(), (32 * scale).roundToInt(), (6 * scale).roundToInt(), (3 * scale).roundToInt(), (3 * scale).roundToInt())

    g.dispose()
    return img
}
