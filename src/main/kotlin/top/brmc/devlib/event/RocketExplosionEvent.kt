package top.brmc.devlib.event

import org.bukkit.entity.Projectile
import org.bukkit.event.Cancellable
import org.bukkit.event.HandlerList
import top.brmc.devlib.menu.tool.Rocket

/**
 * [Rocket] 爆炸时触发的事件。
 */
class RocketExplosionEvent(rocket: Rocket, projectile: Projectile, power: Float, breakBlocks: Boolean) :
    SimpleEvent(), Cancellable {
    /**
     * 火箭
     */
    private val rocket: Rocket

    /**
     * 投射物
     */
    private val projectile: Projectile

    /**
     * 此次爆炸的威力
     */
    private var power: Float

    /**
     * 此次爆炸是否破坏方块？
     */
    private var breakBlocks: Boolean

    /**
     * 事件是否已被取消？
     */
    private var cancelled: Boolean = false

    init {
        this.rocket = rocket
        this.projectile = projectile
        this.power = power
        this.breakBlocks = breakBlocks
    }

    override fun getHandlers(): HandlerList {
        return Companion.handlers
    }

    /**
     * 火箭
     */
    fun getRocket(): Rocket {
        return this.rocket
    }

    /**
     * 投射物
     */
    fun getProjectile(): Projectile {
        return this.projectile
    }

    /**
     * 此次爆炸的威力
     */
    fun getPower(): Float {
        return this.power
    }

    /**
     * 此次爆炸是否破坏方块？
     */
    fun isBreakBlocks(): Boolean {
        return this.breakBlocks
    }

    /**
     * 事件是否已被取消？
     */
    override fun isCancelled(): Boolean {
        return this.cancelled
    }

    /**
     * 此次爆炸的威力
     */
    fun setPower(power: Float) {
        this.power = power
    }

    /**
     * 此次爆炸是否破坏方块？
     */
    fun setBreakBlocks(breakBlocks: Boolean) {
        this.breakBlocks = breakBlocks
    }

    /**
     * 事件是否已被取消？
     */
    override fun setCancelled(cancelled: Boolean) {
        this.cancelled = cancelled
    }

    companion object {
        private val handlers: HandlerList = HandlerList()
        @JvmStatic
        fun getHandlerList(): HandlerList {
            return handlers
        }
    }
}
