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
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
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
import kotlin.math.roundToInt

/**
 * Android System Screen Overlay Service (`SYSTEM_ALERT_WINDOW`)
 * Implements all Final Spec requirements:
 * - Compact ~1 to 1.2 app icon footprint (58.dp pet size) so it never blocks screen usage
 * - Tap reaction (head shake + floating heart particles)
 * - Long-press & Drag: lifts pet by the scruff of its neck (목덜미 들려서 이동)
 * - Double-Tap Ghost Mode (터치 통과 ON): switches window to `FLAG_NOT_TOUCHABLE` for 30s at 45% opacity
 * - Smart Keyboard Avoidance: automatically perches above the keyboard toolbar edge when keyboard is open
 * - Context-Aware Phone Status:
 *   * USB-C Charging: Gecko crawls down to the bottom charging port area and flattens to bask on the warm rock; Dog/Cat curl up cozily
 *   * Music Playback (`AudioManager.isMusicActive` or simulated): sways with floating music notes
 *   * Gyro/Accelerometer Tilt: Gecko clings to the screen bezel edge; Dog/Cat balance with tilt
 * - Occasional Mini-Room Toy Crossover (10~15% chance easter-egg when coming out to screen)
 */
class PetOverlayService : LifecycleService(), SavedStateRegistryOwner, SensorEventListener {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private lateinit var layoutParams: WindowManager.LayoutParams
    private var composeView: ComposeView? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var sensorManager: SensorManager? = null
    private var audioManager: AudioManager? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 85)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = ((level * 100f) / scale).roundToInt()

            PetRepository.updateOverlayState { state ->
                state.copy(
                    isChargingDetected = isCharging || state.isChargingDetected,
                    batteryPct = pct
                )
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        PetRepository.init(this)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        startForeground(NOTIFICATION_ID, createNotification())
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { accel ->
            sensorManager?.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
        }

        setupOverlayWindow()
        startAutonomousOverlayLoop()
    }

    private fun setupOverlayWindow() {
        val density = resources.displayMetrics.density
        // Compact ~1.2 app icon footprint (74dp container including badge room, 58dp actual 3D clay pet)
        val boxPx = (86 * density).roundToInt()
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        layoutParams = WindowManager.LayoutParams(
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
            x = (screenW * 0.72f).roundToInt()
            y = (screenH * 0.72f).roundToInt()
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@PetOverlayService)
            setViewTreeSavedStateRegistryOwner(this@PetOverlayService)
            setContent {
                OverlayPetWidget(
                    onMoveBy = { dx, dy ->
                        val maxW = (resources.displayMetrics.widthPixels - layoutParams.width).coerceAtLeast(0)
                        val maxH = (resources.displayMetrics.heightPixels - layoutParams.height).coerceAtLeast(0)
                        layoutParams.x = (layoutParams.x + dx.roundToInt()).coerceIn(0, maxW)
                        layoutParams.y = (layoutParams.y + dy.roundToInt()).coerceIn(48, maxH)
                        runCatching { windowManager.updateViewLayout(this, layoutParams) }
                    },
                    onActivateGhostMode = {
                        activateGhostPassThroughMode()
                    }
                )
            }
        }

        composeView = view
        runCatching {
            windowManager.addView(view, layoutParams)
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

    /**
     * Enables true Android touch pass-through (`FLAG_NOT_TOUCHABLE`) for 30 seconds when double-tapped
     * or triggered from notification/app, then restores normal touchable state.
     */
    private fun activateGhostPassThroughMode() {
        val view = composeView ?: return
        layoutParams.flags = layoutParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        runCatching { windowManager.updateViewLayout(view, layoutParams) }

        serviceScope.launch {
            for (sec in 30 downTo 1) {
                PetRepository.updateOverlayState {
                    it.copy(isGhostMode = true, ghostModeRemainingSec = sec)
                }
                delay(1000L)
            }
            layoutParams.flags = layoutParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            runCatching { windowManager.updateViewLayout(view, layoutParams) }
            PetRepository.updateOverlayState {
                it.copy(isGhostMode = false, ghostModeRemainingSec = 0)
            }
        }
    }

    private fun startAutonomousOverlayLoop() {
        serviceScope.launch {
            var dirX = 1f
            var dirY = 1f
            while (isActive) {
                val view = composeView
                if (view != null) {
                    val state = PetRepository.overlayState.value
                    val config = PetRepository.customizations.value[state.activeSpecies]
                    val screenW = resources.displayMetrics.widthPixels
                    val screenH = resources.displayMetrics.heightPixels
                    val maxW = (screenW - layoutParams.width).coerceAtLeast(0)
                    val maxH = (screenH - layoutParams.height).coerceAtLeast(0)

                    // Check real Android AudioManager music playback state
                    val realMusicActive = audioManager?.isMusicActive == true
                    if (realMusicActive != state.isMusicPlayingSimulated && realMusicActive) {
                        PetRepository.updateOverlayState { it.copy(isMusicPlayingSimulated = true) }
                    }

                    when {
                        // 1. Smart Keyboard Avoidance: Perch neatly on top of the keyboard toolbar edge (~54% screen height)
                        state.isKeyboardAvoidanceSimulated -> {
                            val targetKeyboardTopY = (screenH * 0.50f).roundToInt()
                            layoutParams.y += ((targetKeyboardTopY - layoutParams.y) * 0.25f).roundToInt()
                        }

                        // 2. USB-C Charging Port Thermal Basking: move down near bottom charging port center
                        state.isChargingDetected -> {
                            val targetChargeX = (screenW * 0.5f - layoutParams.width / 2f).roundToInt()
                            val targetChargeY = (maxH - (28 * resources.displayMetrics.density)).roundToInt().coerceAtLeast(60)
                            layoutParams.x += ((targetChargeX - layoutParams.x) * 0.18f).roundToInt()
                            layoutParams.y += ((targetChargeY - layoutParams.y) * 0.18f).roundToInt()
                        }

                        // 3. Species-specific autonomous screen roaming
                        else -> {
                            val speed = (config?.personality?.speedMultiplier ?: 1f) *
                                    (if (state.batteryPct <= 15) 0.45f else 1f)

                            if (state.activeSpecies == PetSpecies.GECKO) {
                                // Gecko crawls in S-curve vertically along the narrow left/right screen bezel edge!
                                val snapRightEdge = if (layoutParams.x > screenW / 2) maxW else 0
                                layoutParams.x += ((snapRightEdge - layoutParams.x) * 0.25f).roundToInt()
                                layoutParams.y = (layoutParams.y + (dirY * 4.5f * speed).roundToInt()).coerceIn(80, maxH - 40)
                                if (layoutParams.y >= maxH - 45 || layoutParams.y <= 85) {
                                    dirY = -dirY
                                }
                            } else {
                                // Dog & Cat roam near the bottom dock or between app icons without blocking center
                                layoutParams.x = (layoutParams.x + (dirX * 3.8f * speed).roundToInt()).coerceIn(16, maxW - 16)
                                if (layoutParams.x >= maxW - 20 || layoutParams.x <= 20) {
                                    dirX = -dirX
                                }
                            }
                        }
                    }

                    runCatching { windowManager.updateViewLayout(view, layoutParams) }
                }
                delay(48L)
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val roll = event.values[0] * 9f
            val pitch = event.values[1] * 9f
            PetRepository.updateOverlayState {
                it.copy(tiltRollDeg = roll, tiltPitchDeg = pitch)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDestroy() {
        serviceScope.cancel()
        runCatching { unregisterReceiver(batteryReceiver) }
        sensorManager?.unregisterListener(this)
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
                .setContentText("펫을 터치해 교감하거나 길게 눌러 목덜미를 잡고 이동하세요 (더블 탭: 고스트 모드)")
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(overlayState.activeSpecies) {
                detectTapGestures(
                    onTap = {
                        isTappedReaction = true
                    },
                    onDoubleTap = {
                        onActivateGhostMode()
                    }
                )
            }
            .pointerInput(overlayState.activeSpecies) {
                detectDragGestures(
                    onDragStart = {
                        isScruffDragged = true
                    },
                    onDragEnd = {
                        isScruffDragged = false
                    },
                    onDragCancel = {
                        isScruffDragged = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onMoveBy(dragAmount.x, dragAmount.y)
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Status pill above tiny pet when Ghost Mode or Charging Basking is active
        if (overlayState.isGhostMode) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC222222))
                    .border(0.8.dp, Color.White, RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Ghost ${overlayState.ghostModeRemainingSec}s",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Strictly compact ~1 to 1.2 app icon size (58.dp)
        ClayPet3DCanvas(
            customization = config,
            modifier = Modifier.size(58.dp),
            isWalking = !isScruffDragged && !overlayState.isChargingDetected,
            isTappedReaction = isTappedReaction,
            isScruffDragged = isScruffDragged,
            isChargingBasking = overlayState.isChargingDetected,
            isMusicSwaying = overlayState.isMusicPlayingSimulated,
            isLowBatteryYawn = overlayState.batteryPct <= 15,
            isGhostMode = overlayState.isGhostMode,
            carriedToyName = overlayState.currentCarriedToyName
        )
    }
}
