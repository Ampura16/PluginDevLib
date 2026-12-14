package top.brmc.devlib.model

import java.lang.reflect.Method
import java.util.ArrayList
import java.util.HashSet
import java.util.UUID
import java.util.function.Consumer
import org.bukkit.entity.Player
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.EventHandledException
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.exception.RegexTimeoutException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain
import com.comphenix.protocol.PacketType
import com.comphenix.protocol.events.ListenerPriority
import com.comphenix.protocol.events.PacketAdapter
import com.comphenix.protocol.events.PacketContainer
import com.comphenix.protocol.events.PacketEvent
import com.comphenix.protocol.reflect.FieldAccessException
import com.comphenix.protocol.reflect.StructureModifier
import com.comphenix.protocol.wrappers.AdventureComponentConverter
import com.comphenix.protocol.wrappers.EnumWrappers.ChatType
import com.comphenix.protocol.wrappers.WrappedChatComponent
import com.comphenix.protocol.wrappers.WrappedGameProfile
import com.comphenix.protocol.wrappers.WrappedServerPing
import net.md_5.bungee.api.chat.BaseComponent

/**
 * 表示使用 ProtocolLib 处理数据包
 */
abstract class PacketListener protected constructor() {
    /**
     * 使用 \@AutoRegister 时自动调用，请在此注入
     * 你的数据包监听器。
     */
    abstract fun onRegister()

    /**
     * 添加数据包监听器的便捷快捷方式
     *
     * @param adapter
     */
    protected fun addPacketListener(adapter: SimpleAdapter) {
        HookManager.addPacketListener(adapter)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Receiving
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 监听给定类型的 客户端>服务器 数据包的便捷方法。
     *
     * @param type
     * @param consumer
     */
    protected fun addReceivingListener(type: PacketType, consumer: Consumer<PacketEvent>) {
        this.addReceivingListener(ListenerPriority.NORMAL, type, consumer)
    }

    /**
     * 按给定类型和优先级监听 客户端>服务器 数据包的便捷方法。
     *
     * @param priority
     * @param type
     * @param consumer
     */
    protected fun addReceivingListener(
        priority: ListenerPriority,
        type: PacketType,
        consumer: Consumer<PacketEvent>
    ) {
        this.addPacketListener(object : SimpleAdapter(priority, type) {
            public override fun onPacketReceiving(event: PacketEvent) {
                if (event.getPlayer() != null) consumer.accept(event)
            }
        })
    }

    // ------------------------------------------------------------------------------------------------------------
    // Sending
    // ------------------------------------------------------------------------------------------------------------
    /**
     * @see com.comphenix.protocol.events.PacketAdapter.onPacketReceiving
     */
    /**
     * 监听给定类型的 服务器>客户端 数据包的便捷方法。
     *
     * @param type
     * @param consumer
     */
    protected fun addSendingListener(type: PacketType, consumer: Consumer<PacketEvent>) {
        this.addSendingListener(ListenerPriority.NORMAL, type, consumer)
    }

    /**
     * 按给定类型和优先级监听 服务器>客户端 数据包的便捷方法。
     *
     * @param priority
     * @param type
     * @param consumer
     */
    protected fun addSendingListener(priority: ListenerPriority, type: PacketType, consumer: Consumer<PacketEvent>) {
        this.addPacketListener(object : SimpleAdapter(priority, type) {
            public override fun onPacketSending(event: PacketEvent) {
                if (event.getPlayer() != null) consumer.accept(event)
            }

            public override fun onPacketReceiving(event: PacketEvent) {
                if (type === PacketType.Play.Server.CHAT || type === PacketType.Play.Client.CHAT) {
                } else  // Packet can be both sided
                /**
                 * @see com.comphenix.protocol.events.PacketAdapter.onPacketReceiving
                 */
                    super.onPacketReceiving(event)
            }
        })
    }

    /**
     * 设置服务器列表菜单中的悬停文本
     * 使用方法：为 PacketType.Status.Server.SERVER_INFO 创建一个新的 addSendingListener，
     * 通过 event.getPacket().getServerPings().read(0) 获取 [WrappedServerPing]，
     * 最后调用 WrappedServerPing#setPlayers 方法
     *
     * @param hoverTexts
     */
    protected fun compileHoverText(vararg hoverTexts: String): MutableList<WrappedGameProfile> {
        val profiles: MutableList<WrappedGameProfile> = ArrayList()
        var count: Int = 0
        for (hoverText in hoverTexts) {
            var profile: WrappedGameProfile
            try {
                profile = WrappedGameProfile(UUID.randomUUID(), Common.colorize(hoverText))
            } catch (t: Throwable) {
                profile = WrappedGameProfile((count++).toString(), Common.colorize(hoverText))
            }
            profiles.add(profile)
        }
        return profiles
    }

    // ------------------------------------------------------------------------------------------------------------
    // Classes
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 处理聊天数据包的便捷适配器，替你完成大部分繁重工作。
     */
    protected abstract inner class SimpleChatAdapter
    /**
     * 创建新的聊天监听器
     */
        : SimpleAdapter(
        ListenerPriority.HIGHEST,
        if (MinecraftVersion.atLeast(V.v1_19)) PacketType.Play.Server.SYSTEM_CHAT else PacketType.Play.Server.CHAT
    ) {
        /**
         * 此刻正在方法内部处理的玩家。用于防止死循环。
         */
        private val processedPlayers: MutableSet<String> = HashSet()

        /**
         * 事件字段，便于在可覆盖的方法中调用
         */
        private var event: PacketEvent? = null

        /**
         * 可在下方使用的玩家字段
         */
        private var player: Player? = null

        /**
         * 当前正在过滤的 json 消息
         */
        private var jsonMessage: String? = null

        /**
         * 支持 md_5 BaseComponent API
         */
        private var isBaseComponent: Boolean = false

        /**
         * 支持 PaperSpigot 的 Adventure 库
         */
        private var adventure: Boolean = false

        /**
         * 支持 1.19+ 系统聊天
         */
        private val systemChat: Boolean = MinecraftVersion.atLeast(V.v1_19)

        public override fun onPacketSending(event: PacketEvent) {
            if (event.getPlayer() == null) return
            this.event = event
            val player: Player = event.getPlayer()
            this.player = player
            val playerName: String = player.getName()
            val packet: PacketContainer = event.getPacket()
            // Ignore temporary players
            try {
                player.getUniqueId()
            } catch (ex: UnsupportedOperationException) {
                return
            }
            // Ignore dummy instances and rare reload case
            if (!player.isOnline() || SimplePlugin.isReloading()) return
            // Prevent deadlock
            if (this.processedPlayers.contains(playerName)) return
            // Ignore actionbar messages
            if (MinecraftVersion.atLeast(V.v1_19) && packet.getHandle().javaClass.getSimpleName()
                    .equals("ClientboundSystemChatPacket") && !packet.getBooleans().getFields()
                    .isEmpty() && packet.getBooleans().read(0) === true
            ) return
            // Lock processing to one instance only to prevent another packet filtering
            // in a filtering
            try {
                this.processedPlayers.add(playerName)
                val legacyText: String = this.compileChatMessage(event)
                var parsedText: String = legacyText
                try {
                    parsedText = this.onMessage(parsedText)
                } catch (ex: RegexTimeoutException) {
                    // Such errors mean the parsed message took too long to process.
                    // Only show such errors every 30 minutes to prevent console spam
                    Common.logTimed(
                        1800,
                        "&cWarning: &fPacket message \'" + Common.limit(
                            this.jsonMessage ?: "",
                            500
                        ) + "\' (possibly longer) took too long time to edit received message and was ignored." + " This message only shows once per 30 minutes when that happens. For most cases, this can be ignored."
                    )
                    return
                } catch (ex: EventHandledException) {
                    event.setCancelled(true)
                    return
                }
                val jsonMessage = this.jsonMessage
                if (jsonMessage != null && !jsonMessage.isEmpty()) this.jsonMessage =
                    this.onJsonMessage(jsonMessage)
                if (!legacyText.equals(parsedText)) this.writeEditedMessage(parsedText, event)
            } finally {
                this.processedPlayers.remove(player.getName())
            }
        }

        /*
		 * Read the chat message in unpacked format from the event
		 */
        private fun compileChatMessage(event: PacketEvent): String {
            // Reset
            this.jsonMessage = null
            // Components
            if (MinecraftVersion.atLeast(V.v1_7)) {
                // System chat
                if (this.systemChat) {
                    try {
                        // Minecraft 1.20.4+ uses Component field instead of text
                        this.jsonMessage = event.getPacket().getChatComponents().read(0).getJson()
                    } catch (ex: Exception) {
                        this.jsonMessage = event.getPacket().getStrings().read(0)
                    }
                    val jsonMessage = this.jsonMessage
                    if (jsonMessage != null) return Remain.toLegacyText(jsonMessage, false)
                    try {
                        val adventureModifier: StructureModifier<Any> =
                            event.getPacket().getModifier().withType(AdventureComponentConverter.getComponentClass())
                        if (!adventureModifier.getFields().isEmpty()) {
                            val comp: Any = adventureModifier.read(0)
                            val serializerClass: Class<*> =
                                ReflectionUtil.lookupClass<Any>("net.kyori.adventure.text.serializer.gson.GsonComponentSerializer")
                            val gsonInstance: Any = ReflectionUtil.invokeStatic(serializerClass, "gson")
                            val componentClass: Class<*> =
                                ReflectionUtil.lookupClass<Any>("net.kyori.adventure.text.Component")
                            val gsonMethod: Method? =
                                ReflectionUtil.getMethod(gsonInstance.javaClass, "serialize", componentClass)
                            val json: String = ReflectionUtil.invoke(gsonMethod!!, gsonInstance, comp)
                            this.jsonMessage = WrappedChatComponent.fromJson(json).getJson()
                        }
                    } catch (ignored: Throwable) {
                        ignored.printStackTrace()
                    }
                    // Ignore if Adventure is unavailable
                    val adventureContent: Any =
                        ReflectionUtil.getFieldContent(event.getPacket().getHandle(), "adventure\$content")
                    if (adventureContent != null) {
                        val contents: MutableList<String> = ArrayList()
                        this.mergeChildren(adventureContent, contents)
                        val mergedContents: String = contents.joinToString("")
                        return mergedContents
                    }
                } else {
                    val packet: StructureModifier<Any> = event.getPacket().getModifier()
                    val chat: StructureModifier<WrappedChatComponent> = event.getPacket().getChatComponents()
                    val component: WrappedChatComponent = chat.read(0)
                    try {
                        val chatType: ChatType = event.getPacket().getChatTypes().readSafely(0)
                        if (chatType === ChatType.GAME_INFO) return ""
                    } catch (t: NoSuchMethodError) {
                    }
                    // Silence on legacy MC
                    if (component != null) this.jsonMessage = component.getJson()
                    else  // Md_5 way of dealing with packets
                        if (packet.size() > 1) {
                            var secondField: Any = packet.readSafely(1)
                            // Support "Adventure" library in PaperSpigot
                            if (secondField == null) {
                                secondField = packet.readSafely(2)
                                if (secondField != null) this.adventure = true
                            }
                            if (secondField is Array<*> && secondField.isArrayOf<BaseComponent>()) {
                                this.jsonMessage = Remain.toJson(*secondField as Array<BaseComponent>)
                                this.isBaseComponent = true
                            }
                        }
                }
            } else  // No components for this MC version
                this.jsonMessage = event.getPacket().getStrings().read(0)
            val jsonMessage = this.jsonMessage
            if (jsonMessage != null && !jsonMessage.isEmpty())  // Only check valid messages, skipping those over 50k since it would cause rules
            // to take too long and overflow. 99% packets are below this size, it may even be
            // that such oversized packets are maliciously sent so we protect the server from freeze
                if (jsonMessage.length < 50000) {
                    val legacyText: String
                    // Catch errors from other plugins and silence them
                    try {
                        legacyText = Remain.toLegacyText(jsonMessage, false)
                    } catch (t: Throwable) {
                        return ""
                    }
                    return legacyText
                }
            return ""
        }

        /*
		 * Helper method to get content of all children of the given component
		 */
        private fun mergeChildren(component: Any, contents: MutableList<String>) {
            val contentMethod: Method? = ReflectionUtil.getMethod(component.javaClass, "content")
            val childrenMethod: Method? = ReflectionUtil.getMethod(component.javaClass, "children")
            var textComponentClass = PacketListener.textComponentClass
            if (textComponentClass == null) {
                textComponentClass = ReflectionUtil.lookupClass<Any>("net.kyori.adventure.text.TextComponent")
                PacketListener.textComponentClass = textComponentClass
            }
            if (textComponentClass.isAssignableFrom(component.javaClass)) {
                contents.add(ReflectionUtil.invoke(contentMethod!!, component))
                for (child in ReflectionUtil.invoke<Any>(childrenMethod!!, component) as MutableList<*>) if (child != null)
                    mergeChildren(
                        child,
                        contents
                    )
            }
        }

        /*
		 * Writes the edited message as JSON format from the event
		 */
        private fun writeEditedMessage(message: String, event: PacketEvent) {
            val packet: PacketContainer = event.getPacket()
            if (!this.editJson()) this.jsonMessage = Remain.toJson(message)
            val jsonMessage: String = this.jsonMessage ?: ""
            if (this.systemChat) {
                // We first need to get rid of Adventure library adding an extra field, so that the string JSON will be used below
                // Thanks to lukalt for help! https://github.com/dmulloy2/ProtocolLib/issues/2330#issuecomment-1517542145
                try {
                    val adventureModifier: StructureModifier<Any> =
                        packet.getModifier().withType(AdventureComponentConverter.getComponentClass())
                    if (!adventureModifier.getFields().isEmpty()) adventureModifier.write(0, null)
                } catch (ignored: Throwable) {
                }
                // Ignore if Adventure is unavailable
                try {
                    packet.getChatComponents().write(0, WrappedChatComponent.fromJson(jsonMessage))
                } catch (t: FieldAccessException) {
                    packet.getStrings().write(0, jsonMessage)
                }
            } else if (this.isBaseComponent) packet.getModifier()
                .writeSafely(if (this.adventure) 2 else 1, Remain.toComponent(jsonMessage))
            else if (MinecraftVersion.atLeast(V.v1_7)) packet.getChatComponents()
                .writeSafely(0, WrappedChatComponent.fromJson(jsonMessage))
            else packet.getStrings().writeSafely(
                0,
                SerializedMap.of("text", jsonMessage.substring(1, jsonMessage.length - 1)).toJson()
            )
        }

        /**
         * 在我们接收并解析聊天消息数据包时自动调用。
         *
         * 这里可以使用 [getEvent] 和 [getPlayer]。
         * 取消数据包的推荐方式是抛出 [EventHandledException]
         *
         * 如果你编辑了消息，我们会自动将其设置回去。
         *
         * @param message
         * @return
         */
        protected abstract fun onMessage(message: String): String

        /**
         * 在我们接收聊天消息并将其解析为纯 json 时自动调用。
         * 这里可以使用 [getEvent] 和 [getPlayer]。
         *
         * 如果你编辑了 jsonMessage，除非调用 [editJson] 并将其设为 true，否则我们不会把它设置回去。
         *
         * @param jsonMessage
         *
         * @return
         */
        protected fun onJsonMessage(jsonMessage: String): String {
            return jsonMessage
        }

        /**
         * false（默认）= 根据 [onMessage] 编辑消息
         * true = 根据 [onJsonMessage] 编辑消息
         *
         * @return
         */
        protected fun editJson(): Boolean {
            return false
        }

        /**
         * 事件字段，便于在可覆盖的方法中调用
         */
        fun getEvent(): PacketEvent? {
            return this.event
        }

        /**
         * 可在下方使用的玩家字段
         */
        fun getPlayer(): Player? {
            return this.player
        }
    }


    /**
     * 便捷类，使你无需指定哪个插件是数据包适配器的所有者
     */
    protected open inner class SimpleAdapter(priority: ListenerPriority, type: PacketType) :
        PacketAdapter(SimplePlugin.getInstance(), priority, type) {
        /**
         * 我们正在监听的数据包
         */
        private val type: PacketType

        /**
         * 为给定数据包类型创建新的数据包适配器
         *
         * @param type
         */
        constructor(type: PacketType) : this(ListenerPriority.NORMAL, type)

        /**
         * 以给定优先级为给定数据包类型创建新的数据包适配器
         *
         * @param priority
         * @param type
         */
        init {
            this.type = type
        }

        /**
         * 当客户端向服务器发送 [type] 时自动触发此方法。
         *
         * @param event
         */
        override fun onPacketReceiving(event: PacketEvent) {
            throw FoException("Override onPacketReceiving to handle receiving client>server packet type " + this.type)
        }

        /**
         * 当服务器要向客户端发送 [type] 时自动触发此方法。
         *
         * @param event
         */
        override fun onPacketSending(event: PacketEvent) {
            throw FoException("Override onPacketReceiving to handle sending server>client packet type " + this.type)
        }

        fun getType(): PacketType {
            return this.type
        }
    }

    companion object {
        /**
         * 存放 1.19 系统聊天数据包构造器和 Adventure 相关内容，以获得最佳性能
         */
        private var textComponentClass: Class<*>? = null
    }
}
