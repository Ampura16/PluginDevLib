package top.brmc.devlib.menu.tool

import org.bukkit.block.Block
import org.bukkit.entity.Player
import org.bukkit.event.block.Action
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.player.PlayerInteractEvent

/**
 * 只能对方块使用的工具的辅助类
 */
abstract class BlockTool : Tool() {
    /**
     * 与此工具相关的点击事件
     */
    private var event: PlayerInteractEvent? = null

    override fun onBlockClick(event: PlayerInteractEvent) {
        this.event = event
        val player: Player = event.getPlayer()
        val block: Block = event.getClickedBlock()!!
        val action: Action = event.getAction()
        if (action === Action.RIGHT_CLICK_BLOCK) this.onBlockClick(player, ClickType.RIGHT, block)
        else if (action === Action.LEFT_CLICK_BLOCK) this.onBlockClick(player, ClickType.LEFT, block)
        else if (action === Action.RIGHT_CLICK_AIR) this.onAirClick(player, ClickType.RIGHT)
        else if (action === Action.LEFT_CLICK_AIR) this.onAirClick(player, ClickType.LEFT)
    }

    /**
     * 当手持此工具的玩家点击方块时自动调用。
     * 此处的 [ClickType] 只能是 RIGHT 或 LEFT。
     *
     * @param player
     * @param click
     * @param block
     */
    protected abstract fun onBlockClick(player: Player, click: ClickType, block: Block)

    /**
     * 当玩家点击空气时自动调用
     *
     * @param player
     * @param click
     */
    open fun onAirClick(player: Player, click: ClickType) {
    }

    /**
     * 监听点击空气以调用 onAirClick
     * @see top.brmc.devlib.menu.tool.Tool.ignoreCancelled
     */
    override fun ignoreCancelled(): Boolean {
        return false
    }

    /**
     * 与此工具相关的点击事件
     */
    protected open fun getEvent(): PlayerInteractEvent? {
        return this.event
    }
}
