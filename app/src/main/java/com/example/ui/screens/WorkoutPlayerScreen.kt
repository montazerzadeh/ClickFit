package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MuscleGroup
import com.example.data.model.TrainingSystem
import com.example.hardware.BleConnectionStatus
import com.example.hardware.BleHeartRateState
import com.example.ui.components.AnimatedExerciseDemo
import com.example.ui.components.RadinCard
import com.example.ui.components.TrainingSystemBadge
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusHeartRate
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.ActiveWorkoutPlayerState
import kotlinx.coroutines.flow.SharedFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPlayerScreen(
    playerState: ActiveWorkoutPlayerState,
    bleState: BleHeartRateState,
    restCompletedPulse: SharedFlow<Unit>,
    onCompleteSet: () -> Unit,
    onSelectExercise: (Int) -> Unit,
    onAdjustWeight: (Int, Double) -> Unit,
    onAdjustReps: (Int, Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onOpenFinishSheet: () -> Unit,
    onDismissFinishSheet: () -> Unit,
    onConfirmFinishAndSave: (String, Int) -> Unit,
    onCancelWorkout: () -> Unit,
    onOpenBleSettings: () -> Unit
) {
    val context = LocalContext.current

    BackHandler {
        onOpenFinishSheet()
    }

    LaunchedEffect(restCompletedPulse) {
        restCompletedPulse.collect {
            triggerHapticPulse(context)
        }
    }

    val currentEx = playerState.currentExercise
    val idx = playerState.currentExerciseIndex
    val activeWeight = playerState.editableWeights[idx] ?: currentEx?.weightKg ?: 20.0
    val activeReps = playerState.editableReps[idx] ?: 10
    val completedSetsForCurrent = playerState.completedSetsByExercise[idx] ?: 0
    val totalSetsForCurrent = currentEx?.sets?.toInt() ?: 4

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .systemBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Player Telemetry Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCancelWorkout) {
                            Icon(Icons.Filled.Close, contentDescription = "خروج از پلیر")
                        }
                        Column {
                            Text(playerState.day.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${formatClock(playerState.elapsedWorkoutSeconds)} • ${playerState.totalVolumeKg.toLong()} kg حجم",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                                color = StatusCyan
                            )
                        }
                    }

                    Button(
                        onClick = onOpenFinishSheet,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
                    ) {
                        Text("پایان تمرین", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Live Smartwatch BLE Heart Rate & Calories Bar
            item {
                Surface(
                    onClick = onOpenBleSettings,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (bleState.status == BleConnectionStatus.CONNECTED) StatusHeartRate.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = StatusHeartRate, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (bleState.currentBpm > 0) "${bleState.currentBpm} BPM" else "ساعت هوشمند متصل نیست",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = NumericDisplayFamily),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (bleState.currentBpm > 0) bleState.heartRateZoneFa else "برای پایش زنده ضربان لمس کنید",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${bleState.caloriesBurnedSession.toInt()} kcal",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                                color = StatusWarning
                            )
                        }
                    }
                }
            }

            // Smart Circular Rest Timer Card (Shown prominently while resting)
            if (playerState.isResting) {
                item {
                    SmartRestTimerCard(
                        remaining = playerState.restRemainingSeconds,
                        total = playerState.restTotalSeconds,
                        systemTitle = currentEx?.let { TrainingSystem.safeValueOf(it.trainingSystem).titleFa } ?: "",
                        onAdjust = onAdjustRest,
                        onSkip = onSkipRest
                    )
                }
            }

            // Current Active Exercise Card
            if (currentEx != null) {
                val system = TrainingSystem.safeValueOf(currentEx.trainingSystem)
                item {
                    RadinCard(highlightBorder = true) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "حرکت جاری (${idx + 1} از ${playerState.day.items.size})",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                TrainingSystemBadge(system)
                            }

                            AnimatedExerciseDemo(
                                primaryUrl = currentEx.demoImageUrl,
                                secondaryUrl = currentEx.demoSecondaryUrl,
                                exerciseName = currentEx.nameFa,
                                height = 195.dp
                            )

                            Column {
                                Text(
                                    text = currentEx.nameFa,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${MuscleGroup.safeValueOf(currentEx.muscleGroup).titleFa} • استراحت ایده آل: ${currentEx.restSeconds} ثانیه",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusCyan
                                )
                                if (currentEx.instructionsFa.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = currentEx.instructionsFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Pro Training System Coaching Callout
                            if (system != TrainingSystem.STANDARD) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "نکته ${system.titleFa}: ${system.descriptionFa}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            // Set Progress Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (s in 1..totalSetsForCurrent) {
                                    val done = s <= completedSetsForCurrent
                                    val current = s == (completedSetsForCurrent + 1).coerceAtMost(totalSetsForCurrent)
                                    Surface(
                                        modifier = Modifier.weight(1f).height(34.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            done -> StatusSuccess.copy(alpha = 0.25f)
                                            current -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                done -> StatusSuccess
                                                current -> MaterialTheme.colorScheme.primary
                                                else -> Color.Transparent
                                            }
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (done) "✓" else "ست $s",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (done) StatusSuccess else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            // Weight & Reps Quick Adjusters
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StepperBox(
                                    modifier = Modifier.weight(1f),
                                    label = "وزنه (kg)",
                                    value = "$activeWeight",
                                    onMinus = { onAdjustWeight(idx, -2.5) },
                                    onPlus = { onAdjustWeight(idx, 2.5) }
                                )
                                StepperBox(
                                    modifier = Modifier.weight(1f),
                                    label = "تکرار",
                                    value = "$activeReps",
                                    onMinus = { onAdjustReps(idx, -1) },
                                    onPlus = { onAdjustReps(idx, 1) }
                                )
                            }

                            Button(
                                onClick = onCompleteSet,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("complete_set_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "ثبت ست ${(completedSetsForCurrent + 1).coerceAtMost(totalSetsForCurrent)} و شروع تایمر استراحت",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Exercises Queue ("حرکات بعدی")
            item {
                Text(
                    text = "حرکات بعدی در برنامه امروز",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (playerState.upcomingExercises.isEmpty()) {
                item {
                    RadinCard {
                        Text(
                            text = "این آخرین حرکت جلسه امروز است! با قدرت تمامش کن.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusSuccess,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(playerState.upcomingExercises) { offset, nextEx ->
                    val realIdx = idx + 1 + offset
                    val doneCount = playerState.completedSetsByExercise[realIdx] ?: 0
                    RadinCard(onClick = { onSelectExercise(realIdx) }) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "${realIdx + 1}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = NumericDisplayFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nextEx.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${nextEx.sets} ست × ${nextEx.reps} • استراحت ${nextEx.restSeconds}ث • انجام‌شده: $doneCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TrainingSystemBadge(TrainingSystem.safeValueOf(nextEx.trainingSystem))
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (playerState.showFinishSheet) {
        PostWorkoutNoteModalSheet(
            playerState = playerState,
            bleState = bleState,
            onDismiss = onDismissFinishSheet,
            onConfirmSave = onConfirmFinishAndSave
        )
    }
}

@Composable
private fun SmartRestTimerCard(
    remaining: Int,
    total: Int,
    systemTitle: String,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progress = (remaining.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    RadinCard(highlightBorder = true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primary,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${remaining}s",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = NumericDisplayFamily),
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = StatusCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("استراحت ایده‌آل ($systemTitle)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onAdjust(-15) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text("-15ث")
                    }
                    OutlinedButton(onClick = { onAdjust(15) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text("+15ث")
                    }
                    Button(onClick = onSkip, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("رد کردن")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onMinus, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Remove, contentDescription = "کاهش $label")
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = NumericDisplayFamily),
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onPlus, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = "افزایش $label")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostWorkoutNoteModalSheet(
    playerState: ActiveWorkoutPlayerState,
    bleState: BleHeartRateState,
    onDismiss: () -> Unit,
    onConfirmSave: (String, Int) -> Unit
) {
    var quickNote by remember { mutableStateOf("") }
    var pumpRating by remember { mutableIntStateOf(4) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ثبت و یادداشت سریع پایان تمرین", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "مدت: ${formatClock(playerState.elapsedWorkoutSeconds)} • ${playerState.completedSetsTotal} ست • حجم کل: ${playerState.totalVolumeKg.toLong()} kg",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusCyan
            )
            if (bleState.avgBpm > 0) {
                Text(
                    "میانگین ضربان: ${bleState.avgBpm} BPM • کالری ساعت: ${bleState.caloriesBurnedSession.toInt()} kcal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusHeartRate
                )
            }

            Text("حس پمپ عضلانی و انرژی امروز:", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { star ->
                    IconButton(onClick = { pumpRating = star }) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "امتیاز $star",
                            tint = if (star <= pumpRating) StatusWarning else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = quickNote,
                onValueChange = { quickNote = it },
                label = { Text("یادداشت سریع پایان تمرین (رکورد، فشار مفاصل، پمپ...)") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("post_workout_note_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("بازگشت به تمرین")
                }
                Button(
                    onClick = { onConfirmSave(quickNote, pumpRating) },
                    modifier = Modifier.weight(2f).height(50.dp).testTag("save_workout_session_button")
                ) {
                    Text("ذخیره جلسه در تاریخچه", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatClock(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%02d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
}

private fun triggerHapticPulse(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v?.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    } catch (_: Exception) {
    }
}
