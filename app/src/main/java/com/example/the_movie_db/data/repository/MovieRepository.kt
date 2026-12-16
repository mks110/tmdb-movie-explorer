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

interface MovieRepository {
    suspend fun getGenres(): List<Genre>
    suspend fun discoverMovies(genreId: Int, page: Int): MovieListResponse
    suspend fun getMovieDetail(movieId: Int): MovieDetail
    suspend fun getYoutubeTrailer(movieId: Int): Video?
    suspend fun getMovieReviews(movieId: Int, page: Int): ReviewListResponse
}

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
        val youtubeVideos = api.getMovieVideos(movieId = movieId).results.orEmpty()
            .filter { it.site.equals("YouTube", ignoreCase = true) && !it.key.isNullOrBlank() }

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

fun Throwable.isApiKeyError(): Boolean {
    return this is MissingApiKeyException || (this is HttpException && code() == 401)
}

fun Throwable.toReadableErrorMessage(): String {
    return when (this) {
        is MissingApiKeyException -> message ?: "TMDB API key is missing."
        is HttpException -> when (code()) {
            401 -> "Invalid TMDB API key or token (401)."
            404 -> "Content not found (404)."
            429 -> "Too many requests. Please try again later."
            in 500..599 -> "Server error (${code()}). Please try again."
            else -> "Request failed (HTTP ${code()})."
        }
        is IOException -> "No internet connection. Please check your network and try again."
        else -> localizedMessage ?: "Something went wrong."
    }
}
