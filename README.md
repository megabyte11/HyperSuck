<div align="center">

<img src="docs/banner.png" alt="HyperSuck Banner" width="100%" />

<br /><br />

[![Download Latest Release](https://img.shields.io/badge/DOWNLOAD_APK-RELEASES-00C896?style=for-the-badge&logo=android&logoColor=white)](https://github.com/megabyte11/HyperSuck/releases/latest)
[![Requires Shizuku](https://img.shields.io/badge/NO_ROOT-SHIZUKU-3B82F6?style=for-the-badge&logo=shield&logoColor=white)](https://shizuku.rikka.app/)
[![GitHub Release](https://img.shields.io/github/v/release/megabyte11/HyperSuck?include_prereleases&style=for-the-badge&label=VERSION&color=7C4DFF)](https://github.com/megabyte11/HyperSuck/releases)
[![CI Build](https://img.shields.io/github/actions/workflow/status/megabyte11/HyperSuck/build-apk.yml?style=for-the-badge&label=BUILD&logo=githubactions&logoColor=white)](https://github.com/megabyte11/HyperSuck/actions)

<br />

![Tested on POCO X7 Pro 12GB](https://img.shields.io/badge/Tested_on-POCO_X7_Pro_(12_GB_RAM)-10B981?style=flat-square&logo=xiaomi&logoColor=white)
![HyperOS 4](https://img.shields.io/badge/HyperOS-4.0_%7C_Android_17-0EA5E9?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![APK Size](https://img.shields.io/badge/Release_APK-~4.1_MB-F59E0B?style=flat-square)
![Languages](https://img.shields.io/badge/i18n-ES_%7C_EN_%7C_PT--BR-00C896?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

<br />

**Optimize battery life, smoothness, privacy, and gaming thermals on HyperOS — no root, zero placebos, and 0% background drain.**

[✨ Why HyperSuck](#-why-hypersuck) •
[🧩 Modules](#-application-modules) •
[📱 Hardware Tested](#-tested-on-real-hardware) •
[🚀 Quick Setup](#-quick-installation) •
[🌐 Translations](#-contributing-translations-langjson) •
[❓ FAQ](#-faq)

</div>

---

## ✨ Why HyperSuck?

HyperOS ships with aggressive passive BLE scans, background telemetry, self-waking preinstalled apps, and hidden system flags that waste RAM and battery. **HyperSuck** puts real, hardware-verified controls inside a fast Liquid/Obsidian Glass interface with full transparency:

| Feature | What it means for you |
| :--- | :--- |
| 🔓 **No Root & No Unlocked Bootloader** | Runs 100% through **Shizuku** (`uid=2000` / wireless or USB debugging), keeping your warranty and banking apps intact. |
| 🔋 **0% Background Footprint** | Apply tweaks on demand and **disconnect Shizuku immediately**. HyperSuck leaves zero hidden services running. |
| 🧪 **Zero Placebos** | Every single toggle is verified live on HyperOS 4 / Android 17 by confirming real subsystem reads — never legacy dead flags. |
| 🛡️ **Anti-Bootloop & Critical App Shield** | Locks core packages (`Joyose`, `PowerKeeper`, `SecurityCenter`, `FindDevice`) and automatically shields messaging, banking, VPN, and alarm apps. |
| ↩️ **100% Reversible (JSON Backup)** | Automatically captures your original values before your first change so you can revert everything in one tap. |
| ℹ️ **Full Transparency** | Every quick profile has a **"Preview"** sheet, and every tweak includes an **`(i)`** button detailing what it does, its impact, and how to revert it. |

---

## 📱 Tested on Real Hardware

> [!TIP]
> **Primary test device:** **POCO X7 Pro — 12 GB RAM** (`rodin` · MediaTek Dimensity 8400-Ultra · HyperOS 4.0.2.0 / Android 17).
>
> Compatible with other **Xiaomi, Redmi, and POCO** devices running **HyperOS** (Android 10–17). Hardware-specific features (such as GPU driver detection in *Gaming Lab*) adapt automatically to your device.

---

## 🧩 Application Modules

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>📊 1. Home & Live Auditor</h3>
      <ul>
        <li>Live hardware telemetry (SoC, GPU, flash type), Battery/CPU temperature, <strong>Predictive Thermal Headroom (30 s)</strong>, physical RAM + ZRAM, and active <code>ServiceRecord</code> count.</li>
        <li><strong>Simplified Home HUD &amp; Live Hardware Strip:</strong> 1-tap <em>RAM Apps</em> shortcut (<code>RunningServicesActivity</code>), accurate live multi-zone ThermalHAL readout (<code>CPU / Skin / PA</code>), collapsible 8-core CPU clock + <strong>PSI I/O</strong> + <strong>TurboSched v2 / SmartPower / Greezer</strong> strip, unified 1-card Quick Profiles, and compact Backup bar.</li>
        <li><strong>Dedicated Battery / SOT Tracker (0% background):</strong> 1-tap pill in the Hero HUD &amp; Disk header opens a standalone screen reading native <code>dumpsys batterystats --history</code> on demand for 10% drop breakdowns, active/idle drain rates, and local saved cycle history.</li>
        <li><strong>Upgraded Wakeups, Syncs &amp; Jobs Auditor:</strong> real cached app icons, readable labels, accurate WorkManager/SyncManager job parsing, <em>User Apps | All (System)</em> filter, Top 15 view, and expandable full list.</li>
        <li><strong>Quick Profiles:</strong> manual <em>Re-apply after reboot</em> (15 verified tweaks HyperOS 4 resets on boot), <em>Master Plan Battery + Smoothness</em>, and <em>Privacy & Zero Scans Only</em>.</li>
        <li>Automatic JSON backup, <strong>1-tap Full Restore</strong> (tweaks + apps back to Free), and lightweight GitHub Releases update checker (0% background).</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🧹 2. Smart Debloat (148 Packages)</h3>
      <ul>
        <li>🟢 <strong>Safe:</strong> telemetry, system ads, and preinstalled stubs with zero side effects.</li>
        <li>🟡 <strong>Ecosystem:</strong> optional Xiaomi/Google features labeled with exact impact warnings.</li>
        <li>🔴 <strong>Protected (+ Expert Override):</strong> anti-bootloop lock for critical modules with a confirmation dialog if you explicitly override it.</li>
        <li>🗑️ <strong>1-tap Trash</strong> + instant search to filter and restore any package immediately.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>⚡ 3. System Tweaks (84 Verified Controls)</h3>
      <ul>
        <li>Sticky overrides for <strong>Android 17 AdServices / Privacy Sandbox</strong> (12 flags), <strong>On-Device Personalization</strong> (6 flags), <strong>MediaMetrics OFF</strong>, <strong>DropBox 100 entries</strong>, <strong>Wi-Fi bugreport OFF + Smart Idle 4 h</strong>, <strong>Phantom Processes</strong>, internal profilers (<code>jank_monitor</code>, <code>latency_tracker</code>, <code>lock_profiling</code>, <code>looper/binder stats</code>), timezone/Autofill telemetry, <code>content_capture</code> 3-lock unbind, and <code>logcat -G 64K</code>.</li>
        <li>Non-destructive containment for 8 hidden HyperOS daemons (incl. <code>securityadd</code> ads/analytics) and optional <code>xmsf</code> (<code>PowerInsight</code> stays shielded to prevent <code>BackgroundServiceStartNotAllowedException</code> crashes); <strong>Xiaomi GNSS Power Optimize v4</strong>, <strong>Wi-Fi APF v4 offloads + 180 s RA filter</strong>, <strong>LinkTurbo OFF</strong>, <strong>19 BLE/HFP controls</strong>, 30 min background GPS throttle, DHCP Rapid Commit, native <strong>90 Hz / 60 Hz / Adaptive</strong> selector, and Bluetooth AOT.</li>
        <li>Clear <code>Optimized</code> / <code>Stock</code> pills, explicit <strong>Resets on reboot</strong> tags, and visible warning banners whenever a toggle has trade-offs.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>❄️ 4. App Control + Hibernation</h3>
      <ul>
        <li>Clean 3-state selector (<strong>Free | Sleep | Freeze</strong>) plus a single compact micro-chip row: <strong>Hibernate</strong> (hidden for games), <strong>No Net</strong> (Android 17 native BPF <code>chain3</code> total firewall — blocks foreground &amp; background without VPN), <strong>Sensors Off</strong> (<code>cmd sensorservice set-uid-state idle</code>), and 1-tap <strong>Privacy</strong> (6 persistent <code>appops</code>: clipboard, local network, BLE/Wi-Fi scan, activity recognition, usage stats).</li>
        <li>Freeze applies Android 17 background restrictions + <strong>Xiaomi Auto-Start <code>10008</code> OFF</strong> + <strong>kernel <code>cmd netpolicy</code> firewall</strong>; Hibernate adds <code>cmd app_hibernation</code>.</li>
        <li>Instant search, automatic keyboard/SMS detection, editable per-app shield (+270 recognized apps), RAM lock cleaner (<code>locked_apps</code>), curated preinstalled drainer support (Google Photos/Drive recommended Sleep, Gallery/MiSound shielded), Doze whitelist sync, and direct Xiaomi Battery settings shortcut.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎮 5. Gaming Lab (No Game Launcher)</h3>
      <ul>
        <li><strong>Gaming Efficiency (&lt; 44 °C):</strong> <code>cmd game set --mode 4</code> presets (<code>Eco 45·0.90</code>, <code>45·0.85</code>, <code>60·0.85</code>), real panel Hz sync (<code>secure.miui_refresh_rate</code>), optional background net silence, and foreground thermal traffic light (<code>headroom 30</code>).</li>
        <li>Single-active Resolution/FPS profile guarantee across both rows, discreet ART row when already compiled to <code>speed</code>, and one-time <code>perf_proc_game_List</code> + <code>turbo_sched_core_app_list</code> cleanup.</li>
        <li>Optional <strong>Google ANGLE</strong> (OpenGL → Vulkan), cooler-only <strong>Fixed Performance Mode</strong>, manual <strong>Pre-Game RAM Cache Purge</strong> (<code>perf.drop_caches=3</code>), and live <strong>Joyose / FPSGO / MAGT / TurboSched v2</strong> inspector.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>💾 6. Disk, ART & Zero Myths</h3>
      <ul>
        <li>Post-OTA maintenance: <code>pm art cleanup</code> + real <code>fstrim</code> for UFS storage.</li>
        <li><strong>Bulk ART Accelerator:</strong> boost all pending apps at once in <code>speed-profile</code> or <code>speed</code> with live per-app progress, plus state-synced per-app controls.</li>
        <li><strong>Memory Extension</strong> status check, Ghost User <code>999</code> cleanup, and the built-in <strong>Zero Myths Policy</strong> (21 debunked tweaks).</li>
      </ul>
    </td>
  </tr>
</table>

---

## ✨ Liquid Glass UI & Multi-Language Support

- Floating **Liquid Glass / Obsidian Glass** bottom navigation bar with real interactive backdrop blur (`Haze` / hardware `RenderEffect` on Android 12+, smooth fallback on Android 10–11, 120 FPS spring physics).
- Integrated language switcher button (`ES` / `EN` / `PT`) in the bottom bar for **instant hot-swapping** with zero app restart and automatic system locale detection.

---

## 🚀 Quick Installation

> [!NOTE]
> Takes under **3 minutes** — no PC or USB cable required.

1. **Install [Shizuku](https://shizuku.rikka.app/download/)** (from Play Store or official GitHub).
2. **Start Shizuku via Wireless Debugging:**
   - Enable *Developer options* → *Wireless debugging* and follow the pairing steps inside Shizuku until it says **"Shizuku is running"**.
   - *(On Xiaomi/POCO, also enable **"USB debugging (Security settings)"** if prompted).*
3. **Download & install HyperSuck:**
   - Grab **`HyperSuck-vX.X.X.apk`** (~4.1 MB) from [**Releases**](https://github.com/megabyte11/HyperSuck/releases/latest).
4. **Connect, optimize, and disconnect:**
   - Open HyperSuck, tap **Connect Shizuku**, grant permission, review any changes, and disconnect Shizuku when done.

---

## 🌐 Contributing Translations (`lang/*.json`)

HyperSuck ships an open, zero-code localization system. Every JSON file inside the root [`lang/`](lang/) folder is automatically packaged by Gradle and dynamically discovered at runtime.

| File | Language | Short Code |
| :--- | :--- | :--- |
| `lang/es.json` | Español | `ES` |
| `lang/en.json` | English | `EN` |
| `lang/pt-BR.json` | Português (Brasil) | `PT` |

### How to add a new language
1. Copy `lang/en.json` to `lang/<bcp47-code>.json` (for example `lang/fr.json`, `lang/de.json`, or `lang/id.json`).
2. Update the metadata fields at the top:
   ```json
   {
     "code": "fr",
     "name": "Français",
     "shortCode": "FR",
     "flag": "🇫🇷",
     "strings": { ... },
     "tweaks": { ... },
     "profiles": { ... },
     "myths": { ... },
     "debloat": { ... }
   }
   ```
3. Keep all placeholders (`{0}`, `{1}`, `{post_count}`, `{master_count}`) intact and keep bottom-bar tab labels short (≤ 8 characters) so they never clip on 390–412 dp screens.
4. Open a Pull Request — no Kotlin code changes needed!

---

## ❓ FAQ

<details>
<summary><strong>Do I need Root or an unlocked Bootloader?</strong></summary>
<br />
No. HyperSuck works 100% without root using temporary shell permissions through Shizuku. It never modifies system partitions or breaks Play Integrity / banking apps.
</details>

<details>
<summary><strong>Can this cause a bootloop or damage my phone?</strong></summary>
<br />
HyperSuck locks critical HyperOS packages (<code>Joyose</code>, <code>PowerKeeper</code>, <code>PowerInsight</code>, <code>SecurityCenter</code>, <code>GuardProvider</code>, <code>FindDevice</code>) and separates ecosystem features clearly in yellow. Safety thermal limits are never bypassed.
</details>

<details>
<summary><strong>Does Shizuku need to stay running in the background?</strong></summary>
<br />
No. System tweaks, debloat, and app containment persist without Shizuku. After rebooting your phone, simply open HyperSuck and tap the manual <strong>Re-apply after reboot</strong> button on Home to restore the 15 settings that HyperOS 4 resets at boot.
</details>

<details>
<summary><strong>How do I revert everything?</strong></summary>
<br />
Before your first tweak, HyperSuck saves your original values in a <strong>JSON Backup</strong>. Tap <em>Revert</em> or <em>Restore All</em> on Home anytime, and use the <strong>Trash</strong> tab in Debloat to reinstall packages in 1 tap.
</details>

<details>
<summary><strong>How do I update without losing my backup?</strong></summary>
<br />
All official builds on <a href="https://github.com/megabyte11/HyperSuck/releases">Releases</a> share the same signing key — just install the new APK right over your existing one.
</details>

---

## 🛠️ Build from Source

```bash
git clone https://github.com/megabyte11/HyperSuck.git
cd HyperSuck
gradle :app:assembleRelease
```

---

## 🙏 Credits & Acknowledgments

- **Roblox Extras (FastFlags concept):** Inspired by **[FastStrap](https://github.com/chardxDev/FastStrap)** by **chardxDev** (**MIT License**), which pioneered Shizuku-based `/data/local/tmp/ClientAppSettings.json` configuration on Android without root.
  - HyperSuck only includes a small curated set of verified flags plus a HyperOS 4 `PowerKeeper` 120 Hz fix. For the full FastFlags catalog and custom editor, please support and use the original **[FastStrap](https://github.com/chardxDev/FastStrap)** app.
  - *Notice to original author:* **chardxDev** has full right to request removal of this integration at any time and it will be removed immediately.

---

## 📄 License

Distributed under the **MIT License**. See [LICENSE](LICENSE) for details.

---

<div align="center">

<sub>Built with Kotlin &amp; Jetpack Compose · Tested on <strong>POCO X7 Pro (12 GB RAM)</strong></sub>

</div>
