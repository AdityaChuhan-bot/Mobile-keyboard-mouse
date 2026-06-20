package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.CompanionViewModel

@Composable
fun KeyboardControlView(viewModel: CompanionViewModel) {
    val themeIndex by viewModel.keyboardThemeIndex.collectAsState()
    val opacity by viewModel.keyboardOpacity.collectAsState()
    val clipboardHistory by viewModel.clipboardHistory.collectAsState()

    var keyboardSubTab by remember { mutableStateOf(0) } // 0: Command Keys, 1: Function / Media Keys, 2: Clipboard Paste / Text

    // Choose key highlight borders depending on RGB Theme index selection
    val glowColor = remember(themeIndex) {
        when (themeIndex) {
            0 -> Color(0xFF00FFFF) // Teal Liquid
            1 -> Color(0xFFFF0055) // Pink Pulse
            2 -> Color(0xFF9900FF) // Cyber Purple
            else -> Color(0xFF00FF66) // Green Matrix
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Upper Theme Selector & Opacity Slider
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            opacity = 0.08f
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Keyboard Skins & Opacity",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Buttons for picking themes
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Teal Glass", "Pink RGB", "Violet Flow", "Green").forEachIndexed { index, name ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (themeIndex == index) glowColor.copy(alpha = 0.4f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .clickable {
                                        viewModel.triggerVibration(15)
                                        viewModel.keyboardThemeIndex.value = index
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 10.sp,
                                    color = if (themeIndex == index) Color.White else Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Opacity,
                        contentDescription = "Opacity Adjust",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = opacity,
                        onValueChange = { viewModel.keyboardOpacity.value = it },
                        valueRange = 0.3f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = glowColor,
                            activeTrackColor = glowColor.copy(alpha = 0.6f),
                            inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.weight(1f).testTag("opacity_slider_config")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Custom keyboard tabs
        TabRow(
            selectedTabIndex = keyboardSubTab,
            containerColor = Color.Transparent,
            contentColor = glowColor,
            divider = {},
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[keyboardSubTab]),
                    color = glowColor
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = keyboardSubTab == 0,
                onClick = { keyboardSubTab = 0; viewModel.triggerVibration(10) },
                text = { Text("Core Controls", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = keyboardSubTab == 1,
                onClick = { keyboardSubTab = 1; viewModel.triggerVibration(10) },
                text = { Text("Func & Medias", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = keyboardSubTab == 2,
                onClick = { keyboardSubTab = 2; viewModel.triggerVibration(10) },
                text = { Text("Clipboard Auto", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid Area for keys
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (keyboardSubTab) {
                0 -> CoreHotkeysGrid(viewModel, glowColor, opacity)
                1 -> FuncMediaGrid(viewModel, glowColor, opacity)
                2 -> ClipboardSyncGrid(viewModel, clipboardHistory, glowColor, opacity)
            }
        }
    }
}

@Composable
fun CoreHotkeysGrid(viewModel: CompanionViewModel, glowColor: Color, opacity: Float) {
    val keys = listOf(
        CompanionKeyInfo("Esc", "ESC", true),
        CompanionKeyInfo("Up Arrow", "UP"),
        CompanionKeyInfo("Tab", "TAB", true),
        CompanionKeyInfo("Win Key", "WIN", true),
        CompanionKeyInfo("Left Arrow", "LEFT"),
        CompanionKeyInfo("Down Arrow", "DOWN"),
        CompanionKeyInfo("Right Arrow", "RIGHT"),
        CompanionKeyInfo("Backspace", "BACKSPACE", true),
        CompanionKeyInfo("Enter", "ENTER", true),
        CompanionKeyInfo("Ctrl Key", "CTRL", true),
        CompanionKeyInfo("Alt Key", "ALT", true),
        CompanionKeyInfo("Shift Key", "SHIFT", true),
        CompanionKeyInfo("Spacebar", "SPACE"),
        CompanionKeyInfo("Prnt Scrn", "PRINTSCREEN", true),
        CompanionKeyInfo("Delete", "DELETE", true),
        CompanionKeyInfo("App Switch", "ALT+TAB", true)
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(keys) { key ->
            KeycapButton(
                title = key.label,
                glowColor = glowColor,
                opacity = opacity,
                isSystemModifier = key.isModifier,
                onClick = {
                    viewModel.sendKey(key.keyCode)
                },
                modifier = Modifier.testTag("key_${key.keyCode.lowercase()}")
            )
        }
    }
}

@Composable
fun FuncMediaGrid(viewModel: CompanionViewModel, glowColor: Color, opacity: Float) {
    val itemsList = listOf(
        CompanionKeyInfo("F1", "F1"),
        CompanionKeyInfo("F2", "F2"),
        CompanionKeyInfo("F3", "F3"),
        CompanionKeyInfo("F4", "F4"),
        CompanionKeyInfo("F5", "F5"),
        CompanionKeyInfo("F6", "F6"),
        CompanionKeyInfo("F7", "F7"),
        CompanionKeyInfo("F8", "F8"),
        CompanionKeyInfo("F9", "F9"),
        CompanionKeyInfo("F10", "F10"),
        CompanionKeyInfo("F11", "F11"),
        CompanionKeyInfo("F12", "F12"),
        CompanionKeyInfo("Play/Pause", "MEDIA_PLAY_PAUSE", true),
        CompanionKeyInfo("Next Track", "MEDIA_NEXT_TRACK", true),
        CompanionKeyInfo("Prev Track", "MEDIA_PREV_TRACK", true),
        CompanionKeyInfo("Volume +", "VOLUME_UP", true),
        CompanionKeyInfo("Volume -", "VOLUME_DOWN", true),
        CompanionKeyInfo("Mute PC", "VOLUME_MUTE", true)
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(itemsList) { key ->
            KeycapButton(
                title = key.label,
                glowColor = glowColor,
                opacity = opacity,
                isSystemModifier = key.isModifier,
                onClick = {
                    viewModel.sendKey(key.keyCode)
                }
            )
        }
    }
}

@Composable
fun ClipboardSyncGrid(
    viewModel: CompanionViewModel,
    clipboardItems: List<com.example.data.ClipboardItem>,
    glowColor: Color,
    opacity: Float
) {
    var rawTextToSend by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Quick type container
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = rawTextToSend,
                onValueChange = { rawTextToSend = it },
                placeholder = { Text("Type full sentences to transfer to PC...") },
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White.copy(alpha = 0.8f),
                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                    cursorColor = glowColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("pc_type_input")
            )
            
            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = {
                    if (rawTextToSend.isNotEmpty()) {
                        viewModel.sendText(rawTextToSend)
                        rawTextToSend = ""
                        viewModel.triggerVibration(40)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .glassBackground(12.dp, glowColor = glowColor, opacity = 0.2f)
                    .testTag("pc_send_text_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send text to PC Clipboard",
                    tint = glowColor
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Clipboard Sync History (Tap to paste instantly on PC)",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 6.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (clipboardItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No history recorded. Copy or send text to sync.",
                            color = Color.White.copy(alpha = 0.3f),
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                items(clipboardItems) { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassBackground(12.dp, opacity = 0.1f)
                            .clickable {
                                viewModel.triggerVibration(20)
                                viewModel.uploadClipboard(item.text)
                            }
                            .padding(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (item.text.length > 50) item.text.take(47) + "..." else item.text,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste on PC",
                                tint = glowColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeycapButton(
    title: String,
    glowColor: Color,
    opacity: Float,
    isSystemModifier: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "click"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (isPressed) glowColor else Color.White.copy(alpha = 0.3f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .clip(RoundedCornerShape(12.dp))
            .background(
                color = if (isPressed) glowColor.copy(alpha = 0.35f)
                        else if (isSystemModifier) Color.White.copy(alpha = 0.12f)
                        else Color.White.copy(alpha = 0.05f * opacity)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = glowColor),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isPressed) Color.White else Color.White.copy(alpha = 0.85f),
            fontWeight = if (isPressed || isSystemModifier) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp
        )
    }
}

data class CompanionKeyInfo(
    val label: String,
    val keyCode: String,
    val isModifier: Boolean = false
)
