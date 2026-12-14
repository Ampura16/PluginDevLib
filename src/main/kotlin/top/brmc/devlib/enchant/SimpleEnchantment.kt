package top.brmc.devlib.enchant

import java.lang.reflect.Constructor
import java.util.ArrayList
import java.util.HashMap
import java.util.function.BiConsumer
import java.util.regex.Pattern
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.entity.ProjectileLaunchEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.EnchantmentStorageMeta
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.projectiles.ProjectileSource
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.Common
import top.brmc.devlib.EntityUtil
import top.brmc.devlib.MathUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictSet
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.remain.CompEquipmentSlot
import top.brmc.devlib.remain.Remain
import org.bukkit.NamespacedKey

/**
 * 一种将自定义附魔加入 Minecraft 的简单方式
 *
 * 免责声明：Minecraft 并非为自定义附魔设计。附魔名称存储在
 * 客户端，因此自定义附魔不会显示任何内容——PluginDevLib 会尽力
 * 拦截设置槽位的数据包并手动注入描述（需要 ProtocolLib）。
 *
 * 用法：使用前，你需要先在 [registerEnchantmentHandle] 中注册自定义 NMS 类，
 * 该类需要继承 Bukkit 或 NMS 的 Enchantment 类，
 * 并实现 [NmsEnchant]
 *
 * 提示：如果你要为自定义事件注册，请使用 [SimpleEnchantment.hasEnchant]
 * 确认事件确实发生在带有该附魔的物品上——不要使用 BUKKIT 的 CONTAINENCHANTMENT
 * 方法，因为某些 Minecraft 版本（或糟糕的实现）会返回 false——请检查你是否已在 NMS 内置注册表中
 * 正确注册，尤其是 1.19+。
 */
abstract class SimpleEnchantment protected constructor(name: String, maxLevel: Int) : Listener {
    /**
     * 此附魔的名称（例如 Black Nova）
     */
    private val name: String

    /**
     * 命名空间格式的名称（例如 black_nova）
     */
    private val namespacedName: String
    private val namespacedNameWithPrefix: String

    /**
     * 此附魔的最高等级
     */
    private val maxLevel: Int

    /**
     * 将此附魔注入 Minecraft 的实际句柄
     */
    private var handle: NmsEnchant? = null

    /**
     * 内部使用，用于在 MC 1.13 之前的版本中配对附魔
     */
    @Deprecated("Deprecated in Java")
    private var id: Int = -1

    /**
     * 使用给定名称创建新附魔
     *
     * @param name
     */
    init {
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        var namespacedName: String = name
        namespacedName = namespacedName.lowercase().replace(" ", "_")
        namespacedName = ChatUtil.replaceDiacritic(namespacedName)
        Valid.checkBoolean(
            VALID_NAMESPACE.matcher(namespacedName).matches(),
            "Enchant name must only contain English alphabet names: " + name
        )
        this.name = name
        this.namespacedName = namespacedName
        this.namespacedNameWithPrefix = "minecraft:" + this.namespacedName
        this.maxLevel = maxLevel
        if (handleClass != null) {
            val handle = this.assignHandle()
            this.handle = handle
            handle.register()
            registeredEnchantments.add(this)
        }
    }

    /*
	 * Private method to register this enchant
	 */
    private fun assignHandle(): NmsEnchant {
        val handleClass = handleClass
            ?: throw FoException("Please add one public constructor taking SimpleEnchantment as one parameter to your null")
        val constructor: Constructor<*>
        try {
            constructor = ReflectionUtil.getConstructor(
                handleClass,
                SimpleEnchantment::class.java
            )
        } catch (t: Throwable) {
            throw FoException("Please add one public constructor taking SimpleEnchantment as one parameter to your " + handleClass)
        }
        return ReflectionUtil.instantiate(constructor, this) as NmsEnchant
    }

    // ------------------------------------------------------------------------------------------
    // Events
    // ------------------------------------------------------------------------------------------
    /**
     * 当攻击者拥有此附魔时自动触发
     *
     * @param level   此附魔的等级
     * @param damager
     * @param event
     */
    protected fun onDamage(level: Int, damager: LivingEntity, event: EntityDamageByEntityEvent) {
    }

    /**
     * 当玩家使用带有该附魔的物品点击方块/空气时自动触发
     *
     * @param level
     * @param event
     */
    protected fun onInteract(level: Int, event: PlayerInteractEvent) {
    }

    /**
     * 当玩家手持带有此附魔的物品破坏方块时自动触发
     *
     * @param level
     * @param event
     */
    protected fun onBreakBlock(level: Int, event: BlockBreakEvent) {
    }

    /**
     * 当弹射物由手持此物品的生物实体射出时
     * 自动触发
     *
     * @param level
     * @param shooter
     * @param event
     */
    protected fun onShoot(level: Int, shooter: LivingEntity, event: ProjectileLaunchEvent) {
    }

    /**
     * 当弹射物击中某物，且射击者是手持带有此附魔物品的
     * 生物实体时自动触发
     *
     * @param level
     * @param shooter
     * @param event
     */
    protected fun onHit(level: Int, shooter: LivingEntity, event: ProjectileHitEvent) {
    }

    // ------------------------------------------------------------------------------------------
    // Our own methods
    // ------------------------------------------------------------------------------------------
    /**
     * 返回带有此附魔的物品上显示的描述
     * 返回 null 可隐藏描述
     *
     * 由于 Minecraft 并不真正支持自定义附魔，
     * 我们必须手动添加物品描述
     *
     * @param level
     * @return
     */
    fun getLore(level: Int): String {
        return this.name.toString() + " " + MathUtil.toRoman(level)
    }

    // ------------------------------------------------------------------------------------------
    // Bukkit methods
    // ------------------------------------------------------------------------------------------
    /**
     * 返回此附魔在当前 Minecraft 版本中是否可用。
     *
     * @return
     */
    fun isAvailable(): Boolean {
        return this.handle != null
    }

    /**
     * 转换为 Bukkit 的 [Enchantment] 类
     *
     * @return
     */
    
    fun toBukkit(): Enchantment? {
        if (this.isAvailable()) {
            val enchantment: Enchantment = this.handle!!.toBukkit()
            Valid.checkNotNull(enchantment, "Failed to convert " + this + " into a Bukkit class")
            return enchantment
        }
        return null
    }

    /**
     * @param item
     * @return
     */
    fun hasEnchant(item: ItemStack): Boolean {
        return hasEnchantment(item, this)
    }

    /**
     * @param item
     * @param level
     * @return
     */
    fun applyTo(item: ItemStack, level: Int): ItemStack {
        if (this.isAvailable()) {
            val bukkit = this.toBukkit() ?: return item
            val meta: ItemMeta = item.getItemMeta()
            meta.addEnchant(bukkit, level, true)
            item.setItemMeta(meta)
        }
        return item
    }

    // ------------------------------------------------------------------------------------------
    // Overridable methods
    // ------------------------------------------------------------------------------------------
    /**
     * 此附魔可以应用于哪些物品？默认为 ALL
     *
     * @return
     */
    fun getTarget(): SimpleEnchantmentTarget {
        return SimpleEnchantmentTarget.BREAKABLE
    }

    /**
     * 返回稀有度
     *
     * @return
     */
    fun getRarity(): SimpleEnchantmentRarity {
        return SimpleEnchantmentRarity.COMMON
    }

    /**
     * 获取此附魔的所有生效槽位
     *
     * @return
     */
    fun getActiveSlots(): MutableSet<CompEquipmentSlot> {
        return Common.newSet(*CompEquipmentSlot.values())
    }

    /**
     * 此附魔与哪些其他附魔冲突？默认对所有附魔返回 false
     *
     * @param other
     * @return
     */
    fun conflictsWith(other: Enchantment): Boolean {
        return false
    }

    /**
     * 哪些物品可以被附魔？默认对所有物品返回 true
     *
     * @param item
     * @return
     */
    fun canEnchantItem(item: ItemStack): Boolean {
        return true
    }

    /**
     * 获取起始等级，默认为 1
     *
     * @return
     */
    @Deprecated(
        """未使用
	  """
    )
    fun getStartLevel(): Int {
        return 1
    }

    /**
     * 返回给定等级的最低花费
     *
     * @param level
     * @return
     */
    @Deprecated(
        """请使用 {@link #getMinCost()}
	 
	  """
    )
    fun getMinCost(level: Int): Int {
        return this.getMinCost().calculate(level)
    }

    /**
     * 返回给定等级的最低花费
     *
     * @return
     */
    fun getMinCost(): Cost {
        return Cost(1, 1)
    }

    /**
     * 返回在铁砧上的花费
     *
     * @return
     */
    fun getAnvilCost(): Int {
        return 1
    }

    /**
     * 返回给定等级的最高花费
     *
     * @param level
     * @return
     */
    @Deprecated(
        """请使用 {@link #getMaxCost()}
	 
	  """
    )
    fun getMaxCost(level: Int): Int {
        return this.getMaxCost().calculate(level)
    }

    /**
     * 返回给定等级的最高花费
     *
     * @return
     */
    fun getMaxCost(): Cost {
        return Cost(1, 1)
    }

    /**
     * 返回此附魔能否通过村民交易获得，默认为 true
     *
     * @return
     */
    fun isTradeable(): Boolean {
        return true
    }

    /**
     * 返回此附魔能否在附魔台上获得，默认为 true
     *
     * @return
     */
    fun isDiscoverable(): Boolean {
        return true
    }

    /**
     * 获取此附魔是否为宝藏附魔，默认为 false
     *
     * @return
     */
    fun isTreasure(): Boolean {
        return false
    }

    /**
     * 获取此附魔是否为诅咒附魔，默认为 false
     *
     * @return
     */
    fun isCursed(): Boolean {
        return false
    }

    /**
     * 返回此附魔的最高等级
     *
     * @return
     */
    fun getMaxLevel(): Int {
        return this.maxLevel
    }

    /**
     * 返回此附魔的名称
     *
     * @return
     */
    fun getName(): String {
        return this.name
    }

    /**
     * 返回命名空间格式的名称
     *
     * 在 MC 1.13+ 上可使用 new NamespacedKey(SimplePlugin.getInstance(), this.name)) 转换为 [NamespacedKey]。
     *
     * @return
     */
    fun getNamespacedName(): String {
        return this.namespacedName
    }

    /**
     * @param id
     */
    @Deprecated(
        """仅供内部使用
	  """
    )
    fun setLegacyId(id: Int) {
        this.id = id
    }

    /**
     * 用于 1.20.5+ 花费处理的包装类
     */
    class Cost(var0: Int, var1: Int) {
        private val base: Int
        private val perLevel: Int

        init {
            this.base = var0
            this.perLevel = var1
        }

        fun calculate(level: Int): Int {
            return this.base + this.perLevel * (level - 1)
        }

        fun getBase(): Int {
            return this.base
        }

        fun getPerLevel(): Int {
            return this.perLevel
        }

        public override fun equals(o: Any?): Boolean {
            if (o === this) return true
            if (o !is Cost) return false
            val other: Cost =
                o as Cost
            if (this.getBase() != other.getBase()) return false
            if (this.getPerLevel() != other.getPerLevel()) return false
            return true
        }

        public override fun hashCode(): Int {
            val PRIME: Int = 59
            var result: Int = 1
            result = result * PRIME + this.getBase()
            result = result * PRIME + this.getPerLevel()
            return result
        }

        public override fun toString(): String {
            return "SimpleEnchantment.Cost(base=" + this.getBase() + ", perLevel=" + this.getPerLevel() + ")"
        }
    }


    /**
     * 监听并执行 [SimpleEnchantment] 的事件
     */
    @Deprecated("仅供内部使用！")
    class Listener private constructor() : org.bukkit.event.Listener {
        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        fun onEntityDamage(event: EntityDamageByEntityEvent) {
            val damager: Entity = event.getDamager()
            if (damager is LivingEntity) this.execute(
                damager as LivingEntity,
                BiConsumer { enchant, level -> enchant.onDamage(level, damager as LivingEntity, event) })
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
        fun onInteract(event: PlayerInteractEvent) {
            if (!Remain.isInteractEventPrimaryHand(event)) return
            this.execute(event.getPlayer(), BiConsumer { enchant, level -> enchant.onInteract(level, event) })
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        fun onBreakBlock(event: BlockBreakEvent) {
            this.execute(event.getPlayer(), BiConsumer { enchant, level -> enchant.onBreakBlock(level, event) })
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        fun onShoot(event: ProjectileLaunchEvent) {
            try {
                val projectileSource: ProjectileSource? = event.getEntity().getShooter()
                if (projectileSource is LivingEntity) {
                    val shooter: LivingEntity = projectileSource as LivingEntity
                    this.execute(shooter, BiConsumer { enchant, level -> enchant.onShoot(level, shooter, event) })
                    EntityUtil.trackHit(
                        event.getEntity(),
                        { hitEvent ->
                            this.execute(
                                shooter,
                                BiConsumer { enchant, level -> enchant.onHit(level, shooter, hitEvent) })
                        })
                }
            } catch (ex: NoSuchMethodError) {
                if (MinecraftVersion.atLeast(V.v1_4)) ex.printStackTrace()
            }
        }

        private fun execute(
            source: LivingEntity,
            executer: BiConsumer<SimpleEnchantment, Int>
        ) {
            try {
                val hand: ItemStack? =
                    if (source is Player) (source as Player).getItemInHand() else source.getEquipment()?.getItemInHand()
                if (hand != null) for (e in findEnchantments(hand)
                    .entries) executer.accept(e.key, e.value)
            } catch (ex: NoSuchMethodError) {
                if (Remain.hasItemMeta()) ex.printStackTrace()
            }
        }

        companion object {
            private val instance: Listener =
                Listener()

            @JvmStatic
            fun getInstance(): Listener {
                return instance
            }
        }
    }

    companion object {
        /*
	 * Cached for performance reasons
	 */
        private val hasNamespacedKeys: Boolean = MinecraftVersion.atLeast(V.v1_13)

        /**
         * 用于匹配命名空间的模式
         */
        private val VALID_NAMESPACE: Pattern = Pattern.compile("[a-z0-9._-]+")

        /**
         * 假附魔描述的默认前缀
         */
        private val FO_ENCHANT_PREFIX: String = "&r&7"

        /**
         * 按命名空间键注册的自定义附魔。
         */
        private val registeredEnchantments: StrictSet<SimpleEnchantment> = StrictSet()

        /**
         * 用于包装自定义附魔而实例化的类。
         */
        private var handleClass: Class<out NmsEnchant>? = null
        // ------------------------------------------------------------------------------------------
        // Static
        // ------------------------------------------------------------------------------------------
        /**
         * 注册一个兼容的 NMS 类来处理附魔
         *
         * @param handleClass
         */
        @JvmStatic
        fun registerEnchantmentHandle(handleClass: Class<out NmsEnchant>) {
            Remain.unfreezeEnchantRegistry()
            Companion.handleClass = handleClass
        }

        /**
         * 返回给定物品上的附魔及其等级的映射
         *
         * @param item
         * @return
         */
        @JvmStatic
        fun findEnchantments(item: ItemStack): MutableMap<SimpleEnchantment, Int> {
            val map: MutableMap<SimpleEnchantment, Int> = HashMap()
            if (item == null) return map
            val vanilla: MutableMap<Enchantment, Int>
            try {
                vanilla = if (item.hasItemMeta()) item.getItemMeta().getEnchants() else HashMap()
            } catch (err: NoSuchMethodError) {
                if (Remain.hasItemMeta()) err.printStackTrace()
                return map
            } catch (ex: NullPointerException) {
                // Caused if any associated enchant is null, probably by a third party plugin
                return map
            }
            for (entry in vanilla.entries) {
                val enchantment: Enchantment = entry.key
                val level: Int = entry.value
                val simpleEnchantment: SimpleEnchantment? =
                    fromBukkit(enchantment)
                if (simpleEnchantment != null) map.put(simpleEnchantment, level)
            }
            return map
        }

        /**
         * 若物品带有我们的自定义附魔则返回 true
         *
         * @param item
         * @param simpleEnchantment
         * @return
         */
        @JvmStatic
        fun hasEnchantment(
            item: ItemStack,
            simpleEnchantment: SimpleEnchantment
        ): Boolean {
            if (simpleEnchantment == null) {
                throw NullPointerException("simpleEnchantment is marked non-null but is null")
            }
            if (item == null) return false
            val vanilla: MutableMap<Enchantment, Int>
            try {
                vanilla = if (item.hasItemMeta()) item.getItemMeta().getEnchants() else HashMap()
            } catch (err: NoSuchMethodError) {
                if (Remain.hasItemMeta()) err.printStackTrace()
                return false
            } catch (ex: NullPointerException) {
                return false
            }
            for (entry in vanilla.entries) {
                val enchantment: Enchantment = entry.key
                val otherSimpleEnchantment: SimpleEnchantment? =
                    fromBukkit(enchantment)
                if (otherSimpleEnchantment != null && otherSimpleEnchantment.getNamespacedName()
                        .equals(simpleEnchantment.getNamespacedName())
                ) return true
            }
            return false
        }

        /**
         * 由于 Minecraft 客户端无法显示自定义附魔，我们必须手动添加描述。
         *
         * 此方法会在客户端尝试复制物品时，移除给定物品上的假附魔描述。
         *
         * @param item
         * @return 修改后的物品；若物品未被修改（未找到附魔）则为 null
         */
        @Deprecated("仅供内部使用")
        @JvmStatic
        fun removeEnchantmentLores(item: ItemStack): ItemStack? {
            if (!item.hasItemMeta()) return null
            val meta: ItemMeta = item.getItemMeta()
            if (meta != null && meta.hasLore()) {
                val enchants: MutableMap<Enchantment, Int> = item.getEnchantments()
                val storedEnchants: MutableMap<Enchantment, Int>? =
                    if (meta is EnchantmentStorageMeta) (meta as EnchantmentStorageMeta).getStoredEnchants() else null
                if (enchants.isEmpty() && (storedEnchants == null || storedEnchants.isEmpty())) return null
                val lore: MutableList<String> = meta.getLore() ?: return null
                val newLore: MutableList<String> = ArrayList(lore.size)
                var foEnchanted: Boolean = false
                val colorLess: MutableList<String?> = ArrayList()
                try {
                    for (entry in enchants.entries) {
                        val enchantment: Enchantment = entry.key
                        val simpleEnchantment: SimpleEnchantment? =
                            fromBukkit(enchantment)
                        if (simpleEnchantment != null) {
                            val loreLine: String = simpleEnchantment.getLore(entry.value)
                            if (loreLine != null && !loreLine.isEmpty()) colorLess.add(
                                ChatColor.stripColor(
                                    Common.colorize(
                                        loreLine
                                    )
                                )
                            )
                        }
                    }
                    if (storedEnchants != null) for (entry in storedEnchants.entries) {
                        val storedEnchantment: Enchantment = entry.key
                        val simpleEnchantment: SimpleEnchantment? =
                            fromBukkit(storedEnchantment)
                        if (simpleEnchantment != null) {
                            val loreLine: String = simpleEnchantment.getLore(entry.value)
                            if (loreLine != null && !loreLine.isEmpty()) colorLess.add(
                                ChatColor.stripColor(
                                    Common.colorize(
                                        loreLine
                                    )
                                )
                            )
                        }
                    }
                } catch (ex: NullPointerException) {
                }
                // Some weird problem in third party plugin
                for (line in lore) {
                    if (colorLess.contains(ChatColor.stripColor(Common.colorize(line)))) {
                        foEnchanted = true
                    } else {
                        newLore.add(line)
                    }
                }
                if (!foEnchanted) return null
                meta.setLore(newLore)
                item.setItemMeta(meta)
                return item
            }
            return null
        }

        /**
         * 由于 Minecraft 客户端无法显示自定义附魔，我们必须手动添加描述。
         *
         * 此方法会在给定物品上不存在假附魔描述时添加它。
         *
         * @param item
         * @return 修改后的物品；若物品未被修改（未找到附魔）则为 null
         */
        @Deprecated("仅供内部使用")
        @JvmStatic
        fun addEnchantmentLores(item: ItemStack): ItemStack? {
            val customEnchants: MutableList<String> = ArrayList()
            // Fill in our enchants
            try {
                for (entry in item.getEnchantments().entries) {
                    val enchantment: Enchantment = entry.key
                    val simpleEnchantment: SimpleEnchantment? =
                        fromBukkit(enchantment)
                    if (simpleEnchantment != null) {
                        val lore: String = simpleEnchantment.getLore(entry.value)
                        if (lore != null && !lore.isEmpty()) customEnchants.add(Common.colorize(FO_ENCHANT_PREFIX + lore))
                    }
                }
                if (Remain.hasItemMeta() && item.hasItemMeta()) {
                    val meta: ItemMeta = item.getItemMeta()
                    if (meta is EnchantmentStorageMeta) {
                        for (entry in (meta as EnchantmentStorageMeta).getStoredEnchants().entries) {
                            val enchantment: Enchantment = entry.key
                            val simpleEnchantment: SimpleEnchantment? =
                                fromBukkit(enchantment)
                            if (simpleEnchantment != null) {
                                val lore: String = simpleEnchantment.getLore(entry.value)
                                if (lore != null && !lore.isEmpty()) customEnchants.add(Common.colorize(
                                    FO_ENCHANT_PREFIX + lore))
                            }
                        }
                    }
                }
            } catch (ex: NullPointerException) {
            }
            // Some weird problem in third party plugin
            if (!customEnchants.isEmpty()) {
                val meta: ItemMeta =
                    if (Remain.hasItemMeta() && item.hasItemMeta()) item.getItemMeta() else Bukkit.getItemFactory()
                        .getItemMeta(item.getType())
                val originalLore: MutableList<String> =
                    if (meta.hasLore()) meta.getLore() ?: ArrayList<String>() else ArrayList<String>()
                val finalLore: MutableList<String> = ArrayList()
                val colorlessOriginals: MutableList<String?> = ArrayList()
                for (original in originalLore) colorlessOriginals.add(ChatColor.stripColor(Common.colorize(original)))
                // Place our enchants
                for (customEnchant in customEnchants) {
                    val colorlessEnchant: String? = ChatColor.stripColor(Common.colorize(customEnchant))
                    if (!colorlessOriginals.contains(colorlessEnchant)) finalLore.add(customEnchant)
                }
                // Place the original lore at the bottom
                finalLore.addAll(originalLore)
                // Set the lore
                meta.setLore(finalLore)
                // Update the item stack
                item.setItemMeta(meta)
                return item
            }
            return null
        }

        private fun fromBukkit(bukkitEnchantment: Enchantment): SimpleEnchantment? {
            if (hasNamespacedKeys) {
                val key: String = bukkitEnchantment.getKey().getNamespace() + ":" + bukkitEnchantment.getKey().getKey()
                for (simpleEnchantment in registeredEnchantments) if (simpleEnchantment.namespacedNameWithPrefix.equals(
                        key
                    )
                ) return simpleEnchantment
            } else {
                val name: String = bukkitEnchantment.getName()
                for (simpleEnchantment in registeredEnchantments) if (simpleEnchantment.name.equals(
                        name
                    )
                ) return simpleEnchantment
                try {
                    val id: Int = ReflectionUtil.invoke("getId", bukkitEnchantment)
                    for (simpleEnchantment in registeredEnchantments) if (simpleEnchantment.id == id) return simpleEnchantment
                } catch (t: Throwable) {
                }
                // Unsupported, very old MC
            }
            return null
        }


        /**
         * 用于包装自定义附魔而实例化的类。
         */
        @JvmStatic
        fun getHandleClass(): Class<out NmsEnchant>? {
            return handleClass
        }
    }
}
