package com.example.the_movie_db

import com.example.the_movie_db.data.model.AuthorDetails
import com.example.the_movie_db.data.model.Genre
import com.example.the_movie_db.data.model.Movie
import com.example.the_movie_db.data.model.MovieDetail
import com.example.the_movie_db.data.model.MovieListResponse
import com.example.the_movie_db.data.model.Review
import com.example.the_movie_db.data.model.ReviewListResponse
import com.example.the_movie_db.data.model.Video
import com.example.the_movie_db.data.remote.MissingApiKeyException
import com.example.the_movie_db.data.repository.MovieRepository
import com.example.the_movie_db.ui.detail.MovieDetailViewModel
import com.example.the_movie_db.ui.genre.GenreViewModel
import com.example.the_movie_db.ui.movielist.MovieListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.IOException

/**
 * Rule JUnit4 untuk mengganti Main Dispatcher Android dengan TestDispatcher
 * agar `viewModelScope.launch` bisa dijalankan di unit test JVM biasa.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    private val testDispatcher = UnconfinedTestDispatcher()

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

/**
 * Fake Repository untuk menguji ViewModel secara cepat & deterministik tanpa internet.
 */
private class FakeMovieRepository : MovieRepository {
    var genresResult: () -> List<Genre> = { emptyList() }
    var discoverResult: (genreId: Int, page: Int) -> MovieListResponse = { _, page ->
        MovieListResponse(page = page, results = emptyList(), totalPages = 1, totalResults = 0)
    }
    var detailResult: (movieId: Int) -> MovieDetail = { movieId ->
        MovieDetail(id = movieId, title = "Default Movie")
    }
    var trailerResult: (movieId: Int) -> Video? = { null }
    var reviewsResult: (movieId: Int, page: Int) -> ReviewListResponse = { _, page ->
        ReviewListResponse(page = page, results = emptyList(), totalPages = 1, totalResults = 0)
    }

    override suspend fun getGenres(): List<Genre> = genresResult()

    override suspend fun discoverMovies(genreId: Int, page: Int): MovieListResponse =
        discoverResult(genreId, page)

    override suspend fun getMovieDetail(movieId: Int): MovieDetail = detailResult(movieId)

    override suspend fun getYoutubeTrailer(movieId: Int): Video? = trailerResult(movieId)

    override suspend fun getMovieReviews(movieId: Int, page: Int): ReviewListResponse =
        reviewsResult(movieId, page)
}

class ViewModelUnitTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 1. Positive case: Genre berhasil dimuat
    @Test
    fun genreViewModel_success_loadsGenres() = runTest {
        val fakeRepo = FakeMovieRepository().apply {
            genresResult = {
                listOf(
                    Genre(id = 28, name = "Action"),
                    Genre(id = 35, name = "Comedy")
                )
            }
        }

        val viewModel = GenreViewModel(repository = fakeRepo)
        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(2, state.genres.size)
        assertEquals("Action", state.genres[0].name)
    }

    // 2. Negative case + Retry: API key kosong lalu retry berhasil
    @Test
    fun genreViewModel_error_showsErrorMessage_andRetryRecovers() = runTest {
        var shouldFail = true
        val fakeRepo = FakeMovieRepository().apply {
            genresResult = {
                if (shouldFail) {
                    throw MissingApiKeyException("API Key belum diisi")
                } else {
                    listOf(Genre(id = 18, name = "Drama"))
                }
            }
        }

        val viewModel = GenreViewModel(repository = fakeRepo)
        val errorState = viewModel.uiState.value

        assertFalse(errorState.isLoading)
        assertTrue(errorState.isApiKeyError)
        assertNotNull(errorState.errorMessage)
        assertTrue(errorState.genres.isEmpty())

        // Simulasikan user memasukkan key lalu menekan Coba Lagi
        shouldFail = false
        viewModel.loadGenres()
        val recoveredState = viewModel.uiState.value

        assertFalse(recoveredState.isLoading)
        assertNull(recoveredState.errorMessage)
        assertFalse(recoveredState.isApiKeyError)
        assertEquals(1, recoveredState.genres.size)
        assertEquals("Drama", recoveredState.genres.first().name)
    }

    // 3. Positive case: Endless scrolling daftar film dari halaman 1 ke halaman 2
    @Test
    fun movieListViewModel_endlessScrolling_appendsPage2() = runTest {
        val fakeRepo = FakeMovieRepository().apply {
            discoverResult = { _, page ->
                if (page == 1) {
                    MovieListResponse(
                        page = 1,
                        totalPages = 2,
                        results = listOf(Movie(id = 101, title = "Movie Page 1"))
                    )
                } else {
                    MovieListResponse(
                        page = 2,
                        totalPages = 2,
                        results = listOf(Movie(id = 102, title = "Movie Page 2"))
                    )
                }
            }
        }

        val viewModel = MovieListViewModel(genreId = 28, repository = fakeRepo)
        assertEquals(1, viewModel.uiState.value.movies.size)
        assertTrue(viewModel.uiState.value.canLoadMore)

        viewModel.loadMoreMovies()
        val stateAfterPage2 = viewModel.uiState.value

        assertEquals(2, stateAfterPage2.currentPage)
        assertFalse(stateAfterPage2.canLoadMore)
        assertEquals(listOf(101, 102), stateAfterPage2.movies.map { it.id })
    }

    // 4. Negative case: Gagal muat halaman 2 tidak menghapus data halaman 1
    @Test
    fun movieListViewModel_page2Error_keepsPage1MoviesAndSetsLoadMoreError() = runTest {
        val fakeRepo = FakeMovieRepository().apply {
            discoverResult = { _, page ->
                if (page == 1) {
                    MovieListResponse(
                        page = 1,
                        totalPages = 3,
                        results = listOf(Movie(id = 201, title = "Movie One"))
                    )
                } else {
                    throw IOException("Network timeout")
                }
            }
        }

        val viewModel = MovieListViewModel(genreId = 28, repository = fakeRepo)
        viewModel.loadMoreMovies()
        val state = viewModel.uiState.value

        assertFalse(state.isLoadingMore)
        assertEquals(1, state.movies.size)
        assertEquals("Movie One", state.movies.first().title)
        assertNotNull(state.loadMoreError)
    }

    // 5. Positive case: Detail film, trailer YouTube, dan endless scroll review
    @Test
    fun movieDetailViewModel_success_loadsPrimaryInfoTrailerAndEndlessReviews() = runTest {
        val fakeRepo = FakeMovieRepository().apply {
            detailResult = { movieId ->
                MovieDetail(
                    id = movieId,
                    title = "Interstellar",
                    runtime = 169,
                    voteAverage = 8.7,
                    genres = listOf(Genre(878, "Science Fiction"))
                )
            }
            trailerResult = {
                Video(
                    id = "vid1",
                    key = "zSWdZVtXT7E",
                    name = "Official Trailer",
                    site = "YouTube",
                    type = "Trailer",
                    official = true
                )
            }
            reviewsResult = { _, page ->
                if (page == 1) {
                    ReviewListResponse(
                        page = 1,
                        totalPages = 2,
                        totalResults = 2,
                        results = listOf(
                            Review(
                                id = "rev1",
                                author = "Andi",
                                content = "Bagus sekali",
                                authorDetails = AuthorDetails(rating = 9.0)
                            )
                        )
                    )
                } else {
                    ReviewListResponse(
                        page = 2,
                        totalPages = 2,
                        totalResults = 2,
                        results = listOf(
                            Review(
                                id = "rev2",
                                author = "Budi",
                                content = "Sangat recommended"
                            )
                        )
                    )
                }
            }
        }

        val viewModel = MovieDetailViewModel(movieId = 157336, repository = fakeRepo)
        val initialState = viewModel.uiState.value

        assertFalse(initialState.isLoading)
        assertEquals("Interstellar", initialState.movie?.displayTitle)
        assertEquals("zSWdZVtXT7E", initialState.trailer?.key)
        assertEquals(1, initialState.reviews.size)
        assertTrue(initialState.canLoadMoreReviews)

        viewModel.loadMoreReviews()
        val afterMoreReviews = viewModel.uiState.value

        assertEquals(2, afterMoreReviews.reviews.size)
        assertFalse(afterMoreReviews.canLoadMoreReviews)
        assertEquals(listOf("rev1", "rev2"), afterMoreReviews.reviews.map { it.id })
    }

    // 6. Negative case: Film tidak memiliki trailer dan belum memiliki review
    @Test
    fun movieDetailViewModel_negative_noTrailerAndEmptyReviewsHandledCleanly() = runTest {
        val fakeRepo = FakeMovieRepository().apply {
            detailResult = { movieId ->
                MovieDetail(id = movieId, title = "Indie Short Film")
            }
            trailerResult = { null }
            reviewsResult = { _, page ->
                ReviewListResponse(
                    page = page,
                    totalPages = 1,
                    totalResults = 0,
                    results = emptyList()
                )
            }
        }

        val viewModel = MovieDetailViewModel(movieId = 999, repository = fakeRepo)
        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals("Indie Short Film", state.movie?.displayTitle)
        assertNull(state.trailer)
        assertTrue(state.reviews.isEmpty())
        assertFalse(state.canLoadMoreReviews)
    }
}
