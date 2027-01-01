# aoooa-adb Usage Guide

[简体中文](../help.md) | **English** | [Русский](../ru/help.md)

Updated January 1, 2027 for Aoooa ADB+ based on aoooa-adb v2.10.3.

## Preface

If you are new to aoooa-adb, start with Getting Started to connect a device. Then jump to screen mirroring, file management, or logs as needed. You do not need to read the entire guide before getting started.

- **Controller**: The device running aoooa-adb and initiating connections and actions.
- **Target**: The device that accepts the ADB connection and carries out those actions. When you pair and connect to the same device, it acts as both controller and target.

On phones in landscape, the bottom navigation may move to the left to leave more room for content.

This guide focuses on the controls and features of aoooa-adb. Android settings vary by version and manufacturer; follow the prompts on your device. The upstream references at the end cover system settings or third-party tools, not the app's controls.

### Permissions and Privacy

**To use all features, grant all permissions and system authorizations requested by the app. Missing permissions may prevent the related features from working. Available permission settings vary by Android version; follow the prompts shown on your device.**

The permissions and network requests for in-app update checks, downloads and installation below apply only to the original app. For ADB+ updates, see section 7.2.

- **Notifications**: Enter pairing codes from the notification shade and view service status and download progress. Enable app notifications before pairing this device.
- **Network and nearby devices**: Connect through wireless debugging and discover devices on the local network. Network access is also used to check for updates and download APKs. Some permissions are granted automatically by Android without a separate prompt.
- **File access**: Read files and APKs you select for transfer or installation. Depending on your system, access may be granted through a storage permission or the system file picker.
- **Installed app list**: Let you select apps installed on this device and install them on the target device.
- **USB access**: Allow the app to access a connected USB device. You must also approve USB debugging on the target device.
- **Install unknown apps**: Install app updates through the system package installer.
- **Shizuku authorization**: Use features that rely on Shizuku, such as capturing logs through Shizuku. Start Shizuku and grant access before using these features. This authorization is not required if you do not use them.

**This app does not steal your private data. Permissions are used only to provide features such as device connections, debugging, file transfers, app management, and logging—not to collect private data without your authorization.**

Update checks and APK downloads contact update servers or download services; not every feature works entirely offline. Logs and command output may contain sensitive information. Review them before sharing and redact sensitive details before submitting feedback. Be careful when authorizing MCP clients: allowing a client to execute commands may give it access to data on the target device.

## Contents

- [1. Getting Started](#1-getting-started)
- [2. MCP Setup](#2-mcp-setup)
- [3. Feedback](#3-feedback)
- [4. Control Mode and Screen Mirroring](#4-control-mode-and-screen-mirroring)
- [5. File and App Management](#5-file-and-app-management)
- [6. Live Logs](#6-live-logs)
- [7. Backup, Restore, and Updates](#7-backup-restore-and-updates)
- [8. Feature Notes](#8-feature-notes)
- [References](#references)
- [Afterword](#afterword)

## 1 Getting Started

### 1.1 USB Debugging (Wired Connection)

On the phone running this app, enable OTG connection if your system provides that switch. On the target device, enable "USB debugging" in Developer options. Setting names and locations vary by phone; please look up the steps for your model if needed. Device-specific instructions are not covered here.

On the aoooa-adb home screen, tap the three-line menu in the top-left and select wired debugging. Connect the devices using a USB data cable and an OTG adapter if needed. Allow the app to access the USB device, then unlock the target device and approve its USB debugging prompt. If the connection does not start automatically, tap the connection button on the wired debugging page. When the status in the top-right changes from "Disconnected" to "Connected", the connection is ready.

### 1.2 Wireless Debugging

#### Enable Wireless Debugging (Android 11 and Later)

Follow these steps on the target device. If you are pairing this phone with itself, use this phone's settings.

1. Open "Settings > About phone" and find "Build number". On some phones, it is under "Software information" or "Version information". Tap it seven times and enter your screen lock PIN or password if prompted, until developer mode is enabled. Skip this step if it is already enabled.
2. Return to Settings and find "Developer options", usually under "System" or "Additional settings". You can also search for it in Settings.
3. Connect the phone to Wi-Fi, open "Developer options > Wireless debugging", and enable it. If asked to allow debugging on the current network, approve only if you trust the network.
4. Open the Wireless debugging details page to find the connection IP address and port. Select "Pair device with pairing code" to see the pairing IP address, pairing port, and pairing code.

Setting names and locations vary by phone. These steps are for reference only; follow what your device actually shows. If an option is missing or the steps do not work, please search for instructions for your phone brand, model, and system version. Device-specific methods are not covered here. This pairing method does not apply to Android 10 or earlier.

#### Connect to a Device

Open the app. The wireless debugging page is shown by default; switch to it if needed.

- **Android 10 and earlier**: Enabling USB debugging alone does not enable wireless connections. This app can enable port `5555` on the target through an existing ADB connection. If you are not connected yet, follow [USB Debugging](#11-usb-debugging-wired-connection) to connect by USB and approve debugging on the target. On the controller, open "Tools", find "Wireless Debugging Status(5555)" in "Connected Device Info", and tap "On". The current ADB connection will close when switching modes. Return to Wireless Debugging on Home and enter the target's `IP:5555` in the general connection field. If the target already listens on another port, use that port instead. This is a TCP/IP connection, not the Android 11+ pairing procedure below.
- **Android 11 and later**: Pair the device before connecting for the first time, as described below. For a previously paired device, enter the connection IP address and port from its Wireless debugging details page into the app's general connection field, in `IP:port` format, then tap Connect.

**The pairing port and connection port are different. Use the port in the pairing-code dialog for pairing, and the port on the Wireless debugging details page for connecting. The IP address or port may change after restarting wireless debugging or switching networks. Check the current values rather than reusing an old address.**

### 1.3 Wireless Pairing

Android 11 and later devices that support system wireless debugging can pair and connect without a computer or cable. Enable wireless debugging first using the steps above.

Under "Android 11+ Pairing", choose whether to pair this device or another device, then follow the prompts.

#### Pair This Device

Enable notifications for the app, select "Pair This Device", and follow the app's prompts. Open "Wireless debugging > Pair device with pairing code" in your phone's settings. Keep the pairing dialog open, pull down the notification shade, and enter and send the current code through the app's pairing notification.

Notification-based code entry requires app notifications to be enabled. Use the code shown in the current dialog; if it expires, get a new one.

#### Pair Another Device

Connect the controller and the target to the same local network. Three pairing modes are available; the first two are recommended:

- **Smart Pairing**: On the target device, open "Wireless debugging > Pair device with pairing code" and keep the dialog open. The app discovers the pairing address and port automatically. Select the target device and enter its pairing code.
- **QR pairing**: On the target device, select "Pair device with QR code". Use that device to scan the QR code displayed by this app, then follow the prompts.
- **Manual Pairing**: Open the pairing-code dialog on the target device, then enter the IP address, pairing port, and pairing code from that dialog into this app.

If "Smart Pairing" or "QR Code Pairing" stops finding new devices, see [Discovery Stops After 60 Seconds](#81-pair-another-device-discovery-stops-after-60-seconds).

Pairing does not necessarily mean the device is connected. If the status in the top-right still says "Disconnected", return to the target device's Wireless debugging details page and enter its connection IP address and port in the app's general connection field.

### Important Notes

All wireless debugging operations above, on both Android 11 and later and Android 10 and earlier, require the devices to be on the same local network. Even on the same Wi-Fi network, a guest network or router isolation setting may prevent devices from reaching each other. If discovery fails, try manual pairing and check your network settings.

Enable debugging only on trusted networks. Do not share pairing codes with strangers or authorize devices you do not recognize. Turn off wireless debugging when it is no longer needed.

## 2 MCP Setup

Example command to read battery status:

`dumpsys battery`

Open "Settings > MCP Settings" in the app to configure MCP. The MCP (Model Context Protocol) service lets AI clients such as Claude Desktop and Cursor call the app's built-in tools over a standard protocol to dispatch and debug the connected device.

The server prefers MCP `2025-11-25` and also supports `2025-06-18` and `2024-11-05`. With `2025-11-25`, the `initialize` response includes the server icon. Each tool in `tools/list` also includes an icon. Clients that display icons can show the ADB+ robot without downloading an image.

### 2.1 Service Switch & Communication Modes

- **Enable MCP Server**: Master switch. While running, ongoing status is shown in the notification shade.
- **Allow LAN Access**: When enabled, devices on the same network can reach the local MCP service. A risk warning dialog appears before enabling, and token authentication is strongly recommended. If you still leave it off, only use it on a network you trust.
- **Communication Modes**: Standard HTTP Mode (SHTTP) and SSE Streaming Mode can be enabled in any combination, but at least one must remain on; the SSE mode has a configurable maximum number of clients (default 2). Changing the modes prompts a service restart to take effect.
- **Listening Address & Client Config**: Tap the listening address to copy it; the "Client Config (Official JSON)" can be pasted directly into clients such as Claude Desktop and Cursor.
- **Service Configuration**: Set the listening port (1024–65535). After entering or generating a token, tap **Save**. Until then the previous token remains active. With authentication enabled, clients must present the token.

### 2.2 Security Blocking Rules

The "Security Rules" section blocks high-risk commands requested by clients and supports adding, editing, and batch deletion:

- **Exact match**: Intercepts when the trimmed command string matches exactly.
- **Verb match**: Intercepts when the primary command verb matches after chained command expansion.
- Each rule may carry a description, returned to the AI as the explanation when an interception triggers.

### 2.3 Available Tools

- **Execute shell command (`execute_shell_command`)**: Runs non-interactive shell commands on the connected Android device for system management, status queries, and log filtering; overlong output is cached in pages and can be read further by passing a page number.
- **List security rules (`list_security_rules`)**: Returns the active security blocking rules (mode, pattern, and description) so the AI can proactively avoid prohibited high-risk commands.

### Important Notes

- Do not rely solely on the rules; they may be bypassed.
- Always enable token authentication when enabling LAN access.
- Authorize clients with caution: a client allowed to execute commands may access data on the target device.

## 3 Feedback

For **Aoooa ADB+**, use [the fork's issue tracker](https://github.com/saksonovdev/aoooa-adbplus/issues) or Feedback in App diagnostics.

If something goes wrong, retry the feature first. If you see an error message you do not understand, try searching for it online. If that does not resolve the problem, save the logs, then restart the app and try again; if the problem persists, you can also restart your phone after saving the logs. Do not clear the logs or app data first, as this may remove information needed to investigate.

- **Home screen logs**: Tap "Copy Log" in the home screen's log panel, then paste the text into a file or note and save it. Do not rely on the clipboard alone to keep your logs.
- **App diagnostics**: On the controller, open "Settings > App diagnostics" and tap "Export all logs" to save a ZIP. To export a single log, tap "View all logs", open the log, and tap "Export". To export several, choose "Edit" from the menu in the top-right, select the logs, and export them as a ZIP. You can also open "Usage guide" and "Feedback" from App diagnostics.
- **Find the app log files manually**: Look in `/sdcard/Android/data/com.github.saksonovdev.aoooa.adb/files/logs/` for ADB+ or `/sdcard/Android/data/com.aoooa.adb/files/logs/` for the original app. Some systems restrict access to `Android/data`, and the app uses an internal directory if external storage is unavailable. Try exporting through "App diagnostics" first. These are the app's runtime logs, not live Logcat.

For the original app, use [aoooa-adb issues](https://github.com/aoooa101/aoooa-adb-android/issues). Include the saved logs, the time of the problem, steps to reproduce it, your phone model, Android version, and app version. A GitHub account is required to submit an issue.

Logs may contain sensitive information. Redact it before submitting, and do not attach passwords, tokens, pairing codes, or ADB private keys.

## 4 Control Mode and Screen Mirroring

Establish an ADB connection on the controller's Home tab. Open "Console" in the bottom navigation, tap the three-line icon at the top-left, and choose "Control Mode". Fastboot connections do not support screen mirroring.

1. Choose a "Video quality" tier. Enable "Half-screen display" for a half-screen view, or leave it off for full screen.
2. Enable "Allow control" to send touch and key input to the target, or leave it off to view only. Turn on "Audio" separately if you want to hear the target. It works independently of "Allow control".
3. Tap "Connect" to begin mirroring. Tap "Disconnect" when finished.

**If the picture stutters, the phone heats up, or the wireless connection is unstable, try lowering the video quality. If you can see the picture but hear nothing, first check that "Audio" is enabled. If the app falls back to muted video, the audio stream could not start or is unsupported. You can still view the picture.**

## 5 File and App Management

### 5.1 File Manager

After connecting to the target, open "Console" on the controller, tap the three-line icon at the top-left, and choose "File Manager". The directories shown belong to the target.

- **Browse and organize files**: Use the "Device Path" field at the top to view or enter a path on the target, and the adjacent controls to search the current directory or refresh. Tap **+ → New Folder** to create a folder. In a target file's action menu, choose "Rename", "Copy", "Move", "Properties", or "Delete" for the corresponding action. Pasting never overwrites a target with the same name.
- **Upload a file**: Open the destination directory on the target, tap **+ → Upload File**, and select the file from the controller.
- **Download a file**: Choose "Download" from the target file's action menu, then choose where to save it on the controller.
- **Install an app or run a script**: For an APK file, choose "Install APK" in the action menu. For a script file, choose "Run Script"; the script runs with ADB privileges, so make sure you trust its source.
- **Edit file permissions**: For a regular file, choose "Permissions" in the action menu to view the current permissions and change them with "Change owner", "Change group", or "Permissions". The "Elevate (SU)" checkbox applies only to the current dialog and must be checked again after reopening. When unchecked, commands run as the ADB shell user (usually the shell user). When checked, they run as root through the device's su binary, which is useful for files the shell user cannot access; your phone may ask you to grant root access the first time.

**Keep the connection open during transfers. Deleting a file or folder removes it from the target and cannot be undone. Check the path before proceeding. Folder permissions cannot be changed.**

### 5.2 App Manager

Choose "App Manager" from the same menu to see the apps on the target. Tap **+** next to refresh to choose an APK or an installed app from the controller. "Install target" shows the app or APK name. Before installing, check the device model under **Tools → Connected Device Info**.

- **ADB Streamed Install**: Sends the APK directly to the target's system installation session without staging a temporary APK file first.
- **ADB Push Install**: Stages the APK in `/data/local/tmp` on the target before installing it. You can enable "Automatically delete temporary APK upon installation".
- **App actions**: Tap an app on the target to open its action menu, where you can "Launch", "Force Stop", "Clear Cache", "Clear Data", "Disable", "Uninstall", "Extract APK", or view "App Details". System apps uninstalled for the current user can be restored from "Uninstalled System Apps".
- **Filter and search**: Search by app name or package name at the top, or filter by "All Apps", "System Apps", "User Apps", "Running Apps", "Disabled Apps", or "Uninstalled System Apps".

**Actions such as Clear Data, Uninstall, and Disable cannot be undone. Check the app before proceeding.**

## 6 Live Logs

Open "Console" on the controller, tap the three-line icon at the top-left, and choose "Logs". Tap the play button at the bottom-right to start capture, and tap pause to stop. You can filter by log level, search for keywords, or set an app whitelist or blacklist in the log settings.

- **Capture system logs from the target**: Establish an ADB connection first. The app tries to capture Logcat through the current ADB connection before using any other source.
- **Capture system logs from the controller**: Follow [Pair This Device](#pair-this-device), establish an ADB connection to the controller itself, then start capture in "Logs". **Shizuku is not required.** If you prefer to use Shizuku, disconnect the current ADB connection, start Shizuku on the controller, and authorize this app before capturing. The app tries the current ADB connection first and uses authorized Shizuku only if it cannot start capture through ADB. See the [official Shizuku user manual](https://shizuku.rikka.app/guide/setup/) for setup.
- **Troubleshoot aoooa-adb itself**: Save the home screen's "Terminal Log" or the detailed runtime logs described in [Feedback](#3-feedback). These are not the system logs captured in "Logs" mode.

## 7 Backup, Restore, and Updates

### 7.1 Backup and Restore

On the controller, open "Settings > Backup & Restore". App settings and ADB keys are exported separately.

- **Export Settings / Import Settings**: Transfer theme, language, custom categories and command presets. **Follow system** carries over between ADB+ and the original v2.10.3. Back up your settings first: importing replaces the whole command list, even if the new list is empty. ADB+ only exports MCP settings and the token if you select them. Importing MCP settings stops the server. Review them before restarting it.
- **Export ADB Key / Import ADB Key**: Use these to move ADB credentials between controllers. Importing replaces the current credentials, so previously connected targets may require authorization or pairing again.

**Settings backups may include an MCP token, and ADB key files contain a private key. Keep both types of files secure and do not share them as logs.**

### 7.2 Check for Updates

**Aoooa ADB+.** Download the universal APK from [Releases](https://github.com/saksonovdev/aoooa-adbplus/releases).
Install over the previous ADB+ version without uninstalling to keep settings and commands. The original app installs separately.
ADB+ has no built-in updater.

In ADB+, go to **Settings → About → Updates via Obtainium**. Optionally include prereleases.
Tap **Open**, confirm the import in Obtainium and refresh the list. Importing again replaces the ADB+ settings in Obtainium.

For manual setup in Obtainium, add `https://github.com/saksonovdev/aoooa-adbplus`, use the full release tag and sort by publication date.
Keep the revision: `2026.12.29-8(v2.10.1)` and `2026.12.29-9(v2.10.1)` are separate releases.
Enable **Include prereleases** if you want test builds.

**ObtainX 2.36.0.** Add ADB+ manually. The import button in ADB+ opens Obtainium.
If you see “App already added: aoooa-adb (com.aoooa.adb)”,
ObtainX picked up the original app ID from the source code. Keep the original entry.

1. In ObtainX, tap **+** and paste the source URL:

`https://github.com/saksonovdev/aoooa-adbplus`

2. Under **Additional options for GitHub**, find **App ID - Custom** below the automatic ID detection switch.
Paste the ADB+ ID:

`com.github.saksonovdev.aoooa.adb`

3. Turn on **Include prereleases** for test builds. Leave it off for stable releases only.
4. Tap **Save**. ADB+ by `saksonovdev` appears separately from the original app.

The custom ID takes priority even if the disabled switch still shows a checkmark.

**Original aoooa-adb only:**

On the controller, open "Settings > About" and tap "Check for Updates". If an update is available, follow the app's prompts to download it and install it using the system package installer. If Android blocks installation from this source, follow the system prompt to grant permission. This updates aoooa-adb on the controller; it does not install an APK on the target.

## 8 Feature Notes

### 8.1 Pair Another Device: Discovery Stops After 60 Seconds

**Pairing and connecting are separate steps.** Pairing establishes trust using the address, pairing port, and code from the target's pairing dialog, or by scanning a QR code. The ADB connection uses the address and connection port shown on the target's main Wireless debugging screen.

The "Pair Another Device" dialog looks for the **connection port** in the background so it can connect automatically after pairing. "Smart Pairing" and "QR Code Pairing" also listen for the **pairing port** separately. After 60 seconds, the dialog stops both background listeners. **This is a limit on port discovery, not on the lifetime of the pairing code. It does not close the dialog, turn off wireless debugging, or disconnect an active ADB session.**

After pairing succeeds, the app uses the connection port it already found or briefly looks for it again. If it still says "Disconnected", enter the `IP:connection-port` from the target's main Wireless debugging screen in the controller's general connection field. Do not use the port from the pairing dialog or pair again just because the automatic connection did not start.

- **The target has not appeared yet**: Close and reopen "Pair Another Device", then open the pairing-code dialog again on the target or scan the QR code again. "Refresh" in "QR Code Pairing" only generates a new QR code; it does not restart discovery.
- **The target has already appeared**: If the target still shows a valid pairing code, you can enter it and continue. You do not need to start over just because discovery has stopped.
- **The target still does not appear**: Switch to "Manual Pairing" and enter the IP address, pairing port, and pairing code currently shown on the target. Manual pairing does not rely on discovery.

### 8.2 Tools

Open "Tools" in the bottom navigation on the controller to run the following actions on the connected device. Tap the three-line icon at the top-left to switch between "Tools" and "Presets":

- **Connected Device Info**: Shows connection status, model, OS, battery, SELinux, and more. On Android 10 and earlier, tap "On" or "Off" in the "Wireless Debugging Status(5555)" row to toggle port 5555 listening on the target.
- **Cached Apps Freezer**: Turns the target's Cached Apps Freezer on or off; the current state is shown as "Enabled" or "Disabled".
- **Modify Screen DPI**: Shows the physical default density and the current density. Enter a "Target DPI Value" in the dialog and confirm to apply it, or tap "Reset Default".
- **Screenshot**: Captures the target's current screen for preview; you can "Save to Gallery", "Retake", or "Delete Remote File".
- **ADB Auth**: Scans privileged or framework apps installed on the target, lets you select them, and grants permissions or starts services in batch. Results appear in "ADB Authorization Result".
- **Push File to Device**: Select a local file and a "Target Directory", then tap "Start Transfer".
- **Flash Partition Image**: In Fastboot mode, select an .img file, enter the "Target Partition", and tap "Flash Now". Flashing partitions is risky; confirm the image matches the partition before proceeding.

**Most tools require an ADB connection, and Fastboot tools require a Fastboot connection. Buttons that do not apply are disabled when no device is connected or the device is in Fastboot mode.**

### 8.3 Presets

ADB+ asks you to check the device and confirm before rebooting, shutting down or setting a device owner. You can enable confirmation for custom commands in the editor. Tap the star to mark a favorite.

On the "Tools" page, tap the three-line icon at the top-left and choose "Presets". The app includes built-in commands under "Frameworks", "System", "Power", and "Fastboot". Tap a command to run it on the target and view the output.

- Use the top search to filter commands. The top-right menu lets you "Add Custom Command", "New Category", or enter "Manage" to select all, "Move to Category", and "Delete Selected".
- In "Settings > General", tap "Restore Default Presets" to restore the built-in commands; a confirmation prompt appears first.
- Tapping a command while no device is connected prompts you to connect first.

### 8.4 Console and Shell Terminal

Open "Console" in the bottom navigation on the controller. It shows the "Shell Terminal" view by default. Tap the three-line icon at the top-left to switch among "Shell Terminal", "Logs", "Control Mode", "File Manager", and "App Manager"; these are the same views you reach from the menu.

In Shell Terminal, enter a command and send it to run. Above the input are quick keys for Ctrl, Tab (command completion), Enter, and common symbols. The menu at the top-right lets you "Copy Output" or "Clear". The terminal cannot run commands while no device is connected.

In ADB+, choose **⋮ → Command history** to put a previous command back in the input field without running it. History stays in memory and clears when you reconnect.

The terminal supports common ANSI sequences for text colors, reverse video, clearing the screen, moving the cursor left or right, and inserting or deleting characters. Wide characters such as Chinese ideographs use two columns. Tab stops are eight columns apart.

### 8.5 Settings Overview

If background connections keep dropping, you can request an exception under **Settings → General → Ignore Battery Optimization**. Android asks for confirmation. Allowing background activity may increase battery use.

Open "Settings" in the bottom navigation. The main pages are:

- **Preferences**: Change "Theme", "Theme Color", "Language", and "LAN Device Tap Action" (whether tapping a discovered LAN device will "Connect Directly" or "Fill Input Only"). In the **Language** dropdown, choose **Follow system**, **中文**, **English**, or **Русский**. A checkmark shows the current choice.
- **General**: ADB Proxy, port, LAN access, notification permission and restoring default presets. Only the original app has "Update Notification Settings" with "Normal", "7 Days", "14 Days", or "Never".
- **MCP Settings**, **Backup & Restore**, **Storage Management** (app size statistics and cache cleanup), **App diagnostics**, and **About**.

**ADB Proxy supports only a subset of ADB services, is not a full official ADB server, and provides no additional authentication. Enable "Allow LAN Access" only on a trusted network and turn it off when done.**

### 8.6 Frequently Asked Questions

- **The connection drops in the background.** Check the network and wireless debugging. Some phones also require you to allow background activity in the manufacturer's settings.
- **`top` or `vi` looks garbled.** The terminal appends output line by line. It cannot yet redraw the entire screen.
- **Follow system shows English.** The interface supports Chinese, English and Russian. Other system languages default to English. Choose a language under **Settings → Preferences → Language**.
- **MCP fails to start.** If the port is busy, choose a free port from 1024 to 65535 under **Settings → MCP Settings → Service Configuration**, restart the server and update the client address.
- **ADB authentication fails.** Unlock the target and confirm USB debugging. For Wi-Fi, restart wireless debugging and pair again if needed.
- **Wrong pairing code or SPAKE2 negotiation failed.** Request a new pairing code on the target and keep the dialog open as you enter the code on the controller.
- **Update checks fail.** Check your connection and try again later in case of a rate limit. For ADB+, see [section 7.2](#72-check-for-updates).
- **Mirroring goes black after switching apps.** Disconnect and reconnect. If the screen stays black, reopen Control Mode.

If the problem persists, include the app version and steps to reproduce it in your [feedback](#3-feedback).

## References

These official resources cover system settings and third-party tools, not the controls in this app. Desktop commands shown there do not represent buttons or features in aoooa-adb.

- [Android documentation: ADB, USB debugging, and wireless debugging](https://developer.android.com/tools/adb)
- [Android documentation: Enable developer options](https://developer.android.com/studio/debug/dev-options)
- [Shizuku documentation: User manual and setup](https://shizuku.rikka.app/guide/setup/)

## Afterword

Before connecting, transferring a file, or installing an app, check whether the action applies to the controller or the target. If the guide does not match what you see, follow the steps in [Feedback](#3-feedback) and include your app version and where the instructions differ.

If this project helps you, please consider giving it a Star on [GitHub](https://github.com/aoooa101/aoooa-adb-android).
