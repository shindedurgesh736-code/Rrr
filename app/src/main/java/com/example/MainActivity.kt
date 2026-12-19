package com.example

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.engine.graphics.GameRenderer
import com.example.game.audio.GameAudioEngine
import com.example.game.state.GameScreen
import com.example.game.state.GameState
import com.example.ui.components.ArmoryScreen
import com.example.ui.components.GameHUD
import com.example.ui.components.LobbyScreen
import com.example.ui.components.VictoryScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private lateinit var audioEngine: GameAudioEngine
    private lateinit var gameState: GameState
    private lateinit var renderer: GameRenderer
    private var glSurfaceView: GLSurfaceView? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep screen on during 3D gaming
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        audioEngine = GameAudioEngine()
        gameState = GameState(audioEngine)
        renderer = GameRenderer(gameState)
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

        setContent {
            MyApplicationTheme {
                MainGameApp(
                    gameState = gameState,
                    renderer = renderer,
                    onSurfaceViewCreated = { glSurfaceView = it },
                    onVibrate = { triggerVibration() },
                    onExitApp = { finish() }
                )
            }
        }

        window.decorView.post {
            hideSystemBars()
        }
    }

    private fun triggerVibration() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(35)
            }
        } catch (_: Exception) {}
    }

    private fun hideSystemBars() {
        try {
            val decor = window.peekDecorView() ?: window.decorView ?: return
            val controller = WindowCompat.getInsetsController(window, decor)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } catch (_: Exception) {}
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    override fun onResume() {
        super.onResume()
        glSurfaceView?.onResume()
        hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        glSurfaceView?.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        audioEngine.release()
    }
}

@Composable
fun MainGameApp(
    gameState: GameState,
    renderer: GameRenderer,
    onSurfaceViewCreated: (GLSurfaceView) -> Unit,
    onVibrate: () -> Unit,
    onExitApp: () -> Unit
) {
    var currentScreen by remember { mutableStateOf(gameState.screen) }

    // Game loop running with Android frame ticker
    var lastFrameTime by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastFrameTime > 0) {
                    val dt = ((frameTimeNanos - lastFrameTime) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
                    gameState.update(dt)
                    if (currentScreen != gameState.screen) {
                        currentScreen = gameState.screen
                    }
                }
                lastFrameTime = frameTimeNanos
            }
        }
    }

    // Android Back Handler
    BackHandler {
        when (gameState.screen) {
            GameScreen.LOBBY -> onExitApp()
            GameScreen.ARMORY -> {
                gameState.screen = GameScreen.LOBBY
                currentScreen = GameScreen.LOBBY
            }
            GameScreen.MATCH, GameScreen.TRAINING -> {
                gameState.screen = GameScreen.LOBBY
                currentScreen = GameScreen.LOBBY
            }
            GameScreen.VICTORY, GameScreen.DEFEAT -> {
                gameState.screen = GameScreen.LOBBY
                currentScreen = GameScreen.LOBBY
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. OpenGL ES 3D Surface View Background
        AndroidView(
            factory = { context ->
                GLSurfaceView(context).apply {
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    onSurfaceViewCreated(this)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Jetpack Compose UI Overlay based on active screen
        when (currentScreen) {
            GameScreen.LOBBY -> {
                LobbyScreen(
                    gameState = gameState,
                    onStartMatch = {
                        gameState.startNewMatch(botCount = 49)
                        currentScreen = GameScreen.MATCH
                    },
                    onStartTraining = {
                        gameState.startTrainingMode()
                        currentScreen = GameScreen.TRAINING
                    },
                    onOpenArmory = {
                        gameState.screen = GameScreen.ARMORY
                        currentScreen = GameScreen.ARMORY
                    }
                )
            }

            GameScreen.ARMORY -> {
                ArmoryScreen(
                    gameState = gameState,
                    onBackToLobby = {
                        gameState.screen = GameScreen.LOBBY
                        currentScreen = GameScreen.LOBBY
                    }
                )
            }

            GameScreen.MATCH, GameScreen.TRAINING -> {
                GameHUD(
                    gameState = gameState,
                    onFireWeapon = {
                        val fired = gameState.firePlayerWeapon()
                        if (fired) {
                            onVibrate()
                            // Emit muzzle flash in 3D
                            val eyePos = gameState.player.position.add(0f, 1.4f, 0f)
                            val radYaw = Math.toRadians(gameState.player.yaw.toDouble()).toFloat()
                            val forward = com.example.engine.math.Vec3(
                                kotlin.math.sin(radYaw),
                                0f,
                                kotlin.math.cos(radYaw)
                            )
                            renderer.particleSystem.emitMuzzleFlash(eyePos.add(forward.mul(0.6f)), forward)
                        }
                    },
                    onThrowGrenade = {
                        gameState.throwGrenade()
                    },
                    onPause = {
                        gameState.screen = GameScreen.LOBBY
                        currentScreen = GameScreen.LOBBY
                    }
                )
            }

            GameScreen.VICTORY -> {
                VictoryScreen(
                    gameState = gameState,
                    isVictory = true,
                    onPlayAgain = {
                        gameState.startNewMatch(botCount = 49)
                        currentScreen = GameScreen.MATCH
                    },
                    onReturnToLobby = {
                        gameState.screen = GameScreen.LOBBY
                        currentScreen = GameScreen.LOBBY
                    }
                )
            }

            GameScreen.DEFEAT -> {
                VictoryScreen(
                    gameState = gameState,
                    isVictory = false,
                    onPlayAgain = {
                        gameState.startNewMatch(botCount = 49)
                        currentScreen = GameScreen.MATCH
                    },
                    onReturnToLobby = {
                        gameState.screen = GameScreen.LOBBY
                        currentScreen = GameScreen.LOBBY
                    }
                )
            }
        }
    }
}
