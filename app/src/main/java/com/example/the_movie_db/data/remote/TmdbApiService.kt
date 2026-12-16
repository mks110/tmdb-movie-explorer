package com.example.the_movie_db.data.remote

import com.example.the_movie_db.data.model.GenreListResponse
import com.example.the_movie_db.data.model.MovieDetail
import com.example.the_movie_db.data.model.MovieListResponse
import com.example.the_movie_db.data.model.ReviewListResponse
import com.example.the_movie_db.data.model.VideoListResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Kontrak endpoint REST API TMDB menggunakan Retrofit.
 * Kata kunci `suspend` artinya fungsi ini dijalankan secara asynchronous
 * di dalam Kotlin Coroutines agar UI tidak macet (freeze).
 */
interface TmdbApiService {

    // User Story 1: Daftar genre film resmi
    @GET("genre/movie/list")
    suspend fun getMovieGenres(
        @Query("language") language: String = "en-US"
    ): GenreListResponse

    // User Story 2 & 6: Daftar film berdasarkan genre (mendukung pagination/endless scroll)
    @GET("discover/movie")
    suspend fun discoverMoviesByGenre(
        @Query("with_genres") genreId: Int,
        @Query("page") page: Int,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("language") language: String = "en-US"
    ): MovieListResponse

    // User Story 3: Informasi utama detail film
    @GET("movie/{movie_id}")
    suspend fun getMovieDetail(
        @Path("movie_id") movieId: Int,
        @Query("language") language: String = "en-US"
    ): MovieDetail

    // User Story 5: Daftar video (trailer YouTube) untuk suatu film
    @GET("movie/{movie_id}/videos")
    suspend fun getMovieVideos(
        @Path("movie_id") movieId: Int,
        @Query("language") language: String = "en-US"
    ): VideoListResponse

    // User Story 4 & 6: Daftar review pengguna (mendukung pagination/endless scroll)
    @GET("movie/{movie_id}/reviews")
    suspend fun getMovieReviews(
        @Path("movie_id") movieId: Int,
        @Query("page") page: Int,
        @Query("language") language: String = "en-US"
    ): ReviewListResponse
}
