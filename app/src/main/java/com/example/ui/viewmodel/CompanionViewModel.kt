package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.CompanionDatabase
import com.example.data.CompanionRepository
import com.example.data.ClipboardItem
import com.example.data.Macro
import com.example.data.TrustedDevice
import com.example.network.CompanionConnectionManager
import com.example.network.ConnectionState
import com.example.network.ConnectionType
import com.example.network.EventPacket
import com.example.network.PcStatusPacket
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

    private val database: CompanionDatabase by lazy {
        Room.databaseBuilder(
            application,
            CompanionDatabase::class.java,
            "hybrid_companion_db"
        ).fallbackToDestructiveMigration().build()
    }

    private val repository: CompanionRepository by lazy {
        CompanionRepository(database.dao())
    }

    // Settings State variables
    val mouseSensitivity = MutableStateFlow(1.5f) // scale multiplier
    val isAccelerationEnabled = MutableStateFlow(true)
    val tapToClickEnabled = MutableStateFlow(true)
    val scrollSensitivity = MutableStateFlow(1.0f)
    val keyboardThemeIndex = MutableStateFlow(0) // 0: Cosmic Liquid, 1: RGB Pulse, 2: Dark Glass, 3: AMOLED Pure
    val keyboardOpacity = MutableStateFlow(0.85f)

    // Flow states from Room persisted store
    val trustedDevices: StateFlow<List<TrustedDevice>> by lazy {
        repository.trustedDevices.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val macros: StateFlow<List<Macro>> by lazy {
        repository.macros.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val clipboardHistory: StateFlow<List<ClipboardItem>> by lazy {
        repository.clipboardHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    // Network flow pipes
    val connectionState = CompanionConnectionManager.connectionState
    val pcStatus = CompanionConnectionManager.pcStatus
    val discoveredServers = CompanionConnectionManager.discoveredServers
    val fileTransferProgress = CompanionConnectionManager.fileTransferProgress
    val remoteClipboard = CompanionConnectionManager.clipboardSync

    init {
        // Init Network Layer
        CompanionConnectionManager.initialize(application)
        
        // Pop macros if empty
        viewModelScope.launch {
            macros.first() // wait for flow load
            if (macros.value.isEmpty()) {
                prepopulateDefaultMacros()
            }
        }
    }

    private suspend fun prepopulateDefaultMacros() {
        val defaults = listOf(
            Macro(name = "Lock PC", shortcutKeys = "WIN+L", isSystemPreset = true),
            Macro(name = "Task Manager", shortcutKeys = "CTRL+SHIFT+ESC", isSystemPreset = true),
            Macro(name = "Show Desktop", shortcutKeys = "WIN+D", isSystemPreset = true),
            Macro(name = "Close Window", shortcutKeys = "ALT+F4", isSystemPreset = true),
            Macro(name = "Media Play/Pause", shortcutKeys = "MEDIA_PLAY", isSystemPreset = true),
            Macro(name = "Mute Audio", shortcutKeys = "VOLUME_MUTE", isSystemPreset = true),
            Macro(name = "Copy", shortcutKeys = "CTRL+C", isSystemPreset = true),
            Macro(name = "Paste", shortcutKeys = "CTRL+V", isSystemPreset = true)
        )
        for (m in defaults) {
            repository.addMacro(m)
        }
    }

    // Actions
    fun connectToManualIp(ip: String) {
        CompanionConnectionManager.connectToManualIp(ip)
    }

    fun disconnect() {
        CompanionConnectionManager.disconnect()
    }

    fun handleMouseMove(dx: Float, dy: Float, action: String = "move", button: String = "none") {
        var finalDx = dx * mouseSensitivity.value
        var finalDy = dy * mouseSensitivity.value
        
        if (isAccelerationEnabled.value) {
            // Basic acceleration formula: faster swipes yield higher response
            val velocity = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
            val scale = 1f + (velocity * 0.15f)
            finalDx *= scale
            finalDy *= scale
        }
        
        CompanionConnectionManager.sendMouseMove(finalDx, finalDy, button, action)
    }

    fun handleMouseScroll(scrollX: Int, scrollY: Int) {
        val finalX = (scrollX * scrollSensitivity.value).toInt()
        val finalY = (scrollY * scrollSensitivity.value).toInt()
        CompanionConnectionManager.sendMouseScroll(finalX, finalY)
    }

    fun triggerVibration(duration: Long = 20) {
        CompanionConnectionManager.triggerHaptic(duration)
    }

    fun sendKey(key: String, modifiers: String? = null) {
        CompanionConnectionManager.sendKeyPress(key, modifiers)
    }

    fun sendText(text: String) {
        CompanionConnectionManager.sendTextInput(text)
        viewModelScope.launch {
            repository.addClipboardItem(ClipboardItem(text = text))
        }
    }

    fun uploadClipboard(text: String) {
        CompanionConnectionManager.sendClipboardText(text)
        viewModelScope.launch {
            repository.addClipboardItem(ClipboardItem(text = text))
        }
    }

    fun sendFile(context: Context, uri: Uri) {
        CompanionConnectionManager.sendFileInChunks(context, uri)
    }

    fun addCustomMacro(name: String, keys: String) {
        viewModelScope.launch {
            repository.addMacro(Macro(name = name, shortcutKeys = keys.uppercase()))
        }
    }

    fun deleteMacro(macro: Macro) {
        viewModelScope.launch {
            repository.removeMacro(macro)
        }
    }

    fun deleteTrustedDevice(device: TrustedDevice) {
        viewModelScope.launch {
            repository.removeDevice(device)
        }
    }

    fun addTrustedDevice(device: TrustedDevice) {
        viewModelScope.launch {
            repository.addDevice(device)
        }
    }

    fun clearClipboardHistory() {
        viewModelScope.launch {
            repository.clearClipboard()
        }
    }
}

class CompanionViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CompanionViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CompanionViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
