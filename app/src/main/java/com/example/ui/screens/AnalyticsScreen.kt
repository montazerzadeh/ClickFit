package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BodyMetricEntry
import com.example.data.model.WorkoutSessionLog
import com.example.ui.components.MuscleProgressDistributionChart
import com.example.ui.components.RadinCard
import com.example.ui.components.WeeklyVolumeBarChart
import com.example.ui.components.WeightTrendLineChart
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusHeartRate
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UiState

@Composable
fun AnalyticsScreen(
    sessionsState: UiState<List<WorkoutSessionLog>>,
    metricsState: UiState<List<BodyMetricEntry>>
) {
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val metrics = (metricsState as? UiState.Success)?.data.orEmpty()
    var noteSearch by remember { mutableStateOf("") }

    val volumeBars = remember(sessions) {
        if (sessions.isEmpty()) {
            listOf("ش" to 0f, "ی" to 0f, "د" to 0f, "س" to 0f, "چ" to 0f, "پ" to 0f, "ج" to 0f)
        } else {
            sessions.take(7).reversed().mapIndexed { idx, s ->
                "ج${idx + 1}" to s.totalVolumeKg.toFloat()
            }
        }
    }

    val aggregatedMuscles = remember(sessions) {
        val map = mutableMapOf<String, Long>()
        sessions.forEach { s ->
            s.muscleSetsMap.forEach { (muscle, count) ->
                map[muscle] = (map[muscle] ?: 0L) + count
            }
        }
        map.toMap()
    }

    val weightPoints = remember(metrics) {
        metrics.take(6).reversed().mapIndexed { idx, m ->
            "ثبت ${idx + 1}" to m.weightKg.toFloat()
        }
    }

    val filteredSessions = remember(sessions, noteSearch) {
        if (noteSearch.isBlank()) sessions
        else sessions.filter {
            noteSearch.lowercase() in "${it.dayTitle} ${it.programTitle} ${it.quickNote}".lowercase()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("آنالیز هفتگی و پیشرفت عضلانی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "بررسی حجم تمرین، تعادل رشد عضلات، ضربان قلب ساعت هوشمند و یادداشت‌های جلسات",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Weekly Volume Chart
        item {
            RadinCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("نمودار حجم تمرین (کیلوگرم)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    if (sessions.isEmpty()) {
                        Text(
                            "پس از تکمیل اولین جلسه در پلیر تمرین، نمودار حجم و پیشرفت اینجا نمایش داده می‌شود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        WeeklyVolumeBarChart(bars = volumeBars)
                    }
                }
            }
        }

        // Muscle Group Distribution Chart
        item {
            RadinCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("توزیع فشار و پیشرفت گروه‌های عضلانی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (aggregatedMuscles.isEmpty()) {
                        Text(
                            "هنوز ستی ثبت نشده است؛ با ثبت تمرینات، تعادل عضلات سینه، پشت، پا و بازو نمایش داده می‌شود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        MuscleProgressDistributionChart(muscleSets = aggregatedMuscles)
                    }
                }
            }
        }

        // Body Weight Trend Chart
        if (weightPoints.size >= 2) {
            item {
                RadinCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("روند تغییرات وزن بدن", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        WeightTrendLineChart(points = weightPoints)
                    }
                }
            }
        }

        // Session Logs & Post-Workout Notes
        item {
            Text("تاریخچه تمرین و یادداشت‌های سریع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = noteSearch,
                onValueChange = { noteSearch = it },
                placeholder = { Text("جستجو در یادداشت‌ها یا عنوان تمرین...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredSessions.isEmpty()) {
            item {
                RadinCard {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EditNote, contentDescription = null, tint = StatusCyan)
                        Spacer(Modifier.width(10.dp))
                        Text("هنوز یادداشت تمرینی ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(filteredSessions, key = { it.id }) { session ->
                RadinCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(session.dayTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("${session.pumpRating}/5", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "${session.totalSets} ست • ${session.totalVolumeKg.toLong()} kg",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                                color = StatusCyan
                            )
                            Text(
                                "${session.durationSeconds / 60} دقیقه",
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusSuccess
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(14.dp))
                                Text(" ${session.caloriesBurned} kcal", style = MaterialTheme.typography.labelMedium)
                            }
                            if (session.avgHeartRate > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = StatusHeartRate, modifier = Modifier.size(14.dp))
                                    Text(" ${session.avgHeartRate} BPM", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        if (session.quickNote.isNotBlank()) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "یادداشت: ${session.quickNote}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
