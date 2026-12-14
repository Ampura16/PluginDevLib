package top.brmc.devlib.plugin

import java.io.File
import java.lang.reflect.Method
import java.net.URL
import java.net.URLClassLoader
import java.net.URLConnection
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.bukkit.Bukkit
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid

/**
 * 表示一个可加载的独立库。你还可以设置
 * 该库可运行的最低和最高 MC 版本，
 * 以及用于限制加载的 Java 版本。
 */
class Library private constructor(groupId: String, artifactId: String, version: String, repositoryPath: String) {
    /**
     * 符合 Maven 规范的 groupID，例如 "top.brmc.devlib"
     */
    private val groupId: String

    /**
     * 符合 Maven 规范的 artifactID，例如 "PluginDevLib"
     */
    private val artifactId: String

    /**
     * 库的版本，例如 "1.0.0"
     */
    private val version: String

    /**
     * 下载库 JAR 的 jar 路径。
     */
    private val jarPath: String

    /**
     * 该库所需的最低 Minecraft 版本。
     */
    private var minimumMinecraftVersion: MinecraftVersion.V? = null

    /**
     * 该库可加载的最高 Minecraft 版本。
     */
    private var maximumMinecraftVersion: MinecraftVersion.V? = null

    /**
     * 该库可加载的最低 Java 版本。
     */
    private var minimumJavaVersion: Int? = null

    /**
     * 该库可加载的最高 Java 版本。
     */
    private var maximumJavaVersion: Int? = null

    /**
     * 从你自己的仓库下载 JAR 时可选设置的 User-Agent。
     */
    private var userAgent: String? = null

    /*
	 * Create a new library
	 */
    init {
        this.groupId = groupId
        this.artifactId = artifactId
        this.version = version
        this.jarPath = repositoryPath
    }

    /**
     * 加载此库。加载成功返回 true，
     * 不满足最低/最高 Java 或 Minecraft 版本时返回 false
     *
     * @return
     */
    fun load(): Boolean {
        Valid.checkBoolean(
            JAVA_VERSION <= 8,
            "Library feature requires Java 8 and does not work on Java " + JAVA_VERSION
        )
        val minJavaVersion: Int? = this.minimumJavaVersion
        if (minJavaVersion != null && JAVA_VERSION < minJavaVersion) return false
        val maxJavaVersion: Int? = this.maximumJavaVersion
        if (maxJavaVersion != null && JAVA_VERSION > maxJavaVersion) return false
        val minMinecraftVersion: MinecraftVersion.V? = this.minimumMinecraftVersion
        if (minMinecraftVersion != null && MinecraftVersion.olderThan(minMinecraftVersion)) return false
        val maxMinecraftVersion: MinecraftVersion.V? = this.maximumMinecraftVersion
        if (maxMinecraftVersion != null && MinecraftVersion.newerThan(maxMinecraftVersion)) return false
        try {
            val libraries: File = File(Bukkit.getWorldContainer(), "libraries")
            val file: File = File(
                libraries,
                this.groupId.replace(".", "/") + "/" + this.artifactId.replace(
                    ".",
                    "/"
                ) + "/" + this.version + "/" + this.artifactId + "-" + this.version + ".jar"
            )
            // Download file from repository to our disk
            if (!file.exists()) {
                file.getParentFile().mkdirs()
                Bukkit.getLogger().info("Downloading library: " + this.getName())
                val url: URL = URL(this.jarPath)
                val connection: URLConnection = url.openConnection()
                if (this.userAgent != null) connection.setRequestProperty("User-Agent", this.userAgent)
                connection.getInputStream().use { `in` ->
                    Files.copy(`in`, file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            }
            //Bukkit.getLogger().info("Loading library: " + this.getName());
            // Load the library into the plugin's class loader
            val url: URL = file.toURI().toURL()
            val classLoader: ClassLoader = SimplePlugin::class.java.getClassLoader()
            val method: Method =
                ReflectionUtil.getDeclaredMethod(URLClassLoader::class.java, "addURL", URL::class.java)
            ReflectionUtil.invoke(method, classLoader, url)
        } catch (throwable: Throwable) {
            throw RuntimeException("Unable to load library " + this.getName() + ".", throwable)
        }
        return true
    }

    /**
     * 以字符串形式返回 groupId:artifactId:version
     *
     * @return
     */
    fun getName(): String {
        return this.groupId.toString() + ":" + this.artifactId + ":" + this.version
    }

    /**
     * 参见 [getName]
     *
     * @return
     */
    override fun toString(): String {
        return this.getName()
    }

    /**
     * 该库所需的最低 Minecraft 版本。
     * @return `this`.
     */
    fun setMinimumMinecraftVersion(minimumMinecraftVersion: MinecraftVersion.V): Library {
        this.minimumMinecraftVersion = minimumMinecraftVersion
        return this
    }

    /**
     * 该库可加载的最高 Minecraft 版本。
     * @return `this`.
     */
    fun setMaximumMinecraftVersion(maximumMinecraftVersion: MinecraftVersion.V): Library {
        this.maximumMinecraftVersion = maximumMinecraftVersion
        return this
    }

    /**
     * 该库可加载的最低 Java 版本。
     * @return `this`.
     */
    fun setMinimumJavaVersion(minimumJavaVersion: Int?): Library {
        this.minimumJavaVersion = minimumJavaVersion
        return this
    }

    /**
     * 该库可加载的最高 Java 版本。
     * @return `this`.
     */
    fun setMaximumJavaVersion(maximumJavaVersion: Int?): Library {
        this.maximumJavaVersion = maximumJavaVersion
        return this
    }

    /**
     * 从你自己的仓库下载 JAR 时可选设置的 User-Agent。
     * @return `this`.
     */
    fun setUserAgent(userAgent: String): Library {
        this.userAgent = userAgent
        return this
    }

    /**
     * 符合 Maven 规范的 groupID，例如 "top.brmc.devlib"
     */
    fun getGroupId(): String {
        return this.groupId
    }

    /**
     * 符合 Maven 规范的 artifactID，例如 "PluginDevLib"
     */
    fun getArtifactId(): String {
        return this.artifactId
    }

    /**
     * 库的版本，例如 "1.0.0"
     */
    fun getVersion(): String {
        return this.version
    }

    companion object {
        /*
	 * Stored for convenience and performance purposes
	 */
        private val JAVA_VERSION: Int = SimplePlugin.getJavaVersion()
        // ------------------------------------------------------------------------------------------------------------
        // Static
        // ------------------------------------------------------------------------------------------------------------
        /**
         * 从 Maven 中央仓库创建一个新库
         *
         * 如果你喜欢的库位于 https://mvnrepository.com/repos/central，请使用此方法
         *
         * 路径语法为："groupId:artifactId:version"，例如 "org.jsoup:jsoup:1.14.3"
         *
         * @param path
         * @return
         */
        @JvmStatic
        fun fromMavenRepo(path: String): Library {
            val split: MutableList<String> = path.split("\\:").toMutableList()
            Valid.checkBoolean(
                split.size == 3,
                "Malformed library path, expected <groupId>:<name>:<version>, got: " + path
            )
            return fromMavenRepo(split[0], split[1], split[2])
        }

        /**
         * 从 Maven 中央仓库创建一个新库
         *
         * 如果你喜欢的库位于 https://mvnrepository.com/repos/central，请使用此方法
         *
         * @param groupId
         * @param artifactId
         * @param version
         * @return
         */
        @JvmStatic
        fun fromMavenRepo(groupId: String, artifactId: String, version: String): Library {
            val jarPath: String = "https://repo1.maven.org/maven2/" + groupId.replace(
                ".",
                "/"
            ) + "/" + artifactId + "/" + version + "/" + artifactId + "-" + version + ".jar"
            return Library(groupId, artifactId, version, jarPath)
        }

        /**
         * 从你自己的自定义仓库路径创建一个新库。
         *
         * 路径必须是指向 JAR 的完整在线 URL。在 [fromMavenRepo] 中
         * 我们使用 "https://repo1.maven.org/maven2/{groupId}/{artifactId}/{version}/{artifactId}-{version}.jar"，
         * 但实际上它可以是任何地址，例如 yourdomain.com/yourlibrary.jar
         *
         * @param groupId
         * @param artifactId
         * @param version
         * @param jarPath
         * @return
         */
        @JvmStatic
        fun fromPath(
            groupId: String,
            artifactId: String,
            version: String,
            jarPath: String
        ): Library {
            return Library(groupId, artifactId, version, jarPath)
        }
    }
}
