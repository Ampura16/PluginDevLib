package top.brmc.devlib.conversation

import java.util.function.Consumer
import org.bukkit.conversations.ConversationContext
import org.bukkit.conversations.Prompt
import org.bukkit.entity.Player
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 只接受整数或小数的提示
 */
open class SimpleDecimalPrompt : SimplePrompt {
    /**
     * 可以直接在构造器中设置的问题
     */
    private var question: String? = null

    /**
     * 输入数字后执行的操作
     */
    private var successAction: Consumer<Double>? = null

    /**
     * 创建一个只带问题的新提示
     *
     * @param question
     */
    constructor(question: String) : this(question, null)

    /**
     * 菜单问题
     * @see top.brmc.devlib.conversation.SimplePrompt.getPrompt
     */
    protected override fun getPrompt(ctx: ConversationContext): String {
        return this.question
            ?: throw FoException("Please either call setQuestion or override getPrompt")
    }

    /**
     * 若输入是有效数字则返回 true
     * @see top.brmc.devlib.conversation.SimplePrompt.isInputValid
     */
    protected override fun isInputValid(context: ConversationContext, input: String): Boolean {
        return Valid.isDecimal(input)
    }

    /**
     * 输入不是数字时显示的消息
     * @see top.brmc.devlib.conversation.SimplePrompt.getFailedValidationText
     */
    protected override fun getFailedValidationText(context: ConversationContext, invalidInput: String): String {
        return SimpleLocalization.Commands.INVALID_NUMBER.replace("{input}", invalidInput)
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
        return this.acceptValidatedInput(context, java.lang.Double.parseDouble(input))
    }

    /**
     * 输入数字后执行的操作
     *
     * @param context
     * @param input
     * @return 下一个提示，或返回 [Prompt.END_OF_CONVERSATION]（实际上就是 null）以退出
     */
    protected fun acceptValidatedInput(context: ConversationContext, input: Double): Prompt {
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
    protected open fun onValidatedInput(context: ConversationContext, input: Double) {
    }

    constructor()

    constructor(question: String, successAction: Consumer<Double>?) {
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
     * 输入数字后执行的操作
     */
    protected fun setSuccessAction(successAction: Consumer<Double>?) {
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
        fun show(player: Player, question: String, successAction: Consumer<Double>) {
            SimpleDecimalPrompt(question, successAction).show(player)
        }
    }
}
