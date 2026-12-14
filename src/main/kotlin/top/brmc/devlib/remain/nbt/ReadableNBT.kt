package top.brmc.devlib.remain.nbt

import java.io.OutputStream
import java.util.UUID
import org.bukkit.inventory.ItemStack

/**
 * 此接口只公开获取数据的方法，不会对底层对象
 * 做任何修改。
 *
 * @author tr7zw
 */
interface ReadableNBT {
    /**
     * 给定一个键，返回与该键关联的值。
     *
     * @param key 要获取其值的键。
     * @return 该键的值。
     */
    fun getString(key: String): String?

    /**
     * 给定一个键，以 Integer 形式返回与该键关联的值；若找不到该键
     * 则返回 0。
     *
     * @param key 要查找的键。
     * @return 该键的值。
     */
    fun getInteger(key: String): Integer?

    /**
     * 以 double 形式返回与给定键关联的值；找不到则返回 0。
     *
     * @param key 要获取的键。
     * @return double 值
     */
    fun getDouble(key: String): Double?

    /**
     * 以 byte 形式获取给定键的值；若找不到该键则返回 0。
     *
     * @param key 要获取其值的键。
     * @return byte 值
     */
    fun getByte(key: String): Byte?

    /**
     * 以 Short 形式返回该键的值；若找不到该键则返回 0。
     *
     * @param key 要获取其值的键。
     * @return short 值
     */
    fun getShort(key: String): Short?

    /**
     * 以 Long 形式返回与给定键关联的值；若找不到该键
     * 则返回 0。
     *
     * @param key 要获取其值的键。
     * @return Long 对象
     */
    fun getLong(key: String): Long?

    /**
     * 以 Float 形式返回给定键的值；若该键不存在
     * 则返回 0。
     *
     * @param key 要获取的键。
     * @return float 值
     */
    fun getFloat(key: String): Float?

    /**
     * 以 byte 数组形式返回与给定键关联的值；若找不到该键
     * 则返回 null。
     *
     * @param key 用于获取值的键。
     * @return byte 数组。
     */
    fun getByteArray(key: String): ByteArray?

    /**
     * 以整数数组形式返回与给定键关联的值；若该键不存在
     * 则返回 null。
     *
     * @param key 要获取其值的键。
     * @return 整数数组。
     */
    fun getIntArray(key: String): IntArray?

    /**
     * 以 long 数组形式返回与给定键关联的值；若该键不存在
     * 则返回 null。
     *
     * 需要 1.16+
     *
     * @param key 要获取其值的键。
     * @return long 数组。
     */
    fun getLongArray(key: String): LongArray?

    /**
     * 返回与给定键关联的值；若找不到该键
     * 则返回 false。
     *
     * @param key 要获取的键。
     * @return boolean 值。
     */
    fun getBoolean(key: String): Boolean?

    /**
     * 返回与给定键关联的 ItemStack；若该键
     * 不存在则返回 null。
     *
     * @param key 要获取的物品堆所对应的键。
     * @return ItemStack
     */
    fun getItemStack(key: String): ItemStack?

    /**
     * 获取保存在给定键下的 [ItemStack] 数组；若未找到
     * 存储的数据则返回 null
     *
     * @param key 键
     * @return 存储的 [ItemStack] 数组；若未找到存储的数据
     * 则为 null
     */
    fun getItemStackArray(key: String): Array<ItemStack>?

    /**
     * 给定一个键，返回该键对应的 UUID。
     *
     * @param key 要从中获取值的键
     * @return UUID 对象。
     */
    fun getUUID(key: String): UUID?

    /**
     * 检查所提供的键是否存在
     *
     * @param key String 键
     * @return 若该键已设置则为 true
     */
    fun hasTag(key: String): Boolean

    /**
     * 检查所提供的键是否存在且具有指定类型
     *
     * @param key  String 键
     * @param type nbt 标签类型
     * @return 该键是否已设置且具有指定类型
     */
    fun hasTag(key: String, type: NBTType): Boolean {
        return this.hasTag(key) && this.getType(key) === type
    }

    /**
     * @return 所有已存储键的集合
     */
    fun getKeys(): MutableSet<String>

    /**
     * 检查此 NBT 是否为空（没有存储数据）。
     *
     * @return 此 NBT 是否为空
     */
    fun isEmpty(): Boolean {
        return this.getKeys().isEmpty()
    }

    /**
     * @param name
     * @return Compound 实例，或 null
     */
    fun getCompound(name: String): ReadableNBT?

    /**
     * @param name
     * @return 获取到的 String 列表
     */
    fun getStringList(name: String): ReadableNBTList<String>?

    /**
     * @param name
     * @return 获取到的 Integer 列表
     */
    fun getIntegerList(name: String): ReadableNBTList<Integer>?

    /**
     * @param name
     * @return 获取到的 Integer 列表
     */
    fun getIntArrayList(name: String): ReadableNBTList<IntArray>?

    /**
     * @param name
     * @return 获取到的 Integer 列表
     */
    fun getUUIDList(name: String): ReadableNBTList<UUID>?

    /**
     * @param name
     * @return 获取到的 Float 列表
     */
    fun getFloatList(name: String): ReadableNBTList<Float>?

    /**
     * @param name
     * @return 获取到的 Double 列表
     */
    fun getDoubleList(name: String): ReadableNBTList<Double>?

    /**
     * @param name
     * @return 获取到的 Long 列表
     */
    fun getLongList(name: String): ReadableNBTList<Long>?

    /**
     * 返回列表的类型，若不是列表则为 null
     *
     * @param name
     * @return
     */
    fun getListType(name: String): NBTType?

    /**
     * @param name
     * @return 获取到的 Compound 列表
     */
    fun getCompoundList(name: String): ReadableNBTList<ReadWriteNBT>?

    /**
     * 若存在则返回存储的值，否则返回所提供的值。
     *
     * 支持的类型：
     * `Boolean, Byte, Short, Integer, Long, Float, Double, byte[], int[], long[]`、
     * [String]、[UUID] 和 [Enum]
     *
     * @param key          键
     * @param defaultValue 非 null 的默认值
     * @param T          值类型
     * @return 存储的值或所提供的值
     */
    fun <T> getOrDefault(key: String, defaultValue: T): T

    /**
     * 若存在则返回存储的值，否则返回 null。
     *
     * 支持的类型：
     * `Boolean, Byte, Short, Integer, Long, Float, Double, byte[], int[], long[]`、
     * [String]、[UUID] 和 [Enum]
     *
     * @param key  键
     * @param type 数据类型
     * @param T  值类型
     * @return 存储的值或所提供的值
     */
    fun <T> getOrNull(key: String, type: Class<*>): T?

    /**
     * 若存在则返回解析得到的值，否则返回 null。
     *
     * 支持的类型：
     * `Boolean, Byte, Short, Integer, Long, Float, Double, byte[], int[], long[]`、
     * [String]、[UUID] 和 [Enum]
     *
     * @param key  路径键，以 '.' 分隔。例如："foo.bar.baz"。点号可以
     * 用反斜杠转义。
     * @param type 数据类型
     * @param T  值类型
     * @return 解析得到的值或所提供的值
     */
    fun <T> resolveOrNull(key: String, type: Class<*>): T?

    /**
     * 若存在则返回解析得到的值，否则返回所提供的值。
     *
     * 支持的类型：
     * `Boolean, Byte, Short, Integer, Long, Float, Double, byte[], int[], long[]`、
     * [String]、[UUID] 和 [Enum]
     *
     * @param key          路径键，以 '.' 分隔。例如："foo.bar.baz"。
     * 点号可以用反斜杠转义。
     * @param defaultValue 非 null 的默认值
     * @param T          值类型
     * @return 解析得到的值或所提供的值
     */
    fun <T> resolveOrDefault(key: String, defaultValue: T): T

    /**
     * 若存在则返回解析得到的 Compound，否则返回 null。
     *
     * @param key 路径键，以 '.' 分隔。例如："foo.bar.baz"。点号可以
     * 用反斜杠转义。
     * @return 若存在则为解析得到的值，否则为 null。
     */
    fun resolveCompound(key: String): ReadableNBT?

    /**
     * 通过处理器获取指定键上的对象。
     *
     * @param T
     * @param key
     * @param handler
     * @return
     */
    fun <T> get(key: String, handler: NBTHandler<T>): T?

    /**
     * 获取通过 setEnum 或 setString(key,
     * value.name()) 设置的 Enum 值。传入 null/无效的键会返回 null。
     *
     * @param E
     * @param key
     * @param type
     * @return
     */
    fun <E : Enum<E>> getEnum(key: String, type: Class<E>): E?

    /**
     * @param name
     * @return 给定存储键的类型，或 null
     */
    fun getType(name: String): NBTType?

    /**
     * 将此 Compound 的内容写入所提供的流。
     *
     * @param stream
     */
    fun writeCompound(stream: OutputStream)

    /**
     * 将此可读 nbt 与另一个进行比较，
     * 并返回差异。
     *
     * 注意：结果只包含存在于
     * 此可读 nbt 中、而在所提供的 nbt 中缺失/不同的数据。
     *
     * @param other 另一个可读 nbt
     * @return 两个可读 nbt 之间的差异
     */
    fun extractDifference(other: ReadableNBT): ReadWriteNBT

    /**
     * @return 可打印的 NBT-Json 形式的 NBT。
     */
    override fun toString(): String
}
