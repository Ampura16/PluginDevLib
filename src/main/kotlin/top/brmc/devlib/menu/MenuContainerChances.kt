package top.brmc.devlib.menu

import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.MathUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.button.Button
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.menu.model.MenuClickLocation
import top.brmc.devlib.menu.model.MenuQuantity
import top.brmc.devlib.model.Tuple
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain

/**
 * 允许玩家向容器中放入物品并保存的菜单。
 *
 * 它还提供了为每个物品设置“几率”的方式。例如你可以
 * 将其用作自定义实体掉落表中的掉落几率。
 *
 * 建议你参照视频教程来实现它。我们在 mineacademy.org 的课程中
 * 提供完整的 GUI 培训。
 */
abstract class MenuContainerChances protected constructor(parent: Menu, returnMakesNewInstance: Boolean) :
    Menu(parent, returnMakesNewInstance), MenuQuantitable {
    /**
     * 出于安全考虑，用来填充底栏的填充物品。
     */
    private var bottomBarFillerItem: ItemStack = ItemCreator.of(CompMaterial.LIGHT_GRAY_STAINED_GLASS_PANE, " ").make()

    /**
     * 在此临时存储已编辑的掉落几率
     */
    private val editedDropChances: StrictMap<Int, Double> = StrictMap()

    /**
     * 用于切换菜单模式的按钮。
     */
    private val changeModeButton: Button

    /**
     * 此菜单当前所处的模式。
     */
    private var quantity: MenuQuantity = MenuQuantity.ONE

    /*
	 * The current menu mode stored here.
	 */
    private var mode: EditMode =
        EditMode.ITEM

    /**
     * 创建一个可以编辑放入物品几率的新菜单。
     *
     * @param parent
     */
    protected constructor(parent: Menu) : this(parent, false)

    /**
     * 创建一个可以编辑放入物品几率的新菜单。
     *
     * @param parent
     * @param startMode
     * @param returnMakesNewInstance
     */
    init {
        // Default the size to 3 rows (+ 1 bottom row is added automatically)
        this.setSize(9 * 3)
        this.changeModeButton = object : Button() {
            override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                val instance: MenuContainerChances = this@MenuContainerChances
                // Call event to properly save data early
                instance.onMenuClose(player, Remain.getTopInventoryFromOpenInventory(player))
                // Simulate mode chance in the menu
                /**
                 * 切换菜单模式并刷新其内容。
                 */
                instance.mode = this@MenuContainerChances.mode.next() ?: this@MenuContainerChances.mode
                instance.setTitle("&0Editing " + instance.mode.getKey())
                instance.restartMenu(null, false)
            }

            /**
             * 编译编辑模式按钮。
             */
            override fun getItem(): ItemStack {
                val chances: Boolean =
                    this@MenuContainerChances.mode == EditMode.CHANCE
                return ItemCreator.of(
                    if (chances) CompMaterial.GOLD_NUGGET else CompMaterial.CHEST,
                    "Editing " + this@MenuContainerChances.mode.getKey(),
                    "",
                    "&7Click to edit " + (this@MenuContainerChances.mode.next()?.getKey()?.lowercase() ?: "") + "."
                ).glow(chances).make()
            }
        }
    }

    /**
     * @see top.brmc.devlib.menu.MenuQuantitable.getQuantityButtonPosition
     */
    override fun getQuantityButtonPosition(): Int {
        return if (this.mode == EditMode.ITEM) -1 else super.getQuantityButtonPosition()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Getting items
    // ------------------------------------------------------------------------------------------------------------
    /**
     * @see top.brmc.devlib.menu.MenuQuantitable.allowDecimalQuantities
     */
    override fun allowDecimalQuantities(): Boolean {
        return false
    }

    /*
	 * @see top.brmc.devlib.menu.Menu#getItemAt(int)
	 */
    override fun getItemAt(slot: Int): ItemStack? {
        if (slot == this.getChangeModeButtonPosition()) return this.changeModeButton.getItem()
        val customDrop: ItemStack? = this.getDropAt(slot)
        if (customDrop != null) {
            if (this.mode == EditMode.ITEM || !this.canEditItem(slot)) return customDrop
            val dropChance: Double =
                if (this.mode == EditMode.ITEM) this.getDropChance(slot) else this.editedDropChances.getOrDefault(
                    slot,
                    this.getDropChance(slot)
                )!!
            val level: String = MathUtil.formatTwoDigits(100 * dropChance) + "%"
            return this.addLevelToItem(customDrop, level)
        }
        if (slot > this.getSize()!! - 9) return this.bottomBarFillerItem
        return NO_ITEM
    }

    /**
     * 返回 [changeModeButton] 的位置，默认为 (getSize() - 4)
     *
     * @return
     */
    protected fun getChangeModeButtonPosition(): Int {
        return this.getSize()!! - 2
    }

    /**
     * @see top.brmc.devlib.menu.MenuQuantitable.getLevelLoreLabel
     */
    override fun getLevelLoreLabel(): String {
        return "Drop chance"
    }

    /**
     * @see top.brmc.devlib.menu.MenuQuantitable.quantitiesArePercents
     */
    override fun quantitiesArePercents(): Boolean {
        return true
    }

    /**
     * 返回应出现在给定槽位上的物品，
     * 你应在此处从数据文件或缓存加载物品。
     *
     * @param slot
     * @return
     */
    protected abstract fun getDropAt(slot: Int): ItemStack?

    /**
     * 在此返回从磁盘或缓存加载的物品掉落几率。
     *
     * @param slot
     * @return
     */
    protected abstract fun getDropChance(slot: Int): Double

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
        if (this.mode == EditMode.CHANCE) return false
        if (location !== MenuClickLocation.MENU && action !== InventoryAction.MOVE_TO_OTHER_INVENTORY) return true
        if (!this.canEditItem(location, slot, clicked, cursor, action)) return false
        return slot < this.getSize()!! - 9
    }

    /**
     * 对希望玩家可以编辑的槽位返回 true。
     * 默认允许玩家编辑底栏以上的任何内容。
     *
     * 此方法由 [isActionAllowed] 调用，
     * 默认会把调用转发给 [canEditItem]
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
     * 如果你希望用户可以编辑除底栏以外所有物品的几率，
     * 这里直接始终返回 true 即可。
     *
     * @param slot
     * @return
     */
    protected fun canEditItem(slot: Int): Boolean {
        return true
    }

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
        click: ClickType,
        cursor: ItemStack?,
        clicked: ItemStack?,
        cancelled: Boolean
    ) {
        if (this.mode == EditMode.CHANCE && this.canEditItem(slot) && slot < this.getSize()!! - 9) {
            // Prevent exploiting chances menu holding an item
            if (clicked == null) return
            val chance: Double = this.editedDropChances.getOrDefault(slot, this.getDropChance(slot))!!
            val next: Double = this.getNextQuantityDouble(click)
            val newChance: Double = MathUtil.range(chance + next, 0.0, 1.0)
            // Save drop chance
            this.editedDropChances.override(slot, newChance)
            // Update item
            this.setItem(slot, this.getItemAt(slot))
        }
    }

    /*
	 * @see top.brmc.devlib.menu.Menu#onMenuClick(org.bukkit.entity.Player, int, org.bukkit.inventory.ItemStack)
	 */
    protected override fun onMenuClick(player: Player, slot: Int, clicked: ItemStack?) {
        throw FoException("unsupported call")
    }

    // ------------------------------------------------------------------------------------------------------------
    // Handling saving
    // ------------------------------------------------------------------------------------------------------------
    /*
	 * @see top.brmc.devlib.menu.Menu#onMenuClose(org.bukkit.entity.Player, org.bukkit.inventory.Inventory)
	 */
    protected override fun onMenuClose(player: Player, inventory: Inventory) {
        val items: StrictMap<Int, Tuple<ItemStack, Double>?> = StrictMap()
        for (slot in 0..<this.getSize()!! - 9) {
            var placed: Boolean = false
            if (this.canEditItem(slot)) {
                val item: ItemStack? =
                    if (this.mode == EditMode.ITEM) inventory.getItem(slot) else this.getDropAt(
                        slot
                    )
                val dropChance: Double = this.editedDropChances.getOrDefault(slot, this.getDropChance(slot))!!
                if (item != null && !CompMaterial.isAir(item)) {
                    Valid.checkNotNull(dropChance, "Drop chances cannot be null on slot " + slot + " for " + item)
                    items.put(slot, Tuple(item, dropChance))
                    placed = true
                }
            }
            if (!placed) items.put(slot, null)
        }
        this.onMenuClose(items)
    }

    /**
     * 需要保存映射中所有可编辑槽位时自动调用，
     * 映射按槽位存储其物品（可为 null）及新的掉落几率
     *
     * @param items
     */
    protected abstract fun onMenuClose(items: StrictMap<Int, Tuple<ItemStack, Double>?>)

    // ------------------------------------------------------------------------------------------------------------
    // Decoration
    // ------------------------------------------------------------------------------------------------------------
    /**
     * @see top.brmc.devlib.menu.Menu.getInfo
     */
    protected override fun getInfo(): Array<String> {
        if (this.mode == EditMode.ITEM) return arrayOf<String>(
            "This menu allows you to drop",
            "items to this container.",
            "",
            "Simply &2drag and drop &7items",
            "from your inventory here."
        )
        else return arrayOf<String>(
            "This menu allows you to edit drop",
            "chances for items in this container.",
            "",
            "&2Right or left click &7on items",
            "to adjust their drop chance."
        )
    }

    // ------------------------------------------------------------------------------------------------------------
    // Classes
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 菜单编辑模式
     */
    enum class EditMode(key: String) {
        /**
         * 允许玩家向菜单容器中放入物品，
         * 例如 Boss 死亡时应掉落的物品。
         */
        ITEM("Items"),

        /**
         * 允许玩家编辑其放入容器的每个物品的
         * 掉落几率，例如 Boss 死亡时
         * 掉落每个物品的可能性。
         */
        CHANCE("Drop Chances");

        /**
         * 本地化键。
         */
        private val key: String

        /**
         * 获取用于刷新菜单的下一个模式。
         *
         * @return
         */
        internal fun next(): EditMode? {
            return Common.getNext(this, entries.toTypedArray(), true)
        }

        init {
            this.key = key
        }

        fun getKey(): String {
            return this.key
        }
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

    /**
     * 此菜单当前所处的模式。
     */
    override fun getQuantity(): MenuQuantity {
        return this.quantity
    }

    /**
     * 此菜单当前所处的模式。
     */
    override fun setQuantity(quantity: MenuQuantity) {
        this.quantity = quantity
    }

    protected fun getMode(): EditMode {
        return this.mode
    }
}
