package top.brmc.devlib.conversation

import org.bukkit.conversations.Conversation
import org.bukkit.conversations.ConversationCanceller
import org.bukkit.conversations.ConversationContext
import top.brmc.devlib.Valid

/**
 * 简单的对话取消器
 * 如果玩家的消息与列表中的任意单词匹配，其对话将被取消
 */
class SimpleCanceller(cancelPhrases: MutableList<String>) : ConversationCanceller {
    /**
     * 触发对话取消的单词
     */
    private val cancelPhrases: MutableList<String>

    /**
     * 根据给定字符串创建一个新的对话取消器
     * 如果玩家的消息与列表中的任意单词匹配，其对话将被取消
     *
     * @param cancelPhrases
     */
    constructor(vararg cancelPhrases: String) : this(cancelPhrases.toMutableList())

    /**
     * 根据给定列表创建一个新的对话取消器
     * 如果玩家的消息与列表中的任意单词匹配，其对话将被取消
     *
     * @param cancelPhrases
     */
    init {
        Valid.checkBoolean(!cancelPhrases.isEmpty(), "Cancel phrases are empty for conversation cancel listener!")

        this.cancelPhrases = cancelPhrases
    }

    override fun setConversation(conversation: Conversation) {
    }

    /**
     * 监听取消短语，若匹配则退出
     */
    override fun cancelBasedOnInput(context: ConversationContext, input: String): Boolean {
        for (phrase in this.cancelPhrases) if (input.equals(phrase, ignoreCase = true)) return true

        return false
    }

    override fun clone(): ConversationCanceller {
        return SimpleCanceller(this.cancelPhrases)
    }
}
