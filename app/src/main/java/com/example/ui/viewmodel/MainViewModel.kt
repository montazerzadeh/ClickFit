package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiAccountSettings
import com.example.core.AppAccentTheme
import com.example.core.ThemePreferences
import com.example.data.catalog.ClassicSplitGenerator
import com.example.data.model.ActivityLevel
import com.example.data.model.AiProvider
import com.example.data.model.AthleteTier
import com.example.data.model.BodyCalculator
import com.example.data.model.BodyMetricEntry
import com.example.data.model.CustomExercise
import com.example.data.model.FitnessGoal
import com.example.data.model.Gender
import com.example.data.model.MealPlanEntry
import com.example.data.model.MealSlot
import com.example.data.model.MuscleGroup
import com.example.data.model.ProgramExercise
import com.example.data.model.Somatotype
import com.example.data.model.SupplementEntry
import com.example.data.model.TrainingSystem
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram
import com.example.data.model.WorkoutSessionLog
import com.example.data.remote.FitnessRepository
import com.example.hardware.BleHeartRateManager
import com.example.hardware.BleHeartRateState
import com.example.reminders.SupplementReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "MainViewModel"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveWorkoutPlayerState(
    val isActive: Boolean = false,
    val programId: String = "",
    val programTitle: String = "",
    val day: WorkoutDay = WorkoutDay(),
    val currentExerciseIndex: Int = 0,
    val currentSetNumber: Int = 1,
    val completedSetsByExercise: Map<Int, Int> = emptyMap(),
    val elapsedWorkoutSeconds: Int = 0,
    val isResting: Boolean = false,
    val restTotalSeconds: Int = 90,
    val restRemainingSeconds: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val completedSetsTotal: Int = 0,
    val muscleSetsMap: MutableMap<String, Long> = mutableMapOf(),
    val showFinishSheet: Boolean = false,
    val editableWeights: Map<Int, Double> = emptyMap(),
    val editableReps: Map<Int, Int> = emptyMap(),
    val editablePartnerWeights: Map<Int, Double> = emptyMap(),
    val editablePartnerReps: Map<Int, Int> = emptyMap()
) {
    val currentExercise: ProgramExercise?
        get() = day.items.getOrNull(currentExerciseIndex)
}

class MainViewModel(
    private val appContext: Context,
    private val repository: FitnessRepository,
    private val themePreferences: ThemePreferences,
    val bleManager: BleHeartRateManager
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _restCompletedPulse = MutableSharedFlow<Unit>()
    val restCompletedPulse: SharedFlow<Unit> = _restCompletedPulse.asSharedFlow()

    val bleState: StateFlow<BleHeartRateState> = bleManager.state

    val selectedTheme: StateFlow<AppAccentTheme> = themePreferences.selectedTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppAccentTheme.VIOLET)

    val isDarkMode: StateFlow<Boolean> = themePreferences.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val localAvatarUri: StateFlow<String?> = themePreferences.localAvatarUri
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val waterCupsToday: StateFlow<Int> = themePreferences.waterCupsToday
        .map { (date, cups) -> if (date == todayDateKey()) cups else 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val aiAccountSettings: StateFlow<AiAccountSettings> = themePreferences.aiAccountSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AiAccountSettings())

    private val _pendingManualProgram = MutableStateFlow<WorkoutProgram?>(null)
    val pendingManualProgram: StateFlow<WorkoutProgram?> = _pendingManualProgram.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile().toUiState("خطا در دریافت پروفایل")

    val programsState: StateFlow<UiState<List<WorkoutProgram>>> =
        repository.observePrograms().toUiState("خطا در دریافت برنامه‌های تمرینی")

    val sessionsState: StateFlow<UiState<List<WorkoutSessionLog>>> =
        repository.observeSessions().toUiState("خطا در دریافت تاریخچه تمرین")

    val mealsState: StateFlow<UiState<List<MealPlanEntry>>> =
        repository.observeMeals().toUiState("خطا در دریافت برنامه غذایی")

    val metricsState: StateFlow<UiState<List<BodyMetricEntry>>> =
        repository.observeMetrics().toUiState("خطا در دریافت سوابق بدنی")

    val customExercisesState: StateFlow<UiState<List<CustomExercise>>> =
        repository.observeCustomExercises().toUiState("خطا در دریافت حرکات سفارشی")

    val supplementsState: StateFlow<UiState<List<SupplementEntry>>> =
        repository.observeSupplements().toUiState("خطا در دریافت لیست مکمل‌ها")

    private val _playerState = MutableStateFlow(ActiveWorkoutPlayerState())
    val playerState: StateFlow<ActiveWorkoutPlayerState> = _playerState.asStateFlow()

    private var workoutTimerJob: Job? = null
    private var restTimerJob: Job? = null

    init {
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val p = state.data
                    bleManager.updateAthleteMetrics(
                        weightKg = p.weightKg,
                        age = p.age.toInt(),
                        gender = Gender.safeValueOf(p.gender)
                    )
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, fallbackError, error)
                emit(UiState.Error(error.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun selectAccentTheme(theme: AppAccentTheme) {
        viewModelScope.launch {
            themePreferences.setAccentTheme(theme)
            val current = (profileState.value as? UiState.Success)?.data
            if (current != null) {
                repository.saveOrUpdateProfile(current.copy(selectedThemeId = theme.id))
            }
            _events.emit("رنگ برنامه به «${theme.titleFa}» تغییر یافت")
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDarkMode(enabled)
            _events.emit(if (enabled) "حالت تیره فعال شد" else "تم روشن فعال شد")
        }
    }

    fun updateProfileAvatar(uri: String) {
        viewModelScope.launch {
            themePreferences.setLocalAvatarUri(uri)
            val current = (profileState.value as? UiState.Success)?.data
            if (current != null) {
                repository.saveOrUpdateProfile(current.copy(avatarUri = uri))
            }
            _events.emit("تصویر پروفایل روی گوشی ذخیره شد")
        }
    }

    fun setAiProvider(provider: AiProvider) {
        viewModelScope.launch {
            themePreferences.setAiProvider(provider)
            _events.emit("موتور مربی هوشمند به «${provider.shortTitleFa}» تغییر یافت")
        }
    }

    fun saveGoogleAiAccount(email: String, displayName: String) {
        viewModelScope.launch {
            themePreferences.setGoogleAiAccount(email, displayName)
            _events.emit("حساب جیمیل $email متصل شد")
        }
    }

    fun disconnectGoogleAiAccount() {
        viewModelScope.launch {
            themePreferences.clearGoogleAiAccount()
            _events.emit("اتصال حساب جیمیل قطع شد")
        }
    }

    fun saveProviderApiKey(provider: AiProvider, key: String) {
        viewModelScope.launch {
            themePreferences.setProviderApiKey(provider, key)
            val msg = if (key.isBlank()) {
                "کلید ${provider.shortTitleFa} پاک شد"
            } else {
                "کلید ${provider.shortTitleFa} با موفقیت ذخیره و فعال شد"
            }
            _events.emit(msg)
        }
    }

    fun openManualClassicDraft(daysCount: Int = 4) {
        _pendingManualProgram.value = ClassicSplitGenerator.buildEmptyClassicProgram(daysCount)
    }

    fun consumePendingManualProgram() {
        _pendingManualProgram.value = null
    }

    fun completeOnboarding(
        firstName: String,
        lastName: String,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        gender: Gender,
        goal: FitnessGoal,
        preferredDaysPerWeek: Int,
        athleteTier: AthleteTier = AthleteTier.INTERMEDIATE
    ) {
        viewModelScope.launch {
            val activity = ActivityLevel.ACTIVE
            val profile = UserProfile(
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                age = age.toLong(),
                gender = gender.name,
                heightCm = heightCm,
                weightKg = weightKg,
                activityLevel = activity.name,
                somatotype = Somatotype.UNKNOWN.name,
                goal = goal.name,
                athleteTier = athleteTier.name,
                selectedThemeId = selectedTheme.value.id,
                onboardingCompleted = true
            )
            repository.saveOrUpdateProfile(profile)

            val analysis = BodyCalculator.analyze(weightKg, heightCm, age, gender, activity, goal)
            repository.logBodyMetric(
                BodyMetricEntry(
                    weightKg = weightKg,
                    bodyFatPercent = analysis.estimatedBodyFatPercent,
                    idealWeightKg = analysis.idealWeightKg,
                    bmi = analysis.bmi,
                    somatotype = Somatotype.UNKNOWN.name,
                    notes = analysis.statusSummaryFa
                )
            )

            val starter = ClassicSplitGenerator.buildClassicProgram(preferredDaysPerWeek, athleteTier)
            repository.saveProgram(starter)
            _events.emit("خوش آمدید ${profile.displayName}! برنامه ${preferredDaysPerWeek} روزه سطح ${athleteTier.titleFa} آماده شد.")
        }
    }

    fun saveBodyProfileAndMetric(
        firstName: String,
        lastName: String,
        age: Int,
        gender: Gender,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        somatotype: Somatotype,
        goal: FitnessGoal,
        recordHistory: Boolean = true
    ) {
        viewModelScope.launch {
            val current = (profileState.value as? UiState.Success)?.data
            val updated = (current ?: UserProfile()).copy(
                firstName = firstName.ifBlank { current?.firstName ?: "ورزشکار" },
                lastName = lastName.ifBlank { current?.lastName.orEmpty() },
                age = age.toLong().coerceIn(10L, 110L),
                gender = gender.name,
                heightCm = heightCm.coerceIn(100.0, 250.0),
                weightKg = weightKg.coerceIn(25.0, 350.0),
                activityLevel = activityLevel.name,
                somatotype = somatotype.name,
                goal = goal.name,
                selectedThemeId = selectedTheme.value.id,
                onboardingCompleted = true
            )
            val profileRes = repository.saveOrUpdateProfile(updated)
            if (recordHistory) {
                val analysis = BodyCalculator.analyze(weightKg, heightCm, age, gender, activityLevel, goal)
                repository.logBodyMetric(
                    BodyMetricEntry(
                        weightKg = weightKg,
                        bodyFatPercent = analysis.estimatedBodyFatPercent,
                        idealWeightKg = analysis.idealWeightKg,
                        bmi = analysis.bmi,
                        somatotype = somatotype.name,
                        notes = analysis.statusSummaryFa
                    )
                )
            }
            if (profileRes.isSuccess) {
                _events.emit("اطلاعات پروفایل و آنالیز بدنی روی گوشی ذخیره شد")
            }
        }
    }

    fun incrementWaterCups(delta: Int) {
        viewModelScope.launch {
            val next = (waterCupsToday.value + delta).coerceIn(0, 20)
            themePreferences.setWaterCups(todayDateKey(), next)
        }
    }

    fun saveWorkoutProgram(program: WorkoutProgram) {
        viewModelScope.launch {
            val res = repository.saveProgram(program)
            if (res.isSuccess) {
                _events.emit("برنامه تمرینی «${program.title}» ذخیره شد")
            } else {
                _events.emit("خطا در ذخیره برنامه تمرینی")
            }
        }
    }

    fun deleteWorkoutProgram(programId: String) {
        viewModelScope.launch {
            val res = repository.deleteProgram(programId)
            if (res.isSuccess) {
                _events.emit("برنامه تمرینی حذف شد")
            }
        }
    }

    fun createSampleClassicProgram(daysCount: Int = 4, tier: AthleteTier? = null) {
        val currentProfileTier = (profileState.value as? UiState.Success)?.data?.athleteTier
        val effectiveTier = tier ?: AthleteTier.safeValueOf(currentProfileTier)
        val program = ClassicSplitGenerator.buildClassicProgram(daysCount, effectiveTier)
        viewModelScope.launch {
            val current = (profileState.value as? UiState.Success)?.data
            if (current != null && current.athleteTier != effectiveTier.name) {
                repository.saveOrUpdateProfile(current.copy(athleteTier = effectiveTier.name))
            }
            val res = repository.saveProgram(program)
            if (res.isSuccess) {
                _events.emit("برنامه ${daysCount} روزه سطح «${effectiveTier.titleFa}» ساخته شد")
            } else {
                _events.emit("خطا در ذخیره برنامه تمرینی")
            }
        }
    }

    fun addMealEntry(
        slot: MealSlot,
        title: String,
        grams: Int,
        calories: Int,
        protein: Int,
        carbs: Int,
        fats: Int,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.addMeal(
                MealPlanEntry(
                    mealSlot = slot.name,
                    title = title,
                    grams = grams,
                    calories = calories.toLong(),
                    proteinGrams = protein.toLong(),
                    carbsGrams = carbs.toLong(),
                    fatsGrams = fats.toLong(),
                    notes = notes,
                    loggedDate = todayDateKey()
                )
            )
            if (res.isSuccess) {
                _events.emit("وعده «$title» ثبت شد")
            }
        }
    }

    fun addBulkMealEntries(entries: List<MealPlanEntry>) {
        viewModelScope.launch {
            var count = 0
            entries.forEach { entry ->
                if (repository.addMeal(entry.copy(loggedDate = todayDateKey())).isSuccess) {
                    count++
                }
            }
            if (count > 0) {
                _events.emit("$count وعده غذایی به برنامه امروز اضافه شد")
            }
        }
    }

    fun deleteMealEntry(mealId: String) {
        viewModelScope.launch {
            repository.deleteMeal(mealId)
        }
    }

    fun saveCustomExercise(exercise: CustomExercise) {
        viewModelScope.launch {
            val res = repository.saveCustomExercise(exercise)
            if (res.isSuccess) {
                _events.emit("حرکت «${exercise.nameFa}» به کتابخانه شخصی اضافه شد")
            }
        }
    }

    // --- SUPPLEMENTS & PILLS WITH REMINDERS ---

    fun saveSupplement(entry: SupplementEntry) {
        viewModelScope.launch {
            val res = repository.saveSupplement(entry)
            res.getOrNull()?.let { saved ->
                SupplementReminderScheduler.scheduleReminder(appContext, saved)
                val msg = if (saved.reminderEnabled) {
                    val hh = saved.reminderHour.toString().padStart(2, '0')
                    val mm = saved.reminderMinute.toString().padStart(2, '0')
                    "«${saved.nameFa}» با یادآور ساعت $hh:$mm ذخیره شد"
                } else {
                    "«${saved.nameFa}» ذخیره شد"
                }
                _events.emit(msg)
            }
        }
    }

    fun toggleSupplementReminder(entry: SupplementEntry) {
        val updated = entry.copy(reminderEnabled = !entry.reminderEnabled)
        saveSupplement(updated)
    }

    fun toggleSupplementTakenToday(entry: SupplementEntry) {
        viewModelScope.launch {
            val today = todayDateKey()
            val nextDate = if (entry.lastTakenDate == today) "" else today
            repository.saveSupplement(entry.copy(lastTakenDate = nextDate))
        }
    }

    fun deleteSupplement(entry: SupplementEntry) {
        viewModelScope.launch {
            SupplementReminderScheduler.cancelReminder(appContext, entry)
            repository.deleteSupplement(entry.id)
            _events.emit("«${entry.nameFa}» حذف شد")
        }
    }

    // --- LIVE WORKOUT PLAYER & SMART REST TIMER ---

    fun startWorkoutPlayer(program: WorkoutProgram, day: WorkoutDay) {
        if (day.items.isEmpty()) {
            viewModelScope.launch { _events.emit("این روز تمرینی هنوز حرکتی ندارد!") }
            return
        }
        bleManager.resetSessionStats()
        workoutTimerJob?.cancel()
        restTimerJob?.cancel()

        val initialWeights = day.items.mapIndexed { idx, ex -> idx to ex.weightKg }.toMap()
        val initialReps = day.items.mapIndexed { idx, ex ->
            val firstNum = ex.reps.filter { it.isDigit() }.take(2).toIntOrNull() ?: 15
            idx to firstNum
        }.toMap()
        val initialPartnerWeights = day.items.mapIndexed { idx, ex -> idx to ex.supersetPartnerWeightKg }.toMap()
        val initialPartnerReps = day.items.mapIndexed { idx, ex ->
            val firstNum = ex.supersetPartnerReps.filter { it.isDigit() }.take(2).toIntOrNull() ?: 15
            idx to firstNum
        }.toMap()

        _playerState.value = ActiveWorkoutPlayerState(
            isActive = true,
            programId = program.id,
            programTitle = program.title,
            day = day,
            currentExerciseIndex = 0,
            currentSetNumber = 1,
            editableWeights = initialWeights,
            editableReps = initialReps,
            editablePartnerWeights = initialPartnerWeights,
            editablePartnerReps = initialPartnerReps
        )

        workoutTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _playerState.update { it.copy(elapsedWorkoutSeconds = it.elapsedWorkoutSeconds + 1) }
            }
        }
    }

    fun updatePlayerWeight(exerciseIndex: Int, deltaKg: Double) {
        _playerState.update { state ->
            val current = state.editableWeights[exerciseIndex] ?: 0.0
            val next = (current + deltaKg).coerceIn(0.0, 500.0)
            state.copy(editableWeights = state.editableWeights + (exerciseIndex to next))
        }
    }

    fun updatePlayerReps(exerciseIndex: Int, deltaReps: Int) {
        _playerState.update { state ->
            val current = state.editableReps[exerciseIndex] ?: 15
            val next = (current + deltaReps).coerceIn(1, 100)
            state.copy(editableReps = state.editableReps + (exerciseIndex to next))
        }
    }

    fun updatePlayerPartnerWeight(exerciseIndex: Int, deltaKg: Double) {
        _playerState.update { state ->
            val current = state.editablePartnerWeights[exerciseIndex] ?: 0.0
            val next = (current + deltaKg).coerceIn(0.0, 500.0)
            state.copy(editablePartnerWeights = state.editablePartnerWeights + (exerciseIndex to next))
        }
    }

    fun updatePlayerPartnerReps(exerciseIndex: Int, deltaReps: Int) {
        _playerState.update { state ->
            val current = state.editablePartnerReps[exerciseIndex] ?: 15
            val next = (current + deltaReps).coerceIn(1, 100)
            state.copy(editablePartnerReps = state.editablePartnerReps + (exerciseIndex to next))
        }
    }

    fun selectExerciseInPlayer(index: Int) {
        _playerState.update { state ->
            if (index !in state.day.items.indices) return@update state
            val doneSets = state.completedSetsByExercise[index] ?: 0
            val targetSets = state.day.items[index].sets.toInt().coerceAtLeast(1)
            state.copy(
                currentExerciseIndex = index,
                currentSetNumber = (doneSets + 1).coerceAtMost(targetSets)
            )
        }
    }

    fun completeCurrentSet() {
        val state = _playerState.value
        val currentEx = state.currentExercise ?: return
        val idx = state.currentExerciseIndex
        val weight = state.editableWeights[idx] ?: currentEx.weightKg
        val reps = state.editableReps[idx] ?: 15
        val system = TrainingSystem.safeValueOf(currentEx.trainingSystem)
        val hasPartner = system == TrainingSystem.SUPERSET && currentEx.supersetPartnerName.isNotBlank()
        val partnerWeight = state.editablePartnerWeights[idx] ?: currentEx.supersetPartnerWeightKg
        val partnerReps = state.editablePartnerReps[idx] ?: 15

        val setVolume = (weight.coerceAtLeast(1.0) * reps) +
            if (hasPartner) (partnerWeight.coerceAtLeast(1.0) * partnerReps) else 0.0

        val doneForThis = (state.completedSetsByExercise[idx] ?: 0) + 1
        val newCompletedMap = state.completedSetsByExercise + (idx to doneForThis)

        val updatedMuscleSets = state.muscleSetsMap.toMutableMap()
        val mKey = MuscleGroup.safeValueOf(currentEx.muscleGroup).titleFa
        updatedMuscleSets[mKey] = (updatedMuscleSets[mKey] ?: 0L) + 1L
        if (hasPartner && currentEx.supersetPartnerMuscle.isNotBlank()) {
            val pKey = MuscleGroup.safeValueOf(currentEx.supersetPartnerMuscle).titleFa
            updatedMuscleSets[pKey] = (updatedMuscleSets[pKey] ?: 0L) + 1L
        }

        val isExerciseDone = doneForThis >= currentEx.sets.toInt()
        val nextIndex = if (isExerciseDone && idx + 1 < state.day.items.size) idx + 1 else idx
        val nextSet = if (isExerciseDone) {
            if (idx + 1 < state.day.items.size) 1 else doneForThis
        } else {
            doneForThis + 1
        }
        val allFinished = isExerciseDone && idx + 1 >= state.day.items.size

        val idealRest = currentEx.restSeconds.toInt().coerceAtLeast(10)

        _playerState.update {
            it.copy(
                completedSetsByExercise = newCompletedMap,
                currentExerciseIndex = nextIndex,
                currentSetNumber = nextSet,
                totalVolumeKg = it.totalVolumeKg + setVolume,
                completedSetsTotal = it.completedSetsTotal + 1,
                muscleSetsMap = updatedMuscleSets,
                showFinishSheet = allFinished
            )
        }

        if (!allFinished) {
            startRestTimer(idealRest)
        } else {
            skipRestTimer()
        }
    }

    fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        _playerState.update {
            it.copy(
                isResting = true,
                restTotalSeconds = seconds.coerceAtLeast(5),
                restRemainingSeconds = seconds.coerceAtLeast(5)
            )
        }
        restTimerJob = viewModelScope.launch {
            while (_playerState.value.restRemainingSeconds > 0 && _playerState.value.isResting) {
                delay(1000L)
                _playerState.update { cur ->
                    val next = (cur.restRemainingSeconds - 1).coerceAtLeast(0)
                    cur.copy(restRemainingSeconds = next, isResting = next > 0)
                }
            }
            if (_playerState.value.restRemainingSeconds == 0) {
                _restCompletedPulse.emit(Unit)
            }
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        _playerState.update { cur ->
            val next = (cur.restRemainingSeconds + deltaSeconds).coerceIn(5, 600)
            cur.copy(
                restRemainingSeconds = next,
                restTotalSeconds = maxOf(cur.restTotalSeconds, next)
            )
        }
    }

    fun skipRestTimer() {
        restTimerJob?.cancel()
        _playerState.update { it.copy(isResting = false, restRemainingSeconds = 0) }
    }

    fun openFinishWorkoutSheet() {
        _playerState.update { it.copy(showFinishSheet = true) }
    }

    fun dismissFinishWorkoutSheet() {
        _playerState.update { it.copy(showFinishSheet = false) }
    }

    fun finishAndSaveWorkout(quickNote: String, pumpRating: Int) {
        val state = _playerState.value
        val ble = bleState.value
        val estimatedKcal = if (ble.caloriesBurnedSession > 1.0) {
            ble.caloriesBurnedSession.toLong()
        } else {
            ((state.elapsedWorkoutSeconds / 60.0) * 6.5).toLong().coerceAtLeast(25L)
        }

        viewModelScope.launch {
            val res = repository.logSession(
                WorkoutSessionLog(
                    programId = state.programId,
                    programTitle = state.programTitle.ifBlank { "تمرین شخصی" },
                    dayTitle = state.day.title,
                    durationSeconds = state.elapsedWorkoutSeconds.toLong(),
                    totalVolumeKg = state.totalVolumeKg,
                    totalSets = state.completedSetsTotal.toLong(),
                    avgHeartRate = ble.avgBpm.toLong(),
                    maxHeartRate = ble.maxBpm.toLong(),
                    caloriesBurned = estimatedKcal,
                    muscleSetsMap = state.muscleSetsMap.toMap(),
                    quickNote = quickNote.trim(),
                    pumpRating = pumpRating.toLong().coerceIn(1L, 5L)
                )
            )
            workoutTimerJob?.cancel()
            restTimerJob?.cancel()
            _playerState.value = ActiveWorkoutPlayerState(isActive = false)
            if (res.isSuccess) {
                _events.emit("تمرین شما با تمام آمار و یادداشت روی گوشی ذخیره شد!")
            }
        }
    }

    fun cancelWorkoutPlayer() {
        workoutTimerJob?.cancel()
        restTimerJob?.cancel()
        _playerState.value = ActiveWorkoutPlayerState(isActive = false)
    }

    override fun onCleared() {
        super.onCleared()
        workoutTimerJob?.cancel()
        restTimerJob?.cancel()
    }
}
