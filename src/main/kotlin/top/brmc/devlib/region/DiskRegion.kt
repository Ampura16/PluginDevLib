package top.brmc.devlib.region

import java.util.ArrayList
import java.util.Arrays
import java.util.function.Function
import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.exception.InvalidWorldException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.ConfigItems
import top.brmc.devlib.settings.YamlConfig
import top.brmc.devlib.visual.VisualizedRegion

/**
 * 表示插件文件夹下 regions/ 文件夹中 yml 文件里的区域。
 *
 * 使用前请在 [SimplePlugin.areRegionsEnabled] 中启用区域功能。
 */
class DiskRegion private constructor(name: String, border: VisualizedRegion?) : YamlConfig() {
    /**
     * 区域对象
     */
    private var border: VisualizedRegion?

    /*
	 * Create a new region from disk
	 */
    private constructor(name: String) : this(name, null)

    /*
	 * Create a new region from command
	 */
    init {
        this.border = border
        this.setHeader(
            Common.configLine(),
            "This file stores a cuboid region you can use in {plugin}",
            "",
            "To create a region, get the region tool via \'/{label} tools\' and follow",
            "instructions. To remove a region, use the \'/{label} region\' command",
            "or stop your server and remove this file.",
            Common.configLine() + "\n"
        )
        this.loadConfiguration(NO_DEFAULT, "regions/" + name + ".yml")
    }

    /**
     * @see top.brmc.devlib.settings.YamlConfig.onLoad
     */
    protected override fun onLoad() {
        // Only load if not created via command
        if (this.border != null) {
            this.save()
            return
        }
        val map: SerializedMap = this.getMap("")
        try {
            this.border = VisualizedRegion.deserialize(map)
        } catch (ex: Throwable) {
            var cause: Throwable = ex
            while (cause.cause != null) cause = cause.cause!!
            if (cause is InvalidWorldException) Common.log("Skipping region with invalid world. Region data: " + map)
            else Common.error(cause, "Failed to load region from map: " + map)
        }
    }

    public override fun onSave() {
        val border = this.border
        if (border != null) for (entry in border.serialize().entrySet()) {
            val key = entry.getKey() ?: continue
            this.set(key, entry.getValue())
        }
    }

    /**
     * 返回 [Region.getPrimary]
     *
     * @return
     */
    fun getPrimary(): Location? {
        return if (this.border != null) this.border!!.getPrimary() else null
    }

    /**
     * 返回 [Region.getSecondary]
     *
     * @return
     */
    fun getSecondary(): Location? {
        return if (this.border != null) this.border!!.getSecondary() else null
    }

    /**
     * 返回 [Region.getCenter]
     *
     * @return
     */
    fun getCenter(): Location? {
        return if (this.border != null) this.border!!.getCenter() else null
    }

    /**
     * 返回 [Region.getBlocks]
     *
     * @return
     */
    fun getBlocks(): MutableList<Block> {
        return if (this.border != null) this.border!!.getBlocks() else Arrays.asList<Block>()
    }

    /**
     * 返回 [Region.isWithin]
     *
     * @param location
     * @return
     */
    fun isWithin(location: Location): Boolean {
        return if (this.border != null) this.border!!.isWithin(location) else false
    }

    /**
     * 将玩家传送到区域中心
     *
     * @param player
     */
    fun teleportToCenter(player: Player) {
        if (this.border != null && this.border!!.isWhole()) this.border!!.teleportToCenter(player)
    }

    /**
     * 为玩家可视化显示此区域
     *
     * @param player
     */
    fun visualize(player: Player) {
        this.visualize(player, null)
    }

    /**
     * 为玩家可视化显示此区域
     *
     * @param player
     * @param color
     */
    fun visualize(player: Player, color: Color?) {
        Valid.checkNotNull(this.border, "Cannot call visualize using a region with no border")
        if (!this.border!!.canSeeParticles(player)) {
            if (color != null) this.border!!.setDelayTicks(8)
            this.border!!.showParticles(player, color, 10 * 20)
        }
    }

    override fun equals(other: Any?): Boolean {
        return other is DiskRegion && (other as DiskRegion).border != null && this.getName()
            .equals((other as DiskRegion).getName())
    }

    override fun toString(): String {
        return "DiskRegion{name=" + getName() + ", primary=" + (getPrimary()?.let { Common.shortLocation(it) }
            ?: "Location(null)") + ", secondary=" + (getSecondary()?.let { Common.shortLocation(it) }
            ?: "Location(null)") + "}"
    }

    /**
     * 区域对象
     */
    fun getBorder(): VisualizedRegion? {
        return this.border
    }

    companion object {
        /**
         * 所有已加载的磁盘区域
         */
        private val loadedRegions: ConfigItems<DiskRegion> =
            ConfigItems.fromFolder("regions", DiskRegion::class.java)

        /**
         * 获取玩家所创建区域的方式。该区域通常保存在插件的 PlayerCache 中，
         * 而该类在库层面不可用。
         *
         * 示例：DiskRegion.setRegionGetter(player -> PlayerCache.from(player).getCreatedRegion());
         */
        private var regionGetter: Function<Player, VisualizedRegion>? = null
        /* ------------------------------------------------------------------------------- */ /* Static */ /* ------------------------------------------------------------------------------- */
        /**
         * 返回玩家当前正在创建的区域
         *
         * @param player
         * @return
         */
        @JvmStatic
        fun getCreatedRegion(player: Player): VisualizedRegion {
            val getter = regionGetter
                ?: throw FoException("Please call DiskRegion#setRegionGetter before getting the region for player!")
            val region: VisualizedRegion = getter.apply(player)
                ?: throw FoException(
                    "Wrong implementation! Player " + player.getName() + " has null region! Always return a non-empty region in DiskRegion#setRegionGetter"
                )
            return region
        }

        /**
         * @param name
         * @param region
         * @return
         * @see ConfigItems.loadOrCreateItem
         */
        @JvmStatic
        fun createRegion(name: String, region: VisualizedRegion): DiskRegion {
            if (name == null) {
                throw NullPointerException("name is marked non-null but is null")
            }
            if (region == null) {
                throw NullPointerException("region is marked non-null but is null")
            }
            return loadedRegions.loadOrCreateItem(
                name,
                { DiskRegion(name, region) })
        }

        /**
         * @see ConfigItems.loadItems
         */
        @JvmStatic
        fun loadRegions() {
            loadedRegions.loadItems()
        }

        /**
         * @param region
         * @see ConfigItems.removeItem
         */
        @JvmStatic
        fun removeRegion(region: DiskRegion) {
            loadedRegions.removeItem(region)
        }

        /**
         * @param name
         * @return
         * @see ConfigItems.isItemLoaded
         */
        @JvmStatic
        fun isRegionLoaded(name: String): Boolean {
            return loadedRegions.isItemLoaded(name)
        }

        /**
         * @param name
         * @return
         * @see ConfigItems.findItem
         */
        @JvmStatic
        fun findRegion(name: String): DiskRegion? {
            if (name == null) {
                throw NullPointerException("name is marked non-null but is null")
            }
            return loadedRegions.findItem(name)
        }

        /**
         * 返回实体所在的区域
         *
         * @param entity
         * @return
         */
        @JvmStatic
        fun findRegions(entity: Entity): MutableList<DiskRegion> {
            return findRegions(entity.getLocation())
        }

        /**
         * 返回给定位置所在的区域
         *
         * @param location
         * @return
         */
        @JvmStatic
        fun findRegions(location: Location): MutableList<DiskRegion> {
            val foundRegions: MutableList<DiskRegion> = ArrayList()
            for (region in getRegions()) {
                val border = region.border
                if (border != null && border.isWhole() && border.isWithin(location)) foundRegions.add(region)
            }
            return foundRegions
        }

        /**
         * 返回给定位置所在的区域
         *
         * @param location
         * @return
         */
        @JvmStatic
        fun findRegionNames(location: Location): MutableList<String> {
            val foundRegions: MutableList<String> = ArrayList()
            for (region in getRegions()) {
                val border = region.border
                if (border != null && border.isWhole() && border.isWithin(location)) {
                    val name = region.getName() ?: continue
                    foundRegions.add(name)
                }
            }
            return foundRegions
        }

        /**
         * @return
         * @see ConfigItems.getItems
         */
        @JvmStatic
        fun getRegions(): MutableCollection<DiskRegion> {
            return loadedRegions.getItems()
        }

        /**
         * @return
         * @see ConfigItems.getItemNames
         */
        @JvmStatic
        fun getRegionNames(): MutableSet<String> {
            return loadedRegions.getItemNames()
        }

        /**
         * 获取玩家所创建区域的方式。该区域通常保存在插件的 PlayerCache 中，
         * 而该类在库层面不可用。
         *
         * 示例：DiskRegion.setRegionGetter(player -> PlayerCache.from(player).getCreatedRegion());
         */
        @JvmStatic
        fun setRegionGetter(regionGetter: Function<Player, VisualizedRegion>?) {
            DiskRegion.regionGetter = regionGetter
        }
    }
}
