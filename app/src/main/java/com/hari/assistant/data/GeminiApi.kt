package com.hari.assistant.data

import com.hari.assistant.BuildConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

const val GEMINI_MODEL = "gemini-4-hydrogen"
const val GEMINI_FALLBACK_MODEL = "gemini-3.5-flash-lite"
const val GEMINI_SYSTEM_INSTRUCTION =
    "You are my personal discipline coach. Be direct and concise. Hold me accountable."
private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/"

@Serializable
data class GenerateContentRequest(
    @SerialName("systemInstruction") val systemInstruction: SystemInstructionDto,
    @SerialName("contents") val contents: List<ContentDto>,
)

@Serializable
data class SystemInstructionDto(
    @SerialName("parts") val parts: List<PartDto>,
)

@Serializable
data class ContentDto(
    @SerialName("role") val role: String,
    @SerialName("parts") val parts: List<PartDto>,
)

@Serializable
data class InlineDataDto(
    @SerialName("mimeType") val mimeType: String,
    @SerialName("data") val data: String,
)

@Serializable
data class PartDto(
    @SerialName("text") val text: String? = null,
    @SerialName("inlineData") val inlineData: InlineDataDto? = null,
)

@Serializable
data class GenerateContentResponse(
    @SerialName("candidates") val candidates: List<CandidateDto> = emptyList(),
)

@Serializable
data class CandidateDto(
    @SerialName("content") val content: ContentDto? = null,
)

@Serializable
data class GeminiErrorResponse(
    @SerialName("error") val error: GeminiErrorDetail? = null,
)

@Serializable
data class GeminiErrorDetail(
    @SerialName("code") val code: Int? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("status") val status: String? = null,
)

interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Body request: GenerateContentRequest,
        @Path("model") model: String = GEMINI_MODEL,
    ): Response<GenerateContentResponse>
}

object GeminiNetwork {

    val json: Json = Json {
        ignoreUnknownKeys = true
    }

    fun createApi(): GeminiApi {
        val clientBuilder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(75, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
                    .build()
                chain.proceed(request)
            }

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            clientBuilder.addInterceptor(logging)
        }

        val retrofit = Retrofit.Builder()
            .baseUrl(GEMINI_BASE_URL)
            .client(clientBuilder.build())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        return retrofit.create(GeminiApi::class.java)
    }
}
