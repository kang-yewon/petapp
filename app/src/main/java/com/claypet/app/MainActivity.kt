package com.claypet.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claypet.app.model.*
import com.claypet.app.overlay.PetOverlayService
import com.claypet.app.ui.screens.MiniRoomHubScreen
import com.claypet.app.ui.screens.ScanCustomizerScreen
import com.claypet.app.ui.screens.SmartOverlayLabScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PetRepository.init(this)

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFFF4C542),
                    onPrimary = Color(0xFF2B221C),
                    secondary = Color(0xFF423830),
                    background = Color(0xFFF8F3EB),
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClayPetRootApp(
    onToggleSystemOverlay: (Boolean) -> Unit
) {
    val overlayState by PetRepository.overlayState.collectAsState()
    val customizations by PetRepository.customizations.collectAsState()
    val activeSpecies = overlayState.activeSpecies
    val activeCustomization = customizations[activeSpecies] ?: customizations.values.first()

    // 0: Mini Room Hub (Default), 1: AI 3D Scan & Customizer, 2: Smart Overlay Lab
    var currentTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (currentTab) {
                                0 -> "Mini Room (${activeSpecies.roomTitle})"
                                1 -> "AI 3D Scan & Customizer"
                                else -> "Smart Overlay UX Lab"
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF2B221C)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFDF9F2)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("전용 미니 룸", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    label = { Text("AI 스캔 · 커스텀", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                    label = { Text("스마트 오버레이", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF8F3EB))
        ) {
            when (currentTab) {
                0 -> MiniRoomHubScreen(
                    activeSpecies = activeSpecies,
                    customization = activeCustomization,
                    overlayState = overlayState,
                    onSelectSpecies = { PetRepository.selectSpecies(it) },
                    onToggleScreenPlay = { onToggleSystemOverlay(it) },
                    onOpenScanCustomizer = { currentTab = 1 }
                )

                1 -> ScanCustomizerScreen(
                    activeSpecies = activeSpecies,
                    customization = activeCustomization,
                    onSelectSpecies = { PetRepository.selectSpecies(it) },
                    onDoneToMiniRoom = { currentTab = 0 }
                )

                else -> SmartOverlayLabScreen(
                    activeSpecies = activeSpecies,
                    customization = activeCustomization,
                    overlayState = overlayState,
                    onSelectSpecies = { PetRepository.selectSpecies(it) },
                    onToggleRealSystemOverlay = { onToggleSystemOverlay(it) }
                )
            }
        }
    }
}
