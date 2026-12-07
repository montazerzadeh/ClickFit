package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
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
import com.example.data.catalog.ExerciseCatalogRepository
import com.example.data.catalog.ExerciseTemplate
import com.example.data.model.CustomExercise
import com.example.data.model.DifficultyLevel
import com.example.data.model.MuscleGroup
import com.example.data.model.ProgramExercise
import com.example.data.model.TrainingSystem
import com.example.data.model.WorkoutDay
import com.example.data.model.WorkoutProgram
import com.example.ui.components.AnimatedExerciseDemo
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.RadinCard
import com.example.ui.components.TrainingSystemBadge
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusDanger
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramBuilderScreen(
    programsState: UiState<List<WorkoutProgram>>,
    customExercisesState: UiState<List<CustomExercise>>,
    aiLookupState: AiTaskState<com.example.data.ai.ExerciseLookupResult>,
    onSaveProgram: (WorkoutProgram) -> Unit,
    onDeleteProgram: (String) -> Unit,
    onStartWorkout: (WorkoutProgram, WorkoutDay) -> Unit,
    onCreateClassicProgram: (Int) -> Unit,
    onSaveCustomExercise: (CustomExercise) -> Unit,
    onSearchAiExercise: (String) -> Unit
) {
    val programs = (programsState as? UiState.Success)?.data.orEmpty()
    val customExercises = (customExercisesState as? UiState.Success)?.data.orEmpty()

    var editingProgram by remember { mutableStateOf<WorkoutProgram?>(null) }
    var showExercisePickerForDay by remember { mutableStateOf<Int?>(null) }
    var editingSystemTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) } // dayIdx to exIdx
    var showCustomExerciseDialog by remember { mutableStateOf(false) }

    if (editingProgram != null) {
        ProgramEditorView(
            initialProgram = editingProgram!!,
            onCancel = { editingProgram = null },
            onSave = { saved ->
                onSaveProgram(saved)
                editingProgram = null
            },
            onOpenExercisePicker = { dayIdx -> showExercisePickerForDay = dayIdx },
            onEditExerciseConfig = { dayIdx, exIdx -> editingSystemTarget = dayIdx to exIdx },
            externalAddTrigger = null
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
                        onClick = {
                            editingProgram = WorkoutProgram(
                                title = "برنامه ۴ روزه کلاسیک من",
                                goalFocus = "هایپرتروفی و حجم عضلانی",
                                daysPerWeek = 4L,
                                days = listOf(
                                    WorkoutDay(1L, "روز اول: سینه و جلوبازو", "عضلات سینه + جلوبازو"),
                                    WorkoutDay(2L, "روز دوم: زیربغل و پشت بازو", "پشت، لت + پشت بازو"),
                                    WorkoutDay(3L, "روز سوم: سرشانه و ساعد", "سرشانه کامل + ساعد"),
                                    WorkoutDay(4L, "روز چهارم: پا و شکم", "پا کامل + شکم و کور")
                                ),
                                activeFlag = true
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("create_program_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("ساخت برنامه")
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
                                "تقسیم‌بندی کلاسیک ۳ تا ۶ روزه (پیشنهادی ۴ روز: سینه و جلوبازو، زیربغل و پشت بازو، سرشانه، پا و شکم) را انتخاب کنید:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(3, 4, 5, 6).forEach { days ->
                                    Button(
                                        onClick = { onCreateClassicProgram(days) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text(if (days == 4) "۴ روز ★" else "$days روز")
                                    }
                                }
                            }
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
                                                "${day.items.size} حرکت • ${day.items.take(3).joinToString("، ") { it.nameFa }}",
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

    // Exercise Picker Bottom Sheet (Muscle Category + Difficulty Level + AI/Remote Lookup)
    if (showExercisePickerForDay != null && editingProgram != null) {
        val targetDayIdx = showExercisePickerForDay!!
        ExercisePickerModalSheet(
            customExercises = customExercises,
            aiLookupState = aiLookupState,
            onDismiss = { showExercisePickerForDay = null },
            onSearchAi = onSearchAiExercise,
            onOpenCreateCustom = { showCustomExerciseDialog = true },
            onSelectExercise = { template, system ->
                val curProg = editingProgram ?: return@ExercisePickerModalSheet
                val updatedDays = curProg.days.mapIndexed { idx, d ->
                    if (idx == targetDayIdx) {
                        d.copy(items = d.items + template.toProgramExercise(trainingSystem = system))
                    } else d
                }
                editingProgram = curProg.copy(days = updatedDays)
                showExercisePickerForDay = null
            }
        )
    }

    // Exercise Pro System / Sets / Rest Config Sheet
    if (editingSystemTarget != null && editingProgram != null) {
        val (dayIdx, exIdx) = editingSystemTarget!!
        val targetEx = editingProgram?.days?.getOrNull(dayIdx)?.items?.getOrNull(exIdx)
        if (targetEx != null) {
            ExerciseConfigSheet(
                exercise = targetEx,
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
    onEditExerciseConfig: (Int, Int) -> Unit,
    externalAddTrigger: Unit?
) {
    var title by remember(initialProgram) { mutableStateOf(initialProgram.title) }
    var goalFocus by remember(initialProgram) { mutableStateOf(initialProgram.goalFocus) }
    var daysCount by remember(initialProgram) { mutableIntStateOf(initialProgram.daysPerWeek.toInt().coerceIn(3, 6)) }
    val days = remember(initialProgram) {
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
        while (days.size < daysCount) {
            days.add(WorkoutDay(dayNumber = (days.size + 1).toLong(), title = "روز ${days.size + 1}"))
        }
        while (days.size > daysCount && days.size > 3) {
            days.removeAt(days.lastIndex)
        }
        if (selectedDayTab >= days.size) selectedDayTab = days.lastIndex
    }

    // Keep synced when parent updates editingProgram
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
                                Text("تنظیم سیستم و ست‌ها")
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
    onSelectExercise: (ExerciseTemplate, TrainingSystem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
    var selectedDifficulty by remember { mutableStateOf<DifficultyLevel?>(null) }
    var selectedSystem by remember { mutableStateOf(TrainingSystem.STANDARD) }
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
                defaultReps = "10-12",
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
                Text("انتخاب حرکت و سیستم تمرینی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenCreateCustom) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("حرکت سفارشی")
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

            Text("سیستم پیش‌فرض هنگام افزودن:", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TrainingSystem.entries) { sys ->
                    FilterChip(
                        selected = selectedSystem == sys,
                        onClick = { selectedSystem = sys },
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
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayList, key = { it.id }) { tmpl ->
                    RadinCard(onClick = { onSelectExercise(tmpl, selectedSystem) }) {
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
                            Icon(Icons.Filled.Add, contentDescription = "افزودن حرکت", tint = MaterialTheme.colorScheme.primary)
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
    onDismiss: () -> Unit,
    onSave: (ProgramExercise) -> Unit
) {
    var selectedSystem by remember { mutableStateOf(TrainingSystem.safeValueOf(exercise.trainingSystem)) }
    var setsText by remember { mutableStateOf(exercise.sets.toString()) }
    var repsText by remember { mutableStateOf(exercise.reps) }
    var weightText by remember { mutableStateOf(exercise.weightKg.toString()) }
    var restText by remember { mutableStateOf(exercise.restSeconds.toString()) }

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
                    label = { Text("استراحت ایده آل (ثانیه)") },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    onSave(
                        exercise.copy(
                            trainingSystem = selectedSystem.name,
                            sets = (setsText.toLongOrNull() ?: 4L).coerceIn(1L, 15L),
                            reps = repsText.ifBlank { "10-12" },
                            weightKg = (weightText.toDoubleOrNull() ?: 20.0).coerceIn(0.0, 500.0),
                            restSeconds = (restText.toLongOrNull() ?: selectedSystem.defaultRestSec.toLong()).coerceIn(10L, 600L)
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("اعمال تنظیمات")
            }
            Spacer(Modifier.height(16.dp))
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
