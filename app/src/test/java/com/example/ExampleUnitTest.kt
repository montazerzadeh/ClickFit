package com.example

import com.example.core.AppAccentTheme
import com.example.data.catalog.ClassicSplitGenerator
import com.example.data.model.ActivityLevel
import com.example.data.model.AthleteTier
import com.example.data.model.BodyCalculator
import com.example.data.model.FitnessGoal
import com.example.data.model.Gender
import com.example.data.model.TrainingSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `classic split generator builds 3 to 6 days without Push Pull Legs`() {
        for (days in 3..6) {
            for (tier in AthleteTier.entries) {
                val program = ClassicSplitGenerator.buildClassicProgram(daysCount = days, tier = tier)
                assertEquals(days, program.days.size)
                assertEquals(days.toLong(), program.daysPerWeek)
                program.days.forEach { day ->
                    assertTrue(day.items.isNotEmpty())
                    val combined = "${day.title} ${day.focusSummary}".lowercase()
                    assertFalse(combined.contains("پوش"))
                    assertFalse(combined.contains("پول"))
                    assertFalse(combined.contains("push"))
                    assertFalse(combined.contains("pull"))
                    day.items.forEach { item ->
                        assertEquals("15", item.reps)
                        assertTrue(item.sets >= 2L)
                        assertTrue(item.weightKg >= 0.0)
                        if (item.trainingSystem == TrainingSystem.SUPERSET.name) {
                            assertTrue(item.supersetPartnerName.isNotBlank())
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `empty classic manual split preserves selected day count`() {
        for (days in 3..6) {
            val emptyProgram = ClassicSplitGenerator.buildEmptyClassicProgram(daysCount = days)
            assertEquals(days, emptyProgram.days.size)
            assertTrue(emptyProgram.days.all { it.items.isEmpty() })
        }
    }

    @Test
    fun `athlete tier difficulty scales exercises and weight multiplier`() {
        assertTrue(AthleteTier.BEGINNER.weightMultiplier < AthleteTier.INTERMEDIATE.weightMultiplier)
        assertTrue(AthleteTier.INTERMEDIATE.weightMultiplier < AthleteTier.SEMI_PRO.weightMultiplier)
        assertTrue(AthleteTier.SEMI_PRO.weightMultiplier < AthleteTier.ADVANCED.weightMultiplier)
        assertTrue(AthleteTier.BEGINNER.exercisesPerDay < AthleteTier.ADVANCED.exercisesPerDay)
    }

    @Test
    fun `body calculator computes realistic BMI ideal weight and macros`() {
        val analysis = BodyCalculator.analyze(
            weightKg = 82.0,
            heightCm = 178.0,
            age = 27,
            gender = Gender.MALE,
            activityLevel = ActivityLevel.MODERATE,
            goal = FitnessGoal.BULK
        )
        assertTrue(analysis.bmi in 24.0..27.0)
        assertTrue(analysis.idealWeightKg in 65.0..80.0)
        assertTrue(analysis.bmr >= 1500)
        assertTrue(analysis.targetCalories >= 1500)
        assertTrue(analysis.proteinTargetGrams > 100)
    }

    @Test
    fun `violet accent theme is available as primary default`() {
        assertEquals("violet", AppAccentTheme.VIOLET.id)
        assertTrue(AppAccentTheme.entries.size >= 4)
    }
}
