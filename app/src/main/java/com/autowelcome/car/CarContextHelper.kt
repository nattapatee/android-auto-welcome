package com.autowelcome.car

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.autowelcome.data.TimeSlot
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

data class BatteryStatus(
    val levelPercent: Int,
    val isCharging: Boolean,
)

data class PairedBluetoothDevice(
    val address: String,
    val name: String,
)

object CarContextHelper {

    fun getBatteryStatus(context: Context): BatteryStatus {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

        val percent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            100
        }
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatteryStatus(levelPercent = percent, isCharging = charging)
    }

    fun isCallActive(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return when (audioManager.mode) {
            AudioManager.MODE_IN_CALL,
            AudioManager.MODE_IN_COMMUNICATION,
            AudioManager.MODE_RINGTONE,
            -> true

            else -> false
        }
    }

    fun currentTimeSlot(): TimeSlot {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> TimeSlot.MORNING
            in 12..17 -> TimeSlot.AFTERNOON
            else -> TimeSlot.NIGHT
        }
    }

    fun formatTtsTemplate(template: String, batteryPercent: Int): String {
        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val periodText = when (currentTimeSlot()) {
            TimeSlot.MORNING -> "morning"
            TimeSlot.AFTERNOON -> "afternoon"
            TimeSlot.NIGHT -> "night"
        }
        return template
            .replace("{battery}", batteryPercent.toString())
            .replace("{time}", timeText)
            .replace("{period}", periodText)
    }

    fun dispatchMediaPlay(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))
    }

    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getPairedBluetoothDevices(context: Context): List<PairedBluetoothDevice> {
        if (!hasBluetoothConnectPermission(context)) return emptyList()
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            ?: return emptyList()
        return try {
            adapter.bondedDevices
                .orEmpty()
                .map { device ->
                    PairedBluetoothDevice(
                        address = device.address,
                        name = device.name?.takeIf { it.isNotBlank() } ?: device.address,
                    )
                }
                .sortedBy { it.name.lowercase(Locale.getDefault()) }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    suspend fun getConnectedAudioBluetoothAddresses(context: Context): Set<String> {
        if (!hasBluetoothConnectPermission(context)) return emptySet()
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            ?: return emptySet()
        if (!adapter.isEnabled) return emptySet()

        val headset = queryConnectedProfileAddresses(context, adapter, BluetoothProfile.HEADSET)
        val a2dp = queryConnectedProfileAddresses(context, adapter, BluetoothProfile.A2DP)
        return headset + a2dp
    }

    @SuppressLint("MissingPermission")
    private suspend fun queryConnectedProfileAddresses(
        context: Context,
        adapter: BluetoothAdapter,
        profileType: Int,
    ): Set<String> {
        return withTimeoutOrNull(1_500L) {
            suspendCancellableCoroutine { cont ->
                val listener = object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        val addresses = try {
                            proxy.connectedDevices.map { it.address }.toSet()
                        } catch (_: SecurityException) {
                            emptySet()
                        } finally {
                            adapter.closeProfileProxy(profile, proxy)
                        }
                        if (cont.isActive) {
                            cont.resume(addresses)
                        }
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        if (cont.isActive) {
                            cont.resume(emptySet())
                        }
                    }
                }

                val requested = try {
                    adapter.getProfileProxy(context.applicationContext, listener, profileType)
                } catch (_: SecurityException) {
                    false
                }
                if (!requested && cont.isActive) {
                    cont.resume(emptySet())
                }
            }
        } ?: emptySet()
    }
}
