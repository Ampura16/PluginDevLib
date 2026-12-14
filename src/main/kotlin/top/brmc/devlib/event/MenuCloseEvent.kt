package top.brmc.devlib.event

import org.bukkit.entity.Player
import org.bukkit.event.HandlerList
import org.bukkit.inventory.Inventory
import top.brmc.devlib.menu.Menu

/**
 * 玩家关闭菜单时，在处理流程的最末尾触发。
 */
class MenuCloseEvent(menu: Menu, inventory: Inventory, player: Player) : SimpleCancellableEvent() {
    /**
     * 菜单。使用 [getDrawer] 编辑菜单物品的外观。
     */
    private val menu: Menu

    /**
     * 关闭时背包界面的样子
     */
    private val inventory: Inventory

    /**
     * 玩家
     */
    private val player: Player

    override fun getHandlers(): HandlerList {
        return Companion.handlers
    }

    /**
     * 菜单。使用 [getDrawer] 编辑菜单物品的外观。
     */
    fun getMenu(): Menu {
        return this.menu
    }

    /**
     * 关闭时背包界面的样子
     */
    fun getInventory(): Inventory {
        return this.inventory
    }

    /**
     * 玩家
     */
    fun getPlayer(): Player {
        return this.player
    }

    init {
        this.menu = menu
        this.inventory = inventory
        this.player = player
    }

    companion object {
        private val handlers: HandlerList = HandlerList()
        @JvmStatic
        fun getHandlerList(): HandlerList {
            return handlers
        }
    }
}
