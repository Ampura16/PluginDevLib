package top.brmc.devlib.remain.nbt

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.function.Consumer
import java.util.function.Function
import org.bukkit.Chunk
import org.bukkit.block.Block
import org.bukkit.block.BlockState
import org.bukkit.entity.Entity
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common

/**
 * 用于简洁、简单地访问 nbt 的通用工具类。
 *
 * @author tr7zw
 */
object NBT {
    /**
     * 供 shade 版本在 onEnable 期间预加载并检查 API 的工具方法。此方法不会抛出异常，
     * 而是将其记录到日志。如果出现根本性问题、NBTAPI 处于无法正常工作的状态，
     * 则返回 false，此时由进行 shade 的插件自行处理。注意：
     * 在 onLoad 期间调用此方法会导致失败，因此请等到
     * onEnable。
     *
     * @return 若一切正常则为 true
     */
    @JvmStatic
    fun preloadApi(): Boolean {
        try {
            // boiled down version of the plugin selfcheck without tests
            if (MinecraftVersion.getVersion() === MinecraftVersion.UNKNOWN) {
                NbtApiException.confirmedBroken = true
                return false
            }
            for (c in ClassWrapper.values()) if (c.isEnabled() && c.getClazz() == null) {
                NbtApiException.confirmedBroken = true
                return false
            }
            for (method in ReflectionMethod.values()) if (method.isCompatible() && !method.isLoaded()) {
                NbtApiException.confirmedBroken = true
                return false
            }
            // not settings NbtApiException.confirmedBroken = false, as no actual tests were done.
            // This just means the version was found, and all reflections seem to work.
            return true
        } catch (ex: Exception) {
            NbtApiException.confirmedBroken = true
            Common.error(ex, "[NBTAPI] Error during the selfcheck!")

            return false
        }
    }

    /**
     * 获取物品 NBT 的只读实例。由于需要创建 ItemStack 的副本，此方法比调用 NBT.get
     * 稍慢，但允许在无上下文的情况下访问数据。
     *
     * @param item
     * @return
     */
    @JvmStatic
    fun readNbt(item: ItemStack): ReadableNBT {
        return NBTItem(item.clone(), false, true, false)
    }

    /**
     * 接收一个 ItemStack，以及一个接收 ReadableNBT 并返回泛型类型 T 的函数。
     * 然后返回将该函数应用于新建 NBTItem
     * 的结果
     *
     * @param item   要从中获取 NBT 的物品堆
     * @param getter 接收 ReadableNBT 并返回 T 类型值的
     * 函数。
     * @return 函数的返回结果。
     */
    @JvmStatic
    fun <T> get(item: ItemStack, getter: Function<ReadableItemNBT, T>): T {
        val nbt: NBTItem = NBTItem(item, false, true, false)
        val ret: T = getter.apply(nbt)
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        nbt.setClosed()
        return ret
    }

    /**
     * 接收一个 ItemStack，以及一个接收 ReadableNBT 的 Consumer。将该
     * Consumer 应用于物品的 NBT
     *
     * @param item 要从中获取 NBT 的物品堆
     */
    @JvmStatic
    fun get(item: ItemStack, getter: Consumer<ReadableItemNBT>) {
        val nbt: NBTItem = NBTItem(item, false, true, false)
        getter.accept(nbt)
        nbt.setClosed()
    }

    /**
     * 接收一个实体，以及一个接收 ReadableNBT 并返回泛型类型 T 的函数，
     * 并返回该函数的结果
     *
     * @param entity 要从中获取 NBT 的实体
     * @param getter 接收 ReadableNBT 并返回一个值的函数。
     * @return 函数的返回结果。
     */
    @JvmStatic
    fun <T> get(entity: Entity, getter: Function<ReadableNBT, T>): T {
        val nbt: NBTEntity = NBTEntity(entity, true)
        val ret: T = getter.apply(nbt)
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        nbt.setClosed()
        return ret
    }

    /**
     * 接收一个 Entity，以及一个接收 ReadableNBT 的 Consumer。将该
     * Consumer 应用于实体的 NBT
     *
     * @param entity 要从中获取 NBT 的实体
     */
    @JvmStatic
    fun get(entity: Entity, getter: Consumer<ReadableNBT>) {
        val nbt: NBTEntity = NBTEntity(entity, true)
        getter.accept(nbt)
        nbt.setClosed()
    }

    /**
     * 接收一个方块状态，以及一个接收可读 NBT 并返回 T 类型值的函数。
     * 然后返回将该函数应用于根据该方块状态新建的
     * NBTTileEntity 所得到的值
     *
     * @param blockState 要从中获取 NBT 的方块的方块状态。
     * @param getter     接收 ReadableNBT 并返回 T 类型值的
     * 函数。
     * @return 返回类型与 getter 函数的返回类型相同。
     */
    @JvmStatic
    fun <T> get(blockState: BlockState, getter: Function<ReadableNBT, T>): T {
        val nbt: NBTTileEntity = NBTTileEntity(blockState, true)
        val ret: T = getter.apply(nbt)
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        nbt.setClosed()
        return ret
    }

    /**
     * 接收一个 BlockEntity，以及一个接收 ReadableNBT 的 Consumer。将该
     * Consumer 应用于方块实体的 NBT
     *
     * @param blockState 要从中获取 NBT 的方块的方块状态。
     */
    @JvmStatic
    fun get(blockState: BlockState, getter: Consumer<ReadableNBT>) {
        val nbt: NBTTileEntity = NBTTileEntity(blockState, true)
        getter.accept(nbt)
        nbt.setClosed()
    }

    /**
     * 接收一个实体，以及一个接收 ReadableNBT 并返回泛型类型 T 的函数，
     * 并返回将该函数应用于实体持久化数据容器
     * 的结果
     *
     * @param entity 要从中获取数据的实体
     * @param getter 接收 ReadableNBT 并返回 T 类型值的
     * 函数。
     * @return 返回类型为 T，即泛型类型。
     */
    @JvmStatic
    fun <T> getPersistentData(entity: Entity, getter: Function<ReadableNBT, T>): T {
        val ret: T = getter.apply(NBTEntity(entity).getPersistentDataContainer())
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        return ret
    }

    /**
     * 接收一个方块实体，以及一个接收 ReadableNBT 并返回泛型类型 T 的函数，
     * 并返回将该函数应用于方块实体持久化数据容器
     * 的结果
     *
     * @param blockState 要从中获取数据的方块的方块状态。
     * @param getter     接收 ReadableNBT 并返回 T 类型值的
     * 函数。
     * @return NBT 标签的值。
     */
    @JvmStatic
    fun <T> getPersistentData(blockState: BlockState, getter: Function<ReadableNBT, T>): T {
        val ret: T = getter.apply(NBTTileEntity(blockState).getPersistentDataContainer()!!)
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        return ret
    }

    /**
     * 接收一个 ItemStack，对其 NBT 应用函数，并返回该函数
     * 的结果
     *
     * @param item     要修改的物品
     * @param function 将应用于该物品的函数。
     * @return 函数的返回值。
     */
    @JvmStatic
    fun <T> modify(item: ItemStack, function: Function<ReadWriteItemNBT, T>): T {
        val nbti: NBTItem = NBTItem(item, false, false, true)
        val `val`: T = function.apply(nbti)
        nbti.finalizeChanges()
        if (`val` is ReadableNBT || `val` is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        nbti.setClosed()
        return `val`
    }

    /**
     * 接收一个 ItemStack 和一个 Consumer&lt;ReadWriteNBT&gt;，然后将该
     * Consumer 应用于 ItemStack 的 NBT
     *
     * @param item     要修改的物品
     * @param consumer 用于修改 NBT 的 consumer。
     */
    @JvmStatic
    fun modify(item: ItemStack, consumer: Consumer<ReadWriteItemNBT>) {
        val nbti: NBTItem = NBTItem(item, false, false, true)
        consumer.accept(nbti)
        nbti.finalizeChanges()
        nbti.setClosed()
    }

    /**
     * 接收一个实体，以及一个接收 ReadWriteNBT 并返回泛型类型 T 的函数。
     * 然后返回该函数的结果
     *
     * @param entity   要修改的实体
     * @param function 将被调用的函数。
     * @return 返回类型与该函数的返回类型相同。
     */
    @JvmStatic
    fun <T> modify(entity: Entity, function: Function<ReadWriteNBT, T>): T {
        val nbtEnt: NBTEntity = NBTEntity(entity)
        val cont: NBTContainer = NBTContainer(nbtEnt.getCompound())
        val ret: T = function.apply(cont)
        nbtEnt.setCompound(cont.getCompound())
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        nbtEnt.setClosed()
        return ret
    }

    /**
     * 接收一个 ItemStack 和一个 Consumer&lt;ReadWriteNBT&gt;，然后将该
     * Consumer 以 NBT 形式应用于 ItemStack 的组件。仅适用于 1.20.5+。
     * 此方法开销较大，请勿滥用。
     *
     * @param item     要修改其组件的物品
     * @param consumer 用于修改组件的 consumer。
     */
    @JvmStatic
    fun modifyComponents(item: ItemStack, consumer: Consumer<ReadWriteNBT>) {
        if (!MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) throw NbtApiException("This method only works for 1.20.5+!")
        val nbti: ReadWriteNBT = itemStackToNBT(item)
        consumer.accept(nbti.getOrCreateCompound("components"))
        val tmp: ItemStack = itemStackFromNBT(nbti)
        item.setItemMeta(tmp.getItemMeta())
    }

    /**
     * 接收一个 ItemStack 和一个 Consumer&lt;ReadWriteNBT&gt;，然后将该
     * Consumer 以 NBT 形式应用于 ItemStack 的组件。仅适用于 1.20.5+。
     * 此方法开销较大，请勿滥用。
     *
     * @param item     要修改其组件的物品
     * @param function 用于修改组件的 consumer。
     * @return 返回类型与该函数的返回类型相同。
     */
    @JvmStatic
    fun <T> modifyComponents(item: ItemStack, function: Function<ReadWriteNBT, T>): T {
        if (!MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) throw NbtApiException("This method only works for 1.20.5+!")
        val nbti: ReadWriteNBT = itemStackToNBT(item)
        val ret: T = function.apply(nbti.getOrCreateCompound("components"))
        val tmp: ItemStack = itemStackFromNBT(nbti)
        item.setItemMeta(tmp.getItemMeta())
        return ret
    }

    /**
     * 接收一个 ItemStack 和一个 Consumer&lt;ReadWriteNBT&gt;，然后将该
     * Consumer 以 NBT 形式应用于 ItemStack 的组件。仅适用于 1.20.5+。
     * 此方法开销较大，请尽量缓存结果/合理使用。
     *
     * @param item     要读取其组件的物品
     * @param consumer 用于读取组件的 consumer。
     */
    @JvmStatic
    fun getComponents(item: ItemStack, consumer: Consumer<ReadableNBT>) {
        if (!MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) throw NbtApiException("This method only works for 1.20.5+!")
        val nbti: ReadWriteNBT = itemStackToNBT(item)
        consumer.accept(nbti.getOrCreateCompound("components"))
    }

    /**
     * 接收一个 ItemStack 和一个 Consumer&lt;ReadWriteNBT&gt;，然后将该
     * Consumer 以 NBT 形式应用于 ItemStack 的组件。仅适用于 1.20.5+。
     * 此方法开销较大，请尽量缓存结果/合理使用。
     *
     * @param item     要读取其组件的物品
     * @param function 用于读取组件的 consumer。
     * @return 返回类型与该函数的返回类型相同。
     */
    @JvmStatic
    fun <T> getComponents(item: ItemStack, function: Function<ReadableNBT, T>): T {
        if (!MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) throw NbtApiException("This method only works for 1.20.5+!")
        val nbti: ReadWriteNBT = itemStackToNBT(item)
        return function.apply(nbti.getOrCreateCompound("components"))
    }

    /**
     * 接收一个实体，以及一个接收 ReadWriteNBT 的函数，并将该
     * 函数应用于该实体
     *
     * @param entity   要修改的实体
     * @param consumer 将以 NBTEntity 为参数调用的 consumer。
     */
    @JvmStatic
    fun modify(entity: Entity, consumer: Consumer<ReadWriteNBT>) {
        val nbtEnt: NBTEntity = NBTEntity(entity)
        val cont: NBTContainer = NBTContainer(nbtEnt.getCompound())
        consumer.accept(cont)
        nbtEnt.setCompound(cont.getCompound())
        nbtEnt.setClosed()
    }

    /**
     * 接收一个实体，以及一个接收实体持久化数据的 ReadWriteNBT 并返回泛型类型 T
     * 的函数。然后返回该函数
     * 的结果
     *
     * @param entity   要修改其数据的实体。
     * @param function 将被调用的函数。
     * @return 返回类型与该函数的返回类型相同。
     */
    @JvmStatic
    fun <T> modifyPersistentData(entity: Entity, function: Function<ReadWriteNBT, T>): T {
        val ret: T = function.apply(NBTEntity(entity).getPersistentDataContainer())
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        return ret
    }

    /**
     * 允许你修改实体的持久化数据，且没有任何返回
     * 值
     *
     * @param entity   要修改的实体
     * @param consumer 用于修改持久化数据的 consumer。
     */
    @JvmStatic
    fun modifyPersistentData(entity: Entity, consumer: Consumer<ReadWriteNBT>) {
        consumer.accept(NBTEntity(entity).getPersistentDataContainer())
    }

    /**
     * 接收一个方块状态，以及一个接收 ReadWriteNBT 并返回泛型类型 T 的函数。
     * 然后返回该函数的结果
     *
     * @param blockState 要修改的方块状态
     * @param function   将被调用的函数。
     * @return 返回类型与该函数的返回类型相同。
     */
    @JvmStatic
    fun <T> modify(blockState: BlockState, function: Function<ReadWriteNBT, T>): T {
        val blockEnt: NBTTileEntity = NBTTileEntity(blockState)
        val cont: NBTContainer = NBTContainer(blockEnt.getCompound())
        val ret: T = function.apply(cont)
        blockEnt.setCompound(cont.getCompound())
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        blockEnt.setClosed()
        return ret
    }

    /**
     * 接收一个方块状态和一个 consumer，然后用该方块状态创建新的
     * NBTTileEntity 对象，再将该
     * NBTTileEntity 对象传给 consumer
     *
     * @param blockState 要修改的方块状态
     * @param consumer   一个 Consumer&lt;ReadWriteNBT&gt;。这是一个接收
     * ReadWriteNBT 并对其进行处理的函数。
     */
    @JvmStatic
    fun modify(blockState: BlockState, consumer: Consumer<ReadWriteNBT>) {
        val blockEnt: NBTTileEntity = NBTTileEntity(blockState)
        val cont: NBTContainer = NBTContainer(blockEnt.getCompound())
        consumer.accept(cont)
        blockEnt.setCompound(cont.getCompound())
        blockEnt.setClosed()
    }

    /**
     * 接收一个方块状态，以及一个接收方块实体持久化数据的 ReadWriteNBT
     * 并返回泛型类型 T 的函数。然后返回该
     * 函数的结果
     *
     * @param blockState 要修改的方块的方块状态。
     * @param function   将被调用以修改 NBT 数据的函数。
     * @return 返回类型与该函数的返回类型相同。
     */
    @JvmStatic
    fun <T> modifyPersistentData(blockState: BlockState, function: Function<ReadWriteNBT, T>): T {
        val ret: T = function.apply(NBTTileEntity(blockState).getPersistentDataContainer()!!)
        if (ret is ReadableNBT || ret is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        return ret
    }

    /**
     * 接收一个方块状态和一个 consumer，然后以方块实体的
     * 持久化数据容器调用该 consumer
     *
     * @param blockState 要修改的方块的方块状态。
     * @param consumer   一个 Consumer&lt;ReadWriteNBT&gt;。这是一个接收
     * ReadWriteNBT 并对其进行处理的函数。
     */
    @JvmStatic
    fun modifyPersistentData(blockState: BlockState, consumer: Consumer<ReadWriteNBT>) {
        consumer.accept(NBTTileEntity(blockState).getPersistentDataContainer()!!)
    }

    /**
     * 将 ItemStack 转换为 ReadWriteNBT 对象
     *
     * @param itemStack 要转换为 NBT 的物品堆。
     * @return ReadWriteNBT 对象。
     */
    @JvmStatic
    fun itemStackToNBT(itemStack: ItemStack?): ReadWriteNBT {
        return NBTItem.convertItemtoNBT(itemStack)
    }

    /**
     * 将 ReadableNBT 对象转换为 ItemStack
     *
     * @param compound 要转换为 ItemStack 的 NBT 标签
     * @return ItemStack
     */
    @JvmStatic
    fun itemStackFromNBT(compound: ReadableNBT): ItemStack {
        return NBTItem.convertNBTtoItem(compound as NBTCompound)
    }

    /**
     * 将 ItemStack 数组转换为 ReadWriteNBT 对象
     *
     * @param itemStacks 要转换为 NBT 的 ItemStack[]
     * @return NBTItem 对象。
     */
    @JvmStatic
    fun itemStackArrayToNBT(itemStacks: Array<ItemStack>): ReadWriteNBT {
        return NBTItem.convertItemArraytoNBT(itemStacks)
    }

    /**
     * 将 ReadableNBT 对象转换为 ItemStack 数组
     *
     * @param compound 要转换为 ItemStack 数组的 NBT 标签。
     * @return ItemStack 数组。
     */
    @JvmStatic
    fun itemStackArrayFromNBT(compound: ReadableNBT): Array<ItemStack>? {
        return NBTItem.convertNBTtoItemArray(compound as NBTCompound)
    }

    /**
     * 创建并返回新的 NBTContainer 对象。
     *
     * @return NBTContainer 类的新实例。
     */
    @JvmStatic
    fun createNBTObject(): ReadWriteNBT {
        return NBTContainer()
    }

    /**
     * 接收一个 nbt json 字符串，并返回 ReadWriteNBT 对象
     *
     * @param nbtString 要解析的 NBT 字符串。
     * @return 新的 ReadWriteNBT 对象。
     */
    @JvmStatic
    fun parseNBT(nbtString: String): ReadWriteNBT {
        return NBTContainer(nbtString)
    }

    /**
     * 读取 NBT 流并返回 ReadWriteNBT 对象
     *
     * @param stream 要读取的 NBT 流。
     * @return 新的 ReadWriteNBT 对象。
     */
    @JvmStatic
    fun readNBT(stream: InputStream): ReadWriteNBT {
        return NBTContainer(stream)
    }

    /**
     * 供使用 NMS 的其他开发者使用的辅助方法。可将任意
     * net.minecraft.nbt.CompoundTag 包装为 NBTAPI 的 ReadWriteNBT 对象。
     *
     * @param nmsNbtTag 必须是有效的 net.minecraft.nbt.CompoundTag
     * @return 新的 ReadWriteNBT 对象。
     */
    @JvmStatic
    fun wrapNMSTag(nmsNbtTag: Any): ReadWriteNBT {
        return NBTContainer(nmsNbtTag)
    }

    /**
     * 创建一个使用 @param file 存储数据的 NBTFileHandle。如果该文件
     * 存在，则加载其数据，否则创建新文件。
     *
     * @param file
     * @throws IOException
     */
    @Throws(IOException::class)
    @JvmStatic
    fun getFileHandle(file: File): NBTFileHandle {
        return NBTFile(file)
    }

    /**
     * 从所提供的文件读取 NBT 数据。
     *
     * 若文件不存在则返回空标签。
     *
     * @param file 要读取的文件
     * @return 文件数据的 ReadWriteNBT
     * @throws IOException 异常
     */
    @Throws(IOException::class)
    @JvmStatic
    fun readFile(file: File): ReadWriteNBT {
        return NBTFile.readFrom(file)
    }

    /**
     * 将 NBT 数据保存到所提供的文件。
     *
     * 若文件已存在，会将其完全覆盖。
     *
     * @param file 文件
     * @param nbt  NBT 数据
     * @throws IOException 异常
     */
    @Throws(IOException::class)
    @JvmStatic
    fun writeFile(file: File, nbt: ReadWriteNBT) {
        NBTFile.saveTo(file, nbt as NBTCompound)
    }

    /**
     * 根据带注解的接口，为 NBT 创建只读代理类。
     *
     * @param T
     * @param item
     * @param wrapper
     * @return
     */
    @JvmStatic
    fun <T : NBTProxy> readNbt(item: ItemStack, wrapper: Class<T>): T {
        return ProxyBuilder(NBTItem(item, false, true, false), wrapper).readOnly().build()
    }

    /**
     * 根据带注解的接口，为 NBT 创建只读代理类。
     *
     * @param T
     * @param entity
     * @param wrapper
     * @return
     */
    @JvmStatic
    fun <T : NBTProxy> readNbt(entity: Entity, wrapper: Class<T>): T {
        return ProxyBuilder(NBTEntity(entity, true), wrapper).readOnly().build()
    }

    /**
     * 根据带注解的接口，为 NBT 创建只读代理类。
     *
     * @param T
     * @param blockState
     * @param wrapper
     * @return
     */
    @JvmStatic
    fun <T : NBTProxy> readNbt(blockState: BlockState, wrapper: Class<T>): T {
        return ProxyBuilder(NBTTileEntity(blockState, true), wrapper).readOnly().build()
    }

    /**
     * 接收一个 ItemStack，对其包装在代理中的 NBT 应用函数，并
     * 返回该函数的结果
     *
     * @param item     目标物品
     * @param wrapper  目标代理类
     * @param function 将应用于该物品的函数。
     * @return 函数的返回值。
     */
    @JvmStatic
    fun <T, X : NBTProxy> modify(item: ItemStack, wrapper: Class<X>, function: Function<X, T>): T {
        val nbti: NBTItem = NBTItem(item, false, false, true)
        val `val`: T = function.apply(ProxyBuilder(nbti, wrapper).build())
        nbti.finalizeChanges()
        if (`val` is ReadableNBT || `val` is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")
        nbti.setClosed()
        return `val`
    }

    /**
     * 接收一个 ItemStack，对其包装在代理中的 NBT 应用函数。
     *
     * @param item     要修改的物品
     * @param wrapper  目标代理类
     * @param consumer 用于修改 NBT 的 consumer。
     */
    @JvmStatic
    fun <X : NBTProxy> modify(item: ItemStack, wrapper: Class<X>, consumer: Consumer<X>) {
        val nbti: NBTItem = NBTItem(item, false, false, true)
        consumer.accept(ProxyBuilder(nbti, wrapper).build())
        nbti.finalizeChanges()
        nbti.setClosed()
    }

    /**
     * 接收一个实体和一个函数，通过代理修改该实体
     *
     * @param entity   要修改的实体
     * @param wrapper  目标代理类
     * @param consumer 将以代理为参数调用的 consumer。
     */
    @JvmStatic
    fun <X : NBTProxy> modify(entity: Entity, wrapper: Class<X>, consumer: Consumer<X>) {
        val nbtEnt: NBTEntity = NBTEntity(entity)
        val cont: NBTContainer = NBTContainer(nbtEnt.getCompound())
        consumer.accept(ProxyBuilder(cont, wrapper).build())
        nbtEnt.setCompound(cont.getCompound())
        cont.setClosed()
    }

    /**
     * 接收一个实体和一个函数，通过代理修改该实体
     *
     * @param entity   要修改的实体
     * @param wrapper  目标代理类
     * @param function 将以代理为参数调用的函数。
     * @return 函数的返回值。
     */
    @JvmStatic
    fun <T, X : NBTProxy> modify(entity: Entity, wrapper: Class<X>, function: Function<X, T>): T {
        val nbtEnt: NBTEntity = NBTEntity(entity)
        val cont: NBTContainer = NBTContainer(nbtEnt.getCompound())
        val `val`: T = function.apply(ProxyBuilder(cont, wrapper).build())
        nbtEnt.setCompound(cont.getCompound())
        cont.setClosed()
        return `val`
    }

    /**
     * 接收一个方块实体和一个函数，通过代理修改该实体
     *
     * @param blockState 要修改的方块状态
     * @param wrapper    目标代理类
     * @param consumer   将被调用的 Consumer。
     */
    @JvmStatic
    fun <X : NBTProxy> modify(blockState: BlockState, wrapper: Class<X>, consumer: Consumer<X>) {
        val blockEnt: NBTTileEntity = NBTTileEntity(blockState)
        val cont: NBTContainer = NBTContainer(blockEnt.getCompound())
        consumer.accept(ProxyBuilder(cont, wrapper).build())
        blockEnt.setCompound(cont)
        cont.setClosed()
    }

    /**
     * 接收一个方块实体和一个函数，通过代理修改该实体
     *
     * @param blockState 要修改的方块状态
     * @param wrapper    目标代理类
     * @param function   将被调用的函数。
     * @return 函数的返回值。
     */
    @JvmStatic
    fun <T, X : NBTProxy> modify(blockState: BlockState, wrapper: Class<X>, function: Function<X, T>): T {
        val blockEnt: NBTTileEntity = NBTTileEntity(blockState)
        val cont: NBTContainer = NBTContainer(blockEnt.getCompound())
        val `val`: T = function.apply(ProxyBuilder(cont, wrapper).build())
        blockEnt.setCompound(cont)
        cont.setClosed()
        return `val`
    }

    /**
     * 读取之前存储在区块持久化数据容器中的方块专属数据。
     *
     * 数据存储在区块持久化数据容器的 `blocks` compound 中，
     * 使用 `X_Y_Z` 形式的键，其中 X、Y、Z
     * 为方块的坐标。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param block    要读取其存储数据的方块
     * @param consumer 接收数据的 [ReadableNBT] 视图的
     * consumer
     */
    @JvmStatic
    fun readChunkPDC(block: Block, consumer: Consumer<ReadableNBT>) {
        processBlockChunkPDC<Any?>(block, false, Function { nbt ->
            consumer.accept(nbt)
            null
        })
    }

    /**
     * 从区块的持久化数据容器读取方块专属数据，并
     * 应用函数以产生结果。
     *
     * 数据存储在区块持久化数据容器的 `blocks` compound 中，
     * 使用 `X_Y_Z` 形式的键，其中 X、Y、Z
     * 为方块的坐标。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param block    要读取其存储数据的方块
     * @param function 处理 [ReadableNBT] 并
     * 返回一个值的函数
     * @param T      返回值的类型
     * @return 将函数应用于数据后的结果
     */
    @JvmStatic
    fun <T> readAndGetChunkPDC(block: Block, function: Function<ReadableNBT, T>): T {
        return processBlockChunkPDC<T>(block, false, function::apply)
    }

    /**
     * 修改存储在区块持久化数据容器中的方块专属数据。
     *
     * 数据存储在区块持久化数据容器的 `blocks` compound 中，
     * 使用 `X_Y_Z` 形式的键，其中 X、Y、Z
     * 为方块的坐标。
     *
     * **注意：**即使方块被破坏、替换、移动
     * 或炸毁，数据也会保留。不再需要时，你应手动移除这些数据。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param block    要修改其数据的方块
     * @param consumer 接收 [ReadWriteNBT] 并
     * 进行修改的 consumer
     */
    @JvmStatic
    fun modifyChunkPDC(block: Block, consumer: Consumer<ReadWriteNBT>) {
        processBlockChunkPDC<Any?>(block, true, Function { nbt ->
            consumer.accept(nbt)
            null
        })
    }

    /**
     * 修改区块持久化数据容器中的方块专属数据，并
     * 返回根据修改后的数据计算出的结果。
     *
     * 数据存储在区块持久化数据容器的 `blocks` compound 中，
     * 使用 `X_Y_Z` 形式的键，其中 X、Y、Z
     * 为方块的坐标。
     *
     * **注意：**即使方块被破坏、替换、移动
     * 或炸毁，数据也会保留。不再需要时，你应手动移除这些数据。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param block    要修改其数据的方块
     * @param function 接收 [ReadWriteNBT]、对其进行修改
     * 并返回一个值的函数
     * @param T      返回值的类型
     * @return 修改后函数的结果
     */
    @JvmStatic
    fun <T> modifyAndGetChunkPDC(block: Block, function: Function<ReadWriteNBT, T>): T {
        return processBlockChunkPDC<T>(block, true, function::apply)
    }

    /*
	 * Resolve the block's compound inside the chunk's persistent data container and
	 * hand it to the given action, pruning empty leftovers when writing.
	 */
    private fun <T> processBlockChunkPDC(
        block: Block,
        createIfAbsent: Boolean,
        action: Function<NBTCompound, T>
    ): T {
        checkChunkPersistentDataSupported()

        val blockKey: String = "${block.getX()}_${block.getY()}_${block.getZ()}"
        val chunkData: NBTCompound =
            NBTPersistentDataContainer(block.getChunk().getPersistentDataContainer(), !createIfAbsent)
        val blocksData: NBTCompound? =
            if (createIfAbsent) chunkData.getOrCreateCompound("blocks") else chunkData.getCompound("blocks")

        var blockData: NBTCompound? = null

        if (createIfAbsent) blockData = blocksData!!.getOrCreateCompound(blockKey)
        else {
            blockData = if (blocksData == null) null else blocksData.getCompound(blockKey)

            if (blockData == null) blockData = NBTContainer().setReadOnly(true)
        }

        val result: T = action.apply(blockData!!)

        if (createIfAbsent) {
            if (blockData!!.isEmpty()) blocksData!!.removeKey(blockKey)

            if (blocksData!!.isEmpty()) chunkData.removeKey("blocks")
        }

        if (result is ReadableNBT || result is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")

        return result
    }

    /**
     * 读取区块的持久化数据容器。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param chunk    要读取其持久化数据的区块
     * @param consumer 接收数据的 [ReadableNBT] 视图的
     * consumer
     */
    @JvmStatic
    fun readChunkPDC(chunk: Chunk, consumer: Consumer<ReadableNBT>) {
        processChunkPDC<Any?>(chunk, false, Function { nbt ->
            consumer.accept(nbt)
            null
        })
    }

    /**
     * 读取区块的持久化数据容器，并应用函数以产生
     * 结果。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param chunk    要读取其持久化数据的区块
     * @param function 处理 [ReadableNBT] 并
     * 返回一个值的函数
     * @param T      返回值的类型
     * @return 将函数应用于数据后的结果
     */
    @JvmStatic
    fun <T> readAndGetChunkPDC(chunk: Chunk, function: Function<ReadableNBT, T>): T {
        return processChunkPDC<T>(chunk, false, function::apply)
    }

    /**
     * 修改区块的持久化数据容器。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param chunk    要修改其持久化数据的区块
     * @param consumer 接收 [ReadWriteNBT] 并
     * 进行修改的 consumer
     */
    @JvmStatic
    fun modifyChunkPDC(chunk: Chunk, consumer: Consumer<ReadWriteNBT>) {
        processChunkPDC<Any?>(chunk, true, Function { nbt ->
            consumer.accept(nbt)
            null
        })
    }

    /**
     * 修改区块的持久化数据容器，并返回根据修改后的数据
     * 计算出的结果。
     *
     * **Minecraft 版本：**此方法需要 **1.16.4 或更高版本**。
     *
     * @param chunk    要修改其持久化数据的区块
     * @param function 接收 [ReadWriteNBT]、对其进行修改
     * 并返回一个值的函数
     * @param T      返回值的类型
     * @return 修改后函数的结果
     */
    @JvmStatic
    fun <T> modifyAndGetChunkPDC(chunk: Chunk, function: Function<ReadWriteNBT, T>): T {
        return processChunkPDC<T>(chunk, true, function::apply)
    }

    /*
	 * Hand the chunk's persistent data container to the given action.
	 */
    private fun <T> processChunkPDC(
        chunk: Chunk,
        createIfAbsent: Boolean,
        action: Function<NBTCompound, T>
    ): T {
        checkChunkPersistentDataSupported()

        val chunkData: NBTCompound = NBTPersistentDataContainer(chunk.getPersistentDataContainer(), !createIfAbsent)
        val result: T = action.apply(chunkData)

        if (result is ReadableNBT || result is ReadableNBTList<*>) throw NbtApiException("Tried returning part of the NBT to outside of the NBT scope!")

        return result
    }

    /*
	 * Chunks only carry a persistent data container since Minecraft 1.16.4.
	 */
    private fun checkChunkPersistentDataSupported() {
        if (!MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R3)) throw NbtApiException("This method is only available for the version " + MinecraftVersion.MC1_16_R3.name + " and above!")
    }
}
