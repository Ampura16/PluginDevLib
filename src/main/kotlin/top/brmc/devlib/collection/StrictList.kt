package top.brmc.devlib.collection

import java.util.ArrayList
import top.brmc.devlib.Common
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException

/**
 * 严格列表，只允许移除包含的元素，或添加不包含的元素。
 *
 * 否则会出错，可带可选错误消息。
 * @param E
 */
class StrictList<E>
/**
 * 创建新的空列表
 */
    () : StrictCollection("Cannot remove '%s' as it is not in the list!", "Value '%s' is already in the list!"),
    Iterable<E> {
    /**
     * 内部列表
     */
    private val list: MutableList<E> = ArrayList()

    /**
     * 用给定元素创建新列表
     *
     * @param elements
     */
    @SafeVarargs
    constructor(vararg elements: E) : this() {
        this.addAll(elements.asList())
    }

    /**
     * 用给定元素创建新列表
     *
     * @param oldList
     */
    constructor(oldList: Iterable<E>) : this() {
        this.addAll(oldList)
    }

    /**
     * 返回默认的 Java [ArrayList]
     *
     * @return
     */
    fun getSource(): MutableList<E> {
        return this.list
    }

    // ------------------------------------------------------------------------------------------------------------
    // Methods below trigger strict checks
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定下标的值并立即移除它
     *
     * @param index
     * @return
     */
    fun getAndRemove(index: Int): E {
        val e: E = this.list.get(index)
        this.remove(index)

        return e
    }

    /**
     * 移除给定键
     *
     * @param key
     */
    fun remove(key: E) {
        val removed: Boolean = this.removeWeak(key)

        Valid.checkBoolean(removed, String.format(this.getCannotRemoveMessage(), key))
    }

    /**
     * 移除给定下标处的键
     *
     * @param index
     * @return
     */
    fun remove(index: Int): E {
        val removed: E = this.list.removeAt(index)

        if (removed == null) throw FoException(String.format(this.getCannotRemoveMessage(), "index: " + index))
        return removed
    }

    /**
     * 添加给定元素
     *
     * @param elements
     */
    fun addAll(elements: Iterable<E>) {
        for (key in elements) this.add(key)
    }

    /**
     * 若元素不存在则添加它
     *
     * @param key
     */
    fun addIfNotExist(key: E) {
        if (!this.contains(key)) this.add(key)
    }

    /**
     * 向列表添加元素
     *
     * @param key
     */
    fun add(key: E) {
        if (key == null) throw FoException("Cannot add null values")
        Valid.checkBoolean(!this.list.contains(key), String.format(this.getCannotAddMessage(), key))

        this.addWeak(key)
    }

    /**
     * 从起始下标创建列表副本
     *
     * @param startIndex
     * @return
     */
    fun range(startIndex: Int): StrictList<E> {
        Valid.checkBoolean(
            startIndex <= this.list.size,
            "Start index out of range " + startIndex + " vs. list size " + this.list.size
        )
        val ranged: StrictList<E> = StrictList<E>()

        for (i in startIndex..<this.list.size) ranged.add(this.list.get(i))

        return ranged
    }

    /**
     * 返回第一个值，若列表为空则为 null
     *
     * @return
     */
    
    fun first(): E? {
        return if (this.list.isEmpty()) null else this.list.get(0)
    }

    /**
     * 返回最后一个值，若列表为空则为 null
     *
     * @return
     */
    
    fun last(): E? {
        return if (this.list.isEmpty()) null else this.list.get(this.list.size - 1)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Methods without throwing errors below
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 移除给定键，若不存在也不抛错
     *
     * @param value
     * @return
     */
    fun removeWeak(value: E): Boolean {
        if (value == null) throw FoException("Cannot remove null values")

        return this.list.remove(value)
    }

    /**
     * 添加所有键，即使它们已存在
     *
     * @param keys
     */
    fun addWeakAll(keys: Iterable<E>) {
        for (key in keys) this.addWeak(key)
    }

    /**
     * 将给定键添加到列表末尾，不管它是否已存在
     *
     * @param key
     */
    fun addWeak(key: E) {
        this.list.add(key)
    }

    /**
     * 将键设置到指定下标
     *
     * @param index
     * @param key
     */
    fun set(index: Int, key: E) {
        this.list.set(index, key)
    }

    /**
     * 返回值或默认值
     *
     * @param index
     * @param def
     * @return
     */
    fun getOrDefault(index: Int, def: E): E {
        return if (index < this.list.size) this.list.get(index) else def
    }

    /**
     * 返回给定下标的值
     *
     * @param index
     * @return
     */
    fun get(index: Int): E {
        return this.list.get(index)
    }

    /**
     * 若列表包含该键则返回 true
     *
     * 若键是字符串，包含（忽略大小写）则返回 true
     *
     * @param key
     * @return
     */
    fun contains(key: E): Boolean {
        for (other in this.list) {
            if (other is String && key is String) if ((other as String).equals(key as String, ignoreCase = true)) return true

            if (other?.equals(key) == true) return true
        }

        return false
    }

    /**
     * 返回此列表指定 fromIndex（含）到
     * toIndex（不含）之间部分的视图。（若 fromIndex 与 toIndex 相等，
     * 返回的列表为空。）返回的列表由本列表支持，
     * 因此返回列表中的非结构性修改会反映到本列表，
     * 反之亦然。返回的列表支持本列表支持的所有可选
     * 列表操作。
     *
     * @param fromIndex
     * @param toIndex
     * @return
     */
    fun subList(fromIndex: Int, toIndex: Int): MutableList<E> {
        return this.list.subList(fromIndex, toIndex)
    }

    /**
     * 移除该列表的每一个元素！
     */
    fun clear() {
        this.list.clear()
    }

    /**
     * 若列表为空则返回 true
     *
     * @return
     */
    fun isEmpty(): Boolean {
        return this.list.isEmpty()
    }

    /**
     * 获取列表大小
     *
     * @return
     */
    fun size(): Int {
        return this.list.size
    }

    /**
     * 返回用给定分隔符连接的所有列表值
     *
     * @param separator
     * @return
     */
    fun join(separator: String): String {
        return Common.join(this.list, separator)
    }

    /**
     * 见 [List.toArray]
     *
     * @param e
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun toArray(e: Array<E>): Array<E> {
        val size: Int = this.list.size
        if (e.size >= size) {
            var i = 0
            for (item in this.list) {
                e[i] = item
                i++
            }
            if (e.size > size) (e as Array<E?>)[size] = null
            return e
        }
        val array: Array<E> =
            java.lang.reflect.Array.newInstance(e.javaClass.getComponentType(), size) as Array<E>
        var i = 0
        for (item in this.list) {
            array[i] = item
            i++
        }
        return array
    }

    /**
     * 返回 [List.toArray]
     *
     * @return
     */
    fun toArray(): Array<Any?> {
        val array: Array<Any?> = arrayOfNulls(this.list.size)
        for (i in this.list.indices) array[i] = this.list.get(i)
        return array
    }

    /**
     * 见 [List.iterator]
     */
    override fun iterator(): Iterator<E> {
        return this.list.iterator()
    }

    /**
     * 序列化列表中的每个值，以便存入 YAML 设置
     */
    override fun serialize(): Any? {
        return SerializeUtil.serialize(this.getMode(), this.list)
    }

    /**
     * 返回此列表的字符串表示
     *
     * 注意：存入文件请调用 [serialize]
     */
    override fun toString(): String {
        return this.list.toString()
    }
}
