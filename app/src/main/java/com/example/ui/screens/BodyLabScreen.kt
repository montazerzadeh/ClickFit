package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActivityLevel
import com.example.data.model.BodyCalculator
import com.example.data.model.FitnessGoal
import com.example.data.model.Gender
import com.example.data.model.Somatotype
import com.example.data.model.UserProfile
import com.example.ui.components.RadinCard
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UiState
import kotlin.math.abs

@Composable
fun BodyLabScreen(
    profileState: UiState<UserProfile?>,
    onSaveBodyProfile: (
        firstName: String,
        lastName: String,
        age: Int,
        gender: Gender,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        somatotype: Somatotype,
        goal: FitnessGoal,
        recordHistory: Boolean
    ) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("تست وزن ایده‌آل") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("تیپ بدنی") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("ابزار 1RM") })
        }

        when (selectedTab) {
            0 -> IdealWeightCalculatorTab(profile = profile, onSave = onSaveBodyProfile)
            1 -> SomatotypeAnalyzerTab(profile = profile, onSaveSomatotype = onSaveBodyProfile)
            else -> OneRepMaxAndPlateTab()
        }
    }
}

@Composable
private fun IdealWeightCalculatorTab(
    profile: UserProfile?,
    onSave: (String, String, Int, Gender, Double, Double, ActivityLevel, Somatotype, FitnessGoal, Boolean) -> Unit
) {
    var ageText by remember(profile) { mutableStateOf((profile?.age ?: 26L).toString()) }
    var heightText by remember(profile) { mutableStateOf((profile?.heightCm ?: 178.0).toInt().toString()) }
    var weightText by remember(profile) { mutableStateOf((profile?.weightKg ?: 78.0).toInt().toString()) }
    var gender by remember(profile) { mutableStateOf(Gender.safeValueOf(profile?.gender)) }
    var activity by remember(profile) { mutableStateOf(ActivityLevel.safeValueOf(profile?.activityLevel)) }
    var goal by remember(profile) { mutableStateOf(FitnessGoal.safeValueOf(profile?.goal)) }

    val age = (ageText.toIntOrNull() ?: 26).coerceIn(12, 100)
    val height = (heightText.toDoubleOrNull() ?: 175.0).coerceIn(110.0, 230.0)
    val weight = (weightText.toDoubleOrNull() ?: 75.0).coerceIn(30.0, 250.0)
    val result = remember(age, height, weight, gender, activity, goal) {
        BodyCalculator.analyze(weight, height, age, gender, activity, goal)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RadinCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مشخصات فردی و بدنی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Gender.entries.forEach { g ->
                            FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.titleFa) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("وزن (kg)") },
                            modifier = Modifier.weight(1f).testTag("body_weight_input")
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("قد (cm)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter(Char::isDigit) },
                            label = { Text("سن") },
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Text("سطح فعالیت:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ActivityLevel.entries) { a ->
                            FilterChip(selected = activity == a, onClick = { activity = a }, label = { Text(a.titleFa) })
                        }
                    }
                    Text("هدف فعلی:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FitnessGoal.entries) { fg ->
                            FilterChip(selected = goal == fg, onClick = { goal = fg }, label = { Text(fg.titleFa) })
                        }
                    }
                }
            }
        }

        item {
            RadinCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("نتیجه تست وزن ایده‌آل و آنالیز", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        result.statusSummaryFa,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (abs(result.weightDeltaKg) <= 2.0) StatusSuccess else StatusWarning,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ResultStatChip("وزن ایده‌آل", "${result.idealWeightKg} kg", Modifier.weight(1f))
                        ResultStatChip("شاخص BMI", "${result.bmi} (${result.bmiCategoryFa})", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ResultStatChip("بازه سالم", "${result.healthyRangeMinKg}–${result.healthyRangeMaxKg} kg", Modifier.weight(1f))
                        ResultStatChip("تخمین چربی", "${result.estimatedBodyFatPercent}%", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ResultStatChip("کالری پایه (BMR)", "${result.bmr} kcal", Modifier.weight(1f))
                        ResultStatChip("کالری هدف", "${result.targetCalories} kcal", Modifier.weight(1f))
                    }

                    Text(
                        "پیشنهاد درشت‌مغذی روزانه: پروتئین ${result.proteinTargetGrams}g • کربوهیدرات ${result.carbsTargetGrams}g • چربی ${result.fatsTargetGrams}g",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusCyan
                    )

                    Button(
                        onClick = {
                            onSave(
                                profile?.firstName ?: "ورزشکار",
                                profile?.lastName.orEmpty(),
                                age,
                                gender,
                                height,
                                weight,
                                activity,
                                Somatotype.safeValueOf(profile?.somatotype),
                                goal,
                                true
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("ذخیره در سوابق بدنی و نمودار پیشرفت")
                    }
                }
            }
        }
    }
}

@Composable
private fun SomatotypeAnalyzerTab(
    profile: UserProfile?,
    onSaveSomatotype: (String, String, Int, Gender, Double, Double, ActivityLevel, Somatotype, FitnessGoal, Boolean) -> Unit
) {
    var q1 by remember { mutableIntStateOf(1) } // 0=ecto, 1=meso, 2=endo
    var q2 by remember { mutableIntStateOf(1) }
    var q3 by remember { mutableIntStateOf(1) }
    var q4 by remember { mutableIntStateOf(1) }

    val scores = listOf(q1, q2, q3, q4)
    val ectoScore = scores.count { it == 0 }
    val mesoScore = scores.count { it == 1 }
    val endoScore = scores.count { it == 2 }

    val detected = when {
        ectoScore >= mesoScore && ectoScore >= endoScore -> Somatotype.ECTOMORPH
        endoScore >= mesoScore && endoScore >= ectoScore -> Somatotype.ENDOMORPH
        else -> Somatotype.MESOMORPH
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_somatotype_guide),
                contentDescription = "راهنمای تیپ‌های بدنی",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(22.dp))
            )
        }

        item {
            RadinCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("آزمون تشخیص سریع تیپ بدنی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    QuizQuestionRow(
                        question = "۱. ضخامت استخوان مچ دست و مفاصل شما چگونه است؟",
                        options = listOf("ظریف و باریک", "متوسط و متناسب", "درشت و پهن"),
                        selected = q1,
                        onSelect = { q1 = it }
                    )
                    QuizQuestionRow(
                        question = "۲. واکنش بدن شما به افزایش کالری و غذا چیست؟",
                        options = listOf("سخت وزن می‌گیرم", "سریع عضله می‌گیرم", "زود چربی ذخیره می‌کنم"),
                        selected = q2,
                        onSelect = { q2 = it }
                    )
                    QuizQuestionRow(
                        question = "۳. فرم طبیعی شانه‌ها و کمر شما:",
                        options = listOf("شانه‌های کم‌عرض و کشیده", "شانه پهن و کمر باریک", "ساختار پرحجم و پهن"),
                        selected = q3,
                        onSelect = { q3 = it }
                    )
                    QuizQuestionRow(
                        question = "۴. سطح انرژی و سرعت سوخت‌وساز:",
                        options = listOf("متابولیسم بسیار سریع", "انرژی بالا و ریکاوری خوب", "متابولیسم آهسته‌تر"),
                        selected = q4,
                        onSelect = { q4 = it }
                    )
                }
            }
        }

        item {
            RadinCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تیپ بدنی شما: ${detected.titleFa}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(detected.summaryFa, style = MaterialTheme.typography.bodyLarge)
                    Text("سیستم تمرینی پیشنهادی: ${detected.recommendedSystems}", style = MaterialTheme.typography.titleMedium, color = StatusCyan, fontWeight = FontWeight.Bold)

                    Text("نکات کلیدی که باید در تمرینات لحاظ کنید:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    detected.trainingTipsFa.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodyMedium)
                    }

                    Text("توصیه‌های تغذیه‌ای تیپ بدنی شما:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    detected.nutritionTipsFa.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            onSaveSomatotype(
                                profile?.firstName ?: "ورزشکار",
                                profile?.lastName.orEmpty(),
                                (profile?.age ?: 26L).toInt(),
                                Gender.safeValueOf(profile?.gender),
                                profile?.heightCm ?: 178.0,
                                profile?.weightKg ?: 78.0,
                                ActivityLevel.safeValueOf(profile?.activityLevel),
                                detected,
                                FitnessGoal.safeValueOf(profile?.goal),
                                false
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("ثبت «${detected.titleFa}» در پروفایل")
                    }
                }
            }
        }
    }
}

@Composable
private fun OneRepMaxAndPlateTab() {
    var weightText by remember { mutableStateOf("80") }
    var repsText by remember { mutableStateOf("8") }
    val w = weightText.toDoubleOrNull() ?: 80.0
    val r = (repsText.toIntOrNull() ?: 8).coerceIn(1, 30)
    val oneRm = BodyCalculator.calculateOneRepMax(w, r)

    // Barbell plate calculator (20kg bar)
    val perSide = ((w - 20.0).coerceAtLeast(0.0)) / 2.0
    val plates = remember(perSide) {
        var rem = perSide
        val result = mutableListOf<Double>()
        listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25).forEach { p ->
            while (rem + 0.01 >= p) {
                result.add(p)
                rem -= p
            }
        }
        result
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RadinCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("محاسبه یک تکرار بیشینه (1RM)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("وزنه کل (kg)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = repsText,
                            onValueChange = { repsText = it.filter(Char::isDigit) },
                            label = { Text("تعداد تکرار") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "رکورد 1RM تخمینی شما: $oneRm کیلوگرم",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = NumericDisplayFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ResultStatChip("۸۵٪ قدرت", "${(oneRm * 0.85).toInt()} kg", Modifier.weight(1f))
                        ResultStatChip("۷۵٪ حجم", "${(oneRm * 0.75).toInt()} kg", Modifier.weight(1f))
                        ResultStatChip("۶۵٪ استقامت", "${(oneRm * 0.65).toInt()} kg", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            RadinCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("چیدمان صفحه هالتر (هالتر ۲۰ کیلویی)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("وزنه هر طرف: $perSide کیلوگرم", style = MaterialTheme.typography.bodyMedium, color = StatusCyan)
                    Text(
                        text = if (plates.isEmpty()) "فقط میله هالتر خالی (۲۰ kg)"
                        else "صفحات هر طرف: ${plates.joinToString(" + ") { "${it}kg" }}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = NumericDisplayFamily),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun QuizQuestionRow(
    question: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(options.indices.toList()) { idx ->
                FilterChip(
                    selected = selected == idx,
                    onClick = { onSelect(idx) },
                    label = { Text(options[idx]) }
                )
            }
        }
    }
}
