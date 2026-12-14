package top.brmc.devlib.remain.nbt

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.Serializable
import java.lang.reflect.Field
import java.util.ArrayDeque
import java.util.Collections
import java.util.Deque
import java.util.Optional
import java.util.UUID
import org.bukkit.Bukkit
import org.bukkit.block.BlockState
import org.bukkit.entity.Entity
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import top.brmc.devlib.Common
import com.mojang.serialization.Codec
import com.mojang.serialization.DynamicOps

/**
 * 将 NBTApi 调用转换为对 NMS 代码的反射调用的工具类。所有
 * 方法都可能抛出 [NbtApiException]
 *
 * @author tr7zw
 */
object NBTReflectionUtil {
    private var field_unhandledTags: Field? = null
    private var field_handle: Field? = null
    private var type_custom_data: Any? = null
    private var registry_access: Any? = null
    @JvmField
    var itemstack_codec: Codec<Any>? = null
    @JvmField
    var nbtOps: DynamicOps<Any>? = null
    @JvmField
    var nbtRegistryOps: DynamicOps<Any>? = null
    @JvmField
    var problemReporter: Any? = null

    /**
     * 将对象转换为 Json 字符串
     *
     * @param obj
     * @return 表示该对象的 Json
     */
    @JvmStatic
    fun getString(obj: Any?): String {
        return Common.GSON.toJson(obj)
    }

    /**
     * 使用 Json 字符串创建给定类型的对象
     *
     * @param json
     * @param type
     * @return 创建出的对象；若 json 为 null 则为 null
     */
    @JvmStatic
    fun <T> deserializeJson(json: String?, type: Class<T>): T? {
        try {
            if (json == null) return null

            val obj: T = Common.GSON.fromJson(json, type)
            return type.cast(obj)
        } catch (ex: Exception) {
            throw NbtApiException("Error while converting json to " + type.getName(), ex)
        }
    }

    init {
        try {
            val f = ClassWrapper.CRAFT_METAITEM.getClazz()!!.getDeclaredField("unhandledTags")
            f.setAccessible(true)
            field_unhandledTags = f
        } catch (e: NoSuchFieldException) {
        }
        try {
            val f = ClassWrapper.CRAFT_ITEMSTACK.getClazz()!!.getDeclaredField("handle")
            f.setAccessible(true)
            field_handle = f
        } catch (e: NoSuchFieldException) {
        }
        if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) {
            try {
                val typeField: Field = ReflectionUtil.getMappedField(
                    ClassWrapper.NMS_DATACOMPONENTS.getClazz()!!,
                    "net.minecraft.core.component.DataComponents#CUSTOM_DATA"
                )
                type_custom_data = typeField.get(null)
            } catch (e: Exception) {
                Common.error(
                    e,
                    "Unable to find DataComponents#CUSTOM_DATA, NBTApi will not be able to read/write custom data on 1.20+"
                )
            }
            try {
                val nmsServer: Any = ReflectionMethod.NMSSERVER_GETSERVER.run(Bukkit.getServer())
                registry_access =
                    ReflectionMethod.NMSSERVER_GETREGISTRYACCESS.run(nmsServer)
                itemstack_codec = ReflectionUtil.getMappedField(
                    ClassWrapper.NMS_ITEMSTACK.getClazz()!!,
                    "net.minecraft.world.item.ItemStack#CODEC"
                ).get(null) as Codec<Any>
                nbtOps = ReflectionUtil.getMappedField(
                    ClassWrapper.NMS_NBTOPS.getClazz()!!,
                    "net.minecraft.nbt.NbtOps#INSTANCE"
                ).get(null) as DynamicOps<Any>
                if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) {
                    nbtRegistryOps =
                        ReflectionMethod.GET_SERIALIZATION_CONTEXT.run(
                            registry_access,
                            nbtOps
                        ) as DynamicOps<Any>
                    problemReporter = ReflectionUtil.getMappedField(
                        ClassWrapper.NMS_PROBLEM_REPORTER.getClazz()!!,
                        "net.minecraft.util.ProblemReporter#DISCARDING"
                    ).get(null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 获取给定 Bukkit 实体对应的 NMS 实体
     *
     * @param entity Bukkit 实体
     * @return NMS 实体
     */
    @JvmStatic
    fun getNMSEntity(entity: Entity): Any {
        try {
            return ReflectionMethod.CRAFT_ENTITY_GET_HANDLE.run(ClassWrapper.CRAFT_ENTITY.getClazz()!!.cast(entity))
        } catch (e: Exception) {
            throw NbtApiException("Exception while getting the NMS Entity from a Bukkit Entity!", e)
        }
    }

    /**
     * 将 InputStream 读取为 NMS Compound
     *
     * @param stream 任意 NBT 文件的 InputStream
     * @return NMS Compound
     */
    @JvmStatic
    fun readNBT(stream: InputStream?): Any {
        try {
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R3)) return ReflectionMethod.NBTFILE_READV2.run(
                null, stream,
                ReflectionMethod.NBTACCOUNTER_CREATE_UNLIMITED.run(null)
            )
            else return ReflectionMethod.NBTFILE_READ.run(null, stream)
        } catch (e: Exception) {
            try {
                stream?.close()
            } catch (ignore: IOException) {
            }
            throw NbtApiException("Exception while reading a NBT File!", e)
        }
    }

    /**
     * 将 NMS Compound 写入 OutputStream
     *
     * @param nbt    NMS Compound
     * @param stream 要写入的流
     * @return ???
     */
    @JvmStatic
    fun writeNBT(nbt: Any?, stream: OutputStream?): Any {
        try {
            return ReflectionMethod.NBTFILE_WRITE.run(null, nbt, stream)
        } catch (e: Exception) {
            throw NbtApiException("Exception while writing NBT!", e)
        }
    }

    /**
     * 从 CraftItemStack 获取 nms 句柄 ItemStack。传入 Spigot
     * ItemStack 会导致错误！
     *
     * @param item
     * @return
     */
    @JvmStatic
    fun getCraftItemHandle(item: ItemStack): Any {
        try {
            return field_handle!!.get(item)
        } catch (e: IllegalArgumentException) {
            throw NbtApiException("Error getting handle from " + item.javaClass, e)
        } catch (e: IllegalAccessException) {
            throw NbtApiException("Error getting handle from " + item.javaClass, e)
        }
    }

    /**
     * 将 Compound 写入 OutputStream
     *
     * @param comp   Compound
     * @param stream 要写入的流
     */
    @JvmStatic
    fun writeApiNBT(comp: NBTCompound, stream: OutputStream) {
        try {
            var workingtag: Any? = comp.getResolvedObject()
            if (workingtag == null) workingtag = ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()!!.newInstance()
            ReflectionMethod.NBTFILE_WRITE.run(null, workingtag, stream)
        } catch (e: Exception) {
            throw NbtApiException("Exception while writing NBT!", e)
        }
    }

    /**
     * 模拟 getOrCreateTag。如果物品还没有 Tag，会返回一个
     * 新的空标签。
     *
     * @param nmsitem
     * @return NMS Compound
     */
    @JvmStatic
    fun getItemRootNBTTagCompound(nmsitem: Any?): Any? {
        try {
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) {
                val customData: Any? = ReflectionMethod.NMSDATACOMPONENTHOLDER_GET.run(
                    nmsitem,
                    type_custom_data
                )
                if (customData == null) return null
                return ReflectionMethod.NMSCUSTOMDATA_GETCOPY.run(customData)
            } else {
                val answer: Any? = ReflectionMethod.NMSITEM_GETTAG.run(nmsitem)
                return answer
            }
        } catch (e: Exception) {
            throw NbtApiException("Exception while getting an Itemstack's NBTCompound!", e)
        }
    }

    /**
     * 将该 Compound 设置为物品的 NBT 或 CustomData
     *
     * @param nmsItem
     * @param compound
     */
    @JvmStatic
    fun setItemStackCompound(nmsItem: Any?, compound: Any?) {
        if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) {
            if (compound == null) ReflectionMethod.NMSITEM_SET.run(
                nmsItem,
                type_custom_data,
                null
            )
            else ReflectionMethod.NMSITEM_SET.run(
                nmsItem, type_custom_data,
                ObjectCreator.NMS_CUSTOMDATA.getInstance(compound)
            )
        } else ReflectionMethod.ITEMSTACK_SET_TAG.run(nmsItem, compound)
    }

    /**
     * 将 [NBTCompound] 转换为 NMS ItemStack
     *
     * @param nbtcompound 任意有效的 [NBTCompound]
     * @return NMS ItemStack
     */
    @JvmStatic
    fun convertNBTCompoundtoNMSItem(nbtcompound: NBTCompound): Any? {
        var nmsComp: Any? = null
        try {
            nmsComp = getToCompount(nbtcompound.getCompound(), nbtcompound)
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) {
                if (nbtcompound.hasTag("DataVersion", NBTType.NBTTagInt)) {
                    val dataVersion: Int = nbtcompound.getInteger("DataVersion")!!.toInt()
                    val currentVersion: Int = DataFixerUtil.getCurrentVersion()
                    if (dataVersion < currentVersion) nmsComp =
                        DataFixerUtil.fixUpRawItemData(nmsComp, dataVersion, currentVersion)
                } else if (nbtcompound.hasTag("tag") || nbtcompound.hasTag("Count")) nmsComp =
                    DataFixerUtil.fixUpRawItemData(
                        nmsComp,
                        DataFixerUtil.VERSION1_20_4,
                        DataFixerUtil.getCurrentVersion()
                    )
                if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) return CodecHelper.convertNbtToItemStack(
                    nmsComp
                )
                else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R4)) {
                    val opt: Optional<Any> = ReflectionMethod.NMSITEM_LOAD_MODERN.run(
                        null,
                        registry_access, nmsComp
                    ) as Optional<Any>
                    return opt.orElse(null)
                } else return ReflectionMethod.NMSITEM_LOAD.run(
                    null,
                    registry_access,
                    nmsComp
                )
            } else if (MinecraftVersion.getVersion()
                    .getVersionId() >= MinecraftVersion.MC1_11_R1.getVersionId()
            ) return ObjectCreator.NMS_COMPOUNDFROMITEM.getInstance(nmsComp)
            else return ReflectionMethod.NMSITEM_CREATESTACK.run(null, nmsComp)
        } catch (e: Exception) {
            throw NbtApiException("Exception while converting NBTCompound to NMS ItemStack! " + nmsComp, e)
        }
    }

    /**
     * 将 NMS ItemStack 转换为 [NBTContainer]
     *
     * @param nmsitem NMS ItemStack
     * @return 包含全部数据的 [NBTContainer]
     */
    @JvmStatic
    fun convertNMSItemtoNBTCompound(nmsitem: Any): NBTContainer {
        try {
            val container: NBTContainer
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) container =
                NBTContainer(CodecHelper.convertItemStackToNbt(nmsitem))
            else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) container = NBTContainer(
                ReflectionMethod.NMSITEM_SAVE_MODERN.run(
                    nmsitem,
                    registry_access
                )
            )
            else {
                val answer: Any = ReflectionMethod.NMSITEM_SAVE.run(
                    nmsitem,
                    ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
                )
                container = NBTContainer(answer)
            }
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_12_R1)) container.setInteger(
                "DataVersion",
                DataFixerUtil.getCurrentVersion()
            )
            return container
        } catch (e: Exception) {
            throw NbtApiException("Exception while converting NMS ItemStack to NBTCompound!", e)
        }
    }

    /**
     * 获取非原版 NBT 标签的实时副本。
     *
     * @param meta 要从中获取标签的 ItemMeta
     * @return 包含未处理（自定义）NBT 标签的映射
     */
    @Deprecated("Deprecated in Java")
    @JvmStatic
    fun getUnhandledNBTTags(meta: ItemMeta): MutableMap<String, Any> {
        try {
            return field_unhandledTags!!.get(meta) as MutableMap<String, Any>
        } catch (e: Exception) {
            throw NbtApiException("Exception while getting unhandled tags from ItemMeta!", e)
        }
    }

    /**
     * 从给定 NMS 实体获取原版 NBT Compound
     *
     * @param nmsEntity
     * @return NMS NBT Compound
     */
    @JvmStatic
    fun getEntityNBTTagCompound(nmsEntity: Any?): Any? {
        try {
            val nbt: Any = ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()!!.newInstance()
            var answer: Any?
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) {
                val output: Any = ReflectionMethod.NMS_GET_TAG_VALUE_OUTPUT.run(
                    null,
                    problemReporter,
                    registry_access
                )

                ReflectionMethod.NMS_ENTITY_GET_NBT_1216.run(nmsEntity, output)

                answer = ReflectionMethod.NMS_TAG_VALUE_OUTPUT_TO_TAG_COMPOUND.run(output)
            } else answer = ReflectionMethod.NMS_ENTITY_GET_NBT.run(nmsEntity, nbt)
            if (answer == null) answer = nbt
            return answer
        } catch (e: Exception) {
            throw NbtApiException("Exception while getting NBTCompound from NMS Entity!", e)
        }
    }

    /**
     * 将 NMS Compound 中的所有原版标签加载到 NMS 实体中
     *
     * @param nbtTag
     * @param nmsEntity
     * @return 该 NMS 实体
     */
    @JvmStatic
    fun setEntityNBTTag(nbtTag: Any?, nmsEntity: Any?): Any? {
        try {
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) {
                val valueInputTag: Any = ReflectionMethod.NMS_GET_TAG_VALUE_INPUT.run(
                    null,
                    problemReporter,
                    registry_access,
                    nbtTag
                )

                ReflectionMethod.NMS_ENTITY_SET_NBT_1216.run(nmsEntity, valueInputTag)
            } else ReflectionMethod.NMS_ENTITY_SET_NBT.run(nmsEntity, nbtTag)

            return nmsEntity
        } catch (ex: Exception) {
            throw NbtApiException("Exception while setting the NBTCompound of an Entity", ex)
        }
    }

    /**
     * 从给定 TileEntity 获取 NMS Compound
     *
     * @param tile
     * @return 包含原版数据的 NMS Compound
     */
    @JvmStatic
    fun getTileEntityNBTTagCompound(tile: BlockState): Any {
        try {
            val cworld: Any = ClassWrapper.CRAFT_WORLD.getClazz()!!.cast(tile.getWorld())
            val nmsworld: Any = ReflectionMethod.CRAFT_WORLD_GET_HANDLE.run(cworld)
            var o: Any? = null
            if (MinecraftVersion.getVersion() === MinecraftVersion.MC1_7_R4) o =
                ReflectionMethod.NMS_WORLD_GET_TILEENTITY_1_7_10.run(
                    nmsworld, tile.getX(), tile.getY(),
                    tile.getZ()
                )
            else {
                val pos: Any = ObjectCreator.NMS_BLOCKPOSITION.getInstance(tile.getX(), tile.getY(), tile.getZ())
                o = ReflectionMethod.NMS_WORLD_GET_TILEENTITY.run(nmsworld, pos)
            }

            if (o == null) throw NbtApiException(
                ("The passed BlockState(" + tile.getType()
                        + ") doesn't point to a BlockEntity. Only BlockEntities like Chest/Signs/Furnance/etc have NBT.")
            )

            var answer: Any? = null
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) {
                val output: Any = ReflectionMethod.NMS_GET_TAG_VALUE_OUTPUT.run(
                    null,
                    problemReporter,
                    registry_access
                )

                ReflectionMethod.TILEENTITY_GET_NBT_1216.run(o, output)

                answer = ReflectionMethod.NMS_TAG_VALUE_OUTPUT_TO_TAG_COMPOUND.run(output)
            } else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) answer =
                ReflectionMethod.TILEENTITY_GET_NBT_1205.run(
                    o,
                    registry_access
                )
            else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_18_R1)) answer =
                ReflectionMethod.TILEENTITY_GET_NBT_1181.run(o)
            else {
                answer = ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()!!.newInstance()
                ReflectionMethod.TILEENTITY_GET_NBT.run(o, answer)
            }
            if (answer == null) throw NbtApiException("Unable to get NBTCompound from TileEntity! " + tile + " " + o)
            return answer
        } catch (e: Exception) {
            throw NbtApiException("Exception while getting NBTCompound from TileEntity!", e)
        }
    }

    /**
     * 将 NMS Compound 中的原版标签设置到 TileEntity
     *
     * @param tile
     * @param comp
     */
    @JvmStatic
    fun setTileEntityNBTTagCompound(tile: BlockState, comp: Any?) {
        try {
            val cworld: Any = ClassWrapper.CRAFT_WORLD.getClazz()!!.cast(tile.getWorld())
            val nmsworld: Any = ReflectionMethod.CRAFT_WORLD_GET_HANDLE.run(cworld)
            var o: Any? = null
            if (MinecraftVersion.getVersion() === MinecraftVersion.MC1_7_R4) o =
                ReflectionMethod.NMS_WORLD_GET_TILEENTITY_1_7_10.run(
                    nmsworld, tile.getX(), tile.getY(),
                    tile.getZ()
                )
            else {
                val pos: Any = ObjectCreator.NMS_BLOCKPOSITION.getInstance(tile.getX(), tile.getY(), tile.getZ())
                o = ReflectionMethod.NMS_WORLD_GET_TILEENTITY.run(nmsworld, pos)
            }
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) {
                val valueInput: Any = ReflectionMethod.NMS_GET_TAG_VALUE_INPUT.run(
                    null,
                    problemReporter,
                    registry_access,
                    comp
                )

                ReflectionMethod.TILEENTITY_SET_NBT_1216.run(o, valueInput)
            } else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) ReflectionMethod.TILEENTITY_SET_NBT_1205.run(
                o,
                comp,
                registry_access
            )
            else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_17_R1)) ReflectionMethod.TILEENTITY_SET_NBT.run(
                o,
                comp
            )
            else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R1)) {
                val blockData: Any = ReflectionMethod.TILEENTITY_GET_BLOCKDATA.run(o)
                ReflectionMethod.TILEENTITY_SET_NBT_LEGACY1161.run(o, blockData, comp)
            } else ReflectionMethod.TILEENTITY_SET_NBT_LEGACY1151.run(o, comp)
        } catch (e: Exception) {
            throw NbtApiException("Exception while setting NBTData for a TileEntity!", e)
        }
    }

    /**
     * 从 NMS Compound 获取给定名称的子 Compound
     *
     * @param compound
     * @param name
     * @return NMS Compound，或 null
     */
    @JvmStatic
    fun getSubNBTTagCompound(compound: Any?, name: String): Any? {
        try {
            if (ReflectionMethod.COMPOUND_HAS_KEY.run(compound, name) as Boolean) {
                val comp: Any = ReflectionMethod.COMPOUND_GET_COMPOUND.run(compound, name)
                if (comp is Optional<*>) return (comp as Optional<*>).orElse(null)
                return comp
            } else throw NbtApiException("Tried getting invalid compound '" + name + "' from '" + compound + "'!")
        } catch (e: Exception) {
            throw NbtApiException("Exception while getting NBT subcompounds!", e)
        }
    }

    /**
     * 在给定 NMS Compound 中创建给定名称的子 Compound
     *
     * @param comp
     * @param name
     */
    @JvmStatic
    fun addNBTTagCompound(comp: NBTCompound, name: String) {
        if (name == null) {
            remove(comp, name)
            return
        }
        var nbttag: Any? = comp.getCompound()
        if (nbttag == null) nbttag = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
        if (!validCompound(comp)) return
        val workingtag: Any = getToCompount(nbttag, comp)
        try {
            ReflectionMethod.COMPOUND_SET.run(
                workingtag, name,
                ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()!!.newInstance()
            )
            comp.setCompound(nbttag)
        } catch (e: Exception) {
            throw NbtApiException("Exception while adding a Compound!", e)
        }
    }

    /**
     * 检查该 Compound 是否正确链接到其根节点
     *
     * @param comp
     * @return 若为有效 Compound 则为 true，否则为 false
     */
    @JvmStatic
    fun validCompound(comp: NBTCompound): Boolean {
        var root: Any? = comp.getCompound()
        if (root is Optional<*>) root = (root as Optional<*>).orElse(null)
        if (root == null) root = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
        val tmp: Any = getToCompount(root, comp)
        comp.setResolvedObject(tmp)
        return tmp != null
    }

    @JvmStatic
    fun getToCompount(nbttag: Any?, comp: NBTCompound): Any {
        var nbttag: Any? = nbttag
        var comp: NBTCompound? = comp
        val structure: Deque<String> = ArrayDeque()
        while (true) {
            val p = comp?.getParent() ?: break
            structure.add(comp!!.getName()!!)
            comp = p
        }
        if (nbttag is Optional<*>) nbttag = (nbttag as Optional<*>).orElse(null)
        while (!structure.isEmpty()) {
            val target: String = structure.pollLast()!!
            nbttag = getSubNBTTagCompound(nbttag, target)
            if (nbttag is Optional<*>) nbttag = (nbttag as Optional<*>).orElse(null)
            if (nbttag == null) throw NbtApiException("Unable to find tag '" + target + "' in " + nbttag)
        }
        return nbttag!!
    }

    /**
     * 将第二个 [NBTCompound] 合并到第一个中
     *
     * @param comp           合并目标
     * @param nbtcompoundSrc 要合并的数据
     */
    @JvmStatic
    fun mergeOtherNBTCompound(comp: NBTCompound, nbtcompoundSrc: NBTCompound) {
        val workingtagSrc: Any? = nbtcompoundSrc.getResolvedObject()
        if (workingtagSrc == null) return
        var rootnbttag: Any? = comp.getCompound()
        if (rootnbttag == null) rootnbttag = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
        if (!validCompound(comp)) throw NbtApiException("The Compound wasn't able to be linked back to the root!")
        val workingtag: Any = getToCompount(rootnbttag, comp)
        try {
            ReflectionMethod.COMPOUND_MERGE.run(workingtag, workingtagSrc)
            comp.setCompound(rootnbttag)
        } catch (e: Exception) {
            throw NbtApiException("Exception while merging two NBTCompounds!", e)
        }
    }

    /**
     * 将 [NBTCompound] 中的某个键设置为给定值
     *
     * @param comp
     * @param key
     * @param val
     */
    @JvmStatic
    fun set(comp: NBTCompound, key: String, `val`: Any?) {
        if (`val` == null) {
            remove(comp, key)
            return
        }
        var rootnbttag: Any? = comp.getCompound()
        if (rootnbttag == null) rootnbttag = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
        if (!validCompound(comp)) throw NbtApiException("The Compound wasn't able to be linked back to the root!")
        val workingtag: Any = getToCompount(rootnbttag, comp)
        try {
            ReflectionMethod.COMPOUND_SET.run(workingtag, key, `val`)
            comp.setCompound(rootnbttag)
        } catch (e: Exception) {
            throw NbtApiException("Exception while setting key '" + key + "' to '" + `val` + "'!", e)
        }
    }

    /**
     * 返回以给定键保存的 List。
     *
     * @param comp
     * @param key
     * @param type
     * @param clazz
     * @return 该键对应的列表；若类型无效则为 Null
     */
    @JvmStatic
    fun <T> getList(comp: NBTCompound, key: String, type: NBTType, clazz: Class<T>): NBTList<T>? {
        var workingtag: Any? = comp.getResolvedObject()
        if (workingtag == null) workingtag =
            dummyNBT.getCompound() // it creates a new ListTag if needed, but its unlinked

        try {
            var nbt: Any? = null
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R4)) {
                nbt = ReflectionMethod.COMPOUND_GET_LIST.run(workingtag, key)
                if (nbt is Optional<*>) nbt = (nbt as Optional<*>).orElse(null)
                if (nbt == null) nbt = ClassWrapper.NMS_NBTTAGLIST.getClazz()!!.newInstance()
            } else nbt = ReflectionMethod.COMPOUND_GET_LIST_LEGACY.run(workingtag, key, type.getId())
            if (clazz === String::class.java) return NBTStringList(comp, key, type, nbt) as NBTList<T>
            else if (clazz === NBTListCompound::class.java) return NBTCompoundList(comp, key, type, nbt) as NBTList<T>
            else if (clazz === Integer::class.java) return NBTIntegerList(comp, key, type, nbt) as NBTList<T>
            else if (clazz === Float::class.java) return NBTFloatList(comp, key, type, nbt) as NBTList<T>
            else if (clazz === Double::class.java) return NBTDoubleList(comp, key, type, nbt) as NBTList<T>
            else if (clazz === Long::class.java) return NBTLongList(comp, key, type, nbt) as NBTList<T>
            else if (clazz === IntArray::class.java) return NBTIntArrayList(comp, key, type, nbt) as NBTList<T>
            else if (clazz === UUID::class.java) return NBTUUIDList(comp, key, type, nbt) as NBTList<T>
            else return null
        } catch (ex: Exception) {
            throw NbtApiException("Exception while getting a list with the type '" + type + "'!", ex)
        }
    }

    @JvmStatic
    fun getListType(comp: NBTCompound, key: String): NBTType {
        var workingtag: Any? = comp.getResolvedObject()
        if (workingtag == null) workingtag =
            dummyNBT.getCompound() // it creates a new ListTag if needed, but its unlinked

        try {
            var nbt: Any? = ReflectionMethod.COMPOUND_GET.run(workingtag, key)
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R4)) {
                if (nbt is Optional<*>) nbt = (nbt as Optional<*>).orElse(null)
                if (nbt == null || NBTStringList(
                        comp,
                        key,
                        NBTType.NBTTagString,
                        nbt
                    ).isEmpty()
                ) return NBTType.NBTTagEnd
                var compound: Any? = ReflectionMethod.LIST_GET.run(nbt, 0)
                if (compound is Optional<*>) compound = (compound as Optional<*>).orElse(null)
                if (compound == null) return NBTType.NBTTagEnd
                return NBTType.fromName(
                    ReflectionMethod.TAGTYPE_GET_NAME
                        .run(ReflectionMethod.TAGTYPE_OWN_TYPE.run(compound)) as String
                )
            }
            var fieldname: String = "type"
            if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_17_R1)) fieldname = "w"
            var f: Field
            try {
                f = nbt!!.javaClass.getDeclaredField(fieldname)
            } catch (ignore: NoSuchFieldException) {
                // fallback try mojang mapped/legacy
                f = nbt!!.javaClass.getDeclaredField("type")
            }
            f.setAccessible(true)
            return NBTType.valueOf(f.getByte(nbt).toInt())
        } catch (ex: Exception) {
            throw NbtApiException("Exception while getting the list type!", ex)
        }
    }

    @JvmStatic
    fun getEntry(comp: NBTCompound, key: String): Any? {
        val workingtag: Any? = comp.getResolvedObject()
        try {
            return ReflectionMethod.COMPOUND_GET.run(workingtag, key)
        } catch (ex: Exception) {
            throw NbtApiException("Exception while getting an Entry!", ex)
        }
    }

    /**
     * 使用 Gson 在 Compound 中设置 [Serializable] 值
     *
     * @param comp
     * @param key
     * @param value
     */
    @JvmStatic
    fun setObject(comp: NBTCompound, key: String, value: Any?) {
        try {
            val json: String = getString(value)

            setData(comp, ReflectionMethod.COMPOUND_SET_STRING, key, json)
        } catch (e: Exception) {
            throw NbtApiException("Exception while setting the Object '" + value + "'!", e)
        }
    }

    /**
     * 使用 Gson 从 Compound 中加载回 [Serializable] 对象
     *
     * @param comp
     * @param key
     * @param type
     * @return 加载的对象；未找到则为 null
     */
    @JvmStatic
    fun <T> getObject(comp: NBTCompound, key: String, type: Class<T>): T? {
        val json: String? = getData(
            comp,
            ReflectionMethod.COMPOUND_GET_STRING,
            key
        ) as String?

        if (json == null) return null

        return deserializeJson<T>(json, type)
    }

    /**
     * 删除给定键
     *
     * @param comp
     * @param key
     */
    @JvmStatic
    fun remove(comp: NBTCompound, key: String) {
        val rootnbttag: Any? = comp.getCompound()
        if (rootnbttag == null || !validCompound(comp)) return
        val workingtag: Any = getToCompount(rootnbttag, comp)
        ReflectionMethod.COMPOUND_REMOVE_KEY.run(workingtag, key)
        comp.setCompound(rootnbttag)
    }

    /**
     * 获取此 Compound 内的键集合
     *
     * @param comp
     * @return 所有键的集合
     */
    @JvmStatic
    fun getKeys(comp: NBTCompound): MutableSet<String> {
        val workingtag: Any? = comp.getResolvedObject()
        if (workingtag == null) return Collections.emptySet()
        return ReflectionMethod.COMPOUND_GET_KEYS.run(workingtag) as MutableSet<String>
    }

    /**
     * 在 Compound 中设置数据
     *
     * @param comp
     * @param type
     * @param key
     * @param data
     */
    @JvmStatic
    fun setData(comp: NBTCompound, type: ReflectionMethod, key: String, data: Any?) {
        if (data == null) {
            remove(comp, key)
            return
        }
        var rootnbttag: Any? = comp.getCompound()
        if (rootnbttag == null) rootnbttag = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
        if (!validCompound(comp)) throw NbtApiException("The Compound wasn't able to be linked back to the root!")
        val workingtag: Any = getToCompount(rootnbttag, comp)
        type.run(workingtag, key, data)
        comp.setCompound(rootnbttag)
    }

    private val dummyNBT: NBTContainer = NBTContainer()

    /**
     * 从 Compound 中获取数据
     *
     * @param comp
     * @param type
     * @param key
     * @return 该值，或 NMS 的默认回退值
     */
    @JvmStatic
    fun getData(comp: NBTCompound, type: ReflectionMethod, key: String): Any? {
        var workingtag: Any? = comp.getResolvedObject()
        // return default behavior data as if there was a compound
        if (workingtag == null) workingtag = dummyNBT.getCompound()!!
        if (workingtag is Optional<*>) workingtag =
            (workingtag as Optional<Any>).orElseGet({ dummyNBT.getCompound()!! })
        val obj: Any = type.run(workingtag, key)
        if (obj is Optional<*>) return (obj as Optional<Any>).orElseGet({
            getDefaultValue(
                type
            )
        })
        return obj
    }

    private fun getDefaultValue(type: ReflectionMethod): Any? {
        if (type === ReflectionMethod.COMPOUND_GET_STRING) return ""
        else if (type === ReflectionMethod.COMPOUND_GET_BYTE) return 0.toByte()
        else if (type === ReflectionMethod.COMPOUND_GET_SHORT) return 0.toShort()
        else if (type === ReflectionMethod.COMPOUND_GET_BOOLEAN) return false
        else if (type === ReflectionMethod.COMPOUND_GET_INT) return 0
        else if (type === ReflectionMethod.COMPOUND_GET_LONG) return 0L
        else if (type === ReflectionMethod.COMPOUND_GET_FLOAT) return 0.0f
        else if (type === ReflectionMethod.COMPOUND_GET_DOUBLE) return 0.0
        else if (type === ReflectionMethod.COMPOUND_GET_BYTEARRAY) return ByteArray(0)
        else if (type === ReflectionMethod.COMPOUND_GET_INTARRAY) return IntArray(0)
        else if (type === ReflectionMethod.COMPOUND_GET_LONGARRAY) return LongArray(0)
        return null
    }
}
