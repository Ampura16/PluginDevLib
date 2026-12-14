package top.brmc.devlib

import org.bukkit.ChatColor.COLOR_CHAR
import java.io.IOException
import java.lang.reflect.Array
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.net.HttpURLConnection
import java.net.URL
import java.util.ArrayList
import java.util.Arrays
import java.util.Collections
import java.util.HashMap
import java.util.HashSet
import java.util.LinkedHashMap
import java.util.LinkedList
import java.util.StringTokenizer
import java.util.function.Consumer
import java.util.regex.Matcher
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.ConsoleCommandSender
import org.bukkit.configuration.MemorySection
import org.bukkit.conversations.Conversable
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.Listener
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitRunnable
import org.bukkit.scheduler.BukkitTask
import org.bukkit.util.Vector
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.exception.RegexTimeoutException
import top.brmc.devlib.model.HookManager
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.model.SimpleRunnable
import top.brmc.devlib.model.SimpleTask
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompChatColor
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.ConfigSection
import top.brmc.devlib.settings.SimpleLocalization
import top.brmc.devlib.settings.SimpleSettings
import com.google.gson.Gson
import net.md_5.bungee.api.chat.TextComponent

/**
 * 我们的主工具类，包含大量各种便捷功能
 */
open class Common {
    companion object {
    // ------------------------------------------------------------------------------------------------------------
    // Constants
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 默认的 GSON 实例。
     */
    @JvmField
    val GSON: Gson = Gson()

    /**
     * 用于匹配 & 或 [CompChatColor.COLOR_CHAR] 颜色的正则
     */
    private val COLOR_AND_DECORATION_REGEX: Pattern = Pattern.compile("(&|" + COLOR_CHAR + ")[0-9a-fk-orA-FK-OR]")

    /**
     * 用于匹配 MC 1.16+ 的 #HEX 代码颜色的正则
     *
     * 匹配 {#CCCCCC}、&#CCCCCC 或 #CCCCCC
     */
    @JvmField
    val HEX_COLOR_REGEX: Pattern = Pattern.compile("(?<!\\\\)(\\{|&|)#((?:[0-9a-fA-F]{3}){2})(\\}|)")

    /**
     * 用于匹配 MC 1.16+ 的 #HEX 代码颜色的正则
     */
    private val RGB_X_COLOR_REGEX: Pattern = Pattern.compile("(" + COLOR_CHAR + "x)(" + COLOR_CHAR + "[0-9a-fA-F]){6}")

    /**
     * 高性能颜色正则匹配器，用于 [stripColors]
     */
    private val ALL_IN_ONE: Pattern =
        Pattern.compile("((&|" + COLOR_CHAR + ")[0-9a-fk-or])|(" + COLOR_CHAR + "x(" + COLOR_CHAR + "[0-9a-fA-F]){6})|((?<!\\\\)(\\{|&|)#((?:[0-9a-fA-F]{3}){2})(\\}|))")

    /**
     * 用于向玩家发送不重复的消息，例如当他们试图在限制区域破坏方块时，
     * 我们不会用 "You cannot break this block here" 刷屏 120 次，
     * 而是每 X 秒只发送一次。该缓存记录上次发送时间，
     * 以便知道下次发送前要等多久。
     */
    private val TIMED_TELL_CACHE: MutableMap<String, Long> = HashMap()

    /**
     * 见 [TIMED_TELL_CACHE]，但这是向控制台发送消息用的
     */
    private val TIMED_LOG_CACHE: MutableMap<String, Long> = HashMap()
    // ------------------------------------------------------------------------------------------------------------
    // Tell prefix
    // ------------------------------------------------------------------------------------------------------------
    /**
     * tell() 方法使用的消息前缀，默认为空
     */
    private var tellPrefix: String = ""

    /**
     * log() 方法使用的日志前缀，默认为 [PluginName]
     */
    private var logPrefix: String = "[" + SimplePlugin.getNamed() + "]"

    /**
     * 设置 tell() 方法向玩家发送消息时使用的前缀
     *
     * & 颜色代码会自动转换。
     *
     * @param prefix
     */
    @JvmStatic
    fun setTellPrefix(prefix: String) {
        tellPrefix = if (prefix == null) "" else colorize(prefix)
    }

    /**
     * 设置 log() 方法向控制台发送消息时使用的前缀
     *
     * & 颜色代码会自动转换。
     *
     * @param prefix
     */
    @JvmStatic
    fun setLogPrefix(prefix: String) {
        logPrefix = if (prefix == null) "" else colorize(prefix)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Broadcasting
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 广播消息，将其中的 {player} 变量替换为给定的命令发送者
     *
     * @param message
     * @param playerReplacement
     */
    @JvmStatic
    fun broadcast(message: String, playerReplacement: CommandSender) {
        broadcast(message, resolveSenderName(playerReplacement) ?: "")
    }

    /**
     * 广播消息，将其中的 {player} 变量替换为给定的玩家替换名
     *
     * @param message
     * @param playerReplacement
     */
    @JvmStatic
    fun broadcast(message: String, playerReplacement: String) {
        broadcast(message.replace("{player}", playerReplacement))
    }

    /**
     * 向所有人广播消息并记录日志
     *
     * @param messages
     */
    @JvmStatic
    fun broadcast(vararg messages: String) {
        if (messages != null) for (message in messages) {
            for (online in Remain.getOnlinePlayers()) tellJson(online, message)
            log(message)
        }
    }

    /**
     * 向所有接收者发送消息
     *
     * @param recipients
     * @param messages
     */
    @JvmStatic
    fun broadcastTo(recipients: Iterable<out CommandSender>, vararg messages: String) {
        for (recipient in recipients) tell(recipient, *messages)
    }

    /**
     * 向所有有权限的人广播消息
     *
     * @param showPermission
     * @param message
     * @param log
     */
    @JvmStatic
    fun broadcastWithPerm(showPermission: String, message: String, log: Boolean) {
        if (message != null) {
            for (online in Remain.getOnlinePlayers()) if (PlayerUtil.hasPerm(
                    online,
                    showPermission
                )
            ) tellJson(online, message)
            if (log) Common.log(message)
        }
    }

    /**
     * 向所有有权限的人广播消息，不带 [getTellPrefix] 和 [getLogPrefix]
     *
     * @param showPermission
     * @param message
     * @param log
     */
    @JvmStatic
    fun broadcastWithPermNoPrefix(showPermission: String, message: String, log: Boolean) {
        if (message != null) {
            for (online in Remain.getOnlinePlayers()) if (PlayerUtil.hasPerm(online, showPermission)) tellNoPrefix(
                online,
                message
            )
            if (log) logNoPrefix(message)
        }
    }

    /**
     * 向所有有权限的人广播文本组件消息
     *
     * @param permission
     * @param message
     * @param log
     */
    @JvmStatic
    fun broadcastWithPerm(permission: String, message: TextComponent, log: Boolean) {
        if (message == null) {
            throw NullPointerException("message is marked non-null but is null")
        }
        val legacy: String = message.toLegacyText()
        if (!legacy.equals("none")) {
            for (online in Remain.getOnlinePlayers()) if (PlayerUtil.hasPerm(online, permission)) Remain.sendComponent(
                online,
                message
            )
            if (log) Common.log(legacy)
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Messaging
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 向玩家发送消息并保存发送时间。
     * 秒数延迟指再次调用本方法时，不向玩家发送
     * 相同消息的间隔。
     *
     * 消息前不会加上 [getTellPrefix]
     *
     * @param delaySeconds
     * @param sender
     * @param message
     */
    @JvmStatic
    fun tellTimedNoPrefix(delaySeconds: Int, sender: CommandSender, message: String) {
        val oldPrefix: String = tellPrefix
        tellPrefix = ""
        tellTimed(delaySeconds, sender, message)
        tellPrefix = oldPrefix
    }

    /**
     * 向玩家发送消息并保存发送时间。
     * 秒数延迟指再次调用本方法时，不向玩家发送
     * 相同消息的间隔。
     *
     * @param delaySeconds
     * @param sender
     * @param message
     */
    @JvmStatic
    fun tellTimed(delaySeconds: Int, sender: CommandSender, message: String) {
        // No previous message stored, just tell the player now
        if (!TIMED_TELL_CACHE.containsKey(message)) {
            tell(sender, message)
            TIMED_TELL_CACHE.put(message, TimeUtil.currentTimeSeconds())
            return
        }
        if (TimeUtil.currentTimeSeconds() - TIMED_TELL_CACHE.get(message)!! > delaySeconds) {
            tell(sender, message)
            TIMED_TELL_CACHE.put(message, TimeUtil.currentTimeSeconds())
        }
    }

    /**
     * 稍后向可交谈对象发送消息
     *
     * @param delayTicks
     * @param conversable
     * @param message
     */
    @JvmStatic
    fun tellLaterConversing(delayTicks: Int, conversable: Conversable, message: String) {
        runLater(
            delayTicks,
            Runnable { tellConversing(conversable, message) })
    }

    /**
     * 向可交谈玩家发送带颜色的消息
     *
     * @param conversable
     * @param message
     */
    @JvmStatic
    fun tellConversing(conversable: Conversable, message: String) {
        val prefix: String =
            if (message.contains(tellPrefix) || tellPrefix.isEmpty()) "" else tellPrefix.toString() + " "
        conversable.sendRawMessage(colorize(prefix + message))
    }

    /**
     * 稍后向可交谈对象发送消息
     *
     * @param delayTicks
     * @param conversable
     * @param message
     */
    @JvmStatic
    fun tellLaterConversingNoPrefix(delayTicks: Int, conversable: Conversable, message: String) {
        runLater(
            delayTicks,
            Runnable { tellConversingNoPrefix(conversable, message) })
    }

    /**
     * 向可交谈玩家发送带颜色的消息
     *
     * @param conversable
     * @param message
     */
    @JvmStatic
    fun tellConversingNoPrefix(conversable: Conversable, message: String) {
        conversable.sendRawMessage(colorize(message))
    }

    /**
     * 延迟向发送者发送消息，支持 & 颜色代码
     *
     * @param sender
     * @param delayTicks
     * @param messages
     */
    @JvmStatic
    fun tellLater(delayTicks: Int, sender: CommandSender, vararg messages: String) {
        runLater(delayTicks, Runnable {
            if (!(sender is Player) || (sender as Player).isOnline()) tell(sender, *messages)
        })
    }

    /**
     * 向发送者发送一堆消息，支持 & 颜色代码，
     * 不带 [getTellPrefix] 前缀
     *
     * @param sender
     * @param messages
     */
    @JvmStatic
    fun tellNoPrefix(sender: CommandSender, messages: MutableCollection<String>) {
        tellNoPrefix(sender, *toArray(messages))
    }

    /**
     * 向发送者发送一堆消息，支持 & 颜色代码，
     * 不带 [getTellPrefix] 前缀
     *
     * @param sender
     * @param messages
     */
    @JvmStatic
    fun tellNoPrefix(sender: CommandSender, vararg messages: String) {
        val oldPrefix: String = tellPrefix
        tellPrefix = ""
        tell(sender, *messages)
        tellPrefix = oldPrefix
    }

    /**
     * 向发送者发送一堆消息，支持 & 颜色代码
     *
     * @param sender
     * @param messages
     */
    @JvmStatic
    fun tell(sender: CommandSender, messages: MutableCollection<String>) {
        tell(sender, *toArray(messages))
    }

    /**
     * 向发送者发送一堆消息，忽略等于 "none" 或 null 的消息，
     * 替换 & 颜色代码和 {player} 玩家变量
     *
     * @param sender
     * @param messages
     */
    @JvmStatic
    fun tell(sender: CommandSender, vararg messages: String) {
        for (message in messages) tellJson(sender, message)
    }

    /**
     * 向玩家发送消息，替换消息中给定的占位符关联数组
     *
     * @param recipient
     * @param message
     * @param replacements
     */
    @JvmStatic
    fun tellReplaced(recipient: CommandSender, message: String, vararg replacements: Any) {
        tell(recipient, Replacer.replaceArray(message, replacements))
    }

    /*
	 * Tells the sender a basic message with & colors replaced and {player} with his variable replaced.
	 * <p>
	 * If the message starts with [JSON] than we remove the [JSON] prefix and handle the message
	 * as a valid JSON component.
	 * <p>
	 * Finally, a prefix to non-json messages is added, see {@link #getTellPrefix()}
	 */
    private fun tellJson(sender: CommandSender, message: String) {
        var message: String = message
        if (sender == null) {
            throw NullPointerException("sender is marked non-null but is null")
        }
        if (message == null || message.isEmpty() || "none".equals(message)) return
        // Has prefix already? This is replaced when colorizing
        val hasPrefix: Boolean = message.contains("{prefix}")
        val hasJSON: Boolean = message.startsWith("[JSON]")
        // Replace player
        message = message.replace("{player}", resolveSenderName(sender) ?: "")
        // Replace colors
        if (!hasJSON) message = colorize(message)
        // Send [JSON] prefixed messages as json component
        if (hasJSON) {
            val stripped: String = message.replace("[JSON]", "").trim()
            if (!stripped.isEmpty()) Remain.sendJson(sender, stripped)
        } else if (message.startsWith("<actionbar>")) {
            val stripped: String = message.replace("<actionbar>", "")
            if (!stripped.isEmpty()) if (sender is Player) Remain.sendActionBar(sender as Player, stripped)
            else tellJson(sender, stripped)
        } else if (message.startsWith("<toast>")) {
            val stripped: String = message.replace("<toast>", "")
            if (!stripped.isEmpty()) if (sender is Player) Remain.sendToast(sender as Player, stripped)
            else tellJson(sender, stripped)
        } else if (message.startsWith("<title>")) {
            val stripped: String = message.replace("<title>", "")
            if (!stripped.isEmpty()) {
                val split: kotlin.Array<String> = stripped.split(Regex("\\|")).toTypedArray()
                val title: String = split[0]
                val subtitle: String? = if (split.size > 1) joinRange(1, split) else null
                if (sender is Player) Remain.sendTitle(sender as Player, title, subtitle ?: "")
                else {
                    tellJson(sender, title)
                    if (subtitle != null) tellJson(sender, subtitle)
                }
            }
        } else if (message.startsWith("<bossbar>")) {
            val stripped: String = message.replace("<bossbar>", "")
            if (!stripped.isEmpty()) if (sender is Player)  // cannot provide time here so we show it for 10 seconds
                Remain.sendBossbarTimed(sender as Player, stripped, 10)
            else tellJson(sender, stripped)
        } else for (part in message.split("\n")) {
            val prefix: String =
                if (!hasPrefix && !tellPrefix.isEmpty()) tellPrefix.toString() + " " else ""
            val toSend: String = if (part.startsWith("<center>")) ChatUtil.center(
                prefix + part.replace(
                    "<center>",
                    ""
                )
            ) else prefix + part
            // Make player engaged in a server conversation still receive the message
            if (sender is Conversable && (sender as Conversable).isConversing()) (sender as Conversable).sendRawMessage(
                toSend
            )
            else sender.sendMessage(toSend)
        }
    }

    /**
     * 若发送者是玩家或 Discord 发送者则返回其名称，若是控制台则返回 [SimpleLocalization.CONSOLE_NAME]
     *
     * @param sender
     * @return
     */
    @JvmStatic
    fun resolveSenderName(sender: CommandSender?): String? {
        return if (sender is ConsoleCommandSender) SimpleLocalization.CONSOLE_NAME else if (sender != null) sender.getName() else ""
    }

    // ------------------------------------------------------------------------------------------------------------
    // Colorizing messages
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 替换列表中每个字符串的 & 颜色
     * 会创建只包含非 null 值的新列表
     *
     * @param list
     * @return
     */
    @JvmStatic
    fun colorize(list: MutableList<String>): MutableList<String> {
        val copy: MutableList<String> = ArrayList()
        copy.addAll(list)
        for (i in 0..<copy.size) {
            val message: String = copy.get(i)
            if (message != null) copy.set(i, colorize(message))
        }
        return copy
    }

    /**
     * 将消息中的 & 字母替换为 [CompChatColor.COLOR_CHAR]。
     *
     * @param messages 要将颜色代码替换为 '&' 的消息
     * @return 带颜色的消息
     */
    @JvmStatic
    fun colorize(vararg messages: String): String {
        return colorize(messages.joinToString("\n"))
    }

    /**
     * 将消息中的 & 字母替换为 [CompChatColor.COLOR_CHAR]。
     *
     * @param messages 要将颜色代码替换为 '&' 的消息
     * @return 带颜色的消息
     */
    @JvmStatic
    fun colorizeArray(vararg messages: String): kotlin.Array<String> {
        @Suppress("UNCHECKED_CAST")
        val result: kotlin.Array<String> = messages as kotlin.Array<String>
        for (i in result.indices) result[i] = colorize(result[i])
        return result
    }

    /**
     * 将消息中的 & 字母替换为 [CompChatColor.COLOR_CHAR]。
     *
     * 还会将 {prefix} 替换为 [getTellPrefix]，将 {server} 替换为 [SimpleLocalization.SERVER_PREFIX]
     *
     * @param message 要将颜色代码替换为 '&' 的消息
     * @return 带颜色的消息
     */
    @JvmStatic
    fun colorize(message: String): String {
        if (message == null || message.isEmpty()) return ""
        var result: String = CompChatColor.translateColorCodes(
            message.replace(
                "{prefix}",
                if (message.startsWith(tellPrefix)) "" else tellPrefix
            ).replace("{server}", SimpleLocalization.SERVER_PREFIX).replace("{plugin_name}", SimplePlugin.getNamed())
                .replace("{plugin_version}", SimplePlugin.getVersion())
        )
        // Replace hex colors on 1.16+ or find the closest color for legacy versions
        val match: Matcher = HEX_COLOR_REGEX.matcher(result)
        while (match.find()) {
            val matched: String = match.group()
            val colorCode: String = match.group(2)
            var replacement: String = ""
            try {
                replacement = CompChatColor.of("#" + colorCode).toString()
            } catch (ex: IllegalArgumentException) {
            }
            result = result.replace(Regex(Pattern.quote(matched)), replacement)
        }
        if (result.contains("\\\\#")) result = result.replace("\\\\#", "\\#")
        else if (result.contains("\\#")) result = result.replace("\\#", "#")
        return result
    }

    /**
     * 将 [ChatColor.COLOR_CHAR] 颜色替换为 & 字母
     *
     * @param messages
     * @return
     */
    @JvmStatic
    fun revertColorizing(messages: kotlin.Array<String>): kotlin.Array<String> {
        for (i in messages.indices) messages[i] = revertColorizing(messages[i])
        return messages
    }

    /**
     * 将 [ChatColor.COLOR_CHAR] 颜色替换为 & 字母
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun revertColorizing(message: String): String {
        return message.replace(Regex("(?i)" + ChatColor.COLOR_CHAR + "([0-9a-fk-or])"), "&$1")
    }

    /**
     * 移除消息中所有的 [ChatColor.COLOR_CHAR] 和 & 字母颜色
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun stripColors(message: String): String {
        var message: String = message
        if (message == null || message.isEmpty()) return message
        // Replace & color codes
        val matcher: Matcher = ALL_IN_ONE.matcher(message)
        while (matcher.find()) message = matcher.replaceAll("")
        // Replace hex colors, both raw and parsed
        /*if (Remain.hasHexColors()) {
			matcher = HEX_COLOR_REGEX.matcher(message);
		
			while (matcher.find())
				message = matcher.replaceAll("");
		
			matcher = RGB_X_COLOR_REGEX.matcher(message);
		
			while (matcher.find())
				message = matcher.replaceAll("");
		
			message = message.replace(ChatColor.COLOR_CHAR + "x", "");
		}*/
        return message
    }

    /**
     * 只移除消息中的 & 颜色
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun stripColorsLetter(message: String): String {
        return if (message == null) "" else message.replace(Regex("&([0-9a-fk-orA-F-K-OR])"), "")
    }

    /**
     * 返回消息是否包含 [CompChatColor.COLOR_CHAR] 或 & 字母颜色
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun hasColors(message: String): Boolean {
        return COLOR_AND_DECORATION_REGEX.matcher(message).find()
    }

    /**
     * 返回给定消息中的最后一个颜色，& 或 [ChatColor.COLOR_CHAR]
     *
     * @param message 消息，若没有则为空
     * @return
     */
    @JvmStatic
    fun lastColor(message: String): String {
        // RGB colors
        if (MinecraftVersion.atLeast(MinecraftVersion.V.v1_16)) {
            val c: Int = message.lastIndexOf(ChatColor.COLOR_CHAR)
            val match: Matcher = RGB_X_COLOR_REGEX.matcher(message)
            var lastColor: String? = null
            while (match.find()) lastColor = match.group(0)
            if (lastColor != null) if (c == -1 || c < message.lastIndexOf(lastColor) + lastColor.length) return lastColor
        }
        val andLetter: String = lastColorLetter(message)
        val colorChat: String = lastColorChar(message)
        return if (!andLetter.isEmpty()) andLetter else if (!colorChat.isEmpty()) colorChat else ""
    }

    /**
     * 返回消息中最后一个 & 颜色 + 颜色字母，若不存在则为空
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun lastColorLetter(message: String): String {
        return lastColor(message, '&')
    }

    /**
     * 返回消息中最后一个 [ChatColor.COLOR_CHAR] + 颜色字母，若不存在则为空
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun lastColorChar(message: String): String {
        return lastColor(message, ChatColor.COLOR_CHAR)
    }

    private fun lastColor(msg: String, colorChar: Char): String {
        val c: Int = msg.lastIndexOf(colorChar)
        // Contains our character
        if (c != -1) {
            // Contains a character after color character
            if (msg.length > c + 1) if (msg.substring(c + 1, c + 2).matches(Regex("([0-9a-fk-or])"))) return msg.substring(
                c,
                c + 2
            ).trim()
            // Search after colors before that invalid character
            return lastColor(msg.substring(0, c), colorChar)
        }
        return ""
    }

    // ------------------------------------------------------------------------------------------------------------
    // Aesthetics
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回一条长 ------ 控制台分隔线
     *
     * @return
     */
    @JvmStatic
    fun consoleLine(): String {
        return "!-----------------------------------------------------!"
    }

    /**
     * 返回一条长 ______ 控制台分隔线
     *
     * @return
     */
    @JvmStatic
    fun consoleLineSmooth(): String {
        return "______________________________________________________________"
    }

    /**
     * 返回一条长 -------- 聊天分隔线
     *
     * @return
     */
    @JvmStatic
    fun chatLine(): String {
        return "*---------------------------------------------------*"
    }

    /**
     * 返回一条带删除线效果的长 &m----------- 聊天分隔线
     *
     * @return
     */
    @JvmStatic
    fun chatLineSmooth(): String {
        return "&m-----------------------------------------------------"
    }

    /**
     * 返回一条很长的 -------- 配置分隔线
     *
     * @return
     */
    @JvmStatic
    fun configLine(): String {
        return "-------------------------------------------------------------------------------------------"
    }

    /**
     * 返回给定横线数量的 |------------| 记分板分隔线
     *
     * @param length
     * @return
     */
    @JvmStatic
    fun scoreboardLine(length: Int): String {
        var fill: String = ""
        for (i in 0..<length) fill += "-"
        return "&m|" + fill + "|"
    }

    /**
     * 打印数量及列表实际内容的便捷方法。
     * 例如：
     * "X bosses: Creeper, Zombie
     *
     * @param T
     * @param iterable
     * @param ofWhat
     * @return
     */
    @JvmStatic
    fun <T> plural(iterable: MutableCollection<T>, ofWhat: String): String {
        return plural(iterable.size.toLong(), ofWhat).toString() + ": " + join(iterable)
    }

    /**
     * 若数量为 0 或大于 1，给给定字符串加 "s"
     *
     * @param count
     * @param ofWhat
     * @return
     */
    @JvmStatic
    fun plural(count: Long, ofWhat: String): String {
        val exception: String? = getException(count, ofWhat)
        return if (exception != null) exception else count.toString() + " " + ofWhat + (if (count == 0L || count > 1 && !ofWhat.endsWith(
                "s"
            )
        ) "s" else "")
    }

    /**
     * 若数量为 0 或大于 1，给给定字符串加 "es"
     *
     * @param count
     * @param ofWhat
     * @return
     */
    @JvmStatic
    fun pluralEs(count: Long, ofWhat: String): String {
        val exception: String? = getException(count, ofWhat)
        return if (exception != null) exception else count.toString() + " " + ofWhat + (if (count == 0L || count > 1 && !ofWhat.endsWith(
                "es"
            )
        ) "es" else "")
    }

    /**
     * 若数量为 0 或大于 1，给给定字符串加 "ies"
     *
     * @param count
     * @param ofWhat
     * @return
     */
    @JvmStatic
    fun pluralIes(count: Long, ofWhat: String): String {
        val exception: String? = getException(count, ofWhat)
        return if (exception != null) exception else count.toString() + " " + (if (count == 0L || count > 1 && !ofWhat.endsWith(
                "ies"
            )
        ) ofWhat.substring(0, ofWhat.length - 1) + "ies" else ofWhat)
    }

    /**
     * 从例外列表返回复数词，若没有则返回 null
     *
     * @param count
     * @param ofWhat
     * @return
     */
    @Deprecated("只包含极有限的最常用英语复数不规则变化")
    private fun getException(count: Long, ofWhat: String): String? {
        val exceptions: SerializedMap = SerializedMap.ofArray(
            "life",
            "lives",
            "class",
            "classes",
            "wolf",
            "wolves",
            "knife",
            "knives",
            "wife",
            "wives",
            "calf",
            "calves",
            "leaf",
            "leaves",
            "potato",
            "potatoes",
            "tomato",
            "tomatoes",
            "hero",
            "heroes",
            "torpedo",
            "torpedoes",
            "veto",
            "vetoes",
            "foot",
            "feet",
            "tooth",
            "teeth",
            "goose",
            "geese",
            "man",
            "men",
            "woman",
            "women",
            "mouse",
            "mice",
            "die",
            "dice",
            "ox",
            "oxen",
            "child",
            "children",
            "person",
            "people",
            "penny",
            "pence",
            "sheep",
            "sheep",
            "fish",
            "fish",
            "deer",
            "deer",
            "moose",
            "moose",
            "swine",
            "swine",
            "buffalo",
            "buffalo",
            "shrimp",
            "shrimp",
            "trout",
            "trout",
            "spacecraft",
            "spacecraft",
            "cactus",
            "cacti",
            "axis",
            "axes",
            "analysis",
            "analyses",
            "crisis",
            "crises",
            "thesis",
            "theses",
            "datum",
            "data",
            "index",
            "indices",
            "entry",
            "entries",
            "boss",
            "bosses",
            "iron",
            "iron",
            "Iron",
            "Iron",
            "gold",
            "gold",
            "Gold",
            "Gold"
        )
        return if (exceptions.containsKey(ofWhat)) count.toString() + " " + (if (count == 0L || count > 1) exceptions.getString(
            ofWhat
        ) else ofWhat) else null
    }

    /**
     * 给给定字符串加上 "a" 或 "an"（只做简单的音节检查）
     *
     * @param ofWhat
     * @return
     */
    @Deprecated("只是简单的音节检查，例如会返回 a hour")
    @JvmStatic
    fun article(ofWhat: String): String {
        Valid.checkBoolean(ofWhat.length > 0, "String cannot be empty")
        val syllables: MutableList<String> = Arrays.asList("a", "e", "i", "o", "u", "y")
        return (if (syllables.contains(ofWhat.lowercase().trim().substring(0, 1))) "an" else "a") + " " + ofWhat
    }

    /**
     * 生成表示进度的条形。例如：
     *
     * ##-----
     * ###----
     * ####---
     *
     * @param min            最小进度
     * @param minChar
     * @param max            最大进度
     * @param maxChar
     * @param delimiterColor
     * @return
     */
    @JvmStatic
    fun fancyBar(
        min: Int,
        minChar: Char,
        max: Int,
        maxChar: Char,
        delimiterColor: ChatColor
    ): String {
        var formatted: String = ""
        for (i in 0..<min) formatted += minChar
        formatted += delimiterColor
        for (i in 0..<max - min) formatted += maxChar
        return formatted
    }

    /**
     * 将向量位置格式化为一位小数
     *
     * 请勿用于保存，仅用于调试
     * 保存向量请使用 [SerializeUtil.serialize]
     *
     * @param vec
     * @return
     */
    @JvmStatic
    fun shortLocation(vec: Vector): String {
        return " [" + MathUtil.formatOneDigit(vec.getX()) + ", " + MathUtil.formatOneDigit(vec.getY()) + ", " + MathUtil.formatOneDigit(
            vec.getZ()
        ) + "]"
    }

    /**
     * 将给定位置格式化为无小数的方块坐标
     *
     * 请勿用于保存，仅用于调试
     * 保存位置请使用 [SerializeUtil.serialize]
     *
     * @param location
     * @return
     */
    @JvmStatic
    fun shortLocation(location: Location): String {
        if (location == null) return "Location(null)"
        if (location.equals(Location(null, 0.0, 0.0, 0.0))) return "Location(null, 0, 0, 0)"
        Valid.checkNotNull(location.getWorld(), "Cannot shorten a location with null world!")
        return Replacer.replaceArray(
            SimpleSettings.LOCATION_FORMAT,
            "world",
            location.getWorld().getName(),
            "x",
            location.getBlockX(),
            "y",
            location.getBlockY(),
            "z",
            location.getBlockZ()
        )
    }

    /**
     * 将给定文本重复给定次数的超简单辅助方法。
     *
     * 例如：duplicate("apple", 2) 将产生 "appleapple"
     *
     * @param text
     * @param nTimes
     * @return
     */
    @JvmStatic
    fun duplicate(text: String, nTimes: Int): String {
        var text: String = text
        if (nTimes == 0) return ""
        val toDuplicate: String = text
        for (i in 1..<nTimes) text += toDuplicate
        return text
    }

    /**
     * 将字符串限制在给定最大长度内，
     * 截断时在末尾追加 "..."
     *
     * @param text
     * @param maxLength
     * @return
     */
    @JvmStatic
    fun limit(text: String, maxLength: Int): String {
        val length: Int = text.length
        return if (maxLength >= length) text else text.substring(0, maxLength) + "..."
    }

    // ------------------------------------------------------------------------------------------------------------
    // Plugins management
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 检查插件是否已启用。我们还会调度一个异步任务，
     * 确保服务器启动完毕时插件已正确加载
     *
     * 若已加载则返回 true（不代表它工作正常）
     *
     * @param pluginName
     * @return
     */
    @JvmStatic
    fun doesPluginExist(pluginName: String): Boolean {
        var lookup: Plugin? = null
        for (otherPlugin in Bukkit.getPluginManager().getPlugins()) if (otherPlugin.getDescription().getName()
                .equals(pluginName)
        ) {
            lookup = otherPlugin
            break
        }
        val found: Plugin = lookup ?: return false
        if (!found.isEnabled()) runLaterAsync(
            0,
            Runnable {
                Valid.checkBoolean(
                    found.isEnabled(),
                    SimplePlugin.getNamed() + " could not hook into " + pluginName + " as the plugin is disabled! (DO NOT REPORT THIS TO " + SimplePlugin.getNamed() + ", look for errors above and contact support of \'" + pluginName + "\')"
                )
            })
        return true
    }

    // ------------------------------------------------------------------------------------------------------------
    // Running commands
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 从命令中找到插件命令。
     *
     * 命令可以只是标签，如 "/give" 或 "give"，
     * 也可以是完整命令，如 "/give kangarko diamonds"，这种情况下
     * 我们会找出标签，只匹配 "/give"
     *
     * @param command
     * @return
     */
    @JvmStatic
    fun findCommand(command: String): Command? {
        val args: kotlin.Array<String> = command.split(" ").toTypedArray()
        if (args.size > 0) {
            var label: String = args[0].lowercase()
            if (label.startsWith("/")) label = label.substring(1)
            for (otherPlugin in Bukkit.getPluginManager().getPlugins()) {
                val plugin: JavaPlugin = otherPlugin as JavaPlugin
                if (plugin is JavaPlugin) {
                    val pluginCommand: Command? = plugin.getCommand(label)
                    if (pluginCommand != null) return pluginCommand
                }
            }
            val serverCommand: Command? = Remain.getCommandMap().getCommand(label)
            if (serverCommand != null) return serverCommand
        }
        return null
    }

    /**
     * 以控制台身份运行给定命令（不带 /），将 {player} 替换为发送者
     *
     * 你可以在命令前加 @(announce|warn|error|info|question|success) 前缀，直接向玩家替换名发送格式化
     * 消息。
     *
     * @param playerReplacement
     * @param command
     */
    @JvmStatic
    fun dispatchCommand(playerReplacement: CommandSender, command: String) {
        var command: String = command
        if (command == null) {
            throw NullPointerException("command is marked non-null but is null")
        }
        if (command.isEmpty() || command.equals("none", ignoreCase = true)) return
        if (command.startsWith("@announce ")) {
            Valid.checkNotNull(playerReplacement, "Cannot use @announce without a player in: " + command)
            Messenger.announce(playerReplacement, command.replace("@announce ", ""))
        } else if (command.startsWith("@warn ")) {
            Valid.checkNotNull(playerReplacement, "Cannot use @warn without a player in: " + command)
            Messenger.warn(playerReplacement, command.replace("@warn ", ""))
        } else if (command.startsWith("@error ")) {
            Valid.checkNotNull(playerReplacement, "Cannot use @error without a player in: " + command)
            Messenger.error(playerReplacement, command.replace("@error ", ""))
        } else if (command.startsWith("@info ")) {
            Valid.checkNotNull(playerReplacement, "Cannot use @info without a player in: " + command)
            Messenger.info(playerReplacement, command.replace("@info ", ""))
        } else if (command.startsWith("@question ")) {
            Valid.checkNotNull(playerReplacement, "Cannot use @question without a player in: " + command)
            Messenger.question(playerReplacement, command.replace("@question ", ""))
        } else if (command.startsWith("@success ")) {
            Valid.checkNotNull(playerReplacement, "Cannot use @success without a player in: " + command)
            Messenger.success(playerReplacement, command.replace("@success ", ""))
        } else {
            command = if (command.startsWith("/") && !command.startsWith("//")) command.substring(1) else command
            command = command.replace(
                "{player}",
                if (playerReplacement == null) "" else resolveSenderName(playerReplacement) ?: ""
            )
            // Workaround for JSON in tellraw getting HEX colors replaced
            if (!command.startsWith("tellraw")) command = colorize(command)
            checkBlockedCommands(playerReplacement, command)
            val finalCommand: String = command
            if (Bukkit.isPrimaryThread()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCommand)
            else runLater(Runnable {
                Bukkit.dispatchCommand(
                    Bukkit.getConsoleSender(),
                    finalCommand
                )
            })
        }
    }

    /**
     * 让发送者亲自键入般运行给定命令（不带 /），将 {player} 替换为他的名字
     *
     * @param playerSender
     * @param command
     */
    @JvmStatic
    fun dispatchCommandAsPlayer(playerSender: Player, command: String) {
        var command: String = command
        if (playerSender == null) {
            throw NullPointerException("playerSender is marked non-null but is null")
        }
        if (command == null) {
            throw NullPointerException("command is marked non-null but is null")
        }
        if (command.isEmpty() || command.equals("none", ignoreCase = true)) return
        // Remove trailing /
        if (command.startsWith("/") && !command.startsWith("//")) command = command.substring(1)
        checkBlockedCommands(playerSender, command)
        val finalCommand: String =
            colorize(command.replace("{player}", resolveSenderName(playerSender) ?: ""))
        if (Bukkit.isPrimaryThread()) playerSender.performCommand(finalCommand)
        else if (Remain.isFolia()) playerSender.getScheduler().run(SimplePlugin.getInstance(), { task ->
            playerSender.performCommand(finalCommand)
        }, {})
        else runLater(Runnable { playerSender.performCommand(finalCommand) })
    }

    /*
	 * A pitiful attempt at blocking a few known commands which might be used for malicious intent.
	 * We log the attempt to a file for manual review.
	 */
    private fun checkBlockedCommands(sender: CommandSender, command: String): Boolean {
        if (command.startsWith("op ") || command.startsWith("minecraft:op ")) {
            val errorMessage: String =
                (if (sender != null) sender.getName() else "Console") + " tried to run blocked command: " + command
            FileUtil.writeFormatted("blocked-commands.log", errorMessage)
            throw FoException(errorMessage)
        }
        return false
    }

    // ------------------------------------------------------------------------------------------------------------
    // Logging and error handling
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 记录消息并保存记录时间。若在秒数延迟内调用本方法记录
     * 完全相同的消息，则不会记录。
     *
     * 避免控制台刷屏。
     *
     * @param delaySec
     * @param msg
     */
    @JvmStatic
    fun logTimed(delaySec: Int, msg: String) {
        if (!TIMED_LOG_CACHE.containsKey(msg)) {
            log(msg)
            TIMED_LOG_CACHE.put(msg, TimeUtil.currentTimeSeconds())
            return
        }
        if (TimeUtil.currentTimeSeconds() - TIMED_LOG_CACHE.get(msg)!! > delaySec) {
            log(msg)
            TIMED_LOG_CACHE.put(msg, TimeUtil.currentTimeSeconds())
        }
    }

    /**
     * 与 [String.format] 类似，但
     * 所有参数都会被展开，因此玩家名会正确给出、位置会被缩短等。
     *
     * @param format
     * @param args
     */
    @JvmStatic
    fun logF(format: String, vararg args: Any) {
        if (args == null) {
            throw NullPointerException("args is marked non-null but is null")
        }
        val formatted: String = Common.format(format, *args)
        log(false, formatted)
    }

    /**
     * 将无聊的 CraftPlayer{name=noob} 替换为正确的玩家名，
     * 对实体、世界和位置同样有效
     *
     * 用法示例：format("Hello %s from world %s", player, player.getWorld())
     *
     * @param format
     * @param args
     * @return
     */
    @JvmStatic
    fun format(format: String, vararg args: Any): String {
        if (args == null) {
            throw NullPointerException("args is marked non-null but is null")
        }
        @Suppress("UNCHECKED_CAST")
        val argsArray: kotlin.Array<Any> = args as kotlin.Array<Any>
        for (i in argsArray.indices) {
            val arg: Any = argsArray[i]
            if (arg != null) argsArray[i] = simplify(arg)
        }
        return String.format(format, *argsArray)
    }

    /**
     * 简单的辅助方法，给给定消息加上 "&cWarning: &f"
     * 并将它记录下来。
     *
     * @param message
     */
    @JvmStatic
    fun warning(message: String) {
        log("&cWarning: &7" + message)
    }

    /**
     * 向控制台记录一堆消息，支持 & 颜色
     *
     * @param messages
     */
    @JvmStatic
    fun log(messages: MutableList<String>) {
        log(*toArray(messages))
    }

    /**
     * 向控制台记录一堆消息，支持 & 颜色
     *
     * @param messages
     */
    @JvmStatic
    fun log(vararg messages: String) {
        log(true, *messages)
    }

    /**
     * 向控制台记录一堆消息，支持 & 颜色
     *
     * 不添加 [getLogPrefix]
     *
     * @param messages
     */
    @JvmStatic
    fun logNoPrefix(vararg messages: String) {
        log(false, *messages)
    }

    /*
	 * Logs a bunch of messages to the console, & colors are supported
	 */
    private fun log(addLogPrefix: Boolean, vararg messages: String) {
        if (messages == null) return
        val console: CommandSender = Bukkit.getConsoleSender()
        Valid.checkNotNull(
            console,
            "Failed to initialize Console Sender, are you running PluginDevLib under a Bukkit/Spigot server?"
        )
        for (message in messages) {
            var message: String = message
            if (message == null || "none".equals(message)) continue
            if (message.replace(" ", "").isEmpty()) {
                console.sendMessage("  ")
                continue
            }
            message = colorize(message)
            if (message.startsWith("[JSON]")) {
                val stripped: String = message.replaceFirst("\\[JSON\\]", "").trim()
                if (!stripped.isEmpty()) log(Remain.toLegacyText(stripped, false))
            } else for (part in message.split("\n")) {
                val log: String =
                    (if (addLogPrefix && !logPrefix.isEmpty()) logPrefix.toString() + " " else "") + getOrEmpty(
                        part
                    )
                console.sendMessage(log)
            }
        }
    }

    /**
     * 向控制台在 [consoleLine] 边框内记录一堆消息。
     *
     * @param messages
     */
    @JvmStatic
    fun logFramed(vararg messages: String) {
        logFramed(false, *messages)
    }

    /**
     * 向控制台在 [consoleLine] 边框内记录一堆消息。
     *
     * 出错时使用，还可以禁用插件
     *
     * @param disablePlugin
     * @param messages
     */
    @JvmStatic
    fun logFramed(disablePlugin: Boolean, vararg messages: String) {
        if (messages != null && !Valid.isNullOrEmpty(messages)) {
            log("&7" + consoleLine())
            for (msg in messages) log(" &c" + msg)
            if (disablePlugin) log(" &cPlugin is now disabled.")
            log("&7" + consoleLine())
        }
        if (disablePlugin) Bukkit.getPluginManager().disablePlugin(SimplePlugin.getInstance())
    }

    /**
     * 保存错误、打印堆栈并在边框内记录。
     * 可使用 %error 变量
     *
     * @param throwable
     * @param messages
     */
    @JvmStatic
    fun error(throwable: Throwable, vararg messages: String) {
        var throwable: Throwable = throwable
        if (throwable == null) {
            throw NullPointerException("throwable is marked non-null but is null")
        }
        if (throwable is InvocationTargetException && throwable.cause != null) throwable = throwable.cause!!
        if (throwable !is FoException) Debugger.saveError(throwable, *messages)
        Debugger.printStackTrace(throwable)
        logFramed(*replaceErrorVariable(throwable, *messages))
    }

    /**
     * 在边框内记录消息（若不为 null），
     * 将错误保存到 errors.log 然后抛出
     *
     * 可使用 %error 变量
     *
     * @param t
     * @param messages
     */
    @JvmStatic
    fun throwError(t: Throwable, vararg messages: String) {
        // Delegate to only print out the relevant stuff
        if (t is FoException) throw t as FoException
        if (messages != null) logFramed(
            false,
            *replaceErrorVariable(t, *messages)
        )
        Debugger.saveError(t, *messages)
        t.printStackTrace()
        Remain.sneaky(t)
    }

    /*
	 * Replace the %error variable with a smart error info, see above
	 */
    private fun replaceErrorVariable(throwable: Throwable, vararg msgs: String): kotlin.Array<String> {
        var throwable: Throwable = throwable
        while (true) {
            val cause: Throwable = throwable.cause ?: break
            throwable = cause
        }
        val throwableName: String = if (throwable == null) "Unknown error." else throwable.javaClass.getSimpleName()
        val causeMessage: String? = throwable.message
        val throwableMessage: String = if (causeMessage == null || causeMessage.isEmpty()) "" else ": $causeMessage"
        @Suppress("UNCHECKED_CAST")
        val result: kotlin.Array<String> = msgs as kotlin.Array<String>
        for (i in result.indices) {
            val error: String = throwableName + throwableMessage
            result[i] = result[i].replace("%error%", error).replace("%error", error)
        }
        return result
    }

    // ------------------------------------------------------------------------------------------------------------
    // Regular expressions
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若给定正则匹配给定消息则返回 true
     *
     * @param regex
     * @param message
     * @return
     */
    @JvmStatic
    fun regExMatch(regex: String, message: String): Boolean {
        return regExMatch(compilePattern(regex), message)
    }

    /**
     * 若给定模式匹配给定消息则返回 true
     *
     * @param regex
     * @param message
     * @return
     */
    @JvmStatic
    fun regExMatch(regex: Pattern, message: String): Boolean {
        return regExMatch(compileMatcher(regex, message))
    }

    /**
     * 若给定匹配器匹配则返回 true。我们还会评估
     * 评估耗时，若太长则停止，
     * 见 [SimplePlugin.getRegexTimeout]
     *
     * @param matcher
     * @return
     */
    @JvmStatic
    fun regExMatch(matcher: Matcher?): Boolean {
        Valid.checkNotNull(matcher, "Cannot call regExMatch on null matcher")
        val m: Matcher = matcher!!
        try {
            return m.find()
        } catch (ex: RegexTimeoutException) {
            handleRegexTimeoutException(ex, m.pattern())
            return false
        }
    }

    /**
     * 为给定模式和消息编译匹配器。颜色会被剥离。
     *
     * 我们还会评估耗时，若太长则停止，
     * 见 [SimplePlugin.getRegexTimeout]
     *
     * @param pattern
     * @param message
     * @return
     */
    @JvmStatic
    fun compileMatcher(pattern: Pattern, message: String): Matcher? {
        if (pattern == null) {
            throw NullPointerException("pattern is marked non-null but is null")
        }
        try {
            val instance: SimplePlugin = SimplePlugin.getInstance()
            var strippedMessage: String =
                if (instance.regexStripColors()) stripColors(message) else message
            strippedMessage =
                if (instance.regexStripAccents()) ChatUtil.replaceDiacritic(strippedMessage) else strippedMessage
            return pattern.matcher(TimedCharSequence.withSettingsLimit(strippedMessage))
        } catch (ex: RegexTimeoutException) {
            handleRegexTimeoutException(ex, pattern)
            return null
        }
    }

    /**
     * 为给定正则和消息编译匹配器
     *
     * @param regex
     * @param message
     * @return
     */
    @JvmStatic
    fun compileMatcher(regex: String, message: String): Matcher? {
        return compileMatcher(compilePattern(regex), message)
    }

    /**
     * 从给定正则编译模式，剥离颜色并使其
     * 不区分大小写
     *
     * @param regex
     * @return
     */
    @JvmStatic
    fun compilePattern(regex: String): Pattern {
        var regex: String = regex
        val instance: SimplePlugin = SimplePlugin.getInstance()
        regex = if (instance.regexStripColors()) stripColors(regex) else regex
        regex = if (instance.regexStripAccents()) ChatUtil.replaceDiacritic(regex) else regex
        try {
            return if (instance.regexCaseInsensitive()) Pattern.compile(
                regex,
                if (instance.regexUnicode()) Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE else Pattern.CASE_INSENSITIVE
            )
            else if (instance.regexUnicode()) Pattern.compile(regex, Pattern.UNICODE_CASE) else Pattern.compile(regex)
        } catch (ex: PatternSyntaxException) {
            throwError(
                ex,
                "Your regular expression is malformed!",
                "Expression: \'" + regex + "\'",
                "",
                "IF YOU CREATED IT YOURSELF, we unfortunately",
                "can\'t provide support for custom expressions.",
                "Use online services like regex101.com to put your",
                "expression there (without \'\') and discover where",
                "the syntax error lays and how to fix it."
            )
            throw ex
        }
    }

    /**
     * 处理正则超时异常的特殊调用，请勿使用
     *
     * @param ex
     * @param pattern
     */
    @JvmStatic
    fun handleRegexTimeoutException(ex: RegexTimeoutException, pattern: Pattern) {
        val caseInsensitive: Boolean = SimplePlugin.getInstance().regexCaseInsensitive()
        error(
            ex,
            "A regular expression took too long to process, and was",
            "stopped to prevent freezing your server.",
            " ",
            "Limit " + SimpleSettings.REGEX_TIMEOUT + "ms ",
            "Expression: \'" + (if (pattern == null) "unknown" else pattern.pattern()) + "\'",
            "Evaluated message: \'" + ex.getCheckedMessage() + "\'",
            " ",
            "IF YOU CREATED THAT RULE YOURSELF, we unfortunately",
            "can\'t provide support for custom expressions.",
            " ",
            "Sometimes, all you need doing is increasing timeout",
            "limit in your settings.yml",
            " ",
            "Use services like regex101.com to test and fix it.",
            "Put the expression without \'\' and the message there.",
            "Ensure to turn flags \'insensitive\' and \'unicode\' " + (if (caseInsensitive) "on" else "off"),
            "on there when testing: https://i.imgur.com/PRR5Rfn.png"
        )
    }

    // ------------------------------------------------------------------------------------------------------------
    // Joining strings and lists
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 将数组列表连接成一个大数组
     *
     * @param T
     * @param arrays
     * @return
     */
    @SafeVarargs
    @JvmStatic
    fun <T> joinArrays(vararg arrays: kotlin.Array<T>): kotlin.Array<Any> {
        val all: MutableList<T> = ArrayList()
        for (array in arrays) for (element in array) all.add(element)
        val result: kotlin.Array<Any?> = arrayOfNulls(all.size)
        for (i in all.indices) result[i] = all[i]
        @Suppress("UNCHECKED_CAST")
        return result as kotlin.Array<Any>
    }

    /**
     * 将数组列表连接成一个大列表
     *
     * @param T
     * @param arrays
     * @return
     */
    @SafeVarargs
    @JvmStatic
    fun <T> joinLists(vararg arrays: Iterable<T>): MutableList<T> {
        val all: MutableList<T> = ArrayList()
        for (array in arrays) for (element in array) all.add(element)
        return all
    }

    /**
     * 将命令发送者数组转换为其名称数组的便捷方法，
     * 给定玩家除外
     *
     * @param T
     * @param array
     * @param nameToIgnore
     * @return
     */
    @JvmStatic
    fun <T : CommandSender> joinPlayersExcept(array: Iterable<T>, nameToIgnore: String): String {
        val it: Iterator<T> = array.iterator()
        var message: String = ""
        while (it.hasNext()) {
            val next: T = it.next()
            if (!next.getName().equals(nameToIgnore)) message += next.getName() + (if (it.hasNext()) ", " else "")
        }
        return if (message.endsWith(", ")) message.substring(0, message.length - 2) else message
    }

    /**
     * 返回给定枚举所有键名的特殊方法。该枚举的
     * 每个常量必须有 "getKey()" 方法。
     *
     * 例如返回："apple, banana, carrot" 等。
     *
     * @param T
     * @param enumeration
     * @return
     */
    @JvmStatic
    fun <T : Enum<*>> keys(enumeration: Class<T>): String {
        return join(
            enumeration.getEnumConstants(),
            Stringer { `object`: T ->
                ReflectionUtil.invoke(
                    "getKey",
                    `object`
                )
            } as Stringer<T>)
    }

    /**
     * 从给定起始下标开始，用空格连接数组
     *
     * @param startIndex
     * @param array
     * @return
     */
    @JvmStatic
    fun joinRange(startIndex: Int, array: kotlin.Array<String>): String {
        return joinRange(startIndex, array.size, array)
    }

    /**
     * 用给定范围，用空格连接数组
     *
     * @param startIndex
     * @param stopIndex
     * @param array
     * @return
     */
    @JvmStatic
    fun joinRange(startIndex: Int, stopIndex: Int, array: kotlin.Array<String>): String {
        return joinRange(startIndex, stopIndex, array, " ")
    }

    /**
     * 用给定分隔符连接数组
     *
     * @param start
     * @param stop
     * @param array
     * @param delimiter
     * @return
     */
    @JvmStatic
    fun joinRange(start: Int, stop: Int, array: kotlin.Array<String>, delimiter: String): String {
        var joined: String = ""
        for (i in start..<MathUtil.range(
            stop,
            0,
            array.size
        )) joined += (if (joined.isEmpty()) "" else delimiter) + array[i]
        return joined
    }

    /**
     * 将对象数组转换为字符串数组的便捷方法
     * 每个非 null 对象调用 "toString"，为 null 则返回 ""
     *
     * @param T
     * @param array
     * @return
     */
    @JvmStatic
    fun <T> join(array: kotlin.Array<T>): String {
        return if (array == null) "null" else join(Arrays.asList(*array))
    }

    /**
     * 将对象列表转换为字符串数组的便捷方法
     * 每个非 null 对象调用 "toString"，为 null 则返回 ""
     *
     * @param T
     * @param array
     * @return
     */
    @JvmStatic
    fun <T> join(array: Iterable<T>): String {
        return if (array == null) "null" else join(array, ", ")
    }

    /**
     * 将对象列表转换为字符串数组的便捷方法
     * 每个非 null 对象调用 "toString"，为 null 则返回 ""
     *
     * @param T
     * @param array
     * @param delimiter
     * @return
     */
    @JvmStatic
    fun <T> join(array: kotlin.Array<T>, delimiter: String): String {
        return join<T>(
            array,
            delimiter,
            Stringer { `object`: T ->
                if (`object` == null) "" else simplify(`object`)
            })
    }

    /**
     * 将对象列表转换为字符串数组的便捷方法
     * 每个非 null 对象调用 "toString"，为 null 则返回 ""
     *
     * @param T
     * @param array
     * @param delimiter
     * @return
     */
    @JvmStatic
    fun <T> join(array: Iterable<T>, delimiter: String): String {
        return join(
            array,
            delimiter,
            Stringer { `object`: T ->
                if (`object` == null) "" else simplify(`object`)
            })
    }

    /**
     * 使用 ", " 分隔符和辅助接口连接给定类型的数组，
     * 将数组中每个元素转为字符串
     *
     * @param T
     * @param array
     * @param stringer
     * @return
     */
    @JvmStatic
    fun <T> join(array: kotlin.Array<T>, stringer: Stringer<T>): String {
        return join<T>(array, ", ", stringer)
    }

    /**
     * 使用给定分隔符和辅助接口连接给定类型的数组，
     * 将数组中每个元素转为字符串
     *
     * @param T
     * @param array
     * @param delimiter
     * @param stringer
     * @return
     */
    @JvmStatic
    fun <T> join(
        array: kotlin.Array<T>,
        delimiter: String,
        stringer: Stringer<T>
    ): String {
        Valid.checkNotNull(array, "Cannot join null array!")
        return join(Arrays.asList(*array), delimiter, stringer)
    }

    /**
     * 使用逗号分隔符和辅助接口连接给定类型的列表，
     * 将数组中每个元素转为字符串
     *
     * @param T
     * @param array
     * @param stringer
     * @return
     */
    @JvmStatic
    fun <T> join(array: Iterable<T>, stringer: Stringer<T>): String {
        return join(array, ", ", stringer)
    }

    /**
     * 使用给定分隔符和辅助接口连接给定类型的列表，
     * 将数组中每个元素转为字符串
     *
     * @param T
     * @param array
     * @param delimiter
     * @param stringer
     * @return
     */
    @JvmStatic
    fun <T> join(array: Iterable<T>, delimiter: String, stringer: Stringer<T>): String {
        val it: Iterator<T> = array.iterator()
        var message: String = ""
        while (it.hasNext()) {
            val next: T = it.next()
            if (next != null) message += stringer.toString(next) + (if (it.hasNext()) delimiter else "")
        }
        return message
    }

    /**
     * 自动将一些常见类（如实体）替换为名称
     *
     * @param arg
     * @return
     */
    @JvmStatic
    fun simplify(arg: Any): String {
        if (arg is Entity) return Remain.getName(arg as Entity)
        else if (arg is CommandSender) return (arg as CommandSender).getName()
        else if (arg is World) return (arg as World).getName()
        else if (arg is Location) return shortLocation(arg as Location)
        else if (arg.javaClass === Double::class.javaPrimitiveType!! || arg.javaClass === Float::class.javaPrimitiveType!!) return MathUtil.formatTwoDigits(
            arg as Double
        )
        else if (arg is Collection<*>) return join(
            arg as MutableCollection<Any?>,
            ", ",
            Stringer { obj: Any? ->
                if (obj == null) "" else simplify(obj)
            })
        else if (arg is ChatColor) return (arg as Enum<*>).name.lowercase()
        else if (arg is CompChatColor) return (arg as CompChatColor).getName()
        else if (arg is Enum<*>) return (arg as Enum<*>).toString().lowercase()
        try {
            if (arg is net.md_5.bungee.api.ChatColor) return (arg as net.md_5.bungee.api.ChatColor).getName()
        } catch (e: Exception) {
        }
        // No MC compatible
        return arg.toString()
    }

    /**
     * 动态填充页面，用于命令或菜单中的分页
     *
     * @param T
     * @param cellSize
     * @param items
     * @return
     */
    @JvmStatic
    fun <T> fillPages(cellSize: Int, items: Iterable<T>): MutableMap<Int, MutableList<T>> {
        val allItems: MutableList<T> = toList(items)
        val pages: MutableMap<Int, MutableList<T>> = HashMap()
        val pageCount: Int = if (allItems.size === cellSize) 0 else allItems.size / cellSize
        for (i in 0..pageCount) {
            val pageItems: MutableList<T> = ArrayList()
            val down: Int = cellSize * i
            val up: Int = down + cellSize
            for (valueIndex in down..<up) if (valueIndex < allItems.size) {
                val page: T = allItems.get(valueIndex)
                pageItems.add(page)
            } else break
            // If the menu is completely empty, at least allow the first page
            if (i == 0 || !pageItems.isEmpty()) pages.put(i, pageItems)
        }
        return pages
    }

    // ------------------------------------------------------------------------------------------------------------
    // Converting and retyping
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回列表中的最后一个键，若列表为 null 或空则返回 null
     *
     * @param T
     * @param list
     * @return
     */
    @JvmStatic
    fun <T> last(list: MutableList<T>): T? {
        return if (list == null || list.isEmpty()) null else list.get(list.size - 1)
    }

    /**
     * 返回数组中的最后一个键，若数组为 null 或空则返回 null
     *
     * @param T
     * @param array
     * @return
     */
    @JvmStatic
    fun <T> last(array: kotlin.Array<T>): T? {
        return if (array == null || array.size == 0) null else array[array.size - 1]
    }

    /**
     * 获取世界名称列表的便捷方法
     *
     * @return
     */
    @JvmStatic
    fun getWorldNames(): MutableList<String> {
        val worlds: MutableList<String> = ArrayList()
        for (world in Bukkit.getWorlds()) worlds.add(world.getName())
        return worlds
    }

    /**
     * 获取玩家名称列表的便捷方法
     *
     * @return
     */
    @JvmStatic
    fun getPlayerNames(): MutableList<String> {
        return getPlayerNames(true, null)
    }

    /**
     * 获取玩家名称列表的便捷方法，
     * 可选择是否包含隐身玩家
     *
     * @param includeVanished
     * @return
     */
    @JvmStatic
    fun getPlayerNames(includeVanished: Boolean): MutableList<String> {
        return getPlayerNames(includeVanished, null)
    }

    /**
     * 获取玩家名称列表的便捷方法，
     * 可选择仅包含另一玩家可见的玩家
     *
     * @param includeVanished
     * @param otherPlayer
     *
     * @return
     */
    @JvmStatic
    fun getPlayerNames(includeVanished: Boolean, otherPlayer: Player?): MutableList<String> {
        val found: MutableList<String> = ArrayList()
        for (online in Remain.getOnlinePlayers()) {
            if (PlayerUtil.isVanished(online, otherPlayer) && !includeVanished) continue
            found.add(online.getName())
        }
        return found
    }

    /**
     * 返回在线玩家的昵称
     *
     * @param includeVanished
     * @return
     */
    @JvmStatic
    fun getPlayerNicknames(includeVanished: Boolean): MutableList<String> {
        return getPlayerNicknames(includeVanished, null)
    }

    /**
     * 返回在线玩家的昵称
     *
     * @param includeVanished
     * @param otherPlayer
     * @return
     */
    @JvmStatic
    fun getPlayerNicknames(includeVanished: Boolean, otherPlayer: Player?): MutableList<String> {
        val found: MutableList<String> = ArrayList()
        for (online in Remain.getOnlinePlayers()) {
            if (PlayerUtil.isVanished(online, otherPlayer) && !includeVanished) continue
            found.add(HookManager.getNickColorless(online))
        }
        return found
    }

    /**
     * 将一种类型对象的列表转换为另一种
     *
     * @param OLD
     * @param NEW
     * @param list      旧列表
     * @param converter 转换器；
     * @return 新列表
     */
    @JvmStatic
    fun <OLD, NEW> convert(
        list: Iterable<OLD>,
        converter: TypeConverter<OLD, NEW>
    ): MutableList<NEW> {
        val copy: MutableList<NEW> = ArrayList()
        for (old in list) {
            val result: NEW = converter.convert(old)
            if (result != null) copy.add(converter.convert(old))
        }
        return copy
    }

    /**
     * 将一种类型对象的集合转换为另一种
     *
     * @param OLD
     * @param NEW
     * @param list      旧列表
     * @param converter 转换器；
     * @return 新列表
     */
    @JvmStatic
    fun <OLD, NEW> convertSet(
        list: Iterable<OLD>,
        converter: TypeConverter<OLD, NEW>
    ): MutableSet<NEW> {
        val copy: MutableSet<NEW> = HashSet()
        for (old in list) {
            val result: NEW = converter.convert(old)
            if (result != null) copy.add(converter.convert(old))
        }
        return copy
    }

    /**
     * 将一种类型对象的列表转换为另一种
     *
     * @param OLD
     * @param NEW
     * @param list      旧列表
     * @param converter 转换器
     * @return 新列表
     */
    @JvmStatic
    fun <OLD, NEW> convertStrict(
        list: Iterable<OLD>,
        converter: TypeConverter<OLD, NEW>
    ): StrictList<NEW> {
        val copy: StrictList<NEW> = StrictList()
        for (old in list) copy.add(converter.convert(old))
        return copy
    }

    /**
     * 尝试将给定映射转换为另一个映射
     *
     * @param OLD_KEY
     * @param OLD_VALUE
     * @param NEW_KEY
     * @param NEW_VALUE
     * @param oldMap
     * @param converter
     * @return
     */
    @JvmStatic
    fun <OLD_KEY, OLD_VALUE, NEW_KEY, NEW_VALUE> convert(
        oldMap: MutableMap<OLD_KEY, OLD_VALUE>,
        converter: MapToMapConverter<OLD_KEY, OLD_VALUE, NEW_KEY, NEW_VALUE>
    ): MutableMap<NEW_KEY, NEW_VALUE> {
        val newMap: MutableMap<NEW_KEY, NEW_VALUE> = HashMap()
        oldMap.entries
            .forEach({ e -> newMap.put(converter.convertKey(e.key), converter.convertValue(e.value)) })
        return newMap
    }

    /**
     * 尝试将给定映射转换为另一个映射
     *
     * @param OLD_KEY
     * @param OLD_VALUE
     * @param NEW_KEY
     * @param NEW_VALUE
     * @param oldMap
     * @param converter
     * @return
     */
    @JvmStatic
    fun <OLD_KEY, OLD_VALUE, NEW_KEY, NEW_VALUE> convertStrict(
        oldMap: MutableMap<OLD_KEY, OLD_VALUE>,
        converter: MapToMapConverter<OLD_KEY, OLD_VALUE, NEW_KEY, NEW_VALUE>
    ): StrictMap<NEW_KEY, NEW_VALUE> {
        val newMap: StrictMap<NEW_KEY, NEW_VALUE> = StrictMap()
        oldMap.entries
            .forEach({ e -> newMap.put(converter.convertKey(e.key), converter.convertValue(e.value)) })
        return newMap
    }

    /**
     * 尝试将给定映射转换为列表
     *
     * @param LIST_KEY
     * @param OLD_KEY
     * @param OLD_VALUE
     * @param map
     * @param converter
     * @return
     */
    @JvmStatic
    fun <LIST_KEY, OLD_KEY, OLD_VALUE> convertToList(
        map: MutableMap<OLD_KEY, OLD_VALUE>,
        converter: MapToListConverter<LIST_KEY, OLD_KEY, OLD_VALUE>
    ): StrictList<LIST_KEY> {
        val list: StrictList<LIST_KEY> = StrictList()
        for (e in map.entries) list.add(converter.convert(e.key, e.value))
        return list
    }

    /**
     * 尝试将数组转换为不同类型
     *
     * @param OLD_TYPE
     * @param NEW_TYPE
     * @param oldArray
     * @param converter
     * @return
     */
    @JvmStatic
    fun <OLD_TYPE, NEW_TYPE> convert(
        oldArray: kotlin.Array<OLD_TYPE>,
        converter: TypeConverter<OLD_TYPE, NEW_TYPE>
    ): MutableList<NEW_TYPE> {
        val newList: MutableList<NEW_TYPE> = ArrayList()
        for (old in oldArray) newList.add(converter.convert(old))
        return newList
    }

    /**
     * 将给定字符串按给定最大行长度拆分为数组
     *
     * @param input
     * @param maxLineLength
     * @return
     */
    @JvmStatic
    fun split(input: String, maxLineLength: Int): kotlin.Array<String> {
        val tok: StringTokenizer = StringTokenizer(input, " ")
        val output: StringBuilder = StringBuilder(input.length)
        var lineLen: Int = 0
        while (tok.hasMoreTokens()) {
            val word: String = tok.nextToken()
            if (lineLen + word.length > maxLineLength) {
                output.append("\n")
                lineLen = 0
            }
            output.append(word.toString() + " ")
            lineLen += word.length + 1
        }
        return output.toString().split("\n").toTypedArray()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Misc message handling
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 创建只包含非 null 且非空字符串元素的新列表
     *
     * @param T
     * @param array
     * @return
     */
    @JvmStatic
    fun <T> removeNullAndEmpty(array: kotlin.Array<T>): MutableList<T> {
        return if (array != null) removeNullAndEmpty(Arrays.asList(*array)) else ArrayList()
    }

    /**
     * 创建只包含非 null 且非空字符串元素的新列表
     *
     * @param T
     * @param list
     * @return
     */
    @JvmStatic
    fun <T> removeNullAndEmpty(list: MutableList<T>): MutableList<T> {
        val copy: MutableList<T> = ArrayList()
        for (key in list) if (key != null) if (key is String) {
            if (!(key as String).isEmpty()) copy.add(key)
        } else copy.add(key)
        return copy
    }

    /**
     * 将所有 null 替换为空字符串
     *
     * @param list
     * @return
     */
    @JvmStatic
    fun replaceNullWithEmpty(list: kotlin.Array<String>): kotlin.Array<String> {
        for (i in list.indices) if (list[i] == null) list[i] = ""
        return list
    }

    /**
     * 返回给定下标的值，若下标在数组中不存在则返回默认值
     *
     * @param T
     * @param array
     * @param index
     * @param def
     * @return
     */
    @JvmStatic
    fun <T> getOrDefault(array: kotlin.Array<T>, index: Int, def: T): T {
        return if (index < array.size) array[index] else def
    }

    /**
     * 若字符串为 null 或等于 none 则返回空字符串。
     *
     * @param input
     * @return
     */
    @JvmStatic
    fun getOrEmpty(input: String?): String {
        return if (input == null || "none".equals(input, ignoreCase = true)) "" else input
    }

    /**
     * 若字符串等于 none 或为空则返回 null
     *
     * @param input
     * @return
     */
    @JvmStatic
    fun getOrNull(input: String?): String? {
        return if (input == null || "none".equals(input, ignoreCase = true) || input.isEmpty()) null else input
    }

    /**
     * 返回值，若为 null 则返回其默认值
     *
     * 提示：若值为字符串，当值为空或等于 "none" 时我们返回默认值
     *
     * @param T
     * @param value 主要值
     * @param def   默认值
     * @return 该值，若值为 null 则返回默认值
     */
    @JvmStatic
    fun <T> getOrDefault(value: T, def: T): T {
        if (value is String && ("none".equals(value as String, ignoreCase = true) || "".equals(value))) return def
        return getOrDefaultStrict<T>(value, def)
    }

    /**
     * 返回值，若为 null 则返回其默认值
     *
     * @param T
     * @param value
     * @param def
     * @return
     */
    @JvmStatic
    fun <T> getOrDefaultStrict(value: T, def: T): T {
        return if (value != null) value else def
    }

    /**
     * 获取列表中的下一个元素，若 forward 为 true 则下标加 1，
     * 若为 false 则下标减 1
     *
     * @param T
     * @param given
     * @param list
     * @param forward
     * @return
     */
    @JvmStatic
    fun <T> getNext(given: T, list: MutableList<T>, forward: Boolean): T? {
        if (given == null && list.isEmpty()) return null
        val base: Any = (if (given != null) given else list.get(0))!!
        val array: kotlin.Array<T> =
            Array.newInstance(base.javaClass, list.size) as kotlin.Array<T>
        for (i in 0..<list.size) Array.set(array, i, list.get(i))
        return getNext<T>(given, array, forward)
    }

    /**
     * 获取列表中的下一个元素，若 forward 为 true 则下标加 1，
     * 若为 false 则下标减 1
     *
     * @param T
     * @param given
     * @param array
     * @param forward
     * @return
     */
    @JvmStatic
    fun <T> getNext(given: T, array: kotlin.Array<T>, forward: Boolean): T? {
        if (array.size == 0) return null
        var index: Int = 0
        for (i in array.indices) {
            val element: T = array[i]
            if (element == given) {
                index = i
                break
            }
        }
        if (index != -1) {
            val nextIndex: Int = index + (if (forward) 1 else -1)
            // Return the first slot if reached the end, or the last if vice versa
            return if (nextIndex >= array.size) array[0] else if (nextIndex < 0) array[array.size - 1] else array[nextIndex]
        }
        return null
    }

    /**
     * 将字符串列表转换为字符串数组
     *
     * @param array
     * @return
     */
    @JvmStatic
    fun toArray(array: MutableCollection<String>?): kotlin.Array<String> {
        return if (array == null) emptyArray() else array.toTypedArray()
    }

    /**
     * 从数组创建新的可修改 ArrayList
     *
     * @param T
     * @param array
     * @return
     */
    @JvmStatic
    fun <T> toList(vararg array: T): ArrayList<T> {
        return if (array == null) ArrayList() else ArrayList(Arrays.asList(*array))
    }

    /**
     * 将 [Iterable] 转换为 [List]
     *
     * @param T
     * @param it 可迭代对象
     * @return 新列表
     */
    @JvmStatic
    fun <T> toList(it: Iterable<T>): MutableList<T> {
        val list: MutableList<T> = ArrayList()
        if (it != null) it.forEach({ el ->
            if (el != null) list.add(el)
        })
        return list
    }

    /**
     * 反转数组中的元素
     *
     * @param T
     * @param array
     * @return
     */
    @JvmStatic
    fun <T> reverse(array: kotlin.Array<T>): kotlin.Array<T>? {
        if (array == null) return null
        var i: Int = 0
        var j: Int = array.size - 1
        while (j > i) {
            val tmp: T = array[j]
            array[j] = array[i]
            array[i] = tmp
            j--
            i++
        }
        return array
    }

    /**
     * 返回包含给定首个键值对的新 HashMap
     *
     * @param A
     * @param B
     * @param firstKey
     * @param firstValue
     * @return
     */
    @JvmStatic
    fun <A, B> newHashMap(firstKey: A, firstValue: B): MutableMap<A, B> {
        val map: MutableMap<A, B> = HashMap()
        map.put(firstKey, firstValue)
        return map
    }

    /**
     * 创建包含单个键值对的新 [HashMap]。
     *
     * @param A        键的类型。
     * @param B        值的类型。
     * @param firstKey   第一个条目的键。
     * @param firstValue 第一个条目的值。
     * @param secondKey
     * @param secondValue
     * @return 包含指定键值对的新 [HashMap]。
     */
    @JvmStatic
    fun <A, B> newHashMap(firstKey: A, firstValue: B, secondKey: A, secondValue: B): MutableMap<A, B> {
        val map: MutableMap<A, B> = HashMap()
        map.put(firstKey, firstValue)
        map.put(secondKey, secondValue)
        return map
    }

    /**
     * 创建包含单个键值对的新 [HashMap]。
     *
     * @param A        键的类型。
     * @param B        值的类型。
     * @param firstKey   第一个条目的键。
     * @param firstValue 第一个条目的值。
     * @param secondKey
     * @param secondValue
     * @param thirdKey
     * @param thirdValue
     * @return 包含指定键值对的新 [HashMap]。
     */
    @JvmStatic
    fun <A, B> newHashMap(
        firstKey: A,
        firstValue: B,
        secondKey: A,
        secondValue: B,
        thirdKey: A,
        thirdValue: B
    ): MutableMap<A, B> {
        val map: MutableMap<A, B> = HashMap()
        map.put(firstKey, firstValue)
        map.put(secondKey, secondValue)
        map.put(thirdKey, thirdValue)
        return map
    }

    /**
     * 创建包含单个键值对的新 [HashMap]。
     *
     * @param A        键的类型。
     * @param B        值的类型。
     * @param firstKey   第一个条目的键。
     * @param firstValue 第一个条目的值。
     * @param secondKey
     * @param secondValue
     * @param thirdKey
     * @param thirdValue
     * @param forthKey
     * @param forthValue
     * @return 包含指定键值对的新 [HashMap]。
     */
    @JvmStatic
    fun <A, B> newHashMap(
        firstKey: A,
        firstValue: B,
        secondKey: A,
        secondValue: B,
        thirdKey: A,
        thirdValue: B,
        forthKey: A,
        forthValue: B
    ): MutableMap<A, B> {
        val map: MutableMap<A, B> = HashMap()
        map.put(firstKey, firstValue)
        map.put(secondKey, secondValue)
        map.put(thirdKey, thirdValue)
        map.put(forthKey, forthValue)
        return map
    }

    /**
     * 创建新的 HashSet
     *
     * @param T
     * @param keys
     * @return
     */
    @JvmStatic
    fun <T> newSet(vararg keys: T): MutableSet<T> {
        return HashSet(Arrays.asList(*keys))
    }

    /**
     * 创建新的可变 ArrayList（若调用 Arrays.asList 则不可修改）
     *
     * @param T
     * @param keys
     * @return
     */
    @JvmStatic
    fun <T> newList(vararg keys: T): MutableList<T> {
        val list: MutableList<T> = ArrayList()
        Collections.addAll(list, *keys)
        return list
    }

    /**
     * 返回按值排序的映射（数字即从小到大）
     *
     * @param map
     * @return
     */
    @JvmStatic
    fun sortByValue(map: MutableMap<String, Int>): MutableMap<String, Int> {
        val list: MutableList<Map.Entry<String, Int>> = LinkedList(map.entries)
        list.sortWith(compareBy { it.value })
        val sortedMap: MutableMap<String, Int> = LinkedHashMap()
        for (entry in list) sortedMap.put(entry.key, entry.value)
        return sortedMap
    }

    // ------------------------------------------------------------------------------------------------------------
    // Scheduling
    // ------------------------------------------------------------------------------------------------------------
    private lateinit var foliaScheduler: Any
    private lateinit var runAtFixedRate: Method
    private lateinit var runDelayed: Method
    private lateinit var execute: Method
    private lateinit var cancel: Method
    private lateinit var cancelTasks: Method

    init {
        if (Remain.isFolia()) {
            foliaScheduler =
                ReflectionUtil.invoke("getGlobalRegionScheduler", Bukkit.getServer())
            runAtFixedRate = ReflectionUtil.getMethod(
                foliaScheduler.javaClass,
                "runAtFixedRate",
                Plugin::class.java,
                Consumer::class.java,
                Long::class.javaPrimitiveType!!,
                Long::class.javaPrimitiveType!!
            )!!
            execute = ReflectionUtil.getMethod(
                foliaScheduler.javaClass,
                "run",
                Plugin::class.java,
                Consumer::class.java
            )!!
            runDelayed = ReflectionUtil.getMethod(
                foliaScheduler.javaClass,
                "runDelayed",
                Plugin::class.java,
                Consumer::class.java,
                Long::class.javaPrimitiveType!!
            )!!
            cancelTasks = ReflectionUtil.getMethod(
                foliaScheduler.javaClass,
                "cancelTasks",
                Plugin::class.java
            )!!
            cancel = ReflectionUtil.getMethod(
                ReflectionUtil.lookupClass<Any>("io.papermc.paper.threadedregions.scheduler.ScheduledTask"),
                "cancel"
            )!!
        }
    }

    /**
     * 尝试取消所有任务
     */
    @JvmStatic
    fun cancelTasks() {
        if (Remain.isFolia()) ReflectionUtil.invoke(
            cancelTasks,
            foliaScheduler,
            SimplePlugin.getInstance()
        )
        else Bukkit.getScheduler().cancelTasks(SimplePlugin.getInstance())
    }

    /**
     * 若插件已正确启用则运行任务
     *
     * @param task 该任务
     * @return 该任务，若失败则为 null
     */
    @JvmStatic
    fun runLater(task: Runnable): SimpleTask? {
        return runLater(1, task)
    }

    /**
     * 即使插件因某种原因被禁用也运行任务。
     *
     * @param delayTicks
     * @param runnable
     * @return 该任务，若失败则为 null
     */
    @JvmStatic
    fun runLater(delayTicks: Int, runnable: Runnable): SimpleTask? {
        if (runIfDisabled(runnable)) return null
        if (Remain.isFolia()) {
            val taskHandle: Any
            if (delayTicks == 0) taskHandle = ReflectionUtil.invoke(
                execute,
                foliaScheduler,
                SimplePlugin.getInstance(),
                Consumer<Any> { runnable.run() })
            else taskHandle = ReflectionUtil.invoke(
                runDelayed,
                foliaScheduler,
                SimplePlugin.getInstance(),
                Consumer<Any> { runnable.run() },
                delayTicks)
            return SimpleTask.fromFolia(cancel, taskHandle)
        }
        try {
            val task: BukkitTask
            if (runnable is BukkitRunnable) task =
                (runnable as BukkitRunnable).runTaskLater(SimplePlugin.getInstance(), delayTicks.toLong())
            else task = Bukkit.getScheduler().runTaskLater(SimplePlugin.getInstance(), runnable, delayTicks.toLong())
            val simpleTask: SimpleTask = SimpleTask.fromBukkit(task)
            if (runnable is SimpleRunnable) (runnable as SimpleRunnable).setupTask(simpleTask)
            return simpleTask
        } catch (err: NoSuchMethodError) {
            return SimpleTask.fromBukkit(
                Bukkit.getScheduler().scheduleSyncDelayedTask(SimplePlugin.getInstance(), runnable, delayTicks.toLong()), false
            )
        }
    }

    /**
     * 即使插件因某种原因被禁用也异步运行任务。
     *
     * 安排在下一个 tick 运行。
     *
     * @param task
     * @return
     */
    @JvmStatic
    fun runAsync(task: Runnable): SimpleTask? {
        return runLaterAsync(0, task)
    }

    /**
     * 即使插件因某种原因被禁用也异步运行任务。
     *
     * @param delayTicks
     * @param runnable
     * @return 该任务，若失败则为 null
     */
    @JvmStatic
    fun runLaterAsync(delayTicks: Int, runnable: Runnable): SimpleTask? {
        if (runIfDisabled(runnable)) return null
        if (Remain.isFolia()) {
            val taskHandle: Any
            if (delayTicks == 0) taskHandle = ReflectionUtil.invoke(
                execute,
                foliaScheduler,
                SimplePlugin.getInstance(),
                Consumer<Any> { runnable.run() })
            else taskHandle = ReflectionUtil.invoke(
                runDelayed,
                foliaScheduler,
                SimplePlugin.getInstance(),
                Consumer<Any> { runnable.run() },
                delayTicks)
            return SimpleTask.fromFolia(cancel, taskHandle)
        }
        try {
            val task: BukkitTask
            if (runnable is BukkitRunnable) task =
                (runnable as BukkitRunnable).runTaskLaterAsynchronously(SimplePlugin.getInstance(), delayTicks.toLong())
            else task =
                Bukkit.getScheduler().runTaskLaterAsynchronously(SimplePlugin.getInstance(), runnable, delayTicks.toLong())
            val simpleTask: SimpleTask = SimpleTask.fromBukkit(task)
            if (runnable is SimpleRunnable) (runnable as SimpleRunnable).setupTask(simpleTask)
            return simpleTask
        } catch (err: NoSuchMethodError) {
            return SimpleTask.fromBukkit(
                Bukkit.getScheduler().scheduleAsyncDelayedTask(SimplePlugin.getInstance(), runnable, delayTicks.toLong()), true
            )
        }
    }

    /**
     * 即使插件被禁用也运行任务计时器。
     *
     * @param repeatTicks 每次执行之间的延迟
     * @param task        该任务
     * @return Bukkit 任务，若失败则为 null
     */
    @JvmStatic
    fun runTimer(repeatTicks: Int, task: Runnable): SimpleTask? {
        return runTimer(0, repeatTicks, task)
    }

    /**
     * 即使插件被禁用也运行任务计时器。
     *
     * @param delayTicks  首次运行前的延迟
     * @param repeatTicks 每次运行之间的延迟
     * @param runnable        该任务
     * @return Bukkit 任务，若出错则为 null
     */
    @JvmStatic
    fun runTimer(delayTicks: Int, repeatTicks: Int, runnable: Runnable): SimpleTask? {
        if (runIfDisabled(runnable)) return null
        if (Remain.isFolia()) {
            val taskHandle: Any = ReflectionUtil.invoke(
                runAtFixedRate,
                foliaScheduler,
                SimplePlugin.getInstance(),
                Consumer<Any> { runnable.run() },
                Math.max(1, delayTicks),
                repeatTicks)
            return SimpleTask.fromFolia(cancel, taskHandle)
        }
        try {
            val task: BukkitTask
            if (runnable is BukkitRunnable) task =
                (runnable as BukkitRunnable).runTaskTimer(SimplePlugin.getInstance(), delayTicks.toLong(), repeatTicks.toLong())
            else task =
                Bukkit.getScheduler().runTaskTimer(SimplePlugin.getInstance(), runnable, delayTicks.toLong(), repeatTicks.toLong())
            val simpleTask: SimpleTask = SimpleTask.fromBukkit(task)
            if (runnable is SimpleRunnable) (runnable as SimpleRunnable).setupTask(simpleTask)
            return simpleTask
        } catch (err: NoSuchMethodError) {
            return SimpleTask.fromBukkit(
                Bukkit.getScheduler()
                    .scheduleSyncRepeatingTask(SimplePlugin.getInstance(), runnable, delayTicks.toLong(), repeatTicks.toLong()), false
            )
        }
    }

    /**
     * 即使插件被禁用也异步运行任务计时器。
     *
     * @param repeatTicks
     * @param task
     * @return
     */
    @JvmStatic
    fun runTimerAsync(repeatTicks: Int, task: Runnable): SimpleTask? {
        return runTimerAsync(0, repeatTicks, task)
    }

    /**
     * 即使插件被禁用也异步运行任务计时器。
     *
     * @param delayTicks
     * @param repeatTicks
     * @param runnable
     * @return
     */
    @JvmStatic
    fun runTimerAsync(delayTicks: Int, repeatTicks: Int, runnable: Runnable): SimpleTask? {
        if (runIfDisabled(runnable)) return null
        if (Remain.isFolia()) {
            val taskHandle: Any = ReflectionUtil.invoke(
                runAtFixedRate,
                foliaScheduler,
                SimplePlugin.getInstance(),
                Consumer<Any> { runnable.run() },
                Math.max(1, delayTicks),
                repeatTicks)
            return SimpleTask.fromFolia(cancel, taskHandle)
        }
        try {
            val task: BukkitTask
            if (runnable is BukkitRunnable) task = (runnable as BukkitRunnable).runTaskTimerAsynchronously(
                SimplePlugin.getInstance(),
                delayTicks.toLong(),
                repeatTicks.toLong()
            )
            else task = Bukkit.getScheduler()
                .runTaskTimerAsynchronously(SimplePlugin.getInstance(), runnable, delayTicks.toLong(), repeatTicks.toLong())
            val simplTask: SimpleTask = SimpleTask.fromBukkit(task)
            if (runnable is SimpleRunnable) (runnable as SimpleRunnable).setupTask(simplTask)
            return simplTask
        } catch (err: NoSuchMethodError) {
            return SimpleTask.fromBukkit(
                Bukkit.getScheduler()
                    .scheduleAsyncRepeatingTask(SimplePlugin.getInstance(), runnable, delayTicks.toLong(), repeatTicks.toLong()), true
            )
        }
    }

    // Check our plugin instance if it's enabled
    // In case it is disabled, just runs the task and returns true
    // Otherwise we return false and the task will be run correctly in Bukkit scheduler
    // This is fail-safe to critical save-on-exit operations in case our plugin is improperly reloaded (PlugMan) or malfunctions
    private fun runIfDisabled(run: Runnable): Boolean {
        if (!SimplePlugin.getInstance().isEnabled()) {
            run.run()
            return true
        }
        return false
    }

    /**
     * 在 Bukkit 中调用事件，并返回它是否成功经过管道触发
     * （未被取消）
     *
     * @param event 该事件
     * @return 若事件未被取消则返回 true
     */
    @JvmStatic
    fun callEvent(event: Event): Boolean {
        Bukkit.getPluginManager().callEvent(event)
        return if (event is Cancellable) !(event as Cancellable).isCancelled() else true
    }

    /**
     * 以我们实例身份注册事件的便捷方法
     *
     * @param listener
     */
    @JvmStatic
    fun registerEvents(listener: Listener) {
        Bukkit.getPluginManager().registerEvents(listener, SimplePlugin.getInstance())
    }

    // ------------------------------------------------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 解析 Bukkit [MemorySection] 中的内部 Map
     *
     * @param mapOrSection
     * @return
     */
    @JvmStatic
    fun getMapFromSection(mapOrSection: Any): MutableMap<String, Any> {
        var mapOrSection: Any = mapOrSection
        if (mapOrSection == null) {
            throw NullPointerException("mapOrSection is marked non-null but is null")
        }
        mapOrSection = Remain.getRootOfSectionPathData(mapOrSection)
        val map: MutableMap<String, Any>? =
            if (mapOrSection is ConfigSection) (mapOrSection as ConfigSection).getValues(false) else if (mapOrSection is Map<*, *>) mapOrSection as MutableMap<String, Any> else if (mapOrSection is MemorySection) ReflectionUtil.getFieldContent(
                mapOrSection,
                "map"
            ) else null
        Valid.checkNotNull(
            map,
            "Unexpected " + mapOrSection.javaClass
                .getSimpleName() + " \'" + mapOrSection + "\'. Must be Map or MemorySection! (Do not just send config name here, but the actual section with get(\'section\'))"
        )
        val copy: MutableMap<String, Any> = LinkedHashMap()
        for (entry in map!!.entries) {
            val key: String = entry.key
            val value: Any = entry.value
            copy.put(key, Remain.getRootOfSectionPathData(value))
        }
        return copy
    }

    /**
     * 若域名可达则返回 true。本方法会阻塞。
     *
     * @param url
     * @param timeout
     * @return
     */
    @JvmStatic
    fun isDomainReachable(url: String, timeout: Int): Boolean {
        var url: String = url
        url = url.replaceFirst("^https", "http")
        try {
            val c: HttpURLConnection = URL(url).openConnection() as HttpURLConnection
            c.setConnectTimeout(timeout)
            c.setReadTimeout(timeout)
            c.setRequestMethod("HEAD")
            val responseCode: Int = c.getResponseCode()
            return 200 <= responseCode && responseCode <= 399
        } catch (exception: IOException) {
            return false
        }
    }

    /**
     * 受检的睡眠方法，来自 [Thread.sleep] 但无需 try-catch
     *
     * @param millis
     */
    @JvmStatic
    fun sleep(millis: Int) {
        try {
            Thread.sleep(millis.toLong())
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
    }

    /**
     * tell() 方法使用的消息前缀，默认为空
     */
    @JvmStatic
    fun getTellPrefix(): String {
        return tellPrefix
    }

    /**
     * log() 方法使用的日志前缀，默认为 [PluginName]
     */
    @JvmStatic
    fun getLogPrefix(): String {
        return logPrefix
    }
    }
    // ------------------------------------------------------------------------------------------------------------
    // Classes
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 将对象转换为字符串的简单接口
     *
     * @param T
     */
    fun interface Stringer<T> {
        /**
         * 将给定对象转换为字符串
         *
         * @param object
         * @return
         */
        fun toString(`object`: T): String
    }


    /**
     * 在类型之间转换的简单接口
     *
     * @param Old 要转换的初始类型
     * @param New 要转换到的最终类型
     */
    fun interface TypeConverter<Old, New> {
        /**
         * 将给定类型从 A 转换为 B
         *
         * @param value 旧值类型
         * @return 新值类型
         */
        fun convert(value: Old): New
    }


    /**
     * 将映射转换为列表的便捷类
     *
     * @param O
     * @param K
     * @param V
     */
    fun interface MapToListConverter<O, K, V> {
        /**
         * 将给定映射键值对转换为存于列表中的新类型
         *
         * @param key
         * @param value
         * @return
         */
        fun convert(key: K, value: V): O
    }


    /**
     * 在映射之间转换的便捷类
     *
     * @param A
     * @param B
     * @param C
     * @param D
     */
    interface MapToMapConverter<A, B, C, D> {
        /**
         * 将旧键类型转换为新类型
         *
         * @param key
         * @return
         */
        fun convertKey(key: A): C

        /**
         * 将旧值转换为新值类型
         *
         * @param value
         * @return
         */
        fun convertValue(value: B): D
    }


    /**
     * 代表计时聊天序列，用于检查正则表达式时
     * 统计耗时，
     * 若耗时过长则停止执行
     */
    class TimedCharSequence private constructor(message: CharSequence, futureTimestampLimit: Long) :
        CharSequence {
        /**
         * 计时的消息
         */
        private val message: CharSequence

        /**
         * 超时限制（毫秒）
         */
        private val futureTimestampLimit: Long

        /*
		 * Create a new timed message for the given message with a timeout in millis
		 */
        init {
            if (message == null) {
                throw NullPointerException("message is marked non-null but is null")
            }
            this.message = message
            this.futureTimestampLimit = futureTimestampLimit
        }

        /**
         * 获取给定下标的字符，
         * 若在构造之后调用太晚则抛错。
         */
        override fun get(index: Int): Char {
            // Temporarily disabled due to a rare condition upstream when we take this message
            // and run it in a runnable, then this is still being evaluated past limit and it fails
            //
            //if (System.currentTimeMillis() > futureTimestampLimit)
            //	throw new RegexTimeoutException(message, futureTimestampLimit);
            try {
                return this.message.get(index)
            } catch (ex: StringIndexOutOfBoundsException) {
                // Odd case: Java 8 seems to overflow for too-long unicode characters, security feature
                return ' '
            }
        }

        override val length: Int
            get() = this.message.length

        override fun subSequence(start: Int, end: Int): CharSequence {
            return TimedCharSequence(
                this.message.subSequence(start, end),
                this.futureTimestampLimit
            )
        }

        override fun toString(): String {
            return this.message.toString()
        }

        companion object {
            /**
             * 用 settings.yml 中的限制编译新的字符序列
             *
             * @param message
             * @return
             */
            @JvmStatic
            fun withSettingsLimit(message: CharSequence): TimedCharSequence {
                return TimedCharSequence(
                    message,
                    System.currentTimeMillis() + SimpleSettings.REGEX_TIMEOUT.toLong()
                )
            }
        }
    }
}
