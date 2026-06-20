package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.ui.viewmodel.CompanionViewModel

@Composable
fun SettingsView(
    viewModel: CompanionViewModel,
    amoledMode: Boolean,
    onAmoledChanged: (Boolean) -> Unit,
    lowEndHardware: Boolean,
    onHardwareOptimizedChanged: (Boolean) -> Unit
) {
    val sensitivity by viewModel.mouseSensitivity.collectAsState()
    val scrollSensitivity by viewModel.scrollSensitivity.collectAsState()
    val isAcceleration by viewModel.isAccelerationEnabled.collectAsState()
    val tapToClick by viewModel.tapToClickEnabled.collectAsState()

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // UI Customizations Header
        Text(
            text = "Fine Tuning & Ergonomics",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.align(Alignment.Start)
        )

        // Mouse Sensitivity Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Touchpad Cursor Multiplier",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "x${"%.1f".format(sensitivity)}",
                        color = Color(0xFF00FFCC),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Slider(
                    value = sensitivity,
                    onValueChange = { viewModel.mouseSensitivity.value = it },
                    valueRange = 0.5f..4.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF00FFCC),
                        activeTrackColor = Color(0xFF00FFCC).copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("sensitivity_slider")
                )
            }
        }

        // Scroll Sensitivity Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Wheel Scroll Coefficient",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "x${"%.1f".format(scrollSensitivity)}",
                        color = Color(0xFFFF2E93),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Slider(
                    value = scrollSensitivity,
                    onValueChange = { viewModel.scrollSensitivity.value = it },
                    valueRange = 0.5f..3.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFF2E93),
                        activeTrackColor = Color(0xFFFF2E93).copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("scroll_sensitivity_slider")
                )
            }
        }

        // Acceleration and Tap Option Cards
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Touch Acceleration Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cursor Physics Acceleration",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Faster swipes translate into extra distance multipliers",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    }

                    Switch(
                        checked = isAcceleration,
                        onCheckedChange = { viewModel.isAccelerationEnabled.value = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00FF88),
                            checkedTrackColor = Color(0xFF00FF88).copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("config_acceleration_switch")
                    )
                }

                Divider(color = Color.White.copy(alpha = 0.1f))

                // Tap To Click Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tap Touchpad to Click",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "A single swift tap sends left mouse button click",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    }

                    Switch(
                        checked = tapToClick,
                        onCheckedChange = { viewModel.tapToClickEnabled.value = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00FF88),
                            checkedTrackColor = Color(0xFF00FF88).copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("tap_to_click_switcher")
                    )
                }
            }
        }

        // Performance & Hardware optimization settings section
        Text(
            text = "Optimization & Power Modes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.align(Alignment.Start).padding(top = 8.dp)
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // AMOLED Mode switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AMOLED Pitch Black Theme",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Turns background off to save battery on OLED panels",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    }

                    Switch(
                        checked = amoledMode,
                        onCheckedChange = {
                            viewModel.triggerVibration(15)
                            onAmoledChanged(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00FFFF),
                            checkedTrackColor = Color(0xFF00FFFF).copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("amoled_theme_toggle_btn")
                    )
                }

                Divider(color = Color.White.copy(alpha = 0.1f))

                // Low-end Hardware switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Force Performance Mode",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Disables heavy animations and gradients on legacy/low-end devices",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    }

                    Switch(
                        checked = lowEndHardware,
                        onCheckedChange = {
                            viewModel.triggerVibration(15)
                            onHardwareOptimizedChanged(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00FFFF),
                            checkedTrackColor = Color(0xFF00FFFF).copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("low_end_hardware_switch")
                    )
                }
            }
        }

        // Host metadata information card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Application Metadata",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 12.sp
                )
                Text(
                    text = "Client architecture version: 1.0.0 Pro",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
                Text(
                    text = "Target OS: Android 11 to 16 (Adapting API: ${Build.VERSION.SDK_INT})",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
                Text(
                    text = "Platform compatibility level: Moto G4 & Moto G85 Certified",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
            }
        }
    }
}
