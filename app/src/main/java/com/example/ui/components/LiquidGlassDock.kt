package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.abs
 
enum class MainTab(val route: String, val icon: ImageVector) {
    DASHBOARD("dashboard", Icons.Outlined.Speed),
    DRIVE("drive", Icons.Outlined.Map),
    VEHICLE("vehicle", Icons.Outlined.DirectionsCar),
    SERVICE("service", Icons.Outlined.Build),
    INFO("info", Icons.Outlined.Info)
}

private const val REFRACTION_SHADER = """
uniform shader contents;        
uniform float2 bubblePos;       
uniform float2 bubbleSize;      
uniform float isDark;           
uniform float density;          
uniform float warpIntensity;    

half4 main(float2 coords) {
    float2 localBubble = coords - bubblePos;
    float2 halfSize = bubbleSize * 0.5;
    float r = 28.0 * density; 
    
    // Función de Distancia Signada (SDF) para rectángulos redondeados
    float2 q = abs(localBubble - halfSize) - halfSize + r;
    float distToEdge = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;

    if (distToEdge < 0.0) {
        // --- DENTRO DE LA BURBUJA DE CRISTAL ---
        float2 norm = (localBubble - halfSize) / halfSize;
        float2 dir = length(norm) > 0.0001 ? normalize(norm) : float2(0.0, 0.0);
        
        // t va de 0.0 (borde) a 1.0 (centro de la burbuja)
        float t = clamp(distToEdge / -r, 0.0, 1.0);
        
        // Distorsión exponencial en el borde, activa mediante el arrastre (warpIntensity)
        float warp = pow(1.0 - t, 2.5) * warpIntensity;
        
        // Desfases RGB independientes en los vectores de dirección (Aberración Cromática)
        float2 refractR = coords - dir * (warp * 14.0 * density);
        float2 refractG = coords - dir * (warp * 11.0 * density);
        float2 refractB = coords - dir * (warp * 8.0 * density);
        
        half4 color;
        color.r = contents.eval(refractR).r;
        color.g = contents.eval(refractG).g;
        color.b = contents.eval(refractB).b;
        color.a = contents.eval(refractG).a;
        
        // Boost de brillo para simular la luz atrapada en el cristal
        float gloss = (isDark > 0.5) ? 0.06 : 0.08;
        color.rgb += float3(gloss) * (1.0 - t);
        
        // Tinte de vidrio translúcido de alta gama
        color.rgb = mix(color.rgb, float3(1.0), (isDark > 0.5) ? 0.03 : 0.06);
        
        // Bisel de luz 3D interactivo en el perímetro interior
        float bevelWidth = 2.0 * density;
        if (distToEdge > -bevelWidth) {
            float edgeFactor = 1.0 - (abs(distToEdge) / bevelWidth);
            if (norm.y < 0.0) {
                // Brillo superior emulando reflejo celeste
                color.rgb += float3(0.45) * edgeFactor * (1.0 - norm.y);
            } else {
                // Suave reflejo ambiental rebotado en la base
                color.rgb += float3(0.20) * edgeFactor;
            }
        }
        
        // Borde exterior hipernítido y suavizado (antialiased rim)
        float borderWidth = 1.2 * density;
        if (distToEdge > -borderWidth) {
            float borderFactor = 1.0 - (abs(distToEdge) / borderWidth);
            color.rgb = mix(color.rgb, float3(1.0), borderFactor * 0.65);
        }
        
        return color;
    } else if (distToEdge < 10.0 * density) {
        // --- AFUERA DE LA BURBUJA ---
        // Sombra de caída (Drop Shadow) procedimental suave a los lados del cristal
        half4 color = contents.eval(coords);
        float shadowFactor = 1.0 - (distToEdge / (10.0 * density));
        float shadowOpacity = pow(shadowFactor, 1.5) * 0.16;
        color.rgb = mix(color.rgb, float3(0.0), shadowOpacity);
        return color;
    }

    return contents.eval(coords);
}
"""

@Composable
fun LiquidGlassDock(
    tabs: List<MainTab> = MainTab.values().toList(),
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalContext.current.resources.displayMetrics.density
    val isDark = MaterialTheme.colorScheme.onBackground == Color.White
    val selectedIndex = selectedTab.ordinal
    
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        val totalWidthDp = maxWidth
        val paddingHorizontalDp = 8.dp
        val availableWidthDp = totalWidthDp - (paddingHorizontalDp * 2)
        val tabWidthDp = availableWidthDp.value / tabs.size
        
        // Origen del arrastre libre en píxeles
        var dragOffsetPx by remember { mutableStateOf<Float?>(null) }

        // Calcula de forma fluida el recorrido horizontal de la burbuja
        val targetLeft = if (dragOffsetPx != null) {
            val dragDp = dragOffsetPx!! / density
            (dragDp - (tabWidthDp / 2)).coerceIn(8f, 8f + ((tabs.size - 1) * tabWidthDp)).dp
        } else {
            8.dp + (tabWidthDp.dp * selectedIndex)
        }

        val leftOffset by animateDpAsState(
            targetValue = targetLeft,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            label = "leftOffset"
        )
        val rightOffset by animateDpAsState(
            targetValue = if (dragOffsetPx != null) targetLeft + tabWidthDp.dp else 8.dp + (tabWidthDp.dp * (selectedIndex + 1)),
            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow), // Ligeramente desfasado
            label = "rightOffset"
        )

        // Detención de la refracción
        val bubbleCenter = leftOffset + (tabWidthDp / 2).dp
        
        // Nearest stationary center
        val centers = List(tabs.size) { 8f + (it * tabWidthDp) + (tabWidthDp / 2) }
        val distanceToNearest = centers.minOf { abs(bubbleCenter.value - it) }
        val warpIntensity = (distanceToNearest / (tabWidthDp / 2)).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalDrag = 0f
                            var isDragStarted = false
                            val startX = down.position.x
                            dragOffsetPx = startX

                            val touchSlop = viewConfiguration.touchSlop

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    if (isDragStarted) {
                                        dragOffsetPx?.let { x ->
                                            val dragDp = x / density
                                            val nearestIndex = ((dragDp - 8) / tabWidthDp).toInt().coerceIn(0, tabs.size - 1)
                                            onTabSelected(tabs[nearestIndex])
                                        }
                                    } else {
                                        val tapDp = startX / density
                                        val nearestIndex = ((tapDp - 8) / tabWidthDp).toInt().coerceIn(0, tabs.size - 1)
                                        onTabSelected(tabs[nearestIndex])
                                    }
                                    dragOffsetPx = null
                                    break
                                }

                                val currentDrag = change.positionChange().x
                                totalDrag += abs(currentDrag)

                                if (isDragStarted) {
                                    dragOffsetPx = change.position.x
                                    change.consume()
                                } else if (totalDrag > touchSlop) {
                                    isDragStarted = true
                                    dragOffsetPx = change.position.x
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            val isShaderActive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isShaderActive) {
                            Modifier.graphicsLayer {
                                val shader = RuntimeShader(REFRACTION_SHADER)
                                shader.setFloatUniform("bubblePos", leftOffset.value * density, 8f * density)
                                shader.setFloatUniform("bubbleSize", (rightOffset - leftOffset).value * density, 56f * density)
                                shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                                shader.setFloatUniform("density", density)
                                shader.setFloatUniform("warpIntensity", warpIntensity)
                                renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "contents").asComposeRenderEffect()
                            }
                        } else Modifier
                    )
            ) {
                // Faux pill background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), androidx.compose.foundation.shape.RoundedCornerShape(50))
                )
                
                // Icon layout
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = index == selectedIndex
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.25f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = 0.55f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "iconScale_${tab.name}"
                        )
                        val iconOffset by animateDpAsState(
                            targetValue = if (isSelected) (-4).dp else 0.dp,
                            animationSpec = spring(
                                dampingRatio = 0.55f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "iconOffset_${tab.name}"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.name,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = iconOffset.toPx()
                                    }
                            )
                        }
                    }
                }
            }
            
            // Fallback indicator for devices without shader support
            if (!isShaderActive) {
                Box(
                    modifier = Modifier
                        .offset(x = leftOffset, y = 8.dp)
                        .width(rightOffset - leftOffset)
                        .height(56.dp)
                        .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
                )
            }
        }
    }
}
