package com.skray9403.airgridpitlane.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

 data class F1Session(val name: String, val date: LocalDate?, val instant: Instant?)
data class F1Race(
    val round: Int,
    val name: String,
    val circuit: String,
    val locality: String,
    val country: String,
    val raceDate: LocalDate?,
    val raceStart: Instant?,
    val sessions: List<F1Session>
)

object F1Repository {
    private const val PREFS = "airgrid_cache"
    private const val KEY = "f1_races"
    private const val BASE = "https://api.jolpi.ca/ergast/f1"

    suspend fun refresh(context: Context, season: Int = LocalDate.now().year) = withContext(Dispatchers.IO) {
        val connection = URL("$BASE/$season.json?limit=100").openConnection() as HttpURLConnection
        val races = try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 12_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "AirGridPitlane/1.0 (Android widget)")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            check(code in 200..299) { "Jolpica returned HTTP $code" }
            parse(JSONObject(body))
        } finally {
            connection.disconnect()
        }
        val array = JSONArray()
        races.forEach { race ->
            array.put(JSONObject().apply {
                put("round", race.round)
                put("name", race.name)
                put("circuit", race.circuit)
                put("locality", race.locality)
                put("country", race.country)
                race.raceDate?.let { put("raceDate", it.toString()) }
                race.raceStart?.let { put("start", it.toString()) }
                val sessions = JSONArray()
                race.sessions.forEach { session ->
                    sessions.put(JSONObject().apply {
                        put("name", session.name)
                        session.date?.let { put("date", it.toString()) }
                        session.instant?.let { put("start", it.toString()) }
                    })
                }
                put("sessions", sessions)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun all(context: Context): List<F1Race> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val sessionsJson = item.optJSONArray("sessions") ?: JSONArray()
                val sessions = (0 until sessionsJson.length()).map { sessionIndex ->
                    val session = sessionsJson.getJSONObject(sessionIndex)
                    F1Session(
                        session.optString("name"),
                        session.optString("date").toLocalDateOrNull(),
                        session.optString("start").toInstantOrNull()
                    )
                }
                F1Race(
                    round = item.optInt("round"),
                    name = item.optString("name"),
                    circuit = item.optString("circuit"),
                    locality = item.optString("locality"),
                    country = item.optString("country"),
                    raceDate = item.optString("raceDate").toLocalDateOrNull(),
                    raceStart = item.optString("start").toInstantOrNull(),
                    sessions = sessions
                )
            }
        }.getOrDefault(emptyList())
    }

    fun next(context: Context): F1Race? {
        val now = Instant.now()
        val today = LocalDate.now()
        return all(context).filter { isUpcoming(it, now, today) }
            .minByOrNull { sortInstant(it) }
    }

    fun upcoming(context: Context, count: Int = 4): List<F1Race> {
        val now = Instant.now()
        val today = LocalDate.now()
        return all(context).filter { isUpcoming(it, now, today) }
            .sortedBy { sortInstant(it) }.take(count)
    }

    fun dateRange(race: F1Race): String {
        val dates = race.sessions.mapNotNull { it.date }
        val first = dates.minOrNull() ?: race.raceDate ?: return "Date TBA"
        val last = dates.maxOrNull() ?: race.raceDate ?: first
        val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        return if (first == last) first.format(formatter) else "${first.format(formatter)} – ${last.format(formatter)}"
    }

    private fun isUpcoming(race: F1Race, now: Instant, today: LocalDate): Boolean {
        race.raceStart?.let { return it.isAfter(now) }
        return race.raceDate?.let { !it.isBefore(today) } ?: false
    }

    private fun sortInstant(race: F1Race): Instant = race.raceStart
        ?: race.raceDate?.atStartOfDay(ZoneId.systemDefault())?.toInstant()
        ?: Instant.MAX

    fun countdown(target: Instant): String {
        val seconds = (target.epochSecond - Instant.now().epochSecond).coerceAtLeast(0)
        val days = seconds / 86_400
        val hours = (seconds % 86_400) / 3_600
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${(seconds % 3_600) / 60}m"
            else -> "${(seconds / 60).coerceAtLeast(1)}m"
        }
    }

    private fun parse(root: JSONObject): List<F1Race> {
        val table = root.getJSONObject("MRData").getJSONObject("RaceTable")
        val races = table.optJSONArray("Races") ?: JSONArray()
        val keys = listOf(
            "FirstPractice" to "Practice 1",
            "SecondPractice" to "Practice 2",
            "ThirdPractice" to "Practice 3",
            "SprintQualifying" to "Sprint qualifying",
            "Sprint" to "Sprint",
            "Qualifying" to "Qualifying",
            "Race" to "Race"
        )
        return (0 until races.length()).map { index ->
            val item = races.getJSONObject(index)
            val circuitObj = item.optJSONObject("Circuit") ?: JSONObject()
            val location = circuitObj.optJSONObject("Location") ?: JSONObject()
            val sessions = keys.mapNotNull { (key, label) ->
                val session = item.optJSONObject(key) ?: return@mapNotNull null
                val sessionDate = session.optString("date").toLocalDateOrNull()
                val instant = session.optString("date").toInstantOrNull(session.optString("time"))
                F1Session(label, sessionDate, instant)
            }
            val raceInstant = item.optString("date").toInstantOrNull(item.optString("time"))
            F1Race(
                round = item.optString("round").toIntOrNull() ?: index + 1,
                name = item.optString("raceName", "Grand Prix"),
                circuit = circuitObj.optString("circuitName", "Circuit TBA"),
                locality = location.optString("locality", ""),
                country = location.optString("country", ""),
                raceDate = item.optString("date").toLocalDateOrNull(),
                raceStart = raceInstant,
                sessions = sessions
            )
        }
    }

    private fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

    private fun String.toInstantOrNull(time: String? = null): Instant? {
        if (isBlank()) return null
        return if (time == null) {
            // Cached values are stored as complete ISO-8601 Instants.
            runCatching { Instant.parse(this) }.getOrNull()
        } else {
            // API schedule values are separate date and time fields.
            if (time.isBlank()) null
            else runCatching { Instant.parse("${this}T$time") }.getOrNull()
        }
    }
}