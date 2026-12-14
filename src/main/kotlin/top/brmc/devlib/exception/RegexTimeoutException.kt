package top.brmc.devlib.exception

/**
 * 当我们检查正则表达式（参见 [top.brmc.devlib.Common.regExMatch]）
 * 且匹配耗时超过给定上限时抛出
 */
class RegexTimeoutException(checkedMessage: CharSequence, timeoutLimit: Long) : RuntimeException() {
    /**
     * 正在检查的消息
     */
    private val checkedMessage: String

    /**
     * 执行时间上限（毫秒）
     */
    private val executionLimit: Long

    init {
        this.checkedMessage = checkedMessage.toString()
        this.executionLimit = timeoutLimit
    }

    /**
     * 正在检查的消息
     */
    fun getCheckedMessage(): String {
        return this.checkedMessage
    }

    /**
     * 执行时间上限（毫秒）
     */
    fun getExecutionLimit(): Long {
        return this.executionLimit
    }

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
