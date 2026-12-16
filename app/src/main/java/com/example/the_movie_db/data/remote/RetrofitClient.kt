package com.example.the_movie_db.data.remote

import com.example.the_movie_db.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class MissingApiKeyException(message: String) : IOException(message)

object TmdbConfig {
    const val BASE_URL = "https://api.themoviedb.org/3/"

    @Volatile
    var runtimeApiKey: String = ""

    fun getApiKey(): String = runtimeApiKey.ifBlank { BuildConfig.TMDB_API_KEY }.trim()
}

object RetrofitClient {

    private val authInterceptor = Interceptor { chain ->
        val rawKey = TmdbConfig.getApiKey()
        if (rawKey.isBlank()) {
            throw MissingApiKeyException("TMDB API key is not configured.")
        }

        val cleanKey = rawKey
            .removePrefix("Bearer ")
            .removePrefix("bearer ")
            .trim()
            .trim('"')
            .trim('\'')

        val request = chain.request()
        // Support both v4 Bearer token (JWT) and v3 API key query param
        val updatedRequest = if (cleanKey.startsWith("eyJ")) {
            request.newBuilder()
                .header("Authorization", "Bearer $cleanKey")
                .header("Accept", "application/json")
                .build()
        } else {
            val url = request.url.newBuilder()
                .addQueryParameter("api_key", cleanKey)
                .build()
            request.newBuilder()
                .url(url)
                .header("Accept", "application/json")
                .build()
        }

        chain.proceed(updatedRequest)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val apiService: TmdbApiService by lazy {
        Retrofit.Builder()
            .baseUrl(TmdbConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbApiService::class.java)
    }
}
