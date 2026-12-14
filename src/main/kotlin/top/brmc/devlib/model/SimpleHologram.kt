package top.brmc.devlib.model

import java.util.ArrayList
import java.util.Arrays
import java.util.HashSet
import org.bukkit.Location
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.scheduler.BukkitTask
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.CompParticle
import top.brmc.devlib.remain.Remain

/**
 */
abstract class SimpleHologram protected constructor(spawnLocation: Location) {
    /**
     * 盔甲架名称，每一行会生成另一个隐形盔甲架
     */
    private val loreEntities: MutableList<ArmorStand> = ArrayList()

    /**
     * 生成位置
     */
    private val lastTeleportLocation: Location

    /**
     * 物品上方的描述文字
     */
    private val loreLines: MutableList<String> = ArrayList()

    /**
     * 在全息图下方生成的可选粒子
     */
    private val particles: MutableList<Tuple<CompParticle, Any?>> = ArrayList()

    /**
     * 显示的实体
     */
    private var entity: Entity? = null

    /*
	 * A private flag to help with teleporting of this entity
	 */
    private var pendingTeleport: Location? = null

    /*
	 * Constructs a new item and registers it
	 */
    init {
        this.lastTeleportLocation = spawnLocation.clone()
        registeredItems.add(this)
        onReload()
    }

    /**
     * 生成此全息图实体
     *
     * @return
     */
    fun spawn(): SimpleHologram {
        Valid.checkBoolean(!this.isSpawned(), this.toString() + " is already spawned!")
        this.entity = this.createEntity()
        Valid.checkNotNull(this.entity, "Failed to spawn entity from " + this)
        this.drawLore(this.lastTeleportLocation)
        return this
    }

    /**
     * 生成实体的核心实现方法
     *
     * @return
     */
    protected abstract fun createEntity(): Entity

    /*
	 * Set a lore for this armor stand
	 */
    private fun drawLore(location: Location) {
        var location: Location = location
        if (this.loreLines.isEmpty()) return
        if (this.entity is ArmorStand && (this.entity as ArmorStand).isSmall()) location = location.add(0.0, -0.5, 0.0)
        for (loreLine in this.loreLines) {
            val armorStand: ArmorStand = location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND) as ArmorStand
            armorStand.setGravity(false)
            armorStand.setVisible(false)
            Remain.setCustomName(armorStand, loreLine)
            location = location.subtract(0.0, loreLineHeight, 0.0)
            this.loreEntities.add(armorStand)
        }
    }

    /*
	 * Iterate the ticking mechanism of this entity
	 */
    private fun tick() {
        val pendingTeleport = this.pendingTeleport
        if (pendingTeleport != null) {
            this.entity!!.teleport(pendingTeleport)
            for (loreEntity in this.loreEntities) loreEntity.teleport(pendingTeleport)
            this.pendingTeleport = null
            return
        }
        this.onTick()
        for (tuple in this.particles) {
            val particle: CompParticle = tuple.getKey()
            val extra: Any? = tuple.getValue()
            if (extra is CompMaterial) particle.spawn(this.getLocation(), extra as CompMaterial)
            else if (extra is Double) particle.spawn(this.getLocation(), extra as Double)
        }
    }

    /**
     * 自动调用，你可以在此为盔甲架制作动画
     */
    protected fun onTick() {
    }

    /**
     * 若此盔甲架已生成则返回 true
     *
     * @return
     */
    fun isSpawned(): Boolean {
        return this.entity != null
    }

    /**
     * 删除盔甲架上的所有文字
     */
    fun removeLore() {
        this.loreEntities.forEach(ArmorStand::remove)
    }

    /**
     * @param lore
     * @return
     */
    fun setLore(vararg lore: String): SimpleHologram {
        this.loreLines.clear()
        this.loreLines.addAll(Arrays.asList(*lore))
        return this
    }

    /**
     * 为此全息图添加粒子效果
     *
     * @param particle
     */
    fun addParticleEffect(particle: CompParticle) {
        this.addParticleEffect(particle, null)
    }

    /**
     * 为此全息图添加粒子效果
     *
     * @param particle
     * @param data
     */
    fun addParticleEffect(particle: CompParticle, data: CompMaterial?) {
        this.particles.add(Tuple<CompParticle, Any?>(particle, data))
    }

    /**
     * 返回当前盔甲架位置
     *
     * @return
     */
    fun getLocation(): Location {
        this.checkSpawned("getLocation")
        return this.entity!!.getLocation()
    }

    /**
     * 返回最后已知的传送位置
     *
     * @return
     */
    fun getLastTeleportLocation(): Location {
        return this.lastTeleportLocation.clone()
    }

    /**
     * 将此全息图连同描述文字传送到给定位置
     *
     * @param location
     */
    fun teleport(location: Location) {
        Valid.checkBoolean(
            this.pendingTeleport == null,
            this.toString() + " is already pending teleport to " + this.pendingTeleport
        )
        this.checkSpawned("teleport")
        this.lastTeleportLocation.setX(location.getY())
        this.lastTeleportLocation.setY(location.getY())
        this.lastTeleportLocation.setZ(location.getZ())
        this.pendingTeleport = location
    }

    /**
     * 删除此盔甲架
     */
    fun remove() {
        this.removeLore()
        this.entity?.remove()
        registeredItems.remove(this)
    }

    /*
	 * A helper method to check if this entity is spawned
	 */
    private fun checkSpawned(method: String) {
        Valid.checkBoolean(this.isSpawned(), this.toString() + " is not spawned, cannot call " + method + "!")
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return "ArmorStandItem{spawnLocation=" + Common.shortLocation(this.lastTeleportLocation) + ", spawned=" + this.isSpawned() + "}"
    }

    /**
     * 盔甲架名称，每一行会生成另一个隐形盔甲架
     */
    fun getLoreEntities(): MutableList<ArmorStand> {
        return this.loreEntities
    }

    /**
     * 物品上方的描述文字
     */
    fun getLoreLines(): MutableList<String> {
        return this.loreLines
    }

    /**
     * 在全息图下方生成的可选粒子
     */
    fun getParticles(): MutableList<Tuple<CompParticle, Any?>> {
        return this.particles
    }

    /**
     * 显示的实体
     */
    fun getEntity(): Entity? {
        return this.entity
    }

    companion object {
        /**
         * 此物品每行描述文字之间的间距
         */
        private var loreLineHeight: Double = 0.26

        /**
         * 已创建的动画物品注册表
         */
        private val registeredItems: MutableSet<SimpleHologram> = HashSet()

        /**
         * 负责调用 [onTick] 的定时任务
         */
        private var tickingTask: BukkitTask? = null

        /**
         * 重载时重启定时任务
         */
        @Deprecated("仅供内部使用，请勿调用")
        @JvmStatic
        fun onReload() {
            tickingTask?.cancel()
            tickingTask =
                scheduleTickingTask()
        }

        /*
	 * Helper method to start main anim ticking task
	 */
        private fun scheduleTickingTask(): BukkitTask? {
            return Common.runTimer(1, {
                val it: MutableIterator<SimpleHologram> =
                    registeredItems.iterator()
                while (it.hasNext()) {
                    val model: SimpleHologram = it.next()
                    if (model.isSpawned()) {
                        val entity = model.getEntity()
                        if (entity != null && (!entity.isValid() || entity.isDead())) {
                            model.removeLore()
                            entity.remove()
                            it.remove()
                        } else model.tick()
                    }
                }
            })
        }

        /**
         * 删除服务器上所有浮空物品
         */
        @JvmStatic
        fun deleteAll() {
            val it: MutableIterator<SimpleHologram> =
                registeredItems.iterator()
            while (it.hasNext()) {
                val item: SimpleHologram = it.next()
                if (item.isSpawned()) item.getEntity()?.remove()
                item.removeLore()
                it.remove()
            }
        }

        /**
         * 此物品每行描述文字之间的间距
         */
        @JvmStatic
        fun getLoreLineHeight(): Double {
            return loreLineHeight
        }

        /**
         * 此物品每行描述文字之间的间距
         */
        @JvmStatic
        fun setLoreLineHeight(loreLineHeight: Double) {
            SimpleHologram.loreLineHeight = loreLineHeight
        }

        /**
         * 已创建的动画物品注册表
         */
        @JvmStatic
        fun getRegisteredItems(): MutableSet<SimpleHologram> {
            return registeredItems
        }
    }
}
