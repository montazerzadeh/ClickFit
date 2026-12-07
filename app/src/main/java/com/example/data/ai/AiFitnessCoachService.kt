package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.core.graphics.scale
import com.example.core.AiAccountSettings
import com.example.data.catalog.ExerciseCatalogRepository
import com.example.data.catalog.ExerciseTemplate
import com.example.data.model.AiProvider
import com.example.data.model.DifficultyLevel
import com.example.data.model.FitnessGoal
import com.example.data.model.MealPlanEntry
import com.example.data.model.MealSlot
import com.example.data.model.MuscleGroup
import com.example.data.model.ProgramExercise
import com.example.data.model.Somatotype
import com.example.data.model.TrainingSystem
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram
import com.example.data.model.WorkoutSessionLog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val TAG = "AiFitnessCoach"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class FormAnalysisResult(
    val scoreOutOf100: Int,
    val exerciseName: String,
    val verdictFa: String,
    val strengthsFa: List<String>,
    val mistakesFa: List<String>,
    val injuryRisksFa: List<String>,
    val correctionDrillsFa: List<String>
)

data class ExerciseLookupResult(
    val nameFa: String,
    val nameEn: String,
    val muscleGroup: MuscleGroup,
    val difficulty: DifficultyLevel,
    val equipmentFa: String,
    val instructionsFa: String,
    val matchedTemplates: List<ExerciseTemplate>
)

class AiFitnessCoachService {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private fun systemText(): String =
        "تو یک مربی حرفه‌ای بدنسازی، فیزیولوژی ورزشی و تغذیه به زبان فارسی هستی. " +
            "پاسخ‌هایت علمی، کاربردی، دقیق، انگیزه‌بخش و کاملاً به زبان فارسی روان باشد. " +
            "در طراحی برنامه‌ها از سیستم‌های تمرینی استاندارد، سوپرست، دراپ‌ست، رست‌پاز (RP) و FST-7 با توجه به تیپ بدنی ورزشکار استفاده کن."

    private fun systemPrompt(): Content = content {
        text(systemText())
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt(),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryChatModel by lazy { createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary AI transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamCoachChat(
        history: List<Pair<String, String>>,
        userMessage: String,
        profile: UserProfile?,
        recentSessions: List<WorkoutSessionLog>,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ): Flow<String> = flow {
        val contextSummary = buildString {
            if (profile != null) {
                append("مشخصات ورزشکار: نام=${profile.displayName}, سن=${profile.age}, ")
                append("قد=${profile.heightCm}cm, وزن=${profile.weightKg}kg, ")
                append("تیپ بدنی=${Somatotype.safeValueOf(profile.somatotype).titleFa}, ")
                append("هدف=${FitnessGoal.safeValueOf(profile.goal).titleFa}. ")
            }
            if (recentSessions.isNotEmpty()) {
                val last = recentSessions.first()
                append("آخرین تمرین: ${last.dayTitle} با حجم ${last.totalVolumeKg}kg و یادداشت: ${last.quickNote}.")
            }
        }

        // Route based on selected AI provider
        val usePersonalGeminiKey = aiSettings.provider == AiProvider.GEMINI_PERSONAL &&
            aiSettings.personalGeminiKey.isNotBlank()
        if (aiSettings.provider == AiProvider.OPENAI_CHATGPT) {
            val key = aiSettings.openaiKey.trim()
            require(key.isNotBlank()) { "برای استفاده از ChatGPT ابتدا کلید API خود را در بخش «حساب‌های هوش مصنوعی» وارد کنید." }
            streamOpenAiCompatibleChat(
                endpoint = "https://api.openai.com/v1/chat/completions",
                model = "gpt-4o-mini",
                apiKey = key,
                contextSummary = contextSummary,
                history = history,
                userMessage = userMessage
            ).collect { emit(it) }
            return@flow
        }
        if (aiSettings.provider == AiProvider.DEEPSEEK) {
            val key = aiSettings.deepseekKey.trim()
            require(key.isNotBlank()) { "برای استفاده از DeepSeek ابتدا کلید API خود را در بخش «حساب‌های هوش مصنوعی» وارد کنید." }
            streamOpenAiCompatibleChat(
                endpoint = "https://api.deepseek.com/chat/completions",
                model = "deepseek-chat",
                apiKey = key,
                contextSummary = contextSummary,
                history = history,
                userMessage = userMessage
            ).collect { emit(it) }
            return@flow
        }
        if (usePersonalGeminiKey) {
            val reply = callPersonalGeminiText(
                apiKey = aiSettings.personalGeminiKey.trim(),
                prompt = buildString {
                    if (contextSummary.isNotBlank()) append("$contextSummary\n")
                    history.takeLast(6).forEach { (role, txt) -> append("$role: $txt\n") }
                    append("user: $userMessage")
                },
                expectJson = false
            )
            emit(reply)
            return@flow
        }

        val chatHistory = mutableListOf<Content>()
        if (contextSummary.isNotBlank()) {
            chatHistory.add(content("user") { text("اطلاعات پروفایل من: $contextSummary") })
            chatHistory.add(content("model") { text("پروفایل و سوابق شما را بررسی کردم. چطور می‌توانم کمکتان کنم؟") })
        }
        history.forEach { (role, msg) ->
            chatHistory.add(content(role) { text(msg) })
        }

        val fullBuffer = StringBuilder()
        var emittedLen = 0

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primaryChatModel.startChat(history = chatHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fullBuffer.append(delta)
                        emittedLen = fullBuffer.length
                        emit(fullBuffer.toString())
                    }
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            if (e !is TimeoutCancellationException && !isTransientFailure(e)) throw e
            if (emittedLen > 0) return@flow
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Streaming chat falling back to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallbackChatModel.startChat(history = chatHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        fullBuffer.append(delta)
                        emit(fullBuffer.toString())
                    }
                }
            }
        }
    }

    // Structured JSON Workout Program Generator
    private val workoutSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Persian title of the program"),
            "goalFocus" to Schema.string("Short Persian focus summary"),
            "days" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer(),
                        "title" to Schema.string("Persian day title"),
                        "focusSummary" to Schema.string("Target muscles in Persian"),
                        "exercises" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "nameFa" to Schema.string(),
                                    "nameEn" to Schema.string(),
                                    "muscleGroup" to Schema.enumeration(MuscleGroup.entries.map { it.name }),
                                    "difficulty" to Schema.enumeration(DifficultyLevel.entries.map { it.name }),
                                    "trainingSystem" to Schema.enumeration(TrainingSystem.entries.map { it.name }),
                                    "sets" to Schema.integer(),
                                    "reps" to Schema.string(),
                                    "weightKg" to Schema.double(),
                                    "restSeconds" to Schema.integer(),
                                    "instructionsFa" to Schema.string()
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    private fun jsonModel(schema: Schema, modelName: String, level: ThinkingLevel, maxTokens: Int = 6144) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt(),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    suspend fun generateSmartWorkoutProgram(
        profile: UserProfile?,
        daysCount: Int,
        experience: DifficultyLevel,
        notesPrompt: String,
        recentSessions: List<WorkoutSessionLog>,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ): WorkoutProgram {
        val safeDays = daysCount.coerceIn(3, 6)
        val promptText = buildString {
            append("یک برنامه بدنسازی کلاسیک، دقیق و شسته‌رفته $safeDays روزه به زبان فارسی بساز. ")
            append("اصلاً از مدل پوش/پول/پا (Push/Pull/Legs) استفاده نکن؛ حتماً از تقسیم‌بندی کلاسیک و اصولی بدنسازی استفاده کن ")
            append("(مثلاً برای ۴ روز: روز اول سینه و جلوبازو، روز دوم زیربغل و پشت بازو، روز سوم سرشانه و ساعد، روز چهارم پا و شکم؛ و متناسب با $safeDays روز تنظیم شود). ")
            append("سطح ورزشکار: ${experience.titleFa}. تعداد تکرار پیش‌فرض 15 باشد. ")
            if (profile != null) {
                append("تیپ بدنی: ${Somatotype.safeValueOf(profile.somatotype).titleFa}، ")
                append("هدف: ${FitnessGoal.safeValueOf(profile.goal).titleFa}، ")
                append("وزن: ${profile.weightKg}kg، قد: ${profile.heightCm}cm، سن: ${profile.age}. ")
            }
            if (recentSessions.isNotEmpty()) {
                append("خلاصه جلسات اخیر: ${recentSessions.take(3).joinToString { "${it.dayTitle} (پمپ ${it.pumpRating}/5، یادداشت: ${it.quickNote})" }}. ")
            }
            if (notesPrompt.isNotBlank()) {
                append("درخواست ویژه کاربر: $notesPrompt. ")
            }
            append("برای هر روز ۴ تا ۶ حرکت با سیستم‌های مناسب مثل STANDARD، SUPERSET، DROP_SET، REST_PAUSE، FST7 انتخاب کن و nameEn دقیق انگلیسی بنویس تا با دیتابیس حرکات مچ شود. ")
            append("خروجی دقیقاً یک JSON با کلیدهای title, goalFocus و آرایه days (دارای dayNumber, title, focusSummary و آرایه exercises شامل nameFa, nameEn, muscleGroup, difficulty, trainingSystem, sets, reps, weightKg, restSeconds, instructionsFa) باشد.")
        }

        val jsonStr = runStructuredJsonRequest(
            aiSettings = aiSettings,
            schema = workoutSchema,
            promptText = promptText,
            maxTokens = 8192
        )

        val json = extractJsonObject(jsonStr)
        val title = json.optString("title", "برنامه هوشمند مربی AI")
        val goalFocus = json.optString("goalFocus", "تنظیم‌شده بر اساس تیپ بدنی")
        val daysJson = json.getJSONArray("days")
        val builtIn = ExerciseCatalogRepository.builtInExercises

        val days = (0 until daysJson.length()).map { dIdx ->
            val dObj = daysJson.getJSONObject(dIdx)
            val exArray = dObj.getJSONArray("exercises")
            val exercises = (0 until exArray.length()).map { eIdx ->
                val eObj = exArray.getJSONObject(eIdx)
                val nameEn = eObj.optString("nameEn", "")
                val nameFa = eObj.optString("nameFa", nameEn)
                val matched = builtIn.firstOrNull {
                    it.nameEn.equals(nameEn, ignoreCase = true) ||
                        nameEn.lowercase() in it.nameEn.lowercase() ||
                        it.nameFa == nameFa
                }
                val sys = TrainingSystem.safeValueOf(eObj.optString("trainingSystem"))
                ProgramExercise(
                    exerciseId = matched?.id ?: "ai_${nameEn.replace(" ", "_")}",
                    nameFa = nameFa,
                    nameEn = nameEn,
                    muscleGroup = MuscleGroup.safeValueOf(eObj.optString("muscleGroup")).name,
                    difficulty = DifficultyLevel.safeValueOf(eObj.optString("difficulty")).name,
                    trainingSystem = sys.name,
                    sets = eObj.optLong("sets", 4L).coerceIn(1L, 12L),
                    reps = eObj.optString("reps", "15"),
                    weightKg = eObj.optDouble("weightKg", 20.0).coerceIn(0.0, 500.0),
                    restSeconds = eObj.optLong("restSeconds", sys.defaultRestSec.toLong()).coerceIn(10L, 300L),
                    demoImageUrl = matched?.imageUrls?.firstOrNull().orEmpty(),
                    demoSecondaryUrl = matched?.imageUrls?.getOrNull(1).orEmpty(),
                    instructionsFa = eObj.optString("instructionsFa", matched?.instructionsFa.orEmpty())
                )
            }
            WorkoutDay(
                dayNumber = dObj.optLong("dayNumber", (dIdx + 1).toLong()).coerceIn(1L, 7L),
                title = dObj.optString("title", "روز ${dIdx + 1}"),
                focusSummary = dObj.optString("focusSummary", ""),
                items = exercises
            )
        }

        return WorkoutProgram(
            title = title,
            goalFocus = goalFocus,
            daysPerWeek = days.size.coerceIn(1, 7).toLong(),
            days = days,
            activeFlag = true
        )
    }

    // Structured JSON Meal Plan Generator
    private val mealPlanSchema = Schema.obj(
        properties = mapOf(
            "meals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "mealSlot" to Schema.enumeration(MealSlot.entries.map { it.name }),
                        "title" to Schema.string(),
                        "calories" to Schema.integer(),
                        "proteinGrams" to Schema.integer(),
                        "carbsGrams" to Schema.integer(),
                        "fatsGrams" to Schema.integer(),
                        "notes" to Schema.string()
                    )
                )
            )
        )
    )

    suspend fun generateDailyMealPlan(
        profile: UserProfile?,
        targetCalories: Int,
        dateKey: String,
        preferenceNote: String,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ): List<MealPlanEntry> {
        val prompt = buildString {
            append("یک برنامه غذایی کامل بدنسازی برای یک روز با حدود $targetCalories کالری و غذاهای در دسترس ایرانی بساز. ")
            if (profile != null) {
                append("هدف: ${FitnessGoal.safeValueOf(profile.goal).titleFa}، ")
                append("تیپ بدنی: ${Somatotype.safeValueOf(profile.somatotype).titleFa}، ")
                append("وزن: ${profile.weightKg}kg. ")
            }
            if (preferenceNote.isNotBlank()) {
                append("توضیح کاربر: $preferenceNote. ")
            }
            append("شامل وعده‌های صبحانه، میان‌وعده، ناهار، قبل تمرین، بعد تمرین و شام باشد. ")
            append("خروجی دقیقاً JSON با آرایه meals (شامل mealSlot, title, calories, proteinGrams, carbsGrams, fatsGrams, notes) باشد.")
        }

        val jsonStr = runStructuredJsonRequest(
            aiSettings = aiSettings,
            schema = mealPlanSchema,
            promptText = prompt,
            maxTokens = 4096
        )

        val arr = extractJsonObject(jsonStr).getJSONArray("meals")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            MealPlanEntry(
                mealSlot = MealSlot.safeValueOf(o.optString("mealSlot")).name,
                title = o.optString("title", "وعده پیشنهادی"),
                calories = o.optLong("calories", 400L).coerceIn(50L, 3000L),
                proteinGrams = o.optLong("proteinGrams", 30L).coerceIn(0L, 300L),
                carbsGrams = o.optLong("carbsGrams", 45L).coerceIn(0L, 500L),
                fatsGrams = o.optLong("fatsGrams", 12L).coerceIn(0L, 200L),
                notes = o.optString("notes", ""),
                loggedDate = dateKey
            )
        }
    }

    // AI Video Form Correction via Multimodal Frame Sampling
    private val formSchema = Schema.obj(
        properties = mapOf(
            "scoreOutOf100" to Schema.integer(),
            "verdictFa" to Schema.string(),
            "strengthsFa" to Schema.array(Schema.string()),
            "mistakesFa" to Schema.array(Schema.string()),
            "injuryRisksFa" to Schema.array(Schema.string()),
            "correctionDrillsFa" to Schema.array(Schema.string())
        )
    )

    suspend fun analyzeExerciseVideoForm(
        context: Context,
        videoUri: Uri,
        exerciseName: String,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ): FormAnalysisResult {
        val frames = extractVideoKeyFrames(context, videoUri)
        require(frames.isNotEmpty()) { "خواندن فریم‌های ویدیو امکان‌پذیر نبود. لطفاً ویدیوی دیگری انتخاب کنید." }

        val instructionText = "این فریم‌های متوالی از اجرای حرکت «$exerciseName» توسط ورزشکار است. " +
            "تکنیک، زاویه ستون فقرات، وضعیت زانوها/آرنج‌ها، دامنه حرکتی و تعادل را تحلیل بیومکانیکی کن " +
            "و به زبان فارسی نمره از ۱۰۰، نقاط قوت، خطاهای فرم، ریسک‌های آسیب و تمرین‌های اصلاحی دقیق بده. " +
            "خروجی دقیقاً JSON با کلیدهای scoreOutOf100, verdictFa, strengthsFa, mistakesFa, injuryRisksFa, correctionDrillsFa باشد."

        val jsonStr = when {
            aiSettings.provider == AiProvider.OPENAI_CHATGPT && aiSettings.openaiKey.isNotBlank() -> {
                callOpenAiVisionJson(aiSettings.openaiKey.trim(), instructionText, frames)
            }
            aiSettings.provider == AiProvider.GEMINI_PERSONAL && aiSettings.personalGeminiKey.isNotBlank() -> {
                callPersonalGeminiVisionJson(aiSettings.personalGeminiKey.trim(), instructionText, frames)
            }
            else -> {
                val primary = jsonModel(formSchema, PRIMARY_MODEL, ThinkingLevel.LOW, 4096)
                val fallback = jsonModel(formSchema, FALLBACK_MODEL, ThinkingLevel.MINIMAL, 4096)
                val prompt = content {
                    text(instructionText)
                    frames.forEach { bmp -> image(bmp) }
                }
                runWithFallback(primary, fallback) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        sb.append(chunk.text.orEmpty())
                    }
                    sb.toString()
                }
            }
        }

        val json = extractJsonObject(jsonStr)
        return FormAnalysisResult(
            scoreOutOf100 = json.optInt("scoreOutOf100", 78).coerceIn(0, 100),
            exerciseName = exerciseName,
            verdictFa = json.optString("verdictFa", "اجرا قابل قبول است اما نیاز به اصلاح جزیی دارد."),
            strengthsFa = jsonArrayToList(json, "strengthsFa"),
            mistakesFa = jsonArrayToList(json, "mistakesFa"),
            injuryRisksFa = jsonArrayToList(json, "injuryRisksFa"),
            correctionDrillsFa = jsonArrayToList(json, "correctionDrillsFa")
        )
    }

    private suspend fun extractVideoKeyFrames(context: Context, uri: Uri): List<Bitmap> =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val durationMs = durationStr?.toLongOrNull()?.coerceAtLeast(1000L) ?: 4000L
                val sampleCount = 6
                val bitmaps = mutableListOf<Bitmap>()
                for (i in 0 until sampleCount) {
                    val timeUs = ((durationMs * i) / (sampleCount - 1).coerceAtLeast(1)) * 1000L
                    val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (frame != null) {
                        val maxDim = 640
                        val scale = minOf(
                            maxDim.toFloat() / frame.width.coerceAtLeast(1),
                            maxDim.toFloat() / frame.height.coerceAtLeast(1),
                            1f
                        )
                        val scaled = if (scale < 1f) {
                            frame.scale(
                                width = (frame.width * scale).toInt().coerceAtLeast(1),
                                height = (frame.height * scale).toInt().coerceAtLeast(1),
                                filter = true
                            )
                        } else frame
                        bitmaps.add(scaled)
                    }
                }
                bitmaps
            } catch (e: Exception) {
                Log.e(TAG, "Failed extracting frames from video URI", e)
                emptyList()
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    // AI Exercise & Demo GIF/Image Lookup backed by Free Exercise DB + Wger
    private val lookupSchema = Schema.obj(
        properties = mapOf(
            "nameFa" to Schema.string(),
            "nameEn" to Schema.string(),
            "searchKeywords" to Schema.array(Schema.string()),
            "muscleGroup" to Schema.enumeration(MuscleGroup.entries.map { it.name }),
            "difficulty" to Schema.enumeration(DifficultyLevel.entries.map { it.name }),
            "equipmentFa" to Schema.string(),
            "instructionsFa" to Schema.string()
        )
    )

    suspend fun findExerciseWithDemo(
        query: String,
        aiSettings: AiAccountSettings = AiAccountSettings()
    ): ExerciseLookupResult {
        val prompt = "ورزشکار درباره حرکت بدنسازی «$query» جستجو کرده است. " +
            "نام دقیق فارسی، نام استاندارد انگلیسی در دیتابیس‌های جهانی بدنسازی (مثل Free Exercise DB)، " +
            "۳ کلمه کلیدی انگلیسی برای جستجوی تصویر/گیف حرکت، عضله هدف، سطح دشواری، وسیله مورد نیاز و آموزش کوتاه اجرای صحیح به فارسی را برگردان. " +
            "خروجی دقیقاً JSON با کلیدهای nameFa, nameEn, searchKeywords, muscleGroup, difficulty, equipmentFa, instructionsFa باشد."

        val jsonStr = runStructuredJsonRequest(
            aiSettings = aiSettings,
            schema = lookupSchema,
            promptText = prompt,
            maxTokens = 2048
        )

        val json = extractJsonObject(jsonStr)
        val nameFa = json.optString("nameFa", query)
        val nameEn = json.optString("nameEn", query)
        val keywords = jsonArrayToList(json, "searchKeywords").ifEmpty { listOf(nameEn) }
        val muscle = MuscleGroup.safeValueOf(json.optString("muscleGroup"))
        val level = DifficultyLevel.safeValueOf(json.optString("difficulty"))
        val equipment = json.optString("equipmentFa", "باشگاهی")
        val instructions = json.optString("instructionsFa", "")

        val localMatches = ExerciseCatalogRepository.builtInExercises.filter {
            nameEn.lowercase() in it.nameEn.lowercase() ||
                keywords.any { kw -> kw.lowercase() in it.nameEn.lowercase() } ||
                query in it.nameFa
        }
        val remoteMatches = ExerciseCatalogRepository.searchRemoteByEnglishKeywords(keywords + nameEn)
        val combined = (localMatches + remoteMatches).distinctBy { it.nameEn.lowercase() }.take(6)
            .map { tmpl ->
                if (tmpl.nameFa == tmpl.nameEn) {
                    tmpl.copy(nameFa = "$nameFa (${tmpl.nameEn})", instructionsFa = instructions.ifBlank { tmpl.instructionsFa })
                } else tmpl
            }

        return ExerciseLookupResult(
            nameFa = nameFa,
            nameEn = nameEn,
            muscleGroup = muscle,
            difficulty = level,
            equipmentFa = equipment,
            instructionsFa = instructions,
            matchedTemplates = combined
        )
    }

    private suspend fun runStructuredJsonRequest(
        aiSettings: AiAccountSettings,
        schema: Schema,
        promptText: String,
        maxTokens: Int
    ): String {
        return when {
            aiSettings.provider == AiProvider.OPENAI_CHATGPT -> {
                val key = aiSettings.openaiKey.trim()
                require(key.isNotBlank()) { "برای استفاده از ChatGPT ابتدا کلید API را در بخش حساب‌های هوش مصنوعی وارد کنید." }
                callOpenAiCompatibleJson(
                    endpoint = "https://api.openai.com/v1/chat/completions",
                    model = "gpt-4o-mini",
                    apiKey = key,
                    prompt = promptText
                )
            }
            aiSettings.provider == AiProvider.DEEPSEEK -> {
                val key = aiSettings.deepseekKey.trim()
                require(key.isNotBlank()) { "برای استفاده از DeepSeek ابتدا کلید API را در بخش حساب‌های هوش مصنوعی وارد کنید." }
                callOpenAiCompatibleJson(
                    endpoint = "https://api.deepseek.com/chat/completions",
                    model = "deepseek-chat",
                    apiKey = key,
                    prompt = promptText
                )
            }
            aiSettings.provider == AiProvider.GEMINI_PERSONAL && aiSettings.personalGeminiKey.isNotBlank() -> {
                callPersonalGeminiText(
                    apiKey = aiSettings.personalGeminiKey.trim(),
                    prompt = promptText,
                    expectJson = true
                )
            }
            else -> {
                val primary = jsonModel(schema, PRIMARY_MODEL, ThinkingLevel.LOW, maxTokens)
                val fallback = jsonModel(schema, FALLBACK_MODEL, ThinkingLevel.MINIMAL, maxTokens)
                runWithFallback(primary, fallback) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(promptText).collect { chunk ->
                        sb.append(chunk.text.orEmpty())
                    }
                    sb.toString()
                }
            }
        }
    }

    private fun streamOpenAiCompatibleChat(
        endpoint: String,
        model: String,
        apiKey: String,
        contextSummary: String,
        history: List<Pair<String, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemText()))
            if (contextSummary.isNotBlank()) {
                put(JSONObject().put("role", "user").put("content", "اطلاعات پروفایل من: $contextSummary"))
            }
            history.takeLast(8).forEach { (role, text) ->
                val openAiRole = if (role == "model") "assistant" else "user"
                put(JSONObject().put("role", openAiRole).put("content", text))
            }
            put(JSONObject().put("role", "user").put("content", userMessage))
        }

        val bodyJson = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("stream", true)

        val accumulated = StringBuilder()
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty().take(180)
                    throw IllegalStateException("خطای ارتباط (${resp.code}): $err")
                }
                val source = resp.body?.source() ?: throw IllegalStateException("پاسخ خالی از سرور")
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (line.startsWith("data:")) {
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        runCatching {
                            val obj = JSONObject(data)
                            val delta = obj.getJSONArray("choices")
                                .getJSONObject(0)
                                .getJSONObject("delta")
                                .optString("content", "")
                            if (delta.isNotEmpty()) {
                                accumulated.append(delta)
                            }
                        }
                    }
                }
            }
        }
        emit(accumulated.toString())
    }

    private suspend fun callOpenAiCompatibleJson(
        endpoint: String,
        model: String,
        apiKey: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val bodyJson = JSONObject()
            .put("model", model)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", "${systemText()} فقط JSON معتبر برگردان."))
                    .put(JSONObject().put("role", "user").put("content", prompt))
            )

        val req = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("خطای API (${resp.code}): ${raw.take(200)}")
            }
            val root = JSONObject(raw)
            root.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    }

    private suspend fun callOpenAiVisionJson(
        apiKey: String,
        prompt: String,
        frames: List<Bitmap>
    ): String = withContext(Dispatchers.IO) {
        val contentArr = JSONArray().put(JSONObject().put("type", "text").put("text", prompt))
        frames.take(4).forEach { bmp ->
            val b64 = bitmapToBase64(bmp)
            contentArr.put(
                JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$b64"))
            )
        }

        val bodyJson = JSONObject()
            .put("model", "gpt-4o-mini")
            .put("response_format", JSONObject().put("type", "json_object"))
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", "${systemText()} فقط JSON معتبر برگردان."))
                    .put(JSONObject().put("role", "user").put("content", contentArr))
            )

        val req = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("خطای OpenAI (${resp.code}): ${raw.take(200)}")
            JSONObject(raw).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    }

    private suspend fun callPersonalGeminiText(
        apiKey: String,
        prompt: String,
        expectJson: Boolean
    ): String = withContext(Dispatchers.IO) {
        val genCfg = JSONObject()
        if (expectJson) genCfg.put("responseMimeType", "application/json")
        val bodyJson = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText())))
            )
            .put(
                "contents",
                JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
            )
            .put("generationConfig", genCfg)

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val req = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("خطای جمنای شخصی (${resp.code}): ${raw.take(200)}")
            val root = JSONObject(raw)
            root.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        }
    }

    private suspend fun callPersonalGeminiVisionJson(
        apiKey: String,
        prompt: String,
        frames: List<Bitmap>
    ): String = withContext(Dispatchers.IO) {
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        frames.take(6).forEach { bmp ->
            parts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", "image/jpeg")
                        .put("data", bitmapToBase64(bmp))
                )
            )
        }
        val bodyJson = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText()))))
            .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val req = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("خطای جمنای شخصی (${resp.code}): ${raw.take(200)}")
            JSONObject(raw)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        }
    }

    private fun bitmapToBase64(bmp: Bitmap): String {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 75, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        val clean = if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
        return JSONObject(clean)
    }

    private fun jsonArrayToList(json: JSONObject, key: String): List<String> {
        val arr = json.optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
    }
}
