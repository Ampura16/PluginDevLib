package top.brmc.devlib.model

import java.util.regex.Matcher
import top.brmc.devlib.Common
import top.brmc.devlib.collection.SerializedMap
import java.util.Arrays

/**
 * 一种查找 {variables} 并替换它们的优雅方式。
 */
object Replacer {
    /**
     * 以 [SerializedMap.ofArray] 格式替换所有变量，
     * 若变量尚未带有 {} 则自动为其添加
     *
     * @param list
     * @param replacements
     * @return
     */
    @JvmStatic
    fun replaceArray(list: MutableList<String>, vararg replacements: Any): MutableList<String> {
        var joined: String = list.joinToString("%FLPV%")
        joined = replaceArray(joined, *replacements)
        return Arrays.asList(*joined.split("%FLPV%").toTypedArray())
    }

    /**
     * 以 [SerializedMap.ofArray] 格式替换所有变量，
     * 若变量尚未带有 {} 则自动为其添加
     *
     * @param message
     * @param replacements
     * @return
     */
    @JvmStatic
    fun replaceArray(message: String, vararg replacements: Any): String {
        val map: SerializedMap = SerializedMap.ofArray(replacements)
        return replaceVariables(message, map)
    }

    /**
     * 以 [SerializedMap.ofArray] 格式替换所有变量，
     * 若变量尚未带有 {} 则自动为其添加
     *
     * @param list
     * @param replacements
     * @return
     */
    @JvmStatic
    fun replaceVariables(list: MutableList<String>, replacements: SerializedMap): MutableList<String> {
        var joined: String = list.joinToString("%FLPV%")
        joined = replaceVariables(joined, replacements)
        return Arrays.asList(*joined.split("%FLPV%").toTypedArray())
    }

    /**
     * 替换消息中的键值对
     *
     * @param message
     * @param variables
     * @return
     */
    @JvmStatic
    fun replaceVariables(message: String, variables: SerializedMap): String {
        var message: String = message
        if ("".equals(message)) return ""
        message = replaceVariables(
            message,
            variables,
            Variables.VARIABLE_PATTERN.matcher(message)
        )
        message = replaceVariables(
            message,
            variables,
            Variables.BRACKET_VARIABLE_PATTERN.matcher(message)
        )
        return message
    }

    private fun replaceVariables(message: String, variables: SerializedMap, matcher: Matcher): String {
        var message: String = message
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
            var value: String? = null
            for (entry in variables.entrySet()) {
                var variableKey: String = entry.getKey() ?: ""
                variableKey = if (variableKey.startsWith("{")) variableKey.substring(1) else variableKey
                variableKey =
                    if (variableKey.endsWith("}")) variableKey.substring(0, variableKey.length - 1) else variableKey
                if (variableKey.equals(variable)) value =
                    if (entry.getValue() == null) "null" else entry.getValue().toString()
            }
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
}
