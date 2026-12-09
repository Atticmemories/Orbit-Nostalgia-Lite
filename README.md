# Vagabound

A native Android TV client for [Jellyfin](https://jellyfin.org/) built for the living room:
remote-first navigation, a dark "Noire" visual style, and direct playback from your own
media server.

Vagabound is an independent client. It is not affiliated with or endorsed by the Jellyfin
project.

## Features

- **Quick Connect sign-in** — authorize with a six-digit code from the Jellyfin dashboard,
  or sign in with a server URL, username, and password.
- **Home** — a hero spotlight plus rails for Continue Watching and Recently Added
  movies and series.
- **Browse, Search, My List, Detail** — library browsing, search, a watchlist, and a
  per-title detail screen with seasons and episodes.
- **VOD playback** — a libVLC-based player with a custom on-screen HUD.
- **Live TV** — an embedded `livetv` module (AndroidX Media3 / ExoPlayer) for channel playback.
- **Resilient connection** — a primary and fallback server URL with automatic failover, and
  the session persisted to private `SharedPreferences`.

## Project layout

```
app/       Main application      (applicationId com.vagabound)
livetv/    Live TV module        (applicationId org.daenyx.tv, "Daenyx Retro TV")
gradle/    Gradle wrapper        (Gradle 8.14)
```

The main app targets **minSdk 24 / targetSdk 28 / compileSdk 36** and is written in Java and
Kotlin. It uses Android Gradle Plugin 8.11.1.

## Build

Requirements: JDK 17, Android SDK Platform 36, and a network connection to fetch
dependencies.

```bash
./gradlew assembleDebug
```

Output APKs:

- `app/build/outputs/apk/debug/app-debug.apk` — the main Vagabound app
- `livetv/build/outputs/apk/debug/` — the standalone live TV module

To build in Android Studio, open the repository root (the folder containing
`settings.gradle`) and run **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Configure the server

1. Launch **Vagabound** on the TV.
2. Open **Settings → Quick Connect & Server IPs**.
3. Either enter the six-digit Quick Connect code shown by your Jellyfin dashboard, or switch
   to manual entry and provide the server URL and credentials.

The default primary server address is `http://10.42.0.1:8096` and the default fallback is
`http://192.168.1.15:8096`. Both are editable. Point them at your own Jellyfin instance.

Server addresses and session tokens are stored in the app's private storage. Use
Vagabound only on a trusted local network and do not expose your server to the public
internet.

## Permissions

Vagabound requests only `INTERNET` and `ACCESS_NETWORK_STATE`. Cleartext HTTP traffic is
enabled so the app can reach a Jellyfin server on the local network.

## License

No license file is included in this repository yet. Add one before distributing.
