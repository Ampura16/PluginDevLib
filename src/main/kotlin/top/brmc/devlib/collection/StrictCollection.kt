package top.brmc.devlib.collection

import top.brmc.devlib.SerializeUtil.Mode

/**
 * 严格集合不允许添加重复元素，
 * 当你试图从 list/map 中移除
 * 不存在的元素时抛错。
 */
abstract class StrictCollection(cannotRemoveMessage: String, cannotAddMessage: String) {
    /**
     * 决定此列表的保存方式，JSON 或 YAML 文件。
     * 用于 [serialize]。默认为 YAML
     */
    private var mode: Mode? = Mode.YAML

    /**
     * 移除不存在的键时的错误消息
     */
    private val cannotRemoveMessage: String

    /**
     * 添加重复键时的错误消息
     */
    private val cannotAddMessage: String

    /**
     * 将此对象转换为可安全存入设置文件的内容
     *
     * @return
     */
    abstract fun serialize(): Any?

    /**
     * 移除不存在的键时的错误消息
     */
    protected fun getCannotRemoveMessage(): String {
        return this.cannotRemoveMessage
    }

    /**
     * 添加重复键时的错误消息
     */
    protected fun getCannotAddMessage(): String {
        return this.cannotAddMessage
    }

    init {
        this.cannotRemoveMessage = cannotRemoveMessage
        this.cannotAddMessage = cannotAddMessage
    }

    /**
     * 决定此列表的保存方式，JSON 或 YAML 文件。
     * 用于 [serialize]。默认为 YAML
     */
    fun setMode(mode: Mode?) {
        this.mode = mode
    }

    /**
     * 决定此列表的保存方式，JSON 或 YAML 文件。
     * 用于 [serialize]。默认为 YAML
     */
    open fun getMode(): Mode? {
        return this.mode
    }
}
