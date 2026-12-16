package com.example.the_movie_db.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.the_movie_db.data.model.MovieDetail
import com.example.the_movie_db.data.model.Review
import com.example.the_movie_db.data.model.Video
import com.example.the_movie_db.data.repository.DefaultMovieRepository
import com.example.the_movie_db.data.repository.MovieRepository
import com.example.the_movie_db.data.repository.isApiKeyError
import com.example.the_movie_db.data.repository.toReadableErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State UI untuk layar Detail Film (User Story 3, 4, 5, 6, 7).
 */
data class MovieDetailUiState(
    val isLoading: Boolean = false,
    val movie: MovieDetail? = null,
    val trailer: Video? = null,
    val reviews: List<Review> = emptyList(),
    val reviewPage: Int = 0,
    val reviewTotalPages: Int = 1,
    val totalReviewCount: Int = 0,
    val isLoadingMoreReviews: Boolean = false,
    val errorMessage: String? = null,
    val isApiKeyError: Boolean = false,
    val reviewsError: String? = null
) {
    val canLoadMoreReviews: Boolean
        get() = reviewPage < reviewTotalPages
}

/**
 * ViewModel pengelola informasi utama film, trailer YouTube,
 * dan daftar review pengguna dengan endless scrolling.
 */
class MovieDetailViewModel(
    private val movieId: Int,
    private val repository: MovieRepository = DefaultMovieRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    init {
        loadMovieDetail()
    }

    fun loadMovieDetail() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    isApiKeyError = false,
                    reviewsError = null
                )
            }
            try {
                // `coroutineScope` + `async` menjalankan 3 request API secara paralel agar lebih cepat!
                coroutineScope {
                    val detailDeferred = async { repository.getMovieDetail(movieId) }
                    val trailerDeferred = async {
                        safeSuspend { repository.getYoutubeTrailer(movieId) }.getOrNull()
                    }
                    val reviewsDeferred = async {
                        safeSuspend { repository.getMovieReviews(movieId, page = 1) }
                    }

                    val detail = detailDeferred.await()
                    val trailer = trailerDeferred.await()
                    val reviewsResult = reviewsDeferred.await()

                    val reviewsResponse = reviewsResult.getOrNull()
                    val initialReviews = reviewsResponse?.results.orEmpty().distinctBy { it.id }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            movie = detail,
                            trailer = trailer,
                            reviews = initialReviews,
                            reviewPage = if (reviewsResult.isSuccess) (reviewsResponse?.page ?: 1) else 0,
                            reviewTotalPages = if (reviewsResult.isSuccess) {
                                maxOf(reviewsResponse?.totalPages ?: 1, 1)
                            } else {
                                1
                            },
                            totalReviewCount = reviewsResponse?.totalResults ?: initialReviews.size,
                            errorMessage = null,
                            isApiKeyError = false,
                            reviewsError = reviewsResult.exceptionOrNull()?.toReadableErrorMessage()
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.toReadableErrorMessage(),
                        isApiKeyError = e.isApiKeyError()
                    )
                }
            }
        }
    }

    fun loadMoreReviews() {
        val currentState = _uiState.value
        if (currentState.isLoading || currentState.isLoadingMoreReviews || !currentState.canLoadMoreReviews) {
            return
        }

        val nextPage = currentState.reviewPage + 1
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMoreReviews = true,
                    reviewsError = null
                )
            }
            try {
                val response = repository.getMovieReviews(movieId = movieId, page = nextPage)
                val newReviews = response.results.orEmpty()
                _uiState.update { state ->
                    val mergedReviews = (state.reviews + newReviews).distinctBy { it.id }
                    state.copy(
                        isLoadingMoreReviews = false,
                        reviews = mergedReviews,
                        reviewPage = response.page ?: nextPage,
                        reviewTotalPages = maxOf(response.totalPages ?: state.reviewTotalPages, 1),
                        totalReviewCount = response.totalResults ?: mergedReviews.size,
                        reviewsError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isLoadingMoreReviews = false,
                        reviewsError = e.toReadableErrorMessage()
                    )
                }
            }
        }
    }

    /**
     * Helper kecil agar error di request sekunder (seperti trailer/review) bisa ditangani
     * tanpa membatalkan request detail film utama, tetap menghormati CancellationException.
     */
    private suspend fun <T> safeSuspend(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun provideFactory(movieId: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MovieDetailViewModel(movieId = movieId)
            }
        }
    }
}
