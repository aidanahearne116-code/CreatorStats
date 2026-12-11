# CreatorStats

A modern YouTube analytics dashboard for Android, built with **Kotlin + Jetpack Compose** (Material 3, dark theme, portrait only).

## Features

- **Home**: your tracked audience (combined subscribers, views, videos), your favourite channels, a subscriber comparison chart and featured creators
- **Search**: find YouTube channels by name, with recent searches and suggestions
- **Favourites**: channels saved on the device, sortable by subscribers / views / name, with a refresh button
- **Channel detail**: subscribers, total views, video count, subscriber growth chart, recent videos with a views bar chart, most popular videos, engagement and posting-rate insights, tap a video to open it on YouTube
- **Real data** from the official YouTube Data API v3, or **demo data** automatically when no API key is available
- Portrait only, responsive layout (content is centred and width-capped on large phones and foldables)

### About subscriber growth

The YouTube Data API only returns the *current* subscriber count, not history.

- **Demo mode**: the chart shows a simulated 12-month trend.
- **Live mode**: CreatorStats records the subscriber count once per day each time you open a channel (or refresh favourites) and draws the chart from those saved snapshots. The chart fills in over time.

## Project layout

```
CreatorStats/
├── .github/workflows/build-apk.yml   GitHub Actions: builds the debug APK
├── build.gradle.kts, settings.gradle.kts, gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml        (portrait only)
        ├── res/                       theme, colours, adaptive launcher icon
        └── java/com/creatorstats/app/
            ├── MainActivity.kt, CreatorStatsApp.kt
            ├── data/   Models, YouTubeApi, DemoData, LocalStore, Repository
            └── ui/     AppNav, ViewModels, theme/, components/ (charts), screens/
```

## Get the APK from GitHub Actions (no Android Studio needed)

1. Create a new repository on GitHub (empty, no README).
2. Upload everything in this folder to it. Either:
   - On the empty repo page click **uploading an existing file** and drag the *contents* of this folder in (make sure the hidden `.github` folder is included), or
   - Use git:
     ```bash
     git init
     git add .
     git commit -m "Initial commit"
     git branch -M main
     git remote add origin https://github.com/<you>/<repo>.git
     git push -u origin main
     ```
3. Open the **Actions** tab. The **Build Debug APK** workflow starts automatically on every push (you can also click **Run workflow** to start it manually). It takes roughly 3-6 minutes.
4. Click the finished run, scroll to **Artifacts** at the bottom and download **CreatorStats-debug-apk**. It is a zip containing `app-debug.apk`.
5. Unzip it, copy the APK to your phone and open it. Android will ask you to allow installing from your file manager or browser ("Install unknown apps"). Accept, then install.

### Optional: bake your API key into the build

In the repo go to **Settings > Secrets and variables > Actions > New repository secret**, name it `YOUTUBE_API_KEY` and paste your key. Builds will then start in live mode. (Keys inside an APK can be extracted, so only do this for an APK you keep private, and restrict the key to the YouTube Data API in Google Cloud.)

If you skip this, the app starts in demo mode and you can paste a key in-app under **Home > gear icon > Settings**.

## Getting a YouTube Data API key (free)

1. Go to <https://console.cloud.google.com> and create a project.
2. **APIs & Services > Library**: enable **YouTube Data API v3**.
3. **APIs & Services > Credentials > Create credentials > API key**.
4. Paste it in the app's Settings (or use the GitHub secret above).

Free quota is 10,000 units/day. A channel search costs 100 units; channel, video and playlist lookups cost 1 each.

## Build locally with Android Studio

1. Install Android Studio (Koala or newer) with JDK 17.
2. **File > Open** and select this folder. Let Gradle sync (Android Studio will fetch Gradle 8.9 and the SDK pieces it needs).
3. Press **Run** on a device or emulator, or **Build > Build APK(s)**. The debug APK ends up in `app/build/outputs/apk/debug/`.

To build live from the command line: `gradle assembleDebug -PYOUTUBE_API_KEY=your_key`
(or set the `YOUTUBE_API_KEY` environment variable, or put the key in `gradle.properties`).

Note: this repository does not include `gradlew` / `gradle-wrapper.jar` (a binary file). The GitHub workflow installs Gradle itself. If you want the wrapper locally, run `gradle wrapper --gradle-version 8.9` once.

## Tech

Kotlin 2.0, Jetpack Compose (BOM 2024.09), Material 3, Navigation Compose, ViewModel + StateFlow, Coil for images, `HttpURLConnection` for the API, SharedPreferences for local storage. minSdk 26, target/compile SDK 35.

*Not affiliated with or endorsed by YouTube or Google.*
