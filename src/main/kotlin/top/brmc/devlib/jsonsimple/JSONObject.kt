/* Copyright 2016-2017 Clifton Labs
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License. */
package top.brmc.devlib.jsonsimple

import java.io.IOException
import java.io.StringWriter
import java.io.Writer
import java.math.BigDecimal
import java.util.HashMap
import java.util.HashSet
import java.util.NoSuchElementException

/**
 * JsonObject 是一种常用的、非线程安全的字符串到数据的映射格式。JsonObject 的内容
 * 只在序列化时才会被校验为 JSON 值。也就是说，添加到 JsonObject 的所有值都必须能被
 * Jsoner 识别，它才是真正的 'JsonObject'；因此它实际上是一个 JsonableHashMap，只有当其所有内容
 * 都是有效 JSON 时，才会序列化为 JsonObject。
 * @author https://cliftonlabs.github.io/json-simple/
 * @since 2.0.0
 */
open class JSONObject : HashMap<String, Any?>, Jsonable {
    /**实例化一个空的 JsonObject。*/
    constructor()

    /**
     * 通过接收一个映射的条目来实例化新的 JsonObject。由于条目值未被校验为 JSON 值，
     * 这可能导致生成的 JsonObject 出现反序列化/序列化问题。
     * @param map 用于生成 JsonObject 的映射。
     */
    constructor(map: MutableMap<String, *>) : super(map)

    /**
     * 如果该值已经是 [JSONObject]，则转换后返回。
     * 如果该值是 [Map]，则会将其包装在 [JSONObject] 中，并返回包装后的 [Map]。
     * 其他情况下此方法返回 `null`。
     *
     * @param key 值的键
     * @return [JSONObject] 或 `null`
     */
    open fun getObject(key: String): JSONObject? {
        val value: Any? = this.get(key)

        if (value != null) if (value is JSONObject) return value as JSONObject
        else if (value is Map<*, *>) return JSONObject(value as MutableMap<String, *>)

        return null
    }

    /**
     * 便捷方法，假定给定键处是 BigDecimal、Number 或 String。如果是 Number，
     * 会使用其 Number#toString() 构造新的 BigDecimal(String)。如果是 String，则直接用它
     * 构造新的 BigDecimal(String)。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 BigDecimal。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see BigDecimal
     * @see Number.toString
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getBigDecimal(key: String): BigDecimal? {
        var returnable: Any? = this.get(key)
        if (returnable is BigDecimal) {
            /* Success there was a BigDecimal or it defaulted. */
        } else if (returnable is Number)  /* A number can be used to construct a BigDecimal */
            returnable = BigDecimal(returnable.toString())
        else if (returnable is String)  /* A number can be used to construct a BigDecimal */
            returnable = BigDecimal(returnable as String)
        return returnable as BigDecimal?
    }

    /**
     * 便捷方法，假定给定键处是 BigDecimal、Number 或 String。如果是 Number，
     * 会使用其 Number#toString() 构造新的 BigDecimal(String)。如果是 String，则直接用它
     * 构造新的 BigDecimal(String)。
     * @param key 值应对应的键。
     * @param def
     * @return 表示与该键对应值的 BigDecimal；若该键不存在则为 JsonKey#getValue()。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see BigDecimal
     * @see Number.toString
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getBigDecimalOrDefault(key: String, def: BigDecimal): BigDecimal? {
        var returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def

        if (returnable is BigDecimal) {
            /* Success there was a BigDecimal or it defaulted. */
        } else if (returnable is Number)  /* A number can be used to construct a BigDecimal */
            returnable = BigDecimal(returnable.toString())
        else if (returnable is String)  /* A String can be used to construct a BigDecimal */
            returnable = BigDecimal(returnable as String)
        return returnable as BigDecimal?
    }

    /**
     * 便捷方法，假定给定键处是 Boolean 或 String 值。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 Boolean。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getBoolean(key: String): Boolean? {
        var returnable: Any? = this.get(key)
        if (returnable is String) returnable = (returnable as String).toBoolean()
        return returnable as Boolean?
    }

    /**
     * 便捷方法，假定给定键处是 Boolean 或 String 值。
     * @param key 值应对应的键。
     * @param def
     * @return 表示与该键对应值的 Boolean；若该键不存在则为 JsonKey#getValue()。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getBooleanOrDefault(key: String, def: Boolean): Boolean? {
        var returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def
        if (returnable is String) returnable = (returnable as String).toBoolean()
        return returnable as Boolean?
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 Byte（可能涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.byteValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getByte(key: String): Byte? {
        var returnable: Any? = this.get(key)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toByte()
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @param def
     * @return 表示与该键对应值的 Byte；若该键不存在则为 JsonKey#getValue()（可能
     * 涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.byteValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getByteOrDefault(key: String, def: Byte): Byte? {
        var returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toByte()
    }

    /**
     * 便捷方法，假定给定键处是 Collection。
     *
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 Collection。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getArray(key: String): JSONArray? {
        val collection: Any? = this.get(key)

        if (collection is JSONArray) return collection as JSONArray
        else if (collection is Collection<*>) return JSONArray(collection as MutableCollection<*>)

        return null
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 Double（可能涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.doubleValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getDouble(key: String): Double? {
        var returnable: Any? = this.get(key)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toDouble()
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @param def
     * @return 表示与该键对应值的 Double；若该键不存在则为 JsonKey#getValue()（可能
     * 涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.doubleValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getDoubleOrDefault(key: String, def: Double): Double? {
        var returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toDouble()
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 Integer（可能涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.intValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getInteger(key: String): Int? {
        var returnable: Any? = this.get(key)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toInt()
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @param def
     * @return 表示与该键对应值的 Integer；若该键不存在则为 JsonKey#getValue()
     * （可能涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.intValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getIntegerOrDefault(key: String, def: Int): Int? {
        var returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toInt()
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 Long（可能涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.longValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getLong(key: String): Long? {
        var returnable: Any? = this.get(key)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toLong()
    }

    /**
     * 便捷方法，假定给定键处是 Number 或 String 值。
     * @param key 值应对应的键。
     * @param def
     * @return 表示与该键对应值的 Long；若该键不存在则为 JsonKey#getValue()（可能
     * 涉及舍入或截断）。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @see Number.longValue
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getLongOrDefault(key: String, def: Long): Long? {
        var returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toLong()
    }

    /**
     * 便捷方法，假定给定键处是 Map。
     * @param T 该键处预期的映射类型。注意，除非手动添加，否则 Map 值都是 JsonObject。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 Map。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun <T : MutableMap<*, *>> getMap(key: String): T {
        /* The unchecked warning is suppressed because there is no way of guaranteeing at compile time the cast will
		 * work. */
        return this.get(key) as T
    }

    /**
     * 便捷方法，假定给定键处是 Map。
     * @param T
     * @param key 值应对应的键。
     * @param def 该键处预期的映射类型。注意，除非手动添加，否则 Map 值都是 JsonObject。
     * @return 表示与该键对应值的 Map；若该键不存在则为 JsonKey#getValue()。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun <T : MutableMap<*, *>> getMapOrDefault(key: String, def: T): T {
        /* The unchecked warning is suppressed because there is no way of guaranteeing at compile time the cast will
		 * work. */
        val returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def
        return returnable as T
    }

    /**
     * 便捷方法，假定给定键处是 Boolean、Number 或 String 值。
     * @param key 值应对应的键。
     * @return 表示与该键对应值的 String。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getString(key: String): String? {
        var returnable: Any? = this.get(key)
        if (returnable is Boolean) returnable = returnable.toString()
        else if (returnable is Number) returnable = returnable.toString()
        return returnable as String?
    }

    /**
     * 便捷方法，假定给定键处是 Boolean、Number 或 String 值。
     * @param key 值应对应的键。
     * @param def
     * @return 表示与该键对应值的 String；若该键不存在则为 JsonKey#getValue()。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getStringOrDefault(key: String, def: String): String? {
        var returnable: Any?
        if (this.containsKey(key)) returnable = this.get(key)
        else returnable = def
        if (returnable is Boolean) returnable = returnable.toString()
        else if (returnable is Number) returnable = returnable.toString()
        return returnable as String?
    }

    /**
     * 对给定映射调用 putAll，但返回 JsonObject 以便链式调用。
     * @param map 要复制到 JsonObject 中的映射。
     * @return 该 JsonObject，以便链式调用。
     * @see Map.putAll
     * @since 3.1.0 用于内联实例化。
     */
    open fun putAllChain(map: MutableMap<String, Any>): JSONObject {
        this.putAll(map)
        return this
    }

    /**
     * 对给定键和值调用 put，但返回 JsonObject 以便链式调用。
     * @param key 该值在映射中关联的键。
     * @param value 该键在映射中关联的值。
     * @return 该 JsonObject，以便链式调用。
     * @see Map.put
     * @since 3.1.0 用于内联实例化。
     */
    open fun putChain(key: String, value: Any): JSONObject {
        this.put(key, value)
        return this
    }

    /**
     * 确保给定的键都存在。
     * @param keys 必须存在的键。
     * @throws NoSuchElementException 若缺少任何给定的键。
     * @since 2.3.0 用于确保关键键存在于 JsonObject 中。
     */
    open fun requireKeys(vararg keys: String) {
        /* Track all of the missing keys. */
        val missing: MutableSet<String> = HashSet()
        for (subkey in keys) if (!this.containsKey(subkey)) missing.add(subkey)
        if (!missing.isEmpty()) {
            /* Report any missing keys in the exception. */
            val sb: StringBuilder = StringBuilder()
            for (subkey in missing) sb.append(subkey).append(", ")
            sb.setLength(sb.length - 2)
            val s: String = if (missing.size > 1) "s" else ""
            throw NoSuchElementException("A JsonObject is missing required key" + s + ": " + sb.toString())
        }
    }

    /* (non-Javadoc)
	 * @see org.json.simple.Jsonable#toJson() */
    override fun toJson(): String {
        val writable: StringWriter = StringWriter()
        try {
            this.toJson(writable)
        } catch (caught: IOException) {
            /* See java.io.StringWriter. */
        }
        return writable.toString()
    }

    /* (non-Javadoc)
	 * @see org.json.simple.Jsonable#toJson(java.io.Writer) */
    @Throws(IOException::class)
    override fun toJson(writable: Writer) {
        /* Writes the map in JSON object format. */
        var isFirstEntry: Boolean = true
        writable.write('{')
        for (entry in this.entries) {
            if (isFirstEntry) isFirstEntry = false
            else writable.write(',')
            JSONParser.serialize(entry.key, writable)
            writable.write(':')
            JSONParser.serialize(entry.value, writable)
        }
        writable.write('}')
    }

    /**
     * @see .toJson
     */
    override fun toString(): String {
        return this.toJson()
    }

    companion object {
        /**
         * 此类兼容的序列化版本。当且仅当所做的修改只是更新注释、更新 javadoc、
         * 向类中添加新字段、将字段从 static 改为非 static，或将字段从 transient 改为
         * 非 transient 时，此值才不需要递增。其他所有修改
         * 都需要递增此值。
         */
        private const val serialVersionUID: Long = 2L
    }
}

private fun Writer.write(c: Char) {
    this.write(c.code)
}
