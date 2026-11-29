package com.claypet.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claypet.app.model.*
import com.claypet.app.overlay.PetOverlayService
import com.claypet.app.ui.screens.MiniRoomHubScreen
import com.claypet.app.ui.screens.ScanCustomizerScreen

class MainActivity : ComponentActivity() {

    private var audioManager: AudioManager? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL ||
                    plugged != 0
            PetRepository.updateOverlayState { it.copy(isChargingDetected = isCharging) }
        }
    }

    private val playbackCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                val active = audioManager?.isMusicActive == true || !configs.isNullOrEmpty()
                PetRepository.updateOverlayState { it.copy(isMusicPlayingSimulated = active) }
            }
        }
    } else null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PetRepository.init(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val sticky = registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.let { batteryReceiver.onReceive(this, it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playbackCallback != null) {
            audioManager?.registerAudioPlaybackCallback(playbackCallback, null)
        }
        val initialMusic = audioManager?.isMusicActive == true ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !audioManager?.activePlaybackConfigurations.isNullOrEmpty())
        PetRepository.updateOverlayState { it.copy(isMusicPlayingSimulated = initialMusic) }

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFFF4C542),
                    onPrimary = Color(0xFF2B221C),
                    secondary = Color(0xFF423830),
                    background = Color(0xFFF7F2EA),
                    surface = Color.White
                )
            ) {
                ClayPetRootApp(
                    onToggleSystemOverlay = { enable ->
                        handleOverlayToggle(enable)
                    }
                )
            }
        }
    }

    private fun handleOverlayToggle(enable: Boolean) {
        if (enable) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(
                    this,
                    "화면 위에 펫을 꺼내려면 '다른 앱 위에 표시' 권한을 허용해 주세요.",
                    Toast.LENGTH_LONG
                ).show()
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
                return
            }
            val serviceIntent = Intent(this, PetOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            val species = PetRepository.overlayState.value.activeSpecies
            val rolledToy = PetRepository.rollOccasionalToyCarry(species)
            PetRepository.updateOverlayState {
                it.copy(
                    screenPlayEnabled = true,
                    currentCarriedToyName = rolledToy
                )
            }
        } else {
            stopService(Intent(this, PetOverlayService::class.java))
            PetRepository.updateOverlayState {
                it.copy(screenPlayEnabled = false, isGhostMode = false, ghostModeRemainingSec = 0)
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(batteryReceiver) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playbackCallback != null) {
            runCatching { audioManager?.unregisterAudioPlaybackCallback(playbackCallback) }
        }
        super.onDestroy()
    }
}

@Composable
fun ClayPetRootApp(
    onToggleSystemOverlay: (Boolean) -> Unit
) {
    val overlayState by PetRepository.overlayState.collectAsState()
    val customizations by PetRepository.customizations.collectAsState()
    val activeSpecies = overlayState.activeSpecies
    val activeCustomization = customizations[activeSpecies] ?: customizations.values.first()

    // Simple 2-Tab Navigation: 0 = 미니 룸, 1 = 커스텀 ([삭제 1, 3] 반영)
    var currentTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 6.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("미니 룸", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    label = { Text("커스텀", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF7F2EA))
        ) {
            when (currentTab) {
                0 -> MiniRoomHubScreen(
                    activeSpecies = activeSpecies,
                    customization = activeCustomization,
                    overlayState = overlayState,
                    onSelectSpecies = { PetRepository.selectSpecies(it) },
                    onToggleScreenPlay = { onToggleSystemOverlay(it) }
                )

                else -> ScanCustomizerScreen(
                    activeSpecies = activeSpecies,
                    customization = activeCustomization,
                    onSelectSpecies = { PetRepository.selectSpecies(it) }
                )
            }
        }
    }
}
