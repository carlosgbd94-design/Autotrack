package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.LiquidBlue
import com.example.ui.theme.LiquidPink

@Composable
fun MaintenanceScreen(modifier: Modifier = Modifier) {
    var mileage by remember { mutableStateOf("12,430") }
    
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp), // Safe scrolling end padding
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
                "Alertas y registro predictivo basado en IA.",
                color = MaterialTheme.colorScheme.onBackground.copy(0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            // Update mileage section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(0.04f))
                    .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(0.12f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Text("Kilometraje Actual", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.5f), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$mileage km", fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                        Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = LiquidBlue)) {
                            Text("Actualizar")
                        }
                    }
                }
            }
        }

        item {
            Text("PRÓXIMOS SERVICIOS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(0.4f), letterSpacing = 1.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            
            MaintenanceAlertCard(
                title = "Cambio de Aceite",
                description = "Recomendado en 570 km. Basado en tu conducción en ciudad.",
                icon = Icons.Default.Opacity,
                iconTint = Color(0xFFF59E0B),
                isUrgent = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            MaintenanceAlertCard(
                title = "Rotación de Neumáticos",
                description = "Revisión programada en 2,500 km.",
                icon = Icons.Default.TireRepair,
                iconTint = Color(0xFF3B82F6),
                isUrgent = false
            )
            Spacer(modifier = Modifier.height(12.dp))
            MaintenanceAlertCard(
                title = "Frenos delanteros",
                description = "Desgaste detectado en 15%. Revisar en 5,000 km.",
                icon = Icons.Default.NotificationsActive,
                iconTint = LiquidPink,
                isUrgent = false
            )
        }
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
