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

private val MidnightAurora = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF041524),
    primaryContainer = Color(0xFF132F52),
    onPrimaryContainer = Color(0xFFD8F0FF),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF052010),
    secondaryContainer = Color(0xFF113526),
    onSecondaryContainer = Color(0xFFCFFCE0),
    tertiary = Color(0xFFA78BFA),
    background = Color(0xFF060A14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0E1528),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF17213B),
    onSurfaceVariant = Color(0xFF9FB2CE),
    outline = Color(0xFF263556),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2A050D)
)

private val AmoledObsidian = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF041226),
    primaryContainer = Color(0xFF11223A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022016),
    secondaryContainer = Color(0xFF0A2A20),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFC084FC),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0B0C11),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF151822),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF242836),
    error = Color(0xFFFB7185),
    onError = Color(0xFF2A050D)
)

private val EmeraldSignal = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF041F10),
    primaryContainer = Color(0xFF123624),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF031A29),
    secondaryContainer = Color(0xFF0F2E44),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF050F0C),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0C1C17),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF142B24),
    onSurfaceVariant = Color(0xFF90BBB0),
    outline = Color(0xFF204438),
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0A0A)
)

private val SunlitSlate = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF16A34A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFF7C3AED),
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val PulseTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp)
)

fun colorSchemeFor(mode: ThemeMode): ColorScheme = when (mode) {
    ThemeMode.MIDNIGHT_AURORA -> MidnightAurora
    ThemeMode.AMOLED_OBSIDIAN -> AmoledObsidian
    ThemeMode.EMERALD_SIGNAL -> EmeraldSignal
    ThemeMode.SUNLIT_SLATE -> SunlitSlate
}

@Composable
fun IpvioPulseTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorSchemeFor(mode),
        typography = PulseTypography,
        content = content
    )
}
