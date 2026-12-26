package io.github.mangi.eta.agent.tool

import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.R

import org.json.JSONException
import org.json.JSONObject

// Android 的 getString 会把 JSON null、对象和数组转成文本；写操作必须保留真实文本语义。
internal fun JSONObject.requiredText(name: String): String =
    opt(name) as? String ?: throw JSONException(AppStrings.get(R.string.l10n_lit_68eae4de44, "%1\$s 缺失或不是文本", (name)))
