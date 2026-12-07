package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiAccountSettings
import com.example.data.ai.AiFitnessCoachService
import com.example.data.ai.ExerciseLookupResult
import com.example.data.ai.FormAnalysisResult
import com.example.data.model.DifficultyLevel
import com.example.data.model.MealPlanEntry
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutProgram
import com.example.data.model.WorkoutSessionLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AiCoachViewModel"

data class ChatMessageItem(
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class AiCoachViewModel(
    private val aiService: AiFitnessCoachService = AiFitnessCoachService()
) : ViewModel() {

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessageItem(
                isUser = false,
                text = "سلام قهرمان! من مربی هوشمند کلیک فیت هستم. می‌تونم با جمنای، جیمیل شخصی، ChatGPT یا DeepSeek بر اساس تیپ بدنی و هدفت برنامه بسازم، رژیم بچینم یا فرم حرکتت رو اصلاح کنم!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessageItem>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _generatedProgramState = MutableStateFlow<AiTaskState<WorkoutProgram>>(AiTaskState.Idle)
    val generatedProgramState: StateFlow<AiTaskState<WorkoutProgram>> = _generatedProgramState.asStateFlow()

    private val _generatedMealsState = MutableStateFlow<AiTaskState<List<MealPlanEntry>>>(AiTaskState.Idle)
    val generatedMealsState: StateFlow<AiTaskState<List<MealPlanEntry>>> = _generatedMealsState.asStateFlow()

    private val _formAnalysisState = MutableStateFlow<AiTaskState<FormAnalysisResult>>(AiTaskState.Idle)
    val formAnalysisState: StateFlow<AiTaskState<FormAnalysisResult>> = _formAnalysisState.asStateFlow()

    private val _exerciseLookupState = MutableStateFlow<AiTaskState<ExerciseLookupResult>>(AiTaskState.Idle)
    val exerciseLookupState: StateFlow<AiTaskState<ExerciseLookupResult>> = _exerciseLookupState.asStateFlow()

    fun sendChatMessage(
        message: String,
        profile: UserProfile?,
        recentSessions: List<WorkoutSessionLog>,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ) {
        val clean = message.trim()
        if (clean.isBlank() || _isChatStreaming.value) return

        val historyPairs = _chatMessages.value.drop(1).map {
            (if (it.isUser) "user" else "model") to it.text
        }
        _chatMessages.update {
            it + ChatMessageItem(isUser = true, text = clean) + ChatMessageItem(
                isUser = false,
                text = "",
                isStreaming = true
            )
        }
        _isChatStreaming.value = true

        viewModelScope.launch {
            try {
                var finalReply = ""
                aiService.streamCoachChat(historyPairs, clean, profile, recentSessions, aiSettings)
                    .collect { partial ->
                        finalReply = partial
                        _chatMessages.update { list ->
                            list.dropLast(1) + ChatMessageItem(
                                isUser = false,
                                text = partial,
                                isStreaming = true
                            )
                        }
                    }
                _chatMessages.update { list ->
                    list.dropLast(1) + ChatMessageItem(
                        isUser = false,
                        text = finalReply.ifBlank { "پاسخی دریافت نشد. لطفاً دوباره تلاش کنید." },
                        isStreaming = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                replaceLastWithError("زمان پاسخگویی مربی هوشمند به پایان رسید. لطفاً دوباره امتحان کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                replaceLastWithError(e.localizedMessage ?: "خطا در ارتباط با هوش مصنوعی.")
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    private fun replaceLastWithError(msg: String) {
        _chatMessages.update { list ->
            list.dropLast(1) + ChatMessageItem(isUser = false, text = "خطا: $msg", isStreaming = false)
        }
    }

    fun generateSmartProgram(
        profile: UserProfile?,
        daysCount: Int,
        experience: DifficultyLevel,
        notesPrompt: String,
        recentSessions: List<WorkoutSessionLog>,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ) {
        viewModelScope.launch {
            _generatedProgramState.value = AiTaskState.Loading
            try {
                val program = aiService.generateSmartWorkoutProgram(
                    profile = profile,
                    daysCount = daysCount,
                    experience = experience,
                    notesPrompt = notesPrompt,
                    recentSessions = recentSessions,
                    aiSettings = aiSettings
                )
                _generatedProgramState.value = AiTaskState.Success(program)
            } catch (e: TimeoutCancellationException) {
                _generatedProgramState.value = AiTaskState.Error("زمان طراحی برنامه تمام شد. دوباره تلاش کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Generate program failed", e)
                _generatedProgramState.value = AiTaskState.Error(e.localizedMessage ?: "خطا در تولید برنامه هوشمند")
            }
        }
    }

    fun generateSmartMealPlan(
        profile: UserProfile?,
        targetCalories: Int,
        dateKey: String,
        preferenceNote: String,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ) {
        viewModelScope.launch {
            _generatedMealsState.value = AiTaskState.Loading
            try {
                val meals = aiService.generateDailyMealPlan(profile, targetCalories, dateKey, preferenceNote, aiSettings)
                _generatedMealsState.value = AiTaskState.Success(meals)
            } catch (e: TimeoutCancellationException) {
                _generatedMealsState.value = AiTaskState.Error("زمان تولید رژیم غذایی تمام شد.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Generate meal plan failed", e)
                _generatedMealsState.value = AiTaskState.Error(e.localizedMessage ?: "خطا در تولید برنامه غذایی")
            }
        }
    }

    fun analyzeVideoForm(
        context: Context,
        videoUri: Uri,
        exerciseName: String,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ) {
        viewModelScope.launch {
            _formAnalysisState.value = AiTaskState.Loading
            try {
                val result = aiService.analyzeExerciseVideoForm(context, videoUri, exerciseName, aiSettings)
                _formAnalysisState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _formAnalysisState.value = AiTaskState.Error("زمان تحلیل ویدیو تمام شد. کلیپ کوتاه‌تری امتحان کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video form analysis failed", e)
                _formAnalysisState.value = AiTaskState.Error(e.localizedMessage ?: "خطا در تحلیل فرم ویدیویی")
            }
        }
    }

    fun findExerciseAndDemo(
        query: String,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _exerciseLookupState.value = AiTaskState.Loading
            try {
                val result = aiService.findExerciseWithDemo(query.trim(), aiSettings)
                _exerciseLookupState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _exerciseLookupState.value = AiTaskState.Error("جستجوی حرکت با تاخیر مواجه شد.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exercise lookup failed", e)
                _exerciseLookupState.value = AiTaskState.Error(e.localizedMessage ?: "خطا در جستجوی حرکت")
            }
        }
    }

    fun clearGeneratedProgram() {
        _generatedProgramState.value = AiTaskState.Idle
    }

    fun clearGeneratedMeals() {
        _generatedMealsState.value = AiTaskState.Idle
    }
}
