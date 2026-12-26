package com.muzrc.sifir.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palet Rasmi Cyber Sapphire
val SapphireBg = Color(0xFF060B18)
val SapphireSurface = Color(0xFF0C1528)
val SapphireCard = Color(0xCC111C33)
val SapphireCardSolid = Color(0xFF111C33)
val SapphireBorder = Color(0x5538BDF8)
val SapphireBorderBright = Color(0x9938BDF8)

val SapphireElectric = Color(0xFF0EA5E9)
val SapphireDeep = Color(0xFF1D4ED8)
val SapphireCyan = Color(0xFF38BDF8)

val CharLetterColor = Color(0xFFF8FAFC)
val CharNumberColor = Color(0xFF38BDF8)
val CharSymbolColor = Color(0xFFFBBF24)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val SapphireDanger = Color(0xFFF43F5E)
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
