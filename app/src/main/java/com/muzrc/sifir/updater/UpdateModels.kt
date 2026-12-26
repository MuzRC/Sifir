package com.muzrc.sifir.updater

data class ReleaseInfo(
    val latestVersion: String,
    val versionCode: Int,
    val releaseNotes: String,
    val downloadUrl: String
)

enum class DownloadPhase {
    IDLE,
    DOWNLOADING,
    COMPLETED,
    FAILED
}

data class DownloadState(
    val phase: DownloadPhase = DownloadPhase.IDLE,
    val progressPercent: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val targetVersion: String = "",
    val savedApkPath: String? = null,
    val errorMessage: String? = null,
    val autoInstallPending: Boolean = false
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}
