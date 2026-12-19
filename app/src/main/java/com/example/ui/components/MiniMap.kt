package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.state.GameState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MiniMap(
    gameState: GameState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizeDp = if (isExpanded) 320.dp else 115.dp
    val worldSize = gameState.map.worldSize

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(if (isExpanded) RoundedCornerShape(16.dp) else CircleShape)
            .background(Color(0xCC0D141E))
            .border(2.dp, Color(0xFFE53935), if (isExpanded) RoundedCornerShape(16.dp) else CircleShape)
            .clickable { onToggleExpand() }
            .testTag("mini_map_toggle")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasW = size.width
            val canvasH = size.height
            val scale = canvasW / worldSize

            fun worldToCanvas(wx: Float, wz: Float): Offset {
                val cx = (wx + worldSize / 2f) * scale
                val cy = (wz + worldSize / 2f) * scale
                return Offset(cx, cy)
            }

            // Draw Island Background
            drawRect(Color(0xFF1B2836))

            // Draw Landmarks (Green/Grey areas)
            for (landmark in gameState.map.landmarks) {
                val pos = worldToCanvas(landmark.position.x, landmark.position.z)
                val rad = landmark.radius * scale
                drawCircle(Color(0x553C4D3C), radius = rad, center = pos)
            }

            // Draw Safe Zone (Next - White Dashed / Thin)
            val sz = gameState.safeZone
            val nextCenter = worldToCanvas(sz.nextCenterX, sz.nextCenterZ)
            val nextR = sz.nextRadius * scale
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = nextR,
                center = nextCenter,
                style = Stroke(width = 2.dp.toPx())
            )

            // Draw Blue Zone (Current - Cyan / Blue Solid)
            val curCenter = worldToCanvas(sz.currentCenterX, sz.currentCenterZ)
            val curR = sz.currentRadius * scale
            drawCircle(
                color = Color(0xFF29B6F6),
                radius = curR,
                center = curCenter,
                style = Stroke(width = 3.dp.toPx())
            )

            // Draw Vehicles (Orange dots)
            for (v in gameState.vehicles) {
                if (!v.isDestroyed) {
                    val vPos = worldToCanvas(v.position.x, v.position.z)
                    drawCircle(Color(0xFFFFB300), radius = 3.dp.toPx(), center = vPos)
                }
            }

            // Draw Alive Bots (Subtle red blips if shooting / nearby)
            for (bot in gameState.bots) {
                if (bot.isAlive && gameState.player.position.distance2D(bot.position) < 80f) {
                    val bPos = worldToCanvas(bot.position.x, bot.position.z)
                    drawCircle(Color(0xFFE53935), radius = 2.5.dp.toPx(), center = bPos)
                }
            }

            // Draw Player Arrow (Bright Green Triangle)
            val p = gameState.player
            val pPos = worldToCanvas(p.position.x, p.position.z)
            val pRad = Math.toRadians(p.yaw.toDouble()).toFloat()
            val arrowLen = 9.dp.toPx()
            val tipX = pPos.x + sin(pRad) * arrowLen
            val tipY = pPos.y + cos(pRad) * arrowLen

            val leftX = pPos.x + sin(pRad + 2.4f) * (arrowLen * 0.7f)
            val leftY = pPos.y + cos(pRad + 2.4f) * (arrowLen * 0.7f)

            val rightX = pPos.x + sin(pRad - 2.4f) * (arrowLen * 0.7f)
            val rightY = pPos.y + cos(pRad - 2.4f) * (arrowLen * 0.7f)

            val arrowPath = Path().apply {
                moveTo(tipX, tipY)
                lineTo(leftX, leftY)
                lineTo(pPos.x, pPos.y)
                lineTo(rightX, rightY)
                close()
            }
            drawPath(arrowPath, color = Color(0xFF76FF03))
        }

        // Mini-map label
        Text(
            text = if (isExpanded) "TACTICAL MAP (TAP TO CLOSE)" else "MAP",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
