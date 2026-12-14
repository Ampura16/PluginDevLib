package top.brmc.devlib.model

import java.util.Arrays
import java.util.Collections
import java.util.concurrent.TimeUnit
import java.util.function.Function
import java.util.regex.Matcher
import java.util.regex.Pattern
import org.bukkit.ChatColor
import org.bukkit.command.CommandSender
import org.bukkit.command.ConsoleCommandSender
import org.bukkit.entity.Player
import top.brmc.devlib.Common
import top.brmc.devlib.GeoAPI
import top.brmc.devlib.GeoAPI.GeoResponse
import top.brmc.devlib.Messenger
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.TimeUtil
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.collection.expiringmap.ExpiringMap
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 替换消息中变量的简单引擎。
 */
object Variables {
    /**
     * 用于查找单个 [syntax_name] 变量的模式。
     */
    @JvmField
    val MESSAGE_VARIABLE_PATTERN: Pattern = Pattern.compile("[\\[]([^\\[\\]]+)[\\]]")

    /**
     * 用于查找简单 %syntax% 占位符的模式。
     */
    @JvmField
    val VARIABLE_PATTERN: Pattern = Pattern.compile("[%]([^%]+)[%]")

    /**
     * 用于查找简单 {syntax} 占位符的模式。
     */
    @JvmField
    val BRACKET_VARIABLE_PATTERN: Pattern = Pattern.compile("[{]([^{}]+)[}]")

    /**
     * 用于查找以 %rel_% 开头的简单 %syntax% 占位符的模式（用于 PlaceholderAPI）
     */
    @JvmField
    val REL_VARIABLE_PATTERN: Pattern = Pattern.compile("[%](rel_)([^%]+)[%]")

    /**
     * 用于查找以 {rel_} 开头的简单 {syntax} 占位符的模式（用于 PlaceholderAPI）
     */
    @JvmField
    val BRACKET_REL_VARIABLE_PATTERN: Pattern = Pattern.compile("[({)](rel_)([^}]+)[(})]")

    /**
     * 玩家 - [原始消息 - 翻译后的消息]
     */
    private val cache: MutableMap<String, MutableMap<String, String>> =
        ExpiringMap.builder().expiration(500, TimeUnit.MILLISECONDS).build()

    // ------------------------------------------------------------------------------------------------------------
    // Custom variables
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 由你或其他插件添加到 PluginDevLib 的变量
     *
     * 传入一个命令发送者（可能是也可能不是玩家），输出替换后的字符串。
     * 变量名（键）会自动用 {} 括号包围
     */
    private val customVariables: StrictMap<String, Function<CommandSender, String>> = StrictMap()

    /**
     * 由你或其他插件添加到 PluginDevLib 的变量
     *
     * 用于根据内容动态替换变量，类似
     * PlaceholderAPI。
     *
     * 我们也接入了 PlaceholderAPI，不过从那里调用时，
     * 你需要在所有变量前加上插件的前缀。
     */
    private val customExpansions: StrictList<SimpleExpansion> = StrictList()

    /**
     * 返回给定键对应的变量，它是一个针对玩家替换自身的函数。
     * 如果不存在该键对应的变量则返回 null。
     * @param key
     *
     * @return
     */
    @JvmStatic
    fun getVariable(key: String): Function<CommandSender, String>? {
        return customVariables.get(key)
    }

    /**
     * 注册新变量。变量会在 {} 块中查找，因此如果你给出的变量名
     * 是 player_health，它就是 {player_health}。该函数接收一个命令发送者（可以是玩家），
     * 并输出变量值。
     *
     * 请注意，我们会在 PlaceholderAPI 和 Javascript 变量之后再替换你的变量
     *
     * @param variable
     * @param replacer
     */
    @JvmStatic
    fun addVariable(variable: String, replacer: Function<CommandSender, String>) {
        customVariables.override(variable, replacer)
    }

    /**
     * 移除已有变量，这里只填名称、不带括号，例如 player_name 而不是 {player_name}
     * 变量不存在时会失败
     *
     * @param variable
     */
    @JvmStatic
    fun removeVariable(variable: String) {
        customVariables.remove(variable)
    }

    /**
     * 检查给定变量是否存在。警告：这里只填名称、不带括号，
     * 例如 player_name 而不是 {player_name}
     *
     * @param variable
     * @return
     */
    @JvmStatic
    fun hasVariable(variable: String): Boolean {
        return customVariables.containsKey(variable)
    }

    /**
     * 返回当前已加载的所有扩展的不可变列表
     *
     * @return
     */
    @JvmStatic
    fun getExpansions(): MutableList<SimpleExpansion> {
        return Collections.unmodifiableList(customExpansions.getSource())
    }

    /**
     * 注册新扩展（若尚未注册）
     *
     * @param expansion
     */
    @JvmStatic
    fun addExpansion(expansion: SimpleExpansion) {
        customExpansions.addIfNotExist(expansion)
    }

    /**
     * 注销扩展（若已注册）
     *
     * @param expansion
     */
    @JvmStatic
    fun removeExpansion(expansion: SimpleExpansion) {
        customExpansions.remove(expansion)
    }

    /**
     * 若扩展已注册则返回 true
     *
     * @param expansion
     * @return
     */
    @JvmStatic
    fun hasExpansion(expansion: SimpleExpansion): Boolean {
        return customExpansions.contains(expansion)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Replacing
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 替换消息中的变量，使用消息发送者作为对象来替换
     * 与玩家相关的占位符。
     *
     * 我们也支持 PlaceholderAPI 和 MVdWPlaceholderAPI（仅当发送者是 Player 时）。
     *
     * @param message
     * @param sender
     * @return
     */
    @JvmStatic
    fun replace(message: String, sender: CommandSender?): String {
        return replace(message, sender, null)
    }

    /**
     * 替换消息中的变量，使用消息发送者作为对象来替换
     * 与玩家相关的占位符。
     *
     * 我们也支持 PlaceholderAPI 和 MVdWPlaceholderAPI（仅当发送者是 Player 时）。
     *
     * @param message
     * @param sender
     * @param replacements
     * @return
     */
    @JvmStatic
    fun replace(message: String, sender: CommandSender?, replacements: MutableMap<String, Any>?): String {
        return replace(message, sender, replacements, true)
    }

    /**
     * 替换消息中的变量，使用消息发送者作为对象来替换
     * 与玩家相关的占位符。
     *
     * 我们也支持 PlaceholderAPI 和 MVdWPlaceholderAPI（仅当发送者是 Player 时）。
     *
     * @param message
     * @param sender
     * @param replacements
     * @param colorize
     * @return
     */
    @JvmStatic
    fun replace(
        message: String,
        sender: CommandSender?,
        replacements: MutableMap<String, Any>?,
        colorize: Boolean
    ): String {
        return replace(message, sender, replacements, colorize, true)
    }

    /**
     * 替换消息中的变量，使用消息发送者作为对象来替换
     * 与玩家相关的占位符。
     *
     * 我们也支持 PlaceholderAPI 和 MVdWPlaceholderAPI（仅当发送者是 Player 时）。
     *
     * @param message
     * @param sender
     * @param replacements
     * @param colorize
     * @param replaceScript
     * @return
     */
    @JvmStatic
    fun replace(
        message: String,
        sender: CommandSender?,
        replacements: MutableMap<String, Any>?,
        colorize: Boolean,
        replaceScript: Boolean
    ): String {
        var message: String = message
        if (message == null || message.isEmpty() || message.equals("none")) return ""

        val original: String = message
        val senderIsPlayer: Boolean = sender is Player

        if (senderIsPlayer) {
            // Already cached ? Return.

            val cached: MutableMap<String, String>? =
                cache.get((sender as Player).getName())
            val cachedVar: String? = if (cached != null) cached.get(message) else null

            if (cachedVar != null && !cachedVar.contains("flpm_") && !cachedVar.contains("flps_")) return cachedVar
        }

        // PlaceholderAPI and MVdWPlaceholderAPI
        if (senderIsPlayer) message = HookManager.replacePlaceholders(sender as Player, message)
        else if (sender is DiscordSender) message =
            HookManager.replacePlaceholders((sender as DiscordSender).getOfflinePlayer(), message)

        // Replace hard variables
        message = replaceHardVariables0(
            sender,
            message,
            VARIABLE_PATTERN.matcher(message)
        )
        message = replaceHardVariables0(
            sender,
            message,
            BRACKET_VARIABLE_PATTERN.matcher(message)
        )
        message = Messenger.replacePrefixes(message)

        // Custom placeholders
        if (replaceScript) message =
            replaceJavascriptVariables0(message, sender, replacements)

        // Replace custom variables last to avoid replacing variables in them for security
        if (replacements != null && !replacements.isEmpty()) message = Replacer.replaceArray(message, replacements)

        if (!message.startsWith("[JSON]") && colorize) message = Common.colorize(message)

        if (senderIsPlayer) {
            val senderName = (sender as Player).getName()
            val map: MutableMap<String, String>? = cache.get(senderName)

            if (map != null) map.put(original, message)
            else cache.put(senderName, Common.newHashMap(original, message))
        }

        return message
    }

    /*
	 * Replaces JavaScript variables in the message
	 */
    private fun replaceJavascriptVariables0(
        message: String,
        sender: CommandSender?,
        replacements: MutableMap<String, Any>?
    ): String {
        var message: String = message
        message = replaceJavascriptVariables0(
            message,
            sender,
            replacements,
            VARIABLE_PATTERN.matcher(message)
        )
        message = replaceJavascriptVariables0(
            message,
            sender,
            replacements,
            BRACKET_VARIABLE_PATTERN.matcher(message)
        )

        return message
    }

    private fun replaceJavascriptVariables0(
        message: String,
        sender: CommandSender?,
        replacements: MutableMap<String, Any>?,
        matcher: Matcher
    ): String {
        var message: String = message
        while (matcher.find()) {
            val variableKey: String = matcher.group()

            // Find the variable key without []
            val variable: Variable? = Variable.findVariable(variableKey.substring(1, variableKey.length - 1))

            if (variable != null && variable.getType() === Variable.Type.FORMAT) {
                var plain: String = variable.buildPlain(sender, replacements)

                // And we remove the white prefix that is by default added in every component
                if (plain.startsWith(ChatColor.COLOR_CHAR + "f" + ChatColor.COLOR_CHAR + "f")) plain =
                    plain.substring(4)

                message = message.replace(variableKey, plain)
            }
        }

        return message
    }

    private fun replaceHardVariables0(sender: CommandSender?, message: String, matcher: Matcher): String {
        var message: String = message
        val player: Player? = if (sender is Player) sender as Player else null

        while (matcher.find()) {
            var variable: String = matcher.group(1)
            var frontSpace: Boolean = false
            var backSpace: Boolean = false

            if (variable.startsWith("+")) {
                variable = variable.substring(1)

                frontSpace = true
            }

            if (variable.endsWith("+")) {
                variable = variable.substring(0, variable.length - 1)

                backSpace = true
            }

            var value: String? = lookupVariable0(player, sender, variable)

            if (value != null) {
                val emptyColorless: Boolean = Common.stripColors(value).isEmpty()
                value = if (value.isEmpty()) "" else (if (frontSpace && !emptyColorless) " " else "") + Common.colorize(
                    value
                ) + (if (backSpace && !emptyColorless) " " else "")

                message = message.replace(matcher.group(), value)
            }
        }

        return message
    }

    /*
	 * Replaces the given variable with a few hardcoded within the plugin, see below
	 */
    private fun lookupVariable0(player: Player?, console: CommandSender?, variable: String): String? {
        var geoResponse: GeoResponse? = null

        if (player != null && Arrays.asList("country_code", "country_name", "region_name", "isp")
                .contains(variable)
        ) geoResponse = GeoAPI.getCountry(player.getAddress())

        if (console != null) {
            // Replace custom expansions

            for (expansion in customExpansions) {
                val value: String? = expansion.replacePlaceholders(console, variable)

                if (value != null) return value
            }

            // Replace custom variables
            val customReplacer: Function<CommandSender, String>? =
                customVariables.get(variable)

            if (customReplacer != null) return customReplacer.apply(console)
        }

        when (variable) {
            "server_name" -> return Remain.getServerName()
            "server_version" -> return MinecraftVersion.getFullVersion()
            "nms_version" -> return Remain.getNmsVersion()
            "timestamp", "date" -> return TimeUtil.getFormattedDate()
            "date_short" -> return TimeUtil.getFormattedDateShort()
            "date_month" -> return TimeUtil.getFormattedDateMonth()
            "chat_line" -> return Common.chatLine()
            "chat_line_smooth" -> return Common.chatLineSmooth()
            "town" -> return if (player == null) "" else HookManager.getTownName(player) ?: ""
            "nation" -> return if (player == null) "" else HookManager.getNation(player) ?: ""
            "faction" -> return if (player == null) "" else HookManager.getFaction(player) ?: ""

            "world" -> return if (player == null) "" else HookManager.getWorldAlias(player.getWorld())
            "health" -> return if (player == null) "" else formatHealth0(player) + ChatColor.RESET
            "location" -> return if (player == null) "" else Common.shortLocation(player.getLocation())
            "x" -> return if (player == null) "" else player.getLocation().getBlockX().toString()
            "y" -> return if (player == null) "" else player.getLocation().getBlockY().toString()
            "z" -> return if (player == null) "" else player.getLocation().getBlockZ().toString()

            "player", "player_name" -> {
                if (console == null) return null

                return if (player == null) Common.resolveSenderName(console) else player.getName()
            }

            "tab_name" -> return if (player == null) Common.resolveSenderName(console) else player.getPlayerListName()
            "display_name" -> return if (player == null) Common.resolveSenderName(console) else player.getDisplayName()
            "player_nick", "nick" -> return if (player == null) Common.resolveSenderName(console) else HookManager.getNickColored(
                player
            )

            "player_prefix", "pl_prefix" -> return if (player == null) "" else HookManager.getPlayerPrefix(player)
            "player_suffix", "pl_suffix" -> return if (player == null) "" else HookManager.getPlayerSuffix(player)
            "player_group", "pl_group" -> return if (player == null) "" else HookManager.getPlayerPermissionGroup(player)
            "player_primary_group", "pl_primary_group" -> return if (player == null) "" else HookManager.getPlayerPrimaryGroup(
                player
            )

            "ip_address", "pl_address" -> return if (player == null) "" else formatIp0(
                player
            )

            "player_vanished" -> return if (player == null) "false" else PlayerUtil.isVanished(player).toString()

            "country_code" -> return if (player == null) "" else geoResponse!!.getCountryCode()
            "country_name" -> return if (player == null) "" else geoResponse!!.getCountryName()
            "region_name" -> return if (player == null) "" else geoResponse!!.getRegionName()
            "isp" -> return if (player == null) "" else geoResponse!!.getIsp()

            "label" -> {
                val mainCommand = SimplePlugin.getInstance().getMainCommand()
                return if (mainCommand != null) mainCommand.getLabel() else SimpleLocalization.NONE
            }

            "sender_is_player" -> return if (player != null) "true" else "false"
            "sender_is_discord" -> return if (console is DiscordSender) "true" else "false"
            "sender_is_console" -> return if (console is ConsoleCommandSender) "true" else "false"
        }

        return null
    }

    /*
	 * Formats the {health} variable
	 */
    private fun formatHealth0(player: Player): String {
        val hp: Int = Remain.getHealth(player)

        return (if (hp > 10) ChatColor.DARK_GREEN else if (hp > 5) ChatColor.GOLD else ChatColor.RED).toString() + "" + hp
    }

    /*
	 * Formats the IP address variable for the player
	 */
    private fun formatIp0(player: Player): String {
        try {
            return player.getAddress().toString().split("\\:")[0]
        } catch (t: Throwable) {
            return if (player.getAddress() != null) player.getAddress().toString() else ""
        }
    }
}
