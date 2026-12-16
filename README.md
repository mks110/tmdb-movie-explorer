# TMDB Movie App

Android native app built with Kotlin and Jetpack Compose using [The Movie Database (TMDB) API](https://api.themoviedb.org).

## Features

- Browse official movie genres (`/genre/movie/list`)
- Discover movies by selected genre (`/discover/movie`) with endless scrolling
- View movie details: poster, backdrop, rating, release date, runtime, genres, and overview (`/movie/{movie_id}`)
- Watch official YouTube trailers inline (`/movie/{movie_id}/videos`) with YouTube app fallback
- Read user reviews (`/movie/{movie_id}/reviews`) with endless scrolling
- Loading, empty, and error state handling with retry support

## Architecture & Tech Stack

- Pattern: MVVM (`ViewModel` + `StateFlow` + `Repository`)
- Language: Kotlin
- UI: Jetpack Compose, Material 3, Navigation Compose
- Networking: Retrofit 2, OkHttp 4, Gson
- Images: Coil Compose
- Video: `android-youtube-player`
- Testing: JUnit 4, `kotlinx-coroutines-test`

## Setup

1. Clone this repository and open it in Android Studio.
2. Add your TMDB API Key (v3) or Read Access Token (v4) to `local.properties` in the project root:

```properties
TMDB_API_KEY=your_tmdb_api_key_or_token_here
```

3. Sync Gradle and run the `app` module on an Android device or emulator (minSdk 24).

*(If `TMDB_API_KEY` is not set in `local.properties`, you can also paste your key directly on the app's error screen to test immediately.)*

## Tests

Run unit tests with:

```bash
./gradlew :app:testDebugUnitTest
```
