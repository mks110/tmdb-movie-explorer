package com.example.the_movie_db.data.model

import com.google.gson.annotations.SerializedName
import java.util.Locale

data class GenreListResponse(
    @SerializedName("genres")
    val genres: List<Genre>? = null
)

data class Genre(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String
)

data class MovieListResponse(
    @SerializedName("page")
    val page: Int? = null,
    @SerializedName("results")
    val results: List<Movie>? = null,
    @SerializedName("total_pages")
    val totalPages: Int? = null,
    @SerializedName("total_results")
    val totalResults: Int? = null
)

data class Movie(
    @SerializedName("id")
    val id: Int,
    @SerializedName("title")
    val title: String? = null,
    @SerializedName("overview")
    val overview: String? = null,
    @SerializedName("poster_path")
    val posterPath: String? = null,
    @SerializedName("backdrop_path")
    val backdropPath: String? = null,
    @SerializedName("release_date")
    val releaseDate: String? = null,
    @SerializedName("vote_average")
    val voteAverage: Double? = null
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: "Untitled"

    val displayOverview: String
        get() = overview?.takeIf { it.isNotBlank() } ?: "No overview available."

    val displayReleaseDate: String
        get() = releaseDate?.takeIf { it.isNotBlank() } ?: "-"

    val formattedRating: String
        get() = String.format(Locale.US, "%.1f", voteAverage ?: 0.0)

    val posterUrl: String?
        get() = posterPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropUrl: String?
        get() = backdropPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w780$it" }
}

data class MovieDetail(
    @SerializedName("id")
    val id: Int,
    @SerializedName("title")
    val title: String? = null,
    @SerializedName("tagline")
    val tagline: String? = null,
    @SerializedName("overview")
    val overview: String? = null,
    @SerializedName("poster_path")
    val posterPath: String? = null,
    @SerializedName("backdrop_path")
    val backdropPath: String? = null,
    @SerializedName("release_date")
    val releaseDate: String? = null,
    @SerializedName("runtime")
    val runtime: Int? = null,
    @SerializedName("vote_average")
    val voteAverage: Double? = null,
    @SerializedName("vote_count")
    val voteCount: Int? = null,
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("genres")
    val genres: List<Genre>? = null
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: "Untitled"

    val displayOverview: String
        get() = overview?.takeIf { it.isNotBlank() } ?: "No overview available."

    val displayReleaseDate: String
        get() = releaseDate?.takeIf { it.isNotBlank() } ?: "-"

    val displayRuntime: String
        get() = if (runtime != null && runtime > 0) "$runtime min" else "-"

    val formattedRating: String
        get() = String.format(Locale.US, "%.1f", voteAverage ?: 0.0)

    val posterUrl: String?
        get() = posterPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropUrl: String?
        get() = backdropPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w780$it" }
}

data class VideoListResponse(
    @SerializedName("id")
    val id: Int? = null,
    @SerializedName("results")
    val results: List<Video>? = null
)

data class Video(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("key")
    val key: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("site")
    val site: String? = null,
    @SerializedName("type")
    val type: String? = null,
    @SerializedName("official")
    val official: Boolean? = null
)

data class ReviewListResponse(
    @SerializedName("id")
    val id: Int? = null,
    @SerializedName("page")
    val page: Int? = null,
    @SerializedName("results")
    val results: List<Review>? = null,
    @SerializedName("total_pages")
    val totalPages: Int? = null,
    @SerializedName("total_results")
    val totalResults: Int? = null
)

data class Review(
    @SerializedName("id")
    val id: String,
    @SerializedName("author")
    val author: String? = null,
    @SerializedName("content")
    val content: String? = null,
    @SerializedName("created_at")
    val createdAt: String? = null,
    @SerializedName("author_details")
    val authorDetails: AuthorDetails? = null
) {
    val displayAuthor: String
        get() = author?.takeIf { it.isNotBlank() }
            ?: authorDetails?.username?.takeIf { it.isNotBlank() }
            ?: "Anonymous"

    val displayContent: String
        get() = content?.takeIf { it.isNotBlank() } ?: "-"

    val displayDate: String
        get() = createdAt?.takeIf { it.length >= 10 }?.take(10) ?: "-"

    val ratingText: String?
        get() = authorDetails?.rating?.let { String.format(Locale.US, "%.1f/10", it) }
}

data class AuthorDetails(
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("username")
    val username: String? = null,
    @SerializedName("avatar_path")
    val avatarPath: String? = null,
    @SerializedName("rating")
    val rating: Double? = null
)
