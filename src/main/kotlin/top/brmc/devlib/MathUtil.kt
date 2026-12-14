package top.brmc.devlib

import java.text.DecimalFormat
import java.util.Arrays
import java.util.NavigableMap
import java.util.TreeMap
import org.bukkit.util.Vector

/**
 * 数学运算工具类。
 */
object MathUtil {
    /**
     * 将整数格式化为带 1 位小数的完整小数的格式化器
     */
    private val oneDigitFormat: DecimalFormat = DecimalFormat("#.#")

    /**
     * 将整数格式化为带 2 位小数的完整小数的格式化器
     */
    private val twoDigitsFormat: DecimalFormat = DecimalFormat("#.##")

    /**
     * 将整数格式化为带 3 位小数的完整小数的格式化器
     */
    private val threeDigitsFormat: DecimalFormat = DecimalFormat("#.###")

    /**
     * 将整数格式化为带 5 位小数的完整小数的格式化器
     */
    private val fiveDigitsFormat: DecimalFormat = DecimalFormat("#.#####")

    /**
     * 保存所有有效罗马数字
     */
    private val romanNumbers: NavigableMap<Int, String> = TreeMap()

    // Load the roman numbers
    init {
        romanNumbers.put(1000, "M")
        romanNumbers.put(900, "CM")
        romanNumbers.put(500, "D")
        romanNumbers.put(400, "CD")
        romanNumbers.put(100, "C")
        romanNumbers.put(90, "XC")
        romanNumbers.put(50, "L")
        romanNumbers.put(40, "XL")
        romanNumbers.put(10, "X")
        romanNumbers.put(9, "IX")
        romanNumbers.put(5, "V")
        romanNumbers.put(4, "IV")
        romanNumbers.put(1, "I")
    }

    // ----------------------------------------------------------------------------------------------------
    // Number manipulation
    // ----------------------------------------------------------------------------------------------------
    /**
     * 返回给定数字的罗马数字表示
     *
     * @param number
     * @return
     */
    @JvmStatic
    fun toRoman(number: Int): String {
        if (number == 0) return "0" // Actually, Romans did not know zero lol

        val literal: Int = romanNumbers.floorKey(number)!!
        if (number == literal) return romanNumbers.get(number)!!
        return romanNumbers.get(literal)!! + toRoman(number - literal)
    }

    /**
     * 返回给定数字数组中的最大整数
     *
     * @param numbers
     * @return
     */
    @JvmStatic
    fun max(vararg numbers: Int): Int {
        return Arrays.stream(numbers).max().getAsInt()
    }

    /**
     * 见 [Math.floor]
     *
     * @param d1
     * @return
     */
    @JvmStatic
    fun floor(d1: Double): Long {
        val i: Long = d1.toLong()
        return if (d1 >= i) i else i - 1
    }

    /**
     * 见 [Math.ceil]
     *
     * @param f1
     * @return
     */
    @JvmStatic
    fun ceiling(f1: Double): Long {
        val i: Long = f1.toLong()
        return if (f1 >= i) i else i - 1
    }

    /**
     * 见 [range]
     *
     * @param value 实际值
     * @param min   最小限制
     * @param max   最大限制
     * @return 范围内的值
     */
    @JvmStatic
    fun range(value: Double, min: Double, max: Double): Double {
        return Math.min(Math.max(value, min), max)
    }

    /**
     * 获取范围内值。若值小于 min 则返回 min，若大于 max 则返回 max。
     *
     * @param value 实际值
     * @param min   最小限制
     * @param max   最大限制
     * @return 范围内的值
     */
    @JvmStatic
    fun range(value: Int, min: Int, max: Int): Int {
        return Math.min(Math.max(value, min), max)
    }

    /**
     * 若给定值高于 min 则返回它，否则返回 min
     *
     * @param value
     * @param min
     * @return
     */
    @JvmStatic
    fun atLeast(value: Double, min: Double): Double {
        return if (value > min) value else min
    }

    /**
     * 若给定值高于 min 则返回它，否则返回 min
     *
     * @param value
     * @param min
     * @return
     */
    @JvmStatic
    fun atLeast(value: Int, min: Int): Int {
        return if (value > min) value else min
    }

    /**
     * 将给定数字增加给定百分比（0 到 100）
     *
     * @param number
     * @param percent
     * @return
     */
    @JvmStatic
    fun increase(number: Int, percent: Double): Int {
        val myNumber: Double = number.toDouble()
        val percentage: Double = myNumber / 100 * percent
        return Math.round(myNumber + percentage) as Int
    }

    /**
     * 将给定数字增加给定百分比（0 到 100）
     *
     * @param number
     * @param percent
     * @return
     */
    @JvmStatic
    fun increase(number: Double, percent: Double): Double {
        val percentage: Double = number / 100 * percent
        return number + percentage
    }

    /**
     * 计算给定数字占最大值的百分比（完成度），
     * 范围 0 到 100
     *
     * @param number
     * @param maximum
     * @return 给定数字占最大值的 0 到 100 部分
     */
    @JvmStatic
    fun percent(number: Double, maximum: Double): Int {
        return (number / maximum * 100).toInt()
    }

    /**
     * 返回给定值的平均小数
     *
     * @param values
     * @return
     */
    @JvmStatic
    fun average(values: MutableCollection<Double>): Double {
        Valid.checkBoolean(values.size > 0, "No values given!")
        var sum: Double = 0.0
        for (value in values) sum += value
        return formatTwoDigitsD(sum / values.size)
    }

    /**
     * 返回给定值的平均小数
     *
     * @param values
     * @return
     */
    @JvmStatic
    fun average(vararg values: Double?): Double {
        Valid.checkBoolean(values.size > 0, "No values given!")
        var sum: Double = 0.0
        for (`val` in values) sum += `val` ?: throw NullPointerException()
        return formatTwoDigitsD(sum / values.size)
    }

    // ----------------------------------------------------------------------------------------------------
    // Vectors
    // ----------------------------------------------------------------------------------------------------
    /**
     * 将给定向量旋转给定角度（单位：度）
     * 建议实现缓存或预计算以获得最佳性能。
     *
     * @param vector
     * @param angle
     * @return
     */
    @JvmStatic
    fun rotateAroundAxisX(vector: Vector, angle: Double): Vector {
        var angle: Double = angle
        angle = Math.toRadians(angle)
        val cos: Double = Math.cos(angle)
        val sin: Double = Math.sin(angle)
        val y: Double = vector.getY() * cos - vector.getZ() * sin
        val z: Double = vector.getY() * sin + vector.getZ() * cos
        return vector.setY(y).setZ(z)
    }

    /**
     * 将给定向量旋转给定角度（单位：度）
     * 建议实现缓存或预计算以获得最佳性能。
     *
     * @param v
     * @param angle
     * @return
     */
    @JvmStatic
    fun rotateAroundAxisY(v: Vector, angle: Double): Vector {
        var angle: Double = angle
        angle = -angle
        angle = Math.toRadians(angle)
        val cos: Double = Math.cos(angle)
        val sin: Double = Math.sin(angle)
        val x: Double = v.getX() * cos + v.getZ() * sin
        val z: Double = v.getX() * -sin + v.getZ() * cos
        return v.setX(x).setZ(z)
    }

    /**
     * 将给定向量旋转给定角度（单位：度）
     * 建议实现缓存或预计算以获得最佳性能。
     *
     * @param v
     * @param angle
     * @return
     */
    @JvmStatic
    fun rotateAroundAxisZ(v: Vector, angle: Double): Vector {
        var angle: Double = angle
        angle = Math.toRadians(angle)
        val cos: Double = Math.cos(angle)
        val sin: Double = Math.sin(angle)
        val x: Double = v.getX() * cos - v.getY() * sin
        val y: Double = v.getX() * sin + v.getY() * cos
        return v.setX(x).setY(y)
    }

    // ----------------------------------------------------------------------------------------------------
    // Formatting
    // ----------------------------------------------------------------------------------------------------
    /**
     * 将给定数字格式化为一位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatOneDigit(value: Double): String {
        return oneDigitFormat.format(value).replace(",", ".")
    }

    /**
     * 将给定数字格式化为一位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatOneDigitD(value: Double): Double {
        Valid.checkBoolean(!value.isNaN(), "Value must not be NaN")
        return java.lang.Double.parseDouble(oneDigitFormat.format(value).replace(",", "."))
    }

    /**
     * 将给定数字格式化为两位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatTwoDigits(value: Double): String {
        return twoDigitsFormat.format(value).replace(",", ".")
    }

    /**
     * 将给定数字格式化为两位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatTwoDigitsD(value: Double): Double {
        Valid.checkBoolean(!value.isNaN(), "Value must not be NaN")
        return java.lang.Double.parseDouble(twoDigitsFormat.format(value).replace(",", "."))
    }

    /**
     * 将给定数字格式化为三位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatThreeDigits(value: Double): String {
        return threeDigitsFormat.format(value).replace(",", ".")
    }

    /**
     * 将给定数字格式化为三位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatThreeDigitsD(value: Double): Double {
        Valid.checkBoolean(!value.isNaN(), "Value must not be NaN")
        return java.lang.Double.parseDouble(threeDigitsFormat.format(value).replace(",", "."))
    }

    /**
     * 将给定数字格式化为五位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatFiveDigits(value: Double): String {
        return fiveDigitsFormat.format(value).replace(",", ".")
    }

    /**
     * 将给定数字格式化为五位数
     *
     * @param value
     * @return
     */
    @JvmStatic
    fun formatFiveDigitsD(value: Double): Double {
        Valid.checkBoolean(!value.isNaN(), "Value must not be NaN")
        return java.lang.Double.parseDouble(fiveDigitsFormat.format(value).replace(",", "."))
    }

    // ----------------------------------------------------------------------------------------------------
    // Calculating
    // ----------------------------------------------------------------------------------------------------
    /**
     * 计算给定表达式，例如 5*(4-2) 返回……让我算算！
     *
     * @param expression
     * @return
     */
    @JvmStatic
    fun calculate(expression: String): Double {
        class Parser {
            var pos: Int = -1
            var c: Int = 0

            fun eatChar() {
                this.c = if (++this.pos < expression.length) expression.get(this.pos).code else -1
            }

            fun eatSpace() {
                while (Character.isWhitespace(this.c)) this.eatChar()
            }

            fun parse(): Double {
                this.eatChar()
                val v: Double = this.parseExpression()
                if (this.c != -1) throw CalculatorException("Unexpected: " + this.c.toChar())
                return v
            }

            // Grammar:
            // expression = term | expression `+` term | expression `-` term
            // term = factor | term `*` factor | term `/` factor | term brackets
            // factor = brackets | number | factor `^` factor
            // brackets = `(` expression `)`
            fun parseExpression(): Double {
                var v: Double = this.parseTerm()
                while (true) {
                    this.eatSpace()
                    if (this.c == '+'.code) {
                        // addition
                        this.eatChar()
                        v += this.parseTerm()
                    } else if (this.c == '-'.code) {
                        // subtraction
                        this.eatChar()
                        v -= this.parseTerm()
                    } else return v
                }
            }

            fun parseTerm(): Double {
                var v: Double = this.parseFactor()
                while (true) {
                    this.eatSpace()
                    if (this.c == '/'.code) {
                        // division
                        this.eatChar()
                        v /= this.parseFactor()
                    } else if (this.c == '*'.code || this.c == '('.code) {
                        // multiplication
                        if (this.c == '*'.code) this.eatChar()
                        v *= this.parseFactor()
                    } else return v
                }
            }

            fun parseFactor(): Double {
                var v: Double
                var negate: Boolean = false
                this.eatSpace()
                if (this.c == '+'.code || this.c == '-'.code) {
                    // unary plus & minus
                    negate = this.c == '-'.code
                    this.eatChar()
                    this.eatSpace()
                }
                if (this.c == '('.code) {
                    // brackets
                    this.eatChar()
                    v = this.parseExpression()
                    if (this.c == ')'.code) this.eatChar()
                } else {
                    // numbers
                    val sb: StringBuilder = StringBuilder()
                    while (this.c >= '0'.code && this.c <= '9'.code || this.c == '.'.code) {
                        sb.append(this.c.toChar())
                        this.eatChar()
                    }
                    if (sb.length === 0) throw CalculatorException("Unexpected: " + this.c.toChar())
                    v = java.lang.Double.parseDouble(sb.toString())
                }
                this.eatSpace()
                if (this.c == '^'.code) {
                    // exponentiation
                    this.eatChar()
                    v = Math.pow(v, this.parseFactor())
                }
                if (negate) v = -v // unary minus is applied after exponentiation; e.g. -3^2=-9

                return v
            }
        }
        return Parser().parse()
    }


    /**
     * 计算错误数字时抛出的异常（例如除以 0）
     *
     * 见 [MathUtil.calculate]
     */
    class CalculatorException(message: String) : RuntimeException(message) {
        companion object {
            private const val serialVersionUID: Long = 1L
        }
    }
}
