package com.muzrc.sifir.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.sifir.BuildConfig
import com.muzrc.sifir.i18n.AppLanguage
import com.muzrc.sifir.i18n.SifirStrings
import com.muzrc.sifir.ui.components.FrostedGlassCard
import com.muzrc.sifir.ui.components.GlossyToggleButton
import com.muzrc.sifir.ui.theme.SapphireCyan
import com.muzrc.sifir.ui.theme.SapphireElectric
import com.muzrc.sifir.ui.theme.SapphireSuccess
import com.muzrc.sifir.ui.theme.TextPrimary
import com.muzrc.sifir.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    strings: SifirStrings,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    flagSecureEnabled: Boolean,
    onFlagSecureToggle: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        FrostedGlassCard {
            Text(
                text = strings.settingsSecurityTitle,
                color = SapphireCyan,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsScreenShield,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.settingsScreenShieldDesc,
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
                Switch(
                    checked = flagSecureEnabled,
                    onCheckedChange = onFlagSecureToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SapphireElectric
                    )
                )
            }
        }

        FrostedGlassCard {
            Text(
                text = strings.settingsLanguage,
                color = SapphireCyan,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlossyToggleButton(
                    label = "Bahasa Melayu",
                    checked = language == AppLanguage.BM,
                    onToggle = { onLanguageChange(AppLanguage.BM) },
                    modifier = Modifier.weight(1f)
                )
                GlossyToggleButton(
                    label = "English",
                    checked = language == AppLanguage.EN,
                    onToggle = { onLanguageChange(AppLanguage.EN) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        FrostedGlassCard {
            Text(
                text = strings.settingsRoadmapTitle,
                color = SapphireCyan,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.settingsRoadmapDesc,
                color = TextSecondary,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.settingsPrivacyBadge,
                color = SapphireSuccess,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sifir v${BuildConfig.VERSION_NAME} • Musa Bin Sarudin (MuzRC)",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}
