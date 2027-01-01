<h3 align="center"><img src=".github/assets/meetube/readme/hero.webp" alt="StellarTune" width="100%"></h3>

<p align="center">A music player for YouTube Music. Search, listen, download — no ads.</p>

<p align="center"><a href="https://github.com/Muntazir2009/StellarTune-App/releases/latest"><img src="https://raw.githubusercontent.com/Muntazir2009/StellarTune-App/badges/release.svg" height="22" alt="Release"></a> <a href="https://github.com/Muntazir2009/StellarTune-App/releases"><b>Download</b></a> · <a href="#build-it-yourself">Build it yourself</a></p>

**StellarTune** is a music-first player built from [MeeTube](https://github.com/yashoncode/meetube) (which builds on [NewTube](https://github.com/aleixrodriala/newtube) and [SmartTube](https://github.com/yuliskov/SmartTube)). Only the music side made the cut:

- **Home, Explore, Library, Search** — the full YouTube Music catalog, signed in or out
- **Background playback** — a media notification with lock-screen controls; audio keeps playing when you leave the app or swipe it away, until you stop it
- **Android Auto** — browse, search and playback in the car
- **Downloads & Smart Offline** — MP3/Opus, organized by album and artist
- **Lyrics** (synced), **Karaoke** (vocal removal), **EQ / spatial audio / bit-perfect** output
- **Widgets, lock-screen face, local phone music**

## Download

| Your phone | File |
|:--|:--|
| Most phones (64-bit) | `arm64-v8a` |
| Older, 32-bit | `armeabi-v7a` |
| Not sure | `universal` |

Android 7.0 or later. Current builds are **debug-signed** — they install as a separate app (`…stellartune.debug`) next to any release build you install later.

> Not affiliated with YouTube or Google. Your use of YouTube is subject to YouTube's terms.

## Build it yourself

```bash
git clone --recurse-submodules https://github.com/Muntazir2009/StellarTune-App.git
cd StellarTune-App
./gradlew :mobile:assembleStmobileDebug
# -> mobile/build/outputs/renamed_apks/stmobileDebug/
```

Requirements: JDK 21, Android SDK 37. More detail in [docs/BUILDING.md](docs/BUILDING.md).

## Credits & license

StellarTune exists because of the projects it stands on:

- **[SmartTube](https://github.com/yuliskov/SmartTube)** by @yuliskov — the player engine and YouTube API layer
- **[NewTube](https://github.com/aleixrodriala/newtube)** by @aleixrodriala — the phone port
- **[MeeTube](https://github.com/yashoncode/meetube)** by @yashoncode — the music experience this app carries forward

Headphone profiles come from [AutoEq](https://github.com/jaakkopasanen/AutoEq) by @jaakkopasanen.

[GPLv3](LICENSE) © 2026 yashoncode, and the SmartTube, NewTube and MeeTube contributors. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for other notices. This fork keeps the full git history; each release's source is exactly the tag it was built from.
