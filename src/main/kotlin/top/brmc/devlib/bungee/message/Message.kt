package top.brmc.devlib.bungee.message

import top.brmc.devlib.Valid
import top.brmc.devlib.bungee.BungeeListener
import top.brmc.devlib.bungee.BungeeMessageType

/**
 * 代表带给定动作和服务器名的输入/输出消息，
 * 读写数据时按动作
 * 内容做安全检查。
 */
abstract class Message protected constructor(listener: BungeeListener?, action: BungeeMessageType) {
    /**
     * 与此消息关联的监听器
     */
    private val listener: BungeeListener?

    /**
     * 该动作
     */
    private val action: BungeeMessageType

    /**
     * 基于 [BungeeMessageType.getContent] 的数据写入
     * 当前位置
     */
    private var actionHead: Int = 0

    /**
     * 确保我们按给定 [BungeeMessageType] 在其
     * [BungeeMessageType.getContent] 获取器中指定的顺序读取。
     *
     * 这也确保我们读取正确的数据类型（原生和包装类型
     * 都支持）。
     *
     * @param typeOf
     */
    protected fun moveHead(typeOf: Class<*>) {
        Valid.checkNotNull(this.action, "Action not set!")
        val content: Array<Class<*>> = this.action.getContent()
        Valid.checkBoolean(
            this.actionHead < content.size,
            "Head out of bounds! Max data size for " + this.action.name() + " is " + content.size
        )
        this.actionHead++
    }

    /**
     * @return
     */
    fun getListener(): BungeeListener? {
        return listener
    }

    /**
     * @param T
     * @return
     */
    fun <T : BungeeMessageType> getAction(): T {
        return action as T
    }

    init {
        this.listener = listener
        this.action = action
    }
}
