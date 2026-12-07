package com.example.data.remote

import android.content.Context
import com.example.data.local.ClickFitDatabase
import com.example.data.local.FitnessDao
import com.example.data.local.toEntity
import com.example.data.model.BodyMetricEntry
import com.example.data.model.CustomExercise
import com.example.data.model.MealPlanEntry
import com.example.data.model.SupplementEntry
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutProgram
import com.example.data.model.WorkoutSessionLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FitnessRepository(
    private val dao: FitnessDao
) {
    constructor(context: Context) : this(ClickFitDatabase.getInstance(context).fitnessDao())

    fun observeProfile(): Flow<UserProfile?> =
        dao.observeProfile().map { it?.toDomain() }

    fun observePrograms(): Flow<List<WorkoutProgram>> =
        dao.observePrograms().map { list -> list.map { it.toDomain() } }

    fun observeSessions(): Flow<List<WorkoutSessionLog>> =
        dao.observeSessions().map { list -> list.map { it.toDomain() } }

    fun observeMeals(): Flow<List<MealPlanEntry>> =
        dao.observeMeals().map { list -> list.map { it.toDomain() } }

    fun observeMetrics(): Flow<List<BodyMetricEntry>> =
        dao.observeMetrics().map { list -> list.map { it.toDomain() } }

    fun observeCustomExercises(): Flow<List<CustomExercise>> =
        dao.observeCustomExercises().map { list -> list.map { it.toDomain() } }

    fun observeSupplements(): Flow<List<SupplementEntry>> =
        dao.observeSupplements().map { list -> list.map { it.toDomain() } }

    suspend fun saveOrUpdateProfile(profile: UserProfile): Result<Unit> = runSafe {
        dao.upsertProfile(profile.copy(updatedAtMs = System.currentTimeMillis()).toEntity())
    }

    suspend fun saveProgram(program: WorkoutProgram): Result<String> = runSafe {
        val id = program.id.ifBlank { UUID.randomUUID().toString() }
        dao.upsertProgram(program.toEntity(id))
        id
    }

    suspend fun deleteProgram(programId: String): Result<Unit> = runSafe {
        dao.deleteProgram(programId)
    }

    suspend fun logSession(session: WorkoutSessionLog): Result<Unit> = runSafe {
        val id = session.id.ifBlank { UUID.randomUUID().toString() }
        dao.insertSession(session.toEntity(id))
    }

    suspend fun addMeal(meal: MealPlanEntry): Result<Unit> = runSafe {
        val id = meal.id.ifBlank { UUID.randomUUID().toString() }
        dao.insertMeal(meal.toEntity(id))
    }

    suspend fun deleteMeal(mealId: String): Result<Unit> = runSafe {
        dao.deleteMeal(mealId)
    }

    suspend fun logBodyMetric(entry: BodyMetricEntry): Result<Unit> = runSafe {
        val id = entry.id.ifBlank { UUID.randomUUID().toString() }
        dao.insertMetric(entry.toEntity(id))
    }

    suspend fun saveCustomExercise(exercise: CustomExercise): Result<Unit> = runSafe {
        val id = exercise.id.ifBlank { UUID.randomUUID().toString() }
        dao.insertCustomExercise(exercise.toEntity(id))
    }

    suspend fun saveSupplement(supplement: SupplementEntry): Result<SupplementEntry> = runSafe {
        val id = supplement.id.ifBlank { UUID.randomUUID().toString() }
        val saved = supplement.copy(id = id)
        dao.upsertSupplement(saved.toEntity(id))
        saved
    }

    suspend fun deleteSupplement(supplementId: String): Result<Unit> = runSafe {
        dao.deleteSupplement(supplementId)
    }

    private suspend inline fun <T> runSafe(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
