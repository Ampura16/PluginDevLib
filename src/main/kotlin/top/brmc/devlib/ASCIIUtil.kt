package top.brmc.devlib

import java.awt.Color
import java.awt.Font
import java.awt.FontMetrics
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.image.BufferedImage
import java.util.ArrayList
import java.util.Arrays

/**
 * 文本 ASCII 艺术生成器。
 */
object ASCIIUtil {
    const val SMALL: Int = 12
    const val MEDIUM: Int = 18
    const val LARGE: Int = 24

    /**
     * 使用 [MEDIUM] 尺寸和 * 符号，为指定文本打印 ASCII 艺术字
     *
     * @param message
     *
     * @return 可在控制台打印或发送给玩家的文本行列表
     */
    @JvmStatic
    fun generate(message: String): MutableList<String> {
        return generate(message, MEDIUM, Arrays.asList("*"))
    }

    /**
     * 使用 [MEDIUM] 尺寸和给定符号，为指定文本打印 ASCII 艺术字
     *
     * @param message
     * @param letterSymbols - 用于绘制文本的符号，随机混合，以 | 分隔
     *
     * @return 可在控制台打印或发送给玩家的文本行列表
     */
    @JvmStatic
    fun generate(message: String, letterSymbols: String): MutableList<String> {
        if (letterSymbols == null) {
            throw NullPointerException("letterSymbols is marked non-null but is null")
        }
        return generate(
            message,
            MEDIUM,
            letterSymbols.split(Regex("\\|")).toMutableList()
        )
    }

    /**
     * 为指定文本打印 ASCII 艺术字。尺寸可以使用本类中预定义的尺寸，也可以自定义尺寸。
     *
     * @param message
     * @param textHeight - 使用本类预定义的尺寸或自定义类型
     * @param letterSymbols - 用于绘制文本的符号，随机混合
     *
     * @return 可在控制台打印或发送给玩家的文本行列表
     */
    @JvmStatic
    fun generate(message: String, textHeight: Int, letterSymbols: MutableList<String>): MutableList<String> {
        if (letterSymbols == null) {
            throw NullPointerException("letterSymbols is marked non-null but is null")
        }
        val texts: MutableList<String> = ArrayList()
        val imageWidth: Int = findImageWidth(textHeight, message, "SansSerif")
        val bufferedImage: BufferedImage = BufferedImage(imageWidth, textHeight, BufferedImage.TYPE_INT_RGB)
        val graphics: Graphics2D = bufferedImage.getGraphics() as Graphics2D
        val font: Font = Font("SansSerif", Font.BOLD, textHeight)
        graphics.setFont(font)
        graphics.drawString(message, 0, getBaselinePosition(graphics, font))
        for (y in 0..<textHeight) {
            val sb: StringBuilder = StringBuilder()
            for (x in 0..<imageWidth) sb.append(
                if (bufferedImage.getRGB(
                        x,
                        y
                    ) === Color.WHITE.getRGB()
                ) RandomUtil.nextItem(letterSymbols) else " "
            )
            if (sb.toString().trim().isEmpty()) continue
            texts.add(sb.toString())
        }
        return texts
    }

    /*
	 * Using the Current font and current art text find the width of the full image
	 */
    private fun findImageWidth(textHeight: Int, artText: String, fontName: String): Int {
        val bufferedImage: BufferedImage = BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)
        val graphics: Graphics = bufferedImage.getGraphics()
        graphics.setFont(Font(fontName, Font.BOLD, textHeight))
        return graphics.getFontMetrics().stringWidth(artText)
    }

    /*
	 * Find where the text baseline should be drawn so that the characters are within image
	 */
    private fun getBaselinePosition(g: Graphics, font: Font): Int {
        val metrics: FontMetrics = g.getFontMetrics(font)
        val y: Int = metrics.getAscent() - metrics.getDescent()
        return y
    }
}
