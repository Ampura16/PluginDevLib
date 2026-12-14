package top.brmc.devlib.conversation

import java.util.concurrent.TimeUnit
import org.bukkit.conversations.Conversable
import org.bukkit.conversations.Conversation
import org.bukkit.conversations.ConversationAbandonedEvent
import org.bukkit.conversations.ConversationAbandonedListener
import org.bukkit.conversations.ConversationCanceller
import org.bukkit.conversations.ConversationContext
import org.bukkit.conversations.ConversationPrefix
import org.bukkit.conversations.Prompt
import org.bukkit.entity.Player
import top.brmc.devlib.Common
import top.brmc.devlib.Messenger
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.expiringmap.ExpiringMap
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.model.BoxedMessage
import top.brmc.devlib.model.SimpleTask
import top.brmc.devlib.model.Variables
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompSound
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 与玩家交流的简单方式
 * ——玩家的聊天会被隔离，其聊天消息会作为
 * 对话输入进行处理。
 */
abstract class SimpleConversation @JvmOverloads protected constructor(menuToReturnTo: Menu? = null) : ConversationAbandonedListener {
    /**
     * 要返回的菜单（如果有）
     */
    private var menuToReturnTo: Menu?

    /**
     * 创建一个简单对话，结束时
     * 打开指定菜单
     *
     * @param menuToReturnTo
     */
    /**
     * 创建一个简单对话
     */
    init {
        this.menuToReturnTo = menuToReturnTo
    }

    /**
     * 与玩家开始对话；若 [Player.isConversing] 则抛出错误
     *
     * @param player
     * @return
     */
    fun start(player: Player): CustomConversation {
        Valid.checkBoolean(!player.isConversing(), "Player " + player.getName() + " is already conversing!")
        // Do not allow open inventory since they cannot type anyways
        player.closeInventory()
        // Setup
        val conversation: CustomConversation =
            this.CustomConversation(player)
        val canceller: CustomCanceller =
            this.CustomCanceller()
        canceller.setConversation(conversation)
        conversation.getCancellers().add(canceller)
        conversation.getCancellers().add(this.getCanceller())
        conversation.addConversationAbandonedListener(this)
        conversation.begin()
        return conversation
    }

    /**
     * 获取此对话中面向玩家的第一个提示
     *
     * @return
     */
    protected abstract fun getFirstPrompt(): Prompt

    /**
     * 监听并处理退出对话
     */
    override fun conversationAbandoned(event: ConversationAbandonedEvent) {
        val context: ConversationContext = event.getContext()
        val conversing: Conversable = context.getForWhom()
        val sessionData: MutableMap<Any, Any> = Remain.getAllSessionData(context)
        val source: Any = event.getSource()
        val timeout: Boolean = sessionData.getOrDefault("FLP#TIMEOUT", false) as Boolean
        // Remove the session data so that they are invisible to other plugnis
        sessionData.remove("FLP#TIMEOUT")
        if (source is CustomConversation) {
            val lastPrompt: SimplePrompt? =
                (source as CustomConversation).getLastSimplePrompt()
            if (lastPrompt != null) lastPrompt.onConversationEnd(this, event)
        }
        this.onConversationEnd(event, timeout)
        if (conversing is Player) {
            val player: Player = conversing as Player
            (if (event.gracefulExit()) CompSound.ENTITY_ARROW_HIT_PLAYER else CompSound.BLOCK_NOTE_BLOCK_BASS).play(
                player,
                1.0f,
                1.0f
            )
            val menuToReturnTo = this.menuToReturnTo
            if (menuToReturnTo != null && this.reopenMenu()) {
                val newMenu: Menu = menuToReturnTo.newInstance()
                newMenu.displayTo(player)
                val title: String? = this.getMenuAnimatedTitle()
                if (title != null) Common.runLater(2, { newMenu.animateTitle(title) })
            }
        }
    }

    /**
     * 当用户退出此对话时触发（参见 [getCanceller]，或
     * 直接退出游戏）
     *
     * @param event
     * @param canceledFromInactivity 若用户未在 [getTimeout] 设置的时间内输入则为 true
     */
    protected open fun onConversationEnd(event: ConversationAbandonedEvent, canceledFromInactivity: Boolean) {
        this.onConversationEnd(event)
    }

    /**
     * 当用户退出此对话时触发（参见 [getCanceller]，或
     * 直接退出游戏）
     *
     * @param event
     */
    protected open fun onConversationEnd(event: ConversationAbandonedEvent) {
    }

    /**
     * 获取每条消息前的对话前缀
     *
     * 默认使用插件的 tell 前缀
     *
     * 提示：可以使用 [SimplePrefix]
     *
     * @return
     */
    protected open fun getPrefix(): ConversationPrefix {
        return SimplePrefix(if (!Common.getTellPrefix().isEmpty()) this.addLastSpace(Common.getTellPrefix()) else "")
    }

    /*
	 * Add a space to the prefix if it ends with one
	 */
    private fun addLastSpace(prefix: String): String {
        return if (Common.stripColors(prefix).endsWith(" ")) prefix else prefix.toString() + " "
    }

    /**
     * 返回监听特定单词以退出对话的取消器，
     * 默认使用监听 quit|cancel|exit 的 [SimpleCanceller]
     *
     * @return
     */
    protected fun getCanceller(): ConversationCanceller {
        return SimpleCanceller("quit", "cancel", "exit")
    }

    /**
     * 若应在每条消息前插入前缀则返回 true，参见 [getPrefix]
     *
     * @return
     */
    protected fun insertPrefix(): Boolean {
        return true
    }

    /**
     * 如果检测到玩家打开了菜单，是否应重新打开它？
     *
     * @return
     */
    protected fun reopenMenu(): Boolean {
        return true
    }

    /**
     * 获取自动退出对话前的超时时间（秒）
     *
     * @return
     */
    protected fun getTimeout(): Int {
        return 60
    }

    /**
     * 模态为 true = Bukkit 会隐藏除你的提示中对话消息以外的
     * 所有聊天和插件消息
     *
     * 默认为 true
     *
     * @return
     */
    protected open fun isModal(): Boolean {
        return true
    }

    /**
     * 设置此对话结束后要返回的菜单
     *
     * @param menu
     */
    fun setMenuToReturnTo(menu: Menu) {
        this.menuToReturnTo = menu
    }

    /**
     * 重新为玩家打开菜单时，在菜单标题中闪烁的消息
     *
     * @return 菜单动画标题
     */
    open fun getMenuAnimatedTitle(): String? {
        return null
    }

    // ------------------------------------------------------------------------------------------------------------
    // Classes
    // ------------------------------------------------------------------------------------------------------------
    private inner class CustomCanceller : ConversationCanceller {
        @JvmField
        protected var conversation: Conversation? = null
        private val timeoutSeconds: Int
        private var task: SimpleTask? = null

        /**
         */
        init {
            this.timeoutSeconds = this@SimpleConversation.getTimeout()
        }

        override fun setConversation(conversation: Conversation) {
            this.conversation = conversation
            this.startTimer()
        }

        override fun cancelBasedOnInput(context: ConversationContext, input: String): Boolean {
            this.stopTimer()
            this.startTimer()
            return false
        }

        override fun clone(): ConversationCanceller {
            return this@SimpleConversation.CustomCanceller()
        }

        /*
		 * Starts an inactivity timer.
		 */
        fun startTimer() {
            val conversation = this.conversation ?: return
            this.task = Common.runLater(this.timeoutSeconds * 20, Runnable {
                if (conversation.getState() === Conversation.ConversationState.UNSTARTED) this.startTimer()
                else if (conversation.getState() === Conversation.ConversationState.STARTED) {
                    conversation.getContext().setSessionData("FLP#TIMEOUT", true)
                    conversation.abandon(ConversationAbandonedEvent(conversation, this))
                }
            } as Runnable)
        }

        /*
		 * Stops the active inactivity timer.
		 */
        fun stopTimer() {
            val task = this.task
            if (task != null) {
                task.cancel()
                this.task = null
            }
        }
    }


    /**
     * 自定义对话类，每 20 秒内只显示一次问题
     */
    inner class CustomConversation internal constructor(forWhom: Conversable) :
        Conversation(SimplePlugin.getInstance(), forWhom, this@SimpleConversation.getFirstPrompt()) {
        /**
         * 保存上一个提示的信息，用于调用 onConversationEnd
         */
        private var lastSimplePrompt: SimplePrompt? = null

        init {
            this.localEchoEnabled = false
            this.modal = this@SimpleConversation.isModal()
            if (this@SimpleConversation.insertPrefix() && this@SimpleConversation.getPrefix() != null) this.prefix =
                this@SimpleConversation.getPrefix()
        }

        override fun outputNextPrompt() {
            if (this.currentPrompt == null) try {
                this.abandon(ConversationAbandonedEvent(this))
            } catch (t: Throwable) {
                tell(
                    this.context.getForWhom(),
                    (if (Messenger.ENABLED) Messenger.getErrorPrefix() else "") + SimpleLocalization.Conversation.CONVERSATION_ERROR
                )
                t.printStackTrace()
            }
            else {
                // Save the time when we showed the question to the player
                // so that we only show it once per the given threshold
                val promptClass: String = this.currentPrompt.javaClass.getSimpleName()
                var question: String = this.currentPrompt.getPromptText(this.context)
                try {
                    /*dont have expiring set class*/
                    val askedQuestions: ExpiringMap<String, Void?> = Remain.getAllSessionData(this.context)
                        .getOrDefault(
                            "Asked_" + promptClass,
                            ExpiringMap.builder().expiration(this@SimpleConversation.getTimeout().toLong(), TimeUnit.SECONDS)
                                .build<Any, Any>()
                        ) as ExpiringMap<String, Void?>
                    if (!askedQuestions.containsKey(question)) {
                        askedQuestions.put(question, null)
                        if (!question.contains(Common.colorize(Messenger.getQuestionPrefix()))) question =
                            this.prefix.getPrefix(this.context) + question
                        this.context.setSessionData("Asked_" + promptClass, askedQuestions)
                        this.context.getForWhom().sendRawMessage(question)
                    }
                } catch (ex: NoSuchMethodError) {
                }
                // Unfortunately, old MC version was detected
                // Save last prompt if it is our class
                if (this.currentPrompt is SimplePrompt) this.lastSimplePrompt = this.currentPrompt as SimplePrompt
                if (!this.currentPrompt.blocksForInput(this.context)) {
                    this.currentPrompt = this.currentPrompt.acceptInput(this.context, null)
                    this.outputNextPrompt()
                }
            }
        }

        fun getLastSimplePrompt(): SimplePrompt? {
            return this.lastSimplePrompt
        }
    }

    companion object {
        // ------------------------------------------------------------------------------------------------------------
        // Static access
        // ------------------------------------------------------------------------------------------------------------
        /**
         * 稍后向可对话玩家发送带边框的消息
         *
         * @param delayTicks
         * @param conversable
         * @param messages
         */
        @JvmStatic
        protected fun tellBoxed(delayTicks: Int, conversable: Conversable, vararg messages: String) {
            Common.runLater(
                delayTicks,
                { tellBoxed(conversable, *messages) })
        }

        /**
         * 向可对话玩家发送带边框的消息
         *
         * @param conversable
         * @param messages
         */
        @JvmStatic
        protected fun tellBoxed(conversable: Conversable, vararg messages: String) {
            BoxedMessage.tell(conversable as Player, *messages)
        }

        /**
         * 直接向玩家发送消息的快捷方法
         *
         * @param conversable
         * @param message
         */
        @JvmStatic
        protected fun tell(conversable: Conversable, message: String) {
            Common.tellConversing(conversable, Variables.replace(message, conversable as Player))
        }

        /**
         * 稍后向可对话玩家发送消息
         *
         * @param delayTicks
         * @param conversable
         * @param message
         */
        @JvmStatic
        protected fun tellLater(delayTicks: Int, conversable: Conversable, message: String) {
            Common.tellLaterConversing(delayTicks, conversable, Variables.replace(message, conversable as Player))
        }
    }
}
