package top.brmc.devlib.visual

import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitTask
import top.brmc.devlib.BlockUtil
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.SimpleRunnable
import top.brmc.devlib.region.Region
import top.brmc.devlib.remain.CompParticle

/**
 * 在世界中可视化两个位置的简单方式
 */
class VisualizedRegion : Region {
    /**
     * 可以看到粒子的玩家列表及其粒子颜色（要求 [particle] 为 REDSTONE）
     */
    private val viewers: StrictMap<Player, Color?> = StrictMap()

    /**
     * 负责发送粒子的任务
     */
    private var task: BukkitTask? = null

    /**
     * 正在发送的粒子
     */
    private var particle: CompParticle = CompParticle.VILLAGER_HAPPY

    /**
     * 可视化区域时每次显示粒子之间的延迟，越低可见性越好，但 CPU 消耗越大
     */
    private var delayTicks: Int = 23

    /**
     * 创建一个新的可视化区域
     *
     * @param primary
     * @param secondary
     */
    /**
     * 创建一个新的可视化空区域
     */
    @JvmOverloads
    constructor(primary: Location? = null, secondary: Location? = null) : super(primary, secondary)

    /**
     * 创建一个可视化区域
     *
     * @param name
     * @param primary
     * @param secondary
     */
    constructor(name: String?, primary: Location?, secondary: Location?) : super(name, primary, secondary)

    // ------–------–------–------–------–------–------–------–------–------–------–------–
    // Rendering
    // ------–------–------–------–------–------–------–------–------–------–------–------–
    /**
     * 在给定时长内向给定玩家显示该区域，
     * 然后隐藏
     *
     * @param player
     * @param durationTicks
     */
    fun showParticles(player: Player, durationTicks: Int) {
        this.showParticles(player, null, durationTicks)
    }

    /**
     * 在给定时长内向给定玩家显示该区域，
     * 然后隐藏
     *
     * @param player
     * @param color
     * @param durationTicks
     */
    fun showParticles(player: Player, color: Color?, durationTicks: Int) {
        this.showParticles(player, color)
        Common.runLater(durationTicks, {
            if (this.canSeeParticles(player)) this.hideParticles(player)
        })
    }

    /**
     * 向给定玩家显示该区域
     *
     * @param player
     */
    fun showParticles(player: Player) {
        this.showParticles(player, null)
    }

    /**
     * 向给定玩家显示该区域
     *
     * @param player
     * @param color
     */
    fun showParticles(player: Player, color: Color?) {
        Valid.checkBoolean(!this.canSeeParticles(player), "Player " + player.getName() + " already sees region " + this)
        Valid.checkBoolean(this.isWhole(), "Cannot show particles of an incomplete region " + this)
        this.viewers.put(player, color)
        if (this.task == null) this.startVisualizing()
    }

    /**
     * 对给定玩家隐藏该区域
     *
     * @param player
     */
    fun hideParticles(player: Player) {
        Valid.checkBoolean(this.canSeeParticles(player), "Player " + player.getName() + " is not seeing region " + this)
        this.viewers.removeWeak(player)
        if (this.viewers.isEmpty() && this.task != null) this.stopVisualizing()
    }

    /**
     * 若给定玩家能看到区域粒子则返回 true
     *
     * @param player
     * @return
     */
    fun canSeeParticles(player: Player): Boolean {
        return this.viewers.containsKey(player)
    }

    /*
	 * Starts visualizing this region if it is whole
	 */
    private fun startVisualizing() {
        Valid.checkBoolean(this.task == null, "Already visualizing region " + this + "!")
        Valid.checkBoolean(this.isWhole(), "Cannot visualize incomplete region " + this + "!")
        this.task = Common.runTimer(this.delayTicks, object : SimpleRunnable() {
            override fun run() {
                if (this@VisualizedRegion.viewers.isEmpty() || !this@VisualizedRegion.isWhole()) {
                    this@VisualizedRegion.stopVisualizing()
                    return
                }
                val blocks: MutableSet<Location> =
                    BlockUtil.getBoundingBox(this@VisualizedRegion.getPrimary()!!, this@VisualizedRegion.getSecondary()!!)
                for (location in blocks) for (entry in this@VisualizedRegion.viewers.entrySet()) {
                    val viewer: Player = entry.getKey()
                    val color: Color? = entry.getValue()
                    val viewerLocation: Location = viewer.getLocation()
                    if (viewerLocation.getWorld()
                            .equals(location.getWorld()) && viewerLocation.distance(location) < 100
                    ) if (color != null) CompParticle.REDSTONE.spawn(viewer, location, color, 0.5f)
                    else this@VisualizedRegion.particle.spawn(viewer, location)
                }
            }
        })
    }

    /*
	 * Stops the region from being visualized
	 */
    private fun stopVisualizing() {
        val task = this.task ?: throw FoException("Region " + this + " not visualized")
        task.cancel()
        this.task = null
        this.viewers.clear()
    }

    override fun clone(): VisualizedRegion {
        return VisualizedRegion(
            this.getName(),
            this.getPrimary()?.clone(),
            this.getSecondary()?.clone()
        )
    }

    /**
     * 正在发送的粒子
     */
    fun getParticle(): CompParticle {
        return this.particle
    }

    /**
     * 正在发送的粒子
     */
    fun setParticle(particle: CompParticle) {
        this.particle = particle
    }

    /**
     * 可视化区域时每次显示粒子之间的延迟，越低可见性越好，但 CPU 消耗越大
     */
    fun getDelayTicks(): Int {
        return this.delayTicks
    }

    /**
     * 可视化区域时每次显示粒子之间的延迟，越低可见性越好，但 CPU 消耗越大
     */
    fun setDelayTicks(delayTicks: Int) {
        this.delayTicks = delayTicks
    }

    companion object {
        @Deprecated("无法使用，请改为调用 new VisualizedRegion()")
        @JvmField
        val EMPTY: VisualizedRegion? = null

        /**
         * 如果 yaml/json 文件中保存的映射包含 Primary 和 Secondary 键，则将其转换为区域
         *
         * @param map
         * @return
         */
        @JvmStatic
        fun deserialize(map: SerializedMap): VisualizedRegion {
            // Support loading an empty key with "{}" empty map
            if (map.isEmpty()) return VisualizedRegion()
            Valid.checkBoolean(
                map.containsKey("Primary") && map.containsKey("Secondary"),
                "The region must have Primary and a Secondary location"
            )
            val name: String? = map.getString("Name")
            val prim: Location? = map.getLocation("Primary")
            val sec: Location? = map.getLocation("Secondary")
            return VisualizedRegion(name, prim, sec)
        }
    }
}
