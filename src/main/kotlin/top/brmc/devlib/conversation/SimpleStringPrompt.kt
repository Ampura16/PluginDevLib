package top.brmc.devlib.conversation

import java.util.function.Consumer
import org.bukkit.conversations.ConversationContext
import org.bukkit.conversations.Prompt
import org.bukkit.entity.Player
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 校验文本答案的提示。
 */
open class SimpleStringPrompt : SimplePrompt {
    /**
     * 可以直接在构造器中设置的问题
     */
    private var question: String? = null

    /**
     * 输入有效文本后执行的操作
     */
    private var successAction: Consumer<String>? = null

    /**
     * 创建一个只带问题的新提示
     *
     * @param question
     */
    constructor(question: String) : this(question, null)

    /**
     * 创建一个新的简单提示，可选择是否返回上一个菜单
     *
     * @param openMenu
     */
    constructor(openMenu: Boolean) : super(openMenu)

    /**
     * 菜单问题
     * @see top.brmc.devlib.conversation.SimplePrompt.getPrompt
     */
    protected override fun getPrompt(ctx: ConversationContext): String {
        return this.question
            ?: throw FoException("Please either call setQuestion or override getPrompt")
    }

    /**
     * 若输入不为空则返回 true，建议覆盖此方法
     * @see top.brmc.devlib.conversation.SimplePrompt.isInputValid
     */
    protected override fun isInputValid(context: ConversationContext, input: String): Boolean {
        return !input.isEmpty()
    }

    /**
     * 输入不是数字时显示的消息
     * @see top.brmc.devlib.conversation.SimplePrompt.getFailedValidationText
     */
    protected override fun getFailedValidationText(context: ConversationContext, invalidInput: String): String {
        return SimpleLocalization.Commands.INVALID_STRING.replace("{input}", invalidInput)
    }

    /**
     * 解析输入
     * @see org.bukkit.conversations.ValidatingPrompt.acceptValidatedInput
     */
    protected override fun acceptValidatedInput(context: ConversationContext, input: String): Prompt? {
        if (context == null) {
            throw NullPointerException("context is marked non-null but is null")
        }
        if (input == null) {
            throw NullPointerException("input is marked non-null but is null")
        }
        val successAction = this.successAction
        if (successAction != null) successAction.accept(input) else this.onValidatedInput(context, input)
        return Prompt.END_OF_CONVERSATION
    }

    /**
     * 如果你只需要单个问题的提示且已到达结尾，请覆盖此方法
     *
     * @param context
     * @param input
     */
    protected open fun onValidatedInput(context: ConversationContext, input: String) {
    }

    constructor()

    constructor(question: String, successAction: Consumer<String>?) {
        this.question = question
        this.successAction = successAction
    }

    /**
     * 可以直接在构造器中设置的问题
     */
    protected fun setQuestion(question: String?) {
        this.question = question
    }

    /**
     * 输入有效文本后执行的操作
     */
    protected fun setSuccessAction(successAction: Consumer<String>?) {
        this.successAction = successAction
    }

    companion object {
        /**
         * 向玩家显示问题并绑定操作
         *
         * @param player
         * @param question
         * @param successAction
         */
        @JvmStatic
        fun show(player: Player, question: String, successAction: Consumer<String>) {
            SimpleStringPrompt(question, successAction).show(player)
        }
    }
}
