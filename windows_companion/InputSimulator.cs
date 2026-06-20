using System;
using System.Runtime.InteropServices;

namespace CompanionApp
{
    public static class InputSimulator
    {
        [DllImport("user32.dll", SetLastError = true)]
        private static extern uint SendInput(uint nInputs, INPUT[] pInputs, int cbSize);

        [DllImport("user32.dll")]
        private static extern bool GetCursorPos(out POINT lpPoint);

        [DllImport("user32.dll")]
        private static extern bool SetCursorPos(int x, int y);

        [StructLayout(LayoutKind.Sequential)]
        struct POINT
        {
            public int X;
            public int Y;
        }

        [StructLayout(LayoutKind.Explicit)]
        struct INPUT
        {
            [FieldOffset(0)] public int type;
            [FieldOffset(8)] public MOUSEINPUT mi;
            [FieldOffset(8)] public KEYBDINPUT ki;
        }

        [StructLayout(LayoutKind.Sequential)]
        struct MOUSEINPUT
        {
            public int dx;
            public int dy;
            public uint mouseData;
            public uint dwFlags;
            public uint time;
            public IntPtr dwExtraInfo;
        }

        [StructLayout(LayoutKind.Sequential)]
        struct KEYBDINPUT
        {
            public ushort wVk;
            public ushort wScan;
            public uint dwFlags;
            public uint time;
            public IntPtr dwExtraInfo;
        }

        private const int INPUT_MOUSE = 0;
        private const int INPUT_KEYBOARD = 1;

        private const uint MOUSEEVENTF_MOVE = 0x0001;
        private const uint MOUSEEVENTF_LEFTDOWN = 0x0002;
        private const uint MOUSEEVENTF_LEFTUP = 0x0004;
        private const uint MOUSEEVENTF_RIGHTDOWN = 0x0008;
        private const uint MOUSEEVENTF_RIGHTUP = 0x0010;
        private const uint MOUSEEVENTF_MIDDLEDOWN = 0x0020;
        private const uint MOUSEEVENTF_MIDDLEUP = 0x0040;
        private const uint MOUSEEVENTF_WHEEL = 0x0800;
        private const uint MOUSEEVENTF_HWHEEL = 0x01000;

        private const uint KEYEVENTF_EXTENDEDKEY = 0x0001;
        private const uint KEYEVENTF_KEYUP = 0x0002;

        public static void SimulateMouseMove(float dx, float dy)
        {
            GetCursorPos(out POINT point);
            // Translate speed coordinate changes safely
            int targetX = point.X + (int)Math.Round(dx);
            int targetY = point.Y + (int)Math.Round(dy);
            SetCursorPos(targetX, targetY);
        }

        public static void SimulateMouseButton(string button, string action)
        {
            uint flagDown = 0;
            uint flagUp = 0;

            switch (button.ToLower())
            {
                case "left":
                    flagDown = MOUSEEVENTF_LEFTDOWN;
                    flagUp = MOUSEEVENTF_LEFTUP;
                    break;
                case "right":
                    flagDown = MOUSEEVENTF_RIGHTDOWN;
                    flagUp = MOUSEEVENTF_RIGHTUP;
                    break;
                case "middle":
                    flagDown = MOUSEEVENTF_MIDDLEDOWN;
                    flagUp = MOUSEEVENTF_MIDDLEUP;
                    break;
                case "double_click":
                    // Simulate double quick actions
                    SimulateMouseButton("left", "down");
                    SimulateMouseButton("left", "up");
                    System.Threading.Thread.Sleep(50);
                    SimulateMouseButton("left", "down");
                    SimulateMouseButton("left", "up");
                    return;
            }

            INPUT[] inputs = new INPUT[1];
            inputs[0].type = INPUT_MOUSE;

            if (action == "down")
                inputs[0].mi.dwFlags = flagDown;
            else if (action == "up")
                inputs[0].mi.dwFlags = flagUp;
            else
            {
                // full click sequence
                inputs = new INPUT[2];
                inputs[0].type = INPUT_MOUSE;
                inputs[0].mi.dwFlags = flagDown;
                inputs[1].type = INPUT_MOUSE;
                inputs[1].mi.dwFlags = flagUp;
            }

            SendInput((uint)inputs.Length, inputs, Marshal.SizeOf(typeof(INPUT)));
        }

        public static void SimulateScroll(int scrollX, int scrollY)
        {
            INPUT[] inputs = new INPUT[1];
            inputs[0].type = INPUT_MOUSE;
            if (scrollY != 0)
            {
                inputs[0].mi.dwFlags = MOUSEEVENTF_WHEEL;
                inputs[0].mi.mouseData = (uint)(-scrollY * 120); // standard win delta
            }
            else if (scrollX != 0)
            {
                inputs[0].mi.dwFlags = MOUSEEVENTF_HWHEEL;
                inputs[0].mi.mouseData = (uint)(scrollX * 120);
            }
            SendInput(1, inputs, Marshal.SizeOf(typeof(INPUT)));
        }

        public static void SimulateKeyPress(string key, string? modifiers = null)
        {
            ushort vk = GetVirtualKeyCode(key);
            if (vk == 0) return;

            // Extract secondary hotkeys (e.g. WIN, CTRL, ALT, SHIFT)
            bool ctrl = modifiers?.Contains("CTRL") ?? false || key == "CTRL";
            bool alt = modifiers?.Contains("ALT") ?? false || key == "ALT";
            bool shift = modifiers?.Contains("SHIFT") ?? false || key == "SHIFT";
            bool win = modifiers?.Contains("WIN") ?? false || key == "WIN";

            int index = 0;
            // Pre-key taps for modifiers
            int totalEvents = 2 + (ctrl ? 2 : 0) + (alt ? 2 : 0) + (shift ? 2 : 0) + (win ? 2 : 0);
            INPUT[] inputs = new INPUT[totalEvents];

            // 1. Modifier Downs
            if (ctrl) inputs[index++] = CreateKeyboardInput(0x11, false);
            if (alt) inputs[index++] = CreateKeyboardInput(0x12, false);
            if (shift) inputs[index++] = CreateKeyboardInput(0x10, false);
            if (win) inputs[index++] = CreateKeyboardInput(0x5B, false);

            // 2. Base Key Down
            inputs[index++] = CreateKeyboardInput(vk, false);

            // 3. Base Key Up
            inputs[index++] = CreateKeyboardInput(vk, true);

            // 4. Modifier Ups
            if (win) inputs[index++] = CreateKeyboardInput(0x5B, true);
            if (shift) inputs[index++] = CreateKeyboardInput(0x10, true);
            if (alt) inputs[index++] = CreateKeyboardInput(0x12, true);
            if (ctrl) inputs[index++] = CreateKeyboardInput(0x11, true);

            SendInput((uint)inputs.Length, inputs, Marshal.SizeOf(typeof(INPUT)));
        }

        private static INPUT CreateKeyboardInput(ushort vk, bool keyUp)
        {
            INPUT input = new INPUT();
            input.type = INPUT_KEYBOARD;
            input.ki.wVk = vk;
            input.ki.dwFlags = keyUp ? KEYEVENTF_KEYUP : 0;
            return input;
        }

        private static ushort GetVirtualKeyCode(string keyName)
        {
            switch (keyName.ToUpper())
            {
                case "ESC": return 0x1B;
                case "WIN": case "LWIN": return 0x5B;
                case "TAB": return 0x09;
                case "BACKSPACE": return 0x08;
                case "ENTER": return 0x0D;
                case "SPACE": return 0x20;
                case "UP": return 0x26;
                case "DOWN": return 0x28;
                case "LEFT": return 0x25;
                case "RIGHT": return 0x27;
                case "DELETE": return 0x2E;
                case "PRINTSCREEN": return 0x2C;
                case "VOLUME_UP": return 0xAF;
                case "VOLUME_DOWN": return 0xAE;
                case "VOLUME_MUTE": return 0xAD;
                case "MEDIA_PLAY": case "MEDIA_PLAY_PAUSE": return 0xB3;
                case "MEDIA_NEXT_TRACK": return 0xB0;
                case "MEDIA_PREV_TRACK": return 0xB1;
                
                // Function Keys
                case "F1": return 0x70;
                case "F2": return 0x71;
                case "F3": return 0x72;
                case "F4": return 0x73;
                case "F5": return 0x74;
                case "F6": return 0x75;
                case "F7": return 0x76;
                case "F8": return 0x77;
                case "F9": return 0x78;
                case "F10": return 0x79;
                case "F11": return 0x7A;
                case "F12": return 0x7B;

                default:
                    if (keyName.Length == 1)
                        return (ushort)keyName[0];
                    return 0;
            }
        }
    }
}
