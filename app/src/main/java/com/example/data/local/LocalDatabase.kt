package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AthleteTier
import com.example.data.model.BodyMetricEntry
import com.example.data.model.CustomExercise
import com.example.data.model.MealPlanEntry
import com.example.data.model.SupplementEntry
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram
import com.example.data.model.WorkoutSessionLog
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_athlete",
    val firstName: String,
    val lastName: String,
    val avatarUri: String,
    val age: Long,
    val gender: String,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: String,
    val somatotype: String,
    val goal: String,
    val athleteTier: String = AthleteTier.INTERMEDIATE.name,
    val selectedThemeId: String,
    val onboardingCompleted: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain() = UserProfile(
        id = id,
        firstName = firstName,
        lastName = lastName,
        avatarUri = avatarUri,
        age = age,
        gender = gender,
        heightCm = heightCm,
        weightKg = weightKg,
        activityLevel = activityLevel,
        somatotype = somatotype,
        goal = goal,
        athleteTier = athleteTier,
        selectedThemeId = selectedThemeId,
        onboardingCompleted = onboardingCompleted,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

fun UserProfile.toEntity() = UserProfileEntity(
    id = id.ifBlank { "local_athlete" },
    firstName = firstName,
    lastName = lastName,
    avatarUri = avatarUri,
    age = age,
    gender = gender,
    heightCm = heightCm,
    weightKg = weightKg,
    activityLevel = activityLevel,
    somatotype = somatotype,
    goal = goal,
    athleteTier = athleteTier,
    selectedThemeId = selectedThemeId,
    onboardingCompleted = onboardingCompleted,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs
)

@Entity(tableName = "workout_programs")
data class WorkoutProgramEntity(
    @PrimaryKey val id: String,
    val title: String,
    val goalFocus: String,
    val daysPerWeek: Long,
    val days: List<WorkoutDay>,
    val activeFlag: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toDomain() = WorkoutProgram(
        id = id,
        title = title,
        goalFocus = goalFocus,
        daysPerWeek = daysPerWeek,
        days = days,
        activeFlag = activeFlag,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )
}

fun WorkoutProgram.toEntity(generatedId: String) = WorkoutProgramEntity(
    id = generatedId,
    title = title,
    goalFocus = goalFocus,
    daysPerWeek = daysPerWeek,
    days = days,
    activeFlag = activeFlag,
    createdAtMs = createdAtMs,
    updatedAtMs = System.currentTimeMillis()
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val programId: String,
    val programTitle: String,
    val dayTitle: String,
    val durationSeconds: Long,
    val totalVolumeKg: Double,
    val totalSets: Long,
    val avgHeartRate: Long,
    val maxHeartRate: Long,
    val caloriesBurned: Long,
    val muscleSetsMap: Map<String, Long>,
    val quickNote: String,
    val pumpRating: Long,
    val createdAtMs: Long
) {
    fun toDomain() = WorkoutSessionLog(
        id = id,
        programId = programId,
        programTitle = programTitle,
        dayTitle = dayTitle,
        durationSeconds = durationSeconds,
        totalVolumeKg = totalVolumeKg,
        totalSets = totalSets,
        avgHeartRate = avgHeartRate,
        maxHeartRate = maxHeartRate,
        caloriesBurned = caloriesBurned,
        muscleSetsMap = muscleSetsMap,
        quickNote = quickNote,
        pumpRating = pumpRating,
        createdAtMs = createdAtMs
    )
}

fun WorkoutSessionLog.toEntity(generatedId: String) = WorkoutSessionEntity(
    id = generatedId,
    programId = programId,
    programTitle = programTitle,
    dayTitle = dayTitle,
    durationSeconds = durationSeconds,
    totalVolumeKg = totalVolumeKg,
    totalSets = totalSets,
    avgHeartRate = avgHeartRate,
    maxHeartRate = maxHeartRate,
    caloriesBurned = caloriesBurned,
    muscleSetsMap = muscleSetsMap,
    quickNote = quickNote,
    pumpRating = pumpRating,
    createdAtMs = createdAtMs
)

@Entity(tableName = "meal_entries")
data class MealPlanEntity(
    @PrimaryKey val id: String,
    val mealSlot: String,
    val title: String,
    val grams: Int,
    val calories: Long,
    val proteinGrams: Long,
    val carbsGrams: Long,
    val fatsGrams: Long,
    val notes: String,
    val loggedDate: String,
    val createdAtMs: Long
) {
    fun toDomain() = MealPlanEntry(
        id = id,
        mealSlot = mealSlot,
        title = title,
        grams = grams,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatsGrams = fatsGrams,
        notes = notes,
        loggedDate = loggedDate,
        createdAtMs = createdAtMs
    )
}

fun MealPlanEntry.toEntity(generatedId: String) = MealPlanEntity(
    id = generatedId,
    mealSlot = mealSlot,
    title = title,
    grams = grams,
    calories = calories,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatsGrams = fatsGrams,
    notes = notes,
    loggedDate = loggedDate,
    createdAtMs = createdAtMs
)

@Entity(tableName = "body_metrics")
data class BodyMetricEntity(
    @PrimaryKey val id: String,
    val weightKg: Double,
    val bodyFatPercent: Double,
    val idealWeightKg: Double,
    val bmi: Double,
    val somatotype: String,
    val notes: String,
    val createdAtMs: Long
) {
    fun toDomain() = BodyMetricEntry(
        id = id,
        weightKg = weightKg,
        bodyFatPercent = bodyFatPercent,
        idealWeightKg = idealWeightKg,
        bmi = bmi,
        somatotype = somatotype,
        notes = notes,
        createdAtMs = createdAtMs
    )
}

fun BodyMetricEntry.toEntity(generatedId: String) = BodyMetricEntity(
    id = generatedId,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    idealWeightKg = idealWeightKg,
    bmi = bmi,
    somatotype = somatotype,
    notes = notes,
    createdAtMs = createdAtMs
)

@Entity(tableName = "custom_exercises")
data class CustomExerciseEntity(
    @PrimaryKey val id: String,
    val nameFa: String,
    val nameEn: String,
    val muscleGroup: String,
    val difficulty: String,
    val equipment: String,
    val instructions: String,
    val demoImageUrl: String,
    val demoSecondaryUrl: String,
    val createdAtMs: Long
) {
    fun toDomain() = CustomExercise(
        id = id,
        nameFa = nameFa,
        nameEn = nameEn,
        muscleGroup = muscleGroup,
        difficulty = difficulty,
        equipment = equipment,
        instructions = instructions,
        demoImageUrl = demoImageUrl,
        demoSecondaryUrl = demoSecondaryUrl,
        createdAtMs = createdAtMs
    )
}

fun CustomExercise.toEntity(generatedId: String) = CustomExerciseEntity(
    id = generatedId,
    nameFa = nameFa,
    nameEn = nameEn,
    muscleGroup = muscleGroup,
    difficulty = difficulty,
    equipment = equipment,
    instructions = instructions,
    demoImageUrl = demoImageUrl,
    demoSecondaryUrl = demoSecondaryUrl,
    createdAtMs = createdAtMs
)

@Entity(tableName = "supplements")
data class SupplementEntity(
    @PrimaryKey val id: String,
    val nameFa: String,
    val categoryFa: String,
    val dosage: String,
    val timingLabelFa: String,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val notes: String,
    val lastTakenDate: String,
    val createdAtMs: Long
) {
    fun toDomain() = SupplementEntry(
        id = id,
        nameFa = nameFa,
        categoryFa = categoryFa,
        dosage = dosage,
        timingLabelFa = timingLabelFa,
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        notes = notes,
        lastTakenDate = lastTakenDate,
        createdAtMs = createdAtMs
    )
}

fun SupplementEntry.toEntity(generatedId: String) = SupplementEntity(
    id = generatedId,
    nameFa = nameFa,
    categoryFa = categoryFa,
    dosage = dosage,
    timingLabelFa = timingLabelFa,
    reminderEnabled = reminderEnabled,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    notes = notes,
    lastTakenDate = lastTakenDate,
    createdAtMs = createdAtMs
)

class LocalTypeConverters {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val daysAdapter = moshi.adapter<List<WorkoutDay>>(
        Types.newParameterizedType(List::class.java, WorkoutDay::class.java)
    )
    private val mapAdapter = moshi.adapter<Map<String, Long>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Long::class.javaObjectType)
    )

    @TypeConverter
    fun fromWorkoutDays(days: List<WorkoutDay>): String = daysAdapter.toJson(days)

    @TypeConverter
    fun toWorkoutDays(json: String): List<WorkoutDay> =
        if (json.isBlank()) emptyList() else daysAdapter.fromJson(json).orEmpty()

    @TypeConverter
    fun fromMuscleSetsMap(map: Map<String, Long>): String = mapAdapter.toJson(map)

    @TypeConverter
    fun toMuscleSetsMap(json: String): Map<String, Long> =
        if (json.isBlank()) emptyMap() else mapAdapter.fromJson(json).orEmpty()
}

@Dao
interface FitnessDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_athlete' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM workout_programs ORDER BY updatedAtMs DESC")
    fun observePrograms(): Flow<List<WorkoutProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgram(program: WorkoutProgramEntity)

    @Query("DELETE FROM workout_programs WHERE id = :programId")
    suspend fun deleteProgram(programId: String)

    @Query("SELECT * FROM workout_sessions ORDER BY createdAtMs DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM meal_entries ORDER BY createdAtMs DESC")
    fun observeMeals(): Flow<List<MealPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealPlanEntity)

    @Query("DELETE FROM meal_entries WHERE id = :mealId")
    suspend fun deleteMeal(mealId: String)

    @Query("SELECT * FROM body_metrics ORDER BY createdAtMs DESC")
    fun observeMetrics(): Flow<List<BodyMetricEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetric(metric: BodyMetricEntity)

    @Query("SELECT * FROM custom_exercises ORDER BY createdAtMs DESC")
    fun observeCustomExercises(): Flow<List<CustomExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomExercise(exercise: CustomExerciseEntity)

    @Query("SELECT * FROM supplements ORDER BY reminderHour ASC, reminderMinute ASC")
    fun observeSupplements(): Flow<List<SupplementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplement(supplement: SupplementEntity)

    @Query("DELETE FROM supplements WHERE id = :supplementId")
    suspend fun deleteSupplement(supplementId: String)
}

@Database(
    entities = [
        UserProfileEntity::class,
        WorkoutProgramEntity::class,
        WorkoutSessionEntity::class,
        MealPlanEntity::class,
        BodyMetricEntity::class,
        CustomExerciseEntity::class,
        SupplementEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(LocalTypeConverters::class)
abstract class ClickFitDatabase : RoomDatabase() {
    abstract fun fitnessDao(): FitnessDao

    companion object {
        @Volatile
        private var INSTANCE: ClickFitDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN athleteTier TEXT NOT NULL DEFAULT 'INTERMEDIATE'"
                )
            }
        }

        fun getInstance(context: Context): ClickFitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClickFitDatabase::class.java,
                    "clickfit_local.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
