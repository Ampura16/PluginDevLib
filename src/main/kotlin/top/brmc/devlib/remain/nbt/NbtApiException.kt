package top.brmc.devlib.remain.nbt

/**
 * NBTAPI 中大多数方法都可能抛出的通用 [RuntimeException]。
 *
 * @author tr7zw
 */
open class NbtApiException : RuntimeException {
    /**
     */
    constructor() : super()

    /**
     * @param message
     * @param cause
     */
    constructor(message: String?, cause: Throwable?) : super(message, cause)

    /**
     * @param message
     */
    constructor(message: String?) : super(message)

    /**
     * @param cause
     */
    constructor(cause: Throwable?) : super(if (cause == null) null else cause.toString(), cause)

    companion object {
        /**
         */
        private val serialVersionUID: Long = -993309714559452334L

        /**
         * 记录插件自检的状态。null = 未检查
         * （silentquickstart/shaded），true = 自检失败，false = 一切
         * 本应正常，但显然并非如此？
         */
        @JvmField
        var confirmedBroken: Boolean? = null
    }
}
