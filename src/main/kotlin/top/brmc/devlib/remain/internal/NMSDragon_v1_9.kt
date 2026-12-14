package top.brmc.devlib.remain.internal

import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.boss.BarColor
import org.bukkit.boss.BarStyle
import org.bukkit.boss.BossBar
import org.bukkit.entity.Player

/**
 * 表示 Minecraft 1.9 及更新版本的原生 Boss 栏 API
 */
internal class NMSDragon_v1_9(name: String, loc: Location) : NMSDragon(name, loc) {
    private val bar: BossBar

    init {
        this.bar = Bukkit.createBossBar(name, BarColor.PINK, BarStyle.SOLID)
    }

    fun removePlayer(player: Player) {
        this.getBar().removePlayer(player)
    }

    fun addPlayer(player: Player) {
        this.getBar().addPlayer(player)
    }

    fun setProgress(progress: Double) {
        this.getBar().setProgress(progress)
    }

    private fun getBar(): BossBar {
        if (this.barColor != null) this.bar.setColor(BarColor.valueOf(this.barColor.toString()))

        if (this.barStyle != null) this.bar.setStyle(BarStyle.valueOf(this.barStyle.toString()))

        return this.bar
    }

    override fun getSpawnPacket(): Any? {
        return null
    }

    override fun getDestroyPacket(): Any? {
        return null
    }

    override fun getMetaPacket(watcher: Any?): Any? {
        return null
    }

    override fun getTeleportPacket(loc: Location): Any? {
        return null
    }

    override fun getWatcher(): Any? {
        return null
    }

    override fun getNMSEntity(): Any? {
        return null
    }
}
