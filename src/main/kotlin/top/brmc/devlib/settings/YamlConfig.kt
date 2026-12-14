package top.brmc.devlib.settings

import java.io.File
import java.util.ArrayList
import java.util.LinkedHashMap
import java.util.logging.Level
import org.bukkit.Bukkit
import org.bukkit.configuration.serialization.ConfigurationSerializable
import org.bukkit.configuration.serialization.ConfigurationSerialization
import top.brmc.devlib.FileUtil
import top.brmc.devlib.ReflectionUtil
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import org.yaml.snakeyaml.error.YAMLException
import org.yaml.snakeyaml.nodes.Node
import org.yaml.snakeyaml.nodes.Tag
import org.yaml.snakeyaml.representer.Represent
import org.yaml.snakeyaml.representer.Representer

/**
 * 核心设置类。完全兼容 Minecraft 1.7.10 至
 * 最新版本，包括注释支持（需要默认文件，参见 saveComments()），
 * 以及在请求仅存在于默认文件中的值时自动升级配置。
 */
open class YamlConfig protected constructor() : FileConfig() {
    /**
     * Yaml 实例
     */
    private val yaml: Yaml

    /**
     * 是否保存空节或 null 值（要求没有默认文件）
     */
    private var saveEmptyValues: Boolean = true

    /**
     * 创建新实例（不会加载，请使用 [load] 加载）
     */
    init {
        val dumperOptions: DumperOptions = DumperOptions()
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK)
        dumperOptions.setIndent(2)
        dumperOptions.setWidth(4096) // Do not wrap long lines
        var representer: YamlRepresenter
        try {
            representer = YamlRepresenter(dumperOptions)
        } catch (t: Throwable) {
            representer = YamlRepresenter()
        }
        representer.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK)
        // Load options only if available
        if (ReflectionUtil.isClassAvailable("org.yaml.snakeyaml.LoaderOptions")) {
            val loaderOptions: LoaderOptions = LoaderOptions()
            var yaml: Yaml
            var constructor: YamlConstructor
            try {
                constructor = YamlConstructor(loaderOptions)
            } catch (t: Throwable) {
                // 1.12
                constructor = YamlConstructor()
            }
            try {
                loaderOptions.setMaxAliasesForCollections(Integer.MAX_VALUE)
                loaderOptions.setCodePointLimit(Integer.MAX_VALUE)
            } catch (t: Throwable) {
                // Thankfully unsupported
            }
            // Thankfully unsupported
            // https://i.imgur.com/wAgKukK.png
            try {
                yaml = Yaml(constructor, representer, dumperOptions, loaderOptions)
            } catch (t: Throwable) {
                yaml = Yaml(constructor, representer, dumperOptions)
            }
            this.yaml = yaml
        } else this.yaml = Yaml(YamlConstructor(), representer, dumperOptions)
    }

    /**
     * 如果你有默认文件并希望保存其中的注释，则返回 true
     *
     * 用户编写的注释和用户填写的值都会丢失。
     *
     * 请参见 [getUncommentedSections]，将包含用户可创建映射的节写入其中，
     * 以避免丢失。
     *
     * @return
     */
    protected open fun saveComments(): Boolean {
        return true
    }

    /**
     * 参见 [saveComments]
     *
     * @return
     */
    protected open fun getUncommentedSections(): MutableList<String> {
        return ArrayList()
    }

    /**
     * （要求没有默认文件，或 saveComments() 为 false）
     * 设置保存时是否移除空列表或空节。
     * 默认为 true，即会保存空节。
     *
     * @param saveEmptyValues
     */
    fun setSaveEmptyValues(saveEmptyValues: Boolean) {
        this.saveEmptyValues = saveEmptyValues
    }

    /**
     * 若此配置包含任意键则返回 true。可覆盖以实现
     * 自定义逻辑。
     *
     * @return
     */
    fun isValid(): Boolean {
        return !this.section.map.isEmpty()
    }

    // ------------------------------------------------------------------------------------
    // File manipulation
    // ------------------------------------------------------------------------------------
    /**
     * 尝试从 JAR 中给定的内部路径加载配置。
     * 如果插件文件夹中不存在该文件，会自动将其移过去。
     * 支持子文件夹，例如：localization/messages_en.yml
     *
     * @param internalPath
     */
    fun loadConfiguration(internalPath: String?) {
        this.loadConfiguration(internalPath, internalPath)
    }

    /**
     * 从 JAR 文件中可选的来源路径加载配置，
     * 若插件文件夹中给定路径下不存在该文件，则将其解压过去。
     *
     * @param from
     * @param to
     */
    fun loadConfiguration(from: String?, to: String?) {
        val file: File
        if (from != null) {
            val target: String = to!!
            // Copy if not exists yet
            file = FileUtil.extract(from, target)
            // Initialize file early
            this.file = file
            // Keep a loaded copy to copy default values from
            val defaultConfig: YamlConfig = YamlConfig()
            val defaultContent: String = FileUtil.getInternalFileContent(from)!!.joinToString("\n")
            defaultConfig.file = file
            defaultConfig.loadFromString(defaultContent)
            this.defaults = defaultConfig.section
            this.defaultsPath = from
        } else {
            val target: String = to!!
            file = FileUtil.getFile(target)
            if (!file.exists()) {
                FileUtil.createIfNotExists(target)
                if (this.getHeader() != null) this.shouldSave = true
            }
        }
        this.load(file)
    }

    /**
     * 从内部路径加载配置，但不调用 onLoad()、
     * 不设置默认值，也不解压文件。
     *
     * @param internalPath
     */
    fun loadInternal(internalPath: String) {
        val content: String = FileUtil.getInternalFileContent(internalPath)!!.joinToString("\n")
        this.loadFromString(content)
    }

    /*
	 * Dumps all values in this config into a saveable format
	 */
    
    override fun saveToString(): String? {
        // Do not use comments
        if (this.defaults == null || !this.saveComments()) {
            var header: String = ""
            val configuredHeader: Array<String>? = this.getHeader()
            if (configuredHeader != null) {
                for (line in configuredHeader) header += "# " + line + "\n"
                header += "\n"
            }
            val values: MutableMap<String, Any> = this.section.getValues(false)
            if (!this.saveEmptyValues) removeEmptyValues(values)
            var dump: String = this.yaml.dump(values)
            // Blank config
            if (dump.equals("{}\n")) dump = ""
            return header + dump
        }
        // Special case, write using comments engine
        YamlComments.writeComments(this.defaultsPath!!, this.file!!, this.getUncommentedSections())
        return null
    }

    /*
	 * Loads configuration from the given string contents
	 */
    override fun loadFromString(contents: String) {
        if (contents == null) {
            throw NullPointerException("contents is marked non-null but is null")
        }
        val input: MutableMap<*, *>
        try {
            input = this.yaml.load(contents) as MutableMap<*, *>
        } catch (ex: YAMLException) {
            throw ex
        } catch (e: ClassCastException) {
            throw IllegalArgumentException("Top level is not a Map.")
        }
        val header: String = this.parseHeader(contents)
        if (header.trim().length > 0) this.setHeader(header)
        this.section.map.clear()
        if (input != null) this.convertMapsToSections(input, this.section)
    }

    /*
	 * Converts the given maps to sections
	 */
    private fun convertMapsToSections(input: MutableMap<*, *>, section: ConfigSection) {
        if (input == null) {
            throw NullPointerException("input is marked non-null but is null")
        }
        if (section == null) {
            throw NullPointerException("section is marked non-null but is null")
        }
        for (entry in input.entries) {
            val key: String = entry.key.toString()
            val value: Any? = entry.value
            if (value is Map<*, *>) this.convertMapsToSections(value as MutableMap<*, *>, section.createSection(key))
            else section.store(key, value)
        }
    }

    /*
	 * Converts the given input to header
	 */
    
    private fun parseHeader(input: String): String {
        if (input == null) {
            throw NullPointerException("input is marked non-null but is null")
        }
        val commentPrefix: String = "# "
        val lines: Array<String> = input.split("\r?\n".toRegex()).toTypedArray()
        val result: StringBuilder = StringBuilder()
        var readingHeader: Boolean = true
        var foundHeader: Boolean = false
        var i: Int = 0
        while (i < lines.size && readingHeader) {
            val line: String = lines[i].trim()
            if (line.startsWith(commentPrefix) || line.equals("#")) {
                if (i > 0) result.append("\n")
                if (line.length > commentPrefix.length) result.append(line.substring(commentPrefix.length))
                foundHeader = true
            } else if (foundHeader && line.length === 0) result.append("\n")
            else if (foundHeader) readingHeader = false
            i++
        }
        val string: String = result.toString()
        return if (string.trim().isEmpty()) "" else string.toString() + "\n"
    }

    override fun hashCode(): Int {
        return this.getFileName().hashCode()
    }

    override fun equals(other: Any?): Boolean {
        return other is YamlConfig && (other as YamlConfig).getFileName()
            .equals(this.getFileName())
    }

    // -----------------------------------------------------------------------------------------------------
    // Classes
    // -----------------------------------------------------------------------------------------------------
    /**
     * 辅助类，归功于原 Bukkit/Spigot 团队，由 brmc 增强
     */
    private class YamlConstructor : SafeConstructor {
        constructor(options: LoaderOptions) : super(options) {
            this.yamlConstructors.put(
                Tag.MAP,
                ConstructCustomObject()
            )
        }

        constructor() : super() {
            this.yamlConstructors.put(
                Tag.MAP,
                ConstructCustomObject()
            )
        }


        private inner class ConstructCustomObject : ConstructYamlMap() {
            override fun construct(node: Node): Any? {
                if (node == null) {
                    throw NullPointerException("node is marked non-null but is null")
                }
                if (node.isTwoStepsConstruction()) throw YAMLException("Unexpected referential mapping structure. Node: " + node)
                val raw: MutableMap<*, *> = super.construct(node) as MutableMap<*, *>
                if (raw.containsKey(ConfigurationSerialization.SERIALIZED_TYPE_KEY)) {
                    val typed: MutableMap<String, Any> = LinkedHashMap(raw.size)
                    for (entry in raw.entries) typed.put(entry.key.toString(), entry.value!!)
                    try {
                        return ConfigurationSerialization.deserializeObject(typed)
                    } catch (ex: IllegalArgumentException) {
                        throw YAMLException("Could not deserialize object", ex)
                    }
                }
                return raw
            }

            override fun construct2ndStep(node: Node, `object`: Any) {
                if (node == null) {
                    throw NullPointerException("node is marked non-null but is null")
                }
                if (`object` == null) {
                    throw NullPointerException("object is marked non-null but is null")
                }
                throw YAMLException("Unexpected referential mapping structure. Node: " + node)
            }
        }
    }


    /**
     * 辅助类，归功于原 Bukkit/Spigot 团队，由 brmc 增强
     */
    private class YamlRepresenter : Representer {
        constructor(options: DumperOptions) : super(options) {
            this.multiRepresenters.put(
                ConfigurationSerializable::class.java,
                RepresentConfigurationSerializable()
            )
            this.multiRepresenters.put(
                ConfigSection::class.java,
                RepresentConfigurationSection()
            )
            this.multiRepresenters.remove(Enum::class.java)
        }

        constructor() : super() {
            this.multiRepresenters.put(
                ConfigurationSerializable::class.java,
                RepresentConfigurationSerializable()
            )
            this.multiRepresenters.put(
                ConfigSection::class.java,
                RepresentConfigurationSection()
            )
            this.multiRepresenters.remove(Enum::class.java)
        }


        private inner class RepresentConfigurationSection : Represent {
            
            override fun representData(data: Any): Node {
                if (data == null) {
                    throw NullPointerException("data is marked non-null but is null")
                }
                return this@YamlRepresenter.representMapping(
                    Tag.MAP,
                    (data as ConfigSection).getValues(false),
                    DumperOptions.FlowStyle.AUTO
                )
            }
        }


        private inner class RepresentConfigurationSerializable : Represent {
            
            override fun representData(data: Any): Node {
                if (data == null) {
                    throw NullPointerException("data is marked non-null but is null")
                }
                val serializable: ConfigurationSerializable = data as ConfigurationSerializable
                val values: MutableMap<String, Any> = LinkedHashMap()
                values.put(
                    ConfigurationSerialization.SERIALIZED_TYPE_KEY,
                    ConfigurationSerialization.getAlias(serializable.javaClass)
                )
                values.putAll(serializable.serialize())
                return this@YamlRepresenter.representMapping(Tag.MAP, values, DumperOptions.FlowStyle.AUTO)
            }
        }
    }

    companion object {
        /*
	 * Attempts to remove empty maps, lists or arrays from the given map
	 */
        private fun removeEmptyValues(map: MutableMap<String, Any>) {
            val it: MutableIterator<MutableMap.MutableEntry<String, Any>> = map.entries.iterator()
            while (it.hasNext()) {
                val entry: MutableMap.MutableEntry<String, Any> = it.next()
                val value: Any = entry.value
                if (value is ConfigSection) {
                    val childMap: MutableMap<String, Any> = (value as ConfigSection).map
                    removeEmptyValues(childMap)
                    if (childMap.isEmpty()) it.remove()
                }
                if (value == null || value is Iterable<*> && !(value as Iterable<*>).iterator()
                        .hasNext() || value.javaClass
                        .isArray() && (value as Array<Any>).size == 0 || value is MutableMap<*, *> && (value as MutableMap<*, *>).isEmpty()
                ) {
                    it.remove()
                    continue
                }
            }
        }

        // -----------------------------------------------------------------------------------------------------
        // Static
        // -----------------------------------------------------------------------------------------------------
        /**
         * 从 JAR 内部路径加载配置，必要时将其解压。
         *
         * @param path
         * @return
         */
        
        @JvmStatic
        fun fromInternalPath(path: String): YamlConfig {
            if (path == null) {
                throw NullPointerException("path is marked non-null but is null")
            }
            val config: YamlConfig = YamlConfig()
            try {
                config.loadConfiguration(path)
            } catch (ex: Exception) {
                Bukkit.getLogger().log(Level.SEVERE, "Cannot load " + path, ex)
            }
            return config
        }

        /**
         * 从 JAR 内部路径加载配置，不设置文件、
         * 不解压，也不使用默认值。
         *
         * @param path
         * @return
         */
        
        @JvmStatic
        fun fromInternalPathFast(path: String): YamlConfig {
            if (path == null) {
                throw NullPointerException("path is marked non-null but is null")
            }
            val config: YamlConfig = YamlConfig()
            try {
                config.loadInternal(path)
            } catch (ex: Exception) {
                Bukkit.getLogger().log(Level.SEVERE, "Cannot load " + path, ex)
            }
            return config
        }

        /**
         * 从插件文件夹中的文件加载配置。
         *
         * @param file
         * @return
         */
        
        @JvmStatic
        fun fromFile(file: File): YamlConfig {
            if (file == null) {
                throw NullPointerException("file is marked non-null but is null")
            }
            val config: YamlConfig = YamlConfig()
            try {
                config.load(file)
            } catch (ex: Exception) {
                Bukkit.getLogger().log(Level.SEVERE, "Cannot load " + file, ex)
            }
            return config
        }

        /**
         * 从插件文件夹中的文件加载配置。
         *
         * @param file
         * @return
         */
        
        @JvmStatic
        fun fromFileFast(file: File): YamlConfig {
            if (file == null) {
                throw NullPointerException("file is marked non-null but is null")
            }
            val config: YamlConfig = YamlConfig()
            try {
                val content: MutableList<String> = FileUtil.readLines(file)
            config.loadFromString(content.joinToString("\n"))
            } catch (ex: Exception) {
                Bukkit.getLogger().log(Level.SEVERE, "Cannot load " + file, ex)
            }
            return config
        }
    }
}
