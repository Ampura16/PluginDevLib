package top.brmc.devlib.remain.nbt

import java.util.function.BiConsumer
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta

/**
 * 用于访问 ItemStack 上原版/自定义标签的 NBT 类。此类不会
 * 自动保存到 ItemStack，请使用 getItem 获取修改后的 ItemStack
 *
 * @author tr7zw
 */
open class NBTItem : NBTCompound, ReadWriteItemNBT {
    private var bukkitItem: ItemStack? = null
    private val directApply: Boolean
    private val finalizer: Boolean
    private var originalSrcStack: ItemStack? = null
    private var cachedCompound: Any? = null
    private var closed: Boolean = false

    /**
     * NBTItem 的构造器。ItemStack 会被克隆！已弃用：请
     * 使用 NBT 类处理物品。它最多快 400%，并且
     * 更不容易把代码写错。
     *
     * @param item
     */
    @Deprecated("Deprecated in Java")
    constructor(item: ItemStack) : this(item, false)

    /**
     * @param item
     * @param directApply
     * @param readOnly    开启后不会创建源物品的副本。
     * 这种情况下修改该物品堆是无效的！同时
     * 会覆盖 directApply
     */
    constructor(
        item: ItemStack,
        directApply: Boolean,
        readOnly: Boolean,
        finalizer: Boolean
    ) : super(null, null, readOnly) {
        if (item == null || item.getType() === Material.AIR || item.getAmount() <= 0) throw NullPointerException("ItemStack can't be null/air/amount of 0! This is not a NBTAPI bug!")
        this.finalizer = finalizer
        if (finalizer) {
            this.bukkitItem = item
            this.originalSrcStack = item
            this.directApply = false
        } else if (readOnly) {
            this.bukkitItem = item
            this.directApply = false
        } else {
            this.directApply = directApply
            this.bukkitItem = item.clone()
            if (directApply) this.originalSrcStack = item
        }
    }

    /**
     * NBTItem 的构造器。ItemStack 会被克隆！若 directApply 为
     * true，所有修改都会映射到原物品。这种情况下，对 NBTItem 的修改
     * 会覆盖对原物品所做的修改。
     *
     * @param item
     * @param directApply
     */
    @Deprecated("Deprecated in Java")
    constructor(item: ItemStack, directApply: Boolean) : super(null, null) {
        if (item == null || item.getType() === Material.AIR || item.getAmount() <= 0) throw NullPointerException("ItemStack can't be null/air/amount of 0! This is not a NBTAPI bug!")
        this.finalizer = false
        this.directApply = directApply
        this.bukkitItem = item.clone()
        if (directApply) this.originalSrcStack = item
    }

    override fun getCompound(): Any? {
        if (this.closed) throw NbtApiException("Tried using closed NBT data!")
        if (this.isReadOnly() && (this.cachedCompound != null
                    || ClassWrapper.CRAFT_ITEMSTACK.getClazz()!!.isAssignableFrom(this.bukkitItem!!.javaClass))
        ) {
            if (this.cachedCompound == null) this.cachedCompound = NBTReflectionUtil
                .getItemRootNBTTagCompound(NBTReflectionUtil.getCraftItemHandle(this.bukkitItem!!))
            return this.cachedCompound
        }
        if (this.finalizer) {
            if (this.cachedCompound == null) this.updateCachedCompound()
            return this.cachedCompound
        }
        return NBTReflectionUtil.getItemRootNBTTagCompound(
            ReflectionMethod.ITEMSTACK_NMSCOPY.run(
                null,
                this.bukkitItem
            )
        )
    }

    private fun updateCachedCompound() {
        if (this.finalizer) this.cachedCompound = NBTReflectionUtil
            .getItemRootNBTTagCompound(ReflectionMethod.ITEMSTACK_NMSCOPY.run(null, this.bukkitItem))
    }

    fun finalizeChanges() {
        if (!this.finalizer || this.cachedCompound == null) return
        // There was data, but not anymore, delete the tag from the itemstack
        if (NBTReflectionUtil.getKeys(this).isEmpty()) this.cachedCompound = null
        if (ClassWrapper.CRAFT_ITEMSTACK.getClazz()!!.isAssignableFrom(this.originalSrcStack!!.javaClass)) {
            val nmsStack: Any = NBTReflectionUtil.getCraftItemHandle(this.originalSrcStack!!)
            NBTReflectionUtil.setItemStackCompound(nmsStack, this.cachedCompound)
            this.bukkitItem = this.originalSrcStack
        } else {
            val stack: Any = ReflectionMethod.ITEMSTACK_NMSCOPY.run(null, this.bukkitItem)
            NBTReflectionUtil.setItemStackCompound(stack, this.cachedCompound)
            this.bukkitItem = ReflectionMethod.ITEMSTACK_BUKKITMIRROR.run(null, stack) as ItemStack
            this.originalSrcStack!!.setItemMeta(this.bukkitItem!!.getItemMeta())
        }
    }

    override fun setClosed() {
        this.closed = true
    }

    override fun isClosed(): Boolean {
        return this.closed
    }

    override fun setCompound(compound: Any?) {
        var compound: Any? = compound
        if (this.isReadOnly()) throw NbtApiException("Tried setting data in read only mode!")
        if (this.closed) throw NbtApiException("Tried using closed NBT data!")
        if (this.finalizer) {
            this.cachedCompound = compound
            return
        }
        if (compound != null && (ReflectionMethod.COMPOUND_GET_KEYS.run(compound) as MutableSet<String>).isEmpty()) compound =
            null
        if (ClassWrapper.CRAFT_ITEMSTACK.getClazz()!!.isAssignableFrom(this.bukkitItem!!.javaClass)) {
            val nmsStack: Any = NBTReflectionUtil.getCraftItemHandle(this.bukkitItem!!)
            NBTReflectionUtil.setItemStackCompound(nmsStack, compound)
        } else {
            val stack: Any = ReflectionMethod.ITEMSTACK_NMSCOPY.run(null, this.bukkitItem)
            NBTReflectionUtil.setItemStackCompound(stack, compound)
            this.bukkitItem = ReflectionMethod.ITEMSTACK_BUKKITMIRROR.run(null, stack) as ItemStack
        }
    }

    /**
     * 将存储的 NBT 标签应用到所提供的 ItemStack。
     *
     * 注意：这会完全覆盖当前物品的 [ItemMeta]。如果你
     * 仍想保留原物品的 NBT 标签，请参见
     * [mergeNBT] 和 [mergeCustomNBT]。
     *
     * @param item 应获得新 NBT 数据的 ItemStack
     */
    @Deprecated("Deprecated in Java")
    fun applyNBT(item: ItemStack) {
        if (item == null || item.getType() === Material.AIR) throw NullPointerException("ItemStack can't be null/Air! This is not a NBTAPI bug!")
        val nbti: NBTItem = NBTItem(ItemStack(item.getType()))
        nbti.mergeCompound(this)
        item.setItemMeta(nbti.getItem().getItemMeta())
    }

    /**
     * 将所有 NBT 标签合并到所提供的 ItemStack。
     *
     * @param item 应获得新 NBT 数据的 ItemStack
     */
    @Deprecated("Deprecated in Java")
    fun mergeNBT(item: ItemStack) {
        val nbti: NBTItem = NBTItem(item)
        nbti.mergeCompound(this)
        item.setItemMeta(nbti.getItem().getItemMeta())
    }

    /**
     * 仅将自定义（非原版）NBT 标签合并到所提供的 ItemStack。
     *
     * @param item 应获得新 NBT 数据的 ItemStack
     */
    @Deprecated("Deprecated in Java")
    fun mergeCustomNBT(item: ItemStack) {
        if (item == null || item.getType() === Material.AIR) throw NullPointerException("ItemStack can't be null/Air!")
        if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) {
            // 1.20.5+ doesn't have any vanilla tags
            NBT.modify(item, { nbt ->
                nbt.mergeCompound(this)
            })
            return
        }
        val meta: ItemMeta = item.getItemMeta()
        NBTReflectionUtil.getUnhandledNBTTags(meta)
            .putAll(NBTReflectionUtil.getUnhandledNBTTags(this.bukkitItem!!.getItemMeta()))
        item.setItemMeta(meta)
    }

    /**
     * 若物品带有此物品类型未知的任何标签则为 True。
     *
     * @return 存在自定义标签时为 true
     */
    @Deprecated("Deprecated in Java")
    override fun hasCustomNbtData(): Boolean {
        if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4))  // 1.20.5+ doesn't have any vanilla tags
            return this.hasNBTData()
        this.finalizeChanges()
        val meta: ItemMeta = this.bukkitItem!!.getItemMeta()
        return !NBTReflectionUtil.getUnhandledNBTTags(meta).isEmpty()
    }

    /**
     * 从 NBTItem 中移除所有自定义（非原版）NBT 标签。
     */
    @Deprecated("Deprecated in Java")
    override fun clearCustomNBT() {
        this.finalizeChanges()
        if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) {
            // 1.20.5+ doesn't have any vanilla tags
            this.setCompound(null)
            return
        }
        val meta: ItemMeta = this.bukkitItem!!.getItemMeta()
        NBTReflectionUtil.getUnhandledNBTTags(meta).clear()
        this.bukkitItem!!.setItemMeta(meta)
        this.updateCachedCompound()
    }

    /**
     * @return 修改后的 ItemStack
     */
    fun getItem(): ItemStack {
        return this.bukkitItem!!
    }

    protected fun setItem(item: ItemStack) {
        this.bukkitItem = item
    }

    /**
     * 若物品带有 NBT 数据则返回 true。在调用 remove 等方法之前
     * 需要先检查这一点，否则值可能不正确！
     *
     * @return 该 ItemStack 是否拥有 NBTCompound。
     */
    override fun hasNBTData(): Boolean {
        return this.getCompound() != null
    }

    /**
     * 提供对内部 [ItemStack] 的 [ItemMeta] 的安全访问。
     * 在此作用域内支持的操作：- [ItemMeta] 的任意 get/set 方法
     * - [NBTItem] 上的任意 getter
     *
     * 在此作用域内对 [NBTItem] 所做的所有修改都会在
     * 结束时被还原。
     *
     * @param handler
     */
    override fun modifyMeta(handler: BiConsumer<ReadableNBT, ItemMeta>) {
        this.finalizeChanges()
        val meta: ItemMeta = this.bukkitItem!!.getItemMeta()
        handler.accept(NBTContainer(this.getResolvedObject()).setReadOnly(true), meta)
        this.bukkitItem!!.setItemMeta(meta)
        this.updateCachedCompound()
        if (this.directApply) {
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) throw NbtApiException(
                "Direct apply mode meta changes don't work anymore in 1.20.5+. Please switch to the modern NBT.modify sytnax!"
            )
            this.applyNBT(this.originalSrcStack!!)
        }
    }

    /**
     * 提供对内部 [ItemStack] 的 [ItemMeta] 的安全访问。
     * 在此作用域内支持的操作：- [ItemMeta] 的任意 get/set 方法
     * - [NBTItem] 上的任意 getter
     *
     * 在此作用域内对 [NBTItem] 所做的所有修改都会在
     * 结束时被还原。
     *
     * @param handler
     */
    override fun <T : ItemMeta> modifyMeta(type: Class<T>, handler: BiConsumer<ReadableNBT, T>) {
        this.finalizeChanges()

        val meta: T = this.bukkitItem!!.getItemMeta() as T
        handler.accept(NBTContainer(this.getResolvedObject()).setReadOnly(true), meta)
        this.bukkitItem!!.setItemMeta(meta)
        this.updateCachedCompound()
        if (this.directApply) this.applyNBT(this.originalSrcStack!!)
    }

    override fun saveCompound() {
        if (this.directApply) this.applyNBT(this.originalSrcStack!!)
    }

    companion object {
        /**
         * 辅助方法，将 [ItemStack] 连同其全部数据（如材质、损伤值、数量和标签）
         * 转换为 [NBTContainer]。
         *
         * @param item
         * @return 包含该物品数据的独立 [NBTContainer]
         */
        @Deprecated("Deprecated in Java")
        @JvmStatic
        fun convertItemtoNBT(item: ItemStack?): NBTContainer {
            return NBTReflectionUtil.convertNMSItemtoNBTCompound(ReflectionMethod.ITEMSTACK_NMSCOPY.run(null, item))
        }

        /**
         * 辅助方法，执行 "convertItemtoNBT" 的逆操作。使用 [NBTCompound]
         * 创建 [ItemStack]
         *
         * @param comp
         * @return 使用该 [NBTCompound] 数据的 ItemStack
         */
        @Deprecated("Deprecated in Java")
        @JvmStatic
        fun convertNBTtoItem(comp: NBTCompound): ItemStack {
            return ReflectionMethod.ITEMSTACK_BUKKITMIRROR.run(
                null,
                NBTReflectionUtil.convertNBTCompoundtoNMSItem(comp)
            ) as ItemStack
        }

        /**
         * 辅助方法，将 [ItemStack][] 连同其全部数据（如材质、损伤值、数量和标签）
         * 转换为 [NBTContainer]。这是自定义实现，
         * 不适用于原版代码（潜影盒内容等）。
         *
         * @param items
         * @return 包含这些物品数据的独立 [NBTContainer]
         */
        @Deprecated("Deprecated in Java")
        @JvmStatic
        fun convertItemArraytoNBT(items: Array<ItemStack>): NBTContainer {
            val container: NBTContainer = NBTContainer()
            container.setInteger("size", items.size)
            val list: NBTCompoundList = container.getCompoundList("items")!!
            for (i in items.indices) {
                val item: ItemStack = items[i]
                if (item == null || item.getType() === Material.AIR) continue
                val entry: NBTListCompound = list.addCompound()
                entry.setInteger("Slot", i)
                entry.mergeCompound(convertItemtoNBT(item))
            }
            return container
        }

        /**
         * 辅助方法，执行 "convertItemArraytoNBT" 的逆操作。使用 [NBTCompound]
         * 创建 [ItemStack][]。这是自定义实现，
         * 不适用于原版代码（潜影盒内容等）。
         *
         * 数据无效时返回 null。数组中的空槽位会用
         * AIR 物品堆填充！
         *
         * @param comp
         * @return 使用该 [NBTCompound] 数据的 ItemStack[]
         */
        @Deprecated("Deprecated in Java")
        @JvmStatic
        fun convertNBTtoItemArray(comp: NBTCompound): Array<ItemStack>? {
            if (!comp.hasTag("size")) return null
            val rebuild: Array<ItemStack> =
                arrayOfNulls<ItemStack>(comp.getInteger("size")!!.toInt()) as Array<ItemStack>
            for (i in rebuild.indices) rebuild[i] = ItemStack(Material.AIR)
            if (!comp.hasTag("items")) return rebuild
            val list: NBTCompoundList = comp.getCompoundList("items")!!
            for (lcomp in list) if (lcomp is NBTCompound) {
                val slot: Int = lcomp.getInteger("Slot")!!.toInt()
                rebuild[slot] = convertNBTtoItem(lcomp as NBTCompound)
            }
            return rebuild
        }
    }
}
