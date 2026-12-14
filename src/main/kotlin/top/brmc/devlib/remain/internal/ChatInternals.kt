package top.brmc.devlib.remain.internal

import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import org.bukkit.entity.Player
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.ReflectionUtil.ReflectionException
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.remain.Remain

/**
 * 用于处理聊天相关方法的反射类
 */
@Deprecated(
    """仅供内部使用，请通过 {@link Remain}
  调用此类中的方法以获得最佳性能"""
)
object ChatInternals {
    private var enumTitle: Any? = null
    private var enumSubtitle: Any? = null
    private var enumReset: Any? = null

    private var tabConstructor: Constructor<*>? = null

    private var titleTimesConstructor: Constructor<*>? = null
    private var titleConstructor: Constructor<*>? = null
    private var subtitleConstructor: Constructor<*>? = null
    private var resetTitleConstructor: Constructor<*>? = null

    private var componentSerializer: Method? = null
    private var chatMessageConstructor: Constructor<*>? = null

    /**
     * 向玩家发送标题
     *
     * @param player
     * @param fadeIn
     * @param stay
     * @param fadeOut
     * @param title
     * @param subtitle
     */
    @JvmStatic
    fun sendTitleLegacy(
        player: Player,
        fadeIn: Int,
        stay: Int,
        fadeOut: Int,
        title: String,
        subtitle: String
    ) {
        Valid.checkBoolean(MinecraftVersion.olderThan(V.v1_13), "This method is unsupported on MC 1.13 and later")

        try {
            val titleCtor: Constructor<*> =
                titleConstructor ?: return

            resetTitleLegacy(player)

            val timesCtor: Constructor<*>? =
                titleTimesConstructor
            if (timesCtor != null) {
                val packet: Any = timesCtor.newInstance(
                    fadeIn,
                    stay,
                    fadeOut
                )

                Remain.sendPacket(player, packet)
            }

            if (title != null) {
                val chatTitle: Any = serializeText(title)
                val packet: Any = titleCtor.newInstance(
                    enumTitle,
                    chatTitle
                )

                Remain.sendPacket(player, packet)
            }

            val subtitleCtor: Constructor<*>? =
                subtitleConstructor
            if (subtitle != null && subtitleCtor != null) {
                val chatSubtitle: Any = serializeText(subtitle)
                val packet: Any = subtitleCtor.newInstance(
                    enumSubtitle,
                    chatSubtitle
                )

                Remain.sendPacket(player, packet)
            }
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(
                ex,
                "Error sending title to: " + player.getName() + ", title: " + title + ", subtitle: " + subtitle
            )
        }
    }

    /**
     * 重置玩家的标题
     *
     * @param player
     */
    @JvmStatic
    fun resetTitleLegacy(player: Player) {
        Valid.checkBoolean(MinecraftVersion.olderThan(V.v1_13), "This method is unsupported on MC 1.13 and later")

        try {
            val resetCtor: Constructor<*> =
                resetTitleConstructor ?: return

            val packet: Any = resetCtor.newInstance(
                enumReset,
                null
            )

            Remain.sendPacket(player, packet)
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException("Error resetting title to: " + player.getName())
        }
    }

    /**
     * 向玩家发送 Tab 列表
     *
     * @param player
     * @param headerRaw
     * @param footerRaw
     */
    @JvmStatic
    fun sendTablistLegacy(player: Player, headerRaw: String, footerRaw: String) {
        Valid.checkBoolean(MinecraftVersion.olderThan(V.v1_13), "This method is unsupported on MC 1.13 and later")

        try {
            val tabCtor: Constructor<*> =
                tabConstructor ?: return

            val header: Any = serializeText(headerRaw)
            val packet: Any = tabCtor.newInstance(header)

            if (footerRaw != null) {
                val footer: Any = serializeText(footerRaw)

                val f: Field = packet.javaClass.getDeclaredField("b") // setFooter
                f.setAccessible(true)
                f.set(packet, footer)
            }

            Remain.sendPacket(player, packet)
        } catch (ex: ReflectiveOperationException) {
            Common.error(
                ex,
                "Failed to send tablist to " + player.getName() + ", title: " + headerRaw + " " + footerRaw
            )
        }
    }

    /**
     * 向玩家发送动作栏消息
     *
     * @param player
     * @param message
     */
    @JvmStatic
    fun sendActionBarLegacy(player: Player, message: String) {
        Valid.checkBoolean(MinecraftVersion.olderThan(V.v1_13), "This method is unsupported on MC 1.13 and later")

        sendChat(player, message, 2.toByte())
    }

    // http://wiki.vg/Protocol#Chat_Message
    private fun sendChat(player: Player, text: String, type: Byte) {
        try {
            val message: Any = serializeText(text)
            Valid.checkNotNull(message, "Message cannot be null!")
            val chatCtor: Constructor<*> = chatMessageConstructor
                ?: throw NullPointerException("chatMessageConstructor is null")

            val packet: Any

            if (MinecraftVersion.atLeast(V.v1_12)) {
                val chatMessageTypeEnum: Class<*> =
                    ReflectionUtil.getNMSClass("ChatMessageType", "net.minecraft.network.chat.ChatMessageType")

                packet = chatCtor.newInstance(
                    message,
                    chatMessageTypeEnum.getMethod("a", Byte::class.javaPrimitiveType!!).invoke(null, type)
                )
            } else packet =
                chatCtor.newInstance(message, type)

            Remain.sendPacket(player, packet)
        } catch (ex: ReflectiveOperationException) {
            Common.error(
                ex,
                "Failed to send chat packet type " + type + " to " + player.getName() + ", message: " + text
            )
        }
    }

    @Throws(ReflectiveOperationException::class)
    private fun serializeText(text: String): Any {
        var text: String = text
        text = removeBracketsAndColorize(text)
        val serializer: Method = componentSerializer
            ?: throw NullPointerException("componentSerializer is null")

        try {
            return serializer.invoke(
                null,
                SerializedMap.of("text", text).toJson()
            )
        } catch (t: Throwable) {
            throw FoException(t, "Failed to serialize text: " + text)
        }
    }

    private fun removeBracketsAndColorize(text: String): String {
        var text: String = text
        if (text == null) return ""

        if (text.startsWith("\"") && text.endsWith("\"") || text.startsWith("'") && text.endsWith("'")) text =
            text.substring(1, text.length - 1)

        return Common.colorize(text)
    }

    @Throws(ReflectiveOperationException::class)
    @JvmStatic
    fun init() {
        // New MC versions have native API's

        if (MinecraftVersion.newerThan(V.v1_6) && MinecraftVersion.olderThan(V.v1_12)) {
            val chatBaseComponent: Class<*> = ReflectionUtil.getNMSClass("IChatBaseComponent", "N/A")

            val serializer: Class<*> =
                if (MinecraftVersion.newerThan(V.v1_7)) chatBaseComponent.getDeclaredClasses()[0]
                else ReflectionUtil.getNMSClass("ChatSerializer", "N/A")

            componentSerializer =
                serializer.getMethod("a", String::class.java)

            val chatPacket: Class<*> = ReflectionUtil.getNMSClass("PacketPlayOutChat", "N/A")

            if (MinecraftVersion.newerThan(V.v1_11)) chatMessageConstructor =
                chatPacket.getConstructor(chatBaseComponent, ReflectionUtil.getNMSClass("ChatMessageType", "N/A"))
            else chatMessageConstructor =
                if (MinecraftVersion.newerThan(V.v1_7)) chatPacket.getConstructor(
                    chatBaseComponent,
                    Byte::class.javaPrimitiveType!!
                ) else chatPacket.getConstructor(chatBaseComponent)

            if (MinecraftVersion.newerThan(V.v1_7)) {
                val titlePacket: Class<*> = ReflectionUtil.getNMSClass("PacketPlayOutTitle", "N/A")
                val enumAction: Class<*> = titlePacket.getDeclaredClasses()[0]

                enumTitle = enumAction.getField("TITLE").get(null)
                enumSubtitle = enumAction.getField("SUBTITLE").get(null)
                enumReset = enumAction.getField("RESET").get(null)

                tabConstructor =
                    ReflectionUtil.getNMSClass("PacketPlayOutPlayerListHeaderFooter", "N/A")
                        .getConstructor(chatBaseComponent)

                titleTimesConstructor = titlePacket.getConstructor(
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!
                )
                titleConstructor =
                    titlePacket.getConstructor(enumAction, chatBaseComponent)
                subtitleConstructor =
                    titlePacket.getConstructor(enumAction, chatBaseComponent)
                resetTitleConstructor =
                    titlePacket.getConstructor(enumAction, chatBaseComponent)
            }
        }
    }
}
