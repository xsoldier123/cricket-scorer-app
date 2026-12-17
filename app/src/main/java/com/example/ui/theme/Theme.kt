package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val PitchDeep = Color(0xFF0B1F18)
val PitchCard = Color(0xFF132E24)
val PitchBoardTop = Color(0xFF1B4A37)
val PitchBoardBottom = Color(0xFF081A13)
val CreamText = Color(0xFFF3F7F4)
val SageMuted = Color(0xFF9BB8AA)
val LineDark = Color(0x1AFFFFFF)

val PavilionBg = Color(0xFFEEF3EF)
val PavilionCard = Color(0xFFFFFFFF)
val ForestText = Color(0xFF10281F)
val ForestMuted = Color(0xFF5A7166)
val LineLight = Color(0x1F10281F)

val CricketBallRed = Color(0xFFC9342B)
val BrassGold = Color(0xFFF5C451)
val BrassGoldDark = Color(0xFF8A5A00)
val DangerLight = Color(0xFFFF9D94)
val DangerDark = Color(0xFFB3261E)
val WidePurple = Color(0xFF7446D6)
val NoBallOrange = Color(0xFFF58220)
val NoBallText = Color(0xFF1C1206)

data class CricketColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val ball: Color,
    val brass: Color,
    val brassPadAccent: Color,
    val danger: Color,
    val widePurple: Color,
    val noBallOrange: Color,
    val noBallText: Color,
    val boardTop: Color,
    val boardBottom: Color,
    val boardText: Color,
    val boardScore: Color
)

private val DarkCricketColors = CricketColors(
    isDark = true,
    background = PitchDeep,
    card = PitchCard,
    line = LineDark,
    text = CreamText,
    muted = SageMuted,
    ball = CricketBallRed,
    brass = BrassGold,
    brassPadAccent = BrassGold,
    danger = DangerLight,
    widePurple = WidePurple,
    noBallOrange = NoBallOrange,
    noBallText = NoBallText,
    boardTop = PitchBoardTop,
    boardBottom = PitchBoardBottom,
    boardText = CreamText,
    boardScore = BrassGold
)

private val LightCricketColors = CricketColors(
    isDark = false,
    background = PavilionBg,
    card = PavilionCard,
    line = LineLight,
    text = ForestText,
    muted = ForestMuted,
    ball = CricketBallRed,
    brass = BrassGold,
    brassPadAccent = BrassGoldDark,
    danger = DangerDark,
    widePurple = WidePurple,
    noBallOrange = NoBallOrange,
    noBallText = NoBallText,
    boardTop = PitchBoardTop,
    boardBottom = PitchBoardBottom,
    boardText = CreamText,
    boardScore = BrassGold
)

val LocalCricketColors = staticCompositionLocalOf { DarkCricketColors }

private val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = CricketBallRed,
    onPrimary = Color.White,
    secondary = BrassGold,
    onSecondary = ForestText,
    background = PitchDeep,
    onBackground = CreamText,
    surface = PitchCard,
    onSurface = CreamText,
    surfaceVariant = PitchCard,
    onSurfaceVariant = SageMuted,
    outline = LineDark,
    error = DangerLight,
    onError = PitchDeep
)

private val LightColorScheme: ColorScheme = lightColorScheme(
    primary = CricketBallRed,
    onPrimary = Color.White,
    secondary = BrassGoldDark,
    onSecondary = Color.White,
    background = PavilionBg,
    onBackground = ForestText,
    surface = PavilionCard,
    onSurface = ForestText,
    surfaceVariant = PavilionCard,
    onSurfaceVariant = ForestMuted,
    outline = LineLight,
    error = DangerDark,
    onError = Color.White
)

val RobotoCondensedFontFamily = FontFamily(
    Font(R.font.roboto_condensed, FontWeight.Normal),
    Font(R.font.roboto_condensed, FontWeight.Medium),
    Font(R.font.roboto_condensed, FontWeight.Bold),
    Font(R.font.roboto_condensed, FontWeight.ExtraBold)
)

val CricketTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 64.sp,
        lineHeight = 68.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = RobotoCondensedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    )
)

val CricketShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun CricketScorerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val cricketColors = if (darkTheme) DarkCricketColors else LightCricketColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalCricketColors provides cricketColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CricketTypography,
            shapes = CricketShapes,
            content = content
        )
    }
}
