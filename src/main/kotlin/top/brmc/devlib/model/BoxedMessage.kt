package top.brmc.devlib.model

import java.util.Arrays
import java.util.Objects
import org.bukkit.ChatColor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.Common
import top.brmc.devlib.remain.Remain

/**
 * 表示上下被整行分隔线包围的聊天消息：
 *
 * -----------------------------------
 * Hello this is a test!
 * -----------------------------------
 *
 * 也可以在文本前加上 &lt;center&gt; 使其居中。
 */
class BoxedMessage private constructor(
    recipients: Iterable<out CommandSender>?,
    sender: Player?,
    messages: Array<out String>
) {
    /**
     * 所有消息接收者
     */
    private val recipients: Iterable<out CommandSender>?

    /**
     * 消息的发送者
     */
    private val sender: Player?

    /**
     * 要发送的消息
     */
    private val messages: Array<out String>

    /**
     * 根据给定消息创建新的带边框消息，
     * 但不发送给任何玩家
     *
     * @param messages
     */
    constructor(vararg messages: String) : this(null, null, messages) {
        if (messages == null) {
            throw NullPointerException("messages is marked non-null but is null")
        }
    }

    /**
     * 创建新的带边框消息
     *
     * @param recipients
     * @param sender
     * @param messages
     */
    init {
        if (messages == null) {
            throw NullPointerException("messages is marked non-null but is null")
        }
        this.recipients =
            if (recipients == null) null else Common.toList(recipients) // Make a copy to prevent changes in the list on send
        this.sender = sender
        this.messages = messages
    }

    // ------------------------------------------------------------------------------------------------------------
    // Helper methods
    // ------------------------------------------------------------------------------------------------------------
    private fun launch() {
        Common.runLater(2, {
            val oldTellPrefix: String = Common.getTellPrefix()
            Common.setTellPrefix("")
            this.sendFrame()
            Common.setTellPrefix(oldTellPrefix)
        })
    }

    private fun sendFrame() {
        this.sendLine()
        this.sendFrameInternals0()
        this.sendLine()
    }

    private fun sendFrameInternals0() {
        for (i in 0..<this.getTopLines()) this.send("&r")
        for (message in this.messages) for (part in message.split("\n")) this.send(part)
        for (i in 0..<this.getBottomLines()) this.send("&r")
    }

    private fun getTopLines(): Int {
        when (this.length()) {
            1 -> return 2
            2, 3, 4 -> return 1
            else -> return 0
        }
    }

    private fun getBottomLines(): Int {
        when (this.length()) {
            1, 2 -> return 2
            3 -> return 1
            else -> return 0
        }
    }

    private fun sendLine() {
        this.send(
            LINE_COLOR.toString() +
                LINE
        )
    }

    private fun length(): Int {
        var length: Int = 0
        for (message in this.messages) for (@SuppressWarnings("unused") part in message.split("\n")) length++
        return length
    }

    private fun send(message: String) {
        var message: String = message
        if (Common.stripColors(message).startsWith("<center>")) message =
            ChatUtil.center(message.replaceFirst("\\<center\\>(\\s|)", ""))
        if (this.recipients == null) this.broadcast0(message)
        else this.tell0(message)
    }

    private fun broadcast0(message: String) {
        if (this.sender != null) Common.broadcast(message, this.sender)
        else Common.broadcastTo(Remain.getOnlinePlayers(), message)
    }

    private fun tell0(message: String) {
        var message: String = message
        if (this.sender != null) message = message.replace("{player}", Common.resolveSenderName(this.sender) ?: "")
        Common.broadcastTo(this.recipients!!, message)
    }

    /**
     * 查找给定变量（无需加 {} 括号，我们会自动加上）
     * 并用实例替换它们
     *
     * @param variables
     * @return
     */
    fun find(vararg variables: String): Replacor {
        return Replacor(variables)
    }

    fun getMessage(): String {
        return if (this.messages.size == 0) "" else this.messages.joinToString("\n")
    }

    override fun toString(): String {
        return "Boxed{" + this.messages.joinToString(", ") + "}"
    }

    // ------------------------------------------------------------------------------------------------------------
    // Messaging
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 向消息中的所有人广播此消息
     */
    fun broadcast() {
        broadcast(null, *this.messages)
    }

    /**
     * 以发送者身份向所有玩家广播此消息，
     * 并将 {player} 替换为发送者名称
     *
     * @param sender
     */
    fun broadcastAs(sender: Player) {
        BoxedMessage(null, sender, this.messages).launch()
    }

    /**
     * 向接收者发送此消息
     *
     * @param recipient
     */
    fun tell(recipient: CommandSender) {
        tell(null, Arrays.asList(recipient), *this.messages)
    }

    /**
     * 向给定接收者发送此消息
     *
     * @param recipients
     */
    fun tell(recipients: Iterable<out CommandSender>) {
        tell(null, recipients, *this.messages)
    }

    /**
     * 向给定接收者发送此消息，
     * 并将 {player} 替换为发送者名称
     *
     * @param receiver
     * @param sender
     */
    fun tellAs(receiver: CommandSender, sender: Player) {
        tell(sender, Arrays.asList(receiver), *this.messages)
    }

    /**
     * 向给定接收者发送此消息，
     * 并将 {player} 替换为发送者名称
     *
     * @param receivers
     * @param sender
     */
    fun tellAs(receivers: Iterable<out CommandSender>, sender: Player) {
        BoxedMessage(receivers, sender, this.messages).launch()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Replacor
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 用于快速替换变量的工具类
     */
    inner class Replacor(variables: Array<out String>) {
        /**
         * 要替换的占位符名称
         */
        private val variables: Array<out String>

        /**
         * 用给定的对象替换值替换我们存储的变量
         *
         * @param replacements
         * @return
         */
        fun replace(vararg replacements: Any): BoxedMessage {
            var message: String = this@BoxedMessage.messages.joinToString("%delimiter%")
            for (i in this.variables.indices) {
                var find: String = this.variables[i]
                run {
                    // Auto insert brackets
                    if (!find.startsWith("{")) find = "{" + find
                    if (!find.endsWith("}")) find = find.toString() + "}"
                }
                val rep: Any? = if (i < replacements.size) replacements[i] else null
                message = message.replace(find, if (rep != null) Objects.toString(rep) else "")
            }
            val copy: Array<String> = message.split("%delimiter%").toTypedArray()
            return BoxedMessage(this@BoxedMessage.recipients, this@BoxedMessage.sender, copy)
        }

        init {
            this.variables = variables
        }
    }

    companion object {
        /**
         * 上下分隔线本身
         */
        @JvmField
        var LINE: String = Common.chatLineSmooth()

        /**
         * 上下分隔线的颜色
         */
        @JvmField
        var LINE_COLOR: ChatColor = ChatColor.DARK_GRAY
        // ------------------------------------------------------------------------------------------------------------
        // Static
        // ------------------------------------------------------------------------------------------------------------
        /**
         * 向所有人发送此消息
         *
         * @param messages
         */
        @JvmStatic
        fun broadcast(vararg messages: String) {
            broadcast(null, *messages)
        }

        /**
         * 以发送者身份向所有玩家发送此消息
         *
         * @param sender
         * @param messages
         */
        @JvmStatic
        fun broadcast(sender: Player?, vararg messages: String) {
            BoxedMessage(null, sender, messages).launch()
        }

        /**
         * 向接收者发送消息
         *
         * @param recipient
         * @param messages
         */
        @JvmStatic
        fun tell(recipient: CommandSender, vararg messages: String) {
            tell(null, Arrays.asList(recipient), *messages)
        }

        /**
         * 向给定接收者发送消息
         *
         * @param recipients
         * @param messages
         */
        @JvmStatic
        fun tell(recipients: Iterable<out CommandSender>, vararg messages: String) {
            tell(null, recipients, *messages)
        }

        /**
         * 以发送者身份向接收者发送此消息
         *
         * @param sender
         * @param receiver
         * @param messages
         */
        @JvmStatic
        fun tell(sender: Player?, receiver: CommandSender, vararg messages: String) {
            tell(sender, Arrays.asList(receiver), *messages)
        }

        /**
         * 以发送者身份向多个接收者发送此消息
         *
         * @param sender
         * @param receivers
         * @param messages
         */
        @JvmStatic
        fun tell(sender: Player?, receivers: Iterable<out CommandSender>, vararg messages: String) {
            BoxedMessage(receivers, sender, messages).launch()
        }
    }
}
