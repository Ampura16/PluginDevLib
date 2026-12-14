package top.brmc.devlib.remain.nbt

import java.util.ArrayList

interface ReadableNBTList<T> : List<T>, Iterable<T> {
    /**
     * 获取具有给定 id 的对象。
     *
     * @param id 要获取的对象的 id。
     * @return 具有给定 id 的对象。
     */
    override fun get(id: Int): T

    /**
     * 返回此列表中的元素数量。
     *
     * @return 列表的大小。
     */
    override val size: Int

    /**
     * 返回此标签的类型
     *
     * @return 标签的类型。
     */
    fun getType(): NBTType

    /**
     * 若列表为空则返回 true，否则返回 false。
     *
     * @return 布尔值。
     */
    override fun isEmpty(): Boolean

    /**
     * 若此列表包含指定元素则返回 true。
     *
     * @param o 要在列表中查找的对象。
     * @return 布尔值。
     */
    override fun contains(o: T): Boolean

    /**
     * 返回指定元素在此列表中第一次出现的索引；
     * 若此列表不包含该元素则返回 -1。
     *
     * @param o 要查找的对象。
     * @return 指定元素在此列表中第一次出现的索引；
     * 若此列表不包含该元素则返回 -1。
     */
    override fun indexOf(o: T): Int

    /**
     * 若此集合包含指定集合中的所有元素
     * 则返回 true
     *
     * @param c 要检查是否全部包含在此列表中的集合
     * @return 布尔值。
     */
    override fun containsAll(c: Collection<T>): Boolean

    /**
     * 返回指定元素在此列表中最后一次出现的索引；
     * 若此列表不包含该元素则返回 -1
     *
     * @param o 要查找的对象。
     * @return 指定元素在此列表中最后一次出现的索引；
     * 若此列表不包含该元素则返回 -1。
     */
    override fun lastIndexOf(o: T): Int

    /**
     * 返回按正确顺序（从第一个到最后一个元素）
     * 包含此列表所有元素的数组。
     *
     * @return 对象数组。
     */
    fun toArray(): Array<Any?>

    /**
     * 返回按正确顺序（从第一个到最后一个元素）
     * 包含此列表所有元素的数组。
     *
     * @param a 用于存放列表元素的数组（如果它足够大）；
     * 否则会为此分配一个具有相同运行时类型的
     * 新数组。
     * @return 包含列表元素的数组。
     */
    fun <E> toArray(a: Array<E>): Array<E>

    /**
     * 返回此列表中从 fromIndex（含）到
     * toIndex（不含）之间部分的视图
     *
     * @param fromIndex 子列表的起始索引（含）。
     * @param toIndex   子列表中最后一个元素的索引。
     * @return 此列表中指定范围的视图。
     */
    override fun subList(fromIndex: Int, toIndex: Int): MutableList<T>

    /**
     * 创建一个包含此列表所有条目的新列表。
     *
     * @return 流中元素组成的列表。
     */
    fun toListCopy(): MutableList<T> {
        val list: MutableList<T> = ArrayList()
        this.iterator().forEachRemaining(list::add)
        return list
    }
}
