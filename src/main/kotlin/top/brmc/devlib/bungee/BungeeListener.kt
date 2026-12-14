package top.brmc.devlib.bungee

import java.io.ByteArrayInputStream
import java.util.HashSet
import java.util.UUID
import org.bukkit.entity.Player
import org.bukkit.event.Listener
import org.bukkit.plugin.messaging.PluginMessageListener
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.bungee.message.IncomingMessage
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin
import com.google.common.io.ByteArrayDataInput
import com.google.common.io.ByteStreams

/**
 * 代表使用 Bungee 频道的 BungeeCord 监听器，
 * 你可以在该频道上监听接收到的消息
 *
 * 为方便起见，本类也是 Bukkit 事件的 Listener
 */
abstract class BungeeListener protected constructor(
    channel: String,
    actionEnum: Class<out BungeeMessageType>
) : Listener {
    /**
     * 该频道
     */
    private val channel: String

    /**
     * 动作
     */
    private val actions: Array<BungeeMessageType>

    /**
     * 读取数据用的临时变量
     */
    private var data: ByteArray? = null

    /**
     * 用给定参数创建新的 Bungee 套件
     *
     * @param channel
     * @param actionEnum
     */
    init {
        if (channel == null) {
            throw NullPointerException("channel is marked non-null but is null")
        }
        this.channel = channel
        this.actions = toActions(actionEnum)
        if (registeredListeners.none {
                it.getChannel().equals(this.getChannel())
            }
        ) registeredListeners.add(this)
    }

    /**
     * 收到来自 Bungeecord 的插件消息时自动调用，
     * 见 https://spigotmc.org/wiki/bukkit-bungee-plugin-messaging-channel
     *
     * @param player
     * @param message
     */
    abstract fun onMessageReceived(player: Player, message: IncomingMessage)

    override fun equals(other: Any?): Boolean {
        return other is BungeeListener && (other as BungeeListener).getChannel()
            .equals(this.getChannel())
    }

    /**
     * 将收到的插件消息分发到所有 [BungeeListener] 类
     */
    @Deprecated("仅内部使用")
    class BungeeListenerImpl private constructor() : PluginMessageListener {
        override fun onPluginMessageReceived(channel: String, player: Player, data: ByteArray) {
            synchronized(SimplePlugin.getInstance()) {
                // Check if the message is for a server (ignore client messages)
                if (!channel.equals(DEFAULT_CHANNEL)) return
                // Read the plugin message
                val stream: ByteArrayInputStream = ByteArrayInputStream(data)
                var input: ByteArrayDataInput
                try {
                    input = ByteStreams.newDataInput(stream)
                } catch (t: Throwable) {
                    input = ByteStreams.newDataInput(data)
                }
                val channelName: String = input.readUTF()
                for (listener in registeredListeners) if (channelName.equals(
                        listener.getChannel()
                    )
                ) {
                    val senderUid: UUID = UUID.fromString(input.readUTF())
                    val serverName: String = input.readUTF()
                    val actionName: String = input.readUTF()
                    val action: BungeeMessageType = BungeeMessageType.getByName(listener, actionName)
                        ?: throw FoException(
                            "Unknown plugin action \'" + actionName + "\'. IF YOU UPDATED THE PLUGIN BY RELOADING, stop your entire network, ensure all servers were updated and start it again."
                        )
                    val message: IncomingMessage =
                        IncomingMessage(listener, senderUid, serverName, action, data, input, stream)
                    listener.data = data
                    listener.onMessageReceived(player, message)
                    break
                }
            }
        }

        companion object {
            private val instance: BungeeListenerImpl =
                BungeeListenerImpl()

            @JvmStatic
            fun getInstance(): BungeeListenerImpl {
                return instance
            }
        }
    }

    /**
     * 该频道
     */
    fun getChannel(): String {
        return this.channel
    }

    /**
     * 动作
     */
    fun getActions(): Array<BungeeMessageType> {
        return this.actions
    }

    /**
     * 读取数据用的临时变量
     */
    protected fun getData(): ByteArray? {
        return this.data
    }

    companion object {
        /**
         * 默认频道
         */
        @JvmField
        val DEFAULT_CHANNEL: String = "BungeeCord"

        /**
         * 保存已注册的 Bungee 监听器
         */
        private val registeredListeners: MutableSet<BungeeListener> = HashSet()
        private fun toActions(actionEnum: Class<out BungeeMessageType>): Array<BungeeMessageType> {
            if (actionEnum == null) {
                throw NullPointerException("actionEnum is marked non-null but is null")
            }
            Valid.checkBoolean(
                actionEnum !== BungeeMessageType::class.java,
                "When creating BungeeListener put your own class that extend BungeeMessageType there, not BungeeMessageType class itself!"
            )
            Valid.checkBoolean(
                actionEnum.isEnum(),
                "BungeeListener expects BungeeMessageType to be an enum, given: " + actionEnum
            )
            try {
                return actionEnum.getMethod("values").invoke(null) as Array<BungeeMessageType>
            } catch (ex: ReflectiveOperationException) {
                Common.throwError(
                    ex,
                    "Unable to get values() of " + actionEnum + ", ensure it is an enum or has \'public static T[] values() method\'!"
                )
                throw AssertionError("Unable to get values() of " + actionEnum, ex)
            }
        }

        @Deprecated("仅内部使用")
        @JvmStatic
        fun clearRegisteredListeners() {
            registeredListeners.clear()
        }
    }
}
