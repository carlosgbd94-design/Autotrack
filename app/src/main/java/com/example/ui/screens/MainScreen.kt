package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.bouncyClick
import com.example.ui.theme.glassFrozen
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

import android.provider.Settings
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val haptic = LocalHapticFeedback.current


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ------------------ NEW PREMIUM COCKPIT BACKGROUND ------------------
        // Sophisticated luxury dashboard: matte backdrop with extremely fine blueprint geometric guidelines
        Column(modifier = Modifier.fillMaxSize()) {
            repeat(12) { rowIndex ->
                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    repeat(6) { colIndex ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.5.dp, MaterialTheme.colorScheme.onBackground.copy(0.015f))
                        )
                    }
                }
            }
        }
        
        // Soft metallic radial sweep at the center-top to simulate high-end instrument panels
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(MaterialTheme.colorScheme.onBackground.copy(0.02f), Color.Transparent)
                    )
                )
        )

        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // Main Content Area
            NavHost(
                navController = navController,
                startDestination = "dashboard",
                modifier = Modifier.fillMaxSize()
            ) {
                composable("dashboard") {
                    DashboardScreen(onNavigateToVehicle = {
                        navController.navigate("vehicle") {
                            launchSingleTop = true
                        }
                    })
                }
                composable("drive") { MediaMapStubScreen() }
                composable("vehicle") { VehicleSelectorScreen() }
                composable("service") { MaintenanceScreen() }
                composable("info") { InfoScreen() }
            }

            // Floating Player & Dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                    
                    // ------------------ iOS 26 MUSIC CONTROLLER ------------------
                    // Highly polished glass translucent media player layout
                    val context = LocalContext.current
                    val trackTitle by com.example.data.MediaStateHolder.trackTitle.collectAsState()
                    val artist by com.example.data.MediaStateHolder.artist.collectAsState()
                    val isPlaying by com.example.data.MediaStateHolder.isPlaying.collectAsState()
                    val musicSource by com.example.data.MediaStateHolder.sourceApp.collectAsState()
                    
                    var playbackProgress by remember { mutableStateOf(0.42f) }
                    val animatedProgress by animateFloatAsState(targetValue = playbackProgress, label = "seek")
                    var isPlayerMinimized by remember { mutableStateOf(true) }

                    fun launchMusicApp(ctx: android.content.Context, source: String) {
                        val packageName = if (source == "SPOTIFY") {
                            "com.spotify.music"
                        } else {
                            "com.google.android.apps.youtube.music"
                        }
                        val intent = ctx.packageManager.getLaunchIntentForPackage(packageName)
                        if (intent != null) {
                            ctx.startActivity(intent)
                        } else {
                            try {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
                            } catch (e: Exception) {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
                            }
                        }
                    }

                    // Check if Notification Listener is enabled
                    fun isNotificationServiceEnabled(ctx: android.content.Context): Boolean {
                        val pkgName = ctx.packageName
                        val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners")
                        if (flat != null && flat.isNotEmpty()) {
                            val names = flat.split(":")
                            for (name in names) {
                                val cn = android.content.ComponentName.unflattenFromString(name)
                                if (cn != null && cn.packageName == pkgName) {
                                    return true
                                }
                            }
                        }
                        return false
                    }

                    val isPermissionGranted = remember { mutableStateOf(isNotificationServiceEnabled(context)) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f), RoundedCornerShape(26.dp))
                            .glassFrozen(
                                tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                noiseIntensity = 0.15f
                            )
                            .animateContentSize()
                            .padding(horizontal = 16.dp, vertical = if (isPlayerMinimized) 12.dp else 16.dp)
                    ) {
                        if (isPlayerMinimized) {
                            // --- MINIMIZED COMPACT PLAYER ---
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClick { 
                                        isPlayerMinimized = false 
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Artwork Thumbnail Mini
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            Brush.sweepGradient(
                                                listOf(Color(0xFFE9D5FF), Color(0xFFA5B4FC), Color(0xFFE9D5FF))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (musicSource == "SPOTIFY") "💚" else "⚡", fontSize = 16.sp)
                                }
                                
                                // Track mini titles
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            if (!isNotificationServiceEnabled(context)) {
                                                context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                                                Toast.makeText(context, "Por favor activa el permiso de notificaciones para AutoTrack", Toast.LENGTH_LONG).show()
                                            } else {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                launchMusicApp(context, musicSource)
                                            }
                                        }
                                ) {
                                    Text(
                                        text = trackTitle,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (artist.isNotEmpty()) "$artist • $musicSource" else musicSource,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(0.6f),
                                        maxLines = 1
                                    )
                                }

                                // Open / Launch Music App Button
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        launchMusicApp(context, musicSource)
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = "Abrir Reproductor",
                                        tint = if (musicSource == "SPOTIFY") Color(0xFF1DB954) else if (musicSource == "YOUTUBE MUSIC") Color(0xFFFF0000) else MaterialTheme.colorScheme.onBackground.copy(0.4f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Quick Play / Pause Button
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (isPlaying) {
                                            com.example.data.MediaStateHolder.pause()
                                        } else {
                                            com.example.data.MediaStateHolder.play()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Reproducir/Pausar",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Expand Chevron Button
                                IconButton(
                                    onClick = {
                                        isPlayerMinimized = false
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Expandir reproductor",
                                        tint = MaterialTheme.colorScheme.onBackground.copy(0.6f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            // --- EXPANDED FULL PLAYER ---
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Top Row: Artwork + Track Details + Minimize Chevron
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Album Artwork Capsule (Glossy iOS 26 lockscreen style)
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.sweepGradient(
                                                    listOf(Color(0xFFE9D5FF), Color(0xFFA5B4FC), Color(0xFFE9D5FF))
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(if (musicSource == "SPOTIFY") "💚" else "⚡", fontSize = 22.sp)
                                    }
                                    
                                    // Track titles & status
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                launchMusicApp(context, musicSource)
                                            }
                                    ) {
                                        Text(
                                            text = "$musicSource • ${if (isPlaying) "REPRODUCIENDO" else "PAUSADO"}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (musicSource == "SPOTIFY") Color(0xFF1DB954) else if (musicSource == "YOUTUBE MUSIC") Color(0xFFFF0000) else MaterialTheme.colorScheme.onBackground.copy(0.4f),
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = trackTitle,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = artist,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onBackground.copy(0.7f)
                                        )
                                    }
 
                                    // Open / Launch Music App Button
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            launchMusicApp(context, musicSource)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInNew,
                                            contentDescription = "Abrir Reproductor",
                                            tint = if (musicSource == "SPOTIFY") Color(0xFF1DB954) else if (musicSource == "YOUTUBE MUSIC") Color(0xFFFF0000) else MaterialTheme.colorScheme.onBackground.copy(0.4f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
 
                                    // Minimize control
                                    IconButton(
                                        onClick = {
                                            isPlayerMinimized = true
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Minimizar reproductor",
                                            tint = MaterialTheme.colorScheme.onBackground.copy(0.7f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
 
                                // Middle Row: Seek track progress bar (iOS-spec sleek timeline slider)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f))
                                            .clickable {
                                                // Clickable seek simulation
                                                playbackProgress = if (playbackProgress < 0.8f) playbackProgress + 0.1f else 0.1f
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedProgress)
                                                .background(MaterialTheme.colorScheme.onBackground)
                                        )
                                    }
                                    
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("1:42", fontSize = 9.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.5f))
                                        Text("-2:08", fontSize = 9.sp, color = MaterialTheme.colorScheme.onBackground.copy(0.5f))
                                    }
                                }
 
                                // Bottom Row: symmetrical music controls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 1. Reverse song
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            com.example.data.MediaStateHolder.skipToPrevious()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipPrevious,
                                            contentDescription = "Retroceder",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.width(20.dp))
 
                                    // 2. Centered Play / Pause capsule with smooth ripple and haptics
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onBackground)
                                            .bouncyClick {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (isPlaying) {
                                                    com.example.data.MediaStateHolder.pause()
                                                } else {
                                                    com.example.data.MediaStateHolder.play()
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play/Pause",
                                            tint = MaterialTheme.colorScheme.background,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
 
                                    Spacer(modifier = Modifier.width(20.dp))
 
                                    // 3. Fast Forward
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            com.example.data.MediaStateHolder.skipToNext()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = "Avanzar",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ------------------ NAVIGATION DOCK & TABS ------------------
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route ?: "dashboard"
                    val currentTab = com.example.ui.components.MainTab.values().find { it.route == currentRoute } ?: com.example.ui.components.MainTab.DASHBOARD
                    
                    com.example.ui.components.LiquidGlassDock(
                        selectedTab = currentTab,
                        onTabSelected = { tab ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
        }
    }
}
