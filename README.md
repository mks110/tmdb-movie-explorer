# TMDB Movie Explorer (Android Kotlin - Option 1 Assessment)

Aplikasi Android native berbahasa **Kotlin** dengan **Jetpack Compose** & arsitektur **MVVM** sederhana yang menggunakan API resmi dari [The Movie Database (TMDB)](https://api.themoviedb.org).

---

## Checklist User Stories (Option 1)

- [x] **1. Official Movie Genres** — Layar utama menampilkan grid daftar genre resmi dari endpoint `/genre/movie/list`.
- [x] **2. Discover Movies by Genre** — Mengetuk genre membuka daftar film berdasarkan genre dari `/discover/movie`.
- [x] **3. Movie Primary Info** — Mengetuk film menampilkan poster, backdrop, judul, tagline, rating, jumlah vote, tanggal rilis, durasi, status, chip genre, dan sinopsis dari `/movie/{movie_id}`.
- [x] **4. User Reviews** — Menampilkan daftar review pengguna dari `/movie/{movie_id}/reviews` (lengkap dengan rating penulis & tombol *Selengkapnya/Tutup* untuk review panjang).
- [x] **5. YouTube Trailer** — Memutar trailer YouTube langsung di dalam halaman detail (`/movie/{movie_id}/videos`) beserta tombol cadangan *Buka di Aplikasi YouTube*.
- [x] **6. Endless Scrolling** — Otomatis memuat halaman berikutnya saat user menggulir mendekati bagian bawah pada **Daftar Film** maupun **User Reviews**.
- [x] **7. Positive & Negative Cases** — Menangani loading state, API key kosong/tidak valid (`401`), offline/timeout, data kosong, trailer tidak tersedia, review kosong, serta gagal muat halaman berikutnya dengan tombol *Coba Lagi* tanpa menghapus data yang sudah tampil.

---

## Cara Memasukkan TMDB API Key

Aplikasi ini mendukung **dua jenis credential** dari halaman [TMDB API Settings](https://www.themoviedb.org/settings/api):
- **API Key (v3 auth)** — 32 karakter hex (otomatis dikirim lewat `?api_key=...`)
- **API Read Access Token (v4 auth)** — token panjang berawalan `eyJ...` (otomatis dikirim lewat header `Authorization: Bearer ...`)

### Opsi A — Melalui `local.properties` (Direkomendasikan)
Buka file `local.properties` di root project (file ini sudah di-ignore oleh `.gitignore` agar key aman tidak ikut ter-push ke GitHub), lalu isi baris berikut:
```properties
TMDB_API_KEY=isi_api_key_atau_read_access_token_kamu_di_sini
```
Setelah itu tekan **Sync Now / Run** di Android Studio.

### Opsi B — Langsung di Layar Aplikasi
Jika lupa mengisi `local.properties`, saat aplikasi dijalankan akan muncul kotak input **API Key / Token**. Tempel key Anda langsung di layar lalu tekan **Simpan API Key & Muat Data**.

---

## Arsitektur & Panduan Belajar Singkat (Untuk Pemula Kotlin)

Aplikasi memakai pola **MVVM (Model - View - ViewModel)** yang memisahkan data, logika tampilan, dan UI:

```text
com.example.the_movie_db
├── MainActivity.kt                  # Entry point & pengatur navigasi antar 3 layar (NavHost)
├── data
│   ├── model/TmdbModels.kt          # Data class (blueprint JSON response dari TMDB)
│   ├── remote/
│   │   ├── TmdbApiService.kt        # Daftar endpoint Retrofit (GET genre, discover, detail, videos, reviews)
│   │   └── RetrofitClient.kt        # Konfigurasi OkHttp, Interceptor API Key, & Retrofit singleton
│   └── repository/MovieRepository.kt # Pengambil data + pemetaan pesan error ramah pengguna
└── ui
    ├── components/
    │   ├── CommonStateViews.kt      # Komponen Loading, Empty, Error, & PaginationFooter
    │   └── YoutubeTrailerPlayer.kt  # Pemutar trailer YouTube + fallback thumbnail/intent
    ├── genre/
    │   ├── GenreViewModel.kt        # Mengelola GenreUiState
    │   └── GenreScreen.kt           # Layar 1: Grid daftar genre
    ├── movielist/
    │   ├── MovieListViewModel.kt    # Mengelola MovieListUiState & pagination endless scroll
    │   └── MovieListScreen.kt       # Layar 2: Daftar film per genre
    └── detail/
        ├── MovieDetailViewModel.kt  # Mengelola detail film, trailer, & endless scroll review
        └── MovieDetailScreen.kt     # Layar 3: Detail film + trailer + review
```

### Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM + Unidirectional Data Flow (`StateFlow` + `UiState`)
- **Networking**: Retrofit 2 + OkHttp 4 + Gson
- **Image Loading**: Coil Compose (`AsyncImage`)
- **Video Player**: `android-youtube-player`
- **Navigation**: Jetpack Navigation Compose
- **Testing**: JUnit 4 + `kotlinx-coroutines-test` (`app/src/test/.../ViewModelUnitTest.kt`)

---

## Menjalankan Unit Test

Lewat terminal di root project:
```bash
./gradlew :app:testDebugUnitTest
```
