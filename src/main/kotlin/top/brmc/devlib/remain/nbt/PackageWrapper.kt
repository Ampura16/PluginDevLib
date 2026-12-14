package top.brmc.devlib.remain.nbt

/**
 * 包枚举
 *
 * @author tr7zw
 */
internal enum class PackageWrapper(uri: String) {
    NMS("net.minecraft.server"),
    CRAFTBUKKIT("org.bukkit.craftbukkit"),
    NONE("");

    private val uri: String

    init {
        this.uri = uri
    }

    /**
     * @return 该包的 Uri
     */
    fun getUri(): String {
        return this.uri
    }
}
