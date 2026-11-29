package com.example.data.remote

import com.example.domain.model.Coordinates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class OsmPlaceResult(
    val displayName: String,
    val coordinates: Coordinates
)

data class OsmRouteResult(
    val points: List<Coordinates>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val isEstimatedFallback: Boolean = false
) {
    val distanceLabelAr: String
        get() = if (distanceMeters >= 1000.0) {
            String.format(Locale.US, "%.1f كم", distanceMeters / 1000.0)
        } else {
            "${distanceMeters.roundToInt().coerceAtLeast(1)} م"
        }

    val durationLabelAr: String
        get() {
            val mins = (durationSeconds / 60.0).roundToInt()
            return when {
                mins <= 1 -> "دقيقة واحدة"
                mins == 2 -> "دقيقتان"
                mins in 3..10 -> "$mins دقائق"
                else -> "$mins دقيقة"
            }
        }
}

class OsmMapService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    suspend fun searchAddress(query: String): Result<List<OsmPlaceResult>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())

        runCatching {
            val iraqResults = executeNominatimSearch(clean, countryCodes = "iq")
            if (iraqResults.isNotEmpty()) {
                iraqResults
            } else {
                executeNominatimSearch(clean, countryCodes = null)
            }
        }
    }

    private fun executeNominatimSearch(query: String, countryCodes: String?): List<OsmPlaceResult> {
        val urlBuilder = "https://nominatim.openstreetmap.org/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("limit", "6")
            .addQueryParameter("accept-language", "ar")
        if (!countryCodes.isNullOrBlank()) {
            urlBuilder.addQueryParameter("countrycodes", countryCodes)
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("تعذر البحث في Nominatim (${response.code})")
            }
            val body = response.body?.string().orEmpty()
            val array = JSONArray(body)
            val results = ArrayList<OsmPlaceResult>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val displayName = obj.optString("display_name").trim()
                val lat = obj.optString("lat").toDoubleOrNull()
                val lon = obj.optString("lon").toDoubleOrNull()
                if (displayName.isNotEmpty() && lat != null && lon != null) {
                    results.add(OsmPlaceResult(displayName, Coordinates(lat, lon)))
                }
            }
            return results
        }
    }

    suspend fun reverseGeocode(coordinates: Coordinates): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://nominatim.openstreetmap.org/reverse".toHttpUrl().newBuilder()
                .addQueryParameter("lat", coordinates.latitude.toString())
                .addQueryParameter("lon", coordinates.longitude.toString())
                .addQueryParameter("format", "jsonv2")
                .addQueryParameter("accept-language", "ar")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching null
                val obj = JSONObject(body)
                val address = obj.optJSONObject("address")
                val concise = if (address != null) {
                    listOf(
                        address.optString("road"),
                        address.optString("neighbourhood"),
                        address.optString("suburb"),
                        address.optString("city").ifBlank { address.optString("town") },
                        address.optString("state")
                    ).filter { it.isNotBlank() }.distinct().joinToString("، ")
                } else {
                    ""
                }
                concise.ifBlank { obj.optString("display_name").takeIf { it.isNotBlank() } }
            }
        }
    }

    suspend fun fetchRoute(from: Coordinates, to: Coordinates): OsmRouteResult = withContext(Dispatchers.IO) {
        val osrmResult = runCatching {
            val url = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                from.longitude,
                from.latitude,
                to.longitude,
                to.latitude
            )
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("OSRM HTTP ${response.code}")
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val routes = root.optJSONArray("routes") ?: error("No routes")
                if (routes.length() == 0) error("Empty routes")
                val bestRoute = routes.getJSONObject(0)
                val distance = bestRoute.optDouble("distance", 0.0)
                val duration = bestRoute.optDouble("duration", 0.0)
                val coordsArray = bestRoute.getJSONObject("geometry").getJSONArray("coordinates")
                val path = ArrayList<Coordinates>(coordsArray.length())
                for (i in 0 until coordsArray.length()) {
                    val pair = coordsArray.getJSONArray(i)
                    val lng = pair.getDouble(0)
                    val lat = pair.getDouble(1)
                    path.add(Coordinates(lat, lng))
                }
                OsmRouteResult(
                    points = if (path.size >= 2) path else listOf(from, to),
                    distanceMeters = distance,
                    durationSeconds = duration,
                    isEstimatedFallback = false
                )
            }
        }

        osrmResult.getOrElse {
            val directMeters = haversineMeters(from, to)
            // Estimate ~35 km/h urban speed as fallback if OSRM server is unreachable
            val estimatedSeconds = (directMeters / 9.7).coerceAtLeast(60.0)
            OsmRouteResult(
                points = listOf(from, to),
                distanceMeters = directMeters,
                durationSeconds = estimatedSeconds,
                isEstimatedFallback = true
            )
        }
    }

    private fun haversineMeters(a: Coordinates, b: Coordinates): Double {
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val sinLat = sin(dLat / 2).pow(2)
        val sinLon = sin(dLon / 2).pow(2)
        val h = sinLat + cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sinLon
        return 2 * earthRadiusMeters * atan2(sqrt(h), sqrt(1 - h))
    }

    companion object {
        private const val USER_AGENT = "MandoobGhammasAndroid/1.0 (OpenStreetMap Integration)"
    }
}
