package com.muzrc.sifir

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.muzrc.sifir.crypto.BiometricAuthHelper
import com.muzrc.sifir.crypto.VaultBackupManager
import com.muzrc.sifir.crypto.VaultCrypto
import com.muzrc.sifir.data.AutoBackupManager
import com.muzrc.sifir.data.AutoBackupOutcome
import com.muzrc.sifir.data.UnlockResult
import com.muzrc.sifir.data.VaultSessionManager
import com.muzrc.sifir.i18n.SifirStrings
import com.muzrc.sifir.i18n.getStrings
import com.muzrc.sifir.model.VaultItem
import com.muzrc.sifir.security.AutoLockManager
import com.muzrc.sifir.security.ClipboardSecurityManager
import com.muzrc.sifir.ui.components.GlossyToggleButton
import com.muzrc.sifir.ui.screens.GeneratorScreen
import com.muzrc.sifir.ui.screens.LockScreen
import com.muzrc.sifir.ui.screens.SettingsScreen
import com.muzrc.sifir.ui.screens.VaultScreen
import com.muzrc.sifir.ui.theme.GlassTopRim
import com.muzrc.sifir.ui.theme.SapphireBg
import com.muzrc.sifir.ui.theme.SapphireBgGlow
import com.muzrc.sifir.ui.theme.SapphireBorder
import com.muzrc.sifir.ui.theme.SapphireCyan
import com.muzrc.sifir.ui.theme.SapphireDanger
import com.muzrc.sifir.ui.theme.SapphireDeep
import com.muzrc.sifir.ui.theme.SapphireElectric
import com.muzrc.sifir.ui.theme.SapphireSurface
import com.muzrc.sifir.ui.theme.SifirTheme
import com.muzrc.sifir.ui.theme.TextPrimary
import com.muzrc.sifir.ui.theme.TextSecondary
import com.muzrc.sifir.updater.ApkDownloadService
import com.muzrc.sifir.updater.ApkInstaller
import com.muzrc.sifir.updater.DownloadPhase
import com.muzrc.sifir.updater.InstallLaunchStatus
import com.muzrc.sifir.updater.ReleaseInfo
import com.muzrc.sifir.updater.UpdateCheckResult
import com.muzrc.sifir.updater.UpdateManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {

    private lateinit var sessionManager: VaultSessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sessionManager = VaultSessionManager(applicationContext)
        applyFlagSecure(sessionManager.prefs.flagSecureEnabled)

        setContent {
            SifirTheme {
                SifirAppRoot(
                    activity = this,
                    sessionManager = sessionManager,
                    onFlagSecureChanged = { enabled ->
                        sessionManager.prefs.flagSecureEnabled = enabled
                        applyFlagSecure(enabled)
                    }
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
}

@Composable
private fun SifirAppRoot(
    activity: FragmentActivity,
    sessionManager: VaultSessionManager,
    onFlagSecureChanged: (Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var language by remember { mutableStateOf(sessionManager.prefs.language) }
    var flagSecureEnabled by remember { mutableStateOf(sessionManager.prefs.flagSecureEnabled) }
    var biometricEnabled by remember { mutableStateOf(sessionManager.prefs.biometricEnabled) }
    var biometricFastMode by remember { mutableStateOf(sessionManager.prefs.biometricFastMode) }
    var autoLockSeconds by remember { mutableIntStateOf(sessionManager.prefs.autoLockSeconds) }
    var clipboardClearSeconds by remember { mutableIntStateOf(sessionManager.prefs.clipboardClearSeconds) }

    // State Auto-Backup SAF (Fasa 7)
    var autoBackupEnabled by remember { mutableStateOf(sessionManager.prefs.autoBackupEnabled) }
    var autoBackupFolderName by remember { mutableStateOf(sessionManager.prefs.autoBackupFolderName) }
    var autoBackupRetention by remember { mutableIntStateOf(sessionManager.prefs.autoBackupRetention) }
    var autoBackupLastMillis by remember { mutableLongStateOf(sessionManager.prefs.autoBackupLastMillis) }
    var autoBackupError by remember { mutableStateOf<String?>(null) }
    var pendingAutoBackupPassword by remember { mutableStateOf<String?>(null) }

    var isSetupComplete by remember { mutableStateOf(sessionManager.isSetupComplete) }
    var isUnlocked by remember { mutableStateOf(sessionManager.isUnlocked) }
    var vaultItems by remember { mutableStateOf<List<VaultItem>>(sessionManager.getItems()) }
    var lockExternalError by remember { mutableStateOf<String?>(null) }

    var pendingExportPassword by remember { mutableStateOf<String?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var savedApkFile by remember { mutableStateOf(UpdateManager.findLatestSavedApk(activity)) }
    val downloadState by ApkDownloadService.downloadState.collectAsState()

    val strings = remember(language) { getStrings(language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showToast(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun triggerAutoBackupInBackground(itemsSnapshot: List<VaultItem>, showSuccessToast: String? = null) {
        if (!sessionManager.prefs.autoBackupEnabled) return
        scope.launch {
            when (val outcome = AutoBackupManager.performAutoBackup(activity, sessionManager.prefs, itemsSnapshot)) {
                is AutoBackupOutcome.Success -> {
                    autoBackupLastMillis = outcome.timestampMillis
                    autoBackupError = null
                    if (showSuccessToast != null) {
                        showToast(showSuccessToast)
                    }
                }
                is AutoBackupOutcome.Error -> {
                    autoBackupError = outcome.message
                    if (showSuccessToast != null) {
                        showToast("${strings.autoBackupFailedPrefix} ${outcome.message}")
                    }
                }
            }
        }
    }

    LaunchedEffect(downloadState.phase, downloadState.savedApkPath) {
        if (downloadState.phase == DownloadPhase.COMPLETED) {
            savedApkFile = UpdateManager.findLatestSavedApk(activity)
            val path = downloadState.savedApkPath
            if (downloadState.autoInstallPending && !path.isNullOrBlank()) {
                ApkDownloadService.consumeAutoInstallFlag()
                val status = ApkInstaller.tryAutoInstallOnce(activity, path)
                if (status == InstallLaunchStatus.NEED_PERMISSION) {
                    showToast(strings.updaterNeedInstallPermMsg)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(isUnlocked) {
        if (isUnlocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(Unit) {
        val manager = AutoLockManager(
            context = activity.applicationContext,
            getTimeoutSeconds = { sessionManager.prefs.autoLockSeconds },
            isUnlocked = { sessionManager.isUnlocked },
            onLockRequired = {
                activity.runOnUiThread {
                    sessionManager.lock()
                    vaultItems = emptyList()
                    isUnlocked = false
                }
            },
            onAppForegrounded = {
                ClipboardSecurityManager.onAppResumed(activity.applicationContext)
            }
        )
        manager.start()
        onDispose { manager.stop() }
    }

    // Pelancar SAF Pilih Folder Auto-Backup (OpenDocumentTree)
    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val pendingPass = pendingAutoBackupPassword
        pendingAutoBackupPassword = null

        if (treeUri != null) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                activity.contentResolver.takePersistableUriPermission(treeUri, flags)
            } catch (_: Exception) {
            }

            if (pendingPass != null) {
                val keyOk = AutoBackupManager.setupAutoBackupKey(sessionManager.prefs, pendingPass)
                if (!keyOk) {
                    showToast(strings.exportFailedMsg)
                    return@rememberLauncherForActivityResult
                }
            }

            if (sessionManager.prefs.hasAutoBackupKey()) {
                val folderName = AutoBackupManager.resolveFolderDisplayName(activity, treeUri)
                sessionManager.prefs.autoBackupTreeUri = treeUri.toString()
                sessionManager.prefs.autoBackupFolderName = folderName
                sessionManager.prefs.autoBackupEnabled = true

                autoBackupFolderName = folderName
                autoBackupEnabled = true
                autoBackupError = null

                val toastMsg = if (pendingPass != null) {
                    strings.autoBackupEnabledMsg
                } else {
                    strings.autoBackupFolderUpdatedMsg
                }
                triggerAutoBackupInBackground(sessionManager.getItems(), showSuccessToast = toastMsg)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val secret = pendingExportPassword
        pendingExportPassword = null
        if (uri != null && secret != null) {
            try {
                val encryptedBytes = VaultBackupManager.exportToEncryptedVault(
                    items = sessionManager.getItems(),
                    backupSecret = secret
                )
                activity.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(encryptedBytes)
                }
                showToast(strings.exportSuccessMsg)
            } catch (_: Exception) {
                showToast(strings.exportFailedMsg)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    fun copySecretWithTimer(secret: String, baseMessage: String) {
        val clearSec = sessionManager.prefs.clipboardClearSeconds
        ClipboardSecurityManager.copySecret(
            context = activity,
            secret = secret,
            clearAfterSeconds = clearSec,
            notifTitle = strings.clipNotifTitle,
            notifBodyTemplate = strings.clipNotifBodyTemplate,
            clearNowLabel = strings.clipClearNowBtn
        )
        val fullMsg = if (clearSec > 0) {
            "$baseMessage ${strings.copiedWithTimerSuffix.replace("%d", clearSec.toString())}"
        } else {
            baseMessage
        }
        showToast(fullMsg)
    }

    fun triggerUnlockBiometric(currentStrings: SifirStrings) {
        lockExternalError = null
        if (sessionManager.prefs.biometricFastMode && sessionManager.hasFastBioKey()) {
            BiometricAuthHelper.authenticateFast(
                activity = activity,
                title = currentStrings.bioPromptTitle,
                subtitle = currentStrings.bioPromptSubtitleFast,
                negativeText = currentStrings.bioUseMasterPin,
                onSuccess = {
                    when (sessionManager.unlockWithFastBiometric()) {
                        UnlockResult.Success -> {
                            vaultItems = sessionManager.getItems()
                            isUnlocked = true
                        }
                        else -> lockExternalError = currentStrings.errBioInvalidated
                    }
                },
                onError = { err -> lockExternalError = err }
            )
        } else if (sessionManager.hasStrongBioKey()) {
            val cipher = sessionManager.prepareStrongDecryptCipher()
            if (cipher == null) {
                lockExternalError = currentStrings.errBioInvalidated
                return
            }
            BiometricAuthHelper.authenticateStrong(
                activity = activity,
                cipher = cipher,
                title = currentStrings.bioPromptTitle,
                subtitle = currentStrings.bioPromptSubtitleStrong,
                negativeText = currentStrings.bioUseMasterPin,
                onSuccess = { unlockedCipher ->
                    when (sessionManager.unlockWithStrongCipher(unlockedCipher)) {
                        UnlockResult.Success -> {
                            vaultItems = sessionManager.getItems()
                            isUnlocked = true
                        }
                        else -> lockExternalError = currentStrings.errBioInvalidated
                    }
                },
                onError = { err -> lockExternalError = err }
            )
        }
    }

    fun enrollBiometric(fastMode: Boolean) {
        if (fastMode) {
            if (!BiometricAuthHelper.canUseFast(activity)) {
                showToast(strings.bioUnavailableMsg)
                return
            }
            BiometricAuthHelper.authenticateFast(
                activity = activity,
                title = strings.bioPromptTitle,
                subtitle = strings.bioPromptSubtitleFast,
                negativeText = strings.btnCancel,
                onSuccess = {
                    if (sessionManager.enableFastBiometric()) {
                        biometricEnabled = true
                        biometricFastMode = true
                        showToast(strings.bioEnabledMsg)
                    }
                },
                onError = { err -> showToast(err) }
            )
        } else {
            if (!BiometricAuthHelper.canUseStrong(activity)) {
                if (BiometricAuthHelper.canUseFast(activity)) {
                    enrollBiometric(fastMode = true)
                } else {
                    showToast(strings.bioUnavailableMsg)
                }
                return
            }
            val encryptCipher = try {
                VaultCrypto.initStrongEncryptCipher()
            } catch (_: Exception) {
                showToast(strings.bioUnavailableMsg)
                return
            }
            BiometricAuthHelper.authenticateStrong(
                activity = activity,
                cipher = encryptCipher,
                title = strings.bioPromptTitle,
                subtitle = strings.bioPromptSubtitleStrong,
                negativeText = strings.btnCancel,
                onSuccess = { verifiedCipher ->
                    if (sessionManager.saveStrongBiometricWithCipher(verifiedCipher)) {
                        biometricEnabled = true
                        biometricFastMode = false
                        showToast(strings.bioEnabledMsg)
                    }
                },
                onError = { err -> showToast(err) }
            )
        }
    }

    if (!isSetupComplete || !isUnlocked) {
        val canBioUnlock = isSetupComplete && biometricEnabled && (
            (biometricFastMode && sessionManager.hasFastBioKey() && BiometricAuthHelper.canUseFast(activity)) ||
                (!biometricFastMode && sessionManager.hasStrongBioKey() && BiometricAuthHelper.canUseStrong(activity))
            )

        LockScreen(
            strings = strings,
            isSetupMode = !isSetupComplete,
            biometricAvailable = canBioUnlock,
            initialLockoutSeconds = sessionManager.getRemainingLockoutSeconds(),
            externalError = lockExternalError,
            onSetupComplete = { masterPin ->
                val ok = sessionManager.setupMaster(masterPin)
                if (ok) {
                    isSetupComplete = true
                    isUnlocked = true
                    vaultItems = sessionManager.getItems()
                }
                ok
            },
            onUnlockMaster = { masterPin ->
                val result = sessionManager.unlockWithMaster(masterPin)
                if (result is UnlockResult.Success) {
                    vaultItems = sessionManager.getItems()
                    isUnlocked = true
                    lockExternalError = null
                }
                result
            },
            onTriggerBiometric = { triggerUnlockBiometric(strings) }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SapphireBgGlow, SapphireBg, SapphireBg))
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.appName,
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xBB0D1629))
                            .border(1.dp, SapphireBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                sessionManager.lock()
                                vaultItems = emptyList()
                                isUnlocked = false
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SapphireCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "AES-256",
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
            ) {
                when (selectedTab) {
                    0 -> GeneratorScreen(
                        strings = strings,
                        onCopyAndSave = { item ->
                            val updated = sessionManager.upsertItem(item)
                            vaultItems = updated
                            copySecretWithTimer(item.password, strings.copiedAndSavedMsg)
                            triggerAutoBackupInBackground(updated)
                        }
                    )

                    1 -> VaultScreen(
                        strings = strings,
                        items = vaultItems,
                        flagSecureEnabled = flagSecureEnabled,
                        onCopyPassword = { secret ->
                            copySecretWithTimer(secret, strings.copiedOnlyMsg)
                        },
                        onUpsertItem = { item ->
                            val updated = sessionManager.upsertItem(item)
                            vaultItems = updated
                            showToast(strings.savedMsg)
                            triggerAutoBackupInBackground(updated)
                        },
                        onDeleteItem = { id ->
                            val updated = sessionManager.deleteItem(id)
                            vaultItems = updated
                            showToast(strings.deletedMsg)
                            triggerAutoBackupInBackground(updated)
                        }
                    )

                    2 -> SettingsScreen(
                        strings = strings,
                        language = language,
                        onLanguageChange = { newLang ->
                            language = newLang
                            sessionManager.prefs.language = newLang
                        },
                        flagSecureEnabled = flagSecureEnabled,
                        onFlagSecureToggle = { enabled ->
                            flagSecureEnabled = enabled
                            onFlagSecureChanged(enabled)
                        },
                        biometricEnabled = biometricEnabled,
                        biometricFastMode = biometricFastMode,
                        onBiometricToggle = { enable ->
                            if (enable) {
                                enrollBiometric(fastMode = biometricFastMode)
                            } else {
                                sessionManager.disableBiometrics()
                                biometricEnabled = false
                                showToast(strings.bioDisabledMsg)
                            }
                        },
                        onBiometricModeSelect = { fast ->
                            if (fast != biometricFastMode || !biometricEnabled) {
                                enrollBiometric(fastMode = fast)
                            }
                        },
                        autoLockSeconds = autoLockSeconds,
                        onAutoLockChange = { sec ->
                            autoLockSeconds = sec
                            sessionManager.prefs.autoLockSeconds = sec
                        },
                        clipboardClearSeconds = clipboardClearSeconds,
                        onClipboardClearChange = { sec ->
                            clipboardClearSeconds = sec
                            sessionManager.prefs.clipboardClearSeconds = sec
                        },
                        onRequestExportVault = { backupPassword ->
                            pendingExportPassword = backupPassword
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportLauncher.launch("Sifir_Vault_$stamp.vault")
                        },
                        onRequestImportVault = {
                            importLauncher.launch(arrayOf("*/*"))
                        },
                        autoBackupEnabled = autoBackupEnabled,
                        autoBackupFolderName = autoBackupFolderName,
                        autoBackupRetention = autoBackupRetention,
                        autoBackupLastMillis = autoBackupLastMillis,
                        autoBackupError = autoBackupError,
                        onStartEnableAutoBackup = { backupPassword ->
                            pendingAutoBackupPassword = backupPassword
                            autoBackupFolderLauncher.launch(null)
                        },
                        onDisableAutoBackup = {
                            AutoBackupManager.disableAutoBackup(sessionManager.prefs)
                            autoBackupEnabled = false
                            autoBackupFolderName = null
                            autoBackupLastMillis = 0L
                            autoBackupError = null
                            showToast(strings.autoBackupDisabledMsg)
                        },
                        onAutoBackupRetentionChange = { count ->
                            autoBackupRetention = count
                            sessionManager.prefs.autoBackupRetention = count
                        },
                        onChangeAutoBackupFolder = {
                            pendingAutoBackupPassword = null
                            autoBackupFolderLauncher.launch(null)
                        },
                        onChangeMasterPin = { current, newPin ->
                            val ok = sessionManager.changeMasterSecret(current, newPin)
                            if (ok) showToast(strings.masterChangedMsg)
                            ok
                        },
                        onLockNow = {
                            sessionManager.lock()
                            vaultItems = emptyList()
                            isUnlocked = false
                        },
                        onWipeAllData = {
                            ClipboardSecurityManager.clearNow(activity)
                            sessionManager.wipeAllData()
                            vaultItems = emptyList()
                            biometricEnabled = false
                            biometricFastMode = false
                            autoBackupEnabled = false
                            autoBackupFolderName = null
                            autoBackupLastMillis = 0L
                            autoBackupError = null
                            isSetupComplete = false
                            isUnlocked = false
                        },
                        isCheckingUpdate = isCheckingUpdate,
                        availableRelease = availableRelease,
                        updateStatusMessage = updateStatusMessage,
                        downloadState = downloadState,
                        savedApkName = savedApkFile?.name,
                        onCheckUpdate = {
                            isCheckingUpdate = true
                            updateStatusMessage = null
                            scope.launch {
                                when (val result = UpdateManager.checkForUpdate()) {
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        availableRelease = result.release
                                        updateStatusMessage = "${strings.updaterAvailablePrefix} v${result.release.latestVersion}"
                                    }
                                    is UpdateCheckResult.UpToDate -> {
                                        availableRelease = null
                                        updateStatusMessage = strings.updaterUpToDateMsg
                                    }
                                    is UpdateCheckResult.Error -> {
                                        updateStatusMessage = "${strings.updaterCheckErrorPrefix} ${result.message}"
                                    }
                                }
                                savedApkFile = UpdateManager.findLatestSavedApk(activity)
                                isCheckingUpdate = false
                            }
                        },
                        onDownloadUpdate = { release ->
                            ApkDownloadService.startDownload(activity, release)
                        },
                        onInstallSavedApk = {
                            val file = UpdateManager.findLatestSavedApk(activity)
                            savedApkFile = file
                            if (file != null) {
                                val status = ApkInstaller.installApk(activity, file)
                                if (status == InstallLaunchStatus.NEED_PERMISSION) {
                                    showToast(strings.updaterNeedInstallPermMsg)
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    pendingImportUri?.let { uri ->
        var importPassword by remember { mutableStateOf("") }
        var replaceAll by remember { mutableStateOf(false) }
        var importError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            containerColor = SapphireSurface,
            title = { Text(strings.importDialogTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.importDialogDesc, color = TextSecondary, fontSize = 13.sp)
                    OutlinedTextField(
                        value = importPassword,
                        onValueChange = { importPassword = it; importError = null },
                        label = { Text(strings.importPasswordLabel, fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlossyToggleButton(
                            label = strings.importModeMerge,
                            checked = !replaceAll,
                            onToggle = { replaceAll = false },
                            modifier = Modifier.weight(1f)
                        )
                        GlossyToggleButton(
                            label = strings.importModeReplace,
                            checked = replaceAll,
                            onToggle = { replaceAll = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (importError != null) {
                        Text(text = importError ?: "", color = SapphireDanger, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (importPassword.isEmpty()) {
                        importError = strings.errMinLength
                        return@TextButton
                    }
                    try {
                        val rawBytes = activity.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IllegalStateException("Empty file")
                        val imported = VaultBackupManager.importFromEncryptedVault(rawBytes, importPassword)
                        val updated = sessionManager.importItems(imported, replaceAll)
                        vaultItems = updated
                        pendingImportUri = null
                        showToast(strings.importSuccessTemplate.replace("%d", imported.size.toString()))
                        triggerAutoBackupInBackground(updated)
                    } catch (_: Exception) {
                        importError = strings.importFailedMsg
                    }
                }) {
                    Text(strings.btnImportVault, color = SapphireCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) {
                    Text(strings.btnCancel, color = TextSecondary)
                }
            }
        )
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
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xEE111B30), Color(0xEE080E1D)))
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(GlassTopRim, SapphireBorder)),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            labels.forEachIndexed { index, label ->
                val active = selectedTab == index
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            if (active) {
                                Brush.verticalGradient(listOf(SapphireElectric, SapphireDeep))
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .border(
                            width = if (active) 1.dp else 0.dp,
                            color = if (active) Color(0x66BAE6FD) else Color.Transparent,
                            shape = RoundedCornerShape(17.dp)
                        )
                        .clickable { onSelect(index) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icons[index],
                        contentDescription = label,
                        tint = if (active) Color.White else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    if (active) {
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
