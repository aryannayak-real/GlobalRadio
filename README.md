# Meridian

World radio, tuned properly.

Meridian is a native Android app for listening to live internet radio from
anywhere on the map. There is no account and no recommendation feed. You open
it, pick a station, and listen.

Station data comes from the community-run
[Radio Browser](https://www.radio-browser.info/) directory. A small set of
SomaFM and Radio Paradise channels is included alongside it.

## Download

The current version is **2.1.1**:
[Meridian-v2.1.1-debug.apk](https://github.com/aryannayak-real/GlobalRadio/releases/download/v2.1.1/Meridian-v2.1.1-debug.apk)

It runs on Android 7.0 and newer. The APK is signed with a debug key, which is
fine for sideloading.

2.1.1 is the first build signed with a stable key. Earlier builds used a
throwaway key on each CI run, so they have to be removed once before installing.
Everything from 2.1.1 onward updates normally.

## The app

The home screen is a front page rather than an endless feed: one featured
station, what people are listening to now, country shortcuts and a few moods to
start from.

The Tuner is the part I keep coming back to. It looks like an old FM dial, with
a printed scale, a needle and station marks. Drag the needle and let go, or use
the previous and next buttons. Scan moves through the band on its own, and
favourites show up as presets underneath.

Explore covers the directory by country, genre and language. Search looks through
station names and places, and the Curated tab holds the SomaFM and Radio Paradise
channels.

Playback runs in a foreground service, so it keeps going with the screen off and
shows up on the lockscreen and in the notification shade. HLS streams are
supported. When a stream fails, the app can expand `.pls` and `.m3u` playlists,
try another mirror, or switch between http and https before giving up. Stations
the directory already marks as broken are filtered out.

The library keeps favourites, recent stations and any custom stream URLs you add.
There is a sleep timer, a volume control, and a dark theme plus a warmer paper
theme. Everything is stored on the device.

## Streams are not perfect

Radio Browser is a directory, not a guarantee. Broadcasters move, shut down and
change servers, and a fair number of entries point at silence. Meridian hides the
ones it knows are dead and retries the ones that fail, but some stations will
still be offline. The next station usually works.

## Design

Instrument Serif for display type, Space Grotesk for the interface, JetBrains Mono
for tuning labels, a vermilion accent and thin rules instead of shadows. The
fonts are bundled with the app. No stock Material colours.

## Build

The workflow in `.github/workflows/android.yml` builds the APK on every push to
`main`. A `v*` tag also publishes a GitHub Release. Builds use a signing key kept
in repository secrets.

To build locally:

```bash
./gradlew :app:assembleDebug
```

You need JDK 17 and Android SDK platform 35 with build-tools 35.0.0.

## Source layout

```
app/src/main/java/com/aryannayak/globalradio/
├── data/      station model, Radio Browser, SomaFM, stream resolution, library
├── player/    ExoPlayer service and the controller used by the UI
├── ui/        theme, shared components and screens
└── MainActivity.kt
```

## Credits

Radio Browser for the directory. SomaFM and Radio Paradise for the curated
channels. Instrument Serif, Space Grotesk and JetBrains Mono are licensed under
the SIL Open Font License; the licence text is in
[`licenses/OFL.txt`](licenses/OFL.txt).

## License

MIT
