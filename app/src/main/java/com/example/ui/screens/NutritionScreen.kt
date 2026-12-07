package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.catalog.FoodAndSupplementCatalog
import com.example.data.catalog.FoodItemTemplate
import com.example.data.model.ActivityLevel
import com.example.data.model.BodyCalculator
import com.example.data.model.FitnessGoal
import com.example.data.model.Gender
import com.example.data.model.MealPlanEntry
import com.example.data.model.MealSlot
import com.example.data.model.SupplementEntry
import com.example.data.model.UserProfile
import com.example.ui.components.RadinCard
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(
    profileState: UiState<UserProfile?>,
    mealsState: UiState<List<MealPlanEntry>>,
    supplementsState: UiState<List<SupplementEntry>>,
    aiMealsState: AiTaskState<List<MealPlanEntry>>,
    waterCupsToday: Int,
    todayDateKey: String,
    initialTab: Int = 0,
    onAddMeal: (MealSlot, String, Int, Int, Int, Int, Int, String) -> Unit,
    onAddBulkMeals: (List<MealPlanEntry>) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onIncrementWater: (Int) -> Unit,
    onGenerateAiMeals: (UserProfile?, Int, String, String) -> Unit,
    onClearAiMeals: () -> Unit,
    onSaveSupplement: (SupplementEntry) -> Unit,
    onToggleSupplementTaken: (SupplementEntry) -> Unit,
    onToggleSupplementReminder: (SupplementEntry) -> Unit,
    onDeleteSupplement: (SupplementEntry) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("برنامه غذایی و کالری") },
                modifier = Modifier.testTag("nutrition_tab_meals")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("مکمل‌ها و یادآور قرص") },
                modifier = Modifier.testTag("nutrition_tab_supplements")
            )
        }

        if (selectedTab == 0) {
            MealsAndMacrosTab(
                profileState = profileState,
                mealsState = mealsState,
                aiMealsState = aiMealsState,
                waterCupsToday = waterCupsToday,
                todayDateKey = todayDateKey,
                onAddMeal = onAddMeal,
                onAddBulkMeals = onAddBulkMeals,
                onDeleteMeal = onDeleteMeal,
                onIncrementWater = onIncrementWater,
                onGenerateAiMeals = onGenerateAiMeals,
                onClearAiMeals = onClearAiMeals
            )
        } else {
            SupplementsAndRemindersTab(
                supplementsState = supplementsState,
                todayDateKey = todayDateKey,
                onSaveSupplement = onSaveSupplement,
                onToggleTaken = onToggleSupplementTaken,
                onToggleReminder = onToggleSupplementReminder,
                onDeleteSupplement = onDeleteSupplement
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealsAndMacrosTab(
    profileState: UiState<UserProfile?>,
    mealsState: UiState<List<MealPlanEntry>>,
    aiMealsState: AiTaskState<List<MealPlanEntry>>,
    waterCupsToday: Int,
    todayDateKey: String,
    onAddMeal: (MealSlot, String, Int, Int, Int, Int, Int, String) -> Unit,
    onAddBulkMeals: (List<MealPlanEntry>) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onIncrementWater: (Int) -> Unit,
    onGenerateAiMeals: (UserProfile?, Int, String, String) -> Unit,
    onClearAiMeals: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val meals = (mealsState as? UiState.Success)?.data.orEmpty()
    val todayMeals = meals.filter { it.loggedDate == todayDateKey || it.loggedDate == "today" }

    val analysis = remember(profile) {
        BodyCalculator.analyze(
            weightKg = profile?.weightKg ?: 75.0,
            heightCm = profile?.heightCm ?: 176.0,
            age = (profile?.age ?: 26L).toInt(),
            gender = Gender.safeValueOf(profile?.gender),
            activityLevel = ActivityLevel.safeValueOf(profile?.activityLevel),
            goal = FitnessGoal.safeValueOf(profile?.goal)
        )
    }

    val totalCal = todayMeals.sumOf { it.calories }.toInt()
    val totalPro = todayMeals.sumOf { it.proteinGrams }.toInt()
    val totalCarbs = todayMeals.sumOf { it.carbsGrams }.toInt()
    val totalFats = todayMeals.sumOf { it.fatsGrams }.toInt()

    var showGramFoodSheet by remember { mutableStateOf(false) }
    var showManualMealSheet by remember { mutableStateOf(false) }
    var showAiMealSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("برنامه غذایی امروز", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "محاسبه دقیق کالری بر اساس گرم غذا یا ثبت دستی",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = { showAiMealSheet = true }) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("چینش با AI")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showGramFoodSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_gram_food_button")
                    ) {
                        Icon(Icons.Filled.Scale, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("انتخاب غذا (گرم)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showManualMealSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_meal_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ثبت دستی غذا")
                    }
                }
            }
        }

        // Daily Macros Card
        item {
            RadinCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مجموع کالری امروز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "$totalCal / ${analysis.targetCalories} kcal",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = NumericDisplayFamily),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    MacroProgressBar("پروتئین", totalPro, analysis.proteinTargetGrams, StatusCyan)
                    MacroProgressBar("کربوهیدرات", totalCarbs, analysis.carbsTargetGrams, StatusSuccess)
                    MacroProgressBar("چربی مفید", totalFats, analysis.fatsTargetGrams, StatusWarning)
                }
            }
        }

        // Hydration Card
        item {
            RadinCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = StatusCyan)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("مصرف آب روزانه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "$waterCupsToday از ۱۲ لیوان",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusCyan
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onIncrementWater(-1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "کاهش آب")
                        }
                        IconButton(onClick = { onIncrementWater(1) }) {
                            Icon(Icons.Filled.Add, contentDescription = "افزایش آب", tint = StatusCyan)
                        }
                    }
                }
            }
        }

        if (todayMeals.isEmpty()) {
            item {
                RadinCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.Restaurant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("هنوز غذایی برای امروز ثبت نشده است", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "روی «انتخاب غذا (گرم)» بزنید تا غذاهایی مثل تخم‌مرغ، مرغ گریل و سیب‌زمینی را با وزن دقیق اضافه کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(todayMeals, key = { it.id }) { meal ->
                RadinCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                MealSlot.safeValueOf(meal.mealSlot).titleFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (meal.grams > 0) "${meal.title} (${meal.grams} گرم)" else meal.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${meal.calories} kcal • P:${meal.proteinGrams}g • C:${meal.carbsGrams}g • F:${meal.fatsGrams}g",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                                color = StatusCyan
                            )
                            if (meal.notes.isNotBlank()) {
                                Text(meal.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDeleteMeal(meal.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف وعده", tint = StatusDanger)
                        }
                    }
                }
            }
        }
    }

    // Sheet 1: Built-in Common Foods by Gram Weight
    if (showGramFoodSheet) {
        var searchQuery by remember { mutableStateOf("") }
        var selectedCategory by remember { mutableStateOf("همه") }
        var selectedFood by remember { mutableStateOf<FoodItemTemplate?>(FoodAndSupplementCatalog.commonFoods.first()) }
        var gramsText by remember { mutableStateOf("150") }
        var selectedSlot by remember { mutableStateOf(MealSlot.LUNCH) }

        val filteredFoods = remember(searchQuery, selectedCategory) {
            FoodAndSupplementCatalog.commonFoods.filter { item ->
                val catMatch = selectedCategory == "همه" || item.categoryFa == selectedCategory
                val qMatch = searchQuery.isBlank() || searchQuery.trim() in item.nameFa
                catMatch && qMatch
            }
        }

        ModalBottomSheet(onDismissRequest = { showGramFoodSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("انتخاب غذای آماده و محاسبه بر اساس گرم", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جستجو (مثلاً: تخم مرغ، مرغ، سیب زمینی، برنج)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FoodAndSupplementCatalog.foodCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                // Food Items Selection List
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredFoods.take(10).forEach { food ->
                        val isChosen = selectedFood?.id == food.id
                        Surface(
                            onClick = {
                                selectedFood = food
                                gramsText = food.defaultGrams.toString()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.nameFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "در ۱۰۰ گرم: ${food.kcalPer100g.toInt()} kcal • پروتئین ${food.proteinPer100g}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isChosen) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                selectedFood?.let { food ->
                    val grams = (gramsText.toIntOrNull() ?: food.defaultGrams).coerceIn(1, 3000)
                    val calc = food.calculateForGrams(grams)

                    Text("وعده غذایی", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MealSlot.entries) { s ->
                            FilterChip(selected = selectedSlot == s, onClick = { selectedSlot = s }, label = { Text(s.titleFa) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = gramsText,
                            onValueChange = { gramsText = it.filter(Char::isDigit).take(4) },
                            label = { Text("وزن (گرم)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        listOf(50, 100, 150, 200).forEach { quickG ->
                            FilterChip(
                                selected = grams == quickG,
                                onClick = { gramsText = quickG.toString() },
                                label = { Text("${quickG}g") }
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "ارزش غذایی برای $grams گرم ${food.nameFa}:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${calc.calories} کالری • پروتئین ${calc.protein}g • کربوهیدرات ${calc.carbs}g • چربی ${calc.fats}g",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NumericDisplayFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onAddMeal(
                                selectedSlot,
                                food.nameFa,
                                grams,
                                calc.calories,
                                calc.protein,
                                calc.carbs,
                                calc.fats,
                                food.hintFa
                            )
                            showGramFoodSheet = false
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("افزودن به برنامه امروز", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Sheet 2: Custom Manual Meal Entry
    if (showManualMealSheet) {
        var slot by remember { mutableStateOf(MealSlot.LUNCH) }
        var title by remember { mutableStateOf("") }
        var gramsText by remember { mutableStateOf("") }
        var calText by remember { mutableStateOf("450") }
        var proText by remember { mutableStateOf("35") }
        var carbText by remember { mutableStateOf("50") }
        var fatText by remember { mutableStateOf("10") }
        var note by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showManualMealSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ثبت دستی غذای دلخواه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MealSlot.entries) { s ->
                        FilterChip(selected = slot == s, onClick = { slot = s }, label = { Text(s.titleFa) })
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("نام غذا") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it.filter(Char::isDigit) },
                        label = { Text("وزن (گرم اختیاری)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calText,
                        onValueChange = { calText = it.filter(Char::isDigit) },
                        label = { Text("کالری") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = proText,
                        onValueChange = { proText = it.filter(Char::isDigit) },
                        label = { Text("پروتئین (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbText,
                        onValueChange = { carbText = it.filter(Char::isDigit) },
                        label = { Text("کربوهیدرات (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter(Char::isDigit) },
                        label = { Text("چربی (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("توضیحات") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAddMeal(
                            slot,
                            title.ifBlank { "وعده دستی" },
                            gramsText.toIntOrNull() ?: 0,
                            calText.toIntOrNull() ?: 400,
                            proText.toIntOrNull() ?: 30,
                            carbText.toIntOrNull() ?: 40,
                            fatText.toIntOrNull() ?: 10,
                            note
                        )
                        showManualMealSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("ثبت در برنامه غذایی")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Sheet 3: AI Meal Plan Generator
    if (showAiMealSheet) {
        var preference by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showAiMealSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("طراحی برنامه غذایی هوشمند با AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "کالری هدف بر اساس مشخصات شما: ${analysis.targetCalories} kcal",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = preference,
                    onValueChange = { preference = it },
                    label = { Text("توضیح یا محدودیت (مثلاً: بدون لبنیات، غذای اقتصادی)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onGenerateAiMeals(profile, analysis.targetCalories, todayDateKey, preference) },
                    enabled = aiMealsState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (aiMealsState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("در حال طراحی رژیم...")
                    } else {
                        Text("تولید برنامه غذایی امروز")
                    }
                }

                when (aiMealsState) {
                    is AiTaskState.Error -> Text(aiMealsState.message, color = StatusDanger)
                    is AiTaskState.Success -> {
                        val list = aiMealsState.data
                        list.forEach { m ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${MealSlot.safeValueOf(m.mealSlot).titleFa}: ${m.title}", fontWeight = FontWeight.Bold)
                                    Text("${m.calories} kcal • P:${m.proteinGrams}g C:${m.carbsGrams}g F:${m.fatsGrams}g", color = StatusCyan)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onAddBulkMeals(list)
                                onClearAiMeals()
                                showAiMealSheet = false
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("ثبت تمام وعده‌های پیشنهادی")
                        }
                    }
                    else -> Unit
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplementsAndRemindersTab(
    supplementsState: UiState<List<SupplementEntry>>,
    todayDateKey: String,
    onSaveSupplement: (SupplementEntry) -> Unit,
    onToggleTaken: (SupplementEntry) -> Unit,
    onToggleReminder: (SupplementEntry) -> Unit,
    onDeleteSupplement: (SupplementEntry) -> Unit
) {
    val context = LocalContext.current
    val supplements = (supplementsState as? UiState.Success)?.data.orEmpty()
    val takenCount = supplements.count { it.lastTakenDate == todayDateKey }
    var showAddSheet by remember { mutableStateOf(false) }
    var pendingSaveWithReminder by remember { mutableStateOf<SupplementEntry?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingSaveWithReminder
        pendingSaveWithReminder = null
        if (granted && pending != null) {
            permissionNotice = null
            onSaveSupplement(pending)
        } else if (!granted) {
            permissionNotice = "برای ارسال اعلان یادآور مکمل‌ها، لطفاً مجوز اعلان‌ها را تایید کنید."
            if (pending != null) {
                onSaveSupplement(pending.copy(reminderEnabled = false))
            }
        }
    }

    fun saveWithNotificationPermissionCheck(entry: SupplementEntry) {
        if (!entry.reminderEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onSaveSupplement(entry)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onSaveSupplement(entry)
        } else {
            pendingSaveWithReminder = entry
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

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
                    Text("مکمل‌ها و قرص‌های روزانه", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "ثبت دوز مصرفی، ساعت دقیق و فعال‌سازی یادآور نوتیفیکیشن",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_supplement_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن")
                }
            }
        }

        if (!permissionNotice.isNullOrBlank()) {
            item {
                RadinCard {
                    Text(
                        text = permissionNotice!!,
                        color = StatusWarning,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (supplements.isNotEmpty()) {
            item {
                RadinCard(highlightBorder = true) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("پیشرفت مصرف امروز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "$takenCount از ${supplements.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = NumericDisplayFamily),
                                color = StatusSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (takenCount.toFloat() / supplements.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = StatusSuccess,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
        }

        if (supplements.isEmpty()) {
            item {
                RadinCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text("هنوز مکمل یا قرصی ثبت نکرده‌اید", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "کراتین، پروتئین وی، امگا ۳، مولتی‌ویتامین یا قرص‌های خود را با ساعت یادآور اضافه کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { showAddSheet = true }) {
                            Text("افزودن اولین مکمل / قرص")
                        }
                    }
                }
            }
        } else {
            items(supplements, key = { it.id }) { supp ->
                val isTakenToday = supp.lastTakenDate == todayDateKey
                val timeFormatted = "${supp.reminderHour.toString().padStart(2, '0')}:${supp.reminderMinute.toString().padStart(2, '0')}"

                RadinCard(highlightBorder = isTakenToday) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { onToggleTaken(supp) }) {
                            Icon(
                                imageVector = if (isTakenToday) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = if (isTakenToday) "مصرف شده" else "ثبت مصرف امروز",
                                tint = if (isTakenToday) StatusSuccess else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(supp.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        supp.categoryFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "${supp.dosage} • ${supp.timingLabelFa}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (supp.reminderEnabled) "یادآور فعال: ساعت $timeFormatted" else "یادآور خاموش",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (supp.reminderEnabled) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (supp.notes.isNotBlank()) {
                                Text(supp.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row {
                            IconButton(onClick = {
                                if (!supp.reminderEnabled) {
                                    saveWithNotificationPermissionCheck(supp.copy(reminderEnabled = true))
                                } else {
                                    onToggleReminder(supp)
                                }
                            }) {
                                Icon(
                                    imageVector = if (supp.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                    contentDescription = "تغییر وضعیت یادآور",
                                    tint = if (supp.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteSupplement(supp) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف مکمل", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("مکمل ورزشی") }
        var dosage by remember { mutableStateOf("۱ اسکوپ / ۱ عدد") }
        var timing by remember { mutableStateOf("بعد تمرین") }
        var hour by remember { mutableIntStateOf(18) }
        var minute by remember { mutableIntStateOf(30) }
        var reminderEnabled by remember { mutableStateOf(true) }
        var notes by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("افزودن مکمل یا قرص با یادآور", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                Text("انتخاب سریع از مکمل‌های رایج:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FoodAndSupplementCatalog.commonSupplements) { tmpl ->
                        FilterChip(
                            selected = name == tmpl.nameFa,
                            onClick = {
                                name = tmpl.nameFa
                                category = tmpl.categoryFa
                                dosage = tmpl.defaultDosage
                                timing = tmpl.defaultTimingFa
                                hour = tmpl.defaultHour
                                minute = tmpl.defaultMinute
                                notes = tmpl.notesFa
                            },
                            label = { Text(tmpl.nameFa) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام مکمل یا قرص *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dosage,
                        onValueChange = { dosage = it },
                        label = { Text("دوز مصرف") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("دسته") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("زمان مصرف", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FoodAndSupplementCatalog.supplementTimingOptions) { t ->
                        FilterChip(selected = timing == t, onClick = { timing = t }, label = { Text(t) })
                    }
                }

                // Reminder Time & Switch
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ارسال یادآور روزانه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                        }
                        if (reminderEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "ساعت: ${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = NumericDisplayFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { hour = (hour + 23) % 24 }) { Text("-ساعت") }
                                    OutlinedButton(onClick = { hour = (hour + 1) % 24 }) { Text("+ساعت") }
                                    OutlinedButton(onClick = { minute = (minute + 15) % 60 }) { Text("+۱۵د") }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت مصرف (اختیاری)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        saveWithNotificationPermissionCheck(
                            SupplementEntry(
                                nameFa = name.ifBlank { "مکمل روزانه" },
                                categoryFa = category,
                                dosage = dosage,
                                timingLabelFa = timing,
                                reminderEnabled = reminderEnabled,
                                reminderHour = hour,
                                reminderMinute = minute,
                                notes = notes
                            )
                        )
                        showAddSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("ذخیره مکمل و تنظیم یادآور", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MacroProgressBar(
    label: String,
    current: Int,
    target: Int,
    color: Color
) {
    val progress = (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "$current / ${target}g",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = NumericDisplayFamily),
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
        )
    }
}
