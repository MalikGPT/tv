# Apple TV Experience

A standalone Apple TV–inspired launcher for Amazon Fire TV (Kotlin, Jetpack Compose). It works fully offline: no accounts, no servers, no AI.

- `fire-tv-app/` – Android Studio project
- `docs/BUILD_APK.md` – build and sideload guide

Settings, hidden apps, favorites and ordering are stored on the TV.

## Features
- Apple-style rounded icons for Fire TV system apps (drawn in code; visual only, launching is unchanged)
- Folders shown as tabs under the header; create, rename, recolour, reorder, delete
- Hide / restore apps (never uninstalls), rename, reorder, search, change icon style
- Separate Uninstall button (Fire OS may refuse)
- Dark/light/auto, accent, wallpaper, icon size and spacing, single-row layout, animation intensity
