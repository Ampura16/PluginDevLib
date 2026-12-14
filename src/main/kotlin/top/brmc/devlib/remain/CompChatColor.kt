package top.brmc.devlib.remain

import java.awt.Color
import java.util.Arrays
import java.util.HashMap
import java.util.Locale
import java.util.Objects
import top.brmc.devlib.ItemUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid

/**
 * 所有受支持的聊天颜色值的简单枚举。
 *
 * @author md_5, backported for comp. reasons by kangarko
 */
class CompChatColor private constructor(
    /**
     * 表示此颜色的代码，例如 a、r 等。
     */
    private val code: Char,

    /**
     * 此颜色的名称
     */
    private val name: String,

    /**
     * 此 ChatColor 的 RGB 颜色。非颜色（格式）为 null
     */
    private val color: Color?,

    /**
     * 此颜色的颜色字符，前面加上 [COLOR_CHAR]。
     */
    private val toString: String
) {
    private constructor(code: Char, name: String) : this(code, name, null)

    private constructor(code: Char, name: String, color: Color?) : this(
        code,
        name,
        color,
        String(charArrayOf(COLOR_CHAR, code))
    ) {
        BY_CHAR.put(code, this)
        BY_NAME.put(name.uppercase(Locale.ROOT), this)
    }

    private constructor(name: String, toString: String, rgb: Int) : this('#', name, Color(rgb), toString)

    override fun hashCode(): Int {
        var hash: Int = 7
        hash = 53 * hash + Objects.hashCode(this.toString)
        return hash
    }

    override fun equals(other: Any?): Boolean {
        val obj = other
        if (this === obj) return true
        if (obj == null || this.javaClass !== obj.javaClass) return false
        return Objects.equals(this.toString, (obj as CompChatColor).toString)
    }

    /**
     * 获取颜色代码
     *
     * @return 颜色代码
     */
    fun getCode(): Char {
        Valid.checkBoolean(this.code != '#', "Cannot retrieve color code for HEX colors")
        return this.code
    }

    /**
     * 若该颜色为 HEX 则返回 true
     *
     * @return
     */
    fun isHex(): Boolean {
        return this.code == '#'
    }

    /**
     * 返回颜色的字面值，并用该颜色本身着色 :)
     *
     * 示例：返回 "&6Gold"、"&cRed"，或在前面带有 MC 聊天会解析的实际十六进制代码的 #cc44ff。
     *
     * @return
     */
    fun toColorizedChatString(): String {
        return  /* prints color */this.toString + this.toChatString()
    }

    /**
     * 输出可在 Minecraft 聊天中使用的颜色表面值，
     * 例如输出 "Gold" 而不是实际的金色魔法字母，或输出 #cc44ff 而不是真正为聊天着色。
     *
     * @return
     */
    fun toChatString(): String {
        return if (this.isHex()) "\\\\" + this.getName() else ItemUtil.bountifyCapitalized(this.getName())
    }

    /**
     * 返回可保存到 YAML 配置的字符串
     *
     * @return
     */
    fun toSaveableString(): String {
        return this.getName()
    }

    /**
     * 这会把颜色转换为实际颜色；要获取可保存的颜色请使用 getName！
     */
    override fun toString(): String {
        return this.toString
    }

    /**
     * 此颜色的名称
     */
    fun getName(): String {
        return this.name
    }

    /**
     * 此 ChatColor 的 RGB 颜色。非颜色（格式）为 null
     */
    fun getColor(): Color? {
        return this.color
    }

    companion object {
        /**
         * 所有聊天颜色代码的前缀特殊字符。如果你需要
         * 从自定义格式动态转换颜色代码，请使用它。
         */
        const val COLOR_CHAR: Char = '§'
        @JvmField
        val ALL_CODES: String = "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx"

        /**
         * 以其颜色字符为键的颜色实例。
         */
        private val BY_CHAR: MutableMap<Char, CompChatColor> = HashMap()

        /**
         * 以其名称为键的颜色实例。
         */
        private val BY_NAME: MutableMap<String, CompChatColor> = HashMap()

        /**
         * 表示 MC 1.16 之前可用的颜色
         */
        private val LEGACY_COLORS: Array<Color> = arrayOf<Color>(
            Color(0, 0, 0),
            Color(0, 0, 170),
            Color(0, 170, 0),
            Color(0, 170, 170),
            Color(170, 0, 0),
            Color(170, 0, 170),
            Color(255, 170, 0),
            Color(170, 170, 170),
            Color(85, 85, 85),
            Color(85, 85, 255),
            Color(85, 255, 85),
            Color(85, 255, 255),
            Color(255, 85, 85),
            Color(255, 85, 255),
            Color(255, 255, 85),
            Color(255, 255, 255)
        )

        /**
         * 表示黑色。
         */
        @JvmField
        val BLACK: CompChatColor = CompChatColor('0', "black", Color(0))

        /**
         * 表示深蓝色。
         */
        @JvmField
        val DARK_BLUE: CompChatColor =
            CompChatColor('1', "dark_blue", Color(170))

        /**
         * 表示深绿色。
         */
        @JvmField
        val DARK_GREEN: CompChatColor =
            CompChatColor('2', "dark_green", Color(43520))

        /**
         * 表示深青色（aqua）。
         */
        @JvmField
        val DARK_AQUA: CompChatColor =
            CompChatColor('3', "dark_aqua", Color(43690))

        /**
         * 表示深红色。
         */
        @JvmField
        val DARK_RED: CompChatColor =
            CompChatColor('4', "dark_red", Color(11141120))

        /**
         * 表示深紫色。
         */
        @JvmField
        val DARK_PURPLE: CompChatColor =
            CompChatColor('5', "dark_purple", Color(11141290))

        /**
         * 表示金色。
         */
        @JvmField
        val GOLD: CompChatColor =
            CompChatColor('6', "gold", Color(16755200))

        /**
         * 表示灰色。
         */
        @JvmField
        val GRAY: CompChatColor =
            CompChatColor('7', "gray", Color(11184810))

        /**
         * 表示深灰色。
         */
        @JvmField
        val DARK_GRAY: CompChatColor =
            CompChatColor('8', "dark_gray", Color(5592405))

        /**
         * 表示蓝色。
         */
        @JvmField
        val BLUE: CompChatColor =
            CompChatColor('9', "blue", Color(5592575))

        /**
         * 表示绿色。
         */
        @JvmField
        val GREEN: CompChatColor =
            CompChatColor('a', "green", Color(5635925))

        /**
         * 表示青色。
         */
        @JvmField
        val AQUA: CompChatColor =
            CompChatColor('b', "aqua", Color(5636095))

        /**
         * 表示红色。
         */
        @JvmField
        val RED: CompChatColor =
            CompChatColor('c', "red", Color(16733525))

        /**
         * 表示淡紫色。
         */
        @JvmField
        val LIGHT_PURPLE: CompChatColor =
            CompChatColor('d', "light_purple", Color(16733695))

        /**
         * 表示黄色。
         */
        @JvmField
        val YELLOW: CompChatColor =
            CompChatColor('e', "yellow", Color(16777045))

        /**
         * 表示白色。
         */
        @JvmField
        val WHITE: CompChatColor =
            CompChatColor('f', "white", Color(16777215))

        /**
         * 表示随机变化的魔法字符。
         */
        @JvmField
        val MAGIC: CompChatColor = CompChatColor('k', "obfuscated")

        /**
         * 使文本加粗。
         */
        @JvmField
        val BOLD: CompChatColor = CompChatColor('l', "bold")

        /**
         * 在文本中间显示删除线。
         */
        @JvmField
        val STRIKETHROUGH: CompChatColor =
            CompChatColor('m', "strikethrough")

        /**
         * 使文本带下划线。
         */
        @JvmField
        val UNDERLINE: CompChatColor = CompChatColor('n', "underline")

        /**
         * 使文本变为斜体。
         */
        @JvmField
        val ITALIC: CompChatColor = CompChatColor('o', "italic")

        /**
         * 重置之前所有的聊天颜色或格式。
         */
        @JvmField
        val RESET: CompChatColor = CompChatColor('r', "reset")

        /**
         * 获取指定代码表示的颜色。
         *
         * @param code 要查找的代码
         * @return 映射到的颜色，不存在则为 null
         */
        @JvmStatic
        fun getByChar(code: Char): CompChatColor? {
            return BY_CHAR.get(code)
        }

        /**
         * 将给定颜色解析为聊天颜色
         *
         * @param color
         * @return
         */
        @JvmStatic
        fun of(color: Color): CompChatColor {
            return of(
                "#" + Integer.toHexString(color.getRGB()).substring(2)
            )
        }

        /**
         * 根据 #123456 HEX 代码、& 颜色代码或名称获取颜色
         *
         * @param string
         * @return
         */
        @JvmStatic
        fun of(string: String): CompChatColor {
            if (string == null) {
                throw NullPointerException("string is marked non-null but is null")
            }
            if (string.startsWith("#") && string.length === 7) {
                // Default to white on ancient MC versions
                if (MinecraftVersion.olderThan(V.v1_7)) return WHITE
                if (!MinecraftVersion.atLeast(V.v1_16)) {
                    val color: Color = getColorFromHex(string)
                    return getClosestLegacyColor(color)!!
                }
                val rgb: Int
                try {
                    rgb = Integer.parseInt(string.substring(1), 16)
                } catch (ex: NumberFormatException) {
                    throw IllegalArgumentException("Illegal hex string " + string)
                }
                val magic: StringBuilder =
                    StringBuilder(COLOR_CHAR.toString() + "x")
                for (c in string.substring(1)
                    .toCharArray()) magic.append(COLOR_CHAR).append(c)
                return CompChatColor(string, magic.toString(), rgb)
            }
            if (string.length === 2) {
                require(string.get(0) === '&') { "Invalid syntax, please use & + color code. Got: " + string }
                val byChar: CompChatColor? =
                    BY_CHAR.get(string.get(1))
                if (byChar != null) return byChar
            } else {
                val byName: CompChatColor? =
                    BY_NAME.get(string.uppercase(Locale.ROOT))
                if (byName != null) return byName
                if (string.equals("magic", ignoreCase = true)) return MAGIC
            }
            throw IllegalArgumentException("Could not parse CompChatColor " + string)
        }

        /*
	 * Parse the given HEX into a Java Color object
	 */
        private fun getColorFromHex(hex: String): Color {
            return Color(
                Integer.parseInt(hex.substring(1, 3), 16),
                Integer.parseInt(hex.substring(3, 5), 16),
                Integer.parseInt(hex.substring(5, 7), 16)
            )
        }

        /**
         * 返回与给定颜色最接近的旧版聊天颜色。
         *
         * 使用 MC 1.16 加入 HEX 之前的所有可用颜色。
         *
         * @param color
         * @return
         */
        @JvmStatic
        fun getClosestLegacyColor(color: Color): CompChatColor? {
            if (MinecraftVersion.olderThan(V.v1_16)) {
                if (color.getAlpha() < 128) return null
                var index: Int = 0
                var best: Double = -1.0
                for (i in LEGACY_COLORS.indices) if (areSimilar(
                        LEGACY_COLORS[i],
                        color
                    )
                ) return getColors().get(i)
                for (i in LEGACY_COLORS.indices) {
                    val distance: Double = getDistance(
                        color,
                        LEGACY_COLORS[i]
                    )
                    if (distance < best || best == -1.0) {
                        best = distance
                        index = i
                    }
                }
                return getColors().get(index)
            }
            return of(color)
        }

        /*
	 * Return if colors are nearly identical
	 */
        private fun areSimilar(first: Color, second: Color): Boolean {
            return Math.abs(first.getRed() - second.getRed()) <= 5 && Math.abs(first.getGreen() - second.getGreen()) <= 5 && Math.abs(
                first.getBlue() - second.getBlue()
            ) <= 5
        }

        /*
	 * Returns how different two colors are
	 */
        private fun getDistance(first: Color, second: Color): Double {
            val rmean: Double = (first.getRed() + second.getRed()) / 2.0
            val r: Double = first.getRed().toDouble() - second.getRed().toDouble()
            val g: Double = first.getGreen().toDouble() - second.getGreen().toDouble()
            val b: Int = first.getBlue() - second.getBlue()
            val weightR: Double = 2 + rmean / 256.0
            val weightG: Double = 4.0
            val weightB: Double = 2 + (255 - rmean) / 256.0
            return weightR * r * r + weightG * g * g + weightB * b * b
        }

        /**
         * 将 & 颜色代码替换为段落符号字符
         *
         * @param message
         * @return
         */
        @JvmStatic
        fun translateColorCodes(message: String): String {
            val letters: CharArray = message.toCharArray()
            for (index in 0..<letters.size - 1) if (letters[index] == '&' && "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx".indexOf(
                    letters[index + 1]
                ) > -1
            ) {
                letters[index] = COLOR_CHAR
                letters[index + 1] = letters[index + 1].lowercaseChar()
            }
            return String(letters)
        }

        /**
         * 获取所有已定义颜色和格式的数组。
         *
         * @return 所有颜色和格式的数组副本
         */
        @JvmStatic
        fun values(): Array<CompChatColor> {
            return BY_CHAR.values
                .toTypedArray()
        }

        /**
         * 返回所有颜色的列表
         *
         * @return
         */
        @JvmStatic
        fun getColors(): MutableList<CompChatColor> {
            return Arrays.asList(
                BLACK,
                DARK_BLUE,
                DARK_GREEN,
                DARK_AQUA,
                DARK_RED,
                DARK_PURPLE,
                GOLD,
                GRAY,
                DARK_GRAY,
                BLUE,
                GREEN,
                AQUA,
                RED,
                LIGHT_PURPLE,
                YELLOW,
                WHITE
            )
        }

        /**
         * 返回所有装饰格式的列表
         *
         * @return
         */
        @JvmStatic
        fun getDecorations(): MutableList<CompChatColor> {
            return Arrays.asList(
                MAGIC,
                BOLD,
                STRIKETHROUGH,
                UNDERLINE,
                ITALIC
            )
        }
    }
}
