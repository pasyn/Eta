package io.github.mangi.eta.data.update

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import io.github.mangi.eta.R
import io.github.mangi.eta.core.AppStrings
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

internal object AppUpdateInstaller {
    private const val UPDATE_DIR = "updates"
    private const val APK_NAME = "eta-update.apk"
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val USER_AGENT = "Eta-Update-Checker"

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

    suspend fun downloadApk(context: Context, release: AppLatestRelease): File {
        val appContext = context.applicationContext
        val dir = File(appContext.cacheDir, UPDATE_DIR)
        if (!dir.isDirectory && !dir.mkdirs()) {
            throw IOException(
                AppStrings.get(
                    R.string.update_err_download_write,
                    "无法保存下载的更新",
                ),
            )
        }
        val target = File(dir, APK_NAME)
        val temp = File(dir, "$APK_NAME.tmp")
        temp.delete()
        val request = Request.Builder()
            .url(release.apkUrl)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", USER_AGENT)
            .build()
        return suspendCancellableCoroutine { continuation ->
            val call = downloadClient.newCall(request)
            continuation.invokeOnCancellation {
                call.cancel()
                temp.delete()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    temp.delete()
                    if (continuation.isActive) continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    try {
                        response.use { res ->
                            if (!res.isSuccessful) {
                                throw IOException(
                                    AppStrings.get(
                                        R.string.update_err_download_http,
                                        "更新下载失败（HTTP %1\$d）",
                                        res.code,
                                    ),
                                )
                            }
                            var downloaded = 0L
                            val output = try {
                                FileOutputStream(temp)
                            } catch (error: IOException) {
                                throw IOException(
                                    AppStrings.get(
                                        R.string.update_err_download_write,
                                        "无法保存下载的更新",
                                    ),
                                    error,
                                )
                            }
                            output.use { stream ->
                                res.body.byteStream().use { input ->
                                    val buffer = ByteArray(64 * 1024)
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read < 0) break
                                        if (read > 0) {
                                            stream.write(buffer, 0, read)
                                            downloaded += read
                                        }
                                    }
                                }
                            }
                            if (downloaded <= 0L ||
                                (release.apkSize > 0L && downloaded != release.apkSize)
                            ) {
                                throw IOException(
                                    AppStrings.get(
                                        R.string.update_err_download_incomplete,
                                        "下载的更新不完整",
                                    ),
                                )
                            }
                            validateApk(appContext, temp)
                            if (target.exists() && !target.delete()) {
                                throw IOException(
                                    AppStrings.get(
                                        R.string.update_err_download_write,
                                        "无法保存下载的更新",
                                    ),
                                )
                            }
                            if (!temp.renameTo(target)) {
                                throw IOException(
                                    AppStrings.get(
                                        R.string.update_err_download_write,
                                        "无法保存下载的更新",
                                    ),
                                )
                            }
                            if (continuation.isActive) continuation.resume(target)
                        }
                    } catch (error: Exception) {
                        temp.delete()
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }
                }
            })
        }
    }

    fun installApk(context: Context, apk: File) {
        val appContext = context.applicationContext
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apk,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            clipData = ClipData.newRawUri("apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            appContext.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            throw IOException(
                AppStrings.get(
                    R.string.update_err_install_open_failed,
                    "无法打开安装程序",
                ),
            )
        } catch (_: SecurityException) {
            throw IOException(
                AppStrings.get(
                    R.string.update_err_install_open_failed,
                    "无法打开安装程序",
                ),
            )
        }
    }

    private fun validateApk(context: Context, apk: File) {
        val info = context.packageManager.getPackageArchiveInfo(
            apk.absolutePath,
            PackageManager.PackageInfoFlags.of(0),
        )
        if (info == null || info.packageName != context.packageName) {
            throw IOException(
                AppStrings.get(
                    R.string.update_err_apk_invalid,
                    "下载的文件不是有效的 Eta 更新 APK",
                ),
            )
        }
    }
}
