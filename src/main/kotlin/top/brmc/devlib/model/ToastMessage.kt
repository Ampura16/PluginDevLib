package top.brmc.devlib.model

import org.bukkit.entity.Player
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.CompToastStyle
import top.brmc.devlib.remain.Remain

/**
 * 表示一条简单的 Toast 提示消息
 */
class ToastMessage(icon: CompMaterial, style: CompToastStyle, message: String?) : ConfigSerializable {
    /**
     * Toast 的材质（图标）
     */
    private val icon: CompMaterial

    /**
     * Toast 的样式
     */
    private val style: CompToastStyle

    /**
     * 要显示的消息
     */
    private val message: String?

    constructor(style: CompToastStyle, message: String?) : this(CompMaterial.BOOK, style, message)

    constructor(material: CompMaterial, message: String?) : this(material, CompToastStyle.CHALLENGE, message)

    constructor(message: String?) : this(CompMaterial.BOOK, CompToastStyle.CHALLENGE, message)

    /**
     * 向给定玩家显示此 Toast 消息
     *
     * @param player
     * @param message 在此替换变量
     */
    fun displayTo(player: Player, message: String) {
        Remain.sendToast(player, message, this.icon, this.style)
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return this.icon.toString() + " " + this.style + " " + " " + this.message
    }

    override fun serialize(): SerializedMap {
        return SerializedMap.ofArray(
            "icon",
            this.icon.toString(),
            "style",
            this.style.toString(),
            "message",
            this.message
        )
    }

    init {
        this.icon = icon
        this.style = style
        this.message = message
    }

    /**
     * 要显示的消息
     */
    fun getMessage(): String? {
        return this.message
    }

    companion object {
        @JvmStatic
        fun deserialize(map: SerializedMap): ToastMessage {
            val icon: CompMaterial =
                CompMaterial.fromString(map.getString("icon") ?: "") ?: CompMaterial.BOOK
            val style: CompToastStyle = CompToastStyle.valueOf(map.getString("style")!!)
            val message: String? = map.getString("message")
            return ToastMessage(icon, style, message)
        }
    }
}
