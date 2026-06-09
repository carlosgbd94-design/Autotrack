package com.example.ui.screens

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import android.net.Uri
import android.content.Intent
import android.app.Activity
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.ui.theme.bouncyClick
import com.example.data.PreferenceManager

data class Trip(
    val id: String,
    val origin: String,
    val destination: String,
    val date: String,
    val time: String,
    val distanceKm: Double,
    val durationMin: Int,
    val fuelSavedLiters: Double,
    val isWorkOrHomeDetect: String? = null
)

@Composable
fun DashboardScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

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
    }

    // Reload when screen gains focus or is loaded, and auto-request permissions cleanly in the background
    LaunchedEffect(Unit) {
        activeVehicle.value = PreferenceManager.getVehicle(context)
        
        val permissionsToRequest = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()

        val anyMissing = !hasLocation || !hasCamera || 
                         (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotification)
        if (anyMissing) {
            multiplePermissionsLauncher.launch(permissionsToRequest)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp),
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
                
                // BT Connected Badge
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .background(MaterialTheme.colorScheme.onBackground.copy(0.05f), RoundedCornerShape(50))
                        .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("BT", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(6.dp).background(Color(0xFF4ADE80), CircleShape))
                        Text(
                            text = "${activeVehicle.value.brand.uppercase()}_SYS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // BT Connection Simulation Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(0.04f))
                    .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(24.dp))
                    .bouncyClick {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        // Trigger actual system notification
                        triggerBluetoothConnectionNotification(
                            context = context,
                            vehicleName = "${activeVehicle.value.brand} ${activeVehicle.value.model}"
                        )
                        Toast.makeText(context, "🔗 Conexión de auto simulada con éxito", Toast.LENGTH_SHORT).show()
                    }
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFF3B82F6).copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = "Bluetooth",
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simulador Bluetooth de Vehículo",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Toca para simular la conexión BT y recibir la notificación de viaje.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(0.6f)
                        )
                    }
                }
            }
        }

        // Active Diagnostics - Liquid Glass Card
        item {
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
                        Text("842.1", fontSize = 60.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onBackground, letterSpacing = (-2).sp)
                        Text("KM", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground.copy(0.5f), modifier = Modifier.padding(bottom = 12.dp, start = 4.dp))
                    }
                    Text("RECORRIDO MENSUAL • CIUDAD DE MÉXICO", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f), letterSpacing = 0.5.sp)
                }
            }
        }



        // --- NEW AUTODETECTION OF LOCATIONS SECTION ---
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
                            "📍 AUTODETECCIÓN DE LOCACIONES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                            letterSpacing = 1.sp
                        )
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF10B981).copy(0.15f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("ACTIVO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
                        }
                    }
                    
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

        // --- NEW TRIP HISTORY SECTION ---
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

        val savedTrips = listOf(
            Trip("1", "Trabajo (Torre Reforma)", "Casa (Insurgentes Sur)", "Hoy", "18:15", 12.8, 35, 0.45, "Casa"),
            Trip("2", "Casa (Insurgentes Sur)", "Trabajo (Torre Reforma)", "Hoy", "08:12", 12.4, 42, 0.42, "Trabajo"),
            Trip("3", "Centro Comercial Polanco", "Casa (Insurgentes Sur)", "Ayer", "20:30", 5.2, 18, 0.15, "Casa"),
            Trip("4", "Trabajo (Torre Reforma)", "Centro Comercial Polanco", "Ayer", "14:10", 4.8, 12, 0.12),
            Trip("5", "Casa (Insurgentes Sur)", "Gimnasio Roma", "06 Jun 2026", "07:15", 3.2, 10, 0.08),
            Trip("6", "Gimnasio Roma", "Trabajo (Torre Reforma)", "06 Jun 2026", "08:30", 4.5, 15, 0.11, "Trabajo"),
            Trip("7", "Casa (Insurgentes Sur)", "Supermercado Del Valle", "05 Jun 2026", "17:45", 2.1, 8, 0.04),
            Trip("8", "Supermercado Del Valle", "Casa (Insurgentes Sur)", "05 Jun 2026", "18:30", 2.0, 9, 0.05, "Casa")
        )

        val filteredTrips = if (searchQuery.isBlank()) {
            savedTrips
        } else {
            savedTrips.filter { trip ->
                trip.origin.contains(searchQuery, ignoreCase = true) ||
                trip.destination.contains(searchQuery, ignoreCase = true) ||
                trip.date.contains(searchQuery, ignoreCase = true) ||
                (trip.isWorkOrHomeDetect != null && trip.isWorkOrHomeDetect.contains(searchQuery, ignoreCase = true))
            }
        }

        if (filteredTrips.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No se encontraron viajes con la búsqueda.",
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

        // Two Grid Cards
        item {
            Row(modifier = Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                
                // Parking Card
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
                            Text("Polanco, CDMX", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                            Text("Nivel E3, Cajón 45", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f), modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }

                // Alert Card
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
                            Text("Servicio próximo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                            Text("Afinación en 120km", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.6f), modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(40.dp)) }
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

// Full notification implementation for connected car BT simulation! Actionable trip query.
private fun triggerBluetoothConnectionNotification(context: Context, vehicleName: String) {
    val channelId = "drivesync_bt_channel"
    val notificationId = 1010
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            channelId,
            "Conexión de Auto Inteligente",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notificaciones automáticas al conectar por Bluetooth del auto"
            enableLights(true)
            lightColor = android.graphics.Color.BLUE
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(channel)
    }

    val notificationBuilder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
        .setContentTitle("🚗 Viaje Detectado")
        .setContentText("🚘 ¿Deseas iniciar el monitoreo inteligente de tu ruta?")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setStyle(
            NotificationCompat.BigTextStyle()
                .bigText("Se detectó conexión Bluetooth con $vehicleName. ¿Deseas iniciar la telemetría inteligente para registrar tu consumo y ruta del viaje?")
        )
        // Action buttons
        .addAction(android.R.drawable.ic_menu_compass, "Sí, Monitorear", null)
        .addAction(android.R.drawable.ic_menu_close_clear_cancel, "No, Gracias", null)

    notificationManager.notify(notificationId, notificationBuilder.build())
}
