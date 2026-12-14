package top.brmc.devlib.remain

import java.lang.reflect.Method
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Entity
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.ReflectionUtil.ReflectionException
import top.brmc.devlib.exception.FoException
import org.bukkit.entity.EntityType
import org.bukkit.event.entity.CreatureSpawnEvent

/**
 * 实体的高级生成方式，允许在实体
 * 加入世界之前对其进行操作。
 */
class NmsEntity(location: Location, entityClass: Class<*>) {
    /**
     * 实体要加入的世界
     */
    private val bukkitWorld: World

    /**
     * NMS 实体类
     */
    private val nmsEntity: Any

    /**
     * 在第一个存在的世界的 X:0 Y:0 Z:0 处创建实体
     * 可使用 [EntityType.getEntityClass] 获取实体类
     *
     * @param entityClass
     */
    constructor(entityClass: Class<*>) : this(Location(Bukkit.getWorlds().get(0), 0.0, 0.0, 0.0), entityClass)

    /**
     * 在给定位置创建实体
     * 可使用 [EntityType.getEntityClass] 获取实体类
     *
     * @param location
     * @param entityClass
     */
    init {
        try {
            NmsAccessor.call()
        } catch (t: Throwable) {
            throw FoException(t, "Failed to setup entity reflection! MC version: " + MinecraftVersion.getCurrent())
        }
        this.bukkitWorld = location.getWorld()
        this.nmsEntity = if (MinecraftVersion.equals(V.v1_7)) getHandle(
            location,
            entityClass
        ) else this.createEntity(location, entityClass)
    }

    //
    // Creates the entity and registers in the NMS server
    //
    private fun createEntity(location: Location, entityClass: Class<*>): Any {
        try {
            return NmsAccessor.createEntity
                ?.invoke(this.bukkitWorld, location, entityClass)
                ?: throw NullPointerException("createEntity is null")
        } catch (e: ReflectiveOperationException) {
            throw FoException(e, "Error creating entity " + entityClass + " at " + location)
        }
    }

    /**
     * 以给定的生成原因将实体加入世界，并调用 Bukkit 的 [CreatureSpawnEvent]
     *
     * @param T
     * @param reason
     * @return
     */
    fun <T : Entity> addEntity(reason: SpawnReason): T {
        try {
            return NmsAccessor.addEntity(this.bukkitWorld, this.nmsEntity, reason) as T
        } catch (e: ReflectiveOperationException) {
            throw FoException(e, "Error creating entity " + this.nmsEntity + " for " + reason)
        }
    }

    /**
     * 获取 Bukkit 实体
     *
     * @return
     */
    fun getBukkitEntity(): Entity {
        try {
            return (NmsAccessor.getBukkitEntity
                ?: throw NullPointerException("getBukkitEntity is null")).invoke(this.nmsEntity) as Entity
        } catch (e: ReflectiveOperationException) {
            throw FoException(e, "Error getting bukkit entity from " + this.nmsEntity)
        }
    }

    /**
     * NMS 实体类
     */
    fun getNmsEntity(): Any {
        return this.nmsEntity
    }

    companion object {
        //
        // Return the entity handle, used for MC 1.7.10 to add entity
        //
        private fun getHandle(location: Location, entityClass: Class<*>): Any {
            val entity: Entity =
                Location(location.getWorld(), -1.0, 0.0, -1.0).getWorld()
                    .spawn(location, entityClass as Class<out Entity>)
            try {
                return entity.javaClass.getMethod("getHandle").invoke(entity)
            } catch (ex: ReflectiveOperationException) {
                throw Error(ex)
            }
        }
    }
}

/**
 * 访问 NMS 内部实现的辅助类
 */
internal object NmsAccessor {
    /**
     * 创建实体的方法
     */
    @JvmField
    var createEntity: Method? = null

    /**
     * 获取 Bukkit 实体的方法
     */
    @JvmField
    var getBukkitEntity: Method? = null

    /**
     * 添加实体的方法
     */
    @JvmField
    var addEntity: Method? = null

    /**
     * [addEntity] 字段是否带有 Consumer 函数参数？
     */
    private var hasEntityConsumer: Boolean = false

    /**
     * [addEntity] 字段是否带有随机化数据的布尔参数？1.17+
     */
    private var hasRandomizeData: Boolean = false

    /**
     * 当前 Minecraft 版本是否早于 1.8.8？
     */
    private var olderThan18: Boolean = false

    /**
     * 静态初始化块
     */
    @JvmStatic
    fun call() {
    }

    /**
     * 加载此类
     */
    init {
        try {
            val nmsEntity: Class<*> = Remain.getNMSClass("Entity", "net.minecraft.world.entity.Entity")
            val ofcWorld: Class<*> = Remain.getOBCClass("CraftWorld")
            olderThan18 = MinecraftVersion.olderThan(V.v1_8)
            createEntity =
                if (MinecraftVersion.newerThan(V.v1_7)) ReflectionUtil.getMethod(
                    ofcWorld,
                    "createEntity",
                    Location::class.java,
                    Class::class.java
                ) else null
            getBukkitEntity = nmsEntity.getMethod("getBukkitEntity")
            if (MinecraftVersion.newerThan(V.v1_10)) {
                hasEntityConsumer = true
                try {
                    addEntity = ReflectionUtil.getMethod(
                        ofcWorld,
                        "addEntity",
                        nmsEntity,
                        SpawnReason::class.java,
                        Class.forName("org.bukkit.util.Consumer")
                    )
                } catch (ex: ReflectionException) {
                    addEntity = ReflectionUtil.getMethod(
                        ofcWorld,
                        "addEntity",
                        nmsEntity,
                        SpawnReason::class.java,
                        Class.forName("org.bukkit.util.Consumer"),
                        Boolean::class.javaPrimitiveType!!
                    )
                    hasRandomizeData = true
                }
            } else if (MinecraftVersion.newerThan(V.v1_7)) addEntity =
                ReflectionUtil.getMethod(ofcWorld, "addEntity", nmsEntity, SpawnReason::class.java)
            else addEntity =
                Remain.getNMSClass("World", "net.minecraft.world.level.World")
                    .getDeclaredMethod("addEntity", nmsEntity, SpawnReason::class.java)
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            throw FoException(ex, "Error setting up nms entity accessor!")
        }
    }

    /**
     * 将实体添加到给定世界
     *
     * @param bukkitWorld
     * @param nmsEntity
     * @param reason
     * @return
     * @throws ReflectiveOperationException
     */
    @Throws(ReflectiveOperationException::class)
    @JvmStatic
    fun addEntity(bukkitWorld: World, nmsEntity: Any, reason: SpawnReason): Any {
        val addEntityMethod: Method =
            addEntity ?: throw NullPointerException("addEntity is null")
        if (olderThan18) {
            addEntityMethod.invoke(Remain.getHandleWorld(bukkitWorld), nmsEntity, reason)
            return (getBukkitEntity
                ?: throw NullPointerException("getBukkitEntity is null")).invoke(nmsEntity)
        }
        if (hasEntityConsumer) if (hasRandomizeData) return addEntityMethod.invoke(
            bukkitWorld,
            nmsEntity,
            reason,
            null,
            false
        )
        else return addEntityMethod.invoke(bukkitWorld, nmsEntity, reason, null)
        return addEntityMethod.invoke(bukkitWorld, nmsEntity, reason)
    }
}
