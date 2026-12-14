package top.brmc.devlib.model

import java.util.ArrayList
import java.util.regex.Pattern
import top.brmc.devlib.Common
import top.brmc.devlib.collection.StrictSet

/**
 * 一个用于判断某项是否在列表中的简单类。
 *
 * 示例：列表包含 "apple"、"red"、"car"，
 * 调用 isInList("car") 会得到 true。其他数据类型同理
 *
 * 如果使用 new IsInList("*") 或空列表创建，则所有内容都会匹配
 *
 * @param T
 */
class IsInList<T> private constructor(list: Iterable<T>, matchAll: Boolean) : Iterable<T> {
    /**
     * 用于匹配的内部集合
     */
    private val list: StrictSet<T>

    /**
     * 是否匹配所有内容？
     */
    private val matchAll: Boolean

    /**
     * 创建一个新的 IsInList
     *
     * @param list
     * @param matchAll
     */
    init {
        this.list = StrictSet(list)
        this.matchAll = matchAll
    }

    /**
     * 若给定值在此列表中则返回 true
     *
     * @param toEvaluateAgainst
     * @return
     */
    fun contains(toEvaluateAgainst: T): Boolean {
        // Return false when list is empty and we are not always true
        if (!this.matchAll && this.list.isEmpty()) return false
        return this.matchAll || this.list.contains(toEvaluateAgainst)
    }

    /**
     * 判断列表中是否有任何条目以该项开头。
     * 调用 toString() 进行不区分大小写的比较。
     *
     * @param toEvaluateAgainst
     * @return
     */
    fun startsWith(toEvaluateAgainst: T): Boolean {
        // Return false when list is empty and we are not always true
        if (!this.matchAll && this.list.isEmpty()) return false
        if (this.matchAll) return true
        val evaluatedString: String = toEvaluateAgainst.toString().lowercase()
        for (item in this.list) {
            val itemString: String = item.toString().lowercase()
            if (evaluatedString.startsWith(itemString)) return true
        }
        return false
    }

    /**
     * 判断列表中是否有任何条目匹配正则。
     * 调用 toString() 进行不区分大小写的比较。
     *
     * @param toEvaluateAgainst
     * @return
     */
    fun regexMatch(toEvaluateAgainst: T): Boolean {
        // Return false when list is empty and we are not always true
        if (!this.matchAll && this.list.isEmpty()) return false
        if (this.matchAll) return true
        val evaluatedString: String = toEvaluateAgainst.toString().lowercase()
        for (item in this.list) {
            val itemString: String = item.toString().lowercase()
            if (Pattern.compile(itemString).matcher(evaluatedString).find()) return true
        }
        return false
    }

    /**
     * 若列表等于 ["*"] 则返回 true
     *
     * @return
     */
    fun isEntireList(): Boolean {
        return this.matchAll
    }

    /**
     * @see java.lang.Iterable.iterator
     */
    override fun iterator(): Iterator<T> {
        return this.list.iterator()
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return "IsInList[entire=" + this.matchAll + ", list=" + Common.join(this.list) + "]"
    }

    /**
     * 用于匹配的内部集合
     */
    fun getList(): StrictSet<T> {
        return this.list
    }

    companion object {
        /**
         * 根据给定列表创建一个新的匹配列表
         *
         * @param T
         * @param list
         * @return
         */
        @JvmStatic
        fun <T> fromList(list: Iterable<T>): IsInList<T> {
            var matchAll: Boolean = false
            for (t in list) if ("*".equals(t)) {
                matchAll = true
                break
            }
            return IsInList<T>(list, matchAll)
        }

        /**
         * 创建一个始终返回 true 的匹配列表
         *
         * @param T
         * @return
         */
        @JvmStatic
        fun <T> fromStar(): IsInList<T> {
            return IsInList<T>(ArrayList<T>(), true)
        }
    }
}
