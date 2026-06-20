package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.data.TrustedDevice
import com.example.network.ConnectionState
import com.example.network.ConnectionType
import com.example.ui.viewmodel.CompanionViewModel

@Composable
fun ConnectionView(viewModel: CompanionViewModel) {
    val currentConnState by viewModel.connectionState.collectAsState()
    val discoveredServers by viewModel.discoveredServers.collectAsState()
    val trustedDevices by viewModel.trustedDevices.collectAsState()

    var customIpv4 by remember { mutableStateOf("") }
    var securityPinConfirmInput by remember { mutableStateOf("") }
    var isManualConnectOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Connected Header Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            opacity = 0.15f,
            glowColor = when (currentConnState) {
                is ConnectionState.Connected -> Color(0xFF00FF66)
                is ConnectionState.Connecting -> Color(0xFFFFFF00)
                else -> Color(0xFFFF2E93)
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = when (currentConnState) {
                        is ConnectionState.Connected -> Icons.Default.Dns
                        is ConnectionState.Connecting -> Icons.Default.Sync
                        else -> Icons.Default.SyncProblem
                    },
                    contentDescription = "Connection Status Indicator",
                    tint = when (currentConnState) {
                        is ConnectionState.Connected -> Color(0xFF00FF66)
                        is ConnectionState.Connecting -> Color(0xFFFFFF00)
                        else -> Color(0xFFFF2E93)
                    },
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                val statusText = when (val state = currentConnState) {
                    is ConnectionState.Connected -> "CONNECTED via ${state.type}"
                    is ConnectionState.Connecting -> "SCANNING LOCAL PORT ..."
                    is ConnectionState.Disconnected -> "COMPANION LINK OFFLINE"
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (currentConnState is ConnectionState.Connected) {
                    val conn = currentConnState as ConnectionState.Connected
                    Text(
                        text = "PC: ${conn.pcName} (${conn.address})",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            viewModel.triggerVibration(40)
                            viewModel.disconnect()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2E93).copy(alpha = 0.8f)),
                        modifier = Modifier.testTag("device_disconnect_btn")
                    ) {
                        Text("Terminate Socket Session", color = Color.White)
                    }
                } else {
                    Text(
                        text = "Automatic scanning active. Enable USB Tethering or verify targets are running on the same Local network subnet.",
                        color = Color.White.copy(alpha = 0.4e-1f), // readable copy
                        fontSize = 11.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Discovered lists header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Discovered PC Nodes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            TextButton(
                onClick = {
                    viewModel.triggerVibration(20)
                    isManualConnectOpen = !isManualConnectOpen
                },
                modifier = Modifier.testTag("manual_setup_toggle")
            ) {
                Text(
                    text = if (isManualConnectOpen) "Hide Manual" else "Set Custom IP",
                    color = Color(0xFF00FFFF),
                    fontSize = 12.sp
                )
            }
        }

        // Expanded manual config field
        AnimatedVisibility(visible = isManualConnectOpen) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .glassBackground(16.dp, opacity = 0.15f)
                    .padding(14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Connect directly with Endpoint IPv4",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )

                    TextField(
                        value = customIpv4,
                        onValueChange = { customIpv4 = it },
                        placeholder = { Text("e.g. 192.168.1.15") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White.copy(alpha = 0.8f),
                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("manual_ip_input_field")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                if (customIpv4.isNotEmpty()) {
                                    viewModel.connectToManualIp(customIpv4)
                                    isManualConnectOpen = false
                                    viewModel.triggerVibration(45)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                            modifier = Modifier.testTag("btn_save_ip")
                        ) {
                            Text("Fast TCP Connect", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // PC network list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (discoveredServers.isEmpty() && trustedDevices.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Waiting for Companion client beacons...\n(Start Desktop Companion to appear here)",
                            color = Color.White.copy(alpha = 0.35f),
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            // Discovered computers
            items(discoveredServers) { server ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBackground(16.dp, opacity = 0.08f)
                        .clickable {
                            viewModel.triggerVibration(30)
                            viewModel.connectToManualIp(server.ipAddress)
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = server.name,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${server.ipAddress}:${server.port}",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp
                            )
                        }

                        // Code confirmation bubble
                        Icon(
                            imageVector = Icons.Default.WifiTethering,
                            contentDescription = "Discovered over wifi",
                            tint = Color(0xFF00FFFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Trusted and past credentials
            if (trustedDevices.isNotEmpty()) {
                item {
                    Text(
                        text = "Authorized Devices",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                    )
                }

                items(trustedDevices) { device ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassBackground(12.dp, opacity = 0.05f)
                            .padding(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = device.name,
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = device.ipAddress,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.4f)
                                )
                            }

                            IconButton(
                                onClick = {
                                    viewModel.triggerVibration(40)
                                    viewModel.deleteTrustedDevice(device)
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Revoke PC access rights",
                                    tint = Color.Red.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
