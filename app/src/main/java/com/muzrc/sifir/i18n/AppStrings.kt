package com.muzrc.sifir.i18n

import com.muzrc.sifir.model.GeneratorMode
import com.muzrc.sifir.model.StrengthLevel
import com.muzrc.sifir.model.VaultCategory

enum class AppLanguage { BM, EN }

data class SifirStrings(
    val appName: String,
    val tabGenerate: String,
    val tabVault: String,
    val tabSettings: String,
    val whereUsedLabel: String,
    val whereUsedPlaceholder: String,
    val whereUsedRequiredError: String,
    val addOptionalDetails: String,
    val hideOptionalDetails: String,
    val usernameLabel: String,
    val notesLabel: String,
    val modeRandom: String,
    val modePassphrase: String,
    val modePin: String,
    val lengthLabel: String,
    val wordsLabel: String,
    val digitsLabel: String,
    val upperLabel: String,
    val lowerLabel: String,
    val numbersLabel: String,
    val symbolsLabel: String,
    val excludeAmbiguousLabel: String,
    val excludeAmbiguousDesc: String,
    val btnRefresh: String,
    val btnCopyAndSave: String,
    val copiedAndSavedMsg: String,
    val copiedOnlyMsg: String,
    val strengthWeak: String,
    val strengthFair: String,
    val strengthStrong: String,
    val strengthVeryStrong: String,
    val bitsSuffix: String,
    val searchPlaceholder: String,
    val allCategories: String,
    val emptyVaultTitle: String,
    val emptyVaultSubtitle: String,
    val btnCopy: String,
    val btnShow: String,
    val btnHide: String,
    val btnDelete: String,
    val vaultPhaseNotice: String,
    val settingsSecurityTitle: String,
    val settingsScreenShield: String,
    val settingsScreenShieldDesc: String,
    val settingsLanguage: String,
    val settingsPrivacyBadge: String,
    val settingsRoadmapTitle: String,
    val settingsRoadmapDesc: String,
    val catBank: String,
    val catEmail: String,
    val catWork: String,
    val catWifi: String,
    val catOther: String
) {
    fun categoryLabel(category: VaultCategory): String = when (category) {
        VaultCategory.BANK -> catBank
        VaultCategory.EMAIL -> catEmail
        VaultCategory.WORK -> catWork
        VaultCategory.WIFI -> catWifi
        VaultCategory.OTHER -> catOther
    }

    fun modeLabel(mode: GeneratorMode): String = when (mode) {
        GeneratorMode.RANDOM -> modeRandom
        GeneratorMode.PASSPHRASE -> modePassphrase
        GeneratorMode.PIN -> modePin
    }

    fun strengthLabel(level: StrengthLevel): String = when (level) {
        StrengthLevel.WEAK -> strengthWeak
        StrengthLevel.FAIR -> strengthFair
        StrengthLevel.STRONG -> strengthStrong
        StrengthLevel.VERY_STRONG -> strengthVeryStrong
    }
}

fun getStrings(lang: AppLanguage): SifirStrings = when (lang) {
    AppLanguage.BM -> SifirStrings(
        appName = "Sifir",
        tabGenerate = "Jana",
        tabVault = "Vault",
        tabSettings = "Tetapan",
        whereUsedLabel = "Guna di mana? (Wajib)",
        whereUsedPlaceholder = "Contoh: Maybank, Wi-Fi Rumah, Shopee...",
        whereUsedRequiredError = "Letak nama dulu baru boleh simpan.",
        addOptionalDetails = "+ Tambah Username / Nota (Pilihan)",
        hideOptionalDetails = "- Sorok Username / Nota",
        usernameLabel = "Username / Emel (Pilihan)",
        notesLabel = "Nota Ringkas (Pilihan)",
        modeRandom = "Rawak",
        modePassphrase = "Frasa",
        modePin = "PIN",
        lengthLabel = "Panjang Aksara",
        wordsLabel = "Bilangan Perkataan",
        digitsLabel = "Bilangan Digit",
        upperLabel = "A–Z",
        lowerLabel = "a–z",
        numbersLabel = "0–9",
        symbolsLabel = "!@#",
        excludeAmbiguousLabel = "Elak Aksara Keliru",
        excludeAmbiguousDesc = "Buang l, I, 1, O, 0 supaya senang baca",
        btnRefresh = "Jana",
        btnCopyAndSave = "Salin & Simpan",
        copiedAndSavedMsg = "Disalin & disimpan ke Vault!",
        copiedOnlyMsg = "Kata laluan disalin!",
        strengthWeak = "Lemah",
        strengthFair = "Sederhana",
        strengthStrong = "Kuat",
        strengthVeryStrong = "Sangat Kuat",
        bitsSuffix = "bit",
        searchPlaceholder = "Cari nama akaun atau username...",
        allCategories = "Semua",
        emptyVaultTitle = "Vault Masih Kosong",
        emptyVaultSubtitle = "Jana kata laluan di tab Jana, letak nama tempat guna, dan tekan Salin & Simpan.",
        btnCopy = "Salin",
        btnShow = "Lihat",
        btnHide = "Sorok",
        btnDelete = "Padam",
        vaultPhaseNotice = "Fasa 1: Simpanan sementara dalam sesi. Enkripsi kekal AES-256-GCM + Kunci Biometrik masuk pada Fasa 2.",
        settingsSecurityTitle = "Keselamatan Skrin",
        settingsScreenShield = "Halang Tangkap Layar",
        settingsScreenShieldDesc = "Aktifkan FLAG_SECURE & kaburkan pratonton Recent Apps",
        settingsLanguage = "Bahasa Antara Muka",
        settingsPrivacyBadge = "100% Enjin Penjana Offline • CSPRNG SecureRandom",
        settingsRoadmapTitle = "Status Pembinaan Sifir",
        settingsRoadmapDesc = "Fasa 1 aktif. Fasa 2 akan aktifkan Vault AES-256-GCM, Master PIN & Biometrik (Cap Jari + Muka).",
        catBank = "Bank",
        catEmail = "Emel",
        catWork = "Kerja",
        catWifi = "Wi-Fi",
        catOther = "Lain-lain"
    )

    AppLanguage.EN -> SifirStrings(
        appName = "Sifir",
        tabGenerate = "Generate",
        tabVault = "Vault",
        tabSettings = "Settings",
        whereUsedLabel = "Where is this used? (Required)",
        whereUsedPlaceholder = "e.g. Maybank, Home Wi-Fi, Shopee...",
        whereUsedRequiredError = "Please enter a name before saving.",
        addOptionalDetails = "+ Add Username / Notes (Optional)",
        hideOptionalDetails = "- Hide Username / Notes",
        usernameLabel = "Username / Email (Optional)",
        notesLabel = "Short Note (Optional)",
        modeRandom = "Random",
        modePassphrase = "Phrase",
        modePin = "PIN",
        lengthLabel = "Character Length",
        wordsLabel = "Word Count",
        digitsLabel = "PIN Digits",
        upperLabel = "A–Z",
        lowerLabel = "a–z",
        numbersLabel = "0–9",
        symbolsLabel = "!@#",
        excludeAmbiguousLabel = "Exclude Ambiguous",
        excludeAmbiguousDesc = "Skip l, I, 1, O, 0 for easier reading",
        btnRefresh = "Regen",
        btnCopyAndSave = "Copy & Save",
        copiedAndSavedMsg = "Copied & saved to Vault!",
        copiedOnlyMsg = "Password copied!",
        strengthWeak = "Weak",
        strengthFair = "Fair",
        strengthStrong = "Strong",
        strengthVeryStrong = "Very Strong",
        bitsSuffix = "bits",
        searchPlaceholder = "Search account or username...",
        allCategories = "All",
        emptyVaultTitle = "Vault Is Empty",
        emptyVaultSubtitle = "Generate a password in the Generate tab, name where it's used, and tap Copy & Save.",
        btnCopy = "Copy",
        btnShow = "Show",
        btnHide = "Hide",
        btnDelete = "Delete",
        vaultPhaseNotice = "Phase 1: Session memory preview. Persistent AES-256-GCM Vault + Biometric Lock arrives in Phase 2.",
        settingsSecurityTitle = "Screen Security",
        settingsScreenShield = "Block Screenshots",
        settingsScreenShieldDesc = "Enable FLAG_SECURE & hide Recent Apps preview",
        settingsLanguage = "Interface Language",
        settingsPrivacyBadge = "100% Offline Generator Engine • CSPRNG SecureRandom",
        settingsRoadmapTitle = "Sifir Build Status",
        settingsRoadmapDesc = "Phase 1 active. Phase 2 adds AES-256-GCM Vault, Master PIN & Biometrics (Fingerprint + Face).",
        catBank = "Bank",
        catEmail = "Email",
        catWork = "Work",
        catWifi = "Wi-Fi",
        catOther = "Other"
    )
}
