# DotFilter

An Xposed module for [Vector](https://github.com/JingMatrix/Vector) that lets you selectively hide **Location**, **Camera**, and **Microphone** status bar privacy indicators per app.

## Features

- Independent **Location**, **Camera**, and **Microphone** toggles for every installed app (including system apps).
- Changes apply immediately—no SystemUI restart needed after toggling.

## Requirements

- Android 17 / LineageOS 24.0
- [Vector](https://github.com/JingMatrix/Vector)

## Usage

1. Install the APK.
2. Enable **DotFilter** in Vector Manager with **System UI** in scope.
3. Reboot (or restart SystemUI once).
4. Open **DotFilter** and toggle which sensors to hide for each app.
