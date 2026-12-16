package com.example.the_movie_db.data.repository

import com.example.the_movie_db.data.model.Genre
import com.example.the_movie_db.data.model.MovieDetail
import com.example.the_movie_db.data.model.MovieListResponse
import com.example.the_movie_db.data.model.ReviewListResponse
import com.example.the_movie_db.data.model.Video
import com.example.the_movie_db.data.remote.MissingApiKeyException
import com.example.the_movie_db.data.remote.RetrofitClient
import com.example.the_movie_db.data.remote.TmdbApiService
import retrofit2.HttpException
import java.io.IOException

/**
 * Repository bertugas sebagai jembatan antara sumber data (API/Network) dan ViewModel.
 * Menggunakan `interface` membuat ViewModel mudah diuji (unit test) dengan data palsu (Fake).
 */
interface MovieRepository {
    suspend fun getGenres(): List<Genre>
    suspend fun discoverMovies(genreId: Int, page: Int): MovieListResponse
    suspend fun getMovieDetail(movieId: Int): MovieDetail
    suspend fun getYoutubeTrailer(movieId: Int): Video?
    suspend fun getMovieReviews(movieId: Int, page: Int): ReviewListResponse
}

/**
 * Implementasi utama MovieRepository yang mengambil data langsung dari TMDB API.
 */
class DefaultMovieRepository(
    private val api: TmdbApiService = RetrofitClient.apiService
) : MovieRepository {

    override suspend fun getGenres(): List<Genre> {
        return api.getMovieGenres().genres.orEmpty()
    }

    override suspend fun discoverMovies(genreId: Int, page: Int): MovieListResponse {
        return api.discoverMoviesByGenre(genreId = genreId, page = page)
    }

    override suspend fun getMovieDetail(movieId: Int): MovieDetail {
        return api.getMovieDetail(movieId = movieId)
    }

    override suspend fun getYoutubeTrailer(movieId: Int): Video? {
        val videos = api.getMovieVideos(movieId = movieId).results.orEmpty()
        // Ambil hanya video dari YouTube yang memiliki key valid
        val youtubeVideos = videos.filter { video ->
            video.site.equals("YouTube", ignoreCase = true) && !video.key.isNullOrBlank()
        }

        // Prioritaskan Official Trailer -> Trailer biasa -> Teaser -> video YouTube apa saja
        return youtubeVideos.firstOrNull {
            it.type.equals("Trailer", ignoreCase = true) && it.official == true
        }
            ?: youtubeVideos.firstOrNull { it.type.equals("Trailer", ignoreCase = true) }
            ?: youtubeVideos.firstOrNull { it.type.equals("Teaser", ignoreCase = true) }
            ?: youtubeVideos.firstOrNull()
    }

    override suspend fun getMovieReviews(movieId: Int, page: Int): ReviewListResponse {
        return api.getMovieReviews(movieId = movieId, page = page)
    }
}

/**
 * Mengecek apakah error disebabkan oleh API Key yang belum diisi atau ditolak server (HTTP 401).
 */
fun Throwable.isApiKeyError(): Boolean {
    return this is MissingApiKeyException || (this is HttpException && code() == 401)
}

/**
 * Mengubah exception teknis menjadi pesan yang ramah dibaca pengguna (User Story 7: Negative Cases).
 */
fun Throwable.toReadableErrorMessage(): String {
    return when (this) {
        is MissingApiKeyException -> {
            message ?: "TMDB API Key belum diisi."
        }
        is HttpException -> when (code()) {
            401 -> "API Key atau Token TMDB tidak valid (401 Unauthorized). Silakan periksa kembali key Anda."
            404 -> "Data film tidak ditemukan di server TMDB (404)."
            429 -> "Terlalu banyak permintaan ke server TMDB (429). Coba lagi beberapa saat."
            in 500..599 -> "Server TMDB sedang mengalami gangguan (${code()}). Silakan coba lagi nanti."
            else -> "Gagal memuat data dari server (Kode HTTP ${code()})."
        }
        is IOException -> {
            "Tidak ada koneksi internet atau koneksi terputus. Periksa jaringan Anda lalu coba lagi."
        }
        else -> {
            localizedMessage ?: "Terjadi kesalahan yang tidak terduga."
        }
    }
}
