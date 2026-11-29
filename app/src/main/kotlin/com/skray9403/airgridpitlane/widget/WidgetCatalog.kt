package com.skray9403.airgridpitlane.widget

/**
 * Single catalogue of user-facing widgets and the layouts they adapt to.
 * Add new widget definitions here so the app's Widget screen stays in sync.
 * Android still requires a receiver + provider metadata entry for each launcher widget;
 * see README.md for the small registration checklist.
 */
enum class WidgetShapeRecipe {
    SYSTEM_ROUNDED_RECT,
    ROUNDED_TILE,
    PILL,
    CIRCLE,
    OVAL
}

data class WidgetVariant(
    val footprint: String,
    val layout: String,
    val shapes: List<WidgetShapeRecipe>
)

data class WidgetDefinition(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val variants: List<WidgetVariant>
) {
    val variantSummary: String
        get() = variants.joinToString("  •  ") { "${it.footprint}: ${it.layout}" }
}

object WidgetCatalog {
    val definitions: List<WidgetDefinition> = listOf(
        WidgetDefinition(
            id = "aqi_compact",
            title = "AQI · Delhi NCR",
            description = "Delhi, Gurugram and Faridabad in a compact city summary.",
            category = "Air quality",
            variants = listOf(
                WidgetVariant("3 × 2", "Three-row city list", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.CIRCLE, WidgetShapeRecipe.PILL)),
                WidgetVariant("4 × 2", "Three city tiles", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.ROUNDED_TILE, WidgetShapeRecipe.OVAL))
            )
        ),
        WidgetDefinition(
            id = "aqi_expanded",
            title = "AQI · Source comparison",
            description = "Compare each source and pollutant reading for all three cities.",
            category = "Air quality",
            variants = listOf(
                WidgetVariant("4 × 2", "Three-column comparison", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.CIRCLE, WidgetShapeRecipe.PILL)),
                WidgetVariant("4 × 3", "Detailed city rows and source chips", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.ROUNDED_TILE, WidgetShapeRecipe.PILL))
            )
        ),
        WidgetDefinition(
            id = "f1_next_race",
            title = "F1 · Next race",
            description = "Race countdown, circuit location and weekend sessions.",
            category = "Formula 1",
            variants = listOf(
                WidgetVariant("3 × 2", "Compact race summary with oval countdown", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.OVAL, WidgetShapeRecipe.CIRCLE)),
                WidgetVariant("4 × 2", "Split event and countdown layout", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.PILL)),
                WidgetVariant("4 × 3", "Event details with session pills", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.ROUNDED_TILE, WidgetShapeRecipe.PILL))
            )
        ),
        WidgetDefinition(
            id = "f1_season_calendar",
            title = "F1 · Season calendar",
            description = "Upcoming rounds, venues and race-weekend dates.",
            category = "Formula 1",
            variants = listOf(
                WidgetVariant("4 × 2", "Compact two-round agenda", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.CIRCLE, WidgetShapeRecipe.PILL)),
                WidgetVariant("4 × 3", "Three-round agenda", listOf(WidgetShapeRecipe.SYSTEM_ROUNDED_RECT, WidgetShapeRecipe.ROUNDED_TILE, WidgetShapeRecipe.PILL))
            )
        )
    )
}