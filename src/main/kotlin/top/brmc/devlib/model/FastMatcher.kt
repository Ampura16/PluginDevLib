package top.brmc.devlib.model

import java.util.ArrayList
import java.util.regex.Pattern
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap

/**
 * 一个仿照正则表达式、功能极其有限的简单匹配器，为了
 * 最大化性能和效率而有意精简。
 *
 * 它以四种不同模式匹配条目：
 * 1. 模式以 * 开头时，判断消息是否以该内容开头；
 * 2. 模式以 * 结尾时，判断消息结尾；
 * 3. 以 " 开头并以 " 结尾时，判断是否相等；
 * 4. 其他情况下，判断消息是否包含该模式
 *
 * 可以使用 | 分隔多个匹配项，例如 DIAMOND_*|GOLDEN_* 等
 * 可以使用 '*' 匹配所有内容
 *
 * 如果你仍然想要/需要使用正则，可以在消息前加上 "* " 前缀，然后按
 * 正常方式匹配，例如 "* ^DIAMOND_(SWORD|HOE)"
 *
 * 示例：DIAMOND_* 会匹配所有 DIAMOND_HOE、DIAMOND_SPADE 等，但不会匹配 SUPERDIAMOND_SPADE
 *
 * 设计原因：Protect 插件会将背包中的每个槽位（27 + 盔甲）与所有规则进行比对，
 * 而使用复杂的正则类会严重拖慢性能。
 */
class FastMatcher private constructor(
    pattern: Pattern?,
    rawPattern: String,
    matchers: Array<Matcher>?
) : ConfigSerializable {
    /**
     * 完整的正则类
     */
    private val pattern: Pattern?

    /**
     * 原始模式
     */
    private val rawPattern: String

    /**
     * 匹配器列表，模式为 * 时为 null
     */
    
    private val matchers: Array<Matcher>?

    /**
     * 返回此匹配器是否匹配给定消息，
     * 区分大小写
     *
     * @param message
     * @return
     */
    fun find(message: String): Boolean {
        // Indicates we match everything
        val matchers = this.matchers
        if (matchers == null) return true
        if (message.isEmpty()) return false
        // Indicate regex is used
        val pattern = this.pattern
        if (pattern != null) return pattern.matcher(message).find()
        // Use our matching
        for (matcher in matchers) {
            Valid.checkNotEmpty(
                matcher.getPattern(),
                "Matcher pattern cannot be empty! Use * instead to match everything in " + this
            )
            if (matcher.find(message)) return true
        }
        return false
    }

    override fun toString(): String {
        return "FastMatcher{pattern=" + rawPattern + "}"
    }

    override fun serialize(): SerializedMap {
        return SerializedMap.ofArray("Pattern", this.rawPattern)
    }

    /**
     * 完整的正则类
     */
    fun getPattern(): Pattern? {
        return this.pattern
    }

    /**
     * 原始模式
     */
    fun getRawPattern(): String {
        return this.rawPattern
    }

    /**
     * 匹配器列表，模式为 * 时为 null
     */
    
    fun getMatchers(): Array<Matcher>? {
        return this.matchers
    }

    init {
        this.pattern = pattern
        this.rawPattern = rawPattern
        this.matchers = matchers
    }

    companion object {
        /**
         * 反序列化该匹配器
         *
         * @param map
         * @return
         */
        @JvmStatic
        fun deserialize(map: SerializedMap): FastMatcher {
            return compile(map.getString("Pattern")!!)
        }

        /**
         * 根据给定模式编译匹配器
         *
         * @param pattern
         * @return
         */
        @JvmStatic
        fun compile(pattern: String): FastMatcher {
            if ("*".equals(pattern)) return FastMatcher(null, pattern, null)
            else if (pattern.startsWith("* ")) return FastMatcher(
                Pattern.compile(
                    pattern.substring(
                        2
                    )
                ), pattern, null
            )
            val matchers: MutableList<Matcher> = ArrayList()
            for (part in pattern.split("\\|")) matchers.add(Matcher.compile(part))
            return FastMatcher(
                null,
                pattern,
                matchers.toTypedArray()
            )
        }

        /**
         * 根据给定列表编译匹配器列表
         *
         * @param list
         * @return
         */
        @JvmStatic
        fun compileFromList(list: MutableList<String>): MutableList<FastMatcher> {
            val matchers: MutableList<FastMatcher> = ArrayList()
            for (pattern in list) matchers.add(compile(pattern))
            return matchers
        }
    }
}

class Matcher private constructor(pattern: String, mode: Int) {
    /**
     * 按模式调整后的匹配内容，见上文
     */
    private val pattern: String

    /**
     * 匹配模式
     */
    private val mode: Int

    /**
     * 若该模式匹配给定消息则返回 true
     * @param message
     * @return
     */
    fun find(message: String): Boolean {
        if (this.mode == 1) return message.startsWith(this.pattern)
        else if (this.mode == 2) return message.endsWith(this.pattern)
        else if (this.mode == 3) return message.equals(this.pattern)
        else return message.contains(this.pattern)
    }

    /**
     * 按模式调整后的匹配内容，见上文
     */
    fun getPattern(): String {
        return this.pattern
    }

    /**
     * 匹配模式
     */
    fun getMode(): Int {
        return this.mode
    }

    init {
        this.pattern = pattern
        this.mode = mode
    }

    companion object {
        /**
         * 根据给定模式编译匹配器，区分大小写。
         *
         * @param pattern
         * @return
         */
        @JvmStatic
        fun compile(pattern: String): Matcher {
            var pattern: String = pattern
            var mode: Int = 4
            if (pattern.startsWith("*")) {
                mode = 1
                pattern = pattern.substring(1)
            } else if (pattern.endsWith("*")) {
                mode = 2
                pattern = pattern.substring(0, pattern.length - 1)
            } else if (pattern.startsWith("\"") && pattern.endsWith("\"")) {
                mode = 3
                pattern = pattern.substring(1, pattern.length - 1)
            }
            return Matcher(pattern, mode)
        }
    }
}
