package top.brmc.devlib.menu.tool

import java.util.HashMap
import java.util.UUID
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.EnderPearl
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.ProjectileHitEvent
import org.bukkit.event.entity.ProjectileLaunchEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerItemHeldEvent
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid
import top.brmc.devlib.event.RocketExplosionEvent
import top.brmc.devlib.model.SimpleRunnable
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 负责触发工具相关事件的事件监听器类
 */
class ToolsListener : Listener {
    /**
     * 存放已发射的火箭
     */
    private val shotRockets: MutableMap<UUID, ShotRocket> = HashMap()


    /**
     * 表示一枚已发射的火箭及其发射者
     */
    private inner class ShotRocket(shooter: Player, rocket: Rocket) {
        private val shooter: Player
        private val rocket: Rocket

        init {
            this.shooter = shooter
            this.rocket = rocket
        }

        fun getShooter(): Player {
            return this.shooter
        }

        fun getRocket(): Rocket {
            return this.rocket
        }

        public override fun equals(o: Any?): Boolean {
            if (o === this) return true
            if (o !is ShotRocket) return false
            val other: ShotRocket =
                o as ShotRocket
            val `this$shooter`: Any = this.getShooter()
            val `other$shooter`: Any = other.getShooter()
            if (if (`this$shooter` == null) `other$shooter` != null else !`this$shooter`.equals(`other$shooter`)) return false
            val `this$rocket`: Any = this.getRocket()
            val `other$rocket`: Any = other.getRocket()
            if (if (`this$rocket` == null) `other$rocket` != null else !`this$rocket`.equals(`other$rocket`)) return false
            return true
        }

        public override fun hashCode(): Int {
            val PRIME: Int = 59
            var result: Int = 1
            val `$shooter`: Any = this.getShooter()
            result = result * PRIME + (if (`$shooter` == null) 43 else `$shooter`.hashCode())
            val `$rocket`: Any = this.getRocket()
            result = result * PRIME + (if (`$rocket` == null) 43 else `$rocket`.hashCode())
            return result
        }

        public override fun toString(): String {
            return "ToolsListener.ShotRocket(shooter=" + this.getShooter() + ", rocket=" + this.getRocket() + ")"
        }
    }

    // -------------------------------------------------------------------------------------------
    // Main tool listener
    // -------------------------------------------------------------------------------------------
    /**
     * 处理工具点击和火箭发射
     *
     * @param event
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    fun onToolClick(event: PlayerInteractEvent) {
        if (!Remain.isInteractEventPrimaryHand(event)) return
        val player: Player = event.getPlayer()
        val tool: Tool? = Tool.getTool(player.getItemInHand())
        if (tool != null) try {
            if ((event.isCancelled() || !event.hasBlock()) && tool.ignoreCancelled()) return
            if (tool is Rocket) {
                val rocket: Rocket = tool as Rocket
                if (rocket.canLaunch(player, player.getEyeLocation())) player.launchProjectile(
                    rocket.getProjectile(),
                    player.getEyeLocation().getDirection().multiply(rocket.getFlightSpeed())
                )
                else event.setCancelled(true)
            } else tool.onBlockClick(event)
            if (tool.autoCancel()) event.setCancelled(true)
        } catch (t: Throwable) {
            event.setCancelled(true)
            Common.tell(player, SimpleLocalization.Tool.ERROR)
            Common.error(t, "Failed to handle " + event.getAction() + " using tool: " + tool.javaClass)
        }
    }

    /**
     * 处理方块放置
     *
     * @param event
     */
    @EventHandler(priority = EventPriority.HIGH)
    fun onToolPlaceBlock(event: BlockPlaceEvent) {
        val player: Player = event.getPlayer()
        val tool: Tool? = Tool.getTool(player.getItemInHand())
        if (tool != null) try {
            if (event.isCancelled() && tool.ignoreCancelled()) return
            tool.onBlockPlace(event)
            if (tool.autoCancel()) event.setCancelled(true)
        } catch (t: Throwable) {
            event.setCancelled(true)
            Common.tell(player, SimpleLocalization.Tool.ERROR)
            Common.error(t, "Failed to handle placing " + event.getBlock() + " using tool: " + tool.javaClass)
        }
    }

    /**
     * 处理工具在快捷栏中获得/失去焦点
     * @param event
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onHeltItem(event: PlayerItemHeldEvent) {
        val player: Player = event.getPlayer()
        val current: Tool? = Tool.getTool(player.getInventory().getItem(event.getNewSlot()))
        val previous: Tool? = Tool.getTool(player.getInventory().getItem(event.getPreviousSlot()))
        // Player has attained focus
        if (current != null) {
            if (previous != null) {
                // Not really
                if (previous.equals(current)) return
                previous.onHotbarDefocused(player)
            }
            current.onHotbarFocused(player)
        } else  // Player lost focus
            if (previous != null) previous.onHotbarDefocused(player)
    }

    // -------------------------------------------------------------------------------------------
    // Rockets
    // -------------------------------------------------------------------------------------------
    /**
     * 处理火箭发射
     *
     * @param event 事件
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    fun onRocketShoot(event: ProjectileLaunchEvent) {
        val shot: Projectile = event.getEntity()
        /* 1.6.4 Comp */
        val shooter: Any?
        try {
            shooter = shot.getShooter()
        } catch (ex: NoSuchMethodError) {
            if (MinecraftVersion.atLeast(V.v1_4)) ex.printStackTrace()
            return
        }
        if (shooter !is Player) return
        if (this.shotRockets.containsKey(shot.getUniqueId())) return
        val player: Player = shooter as Player
        val tool: Tool? = Tool.getTool(player.getItemInHand())
        if (tool is Rocket) try {
            val rocket: Rocket = tool as Rocket
            if (event.isCancelled() && tool.ignoreCancelled()) return
            if (!rocket.canLaunch(player, shot.getLocation())) {
                event.setCancelled(true)
                return
            }
            if (tool.autoCancel() || shot is EnderPearl) {
                val world: World = shot.getWorld()
                val loc: Location = shot.getLocation()
                Common.runLater({ shot.remove() })
                Common.runLater(1, {
                    Valid.checkNotNull(shot, "shot = null")
                    Valid.checkNotNull(world, "shot.world = null")
                    Valid.checkNotNull(loc, "shot.location = null")
                    val directedLoc: Location = player.getEyeLocation()
                        .add(player.getEyeLocation().getDirection().setY(0).normalize().multiply(1.05)).add(0.0, 0.2, 0.0)
                    val copy: Projectile
                    if (shot is EnderPearl) copy = world.spawnEntity(directedLoc, EntityType.ENDER_PEARL) as Projectile
                    else copy = world.spawn(directedLoc, shot.javaClass)
                    copy.setVelocity(shot.getVelocity())
                    this.shotRockets.put(
                        copy.getUniqueId(),
                        this.ShotRocket(player, rocket)
                    )
                    rocket.onLaunch(copy, player)
                    Common.runTimer(1, object : SimpleRunnable() {
                        private var elapsedTicks: Long = 0

                        override fun run() {
                            if (!copy.isValid() || copy.isOnGround() || this.elapsedTicks++ > 20 * 30 /*Remove after 30 seconds to reduce server strain*/) this.cancel()
                            else rocket.onFlyTick(copy, player)
                        }
                    })
                })
            } else {
                this.shotRockets.put(
                    shot.getUniqueId(),
                    this.ShotRocket(player, rocket)
                )
                rocket.onLaunch(shot, player)
            }
        } catch (t: Throwable) {
            event.setCancelled(true)
            Common.tell(player, SimpleLocalization.Tool.ERROR)
            Common.error(t, "Failed to shoot rocket " + tool.javaClass)
        }
    }

    /**
     * 处理火箭命中
     *
     * @param event
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onRocketHit(event: ProjectileHitEvent) {
        val projectile: Projectile = event.getEntity()
        val shot: ShotRocket? =
            this.shotRockets.remove(projectile.getUniqueId())
        if (shot != null) {
            val rocket: Rocket = shot.getRocket()
            val shooter: Player = shot.getShooter()
            try {
                if (rocket.canExplode(projectile, shooter)) {
                    val rocketEvent: RocketExplosionEvent =
                        RocketExplosionEvent(rocket, projectile, rocket.getExplosionPower(), rocket.isBreakBlocks())
                    if (Common.callEvent(rocketEvent)) {
                        val location: Location = projectile.getLocation()
                        shot.getRocket().onExplode(projectile, shot.getShooter())
                        projectile.getWorld().createExplosion(
                            location.getX(),
                            location.getY(),
                            location.getZ(),
                            rocketEvent.getPower(),
                            false,
                            rocketEvent.isBreakBlocks()
                        )
                    }
                } else projectile.remove()
            } catch (t: Throwable) {
                Common.tell(shooter, SimpleLocalization.Tool.ERROR)
                Common.error(t, "Failed to handle impact by rocket " + shot.getRocket().javaClass)
            }
        }
    }
}
