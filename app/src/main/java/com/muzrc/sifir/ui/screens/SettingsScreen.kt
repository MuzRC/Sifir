package com.muzrc.sifir.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.sifir.BuildConfig
import com.muzrc.sifir.i18n.AppLanguage
import com.muzrc.sifir.i18n.SifirStrings
import com.muzrc.sifir.ui.components.FrostedGlassCard
import com.muzrc.sifir.ui.components.GlossyDropdownBox
import com.muzrc.sifir.ui.components.GlossyPrimaryButton
import com.muzrc.sifir.ui.components.GlossySecondaryButton
import com.muzrc.sifir.ui.theme.SapphireBorder
import com.muzrc.sifir.ui.theme.SapphireCyan
import com.muzrc.sifir.ui.theme.SapphireDanger
import com.muzrc.sifir.ui.theme.SapphireElectric
import com.muzrc.sifir.ui.theme.SapphireSuccess
import com.muzrc.sifir.ui.theme.SapphireSurface
import com.muzrc.sifir.ui.theme.SapphireWarning
import com.muzrc.sifir.ui.theme.TextPrimary
import com.muzrc.sifir.ui.theme.TextSecondary
import com.muzrc.sifir.updater.DownloadPhase
import com.muzrc.sifir.updater.DownloadState
import com.muzrc.sifir.updater.ReleaseInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    strings: SifirStrings,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    flagSecureEnabled: Boolean,
    onFlagSecureToggle: (Boolean) -> Unit,
    biometricEnabled: Boolean,
    biometricFastMode: Boolean,
    onBiometricToggle: (Boolean) -> Unit,
    onBiometricModeSelect: (Boolean) -> Unit,
    autoLockSeconds: Int,
    onAutoLockChange: (Int) -> Unit,
    clipboardClearSeconds: Int,
    onClipboardClearChange: (Int) -> Unit,
    onRequestExportVault: (String) -> Unit,
    onRequestImportVault: () -> Unit,
    // Auto-Backup SAF (Fasa 7)
    autoBackupEnabled: Boolean,
    autoBackupFolderName: String?,
    autoBackupRetention: Int,
    autoBackupLastMillis: Long,
    autoBackupError: String?,
    onStartEnableAutoBackup: (String) -> Unit,
    onDisableAutoBackup: () -> Unit,
    onAutoBackupRetentionChange: (Int) -> Unit,
    onChangeAutoBackupFolder: () -> Unit,
    onChangeMasterPin: (String, String) -> Boolean,
    onLockNow: () -> Unit,
    onWipeAllData: () -> Unit,
    // In-App Updater (Peraturan 8)
    isCheckingUpdate: Boolean,
    availableRelease: ReleaseInfo?,
    updateStatusMessage: String?,
    downloadState: DownloadState,
    savedApkName: String?,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallSavedApk: () -> Unit
) {
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showAutoBackupSetupDialog by remember { mutableStateOf(false) }

    val backupDateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Kad Kemas Kini Aplikasi Manual (Kedudukan Utama - Peraturan 8)
        FrostedGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.updaterCardTitle,
                    color = SapphireCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!updateStatusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = updateStatusMessage,
                    color = if (availableRelease != null) SapphireSuccess else TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (availableRelease != null && availableRelease.releaseNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = availableRelease.releaseNotes,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            if (downloadState.phase == DownloadPhase.DOWNLOADING) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${strings.updaterDownloadingPrefix} v${downloadState.targetVersion}... ${downloadState.progressPercent}%",
                    color = SapphireCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = SapphireElectric,
                    trackColor = Color(0xFF17233B)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.updaterScreenOffNote,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            } else if (downloadState.phase == DownloadPhase.FAILED && !downloadState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = downloadState.errorMessage,
                    color = SapphireDanger,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            GlossyPrimaryButton(
                text = if (isCheckingUpdate) strings.updaterChecking else strings.updaterCheckBtn,
                icon = Icons.Rounded.Refresh,
                height = 46.dp,
                onClick = { if (!isCheckingUpdate) onCheckUpdate() },
                modifier = Modifier.fillMaxWidth()
            )

            if (availableRelease != null && downloadState.phase != DownloadPhase.DOWNLOADING) {
                Spacer(modifier = Modifier.height(8.dp))
                GlossyPrimaryButton(
                    text = "${strings.updaterDownloadBtn} v${availableRelease.latestVersion}",
                    icon = Icons.Rounded.Download,
                    height = 46.dp,
                    onClick = { onDownloadUpdate(availableRelease) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (savedApkName != null && downloadState.phase != DownloadPhase.DOWNLOADING) {
                Spacer(modifier = Modifier.height(8.dp))
                GlossySecondaryButton(
                    text = strings.updaterInstallSavedBtn,
                    icon = Icons.Rounded.SystemUpdate,
                    height = 44.dp,
                    onClick = onInstallSavedApk,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. Keselamatan & Biometrik (Susunan 1 Baris Kemas)
        FrostedGlassCard {
            Text(
                text = strings.settingsSecurityTitle,
                color = SapphireCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            SettingSwitchRow(
                title = strings.settingsBiometricLabel,
                subtitle = strings.settingsBiometricDesc,
                checked = biometricEnabled,
                onCheckedChange = onBiometricToggle
            )

            if (biometricEnabled) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SapphireBorder)
                val bioOptions = listOf(
                    false to strings.settingsBioModeStrong,
                    true to strings.settingsBioModeFast
                )
                SettingDropdownRow(
                    title = strings.settingsBioModeTitle,
                    selectedLabel = if (biometricFastMode) strings.settingsBioModeFast else strings.settingsBioModeStrong,
                    options = bioOptions,
                    selectedValue = biometricFastMode,
                    onSelect = onBiometricModeSelect
                )
                if (biometricFastMode) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = strings.settingsBioModeFastNote,
                        color = SapphireWarning,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SapphireBorder)

            val autoLockOptions = listOf(
                0 to strings.autoLockImmediate,
                60 to strings.autoLock1Min,
                180 to strings.autoLock3Min
            )
            val autoLockLabel = autoLockOptions.firstOrNull { it.first == autoLockSeconds }?.second
                ?: strings.autoLock1Min
            SettingDropdownRow(
                title = strings.settingsAutoLockTitle,
                selectedLabel = autoLockLabel,
                options = autoLockOptions,
                selectedValue = autoLockSeconds,
                onSelect = onAutoLockChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SapphireBorder)

            val clipOptions = listOf(
                30 to strings.clipTimer30s,
                60 to strings.clipTimer60s,
                0 to strings.clipTimerOff
            )
            val clipLabel = clipOptions.firstOrNull { it.first == clipboardClearSeconds }?.second
                ?: strings.clipTimer30s
            SettingDropdownRow(
                title = strings.settingsClipTimerTitle,
                selectedLabel = clipLabel,
                options = clipOptions,
                selectedValue = clipboardClearSeconds,
                onSelect = onClipboardClearChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SapphireBorder)

            SettingSwitchRow(
                title = strings.settingsScreenShield,
                subtitle = strings.settingsScreenShieldDesc,
                checked = flagSecureEnabled,
                onCheckedChange = onFlagSecureToggle
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlossySecondaryButton(
                    text = strings.settingsChangeMasterBtn,
                    icon = Icons.Rounded.Key,
                    height = 46.dp,
                    onClick = { showChangePinDialog = true },
                    modifier = Modifier.weight(1f)
                )
                GlossyPrimaryButton(
                    text = strings.settingsLockNowBtn,
                    icon = Icons.Rounded.Lock,
                    height = 46.dp,
                    onClick = onLockNow,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Umum, Sandaran Manual & Auto-Backup SAF (Fasa 7)
        FrostedGlassCard {
            val langOptions = listOf(
                AppLanguage.BM to "Melayu",
                AppLanguage.EN to "English"
            )
            SettingDropdownRow(
                title = strings.settingsLanguage,
                selectedLabel = if (language == AppLanguage.BM) "Melayu" else "English",
                options = langOptions,
                selectedValue = language,
                onSelect = onLanguageChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = SapphireBorder)

            Text(
                text = strings.settingsBackupTitle,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = strings.settingsBackupDesc,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlossyPrimaryButton(
                    text = strings.btnExportVault,
                    icon = Icons.Rounded.Upload,
                    height = 46.dp,
                    onClick = { showExportDialog = true },
                    modifier = Modifier.weight(1f)
                )
                GlossySecondaryButton(
                    text = strings.btnImportVault,
                    icon = Icons.Rounded.Download,
                    height = 46.dp,
                    onClick = onRequestImportVault,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = SapphireBorder)

            // Auto-Backup SAF (Suis + Pilihan 1-Baris)
            SettingSwitchRow(
                title = strings.autoBackupTitle,
                subtitle = strings.autoBackupDesc,
                checked = autoBackupEnabled,
                onCheckedChange = { enable ->
                    if (enable) {
                        showAutoBackupSetupDialog = true
                    } else {
                        onDisableAutoBackup()
                    }
                }
            )

            if (autoBackupEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                val retentionOptions = listOf(
                    1 to strings.autoBackupKeep1,
                    3 to strings.autoBackupKeep3,
                    5 to strings.autoBackupKeep5
                )
                val retentionLabel = retentionOptions.firstOrNull { it.first == autoBackupRetention }?.second
                    ?: strings.autoBackupKeep3
                SettingDropdownRow(
                    title = strings.autoBackupRetentionTitle,
                    selectedLabel = retentionLabel,
                    options = retentionOptions,
                    selectedValue = autoBackupRetention,
                    onSelect = onAutoBackupRetentionChange
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = SapphireBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.autoBackupFolderTitle,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = autoBackupFolderName ?: "Folder SAF",
                            color = SapphireCyan,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    GlossySecondaryButton(
                        text = strings.autoBackupChangeFolderBtn,
                        icon = Icons.Rounded.FolderOpen,
                        height = 38.dp,
                        fontSize = 13.sp,
                        onClick = onChangeAutoBackupFolder,
                        modifier = Modifier.width(104.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                val lastStr = if (autoBackupLastMillis > 0L) {
                    backupDateFmt.format(Date(autoBackupLastMillis))
                } else {
                    strings.autoBackupNever
                }
                Text(
                    text = "${strings.autoBackupLastPrefix} $lastStr",
                    color = SapphireSuccess,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                if (!autoBackupError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${strings.autoBackupFailedPrefix} $autoBackupError",
                        color = SapphireDanger,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 4. Zon Kecemasan
        FrostedGlassCard(borderColor = Color(0x44F43F5E)) {
            Text(
                text = strings.settingsDangerZone,
                color = SapphireDanger,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlossyPrimaryButton(
                text = strings.settingsWipeAllBtn,
                icon = Icons.Rounded.Delete,
                height = 46.dp,
                isDanger = true,
                onClick = { showWipeDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 5. Tentang Sifir
        FrostedGlassCard {
            Text(
                text = strings.settingsRoadmapTitle,
                color = SapphireCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.settingsRoadmapDesc,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.settingsPrivacyBadge,
                color = SapphireSuccess,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Sifir v${BuildConfig.VERSION_NAME} • Musa Bin Sarudin (MuzRC)",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    // Dialog Persediaan Kata Laluan Auto-Backup SAF
    if (showAutoBackupSetupDialog) {
        var backupPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAutoBackupSetupDialog = false },
            containerColor = SapphireSurface,
            title = { Text(strings.autoBackupSetupTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.autoBackupSetupDesc, color = TextSecondary, fontSize = 13.sp)
                    OutlinedTextField(
                        value = backupPass,
                        onValueChange = { backupPass = it; error = null },
                        label = { Text(strings.exportPasswordLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; error = null },
                        label = { Text(strings.confirmMasterPinLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(text = error ?: "", color = SapphireDanger, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        backupPass.length < 6 -> error = strings.errMinLength
                        backupPass != confirmPass -> error = strings.errMismatch
                        else -> {
                            showAutoBackupSetupDialog = false
                            onStartEnableAutoBackup(backupPass)
                        }
                    }
                }) {
                    Text(strings.autoBackupContinueBtn, color = SapphireCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAutoBackupSetupDialog = false }) {
                    Text(strings.btnCancel, color = TextSecondary)
                }
            }
        )
    }

    if (showExportDialog) {
        var backupPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = SapphireSurface,
            title = { Text(strings.exportDialogTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.exportDialogDesc, color = TextSecondary, fontSize = 13.sp)
                    OutlinedTextField(
                        value = backupPass,
                        onValueChange = { backupPass = it; error = null },
                        label = { Text(strings.exportPasswordLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; error = null },
                        label = { Text(strings.confirmMasterPinLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(text = error ?: "", color = SapphireDanger, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        backupPass.length < 6 -> error = strings.errMinLength
                        backupPass != confirmPass -> error = strings.errMismatch
                        else -> {
                            showExportDialog = false
                            onRequestExportVault(backupPass)
                        }
                    }
                }) {
                    Text(strings.btnExportVault, color = SapphireCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(strings.btnCancel, color = TextSecondary)
                }
            }
        )
    }

    if (showChangePinDialog) {
        var currentPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            containerColor = SapphireSurface,
            title = { Text(strings.settingsChangeMasterBtn, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it; error = null },
                        label = { Text(strings.currentMasterLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it; error = null },
                        label = { Text(strings.newMasterLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it; error = null },
                        label = { Text(strings.confirmMasterPinLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(text = error ?: "", color = SapphireDanger, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        newPin.length < 6 -> error = strings.errMinLength
                        newPin != confirmPin -> error = strings.errMismatch
                        else -> {
                            val ok = onChangeMasterPin(currentPin, newPin)
                            if (ok) {
                                showChangePinDialog = false
                            } else {
                                error = strings.errWrongMaster
                            }
                        }
                    }
                }) {
                    Text(strings.btnSave, color = SapphireCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) {
                    Text(strings.btnCancel, color = TextSecondary)
                }
            }
        )
    }

    if (showWipeDialog) {
        var confirmWord by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            containerColor = SapphireSurface,
            title = { Text(strings.settingsWipeConfirmTitle, color = SapphireDanger, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.settingsWipeConfirmBody, color = TextSecondary)
                    OutlinedTextField(
                        value = confirmWord,
                        onValueChange = { confirmWord = it },
                        placeholder = { Text(strings.settingsWipeKeyword) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = confirmWord.trim().equals(strings.settingsWipeKeyword, ignoreCase = true),
                    onClick = {
                        showWipeDialog = false
                        onWipeAllData()
                    }
                ) {
                    Text(strings.btnDelete, color = SapphireDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) {
                    Text(strings.btnCancel, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SapphireElectric,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color(0xFF17233B)
            )
        )
    }
}

@Composable
private fun <T> SettingDropdownRow(
    title: String,
    selectedLabel: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        GlossyDropdownBox(
            selectedLabel = selectedLabel,
            options = options,
            selectedValue = selectedValue,
            onSelect = onSelect
        )
    }
}
