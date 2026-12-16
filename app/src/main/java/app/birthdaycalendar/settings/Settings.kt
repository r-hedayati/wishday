package app.birthdaycalendar.settings

import java.time.Instant
import java.time.LocalTime

data class Settings(
    val defaultReminderTime: LocalTime = LocalTime.of(9, 0),
    val syncSchedule: SyncSchedule = SyncSchedule.MONTHLY,
    /** When the last Facebook Sync was applied; null if never done in this app. */
    val lastFacebookSync: Instant? = null,
    val widgetTheme: WidgetTheme = WidgetTheme.WALLPAPER,
    /** How dates are shown. Birthdays themselves are always Gregorian (docs/adr/0002). */
    val calendar: CalendarSystem = CalendarSystem.GREGORIAN,
)

/** How often a Facebook Sync falls due. See GLOSSARY.md. */
enum class SyncSchedule { OFF, MONTHLY, EVERY_3_MONTHS }

/** Colours of the home-screen widget. WALLPAPER follows the phone's own colours and dark mode. */
enum class WidgetTheme { WALLPAPER, GRAPE, ROSE, OCEAN, FOREST, CANDLE, NIGHT }

enum class CalendarSystem { GREGORIAN, SHAMSI }
