package top.brmc.devlib

import java.util.ArrayList
import java.util.Collections
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.function.Consumer
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Animals
import org.bukkit.entity.Creature
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.ExperienceOrb
import org.bukkit.entity.FallingBlock
import org.bukkit.entity.Ghast
import org.bukkit.entity.Item
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.entity.Slime
import org.bukkit.entity.Wolf
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.collection.expiringmap.ExpiringMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.HookManager
import top.brmc.devlib.model.SimpleRunnable
import top.brmc.devlib.remain.Remain

/**
 * 管理实体的工具类。
 */
object EntityUtil {
    /**
     * 用于防止重复注册 [HitTracking] 监听器。
     */
    private var registeredHitListener: Boolean = false

    /**
     * 返回中心位置给定三维范围内与给定实体类匹配的最近实体，
     * 若未找到则返回 null。
     *
     * @param T
     * @param center
     * @param range3D
     * @param entityClass
     * @return
     */
    @JvmStatic
    fun <T : LivingEntity> findNearestEntity(center: Location, range3D: Double, entityClass: Class<T>): T? {
        val found: MutableList<T> = ArrayList()
        for (nearby in Remain.getNearbyEntities(
            center,
            range3D
        )) if (nearby is LivingEntity && entityClass.isAssignableFrom(nearby.javaClass)) found.add(nearby as T)
        Collections.sort(
            found,
            { first, second ->
                java.lang.Double.compare(
                    first.getLocation().distance(center),
                    second.getLocation().distance(center)
                )
            })
        return if (found.isEmpty()) null else found.get(0)
    }

    /**
     * 仅当实体目标是玩家时返回它，否则返回 null
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun getTargetPlayer(entity: Entity): Player? {
        val target: Entity? = getTarget(entity)
        if (target == null) return null
        return if (target is Player && target.getLocation().getWorld().equals(entity.getWorld()) && !HookManager.isNPC(
                target
            )
        ) target as Player else null
    }

    /**
     * 返回给定实体的目标，支持 NPC 实体目标获取，请使用
     * [HookManager.isNPC] 检查目标是否为 NPC
     *
     * @param entity
     * @return 目标，若没有或不支持则为 null
     */
    @JvmStatic
    fun getTarget(entity: Entity): Entity? {
        var target: Entity? = null
        try {
            if (entity is Mob) target = (entity as Mob).getTarget()
        } catch (t: Throwable) {
        }
        // Old MC
        if (target == null && entity is Creature) target = (entity as Creature).getTarget()
        if (target == null) target = HookManager.getNPCTarget(entity)
        return target
    }

    /**
     * 尝试在 y=0 坐标生成实体 1 tick 然后移除，
     * 以此获取其在 Minecraft 中的默认生命值
     *
     * @param type
     * @return
     */
    @JvmStatic
    fun getDefaultHealth(type: EntityType): Double {
        if (type === EntityType.PLAYER) return 20.0
        val location: Location = Bukkit.getWorlds().get(0).getSpawnLocation()
        location.setY(0.0)
        val entity: Entity = location.getWorld().spawnEntity(location, type)
        Valid.checkBoolean(entity is LivingEntity, "Cannot use getDefaultHealth for non-living entity: " + type)
        val health: Double = Remain.getHealth(entity as LivingEntity).toDouble()
        entity.remove()
        return health
    }

    /**
     * 调整给定位置使其朝向 "facing" 位置
     *
     * @param location 原点位置
     * @param facing 朝向哪里
     */
    @JvmStatic
    fun rotateYaw(location: Location, facing: Location) {
        val yaw: Float = Math.toDegrees(
            Math.atan2(
                facing.getZ() - location.getZ(),
                facing.getX() - location.getX()
            )
        ) as Float - 90
        location.setYaw(yaw)
    }

    /**
     * 尝试移除给定实体上的所有载具和乘骑堆叠
     *
     * @param entity
     */
    @JvmStatic
    fun removeVehiclesAndPassengers(entity: Entity) {
        var vehicle: Entity? = entity.getVehicle()
        while (vehicle != null) {
            val copyOf: Entity = vehicle!!
            vehicle = vehicle.getVehicle()
            copyOf.remove()
        }
        try {
            for (passenger in entity.getPassengers()) passenger.remove()
        } catch (err: NoSuchMethodError) {
            val passenger: Entity? = entity.getPassenger()
            if (passenger != null) passenger.remove()
        }
    }

    /**
     * 返回该实体是否为生物且具攻击性（非动物）
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun isAggressive(entity: Entity): Boolean {
        if (entity is Ghast || entity is Slime) return true
        if (entity is Wolf && (entity as Wolf).isAngry()) return true
        if (entity is Animals) return false
        return entity is Creature
    }

    /**
     * 返回该实体是否为 [Creature]、[Slime] 或 [Wolf]
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun isCreature(entity: Entity): Boolean {
        return entity is Slime || entity is Wolf || entity is Creature
    }

    /**
     * 返回该实体是否适合移除（例如掉落物、
     * 掉落方块、箭、投掷物）
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun canBeCleaned(entity: Entity): Boolean {
        return entity is FallingBlock || entity is Item || entity is Projectile || entity is ExperienceOrb
    }

    // ----------------------------------------------------------------------------------------------------
    // Dropping
    // ----------------------------------------------------------------------------------------------------
    /**
     * 尝试掉落物品，允许在物品生成前
     * 为其设置属性
     *
     * @param location
     * @param item
     * @param modifier
     * @return 该物品
     */
    @JvmStatic
    fun dropItem(location: Location, item: ItemStack, modifier: Consumer<Item>): Item {
        return Remain.spawnItem(location, item, modifier)!!
    }

    // ----------------------------------------------------------------------------------------------------
    // Tracking
    // ----------------------------------------------------------------------------------------------------
    /**
     * 运行周期为 1 tick 的计时任务，当给定实体落地时触发你的命中监听器。
     * 若实体在落地前被移除，则
     * 什么都不会调用
     *
     * 若实体 30 秒后仍在飞行，则什么都不会调用
     *
     * @param entity
     * @param hitGroundListener
     */
    @JvmStatic
    fun trackFalling(entity: Entity, hitGroundListener: Runnable) {
        track(entity, 30 * 20, null, hitGroundListener)
    }

    /**
     * 运行周期为 1 tick 的计时任务，每 tick 触发你的飞行监听器，
     * 直到实体被移除或落地
     *
     * 若实体 30 秒后仍在飞行，则什么都不会调用
     *
     * @param entity
     * @param flyListener
     */
    @JvmStatic
    fun trackFlying(entity: Entity, flyListener: Runnable) {
        track(entity, 30 * 20, flyListener, null)
    }

    /**
     * 运行周期为 1 tick 的计时任务，当给定实体落地时触发你的命中监听器。
     * 若实体在落地前被移除，则
     * 什么都不会调用
     *
     * 飞行监听器每 tick 调用一次
     *
     * @param entity
     * @param timeoutTicks
     * @param flyListener
     * @param hitGroundListener
     */
    @JvmStatic
    fun track(entity: Entity, timeoutTicks: Int, flyListener: Runnable?, hitGroundListener: Runnable?) {
        if (flyListener == null && hitGroundListener == null) throw FoException("Cannot track entity with fly and hit listeners on null!")
        Common.runTimer(1, object : SimpleRunnable() {
            private var elapsedTicks: Int = 0

            override fun run() {
                // Cancel after the given timeout to save performance
                if (this.elapsedTicks++ > timeoutTicks) {
                    this.cancel()
                    return
                }
                // Cancel when invalid
                if (entity == null || entity.isDead() || !entity.isValid()) {
                    if (entity is FallingBlock && hitGroundListener != null) hitGroundListener.run()
                    this.cancel()
                    return
                }
                // Run the hit listener
                if (entity.isOnGround()) {
                    if (hitGroundListener != null) hitGroundListener.run()
                    this.cancel()
                } else if (flyListener != null) flyListener.run()
            }
        })
    }

    /**
     * （无计时任务）开始追踪投掷物的撞击，命中某物时执行命中
     * 任务。飞行 30 秒后停止追踪
     * 以节省性能
     *
     * @param projectile
     * @param hitTask
     */
    @JvmStatic
    fun trackHit(projectile: Projectile, hitTask: Consumer<ProjectileHitEvent>) {
        HitTracking.addFlyingProjectile(projectile, hitTask)
        if (!registeredHitListener) {
            Common.registerEvents(HitTracking())
            registeredHitListener = true
        }
    }
}

/**
 * 负责追踪投掷物发射与投掷物命中事件之间关联的类
 */
internal class HitTracking : Listener {
    /**
     * 当注册的投掷物命中某物时调用命中监听器
     *
     * @param event
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    fun onHit(event: ProjectileHitEvent) {
        val hitListeners: MutableList<Consumer<ProjectileHitEvent>>? =
            flyingProjectiles.remove(event.getEntity().getUniqueId())
        if (hitListeners != null) for (listener in hitListeners) listener.accept(event)
    }

    companion object {
        /**
         * 飞行中的投掷物列表，撞击时运行代码，
         * 30 秒后停止追踪以防止映射过载
         */
        private val flyingProjectiles: ExpiringMap<UUID, MutableList<Consumer<ProjectileHitEvent>>> =
            ExpiringMap.builder().expiration(30, TimeUnit.SECONDS).build()

        /**
         * 添加新的飞行中投掷物，它将处于待命中状态，碰撞时执行代码
         *
         * @param projectile
         * @param hitTask
         */
        @JvmStatic
        fun addFlyingProjectile(projectile: Projectile, hitTask: Consumer<ProjectileHitEvent>) {
            val uniqueId: UUID = projectile.getUniqueId()
            val listeners: MutableList<Consumer<ProjectileHitEvent>> =
                flyingProjectiles.getOrDefault(uniqueId, ArrayList())
            listeners.add(hitTask)
            flyingProjectiles.put(uniqueId, listeners)
        }
    }
}
