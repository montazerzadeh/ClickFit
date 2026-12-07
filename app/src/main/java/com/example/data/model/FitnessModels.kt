package com.example.data.model

import androidx.annotation.Keep
import com.squareup.moshi.JsonClass
import kotlin.math.pow
import kotlin.math.roundToInt

enum class MuscleGroup(val titleFa: String, val keyEn: String) {
    CHEST("سینه", "chest"),
    BACK("پشت و زیربغل", "back"),
    SHOULDERS("سرشانه", "shoulders"),
    BICEPS("جلو بازو", "biceps"),
    TRICEPS("پشت بازو", "triceps"),
    LEGS("پا و باسن", "legs"),
    ABS("شکم و مرکزی", "abs"),
    FOREARMS("ساعد", "forearms");

    companion object {
        fun safeValueOf(raw: String?): MuscleGroup =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.keyEn.equals(raw, ignoreCase = true) } ?: CHEST
    }
}

enum class DifficultyLevel(val titleFa: String) {
    BEGINNER("مبتدی"),
    INTERMEDIATE("متوسط"),
    ADVANCED("حرفه‌ای");

    companion object {
        fun safeValueOf(raw: String?): DifficultyLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INTERMEDIATE
    }
}

enum class AthleteTier(
    val titleFa: String,
    val subtitleFa: String,
    val weightMultiplier: Double,
    val baseSets: Long,
    val exercisesPerDay: Int,
    val defaultReps: String
) {
    BEGINNER(
        titleFa = "مبتدی",
        subtitleFa = "۳ تا ۴ حرکت • ۳ ست • وزنه سبک • ۱۵ تکرار",
        weightMultiplier = 0.55,
        baseSets = 3L,
        exercisesPerDay = 3,
        defaultReps = "15"
    ),
    INTERMEDIATE(
        titleFa = "متوسط",
        subtitleFa = "۴ تا ۵ حرکت • ۳ تا ۴ ست • وزنه متعادل • ۱۵ تکرار",
        weightMultiplier = 0.80,
        baseSets = 4L,
        exercisesPerDay = 4,
        defaultReps = "15"
    ),
    SEMI_PRO(
        titleFa = "نیمه‌حرفه‌ای",
        subtitleFa = "۵ تا ۶ حرکت • ۴ ست • وزنه سنگین + سوپرست و دراپ‌ست",
        weightMultiplier = 1.05,
        baseSets = 4L,
        exercisesPerDay = 5,
        defaultReps = "15"
    ),
    ADVANCED(
        titleFa = "حرفه‌ای",
        subtitleFa = "۶ حرکت • ۴ تا ۵ ست • حداکثر وزنه + FST-7، سوپرست و RP",
        weightMultiplier = 1.30,
        baseSets = 5L,
        exercisesPerDay = 6,
        defaultReps = "15"
    );

    companion object {
        fun safeValueOf(raw: String?): AthleteTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INTERMEDIATE
    }
}

enum class AiProvider(
    val titleFa: String,
    val shortTitleFa: String,
    val portalUrl: String,
    val registerHintFa: String
) {
    GEMINI_BUILTIN(
        titleFa = "جمنای آماده (کلیک فیت)",
        shortTitleFa = "جمنای آماده",
        portalUrl = "https://aistudio.google.com/apikey",
        registerHintFa = "بدون نیاز به کلید؛ متصل به جمنای ابری کلیک فیت"
    ),
    GEMINI_PERSONAL(
        titleFa = "جمنای با حساب جیمیل / کلید شخصی",
        shortTitleFa = "جمنای + جیمیل",
        portalUrl = "https://aistudio.google.com/apikey",
        registerHintFa = "اتصال جیمیل یا وارد کردن کلید شخصی Google AI Studio"
    ),
    OPENAI_CHATGPT(
        titleFa = "چت‌جی‌پی‌تی (OpenAI)",
        shortTitleFa = "ChatGPT",
        portalUrl = "https://platform.openai.com/api-keys",
        registerHintFa = "ورود یا ثبت‌نام در OpenAI و دریافت کلید API"
    ),
    DEEPSEEK(
        titleFa = "دیپ‌سیک (DeepSeek)",
        shortTitleFa = "DeepSeek",
        portalUrl = "https://platform.deepseek.com/api_keys",
        registerHintFa = "ورود یا ثبت‌نام در DeepSeek و دریافت کلید API"
    );

    companion object {
        fun safeValueOf(raw: String?): AiProvider =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GEMINI_BUILTIN
    }
}

enum class TrainingSystem(
    val titleFa: String,
    val badgeFa: String,
    val defaultRestSec: Int,
    val descriptionFa: String
) {
    STANDARD(
        titleFa = "ست استاندارد",
        badgeFa = "عادی",
        defaultRestSec = 90,
        descriptionFa = "اجرای کلاسیک با استراحت کامل بین ست‌ها برای قدرت و هایپرتروفی."
    ),
    SUPERSET(
        titleFa = "سوپر ست (Superset)",
        badgeFa = "سوپرست",
        defaultRestSec = 75,
        descriptionFa = "اجرای دو حرکت پشت‌سرهم بدون استراحت، سپس استراحت بین دورها."
    ),
    DROP_SET(
        titleFa = "دراپ ست (Drop Set)",
        badgeFa = "دراپ‌ست",
        defaultRestSec = 90,
        descriptionFa = "رسیدن به ناتوانی و کاهش فوری ۲۰ تا ۳۰ درصدی وزنه بدون مکث."
    ),
    REST_PAUSE(
        titleFa = "رست پاز (Rest-Pause / RP)",
        badgeFa = "RP",
        defaultRestSec = 20,
        descriptionFa = "توقف کوتاه ۱۵ تا ۲۰ ثانیه‌ای بعد از ناتوانی و ادامه تکرارهای اضافه."
    ),
    FST7(
        titleFa = "سیستم FST-7",
        badgeFa = "FST-7",
        defaultRestSec = 35,
        descriptionFa = "۷ ست متوالی با استراحت دقیق ۳۰ تا ۴۵ ثانیه و کشش فاشیا در پایان."
    ),
    PYRAMID(
        titleFa = "هرمی (Pyramid)",
        badgeFa = "هرمی",
        defaultRestSec = 90,
        descriptionFa = "افزایش تدریجی وزنه همراه با کاهش تعداد تکرارها در هر ست."
    );

    companion object {
        fun safeValueOf(raw: String?): TrainingSystem =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class Somatotype(
    val titleFa: String,
    val summaryFa: String,
    val trainingTipsFa: List<String>,
    val nutritionTipsFa: List<String>,
    val recommendedSystems: String
) {
    ECTOMORPH(
        titleFa = "اکتومورف (لاغر و کشیده)",
        summaryFa = "متابولیسم بسیار سریع، مفاصل باریک و سخت‌تر وزن گرفتن؛ تمرکز روی حرکات چندمفصلی سنگین.",
        trainingTipsFa = listOf(
            "حجم تمرین متوسط (۱۲ تا ۱۶ ست برای عضلات بزرگ) و پرهیز از تمرین‌زدگی",
            "استراحت ۹۰ تا ۱۲۰ ثانیه‌ای بین ست‌های سنگین برای ریکاوری عصبی",
            "اولویت با حرکات پایه (اسکوات، پرس سینه، ددلیفت، بارفیکس) در بازه ۶ تا ۱۰ تکرار",
            "محدود کردن هوازی شدید به حداکثر ۱ تا ۲ جلسه کوتاه در هفته"
        ),
        nutritionTipsFa = listOf(
            "مازاد کالری ۳۰۰ تا ۵۰۰ کالری روزانه با وعده‌های منظم هر ۳ ساعت",
            "دریافت کربوهیدرات بالا (۴ تا ۶ گرم به ازای هر کیلوگرم وزن)",
            "پروتئین ۱.۸ تا ۲.۲ گرم به ازای هر کیلوگرم و چربی سالم (آجیل، روغن زیتون)"
        ),
        recommendedSystems = "استاندارد سنگین و هرمی"
    ),
    MESOMORPH(
        titleFa = "مزومورف (ورزشکاری و عضلانی)",
        summaryFa = "ساختار استخوانی متوازن، شانه‌های پهن و پاسخ عالی به تمرین؛ مناسب برای سیستم‌های شدت بالا.",
        trainingTipsFa = listOf(
            "ترکیب ایده‌آل حرکات قدرتی (۶ تا ۸ تکرار) و هایپرتروفی (۱۰ تا ۱۵ تکرار)",
            "پاسخ فوق‌العاده به سیستم‌های FST-7، سوپرست و دراپ‌ست در حرکات پایانی",
            "استراحت استاندارد ۶۰ تا ۹۰ ثانیه بین ست‌ها و تنوع زاویه هر ۴ تا ۶ هفته",
            "هوازی متعادل ۲ تا ۳ جلسه در هفته برای حفظ کات و سلامت قلب"
        ),
        nutritionTipsFa = listOf(
            "تعادل دقیق درشت‌مغذی‌ها (۴۰٪ کربوهیدرات، ۳۰٪ پروتئین، ۳۰٪ چربی)",
            "تنظیم کالری هوشمند بر اساس دوره حجم یا کات بدون نوسان شدید",
            "تمرکز کربوهیدرات‌های پیچیده در وعده قبل و بعد از تمرین"
        ),
        recommendedSystems = "FST-7، سوپرست و دراپ‌ست"
    ),
    ENDOMORPH(
        titleFa = "اندومورف (مستعد ذخیره چربی و قدرت بالا)",
        summaryFa = "قدرت بدنی طبیعی بالا اما متابولیسم کندتر؛ نیاز به چگالی تمرینی بالا و کنترل کربوهیدرات.",
        trainingTipsFa = listOf(
            "استفاده هوشمندانه از سوپرست، جاینت‌ست و استراحت‌های کوتاه‌تر (۴۵ تا ۶۰ ثانیه)",
            "افزایش شدت تمرین با سیستم رست‌پاز (RP) برای بالا نگه داشتن ضربان قلب",
            "اجرای ۳ تا ۴ جلسه هوازی HIIT یا LISS در کنار تمرینات مقاومتی",
            "تکرارهای کنترل‌شده ۱۰ تا ۱۵ تایی با تمرکز بر تنش مداوم عضله"
        ),
        nutritionTipsFa = listOf(
            "کاهش کربوهیدرات‌های ساده و زمان‌بندی کربوهیدرات فقط اطراف تمرین",
            "پروتئین بالا (۲ تا ۲.۴ گرم/کیلوگرم) برای حفظ عضله و سیری طولانی‌تر",
            "فیبر بالا از سبزیجات و چربی‌های مفید کنترل‌شده"
        ),
        recommendedSystems = "سوپرست، رست‌پاز (RP) و FST-7"
    ),
    UNKNOWN(
        titleFa = "تعیین‌نشده",
        summaryFa = "برای دریافت توصیه‌های اختصاصی تیپ بدنی، آزمون کوتاه تیپ بدنی را انجام دهید.",
        trainingTipsFa = listOf("تمرین متعادل ۳ تا ۵ روز در هفته با پیشرفت تدریجی وزنه"),
        nutritionTipsFa = listOf("دریافت کافی پروتئین و آب در طول روز"),
        recommendedSystems = "استاندارد"
    );

    companion object {
        fun safeValueOf(raw: String?): Somatotype =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class FitnessGoal(val titleFa: String, val calorieAdjustment: Int) {
    BULK("افزایش حجم عضلانی", 350),
    CUT("کاهش چربی و کات", -450),
    MAINTAIN("تثبیت وزن و تناسب", 0);

    companion object {
        fun safeValueOf(raw: String?): FitnessGoal =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MAINTAIN
    }
}

enum class Gender(val titleFa: String) {
    MALE("مرد"),
    FEMALE("زن");

    companion object {
        fun safeValueOf(raw: String?): Gender =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MALE
    }
}

enum class ActivityLevel(val titleFa: String, val multiplier: Double) {
    SEDENTARY("کم‌تحرک (بدون ورزش)", 1.2),
    LIGHT("سبک (۱ تا ۲ روز در هفته)", 1.375),
    MODERATE("متوسط (۳ تا ۴ روز در هفته)", 1.55),
    ACTIVE("فعال (۵ تا ۶ روز تمرین بدنسازی)", 1.725),
    ATHLETE("حرفه‌ای (تمرین سنگین روزانه)", 1.9);

    companion object {
        fun safeValueOf(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERATE
    }
}

enum class MealSlot(val titleFa: String) {
    BREAKFAST("صبحانه"),
    SNACK_AM("میان‌وعده صبح"),
    LUNCH("ناهار"),
    PRE_WORKOUT("قبل تمرین"),
    POST_WORKOUT("بعد تمرین"),
    DINNER("شام");

    companion object {
        fun safeValueOf(raw: String?): MealSlot =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LUNCH
    }
}

@Keep
data class UserProfile(
    val id: String = "local_athlete",
    val firstName: String = "",
    val lastName: String = "",
    val avatarUri: String = "",
    val age: Long = 26L,
    val gender: String = Gender.MALE.name,
    val heightCm: Double = 178.0,
    val weightKg: Double = 78.0,
    val activityLevel: String = ActivityLevel.ACTIVE.name,
    val somatotype: String = Somatotype.MESOMORPH.name,
    val goal: String = FitnessGoal.BULK.name,
    val athleteTier: String = AthleteTier.INTERMEDIATE.name,
    val selectedThemeId: String = "violet",
    val onboardingCompleted: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val displayName: String
        get() = "$firstName $lastName".trim().ifBlank { "ورزشکار کلیک فیت" }
}

@Keep
@JsonClass(generateAdapter = true)
data class ProgramExercise(
    val exerciseId: String = "",
    val nameFa: String = "",
    val nameEn: String = "",
    val muscleGroup: String = MuscleGroup.CHEST.name,
    val difficulty: String = DifficultyLevel.INTERMEDIATE.name,
    val trainingSystem: String = TrainingSystem.STANDARD.name,
    val supersetPartnerId: String = "",
    val supersetPartnerName: String = "",
    val supersetPartnerMuscle: String = "",
    val supersetPartnerImageUrl: String = "",
    val supersetPartnerSecondaryUrl: String = "",
    val supersetPartnerInstructions: String = "",
    val supersetPartnerWeightKg: Double = 15.0,
    val supersetPartnerReps: String = "15",
    val sets: Long = 4L,
    val reps: String = "15",
    val weightKg: Double = 20.0,
    val restSeconds: Long = 90L,
    val dropSteps: Long = 2L,
    val demoImageUrl: String = "",
    val demoSecondaryUrl: String = "",
    val instructionsFa: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class WorkoutDay(
    val dayNumber: Long = 1L,
    val title: String = "روز اول",
    val focusSummary: String = "",
    val items: List<ProgramExercise> = emptyList()
)

@Keep
data class WorkoutProgram(
    val id: String = "",
    val title: String = "",
    val goalFocus: String = "",
    val daysPerWeek: Long = 4L,
    val days: List<WorkoutDay> = emptyList(),
    val activeFlag: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Keep
data class WorkoutSessionLog(
    val id: String = "",
    val programId: String = "",
    val programTitle: String = "",
    val dayTitle: String = "",
    val durationSeconds: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val totalSets: Long = 0L,
    val avgHeartRate: Long = 0L,
    val maxHeartRate: Long = 0L,
    val caloriesBurned: Long = 0L,
    val muscleSetsMap: Map<String, Long> = emptyMap(),
    val quickNote: String = "",
    val pumpRating: Long = 4L,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Keep
data class MealPlanEntry(
    val id: String = "",
    val mealSlot: String = MealSlot.LUNCH.name,
    val title: String = "",
    val grams: Int = 0,
    val calories: Long = 0L,
    val proteinGrams: Long = 0L,
    val carbsGrams: Long = 0L,
    val fatsGrams: Long = 0L,
    val notes: String = "",
    val loggedDate: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Keep
data class BodyMetricEntry(
    val id: String = "",
    val weightKg: Double = 75.0,
    val bodyFatPercent: Double = 16.0,
    val idealWeightKg: Double = 73.0,
    val bmi: Double = 23.0,
    val somatotype: String = Somatotype.MESOMORPH.name,
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Keep
data class CustomExercise(
    val id: String = "",
    val nameFa: String = "",
    val nameEn: String = "",
    val muscleGroup: String = MuscleGroup.CHEST.name,
    val difficulty: String = DifficultyLevel.INTERMEDIATE.name,
    val equipment: String = "",
    val instructions: String = "",
    val demoImageUrl: String = "",
    val demoSecondaryUrl: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Keep
data class SupplementEntry(
    val id: String = "",
    val nameFa: String = "",
    val categoryFa: String = "مکمل ورزشی",
    val dosage: String = "۱ اسکوپ",
    val timingLabelFa: String = "بعد تمرین",
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val notes: String = "",
    val lastTakenDate: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class BodyAnalysisResult(
    val bmi: Double,
    val bmiCategoryFa: String,
    val idealWeightKg: Double,
    val healthyRangeMinKg: Double,
    val healthyRangeMaxKg: Double,
    val weightDeltaKg: Double,
    val statusSummaryFa: String,
    val estimatedBodyFatPercent: Double,
    val bmr: Int,
    val tdee: Int,
    val targetCalories: Int,
    val proteinTargetGrams: Int,
    val carbsTargetGrams: Int,
    val fatsTargetGrams: Int
)

object BodyCalculator {
    fun analyze(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: Gender,
        activityLevel: ActivityLevel,
        goal: FitnessGoal
    ): BodyAnalysisResult {
        val hMeters = (heightCm / 100.0).coerceAtLeast(1.0)
        val bmi = (weightKg / hMeters.pow(2.0))
        val roundedBmi = (bmi * 10.0).roundToInt() / 10.0

        val bmiCategory = when {
            bmi < 18.5 -> "کمبود وزن"
            bmi < 25.0 -> "نرمال و متناسب"
            bmi < 30.0 -> "اضافه وزن"
            else -> "چاقی"
        }

        val inchesOverFiveFeet = ((heightCm - 152.4) / 2.54).coerceAtLeast(0.0)
        val devineIdeal = if (gender == Gender.MALE) {
            50.0 + 2.3 * inchesOverFiveFeet
        } else {
            45.5 + 2.3 * inchesOverFiveFeet
        }
        val idealWeight = (devineIdeal * 10.0).roundToInt() / 10.0
        val healthyMin = (18.5 * hMeters.pow(2.0) * 10.0).roundToInt() / 10.0
        val healthyMax = (24.9 * hMeters.pow(2.0) * 10.0).roundToInt() / 10.0
        val delta = ((weightKg - idealWeight) * 10.0).roundToInt() / 10.0

        val statusSummary = when {
            delta > 1.5 -> "حدود ${delta} کیلوگرم بالاتر از وزن ایده‌آل (اضافه وزن)"
            delta < -1.5 -> "حدود ${kotlin.math.abs(delta)} کیلوگرم کمتر از وزن ایده‌آل (کمبود وزن)"
            else -> "شما در محدوده وزن ایده‌آل قرار دارید!"
        }

        val sexFactor = if (gender == Gender.MALE) 1 else 0
        val bodyFat = ((1.20 * bmi) + (0.23 * age) - (10.8 * sexFactor) - 5.4)
            .coerceIn(4.0, 55.0)
        val roundedBodyFat = (bodyFat * 10.0).roundToInt() / 10.0

        val bmrDouble = if (gender == Gender.MALE) {
            (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) + 5.0
        } else {
            (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) - 161.0
        }
        val bmr = bmrDouble.roundToInt().coerceAtLeast(900)
        val tdee = (bmr * activityLevel.multiplier).roundToInt()
        val targetCalories = (tdee + goal.calorieAdjustment).coerceAtLeast(1200)

        val proteinGrams = (weightKg * if (goal == FitnessGoal.CUT) 2.2 else 2.0).roundToInt()
        val fatsGrams = ((targetCalories * 0.25) / 9.0).roundToInt()
        val carbsGrams = ((targetCalories - (proteinGrams * 4) - (fatsGrams * 9)).coerceAtLeast(200) / 4.0).roundToInt()

        return BodyAnalysisResult(
            bmi = roundedBmi,
            bmiCategoryFa = bmiCategory,
            idealWeightKg = idealWeight,
            healthyRangeMinKg = healthyMin,
            healthyRangeMaxKg = healthyMax,
            weightDeltaKg = delta,
            statusSummaryFa = statusSummary,
            estimatedBodyFatPercent = roundedBodyFat,
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCalories,
            proteinTargetGrams = proteinGrams,
            carbsTargetGrams = carbsGrams,
            fatsTargetGrams = fatsGrams
        )
    }

    fun estimateCaloriesPerMinute(
        heartRateBpm: Int,
        weightKg: Double,
        age: Int,
        gender: Gender
    ): Double {
        if (heartRateBpm <= 40) return 0.0
        val kcalPerMin = if (gender == Gender.MALE) {
            ((-55.0969 + (0.6309 * heartRateBpm) + (0.1988 * weightKg) + (0.2017 * age)) / 4.184)
        } else {
            ((-20.4022 + (0.4472 * heartRateBpm) - (0.1263 * weightKg) + (0.074 * age)) / 4.184)
        }
        return kcalPerMin.coerceIn(1.0, 25.0)
    }

    fun calculateOneRepMax(weightKg: Double, reps: Int): Double {
        if (reps <= 1) return weightKg
        return (weightKg * (1.0 + reps / 30.0) * 10.0).roundToInt() / 10.0
    }
}
