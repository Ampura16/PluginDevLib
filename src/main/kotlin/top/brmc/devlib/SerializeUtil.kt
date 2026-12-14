package top.brmc.devlib

import java.awt.Color
import java.lang.reflect.Array
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.math.BigDecimal
import java.nio.file.Path
import java.util.ArrayList
import java.util.Collections
import java.util.HashMap
import java.util.LinkedHashMap
import java.util.UUID
import java.util.function.Function
import java.util.regex.Pattern
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.command.CommandSender
import org.bukkit.configuration.MemorySection
import org.bukkit.configuration.serialization.ConfigurationSerializable
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Entity
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.collection.StrictCollection
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.exception.InvalidWorldException
import top.brmc.devlib.jsonsimple.JSONArray
import top.brmc.devlib.jsonsimple.JSONObject
import top.brmc.devlib.jsonsimple.JSONParseException
import top.brmc.devlib.jsonsimple.JSONParser
import top.brmc.devlib.jsonsimple.Jsonable
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.model.BoxedMessage
import top.brmc.devlib.model.ConfigSerializable
import top.brmc.devlib.model.IsInList
import top.brmc.devlib.model.RangedSimpleTime
import top.brmc.devlib.model.RangedValue
import top.brmc.devlib.model.SimpleSound
import top.brmc.devlib.model.SimpleTime
import top.brmc.devlib.remain.CompChatColor
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.JsonItemStack
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.ConfigSection
import net.md_5.bungee.api.chat.BaseComponent
import net.md_5.bungee.api.chat.ClickEvent
import net.md_5.bungee.api.chat.HoverEvent

/**
 * 将对象序列化为可写 YAML 数据并反序列化回来的工具类。
 */
object SerializeUtil {
    /**
     * 自定义序列化器列表
     */
    private val serializers: MutableMap<Class<Any>, Function<Any, String>> = HashMap()

    /**
     * 向列表添加自定义序列化器
     *
     * @param T
     * @param fromClass
     * @param serializer
     */
    @JvmStatic
    fun <T> addSerializer(fromClass: Class<T>, serializer: Function<T, String>) {
        serializers.put(
            fromClass as Class<Any>,
            serializer as Function<Any, String>
        )
    }

    // ------------------------------------------------------------------------------------------------------------
    // Converting objects into strings so you can save them in your files
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 将给定对象转换为可安全存为 YAML 文件字符串的内容
     *
     * @param object
     * @return
     */
    @Deprecated("总是默认为 YAML，建议调用 {@link #serialize(Mode, Object)} 以避免混淆")
    @JvmStatic
    fun serialize(`object`: Any?): Any? {
        return serialize(Mode.YAML, `object`)
    }

    /**
     * 将给定对象转换为可安全存为文件字符串的内容
     *
     * @param mode 对象来源文件的类型，不确定就设为 YAML
     * @param object
     * @return
     */
    @JvmStatic
    fun serialize(mode: Mode?, `object`: Any?): Any? {
        var `object`: Any? = `object`
        if (`object` == null) return null
        val isJson: Boolean = mode == Mode.JSON
        `object` = Remain.getRootOfSectionPathData(`object`)
        if (serializers.containsKey(`object`.javaClass)) return serializers.get(
            `object`.javaClass
        )!!.apply(`object`)
        if (`object` is ConfigSerializable) return serialize(
            mode,
            (`object` as ConfigSerializable).serialize().serialize()
        )
        else if (`object` is StrictCollection) return serialize(
            mode,
            (`object` as StrictCollection).serialize()
        )
        else if (`object` is ChatColor) return (`object` as ChatColor).name
        else if (`object` is CompChatColor) return (`object` as CompChatColor).toSaveableString()
        else if (`object` is net.md_5.bungee.api.ChatColor) {
            val color: net.md_5.bungee.api.ChatColor = `object` as net.md_5.bungee.api.ChatColor
            return if (MinecraftVersion.atLeast(V.v1_16)) color.toString() else color.name()
        } else if (`object` is CompMaterial) return `object`.toString()
        else if (`object` is Location) return serializeLoc(`object` as Location)
        else if (`object` is BoxedMessage) {
            val message: String = (`object` as BoxedMessage).getMessage()
            return if (message == null || "".equals(message) || "null".equals(message)) null else message
        } else if (`object` is UUID) return `object`.toString()
        else if (`object` is Enum<*>) return `object`.toString()
        else if (`object` is CommandSender) return (`object` as CommandSender).getName()
        else if (`object` is World) return (`object` as World).getName()
        else if (`object` is Entity) return Remain.getName(`object` as Entity)
        else if (`object` is PotionEffectType) return (`object` as PotionEffectType).getName()
        else if (`object` is PotionEffect) return serializePotionEffect(`object` as PotionEffect)
        else if (`object` is Enchantment) return (`object` as Enchantment).getName()
        else if (`object` is ItemCreator) return serialize(
            mode,
            (`object` as ItemCreator).make()
        )
        else if (`object` is SimpleTime) return (`object` as SimpleTime).getRaw()
        else if (`object` is SimpleSound) return (`object` as SimpleSound).toString()
        else if (`object` is Color) return "#" + (`object` as Color).getRGB()
        else if (`object` is RangedValue) return (`object` as RangedValue).toLine()
        else if (`object` is RangedSimpleTime) return (`object` as RangedSimpleTime).toLine()
        else if (`object` is BaseComponent) return Remain.toJson(`object` as BaseComponent)
        else if (`object` is kotlin.Array<*> && BaseComponent::class.java.isAssignableFrom(`object`.javaClass.componentType)) return Remain.toJson(
            *(`object` as kotlin.Array<BaseComponent>)
        )
        else if (`object` is HoverEvent) {
            val event: HoverEvent = `object` as HoverEvent
            val map: SerializedMap = SerializedMap.ofArray("Action", event.getAction(), "Value", event.getValue())
            return if (isJson) serialize(mode, map.asMap()) else map.serialize()
        } else if (`object` is ClickEvent) {
            val event: ClickEvent = `object` as ClickEvent
            val map: SerializedMap = SerializedMap.ofArray("Action", event.getAction(), "Value", event.getValue())
            return if (isJson) serialize(mode, map.asMap()) else map.serialize()
        } else if (`object` is Path) throw FoException("Cannot serialize Path " + `object` + ", did you mean to convert it into a name?")
        else if (`object` is Iterable<*> || `object`.javaClass.isArray() || `object` is IsInList<*>) {
            if (isJson) {
                val jsonList: JSONArray = JSONArray()
                if (`object` is Iterable<*> || `object` is IsInList<*>) {
                    for (element in if (`object` is IsInList<*>) (`object` as IsInList<*>).getList() else `object` as Iterable<*>) addJsonElement(
                        element,
                        jsonList
                    )
                } else {
                    val array: kotlin.Array<Any> = `object` as kotlin.Array<Any>
                    for (i in array.indices) jsonList.add(toJsonElement(array[i]))
                }
                return jsonList
            } else {
                if (`object` is Iterable<*> || `object` is IsInList<*>) {
                    val serialized: MutableList<Any?> = ArrayList()
                    for (element in if (`object` is IsInList<*>) (`object` as IsInList<*>).getList() else `object` as Iterable<*>) serialized.add(
                        serialize(mode, element)
                    )
                    return serialized
                } else {
                    // Supports Object[] as well as primitive arrays
                    val length: Int = Array.getLength(`object`)
                    val serialized: kotlin.Array<Any?> = arrayOfNulls<Any>(length)
                    for (i in 0..<length) {
                        val element: Any = Array.get(`object`, i)
                        serialized[i] = serialize(mode, element)
                    }
                    return serialized
                }
            }
        } else if (`object` is Map<*, *> || `object` is StrictMap<*, *>) {
            val oldMap: MutableMap<Any, Any> =
                if (`object` is StrictMap<*, *>) (`object` as StrictMap<Any, Any>).getSource() else `object` as MutableMap<Any, Any>
            if (isJson) {
                val json: JSONObject = JSONObject()
                for (entry in oldMap.entries) {
                    val key: Any? = serialize(mode, entry.key)
                    val value: Any? = serialize(mode, entry.value)
                    if (key != null) Valid.checkBoolean(
                        key is String || key is Number,
                        "JSON requires Map to be translated into keys that are String or Numbers, found " + key.javaClass
                            .getSimpleName() + " key: " + key + " with value \'" + value + "\'"
                    )
                    if (value != null) Valid.checkBoolean(
                        value is String || value is Boolean || value is Character || value is Number || value is List<*> || value is JSONObject || value is JSONArray,
                        "JSON requires Map to be translated into values that are String or List only, found " + value.javaClass
                            .getSimpleName() + ": " + value + " for key " + key
                    )
                    if (value is List<*>) {
                        val array: JSONArray = JSONArray()
                        for (listValue in value as MutableList<*>) if (listValue == null || listValue is Boolean || listValue is Character || listValue is String || listValue is Number || listValue is JSONArray || listValue is JSONObject) array.add(
                            listValue
                        )
                        else throw FoException(
                            "JSON requires List to only contain primitive types or strings, found " + listValue.javaClass
                                .getSimpleName() + ": " + listValue
                        )
                        json.put(key.toString(), array)
                    } else json.put(key.toString(), if (value == null) null else value)
                }
                return json
            } else {
                val newMap: MutableMap<Any?, Any?> = LinkedHashMap()
                for (entry in oldMap.entries) newMap.put(
                    serialize(
                        mode,
                        entry.key
                    ), serialize(mode, entry.value)
                )
                return newMap
            }
        } else if (`object` is MemorySection) return serialize(
            mode,
            Common.getMapFromSection(`object`)
        )
        else if (`object` is ConfigSection) return serialize(
            mode,
            (`object` as ConfigSection).getValues(true)
        )
        else if (`object` is Pattern) return (`object` as Pattern).pattern()
        else if (`object` is Integer || `object` is Double || `object` is Float || `object` is Long || `object` is Short || `object` is String || `object` is Boolean || `object` is Character) return `object`
        else if (`object` is BigDecimal) {
            val big: BigDecimal = `object` as BigDecimal
            return big.toPlainString()
        } else if (`object` is ConfigurationSerializable) {
            if (`object` is ItemStack) {
                return if (isJson) JsonItemStack.toJson(`object` as ItemStack) else `object`
            } else if (isJson) throw FoException(
                "Serializing " + `object`.javaClass
                    .getSimpleName() + " to JSON is not implemented! Please serialize it to string manually first!"
            )
            return `object`
        }
        throw SerializeFailedException(
            "Does not know how to serialize " + `object`.javaClass
                .getSimpleName() + "! Does it extends ConfigSerializable? Data: " + `object`
        )
    }

    /*
	 * Helps to add an unknown element into a json list
	 */
    private fun addJsonElement(element: Any?, jsonList: JSONArray) {
        var element: Any? = element
        if (element == null) return
        if (element is Jsonable) jsonList.add(element)
        else {
            element = serialize(Mode.JSON, element)
            // Assume the element is a JSON string
            try {
                jsonList.add(JSONParser.deserialize(element.toString()))
            } catch (ex: JSONParseException) {
                val message: String = ex.message ?: ""
                // Apparently not a json string :/
                if (message.contains("The unexpected character") && (message.contains("was found at position 0") || message.contains(
                        "was found at position 1"
                    ))
                ) jsonList.add(element.toString())
                else Common.error(ex, "Failed to deserialize JSON collection from string: " + element)
            }
        }
    }

    /*
	 * Helps to add an unknown element into a json list
	 */
    private fun toJsonElement(element: Any?): Any? {
        var element: Any? = element
        if (element == null) return null
        if (element is Jsonable) return element
        else {
            element = serialize(Mode.JSON, element)
            // Assume the element is a JSON string
            try {
                return JSONParser.deserialize(element.toString())
            } catch (ex: JSONParseException) {
                val message: String = ex.message ?: ""
                // Apparently not a json string :/
                if (message.contains("The unexpected character") && (message.contains("was found at position 0") || message.contains(
                        "was found at position 1"
                    ))
                ) return element.toString()
                else Common.error(ex, "Failed to deserialize JSON collection from string: " + element)
            }
        }
        return null
    }

    /**
     * 将 [Location] 转换为 "world x y z yaw pitch" 字符串
     * 不支持小数，小数请用 [deserializeLocationD]
     *
     * @param loc
     * @return
     */
    @JvmStatic
    fun serializeLoc(loc: Location): String {
        return loc.getWorld()
            .getName() + " " + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ() + (if (loc.getPitch() !== 0.0f || loc.getYaw() !== 0.0f) " " + Math.round(
            loc.getYaw()
        ) + " " + Math.round(loc.getPitch()) else "")
    }

    /**
     * 将 [Location] 转换为带小数支持的 "world x y z yaw pitch" 字符串
     * 未使用，你必须在 save() 方法中调用它，否则我们会去掉小数并用上面的方法
     *
     * @param loc
     * @return
     */
    @JvmStatic
    fun serializeLocD(loc: Location): String {
        return loc.getWorld()
            .getName() + " " + loc.getX() + " " + loc.getY() + " " + loc.getZ() + (if (loc.getPitch() !== 0.0f || loc.getYaw() !== 0.0f) " " + loc.getYaw() + " " + loc.getPitch() else "")
    }

    /**
     * 将 [PotionEffect] 转换为 "type duration amplifier" 字符串
     *
     * @param effect
     * @return
     */
    private fun serializePotionEffect(effect: PotionEffect): String {
        return effect.getType().getName() + " " + effect.getDuration() + " " + effect.getAmplifier()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Converting stored strings from your files back into classes
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 尝试将 YAML 设置中的给定对象转换为类
     *
     * 例如：调用 deserialize(Location.class, "worldName 5 -1 47") 将其转换为 Bukkit 位置对象
     *
     * @param T
     * @param classOf
     * @param object
     * @return
     */
    @Deprecated("总是默认为 YAML，建议调用 {@link #deserialize(Mode, Class, Object)} 以避免混淆")
    @JvmStatic
    fun <T> deserialize(classOf: Class<T>, `object`: Any): T? {
        if (classOf == null) {
            throw NullPointerException("classOf is marked non-null but is null")
        }
        if (`object` == null) {
            throw NullPointerException("object is marked non-null but is null")
        }
        return deserialize<T>(Mode.YAML, classOf, `object`)
    }

    /**
     * 尝试将给定对象转换为类
     *
     * 例如：调用 deserialize(Location.class, "worldName 5 -1 47") 将其转换为 Bukkit 位置对象
     *
     * @param T
     * @param mode 对象来源文件的类型，不确定就设为 YAML
     * @param classOf
     * @param object
     * @return
     */
    @JvmStatic
    fun <T> deserialize(
        mode: Mode,
        classOf: Class<T>,
        `object`: Any
    ): T? {
        if (mode == null) {
            throw NullPointerException("mode is marked non-null but is null")
        }
        if (classOf == null) {
            throw NullPointerException("classOf is marked non-null but is null")
        }
        if (`object` == null) {
            throw NullPointerException("object is marked non-null but is null")
        }
        return deserialize<T>(mode, classOf, `object`, *emptyArray<Any>())
    }

    /**
     * 请见 [deserialize]，本方法还允许
     * 向静态 deserialize 方法传递更多参数
     *
     * @param T
     * @param classOf
     * @param object
     * @param parameters
     * @return
     */
    @Deprecated("总是默认为 YAML，建议调用 {@link #deserialize(Mode, Class, Object, Object...)} 以避免混淆")
    @JvmStatic
    fun <T> deserialize(classOf: Class<T>, `object`: Any, vararg parameters: Any): T? {
        if (classOf == null) {
            throw NullPointerException("classOf is marked non-null but is null")
        }
        if (`object` == null) {
            throw NullPointerException("object is marked non-null but is null")
        }
        return deserialize<T>(
            Mode.YAML,
            classOf,
            `object`,
            *parameters
        )
    }

    /**
     * 请见 [deserialize]，本方法还允许
     * 向静态 deserialize 方法传递更多参数
     *
     * @param T
     * @param mode 对象来源文件的类型，不确定就设为 YAML
     * @param classOf
     * @param object
     * @param parameters
     * @return
     */
    @SuppressWarnings("rawtypes")
    @JvmStatic
    fun <T> deserialize(
        mode: Mode,
        classOf: Class<T>,
        `object`: Any,
        vararg parameters: Any
    ): T? {
        var `object`: Any? = `object`
        if (mode == null) {
            throw NullPointerException("mode is marked non-null but is null")
        }
        if (classOf == null) {
            throw NullPointerException("classOf is marked non-null but is null")
        }
        if (`object` == null) {
            throw NullPointerException("object is marked non-null but is null")
        }
        val isJson: Boolean = mode == Mode.JSON
        if (classOf === String::class.java) `object` = `object`.toString()
        else if (classOf === Integer::class.java) `object` = Integer.parseInt(`object`.toString())
        else if (classOf === Long::class.java) `object` = java.lang.Long.decode(`object`.toString())
        else if (classOf === Double::class.java) `object` = java.lang.Double.parseDouble(`object`.toString())
        else if (classOf === Float::class.java) `object` = java.lang.Float.parseFloat(`object`.toString())
        else if (classOf === Boolean::class.java) `object` = java.lang.Boolean.parseBoolean(`object`.toString())
        else if (classOf === SerializedMap::class.java) `object` =
            if (isJson) SerializedMap.fromJson(`object`.toString()) else SerializedMap.of(`object`)
        else if (classOf === BoxedMessage::class.java) `object` = BoxedMessage(`object`.toString())
        else if (classOf === Location::class.java) `object` =
            deserializeLocation(`object`)
        else if (classOf === PotionEffectType::class.java) `object` = PotionEffectType.getByName(`object`.toString())
        else if (classOf === PotionEffect::class.java) `object` =
            deserializePotionEffect(`object`)
        else if (classOf === SimpleTime::class.java) `object` = SimpleTime.from(`object`.toString())
        else if (classOf === CompMaterial::class.java) `object` = CompMaterial.fromStringStrict(`object`.toString())
        else if (classOf === SimpleSound::class.java) `object` = SimpleSound(`object`.toString())
        else if (classOf === RangedValue::class.java) `object` = RangedValue.parse(`object`.toString())
        else if (classOf === RangedSimpleTime::class.java) `object` = RangedSimpleTime.parse(`object`.toString())
        else if (classOf === net.md_5.bungee.api.ChatColor::class.java) throw FoException("Instead of net.md_5.bungee.api.ChatColor, use our CompChatColor")
        else if (classOf === CompChatColor::class.java) `object` = CompChatColor.of(`object`.toString())
        else  //else if (classOf == ChatColor.class)
        //	object = CompColor.fromName(object.toString()).getChatColor();
            if (classOf === ItemStack::class.java) `object` =
                deserializeItemStack(mode, `object`)
            else if (classOf === UUID::class.java) `object` = UUID.fromString(`object`.toString())
            else if (classOf === BaseComponent::class.java) {
                val deserialized: kotlin.Array<BaseComponent>? = Remain.toComponent(`object`.toString())
                Valid.checkBoolean(
                    deserialized != null && deserialized.size == 1,
                    "Failed to deserialize into singular BaseComponent: " + `object`
                )
                `object` = deserialized!![0]
            } else if (classOf === kotlin.Array<BaseComponent>::class.java) `object` =
                Remain.toComponent(`object`.toString())
            else if (classOf === HoverEvent::class.java) {
                val serialized: SerializedMap =
                    (if (isJson) SerializedMap.fromJson(`object`.toString()) else SerializedMap.of(`object`))!!
                val action: HoverEvent.Action = serialized.get("Action", HoverEvent.Action::class.java)!!
                val value: kotlin.Array<BaseComponent> =
                    serialized.get("Value", kotlin.Array<BaseComponent>::class.java)!!
                `object` = HoverEvent(action, value)
            } else if (classOf === ClickEvent::class.java) {
                val serialized: SerializedMap =
                    (if (isJson) SerializedMap.fromJson(`object`.toString()) else SerializedMap.of(`object`))!!
                val action: ClickEvent.Action = serialized.get("Action", ClickEvent.Action::class.java)!!
                val value: String = serialized.getString("Value")!!
                `object` = ClickEvent(action, value)
            } else if (Enchantment::class.java.isAssignableFrom(classOf)) {
                var name: String = `object`.toString().lowercase()
                var enchant: Enchantment? = Enchantment.getByName(name)
                if (enchant == null) {
                    name = name.uppercase()
                    enchant = Enchantment.getByName(name)
                }
                if (enchant == null) {
                    name = EnchantmentWrapper.toBukkit(name)
                    enchant = Enchantment.getByName(name)
                    if (enchant == null) enchant = Enchantment.getByName(name.lowercase())
                    if (enchant == null) enchant = Enchantment.getByName(name.uppercase())
                }
                Valid.checkNotNull(
                    enchant,
                    "Invalid enchantment \'" + name + "\'! For valid names, see: https://hub.spigotmc.org/javadocs/spigot/org/bukkit/enchantments/Enchantment.html"
                )
                `object` = enchant
            } else if (PotionEffectType::class.java.isAssignableFrom(classOf)) {
                val name: String =
                    PotionWrapper.getBukkitName(`object`.toString())
                val potion: PotionEffectType? = PotionEffectType.getByName(name)
                Valid.checkNotNull(
                    potion,
                    "Invalid potion \'" + name + "\'! For valid names, see: https://hub.spigotmc.org/javadocs/bukkit/org/bukkit/potion/PotionEffectType.html"
                )
                `object` = potion
            } else if (Enum::class.java.isAssignableFrom(classOf)) {
                `object` = ReflectionUtil.lookupEnum(classOf as Class<Enum<*>>, `object`.toString())
                if (`object` == null) return null
            } else if (Color::class.java.isAssignableFrom(classOf)) `object` =
                CompChatColor.of(`object`.toString()).getColor()
            else if (List::class.java.isAssignableFrom(classOf) && `object` is List<*>) {
            } else  // Good
                if (Map::class.java.isAssignableFrom(classOf)) {
                    if (`object` is Map<*, *>) return `object` as T
                    if (`object` is MemorySection) return Common.getMapFromSection(`object`) as T
                    if (`object` is ConfigSection) return (`object` as ConfigSection).getValues(false) as T
                    if (isJson) return SerializedMap.fromJson(`object`.toString())!!.asMap() as T
                    throw SerializeFailedException(
                        "Does not know how to turn " + `object`.javaClass
                            .getSimpleName() + " into a Map! (Keep in mind we can only serialize into Map<String, Object> Data: " + `object`
                    )
                } else if (ConfigurationSerializable::class.java.isAssignableFrom(classOf) && `object` is ConfigurationSerializable) {
                    if (isJson) throw FoException("Deserializing JSON into " + classOf + " is not implemented, please do it manually")
                } else if (classOf.isArray()) {
                    val arrayType: Class<*> = classOf.getComponentType()
                    @Suppress("UNCHECKED_CAST")
                    val anyClass: Class<Any> = arrayType as Class<Any>
                    val array: kotlin.Array<T>
                    if (`object` is List<*>) {
                        val rawList: MutableList<*> = `object` as MutableList<*>
                        array = Array.newInstance(classOf.getComponentType(), rawList.size) as kotlin.Array<T>
                        for (i in 0..<rawList.size) {
                            val element: Any? = rawList.get(i)
                            array[i] =
                                (if (element == null) null else deserialize<Any>(
                                    mode,
                                    anyClass,
                                    element
                                )) as T
                        }
                    } else {
                        if (kotlin.Array<ItemStack>::class.java.isAssignableFrom(classOf)) {
                            // The object is a raw json string. It's a list of json itemstacks. We need to call JsonItemStack#fromJson for each element in the list.
                            val list: MutableList<ItemStack?> = ArrayList()
                            if (isJson) {
                                val jsonList: JSONArray = JSONParser.deserialize(`object`.toString(), JSONArray())
                                for (element in jsonList) list.add(
                                    if (element == null) null else JsonItemStack.fromJson(
                                        element.toString()
                                    )
                                )
                            } else throw FoException("Cannot deserialize non-JSON ItemStack[]")
                            return list.toTypedArray() as T
                        } else {
                            val rawArray: kotlin.Array<Any?> = `object` as kotlin.Array<Any?>
                            array = Array.newInstance(classOf.getComponentType(), rawArray.size) as kotlin.Array<T>
                            for (i in array.indices) {
                                val rawElement: Any? = rawArray[i]
                                array[i] = (if (rawElement == null) null else deserialize<Any>(
                                    mode,
                                    anyClass,
                                    rawElement
                                )) as T
                            }
                        }
                    }
                    return array as T
                } else  // Try to call our own serializers
                    if (ConfigSerializable::class.java.isAssignableFrom(classOf)) {
                        if (parameters != null && parameters.size > 0) {
                            val argumentClasses: MutableList<Class<*>> = ArrayList()
                            val arguments: MutableList<Any?> = ArrayList()
                            // Build parameters
                            argumentClasses.add(SerializedMap::class.java)
                            for (param in parameters) argumentClasses.add(param.javaClass)
                            // Build parameter instances
                            arguments.add(
                                if (isJson) SerializedMap.fromJson(`object`.toString()) else SerializedMap.of(
                                    `object`
                                )
                            )
                            Collections.addAll(arguments, *parameters)
                            // Find deserialize(SerializedMap, args[]) method
                            val deserialize: Method? = ReflectionUtil.getMethod(
                                classOf,
                                "deserialize",
                                *argumentClasses.toTypedArray()
                            )
                            Valid.checkNotNull(
                                deserialize,
                                "Expected " + classOf.getSimpleName() + " to have a public static deserialize(SerializedMap, " + Common.join(
                                    argumentClasses
                                ) + ") method to deserialize: " + `object` + " when params were given: " + Common.join(
                                    parameters
                                )
                            )
                            Valid.checkBoolean(
                                argumentClasses.size === arguments.size,
                                classOf.getSimpleName() + "#deserialize(SerializedMap, " + argumentClasses.size + " args) expected, " + arguments.size + " given to deserialize: " + `object`
                            )
                            return ReflectionUtil.invokeStatic(deserialize!!, *arguments.toTypedArray())
                        }
                        val deserialize: Method? =
                            ReflectionUtil.getMethod(classOf, "deserialize", SerializedMap::class.java)
                        if (deserialize != null) return ReflectionUtil.invokeStatic(
                            deserialize,
                            if (isJson) SerializedMap.fromJson(`object`.toString()) else SerializedMap.of(`object`)
                        )
                        throw SerializeFailedException("Unable to deserialize " + classOf.getSimpleName() + ", please write \'public static deserialize(SerializedMap map) or deserialize(SerializedMap map, X arg1, Y arg2, etc.) method to deserialize: " + `object`)
                    } else  // Step 3 - Search for "getByName" method used by us or some Bukkit classes such as Enchantment
                        if (`object` is String) {
                            val method: Method? = ReflectionUtil.getMethod(classOf, "getByName", String::class.java)
                            if (method != null) return ReflectionUtil.invokeStatic(method, `object`)
                        } else if (classOf === Any::class.java) {
                        } else  // Good
                            throw SerializeFailedException("Does not know how to turn " + classOf + " into a serialized object from data: " + `object`)
        return `object` as T
    }

    /**
     * 将字符串转换为位置，字符串保存格式见 [deserializeLocation]
     * 不支持小数，小数请用 [deserializeLocationD]
     *
     * @param raw
     * @return
     */
    @JvmStatic
    fun deserializeLocation(raw: Any?): Location? {
        var raw: Any? = raw
        if (raw == null) return null
        if (raw is Location) return raw as Location
        raw = raw.toString().replace("\"", "")
        val parts: kotlin.Array<String> =
            (if (raw.toString().contains(", ")) raw.toString().split(", ") else raw.toString().split(" ")).toTypedArray()
        Valid.checkBoolean(
            parts.size == 4 || parts.size == 6,
            "Expected location (String) but got " + raw.javaClass.getSimpleName() + ": " + raw
        )
        val world: String = parts[0]
        val bukkitWorld: World? = Bukkit.getWorld(world)
        if (bukkitWorld == null) throw InvalidWorldException(
            "Location with invalid world \'" + world + "\': " + raw + " (Doesn\'t exist)",
            world
        )
        val x: Int = Integer.parseInt(parts[1])
        val y: Int = Integer.parseInt(parts[2])
        val z: Int = Integer.parseInt(parts[3])
        val yaw: Float = java.lang.Float.parseFloat(if (parts.size == 6) parts[4] else "0")
        val pitch: Float = java.lang.Float.parseFloat(if (parts.size == 6) parts[5] else "0")
        return Location(bukkitWorld, x.toDouble(), y.toDouble(), z.toDouble(), yaw, pitch)
    }

    /**
     * 将字符串转换为带小数支持的位置
     * 未使用，但你可将其用于自己存储精确小数的解析器
     *
     * @param raw
     * @return
     */
    @JvmStatic
    fun deserializeLocationD(raw: Any?): Location? {
        var raw: Any? = raw
        if (raw == null) return null
        if (raw is Location) return raw as Location
        raw = raw.toString().replace("\"", "")
        val parts: kotlin.Array<String> =
            (if (raw.toString().contains(", ")) raw.toString().split(", ") else raw.toString().split(" ")).toTypedArray()
        Valid.checkBoolean(
            parts.size == 4 || parts.size == 6,
            "Expected location (String) but got " + raw.javaClass.getSimpleName() + ": " + raw
        )
        val world: String = parts[0]
        val bukkitWorld: World? = Bukkit.getWorld(world)
        if (bukkitWorld == null) throw InvalidWorldException(
            "Location with invalid world \'" + world + "\': " + raw + " (Doesn\'t exist)",
            world
        )
        val x: Double = java.lang.Double.parseDouble(parts[1])
        val y: Double = java.lang.Double.parseDouble(parts[2])
        val z: Double = java.lang.Double.parseDouble(parts[3])
        val yaw: Float = java.lang.Float.parseFloat(if (parts.size == 6) parts[4] else "0")
        val pitch: Float = java.lang.Float.parseFloat(if (parts.size == 6) parts[5] else "0")
        return Location(bukkitWorld, x, y, z, yaw, pitch)
    }

    /**
     * 将原始对象转回 [PotionEffect]
     *
     * @param raw
     * @return
     */
    private fun deserializePotionEffect(raw: Any?): PotionEffect? {
        if (raw == null) return null
        if (raw is PotionEffect) return raw as PotionEffect
        val parts: kotlin.Array<String> = raw.toString().split(" ").toTypedArray()
        Valid.checkBoolean(
            parts.size == 3,
            "Expected PotionEffect (String) but got " + raw.javaClass.getSimpleName() + ": " + raw
        )
        val typeRaw: String = parts[0]
        val type: PotionEffectType = PotionEffectType.getByName(typeRaw)!!
        val duration: Int = Integer.parseInt(parts[1])
        val amplifier: Int = Integer.parseInt(parts[2])
        return PotionEffect(type, duration, amplifier)
    }

    /**
     * 尝试将给定物品或映射转为物品
     *
     * @param obj
     * @return
     */
    private fun deserializeItemStack(
        mode: Mode,
        obj: Any
    ): ItemStack? {
        if (mode == null) {
            throw NullPointerException("mode is marked non-null but is null")
        }
        if (obj == null) {
            throw NullPointerException("obj is marked non-null but is null")
        }
        try {
            if (obj is ItemStack) return obj as ItemStack
            if (mode == Mode.JSON) return JsonItemStack.fromJson(obj.toString())
            val map: SerializedMap = SerializedMap.of(obj)
            val item: ItemStack = ItemStack.deserialize(map.asMap())
            val meta: SerializedMap? = map.getMap("meta")
            if (meta != null) try {
                val cl: Class<*> =
                    ReflectionUtil.getOBCClass("inventory." + (if (meta.containsKey("spawnedType")) "CraftMetaSpawnEgg" else "CraftMetaItem"))
                val c: Constructor<*> = cl.getDeclaredConstructor(Map::class.java)
                c.setAccessible(true)
                val craftMeta: Any = c.newInstance(meta.serialize() as MutableMap<String, *>)
                if (craftMeta is ItemMeta) item.setItemMeta(craftMeta as ItemMeta)
            } catch (t: Throwable) {
                // We have to manually deserialize metadata :(
                val itemMeta: ItemMeta = item.getItemMeta()!!
                val display: String? = if (meta.containsKey("display-name")) meta.getString("display-name") else null
                if (display != null) itemMeta.setDisplayName(display)
                val lore: MutableList<String>? = if (meta.containsKey("lore")) meta.getStringList("lore") else null
                if (lore != null) itemMeta.setLore(lore)
                val enchants: SerializedMap? = if (meta.containsKey("enchants")) meta.getMap("enchants") else null
                if (enchants != null) for (entry in enchants.entrySet()) {
                    val enchantment: Enchantment = Enchantment.getByName(entry.getKey())!!
                    val level: Int = entry.getValue() as Int
                    itemMeta.addEnchant(enchantment, level, true)
                }
                val itemFlags: MutableList<String>? =
                    if (meta.containsKey("ItemFlags")) meta.getStringList("ItemFlags") else null
                if (itemFlags != null) for (flag in itemFlags) try {
                    itemMeta.addItemFlags(ItemFlag.valueOf(flag))
                } catch (ex: Exception) {
                }
                // Likely not MC compatible, ignore
                item.setItemMeta(itemMeta)
            }
            return item
        } catch (t: Throwable) {
            t.printStackTrace()
            return null
        }
    }


    /**
     * 本类中的对象该如何反/序列化？
     */
    enum class Mode {
        JSON, YAML
    }


    /**
     * 因无法确定类型而不能序列化对象时抛出
     */
    class SerializeFailedException(reason: String) : RuntimeException(reason) {
        companion object {
            private const val serialVersionUID: Long = 1L
        }
    }


    /**
     * 保存部分药水名称的简单类
     */
    enum class PotionWrapper(bukkitName: String, minecraftName: String?) {
        SLOW(
            "SLOW",
            "Slowness"
        ),
        STRENGTH("INCREASE_DAMAGE"), JUMP_BOOST("JUMP"), INSTANT_HEAL("INSTANT_HEALTH"), REGEN("REGENERATION");

        private val bukkitName: String
        private val minecraftName: String?

        constructor(bukkitName: String) : this(bukkitName, null)

        fun getMinecraftName(): String {
            return Common.getOrDefault(this.minecraftName, this.bukkitName) ?: this.bukkitName
        }

        init {
            this.bukkitName = bukkitName
            this.minecraftName = minecraftName
        }

        companion object {
            @JvmStatic
            fun getLocalizedName(name: String): String {
                var localizedName: String = name
                for (e in entries) if (name.uppercase().replace(" ", "_")
                        .equals(e.bukkitName)
                ) {
                    localizedName = e.getMinecraftName()
                    break
                }
                return ChatUtil.capitalizeFully(localizedName.replace("_", " "))
            }

            @JvmStatic
            fun getBukkitName(name: String): String {
                var name: String = name
                name = name.uppercase().replace(" ", "_")
                for (wrapper in entries) if (wrapper.toString()
                        .equals(name, ignoreCase = true) || wrapper.minecraftName != null && wrapper.minecraftName!!.equals(
                        name
                    , ignoreCase = true)
                ) return wrapper.bukkitName
                return name
            }
        }
    }


    /**
     * 保存部分附魔名称的简单类
     */
    enum class EnchantmentWrapper(bukkitName: String) {
        PROTECTION("PROTECTION_ENVIRONMENTAL"), FIRE_PROTECTION("PROTECTION_FIRE"), FEATHER_FALLING("PROTECTION_FALL"), BLAST_PROTECTION(
            "PROTECTION_EXPLOSIONS"
        ),
        PROJECTILE_PROTECTION("PROTECTION_PROJECTILE"), RESPIRATION("OXYGEN"), AQUA_AFFINITY("WATER_WORKER"), THORN("THORNS"), CURSE_OF_VANISHING(
            "VANISHING_CURSE"
        ),
        CURSE_OF_BINDING("BINDING_CURSE"), SHARPNESS("DAMAGE_ALL"), SMITE("DAMAGE_UNDEAD"), BANE_OF_ARTHROPODS("DAMAGE_ARTHROPODS"), LOOTING(
            "LOOT_BONUS_MOBS"
        ),
        SWEEPING_EDGE("SWEEPING"), EFFICIENCY("DIG_SPEED"), UNBREAKING("DURABILITY"), FORTUNE("LOOT_BONUS_BLOCKS"), POWER(
            "ARROW_DAMAGE"
        ),
        PUNCH("ARROW_KNOCKBACK"), FLAME("ARROW_FIRE"), INFINITY("ARROW_INFINITE"), LUCK_OF_THE_SEA("LUCK");

        private val bukkitName: String

        fun getBukkitName(): String {
            return if (this.bukkitName != null) this.bukkitName else this.name
        }

        init {
            this.bukkitName = bukkitName
        }

        companion object {
            @JvmStatic
            fun toBukkit(name: String): String {
                var name: String = name
                name = name.uppercase().replace(" ", "_")
                for (e in entries) if (e.toString()
                        .equals(name)
                ) return e.bukkitName
                return name
            }

            @JvmStatic
            fun toMinecraft(name: String): String {
                var name: String = name
                name = name.uppercase().replace(" ", "_")
                for (e in entries) if (name.equals(e.bukkitName)) return ItemUtil.bountifyCapitalized(
                    e
                )
                return ChatUtil.capitalizeFully(name)
            }
        }
    }
}
