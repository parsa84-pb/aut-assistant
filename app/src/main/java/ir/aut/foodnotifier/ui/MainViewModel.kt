package ir.aut.foodnotifier.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.aut.foodnotifier.AutFoodApp
import ir.aut.foodnotifier.BuildConfig
import ir.aut.foodnotifier.data.local.CafeteriaEntity
import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.data.model.AppThemePalette
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.AutoReservePlanResult
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CourseDeadline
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
import java.io.File
import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.JalaliDate
import ir.aut.foodnotifier.worker.NotificationHelper
import ir.aut.foodnotifier.worker.Schedulers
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
    val cafeterias: List<CafeteriaEntity> = emptyList(),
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
    val foodAutoConfig: FoodAutoReserveConfig = FoodAutoReserveConfig(),
    val sportAutoConfig: SportAutoReserveConfig = SportAutoReserveConfig(),
    val isDormAccount: Boolean = false,
    val manualCancelledCount: Int = 0,
    val lastAutoReserveReportText: String = "",
    val activeAutoPlan: AutoReservePlanResult = AutoReservePlanResult(),
    val dryRunAutoPlan: AutoReservePlanResult = AutoReservePlanResult(),
    val showChangelogDialog: Boolean = false
)

data class UpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val availableRelease: AppReleaseInfo? = null,
    val isChecking: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AutFoodApp
    private val prefs = app.securePrefs
    private val repository = app.foodRepository
    private val coursesRepository = app.coursesRepository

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
            ignoreModeOffForPreview = false
        )
        val dryRunPlan = AutoReservePlanner.plan(
            allItems = foods,
            cafeterias = domainCafs,
            todayJalali = todayAscii,
            foodConfig = foodAutoCfg,
            sportConfig = sportAutoCfg,
            currentCreditRial = creditRial,
            manuallyCancelledSlots = cancelledSlots,
            ignoreModeOffForPreview = true
        )
        val isDorm = cafeterias.any {
            it.personGroupId == 28 ||
                it.name.contains("دیلی مارکت") ||
                it.name.contains("خوابگاه")
        }
        val shouldShowChangelog = eph.forceChangelogDialog ||
            (eph.isLoggedIn && prefs.lastSeenChangelogVersionCode < BuildConfig.VERSION_CODE)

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
            foodAutoConfig = foodAutoCfg,
            sportAutoConfig = sportAutoCfg,
            isDormAccount = isDorm,
            manualCancelledCount = cancelledSlots.size,
            lastAutoReserveReportText = prefs.lastAutoReserveReportText,
            activeAutoPlan = activePlan,
            dryRunAutoPlan = dryRunPlan,
            showChangelogDialog = shouldShowChangelog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(isLoggedIn = prefs.hasCredentials())
    )

    private val _updateState = MutableStateFlow(UpdateUiState())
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
        var year = ephemeralState.value.displayedYear
        var month = ephemeralState.value.displayedMonth + delta
        if (month > 12) {
            month = 1
            year += 1
        } else if (month < 1) {
            month = 12
            year -= 1
        }
        ephemeralState.value = ephemeralState.value.copy(
            displayedYear = year,
            displayedMonth = month
        )
    }

    fun jumpToToday() {
        val today = JalaliCalendar.toJalali(LocalDate.now())
        selectDate(today)
    }

    fun setFilterMode(mode: FoodFilterMode) {
        ephemeralState.value = ephemeralState.value.copy(filterMode = mode)
    }

    fun login(username: String, password: String, gender: Gender) {
        if (username.isBlank() || password.isBlank()) {
            ephemeralState.value = ephemeralState.value.copy(
                errorMessage = "نام کاربری و رمز عبور را وارد کنید."
            )
            return
        }
        viewModelScope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            val result = runCatching {
                repository.loginAndSync(username.trim(), password, gender)
            }
            result.fold(
                onSuccess = { outcome ->
                    when (val authResult = outcome.authResult) {
                        is AuthResult.Success -> {
                            Schedulers.scheduleAll(app, prefs)
                            var coursesWarning: String? = null
                            if (prefs.coursesSyncEnabled) {
                                runCatching {
                                    coursesRepository.syncCoursesDeadlines(forceRescanPdfs = false)
                                }.onSuccess {
                                    notifyPendingDeadlinesIfNew()
                                }.onFailure { err ->
                                    coursesWarning = "• کورسز: ${err.message ?: "خطا در دریافت ددلاین‌ها"}"
                                }
                            }
                            val combinedWarn = listOfNotNull(outcome.syncWarning, coursesWarning)
                                .joinToString("\n")
                                .ifBlank { null }
                            ephemeralState.value = ephemeralState.value.copy(
                                isLoggedIn = true,
                                isLoading = false,
                                errorMessage = combinedWarn,
                                infoMessage = if (combinedWarn == null) {
                                    "ورود، سلف‌ها و ددلاین‌های کورسز با موفقیت همگام‌سازی شدند."
                                } else {
                                    "ورود انجام شد؛ برخی موارد خطا داشتند."
                                }
                            )
                        }
                        is AuthResult.Failure -> {
                            ephemeralState.value = ephemeralState.value.copy(
                                isLoading = false,
                                errorMessage = authResult.message
                            )
                        }
                    }
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در اتصال به سامانه تغذیه دانشگاه."
                    )
                }
            )
        }
    }

    fun refreshMenus() {
        viewModelScope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            coroutineScope {
                val foodDeferred = async { runCatching { repository.syncAllWeeks() } }
                val coursesDeferred = if (prefs.coursesSyncEnabled) {
                    async { runCatching { coursesRepository.syncCoursesDeadlines(forceRescanPdfs = false) } }
                } else null

                val foodRes = foodDeferred.await()
                val coursesRes = coursesDeferred?.await()

                val warnings = mutableListOf<String>()
                foodRes.fold(
                    onSuccess = { fetched ->
                        repository.buildCafeteriaWarning(
                            fetched.cafeterias,
                            fetched.cafeteriaErrors,
                            fetched.config.debugReserveSnippet
                        )?.let { warnings.add(it) }
                    },
                    onFailure = { err ->
                        warnings.add("• تغذیه: ${err.message ?: "خطا"}")
                    }
                )
                coursesRes?.onSuccess {
                    notifyPendingDeadlinesIfNew()
                }
                coursesRes?.onFailure { err ->
                    warnings.add("• کورسز: ${err.message ?: "خطا"}")
                }
                coursesRes?.getOrNull()?.warnings?.forEach { w ->
                    warnings.add("• کورسز ($w)")
                }

                val combinedWarn = warnings.joinToString("\n").ifBlank { null }
                ephemeralState.value = ephemeralState.value.copy(
                    isLoading = false,
                    errorMessage = combinedWarn,
                    infoMessage = if (combinedWarn == null) {
                        "برنامه سلف‌ها و ددلاین‌های کورسز به‌روزرسانی شدند."
                    } else {
                        "همگام‌سازی انجام شد؛ برخی بخش‌ها خطا داشتند."
                    }
                )
            }
        }
    }

    fun rescanCoursesPdfs() {
        viewModelScope.launch {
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
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = res.warnings.takeIf { it.isNotEmpty() }?.joinToString("\n"),
                        infoMessage = "اسکن فایل‌ها و تقویم کورسز انجام شد (${prefs.lastCoursesStatusText})."
                    )
                },
                onFailure = { err ->
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "خطا در اسکن کورسز."
                    )
                }
            )
        }
    }

    fun runWednesdayCheckNow() {
        viewModelScope.launch {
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
                        NotificationHelper.showCafeteriaMenuPublishedNotification(
                            context = app,
                            cafeteria = caf,
                            weekStartJalali = weekLabel
                        )
                    }
                    if (outcome.allPublished && outcome.newlyNotifiedCafeterias.isNotEmpty()) {
                        NotificationHelper.showAllCafeteriasPublishedNotification(
                            context = app,
                            weekStartJalali = weekLabel,
                            totalCount = outcome.totalCafeterias
                        )
                    }
                    val prevOneTap = prefs.pendingOneTapUniqueKeys.toSet()
                    val (autoReport, oneTapBatch) = runCatching {
                        repository.evaluateAndExecuteAutoReserve(includeOneTapInCheck = true)
                    }.getOrElse { null to emptyList() }
                    if (autoReport != null && (autoReport.reservedItems.isNotEmpty() || autoReport.skippedOrFailed.isNotEmpty())) {
                        NotificationHelper.showAutoReserveReportNotification(app, autoReport)
                    }
                    if (oneTapBatch.isNotEmpty() && oneTapBatch.map { it.item.uniqueKey }.toSet() != prevOneTap) {
                        NotificationHelper.showOneTapAutoReserveNotification(app, oneTapBatch)
                    }

                    Schedulers.scheduleNextWednesdayAlarm(
                        context = app,
                        isCurrentCycleCompleted = outcome.allPublished,
                        intervalMinutes = prefs.wednesdayCheckIntervalMinutes
                    )
                    val publishedCount = outcome.publishedCafeterias.size
                    val total = outcome.totalCafeterias
                    val autoSummary = autoReport?.let {
                        " | رزرو خودکار: ${JalaliCalendar.toPersianDigits(it.reservedItems.size.toString())} مورد"
                    }.orEmpty()
                    val errText = if (outcome.failedCafeterias.isNotEmpty()) {
                        outcome.failedCafeterias.entries.joinToString("\n") { (caf, msg) ->
                            "• خطا در ${caf.name}: $msg"
                        }
                    } else null
                    ephemeralState.value = ephemeralState.value.copy(
                        isLoading = false,
                        errorMessage = errText,
                        infoMessage = "بررسی انجام شد: $publishedCount از $total سلف برنامه هفته بعد را منتشر کرده‌اند$autoSummary.",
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

    fun testDailyNotificationNow() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val todayStr = JalaliCalendar.toJalali(today).formatSlashAscii()
            val tomorrowStr = JalaliCalendar.toJalali(today.plusDays(1)).formatSlashAscii()
            val reserved = repository.getReservedFoodsForDate(todayStr)
            if (reserved.isNotEmpty()) {
                NotificationHelper.showDailyReservedNotification(app, todayStr, reserved)
            } else {
                NotificationHelper.showDailyEmptyNotification(app, todayStr)
            }

            val todayDeadlines = coursesRepository.getDeadlinesForDate(todayStr)
            val tomorrowDeadlines = coursesRepository.getDeadlinesForDate(tomorrowStr)
            NotificationHelper.showDeadlineReminderNotification(app, todayDeadlines, tomorrowDeadlines)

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
            NotificationHelper.showDeadlineReminderNotification(app, todayDeadlines, tomorrowDeadlines)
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
        Schedulers.scheduleAll(app, prefs)
        bumpSettings()
    }

    fun setDailyNotifyWhenEmpty(enabled: Boolean) {
        prefs.dailyNotifyWhenEmpty = enabled
        bumpSettings()
    }

    fun setDailyNotificationTime(hour: Int, minute: Int) {
        prefs.dailyNotificationHour = hour
        prefs.dailyNotificationMinute = minute
        Schedulers.scheduleAll(app, prefs)
        bumpSettings()
    }

    fun setWednesdayWatcherEnabled(enabled: Boolean) {
        prefs.wednesdayWatcherEnabled = enabled
        Schedulers.scheduleAll(app, prefs)
        bumpSettings()
    }

    fun setWednesdayCheckInterval(minutes: Int) {
        prefs.wednesdayCheckIntervalMinutes = minutes
        Schedulers.scheduleAll(app, prefs)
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

    fun clearManualCancellations() {
        prefs.manualCancelledSlots = emptySet()
        ephemeralState.value = ephemeralState.value.copy(
            infoMessage = "قفل لغوهای دستی پاک شد و قوانین دوباره تمام روزها را پوشش می‌دهند.",
            settingsVersion = ephemeralState.value.settingsVersion + 1
        )
    }

    fun executePlannedCandidates(candidates: List<AutoReserveCandidate>) {
        if (candidates.isEmpty()) return
        viewModelScope.launch {
            ephemeralState.value = ephemeralState.value.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
            runCatching {
                val report = repository.executeAutoReserveCandidates(candidates)
                prefs.pendingOneTapUniqueKeys = emptyList()
                NotificationHelper.cancelOneTapAutoReserveNotification(app)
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
        prefs.lastSeenChangelogVersionCode = BuildConfig.VERSION_CODE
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
        viewModelScope.launch {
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

    fun deleteManualEvent(id: Long) {
        viewModelScope.launch {
            coursesRepository.deleteManualEvent(id)
        }
    }

    fun submitReservation(item: FoodItem, targetReserved: Boolean) {
        viewModelScope.launch {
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
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isChecking = true,
                errorMessage = if (manual) null else _updateState.value.errorMessage,
                statusMessage = if (manual) "در حال بررسی آخرین نسخه روی گیت‌هاب..." else null
            )
            val currentVer = BuildConfig.VERSION_NAME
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

    fun downloadUpdateInBrowser() {
        val release = _updateState.value.availableRelease ?: return
        val url = release.apkDownloadUrl.ifBlank { release.htmlUrl }
        AppUpdateManager.openUrlInBrowser(app, url)
    }

    fun openUpdateInBrowser() {
        val url = _updateState.value.availableRelease?.htmlUrl
            ?: "https://github.com/Mahbodbe/aut-assistant/releases/latest"
        AppUpdateManager.openUrlInBrowser(app, url)
    }

    fun dismissUpdateDialog() {
        _updateState.value = _updateState.value.copy(
            availableRelease = null,
            errorMessage = null
        )
    }

    fun logout() {
        viewModelScope.launch {
            Schedulers.cancelAll(app)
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
