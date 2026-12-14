package top.brmc.devlib.remain

import java.lang.reflect.Method
import org.bukkit.Material
import org.bukkit.entity.EntityType
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.inventory.meta.SpawnEggMeta
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.nbt.NBTCompound
import top.brmc.devlib.remain.nbt.NBTItem
import org.bukkit.material.MaterialData

/**
 * 用于操作刷怪蛋的工具类
 */
object CompMonsterEgg {
    /**
     * 我们用来标记自己刷怪蛋的通用标签
     */
    private val TAG: String = SimplePlugin.getInstance().getName() + "_NbtTag"

    /**
     * 制作指定类型的刷怪蛋。
     * @param type
     * @return 制作完成的刷怪蛋
     */
    @Deprecated(
        """为即将到来的 v7 迁移，请改用 {@link #toItemStack(EntityType)}。
	 
	  """
    )
    @JvmStatic
    fun makeEgg(type: EntityType): ItemStack {
        return toItemStack(type)
    }

    /**
     * 制作指定类型的刷怪蛋。
     *
     * @param type
     * @return 制作完成的刷怪蛋
     */
    @JvmStatic
    fun toItemStack(type: EntityType): ItemStack {
        return toItemStack(type, 1)
    }

    /**
     * 制作指定数量的刷怪蛋。
     * @param type
     * @param count
     * @return 制作完成的刷怪蛋
     */
    @Deprecated(
        """为即将到来的 v7 迁移，请改用 {@link #toItemStack(EntityType, int)}。
	 
	  """
    )
    @JvmStatic
    fun makeEgg(type: EntityType, count: Int): ItemStack {
        if (type == null) {
            throw NullPointerException("type is marked non-null but is null")
        }
        return toItemStack(type, count)
    }

    /**
     * 制作指定数量的刷怪蛋。
     *
     * @param type
     * @param count
     * @return 制作完成的刷怪蛋
     */
    @JvmStatic
    fun toItemStack(type: EntityType, count: Int): ItemStack {
        if (type == null) {
            throw NullPointerException("type is marked non-null but is null")
        }
        var material: CompMaterial? = CompEntityType.getSpawnEgg(type)
        if (material == null && MinecraftVersion.atLeast(V.v1_13)) material = CompMaterial.SHEEP_SPAWN_EGG
        var itemStack: ItemStack =
            ItemStack(material?.getMaterial() ?: Material.valueOf("MONSTER_EGG"), count)
        // For older MC
        if (itemStack.getType().toString().equals("MONSTER_EGG")) itemStack =
            setEntity(itemStack, type)
        return itemStack
    }

    /**
     * 从 [ItemStack] 中识别 [EntityType]
     *
     * @param item
     * @return 实体类型；未找到时返回 unknown 或 error
     */
    @Deprecated(
        """为即将到来的 v7 迁移，请改用 {@link #lookupEntity(ItemStack)}。
	  """
    )
    @JvmStatic
    fun getEntity(item: ItemStack): EntityType? {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        return lookupEntity(item)
    }

    /**
     * 从 [ItemStack] 中识别 [EntityType]
     *
     * @param item
     * @return 实体类型；未找到时返回 unknown 或 error
     */
    @JvmStatic
    fun lookupEntity(item: ItemStack): EntityType? {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        Valid.checkBoolean(CompMaterial.isMonsterEgg(item.getType()), "Item must be a monster egg not " + item)
        var type: EntityType? = null
        if (MinecraftVersion.atLeast(V.v1_13)) type = CompEntityType.fromSpawnEggMaterial(CompMaterial.fromItem(item))
        if (type == null && Remain.hasSpawnEggMeta()) type =
            lookupTypeByMeta(item)
        if (type == null && MinecraftVersion.olderThan(V.v1_13)) type =
            lookupTypeByData(item)
        if (type == null) type = lookupTypeByNbt(item)
        return if (type != null) type else CompEntityType.UNKNOWN
    }

    private fun lookupTypeByMeta(item: ItemStack): EntityType? {
        val meta: ItemMeta? = item.getItemMeta()
        return if (item.hasItemMeta() && meta is SpawnEggMeta) (meta as SpawnEggMeta).getSpawnedType() else null
    }

    private fun lookupTypeByData(item: ItemStack): EntityType? {
        var type: EntityType? = readItemStackNBTEntity(item)
        if (type == null) {
            if (item.getDurability().toInt() != 0) type = EntityType.fromId(item.getDurability().toInt())
            val data: MaterialData? = item.getData()
            if (type == null && data != null && data.getData().toInt() != 0) {
                type = EntityType.fromId(data.getData().toInt())
            }
        }
        return type
    }

    private fun readItemStackNBTEntity(item: ItemStack): EntityType? {
        Valid.checkNotNull(item, "Reading entity got null item")
        val nbt: NBTItem = NBTItem(item)
        val type: String? =
            if (nbt.hasKey(TAG) == true) nbt.getCompound(TAG)
                ?.getString("entity") else null
        return if (type != null && !type.isEmpty()) CompEntityType.fromName(type) else null
    }

    private fun lookupTypeByNbt(item: ItemStack): EntityType? {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        try {
            val classNMSItemstack: Class<*> = Remain.getNMSClass("ItemStack", "net.minecraft.world.item.ItemStack")
            val stack: Any? = Remain.asNMSCopy(item)
            val tagCompound: Any? = classNMSItemstack.getMethod("getTag").invoke(stack)
            if (tagCompound == null) return null
            Valid.checkNotNull(tagCompound, "Spawn egg lacks tag compound: " + item)
            val tagGetCompound: Method = tagCompound.javaClass.getMethod("getCompound", String::class.java)
            val entityTag: Any = tagGetCompound.invoke(tagCompound, "EntityTag")
            val tagGetString: Method = entityTag.javaClass.getMethod("getString", String::class.java)
            var idString: String = tagGetString.invoke(entityTag, "id") as String
            if (MinecraftVersion.atLeast(V.v1_11) && idString.startsWith("minecraft:")) idString =
                idString.split("minecraft:")[1]
            return CompEntityType.fromName(idString)
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    /**
     * 向已有的刷怪蛋物品堆中写入元数据。
     *
     * 如果该实体类型没有对应的刷怪蛋，则设为羊的刷怪蛋。
     *
     * @param item
     * @param type
     * @return 物品堆
     */
    @JvmStatic
    fun setEntity(item: ItemStack, type: EntityType): ItemStack {
        var item: ItemStack = item
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        Valid.checkBoolean(CompMaterial.isMonsterEgg(item.getType()), "Item must be a monster egg not " + item)
        if (MinecraftVersion.atLeast(V.v1_13)) {
            val material: CompMaterial? = CompEntityType.getSpawnEgg(type)
            item.setType(if (material == null) CompMaterial.SHEEP_SPAWN_EGG.getMaterial() else material.getMaterial())
            return item
        }
        if (Remain.hasSpawnEggMeta()) item = setTypeByMeta(item, type)
        else item = setTypeByData(item, type)
        return item
    }

    private fun setTypeByMeta(item: ItemStack, type: EntityType): ItemStack {
        val meta: SpawnEggMeta = item.getItemMeta() as SpawnEggMeta
        meta.setSpawnedType(type)
        item.setItemMeta(meta)
        return item
    }

    private fun setTypeByData(item: ItemStack, type: EntityType): ItemStack {
        val id: Int? = CompEntityType.getId(type)
        if (id != null) {
            item.setDurability(id.toShort())
            val data: MaterialData? = item.getData()
            if (data != null) data.setData(id.toByte())
        }
        return writeEntity0(item, type)
    }

    private fun writeEntity0(item: ItemStack, type: EntityType): ItemStack {
        Valid.checkNotNull(item, "setting nbt got null item")
        Valid.checkNotNull(type, "setting nbt got null entity")
        val nbt: NBTItem = NBTItem(item)
        val tag: NBTCompound = nbt.addCompound(TAG)
        tag.setString("entity", type.toString())
        return nbt.getItem()
    }
}
