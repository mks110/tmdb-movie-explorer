package com.example.the_movie_db.ui.genre

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.the_movie_db.data.model.Genre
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
 * State UI untuk layar daftar Genre (User Story 1).
 * Semua kondisi layar (loading, sukses, kosong, error) disimpan dalam 1 data class.
 */
data class GenreUiState(
    val isLoading: Boolean = false,
    val genres: List<Genre> = emptyList(),
    val errorMessage: String? = null,
    val isApiKeyError: Boolean = false
)

/**
 * ViewModel bertugas mengambil data dari Repository dan menyimpannya dalam StateFlow
 * agar aman terhadap rotasi layar (configuration change).
 */
class GenreViewModel(
    private val repository: MovieRepository = DefaultMovieRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GenreUiState())
    val uiState: StateFlow<GenreUiState> = _uiState.asStateFlow()

    init {
        loadGenres()
    }

    fun loadGenres() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    isApiKeyError = false
                )
            }
            try {
                val genres = repository.getGenres()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        genres = genres,
                        errorMessage = null,
                        isApiKeyError = false
                    )
                }
            } catch (e: CancellationException) {
                // Wajib diteruskan agar coroutine cancellation berjalan normal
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

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GenreViewModel()
            }
        }
    }
}
