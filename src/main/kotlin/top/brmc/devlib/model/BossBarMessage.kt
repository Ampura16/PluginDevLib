package top.brmc.devlib.model

import org.bukkit.entity.Player
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.remain.CompBarColor
import top.brmc.devlib.remain.CompBarStyle
import top.brmc.devlib.remain.Remain

/**
 * 表示一条简单的 Boss 栏消息
 */
class BossBarMessage(color: CompBarColor, style: CompBarStyle, seconds: Int, message: String) :
    ConfigSerializable {
    /**
     * Boss 栏颜色
     */
    private val color: CompBarColor

    /**
     * Boss 栏样式
     */
    private val style: CompBarStyle

    /**
     * 显示该 Boss 栏的秒数
     */
    private val seconds: Int

    /**
     * 要显示的消息
     */
    private val message: String

    /**
     * 向给定玩家显示此 Boss 栏
     *
     * @param player
     * @param message 在此替换变量
     */
    fun displayTo(player: Player, message: String) {
        Remain.sendBossbarTimed(player, message, this.seconds, this.color, this.style)
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return this.color.toString() + " " + this.style + " " + this.seconds + " " + this.message
    }

    override fun serialize(): SerializedMap {
        return SerializedMap.ofArray(
            "Color",
            this.color,
            "Style",
            this.style,
            "Seconds",
            this.seconds,
            "Message",
            this.message
        )
    }

    init {
        this.color = color
        this.style = style
        this.seconds = seconds
        this.message = message
    }

    /**
     * 要显示的消息
     */
    fun getMessage(): String {
        return this.message
    }

    companion object {
        @JvmStatic
        fun deserialize(map: SerializedMap): BossBarMessage {
            val color: CompBarColor = CompBarColor.valueOf(map.getString("Color")!!)
            val style: CompBarStyle = CompBarStyle.valueOf(map.getString("Style")!!)
            val seconds: Int = map.getInteger("Seconds")!!.toInt()
            val message: String = map.getString("Message") ?: ""
            return BossBarMessage(color, style, seconds, message)
        }
    }
}
