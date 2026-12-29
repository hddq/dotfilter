# DotFilter

An Xposed module that lets you selectively hide **Location**, **Camera**, and **Microphone** status bar privacy indicators per app.

[![GitHub Downloads](https://img.shields.io/github/downloads/hddq/dotfilter/total?logo=github&label=GitHub%20downloads)](https://github.com/hddq/dotfilter/releases)

Apps like Syncthing or WireGuard clients require 24/7 location access when features like Wi-Fi/SSID whitelisting are enabled, leaving the status bar privacy dot permanently visible and defeating its purpose—you get used to seeing it and stop noticing when another app accesses your sensors. DotFilter lets you whitelist specific trusted apps so they can keep using location in the background without showing the dot, while non-whitelisted apps (like a maps app or an app unexpectedly requesting location) still trigger the indicator normally. The same per-app whitelisting also works for microphone and camera indicators.

## 📥 Download

<p align="center">
  <a href="https://f-droid.org/packages/org.hddq.dotfilter"><img src="assets/badges/get-it-on-fdroid.png" alt="Get it on F-Droid" height="40"></a>&nbsp;
  <a href="https://github.com/hddq/dotfilter/releases"><img src="assets/badges/get-it-on-github.svg" alt="Get it on GitHub" height="40"></a>&nbsp;
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22org.hddq.dotfilter%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fhddq%2Fdotfilter%22%2C%22author%22%3A%22hddq%22%2C%22name%22%3A%22DotFilter%22%7D"><img src="assets/badges/get-it-on-obtainium.png" alt="Get it on Obtainium" height="40"></a>
</p>

<p align="center">
  Official F-Droid updates may be delayed. For instant updates directly from CI, <a href="https://fdroid.link/#https://fdroid.hddq.org/repo?fingerprint=A0B4263C095D99C34423F4171D458930CD4167C154A79D38DFC9F6EC0925A595">add the custom repository</a>
</p>

## 📸 Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="DotFilter screenshot 1" width="32%" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="DotFilter screenshot 2" width="32%" />
</p>

## ✨ Features

- Independent **Location**, **Camera**, and **Microphone** toggles for every installed app (including system apps).
- Changes apply immediately—no SystemUI restart needed after toggling.

## 📋 Requirements

- **Android 12+**
- [Vector](https://github.com/JingMatrix/Vector) or another compatible Xposed framework

> **Note:** Tested on **LineageOS 24.0 (Android 17) and 22.2 (Android 15)** with **Vector**, where it works great. It should work on Android 12+ and may also work on other Xposed frameworks, though other setups are untested.

## 🚀 Usage

1. Install the APK.
2. Enable **DotFilter** in your Xposed manager (e.g. Vector Manager) with **System UI** in scope.
3. Reboot (or restart SystemUI once).
4. Open **DotFilter** and toggle which sensors to hide for each app.
