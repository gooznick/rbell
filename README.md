# RBell

<p align="center">
  <img src="assets/banner.png" width="500" alt="RBell — Fast. Short. Alarms."/>
</p>

A simple Android alarm clock with one unique feature: **you choose how many seconds the alarm rings before it stops automatically**.

## Features

- Pick any date and time for the alarm
- Scroll wheel for hours and minutes
- Set the alarm duration from 1 to 60 seconds — it stops on its own
- Works in Doze mode (uses `setExactAndAllowWhileIdle`)
- Foreground service plays the alarm at full alarm volume, bypassing silent mode

## Requirements

- Android 8.0+ (API 26)
- On Android 12+: grant the "Schedule exact alarms" permission when prompted

## Build

Open the project in Android Studio and click **Run**, or from the command line:

```bash
./gradlew assembleDebug
```

## Version

v1.0
