package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import io.github.jan.supabase.SupabaseClient as OfficialSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class SupabaseSessionTokenProvider {
    private val activeToken = AtomicReference<String?>(null)

    fun setToken(token: String?) {
        activeToken.set(token?.takeIf { it.isNotBlank() })
    }

    fun getToken(): String? = activeToken.get()
}

/**
 * كائن وحيد (Singleton) لتهيئة عميل Supabase بشكل آمن باستخدام متغيرات البيئة (.env)
 * المحقونة عبر BuildConfig (SUPABASE_URL و SUPABASE_ANON_KEY) دون تضمين أي مفاتيح سرية في الكود.
 */
object SupabaseClient {

    val tokenProvider: SupabaseSessionTokenProvider = SupabaseSessionTokenProvider()

    val isConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val supabaseJson: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
            isLenient = true
        }
    }

    // Security: Enforce modern TLS (HTTPS only) and never log apikey/Authorization headers
    private val authInterceptor = Interceptor { chain ->
        SupabaseConfig.requireConfigured()
        val original = chain.request()
        val anonKey = SupabaseConfig.anonKey
        val userJwt = tokenProvider.getToken()
        val bearer = when {
            !userJwt.isNullOrBlank() -> userJwt
            !anonKey.startsWith("sb_publishable_", ignoreCase = true) -> anonKey
            else -> null
        }

        val requestBuilder = original.newBuilder()
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("apikey", anonKey)

        if (!bearer.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $bearer")
        }

        chain.proceed(requestBuilder.build())
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .addInterceptor(authInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.baseRestUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    val api: SupabaseApiService by lazy {
        retrofit.create(SupabaseApiService::class.java)
    }

    /**
     * عميل Supabase الرسمي (supabase-kt) مهيأ مع وحدات Postgrest و Auth و Realtime
     * ومحرك OkHttp مع فرض بروتوكول TLS الحديث.
     */
    val client: OfficialSupabaseClient by lazy {
        SupabaseConfig.requireConfigured()
        createSupabaseClient(
            supabaseUrl = SupabaseConfig.url,
            supabaseKey = SupabaseConfig.anonKey
        ) {
            defaultSerializer = KotlinXSerializer(supabaseJson)
            httpEngine = OkHttp.create {
                config {
                    connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
                    connectTimeout(20, TimeUnit.SECONDS)
                    readTimeout(25, TimeUnit.SECONDS)
                    writeTimeout(25, TimeUnit.SECONDS)
                }
            }
            install(Postgrest) {
                defaultSchema = "public"
            }
            install(Auth) {
                autoLoadFromStorage = true
                alwaysAutoRefresh = true
            }
            install(Realtime)
        }
    }

    val postgrest: Postgrest
        get() = client.postgrest

    val auth: Auth
        get() = client.auth

    val realtime: Realtime
        get() = client.realtime

    fun setSessionToken(token: String?) {
        tokenProvider.setToken(token)
    }

    suspend fun verifyConnection(): Result<Boolean> {
        if (!isConfigured) {
            return Result.failure(
                IllegalStateException(
                    "لم يتم ضبط مفاتيح الاتصال بـ Supabase بعد. أضف SUPABASE_URL و SUPABASE_ANON_KEY في لوحة الأسرار (Secrets)."
                )
            )
        }
        return try {
            val response = api.pingConnection()
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                Result.failure(IllegalStateException("فشل التحقق من الاتصال بـ Supabase (رمز ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
