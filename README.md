# Flick

Flick is a personal Android client for OpenAI Skydive based on [Joyride v0.1.25](https://github.com/fundotinc/joyride/tree/v0.1.25). Flick includes selected changes from [Joyride 0.1.26](https://github.com/fundotinc/joyride/releases/tag/v0.1.26) and [0.1.27](https://github.com/fundotinc/joyride/releases/tag/v0.1.27). The main branch preserves the original source.

<p align="center">
  <img src="docs/screens/cover.webp" width="720" alt="Flick on Android showing the voice session screen in dark and light modes">
</p>

Use the sun or moon to change themes. Open the menu to find Guide mode, session limits and screen sharing.

<table>
  <tr>
    <td align="center" valign="top" width="240">
      <a href="docs/screens/flick-light.webp"><img src="docs/screens/flick-light.webp" width="210" alt="Flick voice session screen in light theme with Start microphone button, 30-minute session limit, and Privacy and controls"></a><br>
      <sub><b>Light theme</b><br>Voice session &amp; privacy controls</sub>
    </td>
    <td align="center" valign="top" width="240">
      <a href="docs/screens/flick-dark.webp"><img src="docs/screens/flick-dark.webp" width="210" alt="Flick voice session screen in dark theme with Start microphone button, 30-minute session limit, and Privacy and controls"></a><br>
      <sub><b>Dark theme</b><br>Voice session start screen</sub>
    </td>
    <td align="center" valign="top" width="240">
      <a href="docs/screens/flick-controls.webp"><img src="docs/screens/flick-controls.webp" width="210" alt="Flick More options menu showing Guide mode, Session limit, Appearance, Screen sharing, widget, Quick Settings, and account actions"></a><br>
      <sub><b>Session controls</b><br>Guide mode, limits &amp; sharing menu</sub>
    </td>
  </tr>
</table>

[View Flick in the portfolio ↗](https://rohit-singh-dev.vercel.app/#project/joyride)

## Try it

Open **Flick** and tap **Try the pointer offline** or touch a target on the curve. This preview runs locally without a login or permissions. Ink starts in light mode by default. Tap the moon or sun to switch the whole screen between light and dark. Hold it or use **More options → Appearance** for System, Light, Dark or Black.

Choose **Continue** for browser sign-in. Check that you are on auth.openai.com. Flick stores encrypted access and refresh tokens using Android Keystore. Skydive runs on OpenAI’s servers. A successful sign-in does not guarantee a session. Check [OpenAI’s current eligibility guidance](https://help.openai.com/en/articles/20001745-using-skydive-on-mac-and-windows). The upstream prototype advertises macOS as the session platform. Android support is experimental and may stop working.

## Session controls

- Before starting, turn on **More options → Guide mode** to let Flick point and draw while you handle taps, swipes and typing. The setting stays on until you turn it off. Guide mode still uses Accessibility and shares your screen.
- Starting from Quick Settings or the widget brings the underlying app back after the screen sharing prompt. Starting inside Flick opens Home.
- Return to Flick to **Mute microphone** while connecting or during a call. Sharing and control continue. **Unmute microphone** turns audio input back on.
- Once connected, **Pause sharing** suspends outgoing microphone audio, new screen frames and remote actions. Wait for the paused status. Android keeps the projection active and the session timer continues. **Resume sharing** keeps your previous mute choice and requires a fresh picture before input. Tap **Stop** to end the session.

## Controls and privacy

- Flick Controls is an Accessibility service. It can inspect other apps and perform taps, swipes and text entry. Skip it if you only want to look around.
- Starting a voice session requests microphone access and Android screen sharing. OpenAI receives your screen and audio. Avoid private messages, payments, passwords and other sensitive apps while sharing.
- Stop in Flick, use the Quick Settings tile or lock the phone to end a session. Flick automatically stops after 30 minutes by default. Tap the Session limit row or choose **More options → Session limit** to set 10, 15, 30 or 60 minutes. The choice is saved on this device and applies to future sessions, including widget and Quick Settings starts. OpenAI can end a session earlier and account quotas still apply.
- Accessibility can remain enabled after Stop. Use **Privacy and controls → Turn off controls** or Android Accessibility settings to revoke it. Signing out asks the connected service to disable itself and deletes the locally stored login.

## When the shared picture goes black

A local screenshot can look normal while the shared picture is black. On OnePlus, pull down notifications and look for **App content masked**. If it is missing, search Settings for **Screen sharing protection** and review **Supported apps**. Only choose **Unmask** for content you intend to share with OpenAI. Keep payments, private messages and passwords protected. Some Android windows cannot be shared.

During a session Flick occasionally checks a small grid of brightness values from the shared picture. After two near-black samples it warns you and pauses input. A very dark photo or video can trigger this too. Return to a visible screen to resume. A black picture alone does not mute audio or stop screen sharing.

After stopping, open **More options → Screen sharing**. The last connected session’s counters stay in memory until the app process exits. They include no images, app names, typed text or account details. Near-black samples describe what reached Flick before encoding. Time without an eligible window includes both unavailable and intentionally excluded screens. A completed tap means Android delivered the gesture. Check the app itself to confirm the result.

## Development

Use JDK 21, Android SDK 37.0, Build Tools 36 or 37 and Node 24+. In Termux set ANDROID_HOME to the SDK and configure a native aapt2 in the user Gradle properties.

```sh
export ANDROID_HOME="$HOME/android-sdk"
node --test tests/*.test.mjs
sh gradlew --max-workers=3 testDebugUnitTest lintRelease assembleDebug assembleRelease
```

The release application ID is `dev.rohitsinghcoder.flick`. Debug adds `.debug`. The internal source namespace remains compatible with upstream.

Run `sh scripts/release.sh` to test and sign. It reads a private PKCS12 file called `signing.p12` with alias `flick` and a one-line `password` file in `$FLICK_KEY_DIR`, defaulting to `~/.local/share/flick`. Back up the key securely for updates. Keep both files outside Git. The APK and SHA-256 file are written to `app/build/outputs/apk/release/`.

Flick is independent of OpenAI and fun.inc. See the [MIT license](LICENSE) and [Apache 2.0 setup notices](app/src/main/assets/licenses/nos-setup.txt).
