package com.closetly.app.di

import com.closetly.app.core.network.OpenMeteoGeocodingApi
import com.closetly.app.core.network.OpenMeteoWeatherApi
import com.closetly.app.core.network.WeatherRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideGeocodingApi(client: OkHttpClient, moshi: Moshi): OpenMeteoGeocodingApi =
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)

    @Provides
    @Singleton
    fun provideWeatherApi(client: OkHttpClient, moshi: Moshi): OpenMeteoWeatherApi =
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoWeatherApi::class.java)

    @Provides
    @Singleton
    fun provideWeatherRepository(
        geocodingApi: OpenMeteoGeocodingApi,
        weatherApi: OpenMeteoWeatherApi
    ): WeatherRepository = WeatherRepository(geocodingApi, weatherApi)
}
