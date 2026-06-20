package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.PcStatusPacket
import com.example.ui.viewmodel.CompanionViewModel

@Composable
fun StatusMonitorView(viewModel: CompanionViewModel) {
    val pcStateFlow by viewModel.pcStatus.collectAsState()
    
    // Fallback standard state if PC companion is offline
    val pc = pcStateFlow ?: PcStatusPacket(
        pcName = "Windows Offline Device",
        osVersion = "Awaiting Connection...",
        cpuName = "N/A",
        ramTotal = "0 GB",
        ramUsed = "0 GB",
        gpuName = "N/A",
        cpuTemp = "0°C",
        batteryPct = 100,
        netSpeed = "0 Kbps",
        wifiSignal = "No Signal",
        bluetoothStatus = "Enabled",
        activeApp = "None",
        wallpaperBase64 = null,
        lockScreenActive = false,
        currentUser = "None",
        keyboardLayout = "Unknown"
    )

    // Decode wallpaper thumbnail if available
    val wallpaperBitmap = remember(pc.wallpaperBase64) {
        try {
            pc.wallpaperBase64?.let { base64Str ->
                val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            }
        } catch (e: Exception) {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Upper PC overview block
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            opacity = 0.12f,
            glowColor = if (pcStateFlow != null) Color(0xFF00FF66) else Color(0xFFFF2E93)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large icon representation
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .glassBackground(12.dp, opacity = 0.2f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (pc.osVersion.contains("Windows", true)) Icons.Default.LaptopMac else Icons.Default.DesktopWindows,
                        contentDescription = "Device representation",
                        tint = if (pcStateFlow != null) Color(0xFF00FF66) else Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = pc.pcName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = pc.osVersion,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "User: ${pc.currentUser} | Active window: ${pc.activeApp}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF00FFFF)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Grid of status telemetry parameters
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1.2f)
                .fillMaxWidth()
        ) {
            item {
                TelemetryCard(
                    title = "CPU Temperature",
                    value = pc.cpuTemp,
                    icon = Icons.Default.Thermostat,
                    tint = Color(0xFFFF4D4D)
                )
            }
            item {
                TelemetryCard(
                    title = "RAM Consumption",
                    value = "${pc.ramUsed} / ${pc.ramTotal}",
                    icon = Icons.Default.Memory,
                    tint = Color(0xFF00FFCC)
                )
            }
            item {
                TelemetryCard(
                    title = "Device Battery Status",
                    value = "${pc.batteryPct}%",
                    icon = Icons.Default.BatteryChargingFull,
                    tint = Color(0xFFFFCC00)
                )
            }
            item {
                TelemetryCard(
                    title = "Network Throughput",
                    value = pc.netSpeed,
                    icon = Icons.Default.Speed,
                    tint = Color(0xFF9E00FF)
                )
            }
            item {
                TelemetryCard(
                    title = "GPU Model",
                    value = pc.gpuName.take(15) + if (pc.gpuName.length > 15) "..." else "",
                    icon = Icons.Default.DeveloperBoard,
                    tint = Color(0xFF33CCFF)
                )
            }
            item {
                TelemetryCard(
                    title = "Lockscreen State",
                    value = if (pc.lockScreenActive) "SECURE / LOCKED" else "ACTIVE",
                    icon = Icons.Default.Security,
                    tint = if (pc.lockScreenActive) Color(0xFFFF2E93) else Color(0xFF00FF66)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Mini Screen Stream Preview
        Text(
            text = "Companion Wallpaper / Active Preview",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.align(Alignment.Start).padding(bottom = 6.dp)
        )

        Box(
            modifier = Modifier
                .weight(0.9f)
                .fillMaxWidth()
                .glassBackground(16.dp, opacity = 0.15f)
                .clip(RoundedCornerShape(16.dp))
                .testTag("preview_screenthing"),
            contentAlignment = Alignment.Center
        ) {
            if (wallpaperBitmap != null) {
                Image(
                    bitmap = wallpaperBitmap.asImageBitmap(),
                    contentDescription = "PC monitor stream",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = "Screen offline hint",
                        tint = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Static Backdrop Preview",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Connect PC companion to unlock dynamic desktop feed",
                        color = Color.White.copy(alpha = 0.25f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TelemetryCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
        cornerRadius = 16.dp,
        opacity = 0.08f,
        borderOpacity = 0.15f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.95f)
            )
        }
    }
}
