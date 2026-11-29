package com.skray9403.airgridpitlane.widget

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.background
import androidx.glance.appwidget.cornerRadius
import androidx.glance.unit.ColorProvider

/** Shared Material You-inspired tokens for every widget family. */
internal object WidgetColors {
    val background = androidx.glance.color.ColorProvider(day = Color(0xFFF7F5FC), night = Color(0xFF17181B))
    val surface = androidx.glance.color.ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF24262A))
    val surfaceLow = androidx.glance.color.ColorProvider(day = Color(0xFFF0EDF6), night = Color(0xFF202226))
    val surfaceHigh = androidx.glance.color.ColorProvider(day = Color(0xFFE8E4F0), night = Color(0xFF303238))
    val onSurface = androidx.glance.color.ColorProvider(day = Color(0xFF1B1B20), night = Color(0xFFE7E3EA))
    val muted = androidx.glance.color.ColorProvider(day = Color(0xFF62616A), night = Color(0xFFB8B6C0))
    val accent = androidx.glance.color.ColorProvider(day = Color(0xFF51458A), night = Color(0xFFD0C4FF))
    val accentContainer = androidx.glance.color.ColorProvider(day = Color(0xFFE8E1FF), night = Color(0xFF38304F))
    val outline = androidx.glance.color.ColorProvider(day = Color(0xFFDAD6E2), night = Color(0xFF41434A))

    val good = androidx.glance.color.ColorProvider(day = Color(0xFFD8EBDD), night = Color(0xFF294536))
    val moderate = androidx.glance.color.ColorProvider(day = Color(0xFFFFEAB5), night = Color(0xFF4B3D1A))
    val sensitive = androidx.glance.color.ColorProvider(day = Color(0xFFFFDCC2), night = Color(0xFF533821))
    val unhealthy = androidx.glance.color.ColorProvider(day = Color(0xFFF8D6D8), night = Color(0xFF512C32))
    val veryUnhealthy = androidx.glance.color.ColorProvider(day = Color(0xFFEADCF5), night = Color(0xFF41314F))
    val hazardous = androidx.glance.color.ColorProvider(day = Color(0xFFE9D4C9), night = Color(0xFF4C3025))
}

/**
 * Rectangular widget bounds always inherit the launcher/OEM radius. Shape variation belongs
 * to nested data containers, value badges and actions, not the host-owned widget outline.
 */
internal fun GlanceModifier.systemWidgetSurface(): GlanceModifier {
    val base = background(WidgetColors.background)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        base.cornerRadius(20.dp)
    }
}

internal fun GlanceModifier.roundedTile(radius: Dp = 18.dp): GlanceModifier =
    background(WidgetColors.surfaceLow).cornerRadius(radius)

internal fun GlanceModifier.softTile(radius: Dp = 14.dp): GlanceModifier =
    background(WidgetColors.surfaceHigh).cornerRadius(radius)

internal fun GlanceModifier.pillSurface(color: ColorProvider = WidgetColors.accentContainer): GlanceModifier =
    background(color).cornerRadius(100.dp)

internal fun GlanceModifier.circleSurface(color: ColorProvider = WidgetColors.accentContainer): GlanceModifier =
    background(color).cornerRadius(1000.dp)

internal fun GlanceModifier.ovalSurface(color: ColorProvider = WidgetColors.accentContainer): GlanceModifier =
    background(color).cornerRadius(1000.dp)

internal fun aqiContainer(aqi: Int?): ColorProvider = when {
    aqi == null -> WidgetColors.surfaceHigh
    aqi <= 50 -> WidgetColors.good
    aqi <= 100 -> WidgetColors.moderate
    aqi <= 150 -> WidgetColors.sensitive
    aqi <= 200 -> WidgetColors.unhealthy
    aqi <= 300 -> WidgetColors.veryUnhealthy
    else -> WidgetColors.hazardous
}

internal fun aqiBand(aqi: Int): String = when {
    aqi <= 50 -> "Good"
    aqi <= 100 -> "Moderate"
    aqi <= 150 -> "Sensitive groups"
    aqi <= 200 -> "Unhealthy"
    aqi <= 300 -> "Very unhealthy"
    else -> "Hazardous"
}