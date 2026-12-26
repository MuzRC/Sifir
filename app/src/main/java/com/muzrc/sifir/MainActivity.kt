package com.muzrc.sifir

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.sifir.i18n.AppLanguage
import com.muzrc.sifir.i18n.getStrings
import com.muzrc.sifir.model.VaultItem
import com.muzrc.sifir.ui.screens.GeneratorScreen
import com.muzrc.sifir.ui.screens.SettingsScreen
import com.muzrc.sifir.ui.screens.VaultScreen
import com.muzrc.sifir.ui.theme.SapphireBg
import com.muzrc.sifir.ui.theme.SapphireBorder
import com.muzrc.sifir.ui.theme.SapphireCyan
import com.muzrc.sifir.ui.theme.SapphireDeep
import com.muzrc.sifir.ui.theme.SapphireElectric
import com.muzrc.sifir.ui.theme.SifirTheme
import com.muzrc.sifir.ui.theme.TextPrimary
import com.muzrc.sifir.ui.theme.TextSecondary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyFlagSecure(true)

        setContent {
            SifirTheme {
                SifirAppRoot(
                    onFlagSecureChanged = { enabled -> applyFlagSecure(enabled) },
                    onCopySensitive = { text -> copySensitiveToClipboard(text) }
                )
            }
        }
    }

    private fun applyFlagSecure(enabled: Boolean) {
        if (enabled) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun copySensitiveToClipboard(secret: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Sifir", secret)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
    }
}

@Composable
private fun SifirAppRoot(
    onFlagSecureChanged: (Boolean) -> Unit,
    onCopySensitive: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var language by remember { mutableStateOf(AppLanguage.BM) }
    var flagSecureEnabled by remember { mutableStateOf(true) }
    val sessionVaultItems = remember { mutableStateListOf<VaultItem>() }

    val strings = remember(language) { getStrings(language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = SapphireBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SapphireBg)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.appName,
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF111C33))
                        .border(1.dp, SapphireBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "CYBER SAPPHIRE",
                        color = SapphireCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        bottomBar = {
            FloatingGlassNavBar(
                selectedTab = selectedTab,
                labels = listOf(strings.tabGenerate, strings.tabVault, strings.tabSettings),
                icons = listOf(Icons.Rounded.Key, Icons.Rounded.Lock, Icons.Rounded.Settings),
                onSelect = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SapphireBg)
        ) {
            when (selectedTab) {
                0 -> GeneratorScreen(
                    strings = strings,
                    onCopyAndSave = { item ->
                        onCopySensitive(item.password)
                        sessionVaultItems.add(0, item)
                        scope.launch {
                            snackbarHostState.showSnackbar(strings.copiedAndSavedMsg)
                        }
                    }
                )

                1 -> VaultScreen(
                    strings = strings,
                    items = sessionVaultItems,
                    onCopyPassword = { secret ->
                        onCopySensitive(secret)
                        scope.launch {
                            snackbarHostState.showSnackbar(strings.copiedOnlyMsg)
                        }
                    },
                    onDeleteItem = { id ->
                        sessionVaultItems.removeAll { it.id == id }
                    }
                )

                2 -> SettingsScreen(
                    strings = strings,
                    language = language,
                    onLanguageChange = { language = it },
                    flagSecureEnabled = flagSecureEnabled,
                    onFlagSecureToggle = { enabled ->
                        flagSecureEnabled = enabled
                        onFlagSecureChanged(enabled)
                    }
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassNavBar(
    selectedTab: Int,
    labels: List<String>,
    icons: List<ImageVector>,
    onSelect: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xEE162544), Color(0xEE0B1325)))
                )
                .border(1.dp, SapphireBorder, RoundedCornerShape(26.dp))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            labels.forEachIndexed { index, label ->
                val active = selectedTab == index
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (active) {
                                Brush.verticalGradient(listOf(SapphireElectric, SapphireDeep))
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable { onSelect(index) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icons[index],
                        contentDescription = label,
                        tint = if (active) Color.White else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    if (active) {
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
