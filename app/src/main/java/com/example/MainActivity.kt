package com.example

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.network.ConnectionState
import com.example.ui.components.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CompanionViewModel
import com.example.ui.viewmodel.CompanionViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: CompanionViewModel by viewModels {
        CompanionViewModelFactory(application)
    }

    private var clipboardListener: ClipboardManager.OnPrimaryClipChangedListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Read configuration flags
            var amoledMode by remember { mutableStateOf(true) }
            var lowEndHardware by remember { mutableStateOf(false) }

            MyApplicationTheme(darkTheme = true, amoledMode = amoledMode, dynamicColor = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (amoledMode) Color.Black else MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Glass backdrop layers
                        LiquidBackground(
                            amoledMode = amoledMode,
                            lowEndHardware = lowEndHardware
                        )

                        MainAppDashboard(
                            viewModel = viewModel,
                            amoledMode = amoledMode,
                            onAmoledChanged = { amoledMode = it },
                            lowEndHardware = lowEndHardware,
                            onHardwareChanged = { lowEndHardware = it }
                        )
                    }
                }
            }
        }

        setupSystemClipboardSync()
    }

    private fun setupSystemClipboardSync() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
            val primaryClip = clipboard.primaryClip
            if (primaryClip != null && primaryClip.itemCount > 0) {
                val copiedText = primaryClip.getItemAt(0).text?.toString()
                if (!copiedText.isNullOrEmpty()) {
                    if (viewModel.connectionState.value is ConnectionState.Connected) {
                        viewModel.uploadClipboard(copiedText)
                    }
                }
            }
        }
        clipboard.addPrimaryClipChangedListener(clipboardListener)
    }

    override fun onDestroy() {
        super.onDestroy()
        clipboardListener?.let {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.removePrimaryClipChangedListener(it)
        }
    }
}

@Composable
fun MainAppDashboard(
    viewModel: CompanionViewModel,
    amoledMode: Boolean,
    onAmoledChanged: (Boolean) -> Unit,
    lowEndHardware: Boolean,
    onHardwareChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf("mouse") } // default to Mouse pad screen

    val remoteClipboard by viewModel.remoteClipboard.collectAsStateWithLifecycle()

    // Handle remote clipboard sync triggering Android notification and copy
    LaunchedEffect(remoteClipboard) {
        remoteClipboard?.let { text ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("PC Clipboard", text)
            clipboard?.setPrimaryClip(clip)
            Toast.makeText(context, "Copied from PC: $text", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_main_scaffold"),
        containerColor = Color.Transparent,
        bottomBar = {
            BottomGlassNavBar(
                activeTab = currentTab,
                onTabSelected = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // View router with clean fading transitions
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(150, easing = LinearEasing)) togetherWith
                    fadeOut(animationSpec = tween(150, easing = LinearEasing))
                },
                label = "dashboard_router"
            ) { tab ->
                when (tab) {
                    "connect" -> ConnectionView(viewModel = viewModel)
                    "mouse" -> MouseTouchpadView(viewModel = viewModel)
                    "keyboard" -> KeyboardControlView(viewModel = viewModel)
                    "status" -> StatusMonitorView(viewModel = viewModel)
                    "files" -> FileMacroView(viewModel = viewModel)
                    "settings" -> SettingsView(
                        viewModel = viewModel,
                        amoledMode = amoledMode,
                        onAmoledChanged = onAmoledChanged,
                        lowEndHardware = lowEndHardware,
                        onHardwareOptimizedChanged = onHardwareChanged
                    )
                }
            }
        }
    }
}

@Composable
fun BottomGlassNavBar(
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .height(72.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassBackground(
                    cornerRadius = 24.dp,
                    opacity = 0.12f,
                    borderOpacity = 0.18f
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavBarButton(
                    label = "Link",
                    icon = Icons.Default.Link,
                    isActive = activeTab == "connect",
                    tag = "tab_btn_connect",
                    onClick = { onTabSelected("connect") }
                )
                NavBarButton(
                    label = "Mouse",
                    icon = Icons.Default.TouchApp,
                    isActive = activeTab == "mouse",
                    tag = "tab_btn_mouse",
                    onClick = { onTabSelected("mouse") }
                )
                NavBarButton(
                    label = "Keys",
                    icon = Icons.Default.Keyboard,
                    isActive = activeTab == "keyboard",
                    tag = "tab_btn_keyboard",
                    onClick = { onTabSelected("keyboard") }
                )
                NavBarButton(
                    label = "Status",
                    icon = Icons.Default.Assessment,
                    isActive = activeTab == "status",
                    tag = "tab_btn_status",
                    onClick = { onTabSelected("status") }
                )
                NavBarButton(
                    label = "Hotkeys",
                    icon = Icons.Default.FolderZip,
                    isActive = activeTab == "files",
                    tag = "tab_btn_files",
                    onClick = { onTabSelected("files") }
                )
                NavBarButton(
                    label = "Config",
                    icon = Icons.Default.Settings,
                    isActive = activeTab == "settings",
                    tag = "tab_btn_settings",
                    onClick = { onTabSelected("settings") }
                )
            }
        }
    }
}

@Composable
fun NavBarButton(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val selectionColor = if (isActive) Color(0xFF00FFFF) else Color.White.copy(alpha = 0.5f)
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .testTag(tag)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = selectionColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = selectionColor,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
        )
    }
}
