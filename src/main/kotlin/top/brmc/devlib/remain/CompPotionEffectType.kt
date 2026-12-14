package top.brmc.devlib.remain

import java.util.Comparator
import java.util.TreeMap
import java.util.TreeSet
import java.util.function.Function
import org.bukkit.potion.PotionEffectType
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.ReflectionUtil

/**
 * 针对 1.20.5 中 PotionEffectType 命名变更的包装类
 */
object CompPotionEffectType {
    /*
	 * A helper to convert potion to string.
	 */
    private val TO_STRING: Function<PotionEffectType, String> = Function { type ->
        try {
            return@Function type.getKey().getKey().replace("minecraft:", "")
        } catch (err: NoSuchMethodError) {
            return@Function type.getName()
        }
    }

    /**
     * 按名称存储所有条目。
     */
    private val byName: MutableMap<String, PotionEffectType> =
        TreeMap(Comparator.comparing({ name -> name }, String.CASE_INSENSITIVE_ORDER))

    /**
     * 存储所有条目名称。
     */
    private val names: MutableSet<String> = TreeSet(Comparator.comparing({ name -> name }, String.CASE_INSENSITIVE_ORDER))

    /**
     * 按类型存储所有条目。
     */
    private val byType: MutableSet<PotionEffectType> = TreeSet(
        Comparator.comparing(
            TO_STRING,
            String.CASE_INSENSITIVE_ORDER
        )
    )

    /**
     * 保存每种药水的格式化名称，例如 SLOW_DIGGING 对应 "Mining Fatigue" 等。
     */
    private val loreName: MutableMap<PotionEffectType, String> = TreeMap(
        Comparator.comparing(
            TO_STRING,
            String.CASE_INSENSITIVE_ORDER
        )
    )

    /**
     * 提高移动速度。
     */
    @JvmField
    val SPEED: PotionEffectType? = find("SPEED", "SPEED")

    /**
     * 降低移动速度。
     */
    @JvmField
    val SLOW: PotionEffectType? = find("SLOW", "SLOWNESS")

    /**
     * 提高挖掘速度。
     */
    @JvmField
    val FAST_DIGGING: PotionEffectType? = find("FAST_DIGGING", "HASTE")

    /**
     * 降低挖掘速度。
     */
    @JvmField
    val SLOW_DIGGING: PotionEffectType? =
        find("SLOW_DIGGING", "MINING_FATIGUE")

    /**
     * 提高造成的伤害。
     */
    @JvmField
    val INCREASE_DAMAGE: PotionEffectType? =
        find("INCREASE_DAMAGE", "STRENGTH")

    /**
     * 治疗实体。
     */
    @JvmField
    val HEAL: PotionEffectType? = find("HEAL", "INSTANT_HEALTH")

    /**
     * 伤害实体。
     */
    @JvmField
    val HARM: PotionEffectType? = find("HARM", "INSTANT_DAMAGE")

    /**
     * 提高跳跃高度。
     */
    @JvmField
    val JUMP: PotionEffectType? = find("JUMP", "JUMP_BOOST")

    /**
     * 使客户端视野扭曲。
     */
    @JvmField
    val CONFUSION: PotionEffectType? = find("CONFUSION", "NAUSEA")

    /**
     * 恢复生命值。
     */
    @JvmField
    val REGENERATION: PotionEffectType? =
        find("REGENERATION", "REGENERATION")

    /**
     * 减少实体受到的伤害。
     */
    @JvmField
    val DAMAGE_RESISTANCE: PotionEffectType? =
        find("DAMAGE_RESISTANCE", "RESISTANCE")

    /**
     * 免疫火焰伤害。
     */
    @JvmField
    val FIRE_RESISTANCE: PotionEffectType? =
        find("FIRE_RESISTANCE", "FIRE_RESISTANCE")

    /**
     * 允许在水下呼吸。
     */
    @JvmField
    val WATER_BREATHING: PotionEffectType? =
        find("WATER_BREATHING", "WATER_BREATHING")

    /**
     * 赋予隐身效果。
     */
    @JvmField
    val INVISIBILITY: PotionEffectType? =
        find("INVISIBILITY", "INVISIBILITY")

    /**
     * 使实体失明。
     */
    @JvmField
    val BLINDNESS: PotionEffectType? = find("BLINDNESS", "BLINDNESS")

    /**
     * 使实体能在黑暗中看清。
     */
    @JvmField
    val NIGHT_VISION: PotionEffectType? =
        find("NIGHT_VISION", "NIGHT_VISION")

    /**
     * 加快饥饿。
     */
    @JvmField
    val HUNGER: PotionEffectType? = find("HUNGER", "HUNGER")

    /**
     * 降低实体造成的伤害。
     */
    @JvmField
    val WEAKNESS: PotionEffectType? = find("WEAKNESS", "WEAKNESS")

    /**
     * 持续对实体造成伤害。
     */
    @JvmField
    val POISON: PotionEffectType? = find("POISON", "POISON")

    /**
     * 持续对实体造成伤害，并将生命值转给
     * 射击者。
     */
    @JvmField
    val WITHER: PotionEffectType? = find("WITHER", "WITHER")

    /**
     * 提高实体的最大生命值。
     */
    @JvmField
    val HEALTH_BOOST: PotionEffectType? =
        find("HEALTH_BOOST", "HEALTH_BOOST")

    /**
     * 以无法自然恢复、但每 30 秒重新填满的生命值
     * 提高实体的最大生命值。
     */
    @JvmField
    val ABSORPTION: PotionEffectType? = find("ABSORPTION", "ABSORPTION")

    /**
     * 每 tick 提高实体的饱食度。
     */
    @JvmField
    val SATURATION: PotionEffectType? = find("SATURATION", "SATURATION")

    /**
     * 为实体添加轮廓，使其在远处也能被看到。
     */
    @JvmField
    val GLOWING: PotionEffectType? = find("GLOWING", "GLOWING")

    /**
     * 使实体向空中飘浮。
     */
    @JvmField
    val LEVITATION: PotionEffectType? = find("LEVITATION", "LEVITATION")

    /**
     * 战利品表幸运。
     */
    @JvmField
    val LUCK: PotionEffectType? = find("LUCK", "LUCK")

    /**
     * 战利品表霉运。
     */
    @JvmField
    val UNLUCK: PotionEffectType? = find("UNLUCK", "UNLUCK")

    /**
     * 减缓实体下落速度。
     */
    @JvmField
    val SLOW_FALLING: PotionEffectType? =
        find("SLOW_FALLING", "SLOW_FALLING")

    /**
     * 附近潮涌核心赋予的效果，包括增强的水下能力。
     */
    @JvmField
    val CONDUIT_POWER: PotionEffectType? =
        find("CONDUIT_POWER", "CONDUIT_POWER")

    /**
     * 提高水下移动速度。
     * </br>
     * Squee'ek uh'k kk'kkkk squeek eee'eek.
     */
    @JvmField
    val DOLPHINS_GRACE: PotionEffectType? =
        find("DOLPHINS_GRACE", "DOLPHINS_GRACE")

    /**
     * 玩家进入村庄时触发袭击。
     * </br>
     * oof.
     */
    @JvmField
    val BAD_OMEN: PotionEffectType? = find("BAD_OMEN", "BAD_OMEN")

    /**
     * 降低村民交易的价格。
     * </br>
     * \o/.
     */
    @JvmField
    val HERO_OF_THE_VILLAGE: PotionEffectType? =
        find("HERO_OF_THE_VILLAGE", "HERO_OF_THE_VILLAGE")

    /**
     * 使玩家视野不时变暗。
     */
    @JvmField
    val DARKNESS: PotionEffectType? = find("DARKNESS", "DARKNESS")

    /**
     * 使试炼刷怪笼变为不祥状态。
     */
    @JvmField
    val TRIAL_OMEN: PotionEffectType? = find("TRIAL_OMEN")

    /**
     * 玩家进入村庄时触发袭击。
     */
    @JvmField
    val RAID_OMEN: PotionEffectType? = find("RAID_OMEN")

    /**
     * 死亡时释放一阵风爆。
     */
    @JvmField
    val WIND_CHARGED: PotionEffectType? = find("WIND_CHARGED")

    /**
     * 死亡时生成蜘蛛网。
     */
    @JvmField
    val WEAVING: PotionEffectType? = find("WEAVING")

    /**
     * 死亡时生成史莱姆。
     */
    @JvmField
    val OOZING: PotionEffectType? = find("OOZING")

    /**
     * 受伤时有几率生成蠹虫。
     */
    @JvmField
    val INFESTED: PotionEffectType? = find("INFESTED")

    /**
     * 按名称获取药水
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun getByName(name: String): PotionEffectType? {
        return byName.get(name.replace("minecraft:", "").uppercase())
    }

    /**
     * 返回所有可用的药水效果类型
     *
     * @return
     */
    @JvmStatic
    fun getPotions(): MutableCollection<PotionEffectType> {
        return byType
    }

    /**
     * 返回物品描述（lore）中显示的名称
     *
     * @param type
     * @return
     */
    @JvmStatic
    fun getLoreName(type: PotionEffectType): String? {
        return loreName.get(type)
    }

    /**
     * 返回所有可用的药水效果类型
     *
     * @return
     */
    @JvmStatic
    fun getPotionNames(): MutableCollection<String> {
        return names
    }

    /*
	 * Get the potion effect type by its name
	 */
    private fun find(modernName: String): PotionEffectType? {
        return find(null, modernName)
    }

    /*
	 * Get the potion effect type by its name
	 */
    private fun find(legacyName: String?, modernName: String): PotionEffectType? {
        var type: PotionEffectType? = null

        try {
            type = ReflectionUtil.getStaticFieldContent(PotionEffectType::class.java, modernName)
        } catch (t: Throwable) {
            if (legacyName != null) try {
                type = ReflectionUtil.getStaticFieldContent(PotionEffectType::class.java, legacyName)
            } catch (tt: Throwable) {
            }
        }

        if (type != null) {
            try {
                byName.put(type.getKey().getKey().uppercase(), type)
            } catch (err: NoSuchMethodError) {
            }

            byName.put(modernName, type)

            if (legacyName != null) byName.put(legacyName, type)

            names.add(modernName)

            byType.add(type)
            loreName.put(type, ChatUtil.capitalizeFully(modernName))
        }

        return type
    }

    init {
        for (type in ReflectionUtil.getEnumValues(PotionEffectType::class.java)) {
            if (type == null) continue  // wtf 1.8.8


            var name: String

            try {
                name = type.getKey().getKey().uppercase()
            } catch (err: NoSuchMethodError) {
                name = type.getName().uppercase()
            }

            byName.put(name, type)
            names.add(name)
            loreName.put(type, ChatUtil.capitalizeFully(name))

            byType.add(type)
        }
    }
}