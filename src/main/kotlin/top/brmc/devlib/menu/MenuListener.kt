package top.brmc.devlib.menu

import org.bukkit.GameMode
import org.bukkit.entity.Player
import org.bukkit.event.Event.Result
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.player.PlayerSwapHandItemsEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.menu.button.Button
import top.brmc.devlib.menu.model.MenuClickLocation
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 负责让菜单正常运作的 Bukkit 监听器。
 */
class MenuListener : Listener {
    /**
     * 创建一个新的菜单监听器
     */
    init {
        try {
            Class.forName("org.bukkit.event.player.PlayerSwapHandItemsEvent")

            Common.registerEvents(OffHandListener())
        } catch (t: Throwable) {
            // Legacy MC
        }

        try {
            Class.forName("org.bukkit.event.inventory.InventoryDragEvent")

            Common.registerEvents(DragListener())
        } catch (t: Throwable) {
            // Legacy MC
        }
    }

    /**
     * 处理菜单关闭
     *
     * @param event 事件
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    fun onMenuClose(event: InventoryCloseEvent) {
        if (event.getPlayer() !is Player) return

        val player: Player = event.getPlayer() as Player
        val menu: Menu? = Menu.getMenu(player)

        if (menu != null) menu.handleClose(event.getInventory())
    }

    /**
     * 处理菜单中的点击
     *
     * @param event 事件
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    fun onMenuClick(event: InventoryClickEvent) {
        if (event.getWhoClicked() !is Player) return

        val player: Player = event.getWhoClicked() as Player
        val menu: Menu? = Menu.getMenu(player)

        if (menu != null) {
            val slot: Int = event.getSlot()
            val slotItem: ItemStack? = event.getCurrentItem()
            val cursor: ItemStack? = event.getCursor()
            val clickedInv: Inventory? = Remain.getClickedInventory(event)

            val action: InventoryAction = event.getAction()
            val whereClicked: MenuClickLocation =
                if (clickedInv != null) if (clickedInv.getType() === InventoryType.CHEST) MenuClickLocation.MENU else MenuClickLocation.PLAYER_INVENTORY else MenuClickLocation.OUTSIDE

            val allowed: Boolean = menu.isActionAllowed(whereClicked, slot, slotItem, cursor, action)
            val clickAllowed: Boolean = ((menu.isAllowShift() || menu.isAllowShift(slot)) && (event.getClick()
                .isRightClick() || event.getClick().isLeftClick())) || action.toString()
                .contains("PICKUP") || action.toString().contains("PLACE") || action.toString()
                .equals("SWAP_WITH_CURSOR")

            if (clickAllowed || action === InventoryAction.CLONE_STACK) {
                if (whereClicked === MenuClickLocation.MENU && slotItem != null) try {
                    var button: Button? = menu.getButton(slot)

                    if (button == null) button = menu.getButton(slotItem)

                    if (button != null) menu.onButtonClick(player, slot, action, event.getClick(), button)
                    else menu.onMenuClick(player, slot, action, event.getClick(), cursor, slotItem, !allowed)
                } catch (t: Throwable) {
                    Common.tell(player, SimpleLocalization.Menu.ERROR)
                    player.closeInventory()

                    Common.error(t, "Error clicking in menu " + menu)
                }

                if (!allowed) {
                    event.setResult(Result.DENY)

                    player.updateInventory()
                }
            } else if (action === InventoryAction.MOVE_TO_OTHER_INVENTORY || whereClicked !== MenuClickLocation.PLAYER_INVENTORY) {
                if (!allowed) {
                    event.setResult(Result.DENY)

                    player.updateInventory()
                }

                // Spigot bug
                if (player.getGameMode() === GameMode.CREATIVE && event.getClick().toString()
                        .equals("SWAP_OFFHAND")
                ) player.getInventory().setItemInOffHand(null)
            }
        }
    }

    private class OffHandListener : Listener {
        /**
         * 在菜单打开时阻止交换物品，以避免物品复制。
         *
         * @param event
         */
        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        fun onSwapItems(event: PlayerSwapHandItemsEvent) {
            if (Menu.getMenu(event.getPlayer()) != null) event.setCancelled(true)
        }
    }

    private class DragListener : Listener {
        /**
         * 阻止玩家把不允许的物品放入槽位；显然当槽位被快速点击时，Bukkit 会触发拖拽事件。
         * 感谢 ItsRozzaDev 的帮助！
         *
         * @param event
         */
        @EventHandler
        fun onInventoryDragTop(event: InventoryDragEvent) {
            if (event.getWhoClicked() !is Player) return

            val player: Player = event.getWhoClicked() as Player
            val menu: Menu? = Menu.getMenu(player)
            val inventoryType: InventoryType = Remain.invokeInventoryViewMethod(event, "getType")

            if (menu != null && inventoryType === InventoryType.CHEST) {
                val topInventory: Inventory = Remain.invokeInventoryViewMethod(event, "getTopInventory")
                val size: Int = topInventory.getSize()

                for (slot in event.getRawSlots()) {
                    if (slot > size) continue

                    val cursor: ItemStack? = Common.getOrDefault(event.getCursor(), event.getOldCursor())

                    if (!menu.isActionAllowed(
                            MenuClickLocation.MENU,
                            slot,
                            event.getNewItems().get(slot),
                            cursor,
                            InventoryAction.PLACE_SOME
                        )
                    ) {
                        event.setCancelled(true)

                        return
                    }
                }
            }
        }
    }
}
