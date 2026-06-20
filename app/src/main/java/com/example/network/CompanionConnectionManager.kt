package com.example.network

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

data class DiscoveredServer(
    val name: String,
    val ipAddress: String,
    val port: Int = 59015,
    val lastSeen: Long = System.currentTimeMillis()
)

object CompanionConnectionManager {
    private const val TAG = "ConnectionManager"
    private const val TCP_PORT = 59015
    private const val UDP_PORT = 59016
    private val BT_UUID = UUID.fromString("3df67140-5a3d-4299-8d8a-669c3a37a1f5")

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val eventAdapter = moshi.adapter(EventPacket::class.java)
    private val statusAdapter = moshi.adapter(PcStatusPacket::class.java)

    private val managerScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _pcStatus = MutableStateFlow<PcStatusPacket?>(null)
    val pcStatus: StateFlow<PcStatusPacket?> = _pcStatus.asStateFlow()

    private val _discoveredServers = MutableStateFlow<List<DiscoveredServer>>(emptyList())
    val discoveredServers: StateFlow<List<DiscoveredServer>> = _discoveredServers.asStateFlow()

    private val _fileTransferProgress = MutableStateFlow(0f) // 0 to 1f, -1 for error
    val fileTransferProgress: StateFlow<Float> = _fileTransferProgress.asStateFlow()

    private val _clipboardSync = MutableStateFlow<String?>(null)
    val clipboardSync: StateFlow<String?> = _clipboardSync.asStateFlow()

    // Under-the-hood socket threads
    private var tcpSocket: Socket? = null
    private var btSocket: BluetoothSocket? = null
    private var currentOutputStream: OutputStream? = null
    private var currentInputStream: InputStream? = null
    private var keepReading = false

    private var autoConnectJob: Job? = null
    private var udpDiscoveryJob: Job? = null

    // For device vibration / gesture feedback
    private var vibrator: Vibrator? = null

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        startUdpServiceDiscovery()
        startConnectionDaemon()
    }

    private fun startUdpServiceDiscovery() {
        udpDiscoveryJob?.cancel()
        udpDiscoveryJob = managerScope.launch {
            var udpSocket: DatagramSocket? = null
            val buffer = ByteArray(2048)
            while (isActive) {
                try {
                    if (udpSocket == null || udpSocket.isClosed) {
                        udpSocket = DatagramSocket(UDP_PORT).apply {
                            soTimeout = 5000
                            broadcast = true
                        }
                    }
                    val packet = DatagramPacket(buffer, buffer.size)
                    udpSocket.receive(packet)
                    val dataStr = String(packet.data, 0, packet.length).trim()
                    
                    // Format: "HYBRID_PC_DISCOVERY|PC_NAME"
                    if (dataStr.startsWith("HYBRID_PC_DISCOVERY")) {
                        val parts = dataStr.split("|")
                        val pcName = if (parts.size > 1) parts[1] else "Windows PC"
                        val ip = packet.address.hostAddress ?: ""
                        if (ip.isNotEmpty()) {
                            val currentList = _discoveredServers.value.filter { it.ipAddress != ip }
                            val newServer = DiscoveredServer(name = pcName, ipAddress = ip)
                            _discoveredServers.value = currentList + newServer
                        }
                    }
                } catch (e: Exception) {
                    // Timeout or network state change
                    delay(1000)
                }
            }
            udpSocket?.close()
        }
    }

    private fun startConnectionDaemon() {
        autoConnectJob?.cancel()
        autoConnectJob = managerScope.launch {
            while (isActive) {
                if (_connectionState.value is ConnectionState.Disconnected) {
                    _connectionState.value = ConnectionState.Connecting

                    // 1. USB ADB Loop (Try matching localhost address for forwarded socket ports)
                    val usbConnected = tryConnectTcp("127.0.0.1", TCP_PORT, ConnectionType.USB, "USB Tether/ADB")
                    if (usbConnected) {
                        delay(2000)
                        continue
                    }

                    // 2. WiFi Auto Connect
                    val discovered = _discoveredServers.value.firstOrNull { 
                        System.currentTimeMillis() - it.lastSeen < 20000 
                    }
                    if (discovered != null) {
                        val wifiConnected = tryConnectTcp(discovered.ipAddress, TCP_PORT, ConnectionType.WIFI, discovered.name)
                        if (wifiConnected) {
                            delay(2000)
                            continue
                        }
                    }

                    // 3. Bluetooth Bonded Server Loop
                    val btConnected = tryBluetoothConnect()
                    if (btConnected) {
                        delay(2000)
                        continue
                    }

                    _connectionState.value = ConnectionState.Disconnected
                }
                delay(4000)
            }
        }
    }

    private suspend fun tryConnectTcp(host: String, port: Int, type: ConnectionType, fallbackName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Attempting TCP Connection to $host:$port ($type)")
            val socket = Socket()
            socket.connect(InetSocketAddress(host, port), 2000)
            
            // Established TCP Socket!
            tcpSocket = socket
            currentOutputStream = socket.getOutputStream()
            currentInputStream = socket.getInputStream()
            keepReading = true

            _connectionState.value = ConnectionState.Connected(type, fallbackName, host)
            triggerHaptic(50) // Short feedback
            
            // Launch Reading loop
            launchReaderLoop()
            
            // Send Handshake
            sendHandshake(fallbackName)
            return@withContext true
        } catch (e: Exception) {
            Log.v(TAG, "TCP connect failed to $host: ${e.message}")
            false
        }
    }

    private suspend fun tryBluetoothConnect(): Boolean = withContext(Dispatchers.IO) {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return@withContext false
        if (!adapter.isEnabled) return@withContext false

        try {
            val bondedDevices = adapter.bondedDevices ?: return@withContext false
            for (device in bondedDevices) {
                Log.d(TAG, "Checking Bt Bonded Device: ${device.name}")
                // Try establishing RFCOMM
                try {
                    val socket = device.createRfcommSocketToServiceRecord(BT_UUID)
                    socket.connect()
                    
                    btSocket = socket
                    currentOutputStream = socket.outputStream
                    currentInputStream = socket.inputStream
                    keepReading = true

                    _connectionState.value = ConnectionState.Connected(ConnectionType.BLUETOOTH, device.name ?: "BT Windows Device", device.address)
                    triggerHaptic(50)

                    launchReaderLoop()
                    sendHandshake("BT Device")
                    return@withContext true
                } catch (socketEx: IOException) {
                    Log.v(TAG, "RFCOMM connect failed to ${device.name}: ${socketEx.message}")
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Bluetooth security permissions missing", e)
        } catch (e: Exception) {
            Log.e(TAG, "Bluetooth Scan error", e)
        }
        false
    }

    private fun launchReaderLoop() {
        managerScope.launch(Dispatchers.IO) {
            val reader = BufferedReader(InputStreamReader(currentInputStream))
            while (keepReading) {
                try {
                    val rawLine = reader.readLine() ?: break
                    if (rawLine.isNotEmpty()) {
                        handleIncomingPayload(rawLine)
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "Reader loop disconnected: ${e.message}")
                    break
                }
            }
            disconnect()
        }
    }

    private fun handleIncomingPayload(payload: String) {
        try {
            // Check packet type. It is either PcStatusPacket or custom Events (like Clipboard)
            if (payload.contains("\"pcName\"")) {
                val status = statusAdapter.fromJson(payload)
                if (status != null) {
                    _pcStatus.value = status
                }
            } else {
                val event = eventAdapter.fromJson(payload) ?: return
                when (event.type) {
                    "clipboard" -> {
                        _clipboardSync.value = event.text
                    }
                    "file_progress" -> {
                        _fileTransferProgress.value = event.mouseDx ?: 0f
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse incoming: $payload", e)
        }
    }

    private fun sendHandshake(localName: String) {
        val model = Build.MODEL ?: "Android Device"
        val packet = EventPacket(
            type = "handshake",
            deviceName = model,
            deviceId = Build.SERIAL ?: UUID.randomUUID().toString().take(12),
            pinCode = "1234"
        )
        sendPacket(packet)
    }

    fun sendPacket(packet: EventPacket) {
        managerScope.launch(Dispatchers.IO) {
            try {
                val json = eventAdapter.toJson(packet) + "\n"
                currentOutputStream?.let { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error writing packet: ${packet.type}", e)
                disconnect()
            }
        }
    }

    // Interactive commands
    fun sendMouseMove(dx: Float, dy: Float, button: String = "none", action: String = "move") {
        sendPacket(EventPacket(
            type = "mouse",
            mouseDx = dx,
            mouseDy = dy,
            mouseButton = button,
            mouseAction = action
        ))
    }

    fun sendMouseScroll(scrollX: Int, scrollY: Int) {
        sendPacket(EventPacket(
            type = "mouse",
            mouseAction = "scroll",
            scrollX = scrollX,
            scrollY = scrollY
        ))
    }

    fun sendKeyPress(key: String, modifiers: String? = null) {
        sendPacket(EventPacket(
            type = "keyboard",
            key = key,
            modifiers = modifiers
        ))
        triggerHaptic(15)
    }

    fun sendTextInput(text: String) {
        sendPacket(EventPacket(
            type = "text",
            text = text
        ))
    }

    fun sendClipboardText(text: String) {
        sendPacket(EventPacket(
            type = "clipboard",
            text = text
        ))
    }

    fun sendFileInChunks(context: Context, uri: Uri) {
        managerScope.launch(Dispatchers.IO) {
            var inputStream: InputStream? = null
            try {
                _fileTransferProgress.value = 0.01f
                val contentResolver = context.contentResolver
                // Query name & sizes
                var fileName = "transfer_file"
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIdx) ?: "transfer_file"
                    }
                }

                inputStream = contentResolver.openInputStream(uri) ?: throw IOException("Cannot open local URI")
                val totalBytes = inputStream.available().toLong()
                val buffer = ByteArray(32768) // 32KB chunks
                var bytesRead: Int
                var chunkIdx = 0
                val chunksList = mutableListOf<ByteArray>()
                
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    chunksList.add(buffer.copyOf(bytesRead))
                }
                
                val totalChunks = chunksList.size
                _fileTransferProgress.value = 0.05f

                for (i in 0 until totalChunks) {
                    if (_connectionState.value is ConnectionState.Disconnected) {
                        _fileTransferProgress.value = -1f // Err
                        return@launch
                    }
                    val chunkData = chunksList[i]
                    val base64Data = Base64.encodeToString(chunkData, Base64.DEFAULT)
                    
                    val packet = EventPacket(
                        type = "file_chunk",
                        fileName = fileName,
                        fileSize = totalBytes,
                        chunkIdx = i,
                        totalChunks = totalChunks,
                        data = base64Data
                    )
                    sendPacket(packet)
                    
                    val progress = (i + 1).toFloat() / totalChunks
                    _fileTransferProgress.value = progress
                    delay(30) // yield slightly to ensure stream stability
                }
                _fileTransferProgress.value = 1.0f // Completed
                triggerHaptic(100)
            } catch (e: Exception) {
                Log.e(TAG, "File Transfer failed", e)
                _fileTransferProgress.value = -1f
            } finally {
                inputStream?.close()
            }
        }
    }

    fun triggerHaptic(durationMs: Long) {
        vibrator?.let { v ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    fun disconnect() {
        keepReading = false
        _connectionState.value = ConnectionState.Disconnected
        _pcStatus.value = null

        try {
            tcpSocket?.close()
        } catch (_: Exception) {}
        try {
            btSocket?.close()
        } catch (_: Exception) {}

        tcpSocket = null
        btSocket = null
        currentInputStream = null
        currentOutputStream = null
    }

    fun connectToManualIp(ip: String) {
        managerScope.launch {
            disconnect()
            _connectionState.value = ConnectionState.Connecting
            val success = tryConnectTcp(ip, TCP_PORT, ConnectionType.WIFI, "Manual Server")
            if (!success) {
                _connectionState.value = ConnectionState.Disconnected
            }
        }
    }
}
