package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.auth.GoogleAiAuthHelper
import com.example.core.AiAccountSettings
import com.example.data.ai.ExerciseLookupResult
import com.example.data.ai.FormAnalysisResult
import com.example.data.catalog.ExerciseCatalogRepository
import com.example.data.model.AiProvider
import com.example.data.model.CustomExercise
import com.example.data.model.DifficultyLevel
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutProgram
import com.example.data.model.WorkoutSessionLog
import com.example.ui.components.AnimatedExerciseDemo
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.RadinCard
import com.example.ui.components.TrainingSystemBadge
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.ChatMessageItem
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AiCoachScreen(
    profileState: UiState<UserProfile?>,
    sessionsState: UiState<List<WorkoutSessionLog>>,
    aiSettings: AiAccountSettings,
    chatMessages: List<ChatMessageItem>,
    isChatStreaming: Boolean,
    generatedProgramState: AiTaskState<WorkoutProgram>,
    formAnalysisState: AiTaskState<FormAnalysisResult>,
    exerciseLookupState: AiTaskState<ExerciseLookupResult>,
    onSelectAiProvider: (AiProvider) -> Unit,
    onConnectGoogleAccount: (String, String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onSaveProviderKey: (AiProvider, String) -> Unit,
    onSendChat: (String, UserProfile?, List<WorkoutSessionLog>) -> Unit,
    onGenerateProgram: (UserProfile?, Int, DifficultyLevel, String, List<WorkoutSessionLog>) -> Unit,
    onSaveGeneratedProgram: (WorkoutProgram) -> Unit,
    onClearGeneratedProgram: () -> Unit,
    onAnalyzeVideoForm: (Context, Uri, String) -> Unit,
    onFindExerciseAndDemo: (String) -> Unit,
    onSaveCustomExercise: (CustomExercise) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAccountsSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // AI Provider & Gmail / ChatGPT / DeepSeek Quick Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "موتور فعال: ${aiSettings.statusBadgeFa()}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (aiSettings.googleEmail.isNotBlank()) "جیمیل: ${aiSettings.googleEmail}" else "اتصال جیمیل، جمنای، ChatGPT یا DeepSeek",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showAccountsSheet = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("ai_accounts_button")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اتصال اکانت‌ها", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("مربی هوشمند") },
                modifier = Modifier.testTag("ai_tab_chat")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("اصلاح فرم ویدیو") },
                modifier = Modifier.testTag("ai_tab_form")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("کاوشگر و گیف") },
                modifier = Modifier.testTag("ai_tab_lookup")
            )
        }

        when (selectedTab) {
            0 -> AiChatAndProgramTab(
                profile = profile,
                sessions = sessions,
                chatMessages = chatMessages,
                isChatStreaming = isChatStreaming,
                generatedProgramState = generatedProgramState,
                onSendChat = onSendChat,
                onGenerateProgram = onGenerateProgram,
                onSaveGeneratedProgram = onSaveGeneratedProgram,
                onClearGeneratedProgram = onClearGeneratedProgram
            )
            1 -> VideoFormCorrectionTab(
                formAnalysisState = formAnalysisState,
                onAnalyzeVideoForm = onAnalyzeVideoForm
            )
            else -> ExerciseGifLookupTab(
                exerciseLookupState = exerciseLookupState,
                onFindExerciseAndDemo = onFindExerciseAndDemo,
                onSaveCustomExercise = onSaveCustomExercise
            )
        }
    }

    if (showAccountsSheet) {
        AiAccountsModalSheet(
            aiSettings = aiSettings,
            onDismiss = { showAccountsSheet = false },
            onSelectProvider = onSelectAiProvider,
            onConnectGoogleAccount = onConnectGoogleAccount,
            onDisconnectGoogleAccount = onDisconnectGoogleAccount,
            onSaveProviderKey = onSaveProviderKey
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiAccountsModalSheet(
    aiSettings: AiAccountSettings,
    onDismiss: () -> Unit,
    onSelectProvider: (AiProvider) -> Unit,
    onConnectGoogleAccount: (String, String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onSaveProviderKey: (AiProvider, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var geminiKeyInput by remember(aiSettings.personalGeminiKey) { mutableStateOf(aiSettings.personalGeminiKey) }
    var openaiKeyInput by remember(aiSettings.openaiKey) { mutableStateOf(aiSettings.openaiKey) }
    var deepseekKeyInput by remember(aiSettings.deepseekKey) { mutableStateOf(aiSettings.deepseekKey) }
    var googleAuthLoading by remember { mutableStateOf(false) }
    var googleAuthMessage by remember { mutableStateOf<String?>(null) }

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            context.startActivity(intent)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("حساب‌های هوش مصنوعی مربی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "می‌توانید از جمنای آماده کلیک فیت استفاده کنید یا حساب جیمیل، کلید شخصی جمنای، اکانت OpenAI (ChatGPT) یا DeepSeek خودتان را متصل کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Google / Gmail Sign-In Card
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اتصال به حساب جیمیل (برای جمنای)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (aiSettings.googleEmail.isNotBlank()) {
                        Text(
                            text = "متصل به: ${aiSettings.googleDisplayName} (${aiSettings.googleEmail})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusSuccess,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onDisconnectGoogleAccount) {
                                Text("قطع اتصال جیمیل")
                            }
                            Button(onClick = { openUrl(AiProvider.GEMINI_PERSONAL.portalUrl) }) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("دریافت کلید جمنای")
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                googleAuthLoading = true
                                googleAuthMessage = null
                                scope.launch {
                                    val res = GoogleAiAuthHelper.signInWithGoogle(context)
                                    googleAuthLoading = false
                                    res.onSuccess { acc ->
                                        onConnectGoogleAccount(acc.email, acc.displayName)
                                        googleAuthMessage = "جیمیل ${acc.email} با موفقیت متصل شد."
                                    }.onFailure { err ->
                                        googleAuthMessage = err.message
                                    }
                                }
                            },
                            enabled = !googleAuthLoading,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("connect_gmail_button")
                        ) {
                            if (googleAuthLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("در حال اتصال به جیمیل...")
                            } else {
                                Icon(Icons.Filled.AccountCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("ورود / اتصال با اکانت جیمیل")
                            }
                        }
                    }
                    if (!googleAuthMessage.isNullOrBlank()) {
                        Text(googleAuthMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text("انتخاب موتور هوش مصنوعی فعال:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AiProvider.entries) { provider ->
                    FilterChip(
                        selected = aiSettings.provider == provider,
                        onClick = { onSelectProvider(provider) },
                        label = { Text(provider.shortTitleFa) },
                        modifier = Modifier.testTag("select_provider_${provider.name.lowercase()}")
                    )
                }
            }

            // Personal Gemini Key + Portal
            ProviderKeyCard(
                provider = AiProvider.GEMINI_PERSONAL,
                isActive = aiSettings.provider == AiProvider.GEMINI_PERSONAL,
                keyText = geminiKeyInput,
                onKeyChange = { geminiKeyInput = it },
                onSaveKey = { onSaveProviderKey(AiProvider.GEMINI_PERSONAL, geminiKeyInput) },
                onOpenPortal = { openUrl(AiProvider.GEMINI_PERSONAL.portalUrl) },
                onSelect = { onSelectProvider(AiProvider.GEMINI_PERSONAL) }
            )

            // OpenAI ChatGPT Key + Portal
            ProviderKeyCard(
                provider = AiProvider.OPENAI_CHATGPT,
                isActive = aiSettings.provider == AiProvider.OPENAI_CHATGPT,
                keyText = openaiKeyInput,
                onKeyChange = { openaiKeyInput = it },
                onSaveKey = { onSaveProviderKey(AiProvider.OPENAI_CHATGPT, openaiKeyInput) },
                onOpenPortal = { openUrl(AiProvider.OPENAI_CHATGPT.portalUrl) },
                onSelect = { onSelectProvider(AiProvider.OPENAI_CHATGPT) }
            )

            // DeepSeek Key + Portal
            ProviderKeyCard(
                provider = AiProvider.DEEPSEEK,
                isActive = aiSettings.provider == AiProvider.DEEPSEEK,
                keyText = deepseekKeyInput,
                onKeyChange = { deepseekKeyInput = it },
                onSaveKey = { onSaveProviderKey(AiProvider.DEEPSEEK, deepseekKeyInput) },
                onOpenPortal = { openUrl(AiProvider.DEEPSEEK.portalUrl) },
                onSelect = { onSelectProvider(AiProvider.DEEPSEEK) }
            )
        }
    }
}

@Composable
private fun ProviderKeyCard(
    provider: AiProvider,
    isActive: Boolean,
    keyText: String,
    onKeyChange: (String) -> Unit,
    onSaveKey: () -> Unit,
    onOpenPortal: () -> Unit,
    onSelect: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(provider.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(provider.registerHintFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onOpenPortal) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ورود / ثبت‌نام")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = keyText,
                    onValueChange = onKeyChange,
                    placeholder = { Text("کلید API ${provider.shortTitleFa} را وارد کنید") },
                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onSaveKey,
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("ذخیره")
                }
            }
        }
    }
}

@Composable
private fun AiChatAndProgramTab(
    profile: UserProfile?,
    sessions: List<WorkoutSessionLog>,
    chatMessages: List<ChatMessageItem>,
    isChatStreaming: Boolean,
    generatedProgramState: AiTaskState<WorkoutProgram>,
    onSendChat: (String, UserProfile?, List<WorkoutSessionLog>) -> Unit,
    onGenerateProgram: (UserProfile?, Int, DifficultyLevel, String, List<WorkoutSessionLog>) -> Unit,
    onSaveGeneratedProgram: (WorkoutProgram) -> Unit,
    onClearGeneratedProgram: () -> Unit
) {
    var showAutoBuilder by remember { mutableStateOf(false) }
    var daysCount by remember { mutableIntStateOf(4) }
    var level by remember { mutableStateOf(DifficultyLevel.INTERMEDIATE) }
    var extraPrompt by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Coach Header Card with Custom Artwork
            item {
                RadinCard(highlightBorder = true) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_coach),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF2E1065).copy(alpha = 0.25f),
                                            Color(0xFF1F1247).copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "مربی شخصی هوشمند کلیک فیت",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "تنظیم خودکار برنامه با FST-7، سوپرست و دراپ‌ست بر اساس تیپ بدنی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Surface(
                                onClick = { showAutoBuilder = !showAutoBuilder },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "طراحی خودکار",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = if (showAutoBuilder) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showAutoBuilder) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("تعداد روزهای تمرین در هفته (۳ تا ۶ روز): $daysCount روز", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(3, 4, 5, 6)) { d ->
                                    FilterChip(
                                        selected = daysCount == d,
                                        onClick = { daysCount = d },
                                        label = { Text(if (d == 4) "۴ روز ★" else "$d روز") }
                                    )
                                }
                            }

                            Text("سطح تمرینی", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DifficultyLevel.entries.forEach { lvl ->
                                    FilterChip(
                                        selected = level == lvl,
                                        onClick = { level = lvl },
                                        label = { Text(lvl.titleFa) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = extraPrompt,
                                onValueChange = { extraPrompt = it },
                                label = { Text("تمرکز دلخواه (مثلاً: حجم بازو و سرشانه با FST-7)") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { onGenerateProgram(profile, daysCount, level, extraPrompt, sessions) },
                                enabled = generatedProgramState !is AiTaskState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ai_generate_program_button")
                            ) {
                                if (generatedProgramState is AiTaskState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("در حال طراحی هوشمند برنامه...")
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("تولید برنامه هوشمند با AI", fontWeight = FontWeight.Bold)
                                }
                            }

                            when (generatedProgramState) {
                                is AiTaskState.Error -> {
                                    Text(generatedProgramState.message, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                                }
                                is AiTaskState.Success -> {
                                    val prog = generatedProgramState.data
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(prog.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(prog.goalFocus, style = MaterialTheme.typography.bodySmall, color = StatusCyan)
                                            prog.days.forEach { day ->
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        "${day.title} (${day.items.size} حرکت)",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    day.items.take(4).forEach { ex ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                "• ${ex.nameFa} (${ex.sets}×${ex.reps})",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            TrainingSystemBadge(
                                                                com.example.data.model.TrainingSystem.safeValueOf(ex.trainingSystem)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                Button(
                                                    onClick = {
                                                        onSaveGeneratedProgram(prog)
                                                        onClearGeneratedProgram()
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("save_ai_program_button")
                                                ) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("ذخیره در برنامه‌ها")
                                                }
                                                TextButton(onClick = onClearGeneratedProgram) {
                                                    Text("بستن")
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }

            // Quick prompts row
            item {
                val quickPrompts = listOf(
                    "بهترین سیستم تمرینی برای تیپ بدنی من چیه؟",
                    "چطور عضلات بازو رو با FST-7 و سوپرست رشد بدم؟",
                    "برای دوره کات چه تغذیه و کاردیویی پیشنهاد میدی؟"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { prompt ->
                        Surface(
                            onClick = { onSendChat(prompt, profile, sessions) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                prompt,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Chat bubbles
            items(chatMessages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            if (msg.isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (msg.text.isBlank() && msg.isStreaming) "در حال تفکر..." else msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Bottom Chat Composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    placeholder = { Text("سوال تمرینی یا تغذیه‌ای بپرسید...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                IconButton(
                    onClick = {
                        val msg = chatInput
                        chatInput = ""
                        onSendChat(msg, profile, sessions)
                    },
                    enabled = !isChatStreaming && chatInput.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("ai_chat_send_button")
                ) {
                    if (isChatStreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال پیام به مربی",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoFormCorrectionTab(
    formAnalysisState: AiTaskState<FormAnalysisResult>,
    onAnalyzeVideoForm: (Context, Uri, String) -> Unit
) {
    val context = LocalContext.current
    var exerciseName by remember { mutableStateOf("اسکوات هالتر آزاد") }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            permissionMessage = null
            onAnalyzeVideoForm(context, uri, exerciseName.ifBlank { "حرکت بدنسازی" })
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { saved ->
        val uri = pendingCaptureUri
        if (saved && uri != null) {
            permissionMessage = null
            onAnalyzeVideoForm(context, uri, exerciseName.ifBlank { "حرکت بدنسازی" })
        }
    }

    fun launchCameraCapture() {
        val dir = File(context.cacheDir, "videos").apply { mkdirs() }
        val file = File(dir, "form_${System.currentTimeMillis()}.mp4")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCaptureUri = uri
        captureVideoLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            launchCameraCapture()
        } else {
            permissionMessage = "برای ضبط ویدیو با دوربین، مجوز دسترسی به دوربین لازم است."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RadinCard(highlightBorder = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("تصحیح فرم حرکت با هوش مصنوعی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "ویدیوی کوتاه اجرای حرکت را ضبط یا از گالری انتخاب کنید تا هوش مصنوعی زوایای مفاصل، کمر و تکنیک شما را آنالیز کند.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = exerciseName,
                        onValueChange = { exerciseName = it },
                        label = { Text("نام حرکت مورد نظر") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("form_exercise_name_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExerciseCatalogRepository.builtInExercises.take(8)) { ex ->
                            FilterChip(
                                selected = exerciseName == ex.nameFa,
                                onClick = { exerciseName = ex.nameFa },
                                label = { Text(ex.nameFa) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    launchCameraCapture()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("capture_form_video_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ضبط با دوربین")
                        }

                        OutlinedButton(
                            onClick = {
                                pickVideoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("pick_form_video_button")
                        ) {
                            Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("انتخاب از گالری")
                        }
                    }

                    if (!permissionMessage.isNullOrBlank()) {
                        Text(permissionMessage!!, color = StatusWarning, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            when (formAnalysisState) {
                AiTaskState.Idle -> Unit
                AiTaskState.Loading -> {
                    RadinCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("در حال استخراج فریم‌ها و تحلیل بیومکانیکی حرکت...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiTaskState.Error -> {
                    RadinCard {
                        Text(
                            formAnalysisState.message,
                            color = StatusDanger,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is AiTaskState.Success -> {
                    val res = formAnalysisState.data
                    val scoreColor = when {
                        res.scoreOutOf100 >= 80 -> StatusSuccess
                        res.scoreOutOf100 >= 60 -> StatusWarning
                        else -> StatusDanger
                    }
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("نتیجه آنالیز ${res.exerciseName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(res.verdictFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    color = scoreColor.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, scoreColor)
                                ) {
                                    Text(
                                        "${res.scoreOutOf100}/100",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = NumericDisplayFamily),
                                        color = scoreColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            if (res.strengthsFa.isNotEmpty()) {
                                AnalysisBulletGroup("نقاط قوت اجرا", res.strengthsFa, StatusSuccess)
                            }
                            if (res.mistakesFa.isNotEmpty()) {
                                AnalysisBulletGroup("خطاهای فرم", res.mistakesFa, StatusWarning)
                            }
                            if (res.injuryRisksFa.isNotEmpty()) {
                                AnalysisBulletGroup("ریسک‌های آسیب", res.injuryRisksFa, StatusDanger)
                            }
                            if (res.correctionDrillsFa.isNotEmpty()) {
                                AnalysisBulletGroup("تمرین‌های اصلاحی پیشنهادی", res.correctionDrillsFa, StatusCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisBulletGroup(title: String, items: List<String>, accent: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = if (accent == StatusDanger || accent == StatusWarning) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
            }
            items.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ExerciseGifLookupTab(
    exerciseLookupState: AiTaskState<ExerciseLookupResult>,
    onFindExerciseAndDemo: (String) -> Unit,
    onSaveCustomExercise: (CustomExercise) -> Unit
) {
    var query by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RadinCard(highlightBorder = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("کاوشگر هوشمند حرکات و گیف", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "نام هر حرکت بدنسازی را بنویسید تا هوش مصنوعی آموزش صحیح، عضله هدف و تصویر/انیمیشن آن را از دیتابیس‌های معتبر جهانی پیدا کند.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("مثلاً: هاگ اسکوات، نشر خم، لاری") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_lookup_input")
                        )
                        Button(
                            onClick = { onFindExerciseAndDemo(query) },
                            enabled = query.isNotBlank() && exerciseLookupState !is AiTaskState.Loading,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("ai_lookup_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "جستجو")
                        }
                    }
                }
            }
        }

        item {
            when (exerciseLookupState) {
                AiTaskState.Idle -> Unit
                AiTaskState.Loading -> {
                    RadinCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("در حال جستجو در بانک جهانی حرکات...")
                        }
                    }
                }
                is AiTaskState.Error -> {
                    RadinCard {
                        Text(exerciseLookupState.message, color = StatusDanger, modifier = Modifier.padding(16.dp))
                    }
                }
                is AiTaskState.Success -> {
                    val result = exerciseLookupState.data
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RadinCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(result.nameFa, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(result.nameEn, style = MaterialTheme.typography.bodySmall, color = StatusCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DifficultyBadge(result.difficulty)
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            "${result.muscleGroup.titleFa} • ${result.equipmentFa}",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (result.instructionsFa.isNotBlank()) {
                                    Text(result.instructionsFa, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        result.matchedTemplates.forEach { tmpl ->
                            RadinCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AnimatedExerciseDemo(
                                        primaryUrl = tmpl.imageUrls.firstOrNull().orEmpty(),
                                        secondaryUrl = tmpl.imageUrls.getOrNull(1).orEmpty(),
                                        exerciseName = tmpl.nameFa,
                                        height = 190.dp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tmpl.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(tmpl.nameEn, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Button(
                                            onClick = {
                                                onSaveCustomExercise(
                                                    CustomExercise(
                                                        nameFa = result.nameFa,
                                                        nameEn = tmpl.nameEn,
                                                        muscleGroup = result.muscleGroup.name,
                                                        difficulty = result.difficulty.name,
                                                        equipment = result.equipmentFa,
                                                        instructions = result.instructionsFa,
                                                        demoImageUrl = tmpl.imageUrls.firstOrNull().orEmpty(),
                                                        demoSecondaryUrl = tmpl.imageUrls.getOrNull(1).orEmpty()
                                                    )
                                                )
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("افزودن به کتابخانه")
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
}
