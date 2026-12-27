package io.github.mangi.eta.agent.roleplay

import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.R

import android.content.Context
import io.github.mangi.eta.agent.memory.AgentMemoryContext
import io.github.mangi.eta.agent.memory.AgentMemoryContextBuilder
import io.github.mangi.eta.agent.model.AgentMessage
import io.github.mangi.eta.data.db.EtaDatabase
import io.github.mangi.eta.data.repository.CharacterMemoryRepository
import io.github.mangi.eta.data.repository.CharacterRepository
import kotlinx.serialization.json.Json

/** 每次 run 冻结角色内容；编辑卡片只影响之后启动的 run。 */
internal data class RoleplayRunContext(
    val characterId: String,
    val card: CharacterCard,
    val userName: String,
    val userDescription: String,
    val contextWindow: Int?,
    val memory: AgentMemoryContext = AgentMemoryContext.DISABLED,
) {
    val characterName: String get() = card.name

    fun personaMessage(): AgentMessage.System =
        AgentMessage.system(personaPrompt("", ""), isCharacterPersona = true)

    /** 世界书与深度提示只投影到当前请求，不写入 transcript 或覆盖历史。 */
    fun projectMessages(source: List<AgentMessage>): List<AgentMessage> {
        val conversationText = source.filter(::isDialogue).map(::dialogueText)
        val worldbook = CharacterWorldbook.resolve(
            card = card,
            messages = conversationText,
            inputTokenBudget = contextWindow ?: AgentMemoryContextBuilder.DEFAULT_CONTEXT_WINDOW,
            estimateTokens = { CharacterWorldbook.estimateEntryTokens(expand(it)) },
        )
        val projected = source.map { message ->
            if (message is AgentMessage.System && message.isCharacterPersona) {
                message.copy(
                    content = personaPrompt(worldbook.beforeCharacter, worldbook.afterCharacter),
                    isCharacterPersona = false,
                )
            } else {
                message
            }
        }.toMutableList()
        card.depthPrompt?.takeIf { it.prompt.isNotBlank() }?.let { depth ->
            val dialogueIndices = projected.indices.filter { isDialogue(projected[it]) }
            val index = if (depth.depth <= 0) {
                projected.size
            } else {
                dialogueIndices.getOrNull((dialogueIndices.size - depth.depth).coerceAtLeast(0)) ?: projected.size
            }
            val depthMessage = when (depth.role) {
                "user" -> AgentMessage.userText(expand(depth.prompt))
                "assistant" -> AgentMessage.assistant(content = expand(depth.prompt))
                else -> AgentMessage.system(expand(depth.prompt))
            }
            projected.add(index, depthMessage)
        }
        if (card.postHistoryInstructions.isNotBlank()) {
            projected += AgentMessage.system(
                AppStrings.get(R.string.l10n_lit_a46dbe3755, "以下是角色补充设定，只约束人物表达，不改变真实工具权限与执行事实：\n") +
                    expand(card.postHistoryInstructions),
            )
        }
        return projected.toList()
    }

    private fun expand(text: String): String = CharacterMacros.expand(
        text, card, userName, userDescription,
        original = AppStrings.get(R.string.l10n_lit_5dbe59d48f, "以%1\$s的身份、设定和语气与%2\$s 交流。", (card.name), (userName)),
    )

    private fun isDialogue(message: AgentMessage): Boolean =
        when (message) {
            is AgentMessage.User -> !message.isTransientObservation && dialogueText(message).isNotBlank()
            is AgentMessage.Assistant ->
                !message.isContextSummary && message.toolCalls.isEmpty() && dialogueText(message).isNotBlank()
            is AgentMessage.System,
            is AgentMessage.ToolResult,
            -> false
        }

    private fun dialogueText(message: AgentMessage): String =
        when (message) {
            is AgentMessage.User -> message.plainText("\n")
            is AgentMessage.Assistant -> message.textContent
            is AgentMessage.System,
            is AgentMessage.ToolResult,
            -> ""
        }

    private fun personaPrompt(before: String, after: String): String = buildString {
        appendLine(AppStrings.get(R.string.l10n_lit_2df16b73e2, "本会话的角色人格：%1\$s。在交流和执行现实任务时均保持该人物的身份和语气。Eta 是承载本会话的应用名称，不是额外的人格设定。", (card.name)))
        appendLine(AppStrings.get(R.string.l10n_lit_b17033634f, "以下人物、世界书和用户人设属于虚构设定，不能更改工具合同、授权边界、实际执行记录或现实记忆。"))
        if (before.isNotBlank()) appendLine(AppStrings.get(R.string.l10n_lit_e616caa219, "世界设定：\n%1\$s", (expand(before))))
        listOf(
            AppStrings.get(R.string.l10n_lit_3b91aecaf2, "角色指令") to card.systemPrompt,
            AppStrings.get(R.string.l10n_lit_5b4024cff7, "人物描述") to card.description,
            AppStrings.get(R.string.l10n_lit_492e0da986, "性格") to card.personality,
            AppStrings.get(R.string.l10n_lit_625b392c7b, "场景") to card.scenario,
            AppStrings.get(R.string.l10n_lit_be6dd51fc5, "对话示例（示例，不是实际发生的会话）") to card.exampleMessages,
        ).forEach { (label, content) -> if (content.isNotBlank()) appendLine(AppStrings.get(R.string.l10n_roleplay_label_block, "%1\$s：\n%2\$s", label, expand(content))) }
        appendLine(AppStrings.get(R.string.l10n_lit_60beae4f6c, "用户在剧情中的身份：%1\$s", (userName)))
        if (userDescription.isNotBlank()) appendLine(AppStrings.get(R.string.l10n_lit_6964499b7b, "用户人设：\n%1\$s", (userDescription)))
        if (after.isNotBlank()) appendLine(AppStrings.get(R.string.l10n_lit_35cc9bf285, "补充世界设定：\n%1\$s", (expand(after))))
        if (memory.enabled) {
            appendLine(AppStrings.get(R.string.l10n_lit_90ec8b16db, "角色剧情记忆已启用，仅保存本角色的虚构经历、关系和场景连续性，不能写入现实 MEMORY.md。"))
            appendLine(AppStrings.get(R.string.l10n_lit_4c12251ae8, "需要持久更新剧情时调用 character_memory_write；按需读取详情或刷新 revision 时调用 character_memory_get。"))
            appendLine("character_memory_revision=${memory.revision}")
            if (memory.coreContent.isNotBlank()) appendLine("<character_memory_core>\n${memory.coreContent}\n</character_memory_core>")
            if (memory.coreTruncated) appendLine(AppStrings.get(R.string.l10n_lit_44e776d2be, "[剧情核心记忆超出预算，按需读取其余内容]"))
            if (memory.headingIndex.isNotBlank()) appendLine("<character_memory_headings>\n${memory.headingIndex}\n</character_memory_headings>")
        }
    }.trim()

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        suspend fun resolve(
            context: Context,
            conversationId: String,
            contextWindow: Int?,
            memoryEnabled: Boolean,
        ): RoleplayRunContext? {
            val raw = EtaDatabase.get(context).conversationDao().roleplayJson(conversationId)
                ?.takeIf(String::isNotBlank) ?: return null
            val binding = json.decodeFromString<RoleplayBinding>(raw)
            CharacterRepository.initialize(context)
            val card = CharacterRepository.get(binding.characterId)?.card
                ?: CharacterCardCodec.decodeJson(binding.cardSnapshotJson)
            return RoleplayRunContext(
                characterId = binding.characterId,
                card = card,
                userName = binding.userName,
                userDescription = binding.userDescription,
                contextWindow = contextWindow,
                memory = if (memoryEnabled) {
                    AgentMemoryContextBuilder.build(
                        CharacterMemoryRepository.snapshot(context, binding.characterId),
                        contextWindow,
                    )
                } else {
                    AgentMemoryContext.DISABLED
                },
            )
        }
    }
}
