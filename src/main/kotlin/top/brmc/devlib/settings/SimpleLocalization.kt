package top.brmc.devlib.settings

import org.bukkit.ChatColor
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.command.PermsCommand
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.FileConfig.AccusativeHelper
import org.bukkit.Bukkit
import top.brmc.devlib.command.DebugCommand
import top.brmc.devlib.command.ReloadCommand
import top.brmc.devlib.menu.tool.RegionTool
import top.brmc.devlib.model.ChatPaginator

/**
 * 基础本地化文件的简单实现。
 * 我们会自动创建 localization/messages_LOCALEPREFIX.yml 文件，
 * 并用插件 jar 中 localization/messages_LOCALEPREFIX.yml
 * 文件里的值填充它。
 */
@SuppressWarnings("unused")
class SimpleLocalization : YamlStaticConfig() {
    // --------------------------------------------------------------------
    // Loading
    // --------------------------------------------------------------------
    /**
     * 创建并加载 localization/messages_LOCALEPREFIX.yml 文件。
     *
     * 语言前缀参见 [SimpleSettings.LOCALE_PREFIX]。
     *
     * 如果语言文件不存在，会从插件 jar 中解压到 localization/ 文件夹；
     * 如果已过时，则会更新。
     */
    @Throws(Exception::class)
    protected override fun onLoad() {
        val localePath: String = "localization/messages_" + SimpleSettings.LOCALE_PREFIX + ".yml"
        val content: Any? = FileUtil.getInternalFileContent(localePath)

        Valid.checkNotNull(
            content,
            (SimplePlugin.getNamed() + " does not support the localization: messages_" + SimpleSettings.LOCALE_PREFIX
                    + ".yml (For custom locale, set the Locale to 'en' and edit your English file instead)")
        )

        this.loadConfiguration(localePath)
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

    /**
     * 始终保持语言文件为最新。
     */
    protected override fun alwaysSaveOnLoad(): Boolean {
        return true
    }

    // --------------------------------------------------------------------
    // Shared values
    // --------------------------------------------------------------------
    // NB: Those keys are optional - you do not have to write them into your messages_X.yml files
    // but if you do, we will use your values instead of the default ones!
    /**
     * 与插件命令相关的语言键
     */
    object Commands {
        /**
         * "No_Console" 键中的消息，当控制台被禁止执行命令时显示。
         */
        @JvmField
        var NO_CONSOLE: String = "&cYou may only use this command as a player"

        /**
         * 控制台执行命令但未指定目标玩家名称时显示的消息
         */
        @JvmField
        var CONSOLE_MISSING_PLAYER_NAME: String = "When running from console, specify player name."

        /**
         * 执行此命令发生致命错误时显示的消息
         */
        @JvmField
        var COOLDOWN_WAIT: String = "&cWait {duration} second(s) before using this command again."

        /**
         * 以下键表示无效的操作或输入
         */
        @JvmField
        var INVALID_ARGUMENT: String = "&cInvalid argument. Run &6/{label} ? &cfor help."
        @JvmField
        var INVALID_SUB_ARGUMENT: String = "&cInvalid argument. Run '/{label} {0}' for help."
        @JvmField
        var INVALID_ARGUMENT_MULTILINE: String = "&cInvalid argument. Usage:"
        @JvmField
        var INVALID_TIME: String = "Expected time such as '3 hours' or '15 minutes'. Got: '{input}'"
        @JvmField
        var INVALID_NUMBER: String = "The number must be a whole or a decimal number. Got: '{input}'"
        @JvmField
        var INVALID_STRING: String = "Invalid string. Got: '{input}'"
        @JvmField
        var INVALID_WORLD: String = "Invalid world '{world}'. Available: {available}"

        /**
         * 作者标签
         */
        @JvmField
        var LABEL_AUTHORS: String = "Made by"

        /**
         * 描述标签
         */
        @JvmField
        var LABEL_DESCRIPTION: String = "&c&lDescription:"

        /**
         * 可选参数标签
         */
        @JvmField
        var LABEL_OPTIONAL_ARGS: String = "optional arguments"

        /**
         * 必填参数标签
         */
        @JvmField
        var LABEL_REQUIRED_ARGS: String = "required arguments"

        /**
         * 用法标签
         */
        @JvmField
        var LABEL_USAGE: String = "&c&lUsage:"

        /**
         * “帮助：”标签
         */
        @JvmField
        var LABEL_HELP_FOR: String = "Help for /{label}"

        /**
         * 构建子命令时显示的标签
         */
        @JvmField
        var LABEL_SUBCOMMAND_DESCRIPTION: String = " &f/{label} {sublabel} {usage+}{dash+}{description}"

        /**
         * 以下键在 /command help 菜单中作为悬停提示显示。
         */
        @JvmField
        var HELP_TOOLTIP_DESCRIPTION: String = "&7Description: &f{description}"
        @JvmField
        var HELP_TOOLTIP_PERMISSION: String = "&7Permission: &f{permission}"
        @JvmField
        var HELP_TOOLTIP_USAGE: String = "&7Usage: &f"

        /**
         * 以下键用于 [ReloadCommand]
         */
        @JvmField
        var RELOAD_DESCRIPTION: String = "Reload the configuration."
        @JvmField
        var RELOAD_STARTED: String = "Reloading plugin's data, please wait.."
        @JvmField
        var RELOAD_SUCCESS: String = "&6{plugin_name} {plugin_version} has been reloaded."
        @JvmField
        var RELOAD_FILE_LOAD_ERROR: String =
            "&4Oups, &cthere was a problem loading files from your disk! See the console for more information. {plugin_name} has not been reloaded."
        @JvmField
        var RELOAD_FAIL: String = "&4Oups, &creloading failed! See the console for more information. Error: {error}"

        /**
         * 执行此命令发生致命错误时显示的消息
         */
        @JvmField
        var ERROR: String = "&4&lOups! &cThe command failed :( Check the console and report the error."

        /**
         * 玩家没有权限查看命令组中任何子命令时显示的消息。
         */
        @JvmField
        var HEADER_NO_SUBCOMMANDS: String = "&cThere are no arguments for this command."

        /**
         * 玩家没有权限查看命令组中任何子命令时显示的消息。
         */
        @JvmField
        var HEADER_NO_SUBCOMMANDS_PERMISSION: String = "&cYou don't have permissions to view any subcommands."

        /**
         * ----- COMMAND ----- 页眉中显示的主颜色
         */
        @JvmField
        var HEADER_COLOR: ChatColor = ChatColor.GOLD

        /**
         * ----- COMMAND ----- 页眉中显示的次颜色，例如 /chc ? 中
         */
        @JvmField
        var HEADER_SECONDARY_COLOR: ChatColor = ChatColor.RED

        /**
         * 页眉格式
         */
        @JvmField
        var HEADER_FORMAT: String = "&r\n{theme_color}&m<center>&r{theme_color} {title} &m\n&r"

        /**
         * 使用 \\> 时格式的居中字符
         */
        @JvmField
        var HEADER_CENTER_LETTER: String = "-"

        /**
         * 使用 \\> 时页眉的填充
         */
        @JvmField
        var HEADER_CENTER_PADDING: Int = 130

        /**
         * 插件正在重载时使用的键 [top.brmc.devlib.plugin.SimplePlugin]
         */
        @JvmField
        var RELOADING: String = "reloading"

        /**
         * 插件被禁用时使用的键 [top.brmc.devlib.plugin.SimplePlugin]
         */
        @JvmField
        var DISABLED: String = "disabled"

        /**
         * 插件正在重载或已被禁用时，玩家尝试执行命令所显示的消息
         */
        @JvmField
        var CANNOT_USE_WHILE_NULL: String = "&cCannot use this command while the plugin is {state}."

        /**
         * SimpleCommand.findWorld() 中显示的消息
         */
        @JvmField
        var CANNOT_AUTODETECT_WORLD: String = "Only living players can use ~ for their world!"

        /**
         * 以下键用于 [DebugCommand]
         */
        @JvmField
        var DEBUG_DESCRIPTION: String = "ZIP your settings for reporting bugs."
        @JvmField
        var DEBUG_PREPARING: String = "&6Preparing debug log..."
        @JvmField
        var DEBUG_SUCCESS: String =
            "&2Successfuly copied {amount} file(s) to debug.zip. Your sensitive MySQL information has been removed from yml files. Please upload it via ufile.io and send it to us for review."
        @JvmField
        var DEBUG_COPY_FAIL: String =
            "&cCopying files failed on file {file} and it was stopped. See console for more information."
        @JvmField
        var DEBUG_ZIP_FAIL: String =
            "&cCreating a ZIP of your files failed, see console for more information. Please ZIP debug/ folder and send it to us via ufile.io manually."

        /**
         * 以下键用于 [PermsCommand]
         */
        @JvmField
        var PERMS_DESCRIPTION: String = "List all permissions the plugin has."
        @JvmField
        var PERMS_USAGE: String = "[phrase]"
        @JvmField
        var PERMS_HEADER: String = "Listing All {plugin_name} Permissions"
        @JvmField
        var PERMS_MAIN: String = "Main"
        @JvmField
        var PERMS_PERMISSIONS: String = "Permissions:"
        @JvmField
        var PERMS_TRUE_BY_DEFAULT: String = "&7[true by default]"
        @JvmField
        var PERMS_INFO: String = "&7Info: &f"
        @JvmField
        var PERMS_DEFAULT: String = "&7Default? "
        @JvmField
        var PERMS_APPLIED: String = "&7Do you have it? "
        @JvmField
        var PERMS_YES: String = "&2yes"
        @JvmField
        var PERMS_NO: String = "&cno"

        /**
         * 以下键用于 [RegionTool]
         */
        @JvmField
        var REGION_SET_PRIMARY: String = "Set the primary region point."
        @JvmField
        var REGION_SET_SECONDARY: String = "Set the secondary region point."

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            setPathPrefix("Commands")

            if (isSetDefault("No_Console")) NO_CONSOLE =
                getString("No_Console")

            if (isSetDefault("Console_Missing_Player_Name")) CONSOLE_MISSING_PLAYER_NAME =
                getString("Console_Missing_Player_Name")

            if (isSetDefault("Cooldown_Wait")) COOLDOWN_WAIT =
                getString("Cooldown_Wait")

            if (isSetDefault("Invalid_Argument")) INVALID_ARGUMENT =
                getString("Invalid_Argument")

            if (isSetDefault("Invalid_Sub_Argument")) INVALID_SUB_ARGUMENT =
                getString("Invalid_Sub_Argument")

            if (isSetDefault("Invalid_Argument_Multiline")) INVALID_ARGUMENT_MULTILINE =
                getString("Invalid_Argument_Multiline")

            if (isSetDefault("Invalid_Time")) INVALID_TIME =
                getString("Invalid_Time")

            if (isSetDefault("Invalid_Number")) INVALID_NUMBER =
                getString("Invalid_Number")

            if (isSetDefault("Invalid_String")) INVALID_STRING =
                getString("Invalid_String")

            if (isSetDefault("Invalid_World")) INVALID_WORLD =
                getString("Invalid_World")

            if (isSetDefault("Label_Authors")) LABEL_AUTHORS =
                getString("Label_Authors")

            if (isSetDefault("Label_Description")) LABEL_DESCRIPTION =
                getString("Label_Description")

            if (isSetDefault("Label_Optional_Args")) LABEL_OPTIONAL_ARGS =
                getString("Label_Optional_Args")

            if (isSetDefault("Label_Required_Args")) LABEL_REQUIRED_ARGS =
                getString("Label_Required_Args")

            if (isSetDefault("Label_Usage")) LABEL_USAGE =
                getString("Label_Usage")

            if (isSetDefault("Label_Help_For")) LABEL_HELP_FOR =
                getString("Label_Help_For")

            if (isSetDefault("Label_Subcommand_Description")) LABEL_SUBCOMMAND_DESCRIPTION =
                getString("Label_Subcommand_Description")

            if (isSetDefault("Help_Tooltip_Description")) HELP_TOOLTIP_DESCRIPTION =
                getString("Help_Tooltip_Description")

            if (isSetDefault("Help_Tooltip_Permission")) HELP_TOOLTIP_PERMISSION =
                getString("Help_Tooltip_Permission")

            if (isSetDefault("Help_Tooltip_Usage")) HELP_TOOLTIP_USAGE =
                getString("Help_Tooltip_Usage")

            if (isSetDefault("Reload_Description")) RELOAD_DESCRIPTION =
                getString("Reload_Description")

            if (isSetDefault("Reload_Started")) RELOAD_STARTED =
                getString("Reload_Started")

            if (isSetDefault("Reload_Success")) RELOAD_SUCCESS =
                getString("Reload_Success")

            if (isSetDefault("Reload_File_Load_Error")) RELOAD_FILE_LOAD_ERROR =
                getString("Reload_File_Load_Error")

            if (isSetDefault("Reload_Fail")) RELOAD_FAIL =
                getString("Reload_Fail")

            if (isSetDefault("Error")) ERROR = getString("Error")

            if (isSetDefault("Header_No_Subcommands")) HEADER_NO_SUBCOMMANDS =
                getString("Header_No_Subcommands")

            if (isSetDefault("Header_No_Subcommands_Permission")) HEADER_NO_SUBCOMMANDS_PERMISSION =
                getString("Header_No_Subcommands_Permission")

            if (isSetDefault("Header_Color")) HEADER_COLOR =
                get("Header_Color", ChatColor::class.java)

            if (isSetDefault("Header_Secondary_Color")) HEADER_SECONDARY_COLOR =
                get("Header_Secondary_Color", ChatColor::class.java)

            if (isSetDefault("Header_Format")) HEADER_FORMAT =
                getString("Header_Format")

            if (isSetDefault("Header_Center_Letter")) {
                HEADER_CENTER_LETTER =
                    getString("Header_Center_Letter")

                Valid.checkBoolean(
                    HEADER_CENTER_LETTER.length === 1,
                    "Header_Center_Letter must only have 1 letter, not " + HEADER_CENTER_LETTER.length + ":" + HEADER_CENTER_LETTER
                )
            }

            if (isSetDefault("Header_Center_Padding")) HEADER_CENTER_PADDING =
                getInteger("Header_Center_Padding")

            if (isSet("Reloading")) RELOADING =
                getString("Reloading")

            if (isSet("Disabled")) DISABLED = getString("Disabled")

            if (isSet("Use_While_Null")) CANNOT_USE_WHILE_NULL =
                getString("Use_While_Null")

            if (isSet("Cannot_Autodetect_World")) CANNOT_AUTODETECT_WORLD =
                getString("Cannot_Autodetect_World")

            if (isSetDefault("Debug_Description")) DEBUG_DESCRIPTION =
                getString("Debug_Description")

            if (isSetDefault("Debug_Preparing")) DEBUG_PREPARING =
                getString("Debug_Preparing")

            if (isSetDefault("Debug_Success")) DEBUG_SUCCESS =
                getString("Debug_Success")

            if (isSetDefault("Debug_Copy_Fail")) DEBUG_COPY_FAIL =
                getString("Debug_Copy_Fail")

            if (isSetDefault("Debug_Zip_Fail")) DEBUG_ZIP_FAIL =
                getString("Debug_Zip_Fail")

            if (isSetDefault("Perms_Description")) PERMS_DESCRIPTION =
                getString("Perms_Description")

            if (isSetDefault("Perms_Usage")) PERMS_USAGE =
                getString("Perms_Usage")

            if (isSetDefault("Perms_Header")) PERMS_HEADER =
                getString("Perms_Header")

            if (isSetDefault("Perms_Main")) PERMS_MAIN =
                getString("Perms_Main")

            if (isSetDefault("Perms_Permissions")) PERMS_PERMISSIONS =
                getString("Perms_Permissions")

            if (isSetDefault("Perms_True_By_Default")) PERMS_TRUE_BY_DEFAULT =
                getString("Perms_True_By_Default")

            if (isSetDefault("Perms_Info")) PERMS_INFO =
                getString("Perms_Info")

            if (isSetDefault("Perms_Default")) PERMS_DEFAULT =
                getString("Perms_Default")

            if (isSetDefault("Perms_Applied")) PERMS_APPLIED =
                getString("Perms_Applied")

            if (isSetDefault("Perms_Yes")) PERMS_YES =
                getString("Perms_Yes")

            if (isSetDefault("Perms_No")) PERMS_NO =
                getString("Perms_No")

            if (isSetDefault("Region_Set_Primary")) REGION_SET_PRIMARY =
                getString("Region_Set_Primary")

            if (isSetDefault("Region_Set_Secondary")) REGION_SET_SECONDARY =
                getString("Region_Set_Secondary")
        }
    }

    /**
     * 与玩家-服务器对话（等待玩家聊天输入）相关的字符串
     */
    object Conversation {
        /**
         * 玩家想要对话但并不处于对话中时使用的键。
         */
        @JvmField
        var CONVERSATION_NOT_CONVERSING: String = "&cYou must be conversing with the server!"

        /**
         * 控制台尝试开始对话时调用
         */
        @JvmField
        var CONVERSATION_REQUIRES_PLAYER: String = "Only players may enter this conversation."

        /**
         * 在 try-catch 处理中发生错误时调用
         */
        @JvmField
        var CONVERSATION_ERROR: String =
            "&cOups! There was a problem in this conversation! Please contact the administrator to review the console for details."

        /**
         * 在 [top.brmc.devlib.conversation.SimplePrompt.show] 中调用
         */
        @JvmField
        var CONVERSATION_CANCELLED: String = "Your pending chat answer has been canceled."

        /**
         * 在 [top.brmc.devlib.conversation.SimplePrompt.show] 中调用
         */
        @JvmField
        var CONVERSATION_CANCELLED_INACTIVE: String =
            "Your pending chat answer has been canceled because you were inactive."

        private fun init() {
            setPathPrefix("Conversation")

            if (isSetDefault("Not_Conversing")) CONVERSATION_NOT_CONVERSING =
                getString("Not_Conversing")

            if (isSetDefault("Requires_Player")) CONVERSATION_REQUIRES_PLAYER =
                getString("Requires_Player")

            if (isSetDefault("Conversation_Error")) CONVERSATION_ERROR =
                getString("Error")

            if (isSetDefault("Conversation_Cancelled")) CONVERSATION_CANCELLED =
                getString("Conversation_Cancelled")

            if (isSetDefault("Conversation_Cancelled_Inactive")) CONVERSATION_CANCELLED_INACTIVE =
                getString("Conversation_Cancelled_Inactive")
        }
    }

    /**
     * 与玩家相关的键
     */
    object Player {
        /**
         * 玩家不在此服务器上在线时显示的消息
         */
        @JvmField
        var NOT_ONLINE: String = "&cPlayer {player} &cis not online on this server."

        /**
         * 当 [Bukkit.getOfflinePlayer] 返回该玩家从未进入过服务器时显示的消息
         */
        @JvmField
        var NOT_PLAYED_BEFORE: String =
            "&cPlayer {player} &chas not played before or we could not locate his disk data."

        /**
         * 根据给定 UUID 获取离线玩家却返回 null 时显示的消息。
         */
        @JvmField
        var INVALID_UUID: String = "&cCould not find a player from UUID {uuid}."

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            setPathPrefix("Player")

            if (isSetDefault("Not_Online")) NOT_ONLINE =
                getString("Not_Online")

            if (isSetDefault("Not_Played_Before")) NOT_PLAYED_BEFORE =
                getString("Not_Played_Before")

            if (isSetDefault("Invalid_UUID")) INVALID_UUID =
                getString("Invalid_UUID")
        }
    }

    /**
     * 与 [ChatPaginator] 相关的键
     */
    object Pages {
        @JvmField
        var NO_PAGE_NUMBER: String = "&cPlease specify the page number for this command."
        @JvmField
        var NO_PAGES: String = "There are no results to list."
        @JvmField
        var NO_PAGE: String = "Pages do not contain the given page number."
        @JvmField
        var INVALID_PAGE: String = "&cYour input '{input}' is not a valid number."
        @JvmField
        var GO_TO_PAGE: String = "&7Go to page {page}"
        @JvmField
        var GO_TO_FIRST_PAGE: String = "&7Go to the first page"
        @JvmField
        var GO_TO_LAST_PAGE: String = "&7Go to the last page"
        @JvmField
        var TOOLTIP: Array<String> = arrayOf<String>(
            "&7You can also navigate using the",
            "&7hidden /#flp <page> command."
        )

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            setPathPrefix("Pages")

            if (isSetDefault("No_Page_Number")) NO_PAGE_NUMBER =
                getString("No_Page_Number")

            if (isSetDefault("No_Pages")) NO_PAGES =
                getString("No_Pages")

            if (isSetDefault("No_Page")) NO_PAGE =
                getString("No_Page")

            if (isSetDefault("Invalid_Page")) INVALID_PAGE =
                getString("Invalid_Page")

            if (isSetDefault("Go_To_Page")) GO_TO_PAGE =
                getString("Go_To_Page")

            if (isSetDefault("Go_To_First_Page")) GO_TO_FIRST_PAGE =
                getString("Go_To_First_Page")

            if (isSetDefault("Go_To_Last_Page")) GO_TO_LAST_PAGE =
                getString("Go_To_Last_Page")

            if (isSetDefault("Tooltip")) TOOLTIP =
                Common.toArray(getStringList("Tooltip"))
        }
    }

    /**
     * 与 GUI 系统相关的键
     */
    object Menu {
        /**
         * 玩家不在此服务器上在线时显示的消息
         */
        @JvmField
        var ITEM_DELETED: String = "&2The {item} has been deleted."

        /**
         * 玩家尝试打开菜单但正处于对话中时显示的消息。
         */
        @JvmField
        var CANNOT_OPEN_DURING_CONVERSATION: String = "&cType 'exit' to quit your conversation before opening menu."

        /**
         * 出错时显示的消息
         */
        @JvmField
        var ERROR: String =
            "&cOups! There was a problem with this menu! Please contact the administrator to review the console for details."

        /**
         * 与菜单分页相关的键
         */
        @JvmField
        var PAGE_PREVIOUS: String = "&8<< &fPage {page}"
        @JvmField
        var PAGE_NEXT: String = "Page {page} &8>>"
        @JvmField
        var PAGE_FIRST: String = "&7First Page"
        @JvmField
        var PAGE_LAST: String = "&7Last Page"

        /**
         * 与菜单标题和提示相关的键
         */
        @JvmField
        var TITLE_TOOLS: String = "Tools Menu"
        @JvmField
        var TOOLTIP_INFO: String = "&fMenu Information"
        @JvmField
        var BUTTON_RETURN_TITLE: String = "&4&lReturn"
        @JvmField
        var BUTTON_RETURN_LORE: Array<String> = arrayOf<String>("", "Return back.")

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            setPathPrefix("Menu")

            if (isSetDefault("Item_Deleted")) ITEM_DELETED =
                getString("Item_Deleted")

            if (isSetDefault("Cannot_Open_During_Conversation")) CANNOT_OPEN_DURING_CONVERSATION =
                getString("Cannot_Open_During_Conversation")

            if (isSetDefault("Error")) ERROR = getString("Error")

            if (isSetDefault("Page_Previous")) PAGE_PREVIOUS =
                getString("Page_Previous")

            if (isSetDefault("Page_Next")) PAGE_NEXT =
                getString("Page_Next")

            if (isSetDefault("Page_First")) PAGE_FIRST =
                getString("Page_First")

            if (isSetDefault("Page_Last")) PAGE_LAST =
                getString("Page_Last")

            if (isSetDefault("Title_Tools")) TITLE_TOOLS =
                getString("Title_Tools")

            if (isSetDefault("Tooltip_Info")) TOOLTIP_INFO =
                getString("Tooltip_Info")

            if (isSetDefault("Button_Return_Title")) BUTTON_RETURN_TITLE =
                getString("Button_Return_Title")

            if (isSetDefault("Button_Return_Lore")) BUTTON_RETURN_LORE =
                Common.toArray(getStringList("Button_Return_Lore"))
        }
    }

    /**
     * 与工具相关的键
     */
    object Tool {
        /**
         * 工具出错时显示的消息。
         */
        @JvmField
        var ERROR: String =
            "&cOups! There was a problem with this tool! Please contact the administrator to review the console for details."

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            setPathPrefix("Tool")

            if (isSetDefault("Error")) ERROR = getString("Error")
        }
    }

    /**
     * 与大小写/语法格相关的键
     */
    object Cases {
        @JvmField
        var SECOND: AccusativeHelper = AccusativeHelper.of("second", "seconds")
        @JvmField
        var MINUTE: AccusativeHelper = AccusativeHelper.of("minute", "minutes")
        @JvmField
        var HOUR: AccusativeHelper = AccusativeHelper.of("hour", "hours")
        @JvmField
        var DAY: AccusativeHelper = AccusativeHelper.of("day", "days")
        @JvmField
        var WEEK: AccusativeHelper = AccusativeHelper.of("week", "weeks")
        @JvmField
        var MONTH: AccusativeHelper = AccusativeHelper.of("month", "months")
        @JvmField
        var YEAR: AccusativeHelper = AccusativeHelper.of("year", "years")

        private fun init() {
            setPathPrefix("Cases")

            if (isSetDefault("Second")) SECOND = getCasus("Second")

            if (isSetDefault("Minute")) MINUTE = getCasus("Minute")

            if (isSetDefault("Hour")) HOUR = getCasus("Hour")

            if (isSetDefault("Day")) DAY = getCasus("Day")

            if (isSetDefault("Week")) WEEK = getCasus("Week")

            if (isSetDefault("Month")) MONTH = getCasus("Month")

            if (isSetDefault("Year")) YEAR = getCasus("Year")
        }
    }

    /**
     * 与插件更新相关的键
     */
    object Update {
        /**
         * 发现新版本但未下载时显示的消息
         */
        @JvmField
        var AVAILABLE: String = ("&2A new version of &3{plugin_name}&2 is available.\n"
                + "&2Current version: &f{current}&2; New version: &f{new}\n"
                + "&2URL: &7https://spigotmc.org/resources/{resource_id}/.")

        /**
         * 发现新版本并已下载时显示的消息
         */
        @JvmField
        var DOWNLOADED: String = ("&3{plugin_name}&2 has been upgraded from {current} to {new}.\n"
                + "&2Visit &7https://spigotmc.org/resources/{resource_id} &2for more information.\n"
                + "&2Please restart the server to load the new version.")

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            setPathPrefix(null)

            // Upgrade from old path
            if (isSet("Update_Available")) move("Update_Available", "Update.Available")

            setPathPrefix("Update")

            if (isSetDefault("Available")) AVAILABLE =
                getString("Available")

            if (isSetDefault("Downloaded")) DOWNLOADED =
                getString("Downloaded")
        }
    }

    companion object {
        /**
         * 表示此类已被加载的标记
         *
         * 你可以把此类放到 [SimplePlugin.getSettings] 中，让它
         * 自动加载
         */
        private var localizationClassCalled: Boolean = false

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

        /**
         * 表示“无”的消息
         */
        @JvmField
        var NONE: String = "None"

        /**
         * 玩家缺少权限时显示的消息。
         */
        @JvmField
        var NO_PERMISSION: String = "&cInsufficient permission ({permission})."

        /**
         * 服务器前缀。示例：如果你从控制台向玩家发送消息，
         * 需要手动使用它
         */
        @JvmField
        var SERVER_PREFIX: String = "[Server]"

        /**
         * 控制台的本地化名称。示例：Console
         */
        @JvmField
        var CONSOLE_NAME: String = "Console"

        /**
         * 数据文件（以 .db 结尾的文件）中缺少某个节时显示的消息（我们通常用
         * 此文件存储序列化的值，例如小游戏插件中的竞技场）。
         */
        @JvmField
        var DATA_MISSING: String = "&c{name} lacks database information! Please only create {type} in-game! Skipping.."

        /**
         * 加载各值——此方法由 [YamlStaticConfig] 类通过反射自动调用！
         */
        private fun init() {
            setPathPrefix(null)
            Valid.checkBoolean(
                !localizationClassCalled,
                "Localization class already loaded!"
            )

            if (isSetDefault("No_Permission")) NO_PERMISSION =
                getString("No_Permission")

            if (isSetDefault("Server_Prefix")) SERVER_PREFIX =
                getString("Server_Prefix")

            if (isSetDefault("Console_Name")) CONSOLE_NAME =
                getString("Console_Name")

            if (isSetDefault("Data_Missing")) DATA_MISSING =
                getString("Data_Missing")

            if (isSetDefault("None")) NONE = getString("None")

            localizationClassCalled = true
        }

        /**
         * 此类是否已被加载？
         *
         * @return
         */
        @JvmStatic
        fun isLocalizationCalled(): Boolean {
            return localizationClassCalled
        }

        /**
         * 重置表示此类已被加载的标记，
         * 在重载时使用。
         */
        @JvmStatic
        fun resetLocalizationCall() {
            localizationClassCalled = false
        }
    }
}
