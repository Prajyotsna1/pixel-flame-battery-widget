# Pixel Flame — Dynamic Battery Widget

A minimalist, continuously animated **dark pixel-fire battery widget** crafted for **Nothing OS** (tested on **Nothing Phone (4a)** / Android 16).

![Pixel Flame Battery Widget Preview](assets/preview.jpg)

## Features

- **Dynamic Pixel Fire:** Crisp, unblurred square-pixel flame in **Nothing Red (`#D71921`)**, deep crimson, and coral-red core pixels on a pitch-dark matte charcoal hardware tile (`#121214`) with 4 recessed corner micro-screws.
- **Live Battery Intensity Scaling:** As your battery drains, the flame's height, width, pixel density, and floating embers shrink organically (`FULL` → `STEADY` → `LOW` → `CRITICAL`).
- **50W Charging Boost:** Automatically intensifies when plugged into a charger and displays live charging wattage (`⚡`).
- **Smooth Home-Screen Animation:** Uses a lightweight 6-frame native Android `<ViewFlipper>` loop right inside the home screen widget — zero extra permissions, tiny memory footprint.
- **Interactive Preview App:** Includes a live battery-intensity test slider (`5%`–`100%`) and one-tap **Add Widget to Home** pinning.

## Installation

1. Download the latest `pixel-flame-battery-v1.0.0.apk` from the **Releases** tab (or build from source below).
2. Install the APK on your Android / Nothing OS device.
3. Open **Pixel Flame** and tap **ADD PIXEL FLAME WIDGET**, or long-press your home screen → **Widgets → Pixel Flame**.
4. Tap the widget anytime to force an immediate refresh (also auto-updates on power connect/disconnect, low-battery events, and periodic system ticks).

## Building from Source

Requirements: JDK 17+ and Android SDK (API 35).

```bash
./gradlew :app:assembleDebug
```

For a minified release build:

```bash
./gradlew :app:assembleRelease
```

## Permissions

**None.** Uses only Android's standard `BatteryManager` / `ACTION_BATTERY_CHANGED` telemetry — 100% offline, zero network access, zero tracking.

## License

MIT — see [LICENSE](LICENSE).
