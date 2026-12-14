package top.brmc.devlib.conversation

import org.bukkit.conversations.Conversable
import org.bukkit.conversations.Conversation
import org.bukkit.conversations.ConversationAbandonedEvent
import org.bukkit.conversations.ConversationContext
import org.bukkit.conversations.ConversationPrefix
import org.bukkit.conversations.Prompt
import org.bukkit.conversations.ValidatingPrompt
import org.bukkit.entity.Player
import top.brmc.devlib.Common
import top.brmc.devlib.Messenger
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.model.Variables
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 表示服务器对话中向玩家提出的一个问题
 */
abstract class SimplePrompt : ValidatingPrompt {
    /**
     * 是否重新打开玩家之前的菜单（如果有）？
     */
    private var openMenu: Boolean = true

    /**
     * 参见 [SimpleConversation.isModal]
     */
    /**
     * 看到此输入提示的玩家
     */
    private var player: Player? = null

    protected constructor()

    /**
     * 创建新提示；如果玩家之前打开了菜单，是否重新打开？
     *
     * @param openMenu
     */
    protected constructor(openMenu: Boolean) {
        this.openMenu = openMenu
    }

    /**
     * 返回 tell 消息前的前缀
     *
     * @param ctx
     * @return
     */
    protected open fun getCustomPrefix(): String? {
        return null
    }

    /**
     * @see SimpleConversation.isModal
     * @return
     */
    protected open fun isModal(): Boolean {
        return true
    }

    /**
     * @see SimpleConversation.setMenuAnimatedTitle
     * @return
     */
    protected open fun getMenuAnimatedTitle(): String? {
        return null
    }

    /**
     * 返回问题，以自定义方式使用颜色实现
     */
    override fun getPromptText(context: ConversationContext): String {
        var prompt: String = this.getPrompt(context)
        val promptColorless: String = Common.stripColors(prompt)
        val customPrefix = this.getCustomPrefix()

        if (Messenger.ENABLED
            && (customPrefix == null || !promptColorless.contains(Common.stripColors(customPrefix)))
            && !promptColorless.contains(Common.stripColors(Messenger.getSuccessPrefix()))
        ) prompt = Messenger.getQuestionPrefix() + prompt

        return Variables.replace(prompt, this.getPlayer(context))
    }

    /**
     * 返回此提示中向用户提出的问题
     *
     * @param context
     * @return
     */
    protected abstract fun getPrompt(context: ConversationContext): String

    /**
     * 检查用户的输入是否有效，若有效则可以继续下一个提示
     *
     * @param context
     * @param input
     * @return
     */
    protected override fun isInputValid(context: ConversationContext, input: String): Boolean {
        return true
    }

    /**
     * 当 [isInputValid] 返回 false 时返回的失败错误消息
     */
    protected override fun getFailedValidationText(context: ConversationContext, invalidInput: String): String? {
        return null
    }

    /**
     * 将 [ConversationContext] 转换为 [Player]，
     * 若不是玩家则抛出错误
     *
     * @param ctx
     * @return
     */
    protected fun getPlayer(ctx: ConversationContext): Player {
        Valid.checkBoolean(ctx.getForWhom() is Player, "Conversable is not a player but: " + ctx.getForWhom())

        return ctx.getForWhom() as Player
    }

    /**
     * 向玩家（如果有）发送给定消息
     *
     * @param ctx
     * @param message
     */
    protected fun tell(message: String) {
        val player = this.player
            ?: throw FoException("Cannot use tell() when player not yet set!")

        this.tell(player, message)
    }

    /**
     * 向玩家（如果有）发送给定消息
     *
     * @param context
     * @param message
     */
    protected fun tell(context: ConversationContext, message: String) {
        this.tell(this.getPlayer(context), message)
    }

    /**
     * 向玩家发送消息
     *
     * @param conversable
     * @param message
     */
    protected fun tell(conversable: Conversable, message: String) {
        if (this.getCustomPrefix() != null) Common.tellConversingNoPrefix(conversable, this.getCustomPrefix() + message)
        else Common.tellConversing(conversable, message)
    }

    /**
     * 向玩家发送消息
     *
     * @param conversable
     * @param message
     */
    protected fun tellNoPrefix(conversable: Conversable, message: String) {
        Common.tellConversingNoPrefix(conversable, message)
    }

    /**
     * 稍后向玩家发送消息
     *
     * @param delayTicks
     * @param conversable
     * @param message
     */
    protected fun tellLater(delayTicks: Int, conversable: Conversable, message: String) {
        if (this.getCustomPrefix() != null) Common.tellLaterConversingNoPrefix(
            delayTicks,
            conversable,
            this.getCustomPrefix() + message
        )
        else Common.tellLaterConversing(delayTicks, conversable, message)
    }

    /**
     * 稍后向玩家发送消息
     *
     * @param delayTicks
     * @param conversable
     * @param message
     */
    protected fun tellLaterNoPrefix(delayTicks: Int, conversable: Conversable, message: String) {
        Common.tellLaterConversingNoPrefix(delayTicks, conversable, message)
    }

    /**
     * 整个对话结束时调用。此方法在 onConversationEnd 之前调用
     *
     * @param conversation
     * @param event
     */
    open fun onConversationEnd(conversation: SimpleConversation, event: ConversationAbandonedEvent) {
    }

    // Do not allow superclasses to modify this since we have isInputValid here
    override fun acceptInput(context: ConversationContext, input: String?): Prompt? {
        try {
            // Since developers use try-catch blocks to validate input, do not save this as error
            FoException.setErrorSavedAutomatically(false)

            val inputText = input ?: throw NullPointerException("input is marked non-null but is null")
            if (this.isInputValid(context, inputText)) return this.acceptValidatedInput(context, inputText)
            else {
                val failPrompt: String? = this.getFailedValidationText(context, inputText)

                if (failPrompt != null) {
                    val failPromptColorless: String = Common.stripColors(failPrompt)
                    val prefixColorless: String = Common.stripColors(Messenger.getErrorPrefix())

                    this.tellLaterNoPrefix(
                        0,
                        context.getForWhom(),
                        Variables.replace(
                            (if (Messenger.ENABLED && !failPromptColorless.contains(prefixColorless)) Messenger.getErrorPrefix() else "") + "&c" + failPrompt,
                            this.getPlayer(context)
                        )
                    )
                }

                // Redisplay this prompt to the user to re-collect input
                return this
            }
        } finally {
            FoException.setErrorSavedAutomatically(true)
        }
    }

    /**
     * 以对话形式向玩家显示此提示
     *
     * 注意：不要在已有对话进行中调用此方法来显示此提示，
     * 否则会失败！请改用 acceptValidatedInput
     * 来显示下一个提示
     *
     * @param player
     * @return
     */
    fun show(player: Player): Conversation {
        Valid.checkBoolean(
            !player.isConversing(),
            "Player " + player.getName() + " is already conversing! Show them their next prompt in acceptValidatedInput() in " + this.javaClass
                .getSimpleName() + " instead!"
        )

        this.player = player

        val conversation: SimpleConversation = object : SimpleConversation() {
            protected override fun getFirstPrompt(): Prompt {
                return this@SimplePrompt
            }

            protected override fun isModal(): Boolean {
                return this@SimplePrompt.isModal()
            }

            protected override fun getPrefix(): ConversationPrefix {
                val prefix: String? = this@SimplePrompt.getCustomPrefix()

                return if (prefix != null) SimplePrefix(prefix) else super.getPrefix()
            }

            override fun getMenuAnimatedTitle(): String? {
                return this@SimplePrompt.getMenuAnimatedTitle()
            }

            protected override fun onConversationEnd(event: ConversationAbandonedEvent, canceledFromInactivity: Boolean) {
                val message: String =
                    if (canceledFromInactivity) SimpleLocalization.Conversation.CONVERSATION_CANCELLED_INACTIVE else SimpleLocalization.Conversation.CONVERSATION_CANCELLED
                val player: Player = this@SimplePrompt.getPlayer(event.getContext())

                if (!event.gracefulExit()) if (Messenger.ENABLED) Messenger.warn(player, message)
                else Common.tell(player, message)
            }
        }

        if (this.openMenu) {
            val menu: Menu? = Menu.getMenu(player)

            if (menu != null) conversation.setMenuToReturnTo(menu)
        }

        return conversation.start(player)
    }

    companion object {
        /**
         * 向玩家显示给定提示
         *
         * @param player
         * @param prompt
         */
        @JvmStatic
        fun show(player: Player, prompt: SimplePrompt) {
            prompt.show(player)
        }
    }
}
