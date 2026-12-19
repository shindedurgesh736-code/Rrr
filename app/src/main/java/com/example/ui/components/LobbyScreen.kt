package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.state.GameDifficulty
import com.example.game.state.GameState

@Composable
fun LobbyScreen(
    gameState: GameState,
    onStartMatch: () -> Unit,
    onStartTraining: () -> Unit,
    onOpenArmory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {

        // ==========================================
        // 1. TOP BAR: Title, Currencies, Settings
        // ==========================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Game Logo Title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFE53935)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Shield, contentDescription = "Logo", tint = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ULTRON",
                        color = Color(0xFFE53935),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "BATTLE ROYALE 3D",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Status, Currency & Settings
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Battle Points
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111722))
                        .border(1.dp, Color(0xFFFFB300), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = "BP", tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("18,450 BP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Rank
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111722))
                        .border(1.dp, Color(0xFF42A5F5), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Rank", tint = Color(0xFF42A5F5), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("DIAMOND III", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Career Stats Button
                IconButton(
                    onClick = { showStatsDialog = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111722))
                        .testTag("stats_button")
                ) {
                    Icon(Icons.Default.Assessment, contentDescription = "Career Stats", tint = Color.White)
                }

                // Settings Button
                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111722))
                        .testTag("settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }
        }

        // ==========================================
        // 2. LEFT PANEL: Soldier Info & Active Loadout
        // ==========================================
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
                .width(220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xCC0D141E))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "OPERATOR",
                color = Color(0xFFE53935),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Ultron Commando",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tactical Spec-Ops Armor",
                color = Color.LightGray,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x33FFFFFF)))
            Spacer(Modifier.height(14.dp))

            Text("EQUIPPED WEAPON", color = Color(0xFFE53935), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Ultron M4 (5.56mm)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Full Auto Assault Rifle", color = Color.LightGray, fontSize = 11.sp)

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onOpenArmory,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263238)),
                modifier = Modifier.fillMaxWidth().testTag("armory_button")
            ) {
                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("WEAPON ARMORY", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ==========================================
        // 3. RIGHT PANEL: Play Modes & Start Button
        // ==========================================
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
                .width(240.dp)
        ) {
            // Mode Select Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC0D141E))
                    .border(1.dp, Color(0xFFE53935), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFE53935), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("MAP: ERANGEL ISLAND", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "50 Players • Solo Offline Battle",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Difficulty: ${gameState.difficulty.label}",
                        color = Color(0xFFFFB300),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // BIG START MATCH BUTTON
            Button(
                onClick = onStartMatch,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("play_match_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "START MATCH",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // TRAINING FIRING RANGE BUTTON
            OutlinedButton(
                onClick = onStartTraining,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("training_mode_button")
            ) {
                Icon(Icons.Default.Adjust, contentDescription = null, tint = Color(0xFF76FF03), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("TRAINING RANGE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ==========================================
        // 4. SETTINGS DIALOG
        // ==========================================
        if (showSettingsDialog) {
            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                title = { Text("GAME SETTINGS", fontWeight = FontWeight.Bold, color = Color(0xFFE53935)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("AI Bot Difficulty", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (diff in GameDifficulty.values()) {
                                FilterChip(
                                    selected = gameState.difficulty == diff,
                                    onClick = { gameState.difficulty = diff },
                                    label = { Text(diff.name, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Graphics Quality", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (quality in listOf("Low", "Med", "High", "Ultra")) {
                                FilterChip(
                                    selected = gameState.graphicsQuality == quality,
                                    onClick = { gameState.graphicsQuality = quality },
                                    label = { Text(quality, fontSize = 11.sp) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sound Effects (SFX)", fontWeight = FontWeight.Bold)
                            Switch(
                                checked = !gameState.audioEngine.isMuted,
                                onCheckedChange = { gameState.audioEngine.isMuted = !it }
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettingsDialog = false }) {
                        Text("DONE")
                    }
                }
            )
        }

        // ==========================================
        // 5. CAREER STATS DIALOG
        // ==========================================
        if (showStatsDialog) {
            AlertDialog(
                onDismissRequest = { showStatsDialog = false },
                title = { Text("CAREER STATS", fontWeight = FontWeight.Bold, color = Color(0xFFE53935)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatRow("Total Matches Played", "28")
                        StatRow("Victory Royales (#1)", "7")
                        StatRow("Win Rate", "25.0%")
                        StatRow("Total Eliminations", "184")
                        StatRow("Kill / Death Ratio", "6.57")
                        StatRow("Highest Kills in Match", "19")
                        StatRow("Headshot Accuracy", "42.8%")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showStatsDialog = false }) {
                        Text("CLOSE")
                    }
                }
            )
        }
    }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, fontSize = 13.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
