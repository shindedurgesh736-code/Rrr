package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.game.entities.Weapon
import com.example.game.state.GameState

@Composable
fun ArmoryScreen(
    gameState: GameState,
    onBackToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weapons = remember {
        listOf(
            Weapon.createM4(),
            Weapon.createAWM(),
            Weapon.createShotgun(),
            Weapon.createVector(),
            Weapon.createPistol()
        )
    }

    var selectedWeapon by remember { mutableStateOf(weapons[0]) }

    Box(modifier = modifier.fillMaxSize().background(Color(0xEE090D14))) {
        Row(modifier = Modifier.fillMaxSize().padding(20.dp)) {

            // LEFT: Weapon Selection List
            Column(modifier = Modifier.width(260.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackToLobby,
                        modifier = Modifier.testTag("armory_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "WEAPON ARMORY",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(weapons) { w ->
                        val isSelected = selectedWeapon.id == w.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFFD32F2F) else Color(0x661A2332))
                                .border(1.dp, if (isSelected) Color.White else Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                                .clickable { selectedWeapon = w }
                                .padding(12.dp)
                                .testTag("weapon_item_${w.id}")
                        ) {
                            Column {
                                Text(w.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${w.fireMode.name} • ${w.magazineSize} Rnds", color = if (isSelected) Color.White else Color.LightGray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(24.dp))

            // RIGHT: Detailed Weapon Specifications
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC111722))
                    .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = selectedWeapon.name,
                    color = Color(0xFFE53935),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Caliber: ${selectedWeapon.lootType.name.replace("WEAPON_", "")} • Mode: ${selectedWeapon.fireMode.name}",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(18.dp))

                // Stats Bars
                WeaponStatBar("Damage", selectedWeapon.damage / 120f, "${selectedWeapon.damage.toInt()} HP")
                WeaponStatBar("Fire Rate", (0.5f - selectedWeapon.fireRate).coerceIn(0.1f, 1f), "${(60f / selectedWeapon.fireRate).toInt()} RPM")
                WeaponStatBar("Effective Range", selectedWeapon.range / 350f, "${selectedWeapon.range.toInt()}m")
                WeaponStatBar("Magazine Capacity", selectedWeapon.magazineSize / 40f, "${selectedWeapon.magazineSize} Rnds")
                WeaponStatBar("Reload Speed", (4f - selectedWeapon.reloadTime) / 4f, "${selectedWeapon.reloadTime}s")

                Spacer(Modifier.weight(1f))

                // Equip Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            gameState.player.primary1 = when (selectedWeapon.id) {
                                "m4" -> Weapon.createM4()
                                "awm" -> Weapon.createAWM()
                                "shotgun" -> Weapon.createShotgun()
                                "vector" -> Weapon.createVector()
                                else -> Weapon.createM4()
                            }
                            onBackToLobby()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                        modifier = Modifier.weight(1f).testTag("equip_primary1_button")
                    ) {
                        Text("EQUIP AS PRIMARY 1", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            gameState.player.primary2 = when (selectedWeapon.id) {
                                "m4" -> Weapon.createM4()
                                "awm" -> Weapon.createAWM()
                                "shotgun" -> Weapon.createShotgun()
                                "vector" -> Weapon.createVector()
                                else -> Weapon.createAWM()
                            }
                            onBackToLobby()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
                        modifier = Modifier.weight(1f).testTag("equip_primary2_button")
                    ) {
                        Text("EQUIP AS PRIMARY 2", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun WeaponStatBar(label: String, progress: Float, valueStr: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(valueStr, color = Color(0xFFFFB300), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0.05f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = Color(0xFFE53935),
            trackColor = Color(0x33FFFFFF)
        )
    }
}
