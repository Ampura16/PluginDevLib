package top.brmc.devlib.remain.nbt

import org.bukkit.block.Block

/**
 * 用于将 NBT 数据存储到方块位置的辅助类。使用 getData() 获取
 * NBT 实例。重要说明：
 *
 * - 非方块实体（BlockEntity）不能拥有 NBT 数据。此类会改为将数据存储到
 * 区块中！
 *
 * - 数据实际上只绑定在位置上。如果方块被
 * 破坏/改变/炸毁/移动等，数据仍然留在该位置！
 *
 * @author tr7zw
 */
@Deprecated("请使用 {@link NBT} 类中的方法读取/修改方块的 NBT")
open class NBTBlock(block: Block) {
    private val block: Block
    private val nbtChunk: NBTChunk

    init {
        this.block = block
        if (!MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R3)) throw NbtApiException("NBTBlock is only working for 1.16.4+!")
        this.nbtChunk = NBTChunk(block.getChunk())
    }

    /**
     * 获取存储在区块 PDC 中的方块 NBT 数据。
     *
     * @return 方块 NBT 数据
     */
    @Deprecated("请使用 {@link NBT} 类中的方法读取/修改方块的 NBT")
    fun getData(): NBTCompound {
        return this.nbtChunk.getPersistentDataContainer().getOrCreateCompound("blocks")
            .getOrCreateCompound("${this.block.getX()}_${this.block.getY()}_${this.block.getZ()}")
    }
}
