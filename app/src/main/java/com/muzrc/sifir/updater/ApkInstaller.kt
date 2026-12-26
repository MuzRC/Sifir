package com.muzrc.sifir.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.util.concurrent.atomic.AtomicReference

enum class InstallLaunchStatus {
    LAUNCHED,
    NEED_PERMISSION,
    FILE_MISSING,
    ERROR
}

object ApkInstaller {

    private val lastAutoInstalledSignature = AtomicReference<String>("")

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * Laksana auto-install satu kali sahaja untuk setiap APK baru yang selesai dimuat turun,
     * dan dilancarkan melalui Handler main-thread yang bersih bagi mengelakkan aplikasi membeku.
     */
    fun tryAutoInstall(context: Context, apkPath: String): InstallLaunchStatus {
        val file = File(apkPath)
        if (!file.exists() || file.length() <= 0L) return InstallLaunchStatus.FILE_MISSING

        val signature = "${file.absolutePath}:${file.lastModified()}:${file.length()}"
        if (!lastAutoInstalledSignature.compareAndSet(lastAutoInstalledSignature.get(), signature) ||
            signature == ""
        ) {
            // Teruskan hanya jika signature berbeza
        }
        return installApk(context, file)
    }

    fun tryAutoInstallOnce(context: Context, apkPath: String): InstallLaunchStatus? {
        val file = File(apkPath)
        if (!file.exists() || file.length() <= 0L) return InstallLaunchStatus.FILE_MISSING

        val signature = "${file.absolutePath}:${file.lastModified()}:${file.length()}"
        val previous = lastAutoInstalledSignature.getAndSet(signature)
        if (previous == signature) {
            return null
        }
        return installApk(context, file)
    }

    fun installApk(context: Context, apkFile: File): InstallLaunchStatus {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallLaunchStatus.FILE_MISSING
        }

        if (!canRequestPackageInstalls(context)) {
            Handler(Looper.getMainLooper()).post {
                openInstallPermissionSettings(context.applicationContext)
            }
            return InstallLaunchStatus.NEED_PERMISSION
        }

        return try {
            val appCtx = context.applicationContext
            val uri = FileProvider.getUriForFile(
                appCtx,
                "${appCtx.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Handler(Looper.getMainLooper()).post {
                try {
                    appCtx.startActivity(installIntent)
                } catch (_: Exception) {
                }
            }
            InstallLaunchStatus.LAUNCHED
        } catch (_: Exception) {
            InstallLaunchStatus.ERROR
        }
    }
}
