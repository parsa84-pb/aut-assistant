package ir.aut.foodnotifier.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.ManualEvent
import ir.aut.foodnotifier.ui.FoodFilterMode
import ir.aut.foodnotifier.ui.MainUiState
import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.JalaliDate

private data class CalendarCategoryPalette(
    val foodReserved: Color,
    val foodAvailable: Color,
    val poolReserved: Color,
    val poolAvailable: Color,
    val gymReserved: Color,
    val gymAvailable: Color,
    val coursesDeadline: Color,
    val manualEvent: Color,
    val foodAccentText: Color,
    val coursesAccentText: Color,
    val pdfBadgeBg: Color,
    val pdfBadgeFg: Color,
    val announcementBadgeBg: Color,
    val announcementBadgeFg: Color,
    val manualAccentText: Color
)

@Composable
private fun rememberCalendarPalette(): CalendarCategoryPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            CalendarCategoryPalette(
                foodReserved = Color(0xFF2EE58B),
                foodAvailable = Color(0xFFFFB020),
                poolReserved = Color(0xFF00D4C8),
                poolAvailable = Color(0xFF8BE9FD),
                gymReserved = Color(0xFFC084FC),
                gymAvailable = Color(0xFFF5A3FF),
                coursesDeadline = Color(0xFF5CA8FF),
                manualEvent = Color(0xFFFF5C8A),
                foodAccentText = Color(0xFF6EE7B7),
                coursesAccentText = Color(0xFF93C5FD),
                pdfBadgeBg = Color(0xFFC084FC).copy(alpha = 0.20f),
                pdfBadgeFg = Color(0xFFE9D5FF),
                announcementBadgeBg = Color(0xFF2DD4BF).copy(alpha = 0.20f),
                announcementBadgeFg = Color(0xFF99F6E4),
                manualAccentText = Color(0xFFF9A8D4)
            )
        } else {
            CalendarCategoryPalette(
                foodReserved = Color(0xFF15803D),
                foodAvailable = Color(0xFFEA580C),
                poolReserved = Color(0xFF00796B),
                poolAvailable = Color(0xFF00ACC1),
                gymReserved = Color(0xFF7B1FA2),
                gymAvailable = Color(0xFFAB47BC),
                coursesDeadline = Color(0xFF1565C0),
                manualEvent = Color(0xFFD81B60),
                foodAccentText = Color(0xFF146C46),
                coursesAccentText = Color(0xFF1565C0),
                pdfBadgeBg = Color(0xFF7B1FA2).copy(alpha = 0.14f),
                pdfBadgeFg = Color(0xFF6A1B9A),
                announcementBadgeBg = Color(0xFF00897B).copy(alpha = 0.14f),
                announcementBadgeFg = Color(0xFF00695C),
                manualAccentText = Color(0xFFAD1457)
            )
        }
    }
}

@Composable
fun CalendarScreen(
    state: MainUiState,
    onSelectDate: (JalaliDate) -> Unit,
    onChangeMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSetFilterMode: (FoodFilterMode) -> Unit,
    onRefresh: () -> Unit,
    onOpenCreditTopUp: () -> Unit,
    onToggleReservation: (FoodItem, Boolean) -> Unit,
    onAddManualEvent: (title: String, jalaliDate: String, timeText: String, description: String) -> Unit,
    onUpdateManualEvent: (id: Long, title: String, jalaliDate: String, timeText: String, description: String) -> Unit,
    onDeleteManualEvent: (Long) -> Unit
) {
    val palette = rememberCalendarPalette()
    var showAddEventDialog by rememberSaveable { mutableStateOf(false) }
    var editingManualEvent by remember { mutableStateOf<ManualEvent?>(null) }
    var pendingReserveAction by remember { mutableStateOf<Pair<FoodItem, Boolean>?>(null) }

    val visibleFoods = remember(state.allFoods, state.excludedFacilityKeys) {
        state.allFoods.filter { item ->
            val compositeKey = "${item.personGroupId}_${item.cafeteriaId}"
            item.isReserved || (
                compositeKey !in state.excludedFacilityKeys &&
                    item.cafeteriaId.toString() !in state.excludedFacilityKeys
                )
        }
    }

    val selectedDateStr = state.selectedDate.formatSlashAscii()
    val foodReservedDates = remember(visibleFoods) {
        visibleFoods.filter { it.facilityType == FacilityType.FOOD && it.isReserved }.map { it.jalaliDate }.toSet()
    }
    val foodAvailableDates = remember(visibleFoods) {
        visibleFoods.filter { it.facilityType == FacilityType.FOOD && it.isEnabled && !it.isReserved }.map { it.jalaliDate }.toSet()
    }
    val poolReservedDates = remember(visibleFoods) {
        visibleFoods.filter { it.facilityType == FacilityType.POOL && it.isReserved }.map { it.jalaliDate }.toSet()
    }
    val poolAvailableDates = remember(visibleFoods) {
        visibleFoods.filter { it.facilityType == FacilityType.POOL && it.isEnabled && !it.isReserved }.map { it.jalaliDate }.toSet()
    }
    val gymReservedDates = remember(visibleFoods) {
        visibleFoods.filter { it.facilityType == FacilityType.GYM && it.isReserved }.map { it.jalaliDate }.toSet()
    }
    val gymAvailableDates = remember(visibleFoods) {
        visibleFoods.filter { it.facilityType == FacilityType.GYM && it.isEnabled && !it.isReserved }.map { it.jalaliDate }.toSet()
    }
    val deadlineDates = remember(state.courseDeadlines) {
        state.courseDeadlines.map { it.jalaliDate }.toSet()
    }
    val manualEventDates = remember(state.manualEvents) {
        state.manualEvents.map { it.jalaliDate }.toSet()
    }

    val dayFoods = remember(visibleFoods, selectedDateStr, state.filterMode) {
        if (state.filterMode == FoodFilterMode.DEADLINES_ONLY) {
            emptyList()
        } else {
            visibleFoods
                .filter { it.jalaliDate == selectedDateStr }
                .filter { item ->
                    when (state.filterMode) {
                        FoodFilterMode.ALL -> true
                        FoodFilterMode.RESERVED_ONLY -> item.isReserved
                        FoodFilterMode.RESERVABLE_ONLY -> item.isEnabled
                        FoodFilterMode.SPORTS_ONLY -> item.facilityType == FacilityType.POOL || item.facilityType == FacilityType.GYM
                        FoodFilterMode.DEADLINES_ONLY -> false
                    }
                }
        }
    }

    val dayDeadlines = remember(state.courseDeadlines, selectedDateStr, state.filterMode) {
        if (state.filterMode == FoodFilterMode.ALL || state.filterMode == FoodFilterMode.DEADLINES_ONLY) {
            state.courseDeadlines.filter { it.jalaliDate == selectedDateStr }
        } else {
            emptyList()
        }
    }

    val dayManualEvents = remember(state.manualEvents, selectedDateStr, state.filterMode) {
        if (state.filterMode == FoodFilterMode.ALL || state.filterMode == FoodFilterMode.DEADLINES_ONLY) {
            state.manualEvents.filter { it.jalaliDate == selectedDateStr }
        } else {
            emptyList()
        }
    }

    val upcomingDeadlines = remember(state.courseDeadlines, state.todayJalali) {
        val todayStr = state.todayJalali.formatSlashAscii()
        state.courseDeadlines.filter { it.jalaliDate >= todayStr }
    }

    val dayReservedFoods = remember(visibleFoods, selectedDateStr) {
        visibleFoods.filter { it.jalaliDate == selectedDateStr && it.isReserved }
    }

    val groupedByCafeteria = remember(dayFoods) {
        dayFoods.groupBy { it.cafeteriaName }
    }

    val persistedErrors = remember(state.cafeterias, state.excludedFacilityKeys) {
        state.cafeterias
            .filter {
                it.compositeKey !in state.excludedFacilityKeys &&
                    it.id.toString() !in state.excludedFacilityKeys &&
                    !it.lastError.isNullOrBlank()
            }
            .joinToString("\n") { "• خطا در ${it.name}: ${it.lastError}" }
    }
    val combinedError = state.errorMessage?.takeIf { it.isNotBlank() }
        ?: persistedErrors.takeIf { it.isNotBlank() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp
        val renderDetailsList: LazyListScope.() -> Unit = {
            item {
                SelectedDayHeader(
                    selectedDate = state.selectedDate,
                    reservedFoods = dayReservedFoods,
                    filterMode = state.filterMode,
                    palette = palette,
                    onSetFilterMode = onSetFilterMode
                )
            }

            if (dayManualEvents.isNotEmpty()) {
                item {
                    ManualEventsDayCard(
                        events = dayManualEvents,
                        palette = palette,
                        onEditEvent = { editingManualEvent = it },
                        onDeleteEvent = onDeleteManualEvent
                    )
                }
            }

            if (dayDeadlines.isNotEmpty()) {
                item {
                    CourseDeadlinesDayCard(deadlines = dayDeadlines, palette = palette)
                }
            }

            if (groupedByCafeteria.isEmpty() && dayDeadlines.isEmpty() && dayManualEvents.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = if (state.filterMode == FoodFilterMode.DEADLINES_ONLY) {
                                "برای این روز ددلاین یا رویداد شخصی ثبت نشده است."
                            } else {
                                "برای این روز برنامه غذایی، ددلاین یا رویدادی ثبت نشده است."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else if (groupedByCafeteria.isNotEmpty()) {
                items(
                    items = groupedByCafeteria.entries.toList(),
                    key = { it.key }
                ) { (cafeteriaName, foods) ->
                    CafeteriaDayMenuCard(
                        cafeteriaName = cafeteriaName,
                        foods = foods,
                        palette = palette,
                        isLoading = state.isLoading,
                        onRequestToggleReservation = { food, targetReserved ->
                            pendingReserveAction = food to targetReserved
                        }
                    )
                }
            }

            if (upcomingDeadlines.isNotEmpty()) {
                item {
                    UpcomingDeadlinesSummaryCard(
                        deadlines = upcomingDeadlines,
                        palette = palette,
                        onSelectDeadlineDate = { dateStr ->
                            JalaliCalendar.parseSlash(dateStr)?.let(onSelectDate)
                        }
                    )
                }
            }
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .width(410.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileHeaderCard(
                        fullName = state.userFullName,
                        credit = state.userCredit,
                        genderLabel = state.gender.labelFa,
                        isLoading = state.isLoading,
                        onRefresh = onRefresh,
                        onOpenCreditTopUp = onOpenCreditTopUp
                    )
                    if (state.isLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (!state.infoMessage.isNullOrBlank()) {
                        BannerMessage(
                            text = state.infoMessage,
                            isError = false
                        )
                    }
                    if (!combinedError.isNullOrBlank()) {
                        BannerMessage(
                            text = combinedError,
                            isError = true
                        )
                    }
                    JalaliMonthCalendarCard(
                        year = state.displayedYear,
                        month = state.displayedMonth,
                        today = state.todayJalali,
                        selectedDate = state.selectedDate,
                        palette = palette,
                        foodReservedDates = foodReservedDates,
                        foodAvailableDates = foodAvailableDates,
                        poolReservedDates = poolReservedDates,
                        poolAvailableDates = poolAvailableDates,
                        gymReservedDates = gymReservedDates,
                        gymAvailableDates = gymAvailableDates,
                        deadlineDates = deadlineDates,
                        manualEventDates = manualEventDates,
                        onSelectDate = onSelectDate,
                        onChangeMonth = onChangeMonth,
                        onJumpToToday = onJumpToToday
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(start = 10.dp, end = 16.dp, top = 14.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    renderDetailsList()
                }
            }
        } else {
            val hPad = ((maxWidth - 580.dp) / 2f).coerceAtLeast(14.dp)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = hPad, end = hPad, top = 14.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ProfileHeaderCard(
                        fullName = state.userFullName,
                        credit = state.userCredit,
                        genderLabel = state.gender.labelFa,
                        isLoading = state.isLoading,
                        onRefresh = onRefresh,
                        onOpenCreditTopUp = onOpenCreditTopUp
                    )
                }

                if (state.isLoading) {
                    item {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                if (!state.infoMessage.isNullOrBlank()) {
                    item {
                        BannerMessage(
                            text = state.infoMessage,
                            isError = false
                        )
                    }
                }
                if (!combinedError.isNullOrBlank()) {
                    item {
                        BannerMessage(
                            text = combinedError,
                            isError = true
                        )
                    }
                }

                item {
                    JalaliMonthCalendarCard(
                        year = state.displayedYear,
                        month = state.displayedMonth,
                        today = state.todayJalali,
                        selectedDate = state.selectedDate,
                        palette = palette,
                        foodReservedDates = foodReservedDates,
                        foodAvailableDates = foodAvailableDates,
                        poolReservedDates = poolReservedDates,
                        poolAvailableDates = poolAvailableDates,
                        gymReservedDates = gymReservedDates,
                        gymAvailableDates = gymAvailableDates,
                        deadlineDates = deadlineDates,
                        manualEventDates = manualEventDates,
                        onSelectDate = onSelectDate,
                        onChangeMonth = onChangeMonth,
                        onJumpToToday = onJumpToToday
                    )
                }

                renderDetailsList()
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddEventDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("رویداد دستی") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showAddEventDialog || editingManualEvent != null) {
        val currentEdit = editingManualEvent
        ManualEventDialog(
            initialDate = state.selectedDate,
            today = state.todayJalali,
            existingEvent = currentEdit,
            onDismiss = {
                showAddEventDialog = false
                editingManualEvent = null
            },
            onSave = { title, dateStr, timeText, desc ->
                if (currentEdit != null) {
                    onUpdateManualEvent(currentEdit.id, title, dateStr, timeText, desc)
                    editingManualEvent = null
                } else {
                    onAddManualEvent(title, dateStr, timeText, desc)
                    showAddEventDialog = false
                }
            }
        )
    }

    pendingReserveAction?.let { (item, targetReserved) ->
        ConfirmReserveDialog(
            item = item,
            targetReserved = targetReserved,
            onDismiss = { pendingReserveAction = null },
            onConfirm = {
                pendingReserveAction = null
                onToggleReservation(item, targetReserved)
            }
        )
    }
}

@Composable
private fun ProfileHeaderCard(
    fullName: String,
    credit: String,
    genderLabel: String,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenCreditTopUp: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fullName.ifBlank { "دانشجوی دانشگاه امیرکبیر" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (credit.isNotBlank()) {
                        append("اعتبار: ")
                        append(JalaliCalendar.toPersianDigits(credit))
                        append(" · ")
                    }
                    append(genderLabel)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCreditTopUp,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("افزایش اعتبار", style = MaterialTheme.typography.labelMedium)
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "به‌روزرسانی",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerMessage(text: String, isError: Boolean) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JalaliMonthCalendarCard(
    year: Int,
    month: Int,
    today: JalaliDate,
    selectedDate: JalaliDate,
    palette: CalendarCategoryPalette,
    foodReservedDates: Set<String>,
    foodAvailableDates: Set<String>,
    poolReservedDates: Set<String>,
    poolAvailableDates: Set<String>,
    gymReservedDates: Set<String>,
    gymAvailableDates: Set<String>,
    deadlineDates: Set<String>,
    manualEventDates: Set<String>,
    onSelectDate: (JalaliDate) -> Unit,
    onChangeMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit
) {
    val firstDayGregorian = remember(year, month) { JalaliCalendar.toGregorian(year, month, 1) }
    val leadingBlanks = remember(firstDayGregorian) {
        JalaliCalendar.dayOfWeekIndexSaturdayStart(firstDayGregorian.dayOfWeek)
    }
    val daysInMonth = remember(year, month) { JalaliCalendar.monthLength(year, month) }
    val weekHeaders = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    Card(
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onChangeMonth(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
                    }
                    Text(
                        text = "${JalaliCalendar.monthName(month)} ${JalaliCalendar.toPersianDigits(year.toString())}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onChangeMonth(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
                    }
                }

                AssistChip(
                    onClick = onJumpToToday,
                    label = { Text("امروز") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders.forEach { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val totalCells = leadingBlanks + daysInMonth
            val rows = (totalCells + 6) / 7
            for (rowIndex in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (colIndex in 0 until 7) {
                        val cellIndex = rowIndex * 7 + colIndex
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).height(46.dp))
                        } else {
                            val cellDate = JalaliDate(year, month, dayNumber)
                            val key = cellDate.formatSlashAscii()
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today
                            val hasFoodReserved = key in foodReservedDates
                            val hasFoodAvailable = key in foodAvailableDates
                            val hasPoolReserved = key in poolReservedDates
                            val hasPoolAvailable = key in poolAvailableDates
                            val hasGymReserved = key in gymReservedDates
                            val hasGymAvailable = key in gymAvailableDates
                            val hasDeadline = key in deadlineDates
                            val hasManual = key in manualEventDates
                            val anyReserved = hasFoodReserved || hasPoolReserved || hasGymReserved

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                anyReserved -> palette.foodReserved.copy(alpha = 0.16f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(
                                                    1.5.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { onSelectDate(cellDate) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = JalaliCalendar.toPersianDigits(dayNumber.toString()),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        val dayDotColors = buildList {
                                            if (hasFoodReserved) add(palette.foodReserved)
                                            if (hasFoodAvailable) add(palette.foodAvailable)
                                            if (hasPoolReserved) add(palette.poolReserved)
                                            if (hasPoolAvailable) add(palette.poolAvailable)
                                            if (hasGymReserved) add(palette.gymReserved)
                                            if (hasGymAvailable) add(palette.gymAvailable)
                                            if (hasDeadline) add(palette.coursesDeadline)
                                            if (hasManual) add(palette.manualEvent)
                                        }
                                        if (dayDotColors.isNotEmpty()) {
                                            val dotModifier = if (isSelected) {
                                                Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF101318).copy(alpha = 0.65f))
                                                    .padding(horizontal = 3.dp, vertical = 1.5.dp)
                                            } else {
                                                Modifier
                                            }
                                            Row(
                                                modifier = dotModifier,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                dayDotColors.take(6).forEach { dotColor ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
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
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LegendDot(color = palette.foodReserved, label = "غذای رزرو")
                LegendDot(color = palette.foodAvailable, label = "غذای باز")
                LegendDot(color = palette.poolReserved, label = "استخر رزرو")
                LegendDot(color = palette.poolAvailable, label = "استخر باز")
                LegendDot(color = palette.gymReserved, label = "باشگاه رزرو")
                LegendDot(color = palette.gymAvailable, label = "باشگاه باز")
                LegendDot(color = palette.coursesDeadline, label = "کورسز")
                LegendDot(color = palette.manualEvent, label = "شخصی")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SelectedDayHeader(
    selectedDate: JalaliDate,
    reservedFoods: List<FoodItem>,
    filterMode: FoodFilterMode,
    palette: CalendarCategoryPalette,
    onSetFilterMode: (FoodFilterMode) -> Unit
) {
    val gDate = remember(selectedDate) { JalaliCalendar.toGregorian(selectedDate) }
    val dayName = JalaliCalendar.dayOfWeekNameFa(gDate.dayOfWeek)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "$dayName ${selectedDate.formatSlashPersian()}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (reservedFoods.isNotEmpty()) {
            Surface(
                color = palette.foodReserved.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = palette.foodReserved,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "رزرو شما در این روز:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.foodAccentText
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    reservedFoods.forEach { food ->
                        Text(
                            text = "• ${food.mealName}: ${food.name} (${food.cafeteriaName}) — ${food.priceFormatted}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(FoodFilterMode.entries) { mode ->
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { onSetFilterMode(mode) },
                    label = { Text(mode.labelFa, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun CourseDeadlinesDayCard(
    deadlines: List<CourseDeadline>,
    palette: CalendarCategoryPalette
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.coursesDeadline.copy(alpha = 0.11f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                    contentDescription = null,
                    tint = palette.coursesDeadline,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ددلاین‌های کورسز در این روز",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.coursesAccentText
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            deadlines.forEachIndexed { idx, d ->
                if (idx > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
                DeadlineRow(d, palette)
            }
        }
    }
}

@Composable
private fun DeadlineRow(deadline: CourseDeadline, palette: CalendarCategoryPalette) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = deadline.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))

            val (srcBg, srcFg) = when (deadline.source) {
                DeadlineSource.CALENDAR -> palette.coursesDeadline.copy(alpha = 0.18f) to palette.coursesAccentText
                DeadlineSource.FILE_PDF -> palette.pdfBadgeBg to palette.pdfBadgeFg
                DeadlineSource.ANNOUNCEMENT -> palette.announcementBadgeBg to palette.announcementBadgeFg
            }
            Surface(color = srcBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = deadline.source.labelFa,
                    color = srcFg,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Text(
            text = buildString {
                append(deadline.courseName)
                if (deadline.timeText.isNotBlank()) {
                    append(" · مهلت: ")
                    append(JalaliCalendar.toPersianDigits(deadline.timeText))
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (deadline.isSubmitted != null) {
            val (subText, subBg, subFg) = if (deadline.isSubmitted) {
                Triple("تحویل داده شده", palette.foodReserved.copy(alpha = 0.18f), palette.foodAccentText)
            } else {
                Triple("ارسال نشده", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
            }
            Surface(color = subBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = subText,
                    color = subFg,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (deadline.source != DeadlineSource.CALENDAR && deadline.snippet.isNotBlank()) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = JalaliCalendar.toPersianDigits(deadline.snippet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UpcomingDeadlinesSummaryCard(
    deadlines: List<CourseDeadline>,
    palette: CalendarCategoryPalette,
    onSelectDeadlineDate: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "همه ددلاین‌های پیشِ‌رو (${JalaliCalendar.toPersianDigits(deadlines.size.toString())})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            deadlines.forEachIndexed { idx, d ->
                if (idx > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectDeadlineDate(d.jalaliDate) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${d.title} (${d.source.labelFa})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = d.courseName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = JalaliCalendar.toPersianDigits(d.jalaliDate),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.coursesAccentText
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualEventsDayCard(
    events: List<ManualEvent>,
    palette: CalendarCategoryPalette,
    onEditEvent: (ManualEvent) -> Unit,
    onDeleteEvent: (Long) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.manualEvent.copy(alpha = 0.11f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EventNote,
                    contentDescription = null,
                    tint = palette.manualEvent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "رویدادهای شخصی این روز",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.manualAccentText
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            events.forEachIndexed { idx, ev ->
                if (idx > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ev.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val sub = listOfNotNull(
                            ev.timeText.takeIf { it.isNotBlank() }?.let { "ساعت ${JalaliCalendar.toPersianDigits(it)}" },
                            ev.description.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onEditEvent(ev) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "ویرایش رویداد",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDeleteEvent(ev.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف رویداد",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualEventDialog(
    initialDate: JalaliDate,
    today: JalaliDate,
    existingEvent: ManualEvent?,
    onDismiss: () -> Unit,
    onSave: (title: String, jalaliDate: String, timeText: String, description: String) -> Unit
) {
    val isEditing = existingEvent != null
    var title by remember(existingEvent) { mutableStateOf(existingEvent?.title.orEmpty()) }
    var dateText by remember(existingEvent, initialDate) {
        mutableStateOf(existingEvent?.jalaliDate ?: initialDate.formatSlashAscii())
    }
    var timeText by remember(existingEvent) { mutableStateOf(existingEvent?.timeText.orEmpty()) }
    var description by remember(existingEvent) { mutableStateOf(existingEvent?.description.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val parsedDate = remember(dateText) { JalaliCalendar.parseSlash(dateText) }
    val normalizedTime = remember(timeText) { JalaliCalendar.normalizeOptionalTime(timeText) }

    val initialPickerDate = remember(existingEvent, initialDate) {
        existingEvent?.jalaliDate?.let { JalaliCalendar.parseSlash(it) } ?: initialDate
    }
    var pickerYear by remember(initialPickerDate) { mutableIntStateOf(initialPickerDate.year) }
    var pickerMonth by remember(initialPickerDate) { mutableIntStateOf(initialPickerDate.month) }

    val initialPickerTime = remember(existingEvent) {
        val norm = JalaliCalendar.normalizeOptionalTime(existingEvent?.timeText.orEmpty())
        if (!norm.isNullOrEmpty()) {
            val parts = norm.split(":")
            parts[0].toInt() to parts[1].toInt()
        } else {
            12 to 0
        }
    }
    var pickerHour by remember(initialPickerTime) { mutableIntStateOf(initialPickerTime.first) }
    var pickerMinute by remember(initialPickerTime) { mutableIntStateOf(initialPickerTime.second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "ویرایش رویداد شخصی" else "افزودن رویداد دستی به تقویم")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان رویداد / ددلاین") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { next ->
                        dateText = next
                        JalaliCalendar.parseSlash(next)?.let { valid ->
                            pickerYear = valid.year
                            pickerMonth = valid.month
                        }
                    },
                    label = { Text("تاریخ شمسی (مثلاً 1405/09/10)") },
                    isError = parsedDate == null,
                    supportingText = if (parsedDate == null) {
                        { Text("تاریخ معتبر شمسی وارد کنید (مثلاً 1405/09/10)") }
                    } else null,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                parsedDate?.let { valid ->
                                    pickerYear = valid.year
                                    pickerMonth = valid.month
                                }
                                showDatePicker = !showDatePicker
                                if (showDatePicker) showTimePicker = false
                            }
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "انتخاب تاریخ از تقویم")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (showDatePicker) {
                    InlineJalaliDatePickerCard(
                        year = pickerYear,
                        month = pickerMonth,
                        selectedDate = parsedDate,
                        today = today,
                        onChangeMonth = { delta ->
                            val (ny, nm) = JalaliCalendar.shiftMonth(pickerYear, pickerMonth, delta)
                            pickerYear = ny
                            pickerMonth = nm
                        },
                        onJumpToday = {
                            pickerYear = today.year
                            pickerMonth = today.month
                            dateText = today.formatSlashAscii()
                            showDatePicker = false
                        },
                        onSelectDate = { picked ->
                            dateText = picked.formatSlashAscii()
                            showDatePicker = false
                        }
                    )
                }

                OutlinedTextField(
                    value = timeText,
                    onValueChange = { next ->
                        timeText = next
                        val norm = JalaliCalendar.normalizeOptionalTime(next)
                        if (!norm.isNullOrEmpty()) {
                            val parts = norm.split(":")
                            pickerHour = parts[0].toInt()
                            pickerMinute = parts[1].toInt()
                        }
                    },
                    label = { Text("ساعت (اختیاری، مثلاً 14:00)") },
                    isError = normalizedTime == null,
                    supportingText = if (normalizedTime == null) {
                        { Text("فرمت ساعت باید مانند 14:00 باشد") }
                    } else null,
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (timeText.isNotEmpty()) {
                                IconButton(onClick = { timeText = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "حذف ساعت")
                                }
                            }
                            IconButton(
                                onClick = {
                                    val norm = JalaliCalendar.normalizeOptionalTime(timeText)
                                    if (!norm.isNullOrEmpty()) {
                                        val parts = norm.split(":")
                                        pickerHour = parts[0].toInt()
                                        pickerMinute = parts[1].toInt()
                                    }
                                    showTimePicker = !showTimePicker
                                    if (showTimePicker) showDatePicker = false
                                }
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = "انتخاب ساعت")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (showTimePicker) {
                    InlineTimePickerCard(
                        hour = pickerHour,
                        minute = pickerMinute,
                        onUpdateTime = { h, m ->
                            pickerHour = h
                            pickerMinute = m
                            timeText = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
                        },
                        onClearTime = {
                            timeText = ""
                            showTimePicker = false
                        },
                        onDone = { showTimePicker = false }
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات (اختیاری)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeDate = parsedDate ?: return@Button
                    val safeTime = normalizedTime ?: return@Button
                    onSave(title.trim(), safeDate.formatSlashAscii(), safeTime, description.trim())
                },
                enabled = title.isNotBlank() && parsedDate != null && normalizedTime != null
            ) {
                Text(if (isEditing) "ثبت تغییرات" else "ذخیره")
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
private fun InlineJalaliDatePickerCard(
    year: Int,
    month: Int,
    selectedDate: JalaliDate?,
    today: JalaliDate,
    onChangeMonth: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (JalaliDate) -> Unit
) {
    val firstDayGregorian = remember(year, month) { JalaliCalendar.toGregorian(year, month, 1) }
    val leadingBlanks = remember(firstDayGregorian) {
        JalaliCalendar.dayOfWeekIndexSaturdayStart(firstDayGregorian.dayOfWeek)
    }
    val daysInMonth = remember(year, month) { JalaliCalendar.monthLength(year, month) }
    val weekHeaders = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onChangeMonth(-1) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
                    }
                    Text(
                        text = "${JalaliCalendar.monthName(month)} ${JalaliCalendar.toPersianDigits(year.toString())}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onChangeMonth(1) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
                    }
                }
                AssistChip(
                    onClick = onJumpToday,
                    label = { Text("امروز", style = MaterialTheme.typography.labelSmall) }
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders.forEach { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val totalCells = leadingBlanks + daysInMonth
            val rows = (totalCells + 6) / 7
            for (rowIndex in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (colIndex in 0 until 7) {
                        val dayNumber = rowIndex * 7 + colIndex - leadingBlanks + 1
                        if (dayNumber !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).height(34.dp))
                        } else {
                            val cellDate = JalaliDate(year, month, dayNumber)
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { onSelectDate(cellDate) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = JalaliCalendar.toPersianDigits(dayNumber.toString()),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineTimePickerCard(
    hour: Int,
    minute: Int,
    onUpdateTime: (Int, Int) -> Unit,
    onClearTime: () -> Unit,
    onDone: () -> Unit
) {
    val presets = remember {
        listOf(
            8 to 0,
            10 to 0,
            12 to 0,
            14 to 0,
            16 to 0,
            18 to 0,
            23 to 59
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("دقیقه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { onUpdateTime(hour, (minute + 5) % 60) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "افزایش دقیقه")
                    }
                    Text(
                        text = JalaliCalendar.toPersianDigits(minute.toString().padStart(2, '0')),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onUpdateTime(hour, (minute + 55) % 60) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "کاهش دقیقه")
                    }
                }

                Text(":", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ساعت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { onUpdateTime((hour + 1) % 24, minute) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "افزایش ساعت")
                    }
                    Text(
                        text = JalaliCalendar.toPersianDigits(hour.toString().padStart(2, '0')),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onUpdateTime((hour + 23) % 24, minute) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "کاهش ساعت")
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                presets.forEach { (ph, pm) ->
                    val label = "${ph.toString().padStart(2, '0')}:${pm.toString().padStart(2, '0')}"
                    FilterChip(
                        selected = hour == ph && minute == pm,
                        onClick = { onUpdateTime(ph, pm) },
                        label = { Text(JalaliCalendar.toPersianDigits(label), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onClearTime) {
                    Text("بدون ساعت")
                }
                TextButton(onClick = {
                    onUpdateTime(hour, minute)
                    onDone()
                }) {
                    Text("تأیید ساعت")
                }
            }
        }
    }
}

@Composable
private fun CafeteriaDayMenuCard(
    cafeteriaName: String,
    foods: List<FoodItem>,
    palette: CalendarCategoryPalette,
    isLoading: Boolean,
    onRequestToggleReservation: (FoodItem, Boolean) -> Unit
) {
    val facilityType = foods.firstOrNull()?.facilityType ?: FacilityType.FOOD
    val headerIcon = when (facilityType) {
        FacilityType.POOL -> Icons.Default.Pool
        FacilityType.GYM -> Icons.Default.FitnessCenter
        FacilityType.FOOD -> Icons.Default.Storefront
    }
    val headerTint = when (facilityType) {
        FacilityType.POOL -> palette.poolReserved
        FacilityType.GYM -> palette.gymReserved
        FacilityType.FOOD -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    tint = headerTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = cafeteriaName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            foods.forEachIndexed { index, food ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                }
                FoodItemRow(
                    food = food,
                    palette = palette,
                    isLoading = isLoading,
                    onRequestToggleReservation = onRequestToggleReservation
                )
            }
        }
    }
}

@Composable
private fun FoodItemRow(
    food: FoodItem,
    palette: CalendarCategoryPalette,
    isLoading: Boolean,
    onRequestToggleReservation: (FoodItem, Boolean) -> Unit
) {
    val accentColor = when (food.facilityType) {
        FacilityType.POOL -> if (food.isReserved) palette.poolReserved else palette.poolAvailable
        FacilityType.GYM -> if (food.isReserved) palette.gymReserved else palette.gymAvailable
        FacilityType.FOOD -> if (food.isReserved) palette.foodReserved else MaterialTheme.colorScheme.primary
    }
    val buttonContentColor = if (accentColor.luminance() > 0.45f) Color(0xFF101318) else Color.White

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = food.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (food.isReserved) FontWeight.Bold else FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${food.mealName} (${food.categoryName}) · ${food.priceFormatted}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (food.isReserved) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "رزرو شده",
                        color = accentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        when {
            food.isEnabled && food.isReserved -> {
                OutlinedButton(
                    onClick = { onRequestToggleReservation(food, false) },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("لغو رزرو", style = MaterialTheme.typography.labelMedium)
                }
            }
            food.isEnabled && !food.isReserved -> {
                Button(
                    onClick = { onRequestToggleReservation(food, true) },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = buttonContentColor
                    )
                ) {
                    Text("رزرو", style = MaterialTheme.typography.labelMedium)
                }
            }
            else -> {
                Surface(
                    color = if (food.isReserved) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (food.isReserved) "قطعی شده" else "بسته شده",
                        color = if (food.isReserved) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmReserveDialog(
    item: FoodItem,
    targetReserved: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val actionWord = if (targetReserved) "رزرو" else "لغو رزرو"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأیید $actionWord در سامانه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "آیا می‌خواهید $actionWord این مورد را روی حساب کاربری خود در سامانه دانشگاه ثبت کنید؟",
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "• محل: ${item.cafeteriaName}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• عنوان: ${item.name} (${item.mealName})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• تاریخ: ${item.dayOfWeekFa} ${JalaliCalendar.toPersianDigits(item.jalaliDate)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• مبلغ: ${item.priceFormatted}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (targetReserved && item.facilityType != FacilityType.FOOD) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "توجه: رزرو استخر و باشگاه بدنسازی در کمتر از ۱ ساعت مانده به سانس در سامانه قابل لغو نیست.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (targetReserved) {
                    ButtonDefaults.buttonColors()
                } else {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                }
            ) {
                Text(if (targetReserved) "تأیید و رزرو" else "تأیید و لغو رزرو")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
