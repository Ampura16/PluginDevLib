package top.brmc.devlib.visual

import java.util.ArrayList
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import top.brmc.devlib.Messenger
import top.brmc.devlib.menu.tool.BlockTool
import top.brmc.devlib.region.Region
import top.brmc.devlib.remain.CompMaterial

/**
 * 可以在竞技场中可视化方块选区的类
 */
abstract class VisualTool protected constructor() : BlockTool() {
    /**
     * 处理方块点击，并自动刷新已可视化方块的渲染
     *
     * @param player
     * @param click
     * @param block
     */
    protected override fun onBlockClick(player: Player, click: ClickType, block: Block) {
        // Remove old blocks
        this.stopVisualizing(player)
        // Call the block handling, probably new blocks will appear
        this.handleBlockClick(player, click, block)
        // Render the new blocks
        this.visualize(player)
    }

    /**
     * 处理方块点击。此处的任何更改都会自动反映到可视化中
     * 如果你想保存所选区域或所点击的方块，需要覆盖此方法！
     *
     * @param player
     * @param click
     * @param block
     */
    protected open fun handleBlockClick(player: Player, click: ClickType, block: Block) {
        val isPrimary: Boolean = click === ClickType.LEFT
        val location: Location = block.getLocation()
        val region: Region? = this.getVisualizedRegion(player)
        if (region != null) {
            // If you place primary location over a secondary location point, remove secondary
            if (!isPrimary && region.hasPrimary() && region.isPrimary(location)) region.setPrimary(null)
            // ...and vice versa
            if (isPrimary && region.hasSecondary() && region.isSecondary(location)) region.setSecondary(null)
            val removed: Boolean = !region.toggleLocation(location, click)
            Messenger.success(
                player,
                (if (isPrimary) "&cPrimary" else "&6Secondary") + " &7location has been " + (if (removed) "&cremoved" else "&2set") + "&7."
            )
        }
    }

    /**
     * @see top.brmc.arena.tool.ArenaTool.onAirClick
     */
    public override fun onAirClick(player: Player, click: ClickType) {
        // Remove old blocks
        this.stopVisualizing(player)
        // Call the block handling, probably new blocks will appear
        this.handleAirClick(player, click)
        // Render the new blocks
        this.visualize(player)
    }

    /**
     * 处理点击空气，并自动更新可视化
     *
     * @param player
     * @param click
     */
    protected open fun handleAirClick(player: Player, click: ClickType) {
    }

    /**
     * @see top.brmc.devlib.menu.tool.Tool.onHotbarFocused
     */
    public override fun onHotbarFocused(player: Player) {
        this.visualize(player)
    }

    /**
     * @see top.brmc.devlib.menu.tool.Tool.onHotbarDefocused
     */
    public override fun onHotbarDefocused(player: Player) {
        this.stopVisualizing(player)
    }

    /**
     * 返回此可视化中应渲染的点列表或单个点
     *
     * @param player
     *
     * @return
     */
    protected open fun getVisualizedPoints(player: Player): MutableList<Location> {
        val region: Region? = this.getVisualizedRegion(player)
        val points: MutableList<Location> = ArrayList()
        if (region != null) {
            if (region.hasPrimary()) region.getPrimary()?.let { points.add(it) }
            if (region.hasSecondary()) region.getSecondary()?.let { points.add(it) }
        }
        return points
    }

    /**
     * 返回此工具应在其周围绘制粒子的区域
     *
     * @param player
     *
     * @return
     */
    protected open fun getVisualizedRegion(player: Player): VisualizedRegion? {
        return null
    }

    /**
     * 根据给定参数返回发光方块上方显示的名称
     *
     * @param block
     * @param player
     * @return
     */
    protected open fun getBlockName(block: Block, player: Player): String {
        val region: Region? = this.getVisualizedRegion(player)
        var name: String = "&7Point"
        if (region != null) {
            val location: Location = block.getLocation()
            name =
                if (region.isPrimary(location)) "&cPrimary" else if (region.isSecondary(location)) "&6Secondary" else name
        }
        return "&8[" + name + "&8]"
    }

    /**
     * 根据给定参数返回方块遮罩
     *
     * @param block
     * @param player
     * @return
     */
    protected abstract fun getBlockMask(block: Block, player: Player): CompMaterial

    /**
     * 返回可应用到物品上的示例描述
     *
     * @return
     */
    protected open fun getItemLore(): Array<String> {
        return arrayOf<String>("", "&6&l<- &7(left) Primary", "Secondary (right) &6&l->", "", "Click a block to set.")
    }

    public override fun autoCancel(): Boolean {
        return true // Cancel the event so that we don't destroy blocks when selecting them
    }

    /*
	 * Visualize the region and points if exist
	 */
    private fun visualize(player: Player) {
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        val region: VisualizedRegion? = this.getVisualizedRegion(player)
        if (region != null && region.isWhole()) if (!region.canSeeParticles(player)) region.showParticles(player)
        for (location in this.getVisualizedPoints(player)) {
            if (location == null) continue
            val block: Block = location.getBlock()
            if (!BlockVisualizer.isVisualized(block)) BlockVisualizer.visualize(
                block,
                this.getBlockMask(block, player),
                this.getBlockName(block, player)
            )
        }
    }

    /*
	 * Stop visualizing region and points if they were so before
	 */
    private fun stopVisualizing(player: Player) {
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        val region: VisualizedRegion? = this.getVisualizedRegion(player)
        if (region != null && region.canSeeParticles(player)) region.hideParticles(player)
        for (location in this.getVisualizedPoints(player)) {
            if (location == null) continue
            val block: Block = location.getBlock()
            if (BlockVisualizer.isVisualized(block)) BlockVisualizer.stopVisualizing(block)
        }
    }
}
