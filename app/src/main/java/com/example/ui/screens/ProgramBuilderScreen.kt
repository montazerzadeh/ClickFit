package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ClassicSplitGenerator
import com.example.data.catalog.ExerciseCatalogRepository
import com.example.data.catalog.ExerciseTemplate
import com.example.data.model.AthleteTier
import com.example.data.model.CustomExercise
import com.example.data.model.DifficultyLevel
import com.example.data.model.MuscleGroup
import com.example.data.model.ProgramExercise
import com.example.data.model.TrainingSystem
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram
import com.example.ui.components.AnimatedExerciseDemo
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.ProgramCreationChoiceSheet
import com.example.ui.components.RadinCard
import com.example.ui.components.TrainingSystemBadge
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramBuilderScreen(
    programsState: UiState<List<WorkoutProgram>>,
    customExercisesState: UiState<List<CustomExercise>>,
    athleteTier: AthleteTier,
    pendingDraftProgram: WorkoutProgram?,
    aiLookupState: AiTaskState<com.example.data.ai.ExerciseLookupResult>,
    onConsumeDraftProgram: () -> Unit,
    onSaveProgram: (WorkoutProgram) -> Unit,
    onDeleteProgram: (String) -> Unit,
    onStartWorkout: (WorkoutProgram, WorkoutDay) -> Unit,
    onCreateClassicProgram: (Int, AthleteTier) -> Unit,
    onSaveCustomExercise: (CustomExercise) -> Unit,
    onSearchAiExercise: (String) -> Unit
) {
    val programs = (programsState as? UiState.Success)?.data.orEmpty()
    val customExercises = (customExercisesState as? UiState.Success)?.data.orEmpty()

    var editingProgram by remember { mutableStateOf<WorkoutProgram?>(null) }
    var showExercisePickerForDay by remember { mutableStateOf<Int?>(null) }
    var editingSystemTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showCustomExerciseDialog by remember { mutableStateOf(false) }
    var pendingChoiceDays by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(pendingDraftProgram) {
        if (pendingDraftProgram != null) {
            editingProgram = pendingDraftProgram
            onConsumeDraftProgram()
        }
    }

    if (editingProgram != null) {
        ProgramEditorView(
            initialProgram = editingProgram!!,
            onCancel = { editingProgram = null },
            onSave = { saved ->
                onSaveProgram(saved)
                editingProgram = null
            },
            onOpenExercisePicker = { dayIdx -> showExercisePickerForDay = dayIdx },
            onEditExerciseConfig = { dayIdx, exIdx -> editingSystemTarget = dayIdx to exIdx }
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("برنامه‌های تمرینی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "برنامه خودتان را با سیستم‌های حرفه‌ای بسازید یا با یک لمس پلی کنید",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { pendingChoiceDays = 4 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("create_program_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("ساخت برنامه")
                    }
                }
            }

            item {
                RadinCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ساخت سریع بر اساس تعداد روز تمرین در هفته:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(3, 4, 5, 6).forEach { days ->
                                OutlinedButton(
                                    onClick = { pendingChoiceDays = days },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("programs_days_choice_$days")
                                ) {
                                    Text(if (days == 4) "۴ روز ★" else "$days روز")
                                }
                            }
                        }
                    }
                }
            }

            if (programsState is UiState.Loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (programs.isEmpty()) {
                item {
                    RadinCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("هنوز برنامه‌ای نساخته‌اید", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "روی یکی از گزینه‌های ۳ تا ۶ روزه بالا بزنید تا بین ساخت دستی یا برنامه پیش‌فرض در ۴ سطح انتخاب کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(programs, key = { it.id }) { program ->
                    RadinCard(highlightBorder = program.activeFlag) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(program.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${program.daysPerWeek} روز در هفته • ${program.goalFocus.ifBlank { "تمرین اختصاصی" }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingProgram = program }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "ویرایش برنامه", tint = StatusCyan)
                                    }
                                    IconButton(onClick = { onDeleteProgram(program.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف برنامه", tint = StatusDanger)
                                    }
                                }
                            }

                            program.days.forEach { day ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(day.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${day.items.size} حرکت • ${day.items.take(3).joinToString("، ") {
                                                    if (it.supersetPartnerName.isNotBlank()) "${it.nameFa}+${it.supersetPartnerName}" else it.nameFa
                                                }}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(
                                            onClick = { onStartWorkout(program, day) },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("پلی")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingChoiceDays != null) {
        val chosenDays = pendingChoiceDays!!
        ProgramCreationChoiceSheet(
            daysCount = chosenDays,
            defaultTier = athleteTier,
            onDismiss = { pendingChoiceDays = null },
            onChooseManual = {
                pendingChoiceDays = null
                editingProgram = ClassicSplitGenerator.buildEmptyClassicProgram(chosenDays)
            },
            onChoosePresetTier = { tier ->
                pendingChoiceDays = null
                onCreateClassicProgram(chosenDays, tier)
            }
        )
    }

    // Exercise Picker Bottom Sheet (Supports 2-step Superset Selection)
    if (showExercisePickerForDay != null && editingProgram != null) {
        val targetDayIdx = showExercisePickerForDay!!
        ExercisePickerModalSheet(
            customExercises = customExercises,
            aiLookupState = aiLookupState,
            onDismiss = { showExercisePickerForDay = null },
            onSearchAi = onSearchAiExercise,
            onOpenCreateCustom = { showCustomExerciseDialog = true },
            onSelectExercise = { primary, system, partner ->
                val curProg = editingProgram ?: return@ExercisePickerModalSheet
                val programEx = primary.toProgramExercise(
                    trainingSystem = system,
                    tier = athleteTier,
                    reps = "15",
                    supersetPartner = partner
                )
                val updatedDays = curProg.days.mapIndexed { idx, d ->
                    if (idx == targetDayIdx) d.copy(items = d.items + programEx) else d
                }
                editingProgram = curProg.copy(days = updatedDays)
                showExercisePickerForDay = null
            }
        )
    }

    // Exercise Pro System / Superset 2nd Exercise / Sets / Rest Config Sheet
    if (editingSystemTarget != null && editingProgram != null) {
        val (dayIdx, exIdx) = editingSystemTarget!!
        val targetEx = editingProgram?.days?.getOrNull(dayIdx)?.items?.getOrNull(exIdx)
        if (targetEx != null) {
            ExerciseConfigSheet(
                exercise = targetEx,
                customExercises = customExercises,
                athleteTier = athleteTier,
                onDismiss = { editingSystemTarget = null },
                onSave = { updatedEx ->
                    val curProg = editingProgram ?: return@ExerciseConfigSheet
                    val updatedDays = curProg.days.mapIndexed { dI, d ->
                        if (dI == dayIdx) {
                            d.copy(items = d.items.mapIndexed { eI, e -> if (eI == exIdx) updatedEx else e })
                        } else d
                    }
                    editingProgram = curProg.copy(days = updatedDays)
                    editingSystemTarget = null
                }
            )
        }
    }

    if (showCustomExerciseDialog) {
        CreateCustomExerciseSheet(
            onDismiss = { showCustomExerciseDialog = false },
            onSave = { custom ->
                onSaveCustomExercise(custom)
                showCustomExerciseDialog = false
            }
        )
    }
}

@Composable
private fun ProgramEditorView(
    initialProgram: WorkoutProgram,
    onCancel: () -> Unit,
    onSave: (WorkoutProgram) -> Unit,
    onOpenExercisePicker: (Int) -> Unit,
    onEditExerciseConfig: (Int, Int) -> Unit
) {
    var title by remember(initialProgram.id, initialProgram.daysPerWeek) { mutableStateOf(initialProgram.title) }
    var goalFocus by remember(initialProgram.id, initialProgram.daysPerWeek) { mutableStateOf(initialProgram.goalFocus) }
    var daysCount by remember(initialProgram.id, initialProgram.daysPerWeek) {
        mutableIntStateOf(initialProgram.daysPerWeek.toInt().coerceIn(3, 6))
    }
    val days = remember(initialProgram.id, initialProgram.daysPerWeek) {
        mutableStateListOf<WorkoutDay>().apply {
            addAll(initialProgram.days)
            while (size < daysCount) {
                add(WorkoutDay(dayNumber = (size + 1).toLong(), title = "روز ${size + 1}"))
            }
        }
    }
    var selectedDayTab by remember { mutableIntStateOf(0) }

    fun syncDaysToCount(newCount: Int) {
        daysCount = newCount.coerceIn(3, 6)
        val presetHeaders = ClassicSplitGenerator.buildEmptyClassicProgram(daysCount).days
        while (days.size < daysCount) {
            val idx = days.size
            val header = presetHeaders.getOrNull(idx)
            days.add(
                WorkoutDay(
                    dayNumber = (idx + 1).toLong(),
                    title = header?.title ?: "روز ${idx + 1}",
                    focusSummary = header?.focusSummary.orEmpty()
                )
            )
        }
        while (days.size > daysCount && days.size > 3) {
            days.removeAt(days.lastIndex)
        }
        if (selectedDayTab >= days.size) selectedDayTab = days.lastIndex
    }

    if (initialProgram.days.size == days.size) {
        initialProgram.days.forEachIndexed { idx, d ->
            if (days[idx].items != d.items) {
                days[idx] = days[idx].copy(items = d.items)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("طراحی برنامه شخصی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Row {
                    TextButton(onClick = onCancel) { Text("انصراف") }
                    Button(
                        onClick = {
                            onSave(
                                initialProgram.copy(
                                    title = title.ifBlank { "برنامه تمرینی من" },
                                    goalFocus = goalFocus,
                                    daysPerWeek = daysCount.toLong(),
                                    days = days.toList()
                                )
                            )
                        },
                        modifier = Modifier.testTag("save_program_button")
                    ) {
                        Text("ذخیره برنامه")
                    }
                }
            }
        }

        item {
            RadinCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("نام برنامه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = goalFocus,
                        onValueChange = { goalFocus = it },
                        label = { Text("هدف برنامه (مثلاً حجم + FST-7)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("تعداد روزهای تمرین در هفته (۳ تا ۶ روز):", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(3, 4, 5, 6)) { n ->
                            FilterChip(
                                selected = daysCount == n,
                                onClick = { syncDaysToCount(n) },
                                label = { Text(if (n == 4) "۴ روز ★" else "$n روز") }
                            )
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(days) { idx, d ->
                    FilterChip(
                        selected = selectedDayTab == idx,
                        onClick = { selectedDayTab = idx },
                        label = { Text("روز ${idx + 1}") }
                    )
                }
            }
        }

        val activeDay = days.getOrNull(selectedDayTab)
        if (activeDay != null) {
            item {
                OutlinedTextField(
                    value = activeDay.title,
                    onValueChange = { newTitle ->
                        days[selectedDayTab] = activeDay.copy(title = newTitle)
                    },
                    label = { Text("عنوان روز ${selectedDayTab + 1} (مثلاً سینه و جلو بازو)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            itemsIndexed(activeDay.items) { exIdx, ex ->
                val isSuperset = TrainingSystem.safeValueOf(ex.trainingSystem) == TrainingSystem.SUPERSET
                RadinCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${MuscleGroup.safeValueOf(ex.muscleGroup).titleFa} • ${ex.sets} ست × ${ex.reps} • ${ex.weightKg} kg • استراحت ${ex.restSeconds}ث",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isSuperset) {
                                    Spacer(Modifier.height(4.dp))
                                    Surface(
                                        color = StatusCyan.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = if (ex.supersetPartnerName.isNotBlank()) {
                                                "حرکت دوم سوپرست: ${ex.supersetPartnerName} (${ex.supersetPartnerWeightKg} kg × ${ex.supersetPartnerReps})"
                                            } else {
                                                "حرکت دوم سوپرست انتخاب نشده — برای انتخاب روی تنظیمات بزنید"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StatusCyan,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    val updated = activeDay.items.toMutableList().apply { removeAt(exIdx) }
                                    days[selectedDayTab] = activeDay.copy(items = updated)
                                }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "حذف حرکت", tint = StatusDanger)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TrainingSystemBadge(TrainingSystem.safeValueOf(ex.trainingSystem))
                                DifficultyBadge(DifficultyLevel.safeValueOf(ex.difficulty))
                            }
                            TextButton(onClick = { onEditExerciseConfig(selectedDayTab, exIdx) }) {
                                Text(if (isSuperset && ex.supersetPartnerName.isBlank()) "انتخاب حرکت دوم و تنظیمات" else "تنظیم سیستم و ست‌ها")
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { onOpenExercisePicker(selectedDayTab) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("add_exercise_to_day_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("انتخاب حرکت از دسته‌بندی عضلات و گیف‌های AI")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePickerModalSheet(
    customExercises: List<CustomExercise>,
    aiLookupState: AiTaskState<com.example.data.ai.ExerciseLookupResult>,
    onDismiss: () -> Unit,
    onSearchAi: (String) -> Unit,
    onOpenCreateCustom: () -> Unit,
    onSelectExercise: (ExerciseTemplate, TrainingSystem, ExerciseTemplate?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
    var selectedDifficulty by remember { mutableStateOf<DifficultyLevel?>(null) }
    var selectedSystem by remember { mutableStateOf(TrainingSystem.STANDARD) }
    var pendingSupersetPrimary by remember { mutableStateOf<ExerciseTemplate?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val customTemplates = remember(customExercises) {
        customExercises.map { ce ->
            ExerciseTemplate(
                id = ce.id,
                nameFa = ce.nameFa,
                nameEn = ce.nameEn,
                muscleGroup = MuscleGroup.safeValueOf(ce.muscleGroup),
                difficulty = DifficultyLevel.safeValueOf(ce.difficulty),
                equipmentFa = ce.equipment.ifBlank { "سفارشی" },
                defaultReps = "15",
                defaultRestSec = 75,
                instructionsFa = ce.instructions,
                imageUrls = listOfNotNull(
                    ce.demoImageUrl.takeIf { it.isNotBlank() },
                    ce.demoSecondaryUrl.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    val allTemplates = customTemplates + ExerciseCatalogRepository.builtInExercises
    val filtered = allTemplates.filter { ex ->
        (selectedMuscle == null || ex.muscleGroup == selectedMuscle) &&
            (selectedDifficulty == null || ex.difficulty == selectedDifficulty) &&
            (searchQuery.isBlank() || searchQuery.lowercase() in "${ex.nameFa} ${ex.nameEn}".lowercase())
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedSystem == TrainingSystem.SUPERSET && pendingSupersetPrimary != null) {
                        "انتخاب حرکت دوم سوپرست"
                    } else {
                        "انتخاب حرکت و سیستم تمرینی"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenCreateCustom) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("حرکت سفارشی")
                }
            }

            if (selectedSystem == TrainingSystem.SUPERSET) {
                Surface(
                    color = StatusCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusCyan.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pendingSupersetPrimary == null) {
                                    "مرحله ۱ از ۲: ابتدا حرکت اول سوپرست را انتخاب کنید"
                                } else {
                                    "حرکت اول: ${pendingSupersetPrimary!!.nameFa} ✓"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusCyan,
                                fontWeight = FontWeight.Bold
                            )
                            if (pendingSupersetPrimary != null) {
                                Text(
                                    text = "مرحله ۲ از ۲: حالا حرکت دوم سوپرست را لمس کنید تا جفت شوند",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (pendingSupersetPrimary != null) {
                            TextButton(onClick = { pendingSupersetPrimary = null }) {
                                Text("تغییر حرکت ۱")
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جستجوی حرکت (مثلاً پرس سینه، اسکوات...)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onSearchAi(searchQuery) },
                    enabled = searchQuery.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "جستجو با AI", modifier = Modifier.size(18.dp))
                }
            }

            Text("سیستم تمرینی هنگام افزودن:", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TrainingSystem.entries) { sys ->
                    FilterChip(
                        selected = selectedSystem == sys,
                        onClick = {
                            selectedSystem = sys
                            if (sys != TrainingSystem.SUPERSET) {
                                pendingSupersetPrimary = null
                            }
                        },
                        label = { Text(sys.badgeFa) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedMuscle == null,
                        onClick = { selectedMuscle = null },
                        label = { Text("همه عضلات") }
                    )
                }
                items(MuscleGroup.entries) { muscle ->
                    FilterChip(
                        selected = selectedMuscle == muscle,
                        onClick = { selectedMuscle = if (selectedMuscle == muscle) null else muscle },
                        label = { Text(muscle.titleFa) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedDifficulty == null,
                        onClick = { selectedDifficulty = null },
                        label = { Text("همه سطوح") }
                    )
                }
                items(DifficultyLevel.entries) { lvl ->
                    FilterChip(
                        selected = selectedDifficulty == lvl,
                        onClick = { selectedDifficulty = if (selectedDifficulty == lvl) null else lvl },
                        label = { Text(lvl.titleFa) }
                    )
                }
            }

            if (aiLookupState is AiTaskState.Loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("هوش مصنوعی در حال جستجوی گیف و مشخصات حرکت از دیتابیس معتبر...", style = MaterialTheme.typography.bodyMedium)
                }
            } else if (aiLookupState is AiTaskState.Success && searchQuery.isNotBlank()) {
                val found = aiLookupState.data.matchedTemplates
                if (found.isNotEmpty()) {
                    Text("نتایج یافته شده توسط هوش مصنوعی:", style = MaterialTheme.typography.labelLarge, color = StatusCyan)
                }
            }

            val aiMatched = if (aiLookupState is AiTaskState.Success && searchQuery.isNotBlank()) {
                aiLookupState.data.matchedTemplates
            } else emptyList()

            val displayList = (aiMatched + filtered).distinctBy { it.id }

            LazyColumn(
                modifier = Modifier.height(300.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayList, key = { it.id }) { tmpl ->
                    val isSelectedFirst = pendingSupersetPrimary?.id == tmpl.id
                    RadinCard(
                        highlightBorder = isSelectedFirst,
                        onClick = {
                            if (selectedSystem == TrainingSystem.SUPERSET) {
                                if (pendingSupersetPrimary == null) {
                                    pendingSupersetPrimary = tmpl
                                } else {
                                    onSelectExercise(pendingSupersetPrimary!!, TrainingSystem.SUPERSET, tmpl)
                                }
                            } else {
                                onSelectExercise(tmpl, selectedSystem, null)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedExerciseDemo(
                                primaryUrl = tmpl.imageUrls.firstOrNull().orEmpty(),
                                secondaryUrl = tmpl.imageUrls.getOrNull(1).orEmpty(),
                                exerciseName = tmpl.nameFa,
                                height = 74.dp,
                                showControls = false,
                                modifier = Modifier.width(86.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tmpl.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${tmpl.muscleGroup.titleFa} • ${tmpl.equipmentFa}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                DifficultyBadge(tmpl.difficulty)
                            }
                            Icon(
                                imageVector = if (isSelectedFirst) Icons.Filled.CheckCircle else Icons.Filled.Add,
                                contentDescription = "انتخاب حرکت",
                                tint = if (isSelectedFirst) StatusSuccess else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseConfigSheet(
    exercise: ProgramExercise,
    customExercises: List<CustomExercise>,
    athleteTier: AthleteTier,
    onDismiss: () -> Unit,
    onSave: (ProgramExercise) -> Unit
) {
    var selectedSystem by remember { mutableStateOf(TrainingSystem.safeValueOf(exercise.trainingSystem)) }
    var setsText by remember { mutableStateOf(exercise.sets.toString()) }
    var repsText by remember { mutableStateOf(exercise.reps.ifBlank { "15" }) }
    var weightText by remember { mutableStateOf(exercise.weightKg.toString()) }
    var restText by remember { mutableStateOf(exercise.restSeconds.toString()) }

    var partnerId by remember { mutableStateOf(exercise.supersetPartnerId) }
    var partnerName by remember { mutableStateOf(exercise.supersetPartnerName) }
    var partnerMuscle by remember { mutableStateOf(exercise.supersetPartnerMuscle) }
    var partnerImg1 by remember { mutableStateOf(exercise.supersetPartnerImageUrl) }
    var partnerImg2 by remember { mutableStateOf(exercise.supersetPartnerSecondaryUrl) }
    var partnerInst by remember { mutableStateOf(exercise.supersetPartnerInstructions) }
    var partnerWeightText by remember { mutableStateOf(exercise.supersetPartnerWeightKg.toString()) }
    var partnerRepsText by remember { mutableStateOf(exercise.supersetPartnerReps.ifBlank { "15" }) }
    var showPartnerPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("تنظیمات حرفه‌ای: ${exercise.nameFa}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("سیستم تمرینی را انتخاب کنید:", style = MaterialTheme.typography.titleMedium)

            TrainingSystem.entries.forEach { sys ->
                val selected = selectedSystem == sys
                Surface(
                    onClick = {
                        selectedSystem = sys
                        restText = sys.defaultRestSec.toString()
                        if (sys == TrainingSystem.FST7) setsText = "7"
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(sys.titleFa, fontWeight = FontWeight.Bold)
                            Text("استراحت پیشنهادی: ${sys.defaultRestSec}ث", style = MaterialTheme.typography.labelMedium, color = StatusCyan)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(sys.descriptionFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (selectedSystem == TrainingSystem.SUPERSET) {
                Surface(
                    color = StatusCyan.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, StatusCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("حرکت دوم سوپرست", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusCyan)
                                Text(
                                    text = if (partnerName.isNotBlank()) partnerName else "هنوز انتخاب نشده است",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = { showPartnerPicker = true },
                                modifier = Modifier.testTag("pick_superset_partner_button")
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (partnerName.isNotBlank()) "تغییر" else "انتخاب حرکت ۲")
                            }
                        }

                        if (partnerName.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = partnerWeightText,
                                    onValueChange = { partnerWeightText = it },
                                    label = { Text("وزنه حرکت ۲ (kg)") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = partnerRepsText,
                                    onValueChange = { partnerRepsText = it },
                                    label = { Text("تکرار حرکت ۲") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = setsText,
                    onValueChange = { setsText = it.filter { c -> c.isDigit() } },
                    label = { Text("تعداد ست") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it },
                    label = { Text("تکرار") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("وزنه (kg)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = restText,
                    onValueChange = { restText = it.filter { c -> c.isDigit() } },
                    label = { Text("استراحت ایده‌آل (ثانیه)") },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    val isSuperset = selectedSystem == TrainingSystem.SUPERSET
                    onSave(
                        exercise.copy(
                            trainingSystem = selectedSystem.name,
                            supersetPartnerId = if (isSuperset) partnerId else "",
                            supersetPartnerName = if (isSuperset) partnerName else "",
                            supersetPartnerMuscle = if (isSuperset) partnerMuscle else "",
                            supersetPartnerImageUrl = if (isSuperset) partnerImg1 else "",
                            supersetPartnerSecondaryUrl = if (isSuperset) partnerImg2 else "",
                            supersetPartnerInstructions = if (isSuperset) partnerInst else "",
                            supersetPartnerWeightKg = if (isSuperset) (partnerWeightText.toDoubleOrNull() ?: 15.0).coerceIn(0.0, 500.0) else 0.0,
                            supersetPartnerReps = if (isSuperset) partnerRepsText.ifBlank { "15" } else "15",
                            sets = (setsText.toLongOrNull() ?: 4L).coerceIn(1L, 15L),
                            reps = repsText.ifBlank { "15" },
                            weightKg = (weightText.toDoubleOrNull() ?: 20.0).coerceIn(0.0, 500.0),
                            restSeconds = (restText.toLongOrNull() ?: selectedSystem.defaultRestSec.toLong()).coerceIn(10L, 600L)
                        )
                    )
                },
                enabled = selectedSystem != TrainingSystem.SUPERSET || partnerName.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    if (selectedSystem == TrainingSystem.SUPERSET && partnerName.isBlank()) {
                        "ابتدا حرکت دوم سوپرست را انتخاب کنید"
                    } else {
                        "اعمال تنظیمات"
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showPartnerPicker) {
        SupersetPartnerPickerSheet(
            customExercises = customExercises,
            athleteTier = athleteTier,
            onDismiss = { showPartnerPicker = false },
            onSelectPartner = { tmpl ->
                partnerId = tmpl.id
                partnerName = tmpl.nameFa
                partnerMuscle = tmpl.muscleGroup.name
                partnerImg1 = tmpl.imageUrls.firstOrNull().orEmpty()
                partnerImg2 = tmpl.imageUrls.getOrNull(1).orEmpty()
                partnerInst = tmpl.instructionsFa
                partnerWeightText = tmpl.smartDefaultWeightKg(athleteTier).toString()
                partnerRepsText = "15"
                showPartnerPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupersetPartnerPickerSheet(
    customExercises: List<CustomExercise>,
    athleteTier: AthleteTier,
    onDismiss: () -> Unit,
    onSelectPartner: (ExerciseTemplate) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
    val customTemplates = remember(customExercises) {
        customExercises.map { ce ->
            ExerciseTemplate(
                id = ce.id,
                nameFa = ce.nameFa,
                nameEn = ce.nameEn,
                muscleGroup = MuscleGroup.safeValueOf(ce.muscleGroup),
                difficulty = DifficultyLevel.safeValueOf(ce.difficulty),
                equipmentFa = ce.equipment.ifBlank { "سفارشی" },
                defaultReps = "15",
                defaultRestSec = 75,
                instructionsFa = ce.instructions,
                imageUrls = listOfNotNull(
                    ce.demoImageUrl.takeIf { it.isNotBlank() },
                    ce.demoSecondaryUrl.takeIf { it.isNotBlank() }
                )
            )
        }
    }
    val all = customTemplates + ExerciseCatalogRepository.builtInExercises
    val list = all.filter {
        (selectedMuscle == null || it.muscleGroup == selectedMuscle) &&
            (search.isBlank() || search.lowercase() in "${it.nameFa} ${it.nameEn}".lowercase())
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("انتخاب حرکت دوم سوپرست", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("جستجوی حرکت دوم...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedMuscle == null,
                        onClick = { selectedMuscle = null },
                        label = { Text("همه") }
                    )
                }
                items(MuscleGroup.entries) { m ->
                    FilterChip(
                        selected = selectedMuscle == m,
                        onClick = { selectedMuscle = if (selectedMuscle == m) null else m },
                        label = { Text(m.titleFa) }
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(list, key = { it.id }) { tmpl ->
                    RadinCard(onClick = { onSelectPartner(tmpl) }) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tmpl.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${tmpl.muscleGroup.titleFa} • وزنه پیشنهادی: ${tmpl.smartDefaultWeightKg(athleteTier)} kg",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.Add, contentDescription = "انتخاب", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateCustomExerciseSheet(
    onDismiss: () -> Unit,
    onSave: (CustomExercise) -> Unit
) {
    var nameFa by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf(MuscleGroup.CHEST) }
    var level by remember { mutableStateOf(DifficultyLevel.INTERMEDIATE) }
    var instructions by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("افزودن حرکت اختصاصی جدید", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = nameFa, onValueChange = { nameFa = it }, label = { Text("نام حرکت به فارسی") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("نام انگلیسی (اختیاری)") }, modifier = Modifier.fillMaxWidth())
            Text("عضله هدف:", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MuscleGroup.entries) { m ->
                    FilterChip(selected = muscle == m, onClick = { muscle = m }, label = { Text(m.titleFa) })
                }
            }
            Text("سطح حرکت:", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DifficultyLevel.entries.forEach { l ->
                    FilterChip(selected = level == l, onClick = { level = l }, label = { Text(l.titleFa) })
                }
            }
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("نکات اجرایی") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (nameFa.isNotBlank()) {
                        onSave(
                            CustomExercise(
                                nameFa = nameFa.trim(),
                                nameEn = nameEn.trim(),
                                muscleGroup = muscle.name,
                                difficulty = level.name,
                                instructions = instructions.trim()
                            )
                        )
                    }
                },
                enabled = nameFa.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("ذخیره حرکت")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
