package top.brmc.devlib.conversation

import java.util.regex.Pattern
import org.bukkit.conversations.ConversationAbandonedEvent
import org.bukkit.conversations.ConversationContext
import org.bukkit.conversations.Prompt
import org.bukkit.entity.Player
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.exception.FoException

/**
 * 表示菜单中用于创建新对象的简单提示。
 *
 * @param T
 */
abstract class CreatePrompt<T> protected constructor(objectName: String) : SimplePrompt(false) {
    /**
     * 我们要创建的对象类型，例如 "region"、"Boss" 等。这不是实际的名称。
     */
    private val objectName: String

    /**
     * Boss 的名称、区域的名称等。
     */
    private var name: String? = null

    /**
     * 创建一个新提示
     *
     * @param objectName
     */
    init {
        this.objectName = objectName
    }

    /* ------------------------------------------------------------------------------- */ /* Core functions */ /* ------------------------------------------------------------------------------- */
    /**
     * 根据给定名称创建对象。
     *
     * @param name
     * @return
     */
    protected abstract fun create(name: String): T

    /**
     * 按名称返回已存在的对象，用于防止对象重复
     *
     * @param name
     * @return
     */
    protected abstract fun findByName(name: String): String?

    /**
     * 向玩家显示菜单
     *
     * @param player
     * @param createdItem
     */
    protected abstract fun onCreateFinish(player: Player, createdItem: T)

    /**
     * 名称中是否允许空格？
     *
     * @return
     */
    protected fun allowSpaces(): Boolean {
        return false
    }

    /* ------------------------------------------------------------------------------- */ /* Final methods */ /* ------------------------------------------------------------------------------- */
    /**
     * @see top.brmc.devlib.conversation.SimplePrompt.getPrompt
     */
    protected override fun getPrompt(context: ConversationContext): String {
        return "Please type your " + this.objectName + " name to chat to create it. Use English only alphabet."
    }

    /**
     * @see top.brmc.devlib.conversation.SimplePrompt.isInputValid
     */
    protected override fun isInputValid(context: ConversationContext, input: String): Boolean {
        if (input.contains(" ") && !this.allowSpaces()) return false

        return ENGLISH_ONLY_PATTERN.matcher(input)
            .matches() && input.length >= 3 && input.length <= 24 && this.findByName(input) == null
    }

    /**
     * @see top.brmc.devlib.conversation.SimplePrompt.getFailedValidationText
     */
    protected override fun getFailedValidationText(context: ConversationContext, invalidInput: String): String {
        val existing: String? = this.findByName(invalidInput)
        val name: String = ChatUtil.capitalize(this.objectName)

        if (existing != null) return name.toString() + " named '" + existing + "' already exists!"

        if (invalidInput.length < 3) return name.toString() + " name must be at least 3 letters long!"

        if (invalidInput.length > 24) return name.toString() + " name cannot be longer than 24 letters!"

        return name.toString() + " name contains invalid letters! Use English only alphabet without spaces."
    }

    /**
     * @see org.bukkit.conversations.ValidatingPrompt.acceptValidatedInput
     */
    protected override fun acceptValidatedInput(context: ConversationContext, input: String): Prompt? {
        this.name = input

        return END_OF_CONVERSATION
    }

    /**
     * @see top.brmc.devlib.conversation.SimplePrompt.onConversationEnd
     */
    override fun onConversationEnd(conversation: SimpleConversation, event: ConversationAbandonedEvent) {
        if (event.gracefulExit()) {
            val name = this.name
                ?: throw FoException("Prompt failed to carry " + this.objectName + " name")

            this.onCreateFinish(this.getPlayer(event.getContext()), this.create(name))
        }
    }

    companion object {
        /**
         * 有效的名称模式。
         */
        private val ENGLISH_ONLY_PATTERN: Pattern = Pattern.compile("^[a-zA-Z0-9_ ]+$")
    }
}
