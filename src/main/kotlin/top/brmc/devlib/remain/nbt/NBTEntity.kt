package top.brmc.devlib.remain.nbt

import org.bukkit.Bukkit
import org.bukkit.entity.Entity
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid
import top.brmc.devlib.MinecraftVersion

/**
 * 用于访问实体原版标签的 NBT 类。实体不支持自定义
 * 标签，自定义标签请使用 NBTInjector。更改会立即应用
 * 到实体上，使用 merge 方法可一次完成多项操作。
 *
 * @author tr7zw
 */
open class NBTEntity : NBTCompound {
    private val ent: Entity
    private val readonly: Boolean
    private val compound: Any?
    private var closed: Boolean = false

    /**
     * @param entity   任意有效的 Bukkit 实体
     * @param readonly 只读模式会在初始化时创建副本，并只从该副本读取
     */
    constructor(entity: Entity, readonly: Boolean) : super(null, null) {
        if (entity == null) throw NullPointerException("Entity can't be null!")
        this.readonly = readonly
        this.ent = entity
        if (readonly) this.compound = this.getCompound()
        else this.compound = null
    }

    /**
     * 已弃用：请使用 NBT 类
     *
     * @param entity 任意有效的 Bukkit 实体
     */
    @Deprecated("Deprecated in Java")
    constructor(entity: Entity) : super(null, null) {
        if (entity == null) throw NullPointerException("Entity can't be null!")
        this.readonly = false
        this.compound = null
        this.ent = entity
    }

    override fun setClosed() {
        this.closed = true
    }

    override fun isClosed(): Boolean {
        return this.closed
    }

    override fun isReadOnly(): Boolean {
        return this.readonly
    }

    override fun getCompound(): Any? {
        // this runs before async check, since it's just a copy
        if (this.readonly && this.compound != null) return this.compound
        if (!Bukkit.isPrimaryThread()) throw NbtApiException("Entity NBT needs to be accessed sync!")
        return NBTReflectionUtil.getEntityNBTTagCompound(NBTReflectionUtil.getNMSEntity(this.ent))
    }

    override fun setCompound(compound: Any?) {
        if (this.readonly) throw NbtApiException("Tried setting data in read only mode!")
        if (!Bukkit.isPrimaryThread()) throw NbtApiException("Entity NBT needs to be accessed sync!")
        NBTReflectionUtil.setEntityNBTTag(compound, NBTReflectionUtil.getNMSEntity(this.ent))
    }

    /**
     * 获取 Spigot 的 PersistentDataAPI 所使用的 NBTCompound。此方法仅
     * 在 1.14+ 可用！
     *
     * @return 包含 PersistentDataAPI 数据的 NBTCompound
     */
    fun getPersistentDataContainer(): NBTCompound {
        Valid.checkBoolean(MinecraftVersion.atLeast(V.v1_14), "PersistentDataContainer is only available for 1.14+!")

        return NBTPersistentDataContainer(this.ent.getPersistentDataContainer())
    }
}
