package top.brmc.devlib.remain

import top.brmc.devlib.ReflectionUtil.getNMSClass
import java.io.File
import java.io.InputStream
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.ArrayList
import java.util.Arrays
import java.util.HashSet
import java.util.IdentityHashMap
import java.util.UUID
import java.util.function.Consumer
import java.util.function.Function
import java.util.regex.Matcher
import java.util.regex.Pattern
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.GameRule
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.OfflinePlayer
import org.bukkit.Statistic
import org.bukkit.Statistic.Type
import org.bukkit.World
import org.bukkit.advancement.Advancement
import org.bukkit.advancement.AdvancementProgress
import org.bukkit.block.Biome
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.block.BlockState
import org.bukkit.block.Chest
import org.bukkit.block.Sign
import org.bukkit.block.data.type.Bed
import org.bukkit.command.Command
import org.bukkit.command.CommandMap
import org.bukkit.command.CommandSender
import org.bukkit.command.PluginCommand
import org.bukkit.command.SimpleCommandMap
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.conversations.ConversationContext
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.FallingBlock
import org.bukkit.entity.Item
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryEvent
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.PlayerInventory
import org.bukkit.plugin.Plugin
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.potion.PotionType
import org.bukkit.scoreboard.Objective
import org.bukkit.scoreboard.Score
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.ItemUtil
import top.brmc.devlib.MathUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.RandomUtil
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.ReflectionUtil.ReflectionException
import top.brmc.devlib.TimeUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.constants.FoConstants
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.UUIDToNameConverter
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.internal.BossBarInternals
import top.brmc.devlib.remain.internal.ChatInternals
import top.brmc.devlib.remain.nbt.NBTEntity
import com.google.gson.Gson
import com.google.gson.JsonObject
import net.md_5.bungee.api.ChatMessageType
import net.md_5.bungee.api.chat.BaseComponent
import net.md_5.bungee.api.chat.TextComponent
import net.md_5.bungee.chat.ComponentSerializer
import java.io.Reader
import org.bukkit.Particle
import org.bukkit.Server
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.meta.BookMeta
import org.bukkit.inventory.meta.PotionMeta
import org.bukkit.configuration.MemorySection

/**
 * 我们主要的跨版本兼容类。
 *
 * 在这里查找各种方法，让你的插件
 * 兼容从 MC 1.8.8 到最新的版本。
 */
object Remain {
    /**
     * 用于匹配编码后 HEX 颜色 &x&F&F&F&F&F&F 的正则
     */
    private val RGB_HEX_ENCODED_REGEX: Pattern = Pattern.compile("(?i)(§x)((§[0-9A-F]){6})")

    /**
     * Google Json 实例
     */
    private val gson: Gson = Gson()

    /**
     * NMS 的完整包名。
     */
    private val NMS: String = "net.minecraft.server"

    /**
     * Craftbukkit 的包名。
     */
    private val CRAFTBUKKIT: String = "org.bukkit.craftbukkit"
    // ----------------------------------------------------------------------------------------------------
    // Methods below
    // ----------------------------------------------------------------------------------------------------
    /**
     * 为提高性能而在此存储的获取玩家方法
     */
    private var getPlayersMethod: Method? = null

    /**
     * 为提高性能而在此存储的获取玩家生命值方法
     */
    private var getHealthMethod: Method? = null

    /**
     * CraftPlayer.getHandle 方法
     */
    private var getHandle: Method? = null

    /**
     * EntityPlayer.playerConnection 方法
     */
    private var fieldPlayerConnection: Field? = null

    /**
     * 在旧版 MC 上获取实体是否无敌
     */
    private var fieldEntityInvulnerable: Field? = null

    /**
     * PlayerConnection.sendPacket 方法
     */
    private var sendPacket: Method? = null
    // ----------------------------------------------------------------------------------------------------
    // Flags below
    // ----------------------------------------------------------------------------------------------------
    /**
     * 当前服务器版本获取的玩家列表是否为集合？
     */
    private var isGetPlayersCollection: Boolean = false

    /**
     * 当前服务器版本获取的玩家生命值是否为 double？
     */
    private var isGetHealthDouble: Boolean = false

    /**
     * 当前服务器版本是否支持发送 fadeIn、stay 和 fadeOut 参数的标题 API？
     */
    private var hasExtendedPlayerTitleAPI: Boolean = false

    /**
     * 当前服务器版本是否支持粒子 API？
     */
    private var hasParticleAPI: Boolean = true

    /**
     * 当前服务器版本是否支持原生计分板 API？
     */
    private var newScoreboardAPI: Boolean = true

    /**
     * 当前服务器版本是否支持书本事件？
     */
    private var hasBookEvent: Boolean = true

    /**
     * 当前服务器版本是否支持获取背包位置？
     */
    private var hasInventoryLocation: Boolean = true

    /**
     * 当前服务器版本是否支持永久计分板标签？
     */
    private var hasScoreboardTags: Boolean = true

    /**
     * 当前服务器版本是否支持刷怪蛋元数据？
     */
    private var hasSpawnEggMeta: Boolean = true

    /**
     * 当前服务器版本是否支持进度？
     */
    private var hasAdvancements: Boolean = true

    /**
     * 能否调用 [YamlConfiguration.load]
     */
    private var hasYamlReaderLoad: Boolean = true

    /**
     * 是否存在 org/bukkit/inventory/meta/ItemMeta 类？MC 1.4.7+
     */
    private var hasItemMeta: Boolean = true

    /**
     * 返回 [Entity.addPassenger] 方法是否可用。
     */
    private var hasAddPassenger: Boolean = true

    /**
     * 若存在过于复杂的 io.papermc.paper.event.player.AsyncChatEvent 则返回 true
     */
    private var hasAdventureChatEvent: Boolean = true

    /**
     * 若 PlayerInventory 类有 getExtraContents 方法则返回 true
     */
    private var hasPlayerExtraInventoryContent: Boolean = true

    /**
     * 若 Player 有 openSign 方法则返回 true。
     */
    private var hasPlayerOpenSignMethod: Boolean = true
    /*Player*/
    /**
     * 为旧版 MC 存储玩家冷却时间
     */
    private val cooldowns: StrictMap<UUID, StrictMap<Material, Int>> = StrictMap()

    /**
     * 内部私有的节路径数据类
     */
    private var sectionPathDataClass: Class<*>? = null

    /**
     * server.properties 中的 server-name（新版 Minecraft 已缺失，因此我们需要重新添加回来）
     */
    private var serverName: String? = null

    /**
     * 若运行在 Paper 上则返回 true
     */
    private var isPaper: Boolean = false

    /**
     * 若这是 Folia 服务器则返回 true
     */
    private var isFolia: Boolean = false

    /**
     * 若此服务器是 Thermos 则返回 true
     */
    private var isThermos: Boolean = false

    /**
     * 若运行在 Mojang 重映射的服务器上则返回 true
     */
    private var isUsingMojangMappings: Boolean = false

    /**
     * 必须在你的插件中手动解冻，解决 https://github.com/kangarko/ChatControl-Red/issues/2662
     */
    private var enchantRegistryUnfrozen: Boolean = false

    /**
     * Bukkit 1.4 至 1.20.4 中使用的安全 NMS 前缀。
     */
    @Deprecated("仅供内部使用，在 Minecraft 1.20.5 及更高版本上已不再需要")
    private var nmsVersion: String = ""

    /**
     * 在设置插件时自动初始化所有字段和方法
     */
    init {
        // Initialize safeguard prefix first
        run {
            val packageName: String =
                if (Bukkit.getServer() == null) "" else Bukkit.getServer().javaClass.getPackage().getName()
            val curr: String = packageName.substring(packageName.lastIndexOf('.') + 1)
            nmsVersion =
                if (!"craftbukkit".equals(curr) && !"".equals(packageName)) curr else ""
        }
        val atLeast1_4: Boolean = MinecraftVersion.atLeast(V.v1_4)
        try {
            Class.forName("net.md_5.bungee.chat.ComponentSerializer")
        } catch (ex: Throwable) {
            throw FoException("Your server " + Bukkit.getName() + " lacks libraries required for " + SimplePlugin.getNamed() + " to run. Install BungeeChatAPI from: https://mineacademy.org/plugins#misc")
        }
        try {
            Class.forName("co.aikar.timings.Timing")
            isPaper = true
        } catch (e: Throwable) {
        }
        isFolia =
            ReflectionUtil.isClassAvailable("io.papermc.paper.threadedregions.RegionizedServer")
        try {
            Class.forName("thermos.ThermosRemapper")
            isThermos = true
        } catch (tt: Throwable) {
        }
        try {
            Class.forName("net.minecraft.server.level.ServerPlayer")
            isUsingMojangMappings = true
        } catch (ex: ClassNotFoundException) {
        }
        try {
            World::class.java.getMethod(
                "spawnParticle",
                Particle::class.java,
                Location::class.java,
                Int::class.javaPrimitiveType!!
            )
        } catch (ex: Throwable) {
            hasParticleAPI = false
        }
        try {
            Objective::class.java.getMethod("getScore", String::class.java)
        } catch (e: Throwable) {
            newScoreboardAPI = false
        }
        try {
            Class.forName("org.bukkit.event.player.PlayerEditBookEvent").getName()
        } catch (ex: Throwable) {
            hasBookEvent = false
        }
        try {
            Inventory::class.java.getMethod("getLocation")
        } catch (ex: Throwable) {
            hasInventoryLocation = false
        }
        try {
            Entity::class.java.getMethod("getScoreboardTags")
        } catch (ex: Throwable) {
            hasScoreboardTags = false
        }
        try {
            Class.forName("org.bukkit.inventory.meta.SpawnEggMeta")
        } catch (err: Throwable) {
            hasSpawnEggMeta = false
        }
        try {
            Class.forName("org.bukkit.advancement.Advancement")
            Class.forName("org.bukkit.NamespacedKey")
        } catch (err: Throwable) {
            hasAdvancements = false
        }
        try {
            YamlConfiguration::class.java.getMethod("load", Reader::class.java)
        } catch (err: Throwable) {
            hasYamlReaderLoad = false
        }
        try {
            ItemStack::class.java.getMethod("getItemMeta")
        } catch (ex: Throwable) {
            hasItemMeta = false
        }
        try {
            Entity::class.java.getMethod("addPassenger", Entity::class.java)
        } catch (ex: Throwable) {
            hasAddPassenger = false
        }
        try {
            Class.forName("io.papermc.paper.event.player.AsyncChatEvent")
        } catch (t: Throwable) {
            hasAdventureChatEvent = false
        }
        val getExtraContents: Method? = ReflectionUtil.getMethod(PlayerInventory::class.java, "getExtraContents")
        if (getExtraContents == null) hasPlayerExtraInventoryContent = false
        try {
            sectionPathDataClass =
                ReflectionUtil.lookupClass<Any>("org.bukkit.configuration.SectionPathData")
        } catch (ex: Throwable) {
        }
        try {
            Player::class.java.getMethod("openSign", Sign::class.java)
        } catch (ex: Throwable) {
            hasPlayerOpenSignMethod = false
        }
        try {
            getPlayersMethod = Bukkit::class.java.getMethod("getOnlinePlayers")
            isGetPlayersCollection =
                getPlayersMethod!!.getReturnType() === Collection::class.java
            getHealthMethod = LivingEntity::class.java.getMethod("getHealth")
            isGetHealthDouble =
                getHealthMethod!!.getReturnType() === Double::class.javaPrimitiveType!!
            hasExtendedPlayerTitleAPI = MinecraftVersion.atLeast(V.v1_11)
            CompParticle.CRIT.javaClass
            ChatInternals.init()
            getHandle =
                getOBCClass("entity.CraftPlayer").getMethod("getHandle")
            if (MinecraftVersion.atLeast(V.v1_21)) fieldPlayerConnection =
                ReflectionUtil.lookupClass<Any>("net.minecraft.server.level.ServerPlayer").getField("connection")
            else fieldPlayerConnection =
                getNMSClass("EntityPlayer", "net.minecraft.server.level.EntityPlayer")
                    .getField(if (MinecraftVersion.atLeast(V.v1_20)) "c" else if (MinecraftVersion.atLeast(V.v1_17)) "b" else if (atLeast1_4) "playerConnection" else "netServerHandler")
            if (MinecraftVersion.atLeast(V.v1_21)) sendPacket =
                ReflectionUtil.lookupClass<Any>("net.minecraft.server.network.ServerCommonPacketListenerImpl")
                    .getMethod("send", ReflectionUtil.lookupClass<Any>("net.minecraft.network.protocol.Packet"))
            else sendPacket = getNMSClass(
                if (atLeast1_4) "PlayerConnection" else "NetServerHandler",
                "net.minecraft.server.network.PlayerConnection"
            ).getMethod(
                if (MinecraftVersion.atLeast(V.v1_18)) "a" else "sendPacket",
                getNMSClass("Packet", "net.minecraft.network.protocol.Packet")
            )
            if (MinecraftVersion.olderThan(V.v1_12)) try {
                fieldEntityInvulnerable =
                    ReflectionUtil.getNMSClass("Entity").getDeclaredField("invulnerable")
                fieldEntityInvulnerable!!.setAccessible(true)
            } catch (t: Throwable) {
            }
        } catch (t: Throwable) {
            if (!isThermos && !isUsingMojangMappings && MinecraftVersion.atLeast(
                    V.v1_7
                )
            ) {
                Bukkit.getLogger().warning("Unable to setup reflection. Plugin will partially function.")
                Bukkit.getLogger()
                    .warning("Ignore this if using Cauldron. Otherwise report the errors below to the developers of " + SimplePlugin.getNamed() + ".")
                t.printStackTrace()
            }
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // Various server functions
    // ----------------------------------------------------------------------------------------------------
    /**
     * 返回 Minecraft 的 World 类
     *
     * @param world
     * @return
     */
    @JvmStatic
    fun getHandleWorld(world: World): Any {
        val handle: Method? = ReflectionUtil.getMethod(world.javaClass, "getHandle")
        Valid.checkNotNull(handle, "Cannot call getHandle() for " + world.javaClass + " (" + world + ")")
        return ReflectionUtil.invoke(handle!!, world)
    }

    /**
     * 返回 Minecraft 的 Entity 类
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun getHandleEntity(entity: Any): Any {
        val methodName: String = if (entity is BlockState) "getTileEntity" else "getHandle"
        val handle: Method? = ReflectionUtil.getMethod(entity.javaClass, methodName)
        Valid.checkNotNull(handle, "Cannot call " + methodName + "() for " + entity.javaClass + " (" + entity + ")")
        return ReflectionUtil.invoke(handle!!, entity)
    }

    /**
     * 获取服务器句柄
     *
     * @return
     */
    @JvmStatic
    fun getHandleServer(): Any {
        val server: Server = Bukkit.getServer()
        val handle: Method? = ReflectionUtil.getMethod(server.javaClass, "getServer")
        Valid.checkNotNull(handle, "Cannot call getServer() for " + server.javaClass + " (" + server + ")")
        return ReflectionUtil.invoke(handle!!, server)
    }

    /**
     * 若正在运行 1.8 协议 hack 则返回 true
     *
     * @return
     */
    @JvmStatic
    fun isProtocol18Hack(): Boolean {
        if (MinecraftVersion.newerThan(V.v1_9)) return false
        try {
            getNMSClass("PacketPlayOutEntityTeleport", "N/A").getConstructor(
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Byte::class.javaPrimitiveType!!,
                Byte::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!
            )
        } catch (t: Throwable) {
            return false
        }
        return true
    }

    /**
     * 高级：向玩家发送数据包
     *
     * @param player 玩家
     * @param packet 数据包
     */
    @JvmStatic
    fun sendPacket(player: Player, packet: Any) {
        try {
            val playerConnection: Any? = getPlayerConnection(player)
            if (playerConnection != null) sendPacket!!.invoke(playerConnection, packet)
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(
                ex,
                "Error sending packet " + packet.javaClass + " to player " + player.getName()
            )
        }
    }

    /**
     * 返回 NMS 中 EntityPlayer 的 playerConnection 字段
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getPlayerConnection(player: Player): Any? {
        if (getHandle == null || fieldPlayerConnection == null || sendPacket == null) {
            Common.log("Cannot get player connection on your server sofware (known to be broken on Cauldron).")
            return null
        }
        try {
            val handle: Any = getHandle!!.invoke(player)
            val playerConnection: Any = fieldPlayerConnection!!.get(handle)
            return playerConnection
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(ex, "Error getting player connection for player " + player.getName())
        }
    }

    /**
     * 返回接收实体类型的 World#isEnabled() 方法
     *
     * @return
     */
    @JvmStatic
    fun getIsEnabledFeatureWorldMethod(): Method? {
        val hasFeatureClass: Boolean =
            ReflectionUtil.isClassAvailable("io.papermc.paper.world.flag.FeatureDependant") && ReflectionUtil.isClassAvailable(
                "io.papermc.paper.world.flag.FeatureFlagSetHolder"
            )
        if (hasFeatureClass) {
            val featureFlagSetHolderClass: Class<*> =
                ReflectionUtil.lookupClass<Any>("io.papermc.paper.world.flag.FeatureFlagSetHolder")
            val featureDependent: Class<*> = ReflectionUtil.lookupClass<Any>("io.papermc.paper.world.flag.FeatureDependant")
            return ReflectionUtil.getMethod(featureFlagSetHolderClass, "isEnabled", featureDependent)
        }
        return null
    }

    // ----------------------------------------------------------------------------------------------------
    // Compatibility methods below
    // ----------------------------------------------------------------------------------------------------
    /**
     * 返回实体的生命值
     *
     * @param entity 实体
     * @return 生命值
     */
    @JvmStatic
    fun getHealth(entity: LivingEntity): Int {
        return if (isGetHealthDouble) entity.getHealth() as Int else getHealhLegacy(
            entity
        )
    }

    /**
     * 返回实体的最大生命值
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun getMaxHealth(entity: LivingEntity): Int {
        return if (isGetHealthDouble) entity.getMaxHealth() as Int else getMaxHealhLegacy(
            entity
        )
    }

    /**
     * 返回所有在线玩家
     *
     * @return 在线玩家
     */
    @JvmStatic
    fun getOnlinePlayers(): MutableCollection<out Player> {
        return if (isGetPlayersCollection) Bukkit.getOnlinePlayers() else Arrays.asList(
            *getPlayersLegacy()
        )
    }

    /**
     * 返回玩家的视距
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getViewDistance(player: Player): Int {
        try {
            return player.getClientViewDistance()
        } catch (err: NoSuchMethodError) {
            val getViewDistance: Method? = ReflectionUtil.getMethod(player.spigot().javaClass, "getViewDistance")
            return ReflectionUtil.invoke(getViewDistance!!, player.spigot())
        }
    }

    /**
     * 在给定方块位置生成下落方块
     *
     * @param block
     * @return
     */
    @JvmStatic
    fun spawnFallingBlock(block: Block): FallingBlock? {
        return spawnFallingBlock(
            block.getLocation().add(0.5, 0.0, 0.5),  /* fix alignment */block.getType(), block.getData()
        )
    }

    /**
     * 在该位置生成下落方块
     *
     * @param loc
     * @param block
     * @return
     */
    @JvmStatic
    fun spawnFallingBlock(loc: Location, block: Block): FallingBlock? {
        if (MinecraftVersion.atLeast(V.v1_13)) return loc.getWorld().spawnFallingBlock(loc, block.getBlockData())
        else try {
            return loc.getWorld().javaClass.getMethod(
                "spawnFallingBlock",
                Location::class.java,
                Int::class.javaPrimitiveType!!,
                Byte::class.javaPrimitiveType!!
            ).invoke(loc.getWorld(), loc, ReflectionUtil.invoke("getTypeId", block), block.getData()) as FallingBlock
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    /**
     * 生成下落方块
     *
     * @param loc
     * @param material
     * @return
     */
    @JvmStatic
    fun spawnFallingBlock(loc: Location, material: Material): FallingBlock? {
        return spawnFallingBlock(loc, material, 0.toByte())
    }

    /**
     * 生成下落方块。
     *
     * @param loc
     * @param material
     * @param data
     * @return
     */
    @JvmStatic
    fun spawnFallingBlock(loc: Location, material: Material, data: Byte): FallingBlock? {
        if (MinecraftVersion.atLeast(V.v1_13)) return loc.getWorld().spawnFallingBlock(loc, material, data)
        else try {
            return loc.getWorld().javaClass.getMethod(
                "spawnFallingBlock",
                Location::class.java,
                Int::class.javaPrimitiveType!!,
                Byte::class.javaPrimitiveType!!
            ).invoke(loc.getWorld(), loc, material.getId(), data) as FallingBlock
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    /**
     * 尝试掉落物品，并允许在其生成之前为物品
     * 应用属性
     *
     * @param location
     * @param item
     * @param modifier
     * @return 物品
     */
    @Deprecated("请使用 {@link EntityUtil#dropItem(Location, ItemStack, Consumer)}")
    @JvmStatic
    fun spawnItem(location: Location, item: ItemStack, modifier: Consumer<Item>): Item? {
        try {
            val nmsWorldClass: Class<*> =
                getNMSClass("World", "net.minecraft.world.level.World")
            val nmsStackClass: Class<*> =
                getNMSClass("ItemStack", "net.minecraft.world.item.ItemStack")
            val nmsEntityClass: Class<*> =
                getNMSClass("Entity", "net.minecraft.world.entity.Entity")
            val nmsItemClass: Class<*> =
                getNMSClass("EntityItem", "net.minecraft.world.entity.item.EntityItem")
            val entityConstructor: Constructor<*> = nmsItemClass.getConstructor(
                nmsWorldClass,
                Double::class.javaPrimitiveType!!,
                Double::class.javaPrimitiveType!!,
                Double::class.javaPrimitiveType!!,
                nmsStackClass
            )
            val nmsWorld: Any = location.getWorld().javaClass.getMethod("getHandle").invoke(location.getWorld())
            val asNmsCopy: Method = getOBCClass("inventory.CraftItemStack")
                .getMethod("asNMSCopy", ItemStack::class.java)
            val nmsEntity: Any = entityConstructor.newInstance(
                nmsWorld,
                location.getX(),
                location.getY(),
                location.getZ(),
                asNmsCopy.invoke(null, item)
            )
            val craftItemClass: Class<*> = getOBCClass("entity.CraftItem")
            val craftServerClass: Class<*> = getOBCClass("CraftServer")
            val bukkitItem: Any =
                craftItemClass.getConstructor(craftServerClass, nmsItemClass).newInstance(Bukkit.getServer(), nmsEntity)
            Valid.checkBoolean(
                bukkitItem is Item,
                "Failed to make an dropped item, got " + bukkitItem.javaClass.getSimpleName()
            )
            // Default delay to 750ms
            try {
                (bukkitItem as Item).setPickupDelay(15)
            } catch (t: Throwable) {
            }
            // unsupported
            if (modifier != null) modifier.accept(bukkitItem as Item)
            run {
                // add to the world + call event
                val addEntity: Method =
                    location.getWorld().javaClass.getMethod("addEntity", nmsEntityClass, SpawnReason::class.java)
                addEntity.invoke(location.getWorld(), nmsEntity, SpawnReason.CUSTOM)
            }
            return bukkitItem as Item
        } catch (ex: ReflectiveOperationException) {
            Common.error(ex, "Error spawning item " + item.getType() + " at " + location)
            return null
        }
    }

    /**
     * 返回给定物品堆的 NMS 副本
     *
     * @param itemStack
     * @return
     */
    @JvmStatic
    fun asNMSCopy(itemStack: ItemStack): Any? {
        try {
            val asNmsCopy: Method = getOBCClass("inventory.CraftItemStack")
                .getMethod("asNMSCopy", ItemStack::class.java)
            return asNmsCopy.invoke(null, itemStack)
        } catch (ex: ReflectiveOperationException) {
            Common.throwError(ex, "Unable to convert item to NMS item: " + itemStack)
            return null
        }
    }

    /**
     * 设置世界中某个方块的数据值。
     *
     * @param block
     * @param data
     */
    @JvmStatic
    fun setData(block: Block, data: Int) {
        try {
            Block::class.java.getMethod("setData", Byte::class.javaPrimitiveType!!).invoke(block, data.toByte())
        } catch (ex: NoSuchMethodException) {
            block.setBlockData(Bukkit.getUnsafe().fromLegacy(block.getType(), data.toByte()), true)
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
        }
    }

    /**
     * 设置方块类型及其数据值，并应用物理效果。
     *
     * @param block
     * @param material
     * @param data
     */
    @JvmStatic
    fun setTypeAndData(block: Block, material: Material, data: Byte) {
        val compMaterial: CompMaterial = CompMaterial.fromLegacy(material.name, data.toInt()) ?: return
        setTypeAndData(block, compMaterial)
    }

    /**
     * 设置方块类型及其数据值。
     *
     * @param block
     * @param material
     */
    @JvmStatic
    fun setTypeAndData(block: Block, material: CompMaterial) {
        if (MinecraftVersion.atLeast(V.v1_13)) block.setType(material.getMaterial())
        else try {
            block.javaClass.getMethod(
                "setTypeIdAndData",
                Int::class.javaPrimitiveType!!,
                Byte::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!
            ).invoke(block, material.getId(), material.getData(), true)
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
        }
    }

    /**
     * 尝试在初始方块放置床方块，并在朝向方向放置另一半床头方块
     *
     * 使用 [PlayerUtil.getFacing] 获取玩家所看的方向
     *
     * @param initialLocation
     * @param facing
     */
    @JvmStatic
    fun setBed(initialLocation: Location, facing: BlockFace) {
        setBed(initialLocation.getBlock(), facing)
    }

    /**
     * 尝试在初始方块放置床方块，并在朝向方向放置另一半床头方块
     *
     * 使用 [PlayerUtil.getFacing] 获取玩家所看的方向
     *
     * @param initialBlock
     * @param facing
     */
    @JvmStatic
    fun setBed(initialBlock: Block, facing: BlockFace) {
        var initialBlock: Block = initialBlock
        if (MinecraftVersion.atLeast(V.v1_13)) for (part in Bed.Part.values()) {
            initialBlock.setBlockData(Bukkit.createBlockData(CompMaterial.WHITE_BED.getMaterial(), { data ->
                (data as Bed).setPart(part)
                (data as Bed).setFacing(facing)
            }))
            initialBlock = initialBlock.getRelative(facing.getOppositeFace())
        }
        else {
            initialBlock = initialBlock.getRelative(facing)
            val bedMaterial: Material = Material.valueOf("BED_BLOCK")
            val bedFootBlock: Block = initialBlock.getRelative(facing.getOppositeFace())
            val bedFootState: BlockState = bedFootBlock.getState()
            bedFootState.setType(bedMaterial)
            val bedFootData: org.bukkit.material.Bed = org.bukkit.material.Bed(bedMaterial)
            bedFootData.setHeadOfBed(false)
            bedFootData.setFacingDirection(facing)
            bedFootState.setData(bedFootData)
            bedFootState.update(true)
            val bedHeadState: BlockState = initialBlock.getState()
            bedHeadState.setType(bedMaterial)
            val bedHeadData: org.bukkit.material.Bed = org.bukkit.material.Bed(bedMaterial)
            bedHeadData.setHeadOfBed(true)
            bedHeadData.setFacingDirection(facing)
            bedHeadState.setData(bedHeadData)
            bedHeadState.update(true)
        }
    }

    /**
     * 将 json 字符串转换为旧式带颜色的文本
     *
     * @param json
     * @return
     * @throws InteractiveTextFoundException
     */
    @Throws(InteractiveTextFoundException::class)
    @JvmStatic
    fun toLegacyText(json: String): String {
        return toLegacyText(json, true)
    }

    /**
     * 将 JSON（IChatBaseComponent）格式的聊天消息转换为单行的旧式
     * 带颜色代码的消息。例如 {text:"Hello world",color="red"} 会转换为
     * &cHello world
     * @param json
     *
     * @param denyEvents 若发现悬停/点击事件，是否抛出
     * 异常。
     * @return
     * @throws InteractiveTextFoundException 若发现点击/悬停事件。这类
     * 事件会被移除，因此
     * 包含它们的消息不应被
     * 解包
     */
    @Throws(InteractiveTextFoundException::class)
    @JvmStatic
    fun toLegacyText(json: String, denyEvents: Boolean): String {
        val text: StringBuilder = StringBuilder()
        // Translate options does not want to work well with ChatControl
        if (json.contains("\"translate\"")) return text.append("").toString()
        try {
            for (comp in ComponentSerializer.parse(json)) {
                if ((comp.getHoverEvent() != null || comp.getClickEvent() != null) && denyEvents) throw InteractiveTextFoundException
                text.append(comp.toLegacyText())
            }
        } catch (throwable: Throwable) {
            // Do not catch our own exception
            if (throwable is InteractiveTextFoundException) throw throwable
        }
        return text.toString()
    }

    /**
     * 以 JSON 形式返回给定列表
     *
     * @param list
     * @return
     */
    @JvmStatic
    fun toJson(list: MutableCollection<String>): String {
        return gson.toJson(list)
    }

    /**
     * 将给定 json 转换为列表
     *
     * @param json
     * @return
     */
    @JvmStatic
    fun fromJsonList(json: String): MutableList<String> {
        return gson.fromJson(json, List::class.java) as MutableList<String>
    }

    /**
     * 将带颜色代码的聊天消息转换为 Json 聊天组件，例如 &6Hello
     * world 会转换为 {text:"Hello world",color="gold"}
     * @param message
     * @return
     */
    @JvmStatic
    fun toJson(message: String): String {
        return toJson(*TextComponent.fromLegacyText(message))
    }

    /**
     * 将基础组件转换为 json
     *
     * @param comps
     * @return
     */
    @JvmStatic
    fun toJson(vararg comps: BaseComponent): String {
        var json: String
        try {
            json = ComponentSerializer.toString(comps)
        } catch (t: Throwable) {
            json = Gson().toJson(TextComponent(*comps).toLegacyText())
        }
        return json
    }

    /**
     * 将 [org.bukkit.inventory.ItemStack] 转换为 Json 字符串，
     * 以便通过 [net.md_5.bungee.api.chat.BaseComponent] 发送。
     *
     * @param item 要转换的物品
     * @return 物品的 Json 字符串表示
     */
    @JvmStatic
    fun toJson(item: ItemStack): String {
        if (MinecraftVersion.atLeast(V.v1_4)) {
            // ItemStack methods to get a net.minecraft.server.ItemStack object for serialization
            val craftItemstack: Class<*> = ReflectionUtil.getOBCClass("inventory.CraftItemStack")
            val asNMSCopyMethod: Method? = ReflectionUtil.getMethod(craftItemstack, "asNMSCopy", ItemStack::class.java)
            Valid.checkNotNull(
                asNMSCopyMethod,
                "Unable to find " + craftItemstack + "#asNMSCopy() method for server version " + Bukkit.getBukkitVersion()
            )
            // NMS Method to serialize a net.minecraft.server.ItemStack to a valid Json string
            val nmsItemStack: Class<*> = ReflectionUtil.getNMSClass("ItemStack", "net.minecraft.world.item.ItemStack")
            val nmsItemStackObj: Any = ReflectionUtil.invoke(asNMSCopyMethod!!, null, item)
            if (MinecraftVersion.newerThan(V.v1_20) || (MinecraftVersion.atLeast(V.v1_20) && MinecraftVersion.getSubversion() > 4)) {
                if (isPaper()) {
                    val providerClass: Class<*> =
                        ReflectionUtil.lookupClass<Any>("net.minecraft.core.HolderLookup\$Provider")
                    val saveMethod: Method? = ReflectionUtil.getMethod(nmsItemStack, "saveOptional", providerClass)
                    val registryAccess: Any =
                        ReflectionUtil.invoke("registryAccess", getHandleServer())
                    val compoundTag: Any = ReflectionUtil.invoke(saveMethod!!, nmsItemStackObj, registryAccess)
                    return compoundTag.toString()
                } else  // Spigot has different mappings so we just give up and render the base item
                    return "{Count:" + item.getAmount() + "b,id:\"" + item.getType().getKey().toString() + "\"}"
            } else {
                val nbtTagCompound: Class<*> =
                    ReflectionUtil.getNMSClass("NBTTagCompound", "net.minecraft.nbt.NBTTagCompound")
                val saveItemstackMethod: Method? = ReflectionUtil.getMethod(
                    nmsItemStack,
                    if (MinecraftVersion.equals(V.v1_18) || MinecraftVersion.equals(V.v1_19) || (MinecraftVersion.equals(
                            V.v1_20
                        ) && MinecraftVersion.getSubversion() < 5)
                    ) "b" else "save",
                    nbtTagCompound
                )
                Valid.checkNotNull(
                    saveItemstackMethod,
                    "Unable to find " + nmsItemStack + "#save() method for server version " + Bukkit.getBukkitVersion()
                )
                val nmsNbtTagCompoundObj: Any = ReflectionUtil.instantiate(nbtTagCompound)
                val itemAsJsonObject: Any =
                    ReflectionUtil.invoke(saveItemstackMethod!!, nmsItemStackObj, nmsNbtTagCompoundObj)
                return itemAsJsonObject.toString()
            }
        }
        return item.getType().toString()
    }

    /**
     * 将 json 转换为基础组件数组
     *
     * @param json
     * @return
     */
    @JvmStatic
    fun toComponent(json: String): Array<BaseComponent>? {
        try {
            return ComponentSerializer.parse(json)
        } catch (t: Throwable) {
            Common.throwError(t, "Failed to call toComponent!", "Json: " + json, "Error: %error%")
            return null
        }
    }

    /**
     * 向发送者发送 JSON 组件
     *
     * @param sender
     * @param json
     * @param placeholders
     */
    @JvmStatic
    fun sendJson(sender: CommandSender, json: String, placeholders: SerializedMap) {
        try {
            val components: Array<BaseComponent> = ComponentSerializer.parse(json)
            if (MinecraftVersion.atLeast(V.v1_16)) replaceHexPlaceholders(
                Arrays.asList(
                    *components
                ), placeholders
            )
            sendComponent(sender, components)
        } catch (ex: RuntimeException) {
            Common.error(ex, "Malformed JSON when sending message to " + sender.getName() + " with JSON: " + json)
        }
    }

    /*
	 * A helper Method for MC 1.16+ to partially solve the issue of HEX colors in JSON
	 *
	 * BaseComponent does not support colors when in text, they must be set at the color level
	 */
    private fun replaceHexPlaceholders(components: MutableList<BaseComponent>, placeholders: SerializedMap) {
        for (component in components) {
            if (component is TextComponent) {
                val textComponent: TextComponent = component as TextComponent
                var text: String = textComponent.getText()
                for (entry in placeholders.entrySet()) {
                    var key: String = entry.getKey() ?: ""
                    var value: String = Common.simplify(entry.getValue()!!)
                    // Detect HEX in placeholder
                    val match: Matcher = RGB_HEX_ENCODED_REGEX.matcher(text)
                    while (match.find()) {
                        // Find the color
                        val color: String = "#" + match.group(2).replace(ChatColor.COLOR_CHAR + "", "")
                        // Remove it from chat and bind it to TextComponent instead
                        value = match.replaceAll("")
                        textComponent.setColor(net.md_5.bungee.api.ChatColor.of(color))
                    }
                    key = if (key.get(0) !== '{') "{" + key else key
                    key = if (key.get(key.length - 1) !== '}') key.toString() + "}" else key
                    text = text.replace(key, value)
                    textComponent.setText(text)
                }
            }
            if (component.getExtra() != null) replaceHexPlaceholders(
                component.getExtra(),
                placeholders
            )
            if (component.getHoverEvent() != null) replaceHexPlaceholders(
                Arrays.asList(
                    *component.getHoverEvent().getValue()
                ), placeholders
            )
        }
    }

    /**
     * 向发送者发送 JSON 组件
     *
     * @param sender
     * @param json
     */
    @JvmStatic
    fun sendJson(sender: CommandSender, json: String) {
        try {
            sendComponent(sender, ComponentSerializer.parse(json))
        } catch (t: Throwable) {
            // Silence a bug in md_5's library
            if (t.toString().contains("missing \'text\' property")) return
            Common.throwError(t, "Malformed JSON when sending message to " + sender.getName() + " with JSON: " + json)
        }
    }

    /**
     * 向发送者发送 JSON 组件
     *
     * @param sender
     * @param comps
     */
    @JvmStatic
    fun sendComponent(sender: CommandSender, comps: Any) {
        BungeeChatProvider.sendComponent(sender, comps)
    }

    /**
     * 向玩家发送标题（1.8+），持续三秒
     *
     * @param player
     * @param title
     * @param subtitle
     */
    @JvmStatic
    fun sendTitle(player: Player, title: String, subtitle: String) {
        sendTitle(player, 20, 3 * 20, 20, title, subtitle)
    }

    /**
     * 向玩家发送标题（1.8+），文本会被着色。
     *
     * @param player   玩家
     * @param fadeIn   标题淡入时长（刻）
     * @param stay     标题停留时长（刻）
     * @param fadeOut  淡出时长（刻）
     * @param title    标题，会被着色
     * @param subtitle 副标题，会被着色
     */
    @JvmStatic
    fun sendTitle(
        player: Player,
        fadeIn: Int,
        stay: Int,
        fadeOut: Int,
        title: String,
        subtitle: String
    ) {
        if (MinecraftVersion.newerThan(V.v1_7)) if (hasExtendedPlayerTitleAPI) player.sendTitle(
            Common.colorize(title),
            Common.colorize(subtitle),
            fadeIn,
            stay,
            fadeOut
        )
        else ChatInternals.sendTitleLegacy(player, fadeIn, stay, fadeOut, title, subtitle)
        else {
            Common.tell(player, title)
            Common.tell(player, subtitle)
        }
    }

    /**
     * 重置正在向玩家显示的标题（1.8+）
     *
     * @param player 玩家
     */
    @JvmStatic
    fun resetTitle(player: Player) {
        if (hasExtendedPlayerTitleAPI) player.resetTitle()
        else ChatInternals.resetTitleLegacy(player)
    }

    /**
     * 设置 Tab 列表的页眉和/或页脚。页眉或页脚可以为 null。（1.8+）
     * 文本会被着色。
     *
     * @param player 玩家
     * @param header 页眉
     * @param footer 页脚
     */
    @JvmStatic
    fun sendTablist(player: Player, header: String, footer: String) {
        Valid.checkBoolean(MinecraftVersion.newerThan(V.v1_7), "Sending tab list requires Minecraft 1.8x or newer!")
        if (MinecraftVersion.atLeast(V.v1_13)) player.setPlayerListHeaderFooter(
            Common.colorize(header),
            Common.colorize(footer)
        )
        else ChatInternals.sendTablistLegacy(player, header, footer)
    }

    /**
     * 在玩家生命值和饥饿值栏上方显示消息。（1.8+）文本会
     * 被着色。
     *
     * @param player 玩家
     * @param text   文本
     */
    @JvmStatic
    fun sendActionBar(player: Player, text: String) {
        if (!MinecraftVersion.newerThan(V.v1_7)) {
            Common.tell(player, text)
            return
        }
        try {
            player.spigot().sendMessage(
                ChatMessageType.ACTION_BAR,
                *TextComponent.fromLegacyText(Common.colorize(text))
            )
        } catch (err: NoSuchMethodError) {
            ChatInternals.sendActionBarLegacy(player, text)
        }
    }

    /**
     * 以百分比形式发送 Boss 栏
     *
     * @param player
     * @param message
     * @param percent
     */
    @JvmStatic
    fun sendBossbarPercent(player: Player, message: String, percent: Float) {
        sendBossbarPercent(player, message, percent, null, null)
    }

    /**
     * 以百分比形式发送 Boss 栏
     *
     * @param player
     * @param message
     * @param percent
     * @param color
     * @param style
     */
    @JvmStatic
    fun sendBossbarPercent(
        player: Player,
        message: String,
        percent: Float,
        color: CompBarColor?,
        style: CompBarStyle?
    ) {
        BossBarInternals.getInstance().setMessage(player, message, percent, color, style)
    }

    /**
     * 发送仅持续有限时间的 Boss 栏
     *
     * @param player
     * @param message
     * @param seconds
     */
    @JvmStatic
    fun sendBossbarTimed(player: Player, message: String, seconds: Int) {
        sendBossbarTimed(player, message, seconds, null, null)
    }

    /**
     * 发送仅持续有限时间的 Boss 栏
     *
     * @param player
     * @param message
     * @param seconds
     * @param color
     * @param style
     */
    @JvmStatic
    fun sendBossbarTimed(
        player: Player,
        message: String,
        seconds: Int,
        color: CompBarColor?,
        style: CompBarStyle?
    ) {
        BossBarInternals.getInstance().setMessage(player, message, seconds, color, style)
    }

    /**
     * 尝试移除玩家的 Boss 栏。
     *
     * 仅当你通过此类中的方法渲染它时才有效！
     *
     * @param player
     */
    @JvmStatic
    fun removeBossbar(player: Player) {
        BossBarInternals.getInstance().removeBar(player)
    }

    /**
     * 在给定方块处广播箱子打开动画，
     * 该方块必须是箱子！
     *
     * @param block
     */
    @JvmStatic
    fun sendChestClose(block: Block) {
        sendChestAction(block, 0)
    }

    /**
     * 在给定方块处广播箱子打开动画，
     * 该方块必须是箱子！
     *
     * @param block
     */
    @JvmStatic
    fun sendChestOpen(block: Block) {
        sendChestAction(block, 1)
    }

    /*
	 * A helper method
	 */
    private fun sendChestAction(block: Block, action: Int) {
        val state: BlockState = block.getState()
        Valid.checkBoolean(state is Chest, "You can only send chest action packet for chests not " + block)
        try {
            if (action == 1) (state as Chest).open()
            else (state as Chest).close()
        } catch (t: NoSuchMethodError) {
            val location: Location = block.getLocation()
            val blockClass: Class<*> = getNMSClass("Block")
            val blocks: Class<*> = getNMSClass("Blocks")
            val position: Any = ReflectionUtil.instantiate(
                ReflectionUtil.getConstructorNMS(
                    "BlockPosition",
                    Double::class.javaPrimitiveType!!,
                    Double::class.javaPrimitiveType!!,
                    Double::class.javaPrimitiveType!!
                ), location.getX(), location.getY(), location.getZ()
            )
            val packet: Any = ReflectionUtil.instantiate(
                ReflectionUtil.getConstructorNMS(
                    "PacketPlayOutBlockAction",
                    ReflectionUtil.getNMSClass("BlockPosition"),
                    blockClass,
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!
                ), position, ReflectionUtil.getStaticFieldContent(blocks, "CHEST"), 1, action
            )
            for (player in getOnlinePlayers()) sendPacket(
                player,
                packet
            )
        }
    }

    /**
     * 返回给定位置的生物群系
     *
     * @param block
     * @return
     */
    @JvmStatic
    fun getBiome(block: Block): Biome {
        try {
            val getBiome: Method? = ReflectionUtil.getMethod(Block::class.java, "getBiome")
            return ReflectionUtil.invoke(getBiome!!, block)
        } catch (err: NoSuchMethodError) {
            return getBiome(block.getLocation())
        }
    }

    /**
     * 根据给定标签创建新的插件命令
     *
     * @param label
     * @return
     */
    @JvmStatic
    fun newCommand(label: String): PluginCommand {
        try {
            val con: Constructor<PluginCommand> =
                PluginCommand::class.java.getDeclaredConstructor(String::class.java, Plugin::class.java)
            con.setAccessible(true)
            return con.newInstance(label, SimplePlugin.getInstance())
        } catch (ex: ReflectiveOperationException) {
            throw FoException(ex, "Unable to create command: /" + label)
        }
    }

    /**
     * 生成新 [NamespacedKey] 的快捷方法。需要 MC 1.13+
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun newNamespaced(name: String): NamespacedKey {
        return NamespacedKey(SimplePlugin.getInstance(), name)
    }

    /**
     * 生成新 [NamespacedKey] 的快捷方法。需要 MC 1.13+
     *
     * 名称会以 YOURPLUGIN_RANDOM 格式随机分配，其中 YOURPLUGIN
     * 是你的插件名称，RANDOM 是 16 个随机字母。
     *
     * @return
     */
    @JvmStatic
    fun newNamespaced(): NamespacedKey {
        return NamespacedKey(SimplePlugin.getInstance(), SimplePlugin.getNamed() + "_" + RandomUtil.nextString(16))
    }

    /**
     * 设置自定义命令名称
     *
     * @param command
     * @param name
     */
    @JvmStatic
    fun setCommandName(command: PluginCommand, name: String) {
        try {
            command.setName(name)
        } catch (ex: NoSuchMethodError) {
        }
    }

    /**
     * 将现有命令注入命令映射
     *
     * @param command
     */
    @JvmStatic
    fun registerCommand(command: Command) {
        val commandMap: CommandMap = getCommandMap()
        commandMap.register(command.getLabel(), command)
        Valid.checkBoolean(
            command.isRegistered(),
            "Command /" + command.getLabel() + " could not have been registered properly!"
        )
    }

    /**
     * 按标签从命令映射中移除命令，包括所有别名
     *
     * @param label 标签
     */
    @JvmStatic
    fun unregisterCommand(label: String) {
        unregisterCommand(label, true)
    }

    /**
     * 按标签从命令映射中移除命令，可选择同时移除
     * 别名
     *
     * @param label          标签
     * @param removeAliases 是否同时移除别名？
     */
    @JvmStatic
    fun unregisterCommand(label: String, removeAliases: Boolean) {
        try {
            // Unregister the commandMap from the command itself.
            val command: PluginCommand? = Bukkit.getPluginCommand(label)
            if (command != null) {
                val commandField: Field = Command::class.java.getDeclaredField("commandMap")
                commandField.setAccessible(true)
                if (command.isRegistered()) command.unregister(commandField.get(command) as CommandMap)
            }
            // Delete command + aliases from server's command map.
            val f: Field = SimpleCommandMap::class.java.getDeclaredField("knownCommands")
            f.setAccessible(true)
            val cmdMap: MutableMap<String, Command> =
                f.get(getCommandMap()) as MutableMap<String, Command>
            cmdMap.remove(label)
            if (command != null && removeAliases) for (alias in command.getAliases()) cmdMap.remove(alias)
        } catch (ex: ReflectiveOperationException) {
            throw FoException(ex, "Failed to unregister command /" + label)
        }
    }

    /**
     * 返回服务器的命令映射
     *
     * @return
     */
    @JvmStatic
    fun getCommandMap(): SimpleCommandMap {
        val craftServer: Class<*> = getOBCClass("CraftServer")
        try {
            return craftServer.getDeclaredMethod("getCommandMap").invoke(Bukkit.getServer()) as SimpleCommandMap
        } catch (ex: ReflectiveOperationException) {
            try {
                return ReflectionUtil.getFieldContent(Bukkit.getServer(), "commandMap")
            } catch (ex2: Throwable) {
                throw FoException(ex2, "Unable to get the command map")
            }
        }
    }

    /**
     * 返回背包的位置
     *
     * @param inv 背包
     * @return 位置
     */
    @JvmStatic
    fun getLocation(inv: Inventory): Location? {
        if (hasInventoryLocation) try {
            return inv.getLocation()
        } catch (ex: NullPointerException) {
            // EnderChest throws this
            return null
        }
        return if (inv.getHolder() is BlockState) (inv.getHolder() as BlockState).getLocation() else if (!inv.getViewers()
                .isEmpty()
        ) inv.getViewers().iterator().next().getLocation() else null
    }

    /**
     * 返回给定位置的生物群系
     *
     * @param loc
     * @return
     */
    @JvmStatic
    fun getBiome(loc: Location): Biome {
        try {
            return loc.getWorld().getBiome(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ())
        } catch (err: NoSuchMethodError) {
            return loc.getWorld().getBiome(loc.getBlockX(), loc.getBlockZ())
        }
    }

    /**
     * 返回玩家 Minecraft 客户端的语言
     *
     * 参见 [Player.getLocale]
     *
     * 若你的 MC 版本不支持则返回 null
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getLocale(player: Player): String? {
        try {
            return player.getLocale()
        } catch (t: Throwable) {
            try {
                val spigot: Player.Spigot = player.spigot()
                val method: Method? = ReflectionUtil.getMethod(spigot.javaClass, "getLocale")
                return ReflectionUtil.invoke(method!!, spigot) as String
            } catch (tt: Throwable) {
                return null
            }
        }
    }

    /**
     * 返回给定统计项的 NMS 统计名称
     *
     * @param stat
     * @param mat
     * @param en
     * @return
     */
    @JvmStatic
    fun getNMSStatisticName(stat: Statistic, mat: Material?, en: EntityType?): String? {
        val craftStatistic: Class<*> = getOBCClass("CraftStatistic")
        var nmsStatistic: Any? = null
        try {
            if (stat.getType() === Type.UNTYPED) nmsStatistic =
                craftStatistic.getMethod("getNMSStatistic", stat.javaClass).invoke(null, stat)
            else if (stat.getType() === Type.ENTITY) nmsStatistic =
                craftStatistic.getMethod("getEntityStatistic", stat.javaClass, en!!.javaClass).invoke(null, stat, en!!)
            else nmsStatistic = craftStatistic.getMethod("getMaterialStatistic", stat.javaClass, mat!!.javaClass)
                .invoke(null, stat, mat!!)
            Valid.checkNotNull(nmsStatistic, "Could not get NMS statistic from Bukkit\'s " + stat)
            val statObj: Any = nmsStatistic!!
            if (MinecraftVersion.equals(V.v1_8)) {
                val f: Field = statObj.javaClass.getField("name")
                f.setAccessible(true)
                return f.get(statObj).toString()
            }
            return statObj.javaClass.getMethod(if (MinecraftVersion.atLeast(V.v1_18)) "d" else "getName")
                .invoke(statObj) as String
        } catch (t: Throwable) {
            throw FoException(t, "Error getting NMS statistic name from " + stat)
        }
    }

    /**
     * 2 刻后尝试通过原生方法或反射让玩家重生
     *
     * @param player
     */
    @JvmStatic
    fun respawn(player: Player) {
        respawn(player, 2)
    }

    /**
     * 尝试通过原生方法或反射让玩家重生
     *
     * @param player
     * @param delayTicks 重生前等待的时长，最少 1 刻
     */
    @JvmStatic
    fun respawn(player: Player, delayTicks: Int) {
        Common.runLater(delayTicks, {
            try {
                player.spigot().respawn()
            } catch (err: NoSuchMethodError) {
                try {
                    val respawnEnum: Any =
                        getNMSClass("EnumClientCommand", "N/A").getEnumConstants()[0]
                    val constructors: Array<Constructor<*>> =
                        getNMSClass("PacketPlayInClientCommand", "N/A").getConstructors()
                    for (constructor in constructors) {
                        val args: Array<Class<*>> = constructor.getParameterTypes()
                        if (args.size == 1 && args[0] === respawnEnum.javaClass) {
                            val packet: Any =
                                getNMSClass("PacketPlayInClientCommand", "N/A")
                                    .getConstructor(*args).newInstance(respawnEnum)
                            sendPacket(player, packet)
                            break
                        }
                    }
                } catch (e: Throwable) {
                    throw FoException(e, "Failed to send respawn packet to " + player.getName())
                }
            }
        })
    }

    // ----------------------------------------------------------------------------------------------------
    // NMS-related
    // ----------------------------------------------------------------------------------------------------
    /**
     * 自动查找类：对于旧版 MC，在 oldName 中填写类型（例如 EntityPlayer），
     * 我们会自动找到正确的 NMS 导入；若使用 MC 1.17+，则填写
     * 完整类路径（例如 net.minecraft.server.level.EntityPlayer），我们会改用它。
     *
     * @param oldName
     * @param fullName1_17
     * @return
     */
    @JvmStatic
    fun getNMSClass(oldName: String, fullName1_17: String): Class<*> {
        return if (MinecraftVersion.atLeast(V.v1_17)) ReflectionUtil.lookupClass<Any>(fullName1_17) else getNMSClass(
            oldName
        )
    }

    /**
     * 在 net.minecraft.server 包中查找类，会自动添加版本号
     * （1.20.5+ 上为空）。
     *
     * @param name
     * @return
     */
    @Deprecated(
        """Minecraft 1.17+ 的路径名不同，
	              请改用 {@link #getNMSClass(String, String)}
	 
	  """
    )
    @JvmStatic
    fun getNMSClass(name: String): Class<*> {
        var safeguardPrefix: String = getNmsVersion()
        if (!safeguardPrefix.isEmpty()) safeguardPrefix += "."
        return ReflectionUtil.lookupClass<Any>(NMS.toString() + "." + safeguardPrefix + name)
    }

    /**
     * 在 org.bukkit.craftbukkit 包中查找类，会自动添加版本号
     * （1.20.5+ 上为空）。
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun getOBCClass(name: String): Class<*> {
        var version: String = getNmsVersion()
        if (!version.isEmpty()) version += "."
        return ReflectionUtil.lookupClass<Any>(CRAFTBUKKIT.toString() + "." + version + name)
    }

    /**
     * 返回给定 NMS 类名（例如 EntityZombie）的构造器。
     *
     * @param nmsClassPath
     * @param params
     * @return
     */
    @JvmStatic
    fun getConstructorNMS(nmsClassPath: String, vararg params: Class<*>): Constructor<*> {
        return ReflectionUtil.getConstructor(getNMSClass(nmsClassPath), *params)
    }

    /**
     * 使用参数创建给定 NMS 类的新实例。
     *
     * @param T
     * @param nmsPath
     * @param params
     * @return
     */
    @JvmStatic
    fun <T> instantiateNMS(nmsPath: String, vararg params: Any): T {
        return ReflectionUtil.instantiate(getNMSClass(nmsPath), params) as T
    }

    /**
     * 为玩家打开告示牌。在旧版本上，需要 ProtocolLib
     * 才能在更新告示牌后保存编辑内容。
     *
     * @param player
     * @param signBlock
     */
    @JvmStatic
    fun openSign(player: Player, signBlock: Block) {
        val state: BlockState = signBlock.getState()
        Valid.checkBoolean(state is Sign, "Block is not a sign: " + signBlock)
        val sign: Sign = state as Sign
        if (hasPlayerOpenSignMethod) {
            player.openSign(sign)
        } else {
            val chatComponentClass: Class<*> = ReflectionUtil.getNMSClass("IChatBaseComponent")
            val blockPositionClass: Class<*> = ReflectionUtil.getNMSClass("BlockPosition")
            val blockPosition: Any = ReflectionUtil.instantiate(
                ReflectionUtil.getConstructor(
                    blockPositionClass,
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!
                ), signBlock.getX(), signBlock.getY(), signBlock.getZ()
            )
            val chatComponent: Array<Any> =
                java.lang.reflect.Array.newInstance(chatComponentClass, 4) as Array<Any>
            for (i in 0..3) chatComponent[i] = toIChatBaseComponentPlain(sign.getLine(i))
            val nmsSign: Any = getHandleEntity(sign)
            val nmsPlayer: Any = getHandleEntity(player)
            // Set the sign to be editable and assign the editing player to it
            ReflectionUtil.setDeclaredField(nmsSign, "isEditable", true)
            ReflectionUtil.setDeclaredField(nmsSign, "h", nmsPlayer)
            CompMetadata.setTempMetadata(player, FoConstants.NBT.METADATA_OPENED_SIGN, sign.getLocation())
            sendPacket(
                player,
                ReflectionUtil.instantiate(
                    ReflectionUtil.getConstructorNMS(
                        "PacketPlayOutOpenSignEditor",
                        blockPositionClass
                    ), blockPosition
                )
            )
        }
    }

    /**
     * 为玩家打开书本，前提是该书为 WRITTEN_BOOK
     *
     * @param player
     * @param book
     */
    @JvmStatic
    fun openBook(player: Player, book: ItemStack) {
        Valid.checkBoolean(MinecraftVersion.atLeast(V.v1_8), "Opening books is only supported on MC 1.8 and greater")
        Valid.checkBoolean(
            book.getItemMeta() is BookMeta,
            "openBook method called for not a book item: " + book
        )
        Valid.checkBoolean(
            CompMaterial.fromMaterial(book.getType()) === CompMaterial.WRITTEN_BOOK,
            "Can only call openBook for WRITTEN_BOOK! Got: " + book
        )
        // Fix "Invalid book tag" error when author/title is empty
        val meta: BookMeta = book.getItemMeta() as BookMeta
        if (meta.getAuthor() == null) meta.setAuthor("")
        if (meta.getTitle() == null) meta.setTitle("")
        if (meta.getPageCount() === 0) meta.setPages("") // Empty book

        book.setItemMeta(meta)
        try {
            player.openBook(book)
        } catch (ex: NoSuchMethodError) {
            val oldItem: ItemStack = player.getItemInHand()
            // Set the book temporarily to hands
            player.setItemInHand(book)
            val craftPlayer: Any = getHandleEntity(player)
            val nmsItemstack: Any = asNMSCopy(book) ?: return
            Common.runLater({
                val openInventory: Method? =
                    ReflectionUtil.getMethod(craftPlayer.javaClass, "openBook", nmsItemstack.javaClass)
                ReflectionUtil.invoke<Any?>(openInventory!!, craftPlayer, nmsItemstack)
                // Reset hands
                player.setItemInHand(oldItem)
            })
        }
    }

    /**
     * 在不关闭窗口的情况下更新玩家的背包标题
     *
     * @param player 玩家
     * @param title  新标题
     */
    @Deprecated("请使用 {@link PlayerUtil#updateInventoryTitle(Player, String)}")
    @JvmStatic
    fun updateInventoryTitle(player: Player, title: String) {
        var title: String = title
        try {
            val view: Any = ReflectionUtil.invoke("getOpenInventory", player)
            val setTitle: Method? = ReflectionUtil.getMethod(view.javaClass, "setTitle", String::class.java)
            if (setTitle == null) throw NoSuchMethodError()
            ReflectionUtil.invoke(setTitle, view, Common.colorize(title))
        } catch (err: NoSuchMethodError) {
            val topInventory: Inventory = getTopInventoryFromOpenInventory(player)
            try {
                if (MinecraftVersion.atLeast(V.v1_17)) {
                    val nmsVersion: String = getNmsVersion()
                    val is1_17: Boolean = MinecraftVersion.equals(V.v1_17)
                    val is1_18: Boolean = MinecraftVersion.equals(V.v1_18)
                    val is1_19: Boolean = MinecraftVersion.equals(V.v1_19)
                    val nmsPlayer: Any = getHandleEntity(player)
                    val chatComponent: Any = toIChatBaseComponentPlain(
                        ChatColor.translateAlternateColorCodes(
                            '&',
                            title
                        )
                    )
                    val inventorySize: Int = topInventory.getSize() / 9
                    val containerName: String
                    if (inventorySize == 1) containerName = "a"
                    else if (inventorySize == 2) containerName = "b"
                    else if (inventorySize == 3) containerName = "c"
                    else if (inventorySize == 4) containerName = "d"
                    else if (inventorySize == 5) containerName = "e"
                    else if (inventorySize == 6) containerName = "f"
                    else throw FoException("Cannot generate NMS container class to update inventory of size " + inventorySize)
                    val container: Any = ReflectionUtil.getStaticFieldContent(
                        ReflectionUtil.lookupClass<Any>("net.minecraft.world.inventory.Containers"),
                        containerName
                    )
                    val packetConstructor: Constructor<*> = ReflectionUtil.getConstructor(
                        "net.minecraft.network.protocol.game.PacketPlayOutOpenWindow",
                        Int::class.javaPrimitiveType!!,
                        container.javaClass,
                        ReflectionUtil.lookupClass<Any>("net.minecraft.network.chat.IChatBaseComponent")
                    )
                    val activeContainerName: String
                    if (is1_17) activeContainerName = "bV"
                    else if (is1_18) activeContainerName = if (nmsVersion.contains("R2")) "bV" else "bW"
                    else if (is1_19) activeContainerName = if (nmsVersion.contains("R3")) "bP" else "bU"
                    else activeContainerName = "bR"
                    val activeContainer: Any = ReflectionUtil.getFieldContent(nmsPlayer, activeContainerName)
                    val windowId: Int = ReflectionUtil.getFieldContent(activeContainer, "j")
                    sendPacket(
                        player,
                        ReflectionUtil.instantiate(packetConstructor, windowId, container, chatComponent)
                    )
                    // Re-initialize the menu internally
                    var method: Method? = ReflectionUtil.getMethod(
                        nmsPlayer.javaClass,
                        "initMenu",
                        ReflectionUtil.lookupClass<Any>("net.minecraft.world.inventory.Container")
                    )
                    if (method == null) method = ReflectionUtil.getMethod(
                        nmsPlayer.javaClass,
                        "a",
                        ReflectionUtil.lookupClass<Any>("net.minecraft.world.inventory.Container")
                    )
                    if (method != null) ReflectionUtil.invoke<Any?>(method, nmsPlayer, activeContainer)
                    return
                }
                if (MinecraftVersion.olderThan(V.v1_9) && title.length > 32) title = title.substring(0, 32)
                val entityPlayer: Any = getHandleEntity(player)
                val activeContainer: Any = entityPlayer.javaClass.getField("activeContainer").get(entityPlayer)
                val windowId: Any = activeContainer.javaClass.getField("windowId").get(activeContainer)
                val packetOpenWindow: Any
                if (MinecraftVersion.atLeast(V.v1_8)) {
                    val chatMessageConst: Constructor<*> = getNMSClass(
                        "ChatMessage",
                        "net.minecraft.network.chat.ChatMessage"
                    ).getConstructor(String::class.java, Array<Any>::class.java)
                    val chatMessage: Any = chatMessageConst.newInstance(
                        ChatColor.translateAlternateColorCodes('&', title),
                        arrayOfNulls<Any>(0)
                    )
                    if (MinecraftVersion.newerThan(V.v1_13)) {
                        val inventorySize: Int = topInventory.getSize() / 9
                        if (inventorySize < 1 || inventorySize > 6) {
                            Common.log("Cannot update title for " + player.getName() + " as his inventory has non typical size: " + inventorySize + " rows")
                            return
                        }
                        val containersClass: Class<*> = getNMSClass(
                            "Containers",
                            "net.minecraft.world.inventory.Containers"
                        )
                        val packetConst: Constructor<*> = getNMSClass(
                            "PacketPlayOutOpenWindow",
                            "net.minecraft.network.protocol.game.PacketPlayOutOpenWindow"
                        ).getConstructor( /*windowID*/Int::class.javaPrimitiveType!!,  /*containers*/
                            containersClass,  /*msg*/
                            getNMSClass(
                                "IChatBaseComponent",
                                "net.minecraft.network.chat.IChatBaseComponent"
                            )
                        )
                        val containerName: String = "GENERIC_9X" + inventorySize
                        val container: Any = containersClass.getField(containerName).get(null)
                        packetOpenWindow = packetConst.newInstance(windowId, container, chatMessage)
                    } else {
                        val packetConst: Constructor<*> =
                            getNMSClass("PacketPlayOutOpenWindow", "N/A").getConstructor(
                                Int::class.javaPrimitiveType!!,
                                String::class.java,
                                getNMSClass(
                                    "IChatBaseComponent",
                                    "net.minecraft.network.chat.IChatBaseComponent"
                                ),
                                Int::class.javaPrimitiveType!!
                            )
                        packetOpenWindow =
                            packetConst.newInstance(windowId, "minecraft:chest", chatMessage, topInventory.getSize())
                    }
                } else {
                    val openWindow: Constructor<*> = ReflectionUtil.getConstructor(
                        getNMSClass(
                            if (MinecraftVersion.atLeast(V.v1_7)) "PacketPlayOutOpenWindow" else "Packet100OpenWindow",
                            "N/A"
                        ),
                        Int::class.javaPrimitiveType!!,
                        Int::class.javaPrimitiveType!!,
                        String::class.java,
                        Int::class.javaPrimitiveType!!,
                        Boolean::class.javaPrimitiveType!!
                    )
                    packetOpenWindow = ReflectionUtil.instantiate(
                        openWindow,
                        windowId,
                        0,
                        ChatColor.translateAlternateColorCodes('&', title),
                        topInventory.getSize(),
                        true
                    )
                }
                sendPacket(player, packetOpenWindow)
                entityPlayer.javaClass.getMethod(
                    "updateInventory",
                    getNMSClass("Container", "net.minecraft.world.inventory.Container")
                ).invoke(entityPlayer, activeContainer)
            } catch (ex: ReflectiveOperationException) {
                Common.error(ex, "Error updating " + player.getName() + " inventory title to \'" + title + "\'")
            }
        }
    }

    /**
     * 向某个位置发送虚假的方块更新，并在一段时间后将其恢复为
     * 真实方块。
     *
     * @param delayTicks 恢复之前的间隔
     * @param player     玩家
     * @param location   位置
     * @param material   材质
     */
    @JvmStatic
    fun sendBlockChange(delayTicks: Int, player: Player, location: Location, material: CompMaterial) {
        Common.runLater(delayTicks, { sendBlockChange0(player, location, material) })
    }

    private fun sendBlockChange0(player: Player, location: Location, material: CompMaterial) {
        try {
            player.sendBlockChange(location, material.getMaterial().createBlockData())
        } catch (ex: NoSuchMethodError) {
            player.sendBlockChange(location, material.getMaterial(), material.getData())
        }
    }

    /**
     * 向玩家发送给定方块的方块更新数据包，通常用于
     * 将其重置回真实状态
     *
     * @param delayTicks
     * @param player
     * @param block
     */
    @JvmStatic
    fun sendBlockChange(delayTicks: Int, player: Player, block: Block) {
        Common.runLater(delayTicks, { sendBlockChange0(player, block) })
    }

    private fun sendBlockChange0(player: Player, block: Block) {
        try {
            player.sendBlockChange(block.getLocation(), block.getBlockData())
        } catch (ex: NoSuchMethodError) {
            player.sendBlockChange(block.getLocation(), block.getType(), block.getData())
        }
    }

    /**
     * 返回玩家在此服务器上的游玩时长（从你的世界统计文件中读取），
     * 单位为分钟
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getPlaytimeMinutes(player: OfflinePlayer): Long {
        return getPlaytimeSeconds(player) / 60
    }

    /**
     * 返回玩家在此服务器上的游玩时长（从你的世界统计文件中读取），
     * 单位为秒。
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getPlaytimeSeconds(player: OfflinePlayer): Long {
        val value: Long =
            PlayerUtil.getStatistic(player, getPlayTimeStatisticName())
        return value / 20
    }

    /**
     * MC <1.13 返回 PLAY_ONE_TICK，1.13+ 返回 PLAY_ONE_MINUTE
     *
     * @return
     */
    @JvmStatic
    fun getPlayTimeStatisticName(): Statistic {
        return Statistic.valueOf(if (MinecraftVersion.olderThan(V.v1_13)) "PLAY_ONE_TICK" else "PLAY_ONE_MINUTE")
    }

    /**
     * 返回游玩时间统计是否以刻为单位
     *
     * @return
     */
    @JvmStatic
    fun isPlaytimeStatisticTicks(): Boolean {
        return MinecraftVersion.olderThan(V.v1_13)
    }

    /**
     * 自从 Minecraft 引入双持后，每次交互会为每只手各触发一次
     * 事件。返回该事件是否为主手触发。
     *
     * 向后兼容。
     *
     * @param event 事件
     * @return 该事件是否仅为主手触发
     */
    @JvmStatic
    fun isInteractEventPrimaryHand(event: PlayerInteractEvent): Boolean {
        if (MinecraftVersion.olderThan(V.v1_9)) return true
        try {
            return event.getHand() != null && event.getHand() === EquipmentSlot.HAND
        } catch (err: NoSuchMethodError) {
            return true // Older MC, always true since there was no off-hand
        }
    }

    /**
     * 参见 [isInteractEventPrimaryHand]
     *
     * @param e
     * @return
     */
    @JvmStatic
    fun isInteractEventPrimaryHand(e: PlayerInteractEntityEvent): Boolean {
        if (MinecraftVersion.olderThan(V.v1_9)) return true
        try {
            return e.getHand() != null && e.getHand() === EquipmentSlot.HAND
        } catch (err: NoSuchMethodError) {
            return true // Older MC, always true since there was no off-hand
        }
    }

    /**
     * 返回计分板分数
     *
     * @param obj
     * @param entry
     * @return
     */
    @JvmStatic
    fun getScore(obj: Objective, entry: String): Score {
        var entry: String = entry
        Valid.checkNotNull(obj, "Objective cannot be null")
        entry = Common.colorize(entry)
        try {
            return obj.getScore(entry)
        } catch (err: NoSuchMethodError) {
            return obj.getScore(Bukkit.getOfflinePlayer(entry))
        }
    }

    /**
     * 尝试通过 uuid 查找离线玩家
     *
     * @param id
     * @return
     */
    @JvmStatic
    fun getOfflinePlayerByUUID(id: UUID): OfflinePlayer? {
        try {
            return Bukkit.getOfflinePlayer(id)
        } catch (err: NoSuchMethodError) {
            if (Bukkit.isPrimaryThread()) Common.log("getOfflinePlayerByUUID required two blocking calls on main thread - please notify " + SimplePlugin.getNamed() + " plugin authors.")
            val f: UUIDToNameConverter = UUIDToNameConverter(id)
            try {
                val name: String = f.call()
                return Bukkit.getOfflinePlayer(name)
            } catch (t: Throwable) {
                return null
            }
        }
    }

    /**
     * 尝试通过 uuid 查找在线玩家
     *
     * @param id
     *
     * @return 若离线则为 null，否则为玩家
     */
    @JvmStatic
    fun getPlayerByUUID(id: UUID): Player? {
        try {
            val player: Player? = Bukkit.getPlayer(id)
            return if (player != null && player.isOnline()) player else null
        } catch (err: NoSuchMethodError) {
            for (online in getOnlinePlayers()) if (online.getUniqueId()
                    .equals(id)
            ) return online
            return null
        }
    }

    /**
     * 获取事件的最终伤害
     *
     * @param event
     * @return
     */
    @JvmStatic
    fun getFinalDamage(event: EntityDamageEvent): Double {
        try {
            return event.getFinalDamage()
        } catch (err: NoSuchMethodError) {
            return event.getDamage()
        }
    }

    /**
     * 返回实际被点击的背包（底部或顶部背包；
     * 若点击在外部则为 null）
     *
     * @param event 背包点击事件
     * @return 实际被点击的背包，底部或顶部；若点击在外部
     * 则为 null
     */
    @JvmStatic
    fun getClickedInventory(event: InventoryClickEvent): Inventory? {
        val slot: Int = event.getRawSlot()
        if (slot < 0) return null
        val topInventory: Inventory? =
            invokeInventoryViewMethod<Inventory>(event, "getTopInventory")
        val bottomInventory: Inventory? =
            invokeInventoryViewMethod<Inventory>(event, "getBottomInventory")
        return if (topInventory != null && slot < topInventory.getSize()) topInventory else bottomInventory
    }

    /**
     * @param T
     * @param event
     * @param methodName
     * @return
     */
    @JvmStatic
    fun <T> invokeInventoryViewMethod(event: InventoryEvent, methodName: String): T {
        val view: Any = ReflectionUtil.invoke("getView", event)
        return ReflectionUtil.invoke(methodName, view)
    }

    /**
     * 返回玩家已打开背包视图的顶部背包
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getTopInventoryFromOpenInventory(player: Player): Inventory {
        return invokeOpenInventoryMethod<Inventory>(player, "getTopInventory")
    }

    /**
     * 返回玩家已打开背包视图的顶部背包
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getBottomInventoryFromOpenInventory(player: Player): Inventory {
        return invokeOpenInventoryMethod<Inventory>(player, "getBottomInventory")
    }

    /**
     * @param T
     * @param player
     * @param methodName
     * @return
     */
    @JvmStatic
    fun <T> invokeOpenInventoryMethod(player: Player, methodName: String): T {
        val view: Any = ReflectionUtil.invoke("getOpenInventory", player)
        return ReflectionUtil.invoke(methodName, view)
    }

    /**
     * 返回书中的页面列表（新版 MC 还会暴露交互元素）
     *
     * @param metaObject
     * @return
     */
    @JvmStatic
    fun getPages(metaObject: Any): MutableList<Array<BaseComponent>> {
        Valid.checkBoolean(metaObject is BookMeta)
        val meta: BookMeta = metaObject as BookMeta
        try {
            return meta.spigot().getPages()
        } catch (ex: NoSuchMethodError) {
            val list: MutableList<Array<BaseComponent>> = ArrayList()
            for (page in meta.getPages()) list.add(TextComponent.fromLegacyText(page))
            return list
        }
    }

    /**
     * 尝试根据给定列表设置书的页面
     *
     * @param metaObject
     * @param pages
     */
    @JvmStatic
    fun setPages(metaObject: Any, pages: MutableList<Array<BaseComponent>>) {
        Valid.checkBoolean(metaObject is BookMeta)
        val meta: BookMeta = metaObject as BookMeta
        try {
            meta.spigot().setPages(pages)
        } catch (ex: NoSuchMethodError) {
            try {
                val chatComponentPages: MutableList<Any> = ReflectionUtil.getFieldContent(
                    ReflectionUtil.getOBCClass("inventory.CraftMetaBook"),
                    "pages",
                    meta
                ) as MutableList<Any>
                for (text in pages) chatComponentPages.add(toIChatBaseComponent(text))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 根据给定的纯文本返回 IChatBaseComponent
     *
     * @param text
     * @return
     */
    @JvmStatic
    fun toIChatBaseComponentPlain(text: String): Any {
        return toIChatBaseComponent(TextComponent.fromLegacyText(text))
    }

    /**
     * 根据给定的组件列表返回 IChatBaseComponent
     *
     * @param baseComponents
     * @return
     */
    @JvmStatic
    fun toIChatBaseComponent(baseComponents: Array<out BaseComponent>): Any {
        return toIChatBaseComponent(toJson(*baseComponents))
    }

    /**
     * 根据给定的 JSON 返回 IChatBaseComponent
     *
     * @param json
     * @return
     */
    @JvmStatic
    fun toIChatBaseComponent(json: String): Any {
        Valid.checkBoolean(
            MinecraftVersion.atLeast(V.v1_7),
            "Serializing chat components requires Minecraft 1.7.10 and greater"
        )
        val chatSerializer: Class<*> = ReflectionUtil.getNMSClass(
            (if (MinecraftVersion.equals(V.v1_7)) "" else "IChatBaseComponent$") + "ChatSerializer",
            "net.minecraft.network.chat.IChatBaseComponent\$ChatSerializer"
        )
        val a: Method? = ReflectionUtil.getMethod(chatSerializer, "a", String::class.java)
        return ReflectionUtil.invoke(a!!, null, json)
    }

    /**
     * 返回实体的名称
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun getName(entity: Entity): String {
        try {
            return entity.getName()
        } catch (t: NoSuchMethodError) {
            return if (entity is Player) (entity as Player).getName() else ItemUtil.bountifyCapitalized(entity.getType())
        }
    }

    /**
     * 为实体设置自定义名称
     *
     * @param entity
     * @param name
     */
    @JvmStatic
    fun setCustomName(entity: Entity, name: String) {
        setCustomName(entity, name, true)
    }

    /**
     * 为实体设置自定义名称
     *
     * @param entity
     * @param name
     * @param visible
     */
    @JvmStatic
    fun setCustomName(entity: Entity, name: String, visible: Boolean) {
        try {
            entity.setCustomNameVisible(visible)
            if (name != null) entity.setCustomName(Common.colorize(name))
        } catch (er: NoSuchMethodError) {
            Valid.checkBoolean(MinecraftVersion.atLeast(V.v1_7), "setCustomName requires Minecraft 1.7.10+")
            val nbt: NBTEntity = NBTEntity(entity)
            nbt.setInteger("CustomNameVisible", Integer.valueOf(if (visible) 1 else 0))
            if (name != null) nbt.setString("CustomName", Common.colorize(name))
        }
    }

    /**
     * 如果实体有自定义名称，则将其移除
     *
     * @param entity
     */
    @JvmStatic
    fun removeCustomName(entity: Entity) {
        try {
            entity.setCustomNameVisible(false)
            entity.setCustomName(null)
        } catch (er: NoSuchMethodError) {
            Valid.checkBoolean(MinecraftVersion.atLeast(V.v1_7), "setCustomName requires Minecraft 1.7.10+")
            val nbt: NBTEntity = NBTEntity(entity)
            nbt.removeKey("CustomNameVisible")
            nbt.removeKey("CustomName")
        }
    }

    /**
     * 调用 NMS 判断实体是否隐形，适用于任何实体；
     * 比 Bukkit 更好，因为它具有极强的向下兼容性，且不需要 LivingEntity
     *
     * 请谨慎使用：对于旁观者模式和隐身药水也会返回 true
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun isInvisible(entity: Entity): Boolean {
        if (entity is LivingEntity && MinecraftVersion.atLeast(V.v1_16)) return entity.isInvisible()
        else if (MinecraftVersion.atLeast(V.v1_4)) {
            val nmsEntity: Any = getHandleEntity(entity)
            return ReflectionUtil.invoke("isInvisible", nmsEntity) as Boolean
        }
        return false
    }

    /**
     * 调用 NMS 设置任何实体的隐形状态；
     * 比 Bukkit 更好，因为它具有极强的向下兼容性，且不需要 LivingEntity
     *
     * @param entity
     * @param invisible
     */
    @Deprecated("请使用 {@link PlayerUtil#setVanished(Player, boolean)}，以便同时为插件禁用隐身")
    @JvmStatic
    fun setInvisible(entity: Any, invisible: Boolean) {
        Valid.checkBoolean(MinecraftVersion.atLeast(V.v1_4), "Entity#setInvisible requires Minecraft 1.4.7 or greater")
        if (entity is LivingEntity && MinecraftVersion.atLeast(V.v1_16)) (entity as LivingEntity).setInvisible(invisible)
        else {
            val nmsEntity: Any? = if (entity.javaClass.toString()
                    .contains("net.minecraft.server")
            ) entity else if (entity is LivingEntity) getHandleEntity(entity) else null
            Valid.checkNotNull(
                nmsEntity,
                "setInvisible requires either a LivingEntity or a NMS Entity, got: " + entity.javaClass
            )
            val resolvedEntity: Any = nmsEntity!!
            val setInvisible: Method? =
                ReflectionUtil.getMethod(resolvedEntity.javaClass, "setInvisible", Boolean::class.javaPrimitiveType!!)
            // https://www.spigotmc.org/threads/how-do-i-make-an-entity-go-invisible-without-using-potioneffects.321227/
            Common.runLater(2, {
                try {
                    ReflectionUtil.invoke(setInvisible!!, resolvedEntity, invisible)
                } catch (t: Throwable) {
                    // unsupported
                    t.printStackTrace()
                }
            })
        }
    }

    /**
     * 返回给定实体是否无敌
     *
     * @param entity
     * @return
     */
    @JvmStatic
    fun isInvulnerable(entity: Entity): Boolean {
        try {
            return entity.isInvulnerable()
        } catch (ex: NoSuchMethodError) {
            if (fieldEntityInvulnerable != null) try {
                return fieldEntityInvulnerable!!.get(
                    getHandleEntity(
                        entity
                    )
                ) as Boolean
            } catch (exx: ReflectiveOperationException) {
            }
            return false
        }
    }

    /**
     * 设置实体的无敌状态，
     * 在 1.7.10 等旧版 Minecraft 上可能会失败。
     *
     * @param entity
     * @param invulnerable
     */
    @JvmStatic
    fun setInvulnerable(entity: Entity, invulnerable: Boolean) {
        CompProperty.INVULNERABLE.apply(entity, invulnerable)
    }

    /**
     * 尝试获取第一个材质，失败则返回第二个作为回退
     *
     * @param material
     * @param fallback
     * @return
     */
    @JvmStatic
    fun getMaterial(material: String, fallback: CompMaterial): CompMaterial {
        var mat: Material? = null
        try {
            mat = Material.getMaterial(material)
        } catch (t: Throwable) {
        }
        return if (mat != null) CompMaterial.fromMaterial(mat) else fallback
    }

    /**
     * 尝试按名称获取新材质，失败则返回旧材质作为回退
     *
     * @param newMaterial
     * @param oldMaterial
     * @return
     */
    @JvmStatic
    fun getMaterial(newMaterial: String, oldMaterial: String): Material? {
        try {
            return Material.getMaterial(newMaterial)
        } catch (t: Throwable) {
            return Material.getMaterial(oldMaterial)
        }
    }

    /**
     * 获取玩家的目标方块
     *
     * @param en
     * @param radius
     * @return
     */
    @JvmStatic
    fun getTargetBlock(en: LivingEntity, radius: Int): Block? {
        try {
            return en.getTargetBlock(null as MutableSet<Material>, radius)
        } catch (t: Throwable) {
            if (t is IllegalStateException) return null
            try {
                return en.javaClass
                    .getMethod("getTargetBlock", HashSet::class.java, Int::class.javaPrimitiveType!!)
                    .invoke(en, null as HashSet<Byte>, radius) as Block
            } catch (ex2: ReflectiveOperationException) {
                throw FoException(t, "Unable to get target block for " + en)
            }
        }
    }

    /**
     * 发送 "toast" 通知。这是一种进度通知，其首屏无法
     * 修改。会带来轻微的性能开销。
     *
     * @param receiver
     * @param message
     */
    @JvmStatic
    fun sendToast(receiver: Player, message: String) {
        sendToast(receiver, message, CompMaterial.BOOK, CompToastStyle.TASK)
    }

    /**
     * 发送 "toast" 通知。这是一种进度通知，其首屏无法
     * 修改。会带来轻微的性能开销。
     *
     * 你可以在此从 Minecraft 预设的界面中选择首屏样式。
     *
     * @param receiver
     * @param message
     * @param toastStyle
     */
    @JvmStatic
    fun sendToast(receiver: Player, message: String, toastStyle: CompToastStyle) {
        sendToast(receiver, message, CompMaterial.BOOK, toastStyle)
    }

    /**
     * 发送 "toast" 通知。这是一种进度通知，其首屏无法
     * 修改。会带来轻微的性能开销。
     *
     * 你可以在此修改首屏上显示的图标。
     *
     * @param receiver
     * @param message
     * @param icon
     */
    @JvmStatic
    fun sendToast(receiver: Player, message: String, icon: CompMaterial) {
        sendToast(receiver, message, icon, CompToastStyle.TASK)
    }

    /**
     * 发送 "toast" 通知。这是一种进度通知，可修改的
     * 地方不多。会带来轻微的性能开销。
     *
     * 你可以在此修改首屏上显示的图标。
     * 你也可以在此从 Minecraft 预设的界面中选择首屏样式。
     *
     * @param receiver
     * @param message
     * @param icon
     * @param toastStyle
     */
    @JvmStatic
    fun sendToast(receiver: Player, message: String, icon: CompMaterial, toastStyle: CompToastStyle) {
        if (message != null && !message.isEmpty()) {
            val colorized: String = Common.colorize(message)
            if (!colorized.isEmpty()) {
                Valid.checkSync("Toasts may only be sent from the main thread")
                if (hasAdvancements) AdvancementAccessor(
                    colorized,
                    icon.toString().lowercase(),
                    toastStyle
                ).show(receiver)
                else receiver.sendMessage(colorized)
            }
        }
    }

    /**
     * 向给定接收者发送 "toast" 通知。这是一种进度通知，可修改的
     * 地方不多。发送的玩家越多，性能开销越大。
     *
     * 每个玩家的发送间隔为 0.1 秒
     *
     * @param receivers
     * @param message 你可以在此替换消息中玩家专属的变量
     * @param icon
     */
    @JvmStatic
    fun sendToast(receivers: MutableList<Player>, message: Function<Player, String>, icon: CompMaterial) {
        sendToast(receivers, message, icon, CompToastStyle.GOAL)
    }

    /**
     * 向给定接收者发送 "toast" 通知。这是一种进度通知，可修改的
     * 地方不多。发送的玩家越多，性能开销越大。
     *
     * 每个玩家的发送间隔为 0.1 秒
     *
     * @param receivers
     * @param message 你可以在此替换消息中玩家专属的变量
     * @param icon
     * @param style
     */
    @JvmStatic
    fun sendToast(
        receivers: MutableList<Player>,
        message: Function<Player, String>,
        icon: CompMaterial,
        style: CompToastStyle
    ) {
        if (hasAdvancements) Common.runAsync({
            for (receiver in receivers) {
                // Sleep to mitigate sending not working at once
                Common.sleep(100)
                Common.runLater({
                    val colorized: String = Common.colorize(message.apply(receiver))
                    if (!colorized.isEmpty()) {
                        val accessor: AdvancementAccessor =
                            AdvancementAccessor(colorized, icon.toString().lowercase(), style)
                        if (receiver.isOnline()) accessor.show(receiver)
                    }
                })
            }
        })
        else for (receiver in receivers) {
            val colorized: String = Common.colorize(message.apply(receiver))
            if (!colorized.isEmpty()) receiver.sendMessage(colorized)
        }
    }

    /**
     * 为给定材质设置可视冷却，参见 [Player.setCooldown]
     * 你仍需自行实现对它的处理
     *
     * 旧版 MC 也受支持并由我们处理，
     * 但没有可视效果
     *
     * @param player
     * @param material
     * @param cooldownTicks
     */
    @JvmStatic
    fun setCooldown(player: Player, material: Material, cooldownTicks: Int) {
        try {
            player.setCooldown(material, cooldownTicks)
        } catch (t: Throwable) {
            val cooldown: StrictMap<Material, Int> = getCooldown(player)
            cooldown.override(material, cooldownTicks)
            cooldowns.override(player.getUniqueId(), cooldown)
        }
    }

    /**
     * 参见 [Player.hasCooldown]
     *
     * 旧版 MC 也受支持并由我们处理，
     * 但没有可视效果
     *
     * @param player
     * @param material
     * @return
     */
    @JvmStatic
    fun hasCooldown(player: Player, material: Material): Boolean {
        try {
            return player.hasCooldown(material)
        } catch (t: Throwable) {
            val cooldown: StrictMap<Material, Int> = getCooldown(player)
            return cooldown.containsKey(material)
        }
    }

    /**
     * 返回 [Player.getCooldown] 中指定的物品冷却
     *
     * 旧版 MC 也受支持并由我们处理，
     * 但没有可视效果
     *
     * @param player
     * @param material
     * @return
     */
    @JvmStatic
    fun getCooldown(player: Player, material: Material): Int {
        try {
            return player.getCooldown(material)
        } catch (t: Throwable) {
            val cooldown: StrictMap<Material, Int> = getCooldown(player)
            return cooldown.getOrDefault(material, 0) ?: 0
        }
    }

    // Internal method to get a players cooldown map
    private fun getCooldown(player: Player): StrictMap<Material, Int> {
        return cooldowns.getOrDefault(player.getUniqueId(), StrictMap()) ?: StrictMap()
    }

    /**
     * 返回玩家延迟
     *
     * @param player
     * @return
     */
    @Deprecated(
        """请使用 {@link PlayerUtil#getPing(Player)}
	  """
    )
    @JvmStatic
    fun getPing(player: Player): Int {
        try {
            return player.getPing()
        } catch (err: NoSuchMethodError) {
            val entityPlayer: Any = getHandleEntity(player)
            return ReflectionUtil.getFieldContent(entityPlayer, "ping") as Int
        }
    }

    /**
     * 通过 UUID 返回实体
     *
     * @param uuid
     * @return
     */
    @JvmStatic
    fun getEntity(uuid: UUID): Entity? {
        Valid.checkSync("Remain#getEntity must be called on the main thread")
        for (world in Bukkit.getWorlds()) for (entity in world.getEntities()) if (entity.getUniqueId()
                .equals(uuid)
        ) return entity
        return null
    }

    /**
     * 尝试从弹射物命中事件中找出被命中的实体。
     *
     * @param event
     * @return
     */
    @JvmStatic
    fun getHitEntity(event: ProjectileHitEvent): LivingEntity? {
        try {
            // Try getting the hit entity directly
            if (event.getHitEntity() is LivingEntity) return event.getHitEntity() as LivingEntity
        } catch (t: Throwable) {
            // If this fails, try getting the entity to which the projectile was attached,
            // imperfect, but mostly works.
            val radius: Double = 0.5
            for (nearby in event.getEntity()
                .getNearbyEntities(radius, radius, radius)) if (nearby is LivingEntity) return nearby as LivingEntity
        }
        return null
    }

    /**
     * 尝试从弹射物命中事件中解析出被命中的方块
     *
     * @param event
     * @return
     */
    @JvmStatic
    fun getHitBlock(event: ProjectileHitEvent): Block? {
        try {
            return event.getHitBlock()
        } catch (t: Throwable) {
            val entityBlock: Block = event.getEntity().getLocation().getBlock()
            if (!CompMaterial.isAir(entityBlock)) return entityBlock
            for (face in Arrays.asList(
                BlockFace.UP,
                BlockFace.DOWN,
                BlockFace.WEST,
                BlockFace.EAST,
                BlockFace.NORTH,
                BlockFace.SOUTH
            )) {
                val adjucentBlock: Block = entityBlock.getRelative(face)
                if (!CompMaterial.isAir(adjucentBlock)) return adjucentBlock
            }
        }
        return null
    }

    /**
     * 返回某位置附近的实体
     *
     * @param location
     * @param radius
     * @return
     */
    @JvmStatic
    fun getNearbyEntities(location: Location, radius: Double): MutableCollection<Entity> {
        try {
            return location.getWorld().getNearbyEntities(location, radius, radius, radius)
        } catch (t: Throwable) {
            val found: MutableList<Entity> = ArrayList()
            for (nearby in location.getWorld().getEntities()) if (nearby.getLocation()
                    .distance(location) <= radius
            ) found.add(nearby)
            return found
        }
    }

    /**
     * 从手持物品中扣除一个
     *
     * @param player
     */
    @JvmStatic
    fun takeHandItem(player: Player) {
        takeItemAndSetAsHand(player, player.getItemInHand())
    }

    /**
     * 从给定物品中扣除一个并将其设为手持物品
     *
     * @param player
     * @param item
     */
    @JvmStatic
    fun takeItemAndSetAsHand(player: Player, item: ItemStack) {
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1)
            player.getInventory().setItemInHand(item)
        } else player.getInventory().setItemInHand(null)
        player.updateInventory()
    }

    /**
     * 从玩家背包中扣除 1 个该物品
     *
     * @param player
     * @param item
     */
    @JvmStatic
    fun takeItemOnePiece(player: Player, item: ItemStack) {
        if (MinecraftVersion.atLeast(V.v1_15)) item.setAmount(item.getAmount() - 1)
        else {
            if (item.getAmount() > 1) item.setAmount(item.getAmount() - 1)
            else  // Explanation: For some weird reason there is a bug not removing 1 piece of ItemStack in 1.8.8
            {
                val content: Array<ItemStack?> = player.getInventory().getContents()
                for (slot in content.indices) {
                    val slotItem: ItemStack? = content[slot]
                    if (slotItem != null && slotItem.equals(item)) {
                        content[slot] = null
                        break
                    }
                }
                player.getInventory().setContents(content)
            }
            player.updateInventory()
        }
    }

    /**
     * 尝试为给定物品添加持续 10 分钟的药水效果。
     *
     * @param item
     * @param type
     * @param level
     */
    @JvmStatic
    fun setPotion(item: ItemStack, type: PotionEffectType, level: Int) {
        setPotion(item, type, 20 * 60 * 10, level)
    }

    /**
     * 尝试为给定物品添加药水效果。
     *
     * @param item
     * @param type
     * @param durationTicks
     * @param level
     */
    @JvmStatic
    fun setPotion(item: ItemStack, type: PotionEffectType, durationTicks: Int, level: Int) {
        if (hasItemMeta) PotionSetter.setPotion(
            item,
            type,
            durationTicks,
            level
        )
    }

    /**
     * 解冻附魔注册表
     */
    @Deprecated("已在 {@link SimplePlugin} 内部调用")
    @JvmStatic
    fun unfreezeEnchantRegistry() {
        if (MinecraftVersion.atLeast(V.v1_19)) {
            val mojMap: Boolean = isUsingMojangMappings()
            val enchantmentRegistry: Any = getEnchantRegistry()
            try {
                // works fine in versions (1.19.3 and up)
                ReflectionUtil.setDeclaredField(
                    enchantmentRegistry,
                    if (mojMap) "frozen" else "l",
                    false
                ) // MappedRegistry#frozen
                ReflectionUtil.setDeclaredField(
                    enchantmentRegistry,
                    if (mojMap) "unregisteredIntrusiveHolders" else "m",
                    IdentityHashMap<Any, Any>()
                ) // MappedRegistry#unregisteredIntrusiveHolders
            } catch (t: Throwable) {
                try {
                    // in (1.19 - 1.19.2) the obfuscation is different.
                    ReflectionUtil.setDeclaredField(
                        enchantmentRegistry,
                        if (mojMap) "frozen" else "ca",
                        false
                    ) // MappedRegistry#frozen
                } catch (tt: Throwable) {
                }
            }
        }
        // Unable to unfreeze (i.e. 1.20.2, we only support the latest subversion)
        if (MinecraftVersion.olderThan(V.v1_20)) {
            ReflectionUtil.setStaticField(Enchantment::class.java, "acceptingNew", true)
            clearLegacyEnchantMap()
        }
        enchantRegistryUnfrozen = true
    }

    /**
     * 重新冻结附魔注册表
     */
    @Deprecated("已在 {@link SimplePlugin} 内部调用")
    @JvmStatic
    fun freezeEnchantRegistry() {
        if (MinecraftVersion.atLeast(V.v1_19)) {
            val enchantmentRegistry: Any = getEnchantRegistry()
            val freezeMethod: Method = ReflectionUtil.getDeclaredMethod(
                enchantmentRegistry.javaClass,
                if (isUsingMojangMappings()) "freeze" else "l"
            )
            ReflectionUtil.invoke<Any?>(freezeMethod, enchantmentRegistry)
        }
        if (MinecraftVersion.olderThan(V.v1_20)) {
            clearLegacyEnchantMap()
            ReflectionUtil.invokeStatic<Any?>(Enchantment::class.java, "stopAcceptingRegistrations")
        }
    }

    private fun clearLegacyEnchantMap() {
        try {
            val enchantCommandClass: Class<*> =
                ReflectionUtil.lookupClass<Any>("org.bukkit.command.defaults.EnchantCommand")
            if (enchantCommandClass != null) {
                val enchants: MutableList<String> =
                    ReflectionUtil.getStaticFieldContent(enchantCommandClass, "ENCHANTMENT_NAMES")
                enchants.clear()
            }
        } catch (t: Throwable) {
        }
        // prob unsupported at server level anymore
    }

    /*
	 * Helper to get the registry object
	 */
    private fun getEnchantRegistry(): Any {
        val registryClass: Class<*> = ReflectionUtil.lookupClass<Any>("net.minecraft.core.registries.BuiltInRegistries")
        val enchantmentRegistry: Any = ReflectionUtil.getStaticFieldContent(
            registryClass,
            if (isUsingMojangMappings()) "ENCHANTMENT" else if (MinecraftVersion.equals(V.v1_19)) "g" else "f"
        )
        return enchantmentRegistry
    }

    /**
     * 尝试返回 I18N 本地化的显示名称；失败则返回
     * 首字母大写的 Material 名称。
     *
     * 需要 PaperSpigot。
     *
     * @param item 要获取 I18N 名称的 [ItemStack]
     * @return I18N 本地化名称或 Material 名称
     */
    @JvmStatic
    fun getI18NDisplayName(item: ItemStack): String {
        try {
            return item.javaClass.getDeclaredMethod("getI18NDisplayName").invoke(item) as String
        } catch (t: Throwable) {
            return ItemUtil.bountifyCapitalized(item.getType())
        }
    }

    /**
     * 返回 spigot 中配置的最大生命值
     *
     * @return 最大生命值，未找到则为 2048
     */
    @JvmStatic
    fun getMaxHealth(): Double {
        try {
            val health: String =
                Class.forName("org.spigotmc.SpigotConfig").getField("maxHealth").get(null).toString()
            return if (health.contains(".")) health.toDouble() else health.toInt().toDouble()
        } catch (t: Throwable) {
            return 2048.0
        }
    }

    /**
     * 返回统计数据是否不保存
     *
     * @return 若禁用了统计数据保存则为 true；否则或未运行
     * Spigot 时为 false
     */
    @JvmStatic
    fun isStatSavingDisabled(): Boolean {
        try {
            return Class.forName("org.spigotmc.SpigotConfig").getField("disableStatSaving").get(null) as Boolean
        } catch (ex: ReflectiveOperationException) {
            try {
                val cfg: YamlConfiguration = YamlConfiguration.loadConfiguration(File("spigot.yml"))
                return if (cfg.isSet("stats.disable-saving")) cfg.getBoolean("stats.disable-saving") else false
            } catch (t: Throwable) {
            }
        }
        // No Spigot
        return false
    }

    /**
     * 将非受检异常转换为受检异常
     *
     * @param throwable
     */
    @JvmStatic
    fun sneaky(throwable: Throwable) {
        try {
            SneakyThrow.sneaky(throwable)
        } catch (err: NoClassDefFoundError) {
            throw FoException(throwable)
        } catch (err: NoSuchFieldError) {
            throw FoException(throwable)
        } catch (err: NoSuchMethodError) {
            throw FoException(throwable)
        }
    }

    /**
     * 设置游戏规则
     *
     * @param world    要设置游戏规则的世界
     * @param gameRule 游戏规则
     * @param value    要设置的值（true/false）
     */
    @SuppressWarnings("rawtypes")
    @JvmStatic
    fun setGameRule(world: World, gameRule: String, value: Boolean) {
        try {
            if (MinecraftVersion.newerThan(V.v1_13)) {
                val rule: GameRule<Any> = GameRule.getByName<Any>(gameRule)
                    ?: throw IllegalArgumentException("Unknown game rule: " + gameRule)
                world.setGameRule(rule, value)
            } else world.setGameRuleValue(gameRule, "" + value)
        } catch (t: Throwable) {
            Common.error(t, "Game rule " + gameRule + " not found.")
        }
    }

    /**
     * 返回服务器名称标识（用于 BungeeCord）
     *
     * @return
     */
    @JvmStatic
    fun getServerName(): String {
        require(hasServerName()) { "Please write a \'server-name\' key to your server.properties according to https://mineacademy.org/server-properties (do NOT report this, this is NOT a bug)" }
        return serverName ?: ""
    }

    /**
     * 设置服务器名称标识（用于 BungeeCord）
     *
     * @param serverName
     */
    @JvmStatic
    fun setServerName(serverName: String) {
        Remain.serverName = serverName
    }

    /**
     * 若 server.properties 中的 server-name 属性被修改过则返回 true
     *
     * @return
     */
    @JvmStatic
    fun hasServerName(): Boolean {
        var serverName = serverName
        if (serverName == null) {
            loadServerName()
            serverName = Remain.serverName
        }
        return serverName != null && !serverName.isEmpty() && !serverName.contains(
            "mineacademy.org/server-properties"
        ) && !"undefined".equals(serverName) && !"Unknown Server".equals(serverName)
    }

    /**
     * 新版 Minecraft 缺少我们在 BungeeCord 中依赖的 server-name，
     * 将其恢复回来
     */
    private fun loadServerName() {
        try {
            // Check server.properties for a valid server-name key
            val serverProperties: File =
                File(SimplePlugin.getData().getParentFile().getParentFile(), "server.properties")
            val lines: MutableList<String> = FileUtil.readLines(serverProperties)
            lines.removeIf({ line -> line.equals("server-name=undefined") || line.equals("server-name=Unknown Server") })
            var oldName: String = ""
            for (line in lines) if (line.startsWith("server-name=")) {
                oldName = line.replace("server-name=", "")
                break
            }
            serverName = oldName
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    /**
     * 返回对应的 Java 主版本号，例如 Java 1.8 为 8，Java 11 为 11。
     *
     * @return
     */
    @JvmStatic
    fun getJavaVersion(): Int {
        return SimplePlugin.getJavaVersion() // The reason we have one in SimplePlugin is to NOT invoke the Remain class when calling
    }

    /**
     * 返回服务器的每秒刻数（需要 Paper，否则返回 20）
     *
     * @return
     */
    @JvmStatic
    fun getTPS(): Int {
        try {
            val getTPS: Method = Bukkit::class.java.getDeclaredMethod("getTPS", DoubleArray::class.java)
            return MathUtil.floor(if (getTPS == null) 20.0 else (getTPS.invoke(null) as DoubleArray)[0]) as Int
        } catch (ex: ReflectiveOperationException) {
            // Unsupported
            return 20
        }
    }

    /**
     * 尝试将玩家的渲染距离设为给定值；
     * 若发生反射异常（例如未使用 PaperSpigot
     * 或 MC 版本过旧）则返回 false。
     * @param player
     * @param viewDistanceChunks
     *
     * @return
     */
    @JvmStatic
    fun setViewDistance(player: Player, viewDistanceChunks: Int): Boolean {
        try {
            val setViewDistance: Method =
                Player::class.java.getDeclaredMethod("setViewDistance", Int::class.javaPrimitiveType!!)
            ReflectionUtil.invoke<Any?>(setViewDistance, player, viewDistanceChunks)
            return true
        } catch (ex: ReflectiveOperationException) {
            // Not using Paper or old MC version
            return false
        }
    }

    /**
     * 将可能是 MC 1.18 SectionPathData 的给定对象转换回其根数据，
     * 例如 [MemorySection]
     *
     * @param objectOrSectionPathData
     * @return
     */
    @Deprecated("旧代码，将被移除")
    @JvmStatic
    fun getRootOfSectionPathData(objectOrSectionPathData: Any): Any {
        var objectOrSectionPathData: Any = objectOrSectionPathData
        if (objectOrSectionPathData != null && objectOrSectionPathData.javaClass === sectionPathDataClass) objectOrSectionPathData =
            ReflectionUtil.invoke("getData", objectOrSectionPathData)
        return objectOrSectionPathData
    }

    /**
     * 若给定对象是内存节则返回 true
     *
     * @param obj
     * @return
     */
    @JvmStatic
    fun isMemorySection(obj: Any): Boolean {
        return obj != null && sectionPathDataClass === obj.javaClass
    }

    /**
     * 从对话上下文中获取会话数据映射。
     *
     * @param context
     * @return
     */
    @JvmStatic
    fun getAllSessionData(context: ConversationContext): MutableMap<Any, Any> {
        try {
            return context.getAllSessionData()
        } catch (err: NoSuchMethodError) {
            return ReflectionUtil.getFieldContent(context, "sessionData")
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // Getters for various server functions
    // ----------------------------------------------------------------------------------------------------
    /**
     * 此服务器是否支持原生计分板 API？
     *
     * @return 服务器是否支持原生计分板 API
     */
    @JvmStatic
    fun hasNewScoreboardAPI(): Boolean {
        return newScoreboardAPI
    }

    /**
     * 此服务器是否支持粒子？
     *
     * @return 服务器是否支持原生粒子 API
     */
    @JvmStatic
    fun hasParticleAPI(): Boolean {
        return hasParticleAPI
    }

    /**
     * 此服务器是否支持书本事件？
     *
     * @return 服务器是否支持书本事件
     */
    @JvmStatic
    fun hasBookEvent(): Boolean {
        return hasBookEvent
    }

    /**
     * 此服务器是否支持永久计分板标签？
     *
     * @return 服务器是否支持永久计分板标签
     */
    @JvmStatic
    fun hasScoreboardTags(): Boolean {
        return hasScoreboardTags
    }

    /**
     * 返回服务器版本是否支持 SpawnEggMeta
     *
     * @return 若支持刷怪蛋元数据则为 true
     */
    @JvmStatic
    fun hasSpawnEggMeta(): Boolean {
        return hasSpawnEggMeta
    }

    /**
     * 返回服务器版本是否支持 [YamlConfiguration.load]，
     * 否则你只能使用 [InputStream]
     *
     * @return
     */
    @JvmStatic
    fun hasYamlReaderLoad(): Boolean {
        return hasYamlReaderLoad
    }

    /**
     * 返回此 MC 是否可能为 1.3.2 或更高版本
     *
     * @return
     */
    @JvmStatic
    fun hasItemMeta(): Boolean {
        return hasItemMeta
    }

    /**
     * 返回 MC 版本是否为支持 HEX RGB 颜色的 1.16+
     *
     * @return
     */
    @JvmStatic
    fun hasHexColors(): Boolean {
        return MinecraftVersion.atLeast(V.v1_16)
    }

    /**
     * 返回 Entity 类是否有 addPassenger 方法
     *
     * @return
     */
    @JvmStatic
    fun hasAddPassenger(): Boolean {
        return hasAddPassenger
    }

    /**
     * 若存在复杂的 io.papermc.paper.event.player.AsyncChatEvent 则返回 true
     * @return
     */
    @JvmStatic
    fun hasAdventureChatEvent(): Boolean {
        return hasAdventureChatEvent
    }

    /**
     * 若玩家背包类有额外的背包内容则返回 true
     *
     * @return
     */
    @JvmStatic
    fun hasPlayerExtraInventoryContent(): Boolean {
        return hasPlayerExtraInventoryContent
    }

    /**
     * 若 Player 类有打开告示牌的方法则返回 true
     *
     * @return
     */
    @JvmStatic
    fun hasPlayerOpenSignMethod(): Boolean {
        return hasPlayerOpenSignMethod
    }

    /**
     * 若这是 Folia 服务器则返回 true
     *
     * @return
     */
    @JvmStatic
    fun isFolia(): Boolean {
        return isFolia
    }

    /**
     * 返回服务器是否运行 Paper（原 PaperSpigot）软件。
     *
     * Paper 是 Spigot 的一个分支，兼容大多数 Bukkit 插件。
     *
     * 我们使用 getTPS 方法判断是否安装了 Paper。
     *
     * @return 若服务器运行 Paper(Spigot) 则为 true
     */
    @JvmStatic
    fun isPaper(): Boolean {
        return isPaper
    }

    /**
     * 若使用的是 Mojang 映射则返回 true（注意 PluginDevLib 的 NMS
     * 不支持它们，但会安全地失败）
     *
     * @return
     */
    @JvmStatic
    fun isUsingMojangMappings(): Boolean {
        return isUsingMojangMappings
    }

    // ------------------------ Legacy ------------------------
    // return the legacy online player array
    private fun getPlayersLegacy(): Array<Player> {
        try {
            return getPlayersMethod!!.invoke(null) as Array<Player>
        } catch (ex: ReflectiveOperationException) {
            throw FoException(ex, "Reflection malfunction")
        }
    }

    // return the legacy get health int method
    private fun getHealhLegacy(entity: LivingEntity): Int {
        try {
            return getHealthMethod!!.invoke(entity) as Int
        } catch (ex: ReflectiveOperationException) {
            throw FoException(ex, "Reflection malfunction")
        }
    }

    // return the legacy get health int method
    private fun getMaxHealhLegacy(entity: LivingEntity): Int {
        try {
            val number: Any = LivingEntity::class.java.getMethod("getMaxHealth").invoke(entity)
            if (number is Double) return (number as Double).toInt()
            if (number is Integer) return number.toInt()
            return number.toString().toDouble().toInt()
        } catch (ex: ReflectiveOperationException) {
            throw FoException(ex, "Reflection malfunction")
        }
    }

    /**
     * 必须在你的插件中手动解冻，解决 https://github.com/kangarko/ChatControl-Red/issues/2662
     */
    @JvmStatic
    fun isEnchantRegistryUnfrozen(): Boolean {
        return enchantRegistryUnfrozen
    }

    /**
     * Bukkit 1.4 至 1.20.4 中使用的安全 NMS 前缀。
     */
    @Deprecated("仅供内部使用，在 Minecraft 1.20.5 及更高版本上已不再需要")
    @JvmStatic
    fun getNmsVersion(): String {
        return nmsVersion
    }
    // ------------------------ Utility ------------------------
    /**
     * 当消息包含悬停或点击事件（否则会被移除）时
     * 抛出。
     *
     * 不会检查此类消息。
     */
    object InteractiveTextFoundException : RuntimeException() {
        private const val serialVersionUID: Long = 1L
    }
}

/**
 * Spigot 的包装器
 */
internal object SneakyThrow {
    @JvmStatic
    fun sneaky(t: Throwable) {
        throw superSneaky<RuntimeException>(t)
    }

    @Throws(Throwable::class)
    private fun <T : Throwable> superSneaky(t: Throwable): T {
        throw t as T
    }
}

/**
 * bungee 聊天组件库的包装器
 */
internal object BungeeChatProvider {
    /**
     * 向玩家发送 JSON 组件消息
     *
     * @param sender
     * @param components
     */
    @JvmStatic
    fun sendComponent(sender: CommandSender, components: Any) {
        if (components is TextComponent) sendComponent0(sender, components as TextComponent)
        else sendComponent0(
            sender,
            *components as Array<BaseComponent>
        )
    }

    private fun sendComponent0(sender: CommandSender, vararg components: BaseComponent) {
        if (sender !is Player) {
            sendAsPlain(sender, *components)
            return
        }
        try {
            (sender as Player).spigot().sendMessage(*components)
        } catch (ex: Throwable) {
            if (MinecraftVersion.olderThan(V.v1_7)) sendAsPlain(
                sender,
                *components
            )
            else  // This is the minimum MC version that supports interactive chat
                if (MinecraftVersion.equals(V.v1_7)) {
                    val chatBaseComponentClass: Class<*> = getNMSClass("IChatBaseComponent", "N/A")
                    val packetClass: Class<*> = getNMSClass("PacketPlayOutChat", "N/A")
                    val chatBaseComponent: Any = Remain.toIChatBaseComponent(components)
                    val packet: Any = ReflectionUtil.instantiate(
                        ReflectionUtil.getConstructor(packetClass, chatBaseComponentClass),
                        chatBaseComponent
                    )
                    Remain.sendPacket(sender as Player, packet)
                } else {
                    // Ignore Cauldron
                    if (!Bukkit.getName().contains("Cauldron")) Common.throwError(
                        ex,
                        "Failed to send component: " + TextComponent.toLegacyText(*components) + " to " + sender.getName()
                    )
                    sendAsPlain(sender, *components)
                }
        }
    }

    private fun sendAsPlain(sender: CommandSender, vararg components: BaseComponent) {
        val plain: StringBuilder = StringBuilder()
        for (component in components) plain.append(component.toLegacyText().replace(ChatColor.COLOR_CHAR + "x", ""))
        val message: String = plain.toString()
        if (!message.isEmpty() && !"none".equals(message)) {
            val stripped: String =
                if (message.startsWith("[JSON]")) message.replaceFirst("\\[JSON\\]", "").trim() else message
            for (part in stripped.split("\n")) sender.sendMessage(part)
        }
    }
}

/**
 * 进度的包装器
 */
internal class AdvancementAccessor(message: String, icon: String, toastStyle: CompToastStyle) {
    private val key: NamespacedKey
    private val icon: String
    private val message: String
    private val toastStyle: CompToastStyle

    init {
        this.key = NamespacedKey(SimplePlugin.getInstance(), UUID.randomUUID().toString())
        this.message = message
        this.icon = icon
        this.toastStyle = toastStyle
    }

    fun show(player: Player) {
        this.loadAdvancement()
        this.grantAdvancement(player)
        Common.runLater(10, {
            this.revokeAdvancement(player)
            this.removeAdvancement()
        })
    }

    private fun loadAdvancement() {
        Bukkit.getUnsafe().loadAdvancement(this.key, this.compileJson0())
    }

    private fun compileJson0(): String {
        val json: JsonObject = JsonObject()
        val icon: JsonObject = JsonObject()
        if (MinecraftVersion.atLeast(V.v1_20)) {
            icon.addProperty("id", this.icon)
        } else icon.addProperty("item", this.icon)
        val display: JsonObject = JsonObject()
        display.add("icon", icon)
        display.addProperty("title", this.message)
        display.addProperty("description", "")
        display.addProperty("background", "minecraft:textures/gui/advancements/backgrounds/adventure.png")
        display.addProperty("frame", this.toastStyle.getKey())
        display.addProperty("announce_to_chat", false)
        display.addProperty("show_toast", true)
        display.addProperty("hidden", true)
        val criteria: JsonObject = JsonObject()
        val trigger: JsonObject = JsonObject()
        trigger.addProperty("trigger", "minecraft:impossible")
        criteria.add("impossible", trigger)
        json.add("criteria", criteria)
        json.add("display", display)
        return Gson().toJson(json)
    }

    private fun grantAdvancement(plazer: Player) {
        val adv: Advancement = this.getAdvancement()!!
        val progress: AdvancementProgress = plazer.getAdvancementProgress(adv)
        if (!progress.isDone()) progress.getRemainingCriteria().forEach({ crit -> progress.awardCriteria(crit) })
    }

    private fun revokeAdvancement(plazer: Player) {
        val adv: Advancement = this.getAdvancement()!!
        val prog: AdvancementProgress = plazer.getAdvancementProgress(adv)
        if (prog.isDone()) prog.getAwardedCriteria().forEach({ crit -> prog.revokeCriteria(crit) })
    }

    private fun removeAdvancement() {
        Bukkit.getUnsafe().removeAdvancement(this.key)
    }

    private fun getAdvancement(): Advancement? {
        return Bukkit.getAdvancement(this.key)
    }
}

internal object PotionSetter {
    /**
     * 尝试为给定物品添加某种药水效果
     *
     * @param item
     * @param type
     * @param durationTicks
     * @param level
     */
    @JvmStatic
    fun setPotion(item: ItemStack, type: PotionEffectType, durationTicks: Int, level: Int) {
        Valid.checkBoolean(
            item.getItemMeta() is PotionMeta,
            "Can only use setPotion for items with PotionMeta not: " + item.getItemMeta()
        )
        val meta: PotionMeta = item.getItemMeta() as PotionMeta
        val wrapped: PotionType? = PotionType.getByEffect(type)
        if (wrapped != null && MinecraftVersion.olderThan(V.v1_20)) try {
            meta.setBasePotionType(wrapped)
        } catch (ex: NoSuchMethodError) {
        }
        if (level > 0 && wrapped == null) {
            var potionDataClass: Class<*>? = null
            try {
                potionDataClass = ReflectionUtil.lookupClass<Any>("org.bukkit.potion.PotionData")
            } catch (e: Exception) {
            }
            if (potionDataClass != null) {
                val potionConst: Constructor<*> = ReflectionUtil.getConstructor(
                    potionDataClass,
                    PotionType::class.java,
                    Boolean::class.javaPrimitiveType!!,
                    Boolean::class.javaPrimitiveType!!
                )
                val potionData: Any = ReflectionUtil.instantiate(
                    potionConst,
                    if (level > 0 && wrapped != null) wrapped else PotionType.WATER,
                    false,
                    false
                )
                val setBasePotionData: Method? =
                    ReflectionUtil.getMethod(meta.javaClass, "setBasePotionData", potionDataClass)
                ReflectionUtil.invoke<Any?>(setBasePotionData!!, meta, potionData)
            }
        }
        // For some reason this does not get added so we have to add it manually on top of the lore
        if (MinecraftVersion.olderThan(V.v1_9)) {
            val itemData = item.getData()
            if (itemData != null && itemData.getData().toInt() === 0) {
                val lore: MutableList<String> = ArrayList()
                val potionLine: String = Common.colorize(
                    "&7" + ItemUtil.bountifyCapitalized(type) + " (" + TimeUtil.formatTimeColon((durationTicks / 20).toLong()) + ")"
                )
                lore.add(potionLine)
                val oldLore = meta.getLore()
                if (oldLore != null) for (otherLore in oldLore) if (!otherLore.contains(potionLine)) lore.add(
                    otherLore
                )
                itemData.setData(45.toByte())
                meta.setDisplayName(Common.colorize("&rPotion Of " + ItemUtil.bountifyCapitalized(type)))
                meta.setLore(lore)
            }
        }
        //meta.setMainEffect(type);
        meta.addCustomEffect(PotionEffect(type, durationTicks, level - 1), true)
        item.setItemMeta(meta)
    }
}
