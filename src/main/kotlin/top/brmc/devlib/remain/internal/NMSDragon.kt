package top.brmc.devlib.remain.internal

import org.bukkit.Location
import top.brmc.devlib.remain.CompBarColor
import top.brmc.devlib.remain.CompBarStyle
import top.brmc.devlib.remain.Remain

/**
 * 表示虚假的末影龙实体
 *
 * 通常你完全不需要使用它。
 */
internal abstract class NMSDragon {
    private var maxHealth: Float = 200f
    private var x: Int
    private var y: Int
    private var z: Int
    private var pitch: Int = 0
    private var yaw: Int = 0
    private var xvel: Byte = 0
    private var yvel: Byte = 0
    private var zvel: Byte = 0
    private var health: Float = 0f
    private var visible: Boolean = false
    private var name: String
    private var world: Any
    internal var barColor: CompBarColor? = null
    internal var barStyle: CompBarStyle? = null

    constructor(name: String, loc: Location, percent: Int) {
        this.name = name
        this.x = loc.getBlockX()
        this.y = loc.getBlockY()
        this.z = loc.getBlockZ()
        this.health = percent / 100.0f * this.maxHealth
        this.world = Remain.getHandleWorld(loc.getWorld())
    }

    constructor(name: String, loc: Location) {
        this.name = name
        this.x = loc.getBlockX()
        this.y = loc.getBlockY()
        this.z = loc.getBlockZ()
        this.world = Remain.getHandleWorld(loc.getWorld())
    }

    fun setHealth(percent: Int) {
        this.health = percent / 100.0f * this.maxHealth
    }

    fun setHealthF(health: Float) {
        this.health = health
    }

    abstract fun getSpawnPacket(): Any?

    abstract fun getDestroyPacket(): Any?

    abstract fun getMetaPacket(watcher: Any?): Any?

    abstract fun getTeleportPacket(loc: Location): Any?

    abstract fun getWatcher(): Any?

    abstract fun getNMSEntity(): Any?

    fun getMaxHealth(): Float {
        return this.maxHealth
    }

    fun getX(): Int {
        return this.x
    }

    fun getY(): Int {
        return this.y
    }

    fun getZ(): Int {
        return this.z
    }

    fun getPitch(): Int {
        return this.pitch
    }

    fun getYaw(): Int {
        return this.yaw
    }

    fun getXvel(): Byte {
        return this.xvel
    }

    fun getYvel(): Byte {
        return this.yvel
    }

    fun getZvel(): Byte {
        return this.zvel
    }

    fun getHealth(): Float {
        return this.health
    }

    fun isVisible(): Boolean {
        return this.visible
    }

    fun getName(): String {
        return this.name
    }

    fun getWorld(): Any {
        return this.world
    }

    fun getBarColor(): CompBarColor? {
        return this.barColor
    }

    fun getBarStyle(): CompBarStyle? {
        return this.barStyle
    }

    fun setMaxHealth(maxHealth: Float) {
        this.maxHealth = maxHealth
    }

    fun setX(x: Int) {
        this.x = x
    }

    fun setY(y: Int) {
        this.y = y
    }

    fun setZ(z: Int) {
        this.z = z
    }

    fun setPitch(pitch: Int) {
        this.pitch = pitch
    }

    fun setYaw(yaw: Int) {
        this.yaw = yaw
    }

    fun setXvel(xvel: Byte) {
        this.xvel = xvel
    }

    fun setYvel(yvel: Byte) {
        this.yvel = yvel
    }

    fun setZvel(zvel: Byte) {
        this.zvel = zvel
    }

    fun setVisible(visible: Boolean) {
        this.visible = visible
    }

    fun setName(name: String) {
        this.name = name
    }

    fun setWorld(world: Any) {
        this.world = world
    }

    fun setBarColor(barColor: CompBarColor?) {
        this.barColor = barColor
    }

    fun setBarStyle(barStyle: CompBarStyle?) {
        this.barStyle = barStyle
    }
}
