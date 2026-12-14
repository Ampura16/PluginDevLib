package top.brmc.devlib.model

import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.SerializeUtil.Mode
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoException

/**
 * 用于键值对的简单元组
 * @param K
 * @param V
 */
class Tuple<K, V>(
    /**
     * 键
     */
    private val key: K,
    /**
     * 值
     */
    private val value: V
) : ConfigSerializable {
    /**
     * @see top.brmc.devlib.model.ConfigSerializable.serialize
     */
    override fun serialize(): SerializedMap {
        return SerializedMap.ofArray("Key", this.key, "Value", this.value)
    }

    /**
     * 以 X - Y 语法返回此元组
     *
     * @return
     */
    fun toLine(): String {
        return this.key.toString() + " - " + this.value
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return this.toLine()
    }

    /**
     * 键
     */
    fun getKey(): K {
        return this.key
    }

    /**
     * 值
     */
    fun getValue(): V {
        return this.value
    }

    public override fun equals(other: Any?): Boolean {
        if (other === this) return true
        if (other !is Tuple<*, *>) return false
        val o: Tuple<*, *> = other as Tuple<*, *>
        val `this$key`: Any? = this.getKey()
        val `other$key`: Any? = o.getKey()
        if (if (`this$key` == null) `other$key` != null else !`this$key`.equals(`other$key`)) return false
        val `this$value`: Any? = this.getValue()
        val `other$value`: Any? = o.getValue()
        if (if (`this$value` == null) `other$value` != null else !`this$value`.equals(`other$value`)) return false
        return true
    }

    public override fun hashCode(): Int {
        val PRIME: Int = 59
        var result: Int = 1
        val `$key`: Any? = this.getKey()
        result = result * PRIME + (if (`$key` == null) 43 else `$key`.hashCode())
        val `$value`: Any? = this.getValue()
        result = result * PRIME + (if (`$value` == null) 43 else `$value`.hashCode())
        return result
    }

    companion object {
        /**
         * 将给定的配置节转换为元组
         *
         * @param K
         * @param V
         * @param map
         * @param keyType
         * @param valueType
         * @return
         */
        @JvmStatic
        fun <K, V> deserialize(
            map: SerializedMap,
            keyType: Class<K>,
            valueType: Class<V>
        ): Tuple<K, V> {
            val key: K? = if (map.containsKey("Key")) map.get("Key", keyType) else null
            val value: V? = if (map.containsKey("Value")) map.get("Value", valueType) else null
            return Tuple<K, V>(key as K, value as V)
        }

        /**
         * 将给定行（必须为 KEY - VALUE 语法）反序列化为给定元组，
         * 适用于 YAML 存储而非 JSON。
         *
         * @param K
         * @param V
         * @param line
         * @param keyType
         * @param valueType
         * @return 元组；line 为 null 时返回 null
         */
        @JvmStatic
        fun <K, V> deserialize(
            line: String?,
            keyType: Class<K>,
            valueType: Class<V>
        ): Tuple<K, V>? {
            if (line == null) return null
            val split: Array<String> = line.split(" - ").toTypedArray()
            Valid.checkBoolean(
                split.size == 2,
                "Line must have the syntax <" + keyType.getSimpleName() + "> - <" + valueType.getSimpleName() + "> but got: " + line
            )
            val key: K? = SerializeUtil.deserialize(Mode.YAML, keyType, split[0])
            val value: V? = SerializeUtil.deserialize(Mode.YAML, valueType, split[1])
            return Tuple<K, V>(key as K, value as V)
        }

        /**
         * 请勿使用
         *
         * @param K
         * @param V
         * @param map
         *
         * @return
         */
        @Deprecated(
            """请勿使用
	  """
        )
        @JvmStatic
        fun <K, V> deserialize(map: SerializedMap): Tuple<K, V> {
            throw FoException("Tuple cannot be deserialized automatically, call Tuple#deserialize(map, keyType, valueType)")
        }
    }
}
