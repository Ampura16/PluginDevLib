package top.brmc.devlib.slider

import org.bukkit.ChatColor
import top.brmc.devlib.Common
import top.brmc.devlib.MathUtil
import top.brmc.devlib.Valid

/**
 * 彩色文本滑块接收一个字符串，然后从左到右为其
 * 着色，并自动让颜色在文本中移动。
 *
 * 用法示例：动画计分板、菜单标题等。
 */
class ColoredTextSlider private constructor(text: String) : Slider<String> {
    /**
     * 要着色的字符串。
     */
    private val text: String

    /**
     * 每次为字符串中的多少个字母着色？
     */
    private var width: Int = 5

    /**
     * 文本的主颜色。默认为黑色。
     */
    private var primaryColor: String = ChatColor.BLACK.toString()

    /**
     * 着色部分的文本颜色。默认为深红色。
     */
    private var secondaryColor: String = ChatColor.DARK_RED.toString()

    /*
	 * The current head in the slider.
	 */
    private var currentPointer: Int = Integer.MIN_VALUE

    /**
     * 设置文本中应用
     * [getSecondaryColor] 的字母数量。
     *
     * @param width
     * @return
     */
    fun width(width: Int): ColoredTextSlider {
        this.width = width
        return this
    }

    /**
     * 设置文本的主颜色。
     *
     * @param primaryColor
     * @return
     */
    fun primaryColor(primaryColor: String): ColoredTextSlider {
        this.primaryColor = primaryColor
        return this
    }

    /**
     * 设置应用于文本中指定 X 个字母的
     * 次颜色。
     *
     * @param secondaryColor
     * @return
     */
    fun secondaryColor(secondaryColor: String): ColoredTextSlider {
        this.secondaryColor = secondaryColor
        return this
    }

    /**
     * @see top.brmc.devlib.slider.Slider.next
     */
    override fun next(): String {
        if (this.currentPointer == Integer.MIN_VALUE || this.currentPointer == this.text.length) this.currentPointer =
            1 - this.width
        val from: Int = MathUtil.range(this.currentPointer, 0, this.text.length)
        val to: Int = MathUtil.range(this.currentPointer + this.width, 0, this.text.length)
        val before: String = Common.colorize(this.primaryColor + this.text.substring(0, from))
        val part: String = Common.colorize(this.secondaryColor + this.text.substring(from, to))
        val after: String = Common.colorize(this.primaryColor + this.text.substring(to))
        this.currentPointer++
        return before + part + after
    }

    /**
     * 要着色的字符串。
     */
    fun getText(): String {
        return this.text
    }

    /**
     * 每次为字符串中的多少个字母着色？
     */
    fun getWidth(): Int {
        return this.width
    }

    /**
     * 文本的主颜色。默认为黑色。
     */
    fun getPrimaryColor(): String {
        return this.primaryColor
    }

    /**
     * 着色部分的文本颜色。默认为深红色。
     */
    fun getSecondaryColor(): String {
        return this.secondaryColor
    }

    fun getCurrentPointer(): Int {
        return this.currentPointer
    }

    init {
        this.text = text
    }

    companion object {
        /**
         * 为给定文本创建一个新的滑块。
         *
         * @param text
         * @return
         */
        @JvmStatic
        fun from(text: String): ColoredTextSlider {
            Valid.checkBoolean(
                !Common.hasColors(text),
                "Text in a slider may not contain colors: " + text + ", instead, use primaryColor() and secondaryColor()"
            )
            return ColoredTextSlider(text)
        }
    }
}
