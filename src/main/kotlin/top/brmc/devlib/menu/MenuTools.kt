package top.brmc.devlib.menu

import java.lang.reflect.Method
import java.util.ArrayList
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.PlayerInventory
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.menu.tool.Tool
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 标准化菜单，显示玩家可以切换获取到背包中的
 * 工具列表
 */
abstract class MenuTools protected constructor(parent: Menu? = null) : Menu(parent) {
    /**
     * 工具列表
     */
    private val tools: MutableList<ToggleableTool>

    /**
     * 创建一个带父菜单的新工具菜单
     *
     * @param parent
     */
    /**
     * 创建一个新的工具菜单
     */
    init {
        this.tools = this.compile0(*this.compileTools())

        val items: Int = this.tools.size
        val pages: Int =
            if (items < 9) 9 * 1 else if (items < 9 * 2) 9 * 2 else if (items < 9 * 3) 9 * 3 else if (items < 9 * 4) 9 * 4 else 9 * 5

        this.setSize(pages)
        this.setTitle(SimpleLocalization.Menu.TITLE_TOOLS)
    }

    /**
     * 尝试自动编译一组工具。接受一个包含
     * [Button]、[ItemStack] 的数组，或填 0 表示空气。
     *
     * @return 此菜单中的物品数组
     */
    protected abstract fun compileTools(): Array<Any?>

    /**
     * 可在 [compileTools] 方法中直接使用的辅助方法，
     * 它会自动扫描插件中所有继承给定类的类，
     * 并返回其中包含以下字段的类：
     *
     * public static Tool instance = new X()（X = 该类）
     *
     * @param extendingClass
     * @return
     */
    protected fun lookupTools(extendingClass: Class<out Tool>): Array<Any?> {
        val instances: MutableList<Any?> = ArrayList()

        for (clazz in ReflectionUtil.getClasses(SimplePlugin.getInstance(), extendingClass)) try {
            val instance: Any? = ReflectionUtil.getStaticFieldContent<Any?>(clazz, "instance")

            instances.add(instance)
        } catch (ex: Throwable) {
            // continue, unsupported tool. It must have an "instance" static
            // field with its instance
        }

        return instances.toTypedArray()
    }

    // Compiles the given tools from makeTools()
    private fun compile0(vararg tools: Any?): MutableList<ToggleableTool> {
        val list: MutableList<ToggleableTool> = ArrayList()

        if (tools != null) for (tool in tools) list.add(ToggleableTool(tool))

        return list
    }

    /**
     * 返回 compileTools() 中每个槽位
     * 对应位置上的工具
     *
     * @param slot 槽位
     * @return 工具，或 null
     */
    override fun getItemAt(slot: Int): ItemStack? {
        return if (slot < this.tools.size) this.tools.get(slot).get(this.getViewer()!!) else null
    }

    /**
     */
    override fun onMenuClick(
        pl: Player,
        slot: Int,
        action: InventoryAction,
        click: ClickType,
        cursor: ItemStack?,
        item: ItemStack?,
        cancelled: Boolean
    ) {
        val it: ItemStack? = this.getItemAt(slot)
        val tool: ToggleableTool? = if (it != null) this.findTool(it) else null

        if (tool != null) {
            tool.giveOrTake(pl)

            this.restartMenu()
        }
    }

    // Converts the clicked item into a toggleable tool
    private fun findTool(item: ItemStack): ToggleableTool? {
        for (h in this.tools) if (h.equals(item)) return h

        return null
    }

    protected override fun getInfoButtonPosition(): Int {
        return this.getSize()!! - 1
    }

    /**
     * @see top.brmc.devlib.menu.Menu.getInfo
     */
    protected override fun getInfo(): Array<String>? {
        return null
    }

    companion object {
        /**
         * 编译一个自动化工具菜单并向玩家显示。
         *
         * @param player
         * @param pluginToolClasses 我们会在你的插件中扫描此类，
         * 所有继承它的类都会被加载到
         * 菜单中
         * @param description       菜单描述
         */
        @JvmStatic
        fun display(player: Player, pluginToolClasses: Class<out Tool>, vararg description: String) {
            of(pluginToolClasses, *description).displayTo(player)
        }

        /**
         * 编译一个自动化工具菜单。
         *
         * @param pluginToolClasses 我们会在你的插件中扫描此类，
         * 所有继承它的类都会被加载到
         * 菜单中
         * @param description       菜单描述
         * @return
         */
        @JvmStatic
        fun of(pluginToolClasses: Class<out Tool>, vararg description: String): MenuTools {
            return object : MenuTools() {
                protected override fun compileTools(): Array<Any?> {
                    return this.lookupTools(pluginToolClasses)
                }

                protected override fun getInfo(): Array<String>? {
                    return arrayOf(*description)
                }
            }
        }
    }
}

/**
 * 表示一个可“切换”的工具，即玩家背包中最多只能有 1 个
 * 此工具，点击时会被收回或给予。
 */
internal class ToggleableTool(unparsed: Any?) {
    /**
     * 物品表示
     */
    private val item: ItemStack

    /**
     * 内部标记，表示自上次检查以来玩家是否拥有该工具
     */
    private var playerHasTool: Boolean = false

    /**
     * 创建一个新工具
     *
     * @param unparsed 要解析的对象，参见 [MenuTools.compileTools]
     */
    init {
        if (unparsed != null) {
            if (unparsed is ItemStack) this.item = unparsed as ItemStack
            else if (unparsed is Tool) this.item = (unparsed as Tool).getItem()
            else if (unparsed is Number && (unparsed as Number).toInt() === 0) this.item = ItemStack(Material.AIR)
            else if (unparsed is Class<*> && Tool::class.java.isAssignableFrom(unparsed as Class<*>)) {
                val getInstance: Method? = ReflectionUtil.getMethod(unparsed as Class<*>, "getInstance")
                Valid.checkNotNull(
                    getInstance,
                    "Class " + unparsed + " must have a public static method getInstance() returning a Tool"
                )

                this.item = (ReflectionUtil.invokeStatic(getInstance!!) as Tool).getItem()
            } else throw FoException("Unknown tool: " + unparsed + " (we only accept ItemStack, Tool's instance or 0 for air)")
        } else this.item = ItemStack(Material.AIR)
    }

    /**
     * 自动返回物品堆，根据玩家是否已拥有该工具
     * 返回不同的物品
     *
     * @param player
     * @return 物品
     */
    fun get(player: Player): ItemStack {
        this.update(player)

        return if (this.playerHasTool) this.getToolWhenHas() else this.getToolWhenHasnt()
    }

    private fun update(player: Player) {
        this.playerHasTool = Remain.getBottomInventoryFromOpenInventory(player).containsAtLeast(this.item, 1)
    }

    // Return the dummy placeholder tool when the player already has it
    private fun getToolWhenHas(): ItemStack {
        return ItemCreator
            .of(this.item)
            .glow(true)
            .lore("", "&6You already have this item.", "&6Click to take it away.")
            .makeMenuTool()
    }

    // Return the actual working tool in case player does not have it yet
    private fun getToolWhenHasnt(): ItemStack {
        return this.item
    }

    /**
     * 根据 [playerHasTool] 为玩家给予或收回该工具
     *
     * @param player 玩家
     */
    fun giveOrTake(player: Player) {
        val inv: PlayerInventory = player.getInventory()

        if ((!this.playerHasTool).also { this.playerHasTool = it }) inv.addItem(this.item)
        else inv.removeItem(this.item)
    }

    fun equals(item: ItemStack): Boolean {
        return this.getToolWhenHas().isSimilar(item) || this.getToolWhenHasnt().isSimilar(item)
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return "Toggleable{" + this.item.getType() + "}"
    }
}
