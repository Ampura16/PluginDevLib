package top.brmc.devlib.menu.tool

import java.util.ArrayList
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Messenger
import top.brmc.devlib.conversation.CreateRegionPrompt
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.region.DiskRegion
import top.brmc.devlib.region.Region
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.settings.SimpleLocalization
import top.brmc.devlib.visual.VisualTool
import top.brmc.devlib.visual.VisualizedRegion

/**
 * 表示用于为任意竞技场创建竞技场区域的工具
 */
class RegionTool private constructor() : VisualTool() {
    /**
     * 实际的物品
     */
    private var item: ItemStack? = null

    /**
     * @see top.brmc.devlib.visual.VisualTool.getBlockName
     */
    protected override fun getBlockName(block: Block, player: Player): String {
        return blockName
    }

    /**
     * @see top.brmc.devlib.visual.VisualTool.getBlockMask
     */
    protected override fun getBlockMask(block: Block, player: Player): CompMaterial {
        return blockMask
    }

    /**
     * @see top.brmc.devlib.menu.tool.Tool.getItem
     */
    override fun getItem(): ItemStack {
        val current: ItemStack? = this.item
        if (current == null) {
            val created: ItemStack = ItemCreator.of(itemMaterial)
            .name(itemName)
            .lore(*lore).make()
            this.item = created
            return created
        }
        return current
    }

    /**
     * @see top.brmc.devlib.visual.VisualTool.handleBlockClick
     */
    protected override fun handleBlockClick(player: Player, click: ClickType, block: Block) {
        val location: Location = block.getLocation()
        val primary: Boolean = click === ClickType.LEFT
        val region: Region = DiskRegion.getCreatedRegion(player)
        if (primary) region.setPrimary(location)
        else region.setSecondary(location)
        val whole: Boolean = region.isWhole()
        if (whole && !player.isConversing()) CreateRegionPrompt.showToOrHint(player)
        else Messenger.success(
            player,
            if (primary) SimpleLocalization.Commands.REGION_SET_PRIMARY else SimpleLocalization.Commands.REGION_SET_SECONDARY
        )
    }

    /**
     * @see top.brmc.devlib.visual.VisualTool.getVisualizedPoints
     */
    protected override fun getVisualizedPoints(player: Player): MutableList<Location> {
        val blocks: MutableList<Location> = ArrayList()
        val region: Region = DiskRegion.getCreatedRegion(player)
        val primary: Location? = region.getPrimary()
        if (primary != null) blocks.add(primary)
        val secondary: Location? = region.getSecondary()
        if (secondary != null) blocks.add(secondary)
        return blocks
    }

    /**
     * @see top.brmc.devlib.visual.VisualTool.getVisualizedRegion
     */
    protected override fun getVisualizedRegion(player: Player): VisualizedRegion? {
        val region: VisualizedRegion = DiskRegion.getCreatedRegion(player)
        return if (region.isWhole()) region else null
    }

    /**
     * 取消事件，以免选择方块时把方块破坏掉
     * @see top.brmc.devlib.menu.tool.Tool.autoCancel
     */
    override fun autoCancel(): Boolean {
        return true
    }

    /**
     * @see top.brmc.devlib.menu.tool.BlockTool.ignoreCancelled
     */
    override fun ignoreCancelled(): Boolean {
        return true
    }

    companion object {
        /**
         * 唯一的工具实例
         */
        private val instance: Tool = RegionTool()

        /**
         * 手持工具时，显示在主/次方块上方的区域点
         */
        private var blockName: String = "&f[&aRegion point&f]"

        /**
         * 可自定义的方块遮罩
         */
        private var blockMask: CompMaterial = CompMaterial.EMERALD_BLOCK

        /**
         * 可自定义的物品材质
         */
        private var itemMaterial: CompMaterial = CompMaterial.EMERALD

        /**
         * 可自定义的物品名称
         */
        private var itemName: String = "Region Tool"
        private var lore: Array<String> = arrayOf<String>(
            "",
            "Use this tool to create",
            "and edit regions.",
            "",
            "&4&l< &7Left click &7– &7Primary",
            "&4&l> &7Right click &7– &7Secondary"
        )

        /**
         * 唯一的工具实例
         */
        @JvmStatic
        fun getInstance(): Tool {
            return instance
        }

        /**
         * 手持工具时，显示在主/次方块上方的区域点
         */
        @JvmStatic
        fun getBlockName(): String {
            return blockName
        }

        /**
         * 手持工具时，显示在主/次方块上方的区域点
         */
        @JvmStatic
        fun setBlockName(blockName: String) {
            RegionTool.blockName = blockName
        }

        /**
         * 可自定义的方块遮罩
         */
        @JvmStatic
        fun getBlockMask(): CompMaterial {
            return blockMask
        }

        /**
         * 可自定义的方块遮罩
         */
        @JvmStatic
        fun setBlockMask(blockMask: CompMaterial) {
            RegionTool.blockMask = blockMask
        }

        /**
         * 可自定义的物品材质
         */
        @JvmStatic
        fun getItemMaterial(): CompMaterial {
            return itemMaterial
        }

        /**
         * 可自定义的物品材质
         */
        @JvmStatic
        fun setItemMaterial(itemMaterial: CompMaterial) {
            RegionTool.itemMaterial = itemMaterial
        }

        /**
         * 可自定义的物品名称
         */
        @JvmStatic
        fun getItemName(): String {
            return itemName
        }

        /**
         * 可自定义的物品名称
         */
        @JvmStatic
        fun setItemName(itemName: String) {
            RegionTool.itemName = itemName
        }

        @JvmStatic
        fun getLore(): Array<String> {
            return lore
        }

        @JvmStatic
        fun setLore(lore: Array<String>) {
            RegionTool.lore = lore
        }
    }
}
