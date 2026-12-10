package com.greencare.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlin.math.abs

@Composable
fun PlantPhotoView(
    photoUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    speciesHint: String = ""
) {
    if (!photoUri.isNullOrBlank()) {
        AsyncImage(
            model = photoUri,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
        )
    } else {
        BotanicalIllustrationFallback(
            speciesHint = speciesHint.ifBlank { contentDescription },
            modifier = modifier.clip(shape)
        )
    }
}

@Composable
private fun BotanicalIllustrationFallback(
    speciesHint: String,
    modifier: Modifier = Modifier
) {
    val key = speciesHint.lowercase()
    val hasFlower = key.contains("ferox") || key.contains("lavand") || key.contains("ros") || key.contains("tomate")
    val flowerColor = when {
        key.contains("ferox") -> Color(0xFFD84315)
        key.contains("lavand") -> Color(0xFF7E57C2)
        key.contains("ros") -> Color(0xFFE91E63)
        else -> Color(0xFFE65100)
    }
    val isAloe = key.contains("aloe") || key.contains("sansevier") || key.contains("crassula")

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                listOf(Color(0xFFECE9DF), Color(0xFFD2DDD0))
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft sunlight glow
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = w * 0.38f,
                center = Offset(w * 0.22f, h * 0.22f)
            )
            // Table band
            drawRect(
                color = Color(0xFF9C9385).copy(alpha = 0.22f),
                topLeft = Offset(0f, h * 0.78f),
                size = Size(w, h * 0.22f)
            )

            // Terracotta pot
            val potPath = Path().apply {
                moveTo(w * 0.34f, h * 0.66f)
                lineTo(w * 0.66f, h * 0.66f)
                lineTo(w * 0.61f, h * 0.92f)
                lineTo(w * 0.39f, h * 0.92f)
                close()
            }
            drawPath(potPath, color = Color(0xFFB4603C))
            drawRoundRect(
                color = Color(0xFFCB754E),
                topLeft = Offset(w * 0.31f, h * 0.62f),
                size = Size(w * 0.38f, h * 0.08f),
                cornerRadius = CornerRadius(8f, 8f)
            )

            if (isAloe) {
                val angles = listOf(-42f, -24f, -8f, 10f, 26f, 44f)
                angles.forEachIndexed { idx, deg ->
                    val bladeLen = h * (0.44f - abs(deg) * 0.0025f)
                    val bladeColor = if (idx % 2 == 0) Color(0xFF2E6F38) else Color(0xFF3E8447)
                    rotate(degrees = deg, pivot = Offset(w * 0.50f, h * 0.64f)) {
                        val blade = Path().apply {
                            moveTo(w * 0.45f, h * 0.64f)
                            quadraticTo(w * 0.46f, h * 0.64f - bladeLen * 0.55f, w * 0.50f, h * 0.64f - bladeLen)
                            quadraticTo(w * 0.54f, h * 0.64f - bladeLen * 0.55f, w * 0.55f, h * 0.64f)
                            close()
                        }
                        drawPath(blade, color = bladeColor)
                    }
                }
            } else {
                val offsets = listOf(-0.18f, -0.09f, 0f, 0.09f, 0.18f)
                offsets.forEachIndexed { idx, dx ->
                    val tipX = w * (0.50f + dx)
                    val tipY = h * (0.28f + abs(dx) * 0.55f)
                    drawLine(
                        color = Color(0xFF265C2E),
                        start = Offset(w * 0.50f, h * 0.63f),
                        end = Offset(tipX, tipY + h * 0.08f),
                        strokeWidth = w * 0.025f
                    )
                    drawOval(
                        color = if (idx % 2 == 0) Color(0xFF2E7D32) else Color(0xFF43A047),
                        topLeft = Offset(tipX - w * 0.08f, tipY - h * 0.08f),
                        size = Size(w * 0.16f, h * 0.18f)
                    )
                }
            }

            if (hasFlower) {
                drawLine(
                    color = Color(0xFF33691E),
                    start = Offset(w * 0.50f, h * 0.62f),
                    end = Offset(w * 0.50f, h * 0.14f),
                    strokeWidth = w * 0.02f
                )
                drawOval(
                    color = flowerColor,
                    topLeft = Offset(w * 0.44f, h * 0.08f),
                    size = Size(w * 0.12f, h * 0.22f)
                )
            }
        }
    }
}
