package top.brmc.devlib.remain.nbt

import java.util.function.BiConsumer
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.inventory.ItemStack

interface ReadWriteItemNBT : ReadWriteNBT, ReadableItemNBT {
    /**
     * 如果该物品目前带有此物品类型的任何已知标签，则为 true。
     *
     * @return 存在自定义标签时返回 true
     */
    fun hasCustomNbtData(): Boolean

    /**
     * 从 NBTItem 中移除所有自定义（非原版）NBT 标签。
     */
    fun clearCustomNBT()

    /**
     * 提供对内部 [ItemStack] 的 [ItemMeta] 的安全访问。
     * 在此作用域内支持的操作：- [ItemMeta] 的任意 get/set 方法
     * - [NBTItem] 的任意 getter
     *
     * 在此作用域内对 [NBTItem] 所做的所有更改都会在结束时
     * 被还原。
     *
     * @param handler
     */
    fun modifyMeta(handler: BiConsumer<ReadableNBT, ItemMeta>)

    /**
     * 提供对内部 [ItemStack] 的 [ItemMeta] 的安全访问。
     * 在此作用域内支持的操作：- [ItemMeta] 的任意 get/set 方法
     * - [NBTItem] 的任意 getter
     *
     * 在此作用域内对 [NBTItem] 所做的所有更改都会在结束时
     * 被还原。
     *
     * @param handler
     */
    fun <T : ItemMeta> modifyMeta(type: Class<T>, handler: BiConsumer<ReadableNBT, T>)
}
