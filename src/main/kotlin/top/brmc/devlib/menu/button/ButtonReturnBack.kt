package top.brmc.devlib.menu.button

import java.util.Arrays
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 表示返回父菜单的标准按钮
 */
class ButtonReturnBack : Button {
    /**
     * 父菜单
     */
    
    private val parentMenu: Menu

    /**
     * 是否应创建父菜单的新实例？
     *
     * 默认为 false。
     */
    private var makeNewInstance: Boolean = false

    /**
     * 此按钮的图标
     */
    override fun getItem(): ItemStack {
        val customItem: ItemStack? = itemStack
        if (customItem == null) return ItemCreator.of(material)
            .name(title)
            .lore(lore).make()
        return customItem
    }

    /**
     * 点击时打开父菜单
     */
    override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
        if (this.makeNewInstance) {
            // Flush data so that the parent menu can call the saved data in the current menu
            //
            // Example: In the Boss plugin, players can create new submenus and returning back to the main
            // menu they were not able to see the new submenus in the list before this change.
            val currentChestInventory: Inventory = Remain.getTopInventoryFromOpenInventory(player)
            if (currentChestInventory != null) menu.handleClose(currentChestInventory)
            this.parentMenu.newInstance().displayTo(player)
        } else this.parentMenu.displayTo(player)
    }

    constructor(parentMenu: Menu) {
        if (parentMenu == null) {
            throw NullPointerException("parentMenu is marked non-null but is null")
        }
        this.parentMenu = parentMenu
    }

    constructor(parentMenu: Menu, makeNewInstance: Boolean) {
        if (parentMenu == null) {
            throw NullPointerException("parentMenu is marked non-null but is null")
        }
        this.parentMenu = parentMenu
        this.makeNewInstance = makeNewInstance
    }

    companion object {
        /**
         * 此按钮的材质，默认为门
         */
        private var material: CompMaterial = CompMaterial.OAK_DOOR

        /**
         * 此按钮的标题
         */
        private var title: String = SimpleLocalization.Menu.BUTTON_RETURN_TITLE

        /**
         * 此按钮的描述（lore）
         */
        private var lore: MutableList<String> = Arrays.asList(*SimpleLocalization.Menu.BUTTON_RETURN_LORE)

        /**
         * 你可以覆盖此按钮整个物品堆的外观。
         */
        private var itemStack: ItemStack? = null

        /**
         * 此按钮的材质，默认为门
         */
        @JvmStatic
        fun getMaterial(): CompMaterial {
            return material
        }

        /**
         * 此按钮的材质，默认为门
         */
        @JvmStatic
        fun setMaterial(material: CompMaterial) {
            ButtonReturnBack.material = material
        }

        /**
         * 此按钮的标题
         */
        @JvmStatic
        fun getTitle(): String {
            return title
        }

        /**
         * 此按钮的标题
         */
        @JvmStatic
        fun setTitle(title: String) {
            ButtonReturnBack.title = title
        }

        /**
         * 此按钮的描述（lore）
         */
        @JvmStatic
        fun getLore(): MutableList<String> {
            return lore
        }

        /**
         * 此按钮的描述（lore）
         */
        @JvmStatic
        fun setLore(lore: MutableList<String>) {
            ButtonReturnBack.lore = lore
        }

        /**
         * 你可以覆盖此按钮整个物品堆的外观。
         */
        @JvmStatic
        fun getItemStack(): ItemStack? {
            return itemStack
        }

        /**
         * 你可以覆盖此按钮整个物品堆的外观。
         */
        @JvmStatic
        fun setItemStack(itemStack: ItemStack?) {
            ButtonReturnBack.itemStack = itemStack
        }
    }
}
