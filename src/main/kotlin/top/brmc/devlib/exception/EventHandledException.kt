package top.brmc.devlib.exception

/**
 * 表示处理事件时抛出的静默异常，
 * 它只会给事件相关的玩家发送一条消息
 */
class EventHandledException(cancelled: Boolean, vararg messages: String) : CommandException(*messages) {
    /**
     * 是否应取消该事件？
     */
    private val cancelled: Boolean

    constructor() : this(true)

    /**
     * 创建一个新的异常，附带发送给命令发送者的消息
     *
     * @param cancelled
     * @param messages
     */
    init {
        this.cancelled = cancelled
    }

    /**
     * 是否应取消该事件？
     */
    fun isCancelled(): Boolean {
        return this.cancelled
    }

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
