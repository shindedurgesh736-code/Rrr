package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.state.GameState

@Composable
fun VictoryScreen(
    gameState: GameState,
    isVictory: Boolean,
    onPlayAgain: () -> Unit,
    onReturnToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kills = gameState.player.kills
    val damage = gameState.totalDamageDealt.toInt()
    val accuracy = if (gameState.shotsFired > 0) {
        ((gameState.shotsHit.toFloat() / gameState.shotsFired) * 100f).toInt()
    } else 0
    val survivalMinutes = (gameState.matchTimer / 60).toInt()
    val survivalSeconds = (gameState.matchTimer % 60).toInt()
    val timeFormatted = String.format("%02d:%02d", survivalMinutes, survivalSeconds)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE60A0E17)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111722))
                .border(2.dp, if (isVictory) Color(0xFFFFD700) else Color(0xFFE53935), RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            // Victory / Defeat Header
            if (isVictory) {
                Icon(
                    Icons.Default.EmojiEvents,
                    contentDescription = "Trophy",
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(54.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "#1 / 50",
                    color = Color(0xFFFFD700),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "WINNER WINNER CHICKEN DINNER!",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "ELIMINATED",
                    color = Color(0xFFE53935),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "RANK #${gameState.aliveCount} / 50",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x33FFFFFF)))
            Spacer(Modifier.height(16.dp))

            // Match Stats Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SummaryStat("KILLS", "$kills", Color(0xFFFFB300))
                SummaryStat("DAMAGE", "$damage", Color(0xFFE53935))
                SummaryStat("ACCURACY", "$accuracy%", Color(0xFF76FF03))
                SummaryStat("SURVIVAL", timeFormatted, Color(0xFF42A5F5))
            }

            Spacer(Modifier.height(24.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onReturnToLobby,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263238)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("return_lobby_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("LOBBY", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("play_again_button")
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PLAY AGAIN", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun SummaryStat(title: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(value, color = valueColor, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
    }
}
