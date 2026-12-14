package top.brmc.devlib.model

import java.awt.Color
import java.awt.geom.AffineTransform
import java.awt.image.AffineTransformOp
import java.awt.image.BufferedImage
import java.io.File
import java.io.IOException
import java.net.URL
import javax.imageio.ImageIO
import org.bukkit.ChatColor
import org.bukkit.command.CommandSender
import org.bukkit.util.ChatPaginator
import top.brmc.devlib.Valid
import top.brmc.devlib.remain.CompChatColor

/**
 * 表示在聊天中显示图片的一种方式
 *
 * @author bobacadodl and kangarko
 */
class ChatImage private constructor() {
    /**
     * 表示当前已加载的行
     */
    private lateinit var lines: Array<String>

    /**
     * 在图片旁追加给定文本
     *
     * @param text
     * @return
     */
    fun appendText(vararg text: String): ChatImage {
        for (y in this.lines.indices) if (text.size > y) {
            val line: String = text[y]
            this.lines[y] += " " + line
        }
        return this
    }

    /**
     * 在图片旁以居中方式追加给定文本
     * 注意：使用格式颜色或 unicode 可能会破坏居中效果！
     *
     * @param text
     * @return
     */
    fun appendCenteredText(vararg text: String): ChatImage {
        for (y in this.lines.indices) if (text.size > y) {
            val len: Int = ChatPaginator.AVERAGE_CHAT_PAGE_WIDTH - this.lines[y].length
            this.lines[y] = this.lines[y] + this.center(text[y], len)
        } else return this
        return this
    }

    /*
	 * Centers the given message according to the given length
	 */
    private fun center(message: String, length: Int): String {
        if (message.length > length) return message.substring(0, length)
        else if (message.length === length) return message
        else {
            val leftPadding: Int = (length - message.length) / 2
            val leftBuilder: StringBuilder = StringBuilder()
            for (i in 0..<leftPadding) leftBuilder.append(" ")
            return leftBuilder.toString() + message
        }
    }

    /**
     * 将此图片发送给给定玩家
     *
     * @param sender
     */
    fun send(sender: CommandSender) {
        for (line in this.lines) sender.sendMessage(Variables.replace(line, sender))
    }

    /* ------------------------------------------------------------------------------- */ /* Classes */ /* ------------------------------------------------------------------------------- */
    /**
     * 表示常用的图片字符
     *
     * @author bobacadodl
     */
    enum class Type(c: Char) {
        BLOCK('█'), DARK_SHADE('▓'), MEDIUM_SHADE('▒'), LIGHT_SHADE('░');

        /**
         * 用于构建图片的字符
         */
        private val character: Char

        init {
            this.character = c
        }

        /**
         * 返回该字符
         *
         * @return
         */
        override fun toString(): String {
            return this.character.toString()
        }

        fun getCharacter(): Char {
            return this.character
        }
    }

    /**
     * 表示当前已加载的行
     */
    fun getLines(): Array<String> {
        return this.lines
    }

    companion object {
        /**
         * 返回默认长度 8
         */
        const val DEFAULT_HEIGHT: Int = 8

        /**
         * 表示空字符
         */
        private const val TRANSPARENT_CHAR: Char = ' '

        /**
         * 表示获取图片的 Minotar API 端点
         */
        @JvmField
        var chatHeadEndpoint: String = "https://mc-heads.net/avatar/{PLAYER_NAME}/{HEIGHT}.png"

        /**
         * 缩放图片的策略。默认的 TYPE_NEAREST_NEIGHBOR 不会
         * “平滑”边缘，适合头像和 Minecraft 素材。改为
         * [AffineTransformOp.TYPE_BILINEAR] 可对缩小后的图片进行抗锯齿。
         * @see AffineTransformOp
         */
        private var resizeMethod: Int = AffineTransformOp.TYPE_NEAREST_NEIGHBOR

        /**
         * 修改 PNG 图片的背景色，默认为 WHITE
         */
        private var backgroundColor: Color = Color.WHITE
        /* ------------------------------------------------------------------------------- */ /* Static */ /* ------------------------------------------------------------------------------- */
        /**
         * 根据玩家用户名创建玩家头像图片。使用 DARK_SHADE 字符
         * 和 [DEFAULT_HEIGHT]。会向 [chatHeadEndpoint]
         * 发起阻塞式网络请求，任何失败都会抛出错误。
         *
         * @param playerName
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromHead(playerName: String): ChatImage {
            return fromHead(
                playerName,
                DEFAULT_HEIGHT
            )
        }

        /**
         * 根据玩家用户名创建玩家头像图片。使用 DARK_SHADE 字符。
         * 会向 [chatHeadEndpoint] 发起阻塞式网络请求，
         * 任何失败都会抛出错误。
         *
         * @param playerName
         * @param height
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromHead(playerName: String, height: Int): ChatImage {
            return fromHead(
                playerName,
                height,
                Type.DARK_SHADE
            )
        }

        /**
         * 根据玩家用户名创建玩家头像图片。会向
         * [chatHeadEndpoint] 发起阻塞式网络请求，任何失败都会抛出错误。
         *
         * @param playerName
         * @param height
         * @param characterType
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromHead(
            playerName: String,
            height: Int,
            characterType: Type
        ): ChatImage {
            return fromImage(
                chatHeadEndpoint.replace(
                    "{PLAYER_NAME}",
                    playerName
                ).replace("{HEIGHT}", height.toString()), height, characterType
            )
        }

        /**
         * 根据给定远程 URL、[DEFAULT_HEIGHT] 和 DARK_SHADE
         * 字符类型创建聊天图片。会发起阻塞式网络请求，任何失败都会抛出错误。
         *
         * @param webUrl
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromImage(webUrl: String): ChatImage {
            return fromImage(
                webUrl,
                DEFAULT_HEIGHT
            )
        }

        /**
         * 根据给定远程 URL、给定行高和 DARK_SHADE 字符类型创建聊天图片。
         * 会发起阻塞式网络请求，任何失败都会抛出错误。
         *
         * @param webUrl
         * @param height
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromImage(webUrl: String, height: Int): ChatImage {
            return fromImage(
                webUrl,
                height,
                Type.DARK_SHADE
            )
        }

        /**
         * 根据给定远程 URL、给定行高和字符类型创建聊天图片。
         * 会发起阻塞式网络请求，任何失败都会抛出错误。
         *
         * @param webUrl
         * @param height
         * @param characterType
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromImage(
            webUrl: String,
            height: Int,
            characterType: Type
        ): ChatImage {
            if (webUrl == null) {
                throw NullPointerException("webUrl is marked non-null but is null")
            }
            val image: BufferedImage = ImageIO.read(URL(webUrl))
            if (image == null) throw NullPointerException("Unable to load image from URL ")
            else return fromSource(image, height, characterType)
        }

        /**
         * 根据插件 JAR 中的给定路径创建用于聊天消息的图片，
         * 使用 [DEFAULT_HEIGHT] 和 DARK_SHADE 字符类型。
         *
         * @param file
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromFile(file: File): ChatImage {
            if (file == null) {
                throw NullPointerException("file is marked non-null but is null")
            }
            return fromFile(
                file,
                DEFAULT_HEIGHT
            )
        }

        /**
         * 根据插件 JAR 中的给定路径创建用于聊天消息的图片，
         * 使用给定高度和 DARK_SHADE 字符类型。
         *
         * @param file
         * @param height
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromFile(file: File, height: Int): ChatImage {
            if (file == null) {
                throw NullPointerException("file is marked non-null but is null")
            }
            return fromFile(
                file,
                height,
                Type.DARK_SHADE
            )
        }

        /**
         * 根据插件 JAR 中的给定路径创建用于聊天消息的图片，
         * 使用给定高度和给定字符类型。
         *
         * @param file
         * @param height
         * @param characterType
         * @return
         * @throws IOException
         */
        @Throws(IOException::class)
        @JvmStatic
        fun fromFile(
            file: File,
            height: Int,
            characterType: Type
        ): ChatImage {
            if (file == null) {
                throw NullPointerException("file is marked non-null but is null")
            }
            Valid.checkBoolean(file.exists(), "Cannot load image from non existing file " + file.toPath())
            val image: BufferedImage = ImageIO.read(file)
            if (image == null) throw NullPointerException("Unable to load image size " + file.length() + " bytes from " + file.toPath())
            else return fromSource(image, height, characterType)
        }

        /*
	 * Helper to load the image
	 */
        private fun fromSource(
            image: BufferedImage,
            height: Int,
            characterType: Type
        ): ChatImage {
            if (image == null) {
                throw NullPointerException("image is marked non-null but is null")
            }
            if (characterType == null) {
                throw NullPointerException("characterType is marked non-null but is null")
            }
            Valid.checkBoolean(height >= 2, "File image height must be equal or above 2")
            val newImage: BufferedImage = BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB)
            newImage.createGraphics()
                .drawImage(image, 0, 0, backgroundColor, null)
            val chatColors: Array<Array<CompChatColor?>> =
                parseImage(newImage, height)
            val chatImage: ChatImage = ChatImage()
            chatImage.lines = parseColors(chatColors, characterType)
            return chatImage
        }

        /**
         * 根据已由 [fromFile] 生成的现成行返回聊天图片
         * 适用于从磁盘文件或远程数据库加载的场景
         *
         * @param lines
         * @return
         */
        @JvmStatic
        fun fromLines(lines: Array<String>): ChatImage {
            val chatImage: ChatImage = ChatImage()
            chatImage.lines = lines
            return chatImage
        }

        /*
	 * Parse the given image into chat colors
	 */
        private fun parseImage(
            newImage: BufferedImage,
            height: Int
        ): Array<Array<CompChatColor?>> {
            val ratio: Double = newImage.getHeight().toDouble() / newImage.getWidth()
            var width: Int = (height / ratio).toInt()
            if (width > 10) width = 10
            val resized: BufferedImage =
                resizeImage(newImage, (height / ratio).toInt(), height)
            val chatImg: Array<Array<CompChatColor?>> =
                Array<Array<CompChatColor?>>(resized.getWidth()) { arrayOfNulls<CompChatColor>(resized.getHeight()) }
            for (x in 0..<resized.getWidth()) for (y in 0..<resized.getHeight()) {
                val rgb: Int = resized.getRGB(x, y)
                val closest: CompChatColor? = CompChatColor.getClosestLegacyColor(Color(rgb, true))
                chatImg[x][y] = closest
            }
            return chatImg
        }

        /*
	 * Resize the given image
	 */
        private fun resizeImage(originalImage: BufferedImage, width: Int, height: Int): BufferedImage {
            val af: AffineTransform = AffineTransform()
            af.scale(
                width.toDouble() / originalImage.getWidth(),
                height.toDouble() / originalImage.getHeight()
            )
            val operation: AffineTransformOp =
                AffineTransformOp(af, resizeMethod)
            return operation.filter(originalImage, null)
        }

        /*
	 * Parse the given 2D colors to fit lines
	 */
        private fun parseColors(
            colors: Array<Array<CompChatColor?>>,
            imgchar: Type
        ): Array<String> {
            val lines: Array<String> = Array<String>(colors[0].size) { "" }
            for (y in colors[0].indices) {
                var line: String = ""
                for (color2 in colors) {
                    val color: CompChatColor? = color2[y]
                    line += if (color != null) color.toString() + imgchar else TRANSPARENT_CHAR
                }
                lines[y] = line + ChatColor.RESET
            }
            return lines
        }

        /**
         * 表示获取图片的 Minotar API 端点
         */
        @JvmStatic
        fun getChatHeadEndpoint(): String {
            return chatHeadEndpoint
        }

        /**
         * 表示获取图片的 Minotar API 端点
         */
        @JvmStatic
        fun setChatHeadEndpoint(chatHeadEndpoint: String) {
            ChatImage.chatHeadEndpoint = chatHeadEndpoint
        }

        /**
         * 缩放图片的策略。默认的 TYPE_NEAREST_NEIGHBOR 不会
         * “平滑”边缘，适合头像和 Minecraft 素材。改为
         * [AffineTransformOp.TYPE_BILINEAR] 可对缩小后的图片进行抗锯齿。
         * @see AffineTransformOp
         */
        @JvmStatic
        fun getResizeMethod(): Int {
            return resizeMethod
        }

        /**
         * 缩放图片的策略。默认的 TYPE_NEAREST_NEIGHBOR 不会
         * “平滑”边缘，适合头像和 Minecraft 素材。改为
         * [AffineTransformOp.TYPE_BILINEAR] 可对缩小后的图片进行抗锯齿。
         * @see AffineTransformOp
         */
        @JvmStatic
        fun setResizeMethod(resizeMethod: Int) {
            ChatImage.resizeMethod = resizeMethod
        }

        /**
         * 修改 PNG 图片的背景色，默认为 WHITE
         */
        @JvmStatic
        fun getBackgroundColor(): Color {
            return backgroundColor
        }

        /**
         * 修改 PNG 图片的背景色，默认为 WHITE
         */
        @JvmStatic
        fun setBackgroundColor(backgroundColor: Color) {
            ChatImage.backgroundColor = backgroundColor
        }
    }
}
