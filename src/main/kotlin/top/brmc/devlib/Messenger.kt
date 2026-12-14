package top.brmc.devlib

import org.bukkit.command.CommandSender
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleSettings

/**
 * 简化向玩家发送主题消息的流程
 */
class Messenger private constructor() {
    init {
        throw UnsupportedOperationException("This is a utility class and cannot be instantiated")
    }

    companion object {
        /**
         * 是否全局使用 Messenger，例如在命令和监听器中？
         */
        @JvmField
        var ENABLED: Boolean = true

        /**
         * 发送 info 消息时的前缀
         */
        private var infoPrefix: String = "&8&l[&9&li&8&l]&7 "

        /**
         * 发送 success 消息时的前缀
         */
        private var successPrefix: String = "&8&l[&2&l✔&8&l]&7 "

        /**
         * 发送 warning 消息时的前缀
         */
        private var warnPrefix: String = "&8&l[&6&l!&8&l]&6 "

        /**
         * 发送 error 消息时的前缀
         */
        private var errorPrefix: String = "&8&l[&4&l✕&8&l]&c "

        /**
         * 发送 questions 消息时的前缀
         */
        private var questionPrefix: String = "&8&l[&a&l?&l&8&l]&7 "

        /**
         * 发送 announcements 消息时的前缀
         */
        private var announcePrefix: String = "&8&l[&5&l!&l&8&l]&d "

        /**
         * 发送以 [getInfoPrefix] 开头的消息
         *
         * @param message
         */
        @JvmStatic
        fun broadcastInfo(message: String) {
            for (online in Remain.getOnlinePlayers()) tell(
                online,
                infoPrefix,
                message
            )
        }

        /**
         * 发送以 [getSuccessPrefix] 开头的消息
         *
         * @param message
         */
        @JvmStatic
        fun broadcastSuccess(message: String) {
            for (online in Remain.getOnlinePlayers()) tell(
                online,
                successPrefix,
                message
            )
        }

        /**
         * 发送以 [getWarnPrefix] 开头的消息
         *
         * @param message
         */
        @JvmStatic
        fun broadcastWarn(message: String) {
            for (online in Remain.getOnlinePlayers()) tell(
                online,
                warnPrefix,
                message
            )
        }

        /**
         * 发送以 [getErrorPrefix] 开头的消息
         *
         * @param message
         */
        @JvmStatic
        fun broadcastError(message: String) {
            for (online in Remain.getOnlinePlayers()) tell(
                online,
                errorPrefix,
                message
            )
        }

        /**
         * 发送以 [getQuestionPrefix] 开头的消息
         *
         * @param message
         */
        @JvmStatic
        fun broadcastQuestion(message: String) {
            for (online in Remain.getOnlinePlayers()) tell(
                online,
                questionPrefix,
                message
            )
        }

        /**
         * 发送以 [getAnnouncePrefix] 开头的消息
         *
         * @param message
         */
        @JvmStatic
        fun broadcastAnnounce(message: String) {
            for (online in Remain.getOnlinePlayers()) tell(
                online,
                announcePrefix,
                message
            )
        }

        /**
         * 发送以 [getInfoPrefix] 开头的消息
         *
         * @param player
         * @param message
         */
        @JvmStatic
        fun info(player: CommandSender, message: String) {
            tell(player, infoPrefix, message)
        }

        /**
         * 发送以 [getSuccessPrefix] 开头的消息
         *
         * @param player
         * @param message
         */
        @JvmStatic
        fun success(player: CommandSender, message: String) {
            tell(player, successPrefix, message)
        }

        /**
         * 发送以 [getWarnPrefix] 开头的消息
         *
         * @param player
         * @param message
         */
        @JvmStatic
        fun warn(player: CommandSender, message: String) {
            tell(player, warnPrefix, message)
        }

        /**
         * 发送以 [getErrorPrefix] 开头的多条消息
         *
         * @param player
         * @param messages
         */
        @JvmStatic
        fun error(player: CommandSender, vararg messages: String) {
            for (message in messages) Companion.error(player, message)
        }

        /**
         * 发送以 [getErrorPrefix] 开头的消息
         *
         * @param player
         * @param message
         */
        @JvmStatic
        fun error(player: CommandSender, message: String) {
            tell(player, errorPrefix, message)
        }

        /**
         * 发送以 [getQuestionPrefix] 开头的消息
         *
         * @param player
         * @param message
         */
        @JvmStatic
        fun question(player: CommandSender, message: String) {
            tell(
                player,
                questionPrefix,
                message
            )
        }

        /**
         * 发送以 [getAnnouncePrefix] 开头的消息
         *
         * @param player
         * @param message
         */
        @JvmStatic
        fun announce(player: CommandSender, message: String) {
            tell(
                player,
                announcePrefix,
                message
            )
        }

        /*
	 * Internal method to perform the sending
	 */
        private fun tell(player: CommandSender, prefix: String, message: String) {
            // Support localization being none or empty
            var message: String = message
            if (message.isEmpty() || "none".equals(message)) return
            val colorless: String = Common.stripColors(message)
            var noPrefix: Boolean = ChatUtil.isInteractive(colorless)
            // Special case: Send the prefix for actionbar
            if (colorless.startsWith("<actionbar>")) message = message.replace("<actionbar>", "<actionbar>" + prefix)
            if (colorless.startsWith("@noprefix")) {
                message = message.replace("@noprefix", "")
                noPrefix = true
            }
            // Only insert prefix if the message is sent through the normal chat
            Common.tellNoPrefix(player, (if (noPrefix) "" else prefix) + message)
        }

        /**
         * 将 {plugin_prefix}、{X_prefix} 和 {prefix_X} 替换为相应的 Messenger 变量，
         * 例如将 {warn_prefix} 替换为 [getWarnPrefix] 等。
         *
         * @param message
         * @return
         */
        @JvmStatic
        fun replacePrefixes(message: String): String {
            return Replacer.replaceArray(
                message,
                "plugin_prefix",
                SimpleSettings.PLUGIN_PREFIX,
                "info_prefix",
                if (message.contains(infoPrefix)) "" else infoPrefix,
                "prefix_info",
                if (message.contains(infoPrefix)) "" else infoPrefix,
                "success_prefix",
                if (message.contains(successPrefix)) "" else successPrefix,
                "prefix_success",
                if (message.contains(successPrefix)) "" else successPrefix,
                "warn_prefix",
                if (message.contains(warnPrefix)) "" else warnPrefix,
                "prefix_warn",
                if (message.contains(warnPrefix)) "" else warnPrefix,
                "error_prefix",
                if (message.contains(errorPrefix)) "" else errorPrefix,
                "prefix_error",
                if (message.contains(errorPrefix)) "" else errorPrefix,
                "question_prefix",
                if (message.contains(questionPrefix)) "" else questionPrefix,
                "prefix_question",
                if (message.contains(questionPrefix)) "" else questionPrefix,
                "announce_prefix",
                if (message.contains(announcePrefix)) "" else announcePrefix,
                "prefix_announce",
                if (message.contains(announcePrefix)) "" else announcePrefix
            )
        }

        /**
         * 发送 info 消息时的前缀
         */
        @JvmStatic
        fun setInfoPrefix(infoPrefix: String) {
            Companion.infoPrefix = infoPrefix
        }

        /**
         * 发送 info 消息时的前缀
         */
        @JvmStatic
        fun getInfoPrefix(): String {
            return infoPrefix
        }

        /**
         * 发送 success 消息时的前缀
         */
        @JvmStatic
        fun setSuccessPrefix(successPrefix: String) {
            Companion.successPrefix = successPrefix
        }

        /**
         * 发送 success 消息时的前缀
         */
        @JvmStatic
        fun getSuccessPrefix(): String {
            return successPrefix
        }

        /**
         * 发送 warning 消息时的前缀
         */
        @JvmStatic
        fun setWarnPrefix(warnPrefix: String) {
            Companion.warnPrefix = warnPrefix
        }

        /**
         * 发送 warning 消息时的前缀
         */
        @JvmStatic
        fun getWarnPrefix(): String {
            return warnPrefix
        }

        /**
         * 发送 error 消息时的前缀
         */
        @JvmStatic
        fun setErrorPrefix(errorPrefix: String) {
            Companion.errorPrefix = errorPrefix
        }

        /**
         * 发送 error 消息时的前缀
         */
        @JvmStatic
        fun getErrorPrefix(): String {
            return errorPrefix
        }

        /**
         * 发送 questions 消息时的前缀
         */
        @JvmStatic
        fun setQuestionPrefix(questionPrefix: String) {
            Companion.questionPrefix = questionPrefix
        }

        /**
         * 发送 questions 消息时的前缀
         */
        @JvmStatic
        fun getQuestionPrefix(): String {
            return questionPrefix
        }

        /**
         * 发送 announcements 消息时的前缀
         */
        @JvmStatic
        fun setAnnouncePrefix(announcePrefix: String) {
            Companion.announcePrefix = announcePrefix
        }

        /**
         * 发送 announcements 消息时的前缀
         */
        @JvmStatic
        fun getAnnouncePrefix(): String {
            return announcePrefix
        }
    }
}
