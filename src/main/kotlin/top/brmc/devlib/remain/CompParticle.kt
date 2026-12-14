package top.brmc.devlib.remain

import java.lang.reflect.Constructor
import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.Particle.DustOptions
import org.bukkit.entity.Player
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import org.bukkit.Particle.DustTransition
import org.bukkit.Vibration

/**
 * [Particle] 的包装器
 */
enum class CompParticle @SuppressWarnings("rawtypes") constructor(
    name1_7: String?,
    nameLegacy: String,
    nameModern: String?
) {
    ASH("ASH", "ASH"),

    /**
     * @Deprecated 已在 1.13 中移除，请改用带元数据的 `CompParticle.BLOCK_DUST`
     */
    BARRIER("barrier", "BARRIER", null) {
        override fun isRemoved(): Boolean {
            return true
        }
    },
    BLOCK_CRACK("blockcrack_", "BLOCK_CRACK", "BLOCK"), BLOCK_CRUMBLE(
        "BLOCK_CRUMBLE",
        "BLOCK_CRUMBLE"
    ),
    BLOCK_DUST("blockdust_", "BLOCK_DUST", "BLOCK"),

    /**
     * 使用 BlockData 作为数据类型
     */
    BLOCK_MARKER("BLOCK_MARKER", "BLOCK_MARKER"), BUBBLE_COLUMN_UP(
        "BUBBLE_COLUMN_UP",
        "BUBBLE_COLUMN_UP"
    ),
    BUBBLE_POP("BUBBLE_POP", "BUBBLE_POP"), CAMPFIRE_COSY_SMOKE(
        "CAMPFIRE_COSY_SMOKE",
        "CAMPFIRE_COSY_SMOKE"
    ),
    CAMPFIRE_SIGNAL_SMOKE("CAMPFIRE_SIGNAL_SMOKE", "CAMPFIRE_SIGNAL_SMOKE"), CHERRY_LEAVES(
        "CHERRY_LEAVES",
        "CHERRY_LEAVES"
    ),
    PALE_OAK_LEAVES("CHERRY_LEAVES", "CHERRY_LEAVES"), CLOUD("cloud", "CLOUD", "CLOUD"), COMPOSTER(
        "COMPOSTER",
        "COMPOSTER"
    ),
    CRIMSON_SPORE("CRIMSON_SPORE", "CRIMSON_SPORE"), CRIT("crit", "CRIT", "CRIT"), CRIT_MAGIC(
        "magicCrit",
        "CRIT_MAGIC",
        "ENCHANTED_HIT"
    ),
    CURRENT_DOWN("CURRENT_DOWN", "CURRENT_DOWN"), DAMAGE_INDICATOR(
        "DAMAGE_INDICATOR",
        "DAMAGE_INDICATOR"
    ),
    DOLPHIN("DOLPHIN", "DOLPHIN"),

    // MC 1.8.8+
    DRAGON_BREATH("DRAGON_BREATH", "DRAGON_BREATH"), DRIP_LAVA(
        "dripLava",
        "DRIP_LAVA",
        "DRIPPING_LAVA"
    ),
    DRIP_WATER("dripWater", "DRIP_WATER", "DRIPPING_WATER"), DRIPPING_DRIPSTONE_LAVA(
        "DRIPPING_DRIPSTONE_LAVA",
        "DRIPPING_DRIPSTONE_LAVA"
    ),
    DRIPPING_DRIPSTONE_WATER("DRIPPING_DRIPSTONE_WATER", "DRIPPING_DRIPSTONE_WATER"), DRIPPING_HONEY(
        "DRIPPING_HONEY",
        "DRIPPING_HONEY"
    ),
    DRIPPING_OBSIDIAN_TEAR("DRIPPING_OBSIDIAN_TEAR", "DRIPPING_OBSIDIAN_TEAR"),

    /**
     * 使用 [DustTransition] 作为数据类型
     */
    DUST_COLOR_TRANSITION("DUST_COLOR_TRANSITION", "DUST_COLOR_TRANSITION"), DUST_PILLAR(
        "DUST_PILLAR",
        "DUST_PILLAR"
    ),
    DUST_PLUME("DUST_PLUME", "DUST_PLUME"), EGG_CRACK("EGG_CRACK", "EGG_CRACK"), ELECTRIC_SPARK(
        "ELECTRIC_SPARK",
        "ELECTRIC_SPARK"
    ),
    ENCHANTMENT_TABLE("enchantmenttable", "ENCHANTMENT_TABLE", "ENCHANT"), END_ROD(
        "END_ROD",
        "END_ROD"
    ),
    EXPLOSION_HUGE("hugeexplosion", "EXPLOSION_HUGE", "EXPLOSION_EMITTER"), EXPLOSION_LARGE(
        "largeexplode",
        "EXPLOSION_LARGE",
        "EXPLOSION"
    ),
    EXPLOSION_NORMAL("explode", "EXPLOSION_NORMAL", "POOF"), FALLING_DRIPSTONE_LAVA(
        "FALLING_DRIPSTONE_LAVA",
        "FALLING_DRIPSTONE_LAVA"
    ),
    FALLING_DRIPSTONE_WATER("FALLING_DRIPSTONE_WATER", "FALLING_DRIPSTONE_WATER"),

    /**
     * 使用 BlockData 作为数据类型
     */
    FALLING_DUST("FALLING_DUST", "FALLING_DUST"), FALLING_HONEY(
        "FALLING_HONEY",
        "FALLING_HONEY"
    ),
    FALLING_LAVA("FALLING_LAVA", "FALLING_LAVA"), FALLING_NECTAR(
        "FALLING_NECTAR",
        "FALLING_NECTAR"
    ),
    FALLING_OBSIDIAN_TEAR(
        "FALLING_OBSIDIAN_TEAR",
        "FALLING_OBSIDIAN_TEAR"
    ),
    FALLING_SPORE_BLOSSOM("FALLING_SPORE_BLOSSOM", "FALLING_SPORE_BLOSSOM"), FALLING_WATER(
        "FALLING_WATER",
        "FALLING_WATER"
    ),
    FIREWORKS_SPARK("fireworksSpark", "FIREWORKS_SPARK", "FIREWORK"), FLAME("flame", "FLAME", "FLAME"), FLASH(
        "FLASH",
        "FLASH"
    ),
    GLOW("GLOW", "GLOW"), GLOW_SQUID_INK("GLOW_SQUID_INK", "GLOW_SQUID_INK"), GUST(
        "GUST",
        "GUST"
    ),
    GUST_EMITTER_LARGE("GUST_EMITTER_LARGE", "GUST_EMITTER_LARGE"), GUST_EMITTER_SMALL(
        "GUST_EMITTER_SMALL",
        "GUST_EMITTER_SMALL"
    ),
    HEART("heart", "HEART", "HEART"), INFESTED("INFESTED", "INFESTED"), ITEM_COBWEB(
        "ITEM_COBWEB",
        "ITEM_COBWEB"
    ),
    ITEM_CRACK("iconcrack_", "ITEM_CRACK", "ITEM"),

    @Deprecated("已在 1.20.5 中移除")
    ITEM_TAKE("take", "ITEM_TAKE", null) {
        override fun isRemoved(): Boolean {
            return true
        }
    },
    LANDING_HONEY("LANDING_HONEY", "LANDING_HONEY"), LANDING_LAVA(
        "LANDING_LAVA",
        "LANDING_LAVA"
    ),
    LANDING_OBSIDIAN_TEAR("LANDING_OBSIDIAN_TEAR", "LANDING_OBSIDIAN_TEAR"), LAVA(
        "lava",
        "LAVA",
        "LAVA"
    ),
    MOB_APPEARANCE("mobappearance", "MOB_APPEARANCE", "ELDER_GUARDIAN"), NAUTILUS("NAUTILUS", "NAUTILUS"), NOTE(
        "note",
        "NOTE",
        "NOTE"
    ),
    OMINOUS_SPAWNING("OMINOUS_SPAWNING", "OMINOUS_SPAWNING"), PORTAL(
        "portal",
        "PORTAL",
        "PORTAL"
    ),
    RAID_OMEN("RAID_OMEN", "RAID_OMEN"), REDSTONE("reddust", "REDSTONE", "DUST"), REVERSE_PORTAL(
        "REVERSE_PORTAL",
        "REVERSE_PORTAL"
    ),
    SCRAPE("SCRAPE", "SCRAPE"),

    /**
     * 使用 [Float] 作为数据类型
     */
    SCULK_CHARGE("SCULK_CHARGE", "SCULK_CHARGE"), SCULK_CHARGE_POP(
        "SCULK_CHARGE_POP",
        "SCULK_CHARGE_POP"
    ),
    SCULK_SOUL("SCULK_SOUL", "SCULK_SOUL"),

    /**
     * 使用 [Integer] 作为数据类型
     */
    SHRIEK("SHRIEK", "SHRIEK"), SLIME("slime", "SLIME", "ITEM_SLIME"), SMALL_FLAME(
        "SMALL_FLAME",
        "SMALL_FLAME"
    ),
    SMALL_GUST("SMALL_GUST", "SMALL_GUST"), SMOKE_LARGE(
        "largesmoke",
        "SMOKE_LARGE",
        "LARGE_SMOKE"
    ),
    SMOKE_NORMAL("smoke", "SMOKE_NORMAL", "SMOKE"), SNEEZE("SNEEZE", "SNEEZE"), SNOW_SHOVEL(
        "snowshovel",
        "SNOW_SHOVEL"
    ),
    SNOWBALL("snowballpoof", "SNOWBALL", "ITEM_SNOWBALL"), SNOWFLAKE("SNOWFLAKE", "SNOWFLAKE"), SONIC_BOOM(
        "SONIC_BOOM",
        "SONIC_BOOM"
    ),
    SOUL("SOUL", "SOUL"), SOUL_FIRE_FLAME("SOUL_FIRE_FLAME", "SOUL_FIRE_FLAME"), SPELL(
        "spell",
        "SPELL",
        "EFFECT"
    ),
    SPELL_INSTANT("instantSpell", "SPELL_INSTANT", "INSTANT_EFFECT"), SPELL_MOB(
        "mobSpell",
        "SPELL_MOB",
        "ENTITY_EFFECT"
    ),

    @Deprecated("已在 1.19 的某个版本中移除")
    SPELL_MOB_AMBIENT("mobSpellAmbient", "SPELL_MOB_AMBIENT", "AMBIENT_ENTITY_EFFECT") {
        override fun isRemoved(): Boolean {
            return true
        }
    },
    SPELL_WITCH("witchMagic", "SPELL_WITCH", "WITCH"), SPIT("SPIT", "SPIT"), SPORE_BLOSSOM_AIR(
        "SPORE_BLOSSOM_AIR",
        "SPORE_BLOSSOM_AIR"
    ),
    SQUID_INK("SQUID_INK", "SQUID_INK"), SUSPENDED(
        "suspend",
        "SUSPENDED",
        "UNDERWATER"
    ),
    SUSPENDED_DEPTH("depthsuspend", "SUSPENDED_DEPTH", "UNDERWATER"), SWEEP_ATTACK(
        "SWEEP_ATTACK",
        "SWEEP_ATTACK"
    ),
    TOTEM("TOTEM", "TOTEM_OF_UNDYING"), TOWN_AURA("townaura", "TOWN_AURA", "MYCELIUM"), TRAIL(
        "TRAIL",
        "TRAIL"
    ),
    TRIAL_OMEN("TRIAL_OMEN", "TRIAL_OMEN"), TRIAL_SPAWNER_DETECTION(
        "TRIAL_SPAWNER_DETECTION",
        "TRIAL_SPAWNER_DETECTION"
    ),
    TRIAL_SPAWNER_DETECTION_OMINOUS(
        "TRIAL_SPAWNER_DETECTION_OMINOUS",
        "TRIAL_SPAWNER_DETECTION_OMINOUS"
    ),
    VAULT_CONNECTION("VAULT_CONNECTION", "VAULT_CONNECTION"),

    /**
     * 使用 [Vibration] 作为数据类型
     */
    VIBRATION("VIBRATION", "VIBRATION"), VILLAGER_ANGRY(
        "angryVillager",
        "VILLAGER_ANGRY",
        "ANGRY_VILLAGER"
    ),
    VILLAGER_HAPPY("happyVillager", "VILLAGER_HAPPY", "HAPPY_VILLAGER"), WARPED_SPORE(
        "WARPED_SPORE",
        "WARPED_SPORE"
    ),
    WATER_BUBBLE("bubble", "WATER_BUBBLE", "BUBBLE"), WATER_DROP(
        "droplet",
        "WATER_DROP",
        "RAIN"
    ),
    WATER_SPLASH("splash", "WATER_SPLASH", "SPLASH"), WATER_WAKE("wake", "WATER_WAKE", "FISHING"), WAX_OFF(
        "WAX_OFF",
        "WAX_OFF"
    ),
    WAX_ON("WAX_ON", "WAX_ON"), WHITE_ASH("WHITE_ASH", "WHITE_ASH"), WHITE_SMOKE(
        "WHITE_SMOKE",
        "WHITE_SMOKE"
    ),
    TINTED_LEAVES("TINTED_LEAVES", "TINTED_LEAVES"), FIREFLY(
        "FIREFLY",
        "FIREFLY"
    ),
    COPPER_FIRE_FLAME("COPPER_FIRE_FLAME", "COPPER_FIRE_FLAME"), PAUSE_MOB_GROWTH(
        "PAUSE_MOB_GROWTH",
        "PAUSE_MOB_GROWTH"
    ),
    RESET_MOB_GROWTH("RESET_MOB_GROWTH", "RESET_MOB_GROWTH");

    /**
     * Minecraft 1.7.10 中的名称
     */
    private val name1_7: String?

    /**
     * Minecraft 1.20.4 及之前使用的名称
     */
    private val nameLegacy: String

    /**
     * 自 Minecraft 1.20.5 起使用的名称
     */
    private val nameModern: String?

    /**
     * 在此缓存 NMS EnumParticle 类，以获得最佳性能
     *
     * 可能为 null。
     */
    private val nmsEnumParticle: Any?

    /**
     * Bukkit 粒子对象（如果运行在新版 MC 上），为获得最佳性能而缓存
     *
     * 可能为 null。
     */
    private val bukkitEnumParticle: Any?

    /**
     * 在此缓存 NMS 数据包类的构造器，以获得最佳性能
     */
    private val packetConstructor: Constructor<*>?

    /*
	 * Construct a new compatible particle class
	 */
    constructor(nameLegacy: String, nameModern: String?) : this(null, nameLegacy, nameModern)

    /*
	 * Construct a new compatible particle class
	 */
    init {
        this.name1_7 = name1_7
        this.nameLegacy = nameLegacy
        this.nameModern = nameModern
        try {
            // Minecraft >1.13 already has native API
            if (MinecraftVersion.olderThan(V.v1_13)) {
                val packetClass: Class<*>? = try {
                    Remain.getNMSClass("PacketPlayOutWorldParticles", "N/A")
                } catch (ex: ReflectionUtil.ReflectionException) {
                    // Likely 1.7.10 Thermos, unsupported
                    null
                }
                if (packetClass == null) {
                    this.nmsEnumParticle = null
                    this.packetConstructor = null
                } else if (MinecraftVersion.equals(V.v1_7)) {
                    this.nmsEnumParticle = null
                    this.packetConstructor = ReflectionUtil.getConstructor(
                        packetClass,
                        String::class.java,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        Integer.TYPE
                    )
                } else {
                    val particleClass: Class<out Enum<*>> =
                        Remain.getNMSClass("EnumParticle") as Class<out Enum<*>>
                    this.nmsEnumParticle = ReflectionUtil.lookupEnumSilent(particleClass, this.name)
                    // MC 1.8.8 or newer but lacks this given particle type
                    if (this.nmsEnumParticle == null) this.packetConstructor = null
                    else this.packetConstructor = ReflectionUtil.getConstructor(
                        packetClass,
                        particleClass,
                        java.lang.Boolean.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        java.lang.Float.TYPE,
                        Integer.TYPE,
                        IntArray::class.java
                    )
                }
            } else {
                this.nmsEnumParticle = null
                this.packetConstructor = null
            }
            if (MinecraftVersion.atLeast(V.v1_12)) {
                val particleClass: Class<Enum<*>> =
                    ReflectionUtil.lookupClass<Enum<*>>("org.bukkit.Particle")
                var particleInstance: Any? = null
                val modernName: String? = this.nameModern
                if (modernName != null) particleInstance =
                    ReflectionUtil.lookupEnumSilent(particleClass, modernName)
                if (particleInstance == null) particleInstance =
                    ReflectionUtil.lookupEnumSilent(particleClass, this.nameLegacy)
                if (particleInstance == null) particleInstance =
                    ReflectionUtil.lookupEnumSilent(particleClass, this.name)
                this.bukkitEnumParticle = particleInstance
            } else this.bukkitEnumParticle = null
        } catch (t: Throwable) {
            t.printStackTrace()
            throw RuntimeException("Fatal error setting up CompParticle, see above")
        }
    }

    /**
     * 若此粒子在现代 MC 中已不存在则返回 true。
     *
     * @return
     */
    open fun isRemoved(): Boolean {
        return false
    }

    /**
     * 返回 Bukkit 粒子；若此服务器不支持该粒子则返回 null
     *
     * @return
     */
    fun getParticle(): Particle? {
        return this.bukkitEnumParticle as Particle?
    }

    /**
     * 以给定颜色生成此粒子，仅对 [REDSTONE] 有效
     * 粒子大小需要 MC 1.13+
     *
     * @param location
     * @param color
     * @param particleSize
     */
    fun spawn(location: Location, color: Color, particleSize: Float) {
        Valid.checkBoolean(
            this === REDSTONE,
            "Can only send colors for REDSTONE particle, not: " + this
        )
        if (atLeast1_13) location.getWorld().spawnParticle(
            this.bukkitEnumParticle as Particle,
            location,
            1,
            0.0,
            0.0,
            0.0,
            0.0,
            DustOptions(color, particleSize)
        )
        else {
            val red: Float = if (color.getRed() === 0) Float.MIN_VALUE else color.getRed() / 255.0f
            val green: Float = color.getGreen() / 255.0f
            val blue: Float = color.getBlue() / 255.0f
            this.spawn(location, red.toDouble(), green.toDouble(), blue.toDouble(), 1.0, 0, 1.0)
        }
    }

    /**
     * 以给定颜色生成此粒子，仅对 [REDSTONE] 有效
     * 粒子大小需要 MC 1.13+
     *
     * @param player
     * @param location
     * @param color
     * @param particleSize
     */
    fun spawn(player: Player, location: Location, color: Color, particleSize: Float) {
        Valid.checkBoolean(
            this === REDSTONE,
            "Can only send colors for REDSTONE particle, not: " + this
        )
        if (atLeast1_13) player.spawnParticle(
            this.bukkitEnumParticle as Particle,
            location,
            1,
            0.0,
            0.0,
            0.0,
            0.0,
            DustOptions(color, particleSize)
        )
        else {
            val red: Float = if (color.getRed() === 0) Float.MIN_VALUE else color.getRed() / 255.0f
            val green: Float = color.getGreen() / 255.0f
            val blue: Float = color.getBlue() / 255.0f
            this.spawn(player, location, red.toDouble(), green.toDouble(), blue.toDouble(), 1.0, 0, 1.0)
        }
    }

    /**
     * 在给定位置生成粒子
     *
     * @param location
     */
    fun spawn(location: Location) {
        this.spawn(location, 0.0, 0.0, 0.0, 0.0, 1, 0.0)
    }

    /**
     * 在给定位置生成带有额外材质数据的粒子
     *
     * @param location
     * @param data
     */
    fun spawn(location: Location, data: CompMaterial) {
        Valid.checkBoolean(
            this === ITEM_CRACK || this === BLOCK_CRACK || this === BLOCK_DUST || this === FALLING_DUST,
            "Can only call particle spawn with data on crack or dust particles, not: " + this
        )
        if (atLeast1_12) {
            if (atLeast1_13) location.getWorld()
                .spawnParticle(this.bukkitEnumParticle as Particle, location, 1, data.getMaterial().createBlockData())
            else location.getWorld().spawnParticle(
                this.bukkitEnumParticle as Particle,
                location,
                1,
                data.getMaterial().getNewData(data.getData())
            )
        } else this.spawn(location, 0.0, 0.0, 0.0, 0.0, 1, 0.0, data.getData().toInt())
    }

    /**
     * 在给定位置以给定数据生成粒子
     *
     * @param location
     * @param extra
     */
    fun spawn(location: Location, extra: Double) {
        this.spawn(location, 0.0, extra)
    }

    /**
     * 在给定位置以给定数据生成粒子
     *
     * @param location
     * @param speed
     * @param extra
     */
    fun spawn(location: Location, speed: Double, extra: Double) {
        this.spawn(location, 0.0, 0.0, 0.0, speed, 0, extra)
    }

    /**
     * 在给定位置以给定参数生成粒子，文档请参见 Bukkit API
     *
     * @param location
     * @param offsetX
     * @param offsetY
     * @param offsetZ
     * @param speed
     * @param count
     * @param extra
     * @param data
     */
    fun spawn(
        location: Location,
        offsetX: Double,
        offsetY: Double,
        offsetZ: Double,
        speed: Double,
        count: Int,
        extra: Double,
        vararg data: Int
    ) {
        if (this.isRemoved()) return
        // Minecraft 1.12 and up
        if (this.bukkitEnumParticle != null) {
            if (MinecraftVersion.atLeast(V.v1_13) && this === REDSTONE) location.getWorld()
                .spawnParticle(
                    this.bukkitEnumParticle as Particle,
                    location,
                    count,
                    offsetX,
                    offsetY,
                    offsetZ,
                    extra,
                    DustOptions(Color.RED, 1.0f)
                )
            else if (data == null || data.size == 0) location.getWorld()
                .spawnParticle(this.bukkitEnumParticle as Particle, location, count, offsetX, offsetY, offsetZ, extra)
            else location.getWorld().spawnParticle(
                this.bukkitEnumParticle as Particle,
                location,
                count,
                offsetX,
                offsetY,
                offsetZ,
                extra,
                data
            )
        } else if (this.packetConstructor != null) {
            val packet: Any = this.preparePacket(
                location.getX(),
                location.getY(),
                location.getZ(),
                offsetX,
                offsetY,
                offsetZ,
                speed,
                count,
                extra,
                *data
            )
            for (player in Remain.getOnlinePlayers()) Remain.sendPacket(player, packet)
        }
    }

    /**
     * 在给定位置生成仅对给定玩家可见的粒子
     *
     * @param player
     * @param location
     */
    fun spawn(player: Player, location: Location) {
        this.spawn(player, location, 0.0, 0.0, 0.0, 0.0, 1, 0.0)
    }

    /**
     * 在给定位置生成仅对给定玩家可见的粒子
     *
     * @param player
     * @param location
     * @param extra
     */
    fun spawn(player: Player, location: Location, extra: Double) {
        this.spawn(player, location, 0.0, 0.0, 0.0, 0.0, 0, extra)
    }

    /**
     * 在给定位置生成仅对给定玩家可见、带有额外材质数据的粒子
     *
     * @param player
     * @param location
     * @param data
     */
    fun spawn(player: Player, location: Location, data: CompMaterial) {
        Valid.checkBoolean(
            this === ITEM_CRACK || this === BLOCK_CRACK || this === BLOCK_DUST || this === FALLING_DUST,
            "Can only call particle spawn with data on crack or dust particles, not: " + this
        )
        if (atLeast1_12) {
            if (atLeast1_13) player.spawnParticle(
                this.bukkitEnumParticle as Particle,
                location,
                1,
                data.getMaterial().createBlockData()
            )
            else player.spawnParticle(
                this.bukkitEnumParticle as Particle,
                location,
                1,
                data.getMaterial().getNewData(data.getData())
            )
        } else this.spawn(player, location, 0.0, 0.0, 0.0, 0.0, 1, 0.0, data.getData().toInt())
    }

    /**
     * 在给定位置以给定参数生成仅对给定玩家可见的粒子，文档请参见 Bukkit API
     *
     * @param player
     * @param location
     * @param offsetX
     * @param offsetY
     * @param offsetZ
     * @param speed
     * @param count
     * @param extra
     * @param data
     */
    fun spawn(
        player: Player,
        location: Location,
        offsetX: Double,
        offsetY: Double,
        offsetZ: Double,
        speed: Double,
        count: Int,
        extra: Double,
        vararg data: Int
    ) {
        if (this.isRemoved()) return
        // Minecraft 1.12 and up
        if (this.bukkitEnumParticle != null) {
            if (MinecraftVersion.atLeast(V.v1_13) && this === REDSTONE) player.spawnParticle(
                this.bukkitEnumParticle as Particle,
                location,
                count,
                offsetX,
                offsetY,
                offsetZ,
                extra,
                DustOptions(Color.RED, 1.0f)
            )
            else if (data == null || data.size == 0) player.spawnParticle(
                this.bukkitEnumParticle as Particle,
                location,
                count,
                offsetX,
                offsetY,
                offsetZ,
                extra
            )
            else player.spawnParticle(
                this.bukkitEnumParticle as Particle,
                location,
                count,
                offsetX,
                offsetY,
                offsetZ,
                extra,
                data
            )
        } else if (this.packetConstructor != null) if (data == null || data.size == 0) Remain.sendPacket(
            player,
            this.preparePacket(
                location.getX(),
                location.getY(),
                location.getZ(),
                offsetX,
                offsetY,
                offsetZ,
                speed,
                count,
                extra
            )
        )
        else Remain.sendPacket(
            player,
            this.preparePacket(
                location.getX(),
                location.getY(),
                location.getZ(),
                offsetX,
                offsetY,
                offsetZ,
                speed,
                count,
                extra,
                *data
            )
        )
    }

    /*
	 * Resolves a compatible particle packet using PluginDevLib fast cached reflection methods
	 */
    private fun preparePacket(
        posX: Double,
        posY: Double,
        posZ: Double,
        offsetX: Double,
        offsetY: Double,
        offsetZ: Double,
        speed: Double,
        count: Int,
        extra: Double,
        vararg data: Int
    ): Any {
        var data: IntArray = data
        try {
            val constructor: Constructor<*> = this.packetConstructor
                ?: throw NullPointerException("packetConstructor is null")
            if (atLeast1_8) {
                if (this === BLOCK_CRACK) {
                    var materialId: Int = 0
                    var materialData: Int = 0
                    if (data.size > 0) materialId = data[0]
                    if (data.size > 1) materialData = data[1]
                    data = intArrayOf(materialId, materialId or (materialData shl 12))
                }
                return ReflectionUtil.instantiate(
                    constructor,
                    this.nmsEnumParticle ?: throw NullPointerException("nmsEnumParticle is null"),
                    true,
                    posX.toFloat(),
                    posY.toFloat(),
                    posZ.toFloat(),
                    offsetX.toFloat(),
                    offsetY.toFloat(),
                    offsetZ.toFloat(),
                    speed.toFloat(),
                    count,
                    data
                )
            } else {
                var correctedName: String? = this.name1_7
                if (this === BLOCK_CRACK || this === ITEM_CRACK || this === BLOCK_DUST) {
                    var materialId: Int = 0
                    var materialData: Int = 0
                    if (data.size > 0) materialId = data[0]
                    if (data.size > 1) materialData = data[1]
                    correctedName = (correctedName + materialId).toString() + "_" + materialData
                }
                return ReflectionUtil.instantiate(
                    constructor,
                    correctedName ?: throw NullPointerException("name1_7 is null"),
                    posX.toFloat(),
                    posY.toFloat(),
                    posZ.toFloat(),
                    offsetX.toFloat(),
                    offsetY.toFloat(),
                    offsetZ.toFloat(),
                    speed.toFloat(),
                    count
                )
            }
        } catch (`$ex`: Throwable) {
            throw `$ex`
        }
    }

    companion object {
        /**
         * 硬编码的值，以获得最佳性能
         */
        private val atLeast1_13: Boolean = MinecraftVersion.atLeast(V.v1_13)
        private val atLeast1_12: Boolean = MinecraftVersion.atLeast(V.v1_12)
        private val atLeast1_8: Boolean = MinecraftVersion.atLeast(V.v1_8)

        /**
         * 根据给定名称返回粒子
         *
         * @param name
         * @return
         */
        @JvmStatic
        fun fromName(name: String): CompParticle {
            var name: String = name
            name = name.uppercase()
            for (particle in entries) if (particle.name
                    .equals(name) || particle.nameLegacy != null && particle.nameLegacy.equals(name) || particle.nameModern != null && particle.nameModern.equals(
                    name
                )
            ) return particle
            throw IllegalArgumentException("Unknown CompParticle from name: " + name)
        }
    }
}
