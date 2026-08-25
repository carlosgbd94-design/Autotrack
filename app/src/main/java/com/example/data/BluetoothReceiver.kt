package com.example.data

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class BluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        // Bluetooth radio turned fully off: make sure we don't leave a stuck "connected" trip.
        if (action == BluetoothAdapter.ACTION_STATE_CHANGED) {
            val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1)
            if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
                if (PreferenceManager.isBluetoothCurrentlyConnected(context)) {
                    Log.d("BluetoothReceiver", "Bluetooth radio disabled while linked device was connected. Stopping tracking.")
                    stopTracking(context)
                }
            }
            return
        }

        if (action != BluetoothDevice.ACTION_ACL_CONNECTED && action != BluetoothDevice.ACTION_ACL_DISCONNECTED) {
            return
        }

        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        // Match by MAC address, not display name: BluetoothDevice.getAddress() needs no runtime
        // permission, while getName() requires BLUETOOTH_CONNECT and silently returns null if the
        // user later revokes it — matching by address keeps auto-tracking alive either way.
        val deviceAddress = device?.address
        val deviceName = try { device?.name } catch (e: SecurityException) { null }
        val linkedAddress = PreferenceManager.getLinkedBluetoothAddress(context)

        // Record every ACL event this receiver sees, matched or not. Without this, "auto-tracking
        // never starts" and "the receiver never even fires" are indistinguishable from the phone —
        // this is what the in-app diagnostics panel reads instead of requiring logcat.
        PreferenceManager.saveLastBluetoothEvent(context, action ?: "unknown", deviceAddress, deviceName)
        Log.d("BluetoothReceiver", "ACL event: action=$action address=$deviceAddress name=$deviceName linked=$linkedAddress")

        if (deviceAddress != null && linkedAddress != null && deviceAddress.equals(linkedAddress, ignoreCase = true)) {
            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    Log.d("BluetoothReceiver", "Vehicle BT connected: $deviceAddress. Auto-starting Fused GPS tracking service.")
                    PreferenceManager.saveBluetoothConnectionState(context, true)
                    val serviceIntent = Intent(context, AutoTrackService::class.java)
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                    } catch (e: Exception) {
                        // A BroadcastReceiver has no UI to surface this on, and an uncaught
                        // exception here would otherwise fail completely silently from the
                        // user's perspective — record it so the diagnostics screen can show it.
                        Log.e("BluetoothReceiver", "Failed to start AutoTrackService", e)
                        PreferenceManager.saveLastBluetoothEvent(
                            context,
                            "START_SERVICE_FAILED: ${e.javaClass.simpleName}: ${e.message}",
                            deviceAddress,
                            deviceName
                        )
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    Log.d("BluetoothReceiver", "Vehicle BT disconnected: $deviceAddress. Stopping Fused GPS tracking service and persisting trip to Room.")
                    stopTracking(context)
                }
            }
        }
    }

    private fun stopTracking(context: Context) {
        PreferenceManager.saveBluetoothConnectionState(context, false)
        context.stopService(Intent(context, AutoTrackService::class.java))
    }
}
