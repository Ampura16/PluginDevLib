package top.brmc.devlib.region

import java.util.LinkedList
import java.util.Objects
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import top.brmc.devlib.BlockUtil
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.ConfigSerializable
import top.brmc.devlib.remain.CompMaterial

/**
 * 表示一个长方体区域
 */
open class Region(name: String?, primary: Location?, secondary: Location?) : ConfigSerializable {
    /**
     * 区域名称，未指定则为 null
     */
    private var name: String?

    /**
     * 区域的第一个位置
     */
    private var primary: Location? = null

    /**
     * 区域的第二个位置
     */
    private var secondary: Location? = null

    /**
     * 创建一个新区域
     *
     * @param primary
     * @param secondary
     */
    constructor(primary: Location?, secondary: Location?) : this(null, primary, secondary)

    /**
     * 创建一个带名称的新区域
     *
     * @param name
     * @param primary
     * @param secondary
     */
    init {
        this.name = name
        if (primary != null) {
            Valid.checkNotNull(primary.getWorld(), "Primary location lacks a world!")
            this.primary = primary
        }
        if (secondary != null) {
            Valid.checkNotNull(secondary.getWorld(), "Primary location lacks a world!")
            this.secondary = secondary
        }
    }

    /*
	 * Change primary/secondary around to make secondary always the lowest point
	 */
    private fun getCorrectedPoints(): Array<Location> {
        val primary = this.primary ?: throw FoException("Primary region point must be set!")
        val secondary = this.secondary ?: throw FoException("Secondary region point must be set!")
        Valid.checkBoolean(
            primary.getWorld().getName().equals(secondary.getWorld().getName()),
            "Points must be in one world! Primary: " + primary + " != secondary: " + secondary
        )
        val x1: Int = primary.getBlockX()
        val x2: Int = secondary.getBlockX()
        val y1: Int = primary.getBlockY()
        val y2: Int = secondary.getBlockY()
        val z1: Int = primary.getBlockZ()
        val z2: Int = secondary.getBlockZ()
        val correctedPrimary: Location = primary.clone()
        val correctedSecondary: Location = secondary.clone()
        correctedPrimary.setX(Math.min(x1, x2).toDouble())
        correctedPrimary.setY(Math.min(y1, y2).toDouble())
        correctedPrimary.setZ(Math.min(z1, z2).toDouble())
        correctedSecondary.setX(Math.max(x1, x2).toDouble())
        correctedSecondary.setY(Math.max(y1, y2).toDouble())
        correctedSecondary.setZ(Math.max(z1, z2).toDouble())
        return arrayOf<Location>(correctedPrimary, correctedSecondary)
    }

    /**
     * 计算此区域中心的大致位置
     *
     * @return
     */
    fun getCenter(): Location {
        Valid.checkBoolean(this.isWhole(), "Cannot perform getCenter on a non-complete region: " + this.toString())
        val centered: Array<Location> = this.getCorrectedPoints()
        val primary: Location = centered[0]
        val secondary: Location = centered[1]
        return Location(
            primary.getWorld(),
            (primary.getX() + secondary.getX()) / 2,
            (primary.getY() + secondary.getY()) / 2,
            (primary.getZ() + secondary.getZ()) / 2
        )
    }

    /**
     * 若已设置第一个位置则返回 true
     *
     * @return
     */
    fun hasPrimary(): Boolean {
        return this.primary != null
    }

    /**
     * 若已设置第二个位置则返回 true
     *
     * @return
     */
    fun hasSecondary(): Boolean {
        return this.secondary != null
    }

    /**
     * 返回给定位置是否等于第一个位置。
     * 若此区域未设置第一个位置则返回 false。
     *
     * @param location
     * @return
     */
    fun isPrimary(location: Location): Boolean {
        return this.primary != null && Valid.locationEquals(this.primary!!, location)
    }

    /**
     * 返回给定位置是否等于第二个位置。
     * 若此区域未设置第二个位置则返回 false。
     *
     * @param location
     * @return
     */
    fun isSecondary(location: Location): Boolean {
        return this.secondary != null && Valid.locationEquals(this.secondary!!, location)
    }

    /**
     * 返回第一个位置的副本
     *
     * @return 第一个位置
     */
    fun getPrimary(): Location? {
        return if (this.primary == null) null else this.primary!!.clone()
    }

    /**
     * 返回第二个位置的副本
     *
     * @return 第二个位置
     */
    fun getSecondary(): Location? {
        return if (this.secondary == null) null else this.secondary!!.clone()
    }

    /**
     * 统计此区域内的所有方块
     *
     * @return
     */
    fun getBlocks(): MutableList<Block> {
        Valid.checkBoolean(this.isWhole(), "Cannot perform getBlocks on a non-complete region: " + this.toString())
        val centered: Array<Location> = this.getCorrectedPoints()
        return BlockUtil.getBlocks(centered[0], centered[1])
    }

    /**
     * 返回表示长方体区域边界框的位置，
     * 用于渲染粒子效果
     *
     * @return
     */
    fun getBoundingBox(): MutableSet<Location> {
        Valid.checkBoolean(this.isWhole(), "Cannot perform getBoundingBox on a non-complete region: " + this.toString())
        return BlockUtil.getBoundingBox(this.primary!!, this.secondary!!)
    }

    /**
     * 统计此区域内的所有实体
     *
     * @return
     */
    fun getEntities(): MutableList<Entity> {
        Valid.checkBoolean(this.isWhole(), "Cannot perform getEntities on a non-complete region: " + this.toString())
        val found: MutableList<Entity> = LinkedList()
        val centered: Array<Location> = this.getCorrectedPoints()
        val primary: Location = centered[0]
        val secondary: Location = centered[1]
        val xMin: Int = primary.getX().toInt() shr 4
        val xMax: Int = secondary.getX().toInt() shr 4
        val zMin: Int = primary.getZ().toInt() shr 4
        val zMax: Int = secondary.getZ().toInt() shr 4
        for (cx in xMin..xMax) for (cz in zMin..zMax) for (entity in this.getWorld()!!.getChunkAt(cx, cz)
            .getEntities()) if (entity.isValid() && entity.getLocation() != null && this.isWithin(entity.getLocation())) found.add(
            entity
        )
        return found
    }

    /**
     * 获取此区域所在的世界
     *
     * @return
     */
    fun getWorld(): World? {
        if (!this.isWhole()) return null
        val primary = this.primary
        val secondary = this.secondary
        if (primary != null && secondary == null) return Bukkit.getWorld(primary.getWorld().getName())
        if (secondary != null && primary == null) return Bukkit.getWorld(secondary.getWorld().getName())
        if (primary == null || secondary == null) return null
        Valid.checkBoolean(
            primary.getWorld().getName().equals(secondary.getWorld().getName()),
            "Worlds of this region not the same: " + primary.getWorld() + " != " + secondary.getWorld()
        )
        return Bukkit.getWorld(primary.getWorld().getName())
    }

    /**
     * 若给定点位于此区域内则返回 true
     *
     * @param location
     * @return
     */
    fun isWithin(location: Location): Boolean {
        if (location == null) {
            throw NullPointerException("location is marked non-null but is null")
        }
        Valid.checkBoolean(this.isWhole(), "Cannot perform isWithin on a non-complete region: " + this.toString())
        if (!location.getWorld().getName().equals(this.primary!!.getWorld().getName())) return false
        val centered: Array<Location> = this.getCorrectedPoints()
        val primary: Location = centered[0]
        val secondary: Location = centered[1]
        val x: Int = location.getX().toInt()
        val y: Int = location.getY().toInt()
        val z: Int = location.getZ().toInt()
        return x >= primary.getX() && x <= secondary.getX() && y >= primary.getY() && y <= secondary.getY() && z >= primary.getZ() && z <= secondary.getZ()
    }

    /**
     * 将玩家传送到区域中心
     *
     * @param player
     */
    fun teleportToCenter(player: Player) {
        Valid.checkNotNull(
            this.isWhole(),
            "Cannot call teleportToCenter() on a non-complete region: " + this.toString()
        )
        val toTeleportLocation: Location = this.getCenter().clone()
        val playerLocation: Location = player.getLocation()
        toTeleportLocation.setYaw(playerLocation.getYaw())
        toTeleportLocation.setPitch(playerLocation.getPitch())
        player.teleport(this.getHighestLocation(toTeleportLocation))
    }

    /**
     * 获取区域边界内给定 x、z 坐标处最高的非空气方块位置。
     *
     * @param location 用于查找最高方块位置的基准位置。只使用其 x 和 z 坐标，
     * y 会被忽略并由此方法重新计算。
     * @return 重新计算后的 Location 对象，指向垂直方向最高的非空气方块（再加一格高度）。
     * @throws FoException 若区域边界未设置。
     */
    fun getHighestLocation(location: Location): Location {
        Valid.checkNotNull(
            this.isWhole(),
            "Cannot call getHighestLocation() on a non-complete region: " + this.toString()
        )
        val x: Int = location.getBlockX()
        val z: Int = location.getBlockZ()
        val primaryPoint: Location = this.primary!!
        val secondaryPoint: Location = this.secondary!!
        val sameHeight: Boolean = primaryPoint.getY() === secondaryPoint.getY()
        var y: Int = Math.max(primaryPoint.getY(), secondaryPoint.getY()).toInt() - 1
        if (sameHeight) y = y + 1
        var found = false
        while (!found && (if (sameHeight) y < location.getWorld().getMaxHeight() else y > 1)) {
            val block: Block = location.getWorld().getBlockAt(x, y, z)
            if (sameHeight) {
                if (CompMaterial.isAir(block)) {
                    location.setY((y - 1).toDouble())
                    found = true
                }
            } else {
                if (!CompMaterial.isAir(block)) {
                    location.setY(y.toDouble())
                    found = true
                }
            }
            if (!found) y = y + (if (sameHeight) 1 else -1)
        }
        if (!found) location.setY(y.toDouble())
        return location.add(0.0, 1.0, 0.0)
    }

    /**
     * 若给定位置的 X 和 Z 坐标（不考虑高度）位于此区域内
     * 则返回 true。
     *
     * @param location
     * @return
     */
    fun isWithinXZ(location: Location): Boolean {
        if (location == null) {
            throw NullPointerException("location is marked non-null but is null")
        }
        Valid.checkBoolean(this.isWhole(), "Cannot perform isWithinXZ on a non-complete region: " + this.toString())
        if (!location.getWorld().getName().equals(this.primary!!.getWorld().getName())) return false
        val centered: Array<Location> = this.getCorrectedPoints()
        val primary: Location = centered[0]
        val secondary: Location = centered[1]
        val x: Int = location.getX().toInt()
        val z: Int = location.getZ().toInt()
        return x >= primary.getX() && x <= secondary.getX() && z >= primary.getZ() && z <= secondary.getZ()
    }

    /**
     * 若区域的两个点都已设置则返回 true
     *
     * @return
     */
    fun isWhole(): Boolean {
        return this.primary != null && this.secondary != null
    }

    /**
     * 设置区域的第一个点
     *
     * @param primary
     */
    fun setPrimary(primary: Location?) {
        this.primary = primary
    }

    /**
     * 设置区域的第二个点
     *
     * @param secondary
     */
    fun setSecondary(secondary: Location?) {
        this.secondary = secondary
    }

    /**
     * 根据点击类型设置位置。LEFT = 第一个点，RIGHT = 第二个点
     *
     * @param location
     * @param click
     */
    fun setLocation(location: Location, click: ClickType) {
        this.setLocation(location, click, false)
    }

    /**
     * 设置第一个和/或第二个位置点（若它们不为
     * null）。
     *
     * @param primary
     * @param secondary
     */
    fun updateLocation(primary: Location?, secondary: Location?) {
        if (primary != null) this.setPrimary(primary)
        if (secondary != null) this.setSecondary(secondary)
    }

    /**
     * 根据点击类型设置位置。LEFT = 第一个点，RIGHT = 第二个点
     *
     * 如果给定位置点已存在，则将其移除；如果
     * 不存在，则放置它，从而形成开/关切换效果。
     *
     * @param location
     * @param click
     * @return 若设置了位置则为 true，若被移除（或 location 参数为 null）则为 null
     */
    fun toggleLocation(location: Location, click: ClickType): Boolean {
        return this.setLocation(location, click, true)
    }

    /*
	 * Helper method to set location from click type, removing old one if toggle mode
	 */
    private fun setLocation(location: Location, click: ClickType, toggle: Boolean): Boolean {
        val isPrimary: Boolean = click === ClickType.LEFT
        if (isPrimary) {
            if (location == null || (this.hasPrimary() && this.isPrimary(location) && toggle)) {
                this.setPrimary(null)
                return false
            } else {
                this.setPrimary(location)
                return true
            }
        } else if (location == null || (this.hasSecondary() && this.isSecondary(location) && toggle)) {
            this.setSecondary(null)
            return false
        } else {
            this.setSecondary(location)
            return true
        }
    }

    override fun equals(other: Any?): Boolean {
        if (other is Region) {
            val otherRegion: Region = other as Region
            if ((otherRegion.name != null && this.name == null) || (otherRegion.name == null && this.name != null)) return false
            if ((otherRegion.name != null && !otherRegion.name.equals(this.name)) || (otherRegion.name != null && !this.name!!.equals(
                    otherRegion.name
                ))
            ) return false
            return locationsEqual(otherRegion.getPrimary(), this.primary) && locationsEqual(
                otherRegion.getSecondary(),
                this.secondary
            )
        }
        return false
    }

    private fun locationsEqual(first: Location?, second: Location?): Boolean {
        if (first == null && second == null) return true
        if (first == null || second == null) return false
        return Valid.locationEquals(first, second)
    }

    override fun hashCode(): Int {
        return Objects.hash(this.name, this.primary, this.secondary)
    }

    override fun toString(): String {
        return this.javaClass
            .getSimpleName() + "{name=" + this.name + ",location=" + (this.primary?.let { Common.shortLocation(it) }
            ?: "Location(null)") + " - " + (this.secondary?.let { Common.shortLocation(it) } ?: "Location(null)") + "}"
    }

    open fun clone(): Region {
        return Region(
            this.name,
            if (this.primary != null) this.primary!!.clone() else null,
            if (this.secondary != null) this.secondary!!.clone() else null
        )
    }

    /**
     * 将区域数据保存为映射，可存入 yaml 或 json 文件
     */
    override fun serialize(): SerializedMap {
        val map: SerializedMap = SerializedMap()
        map.putIfExist("Name", this.name)
        map.putIfExist("Primary", this.primary)
        map.putIfExist("Secondary", this.secondary)
        return map
    }

    /**
     * 区域名称，未指定则为 null
     */
    fun getName(): String? {
        return this.name
    }

    /**
     * 区域名称，未指定则为 null
     */
    fun setName(name: String?) {
        this.name = name
    }

    companion object {
        /**
         * 如果 yaml/json 文件中保存的映射包含 Primary 和 Secondary 键，则将其转换为区域
         *
         * @param map
         * @return
         */
        @JvmStatic
        fun deserialize(map: SerializedMap): Region {
            Valid.checkBoolean(
                map.containsKey("Primary") && map.containsKey("Secondary"),
                "The region must have Primary and a Secondary location"
            )
            val name: String? = map.getString("Name")
            val prim: Location? = map.getLocation("Primary")
            val sec: Location? = map.getLocation("Secondary")
            return Region(name, prim, sec)
        }
    }
}
