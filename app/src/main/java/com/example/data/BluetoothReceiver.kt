package com.example.data

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class BluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        val deviceName = try {
            device?.name
        } catch (e: SecurityException) {
            null
        }

        val linkedDevice = PreferenceManager.getLinkedBluetoothDevice(context)

        if (deviceName != null && linkedDevice != null && deviceName.equals(linkedDevice, ignoreCase = true)) {
            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    Log.d("BluetoothReceiver", "Vehicle BT connected: $deviceName. Auto-starting Fused GPS tracking service.")
                    val serviceIntent = Intent(context, AutoTrackService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    Log.d("BluetoothReceiver", "Vehicle BT disconnected: $deviceName. Stopping Fused GPS tracking service and persisting trip to Room.")
                    val serviceIntent = Intent(context, AutoTrackService::class.java)
                    context.stopService(serviceIntent)
                }
            }
        }
    }
}
