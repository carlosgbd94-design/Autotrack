package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PreferenceManager

import com.example.ui.theme.bouncyClick

@Composable
fun ThemeSettingsBubblePicker(
    selectedTheme: PreferenceManager.AppThemeMode,
    onThemeSelected: (PreferenceManager.AppThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val options = listOf(
        PreferenceManager.AppThemeMode.CLARO,
        PreferenceManager.AppThemeMode.OBSCURO,
        PreferenceManager.AppThemeMode.SISTEMA
    )
    
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth(0.9f)
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), RoundedCornerShape(25.dp))
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidth = maxWidth
        val optionWidth = totalWidth / options.size
        
        val selectedIndex = options.indexOf(selectedTheme).coerceAtLeast(0)
        
        val indicatorOffset by animateDpAsState(
            targetValue = optionWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            label = "indicator"
        )
        
        // Sliding glass indicator bubble
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(optionWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(21.dp))
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f))
                .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f), RoundedCornerShape(21.dp))
        )
        
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val label = when (option) {
                    PreferenceManager.AppThemeMode.CLARO -> "Claro"
                    PreferenceManager.AppThemeMode.OBSCURO -> "Oscuro"
                    PreferenceManager.AppThemeMode.SISTEMA -> "Sistema"
                }
                val isSelected = option == selectedTheme
                val textScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.15f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = 0.55f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "textScale_${option.name}"
                )
                
                Box(
                    modifier = Modifier
                        .width(optionWidth)
                        .fillMaxHeight()
                        .bouncyClick {
                            if (option != selectedTheme) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onThemeSelected(option)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            scaleX = textScale
                            scaleY = textScale
                        }
                    )
                }
            }
        }
    }
}
