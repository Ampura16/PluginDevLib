package top.brmc.devlib.menu.model

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.remain.CompMaterial

/**
 * 表示使用 Bukkit/Spigot 原生方法
 * 向玩家渲染背包界面的方式。
 *
 * 如果你只是想显示某个背包界面，
 * 而不想创建完整的菜单，这也很方便。
 */
class InventoryDrawer private constructor(size: Int, title: String) {
    /**
     * 背包界面的大小。
     */
    private val size: Int

    /**
     * 背包界面的标题
     */
    private var title: String

    /**
     * 此背包界面中的物品
     */
    private val content: Array<ItemStack?>

    /**
     * 创建一个新的背包绘制器，参见 [of]
     *
     * @param size  大小
     * @param title 标题
     */
    init {
        this.size = size
        this.title = title
        this.content = arrayOfNulls<ItemStack>(size)
    }

    /**
     * 从 0 号槽位开始，将物品添加到第一个空槽位
     *
     * 如果背包已满，则添加到最后一个槽位并替换现有物品
     *
     * @param item 物品
     */
    fun pushItem(item: ItemStack) {
        var added: Boolean = false
        for (i in this.content.indices) {
            val currentItem: ItemStack? = this.content[i]
            if (currentItem == null) {
                this.content[i] = item
                added = true
                break
            }
        }
        if (!added) this.content[this.size - 1] = item
    }

    /**
     * 当前槽位是否被非 null 的 [ItemStack] 占用？
     *
     * @param slot 槽位
     * @return 槽位被占用时返回 true
     */
    fun isSet(slot: Int): Boolean {
        return this.getItem(slot) != null
    }

    /**
     * 获取槽位上的物品；槽位越界或未设置物品时返回 null
     *
     * @param slot
     * @return
     */
    fun getItem(slot: Int): ItemStack? {
        return if (slot < this.content.size) this.content[slot] else null
    }

    /**
     * 在指定槽位设置物品
     *
     * @param slot
     * @param item
     */
    fun setItem(slot: Int, item: ItemStack?) {
        this.content[slot] = item
    }

    /**
     * 设置此背包界面的全部内容
     *
     * 如果给定内容较短，所有多出的槽位都会被替换为空气
     *
     * @param newContent 新内容
     */
    fun setContent(newContent: Array<ItemStack?>) {
        for (i in this.content.indices) this.content[i] =
            if (i < newContent.size) newContent[i] else ItemStack(CompMaterial.AIR.getMaterial())
    }

    /**
     * 设置此背包绘制器的标题；若背包界面正被查看，不会更新它
     *
     * @param title
     */
    fun setTitle(title: String) {
        this.title = title
    }

    /**
     * 向玩家显示此背包界面；若已打开旧的背包界面则先关闭
     *
     * @param player
     */
    fun display(player: Player) {
        val inv: Inventory = this.build(player)
        player.openInventory(inv)
    }

    /**
     * 构建背包界面
     *
     * @return
     */
    fun build(): Inventory {
        return this.build(null)
    }

    /**
     * 为给定持有者构建背包界面
     *
     * @param holder
     * @return
     */
    fun build(holder: InventoryHolder?): Inventory {
        // Automatically append the black color in the menu, can be overriden by colors
        val inv: Inventory = Bukkit.createInventory(
            holder,
            this.size,
            Common.colorize("&0" + (if (this.title.length > 30) this.title.substring(0, 30) else this.title))
        )
        inv.setContents(this.content)
        return inv
    }

    /**
     * 背包界面的大小。
     */
    fun getSize(): Int {
        return this.size
    }

    companion object {
        /**
         * 创建一个新的背包绘制器
         *
         * @param size  大小
         * @param title 标题，颜色代码会被替换
         * @return 背包绘制器
         */
        @JvmStatic
        fun of(size: Int, title: String): InventoryDrawer {
            return InventoryDrawer(size, title)
        }
    }
}
