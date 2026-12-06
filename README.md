# Music — Android 16 Edition

A polished, offline-first music player targeting **Android 16 / API 36 only**, with a compact Jetpack Compose interface.

This is an independent implementation using Android 16 platform APIs and AndroidX Media3. It is not a drop-in rebuild of Google's legacy AOSP `packages/apps/Music` module. That upstream module is marked as no longer actively supported and its source is provided as a reference; its present source tree is not a complete modern end-user music app.

## Included features

- Local audio library scan through Android `MediaStore` with the Android 16 `READ_MEDIA_AUDIO` permission.
- Songs, albums, artists, folders, favorites, recently played, and user-created playlists with saved track order and per-playlist track removal.
- Search across track title, artist, album, and folder path.
- Album artwork and track metadata where the device's media database provides them.
- Playback queue with track selection, removal, and reordering; play all; shuffle; repeat off / all / one; previous / next; seeking.
- Background playback through `MediaSessionService` and Media3 ExoPlayer.
- System media notification with tap-to-open player, lock-screen controls, headset/Bluetooth media-key integration, audio focus handling, local-playback wake lock while actively playing, and pause-on-headphone-disconnect behavior.
- Playback speed presets from 0.75× through 2.0×.
- Sleep timer that pauses playback from the service, so it remains active while the player screen is closed.
- System equalizer / sound-effects panel when the Android device provides a compatible panel.
- Android audio picker integration (`ACTION_GET_CONTENT`), share audio URI, and inspect track details.
- A four-area interface: Home, Search, Library, and Settings, plus a dedicated Now Playing screen.
- Compact track rows, artwork-led recent listening, a mini-player, and a queue sheet designed for one-handed use.
- Optional Android dynamic system colours.
- No account, cloud, streaming, ads, or internet permission.

## Interface structure

The Home screen is intentionally focused on quick access, recent listening, and recently added tracks. Search has its own page. Albums, artists, folders, playlists, favourites, recent songs, and the full track list live inside Library. Playback-only controls stay on the dedicated Now Playing screen; less-frequent controls such as equalizer, sleep timer, notification settings, and appearance are in Settings.

The screen layer uses Jetpack Compose and Material 3. The Media3 playback service and the existing library / favourites / playlist stores remain separate from the presentation layer.

## Android / build configuration

| Setting | Value |
|---|---|
| Minimum SDK | 36 (Android 16) |
| Target SDK | 36 (Android 16) |
| Compile SDK | 36 |
| Java | 17 |
| Kotlin | 2.4.21 |
| Android Gradle Plugin | 8.13.2 |
| Gradle | 8.14.4 |
| AndroidX Media3 | 1.11.1 |
| Jetpack Compose UI | 1.11.4 |
| Material 3 | 1.3.2 |

Older Android versions are intentionally unsupported. This project does not attempt Android 10 compatibility.

## Build with GitHub Actions

This repository already contains the Android 16 source and the workflow at
`.github/workflows/build.yml`.

1. Open the **Actions** tab.
2. Select **Build Music (Android 16)**.
3. Select **Run workflow** on the `main` branch.
4. Wait for the workflow to complete. It runs unit tests, Android lint, and
   creates the debug APK.
5. If successful, open the run and download the
   `Music-Android16-APK` artifact. It contains the APK and SHA-256 file.

The workflow needs Actions to be enabled for this repository. No ZIP upload or
project-extraction workflow is required.

## Current verification status

GitHub Actions Build #11 completed unit tests, Android lint, APK assembly,
SHA-256 generation, and artifact upload successfully. This UI refresh replaces
the crowded legacy screens with separate Compose destinations and a dedicated
Now Playing screen while preserving the Media3 playback service.

The updated Compose screens have not yet been visually verified on a physical
Android 16 device. Playback and equalizer previously passed the user's device
test; the refreshed UI still needs a fresh install and on-device review.
 
## Build locally

Open the project in a recent Android Studio release with Android 16 SDK Platform 36 installed, then run:

```bash
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug
```

The debug APK is generated at:

`app/build/outputs/apk/debug/app-debug.apk`

## Notes and honest limitations

- Audio format support depends on the Android 16 device's platform decoders and Media3 extractors.
- The equalizer screen is provided by the device/OEM or installed sound-effects app. If none is installed, the app reports that rather than pretending to apply an EQ.
- Media access is limited to audio exposed by Android `MediaStore`; files hidden from the media database may need to be indexed by the system before they appear.
- This delivery has source-level and configuration checks, but it has **not** been installed and exercised on a physical Android 16 device in this environment. The GitHub Actions build and device playback test are still required before calling the APK release-verified.
