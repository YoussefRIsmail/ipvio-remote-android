package com.ipvio.remote.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ipvio.remote.data.ThemeMode

private val CinemaMidnight = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF071124),
    primaryContainer = Color(0xFF1D355C),
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF071A10),
    secondaryContainer = Color(0xFF143525),
    onSecondaryContainer = Color(0xFFCFFCE0),
    tertiary = Color(0xFFA78BFA),
    background = Color(0xFF0A0F1E),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF11182D),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A2440),
    onSurfaceVariant = Color(0xFFA3B3CF),
    outline = Color(0xFF283556),
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0A0A)
)

private val AmoledBlack = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF04141F),
    primaryContainer = Color(0xFF132638),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF051F10),
    secondaryContainer = Color(0xFF0D2B1A),
    onSecondaryContainer = Color(0xFFDCFCE7),
    tertiary = Color(0xFFC084FC),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0C0D12),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF181A22),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF272A35),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2A050D)
)

private val EmeraldPulse = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF052010),
    primaryContainer = Color(0xFF143825),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF041B29),
    secondaryContainer = Color(0xFF123045),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF07110E),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0E1D18),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF162C25),
    onSurfaceVariant = Color(0xFF93BDB0),
    outline = Color(0xFF23453A),
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0A0A)
)

private val CleanDaylight = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F295E),
    secondary = Color(0xFF15803D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF0B3B1E),
    tertiary = Color(0xFF7C3AED),
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF8),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
)

fun colorSchemeFor(mode: ThemeMode): ColorScheme = when (mode) {
    ThemeMode.CINEMA_MIDNIGHT -> CinemaMidnight
    ThemeMode.AMOLED_BLACK -> AmoledBlack
    ThemeMode.EMERALD_PULSE -> EmeraldPulse
    ThemeMode.CLEAN_DAYLIGHT -> CleanDaylight
}

@Composable
fun IpvioRemoteTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorSchemeFor(mode),
        typography = AppTypography,
        content = content
    )
}
