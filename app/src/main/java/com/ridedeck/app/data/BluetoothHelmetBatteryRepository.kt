package com.ridedeck.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.ridedeck.app.util.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Immutable
data class PairedBluetoothDevice(
    val address: String,
    val name: String,
)

@Immutable
data class HelmetBatteryState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val deviceName: String? = null,
    val percentage: Int? = null,
    val bondedDevices: List<PairedBluetoothDevice> = emptyList(),
)

enum class HelmetBatteryTier { GREEN, AMBER, RED, DISCONNECTED }

object HelmetBatteryMath {
    fun tierFor(isConnected: Boolean, percentage: Int?): HelmetBatteryTier {
        if (!isConnected || percentage == null) return HelmetBatteryTier.DISCONNECTED
        return when {
            percentage >= 60 -> HelmetBatteryTier.GREEN
            percentage >= 25 -> HelmetBatteryTier.AMBER
            else -> HelmetBatteryTier.RED
        }
    }

    fun isPillClickable(alwaysEnabled: Boolean, isConnected: Boolean): Boolean =
        alwaysEnabled || !isConnected
}

sealed interface HelmetUiEvent {
    data object OpenBluetoothSettings : HelmetUiEvent
    data object PromptSelectHelmet : HelmetUiEvent
}

class BluetoothHelmetBatteryRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onHelmetDisconnectedAfterRide: (() -> Unit)? = null,
) {
    private val _state = MutableStateFlow(HelmetBatteryState())
    val state: StateFlow<HelmetBatteryState> = _state

    private val _events = MutableSharedFlow<HelmetUiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<HelmetUiEvent> = _events

    private var registered = false
    private var headsetProxy: BluetoothHeadset? = null
    private var a2dpProxy: BluetoothA2dp? = null
    private var connectingTimeoutJob: Job? = null
    private var wasConnected = false

    private val adapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            when (profile) {
                BluetoothProfile.HEADSET -> headsetProxy = proxy as? BluetoothHeadset
                BluetoothProfile.A2DP -> a2dpProxy = proxy as? BluetoothA2dp
            }
            refreshState()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.HEADSET -> headsetProxy = null
                BluetoothProfile.A2DP -> a2dpProxy = null
            }
            refreshState()
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_BATTERY_LEVEL_CHANGED -> {
                    val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (level in 0..100 && matchesTargetDevice(device)) {
                        _state.value = _state.value.copy(
                            isConnected = true,
                            isConnecting = false,
                            deviceName = safeDeviceName(device) ?: _state.value.deviceName,
                            percentage = level,
                        )
                        wasConnected = true
                    } else {
                        refreshState()
                    }
                }
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> refreshState()
            }
        }
    }

    fun hasBluetoothPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(ACTION_BATTERY_LEVEL_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        registered = true
        if (hasBluetoothPermission()) {
            runCatching {
                adapter?.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET)
                adapter?.getProfileProxy(context, profileListener, BluetoothProfile.A2DP)
            }
        }
        refreshState()
    }

    @SuppressLint("MissingPermission")
    fun refreshState() {
        if (!hasBluetoothPermission()) {
            _state.value = HelmetBatteryState()
            return
        }
        val btAdapter = adapter ?: run {
            _state.value = HelmetBatteryState()
            return
        }
        val bonded = runCatching {
            btAdapter.bondedDevices.orEmpty()
                .map { PairedBluetoothDevice(it.address, it.name ?: it.address) }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())

        val connectedDevices = buildList {
            headsetProxy?.let { proxy -> runCatching { addAll(proxy.connectedDevices) } }
            a2dpProxy?.let { proxy -> runCatching { addAll(proxy.connectedDevices) } }
        }.distinctBy { it.address }

        val preferredAddress = Prefs.selectedHelmetAddress(context)
        val activeDevice = when {
            preferredAddress != null -> connectedDevices.firstOrNull { it.address == preferredAddress }
            else -> connectedDevices.firstOrNull()
        }

        val nowConnected = activeDevice != null
        if (wasConnected && !nowConnected) {
            onHelmetDisconnectedAfterRide?.invoke()
        }
        wasConnected = nowConnected

        val batteryLevel = activeDevice?.let { queryBatteryViaReflection(it) }
            ?: if (nowConnected && _state.value.deviceName == safeDeviceName(activeDevice)) _state.value.percentage else null

        _state.value = _state.value.copy(
            isConnected = nowConnected,
            isConnecting = if (nowConnected) false else _state.value.isConnecting,
            deviceName = activeDevice?.let { safeDeviceName(it) } ?: Prefs.selectedHelmetName(context),
            percentage = batteryLevel,
            bondedDevices = bonded,
        )
    }

    @SuppressLint("MissingPermission")
    fun connectSelectedHelmet() {
        if (!hasBluetoothPermission()) {
            _events.tryEmit(HelmetUiEvent.OpenBluetoothSettings)
            return
        }
        val address = Prefs.selectedHelmetAddress(context)
        if (address.isNullOrBlank()) {
            _events.tryEmit(HelmetUiEvent.PromptSelectHelmet)
            return
        }
        val device = runCatching { adapter?.getRemoteDevice(address) }.getOrNull()
        if (device == null) {
            _events.tryEmit(HelmetUiEvent.OpenBluetoothSettings)
            return
        }
        _state.value = _state.value.copy(isConnecting = true)
        connectingTimeoutJob?.cancel()
        connectingTimeoutJob = scope.launch {
            delay(5_000L)
            if (_state.value.isConnecting) {
                _state.value = _state.value.copy(isConnecting = false)
            }
        }
        val invoked = tryConnectProxy(headsetProxy, device) || tryConnectProxy(a2dpProxy, device)
        if (!invoked) {
            _state.value = _state.value.copy(isConnecting = false)
            _events.tryEmit(HelmetUiEvent.OpenBluetoothSettings)
        }
    }

    fun openBluetoothSettingsIntent(): Intent =
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun tryConnectProxy(proxy: BluetoothProfile?, device: BluetoothDevice): Boolean {
        if (proxy == null) return false
        return runCatching {
            val method = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
            method.invoke(proxy, device) as? Boolean ?: true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice?): String? {
        if (device == null || !hasBluetoothPermission()) return null
        return runCatching { device.name }.getOrNull()
    }

    private fun matchesTargetDevice(device: BluetoothDevice?): Boolean {
        val selected = Prefs.selectedHelmetAddress(context) ?: return true
        return device?.address == selected
    }

    private fun queryBatteryViaReflection(device: BluetoothDevice): Int? =
        runCatching {
            val method = BluetoothDevice::class.java.getMethod("getBatteryLevel")
            val value = method.invoke(device) as? Int ?: -1
            value.takeIf { it in 0..100 }
        }.getOrNull()

    fun cleanup() {
        connectingTimeoutJob?.cancel()
        if (registered) {
            runCatching { context.unregisterReceiver(receiver) }
            registered = false
        }
        runCatching {
            headsetProxy?.let { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, it) }
            a2dpProxy?.let { adapter?.closeProfileProxy(BluetoothProfile.A2DP, it) }
        }
        headsetProxy = null
        a2dpProxy = null
    }

    companion object {
        private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }
}
