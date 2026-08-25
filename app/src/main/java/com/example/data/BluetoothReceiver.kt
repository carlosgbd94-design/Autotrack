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
        val linkedAddress = PreferenceManager.getLinkedBluetoothAddress(context)

        if (deviceAddress != null && linkedAddress != null && deviceAddress.equals(linkedAddress, ignoreCase = true)) {
            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    Log.d("BluetoothReceiver", "Vehicle BT connected: $deviceAddress. Auto-starting Fused GPS tracking service.")
                    PreferenceManager.saveBluetoothConnectionState(context, true)
                    val serviceIntent = Intent(context, AutoTrackService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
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
