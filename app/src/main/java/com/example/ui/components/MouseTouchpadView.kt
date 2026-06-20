package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.CompanionViewModel

@Composable
fun MouseTouchpadView(viewModel: CompanionViewModel) {
    val sensitivity by viewModel.mouseSensitivity.collectAsState()
    val scrollSensitivity by viewModel.scrollSensitivity.collectAsState()
    val isAcceleration by viewModel.isAccelerationEnabled.collectAsState()
    val tapToClick by viewModel.isAccelerationEnabled.collectAsState()

    var touchPosition by remember { mutableStateOf<Offset?>(null) }
    var activeTouchesCount by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Upper telemetry info bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Precision Glass Engine",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sensitivity: x${"%.1f".format(sensitivity)} | Speed Accelerate: ${if (isAcceleration) "ON" else "OFF"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            // Simple quick mute or layout swap
            IconButton(
                onClick = { 
                    viewModel.triggerVibration(40)
                    viewModel.sendKey("VOLUME_MUTE")
                },
                modifier = Modifier.testTag("vol_mute_button")
            ) {
                Icon(
                    imageVector = Icons.Default.VolumeMute,
                    contentDescription = "Quick PC Mute",
                    tint = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main Touchpad Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .glassBackground(
                    cornerRadius = 24.dp,
                    opacity = 0.08f,
                    borderOpacity = 0.22f,
                    glowColor = Color(0xFF00FFFF)
                )
                .testTag("main_precision_touchpad")
                .pointerInput(Unit) {
                    // Let's hook the raw multi-touch down/up/move/drag
                    // to properly implement click, drag, scroll
                    awaitPointerEventScope {
                        while (true) {
                            val event: PointerEvent = awaitPointerEvent()
                            activeTouchesCount = event.changes.size

                            when (event.type) {
                                PointerEventType.Press -> {
                                    val position = event.changes.first().position
                                    touchPosition = position
                                    viewModel.triggerVibration(10)
                                }
                                PointerEventType.Move -> {
                                    val changes = event.changes
                                    if (changes.size == 1) {
                                        // 1-Finger move (Drag/Cursor position)
                                        val change = changes[0]
                                        val dragAmount = change.position - change.previousPosition
                                        if (dragAmount != Offset.Zero) {
                                            viewModel.handleMouseMove(
                                                dx = dragAmount.x,
                                                dy = dragAmount.y,
                                                action = "move"
                                            )
                                        }
                                        touchPosition = change.position
                                    } else if (changes.size == 2) {
                                        // 2-Finger Scroll
                                        val change1 = changes[0]
                                        val prev1 = change1.previousPosition
                                        val pos1 = change1.position
                                        
                                        val dy = pos1.y - prev1.y
                                        val dx = pos1.x - prev1.x
                                        if (Math.abs(dy) > 2f || Math.abs(dx) > 2f) {
                                            viewModel.handleMouseScroll(
                                                scrollX = (dx / 4).toInt(),
                                                scrollY = (dy / 4).toInt()
                                            )
                                        }
                                    }
                                }
                                PointerEventType.Release -> {
                                    touchPosition = null
                                    activeTouchesCount = 0
                                }
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (tapToClick) {
                                viewModel.handleMouseMove(0f, 0f, action = "down", button = "left")
                                viewModel.handleMouseMove(0f, 0f, action = "up", button = "left")
                                viewModel.triggerVibration(15)
                            }
                        },
                        onDoubleTap = {
                            viewModel.handleMouseMove(0f, 0f, action = "down", button = "double_click")
                            viewModel.triggerVibration(40)
                        },
                        onLongPress = {
                            // Drag Lock toggle or left down holding
                            viewModel.handleMouseMove(0f, 0f, action = "down", button = "left")
                            viewModel.triggerVibration(60)
                        }
                    )
                }
                .drawBehind {
                    // Draw localized glow on user's active touch
                    touchPosition?.let { pos ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x6600FFFF), Color.Transparent),
                                center = pos,
                                radius = 120.dp.toPx()
                            ),
                            radius = 120.dp.toPx(),
                            center = pos
                        )
                        // Floating ripple line
                        drawCircle(
                            color = Color(0x9900FFFF),
                            radius = 28.dp.toPx(),
                            center = pos,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (touchPosition == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Gesture,
                        contentDescription = "Gesture Hint",
                        tint = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "1 Finger: Move Cursor",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.4f)
                    )
                    Text(
                        text = "2 Fingers: Scroll Window",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.4f)
                    )
                    Text(
                        text = "Tap: Left Click | Double Tap: Select",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.3f)
                    )
                }
            } else {
                // Glow badge showing active count
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .glassBackground(12.dp, opacity = 0.2f)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$activeTouchesCount Finger(s) Active",
                        color = Color(0xFF00FFCC),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hardware Glass Buttons Row (L / Middle Scrollwheel / R)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left click button block
            GlassCard(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .testTag("left_click_button"),
                cornerRadius = 18.dp,
                opacity = 0.15f,
                glowColor = Color(0xFF00FF88),
                onClick = {
                    viewModel.triggerVibration(25)
                    viewModel.handleMouseMove(0f, 0f, action = "down", button = "left")
                    viewModel.handleMouseMove(0f, 0f, action = "up", button = "left")
                }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = "Left Mouse Button",
                        tint = Color(0xFF00FF88),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "LEFT CLICK",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Middle Scroll Helper
            GlassCard(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .testTag("middle_click_button"),
                cornerRadius = 18.dp,
                opacity = 0.12f,
                onClick = {
                    viewModel.triggerVibration(30)
                    viewModel.handleMouseMove(0f, 0f, action = "down", button = "middle")
                    viewModel.handleMouseMove(0f, 0f, action = "up", button = "middle")
                }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.UnfoldMore,
                        contentDescription = "Scroll Wheel",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "SCROLL M",
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            // Right click button block
            GlassCard(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .testTag("right_click_button"),
                cornerRadius = 18.dp,
                opacity = 0.15f,
                glowColor = Color(0xFFFF2E93),
                onClick = {
                    viewModel.triggerVibration(25)
                    viewModel.handleMouseMove(0f, 0f, action = "down", button = "right")
                    viewModel.handleMouseMove(0f, 0f, action = "up", button = "right")
                }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Mouse,
                        contentDescription = "Right Mouse Button",
                        tint = Color(0xFFFF2E93),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "RIGHT CLICK",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}
