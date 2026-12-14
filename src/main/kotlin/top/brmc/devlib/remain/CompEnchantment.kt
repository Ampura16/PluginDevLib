package top.brmc.devlib.remain

import java.lang.reflect.Method
import java.util.Comparator
import java.util.TreeMap
import java.util.TreeSet
import java.util.function.Function
import org.bukkit.NamespacedKey
import org.bukkit.enchantments.Enchantment
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil

/**
 * 为 Minecraft 中的所有附魔提供包装。
 *
 * 在旧版 Minecraft 上，部分附魔可能为 null。
 */
object CompEnchantment {
    /*
	 * A helper to convert enchant to string.
	 */
    private val TO_STRING: Function<Enchantment, String> = Function { type ->
        try {
            return@Function type.getKey().getKey().replace("minecraft:", "")
        } catch (err: NoSuchMethodError) {
            return@Function type.getName()
        }
    }

    /**
     * 按名称存储所有条目。
     */
    private val byName: MutableMap<String, Enchantment> =
        TreeMap(Comparator.comparing({ name -> name }, String.CASE_INSENSITIVE_ORDER))

    /**
     * 存储所有条目名称。
     */
    private val names: MutableSet<String> = TreeSet(Comparator.comparing({ name -> name }, String.CASE_INSENSITIVE_ORDER))

    /**
     * 按类型存储所有条目。
     */
    private val byType: MutableSet<Enchantment> =
        TreeSet(Comparator.comparing(TO_STRING, String.CASE_INSENSITIVE_ORDER))

    /**
     * 保存每种附魔的格式化名称，例如 DAMAGE_ALL 对应 "Sharpness" 等。
     */
    private val loreName: MutableMap<Enchantment, String> =
        TreeMap(Comparator.comparing(TO_STRING, String.CASE_INSENSITIVE_ORDER))

    /**
     * 提供对环境伤害的保护
     */
    @JvmField
    val PROTECTION_ENVIRONMENTAL: Enchantment? =
        register(0, "PROTECTION_ENVIRONMENTAL", "protection")

    /**
     * 提供对火焰伤害的保护
     */
    @JvmField
    val PROTECTION_FIRE: Enchantment? =
        register(1, "PROTECTION_FIRE", "fire_protection")

    /**
     * 提供对摔落伤害的保护
     */
    @JvmField
    val PROTECTION_FALL: Enchantment? =
        register(2, "PROTECTION_FALL", "feather_falling")

    /**
     * 提供对爆炸伤害的保护
     */
    @JvmField
    val PROTECTION_EXPLOSIONS: Enchantment? =
        register(3, "PROTECTION_EXPLOSIONS", "blast_protection")

    /**
     * 提供对弹射物伤害的保护
     */
    @JvmField
    val PROTECTION_PROJECTILE: Enchantment? =
        register(4, "PROTECTION_PROJECTILE", "projectile_protection")

    /**
     * 降低在水下时氧气的消耗速度
     */
    @JvmField
    val OXYGEN: Enchantment? = register(5, "OXYGEN", "respiration")

    /**
     * 提高玩家在水下的挖掘速度
     */
    @JvmField
    val WATER_WORKER: Enchantment? = register(6, "WATER_WORKER", "aqua_affinity")

    /**
     * 对攻击者造成伤害
     */
    @JvmField
    val THORNS: Enchantment? = register(7, "THORNS", "thorns")

    /**
     * 提高在水中的行走速度
     */
    @JvmField
    val DEPTH_STRIDER: Enchantment? =
        register(8, "DEPTH_STRIDER", "depth_strider")

    /**
     * 将玩家脚下周围的静止水冻结成霜冰
     */
    @JvmField
    val FROST_WALKER: Enchantment? = register(9, "FROST_WALKER", "frost_walker")

    /**
     * 物品无法被移除
     */
    @JvmField
    val BINDING_CURSE: Enchantment? =
        register(10, "BINDING_CURSE", "binding_curse")

    /**
     * 提高对所有目标的伤害
     */
    @JvmField
    val DAMAGE_ALL: Enchantment? = register(16, "DAMAGE_ALL", "sharpness")

    /**
     * 提高对亡灵目标的伤害
     */
    @JvmField
    val DAMAGE_UNDEAD: Enchantment? = register(17, "DAMAGE_UNDEAD", "smite")

    /**
     * 提高对节肢动物目标的伤害
     */
    @JvmField
    val DAMAGE_ARTHROPODS: Enchantment? =
        register(18, "DAMAGE_ARTHROPODS", "bane_of_arthropods")

    /**
     * 击中其他目标时会将其击退
     */
    @JvmField
    val KNOCKBACK: Enchantment? = register(19, "KNOCKBACK", "knockback")

    /**
     * 攻击目标时有几率使其着火
     */
    @JvmField
    val FIRE_ASPECT: Enchantment? = register(20, "FIRE_ASPECT", "fire_aspect")

    /**
     * 击杀怪物时有几率获得额外战利品
     */
    @JvmField
    val LOOT_BONUS_MOBS: Enchantment? =
        register(21, "LOOT_BONUS_MOBS", "looting")

    /**
     * 提高横扫攻击对目标的伤害
     */
    @JvmField
    val SWEEPING_EDGE: Enchantment? = register(22, "SWEEPING", "sweeping_edge")

    /**
     * 提高挖掘速度
     */
    @JvmField
    val DIG_SPEED: Enchantment? = register(32, "DIG_SPEED", "efficiency")

    /**
     * 使方块掉落其本身而非碎块（例如
     * 掉落石头而不是圆石）
     */
    @JvmField
    val SILK_TOUCH: Enchantment? = register(33, "SILK_TOUCH", "silk_touch")

    /**
     * 降低工具耐久度的损耗速度
     */
    @JvmField
    val DURABILITY: Enchantment? = register(34, "DURABILITY", "unbreaking")

    /**
     * 破坏方块时有几率获得额外战利品
     */
    @JvmField
    val LOOT_BONUS_BLOCKS: Enchantment? =
        register(35, "LOOT_BONUS_BLOCKS", "fortune")

    /**
     * 用弓射箭时造成额外伤害
     */
    @JvmField
    val ARROW_DAMAGE: Enchantment? = register(48, "ARROW_DAMAGE", "power")

    /**
     * 实体被弓射出的箭击中时会被击退
     */
    @JvmField
    val ARROW_KNOCKBACK: Enchantment? = register(49, "ARROW_KNOCKBACK", "punch")

    /**
     * 被弓射出的箭击中的实体会着火
     */
    @JvmField
    val ARROW_FIRE: Enchantment? = register(50, "ARROW_FIRE", "flame")

    /**
     * 用弓射击时箭矢无限
     */
    @JvmField
    val ARROW_INFINITE: Enchantment? = register(51, "ARROW_INFINITE", "infinity")

    /**
     * 降低钓到垃圾的几率
     */
    @JvmField
    val LUCK: Enchantment? = register(61, "LUCK", "luck_of_the_sea")

    /**
     * 提高鱼咬钩的速度
     */
    @JvmField
    val LURE: Enchantment? = register(62, "LURE", "lure")

    /**
     * 使掷出的三叉戟返回投掷它的玩家
     */
    @JvmField
    val LOYALTY: Enchantment? = register(-1, "LOYALTY", "loyalty")

    /**
     * 对生活在海洋中的生物造成更多伤害
     */
    @JvmField
    val IMPALING: Enchantment? = register(-1, "IMPALING", "impaling")

    /**
     * 下雨时，使玩家朝三叉戟投掷的方向飞出
     */
    @JvmField
    val RIPTIDE: Enchantment? = register(-1, "RIPTIDE", "riptide")

    /**
     * 在雷暴天气下，三叉戟击中生物时召唤
     * 闪电
     */
    @JvmField
    val CHANNELING: Enchantment? = register(-1, "CHANNELING", "channeling")

    /**
     * 弩可一次射出多支箭
     */
    @JvmField
    val MULTISHOT: Enchantment? = register(-1, "MULTISHOT", "multishot")

    /**
     * 加快弩的装填速度
     */
    @JvmField
    val QUICK_CHARGE: Enchantment? = register(-1, "QUICK_CHARGE", "quick_charge")

    /**
     * 弩的弹射物可穿透实体
     */
    @JvmField
    val PIERCING: Enchantment? = register(-1, "PIERCING", "piercing")

    /**
     * 提高重锤的下落伤害
     */
    @JvmField
    val DENSITY: Enchantment? = register(-1, "DENSITIY", "density")

    /**
     * 降低盔甲对重锤的防护效果
     */
    @JvmField
    val BREACH: Enchantment? = register(-1, "BREACH", "breach")

    /**
     * 击中敌人时释放风爆
     */
    @JvmField
    val WIND_BURST: Enchantment? = register(-1, "WIND_BURST", "wind_burst")

    /**
     * 允许使用经验球修补物品
     */
    @JvmField
    val MENDING: Enchantment? = register(70, "MENDING", "mending")

    /**
     * 物品会消失而不是掉落
     */
    @JvmField
    val VANISHING_CURSE: Enchantment? =
        register(71, "VANISHING_CURSE", "vanishing_curse")

    /**
     * 在灵魂类方块上行走更快
     */
    @JvmField
    val SOUL_SPEED: Enchantment? = register(-1, "SOUL_SPEED", "soul_speed")

    /**
     * 潜行时行走更快
     */
    @JvmField
    val SWIFT_SNEAK: Enchantment? = register(-1, "SWIFT_SNEAK", "swift_sneak")

    /**
     * 按名称获取附魔
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun getByName(name: String): Enchantment? {
        return byName.get(name.replace("minecraft:", "").uppercase())
    }

    /**
     * 返回所有可用的附魔类型
     *
     * @return
     */
    @JvmStatic
    fun getEnchantments(): MutableCollection<Enchantment> {
        return byType
    }

    /**
     * 返回物品描述（lore）中显示的名称，找不到则为 null
     *
     * @param type
     * @return
     */
    @JvmStatic
    fun getLoreName(type: Enchantment): String? {
        return loreName.get(type)
    }

    /**
     * 返回所有可用的附魔类型
     *
     * @return
     */
    @JvmStatic
    fun getEnchantmentNames(): MutableCollection<String> {
        return names
    }

    /*
	 * Find the enchantment by ID or name, returns null if unsupported by server
	 */
    private fun register(id: Int, legacyName: String, modernName: String): Enchantment? {
        var enchantment: Enchantment? = null

        try {
            enchantment = Enchantment.getByKey(NamespacedKey.minecraft(modernName))
        } catch (ex: NoClassDefFoundError) {
            enchantment = Enchantment.getByName(legacyName)

            if (enchantment == null && MinecraftVersion.olderThan(V.v1_13)) {
                val getById: Method =
                    ReflectionUtil.getMethod(Enchantment::class.java, "getById", Int::class.javaPrimitiveType!!)
                        ?: throw NullPointerException("getById method is null")

                enchantment = ReflectionUtil.invokeStatic(getById, id)
            }
        } catch (ex: NoSuchMethodError) {
            enchantment = Enchantment.getByName(legacyName)

            if (enchantment == null && MinecraftVersion.olderThan(V.v1_13)) {
                val getById: Method =
                    ReflectionUtil.getMethod(Enchantment::class.java, "getById", Int::class.javaPrimitiveType!!)
                        ?: throw NullPointerException("getById method is null")

                enchantment = ReflectionUtil.invokeStatic(getById, id)
            }
        }

        if (enchantment != null) {
            try {
                byName.put(
                    enchantment.getKey().getKey().uppercase(),
                    enchantment
                )
            } catch (err: NoSuchMethodError) {
            }

            byName.put(modernName.uppercase(), enchantment)

            if (legacyName != null) byName.put(legacyName, enchantment)

            names.add(modernName.uppercase())

            byType.add(enchantment)
            loreName.put(enchantment, ChatUtil.capitalizeFully(modernName))
        }

        return enchantment
    }

    init {
        for (enchantment in Enchantment.values()) {
            var name: String

            try {
                name = enchantment.getKey().getKey().uppercase()
            } catch (err: NoSuchMethodError) {
                name = enchantment.getName().uppercase()
            }

            byName.put(name, enchantment)
            names.add(name)
            loreName.put(enchantment, ChatUtil.capitalizeFully(name))

            byType.add(enchantment)
        }
    }
}
