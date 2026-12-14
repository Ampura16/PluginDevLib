package top.brmc.devlib.settings

import java.text.DateFormat
import java.text.SimpleDateFormat
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.constants.FoConstants
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.debug.LagCatcher
import top.brmc.devlib.model.SpigotUpdater

/**
 * 典型插件主设置的简单实现，
 * 每个键都可以在任何地方以静态方式访问。
 *
 * 我们通常将此类用于 settings.yml 插件主配置。
 */
// Use for settings.yml
@SuppressWarnings("unused")
class SimpleSettings : YamlStaticConfig() {
    // --------------------------------------------------------------------
    // Loading
    // --------------------------------------------------------------------
    @Throws(Exception::class)
    protected override fun onLoad() {
        this.loadConfiguration(this.getSettingsFileName())
    }

    /**
     * 获取这些设置的文件名，默认为 settings.yml
     *
     * @return
     */
    protected fun getSettingsFileName(): String {
        return FoConstants.File.SETTINGS
    }

    /**
     * 始终保持 settings.yml 文件为最新
     */
    protected override fun alwaysSaveOnLoad(): Boolean {
        return true
    }

    /**
     * 自动设置并更新配置版本，不过 [VERSION] 仍会
     * 保存磁盘上文件所用的旧版本，方便你在
     * init() 方法中进行比较
     *
     * 重载此方法时，请以 super 方式调用它！
     */
    protected override fun preLoad() {
        // Load version first so we can use it later
        setPathPrefix(null)

        if (isSetDefault("Version")) if ((getInteger("Version").also {
                VERSION = it
            }) != this.getConfigVersion()) set("Version", this.getConfigVersion())
    }

    /**
     * 返回最新的配置版本
     *
     * 此处的任何修改也必须同步到设置文件中的 "Version" 键。
     *
     * @return
     */
    protected fun getConfigVersion(): Int {
        return 1
    }

    companion object {
        /**
         * 表示此类已被加载的标记
         *
         * 你可以把此类放到 [top.brmc.devlib.plugin.SimplePlugin.getSettings] ()} 中，
         * 让它自动加载
         */
        private var settingsClassCalled: Boolean = false

        // --------------------------------------------------------------------
        // Version
        // --------------------------------------------------------------------
        /**
         * 配置版本号，取自文件中的 "Version" 键。
         *
         * 文件中未设置时默认为 1。
         */
        @JvmField
        var VERSION: Int = 1

        // --------------------------------------------------------------------
        // Settings we offer by default for your main config file
        // Specify those you need to modify
        // --------------------------------------------------------------------
        /**
         * {date}、{date_short} 和 {date_month} 的格式。
         */
        @JvmField
        var DATE_FORMAT: DateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm:ss")
        @JvmField
        var DATE_FORMAT_SHORT: DateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm")
        @JvmField
        var DATE_FORMAT_MONTH: DateFormat = SimpleDateFormat("dd.MM HH:mm")

        /**
         * {location} 的格式。
         */
        @JvmField
        var LOCATION_FORMAT: String = "{world} [{x}, {y}, {z}]"

        /**
         * 应在 [Debugger] 中启用哪些调试分区？调用 [Debugger.debug] 时，
         * 在此设置中指定的分区会记录到控制台，否则不显示任何消息。
         *
         * 通常留空：Debug: []
         */
        @JvmField
        var DEBUG_SECTIONS: StrictList<String> = StrictList()

        /**
         * 聊天/控制台消息前的插件前缀。
         *
         * ChatControl 的典型值：
         *
         * Prefix: "&8[&3ChatControl&8]&7 "
         */
        @JvmField
        var PLUGIN_PREFIX: String = "&7" + SimplePlugin.getNamed() + " //"

        /**
         * [LagCatcher] 使用的卡顿阈值（毫秒）。设为 -1 表示禁用。
         *
         * ChatControl 的典型值：
         *
         * Log_Lag_Over_Milis: 100
         */
        @JvmField
        var LAG_THRESHOLD_MILLIS: Int = 100

        /**
         * 处理正则表达式时，将执行时间限制在指定时长内。
         * 这可以防止因格式错误的正则（循环）导致服务器卡死/崩溃。
         *
         * Regex_Timeout_Milis: 100
         */
        @JvmField
        var REGEX_TIMEOUT: Int = 100

        /**
         * 哪些命令应触发你的插件主命令（以逗号 , 分隔）？参见 [SimplePlugin.getMainCommand]
         *
         * ChatControl 的典型值：
         *
         * Command_Aliases: [chatcontrol, chc, cc]
         *
         * // 仅当你覆盖 [SimplePlugin.getMainCommand] 时才必填 //
         */
        @JvmField
        var MAIN_COMMAND_ALIASES: StrictList<String> = StrictList()

        /**
         * 语言前缀，前提是你使用 [SimpleLocalization] 类加载和管理
         * 语言文件。使用下面的前缀时，文件路径通常为：localization/messages_PREFIX.yml。
         *
         * 典型值：Locale: en
         *
         * // 仅当你使用 SIMPLELOCALIZATION 时才必填 //
         */
        @JvmField
        var LOCALE_PREFIX: String = "en"

        /**
         * 是否应从 SpigotMC 检查更新，并通知控制台和有权限的用户？
         *
         * 参见 [SimplePlugin.getUpdateCheck]，你可以让它返回带有你的 Spigot 插件 ID 的 [SpigotUpdater]。
         *
         * ChatControl 的典型值：
         *
         * Notify_Updates: true
         *
         * // 仅当你覆盖 [SimplePlugin.getUpdateCheck] 时才必填 //
         */
        @JvmField
        var NOTIFY_UPDATES: Boolean = true

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            Valid.checkBoolean(
                !settingsClassCalled,
                "Settings class already loaded!"
            )

            setPathPrefix(null)
            upgradeOldSettings()

            if (isSetDefault("Date_Format")) try {
                DATE_FORMAT =
                    SimpleDateFormat(getString("Date_Format"))
            } catch (ex: IllegalArgumentException) {
                Common.throwError(
                    ex,
                    "Wrong 'Date_Format '" + getString("Date_Format") + "', see https://docs.oracle.com/javase/8/docs/api/java/text/SimpleDateFormat.html for examples'"
                )
            }

            if (isSetDefault("Date_Format_Short")) try {
                DATE_FORMAT_SHORT =
                    SimpleDateFormat(getString("Date_Format_Short"))
            } catch (ex: IllegalArgumentException) {
                Common.throwError(
                    ex,
                    "Wrong 'Date_Format_Short '" + getString("Date_Format_Short") + "', see https://docs.oracle.com/javase/8/docs/api/java/text/SimpleDateFormat.html for examples'"
                )
            }

            if (isSetDefault("Date_Format_Month")) try {
                DATE_FORMAT_MONTH =
                    SimpleDateFormat(getString("Date_Format_Month"))
            } catch (ex: IllegalArgumentException) {
                Common.throwError(
                    ex,
                    "Wrong 'Date_Format_Month '" + getString("Date_Format_Month") + "', see https://docs.oracle.com/javase/8/docs/api/java/text/SimpleDateFormat.html for examples'"
                )
            }

            if (isSetDefault("Location_Format")) LOCATION_FORMAT =
                getString("Location_Format")

            if (isSetDefault("Prefix")) PLUGIN_PREFIX =
                getString("Prefix")

            if (isSetDefault("Log_Lag_Over_Milis")) {
                LAG_THRESHOLD_MILLIS =
                    getInteger("Log_Lag_Over_Milis")
                Valid.checkBoolean(
                    LAG_THRESHOLD_MILLIS == -1 || LAG_THRESHOLD_MILLIS >= 0,
                    "Log_Lag_Over_Milis must be either -1 to disable, 0 to log all or greater!"
                )

                if (LAG_THRESHOLD_MILLIS == 0) Common.log("&eLog_Lag_Over_Milis is 0, all performance is logged. Set to -1 to disable.")
            }

            if (isSetDefault("Debug")) DEBUG_SECTIONS =
                StrictList(getStringList("Debug"))

            if (isSetDefault("Regex_Timeout_Milis")) REGEX_TIMEOUT =
                getInteger("Regex_Timeout_Milis")

            // -------------------------------------------------------------------
            // Load maybe-mandatory values
            // -------------------------------------------------------------------
            run {
                // Load localization
                val keySet: Boolean = isSetDefault("Locale")
                LOCALE_PREFIX =
                    if (keySet) getString("Locale") else LOCALE_PREFIX
            }

            run {
                // Load main command alias
                val keySet: Boolean = isSetDefault("Command_Aliases")
                MAIN_COMMAND_ALIASES =
                    if (keySet) getCommandList("Command_Aliases") else MAIN_COMMAND_ALIASES
            }

            run {
                // Load updates notifier
                val keySet: Boolean = isSetDefault("Notify_Updates")
                NOTIFY_UPDATES =
                    if (keySet) getBoolean("Notify_Updates") else NOTIFY_UPDATES
            }

            settingsClassCalled = true
        }

        /**
         * 升级我们付费插件中一些旧的、古老的设置。
         */
        private fun upgradeOldSettings() {
            run {
                // Debug
                if (isSet("Debugger")) move("Debugger", "Debug")

                if (isSet("Serialization_Number")) move("Serialization_Number", "Serialization")

                // ChatControl
                if (isSet("Debugger.Keys")) {
                    move("Debugger.Keys", "Serialization")
                    move("Debugger.Sections", "Debug")
                }

                // Archaic
                if (isSet("Debug") && getObject("Debug") !is List<*>) set("Debug", null)
            }

            run {
                // Prefix
                if (isSet("Plugin_Prefix")) move("Plugin_Prefix", "Prefix")
                if (isSet("Check_Updates")) move("Check_Updates", "Notify_Updates")
            }
        }

        /**
         * 此类是否已被加载？
         *
         * @return
         */
        @JvmStatic
        fun isSettingsCalled(): Boolean {
            return settingsClassCalled
        }

        /**
         * 重置表示此类已被加载的标记，
         * 在重载时使用。
         */
        @JvmStatic
        fun resetSettingsCall() {
            settingsClassCalled = false
        }
    }
}
