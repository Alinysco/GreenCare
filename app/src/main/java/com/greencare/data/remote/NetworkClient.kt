package com.greencare.data.remote

import android.content.Context
import com.greencare.BuildConfig
import com.greencare.data.remote.api.INaturalistApiService
import com.greencare.data.remote.api.PerenualApiService
import com.greencare.data.remote.api.PlantNetApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

interface ApiKeyProvider {
    fun getPerenualApiKey(): String
    fun getPlantNetApiKey(): String
}

class ApiConfigManager(@Suppress("unused") context: Context) : ApiKeyProvider {
    override fun getPerenualApiKey(): String = BuildConfig.PERENUAL_API_KEY.trim()
    override fun getPlantNetApiKey(): String = BuildConfig.PLANTNET_API_KEY.trim()
}

object NetworkClient {
    const val INATURALIST_BASE_URL = "https://api.inaturalist.org/v1/"
    const val PERENUAL_BASE_URL = "https://perenual.com/api/"
    const val PLANTNET_BASE_URL = "https://my-api.plantnet.org/"

    fun createOkHttpClient(): OkHttpClient {
        val logger = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .addInterceptor(logger)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    fun createINaturalistService(
        baseUrl: String = INATURALIST_BASE_URL,
        client: OkHttpClient = createOkHttpClient()
    ): INaturalistApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(INaturalistApiService::class.java)
    }

    fun createPerenualService(
        baseUrl: String = PERENUAL_BASE_URL,
        client: OkHttpClient = createOkHttpClient()
    ): PerenualApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PerenualApiService::class.java)
    }

    fun createPlantNetService(
        baseUrl: String = PLANTNET_BASE_URL,
        client: OkHttpClient = createOkHttpClient()
    ): PlantNetApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PlantNetApiService::class.java)
    }
}
