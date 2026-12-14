package top.brmc.devlib.remain

import java.lang.reflect.Method
import java.util.Comparator
import java.util.HashMap
import java.util.NoSuchElementException
import java.util.TreeSet
import org.bukkit.Bukkit
import org.bukkit.entity.EntityType
import top.brmc.devlib.CommonCore
import top.brmc.devlib.Valid

/**
 * 存储兼容的实体类型名称，以缓解新版 Minecraft 中的枚举变化。
 */
object CompEntityType {
    /**
     * 按名称对实体类型排序的比较器
     */
    private val COMPARATOR: Comparator<EntityType> = Comparator.comparing(EntityType::name)

    /**
     * 此服务器版本上所有可用实体类型的集合。
     */
    private val AVAILABLE: MutableSet<EntityType> = TreeSet(COMPARATOR)

    /**
     * 按刷怪蛋材质索引的实体类型映射。
     */
    private val SPAWN_EGG_TO_ENTITY: MutableMap<CompMaterial, EntityType> = HashMap()

    /**
     * 按刷怪蛋材质索引的实体类型映射。
     */
    private val ENTITY_TO_SPAWN_EGG: MutableMap<EntityType, CompMaterial> = HashMap()

    /**
     * 按名称索引的实体类型映射。
     */
    private val BY_NAME: MutableMap<String, EntityType> = HashMap()

    /**
     * 按 id 索引的实体类型映射。注意许多新实体的 id 为 -1，
     * 无法被存储。
     */
    private val BY_ID: MutableMap<Int, EntityType> = HashMap()
    private val ID_TO_ENTITY: MutableMap<EntityType, Int> = HashMap()

    // ------------------------------------------------------------------------------------------------------------
    // Bukkit fields, can be null
    // ------------------------------------------------------------------------------------------------------------
    @JvmField
    val DROPPED_ITEM: EntityType? = find(1, null, "ITEM", "DROPPED_ITEM")
    @JvmField
    val EXPERIENCE_ORB: EntityType? = find(2, null, "EXPERIENCE_ORB")
    @JvmField
    val AREA_EFFECT_CLOUD: EntityType? = find(3, null, "AREA_EFFECT_CLOUD")
    @JvmField
    val ELDER_GUARDIAN: EntityType? = find(4, CompMaterial.ELDER_GUARDIAN_SPAWN_EGG, "ELDER_GUARDIAN")
    @JvmField
    val WITHER_SKELETON: EntityType? = find(5, CompMaterial.WITHER_SKELETON_SPAWN_EGG, "WITHER_SKELETON")
    @JvmField
    val STRAY: EntityType? = find(6, CompMaterial.STRAY_SPAWN_EGG, "STRAY")
    @JvmField
    val EGG: EntityType? = find(7, null, "EGG")
    @JvmField
    val LEASH_KNOT: EntityType? = find(8, null, "LEASH_KNOT", "LEASH_HITCH")
    @JvmField
    val PAINTING: EntityType? = find(9, null, "PAINTING")
    @JvmField
    val ARROW: EntityType? = find(10, null, "ARROW")
    @JvmField
    val SNOWBALL: EntityType? = find(11, null, "SNOWBALL")
    @JvmField
    val FIREBALL: EntityType? = find(12, null, "FIREBALL")
    @JvmField
    val SMALL_FIREBALL: EntityType? = find(13, null, "SMALL_FIREBALL")
    @JvmField
    val ENDER_PEARL: EntityType? = find(14, null, "ENDER_PEARL")
    @JvmField
    val EYE_OF_ENDER: EntityType? = find(15, null, "EYE_OF_ENDER", "ENDER_SIGNAL")
    @JvmField
    val POTION: EntityType? = find(16, null, "POTION", "SPLASH_POTION")
    @JvmField
    val EXPERIENCE_BOTTLE: EntityType? =
        find(17, null, "EXPERIENCE_BOTTLE", "THROWN_EXP_BOTTLE")
    @JvmField
    val ITEM_FRAME: EntityType? = find(18, null, "ITEM_FRAME")
    @JvmField
    val WITHER_SKULL: EntityType? = find(19, null, "WITHER_SKULL")
    @JvmField
    val TNT: EntityType? = find(20, null, "TNT", "PRIMED_TNT")
    @JvmField
    val FALLING_BLOCK: EntityType? = find(21, null, "FALLING_BLOCK")
    @JvmField
    val FIREWORK_ROCKET: EntityType? =
        find(22, null, "FIREWORK_ROCKET", "FIREWORK")
    @JvmField
    val HUSK: EntityType? = find(23, CompMaterial.HUSK_SPAWN_EGG, "HUSK")
    @JvmField
    val SPECTRAL_ARROW: EntityType? = find(24, null, "SPECTRAL_ARROW")
    @JvmField
    val SHULKER_BULLET: EntityType? = find(25, null, "SHULKER_BULLET")
    @JvmField
    val DRAGON_FIREBALL: EntityType? = find(26, null, "DRAGON_FIREBALL")
    @JvmField
    val ZOMBIE_VILLAGER: EntityType? = find(27, CompMaterial.ZOMBIE_VILLAGER_SPAWN_EGG, "ZOMBIE_VILLAGER")
    @JvmField
    val SKELETON_HORSE: EntityType? = find(28, CompMaterial.SKELETON_HORSE_SPAWN_EGG, "SKELETON_HORSE")
    @JvmField
    val ZOMBIE_HORSE: EntityType? = find(29, CompMaterial.ZOMBIE_HORSE_SPAWN_EGG, "ZOMBIE_HORSE")
    @JvmField
    val ARMOR_STAND: EntityType? = find(30, null, "ARMOR_STAND")
    @JvmField
    val DONKEY: EntityType? = find(31, CompMaterial.DONKEY_SPAWN_EGG, "DONKEY")
    @JvmField
    val MULE: EntityType? = find(32, CompMaterial.MULE_SPAWN_EGG, "MULE")
    @JvmField
    val EVOKER_FANGS: EntityType? = find(33, null, "EVOKER_FANGS")
    @JvmField
    val EVOKER: EntityType? = find(34, CompMaterial.EVOKER_SPAWN_EGG, "EVOKER")
    @JvmField
    val VEX: EntityType? = find(35, CompMaterial.VEX_SPAWN_EGG, "VEX")
    @JvmField
    val VINDICATOR: EntityType? = find(36, CompMaterial.VINDICATOR_SPAWN_EGG, "VINDICATOR")
    @JvmField
    val ILLUSIONER: EntityType? = find(37, null, "ILLUSIONER")
    @JvmField
    val COMMAND_BLOCK_MINECART: EntityType? =
        find(40, null, "COMMAND_BLOCK_MINECART", "MINECART_COMMAND")
    @JvmField
    val MINECART: EntityType? = find(42, null, "MINECART")
    @JvmField
    val CHEST_MINECART: EntityType? =
        find(43, null, "CHEST_MINECART", "MINECART_CHEST")
    @JvmField
    val FURNACE_MINECART: EntityType? =
        find(44, null, "FURNACE_MINECART", "MINECART_FURNACE")
    @JvmField
    val TNT_MINECART: EntityType? = find(45, null, "TNT_MINECART", "MINECART_TNT")
    @JvmField
    val HOPPER_MINECART: EntityType? =
        find(46, null, "HOPPER_MINECART", "MINECART_HOPPER")
    @JvmField
    val SPAWNER_MINECART: EntityType? =
        find(47, null, "SPAWNER_MINECART", "MINECART_MOB_SPAWNER")
    @JvmField
    val CREEPER: EntityType? = find(50, CompMaterial.CREEPER_SPAWN_EGG, "CREEPER")
    @JvmField
    val SKELETON: EntityType? = find(51, CompMaterial.SKELETON_SPAWN_EGG, "SKELETON")
    @JvmField
    val SPIDER: EntityType? = find(52, CompMaterial.SPIDER_SPAWN_EGG, "SPIDER")
    @JvmField
    val GIANT: EntityType? = find(53, null, "GIANT")
    @JvmField
    val ZOMBIE: EntityType? = find(54, CompMaterial.ZOMBIE_SPAWN_EGG, "ZOMBIE")
    @JvmField
    val SLIME: EntityType? = find(55, CompMaterial.SLIME_SPAWN_EGG, "SLIME")
    @JvmField
    val GHAST: EntityType? = find(56, CompMaterial.GHAST_SPAWN_EGG, "GHAST")
    @JvmField
    val ZOMBIFIED_PIGLIN: EntityType? = find(
        57,
        CompMaterial.ZOMBIFIED_PIGLIN_SPAWN_EGG,
        "ZOMBIFIED_PIGLIN",
        "PIG_ZOMBIE"
    )
    @JvmField
    val ENDERMAN: EntityType? = find(58, CompMaterial.ENDERMAN_SPAWN_EGG, "ENDERMAN")
    @JvmField
    val CAVE_SPIDER: EntityType? = find(59, CompMaterial.CAVE_SPIDER_SPAWN_EGG, "CAVE_SPIDER")
    @JvmField
    val SILVERFISH: EntityType? = find(60, CompMaterial.SILVERFISH_SPAWN_EGG, "SILVERFISH")
    @JvmField
    val BLAZE: EntityType? = find(61, CompMaterial.BLAZE_SPAWN_EGG, "BLAZE")
    @JvmField
    val MAGMA_CUBE: EntityType? = find(62, CompMaterial.MAGMA_CUBE_SPAWN_EGG, "MAGMA_CUBE")
    @JvmField
    val ENDER_DRAGON: EntityType? = find(63, CompMaterial.ENDER_DRAGON_SPAWN_EGG, "ENDER_DRAGON")
    @JvmField
    val WITHER: EntityType? = find(64, CompMaterial.WITHER_SPAWN_EGG, "WITHER")
    @JvmField
    val BAT: EntityType? = find(65, CompMaterial.BAT_SPAWN_EGG, "BAT")
    @JvmField
    val WITCH: EntityType? = find(66, CompMaterial.WITCH_SPAWN_EGG, "WITCH")
    @JvmField
    val ENDERMITE: EntityType? = find(67, CompMaterial.ENDERMITE_SPAWN_EGG, "ENDERMITE")
    @JvmField
    val GUARDIAN: EntityType? = find(68, CompMaterial.GUARDIAN_SPAWN_EGG, "GUARDIAN")
    @JvmField
    val SHULKER: EntityType? = find(69, CompMaterial.SHULKER_SPAWN_EGG, "SHULKER")
    @JvmField
    val PIG: EntityType? = find(90, CompMaterial.PIG_SPAWN_EGG, "PIG")
    @JvmField
    val SHEEP: EntityType? = find(91, CompMaterial.SHEEP_SPAWN_EGG, "SHEEP")
    @JvmField
    val COW: EntityType? = find(92, CompMaterial.COW_SPAWN_EGG, "COW")
    @JvmField
    val CHICKEN: EntityType? = find(93, CompMaterial.CHICKEN_SPAWN_EGG, "CHICKEN")
    @JvmField
    val SQUID: EntityType? = find(94, CompMaterial.SQUID_SPAWN_EGG, "SQUID")
    @JvmField
    val WOLF: EntityType? = find(95, CompMaterial.WOLF_SPAWN_EGG, "WOLF")
    @JvmField
    val MOOSHROOM: EntityType? =
        find(96, CompMaterial.MOOSHROOM_SPAWN_EGG, "MOOSHROOM", "MUSHROOM_COW")
    @JvmField
    val SNOW_GOLEM: EntityType? =
        find(97, CompMaterial.SNOW_GOLEM_SPAWN_EGG, "SNOW_GOLEM", "SNOWMAN")
    @JvmField
    val OCELOT: EntityType? = find(98, CompMaterial.OCELOT_SPAWN_EGG, "OCELOT")
    @JvmField
    val IRON_GOLEM: EntityType? = find(99, CompMaterial.IRON_GOLEM_SPAWN_EGG, "IRON_GOLEM")
    @JvmField
    val HORSE: EntityType? = find(100, CompMaterial.HORSE_SPAWN_EGG, "HORSE")
    @JvmField
    val RABBIT: EntityType? = find(101, CompMaterial.RABBIT_SPAWN_EGG, "RABBIT")
    @JvmField
    val POLAR_BEAR: EntityType? = find(102, CompMaterial.POLAR_BEAR_SPAWN_EGG, "POLAR_BEAR")
    @JvmField
    val LLAMA: EntityType? = find(103, CompMaterial.LLAMA_SPAWN_EGG, "LLAMA")
    @JvmField
    val LLAMA_SPIT: EntityType? = find(104, null, "LLAMA_SPIT")
    @JvmField
    val PARROT: EntityType? = find(105, CompMaterial.PARROT_SPAWN_EGG, "PARROT")
    @JvmField
    val VILLAGER: EntityType? = find(120, CompMaterial.VILLAGER_SPAWN_EGG, "VILLAGER")
    @JvmField
    val END_CRYSTAL: EntityType? = find(200, null, "END_CRYSTAL", "ENDER_CRYSTAL")
    @JvmField
    val TURTLE: EntityType? = find(-1, CompMaterial.TURTLE_SPAWN_EGG, "TURTLE")
    @JvmField
    val PHANTOM: EntityType? = find(-1, CompMaterial.PHANTOM_SPAWN_EGG, "PHANTOM")
    @JvmField
    val TRIDENT: EntityType? = find(-1, null, "TRIDENT")
    @JvmField
    val COD: EntityType? = find(-1, CompMaterial.COD_SPAWN_EGG, "COD")
    @JvmField
    val SALMON: EntityType? = find(-1, CompMaterial.SALMON_SPAWN_EGG, "SALMON")
    @JvmField
    val PUFFERFISH: EntityType? = find(-1, CompMaterial.PUFFERFISH_SPAWN_EGG, "PUFFERFISH")
    @JvmField
    val TROPICAL_FISH: EntityType? = find(-1, CompMaterial.TROPICAL_FISH_SPAWN_EGG, "TROPICAL_FISH")
    @JvmField
    val DROWNED: EntityType? = find(-1, CompMaterial.DROWNED_SPAWN_EGG, "DROWNED")
    @JvmField
    val DOLPHIN: EntityType? = find(-1, CompMaterial.DOLPHIN_SPAWN_EGG, "DOLPHIN")
    @JvmField
    val CAT: EntityType? = find(-1, CompMaterial.CAT_SPAWN_EGG, "CAT")
    @JvmField
    val PANDA: EntityType? = find(-1, CompMaterial.PANDA_SPAWN_EGG, "PANDA")
    @JvmField
    val PILLAGER: EntityType? = find(-1, CompMaterial.PILLAGER_SPAWN_EGG, "PILLAGER")
    @JvmField
    val RAVAGER: EntityType? = find(-1, CompMaterial.RAVAGER_SPAWN_EGG, "RAVAGER")
    @JvmField
    val TRADER_LLAMA: EntityType? = find(-1, CompMaterial.TRADER_LLAMA_SPAWN_EGG, "TRADER_LLAMA")
    @JvmField
    val WANDERING_TRADER: EntityType? = find(-1, CompMaterial.WANDERING_TRADER_SPAWN_EGG, "WANDERING_TRADER")
    @JvmField
    val FOX: EntityType? = find(-1, CompMaterial.FOX_SPAWN_EGG, "FOX")
    @JvmField
    val BEE: EntityType? = find(-1, CompMaterial.BEE_SPAWN_EGG, "BEE")
    @JvmField
    val HOGLIN: EntityType? = find(-1, CompMaterial.HOGLIN_SPAWN_EGG, "HOGLIN")
    @JvmField
    val PIGLIN: EntityType? = find(-1, CompMaterial.PIGLIN_SPAWN_EGG, "PIGLIN")
    @JvmField
    val STRIDER: EntityType? = find(-1, CompMaterial.STRIDER_SPAWN_EGG, "STRIDER")
    @JvmField
    val ZOGLIN: EntityType? = find(-1, CompMaterial.ZOGLIN_SPAWN_EGG, "ZOGLIN")
    @JvmField
    val PIGLIN_BRUTE: EntityType? = find(-1, CompMaterial.PIGLIN_BRUTE_SPAWN_EGG, "PIGLIN_BRUTE")
    @JvmField
    val AXOLOTL: EntityType? = find(-1, CompMaterial.AXOLOTL_SPAWN_EGG, "AXOLOTL")
    @JvmField
    val GLOW_ITEM_FRAME: EntityType? = find(-1, null, "GLOW_ITEM_FRAME")
    @JvmField
    val GLOW_SQUID: EntityType? = find(-1, CompMaterial.GLOW_SQUID_SPAWN_EGG, "GLOW_SQUID")
    @JvmField
    val GOAT: EntityType? = find(-1, CompMaterial.GOAT_SPAWN_EGG, "GOAT")
    @JvmField
    val MARKER: EntityType? = find(-1, null, "MARKER")
    @JvmField
    val ALLAY: EntityType? = find(-1, CompMaterial.ALLAY_SPAWN_EGG, "ALLAY")
    @JvmField
    val FROG: EntityType? = find(-1, CompMaterial.FROG_SPAWN_EGG, "FROG")
    @JvmField
    val TADPOLE: EntityType? = find(-1, CompMaterial.TADPOLE_SPAWN_EGG, "TADPOLE")
    @JvmField
    val WARDEN: EntityType? = find(-1, CompMaterial.WARDEN_SPAWN_EGG, "WARDEN")
    @JvmField
    val CAMEL: EntityType? = find(-1, CompMaterial.CAMEL_SPAWN_EGG, "CAMEL")
    @JvmField
    val BLOCK_DISPLAY: EntityType? = find(-1, null, "BLOCK_DISPLAY")
    @JvmField
    val INTERACTION: EntityType? = find(-1, null, "INTERACTION")
    @JvmField
    val ITEM_DISPLAY: EntityType? = find(-1, null, "ITEM_DISPLAY")
    @JvmField
    val SNIFFER: EntityType? = find(-1, CompMaterial.SNIFFER_SPAWN_EGG, "SNIFFER")
    @JvmField
    val TEXT_DISPLAY: EntityType? = find(-1, null, "TEXT_DISPLAY")
    @JvmField
    val BREEZE: EntityType? = find(-1, CompMaterial.BREEZE_SPAWN_EGG, "BREEZE")
    @JvmField
    val WIND_CHARGE: EntityType? = find(-1, null, "WIND_CHARGE")
    @JvmField
    val BREEZE_WIND_CHARGE: EntityType? = find(-1, null, "BREEZE_WIND_CHARGE")
    @JvmField
    val ARMADILLO: EntityType? = find(-1, CompMaterial.ARMADILLO_SPAWN_EGG, "ARMADILLO")
    @JvmField
    val BOGGED: EntityType? = find(-1, CompMaterial.BOGGED_SPAWN_EGG, "BOGGED")
    @JvmField
    val OMINOUS_ITEM_SPAWNER: EntityType? = find(-1, null, "OMINOUS_ITEM_SPAWNER")
    @JvmField
    val ACACIA_BOAT: EntityType? = find(-1, null, "ACACIA_BOAT")
    @JvmField
    val ACACIA_CHEST_BOAT: EntityType? = find(-1, null, "ACACIA_CHEST_BOAT")
    @JvmField
    val BAMBOO_RAFT: EntityType? = find(-1, null, "BAMBOO_RAFT")
    @JvmField
    val BAMBOO_CHEST_RAFT: EntityType? = find(-1, null, "BAMBOO_CHEST_RAFT")
    @JvmField
    val BIRCH_BOAT: EntityType? = find(-1, null, "BIRCH_BOAT")
    @JvmField
    val BIRCH_CHEST_BOAT: EntityType? = find(-1, null, "BIRCH_CHEST_BOAT")
    @JvmField
    val CHERRY_BOAT: EntityType? = find(-1, null, "CHERRY_BOAT")
    @JvmField
    val CHERRY_CHEST_BOAT: EntityType? = find(-1, null, "CHERRY_CHEST_BOAT")
    @JvmField
    val DARK_OAK_BOAT: EntityType? = find(-1, null, "DARK_OAK_BOAT")
    @JvmField
    val DARK_OAK_CHEST_BOAT: EntityType? = find(-1, null, "DARK_OAK_CHEST_BOAT")
    @JvmField
    val JUNGLE_BOAT: EntityType? = find(-1, null, "JUNGLE_BOAT")
    @JvmField
    val JUNGLE_CHEST_BOAT: EntityType? = find(-1, null, "JUNGLE_CHEST_BOAT")
    @JvmField
    val MANGROVE_BOAT: EntityType? = find(-1, null, "MANGROVE_BOAT")
    @JvmField
    val MANGROVE_CHEST_BOAT: EntityType? = find(-1, null, "MANGROVE_CHEST_BOAT")
    @JvmField
    val OAK_BOAT: EntityType? = find(41, null, "OAK_BOAT", "BOAT")
    @JvmField
    val OAK_CHEST_BOAT: EntityType? = find(-1, null, "OAK_CHEST_BOAT")
    @JvmField
    val PALE_OAK_BOAT: EntityType? = find(-1, null, "PALE_OAK_BOAT")
    @JvmField
    val PALE_OAK_CHEST_BOAT: EntityType? = find(-1, null, "PALE_OAK_CHEST_BOAT")
    @JvmField
    val SPRUCE_BOAT: EntityType? = find(-1, null, "SPRUCE_BOAT")
    @JvmField
    val SPRUCE_CHEST_BOAT: EntityType? = find(-1, null, "SPRUCE_CHEST_BOAT")
    @JvmField
    val CREAKING: EntityType? = find(-1, CompMaterial.CREAKING_SPAWN_EGG, "CREAKING")
    @JvmField
    val CREAKING_TRANSIENT: EntityType? = find(-1, null, "CREAKING_TRANSIENT")
    @JvmField
    val FISHING_BOBBER: EntityType? =
        find(-1, null, "FISHING_BOBBER", "FISHING_HOOK")
    @JvmField
    val LIGHTNING_BOLT: EntityType? =
        find(-1, null, "LIGHTNING_BOLT", "LIGHTNING")

    // Up to Minecraft 1.21.11
    @JvmField
    val CAMEL_HUSK: EntityType? = find(-1, CompMaterial.CAMEL_HUSK_SPAWN_EGG, "CAMEL_HUSK")
    @JvmField
    val COPPER_GOLEM: EntityType? = find(-1, CompMaterial.COPPER_GOLEM_SPAWN_EGG, "COPPER_GOLEM")
    @JvmField
    val HAPPY_GHAST: EntityType? = find(-1, CompMaterial.HAPPY_GHAST_SPAWN_EGG, "HAPPY_GHAST")
    @JvmField
    val LINGERING_POTION: EntityType? = find(-1, null, "LINGERING_POTION")
    @JvmField
    val MANNEQUIN: EntityType? = find(-1, null, "MANNEQUIN")
    @JvmField
    val NAUTILUS: EntityType? = find(-1, CompMaterial.NAUTILUS_SPAWN_EGG, "NAUTILUS")
    @JvmField
    val PARCHED: EntityType? = find(-1, CompMaterial.PARCHED_SPAWN_EGG, "PARCHED")
    @JvmField
    val ZOMBIE_NAUTILUS: EntityType? = find(-1, CompMaterial.ZOMBIE_NAUTILUS_SPAWN_EGG, "ZOMBIE_NAUTILUS")

    @Deprecated("已移除")
    @JvmField
    val WEATHER: EntityType? = find(-1, null, "WEATHER")
    @JvmField
    val PLAYER: EntityType? = find(-1, null, "PLAYER")

    @Deprecated("已移除")
    @JvmField
    val COMPLEX_PART: EntityType? = find(-1, null, "COMPLEX_PART")

    @Deprecated("已损坏")
    @JvmField
    val UNKNOWN: EntityType? = find(-1, null, "UNKNOWN")

    /*
	 * Find the entity type by the given id and bukkit field names.
	 */
    private fun find(
        id: Int,
        spawnEggMaterial: CompMaterial?,
        vararg bukkitFieldNames: String
    ): EntityType? {
        if (bukkitFieldNames == null) {
            throw NullPointerException("bukkitFieldNames is marked non-null but is null")
        }
        var type: EntityType? = null
        var enabledByFeature: Boolean = false
        val isEnabled: Method? = Remain.getIsEnabledFeatureWorldMethod()
        for (bukkitFieldName in bukkitFieldNames) {
            try {
                type = EntityType.valueOf(bukkitFieldName)
            } catch (ex: IllegalArgumentException) {
                continue
            }
            if (isEnabled == null) enabledByFeature = true
            else try {
                for (other in Bukkit.getWorlds()) if ((isEnabled.invoke(other, type) as Boolean)) {
                    enabledByFeature = true
                    break
                }
            } catch (err: IllegalArgumentException) {
                enabledByFeature = true
            } catch (err: NoSuchMethodError) {
                enabledByFeature = true
            } catch (ex: ReflectiveOperationException) {
                var cause: Throwable? = ex
                while (true) {
                    val parent: Throwable = cause?.cause ?: break
                    cause = parent
                }
                if (cause is IllegalArgumentException || cause is NoSuchMethodError || cause is NoSuchElementException) {
                } else  // ignore
                    CommonCore.throwError(
                        ex,
                        "Failed to check if " + type + " has required data pack"
                    ) // print error in case of a future breakage we can spot

                enabledByFeature = true
            }
        }
        if (type != null && enabledByFeature) {
            // Add all name aliases
            for (bukkitFieldName in bukkitFieldNames) {
                Valid.checkBoolean(
                    !BY_NAME.containsKey(bukkitFieldName),
                    "Duplicate entity type name: " + bukkitFieldName
                )
                BY_NAME.put(bukkitFieldName, type)
            }
            val typeName: String? = type.getName()
            if (typeName != null) BY_NAME.put(
                typeName.uppercase(),
                type
            )
            // Cache available types
            AVAILABLE.add(type)
            // Cache by ID
            if (id != -1) {
                Valid.checkBoolean(
                    !BY_ID.containsKey(id),
                    "Duplicate entity type id: " + id
                )
                BY_ID.put(id, type)
                ID_TO_ENTITY.put(type, id)
            }
            // Cache by spawn egg
            if (spawnEggMaterial != null && spawnEggMaterial.getMaterial() != null) {
                Valid.checkBoolean(
                    !SPAWN_EGG_TO_ENTITY.containsKey(
                        spawnEggMaterial
                    ), "Duplicate spawn egg material: " + spawnEggMaterial
                )
                // CompMaterial is never null, but legacy versions do not hold all spawn eggs
                if (CompMaterial.isMonsterEgg(spawnEggMaterial.getMaterial())) {
                    SPAWN_EGG_TO_ENTITY.put(spawnEggMaterial, type)
                    ENTITY_TO_SPAWN_EGG.put(type, spawnEggMaterial)
                }
            }
        }
        return type
    }

    /**
     * 返回此服务器版本上所有可用的实体类型，
     * 包括无法生成的类型。
     *
     * @return
     */
    @JvmStatic
    fun getAvailable(): MutableSet<EntityType> {
        return AVAILABLE
    }

    /**
     * 返回所有可用的实体类型，即有生命的、
     * 可通过 Bukkit.getWorld().spawnEntity() 生成的类型
     *
     * @return
     */
    @JvmStatic
    fun getAvailableSpawnable(): MutableSet<EntityType> {
        val types: MutableSet<EntityType> = TreeSet(COMPARATOR)
        for (type in AVAILABLE) if (type.isAlive() && type.isSpawnable()) types.add(
            type
        )
        return types
    }

    /**
     * 返回所有拥有刷怪蛋的可用实体类型。
     * 注意——在旧版 Minecraft 上，这会排除许多可生成的实体。
     *
     * @return
     */
    @JvmStatic
    fun getAvailableWithSpawnEgg(): MutableSet<EntityType> {
        val types: MutableSet<EntityType> = TreeSet(COMPARATOR)
        types.addAll(SPAWN_EGG_TO_ENTITY.values)
        return types
    }

    /**
     * 根据给定名称返回实体类型。
     * 未找到则返回 null。
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun fromName(name: String): EntityType? {
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        var type: EntityType? = BY_NAME.get(name.uppercase())
        if (type == null) type = BY_NAME.get(name.uppercase().replace("_", ""))
        return type
    }

    /**
     * 根据给定材质返回实体类型。
     * 未找到则返回 null。
     *
     * @param material
     * @return
     */
    @JvmStatic
    fun fromSpawnEggMaterial(material: CompMaterial): EntityType? {
        return SPAWN_EGG_TO_ENTITY.get(material)
    }

    /**
     * 根据给定实体类型返回刷怪蛋材质，
     * 未找到则返回 null。
     *
     * @param type
     * @return
     */
    @JvmStatic
    fun getSpawnEgg(type: EntityType): CompMaterial? {
        return ENTITY_TO_SPAWN_EGG.get(type)
    }

    /**
     * 返回给定实体类型的 id，未找到则返回 null。
     *
     * @param type
     * @return
     */
    @JvmStatic
    fun getId(type: EntityType): Int? {
        return ID_TO_ENTITY.get(type)
    }

    /**
     * 根据给定 id 返回实体类型。
     * 若 id 为 -1 或未找到则返回 null。
     *
     * @param id
     * @return
     */
    @JvmStatic
    fun fromId(id: Int): EntityType? {
        Valid.checkBoolean(id != -1, "Cannot get entity type from id -1")
        return BY_ID.get(id)
    }
}
