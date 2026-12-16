package app.birthdaycalendar.widget

import androidx.compose.ui.graphics.Color
import app.birthdaycalendar.settings.WidgetTheme

/**
 * Every colour on the widget comes from one of these, so changing the theme changes everything.
 * The background is a diagonal gradient from [top] to [bottom]. [card] is the see-through tile behind
 * each row, so the gradient shows through it. [today] is the solid tile for today's birthdays; it is
 * also behind a Friend's initials when they have no photo.
 */
class WidgetPalette(
    val top: Color,
    val bottom: Color,
    val card: Color,
    val text: Color,
    val subtext: Color,
    val accent: Color,
    val today: Color,
    val onToday: Color,
)

/** Null for WALLPAPER, which takes the phone's own colours and follows dark mode. */
fun widgetPalette(theme: WidgetTheme): WidgetPalette? = when (theme) {
    WidgetTheme.WALLPAPER -> null
    // Grape dusk with candle gold, the app's own colours.
    WidgetTheme.GRAPE -> WidgetPalette(
        top = Color(0xFF2A0B52), bottom = Color(0xFF6A24B8), card = Color(0x38000000),
        text = Color.White, subtext = Color(0xFFEDE4FF), accent = Color(0xFFFFD166),
        today = Color(0xFFFFD166), onToday = Color(0xFF2A0A4F),
    )
    // Wine to raspberry with champagne.
    WidgetTheme.ROSE -> WidgetPalette(
        top = Color(0xFF5E0B2F), bottom = Color(0xFFB81D52), card = Color(0x38000000),
        text = Color.White, subtext = Color(0xFFFFE6EE), accent = Color(0xFFFFE29A),
        today = Color(0xFFFFE29A), onToday = Color(0xFF5C0A2E),
    )
    // Deep sea to lagoon with aqua.
    WidgetTheme.OCEAN -> WidgetPalette(
        top = Color(0xFF05213F), bottom = Color(0xFF0A5F73), card = Color(0x38000000),
        text = Color.White, subtext = Color(0xFFD6F3FB), accent = Color(0xFF8CF5E8),
        today = Color(0xFF8CF5E8), onToday = Color(0xFF04293A),
    )
    // Pine to leaf with lime.
    WidgetTheme.FOREST -> WidgetPalette(
        top = Color(0xFF05261A), bottom = Color(0xFF17633A), card = Color(0x38000000),
        text = Color.White, subtext = Color(0xFFE0F7E7), accent = Color(0xFFD4F57A),
        today = Color(0xFFD4F57A), onToday = Color(0xFF0B2A12),
    )
    // The light one: cream to apricot, with grape for today.
    WidgetTheme.CANDLE -> WidgetPalette(
        top = Color(0xFFFFF6DA), bottom = Color(0xFFFFC98B), card = Color(0xA6FFFFFF),
        text = Color(0xFF3A1C00), subtext = Color(0xFF6E4416), accent = Color(0xFF9A3209),
        today = Color(0xFF5B2A86), onToday = Color.White,
    )
    // Midnight indigo with gold.
    WidgetTheme.NIGHT -> WidgetPalette(
        top = Color(0xFF0A0A1F), bottom = Color(0xFF272463), card = Color(0x1AFFFFFF),
        text = Color(0xFFF4F1FF), subtext = Color(0xFFC9C3E6), accent = Color(0xFFFFD166),
        today = Color(0xFFFFD166), onToday = Color(0xFF1E1600),
    )
}

val WidgetTheme.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }
