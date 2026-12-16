package com.example.the_movie_db

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.the_movie_db.ui.detail.MovieDetailScreen
import com.example.the_movie_db.ui.genre.GenreScreen
import com.example.the_movie_db.ui.movielist.MovieListScreen
import com.example.the_movie_db.ui.theme.ThemoviedbTheme

/**
 * Titik masuk utama aplikasi Android.
 * Menggunakan Jetpack Compose + Navigation Compose untuk berpindah antar 3 layar:
 * 1. GenreScreen -> Daftar genre film resmi
 * 2. MovieListScreen -> Daftar film berdasarkan genre (+ endless scroll)
 * 3. MovieDetailScreen -> Detail film, trailer YouTube, dan review (+ endless scroll)
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThemoviedbTheme {
                MovieAppNavigation()
            }
        }
    }
}

@Composable
fun MovieAppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "genres"
    ) {
        composable(route = "genres") {
            GenreScreen(
                onGenreClick = { genre ->
                    val encodedName = Uri.encode(genre.name)
                    navController.navigate("movies/${genre.id}/$encodedName")
                }
            )
        }

        composable(
            route = "movies/{genreId}/{genreName}",
            arguments = listOf(
                navArgument("genreId") { type = NavType.IntType },
                navArgument("genreName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val genreId = backStackEntry.arguments?.getInt("genreId") ?: 0
            val genreName = backStackEntry.arguments?.getString("genreName") ?: "Movies"

            MovieListScreen(
                genreId = genreId,
                genreName = genreName,
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate("detail/$movieId")
                }
            )
        }

        composable(
            route = "detail/{movieId}",
            arguments = listOf(
                navArgument("movieId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getInt("movieId") ?: 0

            MovieDetailScreen(
                movieId = movieId,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
