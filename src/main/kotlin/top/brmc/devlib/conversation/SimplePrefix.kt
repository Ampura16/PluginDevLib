package top.brmc.devlib.conversation

import org.bukkit.conversations.ConversationContext
import org.bukkit.conversations.ConversationPrefix
import top.brmc.devlib.Common

/**
 * 使用静态字符串的简单对话前缀
 */
class SimplePrefix(prefix: String) : ConversationPrefix {
    /**
     * 对话前缀
     */
    private val prefix: String

    override fun getPrefix(context: ConversationContext): String {
        return Common.colorize(this.prefix)
    }

    init {
        this.prefix = prefix
    }

    /**
     * 对话前缀
     */
    fun getPrefix(): String {
        return this.prefix
    }
}
