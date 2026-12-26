<div align="center">

<img src="docs/logo.png" width="144" alt="RvxMusic logo">

# RvxMusic

**An Android music player that streams from YouTube Music, with synced lyrics, offline downloads, and no crash or usage reporting SDK.**

<a href="https://github.com/rippp15k/RvxMusic/releases/latest/download/RvxMusic-universal.apk"><img src="docs/download.svg" width="300" alt="Download Now"></a>

<a href="https://github.com/rippp15k/RvxMusic/releases/latest"><img src="docs/get-it-on-github.svg" width="220" alt="Get it on GitHub"></a>

![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84)
![Language](https://img.shields.io/badge/language-Kotlin-7F52FF)
![UI](https://img.shields.io/badge/UI-Compose%20Multiplatform-4285F4)
![License](https://img.shields.io/badge/license-GPL--3.0-red)

[Download](#download) · [Features](#features) · [Setup](#feature-setup) · [Privacy](#privacy) · [Build](#build) · [Credits](#credits-and-license)

</div>

---

## Overview

RvxMusic is a modified version of [SimpMusic](https://github.com/maxrave-dev/SimpMusic) by maxrave-dev. It uses YouTube Music as its backend. It is not affiliated with, or endorsed by, YouTube, Google, Spotify, or the SimpMusic project.

| | |
|---|---|
| Based on | SimpMusic 2.8.0 (version code 65) |
| Application ID | `com.rvx.music` |
| Minimum Android | 8.0 (API 26) |
| Target SDK | 36 |
| Architectures | `arm64-v8a`, `armeabi-v7a`, `x86_64`, universal |
| Interface languages | English and 27 translations, including Indonesian |

## Download

Get the latest APK from [**Releases**](https://github.com/rippp15k/RvxMusic/releases/latest).

| File | Use it for |
|---|---|
| `RvxMusic-arm64-v8a.apk` | Most current phones |
| `RvxMusic-universal.apk` | Recommended for sharing: works on every supported device |
| `RvxMusic-armeabi-v7a.apk` | Older 32-bit phones |
| `RvxMusic-x86_64.apk` | Emulators and x86 devices |

Open the APK on your phone and allow installation from that source when Android asks.

## Features

**Playback**
- Stream songs and videos from YouTube Music and YouTube
- Offline downloads
- Crossfade, volume normalization, skip silence, playback speed
- Sleep timer and equalizer
- SponsorBlock and Return YouTube Dislike support

**Lyrics**
- Synced lyrics from SimpMusic Lyrics, YouTube, Spotify, LRCLIB, BetterLyrics, lrc.red, KuGou, and NetEase
- AI lyrics translation with your own API key (Gemini, OpenAI, OpenRouter, Groq, DeepSeek, or an OpenAI-compatible server)
- Romanization for Japanese, Chinese, Korean, Hindi, Russian, and other scripts

**Account and updates**
- Optional Google sign-in (through Supabase) on first launch, or skip it. Local playlists are backed up to your account and restored after reinstalling
- Checks GitHub Releases for a newer build when the app opens

**Library and discovery**
- YouTube Music account sign-in, library and playlists
- Charts, podcasts, and radio mixes
- Song recognition through the microphone
- Listening analytics and yearly Wrapped
- Backup and restore

**Connections**
- Last.fm, ListenBrainz, Discord Rich Presence
- Listen Together rooms
- Google Cast and Android Auto
- Home screen widgets and a Quick Settings tile
- Login and library sync with a computer on the same network

## Feature setup

| Feature | What you need |
|---|---|
| Playback, search, downloads | Nothing |
| Your YouTube Music library | Sign in to Google inside the app |
| Spotify Canvas and lyrics | Sign in to Spotify in Settings |
| AI translation | Your own provider API key in Settings |
| Last.fm scrobbling | A [Last.fm API account](https://www.last.fm/api/account/create) with callback `wordbyword://lastfm-auth`, then the `LASTFM_API_KEY` and `LASTFM_SECRET` repository secrets, then rebuild |
| ListenBrainz | Your user token |
| Discord Rich Presence | Sign in to Discord in Settings |
| Google Cast | Google Play services and a TV on the same network |
| Song recognition | Microphone permission |
| Desktop sync | Camera permission (QR code) and the same network |
| Uninterrupted background playback | Set battery usage for RvxMusic to unrestricted |

## Privacy

**Removed compared with upstream**
- Sentry crash reporting and usage statistics
- Remote promotional banners and blog notifications
- Donation, review, and lyrics-sharing pop-ups
- Update checks against the upstream repository
- Upstream official-build check

Android cloud backup is disabled for this app.

**Network connections that remain**

These services receive your IP address and the data needed to answer the request.

| Service | When |
|---|---|
| YouTube, Google | Streaming, search, sign-in |
| Lyrics providers | Loading lyrics (song ID, title, artist) |
| SponsorBlock, Return YouTube Dislike | Video ID, when the feature is on |
| Supabase, Google | Only when you sign in to your RvxMusic account |
| GitHub | Update check, player configuration, AI artist blocklist, Spotify secrets |
| Apple Music, Tidal, SimpMusic Chart | Artwork and charts |
| Shazam | Audio fingerprint, only during song recognition |
| Spotify, Last.fm, ListenBrainz, Discord, Kizzy image server, AI providers, Listen Together, Google Cast | Only when you use them |

Desktop sync sends your phone's name and model to your own computer over the local network. The optional "help build the lyrics database" setting uploads lyrics and the contributor details you enter.

## Permissions

| Permission | Why |
|---|---|
| Internet, network state | Streaming and connectivity |
| Notifications | Playback controls |
| Foreground service, wake lock | Background playback and downloads |
| Run at startup | Scheduled background tasks |
| Read audio | Local audio files |
| Write storage (Android 9 and older) | Saving images |
| Camera | QR code scanning for sync |
| Local network | Connecting to your computer |
| Microphone | Song recognition |
| Android Auto media templates | Car display |

This lists what the app declares. Libraries can add standard permissions; each build prints the final list in the GitHub Actions summary.

## Build

GitHub Actions builds and signs the APK. Upload a source zip to `drop/`, or push the source to the repository root. See [PANDUAN.md](PANDUAN.md) (Indonesian).

| Repository secret | Required | Purpose |
|---|---|---|
| `KEYSTORE_B64` | For updatable installs | Signing key |
| `KEYSTORE_PASSWORD` | For updatable installs | Signing key password |
| `LASTFM_API_KEY`, `LASTFM_SECRET` | No | Last.fm |
| `DISCORD_CLIENT_ID` | No | Discord |

To build locally with JDK 21 and the Android SDK:

```bash
./gradlew :androidApp:assembleRelease
```

The local output is unsigned.

## Credits and license

- Original project: [SimpMusic](https://github.com/maxrave-dev/SimpMusic) by [maxrave-dev](https://github.com/maxrave-dev)
- Third-party libraries are listed in the app under Settings

Licensed under [GPL-3.0](LICENSE). If you distribute the APK, you must also make the corresponding source code available.

RvxMusic does not host any music or video. Content comes from third-party services and belongs to its owners. You are responsible for following their terms of service and the laws where you live.

## Ikon

Sebagian ikon memakai [Ionicons](https://github.com/ionic-team/ionicons), lisensi MIT, Copyright (c) 2015-present Ionic. Teks lisensi: `licenses/IONICONS.txt`.
