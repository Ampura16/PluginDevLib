package top.brmc.devlib.bungee

/**
 * 代表通过 BungeeCord 发送的动作，包含
 * 一组数据。建议你创建实现此接口的枚举。
 */
interface BungeeMessageType {
    /**
     * 按发送顺序存储此动作中的所有有效值。
     * 仅支持原生类型、UUID、SerializedMap 和 String。
     *
     * @return
     */
    fun getContent(): Array<Class<*>>

    /**
     * 此动作的名称
     *
     * @return
     */
    fun name(): String

    companion object {
        /**
         * 按名称检索 BungeeAction
         *
         * @param listener
         * @param name
         *
         * @return
         */
        @JvmStatic
        fun getByName(listener: BungeeListener, name: String): BungeeMessageType? {
            val actions: Array<BungeeMessageType> = listener.getActions()

            for (action in actions) if (action.name().equals(name)) return action

            return null
        }
    }
}
