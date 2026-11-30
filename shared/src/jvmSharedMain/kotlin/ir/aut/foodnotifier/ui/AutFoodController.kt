package ir.aut.foodnotifier.ui

import ir.aut.foodnotifier.data.local.PlatformBridge
import ir.aut.foodnotifier.data.local.PlatformTarget
import ir.aut.foodnotifier.data.local.PreferencesStore
import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.data.model.AppThemePalette
import ir.aut.foodnotifier.data.model.AutoCheckWindow
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReservePlanResult
import ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CafeteriaSummary
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodAutoReserveConfig
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.model.ManualEvent
import ir.aut.foodnotifier.data.model.SportAutoReserveConfig
import ir.aut.foodnotifier.data.remote.AppReleaseInfo
import ir.aut.foodnotifier.data.remote.AppUpdateManager
import ir.aut.foodnotifier.data.remote.AuthResult
import ir.aut.foodnotifier.data.remote.AutoReservePlanner
import ir.aut.foodnotifier.data.remote.CoursesRepository
import ir.aut.foodnotifier.data.remote.FoodRepository
import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.JalaliDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class FoodFilterMode(val labelFa: String) {
    ALL("همه"),
    RESERVED_ONLY("رزرو شده"),
    RESERVABLE_ONLY("قابل رزرو"),
    SPORTS_ONLY("استخر و باشگاه"),
    DEADLINES_ONLY("فقط ددلاین‌ها")
}

data class MainUiState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val userFullName: String = "",
    val userCredit: String = "",
    val gender: Gender = Gender.MALE,
    val todayJalali: JalaliDate = JalaliCalendar.toJalali(LocalDate.now()),
    val selectedDate: JalaliDate = JalaliCalendar.toJalali(LocalDate.now()),
    val displayedYear: Int = JalaliCalendar.toJalali(LocalDate.now()).year,
    val displayedMonth: Int = JalaliCalendar.toJalali(LocalDate.now()).month,
    val filterMode: FoodFilterMode = FoodFilterMode.ALL,
    val allFoods: List<FoodItem> = emptyList(),
    val courseDeadlines: List<CourseDeadline> = emptyList(),
    val manualEvents: List<ManualEvent> = emptyList(),
    val cafeterias: List<CafeteriaSummary> = emptyList(),
    val excludedFacilityKeys: Set<String> = emptySet(),
    val dailyNotificationEnabled: Boolean = true,
    val dailyNotifyWhenEmpty: Boolean = false,
    val dailyHour: Int = 8,
    val dailyMinute: Int = 0,
    val wednesdayWatcherEnabled: Boolean = true,
    val coursesSyncEnabled: Boolean = true,
    val lastCoursesStatusText: String = "",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.EMERALD,
    val lastSyncEpochMillis: Long = 0L,
    val lastWednesdayCheckEpochMillis: Long = 0L,
    val lastWednesdayStatusText: String = "",
    val wednesdayCheckIntervalMinutes: Int = 30,
    val autoCheckWindows: List<AutoCheckWindow> = AutoCheckWindow.defaultWindows(),
    val foodAutoConfig: FoodAutoReserveConfig = FoodAutoReserveConfig(),
    val sportAutoConfig: SportAutoReserveConfig = SportAutoReserveConfig(),
    val breakfastAutoConfig: BreakfastAutoReserveConfig = BreakfastAutoReserveConfig(),
    val isDormAccount: Boolean = false,
    val manualCancelledCount: Int = 0,
    val lastAutoReserveReportText: String = "",
    val activeAutoPlan: AutoReservePlanResult = AutoReservePlanResult(),
    val dryRunAutoPlan: AutoReservePlanResult = AutoReservePlanResult(),
    val showChangelogDialog: Boolean = false,
    val platformTarget: PlatformTarget = PlatformTarget.ANDROID
)

data class UpdateUiState(
    val currentVersion: String = "3.2.2",
    val availableRelease: AppReleaseInfo? = null,
    val isChecking: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class AutFoodController(
    private val scope: CoroutineScope,
    private val prefs: PreferencesStore,
    private val repository: FoodRepository,
    private val coursesRepository: CoursesRepository,
    val platform: PlatformBridge
) {
    private data class EphemeralUiState(
        val isLoggedIn: Boolean,
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val infoMessage: String? = null,
        val selectedDate: JalaliDate,
        val displayedYear: Int,
        val displayedMonth: Int,
        val filterMode: FoodFilterMode = FoodFilterMode.ALL,
        val settingsVersion: Int = 0,
        val forceChangelogDialog: Boolean = false
    )

    private val initialToday = JalaliCalendar.toJalali(LocalDate.now())
    private val ephemeralState = MutableStateFlow(
        EphemeralUiState(
            isLoggedIn = prefs.hasCredentials(),
            selectedDate = initialToday,
            displayedYear = initialToday.year,
            displayedMonth = initialToday.month
        )
    )

    val uiState: StateFlow<MainUiState> = combine(
        ephemeralState,
        repository.observeAllFoods(),
        repository.observeCafeterias(),
        coursesRepository.observeAllDeadlines(),
        coursesRepository.observeManualEvents()
    ) { eph, foods, cafeterias, deadlines, manualEvents ->
        val today = JalaliCalendar.toJalali(LocalDate.now())
        val todayAscii = today.formatSlashAscii()
        val domainCafs = cafeterias.map {
            Cafeteria(
                id = it.id,
                name = it.name,
                personGroupId = it.personGroupId,
                facilityType = runCatching { FacilityType.valueOf(it.facilityType) }
                    .getOrDefault(FacilityType.FOOD)
            )
        }
        val foodAutoCfg = prefs.foodAutoReserveConfig
        val sportAutoCfg = prefs.sportAutoReserveConfig
        val breakfastAutoCfg = prefs.breakfastAutoReserveConfig
        val checkWindows = prefs.autoCheckWindows
        val creditRial = JalaliCalendar.parseSignedRial(prefs.userCredit)
        val cancelledSlots = prefs.manualCancelledSlots
        val activePlan = AutoReservePlanner.plan(
            allItems = foods,
            cafeterias = domainCafs,
            todayJalali = todayAscii,
            foodConfig = foodAutoCfg,
            sportConfig = sportAutoCfg,
            currentCreditRial = creditRial,
            manuallyCancelledSlots = cancelledSlots,
            ignoreModeOffForPreview = false,
            breakfastConfig = breakfastAutoCfg
        )
        val dryRunPlan = AutoReservePlanner.plan(
            allItems = foods,
            cafeterias = domainCafs,
            todayJalali = todayAscii,
            foodConfig = foodAutoCfg,
            sportConfig = sportAutoCfg,
            currentCreditRial = creditRial,
            manuallyCancelledSlots = cancelledSlots,
            ignoreModeOffForPreview = true,
            breakfastConfig = breakfastAutoCfg
        )
        val isDorm = cafeterias.any {
            it.personGroupId == 28 ||
                it.name.contains("دیلی مارکت") ||
                it.name.contains("خوابگاه")
        }
        val buildCode = platform.buildInfo.versionCode
        val shouldShowChangelog = eph.forceChangelogDialog ||
            (eph.isLoggedIn && prefs.lastSeenChangelogVersionCode < buildCode)

        MainUiState(
            isLoggedIn = eph.isLoggedIn,
            isLoading = eph.isLoading,
            errorMessage = eph.errorMessage,
            infoMessage = eph.infoMessage,
            userFullName = prefs.userFullName,
            userCredit = prefs.userCredit,
            gender = prefs.gender ?: Gender.MALE,
            todayJalali = today,
            selectedDate = eph.selectedDate,
            displayedYear = eph.displayedYear,
            displayedMonth = eph.displayedMonth,
            filterMode = eph.filterMode,
            allFoods = foods,
            courseDeadlines = deadlines,
            manualEvents = manualEvents,
            cafeterias = cafeterias,
            excludedFacilityKeys = prefs.excludedFacilityKeys,
            dailyNotificationEnabled = prefs.dailyNotificationEnabled,
            dailyNotifyWhenEmpty = prefs.dailyNotifyWhenEmpty,
            dailyHour = prefs.dailyNotificationHour,
            dailyMinute = prefs.dailyNotificationMinute,
            wednesdayWatcherEnabled = prefs.wednesdayWatcherEnabled,
            coursesSyncEnabled = prefs.coursesSyncEnabled,
            lastCoursesStatusText = prefs.lastCoursesStatusText,
            themeMode = prefs.themeMode,
            themePalette = prefs.themePalette,
            lastSyncEpochMillis = prefs.lastSyncEpochMillis,
            lastWednesdayCheckEpochMillis = prefs.lastWednesdayCheckEpochMillis,
            lastWednesdayStatusText = prefs.lastWednesdayStatusText,
            wednesdayCheckIntervalMinutes = prefs.wednesdayCheckIntervalMinutes,
            autoCheckWindows = checkWindows,
            foodAutoConfig = foodAutoCfg,
            sportAutoConfig = sportAutoCfg,
            breakfastAutoConfig = breakfastAutoCfg,
            isDormAccount = isDorm,
            manualCancelledCount = cancelledSlots.size,
            lastAutoReserveReportText = prefs.lastAutoReserveReportText,
            activeAutoPlan = activePlan,
            dryRunAutoPlan = dryRunPlan,
            showChangelogDialog = shouldShowChangelog,
            platformTarget = platform.buildInfo.platformTarget
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            isLoggedIn = prefs.hasCredentials(),
            platformTarget = platform.buildInfo.platformTarget
        )
    )

    private val _updateState = MutableStateFlow(
        UpdateUiState(currentVersion = platform.buildInfo.versionName)
    )
    val updateState: StateFlow<UpdateUiState> = _updateState

    init {
        if (prefs.hasCredentials() && prefs.lastSyncEpochMillis == 0L) {
            refreshMenus()
        }
        checkForUpdates(manual = false)
    }

    fun clearMessages() {
        ephemeralState.value = ephemeralState.value.copy(errorMessage = null, infoMessage = null)
    }

    fun selectDate(date: JalaliDate) {
        ephemeralState.value = ephemeralState.value.copy(
            selectedDate = date,
            displayedYear = date.year,
            displayedMonth = date.month
        )
    }

    fun changeMonth(delta: Int) {
        val curYear = ephemeralState.value.displayedYear
        val curMonth = ephemeralState.value.displayedMonth
        var totalMonths = curYear * 12 + (curMonth - 1) + delta
        val newYear = totalMonths / 12
        val newMonth = (totalMonths % 12) + 1
        ephemeralState.value = ephemeralState.value.copy(
            displayedYear = newYear,
            displayedMonth = newMonth
        )
    }

    fun jumpToToday() {
        val today = JalaliCalendar.toJalali(LocalDate.now())
        ephemeralState.value = ephemeralState.value.copy(
            selectedDate = today,
            displayedYear = today.year,
            displayedMonth = today.month
        )
    }

    fun setFilterMode(mode: FoodFilterMode) {
        ephemeralState.value = ephemeralState.value.copy(filterMode = mode)
    }

    fun login(username: String, password: String, gender: Gender) {
        if (username.isBlank() || password.isBlank()) {
            ephemeralState.value = ephemeralState.value.copy(
                errorMessage = "نام کاربری و رمز عبور نمی‌توانند خالی باشند."
            )
            return
        }

        scope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )

            runCatching {
                val foodOutcome = repository.loginAndSync(username, password, gender)
                if (foodOutcome.authResult is AuthResult.Success && prefs.coursesSyncEnabled) {
                    val coursesRes = runCatching {
                        coursesRepository.syncCoursesDeadlines(forceRescanPdfs = false)
                    }.getOrNull()
                    foodOutcome to coursesRes
                } else {
                    foodOutcome to null
                }
            }.fold(
                onSuccess = { (outcome, coursesRes) ->
                    when (val auth = outcome.authResult) {
                        is AuthResult.Success -> {
                            platform.rescheduleAlarms()
                            notifyPendingDeadlinesIfNew()
                            val coursesNote = coursesRes?.let {
                                " · ${JalaliCalendar.toPersianDigits(it.deadlines.size.toString())} ددلاین کورسز"
                            }.orEmpty()
                            ephemeralState.value = ephemeralState.value.copy(
                                isLoggedIn = true,
                                isLoading = false,
                                errorMessage = outcome.syncWarning,
                                infoMessage = "ورود و همگام‌سازی کامل با موفقیت انجام شد$coursesNote."
                            )
                        }
                        is AuthResult.Failure -> {
                            ephemeralState.value = ephemeralState.value.copy(
                                isLoggedIn = false,
                                isLoading = false,
                                errorMessage = auth.message
                            )
                        }
                    }
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در برقراری ارتباط با سامانه."
                    )
                }
            )
        }
    }

    fun refreshMenus() {
        scope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            runCatching {
                coroutineScope {
                    val foodDeferred = async { repository.syncAllWeeks() }
                    val coursesDeferred = if (prefs.coursesSyncEnabled) {
                        async {
                            runCatching { coursesRepository.syncCoursesDeadlines(forceRescanPdfs = false) }
                        }
                    } else {
                        null
                    }
                    val fetched = foodDeferred.await()
                    val coursesResult = coursesDeferred?.await()
                    fetched to coursesResult
                }
            }.fold(
                onSuccess = { (fetched, coursesOutcome) ->
                    notifyPendingDeadlinesIfNew()
                    val foodWarning = repository.buildCafeteriaWarning(
                        cafeterias = fetched.cafeterias,
                        errors = fetched.cafeteriaErrors,
                        debugSnippet = fetched.config.debugReserveSnippet
                    )
                    val coursesWarning = coursesOutcome?.exceptionOrNull()?.let {
                        "کورسز: ${it.message ?: "خطا در دریافت"}"
                    }
                    val combinedWarning = listOfNotNull(foodWarning, coursesWarning)
                        .joinToString("\n")
                        .ifBlank { null }
                    val totalItems = (fetched.currentWeek + fetched.nextWeek + fetched.extraWeeks)
                        .sumOf { it.foods.size }
                    val coursesRes = coursesOutcome?.getOrNull()
                    val coursesNote = if (coursesRes != null) {
                        " · ${JalaliCalendar.toPersianDigits(coursesRes.deadlines.size.toString())} ددلاین"
                    } else {
                        ""
                    }
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = combinedWarning,
                        infoMessage = "بروزرسانی انجام شد (${JalaliCalendar.toPersianDigits(totalItems.toString())} مورد غذایی/ورزشی$coursesNote).",
                        settingsVersion = ephemeralState.value.settingsVersion + 1
                    )
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در بروزرسانی."
                    )
                }
            )
        }
    }

    fun rescanCoursesPdfs() {
        scope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            runCatching {
                coursesRepository.syncCoursesDeadlines(forceRescanPdfs = true)
            }.fold(
                onSuccess = { res ->
                    notifyPendingDeadlinesIfNew()
                    val cFa = JalaliCalendar.toPersianDigits(res.coursesCount.toString())
                    val dFa = JalaliCalendar.toPersianDigits(res.deadlines.size.toString())
                    val warn = res.warnings.joinToString("\n").ifBlank { null }
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = warn,
                        infoMessage = "فایل‌های PDF دوباره اسکن شدند ($cFa درس · $dFa ددلاین).",
                        settingsVersion = ephemeralState.value.settingsVersion + 1
                    )
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در اسکن فایل‌های کورسز."
                    )
                }
            )
        }
    }

    fun runWednesdayCheckNow() {
        scope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            runCatching {
                repository.checkNextWeekMenusForWednesday()
            }.fold(
                onSuccess = { outcome ->
                    val weekLabel = outcome.weekStartJalali ?: "هفته بعد"
                    for (caf in outcome.newlyNotifiedCafeterias) {
                        platform.showCafeteriaPublishedNotification(caf, weekLabel)
                    }
                    if (outcome.allPublished && outcome.newlyNotifiedCafeterias.isNotEmpty()) {
                        platform.showAllCafeteriasPublishedNotification(weekLabel, outcome.totalCafeterias)
                    }

                    platform.rescheduleAlarms()
                    val publishedCount = outcome.publishedCafeterias.size
                    val total = outcome.totalCafeterias
                    val errText = if (outcome.failedCafeterias.isNotEmpty()) {
                        outcome.failedCafeterias.entries.joinToString("\n") { (caf, msg) ->
                            "• خطا در ${caf.name}: $msg"
                        }
                    } else null
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = errText,
                        infoMessage = "بررسی منوی هفته بعد انجام شد: $publishedCount از $total سلف برنامه هفته بعد را منتشر کرده‌اند.",
                        settingsVersion = ephemeralState.value.settingsVersion + 1
                    )
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در بررسی منوی هفته بعد."
                    )
                }
            )
        }
    }

    fun runAutoReserveNow() {
        scope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            runCatching {
                val prevOneTap = prefs.pendingOneTapUniqueKeys.toSet()
                val (autoReport, oneTapBatch) = repository.evaluateAndExecuteAutoReserve(includeOneTapInCheck = true)
                if (autoReport != null && (autoReport.reservedItems.isNotEmpty() || autoReport.skippedOrFailed.isNotEmpty())) {
                    platform.showAutoReserveReportNotification(autoReport)
                }
                if (oneTapBatch.isNotEmpty() && oneTapBatch.map { it.item.uniqueKey }.toSet() != prevOneTap) {
                    platform.showOneTapAutoReserveNotification(oneTapBatch)
                }
                autoReport to oneTapBatch
            }.fold(
                onSuccess = { (autoReport, oneTapBatch) ->
                    val reservedCount = autoReport?.reservedItems?.size ?: 0
                    val oneTapCount = oneTapBatch.size
                    val errText = autoReport?.skippedOrFailed?.takeIf { it.isNotEmpty() }?.joinToString("\n")
                    val infoMsg = when {
                        reservedCount > 0 ->
                            "رزرو خودکار اجرا شد: ${JalaliCalendar.toPersianDigits(reservedCount.toString())} مورد با موفقیت رزرو شد."
                        oneTapCount > 0 ->
                            "سبد یک‌لمس هوشمند آماده شد: ${JalaliCalendar.toPersianDigits(oneTapCount.toString())} مورد پیشنهادی."
                        else ->
                            "طبق قوانین فعال فعلی، مورد جدیدی برای رزرو خودکار وجود نداشت."
                    }
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = errText,
                        infoMessage = infoMsg,
                        settingsVersion = ephemeralState.value.settingsVersion + 1
                    )
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در اجرای رزرو خودکار."
                    )
                }
            )
        }
    }

    fun testDailyNotificationNow() {
        scope.launch {
            val today = LocalDate.now()
            val todayStr = JalaliCalendar.toJalali(today).formatSlashAscii()
            val tomorrowStr = JalaliCalendar.toJalali(today.plusDays(1)).formatSlashAscii()
            val reserved = repository.getReservedFoodsForDate(todayStr)
            if (reserved.isNotEmpty()) {
                platform.showDailyReservedNotification(todayStr, reserved)
            } else {
                platform.showDailyEmptyNotification(todayStr)
            }

            val todayDeadlines = coursesRepository.getDeadlinesForDate(todayStr)
            val tomorrowDeadlines = coursesRepository.getDeadlinesForDate(tomorrowStr)
            platform.showDeadlineReminderNotification(todayDeadlines, tomorrowDeadlines)

            ephemeralState.value = ephemeralState.value.copy(
                infoMessage = "نوتیفیکیشن تست غذا و ددلاین‌های امروز/فردا ارسال شد."
            )
        }
    }

    private suspend fun notifyPendingDeadlinesIfNew() {
        if (!prefs.coursesSyncEnabled) return
        val today = LocalDate.now()
        val todayStr = JalaliCalendar.toJalali(today).formatSlashAscii()
        val tomorrowStr = JalaliCalendar.toJalali(today.plusDays(1)).formatSlashAscii()
        val todayDeadlines = coursesRepository.getDeadlinesForDate(todayStr).filter { it.isSubmitted != true }
        val tomorrowDeadlines = coursesRepository.getDeadlinesForDate(tomorrowStr).filter { it.isSubmitted != true }
        val pending = todayDeadlines + tomorrowDeadlines
        if (pending.isEmpty()) return

        val alreadyNotified = prefs.getNotifiedDeadlinesForDay(todayStr)
        val hasNew = pending.any { it.uniqueKey !in alreadyNotified }
        if (hasNew) {
            platform.showDeadlineReminderNotification(todayDeadlines, tomorrowDeadlines)
            prefs.markDeadlinesNotifiedForDay(todayStr, pending.map { it.uniqueKey })
        }
    }

    fun updateGender(newGender: Gender) {
        if (prefs.gender == newGender) return
        prefs.gender = newGender
        prefs.excludedFacilityKeys = emptySet()
        bumpSettings()
        refreshMenus()
    }

    fun toggleCafeteriaEnabled(compositeKey: String, enabled: Boolean) {
        val updated = prefs.excludedFacilityKeys.toMutableSet()
        if (enabled) {
            updated.remove(compositeKey)
            val suffixId = compositeKey.substringAfter('_', "")
            if (suffixId.isNotEmpty()) updated.remove(suffixId)
        } else {
            updated.add(compositeKey)
        }
        prefs.excludedFacilityKeys = updated
        bumpSettings()
    }

    fun setDailyNotificationEnabled(enabled: Boolean) {
        prefs.dailyNotificationEnabled = enabled
        platform.rescheduleAlarms()
        bumpSettings()
    }

    fun setDailyNotifyWhenEmpty(enabled: Boolean) {
        prefs.dailyNotifyWhenEmpty = enabled
        bumpSettings()
    }

    fun setDailyNotificationTime(hour: Int, minute: Int) {
        prefs.dailyNotificationHour = hour
        prefs.dailyNotificationMinute = minute
        platform.rescheduleAlarms()
        bumpSettings()
    }

    fun setWednesdayWatcherEnabled(enabled: Boolean) {
        prefs.wednesdayWatcherEnabled = enabled
        platform.rescheduleAlarms()
        bumpSettings()
    }

    fun setWednesdayCheckInterval(minutes: Int) {
        prefs.wednesdayCheckIntervalMinutes = minutes.coerceAtLeast(AutoCheckWindow.MIN_CHECK_INTERVAL_MINUTES)
        platform.rescheduleAlarms()
        bumpSettings()
    }

    fun updateAutoCheckWindows(windows: List<AutoCheckWindow>) {
        prefs.autoCheckWindows = windows
        platform.rescheduleAlarms()
        bumpSettings()
    }

    fun updateFoodAutoConfig(config: FoodAutoReserveConfig) {
        prefs.foodAutoReserveConfig = config
        bumpSettings()
    }

    fun updateSportAutoConfig(config: SportAutoReserveConfig) {
        prefs.sportAutoReserveConfig = config
        bumpSettings()
    }

    fun updateBreakfastAutoConfig(config: BreakfastAutoReserveConfig) {
        prefs.breakfastAutoReserveConfig = config
        bumpSettings()
    }

    fun clearManualCancellations() {
        prefs.manualCancelledSlots = emptySet()
        ephemeralState.value = ephemeralState.value.copy(
            infoMessage = "قفل لغوهای دستی پاک شد و قوانین دوباره تمام روزها را پوشش می‌دهند.",
            settingsVersion = ephemeralState.value.settingsVersion + 1
        )
    }

    fun executePlannedCandidates(candidates: List<AutoReserveCandidate>) {
        if (candidates.isEmpty()) return
        scope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            runCatching {
                val report = repository.executeAutoReserveCandidates(candidates)
                prefs.pendingOneTapUniqueKeys = emptyList()
                platform.cancelOneTapAutoReserveNotification()
                report
            }.fold(
                onSuccess = { report ->
                    val okCount = JalaliCalendar.toPersianDigits(report.reservedItems.size.toString())
                    val errText = if (report.skippedOrFailed.isNotEmpty()) {
                        report.skippedOrFailed.joinToString("\n")
                    } else null
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = errText,
                        infoMessage = "رزرو گروهی انجام شد: $okCount مورد با موفقیت ثبت شد.",
                        settingsVersion = ephemeralState.value.settingsVersion + 1
                    )
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در اجرای رزرو یک‌لمس."
                    )
                }
            )
        }
    }

    fun openChangelogDialog() {
        ephemeralState.value = ephemeralState.value.copy(forceChangelogDialog = true)
    }

    fun dismissChangelogDialog() {
        prefs.lastSeenChangelogVersionCode = platform.buildInfo.versionCode
        ephemeralState.value = ephemeralState.value.copy(
            forceChangelogDialog = false,
            settingsVersion = ephemeralState.value.settingsVersion + 1
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.themeMode = mode
        bumpSettings()
    }

    fun setThemePalette(palette: AppThemePalette) {
        prefs.themePalette = palette
        bumpSettings()
    }

    fun addManualEvent(
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ) {
        if (title.isBlank()) return
        val parsed = JalaliCalendar.parseSlash(jalaliDate) ?: return
        scope.launch {
            coursesRepository.addManualEvent(
                title = title,
                jalaliDate = parsed.formatSlashAscii(),
                timeText = timeText,
                description = description
            )
            ephemeralState.value = ephemeralState.value.copy(
                selectedDate = parsed,
                displayedYear = parsed.year,
                displayedMonth = parsed.month,
                infoMessage = "رویداد «${title.trim()}» به تقویم اضافه شد."
            )
        }
    }

    fun updateManualEvent(
        id: Long,
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ) {
        if (title.isBlank()) return
        val parsed = JalaliCalendar.parseSlash(jalaliDate) ?: return
        scope.launch {
            coursesRepository.updateManualEvent(
                id = id,
                title = title,
                jalaliDate = parsed.formatSlashAscii(),
                timeText = timeText,
                description = description
            )
            ephemeralState.value = ephemeralState.value.copy(
                selectedDate = parsed,
                displayedYear = parsed.year,
                displayedMonth = parsed.month,
                infoMessage = "رویداد «${title.trim()}» ویرایش شد."
            )
        }
    }

    fun deleteManualEvent(id: Long) {
        scope.launch {
            coursesRepository.deleteManualEvent(id)
        }
    }

    fun submitReservation(item: FoodItem, targetReserved: Boolean) {
        scope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            runCatching {
                repository.submitReservation(item, targetReserved)
            }.fold(
                onSuccess = { res ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = if (!res.success) res.message else null,
                        infoMessage = if (res.success) res.message else null,
                        settingsVersion = ephemeralState.value.settingsVersion + 1
                    )
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در ثبت تغییر رزرو."
                    )
                }
            )
        }
    }

    fun setCoursesSyncEnabled(enabled: Boolean) {
        prefs.coursesSyncEnabled = enabled
        bumpSettings()
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_updateState.value.isChecking) return
        scope.launch {
            _updateState.value = _updateState.value.copy(
                isChecking = true,
                errorMessage = if (manual) null else _updateState.value.errorMessage,
                statusMessage = if (manual) "در حال بررسی آخرین نسخه روی گیت‌هاب..." else null
            )
            val currentVer = platform.buildInfo.versionName
            runCatching {
                AppUpdateManager.fetchLatestReleaseIfNewer(currentVer)
            }.fold(
                onSuccess = { release ->
                    _updateState.value = _updateState.value.copy(
                        isChecking = false,
                        availableRelease = release,
                        errorMessage = null,
                        statusMessage = if (release != null) {
                            "نسخه جدید ${release.tagName} آماده دانلود است."
                        } else if (manual) {
                            "شما از آخرین نسخه (${JalaliCalendar.toPersianDigits(currentVer)}) استفاده می‌کنید."
                        } else {
                            null
                        }
                    )
                },
                onFailure = { err ->
                    _updateState.value = _updateState.value.copy(
                        isChecking = false,
                        statusMessage = null,
                        errorMessage = if (manual) {
                            err.message ?: "خطا در بررسی نسخه جدید (دسترسی به گیت‌هاب بررسی شود)."
                        } else {
                            null
                        }
                    )
                }
            )
        }
    }

    fun startPlatformUpdate() {
        val release = _updateState.value.availableRelease ?: return
        if (_updateState.value.isDownloadingUpdate) return
        if (!platform.supportsInAppUpdate) {
            downloadUpdateInBrowser()
            return
        }
        scope.launch {
            _updateState.value = _updateState.value.copy(
                isDownloadingUpdate = true,
                errorMessage = null,
                statusMessage = "در حال آماده‌سازی بروزرسانی..."
            )
            val result = platform.downloadAndInstallUpdate(release) { progressMsg ->
                _updateState.value = _updateState.value.copy(statusMessage = progressMsg)
            }
            result.fold(
                onSuccess = {
                    _updateState.value = _updateState.value.copy(
                        isDownloadingUpdate = false,
                        statusMessage = "نصاب بروزرسانی اجرا شد؛ برنامه در حال ارتقا و راه‌اندازی مجدد است..."
                    )
                },
                onFailure = { err ->
                    _updateState.value = _updateState.value.copy(
                        isDownloadingUpdate = false,
                        statusMessage = null,
                        errorMessage = err.message ?: "خطا در دانلود یا اجرای بروزرسانی."
                    )
                }
            )
        }
    }

    fun downloadUpdateInBrowser() {
        val release = _updateState.value.availableRelease ?: return
        val url = AppUpdateManager.downloadUrlForPlatform(release, platform.buildInfo.platformTarget)
        platform.openExternalUrl(url)
    }

    fun openUpdateInBrowser() {
        val url = _updateState.value.availableRelease?.htmlUrl
            ?: "https://github.com/Mahbodbe/aut-assistant/releases/latest"
        platform.openExternalUrl(url)
    }

    fun openFoodCreditTopUpPage() {
        platform.openExternalUrl(ir.aut.foodnotifier.data.remote.AutFoodClient.BASE_URL)
    }

    fun dismissUpdateDialog() {
        _updateState.value = _updateState.value.copy(
            availableRelease = null,
            errorMessage = null
        )
    }

    fun logout() {
        scope.launch {
            platform.cancelAllAlarms()
            repository.logout()
            coursesRepository.clearAll()
            ephemeralState.value = EphemeralUiState(
                isLoggedIn = false,
                selectedDate = initialToday,
                displayedYear = initialToday.year,
                displayedMonth = initialToday.month
            )
        }
    }

    private fun bumpSettings() {
        ephemeralState.value = ephemeralState.value.copy(
            settingsVersion = ephemeralState.value.settingsVersion + 1
        )
    }
}
