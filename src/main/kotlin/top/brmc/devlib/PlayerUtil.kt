package top.brmc.devlib

import java.io.File
import java.io.FileReader
import java.util.Arrays
import java.util.Collections
import java.util.HashMap
import java.util.TreeMap
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Consumer
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.OfflinePlayer
import org.bukkit.Statistic
import org.bukkit.Statistic.Type
import org.bukkit.World
import org.bukkit.block.BlockFace
import org.bukkit.entity.EntityType
import org.bukkit.entity.Item
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.PlayerInventory
import org.bukkit.metadata.FixedMetadataValue
import org.bukkit.metadata.MetadataValue
import org.bukkit.permissions.Permissible
import org.bukkit.plugin.Plugin
import org.bukkit.potion.PotionEffect
import org.bukkit.scheduler.BukkitTask
import org.bukkit.util.Vector
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.jsonsimple.JSONObject
import top.brmc.devlib.jsonsimple.JSONParser
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.model.HookManager
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompAttribute
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.CompProperty
import top.brmc.devlib.remain.Remain

/**
 * 管理玩家的工具类。
 */
object PlayerUtil {
    /**
     * 玩家物品栏大小，即 3 行 + 快捷栏 1 行，也就是 9 * 4 = 36。
     */
    const val PLAYER_INV_SIZE: Int = 36

    /**
     * 存储方块朝向，供后续转换使用
     */
    private val FACE_AXIS: Array<BlockFace> =
        arrayOf<BlockFace>(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)
    private val FACE_RADIAL: Array<BlockFace> = arrayOf<BlockFace>(
        BlockFace.NORTH,
        BlockFace.NORTH_EAST,
        BlockFace.EAST,
        BlockFace.SOUTH_EAST,
        BlockFace.SOUTH,
        BlockFace.SOUTH_WEST,
        BlockFace.WEST,
        BlockFace.NORTH_WEST
    )

    /**
     * 存储当前待处理的标题动画任务列表，用于将标题恢复为原始标题
     */
    private val titleRestoreTasks: MutableMap<UUID, BukkitTask> = ConcurrentHashMap()

    /**
     * 存储临时保存的玩家物品栏、生命值、属性及其他状态
     */
    private val storedPlayerStates: MutableMap<UUID, SerializedMap> = HashMap()

    // ------------------------------------------------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 在主线程用带颜色的消息踢出玩家
     *
     * @param player
     * @param message
     */
    @JvmStatic
    fun kick(player: Player, vararg message: String) {
        if (Bukkit.isPrimaryThread()) player.kickPlayer(Common.colorize(*message))
        else Common.runLater({ player.kickPlayer(Common.colorize(*message)) })
    }

    /**
     * 返回玩家的连接延迟（ping），单位毫秒
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getPing(player: Player): Int {
        return Remain.getPing(player)
    }

    /**
     * 将玩家注视方向转换为方块朝向
     * 来源：https://bukkit.org/threads/400099/
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getFacing(player: Player): BlockFace {
        return getFacing(player.getLocation().getYaw(), false)
    }

    /**
     * 将玩家注视方向转换为方块朝向
     * 来源：https://bukkit.org/threads/400099/
     *
     * @param player
     * @param useSubDirections
     * @return
     */
    @JvmStatic
    fun getFacing(player: Player, useSubDirections: Boolean): BlockFace {
        return getFacing(player.getLocation().getYaw(), useSubDirections)
    }

    /**
     * 将给定 yaw 转换为方块朝向
     * 来源：https://bukkit.org/threads/400099/
     *
     * @param yaw
     * @param useSubDirections
     * @return
     */
    @JvmStatic
    fun getFacing(yaw: Float, useSubDirections: Boolean): BlockFace {
        if (useSubDirections) return FACE_RADIAL[Math.round(yaw / 45.0f) and 7].getOppositeFace()
        return FACE_AXIS[Math.round(yaw / 90.0f) and 3].getOppositeFace()
    }

    /**
     * 从 BlockFace 返回 yaw
     *
     * @param face
     * @param useSubDirections
     * @return
     */
    @JvmStatic
    fun getFacing(face: BlockFace, useSubDirections: Boolean): Int {
        return (if (useSubDirections) face.ordinal * 45 else face.ordinal * 90) - 180
    }

    /**
     * 将给定 yaw 转换为最接近的有效方块朝向，再转回 yaw
     *
     * 用于将实体对齐朝向 4 个或 8 个方向之一，而无需你
     * 站得笔直。
     *
     * @param yaw
     * @param useSubDirections
     * @return
     */
    @JvmStatic
    fun alignYaw(yaw: Float, useSubDirections: Boolean): Float {
        val face: BlockFace = getFacing(yaw, useSubDirections)
        return getFacing(face, useSubDirections).toFloat()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Statistics
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回玩家在服务器上花费的总时长。
     * 若删除主世界文件夹中的 playerdata 文件夹，该值会重置。
     *
     * **Minecraft 1.12 及更早版本返回 tick 值，否则返回
     * 分钟数！**
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun getPlayTimeTicksOrSeconds(player: OfflinePlayer): Long {
        val playTime: Statistic = Remain.getPlayTimeStatisticName()
        return getStatistic(player, playTime)
    }

    /**
     * 返回所有玩过的离线玩家的统计数据
     *
     * @param statistic
     * @return
     */
    @JvmStatic
    fun getStatistics(statistic: Statistic): TreeMap<Long, OfflinePlayer> {
        return getStatistics(statistic, null, null)
    }

    /**
     * 返回所有玩过的离线玩家的统计数据
     *
     * @param statistic
     * @param material
     * @return
     */
    @JvmStatic
    fun getStatistics(statistic: Statistic, material: Material): TreeMap<Long, OfflinePlayer> {
        return getStatistics(statistic, material, null)
    }

    /**
     * 返回所有玩过的离线玩家的统计数据
     *
     * @param statistic
     * @param entityType
     * @return
     */
    @JvmStatic
    fun getStatistics(statistic: Statistic, entityType: EntityType): TreeMap<Long, OfflinePlayer> {
        return getStatistics(statistic, null, entityType)
    }

    /**
     * 返回所有玩过的离线玩家的统计数据
     *
     * @param statistic
     * @param material
     * @param entityType
     * @return
     */
    @JvmStatic
    fun getStatistics(
        statistic: Statistic,
        material: Material?,
        entityType: EntityType?
    ): TreeMap<Long, OfflinePlayer> {
        val statistics: TreeMap<Long, OfflinePlayer> = TreeMap(Collections.reverseOrder())
        for (offline in Bukkit.getOfflinePlayers()) {
            val time: Long = getStatistic(offline, statistic, material, entityType)
            statistics.put(time, offline)
        }
        return statistics
    }

    /**
     * 返回在线玩家的某项统计数据
     *
     * @param player
     * @param statistic
     * @return
     */
    @JvmStatic
    fun getStatistic(player: OfflinePlayer, statistic: Statistic): Long {
        return getStatistic(player, statistic, null, null)
    }

    /**
     * 返回在线玩家的某项统计数据
     *
     * @param player
     * @param statistic
     * @param material
     * @return
     */
    @JvmStatic
    fun getStatistic(player: OfflinePlayer, statistic: Statistic, material: Material): Long {
        return getStatistic(player, statistic, material, null)
    }

    /**
     * 返回在线玩家的某项统计数据
     *
     * @param player
     * @param statistic
     * @param entityType
     * @return
     */
    @JvmStatic
    fun getStatistic(player: OfflinePlayer, statistic: Statistic, entityType: EntityType): Long {
        return getStatistic(player, statistic, null, entityType)
    }

    /**
     * 返回在线玩家的某项统计数据
     *
     * @param player
     * @param statistic
     * @return
     */
    private fun getStatistic(
        player: OfflinePlayer,
        statistic: Statistic,
        material: Material?,
        entityType: EntityType?
    ): Long {
        // Return live statistic for up to date data and best performance if possible
        if (player.isOnline()) {
            val online: Player = player.getPlayer()!!
            if (statistic.getType() === Type.UNTYPED) return online.getStatistic(statistic).toLong()
            else if (statistic.getType() === Type.ENTITY) return online.getStatistic(statistic, entityType!!).toLong()
            return online.getStatistic(statistic, material!!).toLong()
        }
        // Otherwise read his stats file
        return getStatisticFile(player, statistic, material, entityType)
    }

    // Read json file for the statistic
    private fun getStatisticFile(
        player: OfflinePlayer,
        statistic: Statistic,
        material: Material?,
        entityType: EntityType?
    ): Long {
        val worldFolder: File = File(Bukkit.getServer().getWorlds().get(0).getWorldFolder(), "stats")
        val statFile: File = File(worldFolder, player.getUniqueId().toString() + ".json")
        if (statFile.exists()) try {
            val json: JSONObject = JSONParser.deserialize(FileReader(statFile)) as JSONObject
            val name: String = Remain.getNMSStatisticName(statistic, material, entityType)!!
            var section: JSONObject? = json.getObject("stats")
            var result: Long = 0
            for (part in name.split("\\:")) {
                var part: String = part
                part = part.replace(".", ":")
                if (section != null) {
                    val nextSection: JSONObject? = section.getObject(part)
                    if (nextSection == null) {
                        result = java.lang.Long.parseLong(if (section.containsKey(part)) section.get(part).toString() else "0")
                        break
                    }
                    section = nextSection
                }
            }
            return result
        } catch (t: Throwable) {
            throw FoException(t)
        }
        return 0
    }

    // ------------------------------------------------------------------------------------------------------------
    // Permissions
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定发送者是否拥有某权限
     *
     * @param sender
     * @param permission
     * @return
     */
    @JvmStatic
    fun hasPerm(sender: Permissible, permission: String): Boolean {
        Valid.checkNotNull(sender, "Cannot call PlayerUtil#hasPerm() for null sender!")
        if (permission == null) {
            Common.log("THIS IS NOT AN ACTUAL ERROR, YOUR PLUGIN WILL WORK FINE")
            Common.log("Internal check got null permission as input, this is no longer allowed.")
            Common.log("We\'ll return true to prevent errors. Contact developers of " + SimplePlugin.getNamed())
            Common.log("to get it solved and include the fake error below:")
            Throwable().printStackTrace()
            return true
        }
        Valid.checkBoolean(
            !permission.contains("{plugin_name}") && !permission.contains("{plugin_name_lower}"),
            "Found {plugin_name} variable calling hasPerm(" + sender + ", " + permission + ")." + "This is now disallowed, contact plugin authors to put " + SimplePlugin.getNamed()
                .lowercase() + " in their permission."
        )
        return sender.hasPermission(permission)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Inventory
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 将玩家几乎所有可拥有的旗标，例如
     * 飞行等，恢复正常
     *
     * 还会将游戏模式设为生存
     *
     * 典型用法：小游戏插件 - 让玩家加入竞技场前调用
     *
     * 甚至会禁用 Essentials 上帝模式并移除隐身（支持大多数隐身插件）。
     *
     * @param player
     * @param cleanInventory
     */
    @JvmStatic
    fun normalize(player: Player, cleanInventory: Boolean) {
        normalize(player, cleanInventory, true)
    }

    /**
     * 将玩家几乎所有可拥有的旗标，例如
     * 飞行等，恢复正常
     *
     * 还会将游戏模式设为生存
     *
     * 典型用法：小游戏插件 - 让玩家加入竞技场前调用
     *
     * 甚至会禁用 Essentials 上帝模式。
     *
     * @param player
     * @param cleanInventory
     * @param removeVanish   是否移除玩家的隐身？支持大多数隐身插件
     */
    @JvmStatic
    fun normalize(player: Player, cleanInventory: Boolean, removeVanish: Boolean) {
        HookManager.setGodMode(player, false)
        player.setGameMode(GameMode.SURVIVAL)
        if (cleanInventory) {
            cleanInventoryAndFood(player)
            try {
                CompAttribute.MAX_HEALTH.set(player, 20.0)
                CompAttribute.ATTACK_SPEED.set(player, 4.0)
            } catch (t: Throwable) {
                try {
                    player.setMaxHealth(20.0)
                } catch (tt: Throwable) {
                    try {
                        player.resetMaxHealth()
                    } catch (ttt: Throwable) {
                    }
                }
            }
            // Minecraft 1.2.5 lol
            try {
                player.setHealth(20.0)
            } catch (t: Throwable) {
                // Try attribute way
                try {
                    val maxHealthAttr: Double = CompAttribute.MAX_HEALTH.get(player)!!
                    player.setHealth(maxHealthAttr)
                } catch (tt: Throwable) {
                }
            }
            // silence if a third party plugin is controlling health
            player.setHealthScaled(false)
            for (potion in player.getActivePotionEffects()) player.removePotionEffect(potion.getType())
        }
        player.setTotalExperience(0)
        player.setLevel(0)
        player.setExp(0.0f)
        player.resetPlayerTime()
        player.resetPlayerWeather()
        player.setFallDistance(0f)
        CompProperty.INVULNERABLE.apply(player, false)
        CompProperty.GLOWING.apply(player, false)
        CompProperty.SILENT.apply(player, false)
        player.setAllowFlight(false)
        player.setFlying(false)
        player.setFlySpeed(0.1f)
        player.setWalkSpeed(0.2f)
        player.setCanPickupItems(true)
        player.setVelocity(Vector(0, 0, 0))
        player.eject()
        EntityUtil.removeVehiclesAndPassengers(player)
        if (removeVanish) try {
            if (player.hasMetadata("vanished")) {
                val plugin: Plugin? = player.getMetadata("vanished").get(0).getOwningPlugin()
                if (plugin != null) player.removeMetadata("vanished", plugin)
            }
            for (other in Remain.getOnlinePlayers()) if (!other.getName().equals(player.getName()) && !other.canSee(
                    player
                )
            ) other.showPlayer(player)
        } catch (err: NoSuchMethodError) {
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    /*
	 * Cleans players inventory and restores food levels
	 */
    private fun cleanInventoryAndFood(player: Player) {
        player.getInventory().setArmorContents(arrayOfNulls<ItemStack>(4))
        player.getInventory().setContents(arrayOfNulls<ItemStack>(player.getInventory().getContents().size))
        try {
            player.getInventory()
                .setExtraContents(arrayOfNulls<ItemStack>(player.getInventory().getExtraContents().size))
        } catch (err: NoSuchMethodError) {
        }
        /* old MC */
        player.setFireTicks(0)
        player.setFoodLevel(20)
        player.setExhaustion(0f)
        player.setSaturation(10f)
        player.setVelocity(Vector(0, 0, 0))
    }

    /**
     * 若玩家普通物品栏和盔甲栏都为空则返回 true
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun hasEmptyInventory(player: Player): Boolean {
        val inv: Array<ItemStack?> = player.getInventory().getContents()
        val armor: Array<ItemStack?> = player.getInventory().getArmorContents()
        val everything: Array<Any> = Common.joinArrays(inv, armor)
        for (i in everything) if (i is ItemStack) if ((i as ItemStack).getType() !== Material.AIR) return false
        return true
    }

    // ------------------------------------------------------------------------------------------------------------
    // Player states
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 将玩家快照设为存储在本地缓存中
     *
     * @param player
     */
    @JvmStatic
    fun storeState(player: Player) {
        Valid.checkBoolean(
            !hasStoredState(player),
            "Player " + player.getName() + " already has a stored state!"
        )
        val data: SerializedMap = SerializedMap.ofArray(
            "gameMode",
            player.getGameMode(),
            "content",
            player.getInventory().getContents(),
            "armorContent",
            player.getInventory().getArmorContents(),
            "maxHealth",
            Remain.getMaxHealth(player),
            "health",
            Remain.getHealth(player),
            "healthScaled",
            player.isHealthScaled(),
            "remainingAir",
            player.getRemainingAir(),
            "maximumAir",
            player.getMaximumAir(),
            "fallDistance",
            player.getFallDistance(),
            "fireTicks",
            player.getFireTicks(),
            "totalExp",
            player.getTotalExperience(),
            "level",
            player.getLevel(),
            "exp",
            player.getExp(),
            "foodLevel",
            player.getFoodLevel(),
            "exhaustion",
            player.getExhaustion(),
            "saturation",
            player.getSaturation(),
            "flySpeed",
            player.getFlySpeed(),
            "walkSpeed",
            player.getWalkSpeed(),
            "potionEffects",
            player.getActivePotionEffects()
        )
        // Attributes
        val attributes: MutableMap<CompAttribute, Double> = HashMap()
        for (attribute in CompAttribute.values()) {
            val value: Double? = attribute.get(player)
            if (value != null) attributes.put(attribute, value)
        }
        data.put("attributes", attributes)
        // From now on we have to surround each method with try-catch since
        // those are not available in older MC versions
        try {
            data.put("extraContent", player.getInventory().getExtraContents())
        } catch (t: Throwable) {
        }
        try {
            data.put("invulnerable", player.isInvulnerable())
        } catch (t: Throwable) {
        }
        try {
            data.put("silent", player.isSilent())
        } catch (t: Throwable) {
        }
        try {
            data.put("glowing", player.isGlowing())
        } catch (t: Throwable) {
        }
        storedPlayerStates.put(player.getUniqueId(), data)
    }

    /**
     * 恢复玩家物品栏和属性
     *
     * @param player
     */
    @JvmStatic
    fun restoreState(player: Player) {
        val data: SerializedMap = storedPlayerStates.remove(player.getUniqueId())
            ?: throw FoException("Player " + player.getName() + " does not have a stored game state!")
        player.setGameMode(data.get("gameMode", GameMode::class.java)!!)
        player.getInventory().setContents(data.getObject("content") as Array<ItemStack>)
        player.getInventory().setArmorContents(data.getObject("armorContent") as Array<ItemStack>)
        player.setMaxHealth(data.getInteger("maxHealth")!!.toDouble())
        player.setHealth(data.getInteger("health")!!.toDouble())
        player.setHealthScaled(data.getBoolean("healthScaled")!!)
        player.setRemainingAir(data.getInteger("remainingAir")!!.toInt())
        player.setMaximumAir(data.getInteger("maximumAir")!!.toInt())
        player.setFallDistance(data.getFloat("fallDistance")!!)
        player.setFireTicks(data.getInteger("fireTicks")!!.toInt())
        player.setTotalExperience(data.getInteger("totalExp")!!.toInt())
        player.setLevel(data.getInteger("level")!!.toInt())
        player.setExp(data.getFloat("exp")!!)
        player.setFoodLevel(data.getInteger("foodLevel")!!.toInt())
        player.setExhaustion(data.getFloat("exhaustion")!!)
        player.setSaturation(data.getFloat("saturation")!!)
        player.setFlySpeed(data.getFloat("flySpeed")!!)
        player.setWalkSpeed(data.getFloat("walkSpeed")!!)
        // Remove old potion effects
        for (effect in player.getActivePotionEffects()) player.removePotionEffect(effect.getType())
        // And add news
        for (effect in data.getList("potionEffects", PotionEffect::class.java)) player.addPotionEffect(effect)
        // Attributes
        val attributes: MutableMap<CompAttribute, Double> = data.getObject("attributes") as MutableMap<CompAttribute, Double>
        for (entry in attributes.entries) entry.key.set(player, entry.value)
        // From now on we have to surround each method with try-catch since
        // those are not available in older MC versions
        try {
            player.getInventory().setExtraContents(data.getObject("extraContent") as Array<ItemStack>)
        } catch (t: Throwable) {
        }
        try {
            player.setInvulnerable(data.getBoolean("invulnerable")!!)
        } catch (t: Throwable) {
        }
        try {
            player.setSilent(data.getBoolean("silent")!!)
        } catch (t: Throwable) {
        }
        try {
            player.setGlowing(data.getBoolean("glowing")!!)
        } catch (t: Throwable) {
        }
    }

    /**
     * 若玩家有已存储的物品栏和属性快照则返回 true
     * @param player
     *
     * @return
     */
    @JvmStatic
    fun hasStoredState(player: Player): Boolean {
        return storedPlayerStates.containsKey(player.getUniqueId())
    }

    // ------------------------------------------------------------------------------------------------------------
    // Vanish
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回玩家是否隐身，见 [isVanished]，或另一玩家是否能看见他
     *
     * @param player
     * @param otherPlayer
     * @return
     */
    @JvmStatic
    fun isVanished(player: Player, otherPlayer: Player?): Boolean {
        if (otherPlayer != null && !otherPlayer.canSee(player)) return true
        return isVanished(player)
    }

    /**
     * 若玩家隐身则返回 true。我们检查大多数插件（CMI、Essentials 等）支持的 "vanished"
     * 元数据值
     *
     * 隐身药水或旁观者模式不会返回 true。
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun isVanished(player: Player): Boolean {
        val list: MutableList<MetadataValue> = player.getMetadata("vanished")
        for (meta in list) if (meta.asBoolean()) return true
        return false
    }

    /**
     * 使用元数据、Essentials、CMI 和 NMS 隐形更新玩家的隐身状态。
     *
     * @param player
     * @param vanished
     */
    @JvmStatic
    fun setVanished(player: Player, vanished: Boolean) {
        // Hook into other plugins
        HookManager.setVanished(player, vanished)
        // Clear any previous metadata
        val it: Iterator<MetadataValue> = player.getMetadata("vanished").iterator()
        while (it.hasNext()) {
            val meta: MetadataValue = it.next()
            if (meta.asBoolean()) meta.invalidate()
        }
        // Re-add metadata if vanished
        if (vanished) player.setMetadata("vanished", FixedMetadataValue(SimplePlugin.getInstance(), true))
        // NMS
        Remain.setInvisible(player, vanished)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Nicks
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回匹配给定昵称且未隐身的玩家
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun getPlayerByNickNoVanish(name: String): Player? {
        return getPlayerByNick(name, false)
    }

    /**
     * 返回给定名称或昵称对应的玩家
     *
     * @param name
     * @param ignoreVanished
     * @return
     */
    @JvmStatic
    fun getPlayerByNick(name: String, ignoreVanished: Boolean): Player? {
        val found: Player? = lookupNickedPlayer0(name)
        if (ignoreVanished && found != null && isVanished(found)) return null
        return found
    }

    private fun lookupNickedPlayer0(name: String): Player? {
        var found: Player? = null
        var delta: Int = Integer.MAX_VALUE
        for (player in Remain.getOnlinePlayers()) {
            if (player.getName().equals(name, ignoreCase = true)) return player
            val nick: String = HookManager.getNickColorless(player)
            if (nick.lowercase().startsWith(name.lowercase())) {
                val curDelta: Int = Math.abs(nick.length - name.length)
                if (curDelta < delta) {
                    found = player
                    delta = curDelta
                }
                if (curDelta == 0) break
            }
        }
        return found
    }

    /**
     * 执行异步玩家查找，然后在同步任务中运行操作
     *
     * @param name
     * @param syncCallback
     */
    @JvmStatic
    fun lookupOfflinePlayerAsync(name: String, syncCallback: Consumer<OfflinePlayer>) {
        Common.runAsync({
            // If the given name is a nick, try to get the real name
            val parsedName: String = HookManager.getNameFromNick(name)
            val offlinePlayer: OfflinePlayer = Bukkit.getOfflinePlayer(parsedName)
            Common.runLater({ syncCallback.accept(offlinePlayer) })
        })
    }

    // ----------------------------------------------------------------------------------------------------
    // Animation
    // ----------------------------------------------------------------------------------------------------
    /**
     * 向玩家发送动画标题。颜色会被替换。
     *
     * @param menu           该菜单
     * @param player         该玩家
     * @param temporaryTitle 动画标题
     * @param oldTitle       要恢复的旧标题
     * @param duration       持续时间（tick）
     */
    @JvmStatic
    fun updateInventoryTitle(
        menu: Menu,
        player: Player,
        temporaryTitle: String,
        oldTitle: String,
        duration: Int
    ) {
        Valid.checkNotNull(menu, "Menu == null")
        Valid.checkNotNull(player, "Player == null")
        Valid.checkNotNull(temporaryTitle, "Title == null")
        Valid.checkNotNull(oldTitle, "Old Title == null")
        // Send the packet
        updateInventoryTitle(
            player,
            if (MinecraftVersion.atLeast(V.v1_13)) temporaryTitle.replace("%", "%%") else temporaryTitle
        )
        // Prevent flashing titles
        var pending: BukkitTask? = titleRestoreTasks.get(player.getUniqueId())
        if (pending != null) pending.cancel()
        pending = Common.runLater(duration, {
            val futureMenu: Menu? = Menu.getMenu(player)
            if (futureMenu != null && futureMenu.javaClass.getName()
                    .equals(menu.javaClass.getName())
            ) updateInventoryTitle(player, oldTitle)
        })
        val uid: UUID = player.getUniqueId()
        titleRestoreTasks.put(uid, pending!!)
        // Prevent overloading the map so remove the key afterwards
        Common.runLater(duration + 1, {
            if (titleRestoreTasks.containsKey(uid)) titleRestoreTasks.remove(
                uid
            )
        })
    }

    /**
     * 更新玩家物品栏标题而不关闭窗口
     *
     * @param player 该玩家
     * @param title  新标题
     */
    @JvmStatic
    fun updateInventoryTitle(player: Player, title: String) {
        Remain.updateInventoryTitle(player, title)
    }

    // ----------------------------------------------------------------------------------------------------
    // Inventory manipulation
    // ----------------------------------------------------------------------------------------------------
    /**
     * 尝试检索与给定物品相似（见 [ItemUtil.isSimilar]）的
     * 第一个物品。
     *
     * @param player
     * @param item   找到的物品，若没有则为 null
     * @return
     */
    @JvmStatic
    fun getFirstItem(player: Player, item: ItemStack): ItemStack? {
        for (otherItem in player.getInventory().getContents()) if (otherItem != null && ItemUtil.isSimilar(
                otherItem,
                item
            )
        ) return otherItem
        return null
    }

    /**
     * 拿走给定数量的给定材质，若玩家身上足够拿则返回 true
     * （否则不做任何操作）
     *
     * @param player
     * @param material
     * @param amount
     * @return
     */
    @JvmStatic
    fun take(player: Player, material: CompMaterial, amount: Int): Boolean {
        var amount: Int = amount
        if (!containsAtLeast(player, amount, material)) return false
        val inventory: Inventory = player.getInventory()
        val content: Array<ItemStack?> = inventory.getContents()
        for (slot in content.indices) {
            val item: ItemStack? = content[slot]
            if (item != null && material.`is`(item)) {
                val itemAmount: Int = item.getAmount()
                val newAmount: Int = itemAmount - amount
                if (newAmount < 0) {
                    amount = amount - itemAmount
                    content[slot] = null
                } else {
                    item.setAmount(newAmount)
                    content[slot] = item
                    break
                }
            }
        }
        inventory.setContents(content)
        return true
    }

    /**
     * 扫描物品栏，移除找到的第一个匹配给定材质的物品中的
     * 一件
     *
     * @param player
     * @param material
     * @return
     */
    @JvmStatic
    fun takeFirstOnePiece(player: Player, material: CompMaterial): Boolean {
        for (item in player.getInventory().getContents()) if (item != null && material.`is`(item)) {
            takeOnePiece(player, item)
            return true
        }
        return false
    }

    /**
     * 移除给定物品堆中的一件，
     * 若物品只有 1 个则将槽位设为空气
     *
     * 这会将给定物品堆的数量设为当前数量 -1，
     * 且不会自动移除物品
     *
     * @param player
     * @param item
     */
    @JvmStatic
    fun takeOnePiece(player: Player, item: ItemStack) {
        Remain.takeItemOnePiece(player, item)
    }

    /**
     * 返回玩家是否拥有足够数量的给定材质
     *
     * @param player
     * @param atLeastSize
     * @param material
     * @return
     */
    @JvmStatic
    fun containsAtLeast(player: Player, atLeastSize: Int, material: CompMaterial): Boolean {
        var foundSize: Int = 0
        for (item in player.getInventory()
            .getContents()) if (item != null && item.getType() === material.getMaterial()) foundSize += item.getAmount()
        return foundSize >= atLeastSize
    }

    /**
     * 尝试搜索并将第一个相似物品堆替换为新的
     *
     * @param inv
     * @param search
     * @param replaceWith
     * @return 若替换成功则返回 true
     */
    @JvmStatic
    fun updateInvSlot(inv: Inventory, search: ItemStack, replaceWith: ItemStack): Boolean {
        Valid.checkNotNull(inv, "Inv = null")
        for (i in 0..<inv.getSize()) {
            val slot: ItemStack? = inv.getItem(i)
            if (slot != null && ItemUtil.isSimilar(slot, search)) {
                inv.setItem(i, replaceWith)
                return true
            }
        }
        return false
    }

    /**
     * 尝试向玩家物品栏添加物品，
     * 若全部添加成功则返回 true。若玩家
     * 物品栏已满，我们会在附近掉落物品并返回 false。
     *
     * @param player
     * @param items
     * @return 若物品栏已满、部分物品掉在地上则返回 false，比如话筒
     */
    @JvmStatic
    fun addItemsOrDrop(player: Player, vararg items: ItemStack): Boolean {
        val leftovers: MutableMap<Int, ItemStack> = addItems(player.getInventory(), *items)
        val world: World = player.getWorld()
        val location: Location = player.getLocation()
        for (leftover in leftovers.values) {
            val item: Item = world.dropItem(location, leftover)
            item.setPickupDelay(2 * 20)
        }
        return leftovers.isEmpty()
    }

    /**
     * 尝试向物品栏添加物品，
     * 返回未能存下的部分
     *
     * @param inventory
     * @param items
     * @return
     */
    @JvmStatic
    fun addItems(inventory: Inventory, items: MutableCollection<ItemStack>): MutableMap<Int, ItemStack> {
        return addItems(inventory, *items.toTypedArray())
    }

    /**
     * 尝试向物品栏添加物品，
     * 返回未能存下的部分
     *
     * @param inventory
     * @param items
     * @return
     */
    @JvmStatic
    fun addItems(inventory: Inventory, vararg items: ItemStack): MutableMap<Int, ItemStack> {
        return addItems(inventory, 0, *items)
    }

    /**
     * 尝试向物品栏添加物品，
     * 返回未能存下的部分
     *
     * 将 oversizedStack 设为低于正常堆叠大小以禁用超大堆叠
     *
     * @param inventory
     * @param oversizedStacks
     * @param items
     * @return
     */
    private fun addItems(
        inventory: Inventory,
        oversizedStacks: Int,
        vararg items: ItemStack
    ): MutableMap<Int, ItemStack> {
        if (isCombinedInv(inventory)) {
            val fakeInventory: Inventory = makeTruncatedInv(inventory as PlayerInventory)
            val overflow: MutableMap<Int, ItemStack> =
                addItems(fakeInventory, oversizedStacks, *items)
            for (i in 0..<fakeInventory.getContents().size) inventory.setItem(i, fakeInventory.getContents()[i])
            return overflow
        }
        val left: MutableMap<Int, ItemStack> = HashMap()
        // combine items
        val combined: Array<ItemStack?> = arrayOfNulls<ItemStack>(items.size)
        for (item in items) {
            if (item == null || item.getAmount() < 1) continue
            for (j in combined.indices) {
                val existing: ItemStack? = combined[j]
                if (existing == null) {
                    combined[j] = item.clone()
                    break
                }
                if (existing.isSimilar(item)) {
                    existing.setAmount(existing.getAmount() + item.getAmount())
                    break
                }
            }
        }
        for (i in combined.indices) {
            val item: ItemStack? = combined[i]
            if (item == null || item.getType() === Material.AIR) continue
            while (true) {
                // Do we already have a stack of it?
                val maxAmount: Int =
                    if (oversizedStacks > item.getType().getMaxStackSize()) oversizedStacks else item.getType()
                        .getMaxStackSize()
                val firstPartial: Int = firstPartial(inventory, item, maxAmount)
                // Drat! no partial stack
                if (firstPartial == -1) {
                    // Find a free spot!
                    val firstFree: Int = inventory.firstEmpty()
                    if (firstFree == -1) {
                        // No space at all!
                        left.put(i, item)
                        break
                    }
                    // More than a single stack!
                    if (item.getAmount() > maxAmount) {
                        val stack: ItemStack = item.clone()
                        stack.setAmount(maxAmount)
                        inventory.setItem(firstFree, stack)
                        item.setAmount(item.getAmount() - maxAmount)
                    } else {
                        // Just store it
                        inventory.setItem(firstFree, item)
                        break
                    }
                } else {
                    // So, apparently it might only partially fit, well lets do just that
                    val partialItem: ItemStack = inventory.getItem(firstPartial)!!
                    val amount: Int = item.getAmount()
                    val partialAmount: Int = partialItem.getAmount()
                    // Check if it fully fits
                    if (amount + partialAmount <= maxAmount) {
                        partialItem.setAmount(amount + partialAmount)
                        break
                    }
                    // It fits partially
                    partialItem.setAmount(maxAmount)
                    item.setAmount(amount + partialAmount - maxAmount)
                }
            }
        }
        return left
    }

    // ----------------------------------------------------------------------------------------------------
    // Utility
    // ----------------------------------------------------------------------------------------------------
    /**
     * 返回第一个相似物品堆
     *
     * @param inventory
     * @param item
     * @param maxAmount
     * @return
     */
    private fun firstPartial(inventory: Inventory, item: ItemStack, maxAmount: Int): Int {
        if (item == null) return -1
        val stacks: Array<ItemStack?> = inventory.getContents()
        for (i in stacks.indices) {
            val cItem: ItemStack? = stacks[i]
            if (cItem != null && cItem.getAmount() < maxAmount && cItem.isSimilar(item)) return i
        }
        return -1
    }

    /**
     * 创建大小为 [PLAYER_INV_SIZE] 的新物品栏
     *
     * @param playerInventory
     * @return
     */
    private fun makeTruncatedInv(playerInventory: PlayerInventory): Inventory {
        val fake: Inventory = Bukkit.createInventory(null, PLAYER_INV_SIZE)
        fake.setContents(Arrays.copyOf(playerInventory.getContents(), fake.getSize()))
        return fake
    }

    /**
     * 若该物品栏是合并的玩家物品栏则返回 true
     *
     * @param inventory
     * @return
     */
    private fun isCombinedInv(inventory: Inventory): Boolean {
        return inventory is PlayerInventory && inventory.getContents().size > PLAYER_INV_SIZE
    }
}
