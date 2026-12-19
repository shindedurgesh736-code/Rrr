package com.example.engine.graphics

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import com.example.engine.math.Mat4
import com.example.engine.math.Vec3
import com.example.game.entities.BotState
import com.example.game.entities.PlayerStance
import com.example.game.entities.VehicleType
import com.example.game.state.GameScreen
import com.example.game.state.GameState
import com.example.game.world.StructureType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class GameRenderer(private val gameState: GameState) : GLSurfaceView.Renderer {
    private var litShader: Shader? = null
    private var unlitShader: Shader? = null
    val particleSystem = ParticleSystem()

    // Meshes
    private var terrainMesh: Mesh? = null
    private var waterMesh: Mesh? = null
    private var boxMesh: Mesh? = null
    private var cylinderMesh: Mesh? = null
    private var treeTrunkMesh: Mesh? = null
    private var treeCanopyMesh: Mesh? = null
    private var parachuteMesh: Mesh? = null
    private var zoneMesh: Mesh? = null

    // Character body part meshes
    private var charHeadMesh: Mesh? = null
    private var charTorsoMesh: Mesh? = null
    private var charLimbMesh: Mesh? = null
    private var charHelmetMesh: Mesh? = null

    // Matrices
    private val projMatrix = Mat4()
    private val viewMatrix = Mat4()
    private val viewProjMatrix = Mat4()
    private val modelMatrix = Mat4()
    private val mvpMatrix = Mat4()

    private var screenWidth: Int = 1920
    private var screenHeight: Int = 1080
    private var animTime: Float = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // Shaders
        litShader = Shader(Shader.LIT_VERTEX_SHADER, Shader.LIT_FRAGMENT_SHADER)
        unlitShader = Shader(Shader.UNLIT_VERTEX_SHADER, Shader.UNLIT_FRAGMENT_SHADER)
        particleSystem.init()

        // Build 3D Primitives
        boxMesh = MeshGenerator.createBox(1f, 1f, 1f, 0.6f, 0.6f, 0.6f)
        cylinderMesh = MeshGenerator.createCylinder(0.5f, 1f, 16, 0.5f, 0.5f, 0.5f)
        treeTrunkMesh = MeshGenerator.createCylinder(0.35f, 4.5f, 8, 0.38f, 0.25f, 0.15f)
        treeCanopyMesh = MeshGenerator.createCone(2.8f, 6.5f, 8, 0.15f, 0.42f, 0.18f)
        parachuteMesh = MeshGenerator.createParachuteDome(4.2f)
        zoneMesh = MeshGenerator.createZoneCylinder(1f, height = 120f)
        waterMesh = MeshGenerator.createWaterMesh(gameState.map.worldSize * 1.5f)

        // Character Parts
        charHeadMesh = MeshGenerator.createBox(0.32f, 0.32f, 0.32f, 0.85f, 0.75f, 0.65f)
        charHelmetMesh = MeshGenerator.createBox(0.36f, 0.24f, 0.36f, 0.15f, 0.16f, 0.18f)
        charTorsoMesh = MeshGenerator.createBox(0.48f, 0.72f, 0.28f, 0.22f, 0.24f, 0.22f)
        charLimbMesh = MeshGenerator.createBox(0.18f, 0.65f, 0.18f, 0.20f, 0.22f, 0.20f)

        // Build Terrain Mesh
        terrainMesh = MeshGenerator.createTerrainMesh(
            gridSize = 75,
            worldSize = gameState.map.worldSize,
            heightFunc = { x, z -> gameState.map.getHeight(x, z) }
        )
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val dt = 0.016f
        animTime += dt
        particleSystem.update(dt)

        // Clear Color (Atmospheric Sky)
        GLES20.glClearColor(0.32f, 0.45f, 0.58f, 1.0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = screenWidth.toFloat() / screenHeight.coerceAtLeast(1)

        val cameraPos: Vec3
        val cameraTarget: Vec3

        if (gameState.screen == GameScreen.LOBBY || gameState.screen == GameScreen.ARMORY) {
            // Lobby studio camera
            val camAngle = animTime * 0.15f
            cameraPos = Vec3(sin(camAngle) * 3.4f, 1.35f, cos(camAngle) * 3.4f)
            cameraTarget = Vec3(0f, 0.95f, 0f)
            val fov = 50f
            val proj = Mat4.perspective(fov, aspect, 0.1f, 100f)
            projMatrix.set(proj)
        } else {
            // In-game Match / Training camera
            val player = gameState.player

            if (player.stance == PlayerStance.DRIVING && player.currentVehicle != null) {
                // Vehicle chase cam
                val v = player.currentVehicle!!
                val rad = Math.toRadians(v.rotationY.toDouble()).toFloat()
                val dist = 6.2f
                val h = 2.4f
                cameraPos = Vec3(
                    v.position.x - sin(rad) * dist,
                    v.position.y + h,
                    v.position.z - cos(rad) * dist
                )
                cameraTarget = Vec3(v.position.x, v.position.y + 1.1f, v.position.z)
                val proj = Mat4.perspective(68f, aspect, 0.2f, 350f)
                projMatrix.set(proj)
            } else if (player.isAimingADS) {
                // First person ADS Scope
                val radYaw = Math.toRadians(player.yaw.toDouble()).toFloat()
                val radPitch = Math.toRadians(player.pitch.toDouble()).toFloat()
                val forward = Vec3(
                    sin(radYaw) * cos(radPitch),
                    sin(radPitch),
                    cos(radYaw) * cos(radPitch)
                ).normalize()

                cameraPos = Vec3(player.position.x, player.position.y + 1.55f, player.position.z)
                cameraTarget = cameraPos.add(forward.mul(20f))

                // Zoom fov based on weapon
                val zoomFov = when (player.activeWeapon?.id) {
                    "awm" -> 16f
                    "m4" -> 36f
                    else -> 48f
                }
                val proj = Mat4.perspective(zoomFov, aspect, 0.1f, 400f)
                projMatrix.set(proj)
            } else {
                // Third person over-the-shoulder camera
                val radYaw = Math.toRadians(player.yaw.toDouble()).toFloat()
                val radPitch = Math.toRadians(player.pitch.toDouble()).toFloat()
                val forward = Vec3(
                    sin(radYaw) * cos(radPitch),
                    sin(radPitch),
                    cos(radYaw) * cos(radPitch)
                ).normalize()

                val right = Vec3(cos(radYaw), 0f, -sin(radYaw)).normalize()

                val camDist = if (player.stance == PlayerStance.FREE_FALL) 5.5f else 3.4f
                val shoulderOffset = 0.42f
                val eyeH = if (player.stance == PlayerStance.CROUCHING) 1.0f else 1.55f

                val headPos = Vec3(player.position.x, player.position.y + eyeH, player.position.z)
                cameraPos = headPos
                    .sub(forward.mul(camDist))
                    .add(right.mul(shoulderOffset))
                    .add(0f, 0.25f, 0f)

                cameraTarget = headPos.add(forward.mul(10f)).add(right.mul(shoulderOffset))
                val proj = Mat4.perspective(64f, aspect, 0.2f, 380f)
                projMatrix.set(proj)
            }
        }

        val view = Mat4.lookAt(cameraPos, cameraTarget, Vec3.UP)
        viewMatrix.set(view)
        val vp = Mat4.multiply(projMatrix, viewMatrix)
        viewProjMatrix.set(vp)

        val shader = litShader ?: return
        shader.use()

        // Set Lighting Uniforms
        GLES20.glUniform3f(shader.getUniformLocation("u_CameraPos"), cameraPos.x, cameraPos.y, cameraPos.z)
        GLES20.glUniform3f(shader.getUniformLocation("u_LightDir"), 0.5f, 0.85f, 0.3f)
        GLES20.glUniform3f(shader.getUniformLocation("u_LightColor"), 1.0f, 0.98f, 0.92f)
        GLES20.glUniform3f(shader.getUniformLocation("u_AmbientColor"), 0.38f, 0.42f, 0.48f)
        GLES20.glUniform3f(shader.getUniformLocation("u_FogColor"), 0.38f, 0.50f, 0.62f)
        GLES20.glUniform1f(shader.getUniformLocation("u_FogStart"), 70f)
        GLES20.glUniform1f(shader.getUniformLocation("u_FogEnd"), 260f)
        GLES20.glUniform1f(shader.getUniformLocation("u_Alpha"), 1.0f)
        GLES20.glUniform4f(shader.getUniformLocation("u_Tint"), 1f, 1f, 1f, 1f)

        if (gameState.screen == GameScreen.LOBBY || gameState.screen == GameScreen.ARMORY) {
            renderLobbySoldier(shader)
            return
        }

        // Render Island Terrain
        renderMesh(terrainMesh, Mat4(), shader, 1f, 1f, 1f)

        // Render Water Plane
        renderMesh(waterMesh, Mat4(), shader, 1f, 1f, 1f)

        // Render World Structures
        renderStructures(shader)

        // Render Loot Items
        renderLootItems(shader)

        // Render Vehicles
        renderVehicles(shader)

        // Render Bots
        renderBots(shader)

        // Render Player (unless in 1st person ADS)
        if (!gameState.player.isAimingADS && gameState.player.stance != PlayerStance.DRIVING) {
            renderSoldier(
                shader,
                gameState.player.position,
                gameState.player.yaw,
                gameState.player.walkAnimTimer,
                gameState.player.stance,
                isPlayer = true,
                weaponId = gameState.player.activeWeapon?.id ?: "m4"
            )
        }

        // Render Supply Drops
        renderSupplyDrops(shader)

        // Render Shrinking Safe Zone
        renderSafeZone(shader)

        // Render Particles
        particleSystem.render(shader, viewProjMatrix)
    }

    private fun renderMesh(mesh: Mesh?, model: Mat4, shader: Shader, r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f) {
        if (mesh == null) return
        val mvp = Mat4.multiply(viewProjMatrix, model)
        GLES20.glUniformMatrix4fv(shader.getUniformLocation("u_MVPMatrix"), 1, false, mvp.data, 0)
        GLES20.glUniformMatrix4fv(shader.getUniformLocation("u_ModelMatrix"), 1, false, model.data, 0)
        GLES20.glUniform4f(shader.getUniformLocation("u_Tint"), r, g, b, a)
        mesh.draw(shader)
    }

    private fun renderStructures(shader: Shader) {
        val bMesh = boxMesh ?: return
        val tTrunk = treeTrunkMesh ?: return
        val tCanopy = treeCanopyMesh ?: return

        for (s in gameState.map.structures) {
            when (s.type) {
                StructureType.TREE -> {
                    // Tree trunk
                    val mTrunk = Mat4()
                        .translate(s.position.x, s.position.y + 2.2f, s.position.z)
                    renderMesh(tTrunk, mTrunk, shader, 0.45f, 0.3f, 0.18f)

                    // Tree canopy
                    val mCanopy = Mat4()
                        .translate(s.position.x, s.position.y + 3.8f, s.position.z)
                        .rotate(s.rotationY, 0f, 1f, 0f)
                    renderMesh(tCanopy, mCanopy, shader, s.colorR, s.colorG, s.colorB)
                }

                StructureType.WATCHTOWER -> {
                    // 4 legs
                    val hs = s.size.x * 0.4f
                    for (dx in listOf(-hs, hs)) {
                        for (dz in listOf(-hs, hs)) {
                            val leg = Mat4()
                                .translate(s.position.x + dx, s.position.y + s.size.y / 2f, s.position.z + dz)
                                .scale(0.35f, s.size.y, 0.35f)
                            renderMesh(bMesh, leg, shader, 0.3f, 0.3f, 0.32f)
                        }
                    }
                    // Platform & cabin
                    val cabin = Mat4()
                        .translate(s.position.x, s.position.y + s.size.y - 1.2f, s.position.z)
                        .scale(s.size.x, 2.4f, s.size.z)
                    renderMesh(bMesh, cabin, shader, 0.42f, 0.45f, 0.45f)
                }

                StructureType.RADAR_STATION -> {
                    // Base building
                    val base = Mat4()
                        .translate(s.position.x, s.position.y + s.size.y * 0.35f, s.position.z)
                        .scale(s.size.x, s.size.y * 0.7f, s.size.z)
                    renderMesh(bMesh, base, shader, s.colorR, s.colorG, s.colorB)

                    // Rotating radar dish on top
                    val dish = Mat4()
                        .translate(s.position.x, s.position.y + s.size.y, s.position.z)
                        .rotate(animTime * 45f, 0f, 1f, 0f)
                        .scale(6.5f, 1.2f, 0.6f)
                    renderMesh(bMesh, dish, shader, 0.9f, 0.2f, 0.2f)
                }

                else -> {
                    // Standard building / warehouse / crate / container
                    val m = Mat4()
                        .translate(s.position.x, s.position.y + s.size.y / 2f, s.position.z)
                        .rotate(s.rotationY, 0f, 1f, 0f)
                        .scale(s.size.x, s.size.y, s.size.z)
                    renderMesh(bMesh, m, shader, s.colorR, s.colorG, s.colorB)
                }
            }
        }
    }

    private fun renderLootItems(shader: Shader) {
        val bMesh = boxMesh ?: return
        for (loot in gameState.lootItems) {
            if (loot.isCollected) continue
            val hover = sin(animTime * 3.5f + loot.id) * 0.15f
            val (r, g, b) = loot.colorRGB

            // Floating rotating box model
            val m = Mat4()
                .translate(loot.position.x, loot.position.y + 0.35f + hover, loot.position.z)
                .rotate(animTime * 60f + loot.id * 20f, 0f, 1f, 0f)
                .scale(0.55f, 0.35f, 0.55f)
            renderMesh(bMesh, m, shader, r, g, b)

            // Vertical light beam beacon
            val beam = Mat4()
                .translate(loot.position.x, loot.position.y + 2.5f, loot.position.z)
                .scale(0.08f, 4.5f, 0.08f)
            renderMesh(bMesh, beam, shader, r, g, b, 0.35f)
        }
    }

    private fun renderVehicles(shader: Shader) {
        val bMesh = boxMesh ?: return
        val cyl = cylinderMesh ?: return

        for (v in gameState.vehicles) {
            val rotY = v.rotationY

            when (v.type) {
                VehicleType.MILITARY_JEEP -> {
                    // Jeep body chassis (Dark Olive Military Green)
                    val body = Mat4()
                        .translate(v.position.x, v.position.y + 0.6f, v.position.z)
                        .rotate(rotY, 0f, 1f, 0f)
                        .scale(2.2f, 0.9f, 4.2f)
                    renderMesh(bMesh, body, shader, 0.24f, 0.34f, 0.22f)

                    // Windshield & roof rollcage
                    val cabin = Mat4()
                        .translate(v.position.x, v.position.y + 1.35f, v.position.z)
                        .rotate(rotY, 0f, 1f, 0f)
                        .scale(2.0f, 0.8f, 2.2f)
                    renderMesh(bMesh, cabin, shader, 0.18f, 0.22f, 0.18f)

                    // 4 Wheels
                    for (wx in listOf(-1.15f, 1.15f)) {
                        for (wz in listOf(-1.3f, 1.3f)) {
                            val wheel = Mat4()
                                .translate(v.position.x, v.position.y + 0.35f, v.position.z)
                                .rotate(rotY, 0f, 1f, 0f)
                                .translate(wx, 0f, wz)
                                .rotate(90f, 0f, 0f, 1f)
                                .scale(0.7f, 0.32f, 0.7f)
                            renderMesh(cyl, wheel, shader, 0.1f, 0.1f, 0.1f)
                        }
                    }
                }

                VehicleType.SPORTS_CAR -> {
                    // Sports Buggy / Car (Crimson Red & Black)
                    val body = Mat4()
                        .translate(v.position.x, v.position.y + 0.45f, v.position.z)
                        .rotate(rotY, 0f, 1f, 0f)
                        .scale(2.0f, 0.6f, 3.8f)
                    renderMesh(bMesh, body, shader, 0.85f, 0.12f, 0.15f)

                    // Cockpit glass
                    val glass = Mat4()
                        .translate(v.position.x, v.position.y + 0.85f, v.position.z)
                        .rotate(rotY, 0f, 1f, 0f)
                        .scale(1.7f, 0.5f, 1.8f)
                    renderMesh(bMesh, glass, shader, 0.1f, 0.12f, 0.15f)

                    // Rear spoiler
                    val spoiler = Mat4()
                        .translate(v.position.x, v.position.y + 0.95f, v.position.z)
                        .rotate(rotY, 0f, 1f, 0f)
                        .translate(0f, 0f, -1.6f)
                        .scale(2.1f, 0.1f, 0.4f)
                    renderMesh(bMesh, spoiler, shader, 0.1f, 0.1f, 0.1f)

                    // Wheels
                    for (wx in listOf(-1.05f, 1.05f)) {
                        for (wz in listOf(-1.2f, 1.2f)) {
                            val wheel = Mat4()
                                .translate(v.position.x, v.position.y + 0.28f, v.position.z)
                                .rotate(rotY, 0f, 1f, 0f)
                                .translate(wx, 0f, wz)
                                .rotate(90f, 0f, 0f, 1f)
                                .scale(0.6f, 0.25f, 0.6f)
                            renderMesh(cyl, wheel, shader, 0.12f, 0.12f, 0.12f)
                        }
                    }
                }

                VehicleType.MOTORCYCLE -> {
                    // Combat Bike frame (Dark Titanium)
                    val frame = Mat4()
                        .translate(v.position.x, v.position.y + 0.55f, v.position.z)
                        .rotate(rotY, 0f, 1f, 0f)
                        .scale(0.5f, 0.6f, 2.4f)
                    renderMesh(bMesh, frame, shader, 0.25f, 0.28f, 0.32f)

                    // Dual wheels
                    for (wz in listOf(-0.9f, 0.9f)) {
                        val wheel = Mat4()
                            .translate(v.position.x, v.position.y + 0.35f, v.position.z)
                            .rotate(rotY, 0f, 1f, 0f)
                            .translate(0f, 0f, wz)
                            .rotate(90f, 0f, 0f, 1f)
                            .scale(0.75f, 0.2f, 0.75f)
                        renderMesh(cyl, wheel, shader, 0.08f, 0.08f, 0.08f)
                    }
                }
            }
        }
    }

    private fun renderBots(shader: Shader) {
        for (bot in gameState.bots) {
            if (!bot.isAlive) continue
            renderSoldier(
                shader,
                bot.position,
                bot.yaw,
                bot.walkAnimTimer,
                if (bot.state == BotState.PARACHUTING) PlayerStance.PARACHUTING else PlayerStance.STANDING,
                isPlayer = false,
                weaponId = bot.weapon.id
            )
        }
    }

    private fun renderSoldier(
        shader: Shader,
        pos: Vec3,
        yaw: Float,
        walkAnim: Float,
        stance: PlayerStance,
        isPlayer: Boolean,
        weaponId: String
    ) {
        val head = charHeadMesh ?: return
        val helmet = charHelmetMesh ?: return
        val torso = charTorsoMesh ?: return
        val limb = charLimbMesh ?: return
        val box = boxMesh ?: return

        val stride = sin(walkAnim) * 28f
        val crouchOffset = if (stance == PlayerStance.CROUCHING) -0.4f else 0f

        // Soldier base orientation
        val root = Mat4()
            .translate(pos.x, pos.y + crouchOffset, pos.z)
            .rotate(yaw, 0f, 1f, 0f)

        // 1. Torso / Tactical Vest
        val mTorso = Mat4.multiply(
            root,
            Mat4().translate(0f, 1.1f, 0f)
        )
        val vestColor = if (isPlayer) Triple(0.18f, 0.20f, 0.22f) else Triple(0.32f, 0.22f, 0.18f)
        renderMesh(torso, mTorso, shader, vestColor.first, vestColor.second, vestColor.third)

        // 2. Head
        val mHead = Mat4.multiply(
            root,
            Mat4().translate(0f, 1.62f, 0f)
        )
        renderMesh(head, mHead, shader, 0.88f, 0.74f, 0.62f)

        // 3. Tactical Helmet with Glowing Red Visor (Signature Ultron style!)
        val mHelmet = Mat4.multiply(
            root,
            Mat4().translate(0f, 1.72f, 0.02f)
        )
        renderMesh(helmet, mHelmet, shader, 0.12f, 0.12f, 0.14f)

        // Glowing red visor
        val mVisor = Mat4.multiply(
            root,
            Mat4().translate(0f, 1.62f, 0.18f).scale(0.24f, 0.06f, 0.05f)
        )
        renderMesh(box, mVisor, shader, 1.0f, 0.15f, 0.15f)

        // 4. Arms holding weapon
        val mLeftArm = Mat4.multiply(
            root,
            Mat4().translate(-0.32f, 1.0f, 0.18f).rotate(40f, 1f, 0f, 0f)
        )
        renderMesh(limb, mLeftArm, shader, 0.25f, 0.26f, 0.28f)

        val mRightArm = Mat4.multiply(
            root,
            Mat4().translate(0.32f, 1.0f, 0.28f).rotate(65f, 1f, 0f, 0f)
        )
        renderMesh(limb, mRightArm, shader, 0.25f, 0.26f, 0.28f)

        // 5. Equipped Weapon Model in hands
        val mWeapon = Mat4.multiply(
            root,
            Mat4().translate(0.12f, 1.15f, 0.45f).scale(0.12f, 0.18f, 0.85f)
        )
        val wColor = when (weaponId) {
            "awm" -> Triple(0.2f, 0.35f, 0.22f) // Sniper Green
            "shotgun" -> Triple(0.35f, 0.25f, 0.18f) // Shotgun wood/black
            else -> Triple(0.12f, 0.12f, 0.14f) // Tactical Black M4/Vector
        }
        renderMesh(box, mWeapon, shader, wColor.first, wColor.second, wColor.third)

        // 6. Animated Legs
        val mLeftLeg = Mat4.multiply(
            root,
            Mat4().translate(-0.16f, 0.42f, 0f).rotate(stride, 1f, 0f, 0f)
        )
        renderMesh(limb, mLeftLeg, shader, 0.18f, 0.20f, 0.22f)

        val mRightLeg = Mat4.multiply(
            root,
            Mat4().translate(0.16f, 0.42f, 0f).rotate(-stride, 1f, 0f, 0f)
        )
        renderMesh(limb, mRightLeg, shader, 0.18f, 0.20f, 0.22f)

        // 7. Parachute Canopy if parachuting
        if (stance == PlayerStance.PARACHUTING) {
            val chute = parachuteMesh ?: return
            val mChute = Mat4.multiply(
                root,
                Mat4().translate(0f, 4.2f, 0f)
            )
            renderMesh(chute, mChute, shader, 1f, 1f, 1f)
        }
    }

    private fun renderLobbySoldier(shader: Shader) {
        val bMesh = boxMesh ?: return
        // Podium
        val podium = Mat4().translate(0f, -0.1f, 0f).scale(2.5f, 0.2f, 2.5f)
        renderMesh(bMesh, podium, shader, 0.12f, 0.14f, 0.18f)

        // 3D Soldier holding Assault Rifle with subtle idle breathing
        val idleBreath = sin(animTime * 2.0f) * 0.02f
        renderSoldier(
            shader,
            Vec3(0f, 0f + idleBreath, 0f),
            yaw = 180f,
            walkAnim = 0f,
            stance = PlayerStance.STANDING,
            isPlayer = true,
            weaponId = "m4"
        )
    }

    private fun renderSupplyDrops(shader: Shader) {
        val bMesh = boxMesh ?: return
        val chute = parachuteMesh ?: return

        for (drop in gameState.supplyDrops) {
            // Care package crate
            val crate = Mat4()
                .translate(drop.position.x, drop.position.y + 0.8f, drop.position.z)
                .scale(1.6f, 1.6f, 1.6f)
            renderMesh(bMesh, crate, shader, 0.85f, 0.18f, 0.18f) // Military Red Airdrop

            // Red parachute if still falling
            if (drop.parachuteActive) {
                val mChute = Mat4()
                    .translate(drop.position.x, drop.position.y + 4.8f, drop.position.z)
                renderMesh(chute, mChute, shader, 0.95f, 0.2f, 0.2f)
            } else if (drop.smokeTimer > 0f) {
                // Emit red smoke flare particles
                particleSystem.emitAirdropSmoke(drop.position)
            }
        }
    }

    private fun renderSafeZone(shader: Shader) {
        val zMesh = zoneMesh ?: return
        val sz = gameState.safeZone

        // Draw Blue Zone cylindrical forcefield
        val model = Mat4()
            .translate(sz.currentCenterX, 0f, sz.currentCenterZ)
            .scale(sz.currentRadius, 1f, sz.currentRadius)
        renderMesh(zMesh, model, shader, 0.15f, 0.65f, 1.0f, 0.5f)
    }
}
