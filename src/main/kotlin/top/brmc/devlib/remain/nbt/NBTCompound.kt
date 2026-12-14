package top.brmc.devlib.remain.nbt

import java.io.OutputStream
import java.io.Serializable
import java.util.Arrays
import java.util.HashSet
import java.util.Optional
import java.util.UUID
import java.util.concurrent.locks.Lock
import java.util.concurrent.locks.ReadWriteLock
import java.util.concurrent.locks.ReentrantReadWriteLock
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Valid
import top.brmc.devlib.remain.nbt.PathUtil.PathSegment

/**
 * 表示 NMS Compound 的基类。独立实现请参见
 * [NBTContainer]
 *
 * @author tr7zw
 */
open class NBTCompound protected constructor(
    owner: NBTCompound?,
    name: String?,
    readOnly: Boolean
) : ReadWriteNBT {
    private val readWriteLock: ReadWriteLock = ReentrantReadWriteLock()
    private val readLock: Lock = this.readWriteLock.readLock()
    private val writeLock: Lock = this.readWriteLock.writeLock()

    private val compundName: String?
    private val parent: NBTCompound?
    private val readOnly: Boolean
    private var readOnlyCache: Any? = null

    protected constructor(owner: NBTCompound?, name: String?) : this(owner, name, false)

    init {
        this.compundName = name
        this.parent = owner
        this.readOnly = readOnly
    }

    open fun getReadLock(): Lock {
        return this.readLock
    }

    open fun getWriteLock(): Lock {
        return this.writeLock
    }

    open fun saveCompound() {
        if (this.parent != null) this.parent.saveCompound()
    }

    open fun setResolvedObject(`object`: Any?) {
        if (this.isClosed()) throw NbtApiException("Tried using closed NBT data!")
        if (this.readOnly) this.readOnlyCache = `object`
    }

    open fun setClosed() {
        if (this.parent != null) this.parent.setClosed()
    }

    open fun isClosed(): Boolean {
        if (this.parent != null) return this.parent.isClosed()
        return false
    }

    open fun isReadOnly(): Boolean {
        return this.readOnly
    }

    open fun getResolvedObject(): Any? {
        if (this.isClosed()) throw NbtApiException("Tried using closed NBT data!")
        if (this.readOnlyCache != null) return this.readOnlyCache
        var rootnbttag: Any? = this.getCompound()
        if (rootnbttag is Optional<*>) rootnbttag = (rootnbttag as Optional<Any>).orElse(null)
        if (rootnbttag == null) return null
        if (!NBTReflectionUtil.validCompound(this)) throw NbtApiException("The Compound wasn't able to be linked back to the root!")
        val workingtag: Any = NBTReflectionUtil.getToCompount(rootnbttag, this)
        if (this.readOnly) this.readOnlyCache = workingtag
        return workingtag
    }

    /**
     * @return Compound 名称
     */
    fun getName(): String? {
        return this.compundName
    }

    /**
     * @return 此对象背后的 NMS Compound
     */
    open fun getCompound(): Any? {
        return this.parent!!.getCompound()
    }

    open fun setCompound(compound: Any?) {
        this.parent!!.setCompound(compound)
    }

    /**
     * @return 父 Compound
     */
    fun getParent(): NBTCompound? {
        return this.parent
    }

    /**
     * 将 comp 中的所有数据合并到此 compound 中。此操作一次完成，因此
     * 也适用于方块实体/实体
     *
     * @param comp
     */
    fun mergeCompound(comp: NBTCompound?) {
        if (comp == null) return
        try {
            this.writeLock.lock()
            NBTReflectionUtil.mergeOtherNBTCompound(this, comp)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    override fun mergeCompound(comp: ReadableNBT?) {
        if (comp is NBTCompound) this.mergeCompound(comp as NBTCompound)
        else throw NbtApiException("Unknown NBT object: " + comp)
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setString(key: String, value: String?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_STRING, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getString(key: String): String? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_STRING, key) as String?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setInteger(key: String, value: Int?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_INT, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getInteger(key: String): Integer? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_INT, key) as Integer?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setDouble(key: String, value: Double?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_DOUBLE, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getDouble(key: String): Double? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_DOUBLE, key) as Double?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setByte(key: String, value: Byte?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_BYTE, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getByte(key: String): Byte? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_BYTE, key) as Byte?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setShort(key: String, value: Short?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_SHORT, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getShort(key: String): Short? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_SHORT, key) as Short?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setLong(key: String, value: Long?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_LONG, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getLong(key: String): Long? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_LONG, key) as Long?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setFloat(key: String, value: Float?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_FLOAT, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getFloat(key: String): Float? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_FLOAT, key) as Float?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setByteArray(key: String, value: ByteArray?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_BYTEARRAY, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getByteArray(key: String): ByteArray? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_BYTEARRAY, key) as ByteArray?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setIntArray(key: String, value: IntArray?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_INTARRAY, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getIntArray(key: String): IntArray? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_INTARRAY, key) as IntArray?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * 至少需要 1.16
     *
     * @param key
     * @param value
     */
    override fun setLongArray(key: String, value: LongArray?) {
        Valid.checkBoolean(
            MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R1),
            "Long Array support is only available for Minecraft 1.16.1+!"
        )

        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_LONGARRAY, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * 至少需要 1.16
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getLongArray(key: String): LongArray? {
        Valid.checkBoolean(
            MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R1),
            "Long Array support is only available for Minecraft 1.16.1+!"
        )
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_LONGARRAY, key) as LongArray?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setBoolean(key: String, value: Boolean?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setData(this, ReflectionMethod.COMPOUND_SET_BOOLEAN, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    fun set(key: String, `val`: Any?) {
        NBTReflectionUtil.set(this, key, `val`)
        this.saveCompound()
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getBoolean(key: String): Boolean? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_BOOLEAN, key) as Boolean?
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 使用 Gson 存储 [Serializable] 对象。标记为已弃用是为了说明
     * 它很可能被误用。最好自行进行序列化。
     *
     * @param key
     * @param value
     */
    @Deprecated("Deprecated in Java")
    fun setObject(key: String, value: Any?) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.setObject(this, key, value)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 使用 Gson 获取已存储的对象。标记为已弃用是为了说明它
     * 很可能被误用。最好自行进行序列化。
     *
     * @param key
     * @param type 对象的类
     * @return 创建的对象；若为空则为 null
     */
    @Deprecated("Deprecated in Java")
    fun <T> getObject(key: String, type: Class<T>): T? {
        try {
            this.readLock.lock()
            return NBTReflectionUtil.getObject(this, key, type)
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 将 ItemStack 作为 compound 保存到给定键下
     *
     * @param key
     * @param item
     */
    override fun setItemStack(key: String, item: ItemStack) {
        try {
            this.writeLock.lock()
            this.removeKey(key)
            this.addCompound(key).mergeCompound(NBTItem.convertItemtoNBT(item))
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取保存在给定键下的 ItemStack
     *
     * @param key
     * @return
     */
    override fun getItemStack(key: String): ItemStack? {
        try {
            this.readLock.lock()
            val comp: NBTCompound? = this.getCompound(key)
            if (comp == null) return null // NBTReflectionUtil#convertNBTCompoundtoNMSItem doesn't accept null

            return NBTItem.convertNBTtoItem(comp)
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 将 ItemStack 数组作为 compound 保存到给定键下
     *
     * @param key
     * @param items
     */
    override fun setItemStackArray(key: String, items: Array<ItemStack>) {
        try {
            this.writeLock.lock()
            this.removeKey(key)
            this.addCompound(key).mergeCompound(NBTItem.convertItemArraytoNBT(items))
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取保存在给定键下的 [ItemStack] 数组；若未找到
     * 存储的数据则返回 null
     *
     * @param key 键
     * @return 存储的 [ItemStack] 数组；若未找到存储的数据
     * 则为 null
     */
    override fun getItemStackArray(key: String): Array<ItemStack>? {
        try {
            this.readLock.lock()
            val comp: NBTCompound? = this.getCompound(key)
            if (comp == null) return null // NBTReflectionUtil#convertNBTCompoundtoNMSItem doesn't accept null

            return NBTItem.convertNBTtoItemArray(comp)
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 设置器
     *
     * @param key
     * @param value
     */
    override fun setUUID(key: String, value: UUID) {
        try {
            this.writeLock.lock()
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R4)) this.setIntArray(
                key,
                uuidToIntArray(value)
            )
            else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R1)) NBTReflectionUtil.setData(
                this,
                ReflectionMethod.COMPOUND_SET_UUID,
                key,
                value
            )
            else this.setString(key, value.toString())
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 获取器
     *
     * @param key
     * @return 存储的值或 NMS 回退值
     */
    override fun getUUID(key: String): UUID? {
        try {
            this.readLock.lock()
            val type: NBTType? = this.getType(key)
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R4) && type === NBTType.NBTTagIntArray) return uuidFromIntArray(
                this.getIntArray(key)!!
            )
            else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R1)
                && type === NBTType.NBTTagIntArray
            ) return NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_UUID, key) as UUID?
            else if (type === NBTType.NBTTagString) try {
                return UUID.fromString(this.getString(key))
            } catch (ex: IllegalArgumentException) {
                return null
            }
            else return null
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 检查所提供的键是否存在
     *
     * @param key String 键
     * @return 若该键已设置则为 true
     */
    @Deprecated("请改用 {@link #hasTag(String)}")
    fun hasKey(key: String): Boolean? {
        return this.hasTag(key)
    }

    /**
     * 检查所提供的键是否存在
     *
     * @param key String 键
     * @return 若该键已设置则为 true
     */
    override fun hasTag(key: String): Boolean {
        try {
            this.readLock.lock()
            val b: Boolean = NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_HAS_KEY, key) as Boolean
            if (b == null) return false
            return b
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * @param key 要删除的键
     */
    override fun removeKey(key: String) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.remove(this, key)
            this.saveCompound()
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @return 所有已存储键的集合
     */
    override fun getKeys(): MutableSet<String> {
        try {
            this.readLock.lock()
            return HashSet(NBTReflectionUtil.getKeys(this))
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 创建子 Compound；若已存在则直接返回
     *
     * @param name 要使用的键
     * @return 子 Compound 对象
     */
    fun addCompound(name: String): NBTCompound {
        try {
            this.writeLock.lock()
            if (this.getType(name) === NBTType.NBTTagCompound) return this.getCompound(name)!!
            NBTReflectionUtil.addNBTTagCompound(this, name)
            val comp: NBTCompound? = this.getCompound(name)
            if (comp == null) throw NbtApiException("Error while adding Compound, got null!")
            this.saveCompound()
            return comp
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @param name
     * @return Compound 实例，或 null
     */
    override fun getCompound(name: String): NBTCompound? {
        try {
            this.readLock.lock()
            if (this.getType(name) !== NBTType.NBTTagCompound) return null
            val next: NBTCompound =
                NBTCompound(this, name, this.readOnly)
            if (NBTReflectionUtil.validCompound(next)) return next
            return null
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * 与 addCompound 相同，只是名称更能体现其作用
     *
     * @param name
     * @return
     */
    override fun getOrCreateCompound(name: String): NBTCompound {
        return this.addCompound(name)
    }

    /**
     * @param name
     * @return 获取到的 String 列表
     */
    override fun getStringList(name: String): NBTList<String>? {
        try {
            this.writeLock.lock()
            val list: NBTList<String>? = NBTReflectionUtil.getList(this, name, NBTType.NBTTagString, String::class.java)
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @param name
     * @return 获取到的 Integer 列表
     */
    override fun getIntegerList(name: String): NBTList<Integer>? {
        try {
            this.writeLock.lock()
            val list: NBTList<Integer>? = NBTReflectionUtil.getList(this, name, NBTType.NBTTagInt, Integer::class.java)
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @param name
     * @return 获取到的 Integer 列表
     */
    override fun getIntArrayList(name: String): NBTList<IntArray>? {
        try {
            this.writeLock.lock()
            val list: NBTList<IntArray>? =
                NBTReflectionUtil.getList(this, name, NBTType.NBTTagIntArray, IntArray::class.java)
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @param name
     * @return 获取到的 Integer 列表
     */
    override fun getUUIDList(name: String): NBTList<UUID>? {
        try {
            this.writeLock.lock()
            val list: NBTList<UUID>? = NBTReflectionUtil.getList(this, name, NBTType.NBTTagIntArray, UUID::class.java)
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @param name
     * @return 获取到的 Float 列表
     */
    override fun getFloatList(name: String): NBTList<Float>? {
        try {
            this.writeLock.lock()
            val list: NBTList<Float>? = NBTReflectionUtil.getList(this, name, NBTType.NBTTagFloat, Float::class.java)
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @param name
     * @return 获取到的 Double 列表
     */
    override fun getDoubleList(name: String): NBTList<Double>? {
        try {
            this.writeLock.lock()
            val list: NBTList<Double>? = NBTReflectionUtil.getList(this, name, NBTType.NBTTagDouble, Double::class.java)
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * @param name
     * @return 获取到的 Long 列表
     */
    override fun getLongList(name: String): NBTList<Long>? {
        try {
            this.writeLock.lock()
            val list: NBTList<Long>? = NBTReflectionUtil.getList(this, name, NBTType.NBTTagLong, Long::class.java)
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

    /**
     * 返回列表的类型，若不是列表则为 null
     *
     * @param name
     * @return
     */
    override fun getListType(name: String): NBTType? {
        try {
            this.readLock.lock()
            if (this.getType(name) !== NBTType.NBTTagList) return null
            return NBTReflectionUtil.getListType(this, name)
        } finally {
            this.readLock.unlock()
        }
    }

    /**
     * @param name
     * @return 获取到的 Compound 列表
     */
    override fun getCompoundList(name: String): NBTCompoundList? {
        try {
            this.writeLock.lock()
            val list: NBTCompoundList? = NBTReflectionUtil.getList(
                this, name,
                NBTType.NBTTagCompound, NBTListCompound::class.java
            ) as NBTCompoundList?
            this.saveCompound()
            return list
        } finally {
            this.writeLock.unlock()
        }
    }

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
    override fun <T> getOrDefault(key: String, defaultValue: T): T {
        if (defaultValue == null) throw NullPointerException("Default type in getOrDefault can't be null!")
        if (!this.hasTag(key)) return defaultValue

        val clazz: Class<*> = defaultValue.javaClass
        if (clazz === Boolean::class.java || clazz === Boolean::class.javaPrimitiveType!!) return this.getBoolean(
            key
        ) as T
        if (clazz === Byte::class.java || clazz === Byte::class.javaPrimitiveType!!) return this.getByte(key) as T
        if (clazz === Short::class.java || clazz === Short::class.javaPrimitiveType!!) return this.getShort(key) as T
        if (clazz === Integer::class.java || clazz === Int::class.javaPrimitiveType!!) return this.getInteger(key) as T
        if (clazz === Long::class.java || clazz === Long::class.javaPrimitiveType!!) return this.getLong(key) as T
        if (clazz === Float::class.java || clazz === Float::class.javaPrimitiveType!!) return this.getFloat(key) as T
        if (clazz === Double::class.java || clazz === Double::class.javaPrimitiveType!!) return this.getDouble(key) as T
        if (clazz === ByteArray::class.java) return this.getByteArray(key) as T
        if (clazz === IntArray::class.java) return this.getIntArray(key) as T
        if (clazz === LongArray::class.java) return this.getLongArray(key) as T
        if (clazz === String::class.java) return this.getString(key) as T
        if (clazz === UUID::class.java) {
            val uuid: UUID? = this.getUUID(key)
            return if (uuid == null) defaultValue else uuid as T
        }
        if (clazz.isEnum()) {
            val obj: Any? = this.getEnumRaw(key, defaultValue.javaClass)
            return if (obj == null) defaultValue else obj as T
        }

        throw NbtApiException("Unsupported type for getOrDefault: " + clazz.getName())
    }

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
     * @return 存储的值，或 null
     */
    @SuppressWarnings("rawtypes")
    override fun <T> getOrNull(key: String, type: Class<*>): T? {
        if (type == null) throw NullPointerException("Default type in getOrNull can't be null!")
        if (!this.hasTag(key)) return null

        if (type === Boolean::class.java || type === Boolean::class.javaPrimitiveType!!) return this.getBoolean(key) as T
        if (type === Byte::class.java || type === Byte::class.javaPrimitiveType!!) return this.getByte(key) as T
        if (type === Short::class.java || type === Short::class.javaPrimitiveType!!) return this.getShort(key) as T
        if (type === Integer::class.java || type === Int::class.javaPrimitiveType!!) return this.getInteger(key) as T
        if (type === Long::class.java || type === Long::class.javaPrimitiveType!!) return this.getLong(key) as T
        if (type === Float::class.java || type === Float::class.javaPrimitiveType!!) return this.getFloat(key) as T
        if (type === Double::class.java || type === Double::class.javaPrimitiveType!!) return this.getDouble(key) as T
        if (type === ByteArray::class.java) return this.getByteArray(key) as T
        if (type === IntArray::class.java) return this.getIntArray(key) as T
        if (type === LongArray::class.java) return this.getLongArray(key) as T
        if (type === String::class.java) return this.getString(key) as T
        if (type === UUID::class.java) return this.getUUID(key) as T
        if (type.isEnum()) return this.getEnumRaw(key, type) as T?

        throw NbtApiException("Unsupported type for getOrNull: " + type.getName())
    }

    override fun <T> resolveOrNull(key: String, type: Class<*>): T? {
        val keys: MutableList<PathSegment> = PathUtil.splitPath(key)
        var tag: NBTCompound = this
        for (i in 0..<keys.size - 1) {
            val segment: PathSegment = keys.get(i)
            if (!segment.hasIndex()) {
                val next = tag.getCompound(segment.getPath())
                if (next == null) return null
                tag = next
            } else if (tag.getType(segment.getPath()) === NBTType.NBTTagList
                && tag.getListType(segment.getPath()) === NBTType.NBTTagCompound
            ) {
                val list: NBTCompoundList = tag.getCompoundList(segment.getPath())!!
                if (segment.getIndex() >= 0) tag = list.get(segment.getIndex())
                else tag = list.get(list.size + segment.getIndex())
            }
        }
        val segment: PathSegment = keys.get(keys.size - 1)
        if (!segment.hasIndex()) return tag.getOrNull<T>(segment.getPath(), type)
        else return this.getIndexedValue<T>(tag, segment, type as Class<T>)
    }

    override fun <T> resolveOrDefault(key: String, defaultValue: T): T {
        val keys: MutableList<PathSegment> = PathUtil.splitPath(key)
        var tag: NBTCompound = this
        for (i in 0..<keys.size - 1) {
            val segment: PathSegment = keys.get(i)
            if (!segment.hasIndex()) {
                val next = tag.getCompound(segment.getPath())
                if (next == null) return defaultValue
                tag = next
            } else if (tag.getType(segment.getPath()) === NBTType.NBTTagList
                && tag.getListType(segment.getPath()) === NBTType.NBTTagCompound
            ) {
                val list: NBTCompoundList = tag.getCompoundList(segment.getPath())!!
                if (segment.getIndex() >= 0) tag = list.get(segment.getIndex())
                else tag = list.get(list.size + segment.getIndex())
            }
        }
        val segment: PathSegment = keys.get(keys.size - 1)
        if (!segment.hasIndex()) return tag.getOrDefault<T>(segment.getPath(), defaultValue)
        else return this.getIndexedValue<T>(tag, segment, defaultValue!!.javaClass as Class<T>)
    }

    private fun <T> getIndexedValue(
        comp: NBTCompound,
        segment: PathSegment,
        type: Class<T>
    ): T {
        if (type === String::class.java) {
            if (comp.getType(segment.getPath()) === NBTType.NBTTagList
                && comp.getListType(segment.getPath()) === NBTType.NBTTagString
            ) if (segment.getIndex() >= 0) return comp.getStringList(segment.getPath())!!.get(segment.getIndex()) as T
            else {
                val list: MutableList<String> = comp.getStringList(segment.getPath())!!
                return list.get(list.size + segment.getIndex()) as T
            }
            throw NbtApiException("No fitting list/array found for " + segment.getPath() + " of type " + type)
        }
        if (type === Int::class.javaPrimitiveType!! || type === Integer::class.java) {
            if (comp.getType(segment.getPath()) === NBTType.NBTTagList
                && comp.getListType(segment.getPath()) === NBTType.NBTTagInt
            ) {
                if (segment.getIndex() >= 0) return comp.getIntegerList(segment.getPath())!!.get(segment.getIndex()) as T
                else {
                    val list: MutableList<Integer> = comp.getIntegerList(segment.getPath())!!
                    return list.get(list.size + segment.getIndex()) as T
                }
            } else if (comp.getType(segment.getPath()) === NBTType.NBTTagIntArray) if (segment.getIndex() >= 0) {
                val array: IntArray? = comp.getIntArray(segment.getPath())
                if (array != null) return array[segment.getIndex()] as Integer as T
            } else {
                val array: IntArray? = comp.getIntArray(segment.getPath())
                if (array != null) return array[array.size + segment.getIndex()] as Integer as T
            }
            throw NbtApiException("No fitting list/array found for " + segment.getPath() + " of type " + type)
        }
        if (type === Long::class.javaPrimitiveType!! || type === Long::class.java) {
            if (comp.getType(segment.getPath()) === NBTType.NBTTagList
                && comp.getListType(segment.getPath()) === NBTType.NBTTagLong
            ) {
                if (segment.getIndex() >= 0) return comp.getLongList(segment.getPath())!!.get(segment.getIndex()) as T
                else {
                    val list: MutableList<Long> = comp.getLongList(segment.getPath())!!
                    return list.get(list.size + segment.getIndex()) as T
                }
            } else if (comp.getType(segment.getPath()) === NBTType.NBTTagLongArray) if (segment.getIndex() >= 0) {
                val array: LongArray? = comp.getLongArray(segment.getPath())
                if (array != null) return array[segment.getIndex()] as Long as T
            } else {
                val array: LongArray? = comp.getLongArray(segment.getPath())
                if (array != null) return array[array.size + segment.getIndex()] as Long as T
            }
            throw NbtApiException("No fitting list/array found for " + segment.getPath() + " of type " + type)
        }
        if (type === Float::class.javaPrimitiveType!! || type === Float::class.java) {
            if (comp.getType(segment.getPath()) === NBTType.NBTTagList
                && comp.getListType(segment.getPath()) === NBTType.NBTTagFloat
            ) if (segment.getIndex() >= 0) return comp.getFloatList(segment.getPath())!!.get(segment.getIndex()) as T
            else {
                val list: MutableList<Float> = comp.getFloatList(segment.getPath())!!
                return list.get(list.size + segment.getIndex()) as T
            }
            throw NbtApiException("No fitting list/array found for " + segment.getPath() + " of type " + type)
        }
        if (type === Double::class.javaPrimitiveType!! || type === Double::class.java) {
            if (comp.getType(segment.getPath()) === NBTType.NBTTagList
                && comp.getListType(segment.getPath()) === NBTType.NBTTagDouble
            ) if (segment.getIndex() >= 0) return comp.getDoubleList(segment.getPath())!!.get(segment.getIndex()) as T
            else {
                val list: MutableList<Double> = comp.getDoubleList(segment.getPath())!!
                return list.get(list.size + segment.getIndex()) as T
            }
            throw NbtApiException("No fitting list/array found for " + segment.getPath() + " of type " + type)
        }
        if (type === IntArray::class.java) {
            if (comp.getType(segment.getPath()) === NBTType.NBTTagList
                && comp.getListType(segment.getPath()) === NBTType.NBTTagIntArray
            ) if (segment.getIndex() >= 0) return comp.getIntArrayList(segment.getPath())!!.get(segment.getIndex()) as T
            else {
                val list: MutableList<IntArray> = comp.getIntArrayList(segment.getPath())!!
                return list.get(list.size + segment.getIndex()) as T
            }
            throw NbtApiException("No fitting list/array found for " + segment.getPath() + " of type " + type)
        }
        if (type === Byte::class.javaPrimitiveType!! || type === Byte::class.java) {
            if (comp.getType(segment.getPath()) === NBTType.NBTTagByteArray) if (segment.getIndex() >= 0) {
                val array: ByteArray? = comp.getByteArray(segment.getPath())
                if (array != null) return array[segment.getIndex()] as Byte as T
            } else {
                val array: ByteArray? = comp.getByteArray(segment.getPath())
                if (array != null) return array[array.size + segment.getIndex()] as Byte as T
            }
            throw NbtApiException("No fitting list/array found for " + segment.getPath() + " of type " + type)
        }
        throw NbtApiException("Unable to get indexed value for type " + type)
    }

    override fun resolveCompound(key: String): ReadWriteNBT? {
        val keys: MutableList<PathSegment> = PathUtil.splitPath(key)
        var tag: NBTCompound = this
        for (i in 0..<keys.size) {
            val segment: PathSegment = keys.get(i)
            if (!segment.hasIndex()) {
                val next = tag.getCompound(segment.getPath())
                if (next == null) return null
                tag = next
            } else if (tag.getType(segment.getPath()) === NBTType.NBTTagList
                && tag.getListType(segment.getPath()) === NBTType.NBTTagCompound
            ) {
                val list: NBTCompoundList = tag.getCompoundList(segment.getPath())!!
                if (segment.getIndex() >= 0) tag = list.get(segment.getIndex())
                else tag = list.get(list.size + segment.getIndex())
            }
        }
        return tag
    }

    override fun resolveOrCreateCompound(key: String): ReadWriteNBT? {
        val keys: MutableList<PathSegment> = PathUtil.splitPath(key)
        var tag: NBTCompound = this
        for (i in 0..<keys.size) {
            val segment: PathSegment = keys.get(i)
            if (!segment.hasIndex()) {
                val next = tag.getOrCreateCompound(segment.getPath())
                if (next == null) return null
                tag = next
            } else if (tag.getType(segment.getPath()) === NBTType.NBTTagList
                && tag.getListType(segment.getPath()) === NBTType.NBTTagCompound
            ) {
                val list: NBTCompoundList = tag.getCompoundList(segment.getPath())!!
                if (segment.getIndex() >= 0) tag = list.get(segment.getIndex())
                else tag = list.get(list.size + segment.getIndex())
            }
        }
        return tag
    }

    /**
     * 将键设置为给定的 Enum 值，它会以 String 形式存储。传入 null
     * 作为值时会改为调用 removeKey(key)。
     *
     * @param E
     * @param key
     * @param value
     */
    override fun <E : Enum<*>> setEnum(key: String, value: E?) {
        if (value == null) {
            this.removeKey(key)
            return
        }
        this.setString(key, value.name)
    }

    /**
     * 获取通过 setEnum 或 setString(key,
     * value.name()) 设置的 Enum 值。传入 null/无效的键会返回 null。
     *
     * @param E
     * @param key
     * @param type
     * @return
     */
    override fun <E : Enum<E>> getEnum(key: String, type: Class<E>): E? {
        if (key == null || type == null) return null
        val name: String? = this.getString(key)
        if (name == null) return null
        try {
            return java.lang.Enum.valueOf(type, name)
        } catch (ex: IllegalArgumentException) {
            return null
        }
    }

    private fun getEnumRaw(key: String, type: Class<*>): Any? {
        val name: String? = this.getString(key)
        if (name == null) return null
        val constants = type.enumConstants ?: return null
        for (c in constants) if ((c as Enum<*>).name == name) return c
        return null
    }

    /**
     * @param name
     * @return 给定存储键的类型，或 null
     */
    override fun getType(name: String): NBTType? {
        try {
            this.readLock.lock()
            if (MinecraftVersion.getVersion() === MinecraftVersion.MC1_7_R4) {
                val nbtbase: Any? = NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET, name)
                if (nbtbase == null) return null
                return NBTType.valueOf((ReflectionMethod.COMPOUND_OWN_TYPE_LEGACY.run(nbtbase) as Byte).toInt())
            }
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R4)) {
                val o: Any? = NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET, name)
                if (o == null) return null
                return NBTType.fromName(ReflectionMethod.TAGTYPE_GET_NAME.run(ReflectionMethod.TAGTYPE_OWN_TYPE.run(o)) as String?)
            }
            val o: Any? = NBTReflectionUtil.getData(this, ReflectionMethod.COMPOUND_GET_TYPE, name)
            if (o == null) return null
            return NBTType.valueOf((o as Byte).toInt())
        } finally {
            this.readLock.unlock()
        }
    }

    override fun writeCompound(stream: OutputStream) {
        try {
            this.writeLock.lock()
            NBTReflectionUtil.writeApiNBT(this, stream)
        } finally {
            this.writeLock.unlock()
        }
    }

    override fun <T> get(key: String, handler: NBTHandler<T>): T? {
        return handler.get(this, key)
    }

    override fun <T> set(key: String, value: T, handler: NBTHandler<T>) {
        handler.set(this, key, value)
    }

    override fun toString(): String {
        /*
		 * StringBuilder result = new StringBuilder(); for (String key : getKeys()) {
		 * result.append(toString(key)); } return result.toString();
		 */
        return this.asNBTString() ?: "null"
    }

    /**
     * @param key
     * @return 给定键的字符串表示
     */
    @Deprecated(
        """直接使用 toString() 即可
	  """
    )
    fun toString(key: String): String? {
        /*
		 * StringBuilder result = new StringBuilder(); NBTCompound compound = this;
		 * while (compound.getParent() != null) { result.append("   "); compound =
		 * compound.getParent(); } if (this.getType(key) == NBTType.NBTTagCompound) {
		 * return this.getCompound(key).toString(); } else { return result + "-" + key +
		 * ": " + getContent(key) + System.lineSeparator(); }
		 */
        return this.asNBTString()
    }

    /**
     * 移除此 compound 中的所有键
     */
    override fun clearNBT() {
        for (key in this.getKeys()) this.removeKey(key)
    }

    /**
     * @return NBT 的 Mojang JSON [String] 表示。这与
     * 普通 JSON 不同！
     */
    @Deprecated(
        """直接使用 toString() 即可
	  """
    )
    fun asNBTString(): String? {
        try {
            this.readLock.lock()
            val comp: Any? = this.getResolvedObject()
            if (comp == null) return "{}"
            if (MinecraftVersion.isForgePresent() && MinecraftVersion.getVersion() === MinecraftVersion.MC1_7_R4) return Forge1710Mappings.toString(
                comp
            )
            else return comp.toString()
        } finally {
            this.readLock.unlock()
        }
    }

    override fun hashCode(): Int {
        return this.toString().hashCode()
    }

    /**
     * 进行深度比较，检查所有内容是否相同
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null) return false
        if (other is NBTCompound) {
            val otherComp: NBTCompound = other as NBTCompound
            if (this.getKeys().equals(otherComp.getKeys())) {
                for (key in this.getKeys()) if (!isEqual(
                        this,
                        otherComp,
                        key
                    )
                ) return false
                return true
            }
        }
        return false
    }

    override fun extractDifference(other: ReadableNBT): NBTCompound {
        if (this === other) return NBTContainer()

        if (other is NBTCompound) return saveDiff(
            NBTContainer(),
            this,
            other as NBTCompound
        )
        else throw NbtApiException("Unknown NBT object: " + other)
    }

    companion object {
        private fun saveDiff(
            saveTo: NBTCompound,
            compA: NBTCompound,
            compB: NBTCompound
        ): NBTCompound {
            for (key in compA.getKeys()) saveDiff(
                saveTo,
                compA,
                compB,
                key
            )
            return saveTo
        }

        private fun saveDiff(
            saveTo: NBTCompound,
            compA: NBTCompound,
            compB: NBTCompound,
            key: String
        ) {
            val typeMismatch: Boolean = compA.getType(key) !== compB.getType(key)
            when (compA.getType(key)) {
                null -> return
                NBTType.NBTTagByte -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setByte(key, compA.getByte(key))
                    return
                }

                NBTType.NBTTagByteArray -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setByteArray(key, compA.getByteArray(key))
                    return
                }

                NBTType.NBTTagCompound -> {
                    val tmp1: NBTCompound? = compA.getCompound(key)
                    if (tmp1 == null) return
                    if (typeMismatch) saveTo.addCompound(key).mergeCompound(tmp1)
                    else {
                        val tmp2: NBTCompound? = compB.getCompound(key)
                        if (tmp2 == null) {
                            saveTo.addCompound(key).mergeCompound(tmp1)
                            return
                        }
                        val tmpDiff: NBTCompound = tmp1.extractDifference(tmp2)
                        if (!tmpDiff.getKeys().isEmpty()) saveTo.addCompound(key).mergeCompound(tmpDiff)
                    }
                    return
                }

                NBTType.NBTTagDouble -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setDouble(key, compA.getDouble(key))
                    return
                }

                NBTType.NBTTagEnd -> return  // ??
                NBTType.NBTTagFloat -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setFloat(key, compA.getFloat(key))
                    return
                }

                NBTType.NBTTagInt -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setInteger(key, compA.getInteger(key)!!.toInt())
                    return
                }

                NBTType.NBTTagIntArray -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setIntArray(key, compA.getIntArray(key))
                    return
                }

                NBTType.NBTTagList -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.set(key, NBTReflectionUtil.getEntry(compA, key))
                    return
                }

                NBTType.NBTTagLong -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setLong(key, compA.getLong(key))
                    return
                }

                NBTType.NBTTagShort -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setShort(key, compA.getShort(key))
                    return
                }

                NBTType.NBTTagString -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setString(key, compA.getString(key))
                    return
                }

                NBTType.NBTTagLongArray -> {
                    if (typeMismatch || !isEqual(
                            compA,
                            compB,
                            key
                        )
                    ) saveTo.setLongArray(key, compA.getLongArray(key))
                    return
                }
            }
        }

        private fun isEqual(
            compA: NBTCompound,
            compB: NBTCompound,
            key: String
        ): Boolean {
            if (compA.getType(key) !== compB.getType(key)) return false
            when (compA.getType(key)) {
                null -> return false
                NBTType.NBTTagByte -> return compA.getByte(key) == compB.getByte(key)
                NBTType.NBTTagByteArray -> return Arrays.equals(compA.getByteArray(key), compB.getByteArray(key))
                NBTType.NBTTagCompound -> {
                    val tmp: NBTCompound? = compA.getCompound(key)
                    return tmp != null && tmp.equals(compB.getCompound(key))
                }

                NBTType.NBTTagDouble -> return compA.getDouble(key) == compB.getDouble(key)
                NBTType.NBTTagEnd -> return true // ??
                NBTType.NBTTagFloat -> return compA.getFloat(key) == compB.getFloat(key)
                NBTType.NBTTagInt -> return compA.getInteger(key) == compB.getInteger(key)
                NBTType.NBTTagIntArray -> return Arrays.equals(compA.getIntArray(key), compB.getIntArray(key))
                NBTType.NBTTagList -> return NBTReflectionUtil.getEntry(compA, key).toString()
                    .equals(NBTReflectionUtil.getEntry(compB, key).toString()) // Just string compare the 2 lists
                NBTType.NBTTagLong -> return compA.getLong(key) == compB.getLong(key)
                NBTType.NBTTagShort -> return compA.getShort(key) == compB.getShort(key)
                NBTType.NBTTagString -> return compA.getString(key).equals(compB.getString(key))
                NBTType.NBTTagLongArray -> return Arrays.equals(compA.getLongArray(key), compB.getLongArray(key))
            }
            return false
        }

        @JvmStatic
        fun uuidFromIntArray(`is`: IntArray): UUID {
            return UUID(
                `is`[0].toLong() shl 32 or (`is`[1].toLong() and 4294967295L),
                `is`[2].toLong() shl 32 or (`is`[3].toLong() and 4294967295L)
            )
        }

        @JvmStatic
        fun uuidToIntArray(uUID: UUID): IntArray {
            val l: Long = uUID.getMostSignificantBits()
            val m: Long = uUID.getLeastSignificantBits()
            return leastMostToIntArray(l, m)
        }

        private fun leastMostToIntArray(l: Long, m: Long): IntArray {
            return intArrayOf((l shr 32).toInt(), l.toInt(), (m shr 32).toInt(), m.toInt())
        }
    }
}
