package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.Locale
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MuscleGroup
import com.example.data.model.TrainingSystem
import com.example.hardware.BleConnectionStatus
import com.example.hardware.BleHeartRateState
import com.example.hardware.WorkoutSoundPlayer
import com.example.ui.components.AnimatedExerciseDemo
import com.example.ui.components.RadinCard
import com.example.ui.components.TrainingSystemBadge
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusHeartRate
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.rememberBrandGradient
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
    onAdjustPartnerWeight: (Int, Double) -> Unit,
    onAdjustPartnerReps: (Int, Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onOpenFinishSheet: () -> Unit,
    onDismissFinishSheet: () -> Unit,
    onConfirmFinishAndSave: (String, Int) -> Unit,
    onCancelWorkout: () -> Unit,
    onOpenBleSettings: () -> Unit
) {
    val context = LocalContext.current
    var soundEnabled by remember { mutableStateOf(true) }

    BackHandler {
        onOpenFinishSheet()
    }

    LaunchedEffect(playerState.isResting, playerState.restRemainingSeconds, soundEnabled) {
        if (soundEnabled && playerState.isResting && playerState.restRemainingSeconds in 1..3) {
            WorkoutSoundPlayer.playCountdownTick(playerState.restRemainingSeconds)
        }
    }

    LaunchedEffect(restCompletedPulse) {
        restCompletedPulse.collect {
            triggerHapticPulse(context)
            if (soundEnabled) {
                WorkoutSoundPlayer.playRestFinishedChime()
            }
        }
    }

    val currentEx = playerState.currentExercise
    val idx = playerState.currentExerciseIndex
    val activeWeight = playerState.editableWeights[idx] ?: currentEx?.weightKg ?: 20.0
    val activeReps = playerState.editableReps[idx] ?: 15
    val activePartnerWeight = playerState.editablePartnerWeights[idx] ?: currentEx?.supersetPartnerWeightKg ?: 15.0
    val activePartnerReps = playerState.editablePartnerReps[idx] ?: 15
    val completedSetsForCurrent = playerState.completedSetsByExercise[idx] ?: 0
    val totalSetsForCurrent = currentEx?.sets?.toInt() ?: 4
    val system = currentEx?.let { TrainingSystem.safeValueOf(it.trainingSystem) } ?: TrainingSystem.STANDARD
    val hasSupersetPartner = system == TrainingSystem.SUPERSET && !currentEx?.supersetPartnerName.isNullOrBlank()

    Column(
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
        // 1. Pinned Top Player Telemetry Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onCancelWorkout) {
                    Icon(Icons.Filled.Close, contentDescription = "خروج از پلیر")
                }
                Column {
                    Text(
                        text = playerState.day.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatClock(playerState.elapsedWorkoutSeconds)} • ${playerState.totalVolumeKg.toLong()} kg حجم",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                        color = StatusCyan
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = if (soundEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = { soundEnabled = !soundEnabled },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("workout_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "قطع صدای تایمر" else "فعال‌سازی صدای تایمر",
                            tint = if (soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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

        // 2. Always-Visible Sticky Set Specs & Rest Timer HUD (stays visible while scrolling!)
        if (currentEx != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (playerState.isResting) 1.5.dp else 1.dp,
                    color = if (playerState.isResting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentEx.nameFa + if (hasSupersetPartner) " + ${currentEx.supersetPartnerName}" else "",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ست ${(completedSetsForCurrent + 1).coerceAtMost(totalSetsForCurrent)} از $totalSetsForCurrent • ${activeWeight}kg × $activeReps • استراحت ${currentEx.restSeconds}ث",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = NumericDisplayFamily),
                                color = StatusCyan
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (idx > 0) onSelectExercise(idx - 1) },
                                enabled = idx > 0,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("hud_prev_exercise_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "حرکت قبلی")
                            }
                            Text(
                                text = "${idx + 1}/${playerState.day.items.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (idx + 1 < playerState.day.items.size) onSelectExercise(idx + 1) },
                                enabled = idx + 1 < playerState.day.items.size,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("hud_next_exercise_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "حرکت بعدی")
                            }
                        }
                    }

                    if (playerState.isResting) {
                        val restProgress = (playerState.restRemainingSeconds.toFloat() /
                            playerState.restTotalSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        val isUrgentRest = playerState.restRemainingSeconds <= 3
                        val timerAccent = if (isUrgentRest) StatusWarning else MaterialTheme.colorScheme.primary
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, tint = timerAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isUrgentRest) {
                                            "آماده شو! ${playerState.restRemainingSeconds} ثانیه"
                                        } else {
                                            "استراحت: ${playerState.restRemainingSeconds} ثانیه"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = NumericDisplayFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = timerAccent
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { onAdjustRest(-15) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("-15ث", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { onAdjustRest(15) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("+15ث", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Button(
                                        onClick = onSkipRest,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("رد", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { restProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }
                }
            }
        }

        // 3. Scrollable Session Content
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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

            if (playerState.isResting) {
                item {
                    SmartRestTimerCard(
                        remaining = playerState.restRemainingSeconds,
                        total = playerState.restTotalSeconds,
                        systemTitle = system.titleFa,
                        onAdjust = onAdjustRest,
                        onSkip = onSkipRest
                    )
                }
            }

            // Current Active Exercise Card
            if (currentEx != null) {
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
                                height = 190.dp
                            )

                            Column {
                                Text(
                                    text = currentEx.nameFa,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${MuscleGroup.safeValueOf(currentEx.muscleGroup).titleFa} • استراحت ایده‌آل: ${currentEx.restSeconds} ثانیه",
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

                            // Superset Movement 2 Panel
                            if (hasSupersetPartner) {
                                Surface(
                                    color = StatusCyan.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, StatusCyan.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "حرکت دوم سوپرست (بلافاصله پس از حرکت اول):",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = StatusCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (currentEx.supersetPartnerImageUrl.isNotBlank()) {
                                            AnimatedExerciseDemo(
                                                primaryUrl = currentEx.supersetPartnerImageUrl,
                                                secondaryUrl = currentEx.supersetPartnerSecondaryUrl,
                                                exerciseName = currentEx.supersetPartnerName,
                                                height = 145.dp
                                            )
                                        }
                                        Text(
                                            text = currentEx.supersetPartnerName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (currentEx.supersetPartnerInstructions.isNotBlank()) {
                                            Text(
                                                text = currentEx.supersetPartnerInstructions,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StepperBox(
                                                modifier = Modifier.weight(1f),
                                                label = "وزنه حرکت ۲ (kg)",
                                                value = "$activePartnerWeight",
                                                onMinus = { onAdjustPartnerWeight(idx, -2.5) },
                                                onPlus = { onAdjustPartnerWeight(idx, 2.5) }
                                            )
                                            StepperBox(
                                                modifier = Modifier.weight(1f),
                                                label = "تکرار حرکت ۲",
                                                value = "$activePartnerReps",
                                                onMinus = { onAdjustPartnerReps(idx, -1) },
                                                onPlus = { onAdjustPartnerReps(idx, 1) }
                                            )
                                        }
                                    }
                                }
                            }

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

                            // Weight & Reps Quick Adjusters for Primary Exercise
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

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rememberBrandGradient())
                            ) {
                                Button(
                                    onClick = {
                                        if (soundEnabled) WorkoutSoundPlayer.playSetLoggedTone()
                                        onCompleteSet()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { if (idx > 0) onSelectExercise(idx - 1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Text("حرکت قبلی")
                                }
                                OutlinedButton(
                                    onClick = { if (idx + 1 < playerState.day.items.size) onSelectExercise(idx + 1) },
                                    enabled = idx + 1 < playerState.day.items.size,
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Text("حرکت بعدی")
                                }
                            }
                        }
                    }
                }
            }

            // Full Session Exercises List (every exercise clickable, previous or next!)
            item {
                Text(
                    text = "تمام حرکات جلسه امروز (لمس برای جابجایی آزاد)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            itemsIndexed(playerState.day.items) { exIdx, itemEx ->
                val isCurrent = exIdx == idx
                val doneCount = playerState.completedSetsByExercise[exIdx] ?: 0
                val isDone = doneCount >= itemEx.sets.toInt()
                val exTitle = if (TrainingSystem.safeValueOf(itemEx.trainingSystem) == TrainingSystem.SUPERSET &&
                    itemEx.supersetPartnerName.isNotBlank()
                ) {
                    "${itemEx.nameFa} + ${itemEx.supersetPartnerName}"
                } else {
                    itemEx.nameFa
                }

                RadinCard(
                    highlightBorder = isCurrent,
                    onClick = { onSelectExercise(exIdx) },
                    modifier = Modifier.testTag("player_exercise_item_$exIdx")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.primary
                                isDone -> StatusSuccess.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isDone && !isCurrent) "✓" else "${exIdx + 1}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = NumericDisplayFamily),
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.onPrimary
                                        isDone -> StatusSuccess
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                            )
                            Text(
                                text = "${itemEx.sets} ست × ${itemEx.reps} • استراحت ${itemEx.restSeconds}ث • انجام‌شده: $doneCount/${itemEx.sets}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TrainingSystemBadge(TrainingSystem.safeValueOf(itemEx.trainingSystem))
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
    return if (h > 0) String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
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
