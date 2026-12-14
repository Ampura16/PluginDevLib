package top.brmc.devlib.menu.tool

import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.event.player.PlayerInteractEvent
import top.brmc.devlib.Valid
import top.brmc.devlib.event.RocketExplosionEvent

/**
 * 火箭是扩展的 [Tool]，
 * 在击中地面时爆炸。
 *
 * 请使用 onExplode 方法来触发
 * 爆炸，或手动调用 [RocketExplosionEvent]。
 */
abstract class Rocket protected constructor(
    projectile: Class<out Projectile>,
    flightSpeed: Float,
    explosionPower: Float,
    breakBlocks: Boolean
) : Tool() {
    /**
     * 被发射的投射物
     */
    private val projectile: Class<out Projectile>

    /**
     * 发射投射物时的飞行速度
     */
    private val flightSpeed: Float

    /**
     * 爆炸威力，推荐：2 - 15
     */
    private val explosionPower: Float

    /**
     * 爆炸是否破坏方块？
     */
    private val breakBlocks: Boolean

    /**
     * 创建一枚新火箭，飞行速度为 1.5F（略高于正常），
     * 爆炸威力为 5F（TNT 为 4F）
     *
     * @param projectile
     * @param flightSpeed
     */
    protected constructor(projectile: Class<out Projectile>) : this(projectile, 1.5f)

    /**
     * 创建一枚爆炸威力为 5F（TNT 为 4F）的新火箭
     *
     * @param projectile
     * @param flightSpeed
     */
    protected constructor(projectile: Class<out Projectile>, flightSpeed: Float) : this(
        projectile,
        flightSpeed,
        5.0f
    )

    /**
     * 创建一枚会破坏方块的新火箭
     *
     * @param projectile
     * @param flightSpeed
     * @param explosionPower
     */
    protected constructor(
        projectile: Class<out Projectile>,
        flightSpeed: Float,
        explosionPower: Float
    ) : this(projectile, flightSpeed, explosionPower, true)

    /**
     * 使用给定的投射物及其速度（1=正常，5=疯狂，10=最大，会出 bug）、
     * 爆炸威力（1-30，不过超过 15 就已经会出 bug）以及是否破坏方块，创建一枚新火箭
     *
     * 爆炸威力参见 https://minecraft.wiki/w/Explosion
     *
     * @param projectile
     * @param flightSpeed
     */
    init {
        Valid.checkBoolean(flightSpeed <= 10.0f, "Rocket cannot have speed over 10")
        Valid.checkBoolean(explosionPower <= 30.0f, "Rocket cannot have explosion power over 30")
        this.projectile = projectile
        this.flightSpeed = flightSpeed
        this.explosionPower = explosionPower
        this.breakBlocks = breakBlocks
    }

    /**
     */
    override fun onBlockClick(e: PlayerInteractEvent) {
    }

    /**
     * 若此火箭可以在给定位置发射则返回 true。
     * 例如，我们用它检查发射火箭的玩家是否在竞技场内
     *
     * @param shooter
     * @param location
     * @return
     */
    open fun canLaunch(shooter: Player, location: Location): Boolean {
        return true
    }

    /**
     * 此火箭被发射时自动调用
     *
     * @param projectile
     * @param shooter
     */
    open fun onLaunch(projectile: Projectile, shooter: Player) {
    }

    /**
     * 从发射投射物到它击中地面为止，
     * 每个服务器刻都有一个定时任务调用此方法
     *
     * 提示：你可以在这里生成特殊的飞行粒子
     *
     * @param projectile
     * @param shooter
     */
    open fun onFlyTick(projectile: Projectile, shooter: Player) {
    }

    /**
     * 检查火箭能否爆炸；若为 false，我们只会移除该实体
     *
     * @param projectile
     * @param shooter
     * @return
     */
    open fun canExplode(projectile: Projectile, shooter: Player): Boolean {
        return true
    }

    /**
     * 此火箭击中地面时自动调用。
     *
     * 提示：调用 [explode]
     *
     * @param projectile
     * @param shooter
     * @param location
     */
    open fun onExplode(projectile: Projectile, shooter: Player) {
    }

    /**
     * 点击空气时也发射火箭（因为 Bukkit 会取消该事件）
     *
     * @return true
     */
    override fun ignoreCancelled(): Boolean {
        return false
    }

    /**
     * 自动取消点击事件以发射火箭
     */
    override fun autoCancel(): Boolean {
        return true
    }

    /**
     * 被发射的投射物
     */
    fun getProjectile(): Class<out Projectile> {
        return this.projectile
    }

    /**
     * 发射投射物时的飞行速度
     */
    fun getFlightSpeed(): Float {
        return this.flightSpeed
    }

    /**
     * 爆炸威力，推荐：2 - 15
     */
    fun getExplosionPower(): Float {
        return this.explosionPower
    }

    /**
     * 爆炸是否破坏方块？
     */
    fun isBreakBlocks(): Boolean {
        return this.breakBlocks
    }
}
