package top.brmc.devlib.model

import top.brmc.devlib.RandomUtil
import top.brmc.devlib.Valid

/**
 * 存放最小值和最大值的类
 */
class RangedValue(min: Number, max: Number) {
    /**
     * 最小值
     */
    private val min: Number

    /**
     * 最大值
     */
    private val max: Number

    /**
     * 创建一个新的固定值。
     *
     * @param value 值
     */
    constructor(value: Number) : this(value, value)

    /**
     * 创建一个新的范围值。
     *
     * @param min 最小值
     * @param max 最大值
     */
    init {
        Valid.checkBoolean(min.toLong() <= max.toLong(), "Minimum must be lower or equal maximum")
        this.min = min
        this.max = max
    }

    /**
     * 以 double 形式获取最小值
     * @return
     */
    fun getMinDouble(): Double {
        return this.min.toDouble()
    }

    /**
     * 以 double 形式获取最大值
     * @return
     */
    fun getMaxDouble(): Double {
        return this.max.toDouble()
    }

    /**
     * 以 long 形式获取最小值
     * @return
     */
    fun getMinLong(): Long {
        return this.min.toLong()
    }

    /**
     * 以 long 形式获取最大值
     * @return
     */
    fun getMaxLong(): Long {
        return this.max.toLong()
    }

    /**
     * 判断该数字是否在范围内
     *
     * @param value 要比较的数字
     * @return
     */
    fun isInRangeLong(value: Long): Boolean {
        return value >= this.min.toLong() && value <= this.max.toLong()
    }

    /**
     * 判断该数字是否在范围内
     *
     * @param value 要比较的数字
     * @return
     */
    fun isInRangeDouble(value: Double): Boolean {
        return value >= this.min.toDouble() && value <= this.max.toDouble()
    }

    /**
     * 获取介于此类存储的两个值之间的一个值
     *
     * @return 随机值
     */
    fun getRandomInt(): Int {
        return RandomUtil.nextBetween(this.getMinLong().toInt(), this.getMaxLong().toInt())
    }

    /**
     * 返回此类存储的两个值是否相等
     *
     * @return
     */
    fun isStatic(): Boolean {
        return this.min.toLong() == this.max.toLong()
    }

    /**
     * 返回此值的可保存表示形式（假定以刻为单位保存）
     *
     * @return
     */
    fun toLine(): String {
        return "" + this.min.toLong() + " - " + this.max.toLong()
    }

    override fun toString(): String {
        return if (this.isStatic()) this.min.toLong().toString() else "" + this.min.toLong() + " - " + this.max.toLong()
    }

    /**
     * 最小值
     */
    fun getMin(): Number {
        return this.min
    }

    /**
     * 最大值
     */
    fun getMax(): Number {
        return this.max
    }

    companion object {
        /**
         * 从一行文本创建 [RangedValue]
         * 示例：1-10
         * 5 - 60
         * -5 - 5
         * -5 - -2
         * 4
         * @param line
         * @return
         */
        @JvmStatic
        fun parse(line: String): RangedValue {
            var line: String = line
            line = line.replace(" ", "").trim()
            var firstNegative: Boolean = false
            if (line.startsWith("-")) {
                firstNegative = true
                line = line.substring(1)
            }
            val parts: Array<String>
            val split: Array<String> = line.split("\\-").toTypedArray()
            val secondNegative: Boolean = split.size == 3
            if (split.size == 1) parts = arrayOf<String>((if (firstNegative) "-" else "") + line)
            else parts = arrayOf<String>(
                (if (firstNegative) "-" else "") + split[0],
                (if (secondNegative) "-" + split[2] else split[1])
            )
            Valid.checkBoolean(parts.size == 1 || parts.size == 2, "Malformed value " + line)
            val first: String = parts[0].trim()
            val second: String = if (parts.size == 2) parts[1].trim() else first
            // Check if valid numbers
            Valid.checkBoolean(
                Valid.isNumber(first),
                "Invalid ranged value 1. input: \'" + first + "\' from line: \'" + line + "\'. RangedValue no longer accepts human natural format, for this, use RangedSimpleTime instead."
            )
            Valid.checkBoolean(
                Valid.isNumber(second),
                "Invalid ranged value 2. input: \'" + second + "\' from line: \'" + line + "\'. RangedValue no longer accepts human natural format, for this, use RangedSimpleTime instead."
            )
            val firstNumber: Number = if (first.contains(".")) first.toDouble() else first.toLong()
            val secondNumber: Number = if (second.contains(".")) second.toDouble() else second.toLong()
            // Check if 1<2
            if (first.contains(".")) Valid.checkBoolean(
                firstNumber.toLong() <= secondNumber.toLong(),
                "First number cannot be greater than second: " + firstNumber.toLong() + " vs " + secondNumber.toLong() + " in " + line
            )
            else Valid.checkBoolean(
                firstNumber.toDouble() <= secondNumber.toDouble(),
                "First number cannot be greater than second: " + firstNumber.toDouble() + " vs " + secondNumber.toDouble() + " in " + line
            )
            return RangedValue(firstNumber, secondNumber)
        }
    }
}
