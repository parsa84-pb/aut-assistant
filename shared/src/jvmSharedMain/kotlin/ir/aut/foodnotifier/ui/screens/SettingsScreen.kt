package ir.aut.foodnotifier.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.aut.foodnotifier.data.local.PlatformTarget
import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.data.model.AppThemePalette
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.ui.MainUiState
import ir.aut.foodnotifier.ui.UpdateUiState
import ir.aut.foodnotifier.util.JalaliCalendar

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    updateState: UpdateUiState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectThemePalette: (AppThemePalette) -> Unit,
    onUpdateGender: (Gender) -> Unit,
    onToggleCafeteria: (String, Boolean) -> Unit,
    onToggleDailyNotification: (Boolean) -> Unit,
    onToggleDailyNotifyWhenEmpty: (Boolean) -> Unit,
    onSelectDailyHour: (Int, Int) -> Unit,
    onTestDailyNotification: () -> Unit,
    onToggleWednesdayWatcher: (Boolean) -> Unit,
    onToggleCoursesSync: (Boolean) -> Unit,
    onRescanCoursesPdfs: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenChangelog: () -> Unit,
    onLogout: () -> Unit
) {
    var showDailyTimePicker by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val hPad = ((maxWidth - 780.dp) / 2f).coerceAtLeast(14.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = hPad, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "راهنما و تغییرات نسخه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "توضیح کامل کارکرد تقویم، قوانین رزرو خودکار غذا و باشگاه/استخر، باتری گوشی و تغییرات نسخهٔ فعلی.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenGuide,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("راهنمای کامل")
                        }
                        OutlinedButton(
                            onClick = onOpenChangelog,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.NewReleases, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تغییرات جدید")
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ظاهر برنامه (تم)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                label = { Text(mode.labelFa) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "رنگ پوسته برنامه",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppThemePalette.entries.forEach { palette ->
                            FilterChip(
                                selected = state.themePalette == palette,
                                onClick = { onSelectThemePalette(palette) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(palette.previewColorHex))
                                    )
                                },
                                label = { Text(palette.labelFa) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "جنسیت و فیلتر سلف‌ها",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Gender.entries.forEach { gender ->
                            FilterChip(
                                selected = state.gender == gender,
                                onClick = { onUpdateGender(gender) },
                                label = { Text(gender.labelFa) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نوتیفیکیشن روزانه غذای رزرو شده",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "هر روز یادآوری می‌کند غذای رزرو شده امروزتان چیست",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.dailyNotificationEnabled,
                            onCheckedChange = onToggleDailyNotification
                        )
                    }

                    if (state.dailyNotificationEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val currentDailyTimeLabel = JalaliCalendar.toPersianDigits(
                            String.format("%02d:%02d", state.dailyHour, state.dailyMinute)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ساعت ارسال نوتیف روزانه:",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "تنظیم‌شده روی ساعت $currentDailyTimeLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(onClick = { showDailyTimePicker = true }) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("انتخاب ساعت ($currentDailyTimeLabel)")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "اعلان در روزهایی که رزرو ندارید",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Switch(
                                checked = state.dailyNotifyWhenEmpty,
                                onCheckedChange = onToggleDailyNotifyWhenEmpty
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onTestDailyNotification,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ارسال تست نوتیفیکیشن (غذا و ددلاین‌ها)")
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeWindows = state.autoCheckWindows.filter { it.enabled }
                    val windowsSummary = if (activeWindows.isEmpty()) {
                        "چهارشنبه‌ها ۱۰:۰۰ تا ۲۰:۰۰"
                    } else {
                        activeWindows.joinToString(" • ") { win ->
                            val dayName = ir.aut.foodnotifier.util.ScheduleTiming.jalaliDayNameFromIndex(win.dayIndex)
                            val fromStr = JalaliCalendar.toPersianDigits(String.format("%02d:%02d", win.startHour, win.startMinute))
                            val toStr = JalaliCalendar.toPersianDigits(String.format("%02d:%02d", win.endHour, win.endMinute))
                            "$dayName $fromStr-$toStr"
                        }
                    }
                    val intervalFa = JalaliCalendar.toPersianDigits(state.wednesdayCheckIntervalMinutes.coerceAtLeast(15).toString())
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "پایش خودکار منو و رزرو",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "بازه: $windowsSummary (هر $intervalFa دقیقه؛ تنظیم جزئیات در تب «خودکار»)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.wednesdayWatcherEnabled,
                        onCheckedChange = onToggleWednesdayWatcher
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "همگام‌سازی ددلاین‌های کورسز (فقط-خواندنی)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "خواندن تقویم و فایل‌های PDF دروس از courses.aut.ac.ir بدون هیچ تغییری",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.coursesSyncEnabled,
                            onCheckedChange = onToggleCoursesSync
                        )
                    }
                    if (state.lastCoursesStatusText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "آخرین وضعیت: ${state.lastCoursesStatusText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (state.coursesSyncEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onRescanCoursesPdfs,
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.School, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اسکن مجدد فایل‌های PDF کورسز")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "سلف‌ها و بخش‌های ورزشی (${state.gender.labelFa})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.cafeterias, key = { it.compositeKey }) { cafeteria ->
            val checked = cafeteria.compositeKey !in state.excludedFacilityKeys &&
                cafeteria.id.toString() !in state.excludedFacilityKeys
            val typeLabel = runCatching {
                ir.aut.foodnotifier.data.model.FacilityType.valueOf(cafeteria.facilityType).labelFa
            }.getOrDefault("")
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { isChecked -> onToggleCafeteria(cafeteria.compositeKey, isChecked) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cafeteria.name,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (cafeteria.facilityType != ir.aut.foodnotifier.data.model.FacilityType.FOOD.name) {
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "نسخه برنامه و بروزرسانی (${state.platformTarget.labelFa} • ${JalaliCalendar.toPersianDigits(updateState.currentVersion)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.platformTarget == PlatformTarget.ANDROID) {
                            "نسخه‌های جدید از GitHub Releases بررسی شده و با یک لمس از مرورگر قابل دانلود و نصب روی نسخه فعلی هستند."
                        } else {
                            "نسخه‌های جدید برای ${state.platformTarget.labelFa} از GitHub Releases بررسی شده و از طریق مرورگر قابل دانلود هستند."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (updateState.isChecking) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    updateState.statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    updateState.errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onCheckForUpdates,
                        enabled = !updateState.isChecking,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بررسی نسخه جدید از گیت‌هاب")
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("خروج از حساب کاربری و پاک کردن اطلاعات")
            }
        }
    }
    }

    if (showDailyTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.dailyHour.coerceIn(0, 23),
            initialMinute = state.dailyMinute.coerceIn(0, 59),
            is24Hour = true
        )
        var useKeyboardInput by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showDailyTimePicker = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "انتخاب ساعت نوتیف روزانه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Default.AccessTime else Icons.Default.Keyboard,
                            contentDescription = if (useKeyboardInput) "نمای ساعتی" else "ورود عددی"
                        )
                    }
                }
            },
            text = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (useKeyboardInput) {
                            TimeInput(state = timePickerState)
                        } else {
                            TimePicker(state = timePickerState)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectDailyHour(timePickerState.hour, timePickerState.minute)
                        showDailyTimePicker = false
                    }
                ) {
                    Text("ثبت ساعت")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDailyTimePicker = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}
