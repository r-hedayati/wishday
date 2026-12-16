package app.birthdaycalendar.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.birthdaycalendar.R

// Grape and candlelight: a party palette that stays calm enough to read every day.
private val Light = lightColorScheme(
    primary = Color(0xFF5B2A86), onPrimary = Color.White,
    primaryContainer = Color(0xFFF1DEFF), onPrimaryContainer = Color(0xFF2A0B47),
    secondary = Color(0xFF6E5A80), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE2F4), onSecondaryContainer = Color(0xFF2E1C3A),
    tertiary = Color(0xFF7A5100), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE08A), onTertiaryContainer = Color(0xFF2B1A00),
    background = Color(0xFFFBF7FF), onBackground = Color(0xFF1E1428),
    surface = Color(0xFFFBF7FF), onSurface = Color(0xFF1E1428),
    surfaceVariant = Color(0xFFEDE2F4), onSurfaceVariant = Color(0xFF4D4357),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF6F0FB),
    surfaceContainer = Color(0xFFF1EAF7), surfaceContainerHigh = Color(0xFFEBE3F2),
    surfaceContainerHighest = Color(0xFFE5DCED),
    outline = Color(0xFF7E7388), outlineVariant = Color(0xFFD0C4DA),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFD9B8FF), onPrimary = Color(0xFF3F1566),
    primaryContainer = Color(0xFF4A2370), onPrimaryContainer = Color(0xFFF1DEFF),
    secondary = Color(0xFFD6C0E3), onSecondary = Color(0xFF3B2A48),
    secondaryContainer = Color(0xFF4A3A57), onSecondaryContainer = Color(0xFFF1E4F8),
    tertiary = Color(0xFFFFC94D), onTertiary = Color(0xFF412D00),
    tertiaryContainer = Color(0xFF5E4200), onTertiaryContainer = Color(0xFFFFE08A),
    background = Color(0xFF150F1C), onBackground = Color(0xFFEBE0F2),
    surface = Color(0xFF150F1C), onSurface = Color(0xFFEBE0F2),
    surfaceVariant = Color(0xFF4A3A57), onSurfaceVariant = Color(0xFFCEC2D8),
    surfaceContainerLowest = Color(0xFF100A16), surfaceContainerLow = Color(0xFF1D1625),
    surfaceContainer = Color(0xFF221A2A), surfaceContainerHigh = Color(0xFF2C2435),
    surfaceContainerHighest = Color(0xFF372E40),
    outline = Color(0xFF978CA1), outlineVariant = Color(0xFF4D4357),
)

private fun bricolage(weight: Int, opticalSize: Float) = Font(
    resId = R.font.bricolage,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.Setting("opsz", opticalSize)),
)

/** Bricolage Grotesque for names, headings and numbers; body text stays in the phone's own font. */
val Bricolage = FontFamily(
    bricolage(400, 24f), bricolage(500, 24f), bricolage(600, 24f), bricolage(700, 24f), bricolage(800, 24f),
)

/** The big countdown numbers: heaviest weight at the largest optical size. */
val BricolageDisplay = FontFamily(bricolage(800, 96f))

private fun TextStyle.display() = copy(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold)

private val Type = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = BricolageDisplay, fontSize = 76.sp, lineHeight = 76.sp),
        displayMedium = displayMedium.copy(fontFamily = BricolageDisplay),
        displaySmall = displaySmall.display(),
        headlineLarge = headlineLarge.display(),
        headlineMedium = headlineMedium.display(),
        headlineSmall = headlineSmall.display(),
        titleLarge = titleLarge.display(),
        titleMedium = titleMedium.copy(fontFamily = Bricolage, fontWeight = FontWeight.Medium),
    )
}

private val Rounded = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun BirthdayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = Type,
        shapes = Rounded,
        content = content,
    )
}
