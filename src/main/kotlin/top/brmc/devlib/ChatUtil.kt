package top.brmc.devlib

import java.awt.Color
import java.text.Normalizer
import java.util.ArrayList
import java.util.regex.Matcher
import java.util.regex.Pattern
import org.bukkit.ChatColor
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.model.Whiteblacklist
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompChatColor

/**
 * 管理游戏内聊天的工具类。
 */
object ChatUtil {
    /**
     * 默认的居中内边距
     */
    const val CENTER_PX: Int = 152

    /**
     * 玩家在聊天记录中一次可见的垂直行数
     */
    const val VISIBLE_CHAT_LINES: Int = 20

    /**
     * 按内边距 [CENTER_PX] 自动将消息居中
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun center(message: String): String {
        return center(message, ' ')
    }

    /**
     * 使用给定的 centerPx 按内边距将消息居中
     *
     * @param message
     * @param centerPx
     * @return
     */
    @JvmStatic
    fun center(message: String, centerPx: Int): String {
        return center(message, ' ', centerPx)
    }

    /**
     * 使用给定的空格字符，按内边距 [CENTER_PX] 将消息居中
     * 空格字符按给定的聊天颜色着色，例如：
     *
     * ================= My Centered Message =================（若空格字符为 '='）
     *
     * @param message
     * @param space
     * @return
     */
    @JvmStatic
    fun center(message: String, space: Char): String {
        return center(message, space, CENTER_PX)
    }

    /**
     * 按给定的空格字符、颜色和内边距将消息居中
     *
     * @param message
     * @param space
     * @param centerPx
     * @return
     */
    @JvmStatic
    fun center(message: String, space: Char, centerPx: Int): String {
        if (message == null || message.equals("")) return ""
        var messagePxSize: Int = 0
        var previousCode: Boolean = false
        var isBold: Boolean = false
        for (c in message.toCharArray()) if (c == '&' || c == ChatColor.COLOR_CHAR) {
            previousCode = true
            continue
        } else if (previousCode) {
            previousCode = false
            if (c == 'l' || c == 'L') {
                isBold = true
                continue
            }
            isBold = false
        } else {
            val defaultFont: DefaultFontInfo =
                DefaultFontInfo.getDefaultFontInfo(c)
            messagePxSize += if (isBold) defaultFont.getBoldLength() else defaultFont.getLength()
            messagePxSize++
        }
        val builder: StringBuilder = StringBuilder()
        val halvedMessageSize: Int = messagePxSize / 2
        val toCompensate: Int = centerPx - halvedMessageSize
        val font: DefaultFontInfo = DefaultFontInfo.getDefaultFontInfo(space)
        val spaceLength: Double = (if (isBold) font.getBoldLength() else font.getLength()).toDouble()
        var compensated: Double = 0.0
        while (compensated < toCompensate) {
            builder.append(space)
            compensated += spaceLength
        }
        return builder.toString() + " " + message + " " + builder.toString()
    }

    /**
     * 将给定消息移至聊天屏幕中央
     *
     * @param messages
     * @return
     */
    @JvmStatic
    fun verticalCenter(vararg messages: String): Array<String> {
        return verticalCenter(messages.toMutableList())
    }

    /**
     * 将给定消息移至聊天屏幕中央
     *
     * @param messages
     * @return
     */
    @JvmStatic
    fun verticalCenter(messages: MutableCollection<String>): Array<String> {
        val lines: MutableList<String> = ArrayList()
        val padding: Long = MathUtil.ceiling(((VISIBLE_CHAT_LINES - messages.size) / 2).toDouble())
        for (i in 0..<padding) lines.add(RandomUtil.nextColorOrDecoration())
        lines.addAll(messages)
        for (i in 0..<padding) lines.add(RandomUtil.nextColorOrDecoration())
        return lines.toTypedArray()
    }

    /**
     * 在消息中插入点号 '.'。域名和数字会被忽略。
     *
     * @param message 要处理的消息
     * @return 插入点号后的消息
     */
    @JvmStatic
    fun insertDot(message: String): String {
        var message: String = message
        if (message.isEmpty()) return ""
        val lastChar: String = message.substring(message.length - 1)
        val words: Array<String> = message.split(Regex("\\s")).toTypedArray()
        val lastWord: String = words[words.size - 1]
        if (!isDomain(lastWord) && lastChar.matches(Regex("(?i)[a-zЀ-ӿ]"))) message =
            message.toString() + "."
        return message
    }

    /**
     * 将句子首字母大写。域名会被忽略，可检测多个
     * 句子。
     *
     * @param message 要检查的消息
     * @return 首字母大写后的消息
     */
    @JvmStatic
    fun capitalizeFirst(message: String): String {
        if (message.isEmpty()) return ""
        val sentences: Array<String> = message.split(Regex("(?<=[!?\\.])\\s")).toTypedArray()
        var tempMessage: String = ""
        for (sentence in sentences) {
            var sentence: String = sentence
            try {
                val word: String = message.split(Regex("\\s"))[0]
                if (!isDomain(word)) sentence =
                    sentence.substring(0, 1).uppercase() + sentence.substring(1)
                tempMessage = (tempMessage + sentence).toString() + " "
            } catch (ex: ArrayIndexOutOfBoundsException) {
            }
        }
        // Probably an exotic language, silence
        return tempMessage.trim()
    }

    /**
     * 将字符串中所有以空白分隔的单词转为首字母大写形式，
     * 即每个单词由一个标题大小写字符开头，后跟一串
     * 小写字符。
     *
     * 空白由 [Character.isWhitespace] 定义。
     * 输入字符串为 `null` 时返回 `null`。
     * 大写使用 Unicode 标题大小写，通常等同于
     * 大写。
     *
     * ```
     * capitalizeFully(null)        = null
     * capitalizeFully("")          = ""
     * capitalizeFully("i am FINE") = "I Am Fine"
     * ```
     *  *
     *
     * @param message  要做首字母大写的字符串，可为 null
     * @return 大写后的字符串，若输入字符串为 null 则返回 `null`
     */
    @JvmStatic
    fun capitalizeFully(message: String): String {
        return capitalizeFully(message, null as CharArray)
    }

    private fun capitalizeFully(str: String, delimiters: CharArray): String {
        var str: String = str
        val delimLen: Int = if (delimiters == null) -1 else delimiters.size
        if (str != null && str.length !== 0 && delimLen != 0) {
            str = str.lowercase()
            return capitalize(str, delimiters)
        }
        return str
    }

    /**
     * 将字符串中所有以空白分隔的单词首字母大写。
     * 仅改变每个单词的首字母。
     *
     * 空白由 [Character.isWhitespace] 定义。
     * 输入字符串为 `null` 时返回 `null`。
     * 大写使用 Unicode 标题大小写，通常等同于
     * 大写。
     *
     * ```
     * capitalize(null)        = null
     * capitalize("")          = ""
     * capitalize("i am FINE") = "I Am FINE"
     * capitalize("&7i am FINE") = "I Am FINE" // 支持颜色！
     * ```
     *  *
     *
     * @author Apache Commons - WordUtils
     * @param message  要做首字母大写的字符串，可为 null
     * @return 大写后的字符串，若输入字符串为 null 则返回 `null`
     */
    @JvmStatic
    fun capitalize(message: String): String {
        return capitalize(message, null as CharArray)
    }

    private fun capitalize(str: String, delimiters: CharArray): String {
        val delimLen: Int = if (delimiters == null) -1 else delimiters.size
        if (str != null && str.length !== 0 && delimLen != 0) {
            val strLen: Int = str.length
            val buffer: StringBuffer = StringBuffer(strLen)
            var capitalizeNext: Boolean = true
            for (i in 0..<strLen) {
                val ch: Char = str.get(i)
                if (isDelimiter(ch, delimiters)) {
                    buffer.append(ch)
                    capitalizeNext = true
                } else if (capitalizeNext) {
                    buffer.append(Character.toTitleCase(ch))
                    capitalizeNext = false
                } else buffer.append(ch)
            }
            return buffer.toString()
        }
        return str
    }

    private fun isDelimiter(ch: Char, delimiters: CharArray): Boolean {
        if (delimiters == null) return Character.isWhitespace(ch)
        var i: Int = 0
        val isize: Int = delimiters.size
        while (i < isize) {
            if (ch == delimiters[i]) return true
            ++i
        }
        return false
    }

    /**
     * 将消息中句子的第二个字符转小写。
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun lowercaseSecondChar(message: String): String {
        if (message.isEmpty()) return ""
        val sentences: Array<String> = message.split(Regex("(?<=[!?\\.])\\s")).toTypedArray()
        var tempMessage: String = ""
        for (sentence in sentences) {
            var sentence: String = sentence
            try {
                if (sentence.length > 2) if (!isDomain(message.split(Regex("\\s"))[0]) && sentence.length > 2 && Character.isUpperCase(
                        sentence.get(0)
                    ) && Character.isLowerCase(sentence.get(2))
                ) sentence = sentence.substring(0, 1) + sentence.substring(1, 2).lowercase() + sentence.substring(2)
                tempMessage = (tempMessage + sentence).toString() + " "
            } catch (ex: NullPointerException) {
            }
        }
        return tempMessage.trim()
    }

    /**
     * [Matcher.quoteReplacement] 的改进版
     * 我们还会转义 ()+ 等额外字符
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun quoteReplacement(message: String): String {
        val builder: StringBuilder = StringBuilder()
        for (index in 0..<message.length) {
            val c: Char = message.get(index)
            if (c == ' ' || c == '\\' || c == '$' || c == '(' || c == ')' || c == '+' || c == '.' || c == '-' || c == '_' || c == '^') builder.append(
                '\\'
            )
            builder.append(c)
        }
        return builder.toString()
    }

    /**
     * 尝试移除给定输入中的所有 emoji
     *
     * @author https://stackoverflow.com/a/32101331
     * @param message
     * @return
     */
    @JvmStatic
    fun removeEmoji(message: String): String {
        if (message == null) return ""
        val regex: String = "[^\\p{L}\\p{N}\\p{P}\\p{Z}]"
        val pattern: Pattern = Pattern.compile(regex, Pattern.UNICODE_CHARACTER_CLASS)
        val matcher: Matcher = pattern.matcher(message)
        return matcher.replaceAll("")
    }

    /**
     * 消息中有多少大写字母（百分比）。
     *
     * @param message 要检查的消息
     *
     * @return 消息中大写字母所占百分比（0 到 100）
     */
    @JvmStatic
    fun getCapsPercentage(message: String): Double {
        if (message.isEmpty()) return 0.0
        val sentences: Array<String> = Common.stripColors(message).split(" ").toTypedArray()
        var messageToCheck: String = ""
        var upperCount: Double = 0.0
        for (sentence in sentences) if (!isDomain(sentence)) messageToCheck += sentence.toString() + " "
        for (ch in messageToCheck.toCharArray()) if (Character.isUpperCase(ch)) upperCount++
        return upperCount / messageToCheck.length
    }

    /**
     * 消息中有多少个大写字母。
     *
     * @param message 要检查的消息
     * @param ignored 要忽略的字符串列表（白名单）
     *
     * @return 消息中大写字母的数量
     */
    @JvmStatic
    fun getCapsInRow(message: String, ignored: MutableList<String>): Int {
        if (message.isEmpty()) return 0
        val caps: IntArray = splitCaps(Common.stripColors(message), ignored)
        var sum: Int = 0
        var sumTemp: Int = 0
        for (i in caps) if (i == 1) {
            sumTemp++
            sum = Math.max(sum, sumTemp)
        } else sumTemp = 0
        return sum
    }

    /**
     * 消息中有多少个大写字母。
     *
     * @param message 要检查的消息
     * @param list 要忽略的字符串列表（白名单）
     *
     * @return 消息中大写字母的数量
     */
    @JvmStatic
    fun getCapsInRow(message: String, list: Whiteblacklist): Int {
        if (message.isEmpty()) return 0
        val caps: IntArray = splitCaps(Common.stripColors(message), list)
        var sum: Int = 0
        var sumTemp: Int = 0
        for (i in caps) if (i == 1) {
            sumTemp++
            sum = Math.max(sum, sumTemp)
        } else sumTemp = 0
        return sum
    }

    /**
     * 计算两个字符串之间的相似度（0.00 到 1.00 之间的小数）。
     *
     * @param first
     * @param second
     *
     * @return
     */
    @JvmStatic
    fun getSimilarityPercentage(first: String, second: String): Double {
        var first: String = first
        var second: String = second
        if (first.isEmpty() && second.isEmpty()) return 1.0
        first = removeSimilarity(first)
        second = removeSimilarity(second)
        var longer: String = first
        var shorter: String = second
        if (first.length < second.length) {
            // longer should always have greater length
            longer = second
            shorter = first
        }
        val longerLength: Int = longer.length
        if (longerLength == 0) return 0.0 /* both strings are zero length */
        return (longerLength - editDistance(longer, shorter)) / longerLength.toDouble()
    }

    /*
	 * Remove any similarity traits of a message such as removing colors,
	 * lowercasing it, removing diacritic
	 */
    private fun removeSimilarity(message: String): String {
        var message: String = message
        if (SimplePlugin.getInstance().similarityStripAccents()) message =
            replaceDiacritic(message)
        message = Common.stripColors(message)
        message = message.lowercase()
        return message
    }

    /**
     * 若给定字符串是 http(s) 和/或 www 域名则返回 true
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun isDomain(message: String): Boolean {
        return Common.regExMatch(
            "(https?:\\/\\/(?:www\\.|(?!www))[^\\s\\.]+\\.[^\\s]{2,}|www\\.[^\\s]+\\.[^\\s]{2,})",
            message
        )
    }

    /**
     * 将特殊重音字母替换为其非重音形式
     * 例如 á 会被替换为 a
     *
     * @param message
     * @return
     */
    @JvmStatic
    fun replaceDiacritic(message: String): String {
        return Normalizer.normalize(message, Normalizer.Form.NFD).replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    /**
     * 若给定消息包含 [JSON] 或任何交互部分（如 &lt;toast&gt; or &lt;actionbar&gt;）则返回 true
     * @param msg
     * @return
     */
    @JvmStatic
    fun isInteractive(msg: String): Boolean {
        return msg.startsWith("[JSON]") || msg.startsWith("<toast>") || msg.startsWith("<title>") || msg.startsWith("<actionbar>") || msg.startsWith(
            "<bossbar>"
        )
    }

    /**
     * 使用两种颜色作为起止色，自动为给定字符串添加渐变
     *
     * @param message
     * @param fromColor
     * @param toColor 颜色，例如 #FF1122、&c 或 red
     * @return
     */
    @JvmStatic
    fun generateGradient(message: String, fromColor: String, toColor: String): String {
        return generateGradient(message, CompChatColor.of(fromColor), CompChatColor.of(toColor))
    }

    /**
     * 使用两种颜色作为起止色，自动为给定字符串添加渐变
     *
     * @param message
     * @param fromColor
     * @param toColor
     * @return
     */
    @JvmStatic
    fun generateGradient(message: String, fromColor: CompChatColor, toColor: CompChatColor): String {
        return generateGradient(message, fromColor.getColor()!!, toColor.getColor()!!)
    }

    /**
     * 使用两种颜色作为起止色，自动为给定字符串添加渐变
     *
     * @param message
     * @param fromColor
     * @param toColor
     * @return
     */
    @JvmStatic
    fun generateGradient(message: String, fromColor: Color, toColor: Color): String {
        if (!MinecraftVersion.atLeast(V.v1_16)) return message
        val letters: CharArray = message.toCharArray()
        var gradient: String = ""
        val decorations: MutableList<String> = ArrayList()
        var i: Int = 0
        while (i < letters.size) {
            val letter: Char = letters[i]
            // Support color decoration and insert it manually after each character
            if (letter == ChatColor.COLOR_CHAR && i + 1 < letters.size) {
                val decoration: Char = letters[i + 1]
                if (decoration == 'k') decorations.add(ChatColor.MAGIC.toString())
                else if (decoration == 'l') decorations.add(ChatColor.BOLD.toString())
                else if (decoration == 'm') decorations.add(ChatColor.STRIKETHROUGH.toString())
                else if (decoration == 'n') decorations.add(ChatColor.UNDERLINE.toString())
                else if (decoration == 'o') decorations.add(ChatColor.ITALIC.toString())
                else if (decoration == 'r') decorations.add(ChatColor.RESET.toString())
                i++
                i++
                continue
            }
            val ratio: Float = i.toFloat() / letters.size.toFloat()
            val red: Int = (toColor.getRed() * ratio + fromColor.getRed() * (1 - ratio)) as Int
            val green: Int = (toColor.getGreen() * ratio + fromColor.getGreen() * (1 - ratio)) as Int
            val blue: Int = (toColor.getBlue() * ratio + fromColor.getBlue() * (1 - ratio)) as Int
            val stepColor: Color = Color(red, green, blue)
            gradient += "${CompChatColor.of(stepColor)}${decorations.joinToString("")}${letters[i]}"
            i++
        }
        return gradient
    }

    // --------------------------------------------------------------------------------
    // Helpers
    // --------------------------------------------------------------------------------
    // Example implementation of the Levenshtein Edit Distance
    // See http://rosettacode.org/wiki/Levenshtein_distance#Java
    private fun editDistance(first: String, second: String): Int {
        var first: String = first
        var second: String = second
        first = first.lowercase()
        second = second.lowercase()
        val costs: IntArray = IntArray(second.length + 1)
        for (i in 0..first.length) {
            var lastValue: Int = i
            for (j in 0..second.length) if (i == 0) costs[j] = j
            else if (j > 0) {
                var newValue: Int = costs[j - 1]
                if (first.get(i - 1) !== second.get(j - 1)) newValue =
                    Math.min(Math.min(newValue, lastValue), costs[j]) + 1
                costs[j - 1] = lastValue
                lastValue = newValue
            }
            if (i > 0) costs[second.length] = lastValue
        }
        return costs[second.length]
    }

    private fun splitCaps(message: String, ignored: MutableList<String>): IntArray {
        val editedMsg: IntArray = IntArray(message.length)
        val parts: Array<String> = message.split(" ").toTypedArray()
        for (i in parts.indices) for (whitelisted in ignored) if (whitelisted.equals(parts[i], ignoreCase = true)) parts[i] =
            parts[i].lowercase()
        for (i in parts.indices) if (isDomain(parts[i])) parts[i] = parts[i].lowercase()
        val msg: String = parts.joinToString(" ")
        for (i in 0..<msg.length) if (Character.isUpperCase(msg.get(i)) && Character.isLetter(msg.get(i))) editedMsg[i] =
            1
        else editedMsg[i] = 0
        return editedMsg
    }

    private fun splitCaps(message: String, list: Whiteblacklist): IntArray {
        val editedMsg: IntArray = IntArray(message.length)
        val parts: Array<String> = message.split(" ").toTypedArray()
        for (i in parts.indices) if (list.isInList(parts[i])) parts[i] = parts[i].lowercase()
        for (i in parts.indices) if (isDomain(parts[i])) parts[i] = parts[i].lowercase()
        val msg: String = parts.joinToString(" ")
        for (i in 0..<msg.length) if (Character.isUpperCase(msg.get(i)) && Character.isLetter(msg.get(i))) editedMsg[i] =
            1
        else editedMsg[i] = 0
        return editedMsg
    }
}

/**
 * 包含所有允许的 Minecraft 字母的信息
 */
@Deprecated("不能正确格式化粗体和新的 Minecraft Unicode 字母")
internal enum class DefaultFontInfo(character: Char, length: Int) {
    A('A', 5), a('a', 5), B('B', 5), b('b', 5), C('C', 5), c('c', 5), D('D', 5), d('d', 5), E('E', 5), e('e', 5), F(
        'F',
        5
    ),
    f('f', 4), G('G', 5), g('g', 5), H('H', 5), h('h', 5), I('I', 3), i('i', 1), J('J', 5), j('j', 5), K('K', 5), k(
        'k',
        4
    ),
    L('L', 5), l('l', 1), M('M', 5), m('m', 5), N('N', 5), n('n', 5), O('O', 5), o('o', 5), P('P', 5), p('p', 5), Q(
        'Q',
        5
    ),
    q('q', 5), R('R', 5), r('r', 5), S('S', 5), s('s', 5), T('T', 5), t('t', 4), U('U', 5), u('u', 5), V('V', 5), v(
        'v',
        5
    ),
    W('W', 5), w('w', 5), X('X', 5), x('x', 5), Y('Y', 5), y('y', 5), Z('Z', 5), z('z', 5), NUM_1('1', 5), NUM_2(
        '2',
        5
    ),
    NUM_3('3', 5), NUM_4('4', 5), NUM_5('5', 5), NUM_6('6', 5), NUM_7('7', 5), NUM_8('8', 5), NUM_9('9', 5), NUM_0(
        '0',
        5
    ),
    EXCLAMATION_POINT('!', 1), AT_SYMBOL('@', 6), NUM_SIGN('#', 5), DOLLAR_SIGN('$', 5), PERCENT('%', 5), UP_ARROW(
        '^',
        5
    ),
    AMPERSAND('&', 5), ASTERISK('*', 5), LEFT_PARENTHESIS('(', 4), RIGHT_PERENTHESIS(')', 4), MINUS('-', 5), UNDERSCORE(
        '_',
        5
    ),
    PLUS_SIGN('+', 5), EQUALS_SIGN('=', 5), LEFT_CURL_BRACE('{', 4), RIGHT_CURL_BRACE('}', 4), LEFT_BRACKET(
        '[',
        3
    ),
    RIGHT_BRACKET(']', 3), COLON(':', 1), SEMI_COLON(';', 1), DOUBLE_QUOTE('\"', 3), SINGLE_QUOTE('\'', 1), LEFT_ARROW(
        '<',
        4
    ),
    RIGHT_ARROW('>', 4), QUESTION_MARK('?', 5), SLASH('/', 5), BACK_SLASH('\\', 5), LINE('|', 1), TILDE('~', 5), TICK(
        '`',
        2
    ),
    PERIOD('.', 1), COMMA(',', 1), SPACE(' ', 4), DEFAULT('a', 4);

    private val character: Char
    private val length: Int

    init {
        this.character = character
        this.length = length
    }

    fun getCharacter(): Char {
        return this.character
    }

    fun getLength(): Int {
        return this.length
    }

    fun getBoldLength(): Int {
        if (this == SPACE) return this.getLength()
        return this.length + 1
    }

    companion object {
        @JvmStatic
        fun getDefaultFontInfo(c: Char): DefaultFontInfo {
            for (dFI in entries) if (dFI.getCharacter() == c) return dFI
            return DEFAULT
        }
    }
}
