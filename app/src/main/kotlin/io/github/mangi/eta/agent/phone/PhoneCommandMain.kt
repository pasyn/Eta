package io.github.mangi.eta.agent.phone

import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.R

import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import android.os.Process
import java.util.Locale
import kotlin.system.exitProcess
import org.json.JSONObject

/** 由 Eta 的已授权 Root 执行器启动；仅接受固定业务动作，正文只走 stdin。 */
internal object PhoneCommandMain {
    const val MARKER = "ETA_PHONE_RESULT:"

    @JvmStatic
    @Suppress("DEPRECATION")
    fun main(arguments: Array<String>) {
        if (Looper.getMainLooper() == null) Looper.prepareMainLooper()
        val systemContext = runCatching {
            val activityThread = Class.forName("android.app.ActivityThread")
            val thread = activityThread.getMethod("systemMain").invoke(null)
            activityThread.getMethod("getSystemContext").invoke(thread) as Context
        }.getOrNull()
        initLocalizedStrings(systemContext, arguments.firstOrNull().orEmpty())
        val result =
            try {
                if (Process.myUid() != 0) PhoneOperation.error("ROOT_REQUIRED", AppStrings.get(R.string.l10n_lit_7487f41d82, "需要 Root 身份"))
                val input = System.`in`.readNBytes(128 * 1024 + 1)
                if (input.size > 128 * 1024) PhoneOperation.error("PHONE_INPUT_LIMIT", AppStrings.get(R.string.l10n_lit_f448568087, "请求超过大小限制"))
                val request = JSONObject(input.toString(Charsets.UTF_8))
                if (request.optInt("version") != 1)
                    PhoneOperation.error("PHONE_PROTOCOL_UNSUPPORTED", AppStrings.get(R.string.l10n_lit_035e56ed34, "请求协议不兼容"))
                val tool = PhoneOperation.text(request, "tool", true, 80)!!
                if (tool !in PhoneOperation.tools && tool != "capabilities")
                    PhoneOperation.error("UNKNOWN_TOOL", AppStrings.get(R.string.l10n_lit_4b18d104cf, "未知一方应用操作"))
                val userId = PhoneOperation.integer(request, "user_id", 0, 21474).toInt()
                val context = requireNotNull(systemContext) { "missing system context" }
                val access = RootPhoneProviderAccess(userId)
                if (tool == "capabilities") {
                    val sources = JSONObject()
                    val queries = NativePersonalQueries(access, userId)
                    for (name in listOf("search_media", "search_notes", "search_messages")) {
                        sources.put(
                            name,
                            try {
                                queries.probe(name)
                            } catch (_: Exception) {
                                false
                            },
                        )
                    }
                    val calendar =
                        try {
                            access
                                .query(
                                    android.net.Uri.parse(
                                        "content://$userId@com.android.calendar/events"
                                    ),
                                    arrayOf("_id"),
                                    "0",
                                    null,
                                    null,
                                )
                                ?.use { true } ?: false
                        } catch (_: Exception) {
                            false
                        }
                    PhoneOperation.ok("capabilities")
                        .put("version", 1)
                        .put("caller_package", access.callerPackage)
                        .put("calendar", calendar)
                        .put("sources", sources)
                } else
                    PhoneOperations.execute(
                        context,
                        tool,
                        request.getJSONObject("arguments"),
                        userId,
                        access,
                    )
            } catch (failure: PhoneOperationFailure) {
                PhoneOperation.failure(failure.code, failure.message ?: AppStrings.get(R.string.l10n_lit_0d0902d076, "请求无效"))
            } catch (_: Throwable) {
                PhoneOperation.failure("PHONE_BRIDGE_UNAVAILABLE", AppStrings.get(R.string.l10n_lit_a228bee15a, "当前系统无法启动原生应用操作通道"))
            }
        val encoded = result.toString()
        println(
            MARKER +
                if (encoded.toByteArray(Charsets.UTF_8).size <= 512 * 1024) encoded
                else
                    PhoneOperation.failure("PHONE_OUTPUT_LIMIT", AppStrings.get(R.string.l10n_lit_a3b16dbc72, "结果超过大小限制，请先查询当前状态"))
                        .put("status", "unconfirmed")
        )
        exitProcess(0)
    }

    private fun initLocalizedStrings(systemContext: Context?, localeTag: String) {
        val base = systemContext ?: return
        runCatching {
            val appContext = base.createPackageContext(
                "io.github.mangi.eta",
                Context.CONTEXT_IGNORE_SECURITY or Context.CONTEXT_INCLUDE_CODE,
            )
            val configuration = Configuration(appContext.resources.configuration)
            if (localeTag.isNotBlank()) configuration.setLocale(Locale.forLanguageTag(localeTag))
            AppStrings.init(appContext.createConfigurationContext(configuration))
        }
    }
}
