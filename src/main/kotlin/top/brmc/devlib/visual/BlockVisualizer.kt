package top.brmc.devlib.visual

import java.util.HashSet
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.entity.FallingBlock
import org.bukkit.util.Vector
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.CompProperty
import top.brmc.devlib.remain.Remain

/**
 * 用于显示发光方块边角的工具类。
 */
class BlockVisualizer private constructor() {
    init {
        throw UnsupportedOperationException("This is a utility class and cannot be instantiated")
    }

    companion object {
        /*Old Minecraft compatibility.*/
        /**
         * 存放当前正在可视化的方块的映射。
         */
        private val visualizedBlocks: StrictMap<Location, Any> = StrictMap()

        /**
         * 开始可视化给定位置的方块。
         *
         * @param block
         * @param mask
         * @param blockName
         */
        @JvmStatic
        fun visualize(block: Block, mask: CompMaterial, blockName: String) {
            if (block == null) {
                throw NullPointerException("block is marked non-null but is null")
            }
            Valid.checkBoolean(
                !isVisualized(block),
                "Block at " + block.getLocation() + " already visualized"
            )
            val location: Location = block.getLocation()
            val falling: FallingBlock? =
                spawnFallingBlock(location, mask, blockName)
            // Also send the block change packet to barrier (fixes lightning glitches)
            for (player in block.getWorld().getPlayers()) Remain.sendBlockChange(
                2,
                player,
                location,
                if (MinecraftVersion.olderThan(V.v1_9)) mask else CompMaterial.BARRIER
            )
            visualizedBlocks.put(
                location,
                if (falling == null) false else falling
            )
        }

        /*
	 * Spawns a customized falling block at the given location.
	 */
        private fun spawnFallingBlock(location: Location, mask: CompMaterial, blockName: String): FallingBlock? {
            if (MinecraftVersion.olderThan(V.v1_9)) return null
            val falling: FallingBlock = Remain.spawnFallingBlock(location.clone().add(0.5, 0.0, 0.5), mask.getMaterial())
                ?: return null
            falling.setDropItem(false)
            falling.setVelocity(Vector(0, 0, 0))
            Remain.setCustomName(falling, blockName)
            CompProperty.GLOWING.apply(falling, true)
            CompProperty.GRAVITY.apply(falling, false)
            return falling
        }

        /**
         * 停止可视化给定位置的方块。
         *
         * @param block
         */
        @JvmStatic
        fun stopVisualizing(block: Block) {
            if (block == null) {
                throw NullPointerException("block is marked non-null but is null")
            }
            Valid.checkBoolean(
                isVisualized(block),
                "Block at " + block.getLocation() + " not visualized"
            )
            val fallingBlock: Any =
                visualizedBlocks.remove(block.getLocation())
            // Mark the entity for removal on the next tick
            if (fallingBlock is FallingBlock) (fallingBlock as FallingBlock).remove()
            // Then restore the client's block back to normal
            for (player in block.getWorld().getPlayers()) Remain.sendBlockChange(1, player, block)
        }

        /**
         * 停止所有方块的可视化。
         */
        @JvmStatic
        fun stopAll() {
            for (location in HashSet(visualizedBlocks.keySet())) {
                val block: Block = location.getBlock()
                if (isVisualized(block)) stopVisualizing(
                    block
                )
            }
        }

        /**
         * 若给定方块当前正在被可视化则返回 true。
         *
         * @param block
         * @return
         */
        @JvmStatic
        fun isVisualized(block: Block): Boolean {
            if (block == null) {
                throw NullPointerException("block is marked non-null but is null")
            }
            return visualizedBlocks.containsKey(block.getLocation())
        }
    }
}
