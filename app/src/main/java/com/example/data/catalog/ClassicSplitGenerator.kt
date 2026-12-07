package com.example.data.catalog

import com.example.data.model.AthleteTier
import com.example.data.model.ProgramExercise
import com.example.data.model.TrainingSystem
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram

object ClassicSplitGenerator {

    private fun tmpl(id: String): ExerciseTemplate =
        ExerciseCatalogRepository.builtInExercises.first { it.id == id }

    private fun ex(
        id: String,
        tier: AthleteTier,
        system: TrainingSystem = TrainingSystem.STANDARD,
        setsOffset: Long = 0L,
        partnerId: String? = null
    ): ProgramExercise {
        val primary = tmpl(id)
        val partner = partnerId?.let { tmpl(it) }
        val effectiveSystem = if (tier == AthleteTier.BEGINNER && system != TrainingSystem.STANDARD) {
            TrainingSystem.STANDARD
        } else {
            system
        }
        val baseSets = (tier.baseSets + setsOffset).coerceIn(2L, 6L)
        return primary.toProgramExercise(
            trainingSystem = effectiveSystem,
            tier = tier,
            sets = baseSets,
            reps = tier.defaultReps,
            supersetPartner = if (effectiveSystem == TrainingSystem.SUPERSET) partner else null
        )
    }

    /**
     * Clean empty classic split skeleton when user chooses Manual Program Building ("ساخت دستی").
     */
    fun buildEmptyClassicProgram(daysCount: Int = 4): WorkoutProgram {
        val safeDays = daysCount.coerceIn(3, 6)
        val dayHeaders = when (safeDays) {
            3 -> listOf(
                WorkoutDay(1L, "روز اول: سینه و جلوبازو", "سینه + دو سر بازو"),
                WorkoutDay(2L, "روز دوم: زیربغل و پشت بازو", "پشت، لت + سه سر بازو"),
                WorkoutDay(3L, "روز سوم: پا، سرشانه و شکم", "پا کامل، دلتوئید و شکم")
            )
            4 -> listOf(
                WorkoutDay(1L, "روز اول: سینه و جلوبازو", "سینه + دو سر بازو"),
                WorkoutDay(2L, "روز دوم: زیربغل و پشت بازو", "پشت، لت + سه سر بازو"),
                WorkoutDay(3L, "روز سوم: سرشانه و ساعد", "دلتوئید سه‌گانه + ساعد"),
                WorkoutDay(4L, "روز چهارم: پا و شکم", "چهارسر، همسترینگ + شکم")
            )
            5 -> listOf(
                WorkoutDay(1L, "روز اول: سینه و شکم", "سینه کامل + شکم"),
                WorkoutDay(2L, "روز دوم: زیربغل و پشت", "لت، ذوزنقه و فیله"),
                WorkoutDay(3L, "روز سوم: سرشانه", "دلتوئید قدامی، میانی و خلفی"),
                WorkoutDay(4L, "روز چهارم: جلوبازو، پشت بازو و ساعد", "بازو کامل + ساعد"),
                WorkoutDay(5L, "روز پنجم: پا و ساق", "پا کامل + ساق")
            )
            else -> listOf(
                WorkoutDay(1L, "روز اول: سینه تخصصی", "بالاسینه، میان‌سینه و زیرسینه"),
                WorkoutDay(2L, "روز دوم: زیربغل تخصصی", "پهنا و ضخامت پشت"),
                WorkoutDay(3L, "روز سوم: سرشانه و شکم", "دلتوئید کامل + شکم"),
                WorkoutDay(4L, "روز چهارم: جلوبازو و پشت بازو", "سوپرست تخصصی بازو"),
                WorkoutDay(5L, "روز پنجم: پا و باسن", "چهارسر و همسترینگ"),
                WorkoutDay(6L, "روز ششم: ساعد، شکم و پمپ تکمیلی", "ساعد + شکم + نقاط ضعف")
            )
        }
        return WorkoutProgram(
            title = "برنامه دستی $safeDays روزه من",
            goalFocus = "طراحی شخصی با تقسیم‌بندی کلاسیک",
            daysPerWeek = safeDays.toLong(),
            days = dayHeaders,
            activeFlag = true
        )
    }

    /**
     * Generates a clean, level-tailored classic bodybuilding split (3 to 6 days, 4 experience tiers).
     * Never uses Push/Pull/Legs.
     */
    fun buildClassicProgram(
        daysCount: Int = 4,
        tier: AthleteTier = AthleteTier.INTERMEDIATE
    ): WorkoutProgram {
        val safeDays = daysCount.coerceIn(3, 6)

        fun pickDayExercises(fullPool: List<ProgramExercise>): List<ProgramExercise> =
            fullPool.take(tier.exercisesPerDay.coerceIn(3, fullPool.size))

        val daysList: List<WorkoutDay> = when (safeDays) {
            3 -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه و جلوبازو",
                    focusSummary = "سینه، بالاسینه و دو سر بازو",
                    items = pickDayExercises(
                        listOf(
                            ex("Incline_Dumbbell_Press", tier, TrainingSystem.STANDARD),
                            ex("Barbell_Bench_Press_-_Medium_Grip", tier, TrainingSystem.PYRAMID),
                            ex("Barbell_Curl", tier, TrainingSystem.STANDARD),
                            ex("Cable_Crossover", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Alternate_Incline_Dumbbell_Curl", tier, TrainingSystem.SUPERSET, partnerId = "Hammer_Curls"),
                            ex("Pushups", tier, TrainingSystem.DROP_SET)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل و پشت بازو",
                    focusSummary = "پشت، لت و سه سر بازو",
                    items = pickDayExercises(
                        listOf(
                            ex("Wide-Grip_Lat_Pulldown", tier, TrainingSystem.STANDARD),
                            ex("Seated_Cable_Rows", tier, TrainingSystem.STANDARD),
                            ex("Triceps_Pushdown_-_Rope_Attachment", tier, TrainingSystem.DROP_SET),
                            ex("Bent_Over_Barbell_Row", tier, TrainingSystem.PYRAMID),
                            ex("Lying_Triceps_Press", tier, TrainingSystem.SUPERSET, partnerId = "Triceps_Pushdown_-_Rope_Attachment"),
                            ex("One-Arm_Dumbbell_Row", tier, TrainingSystem.REST_PAUSE)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: پا، سرشانه و شکم",
                    focusSummary = "چهارسر، همسترینگ، دلتوئید و شکم",
                    items = pickDayExercises(
                        listOf(
                            ex("Leg_Press", tier, TrainingSystem.STANDARD),
                            ex("Dumbbell_Shoulder_Press", tier, TrainingSystem.STANDARD),
                            ex("Plank", tier, TrainingSystem.STANDARD),
                            ex("Side_Lateral_Raise", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.DROP_SET),
                            ex("Barbell_Full_Squat", tier, TrainingSystem.PYRAMID),
                            ex("Romanian_Deadlift", tier, TrainingSystem.SUPERSET, partnerId = "Hanging_Leg_Raise")
                        )
                    )
                )
            )
            4 -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه و جلوبازو",
                    focusSummary = "تقویت سینه + پیک جلوبازو",
                    items = pickDayExercises(
                        listOf(
                            ex("Incline_Dumbbell_Press", tier, TrainingSystem.STANDARD),
                            ex("Barbell_Bench_Press_-_Medium_Grip", tier, TrainingSystem.PYRAMID),
                            ex("Barbell_Curl", tier, TrainingSystem.STANDARD),
                            ex("Cable_Crossover", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Alternate_Incline_Dumbbell_Curl", tier, TrainingSystem.SUPERSET, partnerId = "Hammer_Curls"),
                            ex("Pushups", tier, TrainingSystem.DROP_SET)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل و پشت بازو",
                    focusSummary = "پهنا و ضخامت پشت + سه سر بازو",
                    items = pickDayExercises(
                        listOf(
                            ex("Wide-Grip_Lat_Pulldown", tier, TrainingSystem.STANDARD),
                            ex("Seated_Cable_Rows", tier, TrainingSystem.STANDARD),
                            ex("Triceps_Pushdown_-_Rope_Attachment", tier, TrainingSystem.DROP_SET),
                            ex("Bent_Over_Barbell_Row", tier, TrainingSystem.PYRAMID),
                            ex("Lying_Triceps_Press", tier, TrainingSystem.SUPERSET, partnerId = "Dips_-_Triceps_Version"),
                            ex("One-Arm_Dumbbell_Row", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.REST_PAUSE)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: سرشانه و ساعد",
                    focusSummary = "دلتوئید قدامی، جانبی، خلفی و ساعد",
                    items = pickDayExercises(
                        listOf(
                            ex("Dumbbell_Shoulder_Press", tier, TrainingSystem.PYRAMID),
                            ex("Side_Lateral_Raise", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Palms-Up_Barbell_Wrist_Curl_Over_A_Bench", tier, TrainingSystem.STANDARD),
                            ex("Face_Pull", tier, TrainingSystem.REST_PAUSE),
                            ex("Side_Lateral_Raise", tier, TrainingSystem.SUPERSET, partnerId = "Face_Pull"),
                            ex("Dumbbell_Shoulder_Press", tier, TrainingSystem.DROP_SET)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 4L,
                    title = "روز چهارم: پا و شکم",
                    focusSummary = "چهارسر ران، همسترینگ و عضلات شکم",
                    items = pickDayExercises(
                        listOf(
                            ex("Leg_Press", tier, TrainingSystem.STANDARD),
                            ex("Leg_Extensions", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Plank", tier, TrainingSystem.STANDARD),
                            ex("Romanian_Deadlift", tier, TrainingSystem.STANDARD),
                            ex("Barbell_Full_Squat", tier, TrainingSystem.PYRAMID),
                            ex("Hanging_Leg_Raise", tier, TrainingSystem.SUPERSET, partnerId = "Plank")
                        )
                    )
                )
            )
            5 -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه و شکم",
                    focusSummary = "سینه کامل + عضلات مرکزی",
                    items = pickDayExercises(
                        listOf(
                            ex("Incline_Dumbbell_Press", tier, TrainingSystem.STANDARD),
                            ex("Barbell_Bench_Press_-_Medium_Grip", tier, TrainingSystem.PYRAMID),
                            ex("Plank", tier, TrainingSystem.STANDARD),
                            ex("Cable_Crossover", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.DROP_SET),
                            ex("Pushups", tier, TrainingSystem.SUPERSET, partnerId = "Hanging_Leg_Raise"),
                            ex("Hanging_Leg_Raise", tier, TrainingSystem.REST_PAUSE)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل و پشت",
                    focusSummary = "عضلات لت، ذوزنقه و فیله",
                    items = pickDayExercises(
                        listOf(
                            ex("Wide-Grip_Lat_Pulldown", tier, TrainingSystem.STANDARD),
                            ex("Seated_Cable_Rows", tier, TrainingSystem.STANDARD),
                            ex("One-Arm_Dumbbell_Row", tier, TrainingSystem.STANDARD),
                            ex("Bent_Over_Barbell_Row", tier, TrainingSystem.PYRAMID),
                            ex("Wide-Grip_Lat_Pulldown", tier, TrainingSystem.SUPERSET, partnerId = "Face_Pull"),
                            ex("Seated_Cable_Rows", tier, TrainingSystem.FST7)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: سرشانه",
                    focusSummary = "حجم سه‌بعدی سرشانه",
                    items = pickDayExercises(
                        listOf(
                            ex("Dumbbell_Shoulder_Press", tier, TrainingSystem.PYRAMID),
                            ex("Side_Lateral_Raise", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Face_Pull", tier, TrainingSystem.REST_PAUSE),
                            ex("Side_Lateral_Raise", tier, TrainingSystem.DROP_SET),
                            ex("Dumbbell_Shoulder_Press", tier, TrainingSystem.SUPERSET, partnerId = "Side_Lateral_Raise")
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 4L,
                    title = "روز چهارم: جلوبازو، پشت بازو و ساعد",
                    focusSummary = "سوپرست تخصصی بازو و ساعد",
                    items = pickDayExercises(
                        listOf(
                            ex("Barbell_Curl", tier, TrainingSystem.SUPERSET, partnerId = "Lying_Triceps_Press"),
                            ex("Hammer_Curls", tier, TrainingSystem.STANDARD),
                            ex("Triceps_Pushdown_-_Rope_Attachment", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.DROP_SET),
                            ex("Alternate_Incline_Dumbbell_Curl", tier, TrainingSystem.REST_PAUSE),
                            ex("Palms-Up_Barbell_Wrist_Curl_Over_A_Bench", tier, TrainingSystem.STANDARD),
                            ex("Dips_-_Triceps_Version", tier, TrainingSystem.DROP_SET)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 5L,
                    title = "روز پنجم: پا و ساق",
                    focusSummary = "حجم کامل پایین‌تنه",
                    items = pickDayExercises(
                        listOf(
                            ex("Leg_Press", tier, TrainingSystem.STANDARD),
                            ex("Romanian_Deadlift", tier, TrainingSystem.STANDARD),
                            ex("Leg_Extensions", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Barbell_Full_Squat", tier, TrainingSystem.PYRAMID),
                            ex("Leg_Press", tier, TrainingSystem.DROP_SET),
                            ex("Romanian_Deadlift", tier, TrainingSystem.REST_PAUSE)
                        )
                    )
                )
            )
            else -> listOf(
                WorkoutDay(
                    dayNumber = 1L,
                    title = "روز اول: سینه تخصصی",
                    focusSummary = "بالاسینه، میان‌سینه و زیرسینه",
                    items = pickDayExercises(
                        listOf(
                            ex("Barbell_Bench_Press_-_Medium_Grip", tier, TrainingSystem.PYRAMID),
                            ex("Incline_Dumbbell_Press", tier, TrainingSystem.STANDARD),
                            ex("Pushups", tier, TrainingSystem.DROP_SET),
                            ex("Cable_Crossover", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Incline_Dumbbell_Press", tier, TrainingSystem.SUPERSET, partnerId = "Pushups"),
                            ex("Cable_Crossover", tier, TrainingSystem.REST_PAUSE)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 2L,
                    title = "روز دوم: زیربغل تخصصی",
                    focusSummary = "پهنا و ضخامت عضلات پشت",
                    items = pickDayExercises(
                        listOf(
                            ex("Wide-Grip_Lat_Pulldown", tier, TrainingSystem.STANDARD),
                            ex("One-Arm_Dumbbell_Row", tier, TrainingSystem.STANDARD),
                            ex("Seated_Cable_Rows", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Bent_Over_Barbell_Row", tier, TrainingSystem.PYRAMID),
                            ex("Wide-Grip_Lat_Pulldown", tier, TrainingSystem.SUPERSET, partnerId = "Seated_Cable_Rows"),
                            ex("One-Arm_Dumbbell_Row", tier, TrainingSystem.DROP_SET)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 3L,
                    title = "روز سوم: سرشانه و شکم",
                    focusSummary = "سرشانه کامل + کر و شکم",
                    items = pickDayExercises(
                        listOf(
                            ex("Dumbbell_Shoulder_Press", tier, TrainingSystem.PYRAMID),
                            ex("Side_Lateral_Raise", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Face_Pull", tier, TrainingSystem.STANDARD),
                            ex("Hanging_Leg_Raise", tier, TrainingSystem.SUPERSET, partnerId = "Plank"),
                            ex("Side_Lateral_Raise", tier, TrainingSystem.DROP_SET),
                            ex("Plank", tier, TrainingSystem.STANDARD)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 4L,
                    title = "روز چهارم: جلوبازو و پشت بازو",
                    focusSummary = "حجم حداکثری بازوها",
                    items = pickDayExercises(
                        listOf(
                            ex("Barbell_Curl", tier, TrainingSystem.STANDARD),
                            ex("Triceps_Pushdown_-_Rope_Attachment", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Hammer_Curls", tier, TrainingSystem.STANDARD),
                            ex("Alternate_Incline_Dumbbell_Curl", tier, TrainingSystem.SUPERSET, partnerId = "Lying_Triceps_Press"),
                            ex("Dips_-_Triceps_Version", tier, TrainingSystem.DROP_SET),
                            ex("Lying_Triceps_Press", tier, TrainingSystem.REST_PAUSE)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 5L,
                    title = "روز پنجم: پا و باسن",
                    focusSummary = "چهارسر و همسترینگ",
                    items = pickDayExercises(
                        listOf(
                            ex("Leg_Press", tier, TrainingSystem.STANDARD),
                            ex("Romanian_Deadlift", tier, TrainingSystem.STANDARD),
                            ex("Leg_Extensions", tier, if (tier == AthleteTier.ADVANCED) TrainingSystem.FST7 else TrainingSystem.STANDARD),
                            ex("Barbell_Full_Squat", tier, TrainingSystem.PYRAMID),
                            ex("Leg_Press", tier, TrainingSystem.DROP_SET),
                            ex("Leg_Extensions", tier, TrainingSystem.REST_PAUSE)
                        )
                    )
                ),
                WorkoutDay(
                    dayNumber = 6L,
                    title = "روز ششم: ساعد، شکم و پمپ تکمیلی",
                    focusSummary = "نقاط ضعف + ساعد + شکم",
                    items = pickDayExercises(
                        listOf(
                            ex("Palms-Up_Barbell_Wrist_Curl_Over_A_Bench", tier, TrainingSystem.STANDARD),
                            ex("Side_Lateral_Raise", tier, TrainingSystem.REST_PAUSE),
                            ex("Hanging_Leg_Raise", tier, TrainingSystem.SUPERSET, partnerId = "Plank"),
                            ex("Plank", tier, TrainingSystem.STANDARD),
                            ex("Face_Pull", tier, TrainingSystem.DROP_SET)
                        )
                    )
                )
            )
        }

        return WorkoutProgram(
            title = "برنامه $safeDays روزه کلاسیک (${tier.titleFa})",
            goalFocus = "سطح ${tier.titleFa} • تقسیم‌بندی کلاسیک و اصولی",
            daysPerWeek = safeDays.toLong(),
            days = daysList,
            activeFlag = true
        )
    }
}
