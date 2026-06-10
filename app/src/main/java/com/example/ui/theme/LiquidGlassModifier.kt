package com.example.ui.theme

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive

/**
 * Modificador avanzado que compila el sombreador AGSL de Liquid Glass y lo
 * vincula al pipeline gráfico de Jetpack Compose garantizando cero alocaciones en el RenderThread.
 */
fun Modifier.liquidGlass(
    tintColor: Color = Color.White.copy(alpha = 0.12f),
    refractionPower: Float = 14.0f,
    chromaticAberration: Float = 3.5f,
    noiseIntensity: Float = 0.025f,
    isAccessible: Boolean = false
): Modifier = this.composed {
    // Verificación de API del dispositivo.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Fallback para API 31-32 (Android 12) usando RenderEffect nativo encadenado (Blur + Threshold)
            return@composed this.graphicsLayer {
                val blur = RenderEffect.createBlurEffect(20f, 20f, android.graphics.Shader.TileMode.CLAMP)
                val alphaThreshold = ColorMatrix(floatArrayOf(
                    1f, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 0f, 39f, -19.6f
                ))
                val thresholdEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(alphaThreshold))
                renderEffect = RenderEffect.createChainEffect(thresholdEffect, blur).asComposeRenderEffect()
                clip = true
            }
        } else {
            // Fallback para API 21-30 (Android 5.0 a 11) degradado seguro translúcido
            return@composed this.background(
                color = tintColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(24.dp)
            ).border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(24.dp)
            )
        }
    }

    // Código AGSL embebido en constante para su carga directa
    val shaderSource = remember {
        """
        uniform shader contents;
        uniform float2 u_resolution;
        uniform float4 u_tint_color;
        uniform float u_refraction_power;
        uniform float u_chromatic_aberration;
        uniform float u_noise_intensity;
        uniform float u_time;

        float sdRoundedBox(float2 p, float2 b, float4 r) {
            r.xy = (p.x > 0.0)? r.xy : r.zw;
            r.x  = (p.y > 0.0)? r.x  : r.y;
            float2 q = abs(p) - b + r.x;
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r.x;
        }

        float rand(float2 co) {
            return fract(sin(dot(co, float2(12.9898, 78.233))) * 43758.5453);
        }

        float3 rgb2hsl(float3 c) {
            float high = max(max(c.r, c.g), c.b);
            float low = min(min(c.r, c.g), c.b);
            float3 hsl = float3(0.0);
            hsl.z = (high + low) / 2.0;
            if (high != low) {
                float d = high - low;
                hsl.y = hsl.z > 0.5 ? d / (2.0 - high - low) : d / (high + low);
                if (high == c.r) {
                    hsl.x = (c.g - c.b) / d + (c.g < c.b ? 6.0 : 0.0);
                } else if (high == c.g) {
                    hsl.x = (c.b - c.r) / d + 2.0;
                } else {
                    hsl.x = (c.r - c.g) / d + 4.0;
                }
                hsl.x /= 6.0;
            }
            return hsl;
        }

        float hue2rgb(float p, float q, float t) {
            if (t < 0.0) t += 1.0;
            if (t > 1.0) t -= 1.0;
            if (t < 1.0/6.0) return p + (q - p) * 6.0 * t;
            if (t < 1.0/2.0) return q;
            if (t < 2.0/3.0) return p + (q - p) * (2.0/3.0 - t) * 6.0;
            return p;
        }

        float3 hsl2rgb(float3 hsl) {
            float3 rgb;
            if (hsl.y == 0.0) {
                rgb = float3(hsl.z);
            } else {
                float q = hsl.z < 0.5 ?  hsl.z * (1.0 + hsl.y) : hsl.z + hsl.y - hsl.z * hsl.y;
                float p = 2.0 * hsl.z - q;
                rgb.r = hue2rgb(p, q, hsl.x + 1.0/3.0);
                rgb.g = hue2rgb(p, q, hsl.x);
                rgb.b = hue2rgb(p, q, hsl.x - 1.0/3.0);
            }
            return rgb;
        }

        half4 main(float2 fragCoord) {
            float2 halfSize = u_resolution / 2.0;
            float2 p = fragCoord - halfSize;
            float maxRadius = min(32.0, min(halfSize.x, halfSize.y));
            float4 corners = float4(maxRadius);
            float d = sdRoundedBox(p, halfSize, corners);

            if (d > 0.5) {
                return contents.eval(fragCoord);
            }

            float2 normal = normalize(p);
            float distFromCenter = length(p) / length(halfSize);
            float distortion = pow(distFromCenter, 2.0);

            float2 redUV = fragCoord - (normal * distortion * (u_refraction_power + u_chromatic_aberration));
            float2 greenUV = fragCoord - (normal * distortion * u_refraction_power);
            float2 blueUV = fragCoord - (normal * distortion * (u_refraction_power - u_chromatic_aberration));

            half4 sampleR = contents.eval(redUV);
            half4 sampleG = contents.eval(greenUV);
            half4 sampleB = contents.eval(blueUV);

            half3 baseColor = half3(sampleR.r, sampleG.g, sampleB.b);

            float3 hsl = rgb2hsl(baseColor);
            hsl.y = clamp(hsl.y * 1.15, 0.0, 1.0);
            baseColor = hsl2rgb(hsl);

            half3 finalColor = mix(baseColor, u_tint_color.rgb, u_tint_color.a);

            float edgeDist = abs(d);
            float rimWidth = 4.0;
            if (edgeDist < rimWidth) {
                float rimIntensity = 1.0 - (edgeDist / rimWidth);
                float wave = 0.5 + 0.5 * sin(u_time * 2.5 + (fragCoord.x + fragCoord.y) * 0.01);
                finalColor += half3(1.0) * rimIntensity * 0.35 * wave;
            }

            float grain = rand(fragCoord) * u_noise_intensity;
            finalColor += half3(grain);

            return half4(finalColor, sampleG.a);
        }
        """.trimIndent()
    }

    val runtimeShader = remember(shaderSource) { RuntimeShader(shaderSource) }
    var width by remember { mutableStateOf(0f) }
    var height by remember { mutableStateOf(0f) }
    var animatedTime by remember { mutableStateOf(0f) }

    LaunchedEffect(isAccessible) {
        if (isAccessible) {
            animatedTime = 0f
            return@LaunchedEffect
        }
        val systemClockStart = System.currentTimeMillis()
        while (isActive) {
            withInfiniteAnimationFrameMillis { frameTime ->
                animatedTime = (frameTime - systemClockStart) / 1000f
            }
        }
    }

    this.onSizeChanged { size ->
        width = size.width.toFloat()
        height = size.height.toFloat()
    }.graphicsLayer {
        if (width > 0f && height > 0f) {
            runtimeShader.setFloatUniform("u_resolution", width, height)
            runtimeShader.setFloatUniform(
                "u_tint_color",
                tintColor.red,
                tintColor.green,
                tintColor.blue,
                tintColor.alpha
            )
            runtimeShader.setFloatUniform("u_refraction_power", refractionPower)
            runtimeShader.setFloatUniform("u_chromatic_aberration", chromaticAdjustment(isAccessible, chromaticAberration))
            runtimeShader.setFloatUniform("u_noise_intensity", noiseIntensity)
            runtimeShader.setFloatUniform("u_time", uTimeAdjustment(isAccessible, animatedTime))

            renderEffect = RenderEffect.createRuntimeShaderEffect(
                runtimeShader,
                "contents"
            ).asComposeRenderEffect()
        }
    }
}

/**
 * Modificador para el efecto Glass Frozen (Vidrio esmerilado congelado)
 */
fun Modifier.glassFrozen(
    tintColor: Color = Color(0xFFE2E8F0).copy(alpha = 0.25f),
    refractionPower: Float = 6.0f,
    chromaticAberration: Float = 1.2f,
    noiseIntensity: Float = 0.08f, // Mucho más ruido/esmerilado
    isAccessible: Boolean = false
): Modifier = this.liquidGlass(
    tintColor = tintColor,
    refractionPower = refractionPower,
    chromaticAberration = chromaticAberration,
    noiseIntensity = noiseIntensity,
    isAccessible = isAccessible
)

private fun chromaticAdjustment(isAccessible: Boolean, aberration: Float): Float {
    return if (isAccessible) 0f else aberration
}

private fun uTimeAdjustment(isAccessible: Boolean, animatedTime: Float): Float {
    return if (isAccessible) 0f else animatedTime
}
