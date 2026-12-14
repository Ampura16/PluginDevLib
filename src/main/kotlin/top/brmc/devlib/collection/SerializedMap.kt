package top.brmc.devlib.collection

import java.util.ArrayList
import java.util.HashSet
import java.util.LinkedHashMap
import java.util.Map.Entry
import java.util.UUID
import java.util.function.BiConsumer
import java.util.function.Function
import org.bukkit.Location
import org.bukkit.configuration.MemorySection
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.SerializeUtil.Mode
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.jsonsimple.JSONObject
import top.brmc.devlib.jsonsimple.JSONParser
import top.brmc.devlib.model.IsInList
import top.brmc.devlib.model.Tuple
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.ConfigSection
import java.util.regex.Pattern

/**
 * 序列化映射让你轻松保存并保留配置中的值，
 * 例如位置、其他映射或列表等，
 * 还有更多。
 */
class SerializedMap private constructor(mode: SerializeUtil.Mode) :
    StrictCollection("Cannot remove \'%s\' as it is not in the map!", "Value \'%s\' is already in the map!"),
    Iterable<Entry<String?, Any?>> {
    /**
     * 带值的内部映射
     */
    private val map: StrictMap<String?, Any?> = StrictMap()

    /**
     * 此映射是否从 json 字符串创建？
     */
    private var mode: SerializeUtil.Mode

    /**
     * 此映射实例 get 时是否移除条目，
     */
    private var removeOnGet: Boolean = false

    /**
     * 用给定首个键值对创建新的序列化映射
     *
     * @param key
     * @param value
     */
    private constructor(key: String?, value: Any?) : this() {
        this.put(key, value)
    }

    /**
     * 创建新映射
     */
    constructor() : this(Mode.YAML)

    /*
	 * Create a new map
	 */
    init {
        this.mode = mode
    }

    /**
     * 将另一映射的键值对放入本映射
     *
     * 若键已存在则忽略
     *
     * @param anotherMap
     * @return
     */
    fun mergeFrom(anotherMap: SerializedMap): SerializedMap {
        for (entry in anotherMap.entrySet()) {
            val key: String? = entry.getKey()
            val value: Any? = entry.getValue()
            if (key != null && value != null && !this.map.containsKey(key)) this.map.put(key, value)
        }
        return this
    }

    /**
     * @see Map.containsKey
     * @param key
     * @return
     */
    fun containsKey(key: String?): Boolean {
        return this.map.containsKey(key)
    }

    /**
     * 仅当值不为 null 时将 key:value 对放入映射
     *
     * @param associativeArray
     * @return
     */
    fun putArray(vararg associativeArray: Any?): SerializedMap {
        var nextIsString: Boolean = true
        var lastKey: String? = null
        for (obj in associativeArray) {
            if (nextIsString) {
                Valid.checkBoolean(obj is String, "Expected String, got " + (obj as Any).javaClass.getSimpleName() + ": " + obj)
                lastKey = obj as String
            } else this.map.override(lastKey, obj)
            nextIsString = !nextIsString
        }
        return this
    }

    /**
     * 将另一映射添加到本映射
     *
     * @param anotherMap
     * @return this
     */
    fun put(anotherMap: SerializedMap): SerializedMap {
        if (anotherMap == null) {
            throw NullPointerException("anotherMap is marked non-null but is null")
        }
        this.map.putAll(anotherMap.asMap())
        return this
    }

    /**
     * 若值为 true 则将键值对放入映射
     *
     * @param key
     * @param value
     */
    fun putIfTrue(key: String?, value: Boolean) {
        if (value) this.put(key, value)
    }

    /**
     * 若值不为 null 且非零则将键值对放入映射
     *
     * @param key
     * @param value
     */
    fun putIfNonZero(key: String?, value: Number?) {
        if (value != null && value.toLong() != 0L) this.put(key, value)
    }

    /**
     * 若值不为 null 则将键值对放入映射
     *
     * @param key
     * @param value
     */
    fun putIfExist(key: String?, value: Any?) {
        if (value != null) this.put(key, value)
    }

    /**
     * 若映射不为 null 且不为空则将其放入本映射
     *
     * 若值为 null 则会向映射放入 NULL 值
     *
     * @param key
     * @param value
     */
    fun putIf(key: String?, value: MutableMap<*, *>?) {
        if (value != null && !value.isEmpty()) this.put(key, value)
        else  // This value is undesirable to save if null, so if YamlConfig is used
        // it will remove it from the config
            this.map.getSource().put(key, null)
    }

    /**
     * 若集合不为 null 且不为空则将其放入映射
     *
     * 若值为 null 则会向映射放入 NULL 值
     *
     * @param key
     * @param value
     */
    fun putIf(key: String?, value: MutableCollection<*>?) {
        if (value != null && !value.isEmpty()) this.put(key, value)
        else  // This value is undesirable to save if null, so if YamlConfig is used
        // it will remove it from the config
            this.map.getSource().put(key, null)
    }

    /**
     * 若布尔值为 true 则将其放入映射
     *
     * 若值为 null 则会向映射放入 NULL 值
     *
     * @param key
     * @param value
     */
    fun putIf(key: String?, value: Boolean) {
        if (value) this.put(key, value)
        else  // This value is undesirable to save if null, so if YamlConfig is used
        // it will remove it from the config
            this.map.getSource().put(key, null)
    }

    /**
     * 若值不为 null 则将其放入映射
     *
     * 若值为 null 则会向映射放入 NULL 值
     *
     * @param key
     * @param value
     */
    fun putIf(key: String?, value: Any?) {
        if (value != null) this.put(key, value)
        else  // This value is undesirable to save if null, so if YamlConfig is used
        // it will remove it from the config
            this.map.getSource().put(key, null)
    }

    /**
     * 向映射放入新键值对，若值为 null
     * 或旧键已存在则失败
     *
     * @param key
     * @param value
     */
    fun put(key: String?, value: Any?) {
        Valid.checkNotNull(value, "Value with key \'" + key + "\' is null!")
        this.map.put(key, value)
    }

    /**
     * 向映射放入新键值对，若键为 null 则失败，
     * 若旧键存在则替换
     *
     * @param key
     * @param value
     */
    fun override(key: String?, value: Any?) {
        this.map.override(key, value)
    }

    /**
     * 覆盖所有映射值
     *
     * @param map
     */
    fun overrideAll(map: SerializedMap) {
        map.forEach(BiConsumer { key: String?, value: Any? -> this.override(key, value) })
    }

    /**
     * 移除给定键，若未设置则返回 null
     *
     * @param key
     * @return
     */
    fun removeWeak(key: String?): Any? {
        return this.map.removeWeak(key)
    }

    /**
     * 移除给定键，若未设置则抛错
     *
     * @param key
     * @return
     */
    fun remove(key: String?): Any {
        return this.map.remove(key) as Any
    }

    /**
     * 按值移除给定键
     *
     * @param value
     */
    fun removeByValue(value: Any?) {
        this.map.removeByValue(value)
    }

    /**
     * 返回映射中的字符串，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getString(key: String?): String? {
        return this.getString(key, null)
    }

    /**
     * 返回映射中的字符串，可带默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getString(key: String?, def: String?): String? {
        return this.get(key, String::class.java, def)
    }

    /**
     * 返回映射中的 UUID，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getUUID(key: String?): UUID? {
        return this.getUUID(key, null)
    }

    /**
     * 返回映射中的 UUID，可带默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getUUID(key: String?, def: UUID?): UUID? {
        return this.get(key, UUID::class.java, def)
    }

    /**
     * 返回映射中的位置，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getLocation(key: String?): Location? {
        return this.get(key, Location::class.java, null)
    }

    /**
     * 返回映射中的 long，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getLong(key: String?): Long? {
        return this.getLong(key, null)
    }

    /**
     * 返回 long 值或默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getLong(key: String?, def: Long?): Long? {
        val n: Number? = this.get(key, Long::class.java, def)
        return if (n != null) n.toLong() else null
    }

    /**
     * 返回映射中的整数，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getInteger(key: String?): Integer? {
        return this.getInteger(key, null)
    }

    /**
     * 返回整数键或默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getInteger(key: String?, def: Integer?): Integer? {
        return this.get(key, Integer::class.java, def)
    }

    /**
     * 返回映射中的 double，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getDouble(key: String?): Double? {
        return this.getDouble(key, null)
    }

    /**
     * 返回 double 键或默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getDouble(key: String?, def: Double?): Double? {
        return this.get(key, Double::class.java, def)
    }

    /**
     * 返回映射中的 float，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getFloat(key: String?): Float? {
        return this.getFloat(key, null)
    }

    /**
     * 返回 float 键或默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getFloat(key: String?, def: Float?): Float? {
        return this.get(key, Float::class.java, def)
    }

    /**
     * 返回映射中的布尔值，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getBoolean(key: String?): Boolean? {
        return this.getBoolean(key, null)
    }

    /**
     * 返回布尔键或默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getBoolean(key: String?, def: Boolean?): Boolean? {
        return this.get(key, Boolean::class.java, def)
    }

    /**
     * 返回映射中的材质，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getMaterial(key: String?): CompMaterial? {
        return this.getMaterial(key, null)
    }

    /**
     * 返回映射中的材质或给定默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getMaterial(key: String?, def: CompMaterial?): CompMaterial? {
        val raw: String? = this.getString(key)
        return if (raw != null) CompMaterial.fromString(raw) else def
    }

    /**
     * 返回映射中的物品堆，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getItemStack(key: String?): ItemStack? {
        return this.getItemStack(key, null)
    }

    /**
     * 返回键位置的物品堆或默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getItemStack(key: String?, def: ItemStack?): ItemStack? {
        val obj: Any? = this.get(key, Any::class.java, null)
        if (obj == null) return def
        return SerializeUtil.deserialize(this.mode, ItemStack::class.java, obj)
    }

    /**
     * 返回元组
     *
     * @param K
     * @param V
     * @param key
     * @param keyType
     * @param valueType
     * @return
     */
    fun <K, V> getTuple(key: String?, keyType: Class<K>, valueType: Class<V>): Tuple<K, V>? {
        return this.getTuple(key, null, keyType, valueType)
    }

    /**
     * 返回元组或默认值
     *
     * @param K
     * @param V
     * @param key
     * @param def
     * @param keyType
     * @param valueType
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun <K, V> getTuple(key: String?, def: Tuple<K, V>?, keyType: Class<K>, valueType: Class<V>): Tuple<K, V>? {
        return this.get(key, Tuple::class.java, def, keyType, valueType) as Tuple<K, V>?
    }

    /**
     * 返回映射中的字符串列表，若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getStringList(key: String?): MutableList<String> {
        return this.getList(key, String::class.java)
    }

    /**
     * 返回字符串列表或默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getStringList(key: String?, def: MutableList<String>?): MutableList<String>? {
        val list: MutableList<String>? = this.getList(key, String::class.java)
        return if (list == null) def else list
    }

    /**
     * 返回序列化映射列表，若未设置则为 null
     *
     * @param key
     * @return
     */
    fun getMapList(key: String?): MutableList<SerializedMap> {
        return this.getList(key, SerializedMap::class.java)
    }

    /**
     * 返回映射中的集合，若映射不包含
     * 给定键则返回空集合。
     *
     * @param T
     * @param key
     * @param type
     * @return
     * @see .getList
     */
    fun <T> getSet(key: String?, type: Class<T>): MutableSet<T> {
        val list: MutableList<T> = this.getList(key, type)
        return HashSet(list)
    }

    /**
     * 返回 [IsInList] 实现，若给定键等于 ["*"] 则列表
     * 总是返回 true
     *
     * @param T
     * @param path
     * @param type
     * @return
     */
    fun <T> getIsInList(path: String?, type: Class<T>): IsInList<T> {
        val stringList: MutableList<String> = this.getStringList(path)
        if (stringList.size == 1 && "*".equals(stringList.get(0))) return IsInList.fromStar()
        return IsInList.fromList(this.getList(path, type))
    }

    /**
     * 返回带给定键值的元组列表
     *
     * @param K
     * @param V
     * @param path
     * @param tupleKey
     * @param tupleValue
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun <K, V> getTupleList(path: String?, tupleKey: Class<K>, tupleValue: Class<V>): MutableList<Tuple<K, V>> {
        val list: MutableList<Tuple<K, V>> = ArrayList()
        for (`object` in this.getList(path, Any::class.java)) if (`object` == null) list.add(null as Tuple<K, V>)
        else {
            val tuple: Tuple<K, V> = Tuple.deserialize(
                of(`object`, this.mode),
                tupleKey,
                tupleValue
            )
            list.add(tuple)
        }
        return list
    }

    /**
     * 返回给定类型的对象列表，若映射不包含键则返回空列表。
     *
     * 若类型是你自己的类，记得在其中放入 public static deserialize(SerializedMap)
     * 方法，从映射返回该类对象！
     *
     * @param T
     * @param key
     * @param type
     * @return
     */
    fun <T> getList(key: String?, type: Class<T>): MutableList<T> {
        return this.getList(key, type, *emptyArray<Any>())
    }

    /**
     * 返回给定类型的对象列表，若映射不包含键则返回空列表。
     *
     * 若类型是你自己的类，记得在其中放入 public static deserialize(SerializedMap)
     * 方法，从映射返回该类对象！
     *
     * @param T
     * @param key
     * @param type
     * @param parameters 为每个列表键创建列表时应用的反序列化参数
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> getList(key: String?, type: Class<T>, vararg parameters: Any): MutableList<T> {
        val list: MutableList<T> = ArrayList()
        if (!this.map.containsKey(key)) return list
        val rawList: Any? =
            Remain.getRootOfSectionPathData((if (this.removeOnGet) this.map.removeWeak(key) else this.map.get(key)) as Any)
        // Forgive if string used instead of string list
        if (type === String::class.java && rawList is String) list.add(rawList as T)
        else {
            if (rawList is Array<*>) for (`object` in rawList as Array<Any?>) list.add(
                (if (`object` == null) null else SerializeUtil.deserialize(
                    this.mode,
                    type,
                    `object`,
                    *parameters
                )) as T
            )
            else {
                Valid.checkBoolean(
                    rawList is MutableCollection<*>,
                    "Key \'" + key + "\' expected to have a list, got " + (rawList as Any).javaClass
                        .getSimpleName() + " instead! Try putting \'\' quotes around the message: " + rawList
                )
                for (`object` in rawList as MutableCollection<Any?>) list.add(
                    (if (`object` == null) null else SerializeUtil.deserialize(
                        this.mode,
                        type,
                        `object`,
                        *parameters
                    )) as T
                )
            }
        }
        return list
    }

    /**
     * 返回映射中的序列化映射（String-Object 对），若不存在则为 null
     *
     * @param key
     * @return
     */
    fun getMap(key: String?): SerializedMap {
        val raw: Any? = this.get(key, Any::class.java)
        return if (raw != null) of(
            raw,
            this.mode
        ) else SerializedMap()
    }

    /**
     * 从给定路径加载保序映射。映射中每个键
     * 必须匹配给定键/值类型，并会被反序列化
     *
     * 适用时我们会添加默认值
     *
     * @param Key
     * @param Value
     * @param path
     * @param keyType
     * @param valueType
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun <Key, Value> getMap(
        path: String,
        keyType: Class<Key>,
        valueType: Class<Value>
    ): LinkedHashMap<Key, Value> {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        // The map we are creating, preserve order
        val map: LinkedHashMap<Key, Value> = LinkedHashMap()
        val raw: Any? = this.map.get(path)
        if (raw != null) for (entry in of(raw, this.mode)
            .entrySet()) {
            val key: Key = SerializeUtil.deserialize(this.mode, keyType, entry.getKey() as Any) as Key
            val value: Value = SerializeUtil.deserialize(this.mode, valueType, entry.getValue() as Any) as Value
            // Ensure the pair values are valid for the given paramenters
            this.checkAssignable(path, key, keyType)
            this.checkAssignable(path, value, valueType)
            map.put(key, value)
        }
        return map
    }

    /**
     * 用给定参数加载值为 Set 的映射
     *
     * @param Key
     * @param Value
     * @param path
     * @param keyType
     * @param setType
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun <Key, Value> getMapSet(
        path: String,
        keyType: Class<Key>,
        setType: Class<Value>
    ): LinkedHashMap<Key, MutableSet<Value>> {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        // The map we are creating, preserve order
        val map: LinkedHashMap<Key, MutableSet<Value>> = LinkedHashMap()
        val raw: Any? = this.map.get(path)
        if (raw != null) {
            val root: SerializedMap =
                of(raw, this.mode)
            for (entry in root.entrySet()) {
                val key: Key = SerializeUtil.deserialize(this.mode, keyType, entry.getKey() as Any) as Key
                val value: MutableList<Value> =
                    SerializeUtil.deserialize(this.mode, List::class.java, entry.getValue() as Any) as MutableList<Value>
                // Ensure the pair values are valid for the given paramenters
                this.checkAssignable(path, key, keyType)
                if (!value.isEmpty()) for (item in value) this.checkAssignable(path, item, setType)
                map.put(key, HashSet(value))
            }
        }
        return map
    }

    /*
	 * Checks if the clazz parameter can be assigned to the given value
	 */
    private fun checkAssignable(path: String?, value: Any?, clazz: Class<*>) {
        val valueClass: Class<*> = (value as Any).javaClass
        if (!clazz.isAssignableFrom(valueClass) && !clazz.getSimpleName()
                .equals(valueClass.getSimpleName())
        ) throw FoException(
            "Malformed map! Key \'" + path + "\' in the map must be " + clazz.getSimpleName() + " but got " + valueClass
                .getSimpleName() + ": \'" + value + "\'"
        )
    }

    /**
     * 返回给定位置的对象
     *
     * @param key
     * @return
     */
    fun getObject(key: String?): Any? {
        return this.get(key, Any::class.java)
    }

    /**
     * 返回给定位置的对象，若不存在则返回默认值
     *
     * @param key
     * @param def
     * @return
     */
    fun getObject(key: String?, def: Any?): Any? {
        return this.get(key, Any::class.java, def)
    }

    /**
     * 返回键并尝试将其反序列化为给定类型
     *
     * @param T
     * @param key
     * @param type
     * @return
     */
    fun <T> get(key: String?, type: Class<T>): T? {
        return this.get(key, type, null)
    }

    /**
     * 返回键并尝试将其反序列化为给定类型，可带默认值
     *
     * @param T
     * @param key
     * @param type
     * @param def
     * @param deserializeParameters
     * @return
     */
    fun <T> get(key: String?, type: Class<T>, def: T?, vararg deserializeParameters: Any): T? {
        var raw: Any? = if (this.removeOnGet) this.map.removeWeak(key) else this.map.get(key)
        // Try to get the value by key with ignoring case
        if (raw == null) raw = this.getValueIgnoreCase(key)
        // Assume empty means default for enumerations
        if ("".equals(raw) && Enum::class.java.isAssignableFrom(type)) return def
        return if (raw == null) def else SerializeUtil.deserialize(this.mode, type, raw, *deserializeParameters)
    }

    /**
     * 按字符串键查找值，忽略大小写
     *
     * @param key
     * @return
     */
    fun getValueIgnoreCase(key: String?): Any? {
        for (entry in this.map.entrySet()) if (entry.getKey()?.equals(key, ignoreCase = true) == true) return entry.getValue()
        return null
    }

    /**
     * @see Map.forEach
     * @param consumer
     */
    fun forEach(consumer: BiConsumer<String?, Any?>) {
        for (e in this.map.entrySet()) consumer.accept(e.getKey(), e.getValue())
    }

    /**
     * 返回第一个条目，若映射为空则为 null
     *
     * @return
     */
    fun firstEntry(): Map.Entry<String?, Any?>? {
        return if (this.isEmpty()) null else this.map.getSource().entries.iterator().next()
    }

    /**
     * @see Map.keySet
     * @return
     */
    fun keySet(): MutableSet<String?> {
        return this.map.keySet()
    }

    /**
     * @see Map.values
     * @return
     */
    fun values(): MutableCollection<Any?> {
        return this.map.values()
    }

    /**
     * @see Map.entrySet
     * @return
     */
    fun entrySet(): MutableSet<Entry<String?, Any?>> {
        return this.map.entrySet()
    }

    /**
     * @see Map.size
     * @return
     */
    fun size(): Int {
        return this.map.size()
    }

    /**
     * 获取 Java 映射表示
     *
     * @return
     */
    fun asMap(): MutableMap<String?, Any?> {
        return this.map.getSource()
    }

    /**
     * 将本映射转换为序列化映射（再转一次，但会遍历每个键值对）
     */
    override fun serialize(): Any? {
        return this.map.serialize()
    }

    /**
     * 将本映射转换为 JSON 字符串
     *
     * @return
     */
    fun toJson(): String {
        try {
            val jsonMap: JSONObject = JSONObject()
            for (entry in this.map.entrySet()) {
                val key: Any? = SerializeUtil.serialize(Mode.JSON, entry.getKey())
                val value: Any? = SerializeUtil.serialize(Mode.JSON, entry.getValue())
                if (key != null && value != null) jsonMap.put(key.toString(), value)
            }
            return jsonMap.toString()
        } catch (t: Throwable) {
            Common.error(t, "Failed to serialize to json, unparsed data: " + this.map)
            return "{}"
        }
    }

    /**
     * @see Map.isEmpty
     * @return
     */
    fun isEmpty(): Boolean {
        return this.map.isEmpty()
    }

    /**
     * 自动将本映射中的某个部分从一种类型转换为另一种
     *
     * @param O
     * @param N
     * @param path
     * @param from
     * @param to
     * @param converter
     */
    @Suppress("UNCHECKED_CAST")
    fun <O, N> convert(path: String?, from: Class<O>, to: Class<N>, converter: Function<O, N>) {
        val old: Any? = this.getObject(path)
        if (old != null)  // If the old is a collection check if the first value is old, assume the rest is old as well
            if (old is Collection<*>) {
                val collection: MutableCollection<*> = old as MutableCollection<*>
                if (collection.isEmpty() || !from.isAssignableFrom((collection.iterator().next() as Any).javaClass)) return
                val newCollection: MutableList<N> = ArrayList()
                for (oldItem in collection as MutableCollection<O>) newCollection.add(converter.apply(oldItem))
                this.override(path, newCollection)
                Common.logNoPrefix("[" + SimplePlugin.getNamed() + "] Converted \'" + path + "\' from " + from.getSimpleName() + "[] to " + to.getSimpleName() + "[]")
            } else if (from.isAssignableFrom(old.javaClass)) {
                this.override(path, converter.apply(old as O))
                Common.logNoPrefix("[" + SimplePlugin.getNamed() + "] Converted \'" + path + "\' from \'" + from.getSimpleName() + "\' to \'" + to.getSimpleName() + "\'")
            }
    }

    /**
     * 将键值对转换为格式化字符串，例如 {
     * "key" = "value"
     * "another" = "value2"
     * ...
     * }
     *
     * @return
     */
    @Suppress("UNCHECKED_CAST")
    fun toStringFormatted(): String {
        val map: MutableMap<*, *> = this.serialize() as MutableMap<*, *>
        val lines: MutableList<String> = ArrayList()
        lines.add("{")
        for (entry in map.entries) {
            val value: Any? = entry.value
            if (value != null && !value.toString().equals("[]") && !value.toString().equals("{}") && !value.toString()
                    .isEmpty() && !value.toString().equals("0.0") && !value.toString().equals("false")
            ) lines.add("\t\'" + entry.key + "\' = \'" + entry.value + "\'")
        }
        lines.add("}")
        return lines.joinToString("\n")
    }

    /**
     * @param removeOnGet 要设置的 removeOnGet
     */
    fun setRemoveOnGet(removeOnGet: Boolean) {
        this.removeOnGet = removeOnGet
    }

    override fun iterator(): Iterator<Entry<String?, Any?>> {
        return this.map.entrySet().iterator()
    }

    override fun toString(): String {
        return this.serialize().toString()
    }

    override fun equals(obj: Any?): Boolean {
        if (obj is SerializedMap) {
            val other: SerializedMap = obj as SerializedMap
            if (this.size() == other.size()) {
                for (entry in this.map.entrySet()) {
                    val key: String? = entry.getKey()
                    val value: Any? = entry.getValue()
                    if (!other.map.containsKey(key) || value != other.map.get(key)) return false
                }
                return true
            }
        }
        return false
    }

    /**
     * 此映射是否从 json 字符串创建？
     */
    override fun getMode(): SerializeUtil.Mode {
        return this.mode
    }

    companion object {
        // ----------------------------------------------------------------------------------------------------
        // Static
        // ----------------------------------------------------------------------------------------------------
        /**
         * 用首个键值对创建新映射
         *
         * @param key
         * @param value
         * @return
         */
        @JvmStatic
        fun of(key: String?, value: Any?): SerializedMap {
            return SerializedMap(key, value)
        }

        /**
         * 像在 PHP 中一样从键值对创建新的序列化映射：
         *
         * array(
         * "name" => value,
         * "name2" => value2,
         * )
         *
         * 只不过现在用逗号代替 =>
         *
         * @param array
         * @return
         */
        @JvmStatic
        @Suppress("UNCHECKED_CAST")
        fun ofArray(vararg array: Any?): SerializedMap {
            // If the first argument is a map already, treat as such
            if (array != null && array.size == 1) {
                val firstArgument: Any? = array[0]
                if (firstArgument is SerializedMap) return firstArgument as SerializedMap
                if (firstArgument is Map<*, *>) return of(firstArgument)
                if (firstArgument is StrictMap<*, *>) return of(
                    (firstArgument as StrictMap<String?, Any?>).getSource()
                )
            }
            val map: SerializedMap = SerializedMap()
            map.putArray(*array)
            return map
        }

        /**
         * 将给定对象解析为序列化映射
         *
         * @param object
         * @return 序列化映射，若对象无法解析则为空映射
         */
        @JvmStatic
        fun of(`object`: Any): SerializedMap {
            if (`object` == null) {
                throw NullPointerException("object is marked non-null but is null")
            }
            return of(`object`, Mode.YAML)
        }

        /*
	 * Parses the given object into Serialized map
	 */
        private fun of(`object`: Any, mode: Mode): SerializedMap {
            if (`object` == null) {
                throw NullPointerException("object is marked non-null but is null")
            }
            if (`object` is SerializedMap) {
                (`object` as SerializedMap).mode = mode
                return `object` as SerializedMap
            }
            if (`object` is String && `object`.toString().equals("{}")) return SerializedMap(
                mode
            )
            if (`object` is MemorySection) return of(
                Common.getMapFromSection(
                    `object`
                )
            )
            if (`object` is ConfigSection) return of(
                (`object` as ConfigSection).getValues(
                    false
                )
            )
            if (`object` is Map<*, *>) {
                val copyOf: MutableMap<String?, Any?> = LinkedHashMap()
                for (entry in (`object` as Map<*, *>).entries) {
                    val key: Any? = entry.key
                    if (key == null) copyOf.put(null, entry.value)
                    else {
                        val stringKey: String = key.toString()
                        val value: Any? = entry.value
                        val split: Array<String> = Pattern.compile("\\=").split(stringKey)
                        // Spigot's special way of storing maps 'key=value'
                        if (split.size == 2 && value == null) {
                            val actualKey: String = split[0]
                            val actualValue: String = split[1]
                            copyOf.put(actualKey, actualValue)
                        } else copyOf.put(stringKey, value)
                    }
                }
                val serialized: SerializedMap =
                    SerializedMap(mode)
                serialized.map.putAll(copyOf)
                return serialized
            }
            // Exception since some config sections are stored like this when they are empty
            if (`object` is List<*> && (`object` as MutableList<*>).isEmpty()) return SerializedMap(
                mode
            )
            throw FoException(
                "Cannot instantiate SerializedMap(" + mode + ") from " + `object`.javaClass
                    .getSimpleName() + ": " + `object`
            )
        }

        /**
         * 尝试将给定 JSON 解析为序列化映射
         *
         * 值不会立即反序列化，调用 get() 函数时
         * 才会转换
         *
         * @param json
         * @return
         */
        @JvmStatic
        fun fromJson(json: String): SerializedMap? {
            if (json == null) {
                throw NullPointerException("json is marked non-null but is null")
            }
            if (json.isEmpty() || "[]".equals(json) || "{}".equals(json)) return SerializedMap(
                Mode.JSON
            )
            // Fallback to simple
            try {
                val parsed: Any? = JSONParser.deserialize(json)
                if (parsed is JSONObject) return of(parsed, Mode.JSON)
                throw FoException("Expected JSONObject, got " + (if (parsed != null) parsed.javaClass else "unknown class") + " from raw JSON input: " + json)
            } catch (secondThrowable: Throwable) {
                Common.throwError(secondThrowable, "Failed to parse JSON from " + json)
                return null
            }
        }
    }
}
