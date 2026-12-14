package top.brmc.devlib.exception

/**
 * 表示处理命令时抛出的静默异常，
 * 它只会给命令发送者发送一条消息
 */
open class CommandException(vararg messages: String) : RuntimeException("") {
    /**
     * 要发送给命令发送者的消息
     */
    private val messages: Array<String>

    /**
     * 创建一个新的命令异常，附带发送给命令发送者的消息
     *
     * @param messages
     */
    init {
        @Suppress("UNCHECKED_CAST")
        this.messages = messages as Array<String>
    }

    /**
     * 要发送给命令发送者的消息
     */
    fun getMessages(): Array<String> {
        return this.messages
    }

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
