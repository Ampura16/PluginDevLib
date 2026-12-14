package top.brmc.devlib.model

import top.brmc.devlib.RandomUtil
import top.brmc.devlib.Valid

/**
 * 表示两个 [SimpleTime] 实例，
 * 可从中随机取出一个时间。
 */
class RangedSimpleTime(min: SimpleTime, max: SimpleTime) {
    /**
     * 最小时间
     */
    private val min: SimpleTime

    /**
     * 最大时间
     */
    private val max: SimpleTime

    /**
     * 根据给定时间创建一个新的范围时间，实际上不带任何范围
     *
     * @param time
     */
    constructor(time: SimpleTime) : this(time, time)

    /**
     * 根据最小值和最大值创建一个新的范围时间
     *
     * @param min
     * @param max
     */
    init {
        Valid.checkBoolean(min.getTimeTicks() >= 0 && max.getTimeTicks() >= 0, "Values may not be negative")
        Valid.checkBoolean(min.getTimeTicks() <= max.getTimeTicks(), "Minimum must be lower or equal maximum")
        this.min = min
        this.max = max
    }

    /**
     * 返回最小值与最大值之间的随机时间（刻）
     *
     * @return
     */
    fun getRandomTicks(): Int {
        return RandomUtil.nextBetween(this.min.getTimeTicks(), this.max.getTimeTicks())
    }

    /**
     * 返回最小值与最大值之间的随机时间（秒）
     *
     * @return
     */
    fun getRandomSeconds(): Int {
        return RandomUtil.nextBetween(this.min.getTimeSeconds() as Int, this.max.getTimeSeconds() as Int)
    }

    /**
     * 返回给定的刻数是否位于最小值与最大值之间
     *
     * @param ticks
     * @return
     */
    fun isInRangeTicks(ticks: Int): Boolean {
        return ticks >= this.min.getTimeTicks() && ticks <= this.min.getTimeTicks()
    }

    /**
     * 返回给定的秒数是否位于最小值与最大值之间
     *
     * @param seconds
     * @return
     */
    fun isInRangeSeconds(seconds: Int): Boolean {
        return seconds >= this.min.getTimeSeconds() && seconds <= this.min.getTimeSeconds()
    }

    /**
     * 返回格式化后的文本，例如 '1 ticks - 2 minutes'
     *
     * @return
     */
    fun toLine(): String {
        return (this.min.getRaw() + (if (this.min.equals(this.max)) "" else " - " + this.max.getRaw())).replace(
            "  ",
            " "
        )
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return "RangedSimpleTime{min=" + this.min + ", max=" + this.max + "}"
    }

    /**
     * 最小时间
     */
    fun getMin(): SimpleTime {
        return this.min
    }

    /**
     * 最大时间
     */
    fun getMax(): SimpleTime {
        return this.max
    }

    companion object {
        /**
         * 从给定文本解析范围时间，例如 "1 second - 2 minutes" 等。
         *
         * @param line
         * @return
         */
        @JvmStatic
        fun parse(line: String): RangedSimpleTime {
            val parts: Array<String> = line.split("\\-").toTypedArray()
            Valid.checkBoolean(parts.size == 1 || parts.size == 2, "Malformed RangedSimpleTime " + line)
            val min: String = parts[0].trim()
            val max: String = (if (parts.size == 2) parts[1] else min).trim()
            return RangedSimpleTime(SimpleTime.from(min), SimpleTime.from(max))
        }
    }
}
