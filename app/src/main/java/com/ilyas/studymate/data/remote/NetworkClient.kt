package com.ilyas.studymate.data.remote

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Configurable Retrofit and OkHttp client factory.
 * Exposes optional interceptor and authenticator hooks for future JWT token handling.
 */
class NetworkClient(
    val apiConfig: ApiConfig,
    val gson: Gson = GsonBuilder().create(),
    extraInterceptors: List<Interceptor> = emptyList(),
    authenticator: Authenticator? = null
) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder().apply {
        connectTimeout(apiConfig.connectTimeoutSeconds, TimeUnit.SECONDS)
        readTimeout(apiConfig.readTimeoutSeconds, TimeUnit.SECONDS)
        writeTimeout(apiConfig.writeTimeoutSeconds, TimeUnit.SECONDS)
        extraInterceptors.forEach(::addInterceptor)
        if (authenticator != null) {
            authenticator(authenticator)
        }
        if (apiConfig.enableDebugLogging) {
            addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                    redactHeader("Cookie")
                }
            )
        }
    }.build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(apiConfig.normalizedBaseUrl)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    fun <T> createService(serviceClass: Class<T>): T = retrofit.create(serviceClass)
}
