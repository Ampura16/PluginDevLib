package top.brmc.devlib

import org.bukkit.ChatColor
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import top.brmc.devlib.remain.Remain
import org.bukkit.event.entity.EntityDamageByEntityEvent

/**
 * 用于在生物头顶显示血条的工具类。
 */
object HealthBarUtil {
    /**
     * 默认的前缀和后缀
     */
    private var prefix: String = "&8["
    private var suffix: String = "&8]"

    /**
     * 默认的血条颜色
     */
    private var remainingColor: ChatColor = ChatColor.DARK_RED
    private var totalColor: ChatColor = ChatColor.GRAY
    private var deadColor: ChatColor = ChatColor.BLACK

    /**
     * 将血条格式化并显示为 ActionBar。
     *
     * @param displayTo    显示目标玩家
     * @param displayAbout 作为测量基准的实体
     * @param damage       来自 [EntityDamageByEntityEvent] 事件的伤害，
     * 若设为 0 则不从生命值中扣除任何数值。
     */
    @JvmStatic
    fun display(displayTo: Player, displayAbout: LivingEntity, damage: Double) {
        display(displayTo, displayAbout, null, damage)
    }

    /**
     * 将血条格式化并显示为 ActionBar。
     *
     * @param displayTo
     * @param displayAbout
     * @param damagedEntityName
     * @param damage
     */
    @JvmStatic
    fun display(
        displayTo: Player,
        displayAbout: LivingEntity,
        damagedEntityName: String?,
        damage: Double
    ) {
        val maxHealth: Int = Remain.getMaxHealth(displayAbout)
        val health: Int = Remain.getHealth(displayAbout)
        val name: String = Common.getOrEmpty(damagedEntityName)
        val formatted: String =
            (if (name.isEmpty()) ItemUtil.bountifyCapitalized(displayAbout.getType()) else name).toString() + " - " + getHealthMessage(
                health,
                maxHealth,
                damage.toInt()
            )
        Remain.sendActionBar(displayTo, formatted)
    }

    /* Creates a new health component */
    private fun getHealthMessage(health: Int, maxHealth: Int, damage: Int): String {
        val remainingHealth: Int = health - damage
        return if (remainingHealth > 0) formatHealth(
            remainingHealth,
            maxHealth
        ) else formatDeath(maxHealth)
    }

    /* Fills up the graphics of health indicator */
    private fun formatHealth(remainingHealth: Int, maxHealth: Int): String {
        if (maxHealth > 30) return formatMuchHealth(remainingHealth, maxHealth)
        // Fill the remaining health
        var left: String = ""
        run {
            for (i in 0..<remainingHealth) left += "|"
        }
        // Fill max health - remaining
        var max: String = ""
        run {
            for (i in 0..<maxHealth - left.length) max += "|"
        }
        return prefix + remainingColor + left + totalColor + max + suffix
    }

    /* Fills up the graphics if the health is too high */
    private fun formatMuchHealth(remaining: Int, max: Int): String {
        return (prefix + remainingColor + remaining).toString() + " &8/ " + totalColor + max + suffix
    }

    /* Fills up the graphic if the health is 0 */
    private fun formatDeath(maxHealth: Int): String {
        var max: String = ""
        if (maxHealth > 30) max = "-0-"
        else for (i in 0..<maxHealth) max += "|"
        return prefix + deadColor + max + suffix
    }

    /**
     * 默认的前缀和后缀
     */
    @JvmStatic
    fun setPrefix(prefix: String) {
        HealthBarUtil.prefix = prefix
    }

    @JvmStatic
    fun setSuffix(suffix: String) {
        HealthBarUtil.suffix = suffix
    }

    /**
     * 默认的血条颜色
     */
    @JvmStatic
    fun setRemainingColor(remainingColor: ChatColor) {
        HealthBarUtil.remainingColor = remainingColor
    }

    @JvmStatic
    fun setTotalColor(totalColor: ChatColor) {
        HealthBarUtil.totalColor = totalColor
    }

    @JvmStatic
    fun setDeadColor(deadColor: ChatColor) {
        HealthBarUtil.deadColor = deadColor
    }
}
