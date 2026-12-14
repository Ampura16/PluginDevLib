package top.brmc.devlib.remain.nbt

import java.util.UUID
import org.bukkit.inventory.ItemStack

interface ReadWriteNBT : ReadableNBT {
    /**
     * 将 comp 中的所有数据合并到此 compound。此操作一次完成，因此
     * 也适用于方块实体/实体
     *
     * @param comp
     */
    fun mergeCompound(comp: ReadableNBT?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setString(key: String, value: String?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setInteger(key: String, value: Int?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setDouble(key: String, value: Double?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setByte(key: String, value: Byte?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setShort(key: String, value: Short?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setLong(key: String, value: Long?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setFloat(key: String, value: Float?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setByteArray(key: String, value: ByteArray?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setIntArray(key: String, value: IntArray?)

    /**
     * 设置器
     *
     * 需要 1.16+
     *
     * @param key
     * @param value
     */
    fun setLongArray(key: String, value: LongArray?)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setBoolean(key: String, value: Boolean?)

    /**
     * 将 ItemStack 以 compound 形式保存到给定键下
     *
     * @param key
     * @param item
     */
    fun setItemStack(key: String, item: ItemStack)

    /**
     * 将 ItemStack 数组以 compound 形式保存到给定键下
     *
     * @param key
     * @param items
     */
    fun setItemStackArray(key: String, items: Array<ItemStack>)

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    fun setUUID(key: String, value: UUID)

    /**
     * @param key 删除给定的键
     */
    fun removeKey(key: String)

    /**
     * 与 addCompound 相同，只是名称更能体现其作用
     *
     * @param name
     * @return
     */
    fun getOrCreateCompound(name: String): ReadWriteNBT

    /**
     * @param name
     * @return Compound 实例，或 null
     */
    override fun getCompound(name: String): ReadWriteNBT?

    /**
     * 返回解析后的 compound，并按需创建 compound。
     *
     * @param key 路径键，以 '.' 分隔。例如："foo.bar.baz"。点号可以
     * 用反斜杠转义。
     * @return 解析后的 compound。
     */
    fun resolveOrCreateCompound(key: String): ReadWriteNBT?

    /**
     * 通过所提供的处理器将对象设置到键上。
     *
     * @param T
     * @param key
     * @param value
     * @param handler
     */
    fun <T> set(key: String, value: T, handler: NBTHandler<T>)

    /**
     * 将键设置为给定的 Enum 值，以 String 形式存储。传入 null
     * 作为值时会改为调用 removeKey(key)。
     *
     * @param E
     * @param key
     * @param value
     */
    fun <E : Enum<*>> setEnum(key: String, value: E?)

    override fun getStringList(name: String): ReadWriteNBTList<String>?

    override fun getIntegerList(name: String): ReadWriteNBTList<Integer>?

    override fun getIntArrayList(name: String): ReadWriteNBTList<IntArray>?

    override fun getUUIDList(name: String): ReadWriteNBTList<UUID>?

    override fun getFloatList(name: String): ReadWriteNBTList<Float>?

    override fun getDoubleList(name: String): ReadWriteNBTList<Double>?

    override fun getLongList(name: String): ReadWriteNBTList<Long>?

    override fun getCompoundList(name: String): ReadWriteNBTCompoundList?

    override fun resolveCompound(key: String): ReadWriteNBT?

    /**
     * 移除此 compound 中的所有键
     */
    fun clearNBT()
}
