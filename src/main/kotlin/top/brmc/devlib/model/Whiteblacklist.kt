package top.brmc.devlib.model

import java.util.ArrayList
import java.util.HashSet
import java.util.regex.Pattern
import top.brmc.devlib.Common
import top.brmc.devlib.Valid

/**
 * 表示一种根据列表检查白名单或黑名单的简单方式，
 * 参见 [Whiteblacklist]
 */
class Whiteblacklist(items: MutableList<String>, compileAsPatterns: Boolean) {
    /**
     * 条目列表
     */
    private val items: MutableSet<String>

    /**
     * 预编译为模式格式的条目列表
     */
    private val patterns: MutableSet<Pattern>

    /**
     * 模式是否已编译？
     */
    private val compileAsPatterns: Boolean

    /**
     * 用于将条目与某一项进行匹配
     *
     * true = 除外
     * false = 仅限
     */
    private val whitelist: Boolean

    /**
     * 当列表设置为 ["*"] 时的特殊标记，此时对所有内容
     * 始终返回 true
     */
    private val entireList: Boolean

    /**
     * 根据给定列表创建一个新的白名单/黑名单
     *
     * 如果第一行等于 '@blacklist'，匹配方式将为
     * 黑名单（仅限规则），否则为白名单（除外规则）
     *
     * @param items
     */
    constructor(items: MutableList<String>) : this(items, false) {
        if (items == null) {
            throw NullPointerException("items is marked non-null but is null")
        }
    }

    /**
     * 根据给定列表创建一个新的白名单/黑名单
     *
     * 如果第一行等于 '@blacklist'，匹配方式将为
     * 黑名单（仅限规则），否则为白名单（除外规则）
     *
     * @param items
     * @param compileAsPatterns 是否预编译列表以获得最佳性能？
     */
    init {
        if (items == null) {
            throw NullPointerException("items is marked non-null but is null")
        }
        this.patterns = HashSet()
        this.compileAsPatterns = compileAsPatterns
        if (!items.isEmpty()) {
            val firstLine: String = items.get(0)
            val secondLine: String = if (items.size > 1) items.get(1) else ""
            var entireList: Boolean = false
            var whitelist: Boolean = true
            if ("*".equals(firstLine) || "*".equals(secondLine)) entireList = true
            if ("@blacklist".equals(firstLine) || "@blacklist".equals(secondLine)) whitelist = false
            val copyList: MutableList<String> = ArrayList()
            for (item in items) if (!"*".equals(item) && !"@blacklist".equals(item)) copyList.add(item)
            this.items = HashSet(copyList)
            this.whitelist = whitelist
            this.entireList = entireList
            this.patterns.clear()
            if (compileAsPatterns) for (item in this.items) this.patterns.add(Common.compilePattern(item))
        } else {
            this.items = HashSet()
            this.whitelist = true
            this.entireList = false
        }
    }

    /**
     * 判断给定集合是否至少包含一个匹配项
     *
     * @param items
     * @return
     */
    fun isInList(items: MutableCollection<String>): Boolean {
        if (this.entireList) if (this.whitelist && !items.isEmpty()) return true
        else if (!this.whitelist && items.isEmpty()) return true
        for (item in items) if (this.isInList(item)) return true
        return false
    }

    /**
     * 若 [Valid.isInList] 返回 true 则返回 true，
     * 并根据 [isWhitelist] 标记取反
     *
     * @param item
     * @return
     */
    fun isInList(item: String): Boolean {
        if (this.entireList) return this.whitelist
        val match: Boolean = Valid.isInList(item, this.items)
        return if (this.whitelist) match else !match
    }

    /**
     * 若 [Valid.isInListRegex] 返回 true 则返回 true，
     * 并根据 [isWhitelist] 标记取反
     *
     * @param item
     * @return
     */
    fun isInListRegex(item: String): Boolean {
        if (this.entireList) return this.whitelist
        val match: Boolean =
            if (this.compileAsPatterns) Valid.isInListRegexFast(item, this.patterns) else Valid.isInListRegex(
                item,
                this.items
            )
        return if (this.whitelist) match else !match
    }

    /**
     * 若 [Valid.isInListStartsWith] 返回 true 则返回 true，
     * 并根据 [isWhitelist] 标记取反
     *
     * @param item
     * @return
     */
    fun isInListStartsWith(item: String): Boolean {
        if (this.entireList) return this.whitelist
        val match: Boolean = Valid.isInListStartsWith(item, this.items)
        return if (this.whitelist) match else !match
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return "{" + (if (this.entireList) "entire list" else if (this.whitelist) "whitelist" else "blacklist") + " " + this.items + "}"
    }

    /**
     * 条目列表
     */
    fun getItems(): MutableSet<String> {
        return this.items
    }

    /**
     * 用于将条目与某一项进行匹配
     *
     * true = 除外
     * false = 仅限
     */
    fun isWhitelist(): Boolean {
        return this.whitelist
    }

    /**
     * 当列表设置为 ["*"] 时的特殊标记，此时对所有内容
     * 始终返回 true
     */
    fun isEntireList(): Boolean {
        return this.entireList
    }
}
