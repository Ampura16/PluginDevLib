package top.brmc.devlib.conversation

import org.bukkit.entity.Player
import top.brmc.devlib.Messenger
import top.brmc.devlib.menu.RegionMenu
import top.brmc.devlib.menu.tool.RegionTool
import top.brmc.devlib.region.DiskRegion
import top.brmc.devlib.visual.VisualizedRegion

/**
 * 用于为区域命名以便保存。
 */
class CreateRegionPrompt private constructor(region: VisualizedRegion) : CreatePrompt<DiskRegion>("region") {
    /**
     * 正在为其命名的区域
     */
    private val region: VisualizedRegion

    /*
	 * Create prompt
	 */
    init {
        if (region == null) {
            throw NullPointerException("region is marked non-null but is null")
        }
        this.region = region
    }

    protected override fun findByName(name: String): String? {
        val region: DiskRegion? = DiskRegion.findRegion(name)
        return if (region != null) region.getName() else null
    }

    protected override fun create(name: String): DiskRegion {
        return DiskRegion.createRegion(name, this.region.clone())
    }

    protected override fun onCreateFinish(player: Player, createdItem: DiskRegion) {
        RegionMenu.showTo(player, createdItem)
    }

    companion object {
        /* ------------------------------------------------------------------------------- */ /* Static */ /* ------------------------------------------------------------------------------- */
        /**
         * 显示提示；如果玩家背包中没有工具，则给予该工具。
         *
         * @param player
         */
        @JvmStatic
        fun showToOrHint(player: Player) {
            val region: VisualizedRegion = DiskRegion.getCreatedRegion(player)
            if (!region.isWhole()) {
                val gaveTool: Boolean = RegionTool.getInstance().giveIfHasnt(player)
                Messenger.warn(
                    player,
                    "Before adding a region, select primary and secondary points first." + (if (gaveTool) " You were given a tool to do this." else "")
                )
                player.closeInventory()
                return
            }
            if (player.isConversing()) {
                Messenger.error(
                    player,
                    "You have a pending chat conversation, type \'exit\' to stop it before creating a new region."
                )
                return
            }
            CreateRegionPrompt(region).show(player)
        }
    }
}
