package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.entities.PlayerStance
import com.example.game.entities.WeaponSlot
import com.example.game.state.GameState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameHUD(
    gameState: GameState,
    onFireWeapon: () -> Unit,
    onThrowGrenade: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isMapExpanded by remember { mutableStateOf(false) }

    // Joystick thumb position
    var joystickKnobX by remember { mutableStateOf(0f) }
    var joystickKnobY by remember { mutableStateOf(0f) }
    val maxJoystickRadius = 110f

    val player = gameState.player
    val activeWeapon = player.activeWeapon

    Box(modifier = modifier.fillMaxSize()) {

        // ==========================================
        // 1. TOUCH CONTROLS (Full Screen Dual Zone)
        // ==========================================
        Row(modifier = Modifier.fillMaxSize()) {
            // LEFT HALF: Virtual Movement Joystick & Touch
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                joystickKnobX = 0f
                                joystickKnobY = 0f
                            },
                            onDragEnd = {
                                joystickKnobX = 0f
                                joystickKnobY = 0f
                                gameState.moveInputX = 0f
                                gameState.moveInputY = 0f
                            },
                            onDragCancel = {
                                joystickKnobX = 0f
                                joystickKnobY = 0f
                                gameState.moveInputX = 0f
                                gameState.moveInputY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                joystickKnobX += dragAmount.x
                                joystickKnobY += dragAmount.y

                                val dist = sqrt(joystickKnobX * joystickKnobX + joystickKnobY * joystickKnobY)
                                if (dist > maxJoystickRadius) {
                                    joystickKnobX = (joystickKnobX / dist) * maxJoystickRadius
                                    joystickKnobY = (joystickKnobY / dist) * maxJoystickRadius
                                }

                                // Normalize to -1..1 (inverted Y because drag down is +Y in Android)
                                gameState.moveInputX = (joystickKnobX / maxJoystickRadius).coerceIn(-1f, 1f)
                                gameState.moveInputY = (-joystickKnobY / maxJoystickRadius).coerceIn(-1f, 1f)
                            }
                        )
                    }
            )

            // RIGHT HALF: Camera Look & Aim Drag
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val sensitivity = if (player.isAimingADS) 0.12f else 0.28f
                            gameState.lookDeltaX += dragAmount.x * sensitivity
                            gameState.lookDeltaY += dragAmount.y * sensitivity
                        }
                    }
            )
        }

        // ==========================================
        // 2. VIRTUAL JOYSTICK VISUAL (Bottom Left)
        // ==========================================
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 36.dp, bottom = 48.dp)
                .size(130.dp)
                .clip(CircleShape)
                .background(Color(0x33000000))
                .border(2.dp, Color(0x66FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Knob
            Box(
                modifier = Modifier
                    .offset { IntOffset(joystickKnobX.toInt(), joystickKnobY.toInt()) }
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color(0xAAE53935))
                    .border(2.dp, Color.White, CircleShape)
            )
        }

        // ==========================================
        // 3. RETICLE & CROSSHAIR
        // ==========================================
        if (player.isAimingADS) {
            // ADS Sniper / Red Dot Scope Reticle
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                if (activeWeapon?.id == "awm") {
                    // Fullscreen Sniper Scope Reticle
                    drawCircle(Color.Black.copy(alpha = 0.85f), radius = 280.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 160.dp.toPx()))
                    drawCircle(Color(0xFFFF1744), radius = 2.5.dp.toPx(), center = Offset(cx, cy))
                    drawLine(Color(0xCC000000), Offset(cx - 280.dp.toPx(), cy), Offset(cx + 280.dp.toPx(), cy), strokeWidth = 2.dp.toPx())
                    drawLine(Color(0xCC000000), Offset(cx, cy - 280.dp.toPx()), Offset(cx, cy + 280.dp.toPx()), strokeWidth = 2.dp.toPx())
                } else {
                    // Red Dot Sight Holographic Crosshair
                    drawCircle(Color(0xFFFF1744), radius = 3.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(Color(0x88FF1744), radius = 18.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))
                }
            }
        } else {
            // Standard Hip-fire Crosshair
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val gap = 12.dp.toPx()
                val len = 10.dp.toPx()
                val stroke = 2.dp.toPx()
                val col = Color.White.copy(alpha = 0.8f)

                drawLine(col, Offset(cx - gap - len, cy), Offset(cx - gap, cy), strokeWidth = stroke)
                drawLine(col, Offset(cx + gap, cy), Offset(cx + gap + len, cy), strokeWidth = stroke)
                drawLine(col, Offset(cx, cy - gap - len), Offset(cx, cy - gap), strokeWidth = stroke)
                drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + gap + len), strokeWidth = stroke)
            }
        }

        // ==========================================
        // 4. TOP BAR: Match Status, Kill Feed & MiniMap
        // ==========================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Kill Broadcast Feed
            Column(modifier = Modifier.width(220.dp)) {
                // Alive & Kills Status Badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111722))
                        .border(1.dp, Color(0xFFE53935), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = "Alive", tint = Color(0xFF76FF03), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "ALIVE: ${gameState.aliveCount}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Default.Star, contentDescription = "Kills", tint = Color(0xFFFFB300), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${player.kills}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Kill Feed List
                for (km in gameState.killFeed.take(3)) {
                    Text(
                        text = "${km.killer} -> ${km.victim} [${km.weapon}]",
                        color = if (km.killer == "Player") Color(0xFF76FF03) else Color(0xCCFFFFFF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(vertical = 1.dp)
                            .background(Color(0x66000000), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp)
                    )
                }
            }

            // Center: Shrinking Safe Zone Timer Banner
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val sz = gameState.safeZone
                val mins = (sz.timer / 60).toInt()
                val secs = (sz.timer % 60).toInt()
                val timeStr = String.format("%02d:%02d", mins, secs)

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sz.state.name == "SHRINKING") Color(0xCCE53935) else Color(0xCC0D1B2A))
                        .border(1.dp, Color(0xFF29B6F6), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (sz.state.name == "SHRINKING") "ZONE SHRINKING: $timeStr" else "NEXT ZONE IN: $timeStr",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Notification Banner
                AnimatedVisibility(
                    visible = gameState.bannerText != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    gameState.bannerText?.let { banner ->
                        Text(
                            text = banner,
                            color = Color(0xFFFFEB3B),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .background(Color(0xAA000000), RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Right: Mini-Map and Pause Button
            Row(verticalAlignment = Alignment.Top) {
                MiniMap(
                    gameState = gameState,
                    isExpanded = isMapExpanded,
                    onToggleExpand = { isMapExpanded = !isMapExpanded }
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x99000000))
                        .testTag("pause_button")
                ) {
                    Icon(Icons.Default.Pause, contentDescription = "Pause", tint = Color.White)
                }
            }
        }

        // ==========================================
        // 5. RIGHT SIDE ACTION BUTTONS
        // ==========================================
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 28.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {

                // Top row actions: Contextual vehicle drive/exit + Parachute deploy
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (player.stance == PlayerStance.FREE_FALL) {
                        Button(
                            onClick = { player.openParachute() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                            modifier = Modifier.testTag("parachute_button")
                        ) {
                            Text("DEPLOY CHUTE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    if (player.stance == PlayerStance.DRIVING) {
                        Button(
                            onClick = { player.exitVehicle(gameState.map) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                            modifier = Modifier.testTag("vehicle_action_button")
                        ) {
                            Text("EXIT VEHICLE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    } else {
                        // Check if standing near vehicle
                        val nearVehicle = gameState.vehicles.firstOrNull {
                            !it.isDestroyed && player.position.distance2D(it.position) < 3.2f
                        }
                        if (nearVehicle != null) {
                            Button(
                                onClick = { player.enterVehicle(nearVehicle) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047)),
                                modifier = Modifier.testTag("vehicle_action_button")
                            ) {
                                Text("DRIVE ${nearVehicle.type.name.replace("_", " ")}", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Middle action buttons: Reload, Aim (ADS), Crouch, Jump
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // SPRINT TOGGLE
                    IconButton(
                        onClick = { player.isSprinting = !player.isSprinting },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (player.isSprinting) Color(0xFFE53935) else Color(0x99212121))
                            .border(1.5.dp, Color.White, CircleShape)
                            .testTag("sprint_button")
                    ) {
                        Icon(Icons.Default.DirectionsRun, contentDescription = "Sprint", tint = Color.White)
                    }

                    // CROUCH
                    IconButton(
                        onClick = { player.toggleCrouch() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (player.stance == PlayerStance.CROUCHING) Color(0xFFE53935) else Color(0x99212121))
                            .border(1.5.dp, Color.White, CircleShape)
                            .testTag("crouch_button")
                    ) {
                        Icon(Icons.Default.AirlineSeatLegroomReduced, contentDescription = "Crouch", tint = Color.White)
                    }

                    // JUMP
                    IconButton(
                        onClick = { player.jump() },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0x99212121))
                            .border(1.5.dp, Color.White, CircleShape)
                            .testTag("jump_button")
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Jump", tint = Color.White)
                    }

                    // AIM (ADS)
                    IconButton(
                        onClick = { player.isAimingADS = !player.isAimingADS },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (player.isAimingADS) Color(0xFFE53935) else Color(0x99212121))
                            .border(2.dp, Color(0xFFFF1744), CircleShape)
                            .testTag("aim_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Scope ADS", tint = Color.White)
                    }

                    // RELOAD
                    IconButton(
                        onClick = {
                            if (activeWeapon?.startReload() == true) {
                                gameState.audioEngine.playReload()
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0x99212121))
                            .border(1.5.dp, Color.White, CircleShape)
                            .testTag("reload_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Primary FIRE BUTTON (Large Red Ballistic Button) & Grenade Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Frag Grenade button
                    IconButton(
                        onClick = onThrowGrenade,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA33691E))
                            .border(1.5.dp, Color(0xFF76FF03), CircleShape)
                            .testTag("grenade_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.SportsBasketball, contentDescription = "Grenade", tint = Color.White, modifier = Modifier.size(20.dp))
                            Text("${player.fragGrenadeCount}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // BIG RED FIRE BUTTON
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD32F2F))
                            .border(3.dp, Color.White, CircleShape)
                            .clickable { onFireWeapon() }
                            .testTag("fire_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.GpsFixed,
                            contentDescription = "Fire Weapon",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }
        }

        // ==========================================
        // 6. BOTTOM BAR: Health, Armor, Weapon Slots
        // ==========================================
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {

                // Weapon Switcher Strip
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0D141E))
                        .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Primary 1
                    WeaponSlotCard(
                        name = player.primary1?.name ?: "Primary 1",
                        ammo = "${player.primary1?.currentAmmo ?: 0}/${player.primary1?.reserveAmmo ?: 0}",
                        isSelected = player.activeSlot == WeaponSlot.PRIMARY_1,
                        onClick = { player.activeSlot = WeaponSlot.PRIMARY_1 },
                        tag = "slot_primary1"
                    )

                    // Primary 2
                    WeaponSlotCard(
                        name = player.primary2?.name ?: "Primary 2",
                        ammo = "${player.primary2?.currentAmmo ?: 0}/${player.primary2?.reserveAmmo ?: 0}",
                        isSelected = player.activeSlot == WeaponSlot.PRIMARY_2,
                        onClick = { player.activeSlot = WeaponSlot.PRIMARY_2 },
                        tag = "slot_primary2"
                    )

                    // Pistol
                    WeaponSlotCard(
                        name = player.pistol?.name ?: "Sidearm",
                        ammo = "${player.pistol?.currentAmmo ?: 0}/${player.pistol?.reserveAmmo ?: 0}",
                        isSelected = player.activeSlot == WeaponSlot.PISTOL,
                        onClick = { player.activeSlot = WeaponSlot.PISTOL },
                        tag = "slot_pistol"
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Health & Armor Meters
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Medkit Quick Use Button
                    IconButton(
                        onClick = { player.useFirstAid() || player.useMedkit() },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA1E88E5))
                            .testTag("medkit_use_button")
                    ) {
                        Icon(Icons.Default.Healing, contentDescription = "Heal", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    // Energy Drink Quick Use
                    IconButton(
                        onClick = { player.useEnergyDrink() },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xAAFF8F00))
                            .testTag("energy_drink_button")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = "Boost", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    // Health Bar
                    Column(modifier = Modifier.width(180.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("HEALTH", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("${player.health.toInt()}/100", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { (player.health / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (player.health > 40f) Color(0xFF76FF03) else Color(0xFFE53935),
                            trackColor = Color(0x66000000)
                        )
                    }

                    // Armor / Vest Bar
                    Column(modifier = Modifier.width(100.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("VEST Lv${player.vestLevel}", color = Color(0xFF29B6F6), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("${player.vestArmor.toInt()}", color = Color(0xFF29B6F6), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { if (player.vestArmor > 0) (player.vestArmor / 250f).coerceIn(0f, 1f) else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFF29B6F6),
                            trackColor = Color(0x66000000)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeaponSlotCard(
    name: String,
    ammo: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .width(115.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) Color(0xAAE53935) else Color(0x66212121))
            .border(1.dp, if (isSelected) Color.White else Color.Transparent, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        Column {
            Text(
                text = name,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = ammo,
                color = if (isSelected) Color(0xFFFFEB3B) else Color.LightGray,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
