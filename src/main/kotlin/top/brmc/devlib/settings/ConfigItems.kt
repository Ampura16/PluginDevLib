package top.brmc.devlib.settings

import java.io.File
import java.lang.reflect.Constructor
import java.lang.reflect.Modifier
import java.util.ArrayList
import java.util.Collections
import java.util.function.Function
import java.util.function.Supplier
import org.bukkit.configuration.file.YamlConfiguration
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictMap

/**
 * 可以存放已加载 [YamlConfig] 文件的特殊类
 *
 * 它不会替你调用 [YamlConfig.loadConfiguration]，
 * 你必须像平常一样自己调用！
 *
 * @param T
 */
class ConfigItems<T : YamlConfig> private constructor(
    type: String,
    folder: String,
    prototypeCreator: Function<String, Class<T>>,
    singleFile: Boolean
) {
    /**
     * 所有已加载条目的列表
     */
    private val loadedItemsMap: StrictMap<String, T> = StrictMap()

    /**
     * 此类存放的条目类型，例如 "variable"、"format" 或 "arena class"
     */
    private val type: String

    /**
     * 存放条目的文件夹名称，JAR 文件中和插件文件夹中
     * 必须一致，例如 JAR 文件中的
     * "classes/" 与插件文件夹中的 "classes/"
     */
    private val folder: String

    /**
     * 如何根据文件实例化单个类？
     *
     * 此功能仅供高级用法。默认情况下每个配置条目都是同一个类，
     * 例如在 Boss 插件中，bosses/ 文件夹中的每个 boss 都会生成一个 Boss 类。
     *
     * 适用场景示例：如果你有一个小游戏插件，想把不同的小游戏
     * （例如 MobArena 和 BedWars）都存放在 games/ 文件夹中，
     * 那么你可以在函数中以配置形式打开所提供的文件名，读取每个竞技场文件中的 "Type" 键，
     * 并根据该键返回对应的竞技场类。
     */
    private val prototypeCreator: Function<String, Class<T>>

    /**
     * 是否所有条目都存放在同一个文件中？
     */
    private val singleFile: Boolean

    /**
     * 创建一个新的配置条目实例
     *
     * @param type
     * @param folder
     * @param prototypeCreator
     * @param singleFile
     */
    init {
        this.type = type
        this.folder = folder
        this.prototypeCreator = prototypeCreator
        this.singleFile = singleFile
    }

    /**
     * 加载所有条目类：为它们创建新实例，并将其文件夹从 JAR 复制到磁盘
     *
     * @param loader 用于高级加载机制，大多数人不会用到
     */
    /**
     * 加载所有条目类：为它们创建新实例，并将其文件夹从 JAR 复制到磁盘
     */
    @JvmOverloads
    fun loadItems(loader: Function<File, T>? = null) {
        // Clear old items
        this.loadedItemsMap.clear()
        if (this.singleFile) {
            val file: File = FileUtil.extract(this.folder)
            val config: YamlConfiguration = YamlConfiguration.loadConfiguration(file)
            if (config.isSet(this.type)) for (name in config.getConfigurationSection(this.type)!!
                .getKeys(false)) this.loadOrCreateItem(name)
        } else {
            // Try copy items from our JAR
            if (!FileUtil.getFile(this.folder).exists()) FileUtil.extractFolderFromJar(
                this.folder.toString() + "/",
                this.folder
            )
            // Load items on our disk
            val files: Array<File> = FileUtil.getFiles(this.folder, "yml")
            for (file in files) if (loader != null) loader.apply(file)
            else {
                val name: String = FileUtil.getFileName(file)
                this.loadOrCreateItem(name)
            }
        }
    }

    /**
     * 根据给定名称创建（新建实例）该类，
     * 该类必须有一个接收 String（名称）参数或无参数的私有构造器
     *
     * @param name
     * @return
     */
    fun loadOrCreateItem(name: String): T {
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        return this.loadOrCreateItem(name, null)
    }

    /**
     * 根据给定名称创建（新建实例）该类，
     * 该类必须有一个接收 String（名称）参数或无参数的私有构造器
     *
     * @param name
     * @param instantiator 默认情况下我们通过调用构造器来创建条目的新实例，
     * 构造器可以是无参的，也可以只接收一个参数（名称）。如果这不能
     * 满足需求，你可以在这里提供自定义的实例化器。
     * @return
     */
    fun loadOrCreateItem(name: String, instantiator: Supplier<T>?): T {
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        Valid.checkBoolean(
            !this.isItemLoaded(name),
            "Item " + (if (this.type == null) "" else this.type.toString() + " ") + "named " + name + " already exists! Available: " + this.getItemNames()
        )
        // Create a new instance of our item
        var item: T? = null
        try {
            if (instantiator != null) item = instantiator.get()
            else {
                var constructor: Constructor<T>? = null
                var nameConstructor: Boolean = true
                val prototypeClass: Class<T> = this.prototypeCreator.apply(name)
                Valid.checkNotNull(prototypeClass)
                try {
                    constructor = prototypeClass.getDeclaredConstructor(String::class.java)
                } catch (t: Throwable) {
                    try {
                        constructor = prototypeClass.getDeclaredConstructor()
                        nameConstructor = false
                    } catch (tt: Throwable) {
                    }
                }
                // User forgot his constructor
                Valid.checkBoolean(
                    constructor != null && (Modifier.isPrivate(constructor.getModifiers()) || Modifier.isProtected(
                        constructor.getModifiers()
                    )),
                    "Your class " + prototypeClass + " must also have a private or a protected constructor taking a String or nothing! Found: " + constructor
                )
                constructor!!.setAccessible(true)
                try {
                    if (nameConstructor) item = constructor!!.newInstance(name)
                    else item = constructor!!.newInstance()
                } catch (ex: InstantiationException) {
                    Common.throwError(
                        ex,
                        "Failed to create new" + (if (this.type == null) prototypeClass.getSimpleName() else " " + this.type) + " " + name + " from " + constructor
                    )
                }
            }
            // Register
            if (item != null) this.loadedItemsMap.put(name, item)
        } catch (t: Throwable) {
            Common.throwError(t, "Failed to load" + name + (if (this.singleFile) "" else " from " + this.folder))
        }
        Valid.checkNotNull(item, "Failed to initiliaze " + name + " from " + this.folder)
        return item!!
    }

    /**
     * 按实例移除给定条目
     *
     * @param item
     */
    fun removeItem(item: T) {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        this.removeItemByName(item.getName()!!)
    }

    /**
     * 按名称移除给定条目
     *
     * @param name
     */
    fun removeItemByName(name: String) {
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        val item: T? = this.findItem(name)
        Valid.checkNotNull(
            item,
            ChatUtil.capitalize(this.type) + " " + name + " not loaded. Available: " + this.getItemNames()
        )
        if (this.singleFile) item!!.save("", null)
        else item!!.deleteFile()
        this.loadedItemsMap.remove(name)
    }

    /**
     * 检查给定名称的条目是否已加载
     *
     * @param name
     * @return
     */
    fun isItemLoaded(name: String): Boolean {
        return this.findItem(name) != null
    }

    /**
     * 按名称返回条目实例，未加载时返回 null
     *
     * @param name
     * @return
     */
    fun findItem(name: String): T? {
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        val item: T? = this.loadedItemsMap.get(name)
        // Fallback to case insensitive
        if (item == null) for (entry in this.loadedItemsMap.entrySet()) if (entry.getKey()
                .equals(name, ignoreCase = true)
        ) return entry.getValue()
        return item
    }

    /**
     * 返回所有已加载的条目
     *
     * @return
     */
    fun getItems(): MutableList<T> {
        return Collections.unmodifiableList(ArrayList(this.loadedItemsMap.values()))
    }

    /**
     * 返回所有已加载条目的名称
     *
     * @return
     */
    fun getItemNames(): MutableSet<String> {
        return this.loadedItemsMap.keySet()
    }

    companion object {
        /**
         * 从给定文件夹加载条目
         *
         * @param
         *
         * @param folder
         * @param prototypeClass
         * @return
         */
        @JvmStatic
        fun <P : YamlConfig> fromFolder(
            folder: String,
            prototypeClass: Class<P>
        ): ConfigItems<P> {
            return fromFolder(folder, { fileName -> prototypeClass })
        }

        /**
         * 从给定文件夹加载条目
         *
         * @param
         *
         * @param folder
         * @param prototypeCreator
         * @return
         */
        @JvmStatic
        fun <P : YamlConfig> fromFolder(
            folder: String,
            prototypeCreator: Function<String, Class<P>>
        ): ConfigItems<P> {
            return ConfigItems<P>(
                folder.substring(
                    0,
                    folder.length - (if (folder.endsWith("es") && !folder.contains("variable")) 2 else if (folder.endsWith(
                            "s"
                        )
                    ) 1 else 0)
                ), folder, prototypeCreator, false
            )
        }

        /**
         * 从给定的 YAML 文件路径加载条目
         *
         * @param
         *
         * @param path
         * @param file
         * @param prototypeClass
         * @return
         */
        @JvmStatic
        fun <P : YamlConfig> fromFile(
            path: String,
            file: String,
            prototypeClass: Class<P>
        ): ConfigItems<P> {
            return fromFile(path, file, { fileName -> prototypeClass })
        }

        /**
         * 从给定的 YAML 文件路径加载条目
         *
         * @param
         *
         * @param path
         * @param file
         * @param prototypeCreator
         * @return
         */
        @JvmStatic
        fun <P : YamlConfig> fromFile(
            path: String,
            file: String,
            prototypeCreator: Function<String, Class<P>>
        ): ConfigItems<P> {
            return ConfigItems<P>(path, file, prototypeCreator, true)
        }
    }
}
