package com.example.data.catalog

import com.example.data.model.AthleteTier
import com.example.data.model.DifficultyLevel
import com.example.data.model.MuscleGroup
import com.example.data.model.ProgramExercise
import com.example.data.model.TrainingSystem
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val FREE_EXERCISE_DB_BASE =
    "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/"
private const val FREE_EXERCISE_IMG_PREFIX =
    "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"

@JsonClass(generateAdapter = true)
data class RemoteExerciseDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "level") val level: String? = null,
    @Json(name = "equipment") val equipment: String? = null,
    @Json(name = "primaryMuscles") val primaryMuscles: List<String> = emptyList(),
    @Json(name = "secondaryMuscles") val secondaryMuscles: List<String> = emptyList(),
    @Json(name = "instructions") val instructions: List<String> = emptyList(),
    @Json(name = "images") val images: List<String> = emptyList()
)

interface FreeExerciseDbApi {
    @GET("dist/exercises.json")
    suspend fun fetchAllExercises(): List<RemoteExerciseDto>
}

@JsonClass(generateAdapter = true)
data class WgerExerciseSearchResponse(
    @Json(name = "suggestions") val suggestions: List<WgerSuggestion> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WgerSuggestion(
    @Json(name = "value") val value: String = "",
    @Json(name = "data") val data: WgerSuggestionData? = null
)

@JsonClass(generateAdapter = true)
data class WgerSuggestionData(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "base_id") val baseId: Int = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "category") val category: String = "",
    @Json(name = "image") val image: String? = null
)

interface WgerApi {
    @GET("api/v2/exercise/search/")
    suspend fun searchExercises(
        @Query("term") term: String,
        @Query("language") language: String = "english",
        @Query("format") format: String = "json"
    ): WgerExerciseSearchResponse
}

data class ExerciseTemplate(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val muscleGroup: MuscleGroup,
    val difficulty: DifficultyLevel,
    val equipmentFa: String,
    val defaultReps: String,
    val defaultRestSec: Int,
    val instructionsFa: String,
    val imageUrls: List<String>
) {
    fun smartDefaultWeightKg(tier: AthleteTier = AthleteTier.INTERMEDIATE): Double {
        val en = nameEn.lowercase()
        val eq = equipmentFa.lowercase()
        if ("وزن بدن" in eq || "pushup" in en || "plank" in en || "leg raise" in en || "dips" in en) {
            return 0.0
        }
        val base = when {
            "leg press" in en -> 100.0
            "squat" in en || "deadlift" in en -> 60.0
            "bench press" in en || "lat pulldown" in en || "barbell row" in en || "cable row" in en -> 45.0
            "leg extension" in en -> 35.0
            "dumbbell row" in en || "barbell curl" in en || "lying triceps" in en || "shoulder press" in en || "pushdown" in en -> 22.5
            "incline dumbbell press" in en -> 20.0
            else -> 12.5
        }
        val scaled = base * tier.weightMultiplier
        val rounded = ((scaled / 2.5).roundToInt() * 2.5).coerceAtLeast(2.5)
        return rounded
    }

    fun toProgramExercise(
        trainingSystem: TrainingSystem = TrainingSystem.STANDARD,
        tier: AthleteTier = AthleteTier.INTERMEDIATE,
        sets: Long = tier.baseSets,
        weightKg: Double = smartDefaultWeightKg(tier),
        reps: String = "15",
        supersetPartner: ExerciseTemplate? = null
    ): ProgramExercise = ProgramExercise(
        exerciseId = id,
        nameFa = nameFa,
        nameEn = nameEn,
        muscleGroup = muscleGroup.name,
        difficulty = difficulty.name,
        trainingSystem = trainingSystem.name,
        supersetPartnerId = supersetPartner?.id.orEmpty(),
        supersetPartnerName = supersetPartner?.nameFa.orEmpty(),
        supersetPartnerMuscle = supersetPartner?.muscleGroup?.name.orEmpty(),
        supersetPartnerImageUrl = supersetPartner?.imageUrls?.firstOrNull().orEmpty(),
        supersetPartnerSecondaryUrl = supersetPartner?.imageUrls?.getOrNull(1).orEmpty(),
        supersetPartnerInstructions = supersetPartner?.instructionsFa.orEmpty(),
        supersetPartnerWeightKg = supersetPartner?.smartDefaultWeightKg(tier) ?: 0.0,
        supersetPartnerReps = reps,
        sets = if (trainingSystem == TrainingSystem.FST7) 7L else sets,
        reps = reps,
        weightKg = weightKg,
        restSeconds = trainingSystem.defaultRestSec.toLong(),
        demoImageUrl = imageUrls.firstOrNull().orEmpty(),
        demoSecondaryUrl = imageUrls.getOrNull(1).orEmpty(),
        instructionsFa = instructionsFa
    )
}

object ExerciseCatalogRepository {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val freeExerciseApi: FreeExerciseDbApi by lazy {
        Retrofit.Builder()
            .baseUrl(FREE_EXERCISE_DB_BASE)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FreeExerciseDbApi::class.java)
    }

    private val wgerApi: WgerApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://wger.de/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WgerApi::class.java)
    }

    @Volatile
    private var cachedRemoteExercises: List<RemoteExerciseDto>? = null

    suspend fun getRemoteCatalog(): List<RemoteExerciseDto> {
        cachedRemoteExercises?.let { return it }
        return try {
            val list = freeExerciseApi.fetchAllExercises()
            cachedRemoteExercises = list
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun searchRemoteByEnglishKeywords(keywords: List<String>): List<ExerciseTemplate> {
        val remote = getRemoteCatalog()
        val lowerTerms = keywords.map { it.trim().lowercase() }.filter { it.isNotBlank() }
        val results = mutableListOf<ExerciseTemplate>()

        if (remote.isNotEmpty() && lowerTerms.isNotEmpty()) {
            val matched = remote.filter { dto ->
                val haystack = "${dto.name} ${dto.primaryMuscles.joinToString(" ")} ${dto.equipment.orEmpty()}".lowercase()
                lowerTerms.any { term -> term in haystack }
            }.take(12)

            matched.forEach { dto ->
                val mappedMuscle = mapMuscle(dto.primaryMuscles.firstOrNull())
                val mappedLevel = when (dto.level?.lowercase()) {
                    "beginner" -> DifficultyLevel.BEGINNER
                    "expert", "advanced" -> DifficultyLevel.ADVANCED
                    else -> DifficultyLevel.INTERMEDIATE
                }
                results.add(
                    ExerciseTemplate(
                        id = dto.id,
                        nameFa = dto.name,
                        nameEn = dto.name,
                        muscleGroup = mappedMuscle,
                        difficulty = mappedLevel,
                        equipmentFa = dto.equipment ?: "دستگاه / آزاد",
                        defaultReps = "10-12",
                        defaultRestSec = 75,
                        instructionsFa = dto.instructions.take(3).joinToString(" "),
                        imageUrls = dto.images.map { "$FREE_EXERCISE_IMG_PREFIX$it" }
                    )
                )
            }
        }

        // Also query Wger public search for extra visual matches if needed
        if (results.size < 4 && lowerTerms.isNotEmpty()) {
            try {
                val wger = wgerApi.searchExercises(lowerTerms.first())
                wger.suggestions.take(6).forEach { s ->
                    val img = s.data?.image?.let { path ->
                        if (path.startsWith("http")) path else "https://wger.de$path"
                    }.orEmpty()
                    if (img.isNotBlank()) {
                        results.add(
                            ExerciseTemplate(
                                id = "wger_${s.data?.id ?: s.value.hashCode()}",
                                nameFa = s.value,
                                nameEn = s.value,
                                muscleGroup = mapMuscle(s.data?.category),
                                difficulty = DifficultyLevel.INTERMEDIATE,
                                equipmentFa = "باشگاهی",
                                defaultReps = "10-12",
                                defaultRestSec = 75,
                                instructionsFa = "اجرای کنترل‌شده در دامنه کامل حرکتی.",
                                imageUrls = listOf(img)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                // Ignore secondary catalog transient failures
            }
        }

        return results.distinctBy { it.nameEn.lowercase() }
    }

    private fun mapMuscle(raw: String?): MuscleGroup {
        val m = raw?.lowercase().orEmpty()
        return when {
            "chest" in m || "pector" in m -> MuscleGroup.CHEST
            "lat" in m || "back" in m || "trap" in m || "rhomboid" in m -> MuscleGroup.BACK
            "shoulder" in m || "delt" in m -> MuscleGroup.SHOULDERS
            "bicep" in m -> MuscleGroup.BICEPS
            "tricep" in m -> MuscleGroup.TRICEPS
            "quad" in m || "hamstring" in m || "glute" in m || "calv" in m || "leg" in m -> MuscleGroup.LEGS
            "abdom" in m || "obliq" in m || "core" in m -> MuscleGroup.ABS
            "forearm" in m -> MuscleGroup.FOREARMS
            else -> MuscleGroup.CHEST
        }
    }

    val builtInExercises: List<ExerciseTemplate> = listOf(
        // CHEST (سینه)
        ExerciseTemplate(
            id = "Barbell_Bench_Press_-_Medium_Grip",
            nameFa = "پرس سینه هالتر تخت",
            nameEn = "Barbell Bench Press - Medium Grip",
            muscleGroup = MuscleGroup.CHEST,
            difficulty = DifficultyLevel.INTERMEDIATE,
            equipmentFa = "هالتر و نیمکت",
            defaultReps = "8-10",
            defaultRestSec = 90,
            instructionsFa = "کتف‌ها را به نیمکت قفل کنید، هالتر را با کنترل تا خط سینه پایین بیاورید و با قدرت پرس کنید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Barbell_Bench_Press_-_Medium_Grip/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Barbell_Bench_Press_-_Medium_Grip/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Incline_Dumbbell_Press",
            nameFa = "پرس بالاسینه دمبل",
            nameEn = "Incline Dumbbell Press",
            muscleGroup = MuscleGroup.CHEST,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "دمبل و میز شیبدار",
            defaultReps = "10-12",
            defaultRestSec = 75,
            instructionsFa = "میز با زاویه ۳۰ تا ۴۵ درجه؛ آرنج‌ها زاویه ۴۵ درجه با بدن و انقباض کامل بخش بالایی سینه.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Incline_Dumbbell_Press/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Incline_Dumbbell_Press/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Cable_Crossover",
            nameFa = "کراس‌اور سیم‌کش (پروانه)",
            nameEn = "Cable Crossover",
            muscleGroup = MuscleGroup.CHEST,
            difficulty = DifficultyLevel.ADVANCED,
            equipmentFa = "دستگاه کراس‌اور",
            defaultReps = "12-15",
            defaultRestSec = 45,
            instructionsFa = "آرنج‌ها کمی خم ثابت، دستگیره‌ها را با قوس نرم جلوی سینه به هم نزدیک و ۱ ثانیه مکث کنید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Cable_Crossover/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Cable_Crossover/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Pushups",
            nameFa = "شنا سوئدی استاندارد",
            nameEn = "Pushups",
            muscleGroup = MuscleGroup.CHEST,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "وزن بدن",
            defaultReps = "12-20",
            defaultRestSec = 60,
            instructionsFa = "بدن در یک خط صاف از سر تا پاشنه، سینه را تا نزدیک زمین پایین آورده و بالا بیایید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Pushups/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Pushups/1.jpg"
            )
        ),
        // BACK (پشت و زیربغل)
        ExerciseTemplate(
            id = "Wide-Grip_Lat_Pulldown",
            nameFa = "لت سیم‌کش دست باز (زیربغل)",
            nameEn = "Wide-Grip Lat Pulldown",
            muscleGroup = MuscleGroup.BACK,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "دستگاه لت",
            defaultReps = "10-12",
            defaultRestSec = 75,
            instructionsFa = "سینه بالا و کمی قوس طبیعی در کمر، میله را با تمرکز بر عضلات لت تا بالای سینه بکشید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Wide-Grip_Lat_Pulldown/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Wide-Grip_Lat_Pulldown/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Bent_Over_Barbell_Row",
            nameFa = "زیربغل هالتر خم",
            nameEn = "Bent Over Barbell Row",
            muscleGroup = MuscleGroup.BACK,
            difficulty = DifficultyLevel.ADVANCED,
            equipmentFa = "هالتر",
            defaultReps = "8-10",
            defaultRestSec = 90,
            instructionsFa = "کمر کاملاً صاف با زاویه ۴۵ درجه، هالتر را به سمت ناف کشیده و کتف‌ها را به هم فشار دهید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Bent_Over_Barbell_Row/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Bent_Over_Barbell_Row/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "One-Arm_Dumbbell_Row",
            nameFa = "زیربغل دمبل تک‌دست",
            nameEn = "One-Arm Dumbbell Row",
            muscleGroup = MuscleGroup.BACK,
            difficulty = DifficultyLevel.INTERMEDIATE,
            equipmentFa = "دمبل و میز",
            defaultReps = "10-12",
            defaultRestSec = 60,
            instructionsFa = "آرنج را نزدیک پهلو به سمت لگن بکشید و در پایین حرکت کشش کامل زیربغل را حس کنید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}One-Arm_Dumbbell_Row/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}One-Arm_Dumbbell_Row/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Seated_Cable_Rows",
            nameFa = "قایقی سیم‌کش نشسته",
            nameEn = "Seated Cable Rows",
            muscleGroup = MuscleGroup.BACK,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "دستگاه قایقی",
            defaultReps = "10-12",
            defaultRestSec = 75,
            instructionsFa = "بدون تاب دادن کمر، دستگیره را تا شکم بکشید و کتف‌ها را قفل کنید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Seated_Cable_Rows/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Seated_Cable_Rows/1.jpg"
            )
        ),
        // SHOULDERS (سرشانه)
        ExerciseTemplate(
            id = "Dumbbell_Shoulder_Press",
            nameFa = "پرس سرشانه دمبل نشسته",
            nameEn = "Dumbbell Shoulder Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            difficulty = DifficultyLevel.INTERMEDIATE,
            equipmentFa = "دمبل و میز",
            defaultReps = "8-12",
            defaultRestSec = 90,
            instructionsFa = "دمبل‌ها را در راستای گوش بالا برده بدون قفل کامل آرنج و با کنترل به سمت شانه برگردانید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Dumbbell_Shoulder_Press/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Dumbbell_Shoulder_Press/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Side_Lateral_Raise",
            nameFa = "نشر جانب دمبل",
            nameEn = "Side Lateral Raise",
            muscleGroup = MuscleGroup.SHOULDERS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "دمبل",
            defaultReps = "12-15",
            defaultRestSec = 45,
            instructionsFa = "آرنج‌ها کمی خم و بالا، دمبل‌ها را تا هم‌سطح شانه با کنترل بالا ببرید و از ضربه زدن بپرهیزید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Side_Lateral_Raise/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Side_Lateral_Raise/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Face_Pull",
            nameFa = "فیس پول (نشر پشت سرشانه با طناب)",
            nameEn = "Face Pull",
            muscleGroup = MuscleGroup.SHOULDERS,
            difficulty = DifficultyLevel.INTERMEDIATE,
            equipmentFa = "سیم‌کش و طناب",
            defaultReps = "15",
            defaultRestSec = 60,
            instructionsFa = "طناب را به سمت پیشانی بکشید و در انتها دستان را به طرفین بچرخانید تا سرشانه خلفی درگیر شود.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Face_Pull/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Face_Pull/1.jpg"
            )
        ),
        // BICEPS (جلو بازو)
        ExerciseTemplate(
            id = "Barbell_Curl",
            nameFa = "جلو بازو هالتر ایستاده",
            nameEn = "Barbell Curl",
            muscleGroup = MuscleGroup.BICEPS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "هالتر صاف یا EZ",
            defaultReps = "10-12",
            defaultRestSec = 60,
            instructionsFa = "آرنج‌ها چسبیده به پهلو، بدون تاب دادن کمر هالتر را بالا آورده و یک ثانیه منقبض کنید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Barbell_Curl/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Barbell_Curl/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Alternate_Incline_Dumbbell_Curl",
            nameFa = "جلو بازو دمبل روی میز شیبدار",
            nameEn = "Alternate Incline Dumbbell Curl",
            muscleGroup = MuscleGroup.BICEPS,
            difficulty = DifficultyLevel.INTERMEDIATE,
            equipmentFa = "دمبل و میز شیبدار",
            defaultReps = "10-12",
            defaultRestSec = 60,
            instructionsFa = "بازوها عمود به زمین رها شوند تا کشش فوق‌العاده‌ای روی سر بلند جلو بازو ایجاد شود.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Alternate_Incline_Dumbbell_Curl/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Alternate_Incline_Dumbbell_Curl/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Hammer_Curls",
            nameFa = "جلو بازو چکشی دمبل",
            nameEn = "Hammer Curls",
            muscleGroup = MuscleGroup.BICEPS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "دمبل",
            defaultReps = "12",
            defaultRestSec = 60,
            instructionsFa = "کف دست‌ها رو به هم، بالا آوردن کنترل‌شده برای تقویت براکیالیس و ساعد.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Hammer_Curls/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Hammer_Curls/1.jpg"
            )
        ),
        // TRICEPS (پشت بازو)
        ExerciseTemplate(
            id = "Triceps_Pushdown_-_Rope_Attachment",
            nameFa = "پشت بازو سیم‌کش با طناب",
            nameEn = "Triceps Pushdown - Rope Attachment",
            muscleGroup = MuscleGroup.TRICEPS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "سیم‌کش و طناب",
            defaultReps = "12-15",
            defaultRestSec = 45,
            instructionsFa = "آرنج‌ها ثابت کنار بدن، در پایین‌ترین نقطه طناب را به طرفین باز کنید تا سه سر بازو منقبض شود.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Triceps_Pushdown_-_Rope_Attachment/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Triceps_Pushdown_-_Rope_Attachment/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Lying_Triceps_Press",
            nameFa = "پشت بازو هالتر خوابیده (اسکال کراشر)",
            nameEn = "Lying Triceps Press",
            muscleGroup = MuscleGroup.TRICEPS,
            difficulty = DifficultyLevel.INTERMEDIATE,
            equipmentFa = "هالتر EZ و نیمکت",
            defaultReps = "10-12",
            defaultRestSec = 75,
            instructionsFa = "هالتر را با کنترل تا بالای پیشانی پایین آورده و با انقباض پشت بازو به بالا پرس کنید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Lying_Triceps_Press/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Lying_Triceps_Press/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Dips_-_Triceps_Version",
            nameFa = "پارالل پشت بازو",
            nameEn = "Dips - Triceps Version",
            muscleGroup = MuscleGroup.TRICEPS,
            difficulty = DifficultyLevel.ADVANCED,
            equipmentFa = "دستگاه پارالل",
            defaultReps = "8-12",
            defaultRestSec = 90,
            instructionsFa = "بالاتنه صاف، آرنج‌ها رو به عقب و تا زاویه ۹۰ درجه پایین رفته سپس با قدرت بالا بیایید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Dips_-_Triceps_Version/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Dips_-_Triceps_Version/1.jpg"
            )
        ),
        // LEGS (پا و باسن)
        ExerciseTemplate(
            id = "Barbell_Full_Squat",
            nameFa = "اسکوات هالتر آزاد",
            nameEn = "Barbell Full Squat",
            muscleGroup = MuscleGroup.LEGS,
            difficulty = DifficultyLevel.ADVANCED,
            equipmentFa = "هالتر و رک",
            defaultReps = "6-10",
            defaultRestSec = 120,
            instructionsFa = "پاها عرض شانه، زانوها هم‌راستا با پنجه، نشستن تا موازی شدن ران و بازگشت انفجاری.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Barbell_Full_Squat/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Barbell_Full_Squat/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Leg_Press",
            nameFa = "پرس پا دستگاه",
            nameEn = "Leg Press",
            muscleGroup = MuscleGroup.LEGS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "دستگاه پرس پا",
            defaultReps = "10-12",
            defaultRestSec = 90,
            instructionsFa = "کمر و باسن چسبیده به پشتی، وزنه را تا زاویه ۹۰ درجه زانو پایین آورده و بدون قفل زانو فشار دهید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Leg_Press/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Leg_Press/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Romanian_Deadlift",
            nameFa = "ددلیفت رومانیایی (پشت پا)",
            nameEn = "Romanian Deadlift",
            muscleGroup = MuscleGroup.LEGS,
            difficulty = DifficultyLevel.INTERMEDIATE,
            equipmentFa = "هالتر یا دمبل",
            defaultReps = "8-12",
            defaultRestSec = 90,
            instructionsFa = "زانوها کمی خم ثابت، باسن را به عقب بدهید و هالتر را چسبیده به پا پایین ببرید تا همسترینگ کشیده شود.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Romanian_Deadlift/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Romanian_Deadlift/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Leg_Extensions",
            nameFa = "جلو پا ماشین",
            nameEn = "Leg Extensions",
            muscleGroup = MuscleGroup.LEGS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "دستگاه جلو پا",
            defaultReps = "12-15",
            defaultRestSec = 45,
            instructionsFa = "در بالای حرکت ۱ ثانیه مکث کنید تا چهارسر ران به حداکثر انقباض برسد.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Leg_Extensions/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Leg_Extensions/1.jpg"
            )
        ),
        // ABS (شکم و مرکزی)
        ExerciseTemplate(
            id = "Hanging_Leg_Raise",
            nameFa = "زیرشکم آویزان",
            nameEn = "Hanging Leg Raise",
            muscleGroup = MuscleGroup.ABS,
            difficulty = DifficultyLevel.ADVANCED,
            equipmentFa = "بارفیکس",
            defaultReps = "12-15",
            defaultRestSec = 60,
            instructionsFa = "بدون تاب دادن بدن، لگن را به سمت بالا بچرخانید و پاها را بالا بیاورید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Hanging_Leg_Raise/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Hanging_Leg_Raise/1.jpg"
            )
        ),
        ExerciseTemplate(
            id = "Plank",
            nameFa = "پلانک ایزومتریک",
            nameEn = "Plank",
            muscleGroup = MuscleGroup.ABS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "وزن بدن",
            defaultReps = "45-60 ثانیه",
            defaultRestSec = 45,
            instructionsFa = "شکم و باسن منقبض، بدن در یک خط مستقیم بدون گود شدن کمر.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Plank/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Plank/1.jpg"
            )
        ),
        // FOREARMS (ساعد)
        ExerciseTemplate(
            id = "Palms-Up_Barbell_Wrist_Curl_Over_A_Bench",
            nameFa = "ساعد هالتر کف دست بالا",
            nameEn = "Palms-Up Barbell Wrist Curl Over A Bench",
            muscleGroup = MuscleGroup.FOREARMS,
            difficulty = DifficultyLevel.BEGINNER,
            equipmentFa = "هالتر و نیمکت",
            defaultReps = "15-20",
            defaultRestSec = 45,
            instructionsFa = "ساعدها روی نیمکت ثابت و فقط مچ‌ها را در دامنه کامل بالا و پایین ببرید.",
            imageUrls = listOf(
                "${FREE_EXERCISE_IMG_PREFIX}Palms-Up_Barbell_Wrist_Curl_Over_A_Bench/0.jpg",
                "${FREE_EXERCISE_IMG_PREFIX}Palms-Up_Barbell_Wrist_Curl_Over_A_Bench/1.jpg"
            )
        )
    )
}
