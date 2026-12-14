package top.brmc.devlib.menu

import java.util.ArrayList
import java.util.Arrays
import java.util.HashMap
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.MathUtil
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.button.Button
import top.brmc.devlib.menu.model.InventoryDrawer
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 自动支持分页的高级物品列表菜单
 *
 * @param T 每页所包含的条目类型
 */
abstract class MenuPagged<T> private constructor(
    pageSize: Int?,
    parent: Menu?,
    slots: MutableList<Int>?,
    items: Iterable<T>,
    returnMakesNewInstance: Boolean
) : Menu(parent, returnMakesNewInstance) {
    /**
     * 当前页物品所在的槽位
     */
    private val slots: MutableList<Int>

    /**
     * 被遍历的原始条目
     */
    private val items: Iterable<T>

    /**
     * 页面大小，会覆盖根据物品数量自动调整菜单大小的
     * 自动分页系统
     */
    private val manualPageSize: Int?

    /**
     * 按页码存放的页面，每页包含一个条目列表
     */
    private val pages: MutableMap<Int, MutableList<T>> = HashMap()

    /**
     * 当前页
     */
    private var currentPage: Int = 1

    /**
     * 自动生成的下一页按钮
     */
    private lateinit var nextButton: Button

    /**
     * 自动生成的“前往上一页”按钮
     */
    private lateinit var prevButton: Button

    /**
     * 创建自动确定页面大小的新分页菜单
     *
     * @param items
     */
    protected constructor(vararg items: T) : this(null, null, null, Arrays.asList(*items), false) {
        if (items == null) {
            throw NullPointerException("items is marked non-null but is null")
        }
    }

    /**
     * 创建自动确定页面大小的新分页菜单
     *
     * @param items 页面条目
     */
    protected constructor(items: Iterable<T>) : this(null, null, null, items, false)

    /**
     * 创建自动确定页面大小的新分页菜单
     *
     * @param parent 父菜单
     * @param items  页面条目
     */
    protected constructor(parent: Menu?, vararg items: T) : this(
        null,
        parent,
        null,
        Arrays.asList(*items),
        false
    ) {
        if (items == null) {
            throw NullPointerException("items is marked non-null but is null")
        }
    }

    /**
     * 创建自动确定页面大小的新分页菜单
     *
     * @param parent 父菜单
     * @param items  页面条目
     */
    protected constructor(parent: Menu?, items: Iterable<T>) : this(null, parent, null, items, false)

    /**
     * 创建自动确定页面大小的新分页菜单
     *
     * @param slots  每页放置条目的槽位
     * @param items  页面条目
     */
    protected constructor(slots: MutableList<Int>?, items: Iterable<T>) : this(null, null, slots, items, false)

    /**
     * 创建自动确定页面大小的新分页菜单
     *
     * @param parent 父菜单
     * @param slots  每页放置条目的槽位
     * @param items  页面条目
     */
    protected constructor(parent: Menu?, slots: MutableList<Int>?, items: Iterable<T>) : this(
        null,
        parent,
        slots,
        items,
        false
    )

    /**
     * 创建新的分页菜单
     *
     * @param parent 父菜单
     * @param items  页面条目
     * @param returnMakesNewInstance
     */
    protected constructor(parent: Menu?, items: Iterable<T>, returnMakesNewInstance: Boolean) : this(
        null,
        parent,
        null,
        items,
        returnMakesNewInstance
    )

    /**
     * 创建新的分页菜单
     *
     * @param parent 父菜单
     * @param slots  每页放置条目的槽位
     * @param items  页面条目
     * @param returnMakesNewInstance
     */
    protected constructor(
        parent: Menu?,
        slots: MutableList<Int>?,
        items: Iterable<T>,
        returnMakesNewInstance: Boolean
    ) : this(null, parent, slots, items, returnMakesNewInstance)

    /**
     * 创建新的分页菜单
     *
     * @param pageSize 菜单大小，须为 9 的倍数（注意我们已经额外
     * 添加了 1 行）
     * @param items    页面条目
     */
    protected constructor(pageSize: Int, vararg items: T) : this(
        pageSize,
        null,
        null,
        Arrays.asList(*items),
        false
    ) {
        if (items == null) {
            throw NullPointerException("items is marked non-null but is null")
        }
    }

    /**
     * 创建新的分页菜单
     *
     * @param pageSize 菜单大小，须为 9 的倍数（注意我们已经额外
     * 添加了 1 行）
     * @param items    页面条目
     */
    protected constructor(pageSize: Int, items: Iterable<T>) : this(pageSize, null, null, items, false)

    /**
     * 创建新的分页菜单
     *
     * @param pageSize 菜单大小，须为 9 的倍数（注意我们已经额外
     * 添加了 1 行）
     * @param items    页面条目
     */
    protected constructor(pageSize: Int, slots: MutableList<Int>?, items: Iterable<T>) : this(
        pageSize,
        null,
        slots,
        items,
        false
    )

    /**
     * 创建新的分页菜单
     *
     * @param pageSize 菜单大小，须为 9 的倍数（注意我们已经额外
     * 添加了 1 行）
     * @param parent   父菜单
     * @param items    页面条目
     */
    protected constructor(pageSize: Int, parent: Menu?, vararg items: T) : this(
        pageSize,
        parent,
        null,
        Arrays.asList(*items),
        false
    ) {
        if (items == null) {
            throw NullPointerException("items is marked non-null but is null")
        }
    }

    /**
     * 创建新的分页菜单
     *
     * @param pageSize 菜单大小，须为 9 的倍数（注意我们已经额外
     * 添加了 1 行）
     * @param parent   父菜单
     * @param items    页面条目
     */
    protected constructor(pageSize: Int, parent: Menu?, items: Iterable<T>) : this(
        pageSize,
        parent,
        null,
        items,
        false
    )

    /**
     * 创建新的分页菜单
     *
     * @param pageSize
     * @param parent
     * @param items
     * @param returnMakesNewInstance
     */
    protected constructor(
        pageSize: Int,
        parent: Menu?,
        items: Iterable<T>,
        returnMakesNewInstance: Boolean
    ) : this(pageSize, parent, null, items, returnMakesNewInstance)

    /**
     * 创建新的分页菜单
     *
     * @param pageSize               菜单大小，须为 9 的倍数（注意我们已经额外
     * 添加了 1 行）
     * @param slots                  每页放置条目的槽位
     * @param parent                 父菜单
     * @param items                  页面条目
     * @param returnMakesNewInstance 返回父菜单时是否应重新实例化父菜单？
     */
    init {
        this.slots = if (slots != null) slots else ArrayList()
        this.items = items
        this.manualPageSize = pageSize
        this.calculatePages()
        this.setButtons()
    }

    /*
	 * Recalculate pages
	 */
    @Suppress("UNCHECKED_CAST")
    private fun calculatePages() {
        val items: Int = this.getItemAmount(this.items)
        val autoPageSize: Int
        if (this.slots.isEmpty()) {
            autoPageSize = this.manualPageSize
                ?: (if (items <= 9) 9 * 1 else if (items <= 9 * 2) 9 * 2 else if (items <= 9 * 3) 9 * 3 else if (items <= 9 * 4) 9 * 4 else 9 * 5)
            for (i in 0..<autoPageSize) this.slots.add(i)
            this.setSize(9 + autoPageSize)
        } else autoPageSize = this.slots.size
        this.pages.clear()
        this.pages.putAll(Common.fillPages(autoPageSize, this.items) as MutableMap<Int, MutableList<T>>)
    }

    @SuppressWarnings("unused")
    private fun getItemAmount(pages: Iterable<T>): Int {
        var amount: Int = 0
        for (t in pages) amount++
        return amount
    }

    // Render the next/prev buttons
    private fun setButtons() {
        // Set previous button
        this.prevButton = if (this.canShowPreviousButton()) this.formPreviousButton() else Button.makeEmpty()
        // Set next page button
        this.nextButton = if (this.canShowNextButton()) this.formNextButton() else Button.makeEmpty()
    }

    /**
     * 默认情况下，至少有 2 页时返回 true，
     * 可覆盖以实现自定义功能。
     *
     * @return
     */
    protected fun canShowPreviousButton(): Boolean {
        return this.pages.size > 1
    }

    /**
     * 默认情况下，至少有 2 页时返回 true，
     * 可覆盖以实现自定义功能。
     *
     * @return
     */
    protected fun canShowNextButton(): Boolean {
        return this.pages.size > 1
    }

    /**
     * 返回用于显示上一页的按钮，
     * 可覆盖以自定义。
     *
     * @return
     */
    fun formPreviousButton(): Button {
        return object : Button() {
            val canGo: Boolean = getCurrentPage() > 1

            override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                if (this.canGo) setCurrentPage(MathUtil.range(getCurrentPage() - 1, 1, getPages().size))
            }

            override fun getItem(): ItemStack {
                val previousPage: Int = getCurrentPage() - 1
                return ItemCreator.of(if (this.canGo) getActivePageButton() else getInactivePageButton())
                    .name(
                        if (previousPage == 0) SimpleLocalization.Menu.PAGE_FIRST else SimpleLocalization.Menu.PAGE_PREVIOUS.replace(
                            "{page}",
                            previousPage.toString()
                        )
                    ).make()
            }
        }
    }

    /**
     * 返回用于显示下一页的按钮，
     * 可覆盖以自定义。
     *
     * @return
     */
    fun formNextButton(): Button {
        return object : Button() {
            val canGo: Boolean = getCurrentPage() < getPages().size

            override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                if (this.canGo) setCurrentPage(MathUtil.range(getCurrentPage() + 1, 1, getPages().size))
            }

            override fun getItem(): ItemStack {
                val lastPage: Boolean = getCurrentPage() == getPages().size
                return ItemCreator.of(if (this.canGo) getActivePageButton() else getInactivePageButton())
                    .name(
                        if (lastPage) SimpleLocalization.Menu.PAGE_LAST else SimpleLocalization.Menu.PAGE_NEXT.replace(
                            "{page}",
                            (getCurrentPage() + 1).toString()
                        )
                    ).make()
            }
        }
    }

    /**
     * 显示当前页的物品
     *
     * @param currentPage
     */
    protected fun setCurrentPage(currentPage: Int) {
        this.currentPage = currentPage
        this.updatePage()
    }

    // Reinits the menu and plays the anvil sound
    private fun updatePage() {
        this.setButtons()
        this.restartMenu()
        val viewer: Player? = this.getViewer()
        if (viewer != null) getSound()?.play(viewer)
        PlayerUtil.updateInventoryTitle(this.getViewer()!!, this.getTitleWithPageNumbers())
    }

    /**
     * 获取标题和页码
     *
     * @return
     */
    fun getTitleWithPageNumbers(): String {
        val canAddNumbers: Boolean = this.addPageNumbers() && this.pages.size > 1
        return "&0" + this.getTitle() + (if (canAddNumbers) " &8" + this.currentPage + "/" + this.pages.size else "")
    }

    /**
     * 自动在标题前加上页码
     *
     * 可覆盖以实现自定义的最终处理，但
     * 请务必调用 super 方法，否则不会在
     * [InventoryDrawer] 中设置标题
     *
     * @param
     */
    protected override fun onPreDisplay(drawer: InventoryDrawer) {
        drawer.setTitle(this.getTitleWithPageNumbers())
        this.onPostDisplay(drawer)
    }

    /**
     * 菜单重启时重新加载页面
     */
    override fun onRestartInternal() {
        this.calculatePages()
    }

    /**
     * 在菜单显示之前调用
     *
     * @param drawer
     */
    protected open fun onPostDisplay(drawer: InventoryDrawer) {
    }

    /**
     * 返回某页上某个条目的 [ItemStack] 表示
     *
     * 使用 [ItemCreator] 可以轻松创建。
     *
     * @param item 给定对象，例如 Arena
     * @return 物品堆，例如带有竞技场名称的钻石剑
     */
    protected abstract fun convertToItemStack(item: T): ItemStack

    /**
     * 条目被点击时自动调用
     *
     * @param player 点击的玩家
     * @param item   被点击的条目
     * @param click  点击类型
     */
    protected abstract fun onPageClick(player: Player, item: T, click: ClickType)

    /**
     * 若希望系统在标题后添加“页码/总页数”后缀则返回 true，
     * 默认为 true
     *
     * @return
     */
    protected fun addPageNumbers(): Boolean {
        return true
    }

    /**
     * 返回是否完全没有条目
     *
     * @return
     */
    protected fun isEmpty(): Boolean {
        return this.pages.isEmpty() || this.pages.get(0)!!.isEmpty()
    }

    /**
     * 自动从实际页面获取正确的物品，包括
     * 上一页/下一页按钮
     *
     * 覆盖此方法时，务必调用 super.getItemAt，否则
     * 此菜单将不会生成页面和导航按钮
     *
     * @param slot 槽位
     * @return 物品，或 null
     */
    override fun getItemAt(slot: Int): ItemStack? {
        if (this.slots.contains(slot) && this.slots.indexOf(slot) < this.getCurrentPageItems().size) {
            val `object`: T = this.getCurrentPageItems().get(this.slots.indexOf(slot))
            if (`object` != null) return this.convertToItemStack(`object`)
        }
        if (slot == this.getPreviousButtonPosition()) return this.prevButton.getItem()
        if (slot == this.getNextButtonPosition()) return this.nextButton.getItem()
        return null
    }

    /**
     * 覆盖以修改上一页按钮的位置，
     * 默认为“菜单大小 - 6”
     *
     * @return
     */
    protected fun getPreviousButtonPosition(): Int {
        return this.getSize()!! - 6
    }

    /**
     * 覆盖以修改下一页按钮的位置，
     * 默认为“菜单大小 - 4”
     *
     * @return
     */
    protected fun getNextButtonPosition(): Int {
        return this.getSize()!! - 4
    }

    /**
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
        if (this.slots.contains(slot) && this.slots.indexOf(slot) < this.getCurrentPageItems().size) {
            val obj: T = this.getCurrentPageItems().get(this.slots.indexOf(slot))
            if (obj != null) {
                val prevType: InventoryType = Remain.invokeOpenInventoryMethod(player, "getType")
                this.onPageClick(player, obj, click)
                if (prevType === Remain.invokeOpenInventoryMethod(player, "getType")) {
                    val topInventory: Inventory = Remain.getTopInventoryFromOpenInventory(player)
                    topInventory.setItem(slot, this.getItemAt(slot))
                }
            }
        }
    }

    /*
	 * Call our title method instead of getTitle
	 */
    override fun animateTitle(title: String) {
        if (isTitleAnimationEnabled()) PlayerUtil.updateInventoryTitle(
            this,
            this.getViewer()!!,
            title,
            this.getTitleWithPageNumbers(),
            getTitleAnimationDurationTicks()
        )
    }

    // Do not allow override
    override fun onButtonClick(player: Player, slot: Int, action: InventoryAction, click: ClickType, button: Button) {
        super.onButtonClick(player, slot, action, click, button)
    }

    // Do not allow override
    public override fun onMenuClick(player: Player, slot: Int, clicked: ItemStack?) {
        throw FoException("Simplest click unsupported")
    }

    // Get all items in a page
    private fun getCurrentPageItems(): MutableList<T> {
        Valid.checkBoolean(
            this.pages.containsKey(this.currentPage - 1),
            "The menu has only " + this.pages.size + " pages, not " + this.currentPage + "!"
        )
        return this.pages.get(this.currentPage - 1)!!
    }

    /**
     * 当前页物品所在的槽位
     */
    fun getSlots(): MutableList<Int> {
        return this.slots
    }

    /**
     * 按页码存放的页面，每页包含一个条目列表
     */
    fun getPages(): MutableMap<Int, MutableList<T>> {
        return this.pages
    }

    /**
     * 当前页
     */
    fun getCurrentPage(): Int {
        return this.currentPage
    }

    companion object {
        /**
         * 激活状态翻页按钮的材质，用于可以点击的上一页/下一页按钮
         * （例如可以前往下一页/上一页时）
         *
         * 默认为黄绿色染料
         */
        private var activePageButton: CompMaterial = CompMaterial.LIME_DYE

        /**
         * 未激活状态翻页按钮的材质，用于无法点击的上一页/下一页
         * 按钮（即在第一页/最后一页时）
         *
         * 默认为灰色染料
         */
        private var inactivePageButton: CompMaterial = CompMaterial.GRAY_DYE

        /**
         * 激活状态翻页按钮的材质，用于可以点击的上一页/下一页按钮
         * （例如可以前往下一页/上一页时）
         *
         * 默认为黄绿色染料
         */
        @JvmStatic
        fun getActivePageButton(): CompMaterial {
            return activePageButton
        }

        /**
         * 激活状态翻页按钮的材质，用于可以点击的上一页/下一页按钮
         * （例如可以前往下一页/上一页时）
         *
         * 默认为黄绿色染料
         */
        @JvmStatic
        fun setActivePageButton(activePageButton: CompMaterial) {
            MenuPagged.activePageButton = activePageButton
        }

        /**
         * 未激活状态翻页按钮的材质，用于无法点击的上一页/下一页
         * 按钮（即在第一页/最后一页时）
         *
         * 默认为灰色染料
         */
        @JvmStatic
        fun getInactivePageButton(): CompMaterial {
            return inactivePageButton
        }

        /**
         * 未激活状态翻页按钮的材质，用于无法点击的上一页/下一页
         * 按钮（即在第一页/最后一页时）
         *
         * 默认为灰色染料
         */
        @JvmStatic
        fun setInactivePageButton(inactivePageButton: CompMaterial) {
            MenuPagged.inactivePageButton = inactivePageButton
        }
    }
}
