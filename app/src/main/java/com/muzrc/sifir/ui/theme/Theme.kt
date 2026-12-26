package com.muzrc.sifir.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palet Rasmi Cyber Sapphire (Sleek Liquid Glass)
val SapphireBg = Color(0xFF050814)
val SapphireBgGlow = Color(0xFF0B1733)
val SapphireSurface = Color(0xFF0B1222)
val SapphireCardTop = Color(0xCC121E36)
val SapphireCardBottom = Color(0xCC0A1120)
val SapphireCardSolid = Color(0xFF0E172A)

val SapphireBorder = Color(0x2E38BDF8)
val SapphireBorderBright = Color(0x6638BDF8)
val GlassTopRim = Color(0x3DFFFFFF)

val SapphireElectric = Color(0xFF0284C7)
val SapphireDeep = Color(0xFF1E3A8A)
val SapphireCyan = Color(0xFF38BDF8)

val CharLetterColor = Color(0xFFF8FAFC)
val CharNumberColor = Color(0xFF38BDF8)
val CharSymbolColor = Color(0xFFFBBF24)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val SapphireDanger = Color(0xFFF43F5E)
val SapphireDangerDarkTop = Color(0xFF4C0D1E)
val SapphireDangerDarkBottom = Color(0xFF2B0712)
val SapphireSuccess = Color(0xFF10B981)
val SapphireWarning = Color(0xFFF59E0B)

private val CyberSapphireColorScheme = darkColorScheme(
    primary = SapphireElectric,
    onPrimary = Color.White,
    secondary = SapphireCyan,
    onSecondary = SapphireBg,
    background = SapphireBg,
    onBackground = TextPrimary,
    surface = SapphireSurface,
    onSurface = TextPrimary,
    surfaceVariant = SapphireCardSolid,
    onSurfaceVariant = TextSecondary,
    error = SapphireDanger,
    onError = Color.White,
    outline = SapphireBorder
)

@Composable
fun SifirTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CyberSapphireColorScheme,
        content = content
    )
}
