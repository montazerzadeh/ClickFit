package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AthleteTier
import com.example.data.model.FitnessGoal
import com.example.data.model.Gender
import com.example.ui.components.RadinCard

@Composable
fun OnboardingScreen(
    onCompleteOnboarding: (
        firstName: String,
        lastName: String,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        gender: Gender,
        goal: FitnessGoal,
        preferredDaysPerWeek: Int,
        athleteTier: AthleteTier
    ) -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("25") }
    var heightText by remember { mutableStateOf("176") }
    var weightText by remember { mutableStateOf("75") }
    var gender by remember { mutableStateOf(Gender.MALE) }
    var goal by remember { mutableStateOf(FitnessGoal.BULK) }
    var preferredDays by remember { mutableIntStateOf(4) }
    var athleteTier by remember { mutableStateOf(AthleteTier.INTERMEDIATE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Radiant Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_gym),
                    contentDescription = "باشگاه هوشمند کلیک فیت",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF2E1065).copy(alpha = 0.35f),
                                    Color(0xFF1E103D).copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.FitnessCenter,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "ذخیره کامل روی گوشی • بدون نیاز به ایمیل",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "خوش آمدید به کلیک فیت",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "مشخصات خود را وارد کنید تا برنامه تمرینی و تغذیه اختصاصی‌تان ساخته شود",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            RadinCard(highlightBorder = true) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("مشخصات فردی ورزشکار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it; validationError = null },
                            label = { Text("نام *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_first_name")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it; validationError = null },
                            label = { Text("نام خانوادگی *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_last_name")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                            label = { Text("سن") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_age")
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                            label = { Text("قد (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_height")
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("وزن (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_weight")
                        )
                    }

                    Text("جنسیت", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Gender.entries.forEach { g ->
                            FilterChip(
                                selected = gender == g,
                                onClick = { gender = g },
                                label = { Text(g.titleFa) }
                            )
                        }
                    }

                    Text("هدف اصلی شما", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FitnessGoal.entries.forEach { g ->
                            FilterChip(
                                selected = goal == g,
                                onClick = { goal = g },
                                label = { Text(g.titleFa, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        "تعداد روزهای تمرین در هفته (حداقل ۴ روز پیشنهادی)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(3, 4, 5, 6).forEach { days ->
                            val selected = preferredDays == days
                            Surface(
                                onClick = { preferredDays = days },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("onboarding_days_$days")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (days == 4) "$days روز ★" else "$days روز",
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        "سطح تجربه بدنسازی (تنظیم هوشمند وزنه و حجم تمرین)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        AthleteTier.entries.forEach { tier ->
                            FilterChip(
                                selected = athleteTier == tier,
                                onClick = { athleteTier = tier },
                                label = { Text(tier.titleFa, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val fn = firstName.trim()
                            val ln = lastName.trim()
                            val age = ageText.toIntOrNull()
                            val height = heightText.toDoubleOrNull()
                            val weight = weightText.toDoubleOrNull()

                            when {
                                fn.isBlank() || ln.isBlank() -> {
                                    validationError = "لطفاً نام و نام خانوادگی خود را وارد کنید."
                                }
                                age == null || age !in 12..95 -> {
                                    validationError = "لطفاً سن معتبر (۱۲ تا ۹۵ سال) وارد کنید."
                                }
                                height == null || height !in 110.0..240.0 -> {
                                    validationError = "لطفاً قد معتبر (۱۱۰ تا ۲۴۰ سانتی‌متر) وارد کنید."
                                }
                                weight == null || weight !in 30.0..280.0 -> {
                                    validationError = "لطفاً وزن معتبر (۳۰ تا ۲۸۰ کیلوگرم) وارد کنید."
                                }
                                else -> {
                                    onCompleteOnboarding(fn, ln, age, height, weight, gender, goal, preferredDays, athleteTier)
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_submit_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "ورود به کلیک فیت و ساخت برنامه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
