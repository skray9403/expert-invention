package com.skray9403.airgridpitlane.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager

/** Central refresh registry. Register each newly added Glance widget once here. */
object WidgetRegistry {
    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        updateRegistered(context, manager, AirQualityCompactWidget())
        updateRegistered(context, manager, AirQualityExpandedWidget())
        updateRegistered(context, manager, NextRaceWidget())
        updateRegistered(context, manager, SeasonCalendarWidget())
    }

    private suspend inline fun <reified T : GlanceAppWidget> updateRegistered(
        context: Context,
        manager: GlanceAppWidgetManager,
        widget: T
    ) {
        manager.getGlanceIds(T::class.java).forEach { id -> widget.update(context, id) }
    }
}