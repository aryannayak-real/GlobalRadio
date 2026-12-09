# Meridian

**World radio, tuned properly.**

Meridian is a native Android internet radio app for listening to live stations
from every country on the map. No account, no algorithm, no recommendation
feed — just the world, broadcasting.

Built with Kotlin, Jetpack Compose and Android Media3. Station discovery is
powered by the community-run [Radio Browser](https://www.radio-browser.info/)
directory, with hand-picked [SomaFM](https://somafm.com/) and
[Radio Paradise](https://radioparadise.com/) channels alongside it.

## Download

Grab the latest APK from the **[v2.1.1 release](https://github.com/aryannayak-real/GlobalRadio/releases/tag/v2.1.1)**:
`Meridian-v2.1.1-debug.apk`.

- Android 7.0 (API 24) or newer
- Allow "Install unknown apps" for your browser or file manager
- Installs over older Meridian builds; favourites and history are kept

> **Updating from 2.0.0 or 2.1.0:** those CI builds were each signed with a
> throwaway key, so Android reports a package conflict. Uninstall the old
> version once, install 2.1.1, and every later update will install normally.
> Version 2.1.1 is the first build signed with a stable project key.

Every `v*` tag is built by GitHub Actions and attached to a GitHub Release
automatically.

## What's new in 2.1

- **The Tuner** — a draggable FM dial, auto-scan and preset memory
- **Curated channels** — SomaFM and Radio Paradise inside Explore
- **More stations actually play** — HLS, browser user-agent, tuned buffers,
  `.pls`/`.m3u` resolution, mirror and scheme fallback
- **Nothing freezes** — waveform, equalizer and shimmer run on the frame clock
  instead of system animations
- **Listening clock** and a moving signal sweep in the mini player
- **RETRY / NEXT** actions directly on the stream error banner
- **2.1.1 fixes the instant crash on launch** caused by an invalid ExoPlayer
  buffer configuration, and starts signing every build with a stable key so
  future updates install over the previous version

## Features

- **Live global radio** — 60,000+ stations across 230+ countries
- **The Tuner** — a hand-drawn FM dial. Drag the needle, scan the band, step
  station to station, and keep favourites as presets
- **Editorial home** — a featured pick, most-tuned-in stations, country
  shortcuts and mood chips instead of an infinite feed
- **Explore the directory** — browse every country, genre and language, with
  live station counts
- **Curated channels** — hand-picked SomaFM and Radio Paradise streams, outside
  the directory, with no algorithm in sight
- **Search** — station name, city, country or genre, with codec and
  minimum-bitrate filters
- **Real background playback** — Media3 `MediaSessionService`, lockscreen and
  notification controls, audio focus and noisy-headphone handling
- **Resilient streams** — HLS support, browser user-agent, buffer tuning,
  playlist resolution, mirror and http/https fallback, plus retry/skip when a
  broadcaster is down
- **Now Playing** — rotating tuner ring, live signal waveform, listening clock,
  sleep timer, volume, shuffle, share and copy-stream actions
- **Library** — favourites, listening history and your own custom stream URLs
- **Two themes** — a dark "on air" look and a warm paper theme
- **No account, no tracking** — favourites and history stay on the device

A directory this large always contains dead links. Meridian filters stations the
directory already marks as broken, then tries mirrors, alternate schemes and
playlist entries before giving up. If a station is still silent, **NEXT** usually
finds a working neighbour.

## Design

The interface is deliberately editorial: Instrument Serif display type, Space
Grotesk for UI, JetBrains Mono for tuning labels, a vermilion signal accent and
hairline rules instead of card shadows. Bundled fonts, no downloadable font
dependency, no stock Material purple.

The Tuner borrows the language of a physical radio — a printed scale, a needle,
station marks and preset pills — while every stop is still a real live stream.

## Station sources

| Source | What it provides | Needs a key? |
| --- | --- | --- |
| [Radio Browser](https://www.radio-browser.info/) | Global directory: countries, genres, languages, search | No |
| [SomaFM](https://somafm.com/) | Curated ambient/electronic channels, public JSON | No |
| [Radio Paradise](https://radioparadise.com/) | Four hand-mixed 320 kbps channels | No |

Both curated services are listener-supported. If you enjoy a channel, consider
supporting them directly.

## Build

CI builds a signed APK on every push to `main` and uploads it as the
**Meridian-debug** artifact. Pushing a tag such as `v2.1.1` also publishes a
GitHub Release with the APK attached. The signing key is restored from
repository secrets, so builds keep the same signature and update cleanly.

Locally:

```bash
./gradlew :app:assembleDebug
```

Requires JDK 17 and Android SDK platform 35 / build-tools 35.0.0.

## Project layout

```
app/src/main/java/com/aryannayak/globalradio/
├── data/
│   ├── Station.kt          station model, JSON, country flags
│   ├── RadioApi.kt         Radio Browser client + caches
│   ├── CuratedApi.kt       SomaFM + Radio Paradise
│   ├── StreamResolver.kt   playlist expansion, mirrors, scheme fallback
│   └── Library.kt          favourites, history, custom streams, prefs
├── player/
│   ├── PlaybackService.kt  MediaSessionService + ExoPlayer setup
│   └── PlayerController.kt UI bridge, queue, retries, sleep timer
├── ui/
│   ├── Theme.kt            palettes, typography, shapes
│   ├── Components.kt       cards, rows, waveform, mini player, nav
│   ├── HomeScreen.kt       editorial front page
│   ├── TuneScreen.kt       analog dial, scan and presets
│   ├── ExploreScreen.kt    directory, browse and curated tabs
│   ├── SearchScreen.kt     search and filters
│   ├── LibraryScreen.kt    favourites, history, custom URLs
│   └── PlayerScreen.kt     full now-playing screen
└── MainActivity.kt         app shell and navigation
```

## Credits

- Station data: the Radio Browser community
- Curated streams: SomaFM and Radio Paradise
- Fonts: Instrument Serif, Space Grotesk and JetBrains Mono (SIL OFL — see
  [`licenses/OFL.txt`](licenses/OFL.txt))

## License

MIT
