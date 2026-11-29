package com.skray9403.airgridpitlane.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import com.skray9403.airgridpitlane.security.SecretStore

 data class CityPoint(val name: String, val state: String, val latitude: Double, val longitude: Double)
data class CityAirReading(
    val city: String,
    val iqAirUsAqi: Int? = null,
    val iqAirCity: String? = null,
    val openMeteoUsAqi: Int? = null,
    val waqiAqi: Int? = null,
    val waqiStation: String? = null,
    val openAqPm25: Double? = null,
    val openMeteoTime: String? = null,
    val openAqStation: String? = null,
    val updatedAt: String? = null
)

object AirQualityRepository {
    private const val CACHE = "airgrid_cache"
    private const val CITY_KEY = "city_readings"
    private val places = listOf(
        CityPoint("Delhi", "Delhi", 28.6139, 77.2090),
        CityPoint("Gurugram", "Haryana", 28.4595, 77.0266),
        CityPoint("Faridabad", "Haryana", 28.4089, 77.3178)
    )

    fun configured(context: Context): Map<String, Boolean> = mapOf(
        "IQAir" to SecretStore.get(context, "iqair").isNotBlank(),
        "Open-Meteo US AQI" to true,
        "WAQI" to SecretStore.get(context, "waqi").isNotBlank(),
        "OpenAQ" to SecretStore.get(context, "openaq").isNotBlank()
    )

    fun cached(context: Context): List<CityAirReading> {
        val raw = context.getSharedPreferences(CACHE, Context.MODE_PRIVATE).getString(CITY_KEY, null)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                CityAirReading(
                    city = item.optString("city"),
                    iqAirUsAqi = item.optIntOrNull("iqair"),
                    iqAirCity = item.optString("iqair_city").takeIf(String::isNotBlank),
                    openMeteoUsAqi = item.optIntOrNull("open_meteo_us_aqi"),
                    openMeteoTime = item.optString("open_meteo_time").takeIf(String::isNotBlank),
                    waqiAqi = item.optIntOrNull("waqi"),
                    waqiStation = item.optString("waqi_station").takeIf(String::isNotBlank),
                    openAqPm25 = item.optDoubleOrNull("pm25"),
                    openAqStation = item.optString("station").takeIf(String::isNotBlank),
                    updatedAt = item.optString("updated").takeIf(String::isNotBlank)
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        val iqKey = SecretStore.get(context, "iqair")
        val waqiKey = SecretStore.get(context, "waqi")
        val openKey = SecretStore.get(context, "openaq")

        val readings = coroutineScope {
            places.map { place ->
                async {
                    val iq = if (iqKey.isNotBlank()) runCatching { fetchIqAir(place, iqKey) }.getOrNull() else null
                    val model = runCatching { fetchOpenMeteo(place) }.getOrNull()
                    val waqi = if (waqiKey.isNotBlank()) runCatching { fetchWaqi(place, waqiKey) }.getOrNull() else null
                    val open = if (openKey.isNotBlank()) runCatching { fetchOpenAq(place, openKey) }.getOrNull() else null
                    CityAirReading(
                        city = place.name,
                        iqAirUsAqi = iq?.first,
                        iqAirCity = iq?.second,
                        openMeteoUsAqi = model?.first,
                        openMeteoTime = model?.second,
                        waqiAqi = waqi?.first,
                        waqiStation = waqi?.second,
                        openAqPm25 = open?.first,
                        openAqStation = open?.second,
                        updatedAt = listOfNotNull(iq?.third, model?.second, waqi?.third, open?.third).maxOrNull()
                    )
                }
            }.map { it.await() }
        }
        val json = JSONArray()
        readings.forEach { reading ->
            json.put(JSONObject().apply {
                put("city", reading.city)
                reading.iqAirUsAqi?.let { put("iqair", it) }
                reading.iqAirCity?.let { put("iqair_city", it) }
                reading.openMeteoUsAqi?.let { put("open_meteo_us_aqi", it) }
                reading.openMeteoTime?.let { put("open_meteo_time", it) }
                reading.waqiAqi?.let { put("waqi", it) }
                reading.waqiStation?.let { put("waqi_station", it) }
                reading.openAqPm25?.let { put("pm25", it) }
                reading.openAqStation?.let { put("station", it) }
                reading.updatedAt?.let { put("updated", it) }
            })
        }
        context.getSharedPreferences(CACHE, Context.MODE_PRIVATE).edit().putString(CITY_KEY, json.toString()).apply()
    }

    private fun fetchIqAir(place: CityPoint, key: String): Triple<Int, String?, String?> {
        val url = "https://api.airvisual.com/v2/city?city=${enc(place.name)}&state=${enc(place.state)}&country=India&key=${enc(key)}"
        val data = getJson(url).getJSONObject("data")
        val pollution = data.getJSONObject("current").getJSONObject("pollution")
        return Triple(
            pollution.getInt("aqius"),
            data.optString("city").takeIf(String::isNotBlank),
            pollution.optString("ts").takeIf(String::isNotBlank)
        )
    }


    /** Open-Meteo exposes model-based US AQI without an API key for non-commercial use. */
    private fun fetchOpenMeteo(place: CityPoint): Pair<Int, String?> {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${place.latitude}&longitude=${place.longitude}&current=us_aqi&timeformat=unixtime&timezone=GMT"
        val current = getJson(url).getJSONObject("current")
        val aqi = current.optInt("us_aqi", -1)
        check(aqi >= 0) { "Open-Meteo did not return US AQI for ${place.name}" }
        val timestamp = current.optLong("time", 0L).takeIf { it > 0L }?.let { Instant.ofEpochSecond(it).toString() }
        return aqi to timestamp
    }

    private fun fetchWaqi(place: CityPoint, token: String): Triple<Int, String?, String?> {
        val url = "https://api.waqi.info/feed/geo:${place.latitude};${place.longitude}/?token=${enc(token)}"
        val root = getJson(url)
        check(root.optString("status") == "ok") { root.optString("data", "WAQI request failed") }
        val data = root.getJSONObject("data")
        val aqi = when (val value = data.opt("aqi")) {
            is Number -> value.toInt()
            is String -> value.toIntOrNull()
            else -> null
        } ?: error("No WAQI AQI value for ${place.name}")
        val station = data.optJSONObject("city")?.optString("name")?.takeIf(String::isNotBlank)
        val updated = data.optJSONObject("time")?.optString("iso")
        return Triple(aqi, station, updated)
    }

    /** OpenAQ is a concentration feed, not an AQI feed. Keep PM2.5 in µg/m³; do not relabel it as AQI. */
    private fun fetchOpenAq(place: CityPoint, key: String): Triple<Double, String?, String?> {
        // OpenAQ v3 only supports order_by=id for locations. Fetch candidates and
        // rank them locally by their coordinates instead of using an unsupported
        // order_by=distance parameter (which would return HTTP 422).
        val query = "https://api.openaq.org/v3/locations?coordinates=${place.latitude},${place.longitude}&radius=25000&iso=IN&limit=100&order_by=id&sort_order=asc"
        val locations = getJson(query, "X-API-Key" to key).optJSONArray("results") ?: JSONArray()
        val candidates = (0 until locations.length()).map { locations.getJSONObject(it) }
            .mapNotNull { location ->
                val coordinates = location.optJSONObject("coordinates") ?: return@mapNotNull null
                val latitude = coordinates.optDouble("latitude", Double.NaN)
                val longitude = coordinates.optDouble("longitude", Double.NaN)
                if (latitude.isNaN() || longitude.isNaN()) return@mapNotNull null
                location to distanceKm(place.latitude, place.longitude, latitude, longitude)
            }
            .sortedBy { it.second }
            .take(12)

        for ((location, _) in candidates) {
            val locationId = location.optLong("id", -1L)
            if (locationId <= 0L) continue

            // OpenAQ's location object includes sensor metadata (including each
            // sensor's parameter); the /latest payload itself identifies sensors
            // by sensorsId and does not repeat the parameter name.
            val sensors = location.optJSONArray("sensors") ?: continue
            val pm25SensorIds = buildSet {
                for (sensorIndex in 0 until sensors.length()) {
                    val sensor = sensors.getJSONObject(sensorIndex)
                    val parameter = sensor.optJSONObject("parameter")
                    val parameterName = parameter?.optString("name").orEmpty()
                    if (parameterName.equals("pm25", true) ||
                        parameterName.equals("pm2.5", true) ||
                        parameterName.equals("pm_2_5", true)
                    ) {
                        val sensorId = sensor.optLong("id", -1L)
                        if (sensorId > 0L) add(sensorId)
                    }
                }
            }
            if (pm25SensorIds.isEmpty()) continue

            val latest = runCatching {
                getJson("https://api.openaq.org/v3/locations/$locationId/latest", "X-API-Key" to key)
                    .optJSONArray("results")
            }.getOrNull() ?: continue

            for (j in 0 until latest.length()) {
                val result = latest.getJSONObject(j)
                if (result.optLong("sensorsId", -1L) !in pm25SensorIds) continue
                val value = result.optDouble("value", Double.NaN)
                if (value.isNaN()) continue
                val date = result.optJSONObject("datetime")?.optString("utc")
                return Triple(value, location.optString("name"), date)
            }
        }
        error("No nearby OpenAQ PM2.5 sensor found for ${place.name}")
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        return earthRadiusKm * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    }

    private fun getJson(address: String, header: Pair<String, String>? = null): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 12_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            header?.let { connection.setRequestProperty(it.first, it.second) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            check(code in 200..299) { "HTTP $code: ${body.take(240)}" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
    private fun JSONObject.optIntOrNull(key: String): Int? = if (has(key) && !isNull(key)) optInt(key) else null
    private fun JSONObject.optDoubleOrNull(key: String): Double? = if (has(key) && !isNull(key)) optDouble(key) else null
}