package top.brmc.devlib.collection

import java.util.ArrayList
import java.util.LinkedHashMap
import java.util.Map.Entry
import java.util.function.BiConsumer
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException

/**
 * 严格映射，只允许移除包含的元素，或添加不包含的元素。
 *
 * 否则会出错，可带可选错误消息。
 * @param K
 * @param V
 */
class StrictMap<K, V> : StrictCollection {
    /**
     * 保存值-键对的内部映射
     */
    private val map: MutableMap<K, V> = LinkedHashMap()

    /**
     * 创建新的严格映射
     */
    constructor() : super("Cannot remove '%s' as it is not in the map!", "Key '%s' is already in the map --> '%s'")

    /**
     * 用自定义的已存在/不存在错误消息创建新的严格映射
     *
     * @param removeMessage
     * @param addMessage
     */
    constructor(removeMessage: String, addMessage: String) : super(removeMessage, addMessage)

    /**
     * 从给定旧映射创建新的严格映射
     *
     * @param copyOf
     */
    constructor(copyOf: MutableMap<K, V>) : this() {
        this.putAll(copyOf)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Methods below trigger strict checks
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 按值从映射移除第一个给定元素，若不存在则失败
     *
     * @param value
     */
    fun removeByValue(value: V) {
        for (e in this.map.entries) if (e.value?.equals(value) == true) {
            this.map.remove(e.key)
            return
        }

        throw NullPointerException(String.format(this.getCannotRemoveMessage(), value))
    }

    /**
     * 移除所有键，若一个或多个不包含则失败
     *
     * @param keys
     * @return
     */
    fun removeAll(keys: MutableCollection<K>): Array<Any?> {
        val removedKeys: MutableList<V> = ArrayList()

        for (key in keys) removedKeys.add(this.remove(key))

        val array: Array<Any?> = arrayOfNulls(removedKeys.size)
        for (i in removedKeys.indices) array[i] = removedKeys.get(i)
        return array
    }

    /**
     * 按键从映射移除给定元素，若不存在则失败
     *
     * @param key
     * @return
     */
    fun remove(key: K): V {
        val removed: V? = this.removeWeak(key)
        if (removed == null) throw FoException(String.format(this.getCannotRemoveMessage(), key))

        return removed
    }

    /**
     * 向映射放入新键值对，若键已存在则失败
     *
     * @param key
     * @param value
     */
    fun put(key: K, value: V) {
        Valid.checkBoolean(
            !this.map.containsKey(key),
            String.format(this.getCannotAddMessage(), key, this.map.get(key))
        )

        this.override(key, value)
    }

    /**
     * 将给定映射放入本映射，若键已存在则失败
     *
     * @param m
     */
    fun putAll(m: StrictMap<out K, out V>) {
        for (e in m.entrySet()) Valid.checkBoolean(
            !this.map.containsKey(e.getKey()),
            String.format(this.getCannotAddMessage(), e.getKey(), this.map.get(e.getKey()))
        )

        this.override(m)
    }

    /**
     * 将给定映射放入本映射，若键已存在则失败
     *
     * @param m
     */
    fun putAll(m: MutableMap<out K, out V>) {
        for (e in m.entries) Valid.checkBoolean(
            !this.map.containsKey(e.key),
            String.format(this.getCannotAddMessage(), e.key, this.map.get(e.key))
        )

        this.override(m)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Methods without throwing errors below
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 移除给定值，若不包含则什么都不做
     *
     * @param value
     * @return
     */
    fun removeWeak(value: K): V? {
        return this.map.remove(value)
    }

    /**
     * 向映射放入新键值对，覆盖旧的
     *
     * @param key
     * @param value
     */
    fun override(key: K, value: V) {
        this.map.put(key, value)
    }

    /**
     * 向映射放入新键值对，覆盖旧的
     *
     * @param map
     */
    fun override(map: StrictMap<out K, out V>) {
        this.override(map.map)
    }

    /**
     * 向映射放入新键值对，覆盖旧的
     *
     * @param map
     */
    fun override(map: MutableMap<out K, out V>) {
        this.map.putAll(map)
    }

    /**
     * 若键存在则正常返回，否则放入并返回它。
     *
     * @param key
     * @param defaultToPut
     * @return
     */
    fun getOrPut(key: K, defaultToPut: V): V? {
        if (this.containsKey(key)) return this.get(key)

        this.put(key, defaultToPut)
        return defaultToPut
    }

    /**
     * 按值返回第一个键，若未找到则为 null
     *
     * @param value
     * @return
     */
    fun getKeyFromValue(value: V): K? {
        for (e in this.map.entries) if (e.value?.equals(value) == true) return e.key

        return null
    }

    /**
     * 返回映射中的键，若未设置则为 null
     *
     * @param key
     * @return
     */
    fun get(key: K): V? {
        return this.map.get(key)
    }

    /**
     * 返回映射中的键，若未设置则返回默认参数
     *
     * @param key
     * @param def
     * @return
     */
    fun getOrDefault(key: K, def: V): V? {
        return this.map.getOrDefault(key, def)
    }

    /**
     * 返回映射中第一个键值对的第一个键值，若映射为空则为 null
     *
     * @return
     */
    
    fun firstKey(): K? {
        return if (this.map.isEmpty()) null else this.map.keys.iterator().next()
    }

    /**
     * 返回映射中第一个键值对的第一个值，若映射为空则为 null
     *
     * @return
     */
    
    fun firstValue(): V? {
        return if (this.map.isEmpty()) null else this.map.values.iterator().next()
    }

    /**
     * 若键不为 null 且包含则返回 true
     *
     * @param key
     * @return
     */
    fun containsKey(key: K): Boolean {
        return if (key == null) false else this.map.containsKey(key)
    }

    /**
     * 若值不为 null 且包含则返回 true
     *
     * @param value
     * @return
     */
    fun containsValue(value: V): Boolean {
        return if (value == null) false else this.map.containsValue(value)
    }

    /**
     * 对每个键值对执行给定操作
     *
     * @param consumer
     */
    fun forEachIterate(consumer: BiConsumer<K, V>) {
        for (entry in this.entrySet()) consumer.accept(entry.getKey(), entry.getValue())
    }

    /**
     * 获取映射条目
     *
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun entrySet(): MutableSet<Entry<K, V>> {
        return this.map.entries as MutableSet<Entry<K, V>>
    }

    /**
     * 获取映射键
     *
     * @return
     */
    fun keySet(): MutableSet<K> {
        return this.map.keys
    }

    /**
     * 获取映射值
     *
     * @return
     */
    fun values(): MutableCollection<V> {
        return this.map.values
    }

    /**
     * 清空映射
     */
    fun clear() {
        this.map.clear()
    }

    /**
     * 若映射为空则返回 true
     *
     * @return
     */
    fun isEmpty(): Boolean {
        return this.map.isEmpty()
    }

    /**
     * 返回原始 Java 映射
     *
     * @return
     */
    fun getSource(): MutableMap<K, V> {
        return this.map
    }

    /**
     * 返回映射大小
     *
     * @return
     */
    fun size(): Int {
        return this.map.size
    }

    /**
     * 序列化列表中的每个值，以便存入设置
     */
    override fun serialize(): Any? {
        if (!this.map.isEmpty()) {
            val copy: MutableMap<Any?, Any?> = LinkedHashMap()

            for (entry in this.entrySet()) {
                val `val`: V? = entry.getValue()

                if (`val` != null) {
                    val key: Any? = entry.getKey()
                    copy.put(
                        if (key == null) null else SerializeUtil.serialize(this.getMode(), key),
                        SerializeUtil.serialize(this.getMode(), `val`)
                    )
                }
            }

            return copy
        }

        return this.getSource()
    }

    override fun toString(): String {
        return this.map.toString()
    }
}
