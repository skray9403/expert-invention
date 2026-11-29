package com.skray9403.airgridpitlane.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.skray9403.airgridpitlane.data.AirQualityRepository
import com.skray9403.airgridpitlane.data.CityAirReading
import com.skray9403.airgridpitlane.data.F1Race
import com.skray9403.airgridpitlane.data.F1Repository
import com.skray9403.airgridpitlane.data.F1Session
import com.skray9403.airgridpitlane.worker.RefreshWorker
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SmallText = TextStyle(color = WidgetColors.muted, fontSize = 10.sp)

@Composable
private fun RefreshControl() {
    Box(
        modifier = GlanceModifier.size(36.dp).circleSurface().clickable(actionRunCallback<RefreshAction>()),
        contentAlignment = Alignment.Center
    ) {
        Text("↻", style = TextStyle(color = WidgetColors.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun AirQualityHeader(showRegion: Boolean) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = GlanceModifier.size(34.dp).circleSurface(), contentAlignment = Alignment.Center) {
            Text("AQ", style = TextStyle(color = WidgetColors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.width(9.dp))
        Column {
            Text("Air quality", style = TextStyle(color = WidgetColors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            if (showRegion) Text("Delhi NCR", style = SmallText)
        }
        Spacer(GlanceModifier.defaultWeight())
        RefreshControl()
    }
}

class AirQualityCompactWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { AirQualityContent(context, expanded = false) }
    }
}

class AirQualityExpandedWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { AirQualityContent(context, expanded = true) }
    }
}

@Composable
private fun AirQualityContent(context: Context, expanded: Boolean) {
    val size = LocalSize.current
    val wide = size.width >= 285.dp
    val tall = size.height >= 170.dp
    val readings = AirQualityRepository.cached(context)

    Column(
        modifier = GlanceModifier.fillMaxSize().systemWidgetSurface().padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        AirQualityHeader(showRegion = wide)
        Spacer(GlanceModifier.height(7.dp))

        if (readings.isEmpty()) {
            Column(modifier = GlanceModifier.fillMaxWidth().roundedTile(16.dp).padding(12.dp)) {
                Text("Waiting for air-quality data", style = TextStyle(color = WidgetColors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium))
                Text("Open the app to configure sources, then refresh.", style = TextStyle(color = WidgetColors.muted, fontSize = 11.sp))
            }
        } else if (wide) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                readings.take(3).forEach { city ->
                    AqiCityTile(city = city, showSource = expanded && tall, compact = !expanded)
                }
            }
        } else {
            readings.take(3).forEachIndexed { index, city ->
                AqiCityRow(city = city, expanded = expanded)
                if (index < minOf(readings.lastIndex, 2)) {
                    Spacer(GlanceModifier.fillMaxWidth().height(1.dp).background(WidgetColors.outline))
                }
            }
        }

        Spacer(GlanceModifier.height(6.dp))
        if (expanded && tall) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SourceChip("IQAir")
                Spacer(GlanceModifier.width(4.dp))
                SourceChip("Open-Meteo")
                Spacer(GlanceModifier.width(4.dp))
                SourceChip("WAQI")
                Spacer(GlanceModifier.width(4.dp))
                SourceChip("OpenAQ · PM2.5")
            }
        } else {
            val lastUpdate = readings.mapNotNull { it.updatedAt }.maxOrNull()
            Text(
                "US AQI where available  ·  ${lastUpdate?.let(::shortTime) ?: "Source timestamps vary"}",
                style = TextStyle(color = WidgetColors.muted, fontSize = 9.sp)
            )
        }
    }
}

@Composable
private fun AqiCityRow(city: CityAirReading, expanded: Boolean) {
    val value = city.primaryAqi()
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = GlanceModifier.size(9.dp).circleSurface(aqiContainer(value))) {}
        Spacer(GlanceModifier.width(9.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(city.city, style = TextStyle(color = WidgetColors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium))
            val subtitle = if (expanded) city.sourceSummary() else city.primarySourceLabel()
            Text(subtitle, style = TextStyle(color = WidgetColors.muted, fontSize = 9.sp))
        }
        Spacer(GlanceModifier.width(6.dp))
        Box(modifier = GlanceModifier.pillSurface(aqiContainer(value)).padding(horizontal = 12.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(city.primaryValue(), style = TextStyle(color = WidgetColors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun RowScope.AqiCityTile(city: CityAirReading, showSource: Boolean, compact: Boolean) {
    val value = city.primaryAqi()
    Column(
        modifier = GlanceModifier.defaultWeight().roundedTile(16.dp).padding(horizontal = 5.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(city.city, style = TextStyle(color = WidgetColors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Medium))
        Spacer(GlanceModifier.height(5.dp))
        val badgeSize = if (compact) 42.dp else 50.dp
        Box(modifier = GlanceModifier.size(badgeSize).circleSurface(aqiContainer(value)), contentAlignment = Alignment.Center) {
            Text(city.primaryValue(), style = TextStyle(color = WidgetColors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.height(4.dp))
        Text(value?.let(::aqiBand) ?: if (city.openAqPm25 != null) "PM2.5" else "No reading", style = TextStyle(color = WidgetColors.muted, fontSize = 9.sp))
        if (showSource) {
            Spacer(GlanceModifier.height(2.dp))
            Text(city.primarySourceLabel(), style = TextStyle(color = WidgetColors.muted, fontSize = 8.sp))
        }
    }
    Spacer(GlanceModifier.width(5.dp))
}

@Composable
private fun SourceChip(label: String) {
    Box(modifier = GlanceModifier.pillSurface(WidgetColors.surfaceHigh).padding(horizontal = 7.dp, vertical = 5.dp)) {
        Text(label, style = TextStyle(color = WidgetColors.muted, fontSize = 8.sp))
    }
}

private fun CityAirReading.primaryAqi(): Int? = iqAirUsAqi ?: openMeteoUsAqi ?: waqiAqi

private fun CityAirReading.primaryValue(): String = primaryAqi()?.toString()
    ?: openAqPm25?.let { "${"%.0f".format(it)}*" }
    ?: "--"

private fun CityAirReading.primarySourceLabel(): String = when {
    iqAirUsAqi != null -> "IQAir · US AQI"
    openMeteoUsAqi != null -> "Open-Meteo · US AQI"
    waqiAqi != null -> "WAQI · AQI"
    openAqPm25 != null -> "OpenAQ · PM2.5 µg/m³"
    else -> "No source reading"
}

private fun CityAirReading.sourceSummary(): String = buildList {
    iqAirUsAqi?.let { add("IQAir US $it") }
    openMeteoUsAqi?.let { add("Open-Meteo US $it") }
    waqiAqi?.let { add("WAQI $it") }
    openAqPm25?.let { add("OpenAQ PM2.5 ${"%.1f".format(it)} µg/m³") }
}.joinToString("  ·  ").ifBlank { "No provider reading" }

class NextRaceWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { NextRaceContent(context) }
    }
}

@Composable
private fun NextRaceContent(context: Context) {
    val size = LocalSize.current
    val compact = size.width < 245.dp || size.height < 125.dp
    val wide = size.width >= 285.dp
    val tall = size.height >= 165.dp
    val race = F1Repository.next(context)

    Column(
        modifier = GlanceModifier.fillMaxSize().systemWidgetSurface().padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = GlanceModifier.size(30.dp).circleSurface(), contentAlignment = Alignment.Center) {
                Text("F1", style = TextStyle(color = WidgetColors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(GlanceModifier.width(8.dp))
            Column {
                Text("Next race", style = TextStyle(color = WidgetColors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                if (wide) Text("Formula 1 · ${java.time.Year.now().value}", style = SmallText)
            }
            Spacer(GlanceModifier.defaultWeight())
            RefreshControl()
        }
        Spacer(GlanceModifier.height(7.dp))

        if (race == null) {
            Text("Race schedule unavailable", style = TextStyle(color = WidgetColors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium))
            Text("Refresh the calendar when online.", style = SmallText)
        } else if (compact) {
            CompactRaceLayout(race)
        } else {
            ExpandedRaceLayout(race, showSessions = wide && tall)
        }
    }
}

@Composable
private fun CompactRaceLayout(race: F1Race) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(race.name, style = TextStyle(color = WidgetColors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            Text("${race.locality} · ${F1Repository.dateRange(race)}", style = SmallText)
            Text(race.circuit, style = TextStyle(color = WidgetColors.muted, fontSize = 9.sp))
        }
        Spacer(GlanceModifier.width(7.dp))
        val countdown = race.raceStart?.let(F1Repository::countdown) ?: "TBA"
        Box(modifier = GlanceModifier.width(78.dp).height(52.dp).ovalSurface(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                Text(countdown, style = TextStyle(color = WidgetColors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                Text("to lights out", style = TextStyle(color = WidgetColors.muted, fontSize = 8.sp))
            }
        }
    }
}

@Composable
private fun ExpandedRaceLayout(race: F1Race, showSessions: Boolean) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(race.name, style = TextStyle(color = WidgetColors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold))
            Text("${race.locality} · ${race.country}", style = TextStyle(color = WidgetColors.muted, fontSize = 11.sp))
            Text(F1Repository.dateRange(race), style = TextStyle(color = WidgetColors.muted, fontSize = 10.sp))
            Text(race.circuit, style = TextStyle(color = WidgetColors.muted, fontSize = 9.sp))
        }
        Spacer(GlanceModifier.width(8.dp))
        val countdown = race.raceStart?.let(F1Repository::countdown) ?: "Date TBA"
        Box(modifier = GlanceModifier.width(112.dp).height(62.dp).ovalSurface(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                Text(countdown, style = TextStyle(color = WidgetColors.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold))
                Text("TO LIGHTS OUT", style = TextStyle(color = WidgetColors.muted, fontSize = 8.sp, fontWeight = FontWeight.Medium))
            }
        }
    }
    if (showSessions && race.sessions.isNotEmpty()) {
        Spacer(GlanceModifier.height(9.dp))
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            race.sessions.take(4).forEach { session -> SessionPill(session) }
        }
    }
}

@Composable
private fun RowScope.SessionPill(session: F1Session) {
    val time = session.instant?.atZone(ZoneId.systemDefault())
        ?.format(DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault())) ?: "TBA"
    Column(
        modifier = GlanceModifier.defaultWeight().softTile(13.dp).padding(horizontal = 5.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(session.name.shortName(), style = TextStyle(color = WidgetColors.onSurface, fontSize = 9.sp, fontWeight = FontWeight.Medium))
        Text(time, style = TextStyle(color = WidgetColors.muted, fontSize = 8.sp))
    }
    Spacer(GlanceModifier.width(4.dp))
}

private fun String.shortName(): String = when {
    contains("Practice 1", true) -> "FP1"
    contains("Practice 2", true) -> "FP2"
    contains("Practice 3", true) -> "FP3"
    contains("Sprint qualifying", true) -> "Sprint Q"
    contains("Qualifying", true) -> "Quali"
    contains("Sprint", true) -> "Sprint"
    contains("Race", true) -> "Race"
    else -> take(8)
}

class SeasonCalendarWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { SeasonCalendarContent(context) }
    }
}

@Composable
private fun SeasonCalendarContent(context: Context) {
    val size = LocalSize.current
    val wide = size.width >= 285.dp
    val tall = size.height >= 165.dp
    val races = F1Repository.upcoming(context, if (tall && wide) 3 else 2)

    Column(
        modifier = GlanceModifier.fillMaxSize().systemWidgetSurface().padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = GlanceModifier.size(30.dp).circleSurface(), contentAlignment = Alignment.Center) {
                Text("F1", style = TextStyle(color = WidgetColors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(GlanceModifier.width(8.dp))
            Column {
                Text("Season calendar", style = TextStyle(color = WidgetColors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                Text("${java.time.Year.now().value} · upcoming rounds", style = SmallText)
            }
            Spacer(GlanceModifier.defaultWeight())
            RefreshControl()
        }
        Spacer(GlanceModifier.height(7.dp))

        if (races.isEmpty()) {
            Text("No upcoming rounds cached.", style = TextStyle(color = WidgetColors.muted, fontSize = 12.sp))
        } else {
            races.forEachIndexed { index, race ->
                RaceAgendaRow(race = race, wide = wide)
                if (index < races.lastIndex) Spacer(GlanceModifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun RaceAgendaRow(race: F1Race, wide: Boolean) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().roundedTile(15.dp).padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val badgeModifier = if (wide) {
            GlanceModifier.width(42.dp).height(34.dp).pillSurface()
        } else {
            GlanceModifier.size(36.dp).circleSurface()
        }
        Box(modifier = badgeModifier, contentAlignment = Alignment.Center) {
            Text(race.round.toString().padStart(2, '0'), style = TextStyle(color = WidgetColors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(race.name, style = TextStyle(color = WidgetColors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium))
            Text("${race.locality} · ${race.country}", style = TextStyle(color = WidgetColors.muted, fontSize = 9.sp))
            if (!wide) Text(F1Repository.dateRange(race), style = TextStyle(color = WidgetColors.muted, fontSize = 9.sp))
        }
        if (wide) {
            Spacer(GlanceModifier.width(5.dp))
            Box(modifier = GlanceModifier.pillSurface().padding(horizontal = 9.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text(F1Repository.dateRange(race), style = TextStyle(color = WidgetColors.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Medium))
            }
        }
    }
}

abstract class RefreshingWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RefreshWorker.schedule(context)
        RefreshWorker.enqueue(context)
    }
}

class AirQualityCompactWidgetReceiver : RefreshingWidgetReceiver() { override val glanceAppWidget = AirQualityCompactWidget() }
class AirQualityExpandedWidgetReceiver : RefreshingWidgetReceiver() { override val glanceAppWidget = AirQualityExpandedWidget() }
class NextRaceWidgetReceiver : RefreshingWidgetReceiver() { override val glanceAppWidget = NextRaceWidget() }
class SeasonCalendarWidgetReceiver : RefreshingWidgetReceiver() { override val glanceAppWidget = SeasonCalendarWidget() }

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<RefreshWorker>().build())
    }
}

private fun shortTime(raw: String): String = runCatching {
    java.time.Instant.parse(raw).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
}.getOrDefault(raw.take(16))