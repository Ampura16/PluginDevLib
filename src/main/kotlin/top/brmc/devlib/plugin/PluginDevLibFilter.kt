package top.brmc.devlib.plugin

import java.io.PrintStream
import java.util.ArrayList
import java.util.logging.LogRecord
import org.apache.logging.log4j.Level
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Marker
import org.apache.logging.log4j.core.LogEvent
import org.apache.logging.log4j.core.LifeCycle.State
import org.apache.logging.log4j.core.Logger
import org.apache.logging.log4j.core.Filter.Result
import org.apache.logging.log4j.message.Message
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import top.brmc.devlib.Common
import top.brmc.devlib.command.SimpleCommandGroup
import java.util.logging.Filter

/**
 * 表示控制台过滤模块
 */
internal object PluginDevLibFilter {
    /**
     * 我们应过滤的消息，插件作者可以在 [SimplePlugin] 中自定义
     */
    private var MESSAGES_TO_FILTER: MutableList<String> = ArrayList()

    /**
     * 开始过滤控制台
     */
    @JvmStatic
    fun inject() {
        // Set filter for System out
        System.setOut(FilterSystem())
        // Set filter for Bukkit
        val filter: FilterLegacy = FilterLegacy()
        for (plugin in Bukkit.getPluginManager().getPlugins()) plugin.getLogger().setFilter(filter)
        Bukkit.getLogger().setFilter(filter)
        // Set Log4j filter
        try {
            FilterLog4j.inject()
        } catch (t: Throwable) {
        }
        // Ignore for legacy MC
    }

    /*
	 * Return true if the message is filtered
	 */
    @JvmStatic
    fun isFiltered(message: String): Boolean {
        var message: String = message
        if (message == null || message.isEmpty()) return false
        // Replace & color codes
        for (color in ChatColor.values()) {
            message = message.replace("&" + color.getChar(), "")
            message = message.replace(color.toString(), "")
        }
        // Log4j2 exploit
        if (message.contains("\${jndi:ldap:")) return true
        // Filter a warning since we've already patched this with NashornPlus extension
        if (message.equals("Warning: Nashorn engine is planned to be removed from a future JDK release")) return true
        // One less spammy message for server owners
        if (message.endsWith("which is not a depend, softdepend or loadbefore of this plugin.")) return true
        // Disable some annoying hikaripool or discordsrv messages
        if (message.contains("HikariPool-1 - Starting...") || message.contains("HikariPool-1 - Start completed.") || message.contains(
                "[DiscordSRV] [JDA] Login Successful!"
            ) || message.contains("[DiscordSRV] [JDA] Connected to WebSocket")
        ) return true
        val hasInstance: Boolean = SimplePlugin.hasInstance()
        // Workaround for Spigot/Paper not removing [Not Secure] console misinformation
        // The only thing that is insecure is Microsoft itself from it not being able to read your messages
        if (hasInstance && SimplePlugin.getInstance().filterInsecureChat() && message.trim()
                .startsWith("[Not Secure] ")
        ) {
            message = message.replace("[Not Secure] ", "")
            // Color support
            if (Bukkit.getConsoleSender() != null) Bukkit.getConsoleSender().sendMessage(Common.colorize(message))
            else System.out.println(message)
            return true
        }
        message = message.lowercase()
        // Only filter this after plugin has been fully enabled
        val mainCommand: SimpleCommandGroup? = SimplePlugin.getInstance().getMainCommand()
        if (hasInstance && mainCommand != null) {
            // Filter inbuilt PluginDevLib or ChatControl commands
            if (message.contains(
                    "issued server command: /" + mainCommand.getLabel() + " internal"
                ) || message.contains("issued server command: /#flp")
            ) return true
            // Filter user-defined commands
            if (SimplePlugin.hasInstance()) for (filter in SimplePlugin.getInstance().getConsoleFilter()) {
                var filter: String = filter
                filter = filter.lowercase()
                if (message.startsWith(filter) || message.contains(filter)) return true
            }
        }
        return false
    }

    /**
     * 我们应过滤的消息，插件作者可以在 [SimplePlugin] 中自定义
     */
    @JvmStatic
    fun setMESSAGES_TO_FILTER(MESSAGES_TO_FILTER: MutableList<String>) {
        PluginDevLibFilter.MESSAGES_TO_FILTER = MESSAGES_TO_FILTER
    }
}

/**
 * 旧的 Bukkit 过滤器
 */
internal class FilterLegacy : Filter {
    override fun isLoggable(record: LogRecord): Boolean {
        val message: String = record.getMessage()
        return !PluginDevLibFilter.isFiltered(message)
    }
}

/**
 * System out 过滤器
 */
internal class FilterSystem : PrintStream(System.out) {
    override fun println(x: Any) {
        if (x != null && !PluginDevLibFilter.isFiltered(x.toString())) super.println(x)
    }

    override fun println(x: String) {
        if (x != null && !PluginDevLibFilter.isFiltered(x)) super.println(x)
    }
}

/**
 * 新的 Log4j 过滤器
 */
internal class FilterLog4j : org.apache.logging.log4j.core.Filter {
    override fun filter(record: LogEvent): Result? {
        return this.checkMessage(record.getMessage().getFormattedMessage())
    }

    override fun filter(arg0: Logger, arg1: Level, arg2: Marker, message: String, vararg arg4: Any): Result? {
        return this.checkMessage(message)
    }

    override fun filter(arg0: Logger, arg1: Level, arg2: Marker, message: Any, arg4: Throwable): Result? {
        return this.checkMessage(message.toString())
    }

    override fun filter(arg0: Logger, arg1: Level, arg2: Marker, message: Message, arg4: Throwable): Result? {
        return this.checkMessage(message.getFormattedMessage())
    }

    /*
	 * Return if the message should be filtered
	 */
    private fun checkMessage(message: String): Result? {
        return if (PluginDevLibFilter.isFiltered(message)) Result.DENY else Result.NEUTRAL
    }

    /* ------------------------------------------------------------ */ /* Implementation required methods */ /* ------------------------------------------------------------ */
    override fun getOnMatch(): Result? {
        return Result.NEUTRAL
    }

    override fun getOnMismatch(): Result? {
        return Result.NEUTRAL
    }

    override fun getState(): State? {
        try {
            return State.STARTED
        } catch (t: Throwable) {
            return null
        }
    }

    override fun initialize() {
    }

    override fun isStarted(): Boolean {
        return true
    }

    override fun isStopped(): Boolean {
        return false
    }

    override fun start() {
    }

    override fun stop() {
    }

    override fun filter(arg0: Logger, arg1: Level, arg2: Marker, arg3: String, arg4: Any): Result? {
        return null
    }

    override fun filter(arg0: Logger, arg1: Level, arg2: Marker, arg3: String, arg4: Any, arg5: Any): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any
    ): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any,
        arg7: Any
    ): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any,
        arg7: Any,
        arg8: Any
    ): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any,
        arg7: Any,
        arg8: Any,
        arg9: Any
    ): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any,
        arg7: Any,
        arg8: Any,
        arg9: Any,
        arg10: Any
    ): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any,
        arg7: Any,
        arg8: Any,
        arg9: Any,
        arg10: Any,
        arg11: Any
    ): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any,
        arg7: Any,
        arg8: Any,
        arg9: Any,
        arg10: Any,
        arg11: Any,
        arg12: Any
    ): Result? {
        return null
    }

    override fun filter(
        arg0: Logger,
        arg1: Level,
        arg2: Marker,
        arg3: String,
        arg4: Any,
        arg5: Any,
        arg6: Any,
        arg7: Any,
        arg8: Any,
        arg9: Any,
        arg10: Any,
        arg11: Any,
        arg12: Any,
        arg13: Any
    ): Result? {
        return null
    }

    companion object {
        /*
	 * Starts logging for this filter
	 */
        @JvmStatic
        fun inject() {
            try {
                (LogManager.getRootLogger() as Logger).addFilter(FilterLog4j())
            } catch (ex: Throwable) {
            }
            // Unsupported
        }
    }
}
