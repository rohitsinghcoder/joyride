<div align="center">

<h1>Flick for Android</h1>

<p><strong>A personal, privacy-first Android client for OpenAI Skydive — adding Guide mode, live mute/pause controls, black-screen input protection, and configurable session limits on top of Joyride.</strong></p>

<p>
  <a href="https://github.com/rohitsinghcoder/joyride/releases/latest"><img src="https://img.shields.io/github/v/release/rohitsinghcoder/joyride?label=release&style=flat-square&color=111111" alt="Latest Release"></a>
  <a href="#getting-started"><img src="https://img.shields.io/badge/Android-13%2B%20(arm64--v8a)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 13+ arm64-v8a"></a>
  <a href="#architecture"><img src="https://img.shields.io/badge/Kotlin%20%7C%20WebRTC%20%7C%20QuickJS-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin, WebRTC, QuickJS"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-2563EB?style=flat-square" alt="MIT License"></a>
</p>

<p>
  <a href="#what-flick-adds">What Flick Adds</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#session-controls">Session Controls</a> ·
  <a href="#privacy--safety">Privacy &amp; Safety</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#getting-started">Getting Started</a> ·
  <a href="https://rohit-singh-dev.vercel.app/#project/joyride">Portfolio ↗</a>
</p>

<br>

<a href="docs/screens/cover.webp">
  <img src="docs/screens/cover.webp" width="820" alt="Flick for Android showing the monochrome Ink voice session screen in dark and light themes">
</a>

</div>

---

## Overview

**Flick** is a personal Android client for [OpenAI Skydive](https://help.openai.com/en/articles/20001745-using-skydive-on-mac-and-windows) built on [`fundotinc/joyride` v0.1.25](https://github.com/fundotinc/joyride/tree/v0.1.25), incorporating selected upstream changes from [Joyride v0.1.26](https://github.com/fundotinc/joyride/releases/tag/v0.1.26), [v0.1.27](https://github.com/fundotinc/joyride/releases/tag/v0.1.27), and community proposals [#26](https://github.com/fundotinc/joyride/pull/26), [#29](https://github.com/fundotinc/joyride/pull/29), and [#38](https://github.com/fundotinc/joyride/pull/38).

- **Default branch (`flick`)**: active Flick Android client (`dev.rohitsinghcoder.flick`). See [CHANGELOG.md](CHANGELOG.md) for release history.
- **Upstream branch ([`main`](https://github.com/rohitsinghcoder/joyride/tree/main))**: preserves the original `fundotinc/joyride` source tree unmodified.

> [!IMPORTANT]
> **Experimental platform & account eligibility:** Skydive runs on OpenAI's servers, and signing in with ChatGPT does not guarantee access. Check [OpenAI's current Skydive eligibility guidance](https://help.openai.com/en/articles/20001745-using-skydive-on-mac-and-windows) before starting. Following the upstream prototype, Flick advertises `macos` as the session platform (`SkydiveSignaling.java`); Android support is experimental and may stop working at any time.

---

## What Flick Adds

| Capability | How Flick Implements It |
| --- | --- |
| **Guide mode** | Toggle **More options → Guide mode** before starting. Flick lets the assistant move the cursor, draw ink annotations, and show on-screen hints (*"Tap here"*, *"Swipe from here"*, *"Enter the text yourself"*) while blocking all remote taps, drags, and typing (`GuideAction.kt`). |
| **In-call Mute & Pause** | Return to Flick mid-session to **Mute microphone** (even while connecting) or **Pause sharing** to suspend outgoing audio, new video frames, and remote actions without tearing down the session (`SessionMicrophone.kt`). |
| **Black-frame input guard** | Samples a `64 × 96` luminance grid from incoming `MediaProjection` frames before encoding (`ScreenCheck.kt`). Two consecutive near-black samples pause remote input, retire stale frames, and warn you to check OS screen-sharing protection. |
| **Configurable session limits** | Automatically ends sessions after **30 minutes** by default, with on-device options for **10, 15, 30, or 60 minutes** (`SessionLimit.kt`) applied across in-app, widget, and Quick Settings starts. |
| **Ink UI & offline preview** | Monochrome voice interface with a decorative waveform ring (`InkControl.kt`), one-tap Light/Dark switching (plus **System** and OLED **Black** themes), and a local **Try the pointer offline** preview (`FlickPreview.kt`) needing no login or permissions. |
| **Context-preserving quick starts** | Launching from the **Quick Settings tile** (`StartTile.kt`) or **Home screen widget** (`StartWidget.kt`) returns you to the underlying app after approving screen sharing, while in-app **Start** opens Home. |
| **Android Keystore token storage** | Browser-only OAuth 2.0 PKCE sign-in (`auth.openai.com`) with access tokens, refresh tokens, and workspace routing IDs encrypted via **AES-GCM** (`AES/GCM/NoPadding`) in Android Keystore (`ChatLogin.kt`). |

---

## Screenshots

<table align="center">
  <tr>
    <td width="33%" align="center" valign="top">
      <a href="docs/screens/flick-light.webp"><img src="docs/screens/flick-light.webp" width="250" alt="Flick light theme voice session screen showing Start button, 30-minute Session limit, and Privacy and controls"></a><br>
      <sub><b>Light theme</b> — Ink voice screen, 30-min session limit &amp; privacy summary</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <a href="docs/screens/flick-dark.webp"><img src="docs/screens/flick-dark.webp" width="250" alt="Flick dark theme voice session screen showing Start button, 30-minute Session limit, and Privacy and controls"></a><br>
      <sub><b>Dark theme</b> — One-tap moon/sun toggle; long-press for System, Light, Dark, or Black</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <a href="docs/screens/flick-controls.webp"><img src="docs/screens/flick-controls.webp" width="250" alt="Flick More options menu showing Guide mode, Session limit, Appearance, Screen sharing, Home widget, Quick Settings, workspace switching, and Sign out"></a><br>
      <sub><b>More options menu</b> — Guide mode, session limits, sharing diagnostics &amp; quick launchers</sub>
    </td>
  </tr>
</table>

---

## Session Controls

### Offline preview & appearance
- Open **Flick** and tap **Try the pointer offline** (or touch any of the three targets on the curve) to test pointer motion locally — no login, Accessibility permission, or screen capture is used.
- Flick opens in **Light** mode by default. Tap the **moon / sun** icon to switch between Light and Dark, or long-press it (or open **More options → Appearance**) to choose **System**, **Light**, **Dark**, or **Black**.

### Starting & steering a session
- **Account sign-in**: Tap **Continue** to authenticate in your system browser or Custom Tabs Auth Tab. Confirm the URL is `auth.openai.com`. Use **More options → Switch account or workspace** to select a different ChatGPT workspace with Skydive enabled.
- **Guide mode**: Enable **More options → Guide mode** before starting so Flick points, draws, and displays prompts while you handle taps, swipes, and typing yourself. The toggle persists across in-app, widget, and Quick Settings launches until turned off. Guide mode still requires **Flick Controls** and shares your screen.
- **Quick launchers**: Add the **Start Flick** widget (**More options → Add Widget to Home**) or the **Quick Settings tile** (**More options → Add to Quick Settings**). Starting from either shortcut returns to the app underneath after Android's screen-sharing confirmation; starting from inside Flick navigates to Home.
- **Mute microphone**: Return to Flick while connecting or during a live call and tap **Mute microphone** / **Unmute microphone**. Screen sharing and control continue while muted.
- **Pause sharing**: Once connected, tap **Pause sharing** to suspend outgoing microphone audio, stop sending new screen frames, and drop remote actions. Wait for the paused status. Android keeps the `MediaProjection` grant and countdown timer active; **Resume sharing** restores your prior mute state and requires a fresh frame before remote input resumes. Pausing cannot recall data already transmitted.
- **Stop a session**: Tap **Stop** in Flick, tap the ongoing notification, toggle the **Quick Settings tile**, or **lock your screen** (`ACTION_SCREEN_OFF`).

---

## Privacy & Safety

Flick is designed with explicit on-device boundaries around what can be seen, controlled, and stored:

- **Explicit Accessibility consent**: **Flick Controls** (`SkydiveWindows`) is an Android Accessibility service that can read windows and perform taps, swipes, and text entry. You can skip enabling it during setup to explore the app first. Stopping a session ends screen and audio sharing, while Accessibility remains enabled until you revoke it via **Privacy and controls → Turn off controls** or Android Settings.
- **Protected windows & password guardrails**: Remote input is automatically refused while the device is locked or non-interactive, inside Flick itself, inside Android permission controllers (`permissioncontroller`) and package installers (`packageinstaller`), inside arbitrary System UI confirmation dialogs, and inside any password or sensitive text field (`SkydiveWindows.kt`, `SkydiveEditor.kt`).
- **Instant user takeover**: Any local touch interaction (`TYPE_TOUCH_INTERACTION_START`), window switch, or screen rotation immediately cancels in-flight drags, increments the `input_window` generation, and drops stale remote commands.
- **Hardware-backed token cleanup**: Access and refresh tokens live encrypted in Android Keystore (`AES/GCM/NoPadding`, `allowBackup="false"`, `usesCleartextTraffic="false"`). Choosing **Sign out** deletes the Keystore key, wipes local credentials, and asks the connected Accessibility service to disable itself.
- **Time-boxed sessions**: Sessions terminate automatically at your configured **Session limit** (default **30 minutes**; configurable to **10, 15, 30, or 60 minutes**). OpenAI may end a session earlier, and standard account usage limits still apply.
- **Data exposure reminder**: During an active session, OpenAI receives your live screen video and microphone audio. Close private messages, banking/payment apps, and password managers before starting.

<details>
<summary><strong>Troubleshooting: When the shared picture goes black &amp; Screen sharing diagnostics</strong></summary>

<br>

A local screenshot can appear completely normal even while Android delivers a black screen-sharing stream:

1. **OS privacy masking (e.g. OnePlus)**: Pull down the notification shade and look for **App content masked**. If it is not shown, search Android Settings for **Screen sharing protection** and review **Supported apps**. Only choose **Unmask** for apps you explicitly intend to share with OpenAI — keep payments, private messages, and passwords protected. Some `FLAG_SECURE` Android windows cannot be shared at all.
2. **Automatic near-black input pause**: During capture, `ScreenCheck` samples a `64 × 96` luminance grid roughly every 750 ms (excluding top/bottom system bar rows) without saving any pixels. After **two consecutive near-black samples**, Flick warns you and pauses remote input until a visible screen returns. Very dark full-screen photos or videos can trigger this too. A black picture alone does not mute audio or stop screen sharing.
3. **In-memory session counters**: After stopping a session, open **More options → Screen sharing** to review the last connected session's counters:
   - `Video frames ready for control`
   - `Near-black samples` (measured before H.264 encoding)
   - `Pauses for a black picture`
   - `No eligible window` (includes both unavailable and intentionally excluded screens)
   - `Taps completed by Android` (indicates Android delivered the gesture; verify the target app itself)

   These counters live only in process memory until the app exits and never store images, app names, typed text, or account data.

</details>

---

## Architecture

Flick separates privileged Android platform APIs (sign-in, Keystore, `MediaProjection`, WebRTC media, and Accessibility dispatch) from the Skydive wire protocol, which runs inside an isolated single-threaded **QuickJS** runtime (`SkydiveCalls.kt`). The remote peer can only send JSON events over WebRTC DataChannel `0` — never executable code or arbitrary device calls.

```mermaid
flowchart LR
    subgraph App["Android App (MainActivity)"]
        UI["Ink UI · Widget · Quick Settings"]
        Auth["ChatLogin (OAuth PKCE + Android Keystore)"]
    end

    subgraph Session["Foreground Service (SkydiveForeground)"]
        Capture["MediaProjection + H.264 + STIME v3 SEI"]
        Health["ScreenCheck (64x96 Luminance Guard)"]
        Peer["WebRTC Media & Signaling (SkydivePeer)"]
        Protocol["QuickJS Protocol Runtime (SkydiveCalls)"]
    end

    subgraph Access["Accessibility Service (SkydiveWindows)"]
        Guard["GuideAction Filter + Window Guardrails"]
        Input["SkydiveGesture & SkydiveEditor"]
        Overlay["Non-Touchable Overlays (Cursor, Ink, Labels)"]
    end

    Skydive["OpenAI Skydive (WebRTC + DataChannel 0)"]

    UI -->|"Start / Mute / Pause / Stop"| Session
    Auth -->|"Bearer Token + Workspace ID"| Peer
    Capture --> Health
    Health -->|"2 near-black samples -> pause input"| Guard
    Capture -->|"Encoded frames + NTP timestamps"| Peer
    Peer <-->|"SDP, H.264, Voice, DataChannel"| Skydive
    Peer <-->|"Frame metadata & JSON events"| Protocol
    Protocol -->|"Validated actions"| Guard
    Guard -->|"Full control"| Input
    Guard -->|"Guide mode (point & draw only)"| Overlay
    Input --> Overlay
```

### Key Pipeline Details
- **Video encoding & freshness (`SkydiveVideo.kt`)**: Hardware H.264 capped at **15 FPS**, short edge up to **640 px** (bounded to ≤ 3,600 macroblocks in either orientation), and **1.5 Mbps** ceiling with `MAINTAIN_RESOLUTION` so command coordinates stay stable. Each coded frame embeds an **STIME v3 `user_data_unregistered` SEI** carrying a monotonic `PictureClock` NTP millisecond timestamp; stale commands targeting superseded frames or window generations are dropped. See [`docs/benchmark.md`](docs/benchmark.md) for loopback video latency and bitrate measurements.
- **Protocol sandbox (`kernel/runtime/skydive/`)**: Pure ES modules (`commands.mjs`, `android.mjs`, `session.mjs`, `peer.mjs`, `timing.json`) execute in `quickjs-kt-android` and are independently unit-tested under Node.js.
- **Non-touchable overlays (`SkydiveOverlays.kt`, `SkydiveInk.kt`)**: Renders the animated pointer, desktop-matched ink pen strokes, auto-expiring caption bubbles (capped at 2 concurrent captions with 2.5 s expiry when superseded), and top status banners on `TYPE_ACCESSIBILITY_OVERLAY` with `FLAG_NOT_TOUCHABLE`.

---

## Getting Started

### Install a prebuilt release

1. Download **`Flick.apk`** and **`Flick.apk.sha256`** from the [latest GitHub Release](https://github.com/rohitsinghcoder/joyride/releases/latest) (requires **Android 13+** on **64-bit `arm64-v8a`** hardware).
2. Verify the checksum before installing:
   ```sh
   sha256sum -c Flick.apk.sha256
   ```
3. Install the APK on your device (installing over an earlier Flick release preserves settings).
4. Open **Flick**, optionally try the offline pointer preview, sign in at `auth.openai.com`, and enable **Flick Controls** in Android Accessibility settings (Samsung Galaxy devices show a tailored walkthrough for *Installed apps* and *Restricted settings*).

### Build from source

**Prerequisites:** JDK 21, Android SDK 37.0, Android Build Tools 36 or 37, and Node.js 24+. (In Termux, point `ANDROID_HOME` to your SDK and configure a native `aapt2` in `~/.gradle/gradle.properties`.)

```sh
git clone https://github.com/rohitsinghcoder/joyride.git
cd joyride
export ANDROID_HOME="$HOME/android-sdk"

# Run Node.js protocol tests
node --test tests/*.test.mjs

# Run Android unit tests, release lint, and build debug + release APKs
sh gradlew --max-workers=3 testDebugUnitTest lintRelease assembleDebug assembleRelease
```

- **Application IDs**: Release builds use `dev.rohitsinghcoder.flick`; debug builds use `dev.rohitsinghcoder.flick.debug` so both can be installed side by side. The internal Kotlin/Java namespace remains `inc.fun.joyride` for upstream compatibility.
- **Reproducible packaging**: `dependenciesInfo { includeInApk = false }` and unstripped `*.so` packaging allow builds to match without requiring the Android NDK.

<details>
<summary><strong>Signed release workflow (<code>scripts/release.sh</code>)</strong></summary>

<br>

Run `sh scripts/release.sh` to execute the Node.js and Gradle test suites, run `lintRelease`, assemble the minified release APK, sign it with `apksigner`, verify certificates, and generate a SHA-256 manifest:

```sh
# Expected outside Git in $FLICK_KEY_DIR (defaults to ~/.local/share/flick):
#   signing.p12  (PKCS#12 keystore containing key alias "flick")
#   password     (single-line keystore password file)
sh scripts/release.sh
```

Back up `signing.p12` securely for future in-place upgrades and keep both signing files outside Git. Outputs are written to:
- `app/build/outputs/apk/release/Flick.apk`
- `app/build/outputs/apk/release/Flick.apk.sha256`

</details>

---

## Project Structure

```text
.
├── app/src/main/java/inc/fun/joyride/
│   ├── MainActivity.kt               # Onboarding, Ink voice screen, menus, permissions
│   ├── ChatLogin.kt                  # OAuth 2.0 PKCE + Auth Tab + Android Keystore AES-GCM
│   ├── ChatCredentials.kt            # Bearer token + ChatGPT workspace ID pairing
│   ├── SessionLimit.kt               # 10 / 15 / 30 / 60-minute session cap persistence
│   ├── StartTile.kt                  # Quick Settings toggle tile
│   ├── StartWidget.kt                # Home screen quick-start widget
│   └── art/                          # InkControl, FlickPreview, SetupViews, GalaxyGuideView
├── kernel/service/src/inc/fun/joyride/skydive/
│   ├── SkydiveForeground.kt          # Foreground service, timers, pause/mute, dispatch loop
│   ├── SkydivePeer.kt                # WebRTC PeerConnection, audio/video tracks, DataChannel 0
│   ├── SkydiveVideo.kt               # Hardware H.264 encoder wrapper + STIME v3 SEI + PictureClock
│   ├── SkydiveSignaling.java         # Typed HTTPS SDP offer/answer exchange & error classification
│   ├── SkydiveCalls.kt               # Single-threaded QuickJS host bridging JS runtime & Android
│   ├── SkydiveWindows.kt             # AccessibilityService, window allowlist, sensitive-field guard
│   ├── GuideAction.kt                # Guide mode command-to-hint policy
│   ├── ScreenCheck.kt                # 64x96 luminance sampler & 2-sample black-screen detector
│   ├── SessionMicrophone.kt          # Mute/pause state machine synchronized with WebRTC recording
│   ├── SkydiveGesture.kt             # Continued-stroke touch & drag dispatch via Accessibility
│   ├── SkydiveEditor.kt              # Safe IME/Accessibility text entry (no clipboard, no password fields)
│   └── SkydiveOverlays.kt / SkydiveInk.kt / SkydivePointer.kt / SkydiveAnnouncement.kt
├── kernel/runtime/skydive/           # Pure ES module protocol runtime (commands, android, session, peer)
├── tests/                            # Node.js protocol & session unit tests (*.test.mjs)
├── scripts/release.sh                # Test, lint, build, sign, and SHA-256 verification script
├── docs/
│   ├── screens/                      # Curated Flick light/dark/menu screenshots & cover
│   └── benchmark.md                  # WebRTC H.264 loopback video benchmark
└── CHANGELOG.md                      # Release notes for Flick and upstream Joyride
```

---

## License & Acknowledgments

Flick is an independent project and is not affiliated with OpenAI or Fun, Inc.

- Built on [**Joyride**](https://github.com/fundotinc/joyride) by Thomas Dimson, Fun, Inc., and contributors — original upstream source is preserved on the [`main`](https://github.com/rohitsinghcoder/joyride/tree/main) branch.
- Licensed under the **[MIT License](LICENSE)** (see also [`app/src/main/assets/licenses/joyride.txt`](app/src/main/assets/licenses/joyride.txt)).
- Setup UI foundations adapted from nOS setup artwork are licensed under the **[Apache License 2.0](app/src/main/assets/licenses/nos-setup.txt)**.
