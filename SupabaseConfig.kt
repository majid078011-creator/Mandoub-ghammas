package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = BuildConfig.SUPABASE_URL
            .trim()
            .trim('"', '\'')
            .trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY
            .trim()
            .trim('"', '\'')

    val hasValidUrl: Boolean
        get() = url.startsWith("https://", ignoreCase = true) &&
            !url.contains("YOUR_PROJECT_REF", ignoreCase = true) &&
            url.length > "https://.supabase.co".length

    val isIncompletePublishablePrefix: Boolean
        get() = anonKey.startsWith("sb_publishable_", ignoreCase = true) &&
            anonKey.removePrefix("sb_publishable_").trim().length < 12

    val hasCompleteAnonKey: Boolean
        get() = anonKey.isNotBlank() &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true) &&
            !isIncompletePublishablePrefix &&
            !anonKey.equals("sb_secret_", ignoreCase = true) &&
            anonKey.length >= 24

    val isConfigured: Boolean
        get() = hasValidUrl && hasCompleteAnonKey

    val configurationIssueMessage: String
        get() = when {
            !hasValidUrl ->
                "يرجى ضبط SUPABASE_URL بشكل صحيح (https://...) في لوحة الأسرار (Secrets)."
            isIncompletePublishablePrefix ->
                "مفتاح SUPABASE_ANON_KEY غير مكتمل (يحتوي على البادئة sb_publishable_ فقط دون بقية المفتاح). يرجى نسخ مفتاح anon/publishable كاملاً من Supabase وإضافته في لوحة الأسرار (Secrets)."
            !hasCompleteAnonKey ->
                "يرجى إضافة SUPABASE_ANON_KEY كاملاً وصحيحاً في لوحة الأسرار (Secrets) لتفعيل الاتصال بقاعدة البيانات والبث المباشر."
            else -> ""
        }

    val baseRestUrl: String
        get() = if (isConfigured) "$url/rest/v1/" else "https://unconfigured.supabase.co/rest/v1/"

    fun requireConfigured() {
        check(isConfigured) {
            configurationIssueMessage.ifBlank {
                "لم يتم ضبط مفاتيح الاتصال بـ Supabase بعد. أضف SUPABASE_URL و SUPABASE_ANON_KEY في لوحة الأسرار (Secrets)."
            }
        }
    }
}
