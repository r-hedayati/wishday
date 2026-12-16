package app.birthdaycalendar.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import app.birthdaycalendar.settings.WidgetTheme
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every widget colour theme must keep its text readable (WCAG AA: 4.5:1 for normal text). */
class WidgetPalettesTest {

    @Test
    fun `every fixed theme keeps all widget text readable across its gradient`() {
        WidgetTheme.entries.mapNotNull { theme -> widgetPalette(theme)?.let { theme to it } }.forEach { (theme, p) ->
            // Rows sit anywhere on the gradient, so check both ends.
            listOf("top" to p.top, "bottom" to p.bottom).forEach { (end, background) ->
                val row = p.card.compositeOver(background)
                check(theme, "title on $end background", p.accent, background)
                check(theme, "date on $end background", p.subtext, background)
                check(theme, "name on $end row", p.text, row)
                check(theme, "details on $end row", p.subtext, row)
                check(theme, "countdown on $end row", p.accent, row)
            }
            check(theme, "today's text and initials", p.onToday, p.today)
        }
    }

    private fun check(theme: WidgetTheme, what: String, fg: Color, bg: Color) {
        val ratio = contrast(fg, bg)
        assertTrue("$theme: $what contrast is ${"%.2f".format(ratio)}, needs 4.5", ratio >= 4.5)
    }

    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun ch(v: Float) = if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }
}
