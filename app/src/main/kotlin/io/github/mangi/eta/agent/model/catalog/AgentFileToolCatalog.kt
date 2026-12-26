package io.github.mangi.eta.agent.model.catalog

import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.R

import io.github.mangi.eta.agent.terminal.files.FileToolSearch
import org.json.JSONArray
import org.json.JSONObject

internal object AgentFileToolCatalog {
    val names = setOf("read_file", "write_file", "edit_file", "stat_file", "list_directory", "glob_files", "grep_files")

    fun appendTo(tools: JSONArray) {
        tools.put(tool("read_file", AppStrings.get(R.string.l10n_lit_0c6bd73ed6, "读取 UTF-8 文本。已知路径直接读取；返回的 next_offset_bytes 是准确续读位置，续读同时传 expected_revision。支持 start_line 定位；超长行可分段，二进制请使用对应媒体工具。"), properties()
            .put("path", path())
            .put("offset_bytes", integer(AppStrings.get(R.string.l10n_lit_4ac0556e97, "字节起点，默认 0；续读使用上次 next_offset_bytes，不要自行推算。"), 0))
            .put("max_bytes", integer(AppStrings.get(R.string.l10n_lit_0057f8b977, "单次文本字节预算，默认 16000；为兼容旧调用接受更大值，但实际最多返回 16000 字节。"), 4, 262144))
            .put("start_line", integer(AppStrings.get(R.string.l10n_lit_03dc0b8a2f, "可选的 1 起始行号，按行读取时 offset_bytes 应省略或为 0；远距离定位受扫描预算限制，检查 start_line_reached。"), 1))
            .put("max_lines", integer(AppStrings.get(R.string.l10n_lit_d07a880c84, "最多返回多少行，默认 200；超长单行也受字节预算限制。"), 1, 2000))
            .put("expected_revision", revision()), listOf("path")))
        tools.put(tool("write_file", AppStrings.get(R.string.l10n_lit_ec94cec337, "创建、完整覆盖或追加 UTF-8 文件；会创建父目录。局部修改请用 edit_file。expected_revision 可防止覆盖已变化的文件；atomic 说明后端是否原子替换。"), properties()
            .put("path", path()).put("content", text(AppStrings.get(R.string.l10n_lit_e51f707ffe, "完整文件内容或追加内容，UTF-8 编码后最多 512 KiB。"), 524288))
            .put("append", JSONObject().put("type", "boolean").put("default", false))
            .put("expected_revision", revision()), listOf("path", "content")))
        tools.put(tool("edit_file", AppStrings.get(R.string.l10n_lit_37d996024c, "精确替换不超过 512 KiB 的 UTF-8 文件中的 old_text。默认必须唯一匹配；未找到或多处匹配时不写入，应重新读取或补充上下文。写入前再次检查旧内容；atomic 不代表与外部程序互斥。"), properties()
            .put("path", path()).put("old_text", text(AppStrings.get(R.string.l10n_lit_f27da01b5d, "必须与文件中旧内容完全匹配，不可为空。"), 524288).put("minLength", 1))
            .put("new_text", text(AppStrings.get(R.string.l10n_lit_21a872cbd2, "替换内容，空字符串表示删除匹配片段。"), 524288))
            .put("replace_all", JSONObject().put("type", "boolean").put("default", false))
            .put("expected_revision", revision()), listOf("path", "old_text", "new_text")))
        tools.put(tool("stat_file", AppStrings.get(R.string.l10n_lit_b6f983dbd7, "查询已知文件或目录的规范路径、类型、大小及版本，不读取正文。"), properties()
            .put("path", path()), listOf("path")))
        tools.put(tool("list_directory", AppStrings.get(R.string.l10n_lit_72a259319c, "分页列出直接子项，返回结构化条目与 next_offset。下一页使用相同路径、next_offset 和 expected_revision；has_more=false 才表示列举完成。"), properties()
            .put("path", path()).put("show_hidden", JSONObject().put("type", "boolean").put("default", false))
            .put("limit", integer(AppStrings.get(R.string.l10n_lit_bc729fbcf2, "原始目录单页条目数，默认 80，隐藏项过滤后可能不足此数。"), 1, 200))
            .put("offset", integer(AppStrings.get(R.string.l10n_lit_d91ef454e8, "目录枚举位置，默认 0；续页使用 next_offset。"), 0))
            .put("expected_revision", revision()), emptyList()))
        tools.put(tool("glob_files", AppStrings.get(R.string.l10n_lit_ff05e53a30, "按路径模式递归查找工作目录内的文件。支持 *、?、**，默认跳过隐藏目录且不追踪目录链接。结果有界；继续查询使用原样 cursor，partial=true 时不能断言已搜索全部文件。"), properties()
            .put("path", path()).put("pattern", text(AppStrings.get(R.string.l10n_lit_f3b3cd502b, "相对于搜索目录的模式，例如 **/*.json。"), 500).put("minLength", 1))
            .put("limit", integer(AppStrings.get(R.string.l10n_lit_6c5ee245f3, "最多返回条目数，默认 80。"), 1, 200))
            .put("cursor", text(AppStrings.get(R.string.l10n_lit_848acaf232, "上次查询返回的不透明续查游标，保持所有查询条件不变。"), FileToolSearch.MAX_CURSOR_CHARS))
            .put("include_hidden", JSONObject().put("type", "boolean").put("default", false)), listOf("pattern")))
        tools.put(tool("grep_files", AppStrings.get(R.string.l10n_lit_a5b193e053, "在工作目录的 UTF-8 文本中搜索字面文本，返回路径、行号与匹配行。默认区分大小写；不依赖系统 rg。按条目和字节预算分段扫描，可通过游标续查；二进制和不可访问项会被跳过并报告不完整范围。"), properties()
            .put("path", path()).put("query", text(AppStrings.get(R.string.l10n_lit_b64c0a86d6, "要查找的字面文本，不是正则表达式。"), 500).put("minLength", 1))
            .put("glob", text(AppStrings.get(R.string.l10n_lit_d8de426f7e, "相对于目录的文件模式，默认 **/*。"), 500))
            .put("limit", integer(AppStrings.get(R.string.l10n_lit_a4e1751428, "最多返回匹配条数，默认 50。"), 1, 200))
            .put("cursor", text(AppStrings.get(R.string.l10n_lit_0adfcfbdf6, "上次查询返回的续查游标，保持所有查询条件不变。"), FileToolSearch.MAX_CURSOR_CHARS))
            .put("case_sensitive", JSONObject().put("type", "boolean").put("default", true))
            .put("include_hidden", JSONObject().put("type", "boolean").put("default", false)), listOf("query")))
    }

    private fun properties(): JSONObject = JSONObject()
        .put("environment", JSONObject().put("type", "string").put("enum", JSONArray(listOf("android", "linux")))
            .put("description", AppStrings.get(R.string.l10n_lit_4a3e4e82e1, "路径所属环境（默认 android；Linux 路径必传 linux，勿用宿主 rootfs 路径）。")))
        .put("identity", JSONObject().put("type", "string").put("enum", JSONArray(listOf("user", "root")))
            .put("description", AppStrings.get(R.string.l10n_lit_8d3bf8c197, "可选宿主身份（android 已授 Root 默认 root，否则 user；linux 由后端决定）。")))
        .put("cwd", text(AppStrings.get(R.string.l10n_lit_22770393ca, "可选工作目录，默认当前环境工作区。"), 4096))

    private fun path(): JSONObject = text(AppStrings.get(R.string.l10n_lit_9754a6dce0, "绝对或相对 cwd 的文件系统路径（不支持 content URI）。"), 4096)
    private fun revision(): JSONObject = text(AppStrings.get(R.string.l10n_lit_56973c797d, "上次返回的 revision（勿跨环境或身份混用）。"), 256)
    private fun text(description: String, max: Int): JSONObject = JSONObject().put("type", "string").put("description", description).put("maxLength", max)
    private fun integer(description: String, minimum: Int, maximum: Int? = null): JSONObject =
        JSONObject().put("type", "integer").put("description", description).put("minimum", minimum)
            .also { if (maximum != null) it.put("maximum", maximum) }

    private fun tool(name: String, description: String, properties: JSONObject, required: List<String>): JSONObject {
        val schema = JSONObject().put("type", "object").put("properties", properties)
            .put("additionalProperties", false).put("required", JSONArray(required))
        return AgentToolSchema.function(name, description, schema)
    }
}
