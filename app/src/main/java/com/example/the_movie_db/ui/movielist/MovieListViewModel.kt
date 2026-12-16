package com.example.the_movie_db.ui.movielist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.the_movie_db.data.model.Movie
import com.example.the_movie_db.data.repository.DefaultMovieRepository
import com.example.the_movie_db.data.repository.MovieRepository
import com.example.the_movie_db.data.repository.isApiKeyError
import com.example.the_movie_db.data.repository.toReadableErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State UI untuk layar daftar film berdasarkan genre (User Story 2 & 6).
 */
data class MovieListUiState(
    val isLoading: Boolean = false,
    val movies: List<Movie> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val isApiKeyError: Boolean = false,
    val loadMoreError: String? = null
) {
    // Masih ada halaman berikutnya jika halaman saat ini belum mencapai totalPages
    val canLoadMore: Boolean
        get() = currentPage < totalPages
}

/**
 * ViewModel pengelola daftar film + endless scrolling (pagination halaman demi halaman).
 */
class MovieListViewModel(
    private val genreId: Int,
    private val repository: MovieRepository = DefaultMovieRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieListUiState())
    val uiState: StateFlow<MovieListUiState> = _uiState.asStateFlow()

    init {
        loadInitialMovies()
    }

    fun loadInitialMovies() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    isApiKeyError = false,
                    loadMoreError = null
                )
            }
            try {
                val response = repository.discoverMovies(genreId = genreId, page = 1)
                // TMDB membatasi maksimal 500 halaman pada endpoint discover
                val safeTotalPages = minOf(maxOf(response.totalPages ?: 1, 1), 500)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        movies = response.results.orEmpty().distinctBy { movie -> movie.id },
                        currentPage = response.page ?: 1,
                        totalPages = safeTotalPages,
                        errorMessage = null,
                        isApiKeyError = false
                    )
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

    fun loadMoreMovies() {
        val currentState = _uiState.value
        if (currentState.isLoading || currentState.isLoadingMore || !currentState.canLoadMore) {
            return
        }

        val nextPage = currentState.currentPage + 1
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMore = true,
                    loadMoreError = null
                )
            }
            try {
                val response = repository.discoverMovies(genreId = genreId, page = nextPage)
                val safeTotalPages = minOf(maxOf(response.totalPages ?: currentState.totalPages, 1), 500)
                val newMovies = response.results.orEmpty()

                _uiState.update { state ->
                    state.copy(
                        isLoadingMore = false,
                        // distinctBy mencegah data ganda jika urutan film bergeser di server
                        movies = (state.movies + newMovies).distinctBy { it.id },
                        currentPage = response.page ?: nextPage,
                        totalPages = safeTotalPages,
                        loadMoreError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Jika halaman berikutnya gagal dimuat, film yang sudah tampil tetap dipertahankan
                _uiState.update { state ->
                    state.copy(
                        isLoadingMore = false,
                        loadMoreError = e.toReadableErrorMessage()
                    )
                }
            }
        }
    }

    companion object {
        fun provideFactory(genreId: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MovieListViewModel(genreId = genreId)
            }
        }
    }
}
