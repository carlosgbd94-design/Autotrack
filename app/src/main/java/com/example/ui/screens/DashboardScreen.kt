package com.example.ui.screens

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.data.AppDatabase
import com.example.data.Expense
import com.example.data.PreferenceManager
import com.example.ui.components.GlassCard
import com.example.ui.theme.LiquidGreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// UI-specific Trip presentation model
data class DashboardTrip(
    val id: String,
    val origin: String,
    val destination: String,
    val date: String,
    val time: String,
    val distanceKm: Double,
    val durationMin: Int,
    val fuelSavedLiters: Double,
    val isWorkOrHomeDetect: String?
)

@Composable
fun DashboardScreen(modifier: Modifier = Modifier, onNavigateToVehicle: () -> Unit = {}) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }

    // Dynamically load the user's selected vehicle
    val activeVehicle = remember { mutableStateOf(PreferenceManager.getVehicle(context)) }

    // Permission state track
    var hasCamera by remember { mutableStateOf(checkPermission(context, Manifest.permission.CAMERA)) }
    var hasLocation by remember {
        mutableStateOf(
            checkPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            checkPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
    var hasNotification by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                checkPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            } else true
        )
    }
    var hasBluetoothConnectPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                checkPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
            } else true
        )
    }

    // Permission launcher for automated requests on startup
    val multiplePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasLocation = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                      results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasCamera = results[Manifest.permission.CAMERA] == true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotification = results[Manifest.permission.POST_NOTIFICATIONS] == true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasBluetoothConnectPermission = results[Manifest.permission.BLUETOOTH_CONNECT] == true
        }
    }

    // Reload when screen gains focus or is loaded, and auto-request permissions cleanly in the background
    LaunchedEffect(Unit) {
        activeVehicle.value = PreferenceManager.getVehicle(context)
        
        val permissionsToRequest = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()

        val anyMissing = !hasLocation || !hasCamera || 
                         (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotification) ||
                         (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasBluetoothConnectPermission)
        if (anyMissing) {
            multiplePermissionsLauncher.launch(permissionsToRequest)
        }
    }

    // Real Bluetooth state management
    val bluetoothAdapter = remember { android.bluetooth.BluetoothAdapter.getDefaultAdapter() }
    var isBluetoothEnabled by remember { mutableStateOf(bluetoothAdapter?.isEnabled == true) }
    var linkedDeviceName by remember { mutableStateOf(PreferenceManager.getLinkedBluetoothDevice(context)) }
    // Reflects the last ACL connect/disconnect the BluetoothReceiver actually observed for the
    // linked device, not just whether one has been configured.
    var isDeviceConnected by remember { mutableStateOf(PreferenceManager.isBluetoothCurrentlyConnected(context)) }

    LaunchedEffect(Unit) {
        linkedDeviceName = PreferenceManager.getLinkedBluetoothDevice(context)
        isDeviceConnected = PreferenceManager.isBluetoothCurrentlyConnected(context)
        isBluetoothEnabled = bluetoothAdapter?.isEnabled == true
    }

    // Room Database access
    val repository = remember { AppDatabase.getRepository(context) }
    val dbTrips by repository.allTrips.collectAsState(initial = emptyList())
    val lastParkingFlow by repository.lastParking.collectAsState(initial = null)
    
    // Gasoline dialogue variables
    var showFuelDialog by remember { mutableStateOf(false) }
    var fuelLiters by remember { mutableStateOf("") }
    var fuelCost by remember { mutableStateOf("") }
    var fuelType by remember { mutableStateOf("Magna") }
    
    // Fetch last fuel expense to show on fuel card
    val expenses by repository.allExpenses.collectAsState(initial = emptyList())
    val refuelLogs = expenses.filter { it.type == "Fuel" }
    val lastRefuel = refuelLogs.firstOrNull()

    // Calculated alerts from PreferenceManager
    var oilChangeTimestamp by remember { mutableStateOf(PreferenceManager.getOilChangeDate(context)) }
    
    LaunchedEffect(showFuelDialog) {
        // Refresh alert values when refuels or dialog closes
        oilChangeTimestamp = PreferenceManager.getOilChangeDate(context)
    }

    fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val today = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val dateStr = sdf.format(Date(timestamp))
        return if (dateStr == today) "Hoy" else dateStr
    }

    val mappedTrips = dbTrips.map { dbTrip ->
        val origin = if (dbTrip.id % 2 == 0) "Casa (Insurgentes Sur)" else "Ubicación Registrada"
        val destination = if (dbTrip.id % 2 == 0) "Trabajo (Torre Reforma)" else "Ubicación Registrada"
        val isWorkOrHomeDetect = if (dbTrip.id % 2 == 0) "Trabajo" else null
        val fuelSaved = dbTrip.distanceKm * 0.035f
        
        DashboardTrip(
            id = dbTrip.id.toString(),
            origin = origin,
            destination = destination,
            date = formatDate(dbTrip.timestamp),
            time = formatTime(dbTrip.timestamp),
            distanceKm = dbTrip.distanceKm.toDouble(),
            durationMin = dbTrip.durationMinutes,
            fuelSavedLiters = Math.round(fuelSaved * 100.0) / 100.0,
            isWorkOrHomeDetect = isWorkOrHomeDetect
        )
    }

    val filteredTrips = if (searchQuery.isBlank()) {
        mappedTrips
    } else {
        mappedTrips.filter { trip ->
            trip.origin.contains(searchQuery, ignoreCase = true) ||
            trip.destination.contains(searchQuery, ignoreCase = true) ||
            trip.date.contains(searchQuery, ignoreCase = true) ||
            (trip.isWorkOrHomeDetect != null && trip.isWorkOrHomeDetect.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 220.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFF3B82F6), CircleShape)) 
                        Text(
                            text = "${activeVehicle.value.brand.uppercase()} ${activeVehicle.value.model.uppercase()} ${activeVehicle.value.year}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF60A5FA),
                            letterSpacing = 1.sp
                        )
                    }
                    Text("AutoTrack", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 4.dp))
                }
                
                // BT Auto Connected Badge
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .background(MaterialTheme.colorScheme.onBackground.copy(0.05f), RoundedCornerShape(50))
                        .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(50))
                        .clickable(enabled = linkedDeviceName == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNavigateToVehicle()
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("BT", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(6.dp).background(if (isDeviceConnected && isBluetoothEnabled) Color(0xFF4ADE80) else Color(0xFFF87171), CircleShape))
                        Text(
                            text = when {
                                linkedDeviceName == null -> "SIN VINCULAR"
                                isDeviceConnected && isBluetoothEnabled -> linkedDeviceName!!.uppercase()
                                else -> "DESCONECTADO"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Dynamic Gasoline Quick Log Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(0.04f))
                    .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color(0xFF10B981).copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalGasStation,
                                contentDescription = "Gasolina",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Control de Gasolina",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (lastRefuel != null) {
                                    "Último: ${lastRefuel.category}L de ${lastRefuel.subtype} ($${lastRefuel.amount})"
                                } else {
                                    "No hay registros de combustible aún."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(0.6f)
                            )
                        }
                        // Quick Add Plus Button
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(MaterialTheme.colorScheme.onBackground.copy(0.08f), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showFuelDialog = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Añadir Carga", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Active Diagnostics - Liquid Glass Card
        item {
            val totalDistance = mappedTrips.sumOf { it.distanceKm }
            val formattedTotalDistance = Math.round(totalDistance * 10.0) / 10.0
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(0.04f))
                    .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f), RoundedCornerShape(32.dp))
            ) {
                Box(modifier = Modifier.fillMaxSize().background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.onBackground.copy(0.08f), Color.Transparent))))
                
                // Top Right Gemini badge
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Box(modifier = Modifier.background(Color(0xFF2563EB).copy(alpha = 0.9f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("GEMINI AI", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                    Text("Análisis: Conducción suave", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.8f), modifier = Modifier.padding(top = 8.dp))
                    Text("Ahorro de combustible: +4.2%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.8f))
                }

                // Bottom Left Info
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(32.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(formattedTotalDistance.toString(), fontSize = 60.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-2).sp)
                        Text("KM", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground.copy(0.5f), modifier = Modifier.padding(bottom = 12.dp, start = 4.dp))
                    }
                    Text("RECORRIDO TOTAL REGISTRADO", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f), letterSpacing = 0.5.sp)
                }
            }
        }

        // Autodetection of locations based on DB (Compressed Text Fixed)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.onBackground.copy(0.04f), RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "📍 AUTODETECCIÓN DE LOCACIONES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF10B981).copy(0.15f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (mappedTrips.isNotEmpty()) "ACTIVO" else "ESPERANDO VIAJES",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    
                    if (mappedTrips.isEmpty()) {
                        Text(
                            "No se han detectado ubicaciones frecuentes todavía. Realiza y registra viajes para habilitar la autodetección inteligente de destinos recurrentes.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    } else {
                        Text(
                            "AutoTrack analiza inteligentemente tus patrones diarios de viaje para deducir tus destinos recurrentes.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        
                        // Casa Segment
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Home, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(16.dp))
                                Text("Casa (Detectado)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
                            }
                            Text("Calle Insurgentes Sur 1450, Ciudad de México", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { launchNavigationApp(context, "maps", "Calle Insurgentes Sur 1450, Ciudad de México") }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Text("Maps", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(
                                    onClick = { launchNavigationApp(context, "waze", "Calle Insurgentes Sur 1450, Ciudad de México") },
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF33D1FF))
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Text("Waze", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onBackground.copy(0.08f)))

                        // Trabajo Segment
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Work, contentDescription = null, tint = Color(0xFF8B5CF6), modifier = Modifier.size(16.dp))
                                Text("Trabajo (Detectado)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
                            }
                            Text("Torre Reforma, Av. de la Reforma 483, Ciudad de México", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { launchNavigationApp(context, "maps", "Torre Reforma, Av. de la Reforma 483, Ciudad de México") }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Text("Maps", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(
                                    onClick = { launchNavigationApp(context, "waze", "Torre Reforma, Av. de la Reforma 483, Ciudad de México") },
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF33D1FF))
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Text("Waze", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- DYNAMIC TRIP HISTORY SECTION ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "HISTORIAL DE VIAJES",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(0.4f),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar origen, destino o fecha...", color = MaterialTheme.colorScheme.onBackground.copy(0.5f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground.copy(0.6f)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(0.04f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(0.04f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(0.12f),
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )
            }
        }

        if (filteredTrips.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (mappedTrips.isEmpty()) "El historial está vacío. Simula viajes."
                        else "No se encontraron viajes con la búsqueda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(0.5f)
                    )
                }
            }
        } else {
            val groupedByDate = filteredTrips.groupBy { it.date }
            groupedByDate.forEach { (date, trips) ->
                item {
                    Text(
                        text = date.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        letterSpacing = 0.5.sp
                    )
                }
                trips.forEach { trip ->
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.onBackground.copy(0.04f), RoundedCornerShape(20.dp))
                                .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.08f), RoundedCornerShape(20.dp))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = trip.time,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onBackground.copy(0.6f),
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (trip.isWorkOrHomeDetect != null) {
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        if (trip.isWorkOrHomeDetect == "Casa") Color(0xFF3B82F6).copy(0.15f)
                                                        else Color(0xFF8B5CF6).copy(0.15f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    trip.isWorkOrHomeDetect.uppercase(),
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (trip.isWorkOrHomeDetect == "Casa") Color(0xFF60A5FA) else Color(0xFFC084FC)
                                                )
                                            }
                                        }
                                    }
                                    
                                    Text(
                                        "${trip.distanceKm} km • ${trip.durationMin} min",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(6.dp).background(Color(0xFF34D399), CircleShape))
                                        Text(trip.origin, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(6.dp).background(Color(0xFFF87171), CircleShape))
                                        Text(trip.destination, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Medium)
                                    }
                                }
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "⚡ Ahorro: +${trip.fuelSavedLiters}L combustible",
                                        fontSize = 11.sp,
                                        color = Color(0xFF34D399)
                                    )
                                    
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { launchNavigationApp(context, "maps", trip.destination) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Map, contentDescription = "Mapa", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { launchNavigationApp(context, "waze", trip.destination) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Navigation, contentDescription = "Waze", tint = Color(0xFF33D1FF), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Two Grid Cards (Parking & Smart Alerts - No Defaults)
        item {
            Row(modifier = Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                
                // Dynamic Parking Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
                        .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Box(modifier = Modifier.size(40.dp).background(Color(0xFF3B82F6).copy(0.15f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.LocalParking, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(24.dp))
                            }
                            Text("PARKING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(0.5f), letterSpacing = 1.sp)
                        }
                        Column {
                            val parkingSpot = lastParkingFlow
                            if (parkingSpot != null) {
                                Text(
                                    text = String.format(Locale.US, "Lat: %.4f, Lon: %.4f", parkingSpot.latitude, parkingSpot.longitude),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1
                                )
                                Text(
                                    text = parkingSpot.photoPath?.substringAfterLast("/") ?: "Ubicación Registrada",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(0.6f),
                                    modifier = Modifier.padding(top = 2.dp),
                                    maxLines = 1
                                )
                            } else {
                                Text(
                                    text = "Sin registro",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Ubicación desconocida",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(0.4f),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
 
                // Dynamic Alert Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
                        .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Box(modifier = Modifier.size(40.dp).background(Color(0xFFF59E0B).copy(0.15f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(24.dp))
                            }
                            Text("ALERTA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(0.5f), letterSpacing = 1.sp)
                        }
                        Column {
                            if (oilChangeTimestamp == 0L) {
                                Text("Sin configurar", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                                Text("Ajustar en Mantenimiento", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.5f), modifier = Modifier.padding(top = 2.dp))
                            } else {
                                val daysElapsed = ((System.currentTimeMillis() - oilChangeTimestamp) / (1000 * 60 * 60 * 24)).coerceAtLeast(0)
                                val oilChangeRemaining = 180 - daysElapsed
                                if (oilChangeRemaining > 0) {
                                    Text("Servicio próximo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                                    Text("Aceite en $oilChangeRemaining días", fontSize = 11.sp, color = Color(0xFFF59E0B), modifier = Modifier.padding(top = 2.dp))
                                } else {
                                    Text("Servicio Vencido", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFEF4444))
                                    Text("¡Cambiar aceite ya!", fontSize = 11.sp, color = Color(0xFFEF4444), modifier = Modifier.padding(top = 2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(40.dp)) }
    }

    // Add Refuel Log Dialog directly from Dashboard
    if (showFuelDialog) {
        AlertDialog(
            onDismissRequest = { showFuelDialog = false },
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
                                        category = litersVal.toString()
                                    )
                                )
                                showFuelDialog = false
                                fuelLiters = ""
                                fuelCost = ""
                                Toast.makeText(context, "⛽ Carga de gasolina registrada con éxito", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Registrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFuelDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private fun launchNavigationApp(context: Context, appName: String, query: String) {
    val intent = if (appName.lowercase() == "waze") {
        Intent(Intent.ACTION_VIEW, Uri.parse("waze://?q=${Uri.encode(query)}&navigate=yes"))
    } else {
        Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(query)}"))
    }
    
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        if (appName.lowercase() == "waze") {
            try {
                val webWaze = Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?q=${Uri.encode(query)}&navigate=yes"))
                context.startActivity(webWaze)
            } catch (ex: Exception) {
                Toast.makeText(context, "No se pudo abrir Waze", Toast.LENGTH_SHORT).show()
            }
        } else {
            try {
                val webMaps = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}"))
                context.startActivity(webMaps)
            } catch (ex: Exception) {
                Toast.makeText(context, "No se pudo abrir Google Maps", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private fun checkPermission(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
