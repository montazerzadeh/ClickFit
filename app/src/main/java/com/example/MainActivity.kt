package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.AppAccentTheme
import com.example.core.ThemePreferences
import com.example.core.configureAppCheck
import com.example.data.model.ActivityLevel
import com.example.data.model.AthleteTier
import com.example.data.model.FitnessGoal
import com.example.data.model.Gender
import com.example.data.model.Somatotype
import com.example.data.remote.FitnessRepository
import com.example.hardware.BleHeartRateManager
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BodyLabScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileThemeScreen
import com.example.ui.screens.ProgramBuilderScreen
import com.example.ui.screens.WorkoutPlayerScreen
import com.example.ui.theme.RadinFitTheme
import com.example.ui.viewmodel.AiCoachViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState

const val ROUTE_HOME = "home"
const val ROUTE_PROGRAMS = "programs"
const val ROUTE_NUTRITION = "nutrition"
const val ROUTE_BODY_LAB = "body_lab"
const val ROUTE_AI_COACH = "ai_coach"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_PROFILE_THEME = "profile_theme"

private data class TopNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    TopNavTab(ROUTE_HOME, "خانه", Icons.Rounded.SpaceDashboard, Icons.Outlined.SpaceDashboard, "nav_home"),
    TopNavTab(ROUTE_PROGRAMS, "برنامه‌ها", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_programs"),
    TopNavTab("$ROUTE_NUTRITION?tab=0", "تغذیه", Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu, "nav_nutrition"),
    TopNavTab(ROUTE_BODY_LAB, "بدن من", Icons.Rounded.MonitorHeart, Icons.Outlined.MonitorHeart, "nav_body_lab"),
    TopNavTab(ROUTE_AI_COACH, "مربی AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_coach")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)

        val appContext = applicationContext
        val themePrefs = ThemePreferences(appContext)

        setContent {
            val selectedTheme by themePrefs.selectedTheme
                .collectAsStateWithLifecycle(initialValue = AppAccentTheme.VIOLET)
            val isDarkMode by themePrefs.isDarkMode
                .collectAsStateWithLifecycle(initialValue = false)

            LaunchedEffect(isDarkMode) {
                if (isDarkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            RadinFitTheme(
                accentTheme = selectedTheme,
                isDarkTheme = isDarkMode
            ) {
                ClickFitAppRoot(
                    themePrefs = themePrefs,
                    isDarkMode = isDarkMode
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClickFitAppRoot(
    themePrefs: ThemePreferences,
    isDarkMode: Boolean
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val mainViewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    appContext = appContext,
                    repository = FitnessRepository(appContext),
                    themePreferences = themePrefs,
                    bleManager = BleHeartRateManager(appContext)
                )
            }
        }
    )

    val aiCoachViewModel: AiCoachViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AiCoachViewModel() }
        }
    )

    val profileState by mainViewModel.profileState.collectAsStateWithLifecycle()
    val programsState by mainViewModel.programsState.collectAsStateWithLifecycle()
    val sessionsState by mainViewModel.sessionsState.collectAsStateWithLifecycle()
    val mealsState by mainViewModel.mealsState.collectAsStateWithLifecycle()
    val metricsState by mainViewModel.metricsState.collectAsStateWithLifecycle()
    val customExercisesState by mainViewModel.customExercisesState.collectAsStateWithLifecycle()
    val supplementsState by mainViewModel.supplementsState.collectAsStateWithLifecycle()
    val playerState by mainViewModel.playerState.collectAsStateWithLifecycle()
    val bleState by mainViewModel.bleState.collectAsStateWithLifecycle()
    val selectedTheme by mainViewModel.selectedTheme.collectAsStateWithLifecycle()
    val localAvatarUri by mainViewModel.localAvatarUri.collectAsStateWithLifecycle()
    val waterCupsToday by mainViewModel.waterCupsToday.collectAsStateWithLifecycle()
    val aiAccountSettings by mainViewModel.aiAccountSettings.collectAsStateWithLifecycle()
    val pendingManualProgram by mainViewModel.pendingManualProgram.collectAsStateWithLifecycle()

    val chatMessages by aiCoachViewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by aiCoachViewModel.isChatStreaming.collectAsStateWithLifecycle()
    val generatedProgramState by aiCoachViewModel.generatedProgramState.collectAsStateWithLifecycle()
    val generatedMealsState by aiCoachViewModel.generatedMealsState.collectAsStateWithLifecycle()
    val formAnalysisState by aiCoachViewModel.formAnalysisState.collectAsStateWithLifecycle()
    val exerciseLookupState by aiCoachViewModel.exerciseLookupState.collectAsStateWithLifecycle()

    if (profileState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("در حال آماده‌سازی کلیک فیت...", style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    val currentProfile = (profileState as? UiState.Success)?.data
    if (currentProfile == null || !currentProfile.onboardingCompleted) {
        OnboardingScreen(
            onCompleteOnboarding = { firstName, lastName, age, heightCm, weightKg, gender, goal, preferredDays, tier ->
                mainViewModel.completeOnboarding(
                    firstName = firstName,
                    lastName = lastName,
                    age = age,
                    heightCm = heightCm,
                    weightKg = weightKg,
                    gender = gender,
                    goal = goal,
                    preferredDaysPerWeek = preferredDays,
                    athleteTier = tier
                )
            }
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoutePattern = navBackStackEntry?.destination?.route ?: ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mainViewModel) {
        mainViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    if (playerState.isActive) {
        WorkoutPlayerScreen(
            playerState = playerState,
            bleState = bleState,
            restCompletedPulse = mainViewModel.restCompletedPulse,
            onCompleteSet = { mainViewModel.completeCurrentSet() },
            onSelectExercise = { mainViewModel.selectExerciseInPlayer(it) },
            onAdjustWeight = { idx, delta -> mainViewModel.updatePlayerWeight(idx, delta) },
            onAdjustReps = { idx, delta -> mainViewModel.updatePlayerReps(idx, delta) },
            onAdjustPartnerWeight = { idx, delta -> mainViewModel.updatePlayerPartnerWeight(idx, delta) },
            onAdjustPartnerReps = { idx, delta -> mainViewModel.updatePlayerPartnerReps(idx, delta) },
            onAdjustRest = { mainViewModel.adjustRestTimer(it) },
            onSkipRest = { mainViewModel.skipRestTimer() },
            onOpenFinishSheet = { mainViewModel.openFinishWorkoutSheet() },
            onDismissFinishSheet = { mainViewModel.dismissFinishWorkoutSheet() },
            onConfirmFinishAndSave = { note, pump -> mainViewModel.finishAndSaveWorkout(note, pump) },
            onCancelWorkout = { mainViewModel.cancelWorkoutPlayer() },
            onOpenBleSettings = {
                mainViewModel.cancelWorkoutPlayer()
                navigateTop(ROUTE_PROFILE_THEME)
            }
        )
        return
    }

    val isNutritionRoute = currentRoutePattern.startsWith(ROUTE_NUTRITION)
    val isSecondaryScreen = currentRoutePattern == ROUTE_ANALYTICS || currentRoutePattern == ROUTE_PROFILE_THEME
    val screenTitle = when {
        currentRoutePattern == ROUTE_PROGRAMS -> "برنامه‌ساز کلاسیک"
        isNutritionRoute -> "تغذیه و مکمل‌ها"
        currentRoutePattern == ROUTE_BODY_LAB -> "آنالیز بدن و تیپ بدنی"
        currentRoutePattern == ROUTE_AI_COACH -> "مربی و اصلاح فرم AI"
        currentRoutePattern == ROUTE_ANALYTICS -> "نمودار پیشرفت عضلانی"
        currentRoutePattern == ROUTE_PROFILE_THEME -> "پروفایل، ساعت و تم"
        else -> "کلیک فیت"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    primaryTabs.forEach { tab ->
                        val selected = if (tab.route.startsWith(ROUTE_NUTRITION)) isNutritionRoute else currentRoutePattern == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTop(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(if (selected) 26.dp else 23.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                    NavigationRailItem(
                        selected = currentRoutePattern == ROUTE_ANALYTICS,
                        onClick = { navigateTop(ROUTE_ANALYTICS) },
                        icon = { Icon(Icons.Filled.BarChart, contentDescription = "نمودارها") },
                        label = { Text("آنالیز") },
                        modifier = Modifier.testTag("nav_analytics")
                    )
                    NavigationRailItem(
                        selected = currentRoutePattern == ROUTE_PROFILE_THEME,
                        onClick = { navigateTop(ROUTE_PROFILE_THEME) },
                        icon = { Icon(Icons.Filled.Palette, contentDescription = "پروفایل و تم") },
                        label = { Text("پروفایل") },
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = screenTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (isSecondaryScreen) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "بازگشت"
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = { navigateTop(ROUTE_ANALYTICS) },
                                    modifier = Modifier.testTag("topbar_analytics_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BarChart,
                                        contentDescription = "نمودار پیشرفت عضلانی",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { navigateTop(ROUTE_PROFILE_THEME) },
                                modifier = Modifier.testTag("topbar_watch_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Watch,
                                    contentDescription = "ساعت هوشمند"
                                )
                            }
                            IconButton(
                                onClick = { navigateTop(ROUTE_PROFILE_THEME) },
                                modifier = Modifier.testTag("topbar_theme_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = "تغییر رنگ برنامه",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                primaryTabs.forEach { tab ->
                                    val selected = if (tab.route.startsWith(ROUTE_NUTRITION)) isNutritionRoute else currentRoutePattern == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTop(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                modifier = Modifier.size(if (selected) 26.dp else 23.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                maxLines = 1,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(ROUTE_HOME) {
                        HomeDashboardScreen(
                            profileState = profileState,
                            programsState = programsState,
                            sessionsState = sessionsState,
                            supplementsState = supplementsState,
                            todayDateKey = mainViewModel.todayDateKey(),
                            bleState = bleState,
                            localAvatarUri = localAvatarUri,
                            onStartWorkout = { prog, day -> mainViewModel.startWorkoutPlayer(prog, day) },
                            onCreateClassicProgram = { days, tier -> mainViewModel.createSampleClassicProgram(days, tier) },
                            onCreateManualProgram = { days ->
                                mainViewModel.openManualClassicDraft(days)
                                navigateTop(ROUTE_PROGRAMS)
                            },
                            onNavigatePrograms = { navigateTop(ROUTE_PROGRAMS) },
                            onNavigateNutrition = { navigateTop("$ROUTE_NUTRITION?tab=0") },
                            onNavigateSupplements = { navigateTop("$ROUTE_NUTRITION?tab=1") },
                            onNavigateBodyLab = { navigateTop(ROUTE_BODY_LAB) },
                            onNavigateAnalytics = { navigateTop(ROUTE_ANALYTICS) },
                            onNavigateAiCoach = { navigateTop(ROUTE_AI_COACH) },
                            onNavigateProfileTheme = { navigateTop(ROUTE_PROFILE_THEME) }
                        )
                    }
                    composable(ROUTE_PROGRAMS) {
                        ProgramBuilderScreen(
                            programsState = programsState,
                            customExercisesState = customExercisesState,
                            athleteTier = AthleteTier.safeValueOf(currentProfile.athleteTier),
                            pendingDraftProgram = pendingManualProgram,
                            aiLookupState = exerciseLookupState,
                            onConsumeDraftProgram = { mainViewModel.consumePendingManualProgram() },
                            onSaveProgram = { mainViewModel.saveWorkoutProgram(it) },
                            onDeleteProgram = { mainViewModel.deleteWorkoutProgram(it) },
                            onStartWorkout = { prog, day -> mainViewModel.startWorkoutPlayer(prog, day) },
                            onCreateClassicProgram = { days, tier -> mainViewModel.createSampleClassicProgram(days, tier) },
                            onSaveCustomExercise = { mainViewModel.saveCustomExercise(it) },
                            onSearchAiExercise = { aiCoachViewModel.findExerciseAndDemo(it, aiAccountSettings) }
                        )
                    }
                    composable(
                        route = "$ROUTE_NUTRITION?tab={tab}",
                        arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                    ) { backStackEntry ->
                        val tabArg = backStackEntry.arguments?.getInt("tab") ?: 0
                        NutritionScreen(
                            profileState = profileState,
                            mealsState = mealsState,
                            supplementsState = supplementsState,
                            aiMealsState = generatedMealsState,
                            waterCupsToday = waterCupsToday,
                            todayDateKey = mainViewModel.todayDateKey(),
                            initialTab = tabArg,
                            onAddMeal = { slot, title, grams, cal, pro, carb, fat, notes ->
                                mainViewModel.addMealEntry(slot, title, grams, cal, pro, carb, fat, notes)
                            },
                            onAddBulkMeals = { mainViewModel.addBulkMealEntries(it) },
                            onDeleteMeal = { mainViewModel.deleteMealEntry(it) },
                            onIncrementWater = { mainViewModel.incrementWaterCups(it) },
                            onGenerateAiMeals = { prof, cal, dateKey, pref ->
                                aiCoachViewModel.generateSmartMealPlan(prof, cal, dateKey, pref, aiAccountSettings)
                            },
                            onClearAiMeals = { aiCoachViewModel.clearGeneratedMeals() },
                            onSaveSupplement = { mainViewModel.saveSupplement(it) },
                            onToggleSupplementTaken = { mainViewModel.toggleSupplementTakenToday(it) },
                            onToggleSupplementReminder = { mainViewModel.toggleSupplementReminder(it) },
                            onDeleteSupplement = { mainViewModel.deleteSupplement(it) }
                        )
                    }
                    composable(ROUTE_BODY_LAB) {
                        BodyLabScreen(
                            profileState = profileState,
                            onSaveBodyProfile = { fn, ln, age, gender, h, w, act, soma, goal, record ->
                                mainViewModel.saveBodyProfileAndMetric(
                                    firstName = fn,
                                    lastName = ln,
                                    age = age,
                                    gender = gender,
                                    heightCm = h,
                                    weightKg = w,
                                    activityLevel = act,
                                    somatotype = soma,
                                    goal = goal,
                                    recordHistory = record
                                )
                            }
                        )
                    }
                    composable(ROUTE_AI_COACH) {
                        AiCoachScreen(
                            profileState = profileState,
                            sessionsState = sessionsState,
                            aiSettings = aiAccountSettings,
                            chatMessages = chatMessages,
                            isChatStreaming = isChatStreaming,
                            generatedProgramState = generatedProgramState,
                            formAnalysisState = formAnalysisState,
                            exerciseLookupState = exerciseLookupState,
                            onSelectAiProvider = { mainViewModel.setAiProvider(it) },
                            onConnectGoogleAccount = { email, name -> mainViewModel.saveGoogleAiAccount(email, name) },
                            onDisconnectGoogleAccount = { mainViewModel.disconnectGoogleAiAccount() },
                            onSaveProviderKey = { provider, key -> mainViewModel.saveProviderApiKey(provider, key) },
                            onSendChat = { msg, prof, sess ->
                                aiCoachViewModel.sendChatMessage(msg, prof, sess, aiAccountSettings)
                            },
                            onGenerateProgram = { prof, days, lvl, note, sess ->
                                aiCoachViewModel.generateSmartProgram(prof, days, lvl, note, sess, aiAccountSettings)
                            },
                            onSaveGeneratedProgram = { mainViewModel.saveWorkoutProgram(it) },
                            onClearGeneratedProgram = { aiCoachViewModel.clearGeneratedProgram() },
                            onAnalyzeVideoForm = { ctx, uri, exName ->
                                aiCoachViewModel.analyzeVideoForm(ctx, uri, exName, aiAccountSettings)
                            },
                            onFindExerciseAndDemo = { aiCoachViewModel.findExerciseAndDemo(it, aiAccountSettings) },
                            onSaveCustomExercise = { mainViewModel.saveCustomExercise(it) }
                        )
                    }
                    composable(ROUTE_ANALYTICS) {
                        BackHandler { navController.popBackStack() }
                        AnalyticsScreen(
                            sessionsState = sessionsState,
                            metricsState = metricsState
                        )
                    }
                    composable(ROUTE_PROFILE_THEME) {
                        BackHandler { navController.popBackStack() }
                        ProfileThemeScreen(
                            profileState = profileState,
                            localAvatarUri = localAvatarUri,
                            selectedTheme = selectedTheme,
                            isDarkMode = isDarkMode,
                            bleState = bleState,
                            bleManager = mainViewModel.bleManager,
                            onSelectTheme = { mainViewModel.selectAccentTheme(it) },
                            onToggleDarkMode = { mainViewModel.setDarkMode(it) },
                            onAvatarSelected = { mainViewModel.updateProfileAvatar(it) },
                            onSavePersonalInfo = { fn, ln, age, height, weight ->
                                mainViewModel.saveBodyProfileAndMetric(
                                    firstName = fn,
                                    lastName = ln,
                                    age = age,
                                    gender = Gender.safeValueOf(currentProfile.gender),
                                    heightCm = height,
                                    weightKg = weight,
                                    activityLevel = ActivityLevel.safeValueOf(currentProfile.activityLevel),
                                    somatotype = Somatotype.safeValueOf(currentProfile.somatotype),
                                    goal = FitnessGoal.safeValueOf(currentProfile.goal),
                                    recordHistory = true
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
