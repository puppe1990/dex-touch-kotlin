# DeX Touch

<img src="docs/icon.png" alt="DeX Touch icon" width="96" />

Native Kotlin app that mirrors and controls the Samsung DeX desktop on the Galaxy S9+ screen. Drive the DeX windows by touch, or open **Teclado** for a full-screen in-app keyboard that types straight into the remote desktop.

<img src="docs/screenshot.png" alt="DeX Touch full-screen keyboard" width="720" />

The keyboard fills the screen in landscape with letters, numbers, a symbols page, arrows, Tab, Esc, Enter and backspace, and it injects text and key events over the same control channel — the system keyboard is not involved.

The S9 needs DeX active (for example, connected to the HY300). The **DeX** button opens the system connection picker. Return to DeX Touch and use **Reconectar** if needed. Video is captured from the DeX virtual display by a scrcpy 3.3.4 server and decoded with MediaCodec; the control channel injects coordinates, touches and text into that display. Termux starts the server through authorised local ADB (`127.0.0.1:5555`). Nothing leaves the device.

## Install and develop on Termux

The app uses the project at `~/Projetos/produtos/dex-touch-kotlin` in Termux to start the local server. Enable local ADB on the S9 and Termux's `allow-external-apps` option. Have Java, Kotlin, Node.js 22 or newer, ADB, AAPT2, D8 and apksigner available.

```sh
mkdir -p ~/Projetos/produtos
git clone https://github.com/puppe1990/dex-touch-kotlin ~/Projetos/produtos/dex-touch-kotlin
cd ~/Projetos/produtos/dex-touch-kotlin
npm ci
npm run ci
bash scripts/build-apk.sh
adb -s 127.0.0.1:5555 install -r build/dex-touch.apk
```

The scripts download the Android SDK stub, JUnit, ktlint and the scrcpy 3.3.4 server into `.tools/`. Husky runs Prettier, ktlint and the unit tests before every commit. GitHub Actions runs the same check and publishes the diagnostic APK as a workflow artifact.

Open source scrcpy server (Apache 2.0): https://github.com/Genymobile/scrcpy/releases/tag/v3.3.4.
