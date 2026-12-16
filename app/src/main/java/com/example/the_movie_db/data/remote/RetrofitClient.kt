package com.example.the_movie_db.data.remote

import com.example.the_movie_db.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Exception khusus jika TMDB API Key / Read Access Token belum diisi.
 * Wajib mewarisi `IOException` karena OkHttp Interceptor menangkap IOException
 * secara aman untuk diteruskan ke pemanggil Retrofit.
 */
class MissingApiKeyException(message: String) : IOException(message)

/**
 * Konfigurasi pusat TMDB API.
 * Mendukung dua sumber key:
 * 1. Dari `local.properties` (`BuildConfig.TMDB_API_KEY`) saat build.
 * 2. Dari input langsung di layar aplikasi (`runtimeApiKey`) bila key belum diset di file konfigurasi.
 */
object TmdbConfig {
    const val BASE_URL = "https://api.themoviedb.org/3/"

    @Volatile
    var runtimeApiKey: String = ""

    fun getApiKey(): String = runtimeApiKey.ifBlank { BuildConfig.TMDB_API_KEY }.trim()
}

/**
 * Singleton (`object` di Kotlin) untuk membuat instance Retrofit + OkHttpClient satu kali saja.
 */
object RetrofitClient {

    /**
     * Interceptor otomatis menyisipkan autentikasi ke setiap request TMDB.
     * Pintar mendeteksi dua jenis credential TMDB:
     * - API Read Access Token (v4, berawalan "eyJ...") -> dikirim via Header Authorization Bearer.
     * - API Key (v3, 32 karakter hex) -> dikirim via query parameter `?api_key=...`.
     */
    private val authInterceptor = Interceptor { chain ->
        val rawKey = TmdbConfig.getApiKey()
        if (rawKey.isBlank()) {
            throw MissingApiKeyException(
                "TMDB API Key belum diisi. Silakan isi di local.properties atau tempel langsung di bawah ini."
            )
        }

        // Bersihkan jika user tidak sengaja menyalin kata "Bearer " atau tanda kutip
        val cleanKey = rawKey
            .removePrefix("Bearer ")
            .removePrefix("bearer ")
            .trim()
            .trim('"')
            .trim('\'')

        val originalRequest = chain.request()
        val updatedRequest = if (cleanKey.startsWith("eyJ")) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $cleanKey")
                .header("Accept", "application/json")
                .build()
        } else {
            val updatedUrl = originalRequest.url.newBuilder()
                .addQueryParameter("api_key", cleanKey)
                .build()
            originalRequest.newBuilder()
                .url(updatedUrl)
                .header("Accept", "application/json")
                .build()
        }

        chain.proceed(updatedRequest)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Hanya tampilkan log HTTP di mode debug agar aman saat rilis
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
