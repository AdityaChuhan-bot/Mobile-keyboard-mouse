# Hybrid Keyboard & Mouse Pro — Windows Desktop Companion

A lightweight, high-performance desktop server for **Hybrid Keyboard & Mouse Pro** built in **C# and .NET 8**. It runs in the user-space (low privileges, no administrator override required) and acts as the receiver engine for pointer controls, automated keycaps, clipboard syncs, file transfer writers, and real-time diagnostic feeds.

---

## 🚀 Key Features

1. **Precision Input Injection (Win32 API)**: Utilizes low-overhead native user32 `SendInput` routines for sub-millisecond mouse coordinates offsets, clicking/dragging states, scrollwheel notches, and standard core hotkey inputs.
2. **Double-Socket Listeners**:
   - **UDP Broadcast on Port 59016**: Listens for `"DISCOVER_COMPANION"` discovery pings from Android clients and automatically broadcasts host status.
   - **TCP Stream on Port 59015**: Manages asynchronous socket sessions for full event streams, telemetry updates, and file transfers.
3. **STA Thread Clipboard Monitor**: Automatically tracks local system clipboard manipulations and pipes plain text packets down to the phone. Conversely, transfers cell phone clipboard uploads directly into the local host memory.
4. **Multi-Chunk File Rebuilder**: Progressively recreates structured base64 partitions pushed from the Android file browser directly into the `Downloads\HybridCompanion\` folder with comprehensive validation.
5. **Real-time Diagnostic Stats**: Continually captures CPU profiles, active user profiles, foreground active window handles, RAM sizes, and battery status ratios to update dynamic graphic charts on the mobile dashboard.

---

## 📊 System Requirements & Performance

- **Supported OS**: Windows 10, Windows 11 (64-bit)
- **Framework runtime**: .NET 8.0 SDK (windows desktop workload)
- **Memory footprint**: `< 15 MB` (virtually zero load, optimized for low-end 4GB RAM setups)
- **CPU Overhead**: `< 0.1%` when idle / `< 1.2%` under multi-finger pointer streams

---

## 🛠️ Step-by-Step Compilation & Launch Guide

### Option A: Standard CLI compilation
1. Ensure the **.NET 8 SDK** is installed on your Windows machine. You can download it from [dotnet.microsoft.com](https://dotnet.microsoft.com/en-us/download).
2. Open a Command Prompt (cmd) or PowerShell terminal in the companion directory:
   ```cmd
   cd windows_companion
   ```
3. Run the restore and build command:
   ```cmd
   dotnet build -c Release
   ```
4. Run the executable instantly:
   ```cmd
   dotnet run --configuration Release
   ```

### Option B: Visual Studio 2022 setup
1. Launch **Visual Studio 2022**.
2. Click **Open a project or solution** and choose the `CompanionApp.csproj` file.
3. Ensure the active configuration is set to **Release** and target platform is **Any CPU**.
4. Press `F5` or click **Start** to compile and launch.

---

## 🔒 Configuration & Firewall Policy

To allow the Android client to locate your PC automatically over Local Wi-Fi, you must open ports **59015** (TCP) and **59016** (UDP) on the Windows Defender Firewall.

### Fast PowerShell Script to adjust Firewall:
Open a PowerShell window with **Administrator privileges** and run these commands:
```powershell
# Open TCP Port 59015 for input streaming
New-NetFirewallRule -Name "HybridKM_TCP" -DisplayName "Hybrid KM - Control Stream" -Direction Inbound -Protocol TCP -LocalPort 59015 -Action Allow

# Open UDP Port 59016 for host discovery
New-NetFirewallRule -Name "HybridKM_UDP" -DisplayName "Hybrid KM - Discovery" -Direction Inbound -Protocol UDP -LocalPort 59016 -Action Allow
```

---

## 🔄 Autorun On System Startup
To configure the companion to launch automatically on login, place a shortcut of the compiled binary (`CompanionApp.exe`) inside the Windows startup directory:
1. Press `Win + R` to open the Run window.
2. Type `shell:startup` and press **Enter**.
3. Create a shortcut of the compiled `.exe` inside the explorer window that opens.
