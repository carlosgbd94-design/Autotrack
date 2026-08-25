package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object PreferenceManager {
    enum class AppThemeMode {
        CLARO, OBSCURO, SISTEMA
    }

    fun saveVehicle(context: Context, brand: String, model: String, year: String, version: String) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("vehicle_brand", brand)
            putString("vehicle_model", model)
            putString("vehicle_year", year)
            putString("vehicle_version", version)
            apply()
        }
    }

    fun getVehicle(context: Context): VehicleInfo {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        return VehicleInfo(
            brand = prefs.getString("vehicle_brand", "Honda") ?: "Honda",
            model = prefs.getString("vehicle_model", "Civic") ?: "Civic",
            year = prefs.getString("vehicle_year", "2024") ?: "2024",
            version = prefs.getString("vehicle_version", "Touring Premium") ?: "Touring Premium"
        )
    }

    fun saveTheme(context: Context, theme: AppThemeMode) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("app_theme", theme.name).apply()
    }

    fun getTheme(context: Context): AppThemeMode {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        val name = prefs.getString("app_theme", AppThemeMode.SISTEMA.name) ?: AppThemeMode.SISTEMA.name
        return try {
            AppThemeMode.valueOf(name)
        } catch (e: Exception) {
            AppThemeMode.SISTEMA
        }
    }

    fun saveLinkedBluetoothDevice(context: Context, address: String?, name: String?) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("linked_bt_address", address)
            putString("linked_bt_device", name)
            apply()
        }
    }

    /** Stable identifier used to match the car's Bluetooth broadcasts. Address survives even if BLUETOOTH_CONNECT is revoked, since reading a device's own name requires that permission but reading its address does not. */
    fun getLinkedBluetoothAddress(context: Context): String? {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        return prefs.getString("linked_bt_address", null)
    }

    fun getLinkedBluetoothDevice(context: Context): String? {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        return prefs.getString("linked_bt_device", null)
    }

    fun saveBluetoothConnectionState(context: Context, isConnected: Boolean) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("bt_is_connected", isConnected).apply()
    }

    fun isBluetoothCurrentlyConnected(context: Context): Boolean {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("bt_is_connected", false)
    }

    /**
     * Every ACL event the receiver ever sees is logged here, whether or not it matched the
     * linked device — this is what lets the in-app diagnostics screen tell "the receiver never
     * fired" apart from "it fired for the wrong device" without needing adb/logcat.
     */
    fun saveLastBluetoothEvent(context: Context, action: String, address: String?, name: String?) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("last_bt_event_action", action)
            putString("last_bt_event_address", address)
            putString("last_bt_event_name", name)
            putLong("last_bt_event_timestamp", System.currentTimeMillis())
            apply()
        }
    }

    data class LastBluetoothEvent(val action: String, val address: String?, val name: String?, val timestamp: Long)

    fun getLastBluetoothEvent(context: Context): LastBluetoothEvent? {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        val timestamp = prefs.getLong("last_bt_event_timestamp", 0L)
        if (timestamp == 0L) return null
        return LastBluetoothEvent(
            action = prefs.getString("last_bt_event_action", "") ?: "",
            address = prefs.getString("last_bt_event_address", null),
            name = prefs.getString("last_bt_event_name", null),
            timestamp = timestamp
        )
    }

    fun saveTrackingServiceActive(context: Context, isActive: Boolean) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("tracking_service_active", isActive).apply()
    }

    fun isTrackingServiceActive(context: Context): Boolean {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("tracking_service_active", false)
    }

    fun saveOilChangeDate(context: Context, timestamp: Long) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().putLong("oil_change_date", timestamp).apply()
    }

    fun getOilChangeDate(context: Context): Long {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        return prefs.getLong("oil_change_date", 0L)
    }

    fun saveMileage(context: Context, mileage: Int) {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("current_mileage", mileage).apply()
    }

    fun getMileage(context: Context): Int {
        val prefs = context.getSharedPreferences("vehicle_prefs", Context.MODE_PRIVATE)
        return prefs.getInt("current_mileage", 12430)
    }
}

object ThemeManager {
    private val _themeState = MutableStateFlow(PreferenceManager.AppThemeMode.SISTEMA)
    val themeState = _themeState.asStateFlow()

    fun init(context: Context) {
        _themeState.value = PreferenceManager.getTheme(context)
    }

    fun setTheme(context: Context, theme: PreferenceManager.AppThemeMode) {
        PreferenceManager.saveTheme(context, theme)
        _themeState.value = theme
    }
}

data class VehicleInfo(
    val brand: String,
    val model: String,
    val year: String,
    val version: String
)

