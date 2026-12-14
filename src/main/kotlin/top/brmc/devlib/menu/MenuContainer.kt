package top.brmc.devlib.menu

import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.menu.model.MenuClickLocation
import top.brmc.devlib.remain.CompMaterial

/**
 * 一个允许玩家向容器中放入或取出物品的简单菜单。
 *
 * 你可以将其与文件存储系统连接，
 * 以保存或加载玩家在容器中编辑的物品。
 */
abstract class MenuContainer protected constructor(parent: Menu?, returnMakesNewInstance: Boolean) :
    Menu(parent, returnMakesNewInstance) {
    /**
     * 出于安全考虑，用来填充底栏的填充物品。
     */
    private var bottomBarFillerItem: ItemStack = ItemCreator.of(CompMaterial.LIGHT_GRAY_STAINED_GLASS_PANE, " ").make()

    /**
     * 创建一个可以编辑放入物品几率的新菜单。
     *
     * @param parent
     */
    /**
     * 创建一个可以编辑放入物品几率的新菜单。
     */
    @JvmOverloads
    protected constructor(parent: Menu? = null) : this(parent, false)

    /**
     * 创建一个可以编辑放入物品几率的新菜单。
     *
     * @param parent
     * @param returnMakesNewInstance 返回父菜单时是否应
     * 重新实例化父菜单？
     */
    init {
        // Default the size to 3 rows (+ 1 bottom row is added automatically)
        this.setSize(9 * 3)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Getting items
    // ------------------------------------------------------------------------------------------------------------
    /*
	 * @see top.brmc.devlib.menu.Menu#getItemAt(int)
	 */
    override fun getItemAt(slot: Int): ItemStack? {
        val customDrop: ItemStack? = this.getDropAt(slot)
        if (customDrop != null) return customDrop
        if (slot > this.getSize()!! - 9) return this.bottomBarFillerItem
        return NO_ITEM
    }

    // ------------------------------------------------------------------------------------------------------------
    // Allowing clicking
    // ------------------------------------------------------------------------------------------------------------
    /*
	 * @see top.brmc.devlib.menu.Menu#isActionAllowed(top.brmc.devlib.menu.model.MenuClickLocation, int, org.bukkit.inventory.ItemStack, org.bukkit.inventory.ItemStack)
	 */
    override fun isActionAllowed(
        location: MenuClickLocation,
        slot: Int,
        clicked: ItemStack?,
        cursor: ItemStack?,
        action: InventoryAction
    ): Boolean {
        if (location !== MenuClickLocation.MENU && action !== InventoryAction.MOVE_TO_OTHER_INVENTORY) return true
        if (!this.canEditItem(location, slot, clicked, cursor, action)) return false
        return true
    }

    /**
     * 对希望玩家可以编辑的槽位返回 true。
     * 默认允许玩家编辑底栏以上的任何内容。
     *
     * 此方法由 [isActionAllowed] 调用，
     * 默认会把调用转发给 [canEditItem]
     *
     * 底行始终受保护
     *
     * @param location
     * @param slot
     * @param clicked
     * @param cursor
     * @param action
     *
     * @return
     */
    protected fun canEditItem(
        location: MenuClickLocation,
        slot: Int,
        clicked: ItemStack?,
        cursor: ItemStack?,
        action: InventoryAction
    ): Boolean {
        return this.canEditItem(slot)
    }

    /**
     * 返回你希望在菜单中允许编辑物品的
     * 槽位编号（如果你不想允许编辑
     * 整个容器窗口）。
     *
     * @param slot
     * @return
     */
    protected fun canEditItem(slot: Int): Boolean {
        return slot < this.getSize()!! - 9
    }

    /**
     * 返回应出现在给定槽位上的物品，
     * 你应在此处从数据文件或缓存加载物品。
     *
     * @param slot
     * @return
     */
    protected abstract fun getDropAt(slot: Int): ItemStack?

    // ------------------------------------------------------------------------------------------------------------
    // Handling clicking
    // ------------------------------------------------------------------------------------------------------------
    /*
	 * @see top.brmc.devlib.menu.Menu#onMenuClick(org.bukkit.entity.Player, int, org.bukkit.event.inventory.InventoryAction, org.bukkit.event.inventory.ClickType, org.bukkit.inventory.ItemStack, org.bukkit.inventory.ItemStack, boolean)
	 */
    override fun onMenuClick(
        player: Player,
        slot: Int,
        action: InventoryAction,
        clickType: ClickType,
        cursor: ItemStack?,
        clicked: ItemStack?,
        cancelled: Boolean
    ) {
        var clicked: ItemStack? = clicked
        if (this.canEditItem(slot) && slot < this.getSize()!! - 9) {
            // Call our handler
            clicked = this.onItemClick(slot, clickType, clicked)
            // Update item
            this.setItem(slot, clicked)
        }
    }

    /*
	 * @see top.brmc.devlib.menu.Menu#onMenuClick(org.bukkit.entity.Player, int, org.bukkit.inventory.ItemStack)
	 */
    protected override fun onMenuClick(player: Player, slot: Int, clicked: ItemStack?) {
        throw FoException("unsupported call")
    }

    /**
     * 点击给定槽位时自动调用，
     * 你可以在此编辑被点击的物品，或直接原样传递。
     *
     * @param slot
     * @param clickType
     * @param item
     * @return
     */
    protected open fun onItemClick(slot: Int, clickType: ClickType, item: ItemStack?): ItemStack? {
        return item
    }

    // ------------------------------------------------------------------------------------------------------------
    // Handling saving
    // ------------------------------------------------------------------------------------------------------------
    /*
	 * @see top.brmc.devlib.menu.Menu#onMenuClose(org.bukkit.entity.Player, org.bukkit.inventory.Inventory)
	 */
    protected override fun onMenuClose(player: Player, inventory: Inventory) {
        val items: StrictMap<Int, ItemStack?> = StrictMap()
        for (slot in 0..<this.getSize()!! - 9) if (this.canEditItem(slot)) {
            val item: ItemStack? = inventory.getItem(slot)
            items.put(slot, item)
        }
        this.onMenuClose(items)
    }

    /**
     * 需要保存映射中所有可编辑槽位时自动调用，
     * 映射按槽位存储其物品（可为 null）。
     *
     * @param items
     */
    protected abstract fun onMenuClose(items: StrictMap<Int, ItemStack?>)

    // ------------------------------------------------------------------------------------------------------------
    // Decoration
    // ------------------------------------------------------------------------------------------------------------
    /**
     * @see top.brmc.devlib.menu.Menu.getInfo
     */
    protected override fun getInfo(): Array<String> {
        return arrayOf<String>(
            "This menu allows you to drop",
            "items to this container.",
            "",
            "Simply &2drag and drop &7items",
            "from your inventory here."
        )
    }

    /**
     * 出于安全考虑，用来填充底栏的填充物品。
     */
    fun getBottomBarFillerItem(): ItemStack {
        return this.bottomBarFillerItem
    }

    /**
     * 出于安全考虑，用来填充底栏的填充物品。
     */
    fun setBottomBarFillerItem(bottomBarFillerItem: ItemStack) {
        this.bottomBarFillerItem = bottomBarFillerItem
    }
}
