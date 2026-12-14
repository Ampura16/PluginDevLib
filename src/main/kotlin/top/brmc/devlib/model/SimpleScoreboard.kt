package top.brmc.devlib.model

import java.util.ArrayList
import java.util.Arrays
import java.util.UUID
import java.util.regex.Pattern
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitTask
import org.bukkit.scoreboard.DisplaySlot
import org.bukkit.scoreboard.Objective
import org.bukkit.scoreboard.Scoreboard
import org.bukkit.scoreboard.Team
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.plugin.SimplePlugin

/**
 * 一种为玩家渲染自定义计分板的简单方式，几乎不会闪烁。
 * 使用 &c 占 2 个字符。由于文本会被拆分两次，带颜色的文本长度 = (total - (2 * 2)) = (total - 4)
 * 最大行长度：
 * - 1.8：带颜色 66，不带颜色 70
 * - 1.13：带颜色 98，不带颜色 104
 * - 1.18：带颜色 32889，不带颜色 32895
 * 最大标题长度：
 * - 1.8：带颜色 30，不带颜色 32
 * - 1.13：带颜色 126，不带颜色 128
 *
 * @author kangarko and Tijn ([Tvhee-Dev](https://github.com/Tvhee-Dev))
 */
class SimpleScoreboard {
    /**
     * 存储的计分板行
     */
    private val rows: MutableList<String> = ArrayList()

    /**
     * 存储的正在查看此计分板的玩家
     */
    private val viewers: MutableList<UUID> = ArrayList()

    /**
     * “键: 值”对的配色主题，例如
     *
     * Players: 12
     * Mode: playing
     */
    private val theme: Array<String?> = arrayOfNulls<String>(2)

    /**
     * 此计分板的标题
     */
    private var title: String? = null

    /**
     * 更新间隔（tick）
     */
    private var updateDelayTicks: Int = 20

    /**
     * 正在运行的更新任务
     */
    private var updateTask: BukkitTask? = null

    /**
     * 创建一个每秒更新一次的新计分板
     */
    constructor() {
        registeredBoards.add(this)
    }

    constructor(title: String) : this(title, 20)

    /**
     * 创建一个可自定义 updateDelayTicks 的新计分板
     * @param title
     * @param updateDelayTicks
     */
    constructor(title: String, updateDelayTicks: Int) {
        // Scoreboards were introduced in 1.5, objectives were added in 1.7.2
        Valid.checkBoolean(
            MinecraftVersion.atLeast(MinecraftVersion.V.v1_7),
            "Scoreboards (with objectives) are not supported below Minecraft version 1.7!"
        )
        this.setTitle(title)
        this.setUpdateDelayTicks(updateDelayTicks)
        registeredBoards.add(this)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Public entries
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 为给定玩家替换消息中的变量
     *
     * @param player
     * @param message
     * @return
     */
    protected fun replaceVariables(player: Player, message: String): String {
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        if (message == null) {
            throw NullPointerException("message is marked non-null but is null")
        }
        return message
    }

    /**
     * 此计分板每次 tick 时调用
     */
    protected fun onUpdate() {
    }

    fun getTitle(): String? {
        return this.title
    }

    /**
     * @param title 要设置的标题
     */
    fun setTitle(title: String) {
        val maxTitleLength: Int = if (MinecraftVersion.atLeast(MinecraftVersion.V.v1_13)) 128 else 32
        var newTitle: String = if (title.length > maxTitleLength) title.substring(0, maxTitleLength) else title
        newTitle =
            if (newTitle.endsWith(COLOR_CHAR)) newTitle.substring(
                0,
                newTitle.length - 1
            ) else newTitle
        this.title = newTitle
    }

    /**
     * 返回可修改的行列表
     *
     * @return
     */
    fun getRows(): MutableList<String> {
        return this.rows
    }

    /**
     * 若计分板正在运行和渲染则返回 true
     *
     * @return
     */
    fun isRunning(): Boolean {
        return this.updateTask != null
    }

    /**
     * @param updateDelayTicks 要设置的 updateDelayTicks
     */
    fun setUpdateDelayTicks(updateDelayTicks: Int) {
        this.updateDelayTicks = updateDelayTicks
    }

    /**
     * 向玩家显示此计分板
     *
     * @param player
     */
    fun show(player: Player) {
        Valid.checkBoolean(
            !this.isViewing(player),
            "Player " + player.getName() + " is already viewing scoreboard: " + this
        )
        if (this.title == null) this.title = ""
        if (this.updateTask == null) this.start()
        val scoreboard: Scoreboard = Bukkit.getScoreboardManager().getNewScoreboard()
        this.viewers.add(player.getUniqueId())
        player.setScoreboard(scoreboard)
    }

    /**
     * 对玩家隐藏此计分板
     *
     * @param player
     */
    fun hide(player: Player) {
        Valid.checkBoolean(
            this.isViewing(player),
            "Player " + player.getName() + " is not viewing scoreboard: " + this.getTitle()
        )
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard())
        this.viewers.remove(player.getUniqueId())
        if (this.viewers.isEmpty()) this.cancelUpdateTask()
    }

    /**
     * 若给定玩家正在查看此计分板则返回 true
     *
     * @param player
     * @return
     */
    fun isViewing(player: Player): Boolean {
        return this.viewers.contains(player.getUniqueId())
    }

    /**
     * 为包含 : 的行设置配色主题，例如
     *
     * Players: 12
     * Mode: playing
     *
     * 直接填写颜色代码即可使用
     *
     * @param primary
     * @param secondary
     */
    fun setTheme(primary: ChatColor, secondary: ChatColor) {
        if (primary == null) {
            throw NullPointerException("primary is marked non-null but is null")
        }
        if (secondary != null) {
            this.theme[0] = "&" + primary.getChar()
            this.theme[1] = "&" + secondary.getChar()
        } else this.theme[0] = "&" + primary.getChar()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Add new rows
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 向计分板添加行
     *
     * @param entries
     */
    fun addRows(vararg entries: Any) {
        this.addRows(Arrays.asList(entries))
    }

    /**
     * 向计分板添加行
     *
     * @param entries
     */
    fun addRows(entries: MutableList<Any>) {
        Valid.checkBoolean(
            (this.rows.size + entries.size) <= 15,
            "You are trying to add too many rows (the limit is 15)"
        )
        val lines: MutableList<String> = ArrayList()
        for (`object` in entries) lines.add(
            if (`object` == null) "" else Common.colorize(
                SerializeUtil.serialize(
                    SerializeUtil.Mode.YAML,
                    `object`
                ).toString()
            )
        )
        this.rows.addAll(lines)
    }

    /**
     * 修改给定索引处的行（若存在）
     *
     * @param index
     * @param value
     */
    fun setRow(index: Int, value: String) {
        Valid.checkBoolean(
            index < this.rows.size,
            "The row for index " + index + " is currently not existing. Please use addRows()!"
        )
        this.rows.set(index, if (value == null) "" else value)
    }

    /**
     * 移除所有行
     */
    fun clearRows() {
        this.rows.clear()
    }

    /**
     * 移除给定索引处的行
     *
     * @param index
     */
    fun removeRow(index: Int) {
        this.rows.removeAt(index)
    }

    /**
     * 移除包含给定文本的行
     *
     * @param thatContains
     */
    fun removeRow(thatContains: String) {
        this.rows.removeIf({ row -> row.contains(thatContains) })
    }

    // ------------------------------------------------------------------------------------------------------------
    // Start / stop
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 开始显示此计分板
     */
    private fun start() {
        Valid.checkBoolean(this.updateTask == null, "Scoreboard " + this + " already running")
        this.updateTask = Bukkit.getScheduler().runTaskTimer(SimplePlugin.getInstance(), Runnable {
            try {
                this.onUpdate()
                for (viewerId in ArrayList(this.viewers)) {
                    val viewer: Player? = Bukkit.getPlayer(viewerId)
                    if (viewer == null || !viewer.isOnline()) {
                        this.viewers.remove(viewerId)
                        continue
                    }
                    this.reloadEntries(viewer)
                }
            } catch (t: Throwable) {
                Common.error(
                    t,
                    "Error displaying " + this,
                    "Entries: " + this.rows,
                    "Title: " + this.title,
                    "%error",
                    "Stopping rendering for safety."
                )
                this.stop()
            }
        }, 0L, this.updateDelayTicks.toLong())
    }

    /**
     * 停止此计分板并将其从所有查看者处移除
     */
    fun stop() {
        this.viewers.forEach({ viewerId ->
            val viewer: Player? = Bukkit.getPlayer(viewerId)
            if (viewer != null && viewer.isOnline()) viewer.setScoreboard(
                Bukkit.getScoreboardManager().getMainScoreboard()
            )
        })
        this.viewers.clear()
        if (this.updateTask != null) this.cancelUpdateTask()
    }

    override fun toString(): String {
        return "Scoreboard{title=" + this.getTitle() + "}"
    }

    // ------------------------------------------------------------------------------------------------------------
    // Private
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 如适用，为该行添加主题颜色
     *
     * @param row
     * @return
     */
    private fun replaceTheme(row: String): String {
        if (row.contains(":")) if (this.theme.size == 1) return this.theme[0] + row
        else if (this.theme[0] != null) {
            val split: Array<String> = row.split("\\:").toTypedArray()
            if (split.size > 1) return (this.theme[0] + split[0]).toString() + ":" + this.theme[1] + split[1]
        }
        return row
    }

    /**
     * 取消更新任务
     */
    private fun cancelUpdateTask() {
        Valid.checkNotNull(this.updateTask, "Scoreboard " + this + " not running")
        this.updateTask!!.cancel()
        this.updateTask = null
    }

    // ------------------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 为给定玩家重新加载条目
     *
     * @param player
     */
    @Throws(IllegalArgumentException::class)
    private fun reloadEntries(player: Player) {
        val colorizedTitle: String = Common.colorize(this.title ?: "")
        val scoreboard: Scoreboard = player.getScoreboard()
        val rowsDone: MutableList<String> = ArrayList()
        var mainboard: Objective? = scoreboard.getObjective("mainboard")
        if (mainboard == null) {
            mainboard = scoreboard.registerNewObjective("mainboard", "dummy")
            mainboard.setDisplayName(colorizedTitle)
            mainboard.setDisplaySlot(DisplaySlot.SIDEBAR)
        }
        if (!mainboard.getDisplayName().equals(colorizedTitle)) mainboard.setDisplayName(colorizedTitle)
        for (lineNumber in 0..14) {
            val scoreboardLineNumber: Int = this.rows.size - lineNumber
            var line: Team? = scoreboard.getTeam("line" + scoreboardLineNumber)
            if (lineNumber < this.rows.size) {
                if (line == null) line = scoreboard.registerNewTeam("line" + scoreboardLineNumber)
                val scoreboardLineRaw: String = this.rows.get(lineNumber).replace("{player}", player.getName())
                val mc1_13: Boolean = MinecraftVersion.atLeast(MinecraftVersion.V.v1_13)
                val mc1_18: Boolean = MinecraftVersion.atLeast(MinecraftVersion.V.v1_18)
                val finishedRow: String =
                    Common.colorize(replaceTheme(this.replaceVariables(player, scoreboardLineRaw)))
                val rowUsed: Boolean = rowsDone.contains(finishedRow)
                val splitPoints: IntArray =
                    intArrayOf(if (mc1_13) 64 else 16, if (mc1_18) 32767 else 40, if (mc1_13) 64 else 16)
                if (rowUsed) splitPoints[1] = splitPoints[1] - 2
                val copy: MutableList<String> = copyColors(finishedRow, *splitPoints)
                val prefix: String = if (copy.isEmpty()) "" else copy.get(0)
                var entry: String =
                    if (copy.size < 2) (COLOR_CHAR + COLORS[lineNumber] + COLOR_CHAR).toString() + "r" else copy.get(
                        1
                    ) + (if (rowUsed) COLOR_CHAR + COLORS[lineNumber] else "")
                if (MinecraftVersion.olderThan(V.v1_13) && entry.length > 16) entry = entry.substring(0, 16)
                val suffix: String = if (copy.size < 3) "" else copy.get(2)
                var oldEntry: String? = null
                if (!line.getPrefix().equals(prefix)) line.setPrefix(prefix)
                if (line.getEntries().size > 1) {
                    for (teamEntry in line.getEntries()) {
                        line.removeEntry(teamEntry)
                        scoreboard.resetScores(teamEntry)
                    }
                }
                if (!line.getEntries().contains(entry)) {
                    if (!line.getEntries().isEmpty()) {
                        oldEntry = ArrayList(line.getEntries()).get(0)
                        line.removeEntry(oldEntry)
                    }
                    line.addEntry(entry)
                }
                if (!line.getSuffix().equals(suffix)) line.setSuffix(suffix)
                if (oldEntry != null) scoreboard.resetScores(oldEntry)
                mainboard.getScore(entry).setScore(scoreboardLineNumber)
                rowsDone.add(finishedRow)
            } else if (line != null) {
                for (oldEntry in line.getEntries()) scoreboard.resetScores(oldEntry)
                line.unregister()
            }
        }
    }

    /**
     * @param text        包含颜色代码的文本
     * @param splitPoints 拆分文本的位置
     * @return 此方法会在给定的 splitPoints 处拆分文本，并把颜色延续过去
     */
    private fun copyColors(text: String, vararg splitPoints: Int): MutableList<String> {
        //Removes useless colors in front of only spaces (e.g. [§a     §aText] becomes [     §aText])
        var text: String = text
        val spaceMatcher: Pattern =
            Pattern.compile("^( )+(" + COLOR_CHAR + ")")
        val splitText: MutableList<String> = ArrayList()
        for (splitPoint in splitPoints) {
            val lastEntry: String = if (splitText.isEmpty()) "" else splitText.get(splitText.size - 1)
            val lastColor: String = ChatColor.getLastColors(lastEntry)
            val addColor: Boolean =
                !text.startsWith(COLOR_CHAR) && !lastColor.isEmpty() && !spaceMatcher.matcher(
                    text
                ).find()
            val realSplitPoint: Int = Math.min(splitPoint - (if (addColor) 2 else 0), text.length)
            var line: String = (if (addColor) lastColor else "") + text.substring(0, realSplitPoint)
            text = text.substring(realSplitPoint)
            if (line.endsWith(COLOR_CHAR)) {
                line = line.substring(0, line.length - 1)
                text = COLOR_CHAR + text
            }
            splitText.add(line)
            if (text.isEmpty()) break
        }
        return splitText
    }

    /**
     * 更新间隔（tick）
     */
    fun getUpdateDelayTicks(): Int {
        return this.updateDelayTicks
    }

    companion object {
        // ------------------------------------------------------------------------------------------------------------
        // Fields
        // ------------------------------------------------------------------------------------------------------------
        private val COLOR_CHAR: String = "§"

        /**
         * 用于特定队伍条目的唯一聊天颜色标识符
         */
        private val COLORS: Array<String> =
            arrayOf<String>("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "a", "b", "c", "d", "e", "f")

        /**
         * 所有活动计分板的列表（在创建新实例时加入）
         */
        private val registeredBoards: MutableList<SimpleScoreboard> = ArrayList()
        // ------------------------------------------------------------------------------------------------------------
        // Static
        // ------------------------------------------------------------------------------------------------------------
        /**
         * 清除已注册的计分板，通常在重载时调用
         */
        @JvmStatic
        fun clearBoards() {
            registeredBoards.clear()
        }

        /**
         * 移除玩家的所有计分板
         *
         * @param player
         */
        @JvmStatic
        fun clearBoardsFor(player: Player) {
            for (scoreboard in registeredBoards) if (scoreboard.isViewing(
                    player
                )
            ) scoreboard.hide(player)
        }

        /**
         * 所有活动计分板的列表（在创建新实例时加入）
         */
        @JvmStatic
        fun getRegisteredBoards(): MutableList<SimpleScoreboard> {
            return registeredBoards
        }
    }
}
