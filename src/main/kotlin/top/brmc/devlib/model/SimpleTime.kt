package top.brmc.devlib.model

import top.brmc.devlib.TimeUtil

/**
 * 以人类可读形式（如 1 second 或 5 minutes）存放时间值的简单类
 */
class SimpleTime protected constructor(time: String) {
    private val raw: String
    private val timeTicks: Long
    private val enabled: Boolean

    init {
        if (time == null) {
            throw NullPointerException("time is marked non-null but is null")
        }
        if ("0".equals(time) || "none".equals(time, ignoreCase = true) || "never".equals(time, ignoreCase = true)) {
            this.raw = "0"
            this.timeTicks = 0
            this.enabled = false
        } else {
            this.raw = time
            this.timeTicks = TimeUtil.toTicks(time)
            this.enabled = true
        }
    }

    /**
     * 获取以秒为单位的时间（刻 / 20）
     *
     * @return
     */
    fun getTimeSeconds(): Long {
        return this.timeTicks / 20L
    }

    /**
     * 获取以刻为单位的时间
     * *警告* 如果刻数超过 `Integer.MAX_VALUE`，将会溢出！
     *
     * @return
     */
    fun getTimeTicks(): Int {
        return this.timeTicks.toInt()
    }

    /**
     * 获取以毫秒为单位的时间（刻 * 20）
     *
     * @return
     */
    fun getTimeMilliseconds(): Long {
        return this.timeTicks * 50
    }

    /**
     * 返回此时间的人类可读表示，例如 69 seconds（纯属巧合）
     *
     * @return
     */
    fun getRaw(): String {
        return if (this.timeTicks == 0L) "0" else this.raw
    }

    /**
     * 若从当前时间戳算起已超过给定时限则返回 true
     *
     * @param limitMs
     * @return
     */
    fun isOverLimitMs(limitMs: Long): Boolean {
        return (System.currentTimeMillis() - limitMs) > this.getTimeMilliseconds()
    }

    /**
     * 若从当前时间戳算起尚未超过给定时限则返回 true
     *
     * @param limitMs
     * @return
     */
    fun isUnderLimitMs(limitMs: Long): Boolean {
        return (System.currentTimeMillis() - limitMs) < this.getTimeMilliseconds()
    }

    /**
     * 以人类可读形式格式化距离给定时限的剩余时间
     *
     * @param lastLastExecutionMs
     * @return
     */
    fun formatWaitTime(lastLastExecutionMs: Long): String {
        val limit: Long = this.getTimeMilliseconds()
        val delay: Long = System.currentTimeMillis() - lastLastExecutionMs
        return TimeUtil.formatTimeGeneric(1 + (limit - delay) / 1000L)
    }

    /**
     * @see java.lang.Object.equals
     */
    override fun equals(other: Any?): Boolean {
        val obj = other
        return obj is SimpleTime && (obj as SimpleTime).timeTicks == this.timeTicks
    }

    override fun toString(): String {
        return this.getRaw()
    }

    fun isEnabled(): Boolean {
        return this.enabled
    }

    companion object {
        /**
         * 根据给定秒数生成新的时间
         *
         * @param seconds
         * @return
         */
        @JvmStatic
        fun fromSeconds(seconds: Int): SimpleTime {
            return from(seconds.toString() + " seconds")
        }

        /**
         * 生成新的时间。有效示例：15 ticks、1 second、25 minutes、3 hours 等，
         * 或输入 "none" 创建时间为 0 的实例
         *
         * @param time
         * @return
         */
        @JvmStatic
        fun from(time: String): SimpleTime {
            return SimpleTime(time)
        }
    }
}
