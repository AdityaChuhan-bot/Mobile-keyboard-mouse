package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class EventPacket(
    @Json(name = "type") val type: String, // "mouse", "keyboard", "text", "clipboard", "file_chunk", "handshake", "macro"
    @Json(name = "mouseDx") val mouseDx: Float? = null,
    @Json(name = "mouseDy") val mouseDy: Float? = null,
    @Json(name = "mouseButton") val mouseButton: String? = null, // "left", "right", "middle", "double_click", "none"
    @Json(name = "mouseAction") val mouseAction: String? = null, // "move", "down", "up", "scroll"
    @Json(name = "scrollX") val scrollX: Int? = null,
    @Json(name = "scrollY") val scrollY: Int? = null,
    @Json(name = "key") val key: String? = null, // e.g. "ESC", "WIN", "ENTER", "BACKSPACE", "LEFT", "RIGHT"
    @Json(name = "text") val text: String? = null, // raw text input
    @Json(name = "modifiers") val modifiers: String? = null, // e.g. "CTRL", "ALT", "SHIFT"
    @Json(name = "fileName") val fileName: String? = null,
    @Json(name = "fileSize") val fileSize: Long? = null,
    @Json(name = "chunkIdx") val chunkIdx: Int? = null,
    @Json(name = "totalChunks") val totalChunks: Int? = null,
    @Json(name = "data") val data: String? = null, // Base64 data chunks
    @Json(name = "deviceName") val deviceName: String? = null,
    @Json(name = "deviceId") val deviceId: String? = null,
    @Json(name = "pinCode") val pinCode: String? = null
)

@JsonClass(generateAdapter = true)
data class PcStatusPacket(
    @Json(name = "pcName") val pcName: String = "Unknown PC",
    @Json(name = "osVersion") val osVersion: String = "Windows 11",
    @Json(name = "cpuName") val cpuName: String = "Unknown CPU",
    @Json(name = "ramTotal") val ramTotal: String = "16.0 GB",
    @Json(name = "ramUsed") val ramUsed: String = "4.2 GB",
    @Json(name = "gpuName") val gpuName: String = "Unknown GPU",
    @Json(name = "cpuTemp") val cpuTemp: String = "42°C",
    @Json(name = "batteryPct") val batteryPct: Int = 100,
    @Json(name = "netSpeed") val netSpeed: String = "0 Mbps",
    @Json(name = "wifiSignal") val wifiSignal: String = "Excellent",
    @Json(name = "bluetoothStatus") val bluetoothStatus: String = "Enabled",
    @Json(name = "activeApp") val activeApp: String = "Desktop",
    @Json(name = "wallpaperBase64") val wallpaperBase64: String? = null, // Mini wallpaper stream or active window preview
    @Json(name = "lockScreenActive") val lockScreenActive: Boolean = false,
    @Json(name = "currentUser") val currentUser: String = "User",
    @Json(name = "keyboardLayout") val keyboardLayout: String = "United States"
)

enum class ConnectionType {
    USB,
    BLUETOOTH,
    WIFI,
    NONE
}

sealed class ConnectionState {
    object Disconnected : ConnectionState()
    object Connecting : ConnectionState()
    data class Connected(val type: ConnectionType, val pcName: String, val address: String) : ConnectionState()
}
