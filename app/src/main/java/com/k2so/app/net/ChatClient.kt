package com.k2so.app.net

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

object ChatClient {
    // Set this to your proxy URL (LAN IP or hosted HTTPS). Example: http://10.0.0.5:8787/
    private const val BASE_URL = "http://192.168.1.7:8787/" // your laptop's IP address

    private val http = OkHttpClient.Builder()
        .callTimeout(30, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: ChatApi = retrofit.create(ChatApi::class.java)

    data class ChatRequest(
        @SerializedName("message") val message: String,
        @SerializedName("model") val model: String = "gpt-4o-mini" // pick your cheap default
    )

    data class ChatResponse(
        @SerializedName("reply") val reply: String
    )

    interface ChatApi {
        @POST("chat")
        suspend fun chat(@Body req: ChatRequest): ChatResponse
    }
}