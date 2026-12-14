package top.brmc.devlib.settings

import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.Reader
import java.nio.charset.StandardCharsets
import java.util.ArrayList
import java.util.Arrays
import java.util.Collections
import java.util.HashMap
import java.util.HashSet
import java.util.LinkedHashMap
import java.util.Objects
import java.util.function.Function
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.SerializeUtil.Mode
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.exception.EventHandledException
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.BoxedMessage
import top.brmc.devlib.model.ConfigSerializable
import top.brmc.devlib.model.IsInList
import top.brmc.devlib.model.SimpleSound
import top.brmc.devlib.model.SimpleTime
import top.brmc.devlib.model.Tuple
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.command.SimpleCommand
import top.brmc.devlib.command.SimpleCommandGroup

/**
 * 表示任何可以存储在文件中的配置
 */
abstract class FileConfig protected constructor() {
    /**
     * 切换设置文件内容的存储方式。默认为 YAML。
     *
     * TODO 实现 JSON 设置存储
     */
    val mode: Mode = Mode.YAML

    /*
	 * The file that is being used
	 */
    
    internal var file: File? = null

    /*
	 * The main config section, overridden in load(File)
	 */
    var section: ConfigSection = ConfigSection()

    /*
	 * Optional defaults section to copy values from
	 */
    
    var defaults: ConfigSection? = null

    /*
	 * Defaults path in your JAR file, if any
	 */
    
    var defaultsPath: String? = null

    /**
     * 可选的配置文件头
     */
    
    private var header: Array<String>? = null

    /**
     * 调用任何 getX 方法时自动添加的路径前缀，
     * 可节省你的时间。
     */
    private var pathPrefix: String? = null

    /**
     * 调用 [load] 时，即使文件之前已加载过，是否也总是重新加载？
     *
     * 默认为 true
     */
    private var alwaysLoad: Boolean = true

    /*
	 * Internal flag to only save once during loading and save automatically
	 * after loading if any changes were made.
	 */
    var shouldSave: Boolean = false

    /*
	 * Internal flag to avoid duplicate save calls during loading
	 */
    private var loading: Boolean = false

    /*
	 * Internal flag to avoid race condition when calling save() in onSave().
	 */
    private var saving: Boolean = false

    // ------------------------------------------------------------------------------------
    // Getting fields
    // ------------------------------------------------------------------------------------
    /**
     * 返回当前节中的所有键。
     *
     * @param deep
     * @return
     */
    
    fun getKeys(deep: Boolean): MutableSet<String> {
        return this.section.getKeys(deep)
    }

    /**
     * 返回当前节中的所有值。值可能是另一个 [ConfigSection]
     *
     * @param deep
     * @return
     */
    @Deprecated(
        """建议改用 getMap("")，或遍历 getKeys(deep) 并对每个 key 调用 getMap(key)，
	  			   然后将结果输出到控制台以理解二者的区别"""
    )
    fun getValues(deep: Boolean): MutableMap<String, Any> {
        return this.section.getValues(deep)
    }

    /**
     * 返回给定路径处的值。路径前缀会自动添加，参见 setPathPrefix(String)。
     * 如果你的 JAR 中存在默认配置，且该值不存在，我们会复制该值并保存文件。
     * 指定要自动转换成的类型。如果你获取的值是自定义类，
     * 且其 deserialize 方法带有自定义参数，请在此传入。例如：你的自定义类
     * 有 deserialize(SerializedMap, Player) 方法，则在 deserializeParams 中传入玩家实例
     *
     * @param T
     * @param path
     * @param type
     * @param deserializeParams
     * @return
     */
    fun <T> get(path: String, type: Class<T>, vararg deserializeParams: Any): T? {
        return this.get<T>(path, type, null, *deserializeParams)
    }

    /**
     * 返回给定路径处的值。路径前缀会自动添加，参见 setPathPrefix(String)。
     * 如果你的 JAR 中存在默认配置，且该值不存在，我们会复制该值并保存文件。
     * 指定要自动转换成的类型。如果你获取的值是自定义类，
     * 且其 deserialize 方法带有自定义参数，请在此传入。例如：你的自定义类
     * 有 deserialize(SerializedMap, Player) 方法，则在 deserializeParams 中传入玩家实例
     *
     * 若键不存在，你在此指定的 def 值不会被复制/保存，我们会改为尝试从你 JAR 中的
     * 默认文件复制。只有当 JAR 文件和该键都不存在时才返回它。
     *
     * @param T
     * @param path
     * @param type
     * @param def
     * @param deserializeParams
     * @return
     */
    fun <T> get(path: String, type: Class<T>, def: T?, vararg deserializeParams: Any): T? {
        var path: String = path
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        path = this.buildPathPrefix(path)
        // Copy defaults if not set and log about this change
        this.copyDefault(path, type)
        var raw: Any? = this.section.retrieve(path)
        val defaults: ConfigSection? = this.defaults
        if (defaults != null && def == null) Valid.checkNotNull(
            raw,
            "Failed to set \'" + path + "\' to " + type.getSimpleName() + " from default config\'s value: " + defaults.retrieve(
                path
            )
        )
        if (raw != null) {
            // Workaround for empty lists
            if (raw.equals("[]") && type === List::class.java) raw = ArrayList<Any>()
            // Retype manually
            if (type === Long::class.javaObjectType && raw is Integer) raw = (raw as Integer).toLong()
            raw = SerializeUtil.deserialize(this.mode, type, raw, *deserializeParams)
            this.checkAssignable(path, raw!!, type)
            return raw as T
        }
        return def
    }

    /*
	 * Attempts to copy a key at the given path from inbuilt JAR to the disk.
	 */
    private fun copyDefault(path: String, type: Class<*>) {
        val defaults: ConfigSection? = this.defaults
        if (defaults != null && !this.section.isStored(path)) {
            val `object`: Any? = defaults.retrieve(path)
            Valid.checkNotNull(
                `object`,
                "Inbuilt config " + this.getFileName() + " lacks " + (if (`object` == null) "key" else `object`!!.javaClass
                    .getSimpleName()) + " at \"" + path + "\". Is it outdated?"
            )
            Common.log(
                "&7Updating " + this.getFileName() + " at &b\'&f" + path + "&b\' &7-> " + (if (`object` == null) "&ckey removed" else "&b\'&f" + `object`.toString()
                    .replace("\n", ", ") + "&b\'") + "&r"
            )
            this.section.store(path, `object`)
            this.shouldSave = true
        }
    }

    /*
	 * Attempts to force a certain class type for the given object, used to prevent mistakes
	 * such as putting "Enabled: truee" (which is a String) instead of "Enabled: true" (which is a Boolean)
	 */
    private fun checkAssignable(path: String, `object`: Any, type: Class<*>) {
        if (!type.isAssignableFrom(`object`.javaClass) && !type.getSimpleName()
                .equals(`object`.javaClass.getSimpleName())
        ) {
            // Exceptions
            if (ConfigSerializable::class.java.isAssignableFrom(type) && `object` is ConfigSection) return
            throw FoException(
                "Malformed configuration! Key \'" + path + "\' in " + this.getFileName() + " must be " + type.getSimpleName() + " but got " + `object`.javaClass
                    .getSimpleName() + ": \'" + `object` + "\'"
            )
        }
    }

    // ------------------------------------------------------------------------------------
    // Getting values helpers
    // ------------------------------------------------------------------------------------
    /**
     * 返回给定路径处键的 String 值
     * （参见 [get]）。
     *
     * 即使该键是只有一个值的列表，或是数字或布尔值，也同样有效。
     *
     * @param path
     * @return
     */
    fun getString(path: String): String? {
        return this.getString(path, null)
    }

    /**
     * 返回给定路径处键的 String 值，或提供默认值
     * （参见 [get]）。
     *
     * 即使该键是只有一个值的列表，或是数字或布尔值，也同样有效。
     *
     * @param path
     * @param def
     * @return
     */
    fun getString(path: String, def: String?): String? {
        val `object`: Any? = this.getObject(path, def)
        if (`object` == null) return null
        else if (`object` is List<*>) return Common.join(`object` as MutableList<*>, "\n")
        else if (`object` is Array<*>) return if (`object`.javaClass.componentType == String::class.java) Common.join(
            Arrays.asList(*`object`),
            "\n"
        ) else Common.join(Arrays.asList(*`object`))
        else if (`object`.javaClass.isArray()) return Common.join(`object` as Array<Any>)
        else if (`object` is Boolean || `object` is Integer || `object` is Long || `object` is Double || `object` is Float) return Objects.toString(
            `object`
        )
        else if (`object` is Number) return `object`.toString()
        else if (`object` is String) return `object` as String
        throw FoException("Excepted string at \'" + path + "\' in " + this.getFileName() + ", got (" + `object`.javaClass + "): " + `object`)
    }

    /**
     * 返回给定路径处键的 Boolean 值
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getBoolean(path: String): Boolean? {
        return this.getBoolean(path, null)
    }

    /**
     * 返回给定路径处键的 Boolean 值，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getBoolean(path: String, def: Boolean?): Boolean? {
        return this.get(path, Boolean::class.javaObjectType, def = def)
    }

    /**
     * 返回给定路径处键的 Integer 值
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getInteger(path: String): Int? {
        return this.getInteger(path, null)
    }

    /**
     * 返回给定路径处键的 Integer 值，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getInteger(path: String, def: Int?): Int? {
        return this.get(path, Int::class.javaObjectType, def = def)
    }

    /**
     * 返回给定路径处键的 Long 值
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getLong(path: String): Long? {
        return this.getLong(path, null)
    }

    /**
     * 返回给定路径处键的 Long 值，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getLong(path: String, def: Long?): Long? {
        return this.get(path, Long::class.javaObjectType, def = def)
    }

    /**
     * 返回给定路径处键的 Double 值
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getDouble(path: String): Double? {
        return this.getDouble(path, null)
    }

    /**
     * 返回给定路径处键的 Double 值，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getDouble(path: String, def: Double?): Double? {
        val raw: Any? = this.getObject(path, def)
        if (raw != null) Valid.checkBoolean(
            raw is Number,
            "Expected a number at \'" + path + "\', got " + raw.javaClass.getSimpleName() + ": " + raw
        )
        return if (raw != null) (raw as Number).toDouble() else null
    }

    /**
     * 返回给定路径处键的 Location
     * （参见 [get]）。
     *
     * 我们使用自定义方法将位置存储在一行中；这与 Bukkit 的 getLocation
     * 不兼容，因为 Bukkit 使用多个键进行存储。
     *
     * @param path
     * @return
     */
    fun getLocation(path: String): Location? {
        return this.getLocation(path, null)
    }

    /**
     * 返回给定路径处键的 Location，或提供默认值
     * （参见 [get]）。
     *
     * 我们使用自定义方法将位置存储在一行中；这与 Bukkit 的 getLocation
     * 不兼容，因为 Bukkit 使用多个键进行存储。
     *
     * @param path
     * @param def
     * @return
     */
    fun getLocation(path: String, def: Location?): Location? {
        return this.get(path, Location::class.java, def = def)
    }

    /**
     * 返回给定路径处键的 OfflinePlayer
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getOfflinePlayer(path: String): OfflinePlayer? {
        return this.getOfflinePlayer(path, null)
    }

    /**
     * 返回给定路径处键的 OfflinePlayer，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getOfflinePlayer(path: String, def: OfflinePlayer?): OfflinePlayer? {
        return this.get(path, OfflinePlayer::class.java, def = def)
    }

    /**
     * 返回给定路径处键的音效
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getSound(path: String): SimpleSound? {
        return this.getSound(path, null)
    }

    /**
     * 返回给定路径处键的音效，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getSound(path: String, def: SimpleSound?): SimpleSound? {
        return this.get(path, SimpleSound::class.java, def = def)
    }

    /**
     * 返回给定路径处键的 "case"（词格）
     * （参见 [get]）。
     *
     * 其含义请参见 [AccusativeHelper] 的类头文档。
     *
     * @param path
     * @return
     */
    fun getAccusativePeriod(path: String): AccusativeHelper? {
        return this.getAccusativePeriod(path, null)
    }

    /**
     * 返回给定路径处键的 "case"（词格），或提供默认值
     * （参见 [get]）。
     *
     * 其含义请参见 [AccusativeHelper] 的类头文档。
     *
     * @param path
     * @param def
     * @return
     */
    fun getAccusativePeriod(path: String, def: String?): AccusativeHelper? {
        val rawLine: String? = this.getString(path, def)
        return if (rawLine != null) AccusativeHelper(rawLine) else null
    }

    /**
     * 返回给定路径处键的标题
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getTitle(path: String): TitleHelper? {
        return this.getTitle(path, null, null)
    }

    /**
     * 返回给定路径处键的标题，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param defTitle
     * @param defSubtitle
     * @return
     */
    fun getTitle(
        path: String,
        defTitle: String?,
        defSubtitle: String?
    ): TitleHelper? {
        val title: String? = this.getString(path.toString() + ".Title", defTitle)
        val subtitle: String? = this.getString(path.toString() + ".Subtitle", defSubtitle)
        return if (title != null) TitleHelper(title, subtitle) else null
    }

    /**
     * 返回给定路径处键的时间
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getTime(path: String): SimpleTime? {
        return this.getTime(path, null)
    }

    /**
     * 返回给定路径处键的时间，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getTime(path: String, def: SimpleTime?): SimpleTime? {
        return this.get(path, SimpleTime::class.java, def = def)
    }

    /**
     * 返回给定路径处键的 double 百分比
     * （参见 [get]）。
     *
     * 它以字符串形式存储，例如 85%
     *
     * @param path
     * @return
     */
    fun getPercentage(path: String): Double? {
        return this.getPercentage(path, null)
    }

    /**
     * 返回给定路径处键的 double 百分比，或提供默认值
     * （参见 [get]）。
     *
     * 它以字符串形式存储，例如 85%
     *
     * @param path
     * @param def
     * @return
     */
    fun getPercentage(path: String, def: Double?): Double? {
        val `object`: Any? = this.getObject(path, def)
        if (`object` != null) {
            val raw: String = `object`.toString()
            Valid.checkBoolean(
                raw.endsWith("%"),
                "Your " + path + " key in " + this.getPathPrefix() + "." + path + " must end with %! Got: " + raw
            )
            val rawNumber: String = raw.substring(0, raw.length - 1)
            Valid.checkInteger(
                rawNumber,
                "Your " + path + " key in " + this.getPathPrefix() + "." + path + " must be a whole number! Got: " + raw
            )
            return Integer.parseInt(rawNumber) / 100.0
        }
        return null
    }

    /**
     * 返回给定路径处键的、可良好格式化的消息
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getBoxedMessage(path: String): BoxedMessage? {
        return this.getBoxedMessage(path, null)
    }

    /**
     * 返回给定路径处键的、可良好格式化的消息，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getBoxedMessage(path: String, def: BoxedMessage?): BoxedMessage? {
        return this.get(path, BoxedMessage::class.java, def = def)
    }

    /**
     * 返回给定路径处键的材质
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getMaterial(path: String): CompMaterial? {
        return this.getMaterial(path, null)
    }

    /**
     * 返回给定路径处键的材质，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getMaterial(path: String, def: CompMaterial?): CompMaterial? {
        return this.get(path, CompMaterial::class.java, def = def)
    }

    /**
     * 返回给定路径处键的物品
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getItemStack(path: String): ItemStack? {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        return this.getItemStack(path, null)
    }

    /**
     * 返回给定路径处键的物品，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getItemStack(path: String, def: ItemStack?): ItemStack? {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        return this.get(path, ItemStack::class.java, def = def)
    }

    /**
     * 返回给定路径处键的元组
     * （参见 [get]）。
     *
     * 它以包含两个子键的映射形式存储，一个存第一个值，另一个存第二个值
     *
     * @param K
     * @param V
     * @param key
     * @param keyType
     * @param valueType
     * @return
     */
    fun <K, V> getTuple(key: String, keyType: Class<K>, valueType: Class<V>): Tuple<K, V>? {
        return this.getTuple(key, null, keyType, valueType)
    }

    /**
     * 返回给定路径处键的元组，或提供默认值
     * （参见 [get]）。
     *
     * 它以包含两个子键的映射形式存储，一个存第一个值，另一个存第二个值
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
    fun <K, V> getTuple(key: String, def: Tuple<K, V>?, keyType: Class<K>, valueType: Class<V>): Tuple<K, V>? {
        return this.get(key, Tuple::class.java as Class<Tuple<K, V>>, def, keyType, valueType)
    }

    /**
     * 返回给定路径处键的未指定类型对象
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getObject(path: String): Any? {
        return this.getObject(path, null)
    }

    /**
     * 返回给定路径处键的未指定类型对象，或提供默认值
     * （参见 [get]）。
     *
     * @param path
     * @param def
     * @return
     */
    fun getObject(path: String, def: Any?): Any? {
        return this.get(path, Any::class.java, def = def)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Getting lists
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定路径处键的特殊位置列表
     * （参见 [get]）。
     * （参见 [LocationList]）
     *
     * @param path
     * @return
     */
    fun getLocationList(path: String): LocationList {
        return LocationList(this, this.getList(path, Location::class.java))
    }

    /**
     * 返回给定路径处键的 maps\<string></string>, object\> 列表
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getMapList(path: String): MutableList<SerializedMap> {
        return this.getList(path, SerializedMap::class.java)
    }

    /**
     * 返回给定路径处键的特殊 [IsInList] 列表
     * （参见 [get]）。
     *
     * 它是用于检查某个值是否在其中的列表，可以包含 ["*"] 以匹配全部。
     *
     * @param T
     * @param path
     * @param type
     * @return
     */
    fun <T> getIsInList(path: String, type: Class<T>): IsInList<T> {
        val stringList: MutableList<String> = this.getStringList(path)
        if (stringList.size === 1 && "*".equals(stringList.get(0))) return IsInList.fromStar()
        return IsInList.fromList(this.getList(path, type))
    }

    /**
     * 返回给定路径处键的字符串列表
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getStringList(path: String): MutableList<String> {
        val raw: Any? = this.getObject(path)
        if (raw == null) return ArrayList()
        if (raw is String) {
            val output: String = raw as String
            return if ("\'[]\'".equals(output) || "[]".equals(output)) ArrayList() else this.fixYamlBooleansInList(
                *output.split("\n").toTypedArray()
            )
        }
        if (raw is List<*>) return this.fixYamlBooleansInList(*raw.toTypedArray())
        throw FoException("Excepted a list at \'" + path + "\' in " + this.getFileName() + ", got (" + raw.javaClass + "): " + raw)
    }

    /*
	 * Attempts to convert objects into strings, since SnakeYAML parser interprets
	 * "true" and "yes" as boolean types
	 */
    private fun fixYamlBooleansInList(vararg list: Any?): MutableList<String> {
        if (list == null) {
            throw NullPointerException("list is marked non-null but is null")
        }
        val newList: MutableList<String> = ArrayList()
        for (obj in list) if (obj != null) newList.add(obj.toString())
        return newList
    }

    /**
     * 返回给定路径处键的、用作命令的字符串列表
     * （参见 [get]）。
     *
     * 这是一个基本的字符串列表，但我们强制至少有一个值（第一个 ->
     * 主命令标签），并移除每一项开头的 /。
     *
     * 可用于 [SimpleCommandGroup] 或 [SimpleCommand]
     *
     * @param path
     * @return
     */
    
    fun getCommandList(path: String): StrictList<String> {
        val list: MutableList<String> = this.getStringList(path)
        Valid.checkBoolean(
            !list.isEmpty(),
            "Please set at least one command alias in \'" + path + "\' (" + this.getFileName() + ") for this will be used as your main command!"
        )
        for (i in 0..<list.size) {
            var command: String = list.get(i)
            command = if (command.startsWith("/")) command.substring(1) else command
            list.set(i, command)
        }
        return StrictList(list)
    }

    /**
     * 返回给定路径处键的材质列表
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getMaterialList(path: String): MutableList<CompMaterial> {
        return this.getList(path, CompMaterial::class.java)
    }

    /**
     * 返回给定路径处键的给定类型集合
     * （参见 [get]）。
     *
     * @param T
     * @param key
     * @param type
     * @param deserializeParameters
     * @return
     */
    fun <T> getSet(key: String, type: Class<T>, vararg deserializeParameters: Any): MutableSet<T> {
        val list: MutableList<T> = this.getList(key, type)
        return if (list == null) HashSet() else HashSet(list)
    }

    /**
     * 返回给定键值类型的元组列表
     *
     * @param K
     * @param V
     * @param path
     * @param tupleKey
     * @param tupleValue
     * @return
     */
    fun <K, V> getTupleList(path: String, tupleKey: Class<K>, tupleValue: Class<V>): MutableList<Tuple<K, V>> {
        val list: MutableList<Tuple<K, V>> = ArrayList()
        for (`object` in this.getList(path)) if (`object` == null) list.add(null as Tuple<K, V>)
        else {
            val tuple: Tuple<K, V> = Tuple.deserialize(SerializedMap.of(`object`), tupleKey, tupleValue)
            list.add(tuple)
        }
        return list
    }

    /**
     * 返回给定路径处键的给定类型列表
     * （参见 [get]）。
     *
     * @param T
     * @param path
     * @param type
     * @param deserializeParameters
     * @return
     */
    fun <T> getList(path: String, type: Class<T>, vararg deserializeParameters: Any): MutableList<T> {
        val list: MutableList<T> = ArrayList()
        val objects: MutableList<Any> = this.getList(path)
        if (type === Map::class.java && (deserializeParameters != null) and (deserializeParameters.size > 0) && deserializeParameters[0] !== String::class.java) throw FoException(
            "getList(\'" + path + "\') that returns Map must have String.class as key, not " + deserializeParameters[0]
        )
        if (objects != null) for (`object` in objects) {
            var `object`: Any? = `object`
            `object` = if (`object` != null) SerializeUtil.deserialize(
                this.mode,
                type,
                `object`,
                *deserializeParameters
            ) else null
            if (`object` != null) list.add(`object` as T)
            else if (!type.isPrimitive() && type !== String::class.java) list.add(null as T)
        }
        return list
    }

    /**
     * 返回给定路径处键的列表（未设置则为空）
     * （参见 [get]）。
     *
     * 为方便起见，我们允许使用单个值代替列表，例如
     * "Apply_On: timed" 代替 "Apply_On: [timed]"
     *
     * @param path
     * @return
     */
    fun getList(path: String): MutableList<Any> {
        val obj: Any? = this.getObject(path)
        if (obj != null && obj.toString().equals("[]")) return ArrayList()
        return if (obj is MutableCollection<*>) ArrayList(obj as MutableCollection<Any>) else if (obj != null) Arrays.asList(obj) else ArrayList()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Getting maps
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定路径处键的 map\<string></string>, object\>
     * （参见 [get]）。
     *
     * @param path
     * @return
     */
    fun getMap(path: String): SerializedMap {
        val map: LinkedHashMap<Any, Any> = this.getMap(path, Any::class.java, Any::class.java)
        return SerializedMap.of(map)
    }

    /**
     * 返回给定路径处键的、具有给定键和值类型的映射
     * （参见 [get]）。
     *
     * @param Key
     * @param Value
     * @param path
     * @param keyType
     * @param valueType
     * @param valueDeserializeParams
     * @return
     */
    fun <Key, Value> getMap(
        path: String,
        keyType: Class<Key>,
        valueType: Class<Value>,
        vararg valueDeserializeParams: Any
    ): LinkedHashMap<Key, Value> {
        var path: String = path
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        // The map we are creating, preserve order
        val map: LinkedHashMap<Key, Value> = LinkedHashMap()
        val exists: Boolean = this.isSet(path)
        // Add path prefix right away
        path = this.buildPathPrefix(path)
        // Add defaults
        val defaults: ConfigSection? = this.defaults
        if (defaults != null && !exists) {
            Valid.checkBoolean(
                defaults.isStored(path),
                "Default \'" + this.getFileName() + "\' lacks a map at " + path
            )
            for (key in defaults.retrieveConfigurationSection(path)!!
                .getKeys(false)) this.copyDefault(path.toString() + "." + key, valueType)
        }
        // Load key-value pairs from config to our map
        val savedKeys: Any? = this.section.retrieve(path)
        if (savedKeys != null) for (entry in SerializedMap.of(savedKeys)) {
            val key: Key = SerializeUtil.deserialize(this.mode, keyType, entry.getKey()!!)!!
            val value: Value
            if (LocationList::class.java.isAssignableFrom(valueType)) {
                val list: List<*> = SerializeUtil.deserialize(this.mode, List::class.java, entry.getValue()!!)!!
                val copy: MutableList<Location> = ArrayList()
                list.forEach({ locationRaw -> copy.add(SerializeUtil.deserializeLocation(locationRaw!!)!!) })
                value = LocationList(this, copy) as Value
            } else value = SerializeUtil.deserialize(this.mode, valueType, entry.getValue()!!, *valueDeserializeParams)!!
            // Ensure the pair values are valid for the given paramenters
            this.checkAssignable(path, key as Any, keyType)
            this.checkAssignable(path, value as Any, valueType)
            map.put(key, value)
        }
        return map
    }

    /**
     * 返回给定路径处键的、具有给定类型的映射列表
     * （参见 [get]）。
     *
     * @param Key
     * @param Value
     * @param path
     * @param keyType
     * @param setType
     * @param setDeserializeParameters
     * @return
     */
    fun <Key, Value> getMapList(
        path: String,
        keyType: Class<Key>,
        setType: Class<Value>,
        vararg setDeserializeParameters: Any
    ): LinkedHashMap<Key, MutableList<Value>> {
        var path: String = path
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        // The map we are creating, preserve order
        val map: LinkedHashMap<Key, MutableList<Value>> = LinkedHashMap()
        val exists: Boolean = this.isSet(path)
        // Add path prefix right away
        path = this.buildPathPrefix(path)
        // Add defaults
        val defaults: ConfigSection? = this.defaults
        if (defaults != null && !exists) {
            Valid.checkBoolean(
                defaults.isStored(path),
                "Default \'" + this.getFileName() + "\' lacks a map at " + path
            )
            for (key in defaults.retrieveConfigurationSection(path)!!
                .getKeys(false)) this.copyDefault(path.toString() + "." + key, setType)
        }
        // Load key-value pairs from config to our map
        val savedKeys: Any? = this.section.retrieve(path)
        if (exists && savedKeys != null) for (entry in SerializedMap.of(savedKeys).entrySet()) {
            val key: Key = SerializeUtil.deserialize(this.mode, keyType, entry.getKey()!!)!!
            @Suppress("UNCHECKED_CAST")
            val value: MutableList<Value> =
                SerializeUtil.deserialize(this.mode, List::class.java, entry.getValue()!!, *setDeserializeParameters)!!
                    as MutableList<Value>
            // Ensure the pair values are valid for the given parameters
            this.checkAssignable(path, key as Any, keyType)
            if (!value.isEmpty()) for (item in value) this.checkAssignable(path, item as Any, setType)
            map.put(key, value)
        }
        return map
    }

    // ------------------------------------------------------------------------------------
    // Setting values
    // ------------------------------------------------------------------------------------
    /**
     * 将给定值设置到给定路径（将值设为 null 可移除它），
     * 然后立即保存文件。
     *
     * 路径前缀会自动添加，参见 getPathPrefix()
     * 该值使用 [SerializeUtil] 进行序列化
     *
     * @param path
     * @param value
     */
    fun save(path: String, value: Any?) {
        this.set(path, value)
        this.save()
    }

    /**
     * 将给定值设置到给定路径（将值设为 null 可移除它）。
     *
     * 路径前缀会自动添加，参见 getPathPrefix()
     * 该值使用 [SerializeUtil] 进行序列化
     *
     * @param path
     * @param value
     */
    fun set(path: String, value: Any?) {
        var path: String = path
        var value: Any? = value
        path = this.buildPathPrefix(path)
        if (value != null) value = SerializeUtil.serialize(this.mode, value)
        this.section.store(path, value)
        this.shouldSave = true
    }

    /**
     * 若给定路径包含非 null 值则返回 true
     *
     * 路径前缀会自动添加，参见 getPathPrefix()
     *
     * @param path
     * @return
     */
    fun isSet(path: String): Boolean {
        var path: String = path
        path = this.buildPathPrefix(path)
        return this.section.isStored(path)
    }

    /**
     * 若已设置默认值且在给定路径处包含非 null 值
     * 则返回 true
     *
     * 路径前缀会自动添加，参见 getPathPrefix()
     *
     * @param path
     * @return
     */
    fun isSetDefault(path: String): Boolean {
        var path: String = path
        path = this.buildPathPrefix(path)
        val defaults: ConfigSection? = this.defaults
        return defaults != null && defaults.isStored(path)
    }

    /**
     * 尝试将给定键从相对路径（会添加路径前缀）
     * 移动到绝对的新路径（不添加路径前缀）
     *
     * @param fromPathRel
     * @param toPathAbs
     */
    fun move(fromPathRel: String, toPathAbs: String) {
        val oldObject: Any? = this.getObject(fromPathRel)
        // Remove the old object
        this.set(fromPathRel, null)
        // Set it as absolute, do not add path prefix
        this.section.store(toPathAbs, oldObject)
        Common.log("&7Update " + this.getFileName() + ". Move &b\'&f" + this.buildPathPrefix(fromPathRel) + "&b\' &7(was \'" + oldObject + "&7\') to " + "&b\'&f" + toPathAbs + "&b\'" + "&r")
    }

    // ------------------------------------------------------------------------------------
    // File manipulation
    // ------------------------------------------------------------------------------------
    /**
     * 尝试加载文件配置，不保存自上次加载以来所做的任何修改。
     */
    fun reload() {
        val file: File? = this.file
        if (file == null && this.skipSaveIfNoFile()) return
        Valid.checkNotNull(file, "Cannot call reload() before loading a file!")
        this.load(file!!)
    }

    /*
	 * Helper to load configuration from a file
	 */
    fun load(file: File) {
        if (file == null) {
            throw NullPointerException("file is marked non-null but is null")
        }
        try {
            Valid.checkBoolean(!this.loading, "Called load(" + file + ") on already being loaded configuration!")
            this.loading = true
            val stream: FileInputStream = FileInputStream(file)
            val path: String = file.getAbsolutePath()
            var loadedBefore: Boolean = false
            var section: ConfigSection? = loadedSections.get(path)
            if (section == null) {
                section = ConfigSection()
                loadedSections.put(path, section)
            } else loadedBefore = true
            this.section = section!!
            this.file = file
            if (loadedBefore && !this.alwaysLoad) {
            } else  // Do not load
                this.load(InputStreamReader(stream, StandardCharsets.UTF_8))
            try {
                this.onLoad()
                this.onLoadFinish()
            } catch (ex: EventHandledException) {
            }
            // Handled successfully in the polymorphism pipeline
            if (this.shouldSave || this.alwaysSaveOnLoad()) {
                this.loading = false
                this.save()
                this.shouldSave = false
            }
        } catch (ex: Exception) {
            Common.throwError(ex, "Error loading " + file + ": " + ex)
        } finally {
            this.loading = false
        }
    }

    /*
	 * Helper to load configuration from a reader
	 */
    private fun load(reader: Reader) {
        if (reader == null) {
            throw NullPointerException("reader is marked non-null but is null")
        }
        try {
            val input: BufferedReader =
                if (reader is BufferedReader) reader as BufferedReader else BufferedReader(reader)
            val builder: StringBuilder = StringBuilder()
            try {
                var line: String
                while ((input.readLine().also { line = it }) != null) {
                    builder.append(line)
                    builder.append('\n')
                }
            } finally {
                input.close()
            }
            this.loadFromString(builder.toString())
        } catch (ex: Exception) {
            Remain.sneaky(ex)
        }
    }

    /**
     * 由具体配置类型实现，用于从给定的字符串内容加载配置。
     *
     * @param contents
     */
    abstract fun loadFromString(contents: String)

    /**
     * 配置加载完成后自动调用，用于在此加载你类中的
     * 字段。
     *
     * 你可以在此抛出 [EventHandledException]，以指示子类中断加载
     */
    protected open fun onLoad() {
    }

    /**
     * @see .onLoad
     */
    @Deprecated("已重命名为 {@link #onLoad()}，请改用它。")
    protected open fun onLoadFinish() {
    }

    /**
     * 立即将配置保存到文件（你需要先调用 loadConfiguration(File)）
     */
    fun save() {
        val file: File? = this.file
        if (file == null && this.skipSaveIfNoFile()) return
        Valid.checkNotNull(file, "Cannot call save() for " + this + " when no file was set! Call load first!")
        this.save(file!!)
    }

    /**
     * 将配置保存到给定文件，并更新此配置中存储的文件。
     *
     * @param file
     */
    fun save(file: File) {
        if (file == null) {
            throw NullPointerException("file is marked non-null but is null")
        }
        if (this.saving) return
        try {
            if (this.loading) {
                this.shouldSave = true
                return
            }
            this.onPreSave()
            if (this.canSaveFile()) {
                try {
                    this.saving = true
                    this.onSave()
                } catch (ex: EventHandledException) {
                } finally {
                    // Ignore, indicated that we exited polymorphism inheritance prematurely by intention
                    this.saving = false
                }
                val parent: File? = file.getCanonicalFile().getParentFile()
                if (parent != null) parent.mkdirs()
                val data: String? = this.saveToString()
                if (data != null) try {
                    OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
                        writer.write(data)
                    }
                } catch (ex: Exception) {
                    Remain.sneaky(ex)
                }
                // Update file
                this.file = file
            }
        } catch (ex: Exception) {
            Remain.sneaky(ex)
        }
    }

    /**
     * 若加载后总是应保存文件则返回 true。
     *
     * @return
     */
    protected open fun alwaysSaveOnLoad(): Boolean {
        return false
    }

    /**
     * 在 [canSaveFile] 之前自动调用
     */
    protected open fun onPreSave() {
    }

    /**
     * 保存配置时自动调用，你可以在此调用 "set(path, value)" 方法
     * 来保存类字段。如果 [saveToMap] 不为 null，我们会自动保存其中的内容。
     *
     * 在 [canSaveFile] 之后调用
     */
    protected open fun onSave() {
        val map: SerializedMap? = this.saveToMap()
        val legacy: SerializedMap? = this.serialize()
        if (legacy != null) map!!.put(legacy)
        if (map != null) for (entry in map.entrySet()) this.set(entry.getKey()!!, entry.getValue())
    }

    /**
     * 返回调用 [save] 时文件是否可以保存
     *
     * @return
     */
    protected open fun canSaveFile(): Boolean {
        return true
    }

    /**
     * false（默认）= 未设置文件却尝试调用 save() 时会抛出异常
     * true = 在上述情况下安静地失败
     *
     * @return
     */
    protected open fun skipSaveIfNoFile(): Boolean {
        return false
    }

    /**
     * 由具体配置实现，用于生成要保存的文件内容。
     *
     * @return
     */
    
    abstract fun saveToString(): String?

    /**
     * 重写以实现自定义保存机制，会在 onSave() 中自动使用；
     * 你可以在此只返回真正想保存的数据。
     *
     * 默认返回 null！
     *
     * @return
     */
    open fun saveToMap(): SerializedMap? {
        return null
    }

    /**
     * @see .saveToMap
     * @return
     */
    @Deprecated(
        """已重命名，请改为重写 {@link #saveToMap()}
	 
	  """
    )
    protected open fun serialize(): SerializedMap? {
        return null
    }

    /**
     * 从磁盘删除已加载的文件配置。
     */
    fun deleteFile() {
        val file: File? = this.file
        Valid.checkNotNull(file, "Cannot unregister null file before settings were loaded!")
        val actual: File = file!!
        if (actual.exists()) actual.delete()
        loadedSections.remove(actual.getAbsolutePath())
    }

    // ------------------------------------------------------------------------------------
    // Path prefix
    // ------------------------------------------------------------------------------------
    /**
     * 返回当前路径前缀。说明请参见 [setPathPrefix]。
     *
     * @return
     */
    fun getPathPrefix(): String? {
        return this.pathPrefix
    }

    /**
     * 设置给定的路径前缀，设为 null 可移除。
     *
     * 路径前缀是一种便捷手段，可避免重复的
     * 节调用，例如：
     *
     * get("Player.Name")
     * get("Player.Health")
     *
     * 你可以将路径前缀设为 "Player"，然后直接调用 get("Name") 和 get("Health")，
     * 我们会自动在每次路径调用前加上 "Player."。
     *
     * @param pathPrefix
     */
    fun setPathPrefix(pathPrefix: String?) {
        if (pathPrefix != null) {
            Valid.checkBoolean(!pathPrefix.endsWith("."), "Path prefix must not end with a dot: " + pathPrefix)
            Valid.checkBoolean(!pathPrefix.endsWith(".yml"), "Path prefix must not end with .yml!")
        }
        this.pathPrefix = if (pathPrefix != null && !pathPrefix.isEmpty()) pathPrefix else null
    }

    /*
	 * Helper method to add path prefix
	 */
    private fun buildPathPrefix(path: String): String {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        val prefixed: String =
            if (this.pathPrefix != null) this.pathPrefix.toString() + (if (!path.isEmpty()) "." + path else "") else path
        val newPath: String = if (prefixed.endsWith(".")) prefixed.substring(0, prefixed.length - 1) else prefixed
        // Check for a case where there is multiple dots at the end... #somePeople
        Valid.checkBoolean(
            !newPath.endsWith("."),
            "Path \'" + path + "\' must not end with \'.\' after path prefix \'" + this.pathPrefix + "\': " + newPath
        )
        return newPath
    }

    // ------------------------------------------------------------------------------------
    // Final getters
    // ------------------------------------------------------------------------------------
    /**
     * 返回文件的注释头，可能为 null
     *
     * @return
     */
    fun getHeader(): Array<String>? {
        return this.header
    }

    /**
     * 设置文件的注释头，设为 null 可移除。
     * 仅在未设置默认值，或对支持的配置禁用了注释保存时有效
     *
     * @param values
     */
    fun setHeader(vararg values: String) {
        if (values == null) this.header = null
        else {
            val mainCommandLabel: String = Common.getOrEmpty(SimpleSettings.MAIN_COMMAND_ALIASES.first()) ?: ""
            val header: MutableList<String> = ArrayList()
            for (i in values.indices) {
                val line: String = Common.getOrEmpty(values[i]) ?: ""
                for (subline in line.replace("{plugin}", SimplePlugin.getNamed()).replace("{label}", mainCommandLabel)
                    .split("\n")) header.add(subline)
            }
            this.header = Common.toArray(header)
        }
    }

    /**
     * 移除整个配置节中的所有键
     */
    fun clear() {
        this.section.clear()
    }

    /**
     * 返回文件名（如果有），不含扩展名
     *
     * @return
     */
    fun getName(): String? {
        val fileName: String = this.getFileName()
        if (fileName != null) {
            val lastDot: Int = fileName.lastIndexOf(".")
            if (lastDot != -1) return fileName.substring(0, lastDot)
        }
        return null
    }

    /**
     * 返回文件名（如果已设置）
     *
     * @return
     */
    fun getFileName(): String {
        val file: File? = this.file
        return if (file == null) "no file" else file.getName()
    }

    /**
     * 返回此配置中是否设置了任何键
     *
     * @return
     */
    fun isEmpty(): Boolean {
        return this.section.isEmpty()
    }

    // ------------------------------------------------------------------------------------
    // Classes
    // ------------------------------------------------------------------------------------
    /**
     * 特定于语言的辅助类，用于处理计数等场景中的不同词格：
     *
     * "Please wait 1 second before your next message."
     *
     * 在斯洛伐克语等屈折变化丰富的语言中，词格会变化三次：
     * 0 或 5+ 秒 = 5 sekúnd
     * 1 = 1 sekundu
     * 2-4 = 2 sekundy
     *
     * 此辅助类用于自动判断并获取正确的词格。我们
     * 将这三个值保存在同一行中，以逗号分隔。
     */
    class AccusativeHelper internal constructor(raw: String) {
        private val accusativeSingural: String // 1 second (Slovak case - sekundu)
        private val accusativePlural: String // 2-4 seconds (Slovak case - sekundy, not in English)
        private val genitivePlural: String // 0 or 5+ seconds (Slovak case - sekund)

        init {
            val values: Array<String> = raw.split(", ").toTypedArray()
            if (values.size == 2) {
                this.accusativeSingural = values[0]
                this.accusativePlural = values[1]
                this.genitivePlural = this.accusativePlural
            } else {
                if (values.size != 3) throw FoException("Malformed type, use format: \'second, seconds\' OR \'sekundu, sekundy, sekund\' (if your language has it)")
                this.accusativeSingural = values[0]
                this.accusativePlural = values[1]
                this.genitivePlural = values[2]
            }
        }

        fun getPlural(): String {
            return this.genitivePlural
        }

        fun formatWithCount(count: Long): String {
            return count.toString() + " " + this.formatWithoutCount(count)
        }

        fun formatWithoutCount(count: Long): String {
            if (count == 1L) return this.accusativeSingural
            if (count > 1 && count < 5) return this.accusativePlural
            return this.genitivePlural
        }

        companion object {
            @JvmStatic
            fun of(singular: String, plural: String): AccusativeHelper {
                return AccusativeHelper(singular.toString() + ", " + plural)
            }
        }
    }


    /**
     * 自动向玩家发送标题和副标题的辅助类。
     */
    class TitleHelper internal constructor(title: String?, subtitle: String?) {
        private val title: String
        private val subtitle: String

        init {
            this.title = Common.colorize(title ?: "")
            this.subtitle = Common.colorize(subtitle ?: "")
        }

        fun playLong(player: Player) {
            this.playLong(player, null)
        }

        fun playLong(player: Player, replacer: Function<String, String>?) {
            this.play(player, 5, 4 * 20, 15, replacer)
        }

        fun playShort(player: Player) {
            this.playShort(player, null)
        }

        fun playShort(player: Player, replacer: Function<String, String>?) {
            this.play(player, 3, 2 * 20, 5, replacer)
        }

        fun play(player: Player, fadeIn: Int, stay: Int, fadeOut: Int) {
            this.play(player, fadeIn, stay, fadeOut, null)
        }

        fun play(
            player: Player,
            fadeIn: Int,
            stay: Int,
            fadeOut: Int,
            replacer: Function<String, String>?
        ) {
            Remain.sendTitle(
                player,
                fadeIn,
                stay,
                fadeOut,
                if (replacer != null) replacer.apply(this.title) else this.title,
                if (replacer != null) replacer.apply(this.subtitle) else this.subtitle
            )
        }
    }


    /**
     * 用于存储位置点列表的辅助类，可一键移除/添加位置点，
     * 并自动保存你的配置。
     */
    class LocationList internal constructor(
        private val settings: FileConfig,
        points: MutableList<Location>
    ) : Iterable<Location> {
        private val points: MutableList<Location>

        constructor(settings: FileConfig) : this(settings, ArrayList())

        init {
            this.points = points
        }

        fun toggle(location: Location): Boolean {
            for (point in this.points) if (Valid.locationEquals(point, location)) {
                this.points.remove(point)
                this.settings.save()
                return false
            }
            this.points.add(location)
            this.settings.save()
            return true
        }

        fun add(location: Location) {
            Valid.checkBoolean(!this.hasLocation(location), "Location at " + location + " already exists!")
            this.points.add(location)
            this.settings.save()
        }

        fun remove(location: Location) {
            val point: Location? = this.find(location)
            Valid.checkNotNull(point, "Location at " + location + " does not exist!")
            this.points.remove(point!!)
            this.settings.save()
        }

        fun hasLocation(location: Location): Boolean {
            return this.find(location) != null
        }

        fun find(location: Location): Location? {
            for (entrance in this.points) if (Valid.locationEquals(entrance, location)) return entrance
            return null
        }

        fun getLocations(): MutableList<Location> {
            return Collections.unmodifiableList(this.points)
        }

        override fun iterator(): Iterator<Location> {
            return this.points.iterator()
        }

        fun size(): Int {
            return this.points.size
        }
    }

    protected fun setFile(file: File) {
        this.file = file
    }

    /**
     * 调用 [load] 时，即使文件之前已加载过，是否也总是重新加载？
     *
     * 默认为 true
     */
    protected fun setAlwaysLoad(alwaysLoad: Boolean) {
        this.alwaysLoad = alwaysLoad
    }

    companion object {
        /**
         * 用于同步加载/保存，并强制使用同一文件的多个实例
         * 使用相同的内容进行设置/保存。
         */
        private val loadedSections: MutableMap<String, ConfigSection> = HashMap()

        /**
         * 表示 "null"，在加载没有内部来源路径的配置时
         * 可作为便捷的简写使用。
         */
        @JvmField
        val NO_DEFAULT: String? = null

        // ------------------------------------------------------------------------------------
        // Static
        // ------------------------------------------------------------------------------------
        // internal use only
        @Deprecated("Deprecated in Java")
        @JvmStatic
        fun clearLoadedSections() {
            loadedSections.clear()
        }
    }
}
