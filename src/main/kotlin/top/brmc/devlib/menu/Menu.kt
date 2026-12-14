package top.brmc.devlib.menu

import java.lang.reflect.Field
import java.util.ArrayList
import java.util.Arrays
import java.util.HashMap
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.metadata.FixedMetadataValue
import top.brmc.devlib.Common
import top.brmc.devlib.ItemUtil
import top.brmc.devlib.Messenger
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.constants.FoConstants
import top.brmc.devlib.event.MenuCloseEvent
import top.brmc.devlib.event.MenuOpenEvent
import top.brmc.devlib.exception.EventHandledException
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.button.Button
import top.brmc.devlib.menu.button.Button.DummyButton
import top.brmc.devlib.menu.button.ButtonReturnBack
import top.brmc.devlib.menu.button.StartPosition
import top.brmc.devlib.menu.button.annotation.Position
import top.brmc.devlib.menu.model.InventoryDrawer
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.menu.model.MenuClickLocation
import top.brmc.devlib.model.SimpleRunnable
import top.brmc.devlib.model.SimpleSound
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.CompSound
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization
import org.bukkit.event.inventory.InventoryClickEvent

/**
 * Menu 的核心类，表示一个简单菜单。
 *
 * 这是所有带菜单的插件推荐使用的菜单类。它支持
 * 父菜单、返回按钮，以及向用户说明菜单用途的
 * 信息按钮。
 *
 * 入门方法：在你的菜单类中放置 final 的 [Button] 字段，并
 * 在构造器中实例化它们。它们会被自动注册为可点击按钮。
 * 要渲染它们，请重写 [getItemAt]，让它们
 * 在你期望的位置返回。
 */
abstract class Menu @JvmOverloads protected constructor(
    /**
     * 父菜单
     */
    private val parent: Menu? = null, returnMakesNewInstance: Boolean = false
) {
    // --------------------------------------------------------------------------------
    // Actual class
    // --------------------------------------------------------------------------------
    /**
     * 此菜单中自动注册的按钮（通过反射）
     */
    private val registeredButtons: MutableMap<Button, Position?> = HashMap()
    private val registeredButtonPositions: MutableMap<Int, Button> = HashMap()

    /**
     * 手动注册的按钮列表，适用于你不想将它们存储为字段的情况。
     */
    private val buttons: MutableList<Button> = ArrayList()

    /**
     * 负责扫描类并使按钮生效的
     * 注册器
     */
    private var buttonsRegistered: Boolean = false

    /**
     * 返回上一菜单的按钮，没有则为 null
     */
    private val returnButton: Button
    // --------------------------------------------------------------------------------
    // Other constructors
    // --------------------------------------------------------------------------------
    /**
     * 菜单的背包标题，支持 & 颜色代码
     */
    private var title: String = "&0Menu"

    /**
     * 菜单的大小
     */
    private var size: Int? = 9 * 3

    /**
     * 此菜单的查看者，在调用 [displayTo] 之前为 null
     */
    private var viewer: Player? = null

    /**
     * 调试选项：将空位渲染为可见槽位 id 的玻璃板
     */
    private var slotNumbersVisible: Boolean = false

    /**
     * 单向布尔值，表示此菜单至少已打开过一次
     */
    private var opened: Boolean = false

    /**
     * 是否允许在菜单物品上 Shift 点击。
     * 默认返回 false。
     */
    private var allowShift: Boolean = false

    /**
     * 特殊按钮，仅当此菜单为 [MenuQuantitable] 时注册
     */
    
    private val quantityButton: Button

    /**
     * 创建一个带父菜单、大小为 9*3 的新菜单
     *
     * 建议你在构造器中通过调用 [setTitle] 和
     * [setSize] 修改此菜单的大小和标题
     *
     * 注意：此菜单的 [getViewer] 此时仍为 null！
     *
     * @param parent                 父菜单
     * @param returnMakesNewInstance 返回父菜单时是否重新实例化
     * 父菜单？
     */
    /**
     * 创建一个带父菜单、大小为 9*3 的新菜单
     *
     * 建议你在构造器中通过调用 [setTitle] 和
     * [setSize] 修改此菜单的大小和标题
     *
     * 注意：此菜单的 [getViewer] 此时仍为 null！
     *
     * @param parent 父菜单
     */
    /**
     * 创建一个没有父菜单、大小为 9*3 的新菜单
     *
     * 建议你在构造器中通过调用 [setTitle] 和
     * [setSize] 修改此菜单的大小和标题
     *
     * 注意：此菜单的 [getViewer] 此时仍为 null！
     */
    init {
        this.returnButton = if (parent != null) ButtonReturnBack(parent, returnMakesNewInstance) else Button.makeEmpty()
        this.quantityButton =
            if (this is MenuQuantitable) (this as MenuQuantitable).getQuantityButton(this) else Button.makeEmpty()
    }

    // --------------------------------------------------------------------------------
    // Reflection to make life easier
    // --------------------------------------------------------------------------------
    /**
     * 手动向此菜单注册按钮，按钮无需是字段。
     *
     * 不要用于作为字段的按钮，字段按钮会自动注册
     *
     * @param button
     */
    protected fun registerButton(button: Button) {
        Valid.checkBoolean(
            button.getSlot() !== -1,
            "When calling registerButton, you must set the slot of the button either in the constructor or by overriding Button#getSlot()!"
        )
        this.buttons.add(button)
    }

    /**
     * 扫描此菜单所继承的菜单类并注册按钮
     */
    fun registerButtons() {
        this.registeredButtons.clear()
        // Register buttons explicitly given
        run {
            val buttons: MutableList<Button>? = this.getButtonsToAutoRegister()
            if (buttons != null) {
                val buttonsRemapped: MutableMap<Button, Position?> = HashMap()
                for (button in buttons) buttonsRemapped.put(button, null)
                this.registeredButtons.putAll(buttonsRemapped)
            }
        }
        // Register buttons from the list
        run {
            for (button in this.buttons) this.registeredButtons.put(button, null)
        }
        // Register buttons declared as fields
        run {
            var lookup: Class<*> = this.javaClass
            do for (f in lookup.getDeclaredFields()) this.registerButton0(f)
            while (Menu::class.java.isAssignableFrom(lookup.getSuperclass().also { lookup = it }))
        }
    }

    // Scans the class and register fields that extend Button class
    private fun registerButton0(field: Field) {
        field.setAccessible(true)
        val type: Class<*> = field.getType()
        if (Button::class.java.isAssignableFrom(type)) {
            val button: Button = ReflectionUtil.getFieldContent(field, this) as Button
            Valid.checkNotNull(button, "Null button field named " + field.getName() + " in " + this)
            val position: Position? = field.getAnnotation(Position::class.java)
            this.registeredButtons.put(button, position)
        } else if (Array<Button>::class.java.isAssignableFrom(type)) throw FoException("Button[] is no longer supported in menu for " + this.javaClass)
    }

    /*
	 * Utility method to register buttons if they yet have not been registered
	 *
	 * This method will only register them once until the server is reset
	 */
    private fun registerButtonsIfHasnt() {
        if (!this.buttonsRegistered) {
            this.registerButtons()
            this.buttonsRegistered = true
        }
    }

    /**
     * 返回应手动注册的按钮列表。
     *
     * 注意：你类中的按钮字段会自动注册，不要将它们
     * 添加到这里
     *
     * @return 按钮列表，默认为 null
     */
    protected open fun getButtonsToAutoRegister(): MutableList<Button>? {
        return null
    }

    /**
     * 尝试查找与给定物品堆图标相同的按钮。
     *
     * @param fromItem 要比较的物品堆
     * @return 按钮，未找到则为 null
     */
    
    @Deprecated(
        """请改用 Position 注解或 Button#getSlot，因为按物品比较时，若按钮与某个生存模式物品
	              具有相同的物品和元数据，可能会把该物品当作按钮返回"""
    )
    fun getButton(fromItem: ItemStack): Button? {
        this.registerButtonsIfHasnt()
        for (entry in this.registeredButtons.entries) {
            val button: Button = entry.key
            val position: Position? = entry.value
            Valid.checkNotNull(button, "Menu button is null at " + this.javaClass.getSimpleName())
            if (position == null && button.getSlot() === -1 && ItemUtil.isSimilar(
                    fromItem,
                    button.getItem()
                )
            ) return button
        }
        return null
    }

    /**
     * 根据 [Position] 注解或 [Button.getSlot] 返回某个槽位上的按钮
     *
     * @param slot
     * @return
     */
    
    fun getButton(slot: Int): Button? {
        this.registerButtonsIfHasnt()
        // Cannot put Button#getSlot into registeredButtonPositions because it can be dynamically set each time the menu is opened
        for (button in this.registeredButtons.keys) {
            Valid.checkNotNull(button, "Menu button is null at " + this.javaClass.getSimpleName())
            if (button.getSlot() !== -1 && button.getSlot() === slot) return button
        }
        return this.registeredButtonPositions.get(slot)
    }

    /**
     * 返回此菜单的新实例
     *
     * 某些情况下你必须重写此方法
     *
     * @return 新实例，或 null
     * @throws FoException 若无法创建新实例，例如菜单的构造器
     * 需要参数时
     */
    open fun newInstance(): Menu {
        try {
            return ReflectionUtil.instantiate(this.javaClass)
        } catch (t: Throwable) {
            try {
                val parent: Any = this.javaClass.getMethod("getParent").invoke(this.javaClass)
                if (parent != null) return ReflectionUtil.instantiate(this.javaClass, parent)
            } catch (tt: Throwable) {
            }
            t.printStackTrace()
        }
        throw FoException(
            this.javaClass
                .getSimpleName() + " lacks newInstance() method! Store your constructor parameters as fields, " + "override the method and return a new instance using fields as paramteres here. Example: https://i.imgur.com/5mqJ2nD.png"
        )
    }

    // --------------------------------------------------------------------------------
    // Rendering the menu
    // --------------------------------------------------------------------------------
    /**
     * 向玩家显示此菜单
     *
     * @param player 玩家
     */
    fun displayTo(player: Player) {
        Valid.checkNotNull(this.size, "Size not set in " + this + " (call setSize in your constructor)")
        Valid.checkNotNull(this.title, "Title not set in " + this + " (call setTitle in your constructor)")
        if (MinecraftVersion.olderThan(V.v1_5)) {
            val error: String = "Displaying menus require Minecraft 1.5.2 or greater."
            if (Messenger.ENABLED) Messenger.error(player, error)
            else Common.tell(player, error)
            return
        }
        this.viewer = player
        this.registerButtonsIfHasnt()
        // Draw the menu
        val drawer: InventoryDrawer = InventoryDrawer.of(this.size!!, this.title)
        // Allocate items
        this.compileItems().forEach({ slot, item -> drawer.setItem(slot, item) })
        // Allow last minute modifications
        this.onPreDisplay(drawer)
        // Render empty slots as slot numbers if enabled
        this.debugSlotNumbers(drawer)
        // Call event after items have been set to allow to get them
        if (!Common.callEvent(MenuOpenEvent(this, drawer, player))) return
        // Prevent menu in conversation
        if (player.isConversing()) {
            player.sendRawMessage(Common.colorize(SimpleLocalization.Menu.CANNOT_OPEN_DURING_CONVERSATION))
            return
        }
        // Play the pop sound
        sound?.play(player)
        // Register previous menu if exists
        run {
            val previous: Menu? = getMenu(player)
            if (previous != null) player.setMetadata(
                FoConstants.NBT.TAG_MENU_PREVIOUS,
                FixedMetadataValue(SimplePlugin.getInstance(), previous)
            )
        }
        // Register current menu
        Common.runLater(1, {
            try {
                this.onDisplay(drawer, player)
            } catch (t: Throwable) {
                Common.error(t, "Error opening menu " + this@Menu)
                return@runLater
            }
            player.setMetadata(
                FoConstants.NBT.TAG_MENU_CURRENT,
                FixedMetadataValue(SimplePlugin.getInstance(), this@Menu)
            )
            this.opened = true
            this.onPostDisplay(player)
        })
    }

    /**
     * 将所有空槽位设为浅灰色玻璃板；若 [slotNumbersVisible] 为 true，
     * 则在已有物品的描述中添加槽位编号
     *
     * @param drawer
     */
    private fun debugSlotNumbers(drawer: InventoryDrawer) {
        if (this.slotNumbersVisible) for (slot in 0..<drawer.getSize()) {
            val item: ItemStack? = drawer.getItem(slot)
            if (item == null) drawer.setItem(
                slot,
                ItemCreator.of(CompMaterial.LIGHT_GRAY_STAINED_GLASS_PANE, "Slot " + slot).make()
            )
        }
    }

    /**
     * 在菜单显示之前、所有物品都已绘制之后
     * 自动调用
     *
     * 可重写以进行最后时刻的自定义修改
     *
     * @param drawer 绘制器
     */
    protected open fun onPreDisplay(drawer: InventoryDrawer) {
    }

    /**
     * 在菜单向玩家显示时调用，默认从背包绘制器
     * 显示菜单
     *
     * @param drawer
     * @param player
     */
    protected open fun onDisplay(drawer: InventoryDrawer, player: Player) {
        drawer.display(player)
    }

    /**
     * 在菜单向查看者显示后自动调用
     *
     * @param viewer
     */
    protected open fun onPostDisplay(viewer: Player) {
    }

    /**
     * 重新绘制并重新注册所有按钮，同时向玩家发送
     * 标题动画
     *
     * @param animatedTitle 动画标题
     */
    /**
     * 重新绘制并刷新所有按钮
     */
    @JvmOverloads
    fun restartMenu(animatedTitle: String? = null) {
        this.restartMenu(animatedTitle, true)
    }

    fun restartMenu(animatedTitle: String?, callOnMenuClose: Boolean) {
        val viewer: Player? = this.getViewer()
        Valid.checkNotNull(viewer, "Cannot restartMenu if it was not yet shown to a player! Menu: " + this)
        val player: Player = viewer!!
        val inventory: Inventory = Remain.getTopInventoryFromOpenInventory(player)
        Valid.checkBoolean(
            inventory.getType() === InventoryType.CHEST,
            player.getName() + "\'s inventory closed in the meanwhile (now == " + inventory.getType() + ")."
        )
        // Most plugins save items here
        if (callOnMenuClose) this.onMenuClose(player, inventory)
        this.registerButtons()
        // Call before calling getItemAt
        this.onRestartInternal()
        this.onRestart()
        val content: Array<ItemStack?> = inventory.getContents()
        val newContent: MutableMap<Int, ItemStack?> = this.compileItems()
        for (i in content.indices) content[i] = newContent.get(i)
        inventory.setContents(content)
        if (animatedTitle != null) this.animateTitle(animatedTitle)
    }

    /**
     * 重新绘制通过 [Position] 注解注册或设置了 [Button.getSlot] 的按钮
     */
    open fun redrawButtons() {
        // Redraw positions
        for (entry in this.registeredButtonPositions.entries) {
            val slot: Int = entry.key
            val button: Button = entry.value
            this.setItem(slot, button.getItem())
        }
        // Redraw slots
        for (button in this.registeredButtons.keys) if (button.getSlot() !== -1) this.setItem(
            button.getSlot(),
            button.getItem()
        )
    }

    /*
	 * Internal hook before calling getItemAt
	 */
    open fun onRestartInternal() {
    }

    /**
     * 菜单重启时自动调用。在 getItemAt() 之前、registerButtons() 之后调用
     */
    open fun onRestart() {
    }

    /**
     * 是否允许在菜单物品上 Shift 点击。
     * 默认返回 false。与
     * [isAllowShift] 方法相比，此方法
     * 可以只允许在特定槽位点击。
     *
     * @param slot 玩家点击的槽位。
     * @return 若允许点击则为 true。
     */
    open fun isAllowShift(slot: Int): Boolean {
        return false
    }

    /**
     * 为玩家背包绘制底部栏
     *
     * @return
     */
    private fun compileItems(): MutableMap<Int, ItemStack?> {
        this.registeredButtonPositions.clear()
        val items: MutableMap<Int, ItemStack?> = HashMap()
        val hasReturnButton: Boolean = this.addReturnButton() && this.returnButton !is DummyButton
        // Begin with basic items
        for (slot in 0..<this.size!!) {
            var item: ItemStack? = this.getItemAt(slot)
            if (item != null && CompMaterial.isAir(item)) item = null
            items.put(slot, item)
        }
        // Override by buttons
        for (entry in this.registeredButtons.entries) {
            val button: Button = entry.key
            val position: Position? = entry.value
            if (button.getSlot() !== -1) {
                items.put(button.getSlot(), button.getItem())
            } else if (position != null) {
                var slot: Int = position.value
                val startPosition: StartPosition = position.start
                if (startPosition === StartPosition.CENTER) slot += this.getCenterSlot()
                else if (startPosition === StartPosition.BOTTOM_CENTER) slot += this.getSize()!! - 5
                else if (startPosition === StartPosition.BOTTOM_LEFT) slot += this.getSize()!! - (if (hasReturnButton) 2 else 1)
                else if (startPosition === StartPosition.TOP_LEFT) slot += 0
                else throw FoException("Does not know how to implement button position\'s Slot." + startPosition)
                this.registeredButtonPositions.put(slot, button)
                items.put(slot, button.getItem())
            }
        }
        // Add quantity edit button
        if (this is MenuQuantitable) {
            val slot: Int = (this as MenuQuantitable).getQuantityButtonPosition()
            if (slot != -1) items.put(slot, this.quantityButton.getItem())
        }
        // Override by hotbar
        run {
            if (this.addInfoButton() && this.getInfo() != null) items.put(
                this.getInfoButtonPosition(),
                Button.makeInfo(*this.getInfo()!!).getItem()
            )
            if (hasReturnButton) items.put(this.getReturnButtonPosition(), this.returnButton.getItem())
        }
        return items
    }

    // --------------------------------------------------------------------------------
    // Convenience messenger functions
    // --------------------------------------------------------------------------------
    /**
     * 向查看者发送消息
     *
     * @param messages
     */
    fun tell(vararg messages: String) {
        Common.tell(this.viewer!!, *messages)
    }

    /**
     * 向查看者发送消息
     *
     * @param message
     */
    fun tellInfo(message: String) {
        Messenger.info(this.viewer!!, message)
    }

    /**
     * 向查看者发送消息
     *
     * @param message
     */
    fun tellSuccess(message: String) {
        Messenger.success(this.viewer!!, message)
    }

    /**
     * 向查看者发送消息
     *
     * @param message
     */
    fun tellWarn(message: String) {
        Messenger.warn(this.viewer!!, message)
    }

    /**
     * 向查看者发送消息
     *
     * @param message
     */
    fun tellError(message: String) {
        Messenger.error(this.viewer!!, message)
    }

    /**
     * 向查看者发送消息
     *
     * @param message
     */
    fun tellQuestion(message: String) {
        Messenger.question(this.viewer!!, message)
    }

    /**
     * 向查看者发送消息
     *
     * @param message
     */
    fun tellAnnounce(message: String) {
        Messenger.announce(this.viewer!!, message)
    }

    // --------------------------------------------------------------------------------
    // Animations
    // --------------------------------------------------------------------------------
    /**
     * 为此菜单的标题添加动画
     *
     * 1 秒后自动恢复为旧标题
     *
     * @param title 要显示动画的标题
     */
    open fun animateTitle(title: String) {
        if (titleAnimationEnabled) PlayerUtil.updateInventoryTitle(
            this,
            this.getViewer()!!,
            title,
            this.getTitle(),
            titleAnimationDurationTicks
        )
    }

    /**
     * 在主线程上启动一个以给定刻数为周期的重复任务，
     * 当查看者不再看到此菜单时会自动停止。
     *
     * 可能带来性能开销。使用 cancel() 取消。
     *
     * 重要提示：
     *
     * 1. 要更新按钮，请通过 [Position] 或 [Button.getSlot] 设置其槽位，然后调用 [redrawButtons]。
     * 2. 要更高效地为物品添加动画，请在你的插件中创建一个实现 Runnable 的新类，遍历所有
     * 玩家并对每个玩家调用 [Menu.getMenu]。然后检查该菜单是否为你的菜单实例，
     * 在该菜单类中编写 onUpdate() 方法，并改为在你的 runnable 中调用它。
     *
     * 带动画按钮的菜单示例：https://i.imgur.com/z1VZDcw.png
     *
     * @param periodTicks
     * @param task
     */
    protected fun animate(periodTicks: Int, task: MenuRunnable) {
        Valid.checkNotNull(
            this.viewer,
            "Cannot call animate() before the menu is shown, call your method in onDisplay() method instead."
        )
        Common.runTimer(2, periodTicks, this.wrapAnimation(task))
    }

    /**
     * 异步启动一个以给定刻数为周期的重复任务，
     * 当查看者不再看到此菜单时会自动停止。
     *
     * 使用 cancel() 取消。
     *
     * 重要提示：
     *
     * 1. 要更新按钮，请通过 [Position] 或 [Button.getSlot] 设置其槽位，然后调用 [redrawButtons]。
     * 2. 要更高效地为物品添加动画，请在你的插件中创建一个实现 Runnable 的新类，遍历所有
     * 玩家并对每个玩家调用 [Menu.getMenu]。然后检查该菜单是否为你的菜单实例，
     * 在该菜单类中编写 onUpdate() 方法，并改为在你的 runnable 中调用它。
     *
     * 带动画按钮的菜单示例：https://i.imgur.com/z1VZDcw.png
     *
     * @param periodTicks
     * @param task
     */
    protected fun animateAsync(periodTicks: Int, task: MenuRunnable) {
        Valid.checkNotNull(
            this.viewer,
            "Cannot call animate() before the menu is shown, call your method in onDisplay() method instead."
        )
        Common.runTimerAsync(2, periodTicks, this.wrapAnimation(task))
    }

    /*
	 * Helper method to create a bukkit runnable
	 */
    private fun wrapAnimation(task: MenuRunnable): SimpleRunnable {
        return object : SimpleRunnable() {
            var canceled: Boolean = false

            override fun run() {
                if (!this@Menu.opened) {
                    if (!this.canceled) this.cancel()
                    return
                }
                try {
                    task.run()
                } catch (ex: EventHandledException) {
                    this.canceled = true
                    this.cancel()
                }
            }
        }
    }


    /**
     * 用于菜单动画的特殊包装器
     */
    @FunctionalInterface
    interface MenuRunnable : Runnable {
        /**
         * 取消菜单动画
         */
        fun cancel() {
            throw EventHandledException()
        }
    }

    // --------------------------------------------------------------------------------
    // Menu functions
    // --------------------------------------------------------------------------------
    /**
     * 返回某个槽位上的物品
     *
     * @param slot 槽位
     * @return 物品；若给定槽位没有图标则为 null（默认）
     */
    open fun getItemAt(slot: Int): ItemStack? {
        return NO_ITEM
    }

    /**
     * 获取信息按钮的位置
     *
     * @return 信息按钮所在的槽位
     */
    protected open fun getInfoButtonPosition(): Int {
        return this.size!! - 9
    }

    /**
     * 是否自动在左下角添加返回按钮？
     *
     * @return 若应添加返回按钮则为 true，默认为 true
     */
    protected open fun addReturnButton(): Boolean {
        return true
    }

    /**
     * 是否自动在 [getInfoButtonPosition] 处添加
     * 信息按钮 [getInfo]？
     *
     * @return
     */
    protected open fun addInfoButton(): Boolean {
        return true
    }

    /**
     * 获取返回按钮的位置
     *
     * @return 返回按钮所在的槽位
     */
    protected open fun getReturnButtonPosition(): Int {
        return this.size!! - 1
    }

    /**
     * 计算此菜单的中心槽位
     *
     * 感谢 Gober，出处：
     * https://www.spigotmc.org/threads/get-the-center-slot-of-a-menu.379586/
     *
     * @return 估算的中心槽位
     */
    protected fun getCenterSlot(): Int {
        val size: Int = this.size!!
        val pos: Int = size / 2
        return if (size % 2 == 1) pos else pos - 5
    }

    /**
     * 返回菜单最后一行（快捷栏）的中间槽位
     *
     * @return
     */
    fun getBottomCenterSlot(): Int {
        return this.size!! - 5
    }

    /**
     * 是否阻止点击或拖动？
     *
     * @param location 点击位置
     * @param slot     槽位
     * @param clicked  被点击的物品
     * @param cursor   光标
     * @param action   背包操作
     *
     * @return 该操作是否在 [InventoryClickEvent] 中被取消，
     * 默认为 false
     */
    open fun isActionAllowed(
        location: MenuClickLocation,
        slot: Int,
        clicked: ItemStack?,
        cursor: ItemStack?,
        action: InventoryAction
    ): Boolean {
        return this.isActionAllowed(location, slot, clicked, cursor)
    }

    /**
     * 是否阻止点击或拖动？
     *
     * @param location 点击位置
     * @param slot     槽位
     * @param clicked  被点击的物品
     * @param cursor   光标
     * @param action   背包操作
     *
     * @return 该操作是否在 [InventoryClickEvent] 中被取消，
     * 默认为 false
     */
    protected fun isActionAllowed(
        location: MenuClickLocation,
        slot: Int,
        clicked: ItemStack?,
        cursor: ItemStack?
    ): Boolean {
        return false
    }

    /**
     * 此菜单的标题
     *
     * @return 菜单标题
     */
    fun getTitle(): String {
        return this.title
    }

    /**
     * 设置此背包的标题；若此菜单已向某玩家显示，
     * 该修改会立即体现。
     *
     * @param title 新标题
     */
    protected fun setTitle(title: String) {
        this.title = title
        val viewer: Player? = this.viewer
        if (viewer != null && this.opened) PlayerUtil.updateInventoryTitle(viewer, title)
    }

    /**
     * 返回父菜单，或 null
     *
     * @return
     */
    fun getParent(): Menu? {
        return this.parent
    }

    /**
     * 获取此菜单的大小
     *
     * @return
     */
    fun getSize(): Int? {
        return this.size
    }

    /**
     * 设置此菜单的大小（不会更新玩家容器——如果你
     * 想更新它，请调用 [restartMenu]）
     *
     * @param size
     */
    protected fun setSize(size: Int?) {
        this.size = size
    }

    /**
     * 设置菜单的描述
     *
     * 用于在左下角创建信息按钮，参见
     * [Button.makeInfo]
     *
     * return info 要设置的信息
     */
    protected open fun getInfo(): Array<String>? {
        return null
    }

    /**
     * 获取与此菜单实例关联的查看者
     *
     * @return 此实例的查看者，或 null
     */
    protected fun getViewer(): Player? {
        return this.viewer
    }

    /**
     * 设置此菜单实例的查看者
     *
     * @param viewer
     */
    protected fun setViewer(viewer: Player) {
        if (viewer == null) {
            throw NullPointerException("viewer is marked non-null but is null")
        }
        this.viewer = viewer
    }

    /**
     * 如果查看者存在，返回其顶部打开的背包
     *
     * @return
     */
    protected fun getInventory(): Inventory {
        val viewer: Player? = this.viewer
        Valid.checkNotNull(viewer, "Cannot get inventory when there is no viewer!")
        val topInventory: Inventory = Remain.getTopInventoryFromOpenInventory(viewer!!)
        Valid.checkNotNull(topInventory, "Top inventory is null!")
        return topInventory
    }

    /**
     * 获取与数组长度匹配的已打开背包内容，并克隆物品
     * 以防止 yaml 文件中的 ID 不匹配
     *
     * @param from
     * @param to
     * @return
     */
    protected fun getContent(from: Int, to: Int): Array<ItemStack?> {
        val content: Array<ItemStack?> = this.getInventory().getContents()
        val copy: Array<ItemStack?> = arrayOfNulls<ItemStack>(content.size)
        for (i in from..<copy.size) {
            val item: ItemStack? = content[i]
            copy[i] = if (item != null) item.clone() else null
        }
        return Arrays.copyOfRange(copy, from, to)
    }

    /**
     * 更新此菜单中的某个槽位。如果该槽位是按钮且你希望它继续生效，
     * 请使用 [Position] 注解或在按钮本身中设置槽位。
     *
     * @param slot
     * @param item
     */
    protected fun setItem(slot: Int, item: ItemStack?) {
        val inventory: Inventory = this.getInventory()
        inventory.setItem(slot, item)
    }

    /**
     * 如果你想知道菜单中每个空槽位的编号，
     * 请在构造器中将其设为 true
     *
     * 仅在构造器中或调用 [displayTo] 之前使用时生效，
     * 且无法在 [restartMenu] 中更新
     *
     * @param visible
     */
    protected fun setSlotNumbersVisible() {
        this.slotNumbersVisible = true
    }

    /**
     * 返回给定玩家是否仍在查看此菜单：我们会比较
     * 玩家正在查看的菜单的类，二者相同则返回 true。
     *
     * @param player
     * @return
     */
    fun isViewing(player: Player): Boolean {
        val menu: Menu? = getMenu(player)
        return menu != null && menu.javaClass.getName().equals(this.javaClass.getName())
    }

    // --------------------------------------------------------------------------------
    // Events
    // --------------------------------------------------------------------------------
    /**
     * 菜单被点击时自动调用。
     *
     * 默认会调用更简短的 [onMenuClick]
     * 方法。
     *
     * @param player    玩家
     * @param slot      槽位
     * @param action    操作
     * @param click     点击
     * @param cursor    光标
     * @param clicked   被点击的物品
     * @param cancelled 事件是否已取消？
     */
    open fun onMenuClick(
        player: Player,
        slot: Int,
        action: InventoryAction,
        click: ClickType,
        cursor: ItemStack?,
        clicked: ItemStack?,
        cancelled: Boolean
    ) {
        this.onMenuClick(player, slot, clicked)
    }

    /**
     * 菜单被点击时自动调用
     *
     * @param player  玩家
     * @param slot    槽位
     * @param clicked 被点击的物品
     */
    protected open fun onMenuClick(player: Player, slot: Int, clicked: ItemStack?) {
    }

    /**
     * 已注册的按钮被点击时自动调用
     *
     * 默认情况下，此方法会将点击转交给
     * [Button.onClickedInMenu]
     *
     * @param player 玩家
     * @param slot   槽位
     * @param action 操作
     * @param click  点击
     * @param button 按钮
     */
    open fun onButtonClick(
        player: Player,
        slot: Int,
        action: InventoryAction,
        click: ClickType,
        button: Button
    ) {
        button.onClickedInMenu(player, this, click)
    }

    /**
     * 处理菜单关闭。这不会关闭背包，只在内部做清理，
     * 请勿使用。
     *
     * @param inventory
     */
    @Deprecated(
        """仅供内部使用
	  """
    )
    fun handleClose(inventory: Inventory) {
        this.viewer!!.removeMetadata(FoConstants.NBT.TAG_MENU_CURRENT, SimplePlugin.getInstance())
        this.viewer!!.setMetadata(
            FoConstants.NBT.TAG_MENU_LAST_CLOSED,
            FixedMetadataValue(SimplePlugin.getInstance(), this)
        )
        this.opened = false
        this.onMenuClose(this.viewer!!, inventory)
        // End by calling API
        Common.callEvent(MenuCloseEvent(this, inventory, this.viewer!!))
    }

    /**
     * 菜单关闭时自动调用
     *
     * @param player    玩家
     * @param inventory 正在关闭的菜单背包
     */
    protected open fun onMenuClose(player: Player, inventory: Inventory) {
    }

    override fun toString(): String {
        return this.javaClass.getSimpleName() + "{}"
    }

    /**
     * 是否允许在菜单物品上 Shift 点击。
     * 默认返回 false。
     */
    fun isAllowShift(): Boolean {
        return this.allowShift
    }

    /**
     * 是否允许在菜单物品上 Shift 点击。
     * 默认返回 false。
     */
    fun setAllowShift(allowShift: Boolean) {
        this.allowShift = allowShift
    }

    companion object {
        // --------------------------------------------------------------------------------
        // Static
        // --------------------------------------------------------------------------------
        /**
         * 在菜单之间切换时的默认音效。设为 null 可禁用
         */
        
        private var sound: SimpleSound? = SimpleSound(CompSound.BLOCK_NOTE_BLOCK_HAT.getSound()!!, 0.4f)

        /**
         * 是否为菜单标题添加动画？
         */
        private var titleAnimationEnabled: Boolean = true

        /**
         * 新的动画标题在恢复为旧标题之前
         * 的默认持续时间
         *
         * 在 [updateInventoryTitle] 中使用
         */
        private var titleAnimationDurationTicks: Int = 20

        /**
         * 占位符，表示不应显示/返回任何物品
         */
        @JvmField
        protected val NO_ITEM: ItemStack? = null

        /**
         * 返回玩家当前的菜单
         *
         * @param player 玩家
         * @return 菜单，没有则为 null
         */
        @JvmStatic
        fun getMenu(player: Player): Menu? {
            return getMenu0(player, FoConstants.NBT.TAG_MENU_CURRENT)
        }

        /**
         * 返回玩家的上一个菜单
         *
         * @param player 玩家
         * @return 菜单，或无
         */
        @JvmStatic
        fun getPreviousMenu(player: Player): Menu? {
            return getMenu0(player, FoConstants.NBT.TAG_MENU_PREVIOUS)
        }

        /**
         * 返回最后关闭的菜单，不存在则为 null。
         *
         * @param player
         * @return
         */
        
        @JvmStatic
        fun getLastClosedMenu(player: Player): Menu? {
            if (player.hasMetadata(FoConstants.NBT.TAG_MENU_LAST_CLOSED)) {
                val menu: Menu? = player.getMetadata(FoConstants.NBT.TAG_MENU_LAST_CLOSED).get(0)
                    .value() as Menu
                return menu
            }
            return null
        }

        // Returns the menu associated with the players metadata, or null
        private fun getMenu0(player: Player, tag: String): Menu? {
            if (player.hasMetadata(tag)) {
                val menu: Menu? =
                    player.getMetadata(tag).get(0).value() as Menu
                Valid.checkNotNull(menu, "Menu missing from " + player.getName() + "\'s metadata \'" + tag + "\' tag!")
                return menu
            }
            return null
        }

        /**
         * 在菜单之间切换时的默认音效。设为 null 可禁用
         */
        
        @JvmStatic
        fun getSound(): SimpleSound? {
            return sound
        }

        /**
         * 在菜单之间切换时的默认音效。设为 null 可禁用
         */
        @JvmStatic
        fun setSound(sound: SimpleSound?) {
            Companion.sound = sound
        }

        /**
         * 是否为菜单标题添加动画？
         */
        @JvmStatic
        fun isTitleAnimationEnabled(): Boolean {
            return titleAnimationEnabled
        }

        /**
         * 是否为菜单标题添加动画？
         */
        @JvmStatic
        fun setTitleAnimationEnabled(titleAnimationEnabled: Boolean) {
            Companion.titleAnimationEnabled = titleAnimationEnabled
        }

        /**
         * 新的动画标题在恢复为旧标题之前
         * 的默认持续时间
         *
         * 在 [updateInventoryTitle] 中使用
         */
        @JvmStatic
        fun getTitleAnimationDurationTicks(): Int {
            return titleAnimationDurationTicks
        }

        /**
         * 新的动画标题在恢复为旧标题之前
         * 的默认持续时间
         *
         * 在 [updateInventoryTitle] 中使用
         */
        @JvmStatic
        fun setTitleAnimationDurationTicks(titleAnimationDurationTicks: Int) {
            Companion.titleAnimationDurationTicks = titleAnimationDurationTicks
        }
    }
}
