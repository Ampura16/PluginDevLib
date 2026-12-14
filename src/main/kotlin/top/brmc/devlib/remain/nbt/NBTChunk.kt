package top.brmc.devlib.remain.nbt

import org.bukkit.Chunk
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid

/**
 * 用于将 NBT 数据存储到 [Chunk] 的 PDC（持久化数据容器）中的
 * 辅助类。
 */
@Deprecated("请使用 {@link NBT} 类中的方法读取/修改区块的 nbt")
open class NBTChunk(chunk: Chunk) {
    private val chunk: Chunk

    init {
        this.chunk = chunk
    }

    /**
     * 获取 Spigot 的 PersistentDataAPI 所使用的 NBTCompound。此方法仅
     * 在 1.16.4+ 可用！
     *
     * @return 包含 PersistentDataAPI 数据的 NBTCompound
     */
    fun getPersistentDataContainer(): NBTCompound {
        Valid.checkBoolean(
            top.brmc.devlib.MinecraftVersion.atLeast(V.v1_16),
            "PersistentDataContainer is only available for 1.16.4+!"
        )

        return NBTPersistentDataContainer(this.chunk.getPersistentDataContainer())
    }
}
