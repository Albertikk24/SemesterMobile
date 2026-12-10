package ru.study.anitrack.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ru.study.anitrack.data.remote.KitsuApi
import ru.study.anitrack.data.remote.TranslationApi
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL = "https://kitsu.io/api/edge/"
    private const val TRANSLATE_BASE_URL = "https://translate.googleapis.com/"

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            // Kitsu просит явный User-Agent и JSON:API content type.
            val request = chain.request().newBuilder()
                .header("Accept", "application/vnd.api+json")
                .header("User-Agent", "AniTrack/1.0 (study project)")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideKitsuApi(retrofit: Retrofit): KitsuApi = retrofit.create(KitsuApi::class.java)

    /**
     * Отдельный Retrofit для перевода: другой хост и не нужен общий
     * User-Agent/логирование Kitsu. Клиент по умолчанию — перевод
     * не критичен для работы приложения.
     */
    @Provides
    @Singleton
    fun provideTranslationApi(json: Json): TranslationApi = Retrofit.Builder()
        .baseUrl(TRANSLATE_BASE_URL)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TranslationApi::class.java)
}
