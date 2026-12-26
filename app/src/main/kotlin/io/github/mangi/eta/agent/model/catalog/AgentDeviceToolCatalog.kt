package io.github.mangi.eta.agent.model.catalog

import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.R

import io.github.mangi.eta.agent.tool.AgentConsolidatedTools
import io.github.mangi.eta.agent.tool.ToolRiskGroup
import io.github.mangi.eta.agent.tool.device.SystemStateControls
import org.json.JSONArray
import org.json.JSONObject

/** 常用设备能力的结构化 schema；按风险组决定是否向模型公开。 */
internal object AgentDeviceToolCatalog {
    fun appendTo(
        tools: JSONArray,
        directTools: Boolean,
        sensitiveReadTools: Boolean,
        sensitiveActionTools: Boolean,
    ) {
        appendConsolidatedTools(
            tools = tools,
            directTools = directTools,
            sensitiveReadTools = sensitiveReadTools,
            sensitiveActionTools = sensitiveActionTools,
        )
        if (sensitiveReadTools) {
            AgentPersonalSearchToolCatalog.appendTo(tools)
        }
    }

    private fun appendConsolidatedTools(
        tools: JSONArray,
        directTools: Boolean,
        sensitiveReadTools: Boolean,
        sensitiveActionTools: Boolean,
    ) {
        fun isRiskAllowed(group: ToolRiskGroup): Boolean = when (group) {
            ToolRiskGroup.DIRECT -> directTools
            ToolRiskGroup.SENSITIVE_READ -> sensitiveReadTools
            ToolRiskGroup.SENSITIVE_ACTION -> sensitiveActionTools
        }
        listOf(
            deviceInfoSchema(),
            deviceControlSchema(),
            calendarSchema(),
            alarmSchema(),
            noteSchema(),
            personalSearchSchema(),
            personalActivitySchema(),
            readCredentialsSchema(),
        ).forEach { schema ->
            AgentConsolidatedTools.filterTool(schema) { member ->
                isRiskAllowed(member.riskGroup)
            }?.let(tools::put)
        }
    }

    private fun deviceInfoSchema(): JSONObject = strictFunction(
        name = AgentConsolidatedTools.DEVICE_INFO.name,
        description = AppStrings.get(R.string.l10n_lit_35e79c49a7, "读取设备状态、网络、应用详情、硬件开关、显示/声音、进程排行、系统设置或系统日志。") +
            AppStrings.get(R.string.l10n_lit_dfb1239221, "按 target 选择查询项并只传对应参数：app 传 package_name；switch 传 switch_target；") +
            AppStrings.get(R.string.l10n_lit_0a14ba89a5, "setting 传 namespace+key；top_memory/top_storage 可传 limit；logcat 可传过滤与采样参数。"),
        properties = properties(
            "target" to enumString(
                AppStrings.get(R.string.l10n_lit_3c76c28ef6, "查询项：status 电池/内存/存储/系统；network 联网与当前 Wi‑Fi（不含密码）；app 指定应用版本/权限；") +
                    AppStrings.get(R.string.l10n_lit_b417d8a12f, "flashlight 手电筒；display 亮度/旋转/息屏；sound 音量/响铃/勿扰；switch 系统开关；") +
                    AppStrings.get(R.string.l10n_lit_2963df94fb, "hotspot 个人热点；top_memory 内存排行；top_storage 存储排行；setting 读 Android Settings；logcat 读系统日志。"),
                *AgentConsolidatedTools.DEVICE_INFO.selectors.toTypedArray(),
            ),
            "package_name" to string(AppStrings.get(R.string.l10n_lit_746319a862, "target=app 时的精确 Android 包名"), 255),
            "permission_offset" to integer(AppStrings.get(R.string.l10n_lit_ce69a37ef4, "target=app 时请求权限列表起始索引，默认 0"), 0, Int.MAX_VALUE),
            "permission_limit" to integer(AppStrings.get(R.string.l10n_lit_c5d0d5c2d0, "target=app 时最多返回权限数量，默认 100"), 1, 200),
            "switch_target" to JSONObject()
                .put("type", "string")
                .put("enum", JSONArray(SystemStateControls.targets))
                .put("description", AppStrings.get(R.string.l10n_lit_3148a77ed4, "target=switch 时要查询的系统开关")),
            "limit" to integer(AppStrings.get(R.string.l10n_lit_43dcd24791, "target=top_memory/top_storage 时最多返回数量，默认 10"), 1, 30),
            "namespace" to enumString(AppStrings.get(R.string.l10n_lit_216d767545, "target=setting 时的设置命名空间"), "system", "secure", "global"),
            "key" to string(AppStrings.get(R.string.l10n_lit_91fe6c8210, "target=setting 时的精确设置键"), 200),
            "user_id" to userId(),
            "query" to string(AppStrings.get(R.string.l10n_lit_3b7c4c40c7, "target=logcat 时的可选过滤文本"), 200),
            "max_lines" to integer(AppStrings.get(R.string.l10n_lit_dc2cb6c7fd, "target=logcat 时最多返回匹配行数，默认 200；另有总字符上限"), 1, 500),
            "scan_lines" to integer(AppStrings.get(R.string.l10n_lit_adbd3f950b, "target=logcat 时最多采集的最近日志行数，默认 2000"), 1, 10_000),
            "pid" to integer(AppStrings.get(R.string.l10n_lit_9afb949605, "target=logcat 时仅采集此进程 PID"), 1, Int.MAX_VALUE),
            "tag" to string(AppStrings.get(R.string.l10n_lit_e0f6d7eda8, "target=logcat 时的精确日志 tag"), 100)
                .put("pattern", "^[A-Za-z0-9_.-]{1,100}$"),
            "level" to enumString(AppStrings.get(R.string.l10n_lit_ba2d562d83, "target=logcat 时的最低日志级别，默认 V"), "V", "D", "I", "W", "E", "F"),
            "buffer" to enumString(AppStrings.get(R.string.l10n_lit_a00d6e6413, "target=logcat 时的日志缓冲区，默认 default"), "main", "system", "crash", "events", "radio", "all", "default"),
            "since" to string(AppStrings.get(R.string.l10n_lit_7557f92110, "target=logcat 时的起始时间，带时区 ISO 8601 格式"), 64),
        ),
        "target",
    )

    private fun deviceControlSchema(): JSONObject = strictFunction(
        name = AgentConsolidatedTools.DEVICE_CONTROL.name,
        description = AppStrings.get(R.string.l10n_lit_12bab34450, "直接控制设备音量、媒体、手电筒、亮度、息屏、响铃、勿扰、热点、系统开关、系统设置或应用状态（停止/冻结/解冻），无需 GUI。") +
            AppStrings.get(R.string.l10n_lit_e7d911fb07, "多数修改会读回验证；返回 verified=false 或 unconfirmed 时先查状态，不要直接重放。"),
        properties = properties(
            "action" to enumString(
                AppStrings.get(R.string.l10n_lit_cdaf9271d0, "控制动作：volume 音量(stream+percent)；media 媒体(media_action)；flashlight 手电筒(enabled)；") +
                    AppStrings.get(R.string.l10n_lit_9046e82af3, "brightness 亮度(percent)；screen_timeout 息屏秒数(seconds)；sound_mode 响铃(mode)；") +
                    AppStrings.get(R.string.l10n_lit_25c74de2c9, "dnd 勿扰(mode)；hotspot 个人热点(enabled)；switch 系统开关(target+enabled)；") +
                    AppStrings.get(R.string.l10n_lit_bb8bf4c338, "setting 改 Android Settings(namespace+key+value)；app_state 停/冻/解冻应用(package_name+app_action)。"),
                *AgentConsolidatedTools.DEVICE_CONTROL.selectors.toTypedArray(),
            ),
            "stream" to enumString(AppStrings.get(R.string.l10n_lit_6f5a524a96, "action=volume 时的音量通道"), "media", "alarm", "ring", "notification", "voice_call", "system"),
            "percent" to integer(AppStrings.get(R.string.l10n_lit_eecfd99b0f, "action=volume/brightness 时的 0 到 100 百分比"), 0, 100),
            "media_action" to enumString(AppStrings.get(R.string.l10n_lit_6acd470253, "action=media 时的媒体动作"), "play", "pause", "play_pause", "next", "previous", "stop"),
            "enabled" to boolean(AppStrings.get(R.string.l10n_lit_969f6a9dc6, "action=flashlight/hotspot/switch 时 true 开启、false 关闭")),
            "seconds" to integer(AppStrings.get(R.string.l10n_lit_b2b7a67bf3, "action=screen_timeout 时的自动息屏秒数"), 15, 1800),
            "mode" to string(AppStrings.get(R.string.l10n_lit_4eaf2e8005, "action=sound_mode 为 normal/silent/vibrate；action=dnd 为 off/priority/alarms/silent"), 32),
            "target" to JSONObject()
                .put("type", "string")
                .put("enum", JSONArray(SystemStateControls.targets))
                .put("description", AppStrings.get(R.string.l10n_lit_6cd70c99c1, "action=switch 时的系统开关目标")),
            "namespace" to enumString(AppStrings.get(R.string.l10n_lit_fff2c54673, "action=setting 时的设置命名空间"), "system", "secure", "global"),
            "key" to string(AppStrings.get(R.string.l10n_lit_5987211b55, "action=setting 时的精确设置键"), 200),
            "value" to string(AppStrings.get(R.string.l10n_lit_7092847c17, "action=setting 时的新值"), 2_000),
            "package_name" to string(AppStrings.get(R.string.l10n_lit_e9feba590a, "action=app_state 时的精确 Android 包名"), 255),
            "app_action" to enumString(AppStrings.get(R.string.l10n_lit_2aee001f6a, "action=app_state 时的应用状态动作"), "force_stop", "freeze", "unfreeze"),
            "user_id" to userId(),
        ),
        "action",
    )

    private fun calendarSchema(): JSONObject {
        val batchItemSchema = JSONObject()
            .put("type", "object")
            .put(
                "properties",
                properties(
                    "title" to string(AppStrings.get(R.string.l10n_lit_6c21625359, "日程标题"), 200),
                    "start_time" to string(AppStrings.get(R.string.l10n_lit_e6bb93c2f1, "带偏移 ISO 8601 起始时间"), 64),
                    "end_time" to string(AppStrings.get(R.string.l10n_lit_c6646ecc8a, "带偏移 ISO 8601 结束时间"), 64),
                    "timezone" to string(AppStrings.get(R.string.l10n_lit_7747122eca, "IANA 时区，如 Asia/Shanghai"), 80),
                    "all_day" to boolean(AppStrings.get(R.string.l10n_lit_8386d8db48, "是否全天事件")),
                    "location" to string(AppStrings.get(R.string.trace_phone_field_location, "地点"), 500),
                    "description" to string(AppStrings.get(R.string.trace_phone_field_description, "说明"), 8_000),
                    "reminder_minutes" to JSONObject()
                        .put("type", "array")
                        .put("items", integer(AppStrings.get(R.string.l10n_lit_1d4a66e3a9, "提前提醒分钟数"), 0, 40_320))
                        .put("maxItems", 5)
                        .put("description", AppStrings.get(R.string.l10n_lit_511ae60d20, "提前提醒分钟数列表")),
                ),
            )
            .put("required", JSONArray(listOf("title", "start_time", "end_time")))
            .put("additionalProperties", false)
        return strictFunction(
            name = AgentConsolidatedTools.CALENDAR.name,
            description = AppStrings.get(R.string.l10n_lit_8bfaf5247b, "直接管理本机实时日历，不用 GUI。创建/修改/删除须使用实时接口返回的真实 calendar_id/event_id，") +
                AppStrings.get(R.string.l10n_lit_f60bafd35e, "不得使用历史索引 ref；结果未确认或超时时先查询，不要重复创建。"),
            properties = properties(
                "action" to enumString(
                    AppStrings.get(R.string.l10n_lit_85896bc30f, "动作：list_calendars 列出可写日历；search 检索日程（时间窗口须同时传 start_time/end_time，最多 366 天）；") +
                        AppStrings.get(R.string.l10n_lit_248f1bad14, "read 按 event_id 读详情；create 创建单条（全天事件用 UTC 零点与排他结束零点）；") +
                        AppStrings.get(R.string.l10n_lit_95f1c1a235, "batch_create 批量创建（最多 30 条）；update 修改单条（改时间须同时传起止时间，不修改重复事件）；") +
                        AppStrings.get(R.string.l10n_lit_e1ee1964d5, "delete 删除（重复事件须传 scope=series）。"),
                    *AgentConsolidatedTools.CALENDAR.selectors.toTypedArray(),
                ),
                "calendar_id" to string(AppStrings.get(R.string.l10n_lit_7d17abc43c, "create/batch_create 可写日历 ID；仅一个日历时可省略"), 19),
                "event_id" to string(AppStrings.get(R.string.l10n_lit_10b7c58ce9, "read/update/delete 时的原始日程 ID"), 36),
                "title" to string(AppStrings.get(R.string.l10n_lit_db5d143329, "create(必填)/update 时的日程标题"), 200),
                "start_time" to string(AppStrings.get(R.string.l10n_lit_097f36b549, "带偏移 ISO 8601 起始时间（search 窗口或 create/update）"), 64),
                "end_time" to string(AppStrings.get(R.string.l10n_lit_ae1986d5ef, "带偏移 ISO 8601 结束时间（search 窗口或 create/update）"), 64),
                "timezone" to string(AppStrings.get(R.string.l10n_lit_7747122eca, "IANA 时区，如 Asia/Shanghai"), 80),
                "all_day" to boolean(AppStrings.get(R.string.l10n_lit_8386d8db48, "是否全天事件")),
                "location" to string(AppStrings.get(R.string.trace_phone_field_location, "地点"), 500),
                "description" to string(AppStrings.get(R.string.trace_phone_field_description, "说明"), 8_000),
                "reminder_minutes" to JSONObject()
                    .put("type", "array")
                    .put("items", integer(AppStrings.get(R.string.l10n_lit_1d4a66e3a9, "提前提醒分钟数"), 0, 40_320))
                    .put("maxItems", 5)
                    .put("description", AppStrings.get(R.string.l10n_lit_38bb88ef58, "create/update 提前提醒分钟数列表")),
                "events" to JSONObject()
                    .put("type", "array")
                    .put("minItems", 1)
                    .put("maxItems", 30)
                    .put("items", batchItemSchema)
                    .put("description", AppStrings.get(R.string.l10n_lit_99569f218c, "batch_create 时的日程列表（最多 30 条）")),
                "scope" to enumString(AppStrings.get(R.string.l10n_lit_16d81259f3, "delete 时的删除范围；重复事件须为 series"), "event", "series"),
                "query" to string(AppStrings.get(R.string.l10n_lit_71e2368d83, "search 时的可选关键词"), 200),
                "limit" to integer(AppStrings.get(R.string.l10n_lit_56dfd8f898, "search 最多返回条数"), 1, 30),
                "offset" to integer(AppStrings.get(R.string.l10n_lit_194fa8aba1, "search 分页起点"), 0, 10_000),
                "sort" to enumString(AppStrings.get(R.string.l10n_lit_bc6541bfaa, "search 排序方式"), "newest", "oldest"),
            ),
            "action",
        )
    }

    private fun alarmSchema(): JSONObject = strictFunction(
        name = AgentConsolidatedTools.ALARM.name,
        description = AppStrings.get(R.string.l10n_lit_f8652d8631, "直接管理时钟闹钟与计时器，不用 GUI。涉及相对时间时先调 get_current_context 换算本地时间；") +
            AppStrings.get(R.string.l10n_lit_64fa58564d, "修改/开关/删除须先通过 list_alarms 获取精确 alarm_id，不按模糊时间匹配；系统不接受直达创建时可能只打开时钟页面。"),
        properties = properties(
            "action" to enumString(
                AppStrings.get(R.string.l10n_lit_d3a6c9dda1, "动作：list_alarms 查看闹钟列表；list_timers 查看运行/暂停中的计时器；") +
                    AppStrings.get(R.string.l10n_lit_50a34bb051, "create_alarm 新建闹钟(hour+minute)；create_timer 新建计时器(duration_seconds)；") +
                    AppStrings.get(R.string.l10n_lit_3c4358a94d, "update_time 改时(alarm_id+hour+minute)；set_enabled 开关(alarm_id+enabled)；delete 删除(alarm_id)。"),
                *AgentConsolidatedTools.ALARM.selectors.toTypedArray(),
            ),
            "alarm_id" to string(AppStrings.get(R.string.l10n_lit_db025ec53d, "update_time/set_enabled/delete 时的原始闹钟 ID"), 36),
            "hour" to integer(AppStrings.get(R.string.l10n_lit_8e7dd844f2, "本地小时 0–23（create_alarm/update_time 必填，list_alarms 可选筛选）"), 0, 23),
            "minute" to integer(AppStrings.get(R.string.l10n_lit_74505fa593, "分钟 0–59（create_alarm/update_time 必填，list_alarms 可选筛选）"), 0, 59),
            "label" to string(AppStrings.get(R.string.l10n_lit_dec0581f88, "create_alarm/create_timer 时的标签，最多 100 字"), 100),
            "repeat_days" to stringArray(
                AppStrings.get(R.string.l10n_lit_b9a0908b95, "create_alarm 重复星期；省略表示仅下一次"),
                "mon", "tue", "wed", "thu", "fri", "sat", "sun",
            ),
            "vibrate" to boolean(AppStrings.get(R.string.l10n_lit_b8d02cdafc, "create_alarm 是否振动，默认 true")),
            "duration_seconds" to integer(AppStrings.get(R.string.l10n_lit_9407904491, "create_timer 计时秒数，1 到 86400"), 1, 86_400),
            "enabled" to boolean(AppStrings.get(R.string.l10n_lit_fff2822bd0, "set_enabled 目标开关状态")),
            "enabled_only" to boolean(AppStrings.get(R.string.l10n_lit_c3a3cb9eaa, "list_alarms 是否只返回已启用闹钟，默认 true")),
            "query" to string(AppStrings.get(R.string.l10n_lit_c15111b87c, "list_alarms 可选标签关键词"), 200),
            "offset" to integer(AppStrings.get(R.string.l10n_lit_337146d299, "list_alarms 分页起点"), 0, 10_000),
            "limit" to integer(AppStrings.get(R.string.l10n_lit_952576197a, "list_alarms/list_timers 最多返回数量，默认 20"), 1, 50),
        ),
        "action",
    )

    private fun noteSchema(): JSONObject = strictFunction(
        name = AgentConsolidatedTools.NOTE.name,
        description = AppStrings.get(R.string.l10n_lit_70a103dc45, "管理 ColorOS 系统便签。search 优先原始来源，不可读时回退历史索引（需最新状态传 current_only=true）；") +
            AppStrings.get(R.string.l10n_lit_9fc9568cfb, "read/delete 须使用原始 note_id UUID，不得使用历史索引 ref；create 未确认时勿重复创建；delete 为移入回收站。"),
        properties = properties(
            "action" to enumString(
                AppStrings.get(R.string.l10n_lit_13b11ca92b, "动作：search 检索便签；read 按 note_id 读正文；create 创建便签(content)；delete 按 note_id 移入回收站。"),
                *AgentConsolidatedTools.NOTE.selectors.toTypedArray(),
            ),
            "note_id" to string(AppStrings.get(R.string.l10n_lit_2f53eb6f6e, "read/delete 时的原始便签 UUID"), 36),
            "title" to string(AppStrings.get(R.string.l10n_lit_bd0a337da8, "create 时的可选标题"), 200),
            "content" to string(AppStrings.get(R.string.l10n_lit_1fe06d2280, "create 时的便签正文"), 20_000),
            "query" to string(AppStrings.get(R.string.l10n_lit_71e2368d83, "search 时的可选关键词"), 200),
            "start_time" to string(AppStrings.get(R.string.l10n_lit_cde0b8666c, "search 包含的起始时间，带偏移 ISO 8601"), 64),
            "end_time" to string(AppStrings.get(R.string.l10n_lit_08a8869eb1, "search 不包含的结束时间，带偏移 ISO 8601"), 64),
            "limit" to integer(AppStrings.get(R.string.l10n_lit_56dfd8f898, "search 最多返回条数"), 1, 30),
            "offset" to integer(AppStrings.get(R.string.l10n_lit_194fa8aba1, "search 分页起点"), 0, 10_000),
            "sort" to enumString(AppStrings.get(R.string.l10n_lit_bc6541bfaa, "search 排序方式"), "newest", "oldest"),
            "current_only" to boolean(AppStrings.get(R.string.l10n_lit_e926430a3c, "search 时仅使用当前原始便签来源，不回退历史索引")),
        ),
        "action",
    )

    private fun personalSearchSchema(): JSONObject = strictFunction(
        name = AgentConsolidatedTools.PERSONAL_SEARCH.name,
        description = AppStrings.get(R.string.l10n_lit_2f46798483, "检索手机多源个人数据（按 source 选择数据源）。通知类：notification_history 查近 7 天全部通知历史") +
            AppStrings.get(R.string.l10n_lit_359516bb59, "（含已划掉，了解近期消息优先），active_notifications 仅查此刻状态栏残留。") +
            AppStrings.get(R.string.l10n_lit_93a2314933, "历史索引源返回 ref 可传给 read_personal_item 读详情；不读取 Agent 的 MEMORY.md（用 memory_get），日程和便签请用 calendar/note。"),
        properties = properties(
            "source" to enumString(
                AppStrings.get(R.string.l10n_lit_6bb8940bb8, "数据源：notification_history 近7天通知历史；active_notifications 当前状态栏通知；messages 短信；contacts 联系人；") +
                    AppStrings.get(R.string.l10n_lit_1103764ade, "call_history 通话；media 相册图片（match=content 按图意查历史，不读图片本身）；audio 音频；recordings 媒体库录音；") +
                    AppStrings.get(R.string.l10n_lit_afd345f698, "files 共享文件（match=content 查内容索引）；downloads 下载；clipboard_history 剪贴板；") +
                    AppStrings.get(R.string.l10n_lit_fb04084a05, "qq_chat_images/wechat_chat_images 聊天图片缓存；coloros_recordings/recording_summaries ColorOS 录音与转写摘要；") +
                    AppStrings.get(R.string.l10n_lit_9fe46c2604, "system_memories 小布记忆；saved_places 收藏地点；personal_orders 订单（外卖/快递/票券）；") +
                    AppStrings.get(R.string.l10n_lit_1f6b047c4d, "bills 账单；todos/calendar_todos 待办；memory_collections 记忆合集；daily_events 生活事件；flights/hotels/trains 行程预订。"),
                *AgentConsolidatedTools.PERSONAL_SEARCH.selectors.toTypedArray(),
            ),
            "query" to string(AppStrings.get(R.string.l10n_lit_7b48a1733f, "可选关键词"), 200),
            "package_name" to string(AppStrings.get(R.string.l10n_lit_113ca4fda0, "notification_history/active_notifications 时的可选精确包名过滤"), 255),
            "max_age_hours" to integer(AppStrings.get(R.string.l10n_lit_59cbfdf2e8, "notification_history 回溯小时数，默认 24"), 1, 168),
            "start_time" to string(AppStrings.get(R.string.l10n_lit_4160cf538b, "包含的起始时间，带偏移 ISO 8601（适用于支持时间筛选的数据源）"), 64),
            "end_time" to string(AppStrings.get(R.string.l10n_lit_5a1ad2c89f, "不包含的结束时间，带偏移 ISO 8601"), 64),
            "limit" to integer(AppStrings.get(R.string.l10n_lit_32f8d65f2a, "最多返回条数"), 1, 50),
            "offset" to integer(AppStrings.get(R.string.l10n_lit_6a6ea737e6, "分页起点（支持分页的索引源）"), 0, 10_000),
            "sort" to enumString(AppStrings.get(R.string.l10n_lit_a329bec803, "排序方式（支持排序的索引源）"), "newest", "oldest"),
            "match" to enumString(AppStrings.get(R.string.l10n_lit_7383b1b993, "media/files 时 name 查当前文件名，content 查历史内容索引"), "name", "content"),
        ),
        "source",
    )

    private fun personalActivitySchema(): JSONObject = strictFunction(
        name = AgentConsolidatedTools.PERSONAL_ACTIVITY.name,
        description = AppStrings.get(R.string.l10n_lit_65669d7dec, "读取手机个人活动统计、健康汇总、最近位置或当前设备环境状态。"),
        properties = properties(
            "kind" to enumString(
                AppStrings.get(R.string.l10n_lit_1c1c06b99b, "类型：app_usage 按前台时长汇总应用使用；recent_apps 最近打开应用时间顺序；") +
                    AppStrings.get(R.string.l10n_lit_9b4dcd6d2e, "health 步数/睡眠/运动/心率/体重/血氧汇总；location 系统已有最近位置（不主动唤醒 GPS）；") +
                    AppStrings.get(R.string.l10n_lit_759787912b, "environment 锁屏/勿扰/铃声/音频输出与外接显示器。"),
                *AgentConsolidatedTools.PERSONAL_ACTIVITY.selectors.toTypedArray(),
            ),
            "max_age_hours" to integer(AppStrings.get(R.string.l10n_lit_9e3e310e8a, "app_usage/recent_apps 回溯小时数，默认 24"), 1, 168),
            "package_name" to string(AppStrings.get(R.string.l10n_lit_8fb9d7bcee, "recent_apps 可选精确包名过滤"), 255),
            "days" to integer(AppStrings.get(R.string.l10n_lit_ae57519e86, "health 汇总最近天数，默认 7"), 1, 30),
            "limit" to integer(AppStrings.get(R.string.l10n_lit_4cfaa4cbc8, "app_usage/recent_apps 最多返回数量，默认 20"), 1, 50),
        ),
        "kind",
    )

    private fun readCredentialsSchema(): JSONObject = strictFunction(
        name = AgentConsolidatedTools.READ_CREDENTIALS.name,
        description = AppStrings.get(R.string.l10n_lit_554093ee6e, "读取设备敏感凭据：最近短信中的 4–8 位验证码（不含完整正文），或手机已保存的 Wi‑Fi 名称与密码。"),
        properties = properties(
            "kind" to enumString(
                AppStrings.get(R.string.l10n_lit_baf1901dbd, "类型：sms_code 提取最近短信验证码；wifi 读取已保存 Wi‑Fi 密码。"),
                *AgentConsolidatedTools.READ_CREDENTIALS.selectors.toTypedArray(),
            ),
            "max_age_minutes" to integer(AppStrings.get(R.string.l10n_lit_831f212765, "kind=sms_code 时检查多少分钟内的短信，默认 10"), 1, 1_440),
            "ssid" to string(AppStrings.get(R.string.l10n_lit_8c8eb7e3f0, "kind=wifi 时可选精确 Wi‑Fi 名称"), 128),
            "limit" to integer(AppStrings.get(R.string.l10n_lit_aee9a05649, "kind=wifi 时最多返回数量，默认 20"), 1, 50),
        ),
        "kind",
    )

    private fun strictFunction(
        name: String,
        description: String,
        properties: JSONObject,
        vararg required: String,
    ): JSONObject =
        AgentToolSchema.function(
            name = name,
            description = description,
            parameters = JSONObject()
                .put("type", "object")
                .put("properties", properties)
                .put("required", JSONArray(required.toList()))
                .put("additionalProperties", false),
        )

    private fun properties(vararg entries: Pair<String, JSONObject>): JSONObject =
        JSONObject().also { target -> entries.forEach { (name, schema) -> target.put(name, schema) } }

    private fun string(description: String, maxLength: Int? = null): JSONObject =
        JSONObject()
            .put("type", "string")
            .put("description", description)
            .also { schema -> maxLength?.let { schema.put("maxLength", it) } }

    private fun boolean(description: String): JSONObject =
        JSONObject().put("type", "boolean").put("description", description)

    private fun userId(): JSONObject =
        integer(AppStrings.get(R.string.l10n_lit_c42c129389, "Android 用户编号，默认 Eta 所属用户；其他用户或工作资料返回 USER_SCOPE_UNSUPPORTED"), 0, Int.MAX_VALUE)

    private fun integer(description: String, minimum: Int, maximum: Int): JSONObject =
        JSONObject()
            .put("type", "integer")
            .put("minimum", minimum)
            .put("maximum", maximum)
            .put("description", description)

    private fun enumString(description: String, vararg values: String): JSONObject =
        string(description).put("enum", JSONArray(values.toList()))

    private fun stringArray(description: String, vararg values: String): JSONObject =
        JSONObject()
            .put("type", "array")
            .put("items", enumString(description, *values))
            .put("uniqueItems", true)
            .put("maxItems", 7)
            .put("description", description)
}
