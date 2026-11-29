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
import android.media.AudioPlaybackConfiguration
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
 * Android System Screen Overlay Service (`minipet`):
 * Fixed per user request:
 * 1. Charging Basking Reaction:
 *    - Detects real USB-C / wireless charging (`BatteryManager.BATTERY_STATUS_CHARGING`, `BATTERY_STATUS_FULL`, or `EXTRA_PLUGGED != 0`).
 *    - When charging, Gecko (and Dog/Cat) walks down to the bottom center USB-C charging port area (`screenW * 0.5`, `maxH`)
 *      and flattens out its belly to bask in the warm thermal glow!
 * 2. Music Playback Reaction:
 *    - Detects active audio via both `AudioManager.isMusicActive` and `AudioManager.activePlaybackConfigurations` (plus AudioPlaybackCallback)
 *      so any music/media app immediately triggers the pet's rhythm sway and floating musical notes (`♪ ♫`) both while walking and resting!
 * 3. Cat Grooming on Home Screen:
 *    - Cat frequently performs its paw-licking Grooming animation (`idleActionVariant == 1`) on the home screen (over 65% of rest stops, plus a longer 2.4s~4.2s grooming duration so it is clearly seen!).
 * 4. Toy Carry Probability:
 *    - 30% chance to carry its favorite Mini-Room toy onto the home screen (`rollOccasionalToyCarry`).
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
    private val geckoHeadingDegState = mutableFloatStateOf(0f)
    private val isActivelyWalkingState = mutableStateOf(true)
    private val idleActionVariantState = mutableIntStateOf(0)
    private val isAtChargingPortBaskingState = mutableStateOf(false)

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL ||
                    plugged != 0

            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 85)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = ((level * 100f) / scale).roundToInt()

            PetRepository.updateOverlayState { state ->
                state.copy(
                    isChargingDetected = isCharging,
                    batteryPct = pct
                )
            }
        }
    }

    private val playbackCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                val active = isDevicePlayingMusic(configs)
                PetRepository.updateOverlayState { it.copy(isMusicPlayingSimulated = active) }
            }
        }
    } else null

    private fun isDevicePlayingMusic(configs: List<AudioPlaybackConfiguration>? = null): Boolean {
        val am = audioManager ?: return false
        if (am.isMusicActive) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val list = configs ?: runCatching { am.activePlaybackConfigurations }.getOrNull()
            if (!list.isNullOrEmpty()) return true
        }
        return false
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        PetRepository.init(this)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        startForeground(NOTIFICATION_ID, createNotification())

        // Read initial sticky battery broadcast immediately so charging is detected right away
        val stickyBattery = registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        stickyBattery?.let { batteryReceiver.onReceive(this, it) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playbackCallback != null) {
            audioManager?.registerAudioPlaybackCallback(playbackCallback, null)
        }

        setupOverlayWindow()
        startOrganicRoamingLoop()
    }

    private fun setupOverlayWindow() {
        val density = resources.displayMetrics.density
        val boxPx = (124 * density).roundToInt()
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
            x = (screenW * 0.42f).roundToInt()
            y = (screenH * 0.52f).roundToInt()
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@PetOverlayService)
            setViewTreeSavedStateRegistryOwner(this@PetOverlayService)
            setContent {
                OverlayPetWidget(
                    isWalking = isActivelyWalkingState.value,
                    facingDirection = facingDirectionState.floatValue,
                    geckoHeadingDeg = geckoHeadingDegState.floatValue,
                    idleActionVariant = idleActionVariantState.intValue,
                    isAtChargingPortBasking = isAtChargingPortBaskingState.value,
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

    private fun startOrganicRoamingLoop() {
        serviceScope.launch {
            val density = resources.displayMetrics.density
            var posX = windowParams.x.toFloat()
            var posY = windowParams.y.toFloat()
            var velX = 2.2f * density
            var velY = 1.4f * density
            var targetX = posX + 180f
            var targetY = posY - 120f
            var chainedWaypointsLeft = Random.nextInt(1, 3) // Short chains so idle actions like Cat Grooming appear frequently!
            var speedWave = 1.0f
            var targetSpeedWave = 1.15f
            var wanderDrift = 0f

            while (isActive) {
                val view = composeView
                if (view != null) {
                    val state = PetRepository.overlayState.value
                    val config = PetRepository.customizations.value[state.activeSpecies]
                    val screenW = resources.displayMetrics.widthPixels
                    val screenH = resources.displayMetrics.heightPixels
                    val maxW = (screenW - windowParams.width).coerceAtLeast(100)
                    val maxH = (screenH - windowParams.height - (20 * density).roundToInt()).coerceAtLeast(150)
                    val minY = (44 * density).roundToInt()

                    // Detect real music playback from any app
                    val realMusicActive = isDevicePlayingMusic()
                    if (realMusicActive != state.isMusicPlayingSimulated) {
                        PetRepository.updateOverlayState { it.copy(isMusicPlayingSimulated = realMusicActive) }
                    }

                    if (isBeingDraggedByUser) {
                        posX = windowParams.x.toFloat()
                        posY = windowParams.y.toFloat()
                        isActivelyWalkingState.value = false
                        isAtChargingPortBaskingState.value = false
                    } else if (state.isChargingDetected) {
                        // CHARGING MODE: Move down to the bottom-center USB-C charging port area and lie flat on belly!
                        val chargePortX = (screenW * 0.5f) - (windowParams.width * 0.5f)
                        val chargePortY = maxH.toFloat()
                        val dx = chargePortX - posX
                        val dy = chargePortY - posY
                        val dist = hypot(dx, dy)

                        if (dist > 14f * density) {
                            isActivelyWalkingState.value = true
                            isAtChargingPortBaskingState.value = false
                            val angle = atan2(dy, dx)
                            val speed = 3.4f * density
                            velX = cos(angle) * speed
                            velY = sin(angle) * speed

                            if (kotlin.math.abs(velX) > 0.35f) {
                                facingDirectionState.floatValue = if (velX >= 0f) 1f else -1f
                            }
                            if (kotlin.math.abs(velY) > 0.35f) {
                                geckoHeadingDegState.floatValue = if (velY > 0f) 180f else 0f
                            }

                            posX = (posX + velX).coerceIn(0f, maxW.toFloat())
                            posY = (posY + velY).coerceIn(minY.toFloat(), maxH.toFloat())
                            windowParams.x = posX.roundToInt()
                            windowParams.y = posY.roundToInt()
                            runCatching { windowManager.updateViewLayout(view, windowParams) }
                        } else {
                            // Arrived at bottom charging port: Gecko flattens out belly to bask, Dog/Cat curl up cozily!
                            isActivelyWalkingState.value = false
                            isAtChargingPortBaskingState.value = true
                            idleActionVariantState.intValue = 4 // Cozy lying/basking pose
                        }
                    } else {
                        isAtChargingPortBaskingState.value = false
                        speedWave += (targetSpeedWave - speedWave) * 0.04f
                        if (Random.nextFloat() < 0.03f) {
                            targetSpeedWave = Random.nextDouble(0.72, 1.32).toFloat()
                        }

                        val dx = targetX - posX
                        val dy = targetY - posY
                        val dist = hypot(dx, dy)

                        if (dist < 28f * density) {
                            if (chainedWaypointsLeft > 0) {
                                chainedWaypointsLeft--
                                targetX = Random.nextInt(12, (maxW - 12).coerceAtLeast(20)).toFloat()
                                targetY = Random.nextInt(minY, maxH.coerceAtLeast(minY + 10)).toFloat()
                            } else {
                                isActivelyWalkingState.value = false
                                // Species-tailored home screen idle behavior:
                                // For Cat, prioritize Grooming (`1`) 70% of the time so paw-licking grooming is reliably seen on the home screen!
                                val roll = Random.nextInt(10)
                                idleActionVariantState.intValue = when (state.activeSpecies) {
                                    PetSpecies.CAT -> when (roll) {
                                        in 0..6 -> 1 // 70% Cat Paw-Licking Grooming!
                                        in 7..8 -> 0 // 20% Front Sitting
                                        else -> 2    // 10% Meowing Up
                                    }
                                    PetSpecies.GECKO -> when (roll) {
                                        in 0..5 -> 1 // 60% Pink Tongue Eyeball/Snout Lick
                                        else -> 0
                                    }
                                    PetSpecies.DOG -> when (roll) {
                                        in 0..3 -> 0 // Sit front
                                        in 4..6 -> 3 // Sniff up
                                        else -> 2    // Bark
                                    }
                                }

                                // Stay in grooming/idle pose long enough (2.2s ~ 3.8s) for user to enjoy the animation
                                delay(Random.nextLong(2200L, 3800L))
                                chainedWaypointsLeft = Random.nextInt(1, 3)
                                targetX = Random.nextInt(12, (maxW - 12).coerceAtLeast(20)).toFloat()
                                targetY = Random.nextInt(minY, maxH.coerceAtLeast(minY + 10)).toFloat()
                                isActivelyWalkingState.value = true
                            }
                        } else {
                            isActivelyWalkingState.value = true
                            wanderDrift += Random.nextDouble(-0.12, 0.12).toFloat()
                            val desiredAngle = atan2(dy, dx) + sin(wanderDrift) * 0.22f
                            val maxSpeed = 3.0f * density * (config?.personality?.speedMultiplier ?: 1.1f) * speedWave
                            val desiredVx = cos(desiredAngle) * maxSpeed
                            val desiredVy = sin(desiredAngle) * maxSpeed

                            velX = velX * 0.85f + desiredVx * 0.15f
                            velY = velY * 0.85f + desiredVy * 0.15f

                            if (kotlin.math.abs(velX) > 0.35f) {
                                facingDirectionState.floatValue = if (velX >= 0f) 1f else -1f
                            }
                            if (kotlin.math.abs(velY) > 0.35f) {
                                geckoHeadingDegState.floatValue = if (velY > 0f) 180f else 0f
                            }

                            posX = (posX + velX).coerceIn(0f, maxW.toFloat())
                            posY = (posY + velY).coerceIn(minY.toFloat(), maxH.toFloat())

                            windowParams.x = posX.roundToInt()
                            windowParams.y = posY.roundToInt()
                            runCatching { windowManager.updateViewLayout(view, windowParams) }
                        }
                    }
                }
                delay(32L)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        runCatching { unregisterReceiver(batteryReceiver) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playbackCallback != null) {
            runCatching { audioManager?.unregisterAudioPlaybackCallback(playbackCallback) }
        }
        composeView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        PetRepository.updateOverlayState {
            it.copy(screenPlayEnabled = false, isGhostMode = false, ghostModeRemainingSec = 0)
        }
        super.onDestroy()
    }

    private fun createNotification(): Notification {
        val channelId = "minipet_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "minipet 화면 오버레이",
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
                .setContentTitle("minipet 화면에 꺼내기 실행 중")
                .setContentText("터치: 애교 반응 | 길게 눌러 드래그: 이동 | 더블 탭: 30초 터치 통과")
                .setSmallIcon(android.R.drawable.ic_menu_myplaces)
                .setContentIntent(pendingIntent)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("minipet 실행 중")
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
    geckoHeadingDeg: Float,
    idleActionVariant: Int,
    isAtChargingPortBasking: Boolean,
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
        ClayPet3DCanvas(
            customization = config,
            modifier = Modifier.size(110.dp),
            isWalking = isWalking && !isScruffDragged && !isAtChargingPortBasking,
            isTappedReaction = isTappedReaction,
            isScruffDragged = isScruffDragged,
            isChargingBasking = isAtChargingPortBasking || overlayState.isChargingDetected,
            isMusicSwaying = overlayState.isMusicPlayingSimulated,
            isLowBatteryYawn = overlayState.batteryPct <= 15,
            isGhostMode = overlayState.isGhostMode,
            carriedToyName = overlayState.currentCarriedToyName,
            facingDirection = facingDirection,
            idleActionVariant = idleActionVariant,
            geckoHeadingDeg = geckoHeadingDeg
        )
    }
}
