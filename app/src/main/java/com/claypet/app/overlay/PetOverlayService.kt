package com.claypet.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.claypet.app.MainActivity
import com.claypet.app.model.*
import com.claypet.app.ui.components.ClayPet3DCanvas
import kotlinx.coroutines.*
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Android System Screen Overlay Service (`SYSTEM_ALERT_WINDOW`):
 * - [수정 2] 강아지, 고양이, 도마뱀이 홈 화면 위에서 멈춰있지 않고 상하좌우 자유롭게 돌아다니도록 개선!
 *   (배터리 충전 중이더라도 한 자리에 고정되지 않고 화면 곳곳을 활발히 걸어 다님)
 * - [수정 3] 동물이 너무 작지 않도록 앱 아이콘의 1.5~2배 크기(108.dp 펫 크기, 120.dp 윈도우)로 확대!
 * - 터치 시 애교 반응, 길게 눌러 드래그 시 목덜미가 들려 원하는 위치로 이동, 더블 탭 시 30초간 터치 통과(Ghost Mode).
 */
class PetOverlayService : LifecycleService(), SavedStateRegistryOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private lateinit var windowParams: WindowManager.LayoutParams
    private var composeView: ComposeView? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var audioManager: AudioManager? = null

    @Volatile
    private var isBeingDraggedByUser = false
    private val facingDirectionState = mutableFloatStateOf(1f)
    private val isActivelyWalkingState = mutableStateOf(true)

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 85)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = ((level * 100f) / scale).roundToInt()

            PetRepository.updateOverlayState { state ->
                state.copy(batteryPct = pct)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        PetRepository.init(this)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        startForeground(NOTIFICATION_ID, createNotification())
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

        setupOverlayWindow()
        startAutonomousRoamingLoop()
    }

    private fun setupOverlayWindow() {
        val density = resources.displayMetrics.density
        // 1.5x ~ 2x App Icon Size: 120dp window container, 108dp 3D clay pet
        val boxPx = (120 * density).roundToInt()
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        windowParams = WindowManager.LayoutParams(
            boxPx,
            boxPx,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenW * 0.45f).roundToInt()
            y = (screenH * 0.55f).roundToInt()
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@PetOverlayService)
            setViewTreeSavedStateRegistryOwner(this@PetOverlayService)
            setContent {
                OverlayPetWidget(
                    isWalking = isActivelyWalkingState.value,
                    facingDirection = facingDirectionState.floatValue,
                    onDragStateChange = { dragging ->
                        isBeingDraggedByUser = dragging
                    },
                    onMoveBy = { dx, dy ->
                        val maxW = (resources.displayMetrics.widthPixels - windowParams.width).coerceAtLeast(0)
                        val maxH = (resources.displayMetrics.heightPixels - windowParams.height).coerceAtLeast(0)
                        windowParams.x = (windowParams.x + dx.roundToInt()).coerceIn(0, maxW)
                        windowParams.y = (windowParams.y + dy.roundToInt()).coerceIn(36, maxH)
                        runCatching { windowManager.updateViewLayout(this, windowParams) }
                    },
                    onActivateGhostMode = {
                        activateGhostPassThroughMode()
                    }
                )
            }
        }

        composeView = view
        runCatching {
            windowManager.addView(view, windowParams)
            val activeSpecies = PetRepository.overlayState.value.activeSpecies
            val rolledToy = PetRepository.rollOccasionalToyCarry(activeSpecies)
            PetRepository.updateOverlayState {
                it.copy(
                    screenPlayEnabled = true,
                    currentCarriedToyName = rolledToy
                )
            }
        }
    }

    private fun activateGhostPassThroughMode() {
        val view = composeView ?: return
        windowParams.flags = windowParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        runCatching { windowManager.updateViewLayout(view, windowParams) }

        serviceScope.launch {
            for (sec in 30 downTo 1) {
                PetRepository.updateOverlayState {
                    it.copy(isGhostMode = true, ghostModeRemainingSec = sec)
                }
                delay(1000L)
            }
            windowParams.flags = windowParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            runCatching { windowManager.updateViewLayout(view, windowParams) }
            PetRepository.updateOverlayState {
                it.copy(isGhostMode = false, ghostModeRemainingSec = 0)
            }
        }
    }

    /**
     * Smooth 2D floating-point waypoint navigation so Dog, Cat, and Gecko continuously walk around
     * the home screen instead of standing still.
     */
    private fun startAutonomousRoamingLoop() {
        serviceScope.launch {
            val density = resources.displayMetrics.density
            var posX = windowParams.x.toFloat()
            var posY = windowParams.y.toFloat()
            var targetX = posX + 180f
            var targetY = posY - 140f
            var pauseTicks = 0

            while (isActive) {
                val view = composeView
                if (view != null) {
                    val state = PetRepository.overlayState.value
                    val config = PetRepository.customizations.value[state.activeSpecies]
                    val screenW = resources.displayMetrics.widthPixels
                    val screenH = resources.displayMetrics.heightPixels
                    val maxW = (screenW - windowParams.width).coerceAtLeast(100)
                    val maxH = (screenH - windowParams.height - (32 * density).roundToInt()).coerceAtLeast(150)
                    val minY = (48 * density).roundToInt()

                    val realMusicActive = audioManager?.isMusicActive == true
                    if (realMusicActive != state.isMusicPlayingSimulated) {
                        PetRepository.updateOverlayState { it.copy(isMusicPlayingSimulated = realMusicActive) }
                    }

                    if (isBeingDraggedByUser) {
                        posX = windowParams.x.toFloat()
                        posY = windowParams.y.toFloat()
                        isActivelyWalkingState.value = false
                    } else if (pauseTicks > 0) {
                        pauseTicks--
                        isActivelyWalkingState.value = false
                    } else {
                        val dx = targetX - posX
                        val dy = targetY - posY
                        val dist = hypot(dx, dy)

                        if (dist < 14f) {
                            // Reached waypoint: pause briefly (0.8s ~ 1.8s), then pick a new destination across the home screen
                            pauseTicks = if (config?.personality == PetPersonality.ACTIVE) 18 else 36
                            if (state.activeSpecies == PetSpecies.GECKO) {
                                // Gecko roams both along the screen edges and across upper/lower zones
                                val edgeChoice = Random.nextInt(4)
                                targetX = when (edgeChoice) {
                                    0 -> Random.nextInt(0, (maxW * 0.25f).roundToInt().coerceAtLeast(1)).toFloat()
                                    1 -> Random.nextInt((maxW * 0.75f).roundToInt(), maxW.coerceAtLeast(1)).toFloat()
                                    else -> Random.nextInt(16, (maxW - 16).coerceAtLeast(20)).toFloat()
                                }
                                targetY = Random.nextInt(minY, maxH.coerceAtLeast(minY + 10)).toFloat()
                            } else {
                                // Dog & Cat freely roam all over the home screen (X and Y)
                                targetX = Random.nextInt(16, (maxW - 16).coerceAtLeast(20)).toFloat()
                                targetY = Random.nextInt(minY, maxH.coerceAtLeast(minY + 10)).toFloat()
                            }
                        } else {
                            isActivelyWalkingState.value = true
                            val baseSpeedPx = 3.2f * density * (config?.personality?.speedMultiplier ?: 1.1f)
                            val angle = atan2(dy, dx)
                            facingDirectionState.floatValue = if (cos(angle) >= 0f) 1f else -1f

                            posX = (posX + cos(angle) * baseSpeedPx).coerceIn(0f, maxW.toFloat())
                            posY = (posY + sin(angle) * baseSpeedPx).coerceIn(minY.toFloat(), maxH.toFloat())

                            windowParams.x = posX.roundToInt()
                            windowParams.y = posY.roundToInt()
                            runCatching { windowManager.updateViewLayout(view, windowParams) }
                        }
                    }
                }
                delay(32L) // ~30 FPS smooth home screen movement
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        runCatching { unregisterReceiver(batteryReceiver) }
        composeView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        PetRepository.updateOverlayState {
            it.copy(screenPlayEnabled = false, isGhostMode = false, ghostModeRemainingSec = 0)
        }
        super.onDestroy()
    }

    private fun createNotification(): Notification {
        val channelId = "clay_pet_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "ClayPet 3D 화면 오버레이",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("ClayPet 3D 화면에 꺼내기 실행 중")
                .setContentText("터치: 애교 반응 | 길게 눌러 드래그: 목덜미 이동 | 더블 탭: 30초 터치 통과")
                .setSmallIcon(android.R.drawable.ic_menu_myplaces)
                .setContentIntent(pendingIntent)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("ClayPet 3D 화면 오버레이 실행 중")
                .setContentText("탭하여 미니 룸으로 돌아가기")
                .setSmallIcon(android.R.drawable.ic_menu_myplaces)
                .setContentIntent(pendingIntent)
                .build()
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
    }
}

@Composable
private fun OverlayPetWidget(
    isWalking: Boolean,
    facingDirection: Float,
    onDragStateChange: (Boolean) -> Unit,
    onMoveBy: (Float, Float) -> Unit,
    onActivateGhostMode: () -> Unit
) {
    val overlayState by PetRepository.overlayState.collectAsState()
    val customizations by PetRepository.customizations.collectAsState()
    val config = customizations[overlayState.activeSpecies]
        ?: customizations.values.first()

    var isTappedReaction by remember { mutableStateOf(false) }
    var isScruffDragged by remember { mutableStateOf(false) }

    LaunchedEffect(isTappedReaction) {
        if (isTappedReaction) {
            delay(1600L)
            isTappedReaction = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(overlayState.activeSpecies) {
                detectTapGestures(
                    onTap = { isTappedReaction = true },
                    onDoubleTap = { onActivateGhostMode() }
                )
            }
            .pointerInput(overlayState.activeSpecies) {
                detectDragGestures(
                    onDragStart = {
                        isScruffDragged = true
                        onDragStateChange(true)
                    },
                    onDragEnd = {
                        isScruffDragged = false
                        onDragStateChange(false)
                    },
                    onDragCancel = {
                        isScruffDragged = false
                        onDragStateChange(false)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onMoveBy(dragAmount.x, dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 1.5x ~ 2x App Icon Size (108.dp)
        ClayPet3DCanvas(
            customization = config,
            modifier = Modifier.size(108.dp),
            isWalking = isWalking && !isScruffDragged,
            isTappedReaction = isTappedReaction,
            isScruffDragged = isScruffDragged,
            isChargingBasking = false,
            isMusicSwaying = overlayState.isMusicPlayingSimulated,
            isLowBatteryYawn = overlayState.batteryPct <= 15,
            isGhostMode = overlayState.isGhostMode,
            carriedToyName = overlayState.currentCarriedToyName,
            facingDirection = facingDirection
        )
    }
}
