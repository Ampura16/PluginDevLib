package top.brmc.devlib.menu.button

import java.util.concurrent.Callable
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial

/**
 * 打开另一个菜单的按钮
 */
class ButtonMenu private constructor(
    menuToOpen: Menu?,
    menuLateBind: Callable<Menu>?,
    item: ItemStack,
    newInstance: Boolean
) : Button() {
    /**
     * 有时你需要在创建按钮时分配数据，
     * 但在创建此按钮的新实例时这些数据还不可用
     *
     * 使用此辅助对象，在显示按钮之前再设置它们
     */
    private val menuLateBind: Callable<Menu>?

    /**
     * 此按钮打开的菜单
     */
    private val menuToOpen: Menu?

    /**
     * 此按钮的图标
     */
    private val item: ItemStack

    /**
     * 显示菜单时是否使用 [Menu.newInstance] 创建新实例？
     */
    private val newInstance: Boolean

    /**
     * 创建一个打开另一个菜单的新按钮
     *
     * @param menuClass
     * @param material
     * @param name
     * @param lore
     */
    constructor(menuClass: Class<out Menu>, material: CompMaterial, name: String, vararg lore: String) : this(
        null,
        { ReflectionUtil.instantiate(menuClass) },
        ItemCreator.of(material, name, *lore).hideTags(true).make(),
        false
    )

    /**
     * 创建一个打开另一个菜单的新按钮
     *
     * @param menuLateBind
     * @param item
     */
    constructor(menuLateBind: Callable<Menu>, item: ItemCreator) : this(
        null,
        menuLateBind,
        item.hideTags(true).make(),
        false
    )

    /**
     * 创建一个打开另一个菜单的新按钮
     *
     * @param menuLateBind
     * @param item
     */
    constructor(menuLateBind: Callable<Menu>, item: ItemStack) : this(null, menuLateBind, item, false)

    /**
     * 创建一个打开另一个菜单的新按钮
     *
     * @param menu
     * @param material
     * @param name
     * @param lore
     */
    constructor(menu: Menu, material: CompMaterial, name: String, vararg lore: String) : this(
        menu,
        ItemCreator.of(material, name, *lore)
    )

    /**
     * 创建一个打开另一个菜单的新按钮
     *
     * @param menu
     * @param item
     */
    constructor(menu: Menu, item: ItemCreator) : this(menu, null, item.hideTags(true).make(), false)

    /**
     * 创建一个打开另一个菜单的新按钮
     *
     * @param menu
     * @param item
     */
    constructor(menu: Menu, item: ItemStack) : this(menu, null, item, false)

    constructor(menu: Menu, item: ItemStack, newInstance: Boolean) : this(menu, null, item, newInstance)

    // Private constructor
    init {
        this.menuToOpen = menuToOpen
        this.menuLateBind = menuLateBind
        this.item = item
        this.newInstance = newInstance
    }

    /**
     * 点击按钮时自动显示另一个菜单
     */
    override fun onClickedInMenu(pl: Player, menu: Menu, click: ClickType) {
        if (this.menuLateBind != null) {
            var menuToOpen: Menu? = null
            try {
                menuToOpen = this.menuLateBind.call()
            } catch (ex: Exception) {
                ex.printStackTrace()
                return
            }
            if (this.newInstance) menuToOpen = menuToOpen!!.newInstance()
            menuToOpen!!.displayTo(pl)
        } else {
            val menuToOpen: Menu? = this.menuToOpen
            Valid.checkNotNull(
                menuToOpen,
                "Report / ButtonTrigger requires either \'late bind menu\' or normal menu to be set!"
            )
            if (this.newInstance) menuToOpen!!.newInstance().displayTo(pl)
            else menuToOpen!!.displayTo(pl)
        }
    }

    /**
     * 此按钮的图标
     */
    override fun getItem(): ItemStack {
        return this.item
    }
}
