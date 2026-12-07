package com.example.hardware

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import com.example.data.model.BodyCalculator
import com.example.data.model.Gender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

private const val TAG = "BleHeartRateManager"

private val HEART_RATE_SERVICE_UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
private val HEART_RATE_MEASUREMENT_UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
private val BATTERY_SERVICE_UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
private val BATTERY_LEVEL_UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

data class ScannedBleDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val hasHeartRateService: Boolean
)

enum class BleConnectionStatus(val titleFa: String) {
    DISCONNECTED("متصل نیست"),
    SCANNING("در حال جستجوی ساعت هوشمند..."),
    CONNECTING("در حال اتصال..."),
    CONNECTED("متصل به ساعت / سنسور"),
    UNSUPPORTED("بلوتوث کم‌مصرف (BLE) پشتیبانی نمی‌شود"),
    BLUETOOTH_OFF("بلوتوث دستگاه خاموش است")
}

data class BleHeartRateState(
    val status: BleConnectionStatus = BleConnectionStatus.DISCONNECTED,
    val connectedDeviceName: String = "",
    val connectedAddress: String = "",
    val currentBpm: Int = 0,
    val avgBpm: Int = 0,
    val maxBpm: Int = 0,
    val batteryPercent: Int? = null,
    val caloriesBurnedSession: Double = 0.0,
    val discoveredDevices: List<ScannedBleDevice> = emptyList(),
    val errorMessage: String? = null
) {
    val heartRateZoneFa: String
        get() = when {
            currentBpm <= 0 -> "منتظر سیگنال ضربان"
            currentBpm < 110 -> "ناحیه ۱: ریکاوری و گرم‌کردن"
            currentBpm < 135 -> "ناحیه ۲: چربی‌سوزی بهینه"
            currentBpm < 155 -> "ناحیه ۳: استقامت هوازی"
            currentBpm < 175 -> "ناحیه ۴: هایپرتروفی و بی‌هوازی"
            else -> "ناحیه ۵: حداکثر فشار (VO2Max)"
        }
}

class BleHeartRateManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _state = MutableStateFlow(BleHeartRateState())
    val state: StateFlow<BleHeartRateState> = _state.asStateFlow()

    private var activeGatt: BluetoothGatt? = null
    private var scanning = false
    private var bpmSamples = 0
    private var bpmSum = 0L
    private var lastSampleTimeMs = 0L

    private var athleteWeightKg = 75.0
    private var athleteAge = 26
    private var athleteGender = Gender.MALE

    fun updateAthleteMetrics(weightKg: Double, age: Int, gender: Gender) {
        athleteWeightKg = weightKg
        athleteAge = age
        athleteGender = gender
    }

    fun resetSessionStats() {
        bpmSamples = 0
        bpmSum = 0L
        lastSampleTimeMs = 0L
        _state.update { it.copy(avgBpm = 0, maxBpm = 0, caloriesBurnedSession = 0.0) }
    }

    fun hasBleHardware(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE) && adapter != null

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!hasBleHardware()) {
            _state.update { it.copy(status = BleConnectionStatus.UNSUPPORTED) }
            return
        }
        val btAdapter = adapter
        if (btAdapter == null || !btAdapter.isEnabled) {
            _state.update {
                it.copy(
                    status = BleConnectionStatus.BLUETOOTH_OFF,
                    errorMessage = "لطفاً بلوتوث گوشی را روشن کنید."
                )
            }
            return
        }
        val scanner = btAdapter.bluetoothLeScanner ?: run {
            _state.update { it.copy(errorMessage = "اسکنر بلوتوث در دسترس نیست.") }
            return
        }

        if (scanning) return
        try {
            scanning = true
            _state.update {
                it.copy(
                    status = BleConnectionStatus.SCANNING,
                    discoveredDevices = emptyList(),
                    errorMessage = null
                )
            }
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, settings, scanCallback)
        } catch (e: SecurityException) {
            scanning = false
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    errorMessage = "مجوز دسترسی به بلوتوث داده نشده است."
                )
            }
        } catch (e: Exception) {
            scanning = false
            Log.e(TAG, "BLE scan error", e)
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    errorMessage = "خطا در جستجوی دستگاه‌های بلوتوثی"
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!scanning) return
        scanning = false
        try {
            adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Stop scan warning: ${e.message}")
        }
        _state.update {
            if (it.status == BleConnectionStatus.SCANNING) {
                it.copy(status = BleConnectionStatus.DISCONNECTED)
            } else it
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String) {
        stopScan()
        val btAdapter = adapter ?: return
        try {
            val device: BluetoothDevice = btAdapter.getRemoteDevice(address)
            activeGatt?.close()
            _state.update {
                it.copy(
                    status = BleConnectionStatus.CONNECTING,
                    connectedAddress = address,
                    connectedDeviceName = device.name ?: "ساعت هوشمند",
                    errorMessage = null
                )
            }
            activeGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(appContext, false, gattCallback)
            }
        } catch (e: SecurityException) {
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    errorMessage = "مجوز اتصال بلوتوث تایید نشده است."
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "BLE connect failed", e)
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    errorMessage = e.localizedMessage ?: "خطا در اتصال به ساعت هوشمند"
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        stopScan()
        try {
            activeGatt?.disconnect()
            activeGatt?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Disconnect error: ${e.message}")
        } finally {
            activeGatt = null
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    currentBpm = 0,
                    connectedDeviceName = "",
                    connectedAddress = ""
                )
            }
        }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val deviceName = try {
                device.name ?: result.scanRecord?.deviceName
            } catch (_: SecurityException) {
                null
            } ?: return
            val hasHrUuid = result.scanRecord?.serviceUuids
                ?.any { it == ParcelUuid(HEART_RATE_SERVICE_UUID) } == true

            val item = ScannedBleDevice(
                name = deviceName,
                address = device.address,
                rssi = result.rssi,
                hasHeartRateService = hasHrUuid
            )
            _state.update { current ->
                val updated = current.discoveredDevices
                    .filterNot { it.address == item.address } + item
                current.copy(
                    discoveredDevices = updated.sortedWith(
                        compareByDescending<ScannedBleDevice> { it.hasHeartRateService }
                            .thenByDescending { it.rssi }
                    )
                )
            }
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    errorMessage = "اسکن بلوتوث با خطای کد $errorCode متوقف شد."
                )
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                _state.update { it.copy(status = BleConnectionStatus.CONNECTED, errorMessage = null) }
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                _state.update {
                    it.copy(
                        status = BleConnectionStatus.DISCONNECTED,
                        currentBpm = 0
                    )
                }
                try {
                    gatt.close()
                } catch (_: Exception) {
                }
                if (activeGatt == gatt) activeGatt = null
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return

            val hrService = gatt.getService(HEART_RATE_SERVICE_UUID)
            val hrChar = hrService?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
            if (hrChar != null) {
                gatt.setCharacteristicNotification(hrChar, true)
                val descriptor = hrChar.getDescriptor(CCCD_UUID)
                if (descriptor != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(descriptor)
                    }
                }
            } else {
                _state.update {
                    it.copy(errorMessage = "این دستگاه سرویس استاندارد ضربان قلب (0x180D) را ارائه نمی‌دهد.")
                }
            }

            val batteryChar = gatt.getService(BATTERY_SERVICE_UUID)?.getCharacteristic(BATTERY_LEVEL_UUID)
            if (batteryChar != null) {
                gatt.readCharacteristic(batteryChar)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleCharacteristicValue(characteristic.uuid, value)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            @Suppress("DEPRECATION")
            val value = characteristic.value ?: return
            handleCharacteristicValue(characteristic.uuid, value)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                handleCharacteristicValue(characteristic.uuid, value)
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                @Suppress("DEPRECATION")
                val value = characteristic.value ?: return
                handleCharacteristicValue(characteristic.uuid, value)
            }
        }
    }

    private fun handleCharacteristicValue(uuid: UUID, bytes: ByteArray) {
        if (uuid == HEART_RATE_MEASUREMENT_UUID && bytes.isNotEmpty()) {
            val flag = bytes[0].toInt()
            val isUint16 = (flag and 0x01) != 0
            val bpm = if (isUint16 && bytes.size >= 3) {
                ((bytes[2].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
            } else if (bytes.size >= 2) {
                bytes[1].toInt() and 0xFF
            } else 0

            if (bpm in 35..240) {
                val now = System.currentTimeMillis()
                val elapsedMinutes = if (lastSampleTimeMs > 0L) {
                    ((now - lastSampleTimeMs).coerceIn(200L, 10_000L)) / 60_000.0
                } else {
                    1.0 / 60.0
                }
                lastSampleTimeMs = now

                bpmSamples += 1
                bpmSum += bpm
                val avg = (bpmSum / bpmSamples).toInt()
                val kcalIncrement = BodyCalculator.estimateCaloriesPerMinute(
                    heartRateBpm = bpm,
                    weightKg = athleteWeightKg,
                    age = athleteAge,
                    gender = athleteGender
                ) * elapsedMinutes

                _state.update { current ->
                    current.copy(
                        currentBpm = bpm,
                        avgBpm = avg,
                        maxBpm = maxOf(current.maxBpm, bpm),
                        caloriesBurnedSession = current.caloriesBurnedSession + kcalIncrement
                    )
                }
            }
        } else if (uuid == BATTERY_LEVEL_UUID && bytes.isNotEmpty()) {
            val level = bytes[0].toInt() and 0xFF
            _state.update { it.copy(batteryPercent = level.coerceIn(0, 100)) }
        }
    }
}
