package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDatabase
import com.example.data.Expense
import com.example.data.PreferenceManager
import com.example.ui.theme.LiquidBlue
import com.example.ui.theme.LiquidPink
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun MaintenanceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { AppDatabase.getRepository(context) }
    
    val expenses by repository.allExpenses.collectAsState(initial = emptyList())
    val refuelLogs = expenses.filter { it.type == "Fuel" }
    
    var mileageValue by remember { mutableStateOf(PreferenceManager.getMileage(context)) }
    var selectedTab by remember { mutableStateOf(0) } // 0: Refuels, 1: Maintenance
    
    // Date & Alert States
    var oilChangeTimestamp by remember { mutableStateOf(PreferenceManager.getOilChangeDate(context)) }
    
    // Logging Dialog States
    var showRefuelDialog by remember { mutableStateOf(false) }
    var fuelLiters by remember { mutableStateOf("") }
    var fuelCost by remember { mutableStateOf("") }
    var fuelType by remember { mutableStateOf("Magna") } // Magna / Premium
    
    var showMileageDialog by remember { mutableStateOf(false) }
    var newMileageText by remember { mutableStateOf(mileageValue.toString()) }
    
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 220.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Mantenimiento",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Registros manuales de combustible y predicción inteligente de alertas.",
                color = MaterialTheme.colorScheme.onBackground.copy(0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
 
        // Mileage & Fast Stats
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(0.04f))
                    .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Text("KILOMETRAJE ACTUAL", fontSize = 10.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.5f), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.getDefault(), "%,d km", mileageValue),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Button(
                            onClick = {
                                newMileageText = mileageValue.toString()
                                showMileageDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LiquidBlue),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Actualizar")
                        }
                    }
                }
            }
        }
        
        // Tab Selector (Magical Glass Style)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(MaterialTheme.colorScheme.onBackground.copy(0.04f), RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.08f), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Cargas Gasolina", "Alertas").forEachIndexed { index, title ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedTab == index) MaterialTheme.colorScheme.onBackground.copy(0.08f) else Color.Transparent)
                            .clickable { selectedTab = index }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == index) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(0.6f)
                        )
                    }
                }
            }
        }
        
        if (selectedTab == 0) {
            // Chart Section
            item {
                Text(
                    text = "GRÁFICA DE CONSUMO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(0.4f),
                    letterSpacing = 1.sp
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.onBackground.copy(0.04f))
                        .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    if (refuelLogs.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Registra cargas de gasolina para pintar el gráfico.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.5f))
                        }
                    } else {
                        val points = refuelLogs.take(6).map { it.amount / (if (it.category.toFloatOrNull() ?: 1f <= 0f) 1f else it.category.toFloatOrNull() ?: 1f) }
                        
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val width = size.width
                            val height = size.height
                            
                            val maxVal = (points.maxOrNull() ?: 10f).coerceAtLeast(10f)
                            val minVal = (points.minOrNull() ?: 0f).coerceAtMost(maxVal - 1f)
                            
                            val path = Path()
                            val fillPath = Path()
                            
                            points.forEachIndexed { i, valPoint ->
                                val x = if (points.size > 1) (width / (points.size - 1)) * i else width / 2
                                val normalizedVal = (valPoint - minVal) / (maxVal - minVal)
                                val y = height - (normalizedVal * height)
                                
                                if (i == 0) {
                                    path.moveTo(x, y)
                                    fillPath.moveTo(x, height)
                                    fillPath.lineTo(x, y)
                                } else {
                                    path.lineTo(x, y)
                                    fillPath.lineTo(x, y)
                                }
                                
                                if (i == points.size - 1) {
                                    fillPath.lineTo(x, height)
                                    fillPath.close()
                                }
                            }
                            
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF3B82F6).copy(alpha = 0.2f), Color.Transparent)
                                )
                            )
                            
                            drawPath(
                                path = path,
                                color = Color(0xFF60A5FA),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }
                }
            }
            
            // Header for Manual Log
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HISTORIAL DE CARGAS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(0.4f),
                        letterSpacing = 1.sp
                    )
                    
                    TextButton(onClick = { showRefuelDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Añadir Carga", fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            if (refuelLogs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No hay registros de combustible aún.", color = MaterialTheme.colorScheme.onBackground.copy(0.5f))
                    }
                }
            } else {
                items(refuelLogs) { refuel ->
                    val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(refuel.timestamp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.onBackground.copy(0.04f))
                            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.1f), RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color(0xFF10B981).copy(0.15f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = Color(0xFF34D399))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${refuel.subtype} • $dateStr", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                Text("${refuel.category} Litros • Costo/L: $${String.format(Locale.US, "%.2f", refuel.amount / (refuel.category.toFloatOrNull() ?: 1f))}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f))
                            }
                            Text(
                                text = "$${refuel.amount}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
            
        } else {
            // Maintenance Alerts Tab
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PRÓXIMOS SERVICIOS CALCULADOS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(0.4f), letterSpacing = 1.sp)
                    
                    // Button to set date
                    TextButton(onClick = {
                        val calendar = Calendar.getInstance()
                        if (oilChangeTimestamp > 0L) {
                            calendar.timeInMillis = oilChangeTimestamp
                        }
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                val selectedCal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, year)
                                    set(Calendar.MONTH, month)
                                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                }
                                val newTimestamp = selectedCal.timeInMillis
                                PreferenceManager.saveOilChangeDate(context, newTimestamp)
                                oilChangeTimestamp = newTimestamp
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (oilChangeTimestamp > 0L) "Cambiar Fecha" else "Configurar Cambio Aceite", fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            if (oilChangeTimestamp == 0L) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.08f))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Opacity, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(32.dp))
                            Text("Alertas Desactivadas", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                "Ingresa la fecha de tu último cambio de aceite para que nuestro algoritmo inteligente calcule los próximos servicios preventivos.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(0.6f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Calculate elapsed days
                val daysElapsed = ((System.currentTimeMillis() - oilChangeTimestamp) / (1000 * 60 * 60 * 24)).coerceAtLeast(0)
                
                // Oil change alert logic (180 days interval)
                val oilChangeLimit = 180
                val oilChangeRemaining = oilChangeLimit - daysElapsed
                val oilChangeUrgent = oilChangeRemaining <= 15
                val oilChangeDesc = if (oilChangeRemaining > 0) {
                    "Recomendado en aproximadamente $oilChangeRemaining días (basado en algoritmo de tiempo y desgaste promedio)."
                } else {
                    "⚠️ Vencido hace ${-oilChangeRemaining} días. Requiere mantenimiento inmediato."
                }
                
                // Tire rotation alert logic (180 days interval)
                val tireLimit = 180
                val tireRemaining = tireLimit - daysElapsed
                val tireUrgent = tireRemaining <= 15
                val tireDesc = if (tireRemaining > 0) {
                    "Revisión y rotación recomendada en $tireRemaining días."
                } else {
                    "⚠️ Vencido hace ${-tireRemaining} días. Rotar a la brevedad."
                }
                
                // Brakes check alert logic (365 days interval)
                val brakesLimit = 365
                val brakesRemaining = brakesLimit - daysElapsed
                val brakesUrgent = brakesRemaining <= 30
                val brakesDesc = if (brakesRemaining > 0) {
                    "Inspección preventiva recomendada en $brakesRemaining días."
                } else {
                    "⚠️ Inspección vencida hace ${-brakesRemaining} días. Verificar desgaste."
                }
                
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MaintenanceAlertCard(
                            title = "Cambio de Aceite",
                            description = oilChangeDesc,
                            icon = Icons.Default.Opacity,
                            iconTint = if (oilChangeUrgent) Color(0xFFEF4444) else Color(0xFFF59E0B),
                            isUrgent = oilChangeUrgent
                        )
                        
                        MaintenanceAlertCard(
                            title = "Rotación de Neumáticos",
                            description = tireDesc,
                            icon = Icons.Default.TireRepair,
                            iconTint = if (tireUrgent) Color(0xFFEF4444) else Color(0xFF3B82F6),
                            isUrgent = tireUrgent
                        )
                        
                        MaintenanceAlertCard(
                            title = "Frenos delanteros",
                            description = brakesDesc,
                            icon = Icons.Default.NotificationsActive,
                            iconTint = if (brakesUrgent) Color(0xFFEF4444) else LiquidPink,
                            isUrgent = brakesUrgent
                        )
                    }
                }
            }
        }
    }
    
    // Add Refuel Log Dialog
    if (showRefuelDialog) {
        AlertDialog(
            onDismissRequest = { showRefuelDialog = false },
            title = { Text("Registrar Carga de Combustible", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = fuelLiters,
                        onValueChange = { fuelLiters = it },
                        label = { Text("Litros") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    OutlinedTextField(
                        value = fuelCost,
                        onValueChange = { fuelCost = it },
                        label = { Text("Costo Total ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Magna", "Premium").forEach { type ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (fuelType == type) Color(0xFF3B82F6).copy(0.15f) else MaterialTheme.colorScheme.onBackground.copy(0.04f))
                                    .border(1.dp, if (fuelType == type) Color(0xFF3B82F6) else MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(8.dp))
                                    .clickable { fuelType = type },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(type, fontWeight = FontWeight.Bold, color = if (fuelType == type) Color(0xFF3B82F6) else MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val litersVal = fuelLiters.toFloatOrNull() ?: 0f
                        val costVal = fuelCost.toFloatOrNull() ?: 0f
                        if (litersVal > 0f && costVal > 0f) {
                            scope.launch {
                                repository.insertExpense(
                                    Expense(
                                        type = "Fuel",
                                        subtype = fuelType,
                                        amount = costVal,
                                        category = litersVal.toString() // Use category string to persist liters
                                    )
                                )
                                showRefuelDialog = false
                                fuelLiters = ""
                                fuelCost = ""
                            }
                        }
                    }
                ) {
                    Text("Registrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRefuelDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
    
    // Update Mileage Dialog
    if (showMileageDialog) {
        AlertDialog(
            onDismissRequest = { showMileageDialog = false },
            title = { Text("Actualizar Kilometraje", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newMileageText,
                    onValueChange = { newMileageText = it },
                    label = { Text("Kilometraje en KM") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val valInt = newMileageText.replace(",", "").replace(" ", "").toIntOrNull() ?: mileageValue
                        PreferenceManager.saveMileage(context, valInt)
                        mileageValue = valInt
                        showMileageDialog = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMileageDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun MaintenanceAlertCard(title: String, description: String, icon: ImageVector, iconTint: Color, isUrgent: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
            .border(1.dp, if(isUrgent) iconTint.copy(0.3f) else MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier.size(48.dp).background(iconTint.copy(0.2f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f), modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
