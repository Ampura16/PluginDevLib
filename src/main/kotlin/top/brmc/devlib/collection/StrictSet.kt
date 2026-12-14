package top.brmc.devlib.collection

import java.util.LinkedHashSet
import top.brmc.devlib.Common
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException

/**
 * 严格集合，只允许移除包含的元素，或添加不包含的元素。
 *
 * 否则会出错，可带可选错误消息。
 * @param E
 */
class StrictSet<E>
/**
 * 创建新的严格集合
 */
    () : StrictCollection("Cannot remove '%s' as it is not in the set!", "Value '%s' is already in the set!"),
    Iterable<E> {
    /**
     * 内部集合
     */
    private val set: MutableSet<E> = LinkedHashSet()

    /**
     * 从给定元素创建新集合
     *
     * @param elements
     */
    @SafeVarargs
    constructor(vararg elements: E) : this() {
        this.addAll(elements.asList())
    }

    /**
     * 从给定元素创建新集合
     *
     * @param oldList
     */
    constructor(oldList: Iterable<E>) : this() {
        this.addAll(oldList)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Methods below trigger strict checks
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 从集合移除给定元素，
     * 若为 null 或不在集合中则失败
     *
     * @param value
     */
    fun remove(value: E) {
        if (value == null) throw FoException("Cannot remove null values")
        val removed: Boolean = this.set.remove(value)

        Valid.checkBoolean(removed, String.format(this.getCannotRemoveMessage(), value))
    }

    /**
     * 从集合移除给定元素
     *
     * @param value
     */
    fun removeWeak(value: E) {
        this.set.remove(value)
    }

    /**
     * 向集合添加所有元素
     *
     * @param collection
     */
    fun addAll(collection: Iterable<E>) {
        for (`val` in collection) this.add(`val`)
    }

    /**
     * 向集合添加给定元素，
     * 若为 null 或已在集合中则失败
     *
     * @param key
     */
    fun add(key: E) {
        if (key == null) throw FoException("Cannot add null values")
        Valid.checkBoolean(!this.set.contains(key), String.format(this.getCannotAddMessage(), key))

        this.set.add(key)
    }

    /**
     * 向集合添加给定元素
     *
     * @param key
     */
    fun override(key: E) {
        this.set.add(key)
    }

    /**
     * 返回第一个值，若列表为空则为 null
     *
     * @return
     */
    
    fun first(): E? {
        return if (this.set.isEmpty()) null else this.set.iterator().next()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Methods without throwing errors below
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若集合包含给定元素则返回 true
     *
     * @param key
     * @return
     */
    fun contains(key: E): Boolean {
        return this.set.contains(key)
    }

    /**
     * 清空集合
     */
    fun clear() {
        this.set.clear()
    }

    /**
     * 若集合为空则返回 true
     *
     * @return
     */
    fun isEmpty(): Boolean {
        return this.set.isEmpty()
    }

    /**
     * 返回集合大小
     *
     * @return
     */
    fun size(): Int {
        return this.set.size
    }

    /**
     * 返回集合的原始 Java 实现
     *
     * @return
     */
    fun getSource(): MutableSet<E> {
        return this.set
    }

    /**
     * 返回用给定分隔符连接的所有集合值
     *
     * @param separator
     * @return
     */
    fun join(separator: String): String {
        return Common.join(this.set, separator)
    }

    /**
     * 将本集合作为数组返回
     *
     * @param e
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun toArray(e: Array<E>): Array<E> {
        val size: Int = this.set.size
        if (e.size >= size) {
            var i = 0
            for (item in this.set) {
                e[i] = item
                i++
            }
            if (e.size > size) (e as Array<E?>)[size] = null
            return e
        }
        val array: Array<E> =
            java.lang.reflect.Array.newInstance(e.javaClass.getComponentType(), size) as Array<E>
        var i = 0
        for (item in this.set) {
            array[i] = item
            i++
        }
        return array
    }

    /**
     * 返回集合迭代器
     */
    override fun iterator(): Iterator<E> {
        return this.set.iterator()
    }

    /**
     * 将本集合作为序列化对象列表返回
     */
    override fun serialize(): Any? {
        return SerializeUtil.serialize(this.getMode(), this.set)
    }

    override fun toString(): String {
        return "StrictSet{\n\t" + Common.join(this.set, "\n\t") + "\n}"
    }
}
