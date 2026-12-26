package io.github.mangi.eta.agent.model.catalog

import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.R

import org.json.JSONArray
import org.json.JSONObject

/** 公开网页搜索与静态正文读取不改变共享浏览器会话。 */
internal object AgentWebToolCatalog {
    fun appendTo(tools: JSONArray, includeSearch: Boolean = true) {
        if (includeSearch) tools.put(AgentToolSchema.function(
            name = "web_search",
            description = AppStrings.get(R.string.l10n_lit_283d4f6068, "搜索公开网页，返回标题、链接与摘要，支持 site:、-site:、引号语法；需全文时再调 fetch_url。遇限流或验证如实报告。"),
            parameters = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject()
                    .put("query", text(AppStrings.get(R.string.l10n_lit_06da285018, "要检索的关键词或问题。"), 2_000))
                    .put("max_results", integer(AppStrings.get(R.string.l10n_lit_0df18c7dbb, "最多返回结果数，默认 5。"), 1, 10).put("default", 5)))
                .put("required", JSONArray().put("query"))
                .put("additionalProperties", false),
        ))
        tools.put(AgentToolSchema.function(
            name = "fetch_url",
            description = AppStrings.get(R.string.l10n_lit_4e0facf4fd, "读取 HTTP(S) 网页静态正文（不执行 JS，不继承浏览器登录态）。首次传 url；续页仅传返回的 document_id 与 next_offset_chars，缓存失效再重传 url；需登录或动态交互改用 browser_use。"),
            parameters = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject()
                    .put("url", text(AppStrings.get(R.string.l10n_lit_7dfc423fb9, "首次读取的 HTTP(S) URL，与 document_id 二选一。"), 8_192))
                    .put("document_id", text(AppStrings.get(R.string.l10n_lit_413b7abd0c, "本次运行内先前返回的文档 ID，与 url 二选一；用于读取同一份缓存正文。"), 128))
                    .put("offset_chars", integer(AppStrings.get(R.string.l10n_lit_cf5ed62dd0, "正文起始字符偏移，默认 0；续页使用上次 next_offset_chars。"), 0, Int.MAX_VALUE).put("default", 0))
                    .put("max_chars", integer(AppStrings.get(R.string.l10n_lit_f64c034d88, "本页最多正文字符数，默认 12000。"), 1_000, 16_000).put("default", 12_000)))
                .put("additionalProperties", false),
        ))
    }

    private fun text(description: String, maxLength: Int): JSONObject =
        JSONObject().put("type", "string").put("minLength", 1).put("maxLength", maxLength)
            .put("description", description)

    private fun integer(description: String, minimum: Int, maximum: Int): JSONObject =
        JSONObject().put("type", "integer").put("minimum", minimum).put("maximum", maximum)
            .put("description", description)
}
