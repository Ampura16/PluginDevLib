package top.brmc.devlib.exception

/**
 * 当我们从数据文件（以 .db 结尾的文件）加载数据，但其中某个位置所在的世界
 * 已不存在时抛出
 */
class InvalidWorldException(message: String, world: String) : RuntimeException(message) {
    /**
     * 无效的世界
     */
    private val world: String

    init {
        this.world = world
    }

    /**
     * 无效的世界
     */
    fun getWorld(): String {
        return this.world
    }

    companion object {
        private const val serialVersionUID: Long = 1L
    }
}
