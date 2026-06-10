package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.data.PreferenceManager
import com.example.ui.theme.LiquidBlue

// Comprehensive structural model of commercial vehicles
data class ModelInfo(
    val name: String,
    val years: List<String>,
    val versions: List<String>
)

// Expanded car catalog with classic and older years going back to 1990
val carCatalog = mapOf(
    "Toyota" to listOf(
        ModelInfo("Corolla", (1990..2026).map { it.toString() }, listOf("LE Eco", "SE Sport", "XLE Premium", "Hybrid LE")),
        ModelInfo("Camry", (1990..2026).map { it.toString() }, listOf("LE Standard", "SE Sport", "XLE Luxury", "XSE Performance", "Hybrid SE")),
        ModelInfo("RAV4", (1994..2026).map { it.toString() }, listOf("LE Base", "XLE Adventure", "Limited Luxury", "Hybrid Premium")),
        ModelInfo("Yaris", (1999..2026).map { it.toString() }, listOf("Core MT", "S Manual", "S CVT High", "Hatchback S")),
        ModelInfo("Hilux", (1990..2026).map { it.toString() }, listOf("Chasis Cabina", "Doble Cabina SR", "Diesel 4x4", "Adventure Edition")),
        ModelInfo("Prius", (1997..2026).map { it.toString() }, listOf("Base Eco", "Premium Luxury", "Plug-in Hybrid"))
    ),
    "Nissan" to listOf(
        ModelInfo("Versa", (2006..2026).map { it.toString() }, listOf("Sense MT", "Advance CVT", "Exclusive Premium", "SR Sport")),
        ModelInfo("Sentra", (1990..2026).map { it.toString() }, listOf("Sense MT", "Advance CVT", "SR Sport", "Exclusive Turbo")),
        ModelInfo("March", (1990..2026).map { it.toString() }, listOf("Sense MT", "Advance Manual", "Exclusive Hatch", "Active")),
        ModelInfo("Kicks", (2016..2026).map { it.toString() }, listOf("Sense MT", "Advance CVT", "Exclusive Premium", "e-POWER Electric")),
        ModelInfo("Frontier", (1990..2026).map { it.toString() }, listOf("XE Manual", "LE Automatic", "PRO-4X Offroad", "Platinum"))
    ),
    "Chevrolet" to listOf(
        ModelInfo("Aveo", (2002..2026).map { it.toString() }, listOf("LS Manual", "LT Hatchback", "LTZ Sedan Automatic")),
        ModelInfo("Onix", (2012..2026).map { it.toString() }, listOf("LS Manual", "LT Turbo", "Premier Sport Black")),
        ModelInfo("Tracker", (1998..2026).map { it.toString() }, listOf("LS Turbo MT", "LT Turbo AT", "Premier Luxury")),
        ModelInfo("Captiva", (2006..2026).map { it.toString() }, listOf("LT 5 Pasajeros", "LT 7 Pasajeros Premium", "Premier High")),
        ModelInfo("Suburban", (1990..2026).map { it.toString() }, listOf("LT Luxury", "RST Sport Edition", "High Country SUV"))
    ),
    "Honda" to listOf(
        ModelInfo("Civic", (1990..2026).map { it.toString() }, listOf("i-Style", "Sport Turbo", "Touring Premium", "Type-R")),
        ModelInfo("CR-V", (1995..2026).map { it.toString() }, listOf("Turbo Plus", "Touring AWD", "EX-L Modern", "Hybrid Sport")),
        ModelInfo("City", (1996..2026).map { it.toString() }, listOf("LX Edition", "Sport MT", "Prime CVT", "Touring Tech")),
        ModelInfo("Pilot", (2002..2026).map { it.toString() }, listOf("Sport AWD", "Touring", "Elite Luxury", "TrailSport Offroad"))
    ),
    "Volkswagen" to listOf(
        ModelInfo("Jetta", (1990..2026).map { it.toString() }, listOf("Trendline Manual", "Comfortline Tiptronic", "Sportline Turbo", "GLI Performance")),
        ModelInfo("Golf", (1990..2026).map { it.toString() }, listOf("Trendline", "Comfortline DSG", "Highline Edition", "GTI Hot-Hatch", "Golf R")),
        ModelInfo("Tiguan", (2007..2026).map { it.toString() }, listOf("Trendline Plus 5-P", "Comfortline 7-P", "R-Line Sport", "SEL Premium")),
        ModelInfo("Polo", (1990..2026).map { it.toString() }, listOf("Trendline MT", "Comfortline AT", "Highline Edition", "GTI Turbo"))
    ),
    "Ford" to listOf(
        ModelInfo("Focus", (1998..2026).map { it.toString() }, listOf("SE Hatch", "SEL Sedan", "Titanium Luxury", "ST Turbo", "RS AWD")),
        ModelInfo("Mustang", (1990..2026).map { it.toString() }, listOf("EcoBoost Coupe", "GT V8 Fastback", "Mach 1", "Shelby GT500")),
        ModelInfo("Explorer", (1990..2026).map { it.toString() }, listOf("XLT Family", "Limited AWD", "ST High-Performance", "Platinum Luxury")),
        ModelInfo("Bronco", (1990..2026).map { it.toString() }, listOf("Outer Banks", "Badlands Offroad", "Wildtrak Extreme", "Raptor Edition"))
    ),
    "Mazda" to listOf(
        ModelInfo("Mazda2", (2002..2026).map { it.toString() }, listOf("i Sport", "i Grand Touring", "Carbon Edition")),
        ModelInfo("Mazda3", (2003..2026).map { it.toString() }, listOf("i Sport Sedan", "i Grand Touring Hatch", "Signature Turbo AWD")),
        ModelInfo("CX-5", (2012..2026).map { it.toString() }, listOf("i Sport", "i Grand Touring", "Signature Turbo")),
        ModelInfo("CX-30", (2019..2026).map { it.toString() }, listOf("i Sport", "i Grand Touring", "Signature Turbo"))
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassDropdown(
    label: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, color = MaterialTheme.colorScheme.onBackground.copy(0.6f)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(0.15f),
                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                focusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(0.04f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(0.04f),
            ),
            shape = RoundedCornerShape(16.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(12.dp))
        ) {
            options.forEach { selectionOption ->
                DropdownMenuItem(
                    text = { Text(selectionOption, color = MaterialTheme.colorScheme.onSurface) },
                    onClick = {
                        onOptionSelected(selectionOption)
                        expanded = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )
            }
        }
    }
}

@Composable
fun VehicleSelectorScreen(modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    // Load initial persisted values of vehicle
    val savedVehicle = remember { PreferenceManager.getVehicle(context) }

    var selectedBrand by remember { mutableStateOf(savedVehicle.brand) }
    
    // Ensure standard fallbacks if saved values are outdated/incorrect
    val modelsForBrand = carCatalog[selectedBrand] ?: carCatalog.values.first()
    var selectedModel by remember { mutableStateOf(savedVehicle.model) }
    
    // Auto-correct model if it doesn't belong to current brand
    if (modelsForBrand.none { it.name == selectedModel }) {
        selectedModel = modelsForBrand.first().name
    }

    val modelInfo = modelsForBrand.find { it.name == selectedModel } ?: modelsForBrand.first()
    
    var selectedYear by remember { mutableStateOf(savedVehicle.year) }
    if (!modelInfo.years.contains(selectedYear)) {
        selectedYear = modelInfo.years.first()
    }

    var selectedVersion by remember { mutableStateOf(savedVehicle.version) }
    if (!modelInfo.versions.contains(selectedVersion)) {
        selectedVersion = modelInfo.versions.first()
    }

    // Guard cascade initialization to prevent overriding stored configs on first boot
    var isInitialized by remember { mutableStateOf(false) }

    // Cascade effect for selection dependencies
    LaunchedEffect(selectedBrand) {
        if (isInitialized) {
            val newModels = carCatalog[selectedBrand] ?: carCatalog.values.first()
            selectedModel = newModels.first().name
        }
    }

    LaunchedEffect(selectedModel) {
        if (isInitialized) {
            val currentModels = carCatalog[selectedBrand] ?: carCatalog.values.first()
            val currentInfo = currentModels.find { it.name == selectedModel } ?: currentModels.first()
            selectedYear = currentInfo.years.first()
            selectedVersion = currentInfo.versions.first()
        } else {
            isInitialized = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Tu Vehículo",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Configuración del catálogo de tu auto basada en filtros jerárquicos.",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
        
        // 1. Marca Card Container (Liquid Glass visual)
        // With the save button placed directly underneath the model selection controls as requested
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.onBackground.copy(0.04f), RoundedCornerShape(24.dp))
                .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "CONEXIÓN E IDENTIFICACIÓN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF60A5FA),
                    letterSpacing = 1.sp
                )
                
                GlassDropdown(
                    label = "Marca",
                    options = carCatalog.keys.toList(),
                    selectedOption = selectedBrand,
                    onOptionSelected = { selectedBrand = it }
                )
                
                GlassDropdown(
                    label = "Modelo",
                    options = modelsForBrand.map { it.name },
                    selectedOption = selectedModel,
                    onOptionSelected = { selectedModel = it }
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(Modifier.weight(1f)) {
                        GlassDropdown(
                            label = "Año",
                            options = modelInfo.years.reversed(),
                            selectedOption = selectedYear,
                            onOptionSelected = { selectedYear = it }
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        GlassDropdown(
                            label = "Tratamiento / Versión",
                            options = modelInfo.versions,
                            selectedOption = selectedVersion,
                            onOptionSelected = { selectedVersion = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Guardar cambios button placed directly inside the filter selectors panel
                Button(
                    onClick = { 
                        PreferenceManager.saveVehicle(
                            context = context,
                            brand = selectedBrand,
                            model = selectedModel,
                            year = selectedYear,
                            version = selectedVersion
                        )
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        Toast.makeText(context, "🚘 Vehículo actualizado como: $selectedBrand $selectedModel", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LiquidBlue),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(220.dp))
    }
}
