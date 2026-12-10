package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.PetroleumDeep
import com.example.ui.theme.PetroleumElevated
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom vector emblem combining an Oil Drilling Rig (Derrick) silhouette,
 * Calendar grid frame, and subtle precision gear/clock accent in deep petroleum blue & warm amber gold.
 */
@Composable
fun OilShiftLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "OilShift 28x28 Logo" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cr = w * 0.24f

        // Background rounded squircle in deep petroleum gradient
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0A2136), Color(0xFF174166)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(cr, cr)
        )

        // Subtle warm horizon glow at bottom
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(AmberGold.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.92f),
                radius = w * 0.65f
            ),
            cornerRadius = CornerRadius(cr, cr)
        )

        // Calendar grid frame
        val calLeft = w * 0.16f
        val calTop = h * 0.24f
        val calW = w * 0.68f
        val calH = h * 0.58f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(calLeft, calTop),
            size = Size(calW, calH),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            color = AmberGold,
            topLeft = Offset(calLeft, calTop),
            size = Size(calW, calH),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = w * 0.036f)
        )

        // Calendar top header bar
        drawRoundRect(
            color = AmberGold,
            topLeft = Offset(calLeft, calTop),
            size = Size(calW, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )

        // Calendar binding rings
        val ringW = w * 0.07f
        val ringH = h * 0.14f
        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(w * 0.30f, h * 0.15f),
            size = Size(ringW, ringH),
            cornerRadius = CornerRadius(ringW * 0.5f, ringW * 0.5f)
        )
        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(w * 0.63f, h * 0.15f),
            size = Size(ringW, ringH),
            cornerRadius = CornerRadius(ringW * 0.5f, ringW * 0.5f)
        )

        // Subtle calendar grid dots
        val dotColor = Color(0xFFCBD5E1).copy(alpha = 0.45f)
        val dotSize = w * 0.045f
        listOf(
            Offset(w * 0.23f, h * 0.44f),
            Offset(w * 0.23f, h * 0.55f),
            Offset(w * 0.23f, h * 0.66f),
            Offset(w * 0.72f, h * 0.44f)
        ).forEach { pos ->
            drawRoundRect(
                color = dotColor,
                topLeft = pos,
                size = Size(dotSize, dotSize),
                cornerRadius = CornerRadius(dotSize * 0.25f, dotSize * 0.25f)
            )
        }

        // Bold Oil Drilling Rig (Derrick) silhouette centered
        val derrickStroke = Stroke(
            width = w * 0.042f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val derrickPath = Path().apply {
            // Left & right legs
            moveTo(w * 0.38f, h * 0.76f)
            lineTo(w * 0.48f, h * 0.39f)
            lineTo(w * 0.52f, h * 0.39f)
            lineTo(w * 0.62f, h * 0.76f)
        }
        drawPath(derrickPath, color = Color(0xFFF8FAFC), style = derrickStroke)

        // Derrick cross braces
        val braceStroke = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
        drawLine(Color(0xFFF8FAFC), Offset(w * 0.445f, h * 0.53f), Offset(w * 0.555f, h * 0.53f), braceStroke.width)
        drawLine(Color(0xFFF8FAFC), Offset(w * 0.415f, h * 0.65f), Offset(w * 0.585f, h * 0.65f), braceStroke.width)
        drawLine(AmberGlow, Offset(w * 0.445f, h * 0.53f), Offset(w * 0.585f, h * 0.65f), w * 0.02f)
        drawLine(AmberGlow, Offset(w * 0.555f, h * 0.53f), Offset(w * 0.415f, h * 0.65f), w * 0.02f)

        // Base platform
        drawLine(
            color = AmberGold,
            start = Offset(w * 0.32f, h * 0.76f),
            end = Offset(w * 0.68f, h * 0.76f),
            strokeWidth = w * 0.042f,
            cap = StrokeCap.Round
        )

        // Subtle gear / clock accent badge in bottom-right
        val gearCenter = Offset(w * 0.76f, h * 0.74f)
        val gearOuter = w * 0.155f
        val gearInner = w * 0.105f
        drawCircle(color = Color(0xFF0A2136), radius = gearOuter * 1.12f, center = gearCenter)

        // 8 subtle gear teeth
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val tx = gearCenter.x + (gearOuter * 0.92f * cos(angle)).toFloat()
            val ty = gearCenter.y + (gearOuter * 0.92f * sin(angle)).toFloat()
            drawCircle(color = AmberGold, radius = w * 0.032f, center = Offset(tx, ty))
        }
        drawCircle(
            color = AmberGold,
            radius = gearInner,
            center = gearCenter,
            style = Stroke(width = w * 0.036f)
        )
        drawCircle(color = Color(0xFF0A2136), radius = gearInner * 0.78f, center = gearCenter)

        // Clock hands inside gear badge
        drawLine(
            color = Color(0xFFF8FAFC),
            start = gearCenter,
            end = Offset(gearCenter.x, gearCenter.y - gearInner * 0.55f),
            strokeWidth = w * 0.026f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = AmberGlow,
            start = gearCenter,
            end = Offset(gearCenter.x + gearInner * 0.46f, gearCenter.y + gearInner * 0.22f),
            strokeWidth = w * 0.026f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Atmospheric editorial desert oil-rig twilight silhouette banner for onboarding & header polish.
 */
@Composable
fun SaharaRigBanner(
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Twilight petroleum sky gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        PetroleumDeep,
                        PetroleumElevated,
                        Color(0xFF3E3530),
                        AmberGold.copy(alpha = 0.55f)
                    )
                )
            )

            // Warm sun/horizon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AmberGlow.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.72f),
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = Offset(w * 0.72f, h * 0.72f)
            )

            // Subtle desert stars
            listOf(
                Offset(w * 0.12f, h * 0.18f),
                Offset(w * 0.28f, h * 0.12f),
                Offset(w * 0.45f, h * 0.22f),
                Offset(w * 0.85f, h * 0.16f),
                Offset(w * 0.62f, h * 0.10f)
            ).forEach { star ->
                drawCircle(Color.White.copy(alpha = 0.45f), radius = 2.2f, center = star)
            }

            // Distant desert dunes
            val backDune = Path().apply {
                moveTo(0f, h * 0.76f)
                quadraticTo(w * 0.28f, h * 0.62f, w * 0.56f, h * 0.74f)
                quadraticTo(w * 0.82f, h * 0.84f, w, h * 0.70f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(backDune, color = Color(0xFF132A40).copy(alpha = 0.85f))

            // Oil Derrick silhouette on the right horizon
            val rigX = w * 0.74f
            val baseY = h * 0.82f
            val topY = h * 0.24f
            val rigStroke = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val rig = Path().apply {
                moveTo(rigX - w * 0.055f, baseY)
                lineTo(rigX - w * 0.012f, topY)
                lineTo(rigX + w * 0.012f, topY)
                lineTo(rigX + w * 0.055f, baseY)
            }
            drawPath(rig, color = PetroleumDeep, style = rigStroke)
            drawLine(PetroleumDeep, Offset(rigX - w * 0.036f, h * 0.56f), Offset(rigX + w * 0.036f, h * 0.56f), 3.2f)
            drawLine(PetroleumDeep, Offset(rigX - w * 0.024f, h * 0.42f), Offset(rigX + w * 0.024f, h * 0.42f), 3.0f)
            drawLine(PetroleumDeep, Offset(rigX - w * 0.045f, h * 0.70f), Offset(rigX + w * 0.045f, h * 0.70f), 3.4f)
            // Crown beacon glow
            drawCircle(AmberGlow, radius = 5f, center = Offset(rigX, topY - 4f))

            // Foreground smooth dune
            val frontDune = Path().apply {
                moveTo(0f, h * 0.86f)
                quadraticTo(w * 0.35f, h * 0.76f, w * 0.70f, h * 0.84f)
                quadraticTo(w * 0.88f, h * 0.88f, w, h * 0.80f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(frontDune, color = PetroleumDeep)
        }
    }
}
