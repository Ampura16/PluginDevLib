package top.brmc.devlib

import java.util.UUID
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.plugin.messaging.ChannelNotRegisteredException
import org.bukkit.plugin.messaging.MessageTooLargeException
import top.brmc.devlib.Common.Stringer
import top.brmc.devlib.bungee.BungeeListener
import top.brmc.devlib.bungee.BungeeMessageType
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.SimpleComponent
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain
import com.google.common.io.ByteArrayDataOutput
import com.google.common.io.ByteStreams

/**
 * 用于向 BungeeCord 发送消息的工具类。
 */
object BungeeUtil {
    /**
     * 见 [sendPluginMessage]
     *
     * 注意：该方法使用 [SimplePlugin] 中指定的默认频道名称。
     * 默认情况下那里什么都没指定，因此会抛出异常。
     *
     * 我们会找一位随机在线玩家来代发消息。若服务器没人，则什么都不会发生。
     *
     * @param T
     * @param action
     * @param datas
     */
    @SafeVarargs
    @JvmStatic
    fun <T> sendPluginMessage(action: BungeeMessageType, vararg datas: T) {
        val bungee: BungeeListener? = SimplePlugin.getInstance().getBungeeCord()
        Valid.checkNotNull(
            bungee,
            "Cannot call tellBungee() without channel name because " + SimplePlugin.getInstance()
                .javaClass + " does not implement getBungeeCord()!"
        )
        sendPluginMessage(bungee!!.getChannel(), action, datas)
    }

    /**
     * 见 [sendPluginMessage]
     *
     * 注意：该方法使用 [SimplePlugin] 中指定的默认频道名称。
     * 默认情况下那里什么都没指定，因此会抛出异常。
     *
     * @param T
     * @param player
     * @param action
     * @param datas
     */
    @SafeVarargs
    @JvmStatic
    fun <T> sendPluginMessageAs(player: Player, action: BungeeMessageType, vararg datas: T) {
        val bungee: BungeeListener? = SimplePlugin.getInstance().getBungeeCord()
        Valid.checkNotNull(
            bungee,
            "Cannot call tellBungee() without channel name because " + SimplePlugin.getInstance()
                .javaClass + " does not implement getBungeeCord()!"
        )
        sendPluginMessage(player, bungee!!.getChannel(), action, datas)
    }

    /**
     * 通过频道向 Bungee 网络（上游）发送消息。你需要在 Bungee 端实现接收处理，
     * 否则什么都不会发生。
     *
     * 注意！写入的数据总是以以下内容开头：
     *
     * 1. 接收者的 UUID
     * 2. [Remain.getServerName]
     * 3. 动作参数
     *
     * 我们会找一位随机在线玩家来代发消息。若服务器没人，则什么都不会发生。
     *
     * @param T
     * @param channel
     * @param action
     * @param data
     */
    @SafeVarargs
    @JvmStatic
    fun <T> sendPluginMessage(channel: String, action: BungeeMessageType, vararg data: T) {
        sendPluginMessage<T>(null, channel, action, *data)
    }

    /**
     * 通过频道向 Bungee 网络（上游）发送消息。你需要在 Bungee 端实现接收处理，
     * 否则什么都不会发生。
     *
     * 注意！写入的数据总是以以下头数据开头：
     *
     * 1. 频道名称（String）
     * 2. 接收者 UUID（String）
     * 3. [Remain.getServerName]（String）
     * 4. 动作参数（枚举转 String）
     *
     * @param T
     * @param sender 以哪位发送者名义发送；若为空则找一位随机玩家，若服务器没人则不发送消息
     * @param channel
     * @param action
     * @param data
     */
    @SafeVarargs
    @JvmStatic
    fun <T> sendPluginMessage(sender: Player?, channel: String, action: BungeeMessageType, vararg data: T) {
        var sender: Player? = sender
        synchronized(SimplePlugin.getInstance()) {
            Valid.checkBoolean(
                data.size == action.getContent().size,
                "Data count != valid values count in " + action + "! Given data: " + data.size + " vs needed: " + action.getContent().size
            )
            Remain.getServerName() // check
            if (!action.name().equals("PLAYERS_CLUSTER_DATA")) Debugger.put(
                "bungee",
                "Server \'" + Remain.getServerName() + "\' sent bungee message [" + channel + ", " + action + "]: "
            )
            if (sender == null) sender = findFirstPlayer()
            // This server is empty, do not send
            if (sender == null) {
                Debugger.debug(
                    "bungee",
                    "&eWarning: Cannot send " + action + " bungee message to channel \'" + channel + "\' because this server has no players"
                )
                return
            }
            val out: ByteArrayDataOutput = ByteStreams.newDataOutput()
            // Write PluginDevLib header
            out.writeUTF(channel)
            out.writeUTF(sender.getUniqueId().toString())
            out.writeUTF(Remain.getServerName())
            out.writeUTF(action.toString())
            var actionHead: Int = 0
            for (datum in data) {
                var datum: Any? = datum
                try {
                    Valid.checkNotNull(
                        datum,
                        "Bungee object in array is null! Array: " + Common.join<T>(
                            data as Array<T>,
                            ", ",
                            Stringer<T> { t: T ->
                                if (t == null) "null" else t.toString() + " (" + t.javaClass.getSimpleName() + ")"
                            }))
                    if (datum is CommandSender) datum = (datum as CommandSender).getName()
                    if (datum is Integer) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, Integer::class.java, data)
                        out.writeInt((datum as Integer).toInt())
                    } else if (datum is Double) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, Double::class.java, data)
                        out.writeDouble(datum as Double)
                    } else if (datum is Long) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, Long::class.java, data)
                        out.writeLong(datum as Long)
                    } else if (datum is Boolean) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, Boolean::class.java, data)
                        out.writeBoolean(datum as Boolean)
                    } else if (datum is String) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, String::class.java, data)
                        try {
                            out.writeUTF(datum as String)
                        } catch (t: Throwable) {
                            if (t.message?.contains("too long") == true) Common.throwError(
                                t,
                                "Too long BungeeCord message to send (" + (datum as String).length + ")! Message: ",
                                datum as String
                            )
                            else throw t
                        }
                    } else if (datum is SimpleComponent) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, String::class.java, data)
                        out.writeUTF((datum as SimpleComponent).serialize().toJson())
                    } else if (datum is SerializedMap) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, String::class.java, data)
                        out.writeUTF((datum as SerializedMap).toJson())
                    } else if (datum is UUID) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, UUID::class.java, data)
                        out.writeUTF((datum as UUID).toString())
                    } else if (datum is Enum<*>) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, Enum::class.java, data)
                        out.writeUTF((datum as Enum<*>).toString())
                    } else if (datum is ByteArray) {
                        Debugger.put("bungee", datum.toString() + ", ")
                        moveHead(actionHead, action, String::class.java, data)
                        out.write(datum as ByteArray)
                    } else throw FoException(
                        "Unknown type of data: " + datum + " (" + datum!!.javaClass.getSimpleName() + ")"
                    )
                    actionHead++
                } catch (t: Throwable) {
                    t.printStackTrace()
                    return
                }
            }
            Debugger.push("bungee")
            val byteArray: ByteArray = out.toByteArray()
            if (byteArray.size > 30000) {
                // Safety margin
                Common.log("Outgoing bungee message \'" + action + "\' was oversized, not sending. Max length: 32766 bytes, got " + byteArray.size + " bytes.")
                actionHead = 0
                return
            }
            try {
                sender.sendPluginMessage(SimplePlugin.getInstance(), BungeeListener.DEFAULT_CHANNEL, byteArray)
            } catch (ex: ChannelNotRegisteredException) {
                Common.log("Cannot send Bungee \'" + action + "\' message because channel \'" + BungeeListener.DEFAULT_CHANNEL + "/" + channel + "\' is not registered. " + "Use @AutoRegister above your class extending BungeeListener and return its instance in getBungeeCord in your main plugin class.")
            } catch (ex: MessageTooLargeException) {
                Common.log("Outgoing bungee message \'" + action + "\' was oversized, not sending. Max length: 32,766 bytes, got " + byteArray.size + " bytes.")
            }
            actionHead = 0
        }
    }

    /**
     * 发送一条插件消息，将玩家重连到 Bungee 上的另一台服务器
     *
     * @param player     存活的玩家
     * @param serverName BungeeCord 的 config.yml 中配置的服务器名称
     */
    @JvmStatic
    fun connect(player: Player, serverName: String) {
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        if (serverName == null) {
            throw NullPointerException("serverName is marked non-null but is null")
        }
        sendBungeeMessage(player, "Connect", serverName)
    }

    /**
     * 通过频道向 Bungee 网络（上游）发送消息。你需要在 Bungee 端实现接收处理，
     * 否则什么都不会发生。
     *
     * 要写入的数据格式请见以下链接：
     * https://www.spigotmc.org/wiki/bukkit-bungee-plugin-messaging-channel/
     *
     * @param sender 以哪位玩家的名义发送消息
     * @param data  数据
     */
    @JvmStatic
    fun sendBungeeMessage(sender: Player, vararg data: Any) {
        if (sender == null) {
            throw NullPointerException("sender is marked non-null but is null")
        }
        synchronized(SimplePlugin.getInstance()) {
            Valid.checkBoolean(data != null && data.size >= 1, "")
            val out: ByteArrayDataOutput = ByteStreams.newDataOutput()
            for (datum in data) {
                Valid.checkNotNull(
                    datum,
                    "Bungee object in array is null! Array: " + Common.join(
                        data,
                        ", ",
                        { t -> if (t == null) "null" else t.toString() + "(" + t.javaClass.getSimpleName() + ")" })
                )
                if (datum is Integer) out.writeInt((datum as Integer).toInt())
                else if (datum is Double) out.writeDouble(datum as Double)
                else if (datum is Boolean) out.writeBoolean(datum as Boolean)
                else if (datum is String) out.writeUTF(datum as String)
                else throw FoException("Unknown type of data: " + datum + " (" + datum.javaClass.getSimpleName() + ")")
            }
            // Can't use "Bukkit.getServer()" since it will send one message for each player, creating duplicates (i.e. 4X join message bug)
            sender.sendPluginMessage(SimplePlugin.getInstance(), "BungeeCord", out.toByteArray())
        }
    }

    /*
	 * Return either the first online player or the server itself
	 * through which we send the bungee message as
	 */
    private fun findFirstPlayer(): Player? {
        return if (Remain.getOnlinePlayers().isEmpty()) null else Remain.getOnlinePlayers().iterator().next()
    }

    /*
	 * Ensures we are reading in the correct order as the given {@link BungeeMessageType}
	 * specifies in its {@link BungeeMessageType#getContent()} getter.
	 * <p>
	 * This also ensures we are reading the correct data type (both primitives and wrappers
	 * are supported).
	 */
    @Throws(Throwable::class)
    private fun moveHead(
        actionHead: Int,
        action: BungeeMessageType,
        typeOf: Class<*>,
        data: Array<*>
    ) {
        Valid.checkNotNull(action, "Action not set!")
        val content: Array<Class<*>> = action.getContent()
        Valid.checkBoolean(
            actionHead < content.size,
            "Head out of bounds! Max data size for " + action.name() + " is " + content.size + "! Set Debug to [bungee] in settings.yml and report. Data length: " + data.size + " data: " + Common.join(
                data.toList()
            )
        )
    }
}
