package io.github.mangi.eta.agent.model.catalog

import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.R

import org.json.JSONArray
import org.json.JSONObject

internal object AgentToolSchema {
    fun coordinateSpace(): JSONObject =
        JSONObject()
            .put("type", "string")
            .put("enum", JSONArray().put("normalized").put("screen").put("screenshot"))
            .put(
                "description",
                AppStrings.get(R.string.l10n_lit_7b030f8e07, "必填。normalized（推荐）：x、y 取 0–999，相对整块屏幕的比例，看截图时用它，不受图片缩放影响；") +
                    AppStrings.get(R.string.l10n_lit_eebb10d8ac, "screen：真实屏幕像素，ui_nodes 的 center/bounds 就是这个坐标；") +
                    AppStrings.get(R.string.l10n_lit_db4afe3640, "screenshot：最近一次附图的原始像素，仅当你确定看到的是未缩放原图时使用。"),
            )

    fun function(
        name: String,
        description: String,
        parameters: JSONObject,
    ): JSONObject =
        JSONObject()
            .put("type", "function")
            .put(
                "function",
                JSONObject()
                    .put("name", name)
                    .put("description", description)
                    .put("parameters", parameters),
            )
}
