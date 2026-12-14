package top.brmc.devlib

import java.util.ArrayList
import java.util.Random
import java.util.function.Predicate
import org.bukkit.ChatColor
import org.bukkit.Chunk
import org.bukkit.Color
import org.bukkit.DyeColor
import org.bukkit.Location

/**
 * 生成随机数的工具类。
 */
object RandomUtil {
    /**
     * 本类的随机实例
     */
    private val random: Random = Random()

    /**
     * 使用 & 字符的聊天颜色符号，包括粗体斜体等装饰
     */
    private val COLORS_AND_DECORATION: CharArray =
        charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f', 'k', 'l', 'n', 'o')

    /**
     * 仅有效聊天颜色，不含装饰
     */
    private val CHAT_COLORS: CharArray =
        charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f')

    /**
     * 英文字母
     */
    private val LETTERS: CharArray = charArrayOf(
        'a',
        'b',
        'c',
        'd',
        'e',
        'f',
        'g',
        'h',
        'i',
        'j',
        'k',
        'l',
        'm',
        'n',
        'o',
        'p',
        'q',
        'r',
        's',
        't',
        'u',
        'v',
        'w',
        'y',
        'z'
    )

    /**
     * 返回随机实例
     *
     * @return
     */
    @JvmStatic
    fun getRandom(): Random {
        return random
    }

    /**
     * 若命中给定百分比则返回 true
     *
     * @param percent 百分比，0 到 100
     * @return
     */
    @JvmStatic
    fun chance(percent: Long): Boolean {
        return chance(percent.toInt())
    }

    /**
     * 若命中给定百分比则返回 true
     *
     * @param percent 百分比，0 到 100
     * @return
     */
    @JvmStatic
    fun chance(percent: Int): Boolean {
        return random.nextDouble() * 100.0 < percent
    }

    /**
     * 若命中给定百分比则返回 true
     *
     * @param percent 百分比，0.00 到 1.00
     * @return
     */
    @JvmStatic
    fun chanceD(percent: Double): Boolean {
        return random.nextDouble() < percent
    }

    /**
     * 返回随机染料颜色
     *
     * @return
     */
    @JvmStatic
    fun nextDyeColor(): DyeColor {
        return DyeColor.values()[random.nextInt(DyeColor.values().size)]
    }

    /**
     * 返回以下格式的随机聊天颜色：& + 颜色字符
     * 例如：&e 代表黄色
     *
     * 也会返回装饰
     *
     * @return
     */
    @JvmStatic
    fun nextColorOrDecoration(): String {
        return "&" + COLORS_AND_DECORATION[nextInt(COLORS_AND_DECORATION.size)]
    }

    /**
     * 生成随机文本，像 lorem ipsum 但完全
     * 不同。
     *
     * @param length
     * @return
     */
    @JvmStatic
    fun nextString(length: Int): String {
        var text: String = ""
        for (i in 0..<length) text += LETTERS[nextInt(LETTERS.size)]
        return text
    }

    /**
     * 返回随机聊天颜色
     *
     * @return
     */
    @JvmStatic
    fun nextChatColor(): ChatColor? {
        val letter: Char =
            CHAT_COLORS[nextInt(CHAT_COLORS.size)]
        return ChatColor.getByChar(letter)
    }

    /**
     * 返回随机鲜艳 Bukkit 颜色，从 7 种颜色中选
     *
     * @return
     */
    @JvmStatic
    fun nextColor(): Color {
        return nextItem<Color>(
            Color.AQUA,
            Color.ORANGE,
            Color.WHITE,
            Color.YELLOW,
            Color.RED,
            Color.GREEN,
            Color.BLUE
        )
    }

    /**
     * 返回范围内随机整数
     *
     * @param min
     * @param max
     * @return
     */
    @JvmStatic
    fun nextBetween(min: Int, max: Int): Int {
        Valid.checkBoolean(min <= max, "Min !< max")
        return min + nextInt(max - min + 1)
    }

    /**
     * 返回随机整数，见 [Random.nextInt]
     *
     * @param boundExclusive
     * @return
     */
    @JvmStatic
    fun nextInt(boundExclusive: Int): Int {
        Valid.checkBoolean(
            boundExclusive > 0,
            "Getting a random number must have the bound above 0, got: " + boundExclusive
        )
        return random.nextInt(boundExclusive)
    }

    /**
     * 按 50% 概率返回随机 true/false
     *
     * @return
     */
    @JvmStatic
    fun nextBoolean(): Boolean {
        return random.nextBoolean()
    }

    /**
     * 返回数组中的随机项
     *
     * @param T
     * @param items
     * @return
     */
    @JvmStatic
    fun <T> nextItem(vararg items: T): T {
        return items[nextInt(items.size)]
    }

    /**
     * 返回列表中的随机项
     *
     * @param T
     * @param items
     * @return
     */
    @JvmStatic
    fun <T> nextItem(items: Iterable<T>): T {
        return nextItem<T>(items, null)
    }

    /**
     * 只在匹配给定条件的项中返回列表中的随机项
     *
     * @param T
     * @param items
     * @param condition 选择时应用的条件
     * @return
     */
    @JvmStatic
    fun <T> nextItem(items: Iterable<T>, condition: Predicate<T>?): T {
        val list: MutableList<T> = if (items is List) ArrayList(items as MutableList<T>) else Common.toList(items)
        // Remove values failing the condition
        if (condition != null) {
            val it: MutableIterator<T> = list.iterator()
            while (it.hasNext()) {
                val item: T = it.next()
                if (!condition.test(item)) it.remove()
            }
        }
        return list.get(nextInt(list.size))
    }

    /**
     * 返回随机位置
     *
     * @param origin
     * @param radius
     * @param is3D 球体搜索为 true，圆柱搜索为 false
     * @return
     */
    @JvmStatic
    fun nextLocation(origin: Location, radius: Double, is3D: Boolean): Location {
        val rectX: Double = random.nextDouble() * radius
        val rectZ: Double = random.nextDouble() * radius
        val offsetX: Double
        val offsetZ: Double
        var offsetY: Double = 0.0
        val transform: Int = random.nextInt(4)
        if (is3D) {
            val rectY: Double = random.nextDouble() * radius
            offsetY = getYCords(transform, rectY)
        }
        if (transform == 0) {
            offsetX = rectX
            offsetZ = rectZ
        } else if (transform == 1) {
            offsetX = -rectZ
            offsetZ = rectX
        } else if (transform == 2) {
            offsetX = -rectX
            offsetZ = -rectZ
        } else {
            offsetX = rectZ
            offsetZ = -rectX
        }
        return origin.clone().add(offsetX, offsetY, offsetZ)
    }

    /**
     * 返回随机位置，介于最小和最大半径之间：
     * 例如：最小半径 500、最大 2000，则返回距原点 500-2000 格的位置
     *
     * @param origin
     * @param minRadius
     * @param maxRadius
     * @param is3D 球体搜索为 true，圆柱搜索为 false
     * @return
     */
    @JvmStatic
    fun nextLocation(
        origin: Location,
        minRadius: Double,
        maxRadius: Double,
        is3D: Boolean
    ): Location {
        Valid.checkBoolean(maxRadius > 0 && minRadius > 0, "Max and min radius must be over 0")
        Valid.checkBoolean(maxRadius > minRadius, "Max radius must be greater than min radius")
        val rectX: Double = random.nextDouble() * (maxRadius - minRadius) + minRadius
        val rectZ: Double = random.nextDouble() * (maxRadius + minRadius) - minRadius
        val offsetX: Double
        val offsetZ: Double
        var offsetY: Double = 0.0
        val transform: Int = random.nextInt(4)
        if (is3D) {
            val rectY: Double =
                random.nextDouble() * (maxRadius + minRadius) - minRadius
            offsetY = getYCords(transform, rectY)
        }
        if (transform == 0) {
            offsetX = rectX
            offsetZ = rectZ
        } else if (transform == 1) {
            offsetX = -rectZ
            offsetZ = rectX
        } else if (transform == 2) {
            offsetX = -rectX
            offsetZ = -rectZ
        } else {
            offsetX = rectZ
            offsetZ = -rectX
        }
        return origin.clone().add(offsetX, offsetY, offsetZ)
    }

    @JvmStatic
    fun getYCords(transform: Int, rectY: Double): Double {
        val offsetY: Double
        val nextY: Double = random.nextDouble()
        if (transform < 2) {
            offsetY = if (nextY >= 0.5) -rectY else rectY
        } else {
            offsetY = if (nextY >= 0.5) rectY else -rectY
        }
        return offsetY
    }

    /**
     * 返回该区块内随机的 x 位置
     *
     * @param chunk
     * @return
     */
    @JvmStatic
    fun nextChunkX(chunk: Chunk): Int {
        return nextInt(16) + (chunk.getX() shl 4) - 16
    }

    /**
     * 返回该区块内随机的 z 位置
     *
     * @param chunk
     * @return
     */
    @JvmStatic
    fun nextChunkZ(chunk: Chunk): Int {
        return nextInt(16) + (chunk.getZ() shl 4) - 16
    }
}
