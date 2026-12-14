package top.brmc.devlib.event

import org.bukkit.entity.Player
import org.bukkit.event.HandlerList
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.menu.model.InventoryDrawer

/**
 * 为玩家打开菜单时触发
 */
class MenuOpenEvent(menu: Menu, drawer: InventoryDrawer, player: Player) : SimpleCancellableEvent() {
    /**
     * 菜单。使用 [getDrawer] 编辑菜单物品的外观。
     */
    private val menu: Menu

    /**
     * 包含准备为玩家渲染的物品的绘制器
     * 用它来编辑菜单的外观
     */
    private val drawer: InventoryDrawer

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
     * 包含准备为玩家渲染的物品的绘制器
     * 用它来编辑菜单的外观
     */
    fun getDrawer(): InventoryDrawer {
        return this.drawer
    }

    /**
     * 玩家
     */
    fun getPlayer(): Player {
        return this.player
    }

    init {
        this.menu = menu
        this.drawer = drawer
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
