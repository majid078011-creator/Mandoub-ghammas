# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Keep WebView JavaScript interface methods for Leaflet OpenStreetMap integration
-keepclassmembers class com.example.ui.components.LeafletJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*

# Keep Supabase / Moshi / Kotlinx Serialization DTOs and domain models
-keep class com.example.data.remote.** { *; }
-keep class com.example.domain.model.** { *; }

# Preserve line numbers for stack traces
-keepattributes SourceFile,LineNumberTable

