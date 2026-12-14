package top.brmc.devlib.settings

import java.util.LinkedHashMap
import java.util.LinkedHashSet
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap

/**
 * 表示配置节所持有的内部数据映射。
 * 功劳归于最初的 Bukkit/Spigot 团队，由 brmc 增强。
 */
class ConfigSection {
    /**
     * 存放此配置节键和值的数据映射。
     * 值也可以是另一个配置节。
     */
    val map: MutableMap<String, Any> = LinkedHashMap()

    /**
     * 此配置的根
     */
    private val root: ConfigSection

    /**
     * 此配置的父级（如果有）。
     */
    private val parent: ConfigSection?

    /**
     * 此配置的当前路径。
     */
    private val path: String

    /**
     * 此配置的完整路径。
     */
    private val fullPath: String

    internal constructor() {
        this.path = ""
        this.fullPath = ""
        this.parent = null
        this.root = this
    }

    internal constructor(parent: ConfigSection, path: String) {
        if (parent == null) {
            throw NullPointerException("parent is marked non-null but is null")
        }
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        this.path = path
        this.parent = parent
        this.root = parent.root
        this.fullPath = createPath(parent, path)
    }

    // ------------------------------------------------------------------------------------
    // Getting values
    // ------------------------------------------------------------------------------------
    /**
     * 获取包含此配置节中所有键的集合。
     *
     * 如果 deep 为 true，则会包含所有子配置节（及其子级等）中的全部键，
     * 并以可直接使用的有效路径表示法给出。
     *
     * 如果 deep 为 false，则只包含直接子级的键，不包含子级自身的子级。
     *
     * @param deep
     * @return
     */
    
    fun getKeys(deep: Boolean): MutableSet<String> {
        val result: MutableSet<String> = LinkedHashSet()
        this.mapChildrenKeys(result, this, deep)
        return result
    }

    /**
     * 获取包含此配置节所有键及其值的 Map。
     *
     * 如果 deep 为 true，则会包含所有子配置节（及其子级等）中的全部键和值，
     * 这些键以可直接使用的有效路径表示法给出。
     *
     * 如果 deep 为 false，则只包含直接子级的键和值，不包含子级自身的子级。
     *
     * @param deep
     * @return
     */
    
    fun getValues(deep: Boolean): MutableMap<String, Any> {
        val result: MutableMap<String, Any> = LinkedHashMap()
        this.mapChildrenValues(result, this, deep)
        return result
    }

    /**
     * 清除此配置节中的所有键
     */
    fun clear() {
        this.map.clear()
    }

    /**
     * 若给定路径包含有效值则返回 true
     *
     * @param path
     * @return
     */
    fun isStored(path: String): Boolean {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        if (this.root == null) return false
        return this.retrieve(path) != null
    }

    /**
     * 用新值覆盖给定路径；将值设为 null 表示移除
     *
     * @param path
     * @param value
     */
    fun store(path: String, value: Any?) {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        require(!path.isEmpty()) { "Cannot set to an empty path" }
        checkNotNull(this.root) { "Cannot use section without a root" }
        var leadingIndex: Int = -1
        var trailingIndex: Int
        var section: ConfigSection = this
        while ((path.indexOf('.', (leadingIndex + 1).also { trailingIndex = it }).also { leadingIndex = it }) != -1) {
            val node: String = path.substring(trailingIndex, leadingIndex)
            val subSection: ConfigSection? = section.retrieveConfigurationSection(node)
            if (subSection == null) {
                if (value == null)  // no need to create missing sub-sections if we want to remove the value:
                    return
                section = section.createSection(node)
            } else section = subSection
        }
        val key: String = path.substring(trailingIndex)
        if (section === this) {
            if (value == null) this.map.remove(key)
            else this.map.put(key, value)
        } else section.store(key, value)
    }

    /**
     * 获取给定路径上的键（未设置时为 null）
     *
     * @param path
     * @return
     */
    fun retrieve(path: String): Any? {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        if (path.length === 0) return this
        checkNotNull(this.root) { "Cannot access section without a root" }
        var leadingIndex: Int = -1
        var trailingIndex: Int
        var section: ConfigSection = this
        while ((path.indexOf('.', (leadingIndex + 1).also { trailingIndex = it }).also { leadingIndex = it }) != -1) {
            val currentPath: String = path.substring(trailingIndex, leadingIndex)
            if (section.retrieve(currentPath) == null) return null
            section = section.retrieveConfigurationSection(currentPath) ?: return null
        }
        val key: String = path.substring(trailingIndex)
        if (section === this) return this.map.get(key)
        return section.retrieve(key)
    }

    /**
     * 返回给定路径上的配置节，未设置时返回 null
     *
     * @param path
     * @return
     */
    fun retrieveConfigurationSection(path: String): ConfigSection? {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        val `val`: Any? = this.retrieve(path)
        if (`val` != null) return if (`val` is ConfigSection) `val` as ConfigSection else null
        return if (`val` is ConfigSection) this.createSection(path) else null
    }

    /*
	 * Helper to create a new config section at the given path
	 */
    
    fun createSection(path: String): ConfigSection {
        if (path == null) {
            throw NullPointerException("path is marked non-null but is null")
        }
        require(!path.isEmpty()) { "Cannot create section at empty path" }
        checkNotNull(this.root) { "Cannot create section without a root" }
        var leadingIndex: Int = -1
        var trailingIndex: Int
        var section: ConfigSection = this
        while ((path.indexOf('.', (leadingIndex + 1).also { trailingIndex = it }).also { leadingIndex = it }) != -1) {
            val node: String = path.substring(trailingIndex, leadingIndex)
            val subSection: ConfigSection? = section.retrieveConfigurationSection(node)
            if (subSection == null) section = section.createSection(node)
            else section = subSection
        }
        val key: String = path.substring(trailingIndex)
        if (section === this) {
            val result: ConfigSection = ConfigSection(this, key)
            this.map.put(key, result)
            return result
        }
        return section.createSection(key)
    }

    /*
	 * Helper to map children keys to the given output
	 */
    private fun mapChildrenKeys(
        output: MutableSet<String>,
        section: ConfigSection,
        deep: Boolean
    ) {
        if (output == null) {
            throw NullPointerException("output is marked non-null but is null")
        }
        if (section == null) {
            throw NullPointerException("section is marked non-null but is null")
        }
        if (section is ConfigSection) {
            val sec: ConfigSection = section
            for (entry in sec.map.entries) {
                output.add(createPath(section, entry.key, this))
                if ((deep) && (entry.value is ConfigSection)) {
                    val subsection: ConfigSection =
                        entry.value as ConfigSection
                    this.mapChildrenKeys(output, subsection, deep)
                }
            }
        } else {
            val keys: MutableSet<String> = section.getKeys(deep)
            for (key in keys) output.add(
                createPath(
                    section,
                    key,
                    this
                )
            )
        }
    }

    /*
	 * Helper to map children keys to the given output
	 */
    private fun mapChildrenValues(
        output: MutableMap<String, Any>,
        section: ConfigSection,
        deep: Boolean
    ) {
        if (output == null) {
            throw NullPointerException("output is marked non-null but is null")
        }
        if (section == null) {
            throw NullPointerException("section is marked non-null but is null")
        }
        if (section is ConfigSection) {
            val sec: ConfigSection = section
            for (entry in sec.map.entries) {
                val childPath: String =
                    createPath(section, entry.key, this)
                output.remove(childPath)
                output.put(childPath, entry.value)
                if (entry.value is ConfigSection) if (deep) this.mapChildrenValues(
                    output,
                    entry.value as ConfigSection,
                    deep
                )
            }
        } else {
            val values: MutableMap<String, Any> = section.getValues(deep)
            for (entry in values.entries) output.put(
                createPath(
                    section,
                    entry.key,
                    this
                ), entry.value
            )
        }
    }

    // ------------------------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------------------------
    /**
     * 将此配置节中的所有值转换为可保存的映射
     *
     * @return
     */
    fun serialize(): SerializedMap {
        return SerializedMap.of(this.getValues(true))
    }

    /**
     * 若此配置节中没有任何键则返回 true
     *
     * @return
     */
    fun isEmpty(): Boolean {
        return Valid.isNullOrEmptyValues(this.map)
    }

    override fun toString(): String {
        val root: ConfigSection = this.root
        return StringBuilder().append(this.javaClass.getSimpleName()).append("[path=\'").append(this.fullPath)
            .append("\', root=\'").append(if (root == null) null else root.javaClass.getSimpleName())
            .append("\', keys=" + this.map + "]").toString()
    }

    companion object {
        /*
	 * Helper to create a new config section
	 */
        
        private fun createPath(section: ConfigSection, key: String): String {
            if (section == null) {
                throw NullPointerException("section is marked non-null but is null")
            }
            return createPath(
                section,
                key,
                section.root
            )
        }

        /*
	 * Helper to create a new config section
	 */
        
        private fun createPath(
            section: ConfigSection,
            key: String,
            relativeTo: ConfigSection
        ): String {
            if (section == null) {
                throw NullPointerException("section is marked non-null but is null")
            }
            val root: ConfigSection = section.root
            checkNotNull(root) { "Cannot create path without a root" }
            val builder: StringBuilder = StringBuilder()
            if (section != null) run {
                var parent: ConfigSection? = section
                while ((parent != null) && (parent !== relativeTo)) {
                    if (builder.length > 0) builder.insert(0, '.')
                    builder.insert(0, parent.path)
                    parent = parent.parent
                }
            }
            if ((key != null) && (key.length > 0)) {
                if (builder.length > 0) builder.append('.')
                builder.append(key)
            }
            return builder.toString()
        }
    }
}
