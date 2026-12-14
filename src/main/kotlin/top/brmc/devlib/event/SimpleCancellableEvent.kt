package top.brmc.devlib.event

/**
 * [SimpleEvent] 的扩展，同时让你的自定义事件
 * 可以被取消。
 */
abstract class SimpleCancellableEvent : SimpleEvent {
    /**
     * 事件是否已被取消？
     */
    private var cancelled: Boolean = false

    /**
     * 创建一个新事件，并指明它是否在
     * Minecraft 服务器主线程上运行
     *
     * @param async
     */
    protected constructor(async: Boolean) : super(async)

    /**
     * 事件是否已被取消？
     */
    fun isCancelled(): Boolean {
        return this.cancelled
    }

    /**
     * 事件是否已被取消？
     */
    fun setCancelled(cancelled: Boolean) {
        this.cancelled = cancelled
    }

    protected constructor()
}
