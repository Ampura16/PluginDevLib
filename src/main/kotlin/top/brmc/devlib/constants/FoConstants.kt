package top.brmc.devlib.constants

import java.util.UUID
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.menu.Menu

/**
 * 存放本插件的常量
 */
object FoConstants {
    /**
     * 表示全部由 0 组成的 UUID
     */
    @JvmField
    val NULL_UUID: UUID = UUID.fromString("00000000-0000-0000-0000-000000000000")

    object File {
        /**
         * 我们的设置文件名
         */
        @JvmField
        val SETTINGS: String = "settings.yml"

        /**
         * 自动创建、用于记录错误的错误文件
         */
        @JvmField
        val ERRORS: String = "error.log"

        /**
         * 用于记录调试信息的调试文件
         */
        @JvmField
        val DEBUG: String = "debug.log"

        /**
         * 用于保存各种数据的数据文件（使用 YAML）
         */
        @JvmField
        val DATA: String = "data.db"

        /**
         * 与 ChatControl 插件相关的文件
         */
        object ChatControl {
            /**
             * logs/ 文件夹中的 command-spy.log 文件
             */
            @JvmField
            val COMMAND_SPY: String = "logs/command-spy.log"

            /**
             * logs/ 文件夹中的聊天日志文件
             */
            @JvmField
            val CHAT_LOG: String = "logs/chat.log"

            /**
             * log/s 文件夹中的管理员日志
             */
            @JvmField
            val ADMIN_CHAT: String = "logs/admin-chat.log"

            /**
             * logs/ 文件夹中的 bungee 聊天日志文件
             */
            @JvmField
            val BUNGEE_CHAT: String = "logs/bungee-chat.log"

            /**
             * logs/ 文件夹中的规则日志文件
             */
            @JvmField
            val RULES_LOG: String = "logs/rules.log"

            /**
             * logs/ 文件夹中的控制台日志文件
             */
            @JvmField
            val CONSOLE_LOG: String = "logs/console.log"

            /**
             * logs/ 文件夹中记录频道加入与离开的文件
             */
            @JvmField
            val CHANNEL_JOINS: String = "logs/channel-joins.log"
        }
    }

    object Header {
        /**
         * 数据文件的文件头
         *
         * 可使用 YamlConfig/setHeader() 覆盖它。
         */
        @JvmField
        val DATA_FILE: Array<String> = arrayOf<String>(
            "",
            "This file stores various data you create via the plugin.",
            "",
            " ** THE FILE IS MACHINE GENERATED. PLEASE DO NOT EDIT **",
            ""
        )

        /**
         * 没有默认原型的变量文件所使用的文件头。
         */
        @JvmField
        val VARIABLE_FILE: Array<String> = arrayOf<String>(
            "-------------------------------------------------------------------------------------------------",
            SimplePlugin.getNamed() + " supports dynamic, high performance JavaScript variables! They will",
            "automatically be used when calling Variables#replace for your messages.",
            "",
            "Because variables return a JavaScript value, you can sneak in code to play sounds or spawn",
            "monsters directly in your variable instead of it just displaying text!",
            "",
            "For example of how variables can be used, see our plugin ChatControl's wikipedia article:",
            "https://github.com/kangarko/ChatControl-Red/wiki/JavaScript-Variables",
            " -------------------------------------------------------------------------------------------------",
        )
    }

    object NBT {
        /**
         * 玩家打开菜单时获得的内部元数据标签。
         *
         * 用于 [Menu.getMenu]
         */
        @JvmField
        val TAG_MENU_CURRENT: String = SimplePlugin.getNamed() + "_Menu"

        /**
         * 玩家打开另一个菜单时获得的内部元数据标签。
         *
         * 用于 [Menu.getPreviousMenu]
         */
        @JvmField
        val TAG_MENU_PREVIOUS: String = SimplePlugin.getNamed() + "_Previous_Menu"

        /**
         * 玩家关闭我们的菜单时获得的内部元数据标签，
         * 以便你手动重新打开上次关闭的菜单。
         *
         * 用于 [Menu.getLastClosedMenu]
         */
        @JvmField
        val TAG_MENU_LAST_CLOSED: String = SimplePlugin.getNamed() + "_Last_Closed_Menu"

        /**
         * 在旧版 Minecraft 中玩家打开告示牌时获得的内部元数据标签。
         *
         * 我们在告示牌更新数据包监听器中使用它来处理告示牌更新。
         */
        @JvmField
        val METADATA_OPENED_SIGN: String = SimplePlugin.getNamed() + "_OpenedSign"
    }
}
