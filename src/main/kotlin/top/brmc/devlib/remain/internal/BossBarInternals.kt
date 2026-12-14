package top.brmc.devlib.remain.internal

import java.util.HashMap
import java.util.UUID
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.block.BlockFace
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerKickEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.event.player.PlayerTeleportEvent
import org.bukkit.event.server.PluginDisableEvent
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid
import top.brmc.devlib.model.SimpleTask
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompBarColor
import top.brmc.devlib.remain.CompBarStyle
import top.brmc.devlib.remain.Remain

/**
 * 处理 Boss 栏跨服务端兼容性的类基于
 * SoThatsIt 的代码。
 *
 * http://forums.bukkit.org/threads/tutorial-utilizing-the-boss-health-bar.158018/page-2#post-1760928
 */
class BossBarInternals private constructor() : Listener {
    /**
     * 虚拟末影龙类
     */
    private val entityClass: Class<*>?

    /**
     * 当前正在查看 Boss 栏的玩家
     */
    private val players: HashMap<UUID, NMSDragon> = HashMap()

    /**
     * 当前正在运行的计时器（用于临时 Boss 栏）
     */
    private val timers: HashMap<UUID, SimpleTask> = HashMap()

    // Singleton
    init {
        if (MinecraftVersion.olderThan(V.v1_6)) this.entityClass = null
        else if (Remain.isProtocol18Hack()) this.entityClass = NMSDragon_v1_8Hack::class.java
        else if (MinecraftVersion.equals(V.v1_6)) this.entityClass = NMSDragon_v1_6::class.java
        else if (MinecraftVersion.equals(V.v1_7)) this.entityClass = NMSDragon_v1_7::class.java
        else if (MinecraftVersion.equals(V.v1_8)) this.entityClass = NMSDragon_v1_8::class.java
        else this.entityClass = NMSDragon_v1_9::class.java
        if (MinecraftVersion.atLeast(V.v1_6)) {
            Valid.checkNotNull(
                this.entityClass,
                "Failed to load Boss bar on Minecraft " + MinecraftVersion.getFullVersion() + "!"
            )
            Common.registerEvents(this)
            if (Remain.isProtocol18Hack()) Common.runTimer(5, {
                for (uuid in this.players.keys) {
                    val player: Player? = Remain.getPlayerByUUID(uuid)
                    if (player != null) {
                        Remain.sendPacket(
                            player,
                            this.players.getValue(uuid).getTeleportPacket(this.getDragonLocation(player.getLocation()))
                                ?: throw NullPointerException("teleport packet is null")
                        )
                    }
                }
            })
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPluginDisable(event: PluginDisableEvent) {
        if (event.getPlugin().equals(SimplePlugin.getInstance())) this.stop()
    }

    // Removes bars from all players
    private fun stop() {
        for (player in Remain.getOnlinePlayers()) this.removeBar(player)
        this.players.clear()
        for (task in this.timers.values) task.cancel()
        this.timers.clear()
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlayerQuit(event: PlayerQuitEvent) {
        this.removeBar(event.getPlayer())
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlayerKick(event: PlayerKickEvent) {
        this.removeBar(event.getPlayer())
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlayerTeleport(event: PlayerTeleportEvent) {
        this.handleTeleport(event.getPlayer(), event.getTo().clone())
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlayerTeleport(event: PlayerRespawnEvent) {
        this.handleTeleport(event.getPlayer(), event.getRespawnLocation().clone())
    }

    // Fixes bar disappearing on teleport
    private fun handleTeleport(player: Player, loc: Location) {
        if (!this.hasBar(player)) return
        val oldDragon: NMSDragon = this.getDragon(player, "")
        if (oldDragon is NMSDragon_v1_9 || oldDragon == null) return
        Common.runLater(2, {
            if (!this.hasBar(player)) return@runLater
            val health: Float = oldDragon.getHealth()
            val message: String = oldDragon.getName()
            Remain.sendPacket(
                player,
                this.getDragon(player, "").getDestroyPacket()
                    ?: throw NullPointerException("destroy packet is null")
            )
            this.players.remove(player.getUniqueId())
            val dragon: NMSDragon = this.addDragon(player, loc, message)
            dragon.setHealthF(health)
            this.sendDragon(dragon, player)
        })
    }

    /**
     * 为给定玩家设置一条消息。
     * </br>
     * 它会一直保留，直到玩家下线或被其他插件
     * 覆盖。
     * </br>
     * 此方法会按给定百分比显示血条，并
     * 取消所有正在运行的计时器。
     *
     * @param player  应看到该消息的玩家。
     * @param message 向玩家显示的消息。
     * </br>
     * 由于 Minecraft 的限制，此消息不能超过
     * 64 个字符。
     * </br>
     * 超出部分会被自动截断。
     * @param percent 血条填充的百分比。
     * </br>
     * 该值必须介于 0F（含）到 100F
     * （含）之间。
     * @param color
     * @param style
     * @throws IllegalArgumentException 如果百分比不在有效
     * 范围内。
     */
    fun setMessage(player: Player, message: String, percent: Float, color: CompBarColor?, style: CompBarStyle?) {
        var message: String = message
        Valid.checkBoolean(
            0.0f <= percent && percent <= 100.0f,
            "Percent must be between 0F and 100F, but was: " + percent
        )
        if (this.entityClass == null) return
        if (this.hasBar(player)) this.removeBar(player)
        message = Common.colorize(message)
        val dragon: NMSDragon = this.getDragon(player, message)
        dragon.setName(cleanMessage(message))
        dragon.setHealthF(percent / 100.0f * dragon.getMaxHealth())
        if (color != null) dragon.barColor = color
        if (style != null) dragon.barStyle = style
        this.cancelTimer(player)
        this.sendDragon(dragon, player)
    }

    /**
     * 为给定玩家设置一条消息。
     * </br>
     * 它会一直保留，直到玩家下线或被其他插件
     * 覆盖。
     * </br>
     * 此方法会把血条用作递减计时器，之前
     * 启动的所有计时器都会被取消。
     * </br>
     * 计时器从满血条开始。
     * </br>
     * 血条归零时会被自动移除。
     *
     * @param player  应看到该计时器/消息的玩家。
     * @param message 向玩家显示的消息。
     * </br>
     * 由于 Minecraft 的限制，此消息不能超过
     * 64 个字符。
     * </br>
     * 超出部分会被自动截断。
     * @param seconds 计时器显示的秒数。
     * </br>
     * 支持大于等于 1 的值。
     * @param color
     * @param style
     * @throws IllegalArgumentException 如果秒数小于等于零。
     */
    fun setMessage(player: Player, message: String, seconds: Int, color: CompBarColor?, style: CompBarStyle?) {
        var message: String = message
        Valid.checkBoolean(seconds > 0, "Seconds must be > 1 ")
        if (this.entityClass == null) return
        if (this.hasBar(player)) this.removeBar(player)
        message = Common.colorize(message)
        val dragon: NMSDragon = this.getDragon(player, message)
        dragon.setName(cleanMessage(message))
        dragon.setHealthF(dragon.getMaxHealth())
        if (color != null) dragon.barColor = color
        if (style != null) dragon.barStyle = style
        val dragonHealthMinus: Float = dragon.getMaxHealth() / seconds
        this.cancelTimer(player)
        val timer: SimpleTask = Common.runTimer(20, 20, {
            val drag: NMSDragon = this.getDragon(player, "")
            drag.setHealthF(drag.getHealth() - dragonHealthMinus)
            if (drag.getHealth() <= 1) {
                this.removeBar(player)
                this.cancelTimer(player)
            } else this.sendDragon(drag, player)
        }) ?: throw NullPointerException("Failed to create boss bar timer")
        this.timers.put(player.getUniqueId(), timer)
        this.sendDragon(dragon, player)
    }

    /**
     * 从给定玩家处移除 Boss 栏
     *
     * @param player
     */
    fun removeBar(player: Player) {
        if (this.entityClass == null) return
        if (!this.hasBar(player)) return
        val dragon: NMSDragon = this.getDragon(player, "")
        if (dragon is NMSDragon_v1_9) (dragon as NMSDragon_v1_9).removePlayer(player)
        else Remain.sendPacket(
            player,
            this.getDragon(player, "").getDestroyPacket()
                ?: throw NullPointerException("destroy packet is null")
        )
        this.players.remove(player.getUniqueId())
        this.cancelTimer(player)
    }

    private fun hasBar(player: Player): Boolean {
        return this.players.containsKey(player.getUniqueId())
    }

    private fun cancelTimer(player: Player) {
        val task: SimpleTask? = this.timers.remove(player.getUniqueId())
        if (task != null) task.cancel()
    }

    private fun sendDragon(dragon: NMSDragon, player: Player) {
        if (dragon is NMSDragon_v1_9) {
            val bar: NMSDragon_v1_9 = dragon as NMSDragon_v1_9
            bar.addPlayer(player)
            bar.setProgress((dragon.getHealth() / dragon.getMaxHealth()).toDouble())
        } else {
            Remain.sendPacket(
                player,
                dragon.getMetaPacket(dragon.getWatcher())
                    ?: throw NullPointerException("meta packet is null")
            )
            Remain.sendPacket(
                player,
                dragon.getTeleportPacket(this.getDragonLocation(player.getLocation()))
                    ?: throw NullPointerException("teleport packet is null")
            )
        }
    }

    private fun getDragon(player: Player, message: String): NMSDragon {
        if (this.hasBar(player)) return this.players.getValue(player.getUniqueId())
        return this.addDragon(player, cleanMessage(message))
    }

    private fun addDragon(player: Player, message: String): NMSDragon {
        return this.addDragon(player, player.getLocation(), message)
    }

    private fun addDragon(player: Player, loc: Location, message: String): NMSDragon {
        val dragon: NMSDragon = this.newDragon(message, this.getDragonLocation(loc))
        if (dragon is NMSDragon_v1_9) (dragon as NMSDragon_v1_9).addPlayer(player)
        else Remain.sendPacket(
            player,
            dragon.getSpawnPacket() ?: throw NullPointerException("spawn packet is null")
        )
        this.players.put(player.getUniqueId(), dragon)
        return dragon
    }

    private fun getDragonLocation(loc: Location): Location {
        var loc: Location = loc
        val pitch: Float = loc.getPitch()
        if (pitch >= 55) loc.add(0.0, -3.0, 0.0)
        else if (pitch <= -55) loc.add(0.0, 3.0, 0.0)
        else {
            val direction: BlockFace = getDirection(loc)
                ?: throw NullPointerException("direction is null")
            loc = loc.getBlock().getRelative(
                direction,
                Bukkit.getViewDistance() * 8
            ).getLocation()
        }
        loc.subtract(0.0, 10.0, 0.0)
        return loc
    }

    private fun newDragon(message: String, loc: Location): NMSDragon {
        var fakeDragon: NMSDragon? = null
        try {
            val entityClass: Class<*> = this.entityClass ?: throw NullPointerException("entityClass is null")
            fakeDragon = entityClass.getConstructor(String::class.java, Location::class.java)
                .newInstance(message, loc) as NMSDragon
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }
        return fakeDragon ?: throw NullPointerException("Failed to create fake dragon")
    }

    companion object {
        /**
         * 单例实例
         */
        private val instance: BossBarInternals =
            BossBarInternals()

        private fun cleanMessage(message: String): String {
            var message: String = message
            if (message.length > 64) message = message.substring(0, 63)
            return message
        }

        private fun getDirection(loc: Location): BlockFace? {
            val dir: Float = Math.round(loc.getYaw() / 90).toFloat()
            if (dir == -4f || dir == 0f || dir == 4f) return BlockFace.SOUTH
            if (dir == -1f || dir == 3f) return BlockFace.EAST
            if (dir == -2f || dir == 2f) return BlockFace.NORTH
            if (dir == -3f || dir == 1f) return BlockFace.WEST
            return null
        }

        /**
         * 单例实例
         */
        @JvmStatic
        fun getInstance(): BossBarInternals {
            return instance
        }
    }
}
