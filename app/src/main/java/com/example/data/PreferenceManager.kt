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

