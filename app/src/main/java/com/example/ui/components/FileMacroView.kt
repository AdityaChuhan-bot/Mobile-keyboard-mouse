package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Macro
import com.example.ui.viewmodel.CompanionViewModel

@Composable
fun FileMacroView(viewModel: CompanionViewModel) {
    val macros by viewModel.macros.collectAsState()
    val fileProgress by viewModel.fileTransferProgress.collectAsState()
    val context = LocalContext.current

    var newMacroName by remember { mutableStateOf("") }
    var newMacroKeys by remember { mutableStateOf("") }
    var isAddingMacro by remember { mutableStateOf(false) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                viewModel.triggerVibration(50)
                viewModel.sendFile(context, it)
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Core File Transfer Deck
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            opacity = 0.1f,
            glowColor = Color(0xFF00FF66)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Ultra File Transfer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Send pictures or documents to connected PC",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Cloud upload icon",
                        tint = Color(0xFF00FF66)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom select area styled as drag drop spot
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .glassBackground(16.dp, opacity = 0.2f)
                        .clickable {
                            viewModel.triggerVibration(20)
                            // Open any file contract
                            fileChooserLauncher.launch(arrayOf("*/*"))
                        }
                        .testTag("select_file_upload_trigger"),
                    contentAlignment = Alignment.Center
                ) {
                    if (fileProgress > 0f && fileProgress < 1.0f) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Transmitting Chunked Buffers: ${(fileProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF00FFCC),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = fileProgress,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color(0xFF00FFCC),
                                trackColor = Color.White.copy(alpha = 0.1f)
                            )
                        }
                    } else if (fileProgress >= 1.0f) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Transfer successful",
                                tint = Color(0xFF00FF66),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Finished! Upload complete",
                                color = Color(0xFF00FF66),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (fileProgress < 0f) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = "Transfer error",
                                tint = Color.Red,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Transfer failed or interrupted",
                                color = Color.Red,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = "Folder open icon",
                                tint = Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Select document or media payload...",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Macros Header & Add form toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Programmable Hotkey Macros",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Automate long or painful computer keys",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            IconButton(
                onClick = {
                    viewModel.triggerVibration(20)
                    isAddingMacro = !isAddingMacro
                },
                modifier = Modifier.testTag("toggle_math_add")
            ) {
                Icon(
                    imageVector = if (isAddingMacro) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = "Toggle custom macro field",
                    tint = Color(0xFF00FFFF)
                )
            }
        }

        // Expanded macro editor container
        AnimatedVisibility(visible = isAddingMacro) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .glassBackground(16.dp, opacity = 0.15f)
                    .padding(14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Add Custom Hotkey Macro",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 12.sp
                    )

                    TextField(
                        value = newMacroName,
                        onValueChange = { newMacroName = it },
                        placeholder = { Text("Hotkey Name (e.g. Open Browser)") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White.copy(alpha = 0.8f),
                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("add_macro_name_input")
                    )

                    TextField(
                        value = newMacroKeys,
                        onValueChange = { newMacroKeys = it },
                        placeholder = { Text("Key Combination (e.g. CTRL+ALT+T)") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White.copy(alpha = 0.8f),
                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("add_macro_combo_input")
                    )

                    Button(
                        onClick = {
                            if (newMacroName.isNotEmpty() && newMacroKeys.isNotEmpty()) {
                                viewModel.addCustomMacro(newMacroName, newMacroKeys)
                                newMacroName = ""
                                newMacroKeys = ""
                                isAddingMacro = false
                                viewModel.triggerVibration(40)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFFF)),
                        modifier = Modifier.align(Alignment.End).testTag("save_custom_macro_btn")
                    ) {
                        Text("Add Hotkey", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Grid listing macros
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(macros) { macro ->
                MacroGlassButton(
                    macro = macro,
                    onTrigger = {
                        viewModel.sendKey(macro.shortcutKeys)
                    },
                    onDelete = {
                        viewModel.deleteMacro(macro)
                    }
                )
            }
        }
    }
}

@Composable
fun MacroGlassButton(
    macro: Macro,
    onTrigger: () -> Unit,
    onDelete: () -> Unit
) {
    var holdDeleteConfirm by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        cornerRadius = 16.dp,
        opacity = 0.08f,
        borderOpacity = 0.18f,
        glowColor = if (macro.isSystemPreset) Color(0x3300FFFF) else Color(0x33FFFF00),
        onClick = onTrigger
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Text(
                    text = macro.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    text = macro.shortcutKeys,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            if (!macro.isSystemPreset) {
                IconButton(
                    onClick = {
                        if (holdDeleteConfirm) {
                            onDelete()
                        } else {
                            holdDeleteConfirm = true
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                ) {
                    Icon(
                        imageVector = if (holdDeleteConfirm) Icons.Default.Check else Icons.Default.Delete,
                        contentDescription = "Delete custom Macro code",
                        tint = if (holdDeleteConfirm) Color.Red else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
