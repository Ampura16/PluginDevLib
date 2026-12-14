package top.brmc.devlib.model

import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap

/**
 * 将数字与上限进行比较的快速数学匹配器
 * 示例：3 > 2、4 <= 5、1 == 1
 */
class FastMathMatcher private constructor(mode: Int, limit: Int) : ConfigSerializable {
    /**
     * 比较模式：
     * 1 ==、2 >、3 >=、4 <、5 <=
     */
    private val mode: Int

    /**
     * 用于比较的上限值
     */
    private val limit: Int

    /**
     * 若给定数字满足上限条件则返回 true
     *
     * @param number
     * @return
     */
    fun isInLimit(number: Int): Boolean {
        when (mode) {
            1 -> return number == this.limit
            2 -> return number > this.limit
            3 -> return number >= this.limit
            4 -> return number < this.limit
            5 -> return number <= this.limit
        }
        return false
    }

    override fun toString(): String {
        return "FastMathMatcher{mode=" + this.mode + ", limit=" + this.limit + "}"
    }

    override fun serialize(): SerializedMap {
        return SerializedMap.ofArray("mode", this.mode, "limit", this.limit)
    }

    init {
        this.mode = mode
        this.limit = limit
    }

    companion object {
        /**
         * 反序列化该匹配器
         *
         * @param map
         * @return
         */
        @JvmStatic
        fun deserialize(map: SerializedMap): FastMathMatcher {
            val mode: Int = map.getInteger("mode")!!.toInt()
            val limit: Int = map.getInteger("limit")!!.toInt()
            return FastMathMatcher(mode, limit)
        }

        /**
         * 将给定输入编译为匹配器
         *
         * @param input
         * @return
         */
        @JvmStatic
        fun compile(input: String): FastMathMatcher {
            val parts: Array<String> = input.split(" ").toTypedArray()
            if (parts.size == 1) {
                var limit: Int = 0
                try {
                    limit = Integer.parseInt(parts[0])
                } catch (ex: NumberFormatException) {
                    throw IllegalArgumentException("Invalid number: " + parts[0])
                }
                return FastMathMatcher(1, limit)
            }
            Valid.checkBoolean(
                parts.size == 2,
                "Invalid syntax. Expected: <mode> <number> (i.e. \'< 3\'). Got: " + input
            )
            val mode: String = parts[0]
            val limit: Int
            try {
                limit = Integer.parseInt(parts[1])
            } catch (ex: NumberFormatException) {
                throw IllegalArgumentException("Invalid number: " + parts[1])
            }
            when (mode) {
                "==" -> return FastMathMatcher(1, limit)
                ">" -> return FastMathMatcher(2, limit)
                ">=" -> return FastMathMatcher(3, limit)
                "<" -> return FastMathMatcher(4, limit)
                "<=" -> return FastMathMatcher(5, limit)
                else -> throw IllegalArgumentException("No such mode \'" + mode + "\'. Available modes: ==, >, >=, < and <=")
            }
        }
    }
}
