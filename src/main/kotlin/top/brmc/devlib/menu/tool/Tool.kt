package top.brmc.devlib.menu.tool

import java.util.concurrent.ConcurrentLinkedQueue
import org.bukkit.entity.Player
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.ItemUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.menu.model.ItemCreator

/**
 * 表示一个工具。工具是在插件中注册、
 * 会自动触发事件的简单 ItemStack
 */
abstract class Tool protected constructor() {
    // -------------------------------------------------------------------------------------------
    // Main class implementation
    // -------------------------------------------------------------------------------------------
    /**
     * 创建一个新工具
     */
    init {
        // A hacky way of automatically registering it AFTER the parent constructor, assuming all went okay

        Thread({
            try {
                Thread.sleep(3)
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
            // Sync to main thread
            Common.runLater({
                val instance: Tool = this@Tool
                if (!isRegistered(instance)) register(
                    instance
                )
            })
        }).start()
    }

    /**
     * 判断给定物品堆是否为此工具
     *
     * @param item 物品堆
     * @return 若给定物品堆就是此工具则返回 true
     */
    fun isTool(item: ItemStack?): Boolean {
        if (item == null) return false
        return ItemUtil.isSimilar(this.getItem(), item)
    }

    /**
     * 若给定玩家主手持有此工具则返回 true
     *
     * @param player
     * @return
     */
    fun hasToolInHand(player: Player): Boolean {
        return this.isTool(player.getItemInHand())
    }

    /**
     * 若玩家已拥有此工具则返回 true
     *
     * @param player
     * @return
     */
    fun hasTool(player: Player): Boolean {
        for (item in player.getInventory().getContents()) if (this.isTool(item)) return true

        return false
    }

    /**
     * 获取工具物品
     *
     * 提示：使用 [ItemCreator]
     *
     * @return 工具物品
     */
    abstract fun getItem(): ItemStack

    /**
     * 点击工具时自动调用
     *
     * @param event 事件
     */
    open fun onBlockClick(event: PlayerInteractEvent) {
    }

    /**
     * 使用此工具放置方块时自动调用
     *
     * @param event
     */
    open fun onBlockPlace(event: BlockPlaceEvent) {
    }

    /**
     * 当玩家切换快捷栏物品且新槽位为
     * 此工具时调用。
     *
     * @param player 玩家
     */
    open fun onHotbarFocused(player: Player) {
    }

    /**
     * 当工具在快捷栏中失去焦点时调用
     *
     * @param player 玩家
     */
    open fun onHotbarDefocused(player: Player) {
    }

    /**
     * 即使事件已被取消，是否仍触发 [onBlockClick]？
     *
     * 默认为 true。若你想捕获点击空气，请设为 false。
     *
     * @return 若点击事件已被取消时应忽略它，则返回 true
     */
    open fun ignoreCancelled(): Boolean {
        return true
    }

    /**
     * 便捷方法：是否应自动取消
     * [PlayerInteractEvent]？
     *
     * @return 若交互事件应被自动取消则返回 true，默认为
     * false
     */
    open fun autoCancel(): Boolean {
        return false
    }

    /**
     * 如果玩家还没有此工具，则将其给予玩家
     *
     * @param player
     * @return 已给予工具时返回 true，玩家已拥有时返回 false
     */
    fun giveIfHasnt(player: Player): Boolean {
        if (this.hasTool(player)) return false

        this.give(player)
        return true
    }

    /**
     * 将此工具快速放到玩家背包指定槽位的便捷方法
     *
     * @param player
     * @param slot
     */
    fun give(player: Player, slot: Int) {
        player.getInventory().setItem(slot, this.getItem())
    }

    /**
     * 将此工具快速添加到玩家背包的便捷方法
     *
     * @param player
     */
    fun give(player: Player) {
        player.getInventory().addItem(this.getItem())
    }

    /**
     * 若比较对象是具有相同 [getItem] 的工具则返回 true
     *
     * @param obj
     * @return
     */
    override fun equals(other: Any?): Boolean {
        return other is Tool && (other as Tool).getItem()
            .equals(this.getItem())
    }

    companion object {
        /**
         * 已注册的工具
         */
        private val tools: MutableCollection<Tool> = ConcurrentLinkedQueue()

        /**
         * 添加一个要注册的新工具。
         *
         * 自动调用。
         *
         * @param tool 工具
         */
        @JvmStatic
        fun register(tool: Tool) {
            Valid.checkBoolean(
                !isRegistered(tool),
                "Tool with itemstack " + tool.getItem() + " already registered"
            )

            tools.add(tool)
        }

        /**
         * 检查该工具是否已注册
         *
         * @param tool 工具
         * @return 工具已注册时返回 true
         */
        @JvmStatic
        fun isRegistered(tool: Tool): Boolean {
            return getTool(tool.getItem()) != null
        }

        /**
         * 尝试根据给定物品堆查找已注册的工具
         *
         * @param item 物品
         * @return 对应的工具，或 null
         */
        @JvmStatic
        fun getTool(item: ItemStack?): Tool? {
            for (t in tools) if (t.isTool(item)) return t

            return null
        }

        /**
         * 获取所有工具
         *
         * @return 已注册工具的数组
         */
        @JvmStatic
        fun getTools(): Array<Tool> {
            return tools.toTypedArray()
        }
    }
}
