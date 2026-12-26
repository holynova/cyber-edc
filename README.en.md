# Cyber EDC

[简体中文](README.md) · [Interactive demo](https://cyber-edc.xiaosang.cc/) · [Android APK](https://github.com/holynova/cyber-edc/releases/tag/v0.6.3) · [GitHub](https://github.com/holynova/cyber-edc)

Slide a magnetic tab until it clicks into place, flick a spinner, or press a spring and catch it on the rebound. Cyber EDC is a collection of 17 mechanical toys for Android. Motion, sound and vibration follow the same gestures. Try five toys in your browser for a preview of motion and sound. Install the app for haptic feedback.

<img src="assets/screenshot.png" width="270" alt="The Android magnetic slider at its third stop">


Scan to open the demo and download the APK

<img src="assets/qr.png" alt="Cyber EDC QR" width="150">

## Installation

Download CyberEDC-0.6.3.apk on Android 8.0 or newer. Compare its SHA-256 with the checksum on the release page. Open the file and follow the installation prompts. The production package cc.xiaosang.edc.app can coexist with the earlier test app cc.xiaosang.edc. Each keeps separate settings. The app works offline and only requests vibration permission. Its controls are in Chinese.

## Playing

Tap the grid icon or the toy name to open the collection. Swipe across empty space to switch toys. Select 单手 to move the toy closer to your thumb and 双手 to center it. The four corners icon hides the controls. Tap the speaker to mute mechanical sounds.

Open 手感 to tune the current toy. Each starts at 40 ms and remembers its own pulse width from 30 to 60 ms. Try the three dial types for discrete steps, spring return, and free rotation. Hold a spring for about 720 ms or drag it to change the compression. Release to start the rebound. The tuning panel also includes a waveform editor and motor tests. Actual output depends on the device, OS settings and motor capabilities.

## Build and verify

Install JDK 17 and Android SDK 36. Set JAVA_HOME and ANDROID_HOME, then run the following from the repository root.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

For your own production build, prepare a private EDC_SIGNING_DIR with release.p12 (alias cyber-edc) and its password in a file named password. After resolving dependencies, run `scripts/release.sh` with Android build tools 35.0.0 installed. It runs offline tests, lint, signing and alignment checks, writing the APK and its checksum to dist/public. Never commit signing material.

Run `pnpm dev` with Python 3 to preview the website. To test direct downloads, put the published APK and its .sha256 in dist/public and run `pnpm stage`. Only the website loads Umami analytics.

## Media and licensing

The Blender scripts generate the toy parts. The screenshots and silent video show the app in the Android emulator. Nine sound samples were edited from nonmusical effects generated with Sound. See [mechanism notes](docs/mechanisms.md) and [dial experiments](docs/smart-dial.md) in Chinese. Third-party components retain their own licenses. No additional license to redistribute project code or assets has been granted.
