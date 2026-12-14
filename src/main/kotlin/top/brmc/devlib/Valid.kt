package top.brmc.devlib

import java.util.ArrayList
import java.util.UUID
import java.util.regex.Pattern
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.command.CommandSender
import org.bukkit.util.Vector
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.RangedValue
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 检查条件并抛出我们的安全异常的工具类，
 * 异常会记入文件。
 */
open class Valid {
    companion object {
    /**
     * 匹配有效整数
     */
    private val PATTERN_INTEGER: Pattern = Pattern.compile("-?\\d+")

    /**
     * 匹配有效自然数
     */
    private val PATTERN_DECIMAL: Pattern = Pattern.compile("([0-9]+\\.?[0-9]*|\\.[0-9]+)")

    // ------------------------------------------------------------------------------------------------------------
    // Checking for validity and throwing errors if false or null
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若给定对象为 null 则抛错
     *
     * @param toCheck
     */
    @JvmStatic
    fun checkNotNull(toCheck: Any?) {
        if (toCheck == null) throw FoException()
    }

    /**
     * 若给定对象为 null 则抛出带自定义消息的错误
     *
     * @param toCheck
     * @param falseMessage
     */
    @JvmStatic
    fun checkNotNull(toCheck: Any?, falseMessage: String) {
        if (toCheck == null) throw FoException(falseMessage)
    }

    /**
     * 若给定表达式为 false 则抛错
     *
     * @param expression
     */
    @JvmStatic
    fun checkBoolean(expression: Boolean) {
        if (!expression) throw FoException()
    }

    /**
     * 若给定表达式为 false 则抛出带自定义消息的错误
     *
     * @param expression
     * @param falseMessage
     * @param replacements
     */
    @JvmStatic
    fun checkBoolean(expression: Boolean, falseMessage: String, vararg replacements: Any) {
        if (!expression) {
            var message: String = falseMessage

            try {
                message = String.format(falseMessage, *replacements)
            } catch (t: Throwable) {
            }

            throw FoException(message)
        }
    }

    /**
     * 若给定 toCheck 字符串不是数字则抛出带自定义消息的错误！
     *
     * @param toCheck
     * @param falseMessage
     * @param replacements
     */
    @JvmStatic
    fun checkInteger(toCheck: String, falseMessage: String, vararg replacements: Any) {
        if (!isInteger(toCheck)) throw FoException(String.format(falseMessage, *replacements))
    }

    /**
     * 若给定集合为 null 或空则抛出带自定义消息的错误
     *
     * @param collection
     * @param message
     */
    @JvmStatic
    fun checkNotEmpty(collection: MutableMap<*, *>?, message: String) {
        if (collection == null || collection.size === 0) throw IllegalArgumentException(message)
    }

    /**
     * 若给定集合为 null 或空则抛出带自定义消息的错误
     *
     * @param collection
     * @param message
     */
    @JvmStatic
    fun checkNotEmpty(collection: MutableCollection<*>?, message: String) {
        if (collection == null || collection.size === 0) throw IllegalArgumentException(message)
    }

    /**
     * 若给定消息为空或 null 则抛错
     *
     * @param message
     * @param emptyMessage
     */
    @JvmStatic
    fun checkNotEmpty(message: String?, emptyMessage: String) {
        if (message == null || message.length === 0) throw IllegalArgumentException(emptyMessage)
    }

    /**
     * 检查玩家是否有给定权限，若没有则向他发送 [SimpleLocalization.NO_PERMISSION]
     * 消息并返回 false，否则不发送消息并返回 true
     *
     * @param sender
     * @param permission
     * @return
     */
    @JvmStatic
    fun checkPermission(sender: CommandSender, permission: String): Boolean {
        if (!PlayerUtil.hasPerm(sender, permission)) {
            Common.tell(sender, SimpleLocalization.NO_PERMISSION.replace("{permission}", permission))

            return false
        }

        return true
    }

    /**
     * 检查调用本方法的代码是否运行在主线程，
     * 否则以错误消息失败
     *
     * @param asyncErrorMessage
     */
    @JvmStatic
    fun checkSync(asyncErrorMessage: String) {
        checkBoolean(Bukkit.isPrimaryThread(), asyncErrorMessage)
    }

    /**
     * 检查调用本方法的代码是否运行在非主线程，
     * 否则以错误消息失败
     *
     * @param syncErrorMessage
     */
    @JvmStatic
    fun checkAsync(syncErrorMessage: String) {
        checkBoolean(!Bukkit.isPrimaryThread() || Remain.isFolia(), syncErrorMessage)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Checking for true without throwing errors
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若给定对象为 null 则返回 true
     *
     * @param raw
     * @param falseMessage
     */
    @JvmStatic
    fun checkInteger(raw: String, falseMessage: String) {
        checkBoolean(isInteger(raw), falseMessage)
    }

    /**
     * 若给定字符串是有效整数则返回 true
     *
     * @param raw
     * @return
     */
    @JvmStatic
    fun isInteger(raw: String?): Boolean {
        checkNotNull(raw, "Cannot check if null is an integer!")

        return PATTERN_INTEGER.matcher(raw!!).matches()
    }

    /**
     * 检查给定字符串是否为有效整数，否则抛错
     *
     * @param raw
     * @param falseMessage
     */
    @JvmStatic
    fun checkDecimal(raw: String, falseMessage: String) {
        checkBoolean(isDecimal(raw), falseMessage)
    }

    /**
     * 若给定字符串是有效自然数则返回 true
     *
     * @param raw
     * @return
     */
    @JvmStatic
    fun isDecimal(raw: String?): Boolean {
        checkNotNull(raw, "Cannot check if null is a decimal!")

        return PATTERN_DECIMAL.matcher(raw!!).matches()
    }

    /**
     * 检查字符串是否为有效 Java 数字。
     *
     * 有效数字包括带 `0x` 限定符的十六进制、科学计数法
     * 和带类型限定符的数字
     * （例如 123L）。
     *
     * `Null` 和空字符串将返回
     * `false`。
     *
     * @author Apache Commons NumberUtils
     * @param raw  要检查的 `String`
     * @return 若字符串是格式正确的数字则返回 `true`
     */
    @JvmStatic
    fun isNumber(raw: String): Boolean {
        checkNotNull(raw, "Cannot check if null is a Number!")

        if (raw.isEmpty()) return false

        val letters: CharArray = raw.toCharArray()
        var length: Int = letters.size
        var hasExp: Boolean = false
        var hasDecPoint: Boolean = false
        var allowSigns: Boolean = false
        var foundDigit: Boolean = false

        // deal with any possible sign up front
        val start: Int = if (letters[0] == '-') 1 else 0

        if (length > start + 1) if (letters[start] == '0' && letters[start + 1] == 'x') {
            var i: Int = start + 2
            if (i == length) return false // str == "0x"

            // checking hex (it can't be anything else)
            while (i < letters.size) {
                if ((letters[i] < '0' || letters[i] > '9')
                    && (letters[i] < 'a' || letters[i] > 'f')
                    && (letters[i] < 'A' || letters[i] > 'F')
                ) return false
                i++
            }
            return true
        }
        length-- // don't want to loop to the last char, check it afterwords
        // for type qualifiers
        var i: Int = start
        // loop to the next to last char or to the last char if we need another digit to
        // make a valid number (e.g. chars[0..5] = "1234E")
        while (i < length || (i < length + 1 && allowSigns && !foundDigit)) {
            if (letters[i] >= '0' && letters[i] <= '9') {
                foundDigit = true
                allowSigns = false
            } else if (letters[i] == '.') {
                if (hasDecPoint || hasExp)  // two decimal points or dec in exponent
                    return false
                hasDecPoint = true
            } else if (letters[i] == 'e' || letters[i] == 'E') {
                // we've already taken care of hex.
                if (hasExp)  // two E's
                    return false
                if (!foundDigit) return false
                hasExp = true
                allowSigns = true
            } else if (letters[i] == '+' || letters[i] == '-') {
                if (!allowSigns) return false
                allowSigns = false
                foundDigit = false // we need a digit after the E
            } else return false
            i++
        }
        if (i < letters.size) {
            if (letters[i] >= '0' && letters[i] <= '9')  // no type qualifier, OK
                return true
            if (letters[i] == 'e' || letters[i] == 'E')  // can't have an E at the last byte
                return false
            if (letters[i] == '.') {
                if (hasDecPoint || hasExp)  // two decimal points or dec in exponent
                    return false
                // single trailing decimal point after non-exponent is ok
                return foundDigit
            }
            if (!allowSigns
                && (letters[i] == 'd' || letters[i] == 'D' || letters[i] == 'f' || letters[i] == 'F')
            ) return foundDigit
            if (letters[i] == 'l'
                || letters[i] == 'L'
            )  // not allowing L with an exponent
                return foundDigit && !hasExp
            // last character is illegal
            return false
        }
        // allowSigns is true iff the val ends in 'E'
        // found digit it to make sure weird stuff like '.' and '1E-' doesn't pass
        return !allowSigns && foundDigit
    }

    /**
     * 若数组只由 null 或空字符串值组成则返回 true
     *
     * @param array
     * @return
     */
    @JvmStatic
    fun isNullOrEmpty(array: MutableCollection<*>?): Boolean {
        return array == null || isNullOrEmpty(array.toTypedArray<Any?>())
    }

    /**
     * 若映射为 null 或只含 null 值则返回 true
     *
     * @param map
     * @return
     */
    @JvmStatic
    fun isNullOrEmptyValues(map: SerializedMap?): Boolean {
        return isNullOrEmptyValues(if (map == null) null else map.asMap())
    }

    /**
     * 若映射为 null 或只含 null 值则返回 true
     *
     * @param map
     * @return
     */
    @JvmStatic
    fun isNullOrEmptyValues(map: MutableMap<*, *>?): Boolean {
        if (map == null) return true

        for (value in map.values) if (value != null) return false

        return true
    }

    /**
     * 若数组只由 null 或空字符串值组成则返回 true
     *
     * @param array
     * @return
     */
    @JvmStatic
    fun isNullOrEmpty(array: Array<out Any?>?): Boolean {
        if (array != null) for (`object` in array) if (`object` is String) {
            if (!(`object` as String).isEmpty()) return false
        } else if (`object` != null) return false

        return true
    }

    /**
     * 若给定消息为 null 或空则返回 true
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun isNullOrEmpty(message: String?): Boolean {
        return message == null || message.isEmpty()
    }

    /**
     * 若给定向量的 x-y-z 坐标全是有限有效数字则返回 true
     * （见 [Double.isFinite]）
     *
     * @param vector
     * @return
     */
    @JvmStatic
    fun isFinite(vector: Vector): Boolean {
        return vector.getX().isFinite() && vector.getY().isFinite() && vector.getZ().isFinite()
    }

    /**
     * 若给定值在边界之间则返回 true
     *
     * @param value
     * @param ranged
     * @return
     */
    @JvmStatic
    fun isInRange(value: Long, ranged: RangedValue): Boolean {
        return value >= ranged.getMinLong() && value <= ranged.getMaxLong()
    }

    /**
     * 若给定值在边界之间则返回 true
     *
     * @param value
     * @param min
     * @param max
     * @return
     */
    @JvmStatic
    fun isInRange(value: Double, min: Double, max: Double): Boolean {
        return value >= min && value <= max
    }

    /**
     * 若给定值在边界之间则返回 true
     *
     * @param value
     * @param min
     * @param max
     * @return
     */
    @JvmStatic
    fun isInRange(value: Long, min: Long, max: Long): Boolean {
        return value >= min && value <= max
    }

    /**
     * 若给定对象是 [UUID] 则返回 true
     *
     * @param object
     * @return
     */
    @JvmStatic
    fun isUUID(`object`: Any): Boolean {
        if (`object` is String) {
            val components: Array<String> = `object`.toString().split("-").toTypedArray()

            return components.size == 5
        }

        return `object` is UUID
    }

    // ------------------------------------------------------------------------------------------------------------
    // Equality checks
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若两个位置的世界和方块坐标相同则返回 true
     *
     * @param first
     * @param sec
     * @return
     */
    @JvmStatic
    fun locationEquals(first: Location, sec: Location): Boolean {
        if (first == null && sec == null) return true

        if ((first == null && sec == null) || (first != null && sec == null)) return false

        try {
            if (!first.getWorld().getName().equals(sec.getWorld().getName())) return false
        } catch (ex: NullPointerException) {
            // Ignore
        }

        return first.getBlockX() === sec.getBlockX() && first.getBlockY() === sec.getBlockY() && first.getBlockZ() === sec.getBlockZ()
    }

    /**
     * 比较两个列表。两列表等长且所有值相同时视为相等。
     * 例外：字符串比较前会剥离颜色。
     *
     * @param T
     * @param first 要比较的第一个列表
     * @param second 要比较的第二个列表
     * @return 若列表相等则返回 true
     */
    @JvmStatic
    fun <T> listEquals(first: MutableList<T>?, second: MutableList<T>?): Boolean {
        if (first == null && second == null) return true

        if (first == null) return false

        if (second == null) return false

        if (first.size !== second.size) return false

        for (i in 0..<first.size) {
            val f: T = first.get(i)
            val s: T = second.get(i)

            if (f == null && s != null) return false

            if (f != null && s == null) return false

            if (f != null && !f.equals(s)) if (!Common.stripColors(f.toString())
                    .equals(Common.stripColors(s.toString()), ignoreCase = true)
            ) return false
        }

        return true
    }

    /**
     * 若两字符串相等（忽略颜色）则返回 true
     *
     * @param first
     * @param second
     * @return
     */
    @JvmStatic
    fun colorlessEquals(first: String, second: String): Boolean {
        return Common.stripColors(first).equals(Common.stripColors(second), ignoreCase = true)
    }

    /**
     * 若两字符串列表相等（忽略颜色）则返回 true
     *
     * @param first
     * @param second
     * @return
     */
    @JvmStatic
    fun colorlessEquals(first: MutableList<String>, second: MutableList<String>): Boolean {
        return colorlessEquals(Common.toArray(first), Common.toArray(second))
    }

    /**
     * 若两字符串数组相等（忽略颜色）则返回 true
     *
     * @param firstArray
     * @param secondArray
     * @return
     */
    @JvmStatic
    fun colorlessEquals(firstArray: Array<String>, secondArray: Array<String>): Boolean {
        for (i in firstArray.indices) {
            val first: String = Common.stripColors(firstArray[i])
            val second: String = if (i < secondArray.size) Common.stripColors(secondArray[i]) else ""

            if (!first.equals(second, ignoreCase = true)) return false
        }

        return true
    }

    /**
     * 若给定列表中所有字符串都相等则返回 true
     *
     * @param values
     * @return
     */
    @JvmStatic
    fun valuesEqual(values: MutableCollection<String>): Boolean {
        val copy: MutableList<String> = ArrayList(values)
        var lastValue: String? = null

        for (value in copy) {
            if (lastValue == null) lastValue = value

            if (lastValue != value) return false

            lastValue = value
        }

        return true
    }

    // ------------------------------------------------------------------------------------------------------------
    // Matching in lists
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 按模式返回给定元素是否在给定列表中
     *
     * 若启用黑名单模式，元素不在列表中时返回 true；
     * 若为 false，元素在列表中时返回 true。
     *
     * @param element
     * @param isBlacklist
     * @param list
     * @return
     */
    @JvmStatic
    fun isInList(element: String, isBlacklist: Boolean, list: Iterable<String>): Boolean {
        return isBlacklist == isInList(element, list)
    }

    /**
     * 若给定列表中任一元素等于（忽略大小写）给定元素则返回 true
     *
     * @param element
     * @param list
     * @return
     */
    @JvmStatic
    fun isInList(element: String, list: Iterable<String>): Boolean {
        try {
            for (matched in list) if (removeSlash(element)
                    .equals(removeSlash(matched), ignoreCase = true)
            ) return true
        } catch (ex: ClassCastException) { // for example when YAML translates "yes" to "true" to boolean (!) (#wontfix)
        }

        return false
    }

    /**
     * 若给定列表中任一元素以（忽略大小写）给定元素开头则返回 true
     *
     * @param element
     * @param list
     * @return
     */
    @JvmStatic
    fun isInListStartsWith(element: String, list: Iterable<String>): Boolean {
        try {
            for (matched in list) if (removeSlash(element).lowercase()
                    .startsWith(removeSlash(matched).lowercase())
            ) return true
        } catch (ex: ClassCastException) { // for example when YAML translates "yes" to "true" to boolean (!) (#wontfix)
        }

        return false
    }

    /**
     * 若给定列表中任一元素匹配给定元素则返回 true。
     *
     * 会从该列表元素编译正则表达式。
     *
     * @param element
     * @param list
     * @return
     */
    @JvmStatic
    fun isInListRegex(element: String, list: Iterable<String>): Boolean {
        try {
            for (regex in list) if (Common.regExMatch(regex, element)) return true
        } catch (ex: ClassCastException) { // for example when YAML translates "yes" to "true" to boolean (!) (#wontfix)
        }

        return false
    }

    /**
     * 若给定列表中任一元素匹配给定元素则返回 true。
     *
     * 会从该列表元素编译正则表达式。
     *
     * @param element
     * @param list
     * @return
     */
    @JvmStatic
    fun isInListRegexFast(element: String, list: Iterable<Pattern>): Boolean {
        try {
            for (regex in list) if (Common.regExMatch(regex, element)) return true
        } catch (ex: ClassCastException) { // for example when YAML translates "yes" to "true" to boolean (!) (#wontfix)
        }

        return false
    }

    /**
     * 若给定枚举按 [Enum.name]（不区分大小写）包含给定元素则返回 true
     *
     * @param element
     * @param enumeration
     * @return
     */
    @JvmStatic
    fun isInListEnum(element: String, enumeration: Array<Enum<*>>): Boolean {
        for (constant in enumeration) if (constant.name.equals(element, ignoreCase = true)) return true

        return false
    }

    /**
     * 若给定列表中任一元素包含（忽略大小写）给定元素则返回 true
     *
     * @param element
     * @param list
     * @return
     */
    @Deprecated("可能导致意外匹配，例如列表中有 /time 时 /t 也会被命中")
    @JvmStatic
    fun isInListContains(element: String, list: Iterable<String>): Boolean {
        try {
            for (matched in list) if (removeSlash(element).lowercase()
                    .contains(removeSlash(matched).lowercase())
            ) return true
        } catch (ex: ClassCastException) { // for example when YAML translates "yes" to "true" to boolean (!) (#wontfix)
        }

        return false
    }

    /**
     * 为 isInList 比较准备消息 - 转小写并移除开头的斜杠 /
     *
     * @param message
     * @return
     */
    private fun removeSlash(message: String): String {
        return if (message.startsWith("/")) message.substring(1) else message
    }
}
}
