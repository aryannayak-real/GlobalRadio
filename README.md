# Meridian

**World radio, tuned properly.**

Meridian is a native Android internet radio app for listening to live
stations from every country on the map. No account, no algorithm, no
recommendation feed — just the world, broadcasting.

Built with Kotlin, Jetpack Compose and Android Media3. Station discovery is
powered by the community-run [Radio Browser](https://www.radio-browser.info/)
directory.

## Features

- **Live global radio** — 60,000+ stations across 230+ countries
- **The Tuner** — a hand-drawn FM dial. Drag the needle, scan the band,
  step station to station, and keep favourites as presets
- **Editorial home** — a featured pick, most-tuned-in stations, country
  shortcuts and mood chips instead of an infinite feed
- **Explore the directory** — browse every country, genre and language,
  with live station counts
- **Curated channels** — hand-picked SomaFM and Radio Paradise streams,
  outside the directory, with no algorithm in sight
- **Search** — station name, city, country or genre, with codec and
  minimum-bitrate filters
- **Real background playback** — Media3 `MediaSessionService`, lockscreen
  and notification controls, audio focus and noisy-headphone handling
- **Resilient streams** — HLS support, browser user-agent, buffer tuning,
  .pls/.m3u resolution, mirror and http/https fallback, plus retry/skip
  when a broadcaster is down
- **Now Playing** — rotating tuner ring, live signal waveform, listening
  clock, sleep timer, volume, shuffle, share and copy-stream actions
- **Library** — favourites, listening history and your own custom stream URLs
- **Two themes** — a dark "on air" look and a warm paper theme
- **No account, no tracking** — favourites and history stay on the device

## Design

The interface is deliberately editorial: Instrument Serif display type,
Space Grotesk for UI, JetBrains Mono for tuning labels, a vermilion signal
accent and hairline rules instead of card shadows. Bundled fonts, no
downloadable font dependency, no stock Material purple.

## Build

The GitHub Actions workflow builds a debug APK on every push to `main` and
uploads it as the **Meridian-debug** artifact.

Locally:

```bash
./gradlew :app:assembleDebug
```

Requires JDK 17 and Android SDK platform 35 / build-tools 35.0.0.

## Project layout

```
app/src/main/java/com/aryannayak/globalradio/
├── data/        Station model, Radio Browser API client, local library
├── player/      MediaSessionService + MediaController bridge
├── ui/          Compose theme, components and screens
└── MainActivity.kt
```

## License

MIT
