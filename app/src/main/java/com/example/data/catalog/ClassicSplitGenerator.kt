package com.example.data.catalog

import com.example.data.model.ProgramExercise
import com.example.data.model.TrainingSystem
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram

object ClassicSplitGenerator {

    private fun findEx(
        id: String,
        sys: TrainingSystem = TrainingSystem.STANDARD,
        sets: Long = 4L,
        weight: Double = 20.0
    ): ProgramExercise {
        val tmpl = ExerciseCatalogRepository.builtInExercises.first { it.id == id }
        return tmpl.toProgramExercise(trainingSystem = sys, sets = sets, weightKg = weight)
    }

    /**
     * Generates clean, structured classic bodybuilding splits (3 to 6 days per week, default 4 days).
     * Never uses Push/Pull/Legs; organizes paired classic splits such as:
     * Day 1: Chest & Biceps | Day 2: Back & Triceps | Day 3: Shoulders & Forearms | Day 4: Legs & Abs.
     */
    fun buildClassicProgram(daysCount: Int = 4): WorkoutProgram {
        val safeDays = daysCount.coerceIn(3, 6)
        val daysList: List<WorkoutDay> = when (safeDays) {
            3 -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه و جلوبازو",
                    focusSummary = "سینه، بالاسینه و دو سر بازو",
                    items = listOf(
                        findEx("Barbell_Bench_Press_-_Medium_Grip", TrainingSystem.PYRAMID, 4, 60.0),
                        findEx("Incline_Dumbbell_Press", TrainingSystem.STANDARD, 4, 22.0),
                        findEx("Cable_Crossover", TrainingSystem.FST7, 7, 15.0),
                        findEx("Barbell_Curl", TrainingSystem.STANDARD, 4, 25.0),
                        findEx("Hammer_Curls", TrainingSystem.DROP_SET, 3, 12.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل و پشت بازو",
                    focusSummary = "پشت، لت و سه سر بازو",
                    items = listOf(
                        findEx("Wide-Grip_Lat_Pulldown", TrainingSystem.STANDARD, 4, 50.0),
                        findEx("Bent_Over_Barbell_Row", TrainingSystem.PYRAMID, 4, 55.0),
                        findEx("Seated_Cable_Rows", TrainingSystem.STANDARD, 3, 45.0),
                        findEx("Triceps_Pushdown_-_Rope_Attachment", TrainingSystem.DROP_SET, 4, 25.0),
                        findEx("Lying_Triceps_Press", TrainingSystem.REST_PAUSE, 3, 25.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: پا، سرشانه و شکم",
                    focusSummary = "چهارسر، همسترینگ، دلتوئید و شکم",
                    items = listOf(
                        findEx("Barbell_Full_Squat", TrainingSystem.PYRAMID, 4, 70.0),
                        findEx("Leg_Press", TrainingSystem.STANDARD, 4, 120.0),
                        findEx("Romanian_Deadlift", TrainingSystem.STANDARD, 3, 60.0),
                        findEx("Dumbbell_Shoulder_Press", TrainingSystem.STANDARD, 4, 18.0),
                        findEx("Side_Lateral_Raise", TrainingSystem.DROP_SET, 4, 10.0),
                        findEx("Hanging_Leg_Raise", TrainingSystem.STANDARD, 4, 0.0)
                    )
                )
            )
            4 -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه و جلوبازو",
                    focusSummary = "تقویت سینه + پیک جلوبازو",
                    items = listOf(
                        findEx("Barbell_Bench_Press_-_Medium_Grip", TrainingSystem.PYRAMID, 4, 60.0),
                        findEx("Incline_Dumbbell_Press", TrainingSystem.STANDARD, 4, 22.0),
                        findEx("Cable_Crossover", TrainingSystem.FST7, 7, 15.0),
                        findEx("Barbell_Curl", TrainingSystem.STANDARD, 4, 25.0),
                        findEx("Alternate_Incline_Dumbbell_Curl", TrainingSystem.SUPERSET, 3, 12.0),
                        findEx("Hammer_Curls", TrainingSystem.DROP_SET, 3, 12.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل و پشت بازو",
                    focusSummary = "پهنا و ضخامت پشت + سه سر بازو",
                    items = listOf(
                        findEx("Wide-Grip_Lat_Pulldown", TrainingSystem.STANDARD, 4, 50.0),
                        findEx("Bent_Over_Barbell_Row", TrainingSystem.PYRAMID, 4, 55.0),
                        findEx("One-Arm_Dumbbell_Row", TrainingSystem.STANDARD, 3, 24.0),
                        findEx("Seated_Cable_Rows", TrainingSystem.FST7, 7, 40.0),
                        findEx("Lying_Triceps_Press", TrainingSystem.STANDARD, 4, 25.0),
                        findEx("Triceps_Pushdown_-_Rope_Attachment", TrainingSystem.DROP_SET, 4, 25.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: سرشانه و ساعد",
                    focusSummary = "دلتوئید قدامی، جانبی، خلفی و ساعد",
                    items = listOf(
                        findEx("Dumbbell_Shoulder_Press", TrainingSystem.PYRAMID, 4, 20.0),
                        findEx("Side_Lateral_Raise", TrainingSystem.FST7, 7, 10.0),
                        findEx("Face_Pull", TrainingSystem.REST_PAUSE, 4, 20.0),
                        findEx("Palms-Up_Barbell_Wrist_Curl_Over_A_Bench", TrainingSystem.STANDARD, 4, 15.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 4L,
                    title = "روز چهارم: پا و شکم",
                    focusSummary = "چهارسر ران، همسترینگ و عضلات شکم",
                    items = listOf(
                        findEx("Barbell_Full_Squat", TrainingSystem.PYRAMID, 4, 70.0),
                        findEx("Leg_Press", TrainingSystem.STANDARD, 4, 120.0),
                        findEx("Romanian_Deadlift", TrainingSystem.STANDARD, 4, 60.0),
                        findEx("Leg_Extensions", TrainingSystem.FST7, 7, 35.0),
                        findEx("Hanging_Leg_Raise", TrainingSystem.SUPERSET, 4, 0.0),
                        findEx("Plank", TrainingSystem.SUPERSET, 4, 0.0)
                    )
                )
            )
            5 -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه و شکم",
                    focusSummary = "سینه کامل + عضلات مرکزی",
                    items = listOf(
                        findEx("Barbell_Bench_Press_-_Medium_Grip", TrainingSystem.PYRAMID, 4, 60.0),
                        findEx("Incline_Dumbbell_Press", TrainingSystem.STANDARD, 4, 24.0),
                        findEx("Cable_Crossover", TrainingSystem.FST7, 7, 15.0),
                        findEx("Hanging_Leg_Raise", TrainingSystem.STANDARD, 4, 0.0),
                        findEx("Plank", TrainingSystem.STANDARD, 3, 0.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل و پشت",
                    focusSummary = "عضلات لت، ذوزنقه و فیله",
                    items = listOf(
                        findEx("Wide-Grip_Lat_Pulldown", TrainingSystem.STANDARD, 4, 55.0),
                        findEx("Bent_Over_Barbell_Row", TrainingSystem.PYRAMID, 4, 60.0),
                        findEx("One-Arm_Dumbbell_Row", TrainingSystem.STANDARD, 4, 24.0),
                        findEx("Seated_Cable_Rows", TrainingSystem.FST7, 7, 45.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: سرشانه",
                    focusSummary = "حجم سه‌بعدی سرشانه",
                    items = listOf(
                        findEx("Dumbbell_Shoulder_Press", TrainingSystem.PYRAMID, 4, 20.0),
                        findEx("Side_Lateral_Raise", TrainingSystem.FST7, 7, 10.0),
                        findEx("Face_Pull", TrainingSystem.REST_PAUSE, 4, 22.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 4L,
                    title = "روز چهارم: جلوبازو، پشت بازو و ساعد",
                    focusSummary = "سوپرست تخصصی بازو و ساعد",
                    items = listOf(
                        findEx("Barbell_Curl", TrainingSystem.SUPERSET, 4, 25.0),
                        findEx("Lying_Triceps_Press", TrainingSystem.SUPERSET, 4, 25.0),
                        findEx("Alternate_Incline_Dumbbell_Curl", TrainingSystem.DROP_SET, 3, 12.0),
                        findEx("Triceps_Pushdown_-_Rope_Attachment", TrainingSystem.FST7, 7, 25.0),
                        findEx("Palms-Up_Barbell_Wrist_Curl_Over_A_Bench", TrainingSystem.STANDARD, 4, 15.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 5L,
                    title = "روز پنجم: پا و ساق",
                    focusSummary = "حجم کامل پایین‌تنه",
                    items = listOf(
                        findEx("Barbell_Full_Squat", TrainingSystem.PYRAMID, 4, 75.0),
                        findEx("Leg_Press", TrainingSystem.STANDARD, 4, 130.0),
                        findEx("Romanian_Deadlift", TrainingSystem.STANDARD, 4, 65.0),
                        findEx("Leg_Extensions", TrainingSystem.FST7, 7, 40.0)
                    )
                )
            )
            else -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه تخصصی",
                    focusSummary = "بالاسینه، میان‌سینه و زیرسینه",
                    items = listOf(
                        findEx("Barbell_Bench_Press_-_Medium_Grip", TrainingSystem.PYRAMID, 4, 65.0),
                        findEx("Incline_Dumbbell_Press", TrainingSystem.STANDARD, 4, 24.0),
                        findEx("Pushups", TrainingSystem.DROP_SET, 3, 0.0),
                        findEx("Cable_Crossover", TrainingSystem.FST7, 7, 15.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل تخصصی",
                    focusSummary = "پهنا و ضخامت عضلات پشت",
                    items = listOf(
                        findEx("Wide-Grip_Lat_Pulldown", TrainingSystem.STANDARD, 4, 55.0),
                        findEx("Bent_Over_Barbell_Row", TrainingSystem.PYRAMID, 4, 60.0),
                        findEx("One-Arm_Dumbbell_Row", TrainingSystem.STANDARD, 4, 26.0),
                        findEx("Seated_Cable_Rows", TrainingSystem.FST7, 7, 45.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: سرشانه و شکم",
                    focusSummary = "سرشانه کامل + کر و شکم",
                    items = listOf(
                        findEx("Dumbbell_Shoulder_Press", TrainingSystem.PYRAMID, 4, 22.0),
                        findEx("Side_Lateral_Raise", TrainingSystem.FST7, 7, 10.0),
                        findEx("Face_Pull", TrainingSystem.STANDARD, 4, 22.0),
                        findEx("Hanging_Leg_Raise", TrainingSystem.STANDARD, 4, 0.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 4L,
                    title = "روز چهارم: جلوبازو و پشت بازو",
                    focusSummary = "حجم حداکثری بازوها",
                    items = listOf(
                        findEx("Barbell_Curl", TrainingSystem.STANDARD, 4, 27.5),
                        findEx("Alternate_Incline_Dumbbell_Curl", TrainingSystem.DROP_SET, 3, 12.0),
                        findEx("Hammer_Curls", TrainingSystem.STANDARD, 3, 14.0),
                        findEx("Dips_-_Triceps_Version", TrainingSystem.STANDARD, 4, 0.0),
                        findEx("Triceps_Pushdown_-_Rope_Attachment", TrainingSystem.FST7, 7, 25.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 5L,
                    title = "روز پنجم: پا و باسن",
                    focusSummary = "چهارسر و همسترینگ",
                    items = listOf(
                        findEx("Barbell_Full_Squat", TrainingSystem.PYRAMID, 4, 80.0),
                        findEx("Leg_Press", TrainingSystem.STANDARD, 4, 140.0),
                        findEx("Romanian_Deadlift", TrainingSystem.STANDARD, 4, 65.0),
                        findEx("Leg_Extensions", TrainingSystem.FST7, 7, 40.0)
                    )
                ),
                WorkoutDay(
                    dayNumber = 6L,
                    title = "روز ششم: ساعد، شکم و پمپ تکمیلی",
                    focusSummary = "نقاط ضعف + ساعد + شکم",
                    items = listOf(
                        findEx("Palms-Up_Barbell_Wrist_Curl_Over_A_Bench", TrainingSystem.STANDARD, 4, 15.0),
                        findEx("Side_Lateral_Raise", TrainingSystem.REST_PAUSE, 3, 10.0),
                        findEx("Hanging_Leg_Raise", TrainingSystem.SUPERSET, 4, 0.0),
                        findEx("Plank", TrainingSystem.SUPERSET, 4, 0.0)
                    )
                )
            )
        }

        return WorkoutProgram(
            title = "برنامه کلاسیک $safeDays روزه بدنسازی",
            goalFocus = "تفکیک عضلانی دقیق (کلاسیک) + سیستم‌های FST-7 و سوپرست",
            daysPerWeek = safeDays.toLong(),
            days = daysList,
            activeFlag = true
        )
    }
}
