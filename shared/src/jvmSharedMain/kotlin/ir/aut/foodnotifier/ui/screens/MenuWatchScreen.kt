package ir.aut.foodnotifier.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.aut.foodnotifier.data.model.CafeteriaSummary
import ir.aut.foodnotifier.data.model.AutoCheckWindow
import ir.aut.foodnotifier.data.model.AutoFallbackPolicy
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodAutoReserveConfig
import ir.aut.foodnotifier.data.model.FoodPriorityStrategy
import ir.aut.foodnotifier.data.model.SportAutoReserveConfig
import ir.aut.foodnotifier.data.model.SportAutoReserveRule
import ir.aut.foodnotifier.data.remote.AutoReservePlanner
import ir.aut.foodnotifier.ui.MainUiState
import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.ScheduleTiming
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuWatchScreen(
    state: MainUiState,
    onRunWednesdayCheckNow: () -> Unit,
    onRunAutoReserveNow: () -> Unit,
    onSelectWednesdayInterval: (Int) -> Unit,
    onUpdateAutoCheckWindows: (List<AutoCheckWindow>) -> Unit,
    onUpdateFoodAutoConfig: (FoodAutoReserveConfig) -> Unit,
    onUpdateSportAutoConfig: (SportAutoReserveConfig) -> Unit,
    onUpdateBreakfastAutoConfig: (BreakfastAutoReserveConfig) -> Unit,
    onExecutePlannedCandidates: (List<AutoReserveCandidate>) -> Unit,
    onClearManualCancellations: () -> Unit
) {
    var topSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Status & Preview, 1 = Rules
    var rulesSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Food, 1 = Sports, 2 = Breakfast
    var showRuleDialogFor by remember { mutableStateOf<SportAutoReserveRule?>(null) }
    var creatingNewSportRule by remember { mutableStateOf(false) }
    var showAddCheckWindowDialog by remember { mutableStateOf(false) }
    var pendingBulkReserveCandidates by remember { mutableStateOf<List<AutoReserveCandidate>?>(null) }

    val activeDailyCafeterias = remember(state.cafeterias, state.excludedFacilityKeys) {
        state.cafeterias.filter {
            it.facilityType == FacilityType.FOOD.name &&
                !it.name.contains("مکمل") &&
                it.compositeKey !in state.excludedFacilityKeys &&
                it.id.toString() !in state.excludedFacilityKeys
        }
    }

    val nextTriggerJalali = remember(
        state.lastWednesdayCheckEpochMillis,
        state.wednesdayCheckIntervalMinutes,
        state.autoCheckWindows
    ) {
        val nextMs = ScheduleTiming.computeNextPollingTriggerMillis(
            now = ZonedDateTime.now(),
            isCurrentCycleCompleted = false,
            windows = state.autoCheckWindows,
            intervalMinutes = state.wednesdayCheckIntervalMinutes
        )
        val dt = Instant.ofEpochMilli(nextMs).atZone(ZoneId.systemDefault()).toLocalDateTime()
        val j = JalaliCalendar.toJalali(dt.toLocalDate())
        val dayName = JalaliCalendar.dayOfWeekNameFa(dt.dayOfWeek)
        "$dayName ${j.formatSlashPersian()} ساعت ${
            JalaliCalendar.toPersianDigits(String.format("%02d:%02d", dt.hour, dt.minute))
        }"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val outerHPad = ((maxWidth - 880.dp) / 2f).coerceAtLeast(0.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = outerHPad)
        ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            SegmentedButton(
                selected = topSection == 0,
                onClick = { topSection = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("وضعیت هفته بعد")
            }
            SegmentedButton(
                selected = topSection == 1,
                onClick = { topSection = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("قوانین رزرو خودکار")
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (!state.infoMessage.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = state.infoMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = state.errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (topSection == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "زمان‌بندی پایش خودکار و رزرو سریع",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "بررسی بعدی برنامه‌ریزی‌شده: $nextTriggerJalali",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "بازه‌های روز و ساعت بررسی:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                OutlinedButton(onClick = { showAddCheckWindowDialog = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("افزودن بازه", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.autoCheckWindows.forEach { win ->
                                    val dayLabel = ScheduleTiming.jalaliDayNameFromIndex(win.dayIndex)
                                    val fromStr = JalaliCalendar.toPersianDigits(String.format("%02d:%02d", win.startHour, win.startMinute))
                                    val toStr = JalaliCalendar.toPersianDigits(String.format("%02d:%02d", win.endHour, win.endMinute))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$dayLabel‌ها • از $fromStr تا $toStr",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Switch(
                                                checked = win.enabled,
                                                onCheckedChange = { checked ->
                                                    val updated = state.autoCheckWindows.map {
                                                        if (it.id == win.id) it.copy(enabled = checked) else it
                                                    }
                                                    onUpdateAutoCheckWindows(updated)
                                                }
                                            )
                                            if (state.autoCheckWindows.size > 1) {
                                                IconButton(
                                                    onClick = {
                                                        onUpdateAutoCheckWindows(
                                                            state.autoCheckWindows.filterNot { it.id == win.id }
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "حذف")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "فاصلهٔ بررسی در طول بازهٔ فعال (حداقل ۱۵ دقیقه):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                listOf(15, 20, 30, 45, 60).forEach { mins ->
                                    FilterChip(
                                        selected = state.wednesdayCheckIntervalMinutes.coerceAtLeast(15) == mins,
                                        onClick = { onSelectWednesdayInterval(mins) },
                                        label = {
                                            Text("هر ${JalaliCalendar.toPersianDigits(mins.toString())} دقیقه")
                                        }
                                    )
                                }
                            }
                            if (state.lastWednesdayStatusText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "آخرین نتیجه: ${state.lastWednesdayStatusText}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (state.lastAutoReserveReportText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "آخرین رزرو خودکار: ${state.lastAutoReserveReportText}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onRunWednesdayCheckNow,
                                    enabled = !state.isLoading,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("بررسی فوری منوی هفته بعد")
                                }
                                OutlinedButton(
                                    onClick = onRunAutoReserveNow,
                                    enabled = !state.isLoading,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("اجرای رزرو خودکار بر اساس قوانین")
                                }
                            }
                        }
                    }
                }

                item {
                    val isPreviewOnly = state.foodAutoConfig.mode == AutoReserveMode.OFF &&
                        state.sportAutoConfig.mode == AutoReserveMode.OFF &&
                        (!state.isDormAccount || state.breakfastAutoConfig.mode == AutoReserveMode.OFF)
                    val planToShow = if (isPreviewOnly) state.dryRunAutoPlan else state.activeAutoPlan
                    val candidates = planToShow.allCandidates

                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isPreviewOnly) {
                                        "پیش‌نمایش قوانین روی هفته موجود (Dry Run)"
                                    } else {
                                        "سبد پیشنهادی آمادهٔ رزرو (${JalaliCalendar.toPersianDigits(candidates.size.toString())} مورد)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val modeSummary = buildList {
                                add("غذا: ${state.foodAutoConfig.mode.labelFa}")
                                if (state.isDormAccount) add("صبحانه: ${state.breakfastAutoConfig.mode.labelFa}")
                                add("باشگاه/استخر: ${state.sportAutoConfig.mode.labelFa}")
                            }.joinToString("  |  ")
                            Text(
                                text = modeSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (candidates.isEmpty()) {
                                Text(
                                    text = "فعلاً مورد جدیدی بر اساس قوانین شما برای رزرو وجود ندارد (یا قبلاً رزرو شده‌اند / برنامه هفته بعد هنوز منتشر نشده است).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    candidates.forEach { cand ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "${JalaliCalendar.toPersianDigits(cand.item.jalaliDate)} (${cand.item.dayOfWeekFa}) • ${cand.item.mealName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "${cand.item.name} — ${cand.item.cafeteriaName} (${cand.item.priceFormatted})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = cand.reasonFa,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { pendingBulkReserveCandidates = candidates },
                                    enabled = !state.isLoading,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "رزرو یک‌لمس موارد پیشنهادی (${JalaliCalendar.toPersianDigits(candidates.size.toString())} مورد)"
                                    )
                                }
                            }

                            if (planToShow.skippedNotes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = planToShow.skippedNotes.joinToString("\n") { "• $it" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "وضعیت هفته بعد سلف‌های فعال (${JalaliCalendar.toPersianDigits(activeDailyCafeterias.size.toString())} سلف)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(activeDailyCafeterias, key = { it.compositeKey }) { cafeteria ->
                    CafeteriaStatusCard(cafeteria)
                }
            }
        } else {
            val showBreakfastTab = state.isDormAccount
            val effectiveRulesTab = if (!showBreakfastTab && rulesSubTab == 2) 0 else rulesSubTab

            Column(modifier = Modifier.fillMaxSize()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = effectiveRulesTab == 0,
                        onClick = { rulesSubTab = 0 },
                        leadingIcon = {
                            Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("لیست غذا") }
                    )
                    FilterChip(
                        selected = effectiveRulesTab == 1,
                        onClick = { rulesSubTab = 1 },
                        leadingIcon = {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("باشگاه / استخر") }
                    )
                    if (showBreakfastTab) {
                        FilterChip(
                            selected = effectiveRulesTab == 2,
                            onClick = { rulesSubTab = 2 },
                            leadingIcon = {
                                Icon(Icons.Default.FreeBreakfast, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("صبحانه (خوابگاهی)") }
                        )
                    }
                }

                if (state.manualCancelledCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${JalaliCalendar.toPersianDigits(state.manualCancelledCount.toString())} مورد به‌خاطر لغو دستی قفل شده‌اند",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearManualCancellations) {
                                Text("بازنشانی قفل")
                            }
                        }
                    }
                }

                when (effectiveRulesTab) {
                    0 -> FoodAutoReserveSection(
                        state = state,
                        config = state.foodAutoConfig,
                        onUpdate = onUpdateFoodAutoConfig
                    )
                    1 -> SportAutoReserveSection(
                        state = state,
                        config = state.sportAutoConfig,
                        onUpdate = onUpdateSportAutoConfig,
                        onAddRule = { creatingNewSportRule = true },
                        onEditRule = { rule -> showRuleDialogFor = rule }
                    )
                    else -> BreakfastAutoReserveSection(
                        state = state,
                        config = state.breakfastAutoConfig,
                        onUpdate = onUpdateBreakfastAutoConfig
                    )
                }
            }
        }
        }
    }

    if (showAddCheckWindowDialog) {
        AddAutoCheckWindowDialog(
            onDismiss = { showAddCheckWindowDialog = false },
            onAdd = { newWin ->
                onUpdateAutoCheckWindows(state.autoCheckWindows + newWin)
                showAddCheckWindowDialog = false
            }
        )
    }

    if (creatingNewSportRule || showRuleDialogFor != null) {
        val editing = showRuleDialogFor
        SportRuleEditorDialog(
            initialRule = editing,
            cafeterias = state.cafeterias,
            allFoods = state.allFoods,
            onDismiss = {
                creatingNewSportRule = false
                showRuleDialogFor = null
            },
            onSave = { savedRule ->
                val current = state.sportAutoConfig.rules.toMutableList()
                val idx = current.indexOfFirst { it.id == savedRule.id }
                if (idx >= 0) current[idx] = savedRule else current.add(savedRule)
                onUpdateSportAutoConfig(state.sportAutoConfig.copy(rules = current))
                creatingNewSportRule = false
                showRuleDialogFor = null
            }
        )
    }

    pendingBulkReserveCandidates?.let { candidates ->
        ConfirmBulkReserveDialog(
            candidates = candidates,
            onDismiss = { pendingBulkReserveCandidates = null },
            onConfirm = {
                pendingBulkReserveCandidates = null
                onExecutePlannedCandidates(candidates)
            }
        )
    }
}

@Composable
private fun ConfirmBulkReserveDialog(
    candidates: List<AutoReserveCandidate>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val summary = remember(candidates) { AutoReservePlanner.summarizeCandidates(candidates) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأیید رزرو گروهی (${JalaliCalendar.toPersianDigits(summary.totalCount.toString())} مورد)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "موارد زیر به‌صورت یک‌جا روی حساب شما رزرو می‌شوند:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "جمع کل مبلغ:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = JalaliCalendar.formatTomanFromRial(summary.totalPriceRial),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                if (summary.hasSportFacility) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "توجه (${summary.sportFacilityNames.joinToString("، ")}): رزرو استخر و باشگاه بدنسازی در کمتر از ۱ ساعت مانده به سانس در سامانه قابل لغو نیست.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    candidates.forEach { cand ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "${cand.item.dayOfWeekFa} ${JalaliCalendar.toPersianDigits(cand.item.jalaliDate)} • ${cand.item.mealName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${cand.item.name} — ${cand.item.cafeteriaName} (${cand.item.priceFormatted})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("تأیید و رزرو گروهی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodAutoReserveSection(
    state: MainUiState,
    config: FoodAutoReserveConfig,
    onUpdate: (FoodAutoReserveConfig) -> Unit
) {
    val allFoodCafeterias = remember(state.cafeterias, state.excludedFacilityKeys) {
        state.cafeterias.filter {
            it.facilityType == FacilityType.FOOD.name &&
                !AutoReservePlanner.isBreakfastCafeteriaName(it.name) &&
                it.compositeKey !in state.excludedFacilityKeys &&
                it.id.toString() !in state.excludedFacilityKeys
        }
    }
    val domainFoodCafs = remember(allFoodCafeterias) {
        allFoodCafeterias.map {
            Cafeteria(
                id = it.id,
                name = it.name,
                personGroupId = it.personGroupId,
                facilityType = FacilityType.FOOD
            )
        }
    }
    val selectedKeys = remember(config, domainFoodCafs) {
        AutoReservePlanner.resolveEffectiveFoodPriority(config, domainFoodCafs)
    }

    var keywordInput by remember { mutableStateOf("") }
    var blockedInput by remember { mutableStateOf("") }
    var maxPriceInput by remember(config.maxPriceToman) {
        mutableStateOf(config.maxPriceToman.toString())
    }
    var minCreditInput by remember(config.minRemainingCreditToman) {
        mutableStateOf(
            if (config.minRemainingCreditToman == Long.MIN_VALUE) "" else config.minRemainingCreditToman.toString()
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("حالت اجرای رزرو خودکار غذا", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AutoReserveMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.mode == mode,
                                onClick = { onUpdate(config.copy(mode = mode)) },
                                label = { Text(mode.labelFa) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (config.mode) {
                            AutoReserveMode.OFF -> "فعلاً غیرفعال است؛ قوانین شما ذخیره می‌شوند و می‌توانید در تب قبل Dry Run بگیرید."
                            AutoReserveMode.ONE_TAP -> "به محض انتشار هفته بعد، سبد پیشنهادی غذا آماده و با نوتیفیکیشن یک‌لمس اطلاع داده می‌شود."
                            AutoReserveMode.FULL_AUTO -> "به محض انتشار هفته بعد، غذاهای مطابق اولویت با رعایت سقف قیمت خودکار رزرو می‌شوند."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("وعده‌ها و روزهای هفته مجاز", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ناهار", "شام").forEach { meal ->
                            val selected = meal in config.allowedMeals
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) config.allowedMeals - meal else config.allowedMeals + meal
                                    onUpdate(config.copy(allowedMeals = updated))
                                },
                                label = { Text(meal) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JalaliCalendar.FULL_WEEKDAYS_FA.forEachIndexed { idx, label ->
                            val selected = idx in config.allowedDayIndices
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) config.allowedDayIndices - idx else config.allowedDayIndices + idx
                                    onUpdate(config.copy(allowedDayIndices = updated))
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("ترتیب اولویت سلف‌ها", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "فقط سلف‌های تیک‌خورده در رزرو خودکار بررسی می‌شوند. سلف‌های «غذای مکمل» به‌صورت پیش‌فرض خاموشند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val orderedCafs = buildList {
                        selectedKeys.forEach { k ->
                            allFoodCafeterias.find { it.compositeKey == k }?.let { add(it) }
                        }
                        allFoodCafeterias.filter { it.compositeKey !in selectedKeys }.forEach { add(it) }
                    }

                    orderedCafs.forEach { caf ->
                        val activeIdx = selectedKeys.indexOf(caf.compositeKey)
                        val checked = activeIdx >= 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    val mutable = selectedKeys.toMutableList()
                                    if (isChecked) {
                                        if (caf.compositeKey !in mutable) mutable.add(caf.compositeKey)
                                    } else {
                                        mutable.remove(caf.compositeKey)
                                    }
                                    onUpdate(config.copy(cafeteriaPriorityKeys = mutable))
                                }
                            )
                            Text(
                                text = if (checked) {
                                    "${JalaliCalendar.toPersianDigits((activeIdx + 1).toString())}. ${caf.name}"
                                } else {
                                    caf.name
                                },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (checked) {
                                IconButton(
                                    onClick = {
                                        if (activeIdx > 0) {
                                            val mutable = selectedKeys.toMutableList()
                                            val tmp = mutable[activeIdx - 1]
                                            mutable[activeIdx - 1] = mutable[activeIdx]
                                            mutable[activeIdx] = tmp
                                            onUpdate(config.copy(cafeteriaPriorityKeys = mutable))
                                        }
                                    },
                                    enabled = activeIdx > 0
                                ) {
                                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "بالا")
                                }
                                IconButton(
                                    onClick = {
                                        if (activeIdx < selectedKeys.lastIndex) {
                                            val mutable = selectedKeys.toMutableList()
                                            val tmp = mutable[activeIdx + 1]
                                            mutable[activeIdx + 1] = mutable[activeIdx]
                                            mutable[activeIdx] = tmp
                                            onUpdate(config.copy(cafeteriaPriorityKeys = mutable))
                                        }
                                    },
                                    enabled = activeIdx < selectedKeys.lastIndex
                                ) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "پایین")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("اولویت نام غذاها و خط قرمز", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FoodPriorityStrategy.entries.forEach { st ->
                            FilterChip(
                                selected = config.priorityStrategy == st,
                                onClick = { onUpdate(config.copy(priorityStrategy = st)) },
                                label = { Text(st.labelFa) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = keywordInput,
                            onValueChange = { keywordInput = it },
                            label = { Text("کلمه اولویت غذا (مثلاً کباب)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                val kw = keywordInput.trim()
                                if (kw.isNotEmpty() && kw !in config.foodKeywordPriority) {
                                    onUpdate(config.copy(foodKeywordPriority = config.foodKeywordPriority + kw))
                                    keywordInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "افزودن")
                        }
                    }
                    if (config.foodKeywordPriority.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        config.foodKeywordPriority.forEachIndexed { idx, kw ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${JalaliCalendar.toPersianDigits((idx + 1).toString())}. $kw",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val list = config.foodKeywordPriority.toMutableList()
                                            val t = list[idx - 1]; list[idx - 1] = list[idx]; list[idx] = t
                                            onUpdate(config.copy(foodKeywordPriority = list))
                                        }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "بالا") }
                                IconButton(
                                    onClick = {
                                        if (idx < config.foodKeywordPriority.lastIndex) {
                                            val list = config.foodKeywordPriority.toMutableList()
                                            val t = list[idx + 1]; list[idx + 1] = list[idx]; list[idx] = t
                                            onUpdate(config.copy(foodKeywordPriority = list))
                                        }
                                    },
                                    enabled = idx < config.foodKeywordPriority.lastIndex
                                ) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "پایین") }
                                IconButton(
                                    onClick = {
                                        onUpdate(config.copy(foodKeywordPriority = config.foodKeywordPriority - kw))
                                    }
                                ) { Icon(Icons.Default.Close, contentDescription = "حذف") }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = blockedInput,
                            onValueChange = { blockedInput = it },
                            label = { Text("غذاهای خط قرمز (هرگز نگیر)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                val kw = blockedInput.trim()
                                if (kw.isNotEmpty() && kw !in config.blockedFoodKeywords) {
                                    onUpdate(config.copy(blockedFoodKeywords = config.blockedFoodKeywords + kw))
                                    blockedInput = ""
                                }
                            }
                        ) { Icon(Icons.Default.Add, contentDescription = "افزودن خط قرمز") }
                    }
                    if (config.blockedFoodKeywords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            config.blockedFoodKeywords.forEach { kw ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        onUpdate(config.copy(blockedFoodKeywords = config.blockedFoodKeywords - kw))
                                    },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, contentDescription = "حذف", modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text(kw) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("اگر غذای محبوب موجود نبود:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        AutoFallbackPolicy.entries.forEach { pol ->
                            FilterChip(
                                selected = config.fallbackPolicy == pol,
                                onClick = { onUpdate(config.copy(fallbackPolicy = pol)) },
                                label = { Text(pol.labelFa) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("قفل ایمنی مالی غذا", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = maxPriceInput,
                        onValueChange = { txt ->
                            maxPriceInput = txt.filter { it.isDigit() }
                            maxPriceInput.toLongOrNull()?.let { v ->
                                onUpdate(config.copy(maxPriceToman = v))
                            }
                        },
                        label = { Text("حداکثر قیمت مجاز هر وعده (تومان)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = minCreditInput,
                        onValueChange = { txt ->
                            val clean = txt.filterIndexed { i, ch -> ch.isDigit() || (i == 0 && ch == '-') }
                            minCreditInput = clean
                            val parsed = if (clean.isBlank() || clean == "-") Long.MIN_VALUE else clean.toLongOrNull()
                            if (parsed != null) {
                                onUpdate(config.copy(minRemainingCreditToman = parsed))
                            }
                        },
                        label = { Text("حداقل اعتبار باقی‌مانده (اختیاری - تومان)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SportAutoReserveSection(
    state: MainUiState,
    config: SportAutoReserveConfig,
    onUpdate: (SportAutoReserveConfig) -> Unit,
    onAddRule: () -> Unit,
    onEditRule: (SportAutoReserveRule) -> Unit
) {
    var minCreditInput by remember(config.minRemainingCreditToman) {
        mutableStateOf(
            if (config.minRemainingCreditToman == Long.MIN_VALUE) "" else config.minRemainingCreditToman.toString()
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("حالت اجرای رزرو خودکار باشگاه / استخر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AutoReserveMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.mode == mode,
                                onClick = { onUpdate(config.copy(mode = mode)) },
                                label = { Text(mode.labelFa) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = minCreditInput,
                        onValueChange = { txt ->
                            val clean = txt.filterIndexed { i, ch -> ch.isDigit() || (i == 0 && ch == '-') }
                            minCreditInput = clean
                            val parsed = if (clean.isBlank() || clean == "-") Long.MIN_VALUE else clean.toLongOrNull()
                            if (parsed != null) {
                                onUpdate(config.copy(minRemainingCreditToman = parsed))
                            }
                        },
                        label = { Text("حداقل اعتبار باقی‌مانده (اختیاری - تومان)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = onAddRule, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("افزودن قانون باشگاه / استخر")
                    }
                }
            }
        }

        if (config.rules.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "هنوز قانونی برای باشگاه یا استخر ثبت نشده است. با دکمه بالا می‌توانید مثلاً برای «سه‌شنبه‌ها - بدنسازی - سانس دلخواه» قانون اضافه کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(config.rules, key = { it.id }) { rule ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.facilityName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val daysText = rule.allowedDayIndices.sorted()
                                .mapNotNull { JalaliCalendar.FULL_WEEKDAYS_FA.getOrNull(it) }
                                .joinToString("، ")
                            Text(
                                text = "روزها: ${daysText.ifBlank { "نامشخص" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { checked ->
                                val next = config.rules.map {
                                    if (it.id == rule.id) it.copy(enabled = checked) else it
                                }
                                onUpdate(config.copy(rules = next))
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (rule.sessionPriority.isEmpty()) {
                            "سانس: اولین سانس آزاد"
                        } else {
                            "اولویت سانس: " + rule.sessionPriority.joinToString(" ← ") +
                                if (rule.allowAnySessionIfUnlisted) " (یا هر سانس آزاد)" else " (فقط سانس‌های لیست)"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "سقف قیمت: ${JalaliCalendar.toPersianDigits(String.format("%,d", rule.maxPriceToman))} تومان",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { onEditRule(rule) }) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ویرایش")
                        }
                        TextButton(
                            onClick = {
                                onUpdate(config.copy(rules = config.rules.filterNot { it.id == rule.id }))
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakfastAutoReserveSection(
    state: MainUiState,
    config: BreakfastAutoReserveConfig,
    onUpdate: (BreakfastAutoReserveConfig) -> Unit
) {
    val breakfastCafs = remember(state.cafeterias, state.excludedFacilityKeys) {
        state.cafeterias.filter {
            it.facilityType == FacilityType.FOOD.name &&
                AutoReservePlanner.isBreakfastCafeteriaName(it.name) &&
                it.compositeKey !in state.excludedFacilityKeys &&
                it.id.toString() !in state.excludedFacilityKeys
        }
    }
    val domainBreakfastCafs = remember(breakfastCafs) {
        breakfastCafs.map {
            Cafeteria(
                id = it.id,
                name = it.name,
                personGroupId = it.personGroupId,
                facilityType = FacilityType.FOOD
            )
        }
    }
    val selectedKeys = remember(config, domainBreakfastCafs) {
        AutoReservePlanner.resolveEffectiveBreakfastPriority(config, domainBreakfastCafs)
    }

    var keywordInput by remember { mutableStateOf("") }
    var blockedInput by remember { mutableStateOf("") }
    var maxPriceInput by remember(config.maxPriceToman) { mutableStateOf(config.maxPriceToman.toString()) }
    var minCreditInput by remember(config.minRemainingCreditToman) {
        mutableStateOf(
            if (config.minRemainingCreditToman == Long.MIN_VALUE) "" else config.minRemainingCreditToman.toString()
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FreeBreakfast, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "حالت اجرای رزرو خودکار صبحانه (دیلی مارکت / خوابگاه)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AutoReserveMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.mode == mode,
                                onClick = { onUpdate(config.copy(mode = mode)) },
                                label = { Text(mode.labelFa) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (config.mode) {
                            AutoReserveMode.OFF -> "غیرفعال است؛ می‌توانید از پیش‌نمایش Dry Run استفاده کنید."
                            AutoReserveMode.ONE_TAP -> "به محض انتشار روزهای صبحانه، تمام روزهای مجاز آماده شده و با یک لمس رزرو می‌شوند."
                            AutoReserveMode.FULL_AUTO -> "به محض باز شدن روزهای جدید صبحانه (بدون نیاز به ساعت)، تمام روزهای انتخابی با رعایت سقف قیمت خودکار رزرو می‌شوند."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "روزهای هفتهٔ مجاز برای صبحانه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "در سامانه برای صبحانه/دیلی‌مارکت صرفاً روز انتخاب می‌شود (بدون ساعت یا سانس) و معمولاً روزهای زیادی در هفته باز هستند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onUpdate(config.copy(allowedDayIndices = setOf(0, 1, 2, 3, 4, 5, 6))) }) {
                            Text("همهٔ روزها", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onUpdate(config.copy(allowedDayIndices = setOf(0, 1, 2, 3, 4))) }) {
                            Text("شنبه تا چهارشنبه", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JalaliCalendar.FULL_WEEKDAYS_FA.forEachIndexed { idx, label ->
                            val selected = idx in config.allowedDayIndices
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) config.allowedDayIndices - idx else config.allowedDayIndices + idx
                                    onUpdate(config.copy(allowedDayIndices = updated))
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        if (breakfastCafs.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("اولویت سلف‌های صبحانه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val ordered = buildList {
                            selectedKeys.forEach { k -> breakfastCafs.find { it.compositeKey == k }?.let { add(it) } }
                            breakfastCafs.filter { it.compositeKey !in selectedKeys }.forEach { add(it) }
                        }
                        ordered.forEach { caf ->
                            val activeIdx = selectedKeys.indexOf(caf.compositeKey)
                            val checked = activeIdx >= 0
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        val mutable = selectedKeys.toMutableList()
                                        if (isChecked) {
                                            if (caf.compositeKey !in mutable) mutable.add(caf.compositeKey)
                                        } else {
                                            mutable.remove(caf.compositeKey)
                                        }
                                        onUpdate(config.copy(cafeteriaPriorityKeys = mutable))
                                    }
                                )
                                Text(
                                    text = if (checked) "${JalaliCalendar.toPersianDigits((activeIdx + 1).toString())}. ${caf.name}" else caf.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (checked && selectedKeys.size > 1) {
                                    IconButton(
                                        onClick = {
                                            if (activeIdx > 0) {
                                                val mutable = selectedKeys.toMutableList()
                                                val tmp = mutable[activeIdx - 1]
                                                mutable[activeIdx - 1] = mutable[activeIdx]
                                                mutable[activeIdx] = tmp
                                                onUpdate(config.copy(cafeteriaPriorityKeys = mutable))
                                            }
                                        },
                                        enabled = activeIdx > 0
                                    ) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "بالا") }
                                    IconButton(
                                        onClick = {
                                            if (activeIdx < selectedKeys.lastIndex) {
                                                val mutable = selectedKeys.toMutableList()
                                                val tmp = mutable[activeIdx + 1]
                                                mutable[activeIdx + 1] = mutable[activeIdx]
                                                mutable[activeIdx] = tmp
                                                onUpdate(config.copy(cafeteriaPriorityKeys = mutable))
                                            }
                                        },
                                        enabled = activeIdx < selectedKeys.lastIndex
                                    ) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "پایین") }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اولویت اختیاری و قفل ایمنی قیمت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = keywordInput,
                            onValueChange = { keywordInput = it },
                            label = { Text("کلمه کلیدی محبوب (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val kw = keywordInput.trim()
                            if (kw.isNotEmpty() && kw !in config.itemKeywordPriority) {
                                onUpdate(config.copy(itemKeywordPriority = config.itemKeywordPriority + kw))
                                keywordInput = ""
                            }
                        }) { Text("افزودن") }
                    }
                    if (config.itemKeywordPriority.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            config.itemKeywordPriority.forEach { kw ->
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdate(config.copy(itemKeywordPriority = config.itemKeywordPriority - kw)) },
                                    label = { Text("$kw ×") }
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = blockedInput,
                            onValueChange = { blockedInput = it },
                            label = { Text("کلمه ممنوعه (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val kw = blockedInput.trim()
                            if (kw.isNotEmpty() && kw !in config.blockedKeywords) {
                                onUpdate(config.copy(blockedKeywords = config.blockedKeywords + kw))
                                blockedInput = ""
                            }
                        }) { Text("افزودن") }
                    }
                    if (config.blockedKeywords.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            config.blockedKeywords.forEach { kw ->
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdate(config.copy(blockedKeywords = config.blockedKeywords - kw)) },
                                    label = { Text("× $kw") }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = maxPriceInput,
                        onValueChange = {
                            maxPriceInput = it
                            it.toLongOrNull()?.let { v -> if (v > 0L) onUpdate(config.copy(maxPriceToman = v)) }
                        },
                        label = { Text("سقف قیمت هر روز صبحانه (تومان)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = minCreditInput,
                        onValueChange = {
                            minCreditInput = it
                            val parsed = if (it.isBlank()) Long.MIN_VALUE else it.toLongOrNull()
                            if (parsed != null) onUpdate(config.copy(minRemainingCreditToman = parsed))
                        },
                        label = { Text("حداقل اعتبار باقی‌مانده بعد از رزرو (تومان، خالی = بدون قفل)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAutoCheckWindowDialog(
    onDismiss: () -> Unit,
    onAdd: (AutoCheckWindow) -> Unit
) {
    var selectedDay by remember { mutableIntStateOf(4) } // چهارشنبه
    var startHour by remember { mutableIntStateOf(10) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(17) }
    var endMinute by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن بازه زمانی پایش خودکار") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("روز هفته:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JalaliCalendar.FULL_WEEKDAYS_FA.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedDay == idx,
                            onClick = { selectedDay = idx },
                            label = { Text(label) }
                        )
                    }
                }
                HorizontalDivider()
                TimeSteppingRow(
                    label = "از ساعت:",
                    hour = startHour,
                    minute = startMinute,
                    onChange = { h, m -> startHour = h; startMinute = m; errorMsg = null }
                )
                TimeSteppingRow(
                    label = "تا ساعت:",
                    hour = endHour,
                    minute = endMinute,
                    onChange = { h, m -> endHour = h; endMinute = m; errorMsg = null }
                )
                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val startTotal = startHour * 60 + startMinute
                    val endTotal = endHour * 60 + endMinute
                    if (endTotal <= startTotal) {
                        errorMsg = "ساعت پایان باید بعد از ساعت شروع باشد."
                        return@Button
                    }
                    onAdd(
                        AutoCheckWindow(
                            id = UUID.randomUUID().toString(),
                            dayIndex = selectedDay,
                            startHour = startHour,
                            startMinute = startMinute,
                            endHour = endHour,
                            endMinute = endMinute,
                            enabled = true
                        )
                    )
                }
            ) { Text("ثبت بازه") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun TimeSteppingRow(
    label: String,
    hour: Int,
    minute: Int,
    onChange: (Int, Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = JalaliCalendar.toPersianDigits(String.format("%02d:%02d", hour, minute)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = { onChange((hour - 1).coerceAtLeast(0), minute) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
            ) { Text("-۱ ساعت", style = MaterialTheme.typography.labelSmall) }
            OutlinedButton(
                onClick = { onChange((hour + 1).coerceAtMost(23), minute) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
            ) { Text("+۱ ساعت", style = MaterialTheme.typography.labelSmall) }
            OutlinedButton(
                onClick = {
                    val total = (hour * 60 + minute - 15).coerceAtLeast(0)
                    onChange(total / 60, total % 60)
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
            ) { Text("-۱۵د", style = MaterialTheme.typography.labelSmall) }
            OutlinedButton(
                onClick = {
                    val total = (hour * 60 + minute + 15).coerceAtMost(23 * 60 + 45)
                    onChange(total / 60, total % 60)
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
            ) { Text("+۱۵د", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SportRuleEditorDialog(
    initialRule: SportAutoReserveRule?,
    cafeterias: List<CafeteriaSummary>,
    allFoods: List<ir.aut.foodnotifier.data.model.FoodItem>,
    onDismiss: () -> Unit,
    onSave: (SportAutoReserveRule) -> Unit
) {
    val sportFacilities = remember(cafeterias) {
        cafeterias.filter { it.facilityType != FacilityType.FOOD.name }
    }
    var selectedFacKey by remember {
        mutableStateOf(
            initialRule?.facilityCompositeKey ?: sportFacilities.firstOrNull()?.compositeKey.orEmpty()
        )
    }
    var selectedDays by remember {
        mutableStateOf(initialRule?.allowedDayIndices ?: setOf(3))
    }
    var sessionPriority by remember {
        mutableStateOf(initialRule?.sessionPriority ?: emptyList())
    }
    var customSession by remember { mutableStateOf("") }
    var allowAny by remember { mutableStateOf(initialRule?.allowAnySessionIfUnlisted ?: false) }
    var maxPriceText by remember {
        mutableStateOf((initialRule?.maxPriceToman ?: 500_000L).toString())
    }

    val discoveredSessions = remember(selectedFacKey, allFoods) {
        allFoods.filter {
            it.facilityType != FacilityType.FOOD &&
                "${it.personGroupId}_${it.cafeteriaId}" == selectedFacKey
        }.map { AutoReservePlanner.normalizedSessionLabel(it) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialRule == null) "افزودن قانون باشگاه / استخر" else "ویرایش قانون ورزشی",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sportFacilities.isEmpty()) {
                    Text(
                        text = "هنوز هیچ سالن ورزشی یا استخری برای اکانت شما همگام‌سازی نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text("مجموعه ورزشی:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sportFacilities.forEach { fac ->
                            FilterChip(
                                selected = selectedFacKey == fac.compositeKey,
                                onClick = { selectedFacKey = fac.compositeKey },
                                label = { Text(fac.name) }
                            )
                        }
                    }

                    Text("روزهای هفته:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JalaliCalendar.FULL_WEEKDAYS_FA.forEachIndexed { idx, label ->
                            val sel = idx in selectedDays
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    selectedDays = if (sel) selectedDays - idx else selectedDays + idx
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (discoveredSessions.isNotEmpty()) {
                        Text(
                            text = "سانس‌های موجود در برنامه (لمس برای افزودن به اولویت):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            discoveredSessions.forEach { sess ->
                                val already = sess in sessionPriority
                                FilterChip(
                                    selected = already,
                                    onClick = {
                                        sessionPriority = if (already) {
                                            sessionPriority - sess
                                        } else {
                                            sessionPriority + sess
                                        }
                                    },
                                    label = { Text(sess) }
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customSession,
                            onValueChange = { customSession = it },
                            label = { Text("یا متن/ساعت سانس (مثلاً 15:00)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val s = customSession.trim()
                                if (s.isNotEmpty() && s !in sessionPriority) {
                                    sessionPriority = sessionPriority + s
                                    customSession = ""
                                }
                            }
                        ) { Icon(Icons.Default.Add, contentDescription = "افزودن سانس") }
                    }

                    if (sessionPriority.isNotEmpty()) {
                        sessionPriority.forEachIndexed { idx, sess ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${JalaliCalendar.toPersianDigits((idx + 1).toString())}. $sess",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val l = sessionPriority.toMutableList()
                                            val t = l[idx - 1]; l[idx - 1] = l[idx]; l[idx] = t
                                            sessionPriority = l
                                        }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "بالا") }
                                IconButton(
                                    onClick = { sessionPriority = sessionPriority - sess }
                                ) { Icon(Icons.Default.Close, contentDescription = "حذف") }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowAny, onCheckedChange = { allowAny = it })
                        Text(
                            text = "اگر هیچ‌کدام از سانس‌های بالا باز نبود، اولین سانس آزاد رزرو شود",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = { maxPriceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("حداکثر قیمت مجاز (تومان)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val chosenFac = sportFacilities.find { it.compositeKey == selectedFacKey }
            Button(
                onClick = {
                    if (chosenFac != null && selectedDays.isNotEmpty()) {
                        onSave(
                            SportAutoReserveRule(
                                id = initialRule?.id ?: UUID.randomUUID().toString(),
                                facilityCompositeKey = chosenFac.compositeKey,
                                facilityName = chosenFac.name,
                                facilityType = runCatching { FacilityType.valueOf(chosenFac.facilityType) }
                                    .getOrDefault(FacilityType.GYM),
                                allowedDayIndices = selectedDays,
                                sessionPriority = sessionPriority,
                                allowAnySessionIfUnlisted = allowAny,
                                maxPriceToman = maxPriceText.toLongOrNull() ?: 500_000L,
                                enabled = initialRule?.enabled ?: true
                            )
                        )
                    }
                },
                enabled = chosenFac != null && selectedDays.isNotEmpty()
            ) {
                Text("ذخیره قانون")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun CafeteriaStatusCard(cafeteria: CafeteriaSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cafeteria.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (!cafeteria.lastError.isNullOrBlank()) {
                    Text(
                        text = "خطا: ${cafeteria.lastError}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (cafeteria.nextWeekStartJalali.isNotBlank()) {
                    Text(
                        text = "هفته ${JalaliCalendar.toPersianDigits(cafeteria.nextWeekStartJalali)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (!cafeteria.lastError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "خطا",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else if (cafeteria.hasNextWeekMenu) {
                Surface(
                    color = Color(0xFF1B8A5A).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF146C46),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "منتشر شده",
                            color = Color(0xFF146C46),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "در انتظار",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}
