package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.theme.LiquidDarkBg
import com.example.ui.theme.LiquidGreen

@Composable
fun ParkingScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Estacionamiento",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Ubicación actual y notas.",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        GlassCard(modifier = Modifier.fillMaxWidth().height(250.dp)) {
             Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  // A placeholder for the map view
                  Text("Map View Placeholder\n(Lat: 19.4326, Lon: -99.1332)", color = MaterialTheme.colorScheme.onBackground.copy(0.5f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
             }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = { /*TODO*/ },
                modifier = Modifier.weight(1f).height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onBackground.copy(0.08f))
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = "Foto", tint = MaterialTheme.colorScheme.onBackground)
            }
            Button(
                onClick = { /*TODO*/ },
                modifier = Modifier.weight(1f).height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onBackground.copy(0.08f))
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Voz", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { /*TODO*/ },
            modifier = Modifier.fillMaxWidth().height(60.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LiquidGreen)
        ) {
            Icon(Icons.Default.LocalParking, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Navegar al Vehículo", fontWeight = FontWeight.Bold)
        }
    }
}
