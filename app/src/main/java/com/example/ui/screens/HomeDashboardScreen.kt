package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AthleteTier
import com.example.data.model.Somatotype
import com.example.data.model.SupplementEntry
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram
import com.example.data.model.WorkoutSessionLog
import com.example.hardware.BleConnectionStatus
import com.example.hardware.BleHeartRateState
import com.example.ui.components.ProgramCreationChoiceSheet
import com.example.ui.components.RadinCard
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusHeartRate
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UiState

@Composable
fun HomeDashboardScreen(
    profileState: UiState<UserProfile?>,
    programsState: UiState<List<WorkoutProgram>>,
    sessionsState: UiState<List<WorkoutSessionLog>>,
    supplementsState: UiState<List<SupplementEntry>>,
    todayDateKey: String,
    bleState: BleHeartRateState,
    localAvatarUri: String?,
    onStartWorkout: (WorkoutProgram, WorkoutDay) -> Unit,
    onCreateClassicProgram: (Int, AthleteTier) -> Unit,
    onCreateManualProgram: (Int) -> Unit,
    onNavigatePrograms: () -> Unit,
    onNavigateNutrition: () -> Unit,
    onNavigateSupplements: () -> Unit,
    onNavigateBodyLab: () -> Unit,
    onNavigateAnalytics: () -> Unit,
    onNavigateAiCoach: () -> Unit,
    onNavigateProfileTheme: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val userTier = AthleteTier.safeValueOf(profile?.athleteTier)
    val programs = (programsState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val supplements = (supplementsState as? UiState.Success)?.data.orEmpty()
    val activeProgram = programs.firstOrNull { it.activeFlag } ?: programs.firstOrNull()
    var selectedDayIndex by remember(activeProgram?.id) { mutableIntStateOf(0) }
    var pendingChoiceDays by remember { mutableStateOf<Int?>(null) }

    val avatarToShow = localAvatarUri?.takeIf { it.isNotBlank() } ?: profile?.avatarUri.orEmpty()
    val takenSuppsCount = supplements.count { it.lastTakenDate == todayDateKey }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Clean Light Header with Athlete Profile + BLE Pill + Theme Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onNavigateProfileTheme() }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarToShow.isNotBlank()) {
                            AsyncImage(
                                model = avatarToShow,
                                contentDescription = "تصویر پروفایل",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "پروفایل",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "سلام، ${profile?.displayName ?: "قهرمان"}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val soma = Somatotype.safeValueOf(profile?.somatotype)
                        val sub = if (soma != Somatotype.UNKNOWN) {
                            soma.titleFa
                        } else if (profile != null) {
                            "قد ${profile.heightCm.toInt()}cm • وزن ${profile.weightKg.toInt()}kg"
                        } else {
                            "آماده تمرین امروز"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onNavigateProfileTheme,
                        shape = RoundedCornerShape(14.dp),
                        color = if (bleState.status == BleConnectionStatus.CONNECTED) {
                            StatusHeartRate.copy(alpha = 0.14f)
                        } else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (bleState.status == BleConnectionStatus.CONNECTED) StatusHeartRate else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (bleState.status == BleConnectionStatus.CONNECTED) Icons.Filled.Favorite else Icons.Filled.Watch,
                                contentDescription = "وضعیت ساعت هوشمند",
                                tint = if (bleState.status == BleConnectionStatus.CONNECTED) StatusHeartRate else StatusCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (bleState.currentBpm > 0) "${bleState.currentBpm} BPM" else "ساعت",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = onNavigateProfileTheme,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        IconButton(onClick = onNavigateProfileTheme) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "تغییر رنگ برنامه",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 2. Radiant Hero Workout Card
        item {
            RadinCard(highlightBorder = true) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_gym),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF2E1065).copy(alpha = 0.2f),
                                            Color(0xFF1F1247).copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (activeProgram != null) "برنامه فعال شما" else "شروع سریع کلاسیک",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (activeProgram != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${activeProgram.daysPerWeek} روز در هفته",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (activeProgram != null) {
                            Text(
                                text = activeProgram.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        if (activeProgram != null && activeProgram.days.isNotEmpty()) {
                            val clampedIdx = selectedDayIndex.coerceIn(0, activeProgram.days.lastIndex)
                            val activeDay = activeProgram.days[clampedIdx]

                            Text(
                                text = "${activeDay.title} • ${activeDay.items.size} حرکت",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeDay.focusSummary.isNotBlank()) {
                                Text(
                                    text = activeDay.focusSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(activeProgram.days) { idx, day ->
                                    val selected = idx == clampedIdx
                                    Surface(
                                        onClick = { selectedDayIndex = idx },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Text(
                                            text = "روز ${day.dayNumber}",
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = { onStartWorkout(activeProgram, activeDay) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("home_play_workout_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "شروع تمرین (${activeDay.title})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = "برنامه تمرینی خود را انتخاب کنید (۳ تا ۶ روز)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "تقسیم‌بندی کلاسیک و اصولی (سینه و جلوبازو، زیربغل و پشت بازو، سرشانه، پا و شکم) یا برنامه‌ساز دستی:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(3, 4, 5, 6).forEach { days ->
                                    Button(
                                        onClick = { pendingChoiceDays = days },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("home_days_choice_$days")
                                    ) {
                                        Text(if (days == 4) "۴ روزه ★" else "$days روزه", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onCreateManualProgram(4) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("طراحی دستی در برنامه‌ساز")
                            }
                        }
                    }
                }
            }
        }

        // 3. Weekly Stats Pulse Row
        item {
            val totalSessions = sessions.size
            val totalVolume = sessions.sumOf { it.totalVolumeKg }.toLong()
            val totalCalories = sessions.sumOf { it.caloriesBurned }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.FitnessCenter,
                    label = "جلسات ثبت‌شده",
                    value = "$totalSessions",
                    accent = MaterialTheme.colorScheme.primary
                )
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Bolt,
                    label = "حجم کل (kg)",
                    value = "$totalVolume",
                    accent = StatusCyan
                )
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.LocalFireDepartment,
                    label = "کالری تمرین",
                    value = "$totalCalories",
                    accent = StatusWarning
                )
            }
        }

        // 4. Quick Access Feature Studio Grid
        item {
            Text(
                text = "ابزارها و بخش‌های تخصصی",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StudioQuickTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Restaurant,
                        title = "تغذیه دقیق بر اساس گرم",
                        subtitle = "مرغ، تخم‌مرغ، سیب‌زمینی...",
                        accent = StatusSuccess,
                        onClick = onNavigateNutrition
                    )
                    StudioQuickTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Medication,
                        title = "مکمل‌ها و قرص‌ها",
                        subtitle = if (supplements.isEmpty()) "با یادآور مصرف روزانه" else "$takenSuppsCount از ${supplements.size} مصرف امروز",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateSupplements
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StudioQuickTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Scale,
                        title = "تست وزن ایده‌آل",
                        subtitle = "محاسبه اضافه وزن و BMI",
                        accent = StatusWarning,
                        onClick = onNavigateBodyLab
                    )
                    StudioQuickTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.AccessibilityNew,
                        title = "آزمون تیپ بدنی",
                        subtitle = "اکتو، مزو و اندومورف",
                        accent = StatusCyan,
                        onClick = onNavigateBodyLab
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StudioQuickTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.AutoAwesome,
                        title = "مربی و اصلاح فرم AI",
                        subtitle = "تحلیل ویدیو و گیف حرکات",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateAiCoach
                    )
                    StudioQuickTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.BarChart,
                        title = "نمودار پیشرفت عضلانی",
                        subtitle = "آنالیز هفتگی و یادداشت‌ها",
                        accent = StatusHeartRate,
                        onClick = onNavigateAnalytics
                    )
                }
            }
        }
    }

    if (pendingChoiceDays != null) {
        val chosenDays = pendingChoiceDays!!
        ProgramCreationChoiceSheet(
            daysCount = chosenDays,
            defaultTier = userTier,
            onDismiss = { pendingChoiceDays = null },
            onChooseManual = {
                pendingChoiceDays = null
                onCreateManualProgram(chosenDays)
            },
            onChoosePresetTier = { tier ->
                pendingChoiceDays = null
                onCreateClassicProgram(chosenDays, tier)
            }
        )
    }
}

@Composable
private fun MetricMiniCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    RadinCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Surface(
                color = accent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = NumericDisplayFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioQuickTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    RadinCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                color = accent.copy(alpha = 0.13f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
