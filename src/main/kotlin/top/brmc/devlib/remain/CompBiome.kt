package top.brmc.devlib.remain

import java.util.ArrayList
import java.util.Collections
import java.util.HashMap
import org.bukkit.Chunk
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.block.Biome
import org.bukkit.block.Block
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException

/**
 * 跨版本兼容的生物群系类。
 */
enum class CompBiome(
    environment: World.Environment,
    newVersion: CompBiome?,
    vararg legacyNames: String
) {
    WINDSWEPT_HILLS("MOUNTAINS", "EXTREME_HILLS") {
        override fun getId(): Int {
            return 3
        }
    },
    SNOWY_PLAINS("SNOWY_TUNDRA", "ICE_FLATS", "ICE_PLAINS") {
        override fun getId(): Int {
            return 12
        }
    },
    SPARSE_JUNGLE("JUNGLE_EDGE", "JUNGLE_EDGE") {
        override fun getId(): Int {
            return 23
        }
    },
    STONY_SHORE("STONE_SHORE", "STONE_BEACH") {
        override fun getId(): Int {
            return 25
        }
    },
    CHERRY_GROVE, PALE_GARDEN, OLD_GROWTH_PINE_TAIGA(
        "GIANT_TREE_TAIGA",
        "REDWOOD_TAIGA",
        "MEGA_TAIGA"
    ),
    WINDSWEPT_FOREST(
        "WOODED_MOUNTAINS",
        "EXTREME_HILLS_WITH_TREES",
        "EXTREME_HILLS_PLUS"
    ),
    WOODED_BADLANDS(
        "WOODED_BADLANDS_PLATEAU",
        "MESA_ROCK",
        "MESA_PLATEAU_FOREST"
    ),
    WINDSWEPT_GRAVELLY_HILLS("GRAVELLY_MOUNTAINS", "MUTATED_EXTREME_HILLS", "EXTREME_HILLS_MOUNTAINS") {
        override fun getId(): Int {
            return -125
        }
    },
    OLD_GROWTH_BIRCH_FOREST(
        "TALL_BIRCH_FOREST",
        "MUTATED_BIRCH_FOREST",
        "BIRCH_FOREST_MOUNTAINS"
    ),
    OLD_GROWTH_SPRUCE_TAIGA("GIANT_SPRUCE_TAIGA", "MUTATED_REDWOOD_TAIGA", "MEGA_SPRUCE_TAIGA") {
        override fun getId(): Int {
            return -96
        }
    },
    WINDSWEPT_SAVANNA("SHATTERED_SAVANNA", "MUTATED_SAVANNA", "SAVANNA_MOUNTAINS") {
        override fun getId(): Int {
            return -93
        }
    },
    MEADOW, MANGROVE_SWAMP, DEEP_DARK, GROVE, SNOWY_SLOPES, FROZEN_PEAKS, JAGGED_PEAKS, STONY_PEAKS, CUSTOM, BADLANDS("MESA") {
        override fun getId(): Int {
            return 37
        }
    },
    BADLANDS_PLATEAU(WOODED_BADLANDS, "MESA_CLEAR_ROCK", "MESA_PLATEAU") {
        override fun getId(): Int {
            return 39
        }
    },
    BEACH("BEACHES") {
        override fun getId(): Int {
            return 16
        }
    },
    BIRCH_FOREST(OLD_GROWTH_BIRCH_FOREST, "BIRCH_FOREST") {
        override fun getId(): Int {
            return 27
        }
    },
    BIRCH_FOREST_HILLS(
        OLD_GROWTH_BIRCH_FOREST,
        "BIRCH_FOREST_HILLS",
        "BIRCH_FOREST_HILLS_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return 28
        }
    },
    COLD_OCEAN("COLD_OCEAN"), DARK_FOREST("ROOFED_FOREST") {
        override fun getId(): Int {
            return 29
        }
    },
    DARK_FOREST_HILLS("MUTATED_ROOFED_FOREST", "ROOFED_FOREST_MOUNTAINS") {
        override fun getId(): Int {
            return -99
        }
    },
    DEEP_COLD_OCEAN("COLD_DEEP_OCEAN"), DEEP_FROZEN_OCEAN("FROZEN_DEEP_OCEAN"), DEEP_LUKEWARM_OCEAN("LUKEWARM_DEEP_OCEAN"), DEEP_OCEAN(
        "DEEP_OCEAN"
    ) {
        override fun getId(): Int {
            return 24
        }
    },
    DEEP_WARM_OCEAN("WARM_DEEP_OCEAN"), DESERT("DESERT") {
        override fun getId(): Int {
            return 2
        }
    },
    DESERT_HILLS("DESERT_HILLS") {
        override fun getId(): Int {
            return 17
        }
    },
    DESERT_LAKES("MUTATED_DESERT", "DESERT_MOUNTAINS") {
        override fun getId(): Int {
            return -126
        }
    },
    END_BARRENS(World.Environment.THE_END, "SKY_ISLAND_BARREN"), END_HIGHLANDS(
        World.Environment.THE_END,
        "SKY_ISLAND_HIGH"
    ),
    END_MIDLANDS(World.Environment.THE_END, "SKY_ISLAND_MEDIUM"), ERODED_BADLANDS("MUTATED_MESA", "MESA_BRYCE") {
        override fun getId(): Int {
            return -91
        }
    },
    FLOWER_FOREST("MUTATED_FOREST") {
        override fun getId(): Int {
            return -124
        }
    },
    FOREST("FOREST") {
        override fun getId(): Int {
            return 4
        }
    },
    FROZEN_OCEAN("FROZEN_OCEAN") {
        override fun getId(): Int {
            return 10
        }
    },
    FROZEN_RIVER("FROZEN_RIVER") {
        override fun getId(): Int {
            return 11
        }
    },
    GIANT_SPRUCE_TAIGA(
        OLD_GROWTH_SPRUCE_TAIGA,
        "MUTATED_REDWOOD_TAIGA",
        "MEGA_SPRUCE_TAIGA"
    ),
    GIANT_SPRUCE_TAIGA_HILLS(
        OLD_GROWTH_SPRUCE_TAIGA,
        "MUTATED_REDWOOD_TAIGA_HILLS",
        "MEGA_SPRUCE_TAIGA_HILLS"
    ) {
        override fun getId(): Int {
            return -95
        }
    },
    GIANT_TREE_TAIGA(OLD_GROWTH_PINE_TAIGA, "REDWOOD_TAIGA", "MEGA_TAIGA") {
        override fun getId(): Int {
            return 32
        }
    },
    GIANT_TREE_TAIGA_HILLS(
        OLD_GROWTH_PINE_TAIGA,
        "REDWOOD_TAIGA_HILLS",
        "MEGA_TAIGA_HILLS"
    ) {
        override fun getId(): Int {
            return 33
        }
    },
    ICE_SPIKES("MUTATED_ICE_FLATS", "ICE_PLAINS_SPIKES") {
        override fun getId(): Int {
            return -116
        }
    },
    JUNGLE("JUNGLE") {
        override fun getId(): Int {
            return 21
        }
    },
    JUNGLE_HILLS("JUNGLE_HILLS") {
        override fun getId(): Int {
            return 22
        }
    },
    LUKEWARM_OCEAN("LUKEWARM_OCEAN"), MODIFIED_BADLANDS_PLATEAU(
        WOODED_BADLANDS,
        "MUTATED_MESA_CLEAR_ROCK",
        "MESA_PLATEAU"
    ) {
        override fun getId(): Int {
            return -89
        }
    },
    MODIFIED_GRAVELLY_MOUNTAINS(
        WINDSWEPT_GRAVELLY_HILLS,
        "MUTATED_EXTREME_HILLS_WITH_TREES",
        "EXTREME_HILLS_MOUNTAINS",
        "SMALL_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return -94
        }
    },
    MODIFIED_JUNGLE("MUTATED_JUNGLE", "JUNGLE_MOUNTAINS") {
        override fun getId(): Int {
            return -107
        }
    },
    MODIFIED_JUNGLE_EDGE(
        SPARSE_JUNGLE,
        "MUTATED_JUNGLE_EDGE",
        "JUNGLE_EDGE_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return -105
        }
    },
    MODIFIED_WOODED_BADLANDS_PLATEAU(
        WOODED_BADLANDS,
        "MUTATED_MESA_ROCK",
        "MESA_PLATEAU_FOREST_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return -90
        }
    },
    MOUNTAIN_EDGE(SPARSE_JUNGLE, "SMALLER_EXTREME_HILLS") {
        override fun getId(): Int {
            return 20
        }
    },
    MUSHROOM_FIELDS("MUSHROOM_ISLAND") {
        override fun getId(): Int {
            return 14
        }
    },
    MUSHROOM_FIELD_SHORE(STONY_SHORE, "MUSHROOM_ISLAND_SHORE", "MUSHROOM_SHORE") {
        override fun getId(): Int {
            return 15
        }
    },
    SOUL_SAND_VALLEY(World.Environment.NETHER), CRIMSON_FOREST(World.Environment.NETHER), WARPED_FOREST(World.Environment.NETHER), BASALT_DELTAS(
        World.Environment.NETHER
    ),
    NETHER_WASTES(World.Environment.NETHER, "NETHER", "HELL") {
        override fun getId(): Int {
            return 8
        }
    },
    OCEAN("OCEAN") {
        override fun getId(): Int {
            return 0
        }
    },
    PLAINS("PLAINS") {
        override fun getId(): Int {
            return 1
        }
    },
    RIVER("RIVER") {
        override fun getId(): Int {
            return 7
        }
    },
    SAVANNA("SAVANNA") {
        override fun getId(): Int {
            return 35
        }
    },
    SAVANNA_PLATEAU(WINDSWEPT_SAVANNA, "SAVANNA_ROCK", "SAVANNA_PLATEAU") {
        override fun getId(): Int {
            return 35
        }
    },
    SHATTERED_SAVANNA_PLATEAU(
        WINDSWEPT_SAVANNA,
        "MUTATED_SAVANNA_ROCK",
        "SAVANNA_PLATEAU_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return -92
        }
    },
    SMALL_END_ISLANDS(World.Environment.THE_END, "SKY_ISLAND_LOW"), SNOWY_BEACH("COLD_BEACH") {
        override fun getId(): Int {
            return 26
        }
    },
    SNOWY_MOUNTAINS(WINDSWEPT_HILLS, "ICE_MOUNTAINS") {
        override fun getId(): Int {
            return 13
        }
    },
    SNOWY_TAIGA("TAIGA_COLD", "COLD_TAIGA") {
        override fun getId(): Int {
            return 10
        }
    },
    TAIGA_COLD("TAIGA_COLD") {
        override fun getId(): Int {
            return 30
        }
    },
    SNOWY_TAIGA_HILLS("TAIGA_COLD_HILLS", "COLD_TAIGA_HILLS") {
        override fun getId(): Int {
            return 31
        }
    },
    SNOWY_TAIGA_MOUNTAINS(
        WINDSWEPT_FOREST,
        "MUTATED_TAIGA_COLD",
        "COLD_TAIGA_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return -98
        }
    },
    SUNFLOWER_PLAINS("MUTATED_PLAINS") {
        override fun getId(): Int {
            return -127
        }
    },
    SWAMP("SWAMPLAND") {
        override fun getId(): Int {
            return 6
        }
    },
    SWAMP_HILLS("MUTATED_SWAMPLAND", "SWAMPLAND_MOUNTAINS") {
        override fun getId(): Int {
            return -122
        }
    },
    TAIGA("TAIGA") {
        override fun getId(): Int {
            return 5
        }
    },
    TAIGA_HILLS("TAIGA_HILLS") {
        override fun getId(): Int {
            return 19
        }
    },
    TAIGA_MOUNTAINS(WINDSWEPT_FOREST, "MUTATED_TAIGA") {
        override fun getId(): Int {
            return -123
        }
    },

    @Deprecated("已在 1.18 中移除")
    TALL_BIRCH_FOREST(
        OLD_GROWTH_BIRCH_FOREST,
        "MUTATED_BIRCH_FOREST",
        "BIRCH_FOREST_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return -101
        }
    },

    @Deprecated("已在 1.18 中移除")
    TALL_BIRCH_HILLS(
        OLD_GROWTH_BIRCH_FOREST,
        "MUTATED_BIRCH_FOREST_HILLS",
        "MESA_PLATEAU_FOREST_MOUNTAINS"
    ) {
        override fun getId(): Int {
            return -100
        }
    },
    THE_END(World.Environment.THE_END, "SKY") {
        override fun getId(): Int {
            return 9
        }
    },
    THE_VOID("VOID") {
        override fun getId(): Int {
            return 127
        }
    },
    WARM_OCEAN("WARM_OCEAN"), WOODED_BADLANDS_PLATEAU("MESA_ROCK", "MESA_PLATEAU_FOREST") {
        override fun getId(): Int {
            return 38
        }
    },
    WOODED_HILLS("FOREST_HILLS") {
        override fun getId(): Int {
            return 18
        }
    },
    WOODED_MOUNTAINS("EXTREME_HILLS_WITH_TREES", "EXTREME_HILLS_PLUS") {
        override fun getId(): Int {
            return 34
        }
    },
    BAMBOO_JUNGLE, BAMBOO_JUNGLE_HILLS, DRIPSTONE_CAVES, LUSH_CAVES;

    private val biome: Biome?
    private val environment: World.Environment

    constructor(environment: World.Environment, vararg legacyNames: String) : this(
        environment,
        null,
        *legacyNames
    ) {
        if (environment == null) {
            throw NullPointerException("environment is marked non-null but is null")
        }
        if (legacyNames == null) {
            throw NullPointerException("legacyNames is marked non-null but is null")
        }
    }

    constructor(vararg legacyNames: String) : this(World.Environment.NORMAL, *legacyNames) {
        if (legacyNames == null) {
            throw NullPointerException("legacyNames is marked non-null but is null")
        }
    }

    constructor(
        newBiome: CompBiome,
        vararg legacyNames: String
    ) : this(World.Environment.NORMAL, newBiome, *legacyNames) {
        if (legacyNames == null) {
            throw NullPointerException("legacyNames is marked non-null but is null")
        }
    }

    init {
        if (environment == null) {
            throw NullPointerException("environment is marked non-null but is null")
        }
        if (legacyNames == null) {
            throw NullPointerException("legacyNames is marked non-null but is null")
        }
        this.environment = environment
        BiomeData.BY_NAME.put(this.name, this)
        for (legacy in legacyNames) BiomeData.BY_NAME.put(legacy, this)
        var biome: Biome? = ReflectionUtil.lookupEnumSilent(Biome::class.java, this.name)
        if (biome == null) {
            // Try the biome from upstream
            if (newVersion != null) biome = newVersion.biome
            if (biome == null) for (legacy in legacyNames) {
                biome = ReflectionUtil.lookupEnumSilent(Biome::class.java, legacy)
                if (biome != null) break
            }
        }
        if (biome != null && this.getId() != -1) BiomeData.BY_ID.put(this.getId(), this)
        this.biome = biome
    }

    /**
     * 若该生物群系在此 MC 版本中可用则返回 true。
     *
     * @return
     */
    fun isAvailable(): Boolean {
        return this.biome != null
    }

    /**
     * 返回此生物群系的 Bukkit 名称
     *
     * @return
     */
    fun getBukkitName(): String {
        val biome: Biome = this.biome
            ?: throw FoException("Biome " + this.name + " is not available in this server version")
        return ReflectionUtil.getEnumName(biome)
    }

    /**
     * 返回生物群系 ID，不可用则为 -1
     *
     * @return
     */
    open fun getId(): Int {
        return -1
    }

    /**
     * 设置整个区块的生物群系。区块未加载时会创建它。
     * 注意不会发送客户端更新数据包。
     *
     * @param chunk
     */
    fun setBiome(chunk: Chunk) {
        if (chunk == null) {
            throw NullPointerException("chunk is marked non-null but is null")
        }
        val biome: Biome = this.biome
            ?: throw FoException("Biome " + this.name + " is not available in this server version")
        if (!chunk.isLoaded()) check(chunk.load(true)) { "Error loading chunk at " + chunk.getX() + ", " + chunk.getZ() }
        val heightMax: Int =
            if (HAS_HORIZONTAL_SUPPORT) chunk.getWorld()
                .getMaxHeight() else 1
        val heightMin: Int =
            if (HAS_NEGATIVE) chunk.getWorld().getMinHeight() else 0
        for (x in 0..15) {
            var y: Int = heightMin
            while (y < heightMax) {
                for (z in 0..15) {
                    val block: Block = chunk.getBlock(x, y, z)
                    // Save performance by only changing different biomes
                    if (Remain.getBiome(block) !== biome) block.setBiome(biome)
                }
                y += 4
            }
        }
    }

    /**
     * 修改所选区域内的生物群系。
     * 未加载的区块会被忽略。
     * 注意这不会向附近的客户端发送任何更新数据包。
     *
     * @param start 起始位置。
     * @param end   结束位置。
     * @since 1.0.0
     */
    fun setBiome(start: Location, end: Location) {
        if (start == null) {
            throw NullPointerException("start is marked non-null but is null")
        }
        if (end == null) {
            throw NullPointerException("end is marked non-null but is null")
        }
        val biome: Biome = this.biome
            ?: throw FoException("Biome " + this.name + " is not available in this server version")
        Valid.checkBoolean(
            start.getWorld().equals(end.getWorld()),
            "Locations must be in the same world, got " + start.getWorld().getName() + " and " + end.getWorld()
                .getName()
        )
        val world: World = start.getWorld()
        val heightMax: Int =
            if (HAS_HORIZONTAL_SUPPORT) world.getMaxHeight() else 1
        val heightMin: Int =
            if (HAS_NEGATIVE) world.getMinHeight() else 0
        for (x in start.getBlockX()..<end.getBlockX()) {
            var y: Int = heightMin
            while (y < heightMax) {
                for (z in start.getBlockZ()..<end.getBlockZ()) {
                    val block: Block = Location(world, x.toDouble(), y.toDouble(), z.toDouble()).getBlock()
                    // Save performance by only changing different biomes
                    if (Remain.getBiome(block) !== biome) block.setBiome(biome)
                }
                y += 4
            }
        }
    }

    fun getBiome(): Biome? {
        return this.biome
    }

    fun getEnvironment(): World.Environment {
        return this.environment
    }

    companion object {
        private val HAS_HORIZONTAL_SUPPORT: Boolean = MinecraftVersion.atLeast(V.v1_16)
        private val HAS_NEGATIVE: Boolean = MinecraftVersion.atLeast(V.v1_17)

        /**
         * 返回所有可用的生物群系
         *
         * @return
         */
        @JvmStatic
        fun getAvailable(): MutableList<CompBiome> {
            val availableBiomes: MutableList<CompBiome> = ArrayList()
            for (biome in entries) if (biome.isAvailable()) availableBiomes.add(biome)
            Collections.sort(availableBiomes, { first, second -> first.name.compareTo(second.name) })
            return Collections.unmodifiableList(availableBiomes)
        }

        /**
         * 根据给定名称返回生物群系
         *
         * @param biome
         * @return
         */
        @JvmStatic
        fun fromName(biome: String): CompBiome? {
            if (biome == null) {
                throw NullPointerException("biome is marked non-null but is null")
            }
            return BiomeData.BY_NAME.get(biome.uppercase())
        }

        /**
         * 根据给定 id 返回生物群系
         *
         * @param id
         * @return
         */
        @JvmStatic
        fun fromId(id: Int): CompBiome? {
            return BiomeData.BY_ID.get(id)
        }

        /**
         * 根据给定的 Bukkit 生物群系返回生物群系
         *
         * @param biome
         * @return
         */
        @JvmStatic
        fun fromBukkit(biome: Biome): CompBiome? {
            if (biome == null) {
                throw NullPointerException("biome is marked non-null but is null")
            }
            return BiomeData.BY_NAME.get(biome.name())
        }

        /**
         * 根据给定方块返回生物群系
         *
         * @param block
         * @return
         */
        @JvmStatic
        fun fromBlock(block: Block): CompBiome? {
            if (block == null) {
                throw NullPointerException("block is marked non-null but is null")
            }
            return fromName(ReflectionUtil.getEnumName(Remain.getBiome(block)))
        }
    }
}

internal object BiomeData {
    @JvmField
    val BY_NAME: MutableMap<String, CompBiome> = HashMap()
    @JvmField
    val BY_ID: MutableMap<Int, CompBiome> = HashMap()
}
