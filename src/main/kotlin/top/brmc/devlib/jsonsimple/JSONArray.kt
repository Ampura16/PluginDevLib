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
import java.util.ArrayList

/**
 * JsonArray 是一种常用的、非线程安全的数据集合格式。JsonArray 的内容只在
 * 序列化时才会被校验为 JSON 值。也就是说，添加到 JsonArray 的所有值都必须能被 Jsoner 识别，
 * 它才是真正的 'JsonArray'；因此它实际上是一个 JsonableArrayList，只有当其所有内容
 * 都是有效 JSON 时，才会序列化为 JsonArray。
 * @author https://cliftonlabs.github.io/json-simple/
 * @since 2.0.0
 */
open class JSONArray : ArrayList<Any?>, Jsonable {
    /**实例化一个空的 JsonArray。*/
    constructor()

    /**
     * 使用 ArrayList 同类型的构造器实例化新的 JsonArray。
     * @param collection 用于生成 JsonArray 的元素。
     */
    constructor(collection: MutableCollection<*>) : super(collection)

    /**
     * 对给定元素集合调用 add，但返回 JsonArray 以便链式调用。
     * @param collection 要追加到 JsonArray 的元素。
     * @return 该 JsonArray，以便链式调用。
     * @see ArrayList.addAll
     * @since 3.1.0 用于内联实例化。
     */
    open fun addAllChain(collection: MutableCollection<*>): JSONArray {
        this.addAll(collection as MutableCollection<Any?>)
        return this
    }

    /**
     * 对给定索引和集合调用 add，但返回 JsonArray 以便链式调用。
     * @param index 元素在 JsonArray 中添加到的索引位置。
     * @param collection 要追加到 JsonArray 的元素。
     * @return 该 JsonArray，以便链式调用。
     * @see ArrayList.addAll
     * @since 3.1.0 用于内联实例化。
     */
    open fun addAllChain(index: Int, collection: MutableCollection<*>): JSONArray {
        this.addAll(index, collection as MutableCollection<Any?>)
        return this
    }

    /**
     * 对给定元素调用 add，但返回 JsonArray 以便链式调用。
     * @param index 元素在 JsonArray 中添加到的索引位置。
     * @param element 要追加到 JsonArray 的元素。
     * @return 该 JsonArray，以便链式调用。
     * @see ArrayList.add
     * @since 3.1.0 用于内联实例化。
     */
    open fun addChain(index: Int, element: Any?): JSONArray {
        this.add(index, element)
        return this
    }

    /**
     * 对给定元素调用 add，但返回 JsonArray 以便链式调用。
     * @param element 要追加到 JsonArray 的元素。
     * @return 该 JsonArray，以便链式调用。
     * @see ArrayList.add
     * @since 3.1.0 用于内联实例化。
     */
    open fun addChain(element: Any?): JSONArray {
        this.add(element)
        return this
    }

    /**
     * 便捷方法，假定 JsonArray 的每个元素都可以转换为 T，然后将其添加到
     * T 的集合中。
     * @param T JsonArray 的所有元素应转换成的类型，也是
     * 集合所包含的类型。
     * @param destination JsonArray 的所有元素在转换为所提供的泛型类型后
     * 添加到的
     * 目标位置。
     * @throws ClassCastException 若将元素未经检查地转换为 T 失败。
     */
    open fun <T> asCollection(destination: MutableCollection<T>) {
        for (o in this) destination.add(o as T)
    }

    /**
     * 如果该值已经是 [JSONObject]，则转换后返回。
     * 如果该值是 [Map]，则会将其包装在 [JSONObject] 中，并返回包装后的 [Map]。
     * 其他情况下此方法返回 `null`。
     *
     * @param index 值的键
     * @return [JSONObject] 或 `null`
     */
    open fun getObject(index: Int): JSONObject? {
        val value: Any? = this.get(index)

        if (value != null) if (value is JSONObject) return value as JSONObject
        else if (value is Map<*, *>) return JSONObject(value as MutableMap<String, *>)

        return null
    }

    /**
     * 便捷方法，假定给定索引处是 BigDecimal、Number 或 String。如果是 Number 或
     * String，会用它构造新的 BigDecimal。
     * @param index 值预期所在的位置。
     * @return 该键处存储的值；若该键不存在则为所提供的默认值。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示。
     * @see BigDecimal
     * @see Number.doubleValue
     */
    open fun getBigDecimal(index: Int): BigDecimal? {
        var returnable: Any? = this.get(index)
        if (returnable is BigDecimal) {
            /* Success there was a BigDecimal. */
        } else if (returnable is Number)  /* A number can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable.toString())
        else if (returnable is String)  /* A number can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return returnable as BigDecimal?
    }

    /**
     * 便捷方法，假定给定索引处是 Boolean 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 boolean。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     */
    open fun getBoolean(index: Int): Boolean? {
        var returnable: Any? = this.get(index)
        if (returnable is String) returnable = (returnable as String).toBoolean()
        return returnable as Boolean?
    }

    /**
     * 便捷方法，假定给定索引处是 Number 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 byte。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @see Number
     */
    open fun getByte(index: Int): Byte? {
        var returnable: Any? = this.get(index)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toByte()
    }

    /**
     * 便捷方法，假定给定键处是 Collection。
     *
     * @param index 值应对应的位置。
     * @return 表示与该键对应值的 Collection。
     * @throws ClassCastException 若值与假定的返回类型不匹配。
     *
     * @since 2.3.0 以使用 JsonKey
     */
    open fun getArray(index: Int): JSONArray? {
        val collection: Any? = this.get(index)

        if (collection is JSONArray) return collection as JSONArray
        else if (collection is Collection<*>) return JSONArray(collection as MutableCollection<*>)

        return null
    }

    /**
     * 便捷方法，假定给定索引处是 Number 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 double。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @see Number
     */
    open fun getDouble(index: Int): Double? {
        var returnable: Any? = this.get(index)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toDouble()
    }

    /**
     * 便捷方法，假定给定索引处是 Number 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 float。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @see Number
     */
    open fun getFloat(index: Int): Float? {
        var returnable: Any? = this.get(index)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toFloat()
    }

    /**
     * 便捷方法，假定给定索引处是 Number 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 int。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @see Number
     */
    open fun getInteger(index: Int): Int? {
        var returnable: Any? = this.get(index)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toInt()
    }

    /**
     * 便捷方法，假定给定索引处是 Number 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 long。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @see Number
     */
    open fun getLong(index: Int): Long? {
        var returnable: Any? = this.get(index)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toLong()
    }

    /**
     * 便捷方法，假定给定索引处是 Map 值。
     * @param T 该索引处预期的映射类型。注意，除非手动添加，否则 Map 值都是 JsonObject。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 Map。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @see Map
     */
    open fun <T : MutableMap<*, *>> getMap(index: Int): T {
        /* The unchecked warning is suppressed because there is no way of guaranteeing at compile time the cast will
		 * work. */
        return this.get(index) as T
    }

    /**
     * 便捷方法，假定给定索引处是 Number 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 short。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws NumberFormatException 若 String 不是 BigDecimal 的有效表示，或 Number
     * 表示 double 或 float 的 Infinity 或 NaN。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     * @see Number
     */
    open fun getShort(index: Int): Short? {
        var returnable: Any? = this.get(index)
        if (returnable == null) return null
        if (returnable is String)  /* A String can be used to construct a BigDecimal. */
            returnable = BigDecimal(returnable as String)
        return (returnable as Number).toShort()
    }

    /**
     * 便捷方法，假定给定索引处是 Boolean、Number 或 String 值。
     * @param index 值预期所在的位置。
     * @return 所提供索引处的值，转换为 String。
     * @throws ClassCastException 若存在值但与假定的返回类型不匹配。
     * @throws IndexOutOfBoundsException 若索引超出 JsonArray 元素索引的范围。
     */
    open fun getString(index: Int): String? {
        var returnable: Any? = this.get(index)
        if (returnable is Boolean) returnable = returnable.toString()
        else if (returnable is Number) returnable = returnable.toString()
        return returnable as String?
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
        var isFirstElement: Boolean = true
        val elements: Iterator<Any?> = this.iterator()
        writable.write('[')
        while (elements.hasNext()) {
            if (isFirstElement) isFirstElement = false
            else writable.write(',')
            JSONParser.serialize(elements.next(), writable)
        }
        writable.write(']')
    }

    /**
     * 使用 [getString] 方法将此 [JSONArray] 转换为 [String] 数组。
     *
     * @return [String] 数组
     * @since 1.0.0
     */
    open fun toStringArray(): Array<String?> {
        val array: Array<String?> = arrayOfNulls<String>(this.size)

        for (index in array.indices) array[index] = this.getString(index)

        return array
    }

    /**
     * 使用 [getObject] 方法将此 [JSONArray] 转换为 [JSONObject] 数组。
     *
     * @return [JSONObject] 数组
     * @since 1.0.0
     */
    open fun toObjectArray(): Array<JSONObject?> {
        val array: Array<JSONObject?> = arrayOfNulls<JSONObject>(this.size)

        for (index in array.indices) array[index] = this.getObject(index)

        return array
    }

    /**
     * 使用 [getArray] 方法将此 [JSONArray] 转换为 [JSONArray] 数组。
     *
     * @return [JSONArray] 数组。
     * @since 1.0.0
     */
    open fun toArrayArray(): Array<JSONArray?> {
        val array: Array<JSONArray?> =
            arrayOfNulls<JSONArray>(this.size)

        for (index in array.indices) array[index] = this.getArray(index)

        return array
    }

    /**
     * 将此 [JSONArray] 转换为基本类型 `byte` 数组。
     *
     * @return 基本类型 `byte` 数组
     * @since 2.0.0
     */
    open fun toPrimitiveByteArray(): ByteArray {
        val array: ByteArray = ByteArray(this.size)

        for (index in array.indices) array[index] = this.getByte(index)!!

        return array
    }

    /**
     * 将此 [JSONArray] 转换为基本类型 `short` 数组。
     *
     * @return 基本类型 `short` 数组
     * @since 2.0.0
     */
    open fun toPrimitiveShortArray(): ShortArray {
        val array: ShortArray = ShortArray(this.size)

        for (index in array.indices) array[index] = this.getShort(index)!!

        return array
    }

    /**
     * 将此 [JSONArray] 转换为基本类型 `int` 数组。
     *
     * @return 基本类型 `int` 数组
     * @since 2.0.0
     */
    open fun toPrimitiveIntArray(): IntArray {
        val array: IntArray = IntArray(this.size)

        for (index in array.indices) array[index] = this.getInteger(index)!!

        return array
    }

    /**
     * 将此 [JSONArray] 转换为基本类型 `long` 数组。
     *
     * @return 基本类型 `long` 数组
     * @since 2.0.0
     */
    open fun toPrimitiveLongArray(): LongArray {
        val array: LongArray = LongArray(this.size)

        for (index in array.indices) array[index] = this.getLong(index)!!

        return array
    }

    /**
     * 将此 [JSONArray] 转换为基本类型 `float` 数组。
     *
     * @return 基本类型 `float` 数组
     * @since 2.0.0
     */
    open fun toPrimitiveFloatArray(): FloatArray {
        val array: FloatArray = FloatArray(this.size)

        for (index in array.indices) array[index] = this.getFloat(index)!!

        return array
    }

    /**
     * 将此 [JSONArray] 转换为基本类型 `double` 数组。
     *
     * @return 基本类型 `double` 数组
     * @since 2.0.0
     */
    open fun toPrimitiveDoubleArray(): DoubleArray {
        val array: DoubleArray = DoubleArray(this.size)

        for (index in array.indices) array[index] = this.getDouble(index)!!

        return array
    }

    /**
     * 将此 [JSONArray] 转换为基本类型 `boolean` 数组。
     *
     * @return 基本类型 `boolean` 数组
     * @since 2.0.0
     */
    open fun toPrimitiveBooleanArray(): BooleanArray {
        val array: BooleanArray = BooleanArray(this.size)

        for (index in array.indices) array[index] = this.getBoolean(index)!!

        return array
    }

    companion object {
        /**
         * 此类兼容的序列化版本。当且仅当所做的修改只是更新注释、更新 javadoc、
         * 向类中添加新字段、将字段从 static 改为非 static，或将字段从 transient 改为
         * 非 transient 时，此值才不需要递增。其他所有修改
         * 都需要递增此值。
         */
        private const val serialVersionUID: Long = 1L
    }
}

private fun Writer.write(c: Char) {
    this.write(c.code)
}
