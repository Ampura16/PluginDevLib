package top.brmc.devlib.model

import org.bukkit.entity.Player
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.remain.Remain

/**
 * 表示一条简单的标题消息
 */
class TitleMessage(
    titleMessage: String,
    subtitleMessage: String,
    fadeIn: Int,
    stay: Int,
    fadeOut: Int
) : ConfigSerializable {
    /**
     * 标题
     */
    private val titleMessage: String

    /**
     * 标题
     */
    private val subtitleMessage: String

    /**
     * fadeIn
     */
    private val fadeIn: Int

    /**
     * 停留时间
     */
    private val stay: Int

    /**
     * 停留时间
     */
    private val fadeOut: Int

    /**
     * 向给定玩家显示此标题消息
     *
     * @param player
     * @param title
     * @param subtitle
     */
    fun displayTo(player: Player, title: String, subtitle: String) {
        Remain.sendTitle(player, this.fadeIn, this.stay, this.fadeOut, title, subtitle)
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return this.titleMessage.toString() + " " + this.subtitleMessage + " " + this.fadeIn + " " + this.stay + " " + this.fadeOut
    }

    override fun serialize(): SerializedMap {
        return SerializedMap.ofArray(
            "title",
            this.titleMessage,
            "subtitle",
            this.subtitleMessage,
            "fadeIn",
            this.fadeIn,
            "stay",
            this.stay,
            "fadeOut",
            this.fadeOut
        )
    }

    init {
        this.titleMessage = titleMessage
        this.subtitleMessage = subtitleMessage
        this.fadeIn = fadeIn
        this.stay = stay
        this.fadeOut = fadeOut
    }

    /**
     * 标题
     */
    fun getTitleMessage(): String {
        return this.titleMessage
    }

    /**
     * 标题
     */
    fun getSubtitleMessage(): String {
        return this.subtitleMessage
    }

    companion object {
        /**
         * 根据给定的 map 创建一条新的标题消息
         *
         * @param map
         * @return
         */
        @JvmStatic
        fun deserialize(map: SerializedMap): TitleMessage {
            val title: String = map.getString("title") ?: ""
            val subtitle: String = map.getString("subtitle") ?: ""
            val fadeIn: Int = map.getInteger("fadeIn")!!.toInt()
            val stay: Int = map.getInteger("stay")!!.toInt()
            val fadeOut: Int = map.getInteger("fadeOut")!!.toInt()
            return TitleMessage(title, subtitle, fadeIn, stay, fadeOut)
        }
    }
}
