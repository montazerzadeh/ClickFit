package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.AppAccentTheme
import com.example.data.model.FitnessGoal
import com.example.data.model.Somatotype
import com.example.data.model.UserProfile
import com.example.hardware.BleConnectionStatus
import com.example.hardware.BleHeartRateManager
import com.example.hardware.BleHeartRateState
import com.example.ui.components.RadinCard
import com.example.ui.theme.NumericDisplayFamily
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusHeartRate
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.UiState

@Composable
fun ProfileThemeScreen(
    profileState: UiState<UserProfile?>,
    localAvatarUri: String?,
    selectedTheme: AppAccentTheme,
    isDarkMode: Boolean,
    bleState: BleHeartRateState,
    bleManager: BleHeartRateManager,
    onSelectTheme: (AppAccentTheme) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onAvatarSelected: (String) -> Unit,
    onSavePersonalInfo: (
        firstName: String,
        lastName: String,
        age: Int,
        heightCm: Double,
        weightKg: Double
    ) -> Unit
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val avatarToShow = localAvatarUri?.takeIf { it.isNotBlank() } ?: profile?.avatarUri.orEmpty()
    var permissionError by remember { mutableStateOf<String?>(null) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Some photo pickers grant temporary read URI; local URI still works cleanly
            }
            onAvatarSelected(uri.toString())
        }
    }

    val requiredBlePermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val blePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        if (allGranted) {
            permissionError = null
            bleManager.startScan()
        } else {
            permissionError = "برای اسکن و اتصال ساعت هوشمند، مجوز بلوتوث الزامی است."
        }
    }

    fun startBleScanWithPermissions() {
        val missing = requiredBlePermissions.any {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing) {
            blePermissionLauncher.launch(requiredBlePermissions)
        } else {
            permissionError = null
            bleManager.startScan()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Athlete Profile & Zero-Permission Photo Picker Avatar
        item {
            RadinCard(highlightBorder = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarToShow.isNotBlank()) {
                                AsyncImage(
                                    model = avatarToShow,
                                    contentDescription = "تصویر پروفایل ورزشکار",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "پروفایل",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = profile?.displayName ?: "ورزشکار کلیک فیت",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ذخیره محلی و امن روی گوشی",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val soma = Somatotype.safeValueOf(profile?.somatotype)
                                val goal = FitnessGoal.safeValueOf(profile?.goal)
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        soma.titleFa.substringBefore(" "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        goal.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StatusCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            avatarPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_avatar_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("انتخاب عکس پروفایل از گالری", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1.5 Editable Personal Profile Info (Local Device Storage)
        item {
            var firstName by remember(profile?.firstName) { mutableStateOf(profile?.firstName.orEmpty()) }
            var lastName by remember(profile?.lastName) { mutableStateOf(profile?.lastName.orEmpty()) }
            var ageText by remember(profile?.age) { mutableStateOf((profile?.age ?: 25L).toString()) }
            var heightText by remember(profile?.heightCm) { mutableStateOf((profile?.heightCm ?: 176.0).toInt().toString()) }
            var weightText by remember(profile?.weightKg) { mutableStateOf((profile?.weightKg ?: 75.0).toString().removeSuffix(".0")) }
            var editError by remember { mutableStateOf<String?>(null) }

            RadinCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ویرایش مشخصات فردی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it; editError = null },
                            label = { Text("نام") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("profile_first_name_input")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it; editError = null },
                            label = { Text("نام خانوادگی") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("profile_last_name_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                            label = { Text("سن") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                            label = { Text("قد (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("وزن (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (!editError.isNullOrBlank()) {
                        Text(editError!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            val age = ageText.toIntOrNull()
                            val height = heightText.toDoubleOrNull()
                            val weight = weightText.toDoubleOrNull()
                            if (firstName.isBlank() || age == null || height == null || weight == null) {
                                editError = "لطفاً نام، سن، قد و وزن معتبر وارد کنید."
                            } else {
                                onSavePersonalInfo(firstName.trim(), lastName.trim(), age, height, weight)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_personal_info_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ذخیره مشخصات پروفایل", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Global App Color Theme Picker + Light/Dark Toggle
        item {
            RadinCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("حالت روشنایی برنامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (isDarkMode) "حالت تیره ورزشی فعال است" else "تم روشن و شفاف (لایت) فعال است",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("انتخاب رنگ کلی برنامه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "رنگ اصلی برنامه بنفش رویال است و هر زمان می‌توانید تم کل برنامه را تغییر دهید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AppAccentTheme.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { theme ->
                                val isSelected = theme == selectedTheme
                                val primarySwatch = Color(if (isDarkMode) theme.primaryHex else theme.lightPrimaryHex)
                                val secondarySwatch = Color(if (isDarkMode) theme.secondaryHex else theme.lightSecondaryHex)
                                val containerSwatch = Color(if (isDarkMode) theme.containerHex else theme.lightContainerHex)

                                Surface(
                                    onClick = { onSelectTheme(theme) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) containerSwatch.copy(alpha = 0.75f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) primarySwatch else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_option_${theme.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 34.dp, height = 18.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                listOf(
                                                                    Color(theme.gradientStartHex),
                                                                    Color(theme.gradientEndHex)
                                                                )
                                                            )
                                                        )
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(secondarySwatch)
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Filled.CheckCircle,
                                                    contentDescription = "انتخاب‌شده",
                                                    tint = primarySwatch,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            theme.titleFa,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            theme.subtitleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Direct BLE Smartwatch & Heart Rate Monitor Sync
        item {
            RadinCard(highlightBorder = bleState.status == BleConnectionStatus.CONNECTED) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = when (bleState.status) {
                                    BleConnectionStatus.CONNECTED -> Icons.Filled.BluetoothConnected
                                    BleConnectionStatus.SCANNING -> Icons.AutoMirrored.Filled.BluetoothSearching
                                    else -> Icons.Filled.Watch
                                },
                                contentDescription = "ساعت هوشمند",
                                tint = if (bleState.status == BleConnectionStatus.CONNECTED) StatusHeartRate else StatusCyan
                            )
                            Column {
                                Text("همگام‌سازی ساعت هوشمند (BLE)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    bleState.status.titleFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (bleState.status == BleConnectionStatus.CONNECTED) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (bleState.batteryPercent != null) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(16.dp))
                                    Text("${bleState.batteryPercent}%", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Live BPM & Calorie Burn panel when connected
                    if (bleState.status == BleConnectionStatus.CONNECTED) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, StatusHeartRate.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = StatusHeartRate)
                                    Column {
                                        Text(
                                            text = if (bleState.currentBpm > 0) "${bleState.currentBpm} BPM" else "-- BPM",
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = NumericDisplayFamily),
                                            color = StatusHeartRate,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(bleState.heartRateZoneFa, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${bleState.caloriesBurnedSession.toInt()} kcal",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = NumericDisplayFamily),
                                        color = StatusWarning
                                    )
                                    Text(
                                        "حداکثر: ${bleState.maxBpm} • میانگین: ${bleState.avgBpm}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    val errorText = permissionError ?: bleState.errorMessage
                    if (!errorText.isNullOrBlank()) {
                        Text(errorText, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (bleState.status == BleConnectionStatus.CONNECTED) {
                            OutlinedButton(
                                onClick = { bleManager.disconnect() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ble_disconnect_button")
                            ) {
                                Text("قطع اتصال ${bleState.connectedDeviceName}")
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (bleState.status == BleConnectionStatus.SCANNING) {
                                        bleManager.stopScan()
                                    } else {
                                        startBleScanWithPermissions()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ble_scan_button")
                            ) {
                                if (bleState.status == BleConnectionStatus.SCANNING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("توقف اسکن")
                                } else {
                                    Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("جستجوی ساعت / سنسور HR")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (bleState.discoveredDevices.isNotEmpty() && bleState.status != BleConnectionStatus.CONNECTED) {
            itemsIndexed(bleState.discoveredDevices) { index, dev ->
                RadinCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(dev.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (dev.hasHeartRateService) {
                                    Surface(color = StatusHeartRate.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "HR",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusHeartRate,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                "${dev.address} • سیگنال ${dev.rssi} dBm",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { bleManager.connectToDevice(dev.address) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ble_connect_$index")
                        ) {
                            Text("اتصال")
                        }
                    }
                }
            }
        }
    }
}
