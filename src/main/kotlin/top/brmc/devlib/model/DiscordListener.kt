package top.brmc.devlib.model

import java.util.ArrayList
import java.util.HashMap
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.event.Listener
import top.brmc.devlib.Common
import top.brmc.devlib.collection.StrictSet
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain
import github.scarsz.discordsrv.DiscordSRV
import github.scarsz.discordsrv.api.ListenerPriority
import github.scarsz.discordsrv.api.Subscribe
import github.scarsz.discordsrv.api.events.DiscordGuildMessagePostProcessEvent
import github.scarsz.discordsrv.api.events.DiscordGuildMessagePreProcessEvent
import github.scarsz.discordsrv.api.events.GameChatMessagePreProcessEvent
import github.scarsz.discordsrv.dependencies.jda.api.JDA
import github.scarsz.discordsrv.dependencies.jda.api.entities.Member
import github.scarsz.discordsrv.dependencies.jda.api.entities.Message
import github.scarsz.discordsrv.dependencies.jda.api.entities.MessageChannel
import github.scarsz.discordsrv.dependencies.jda.api.entities.TextChannel
import github.scarsz.discordsrv.dependencies.jda.api.entities.User
import github.scarsz.discordsrv.dependencies.jda.api.exceptions.ErrorResponseException
import github.scarsz.discordsrv.dependencies.jda.api.exceptions.HierarchyException
import github.scarsz.discordsrv.util.DiscordUtil
import github.scarsz.discordsrv.util.WebhookUtil

abstract class DiscordListener protected constructor() : Listener {
    /**
     * 临时存储最近收到的消息
     */
    private var message: Message? = null

    /**
     * 编辑消息时使用。由于编辑消息后其 ID 会改变，
     * 此映射将旧消息 ID 对应到新 ID
     */
    private val editedMessages: MutableMap<Long, Long> = HashMap()

    /**
     * 为 DiscordSRV 插件创建新的 Discord 监听器
     *
     * @param channel
     */
    init {
        registeredListeners.add(this)
    }

    /**
     * 注册以监听事件（仅当尚未注册时）
     */
    fun register() {
        if (!registeredListeners.contains(this)) registeredListeners.add(
            this
        )
    }

    /*
	 * Called automatically when someone writes a message in a Discord channel
	 */
    private fun handleMessageReceived(event: DiscordGuildMessagePreProcessEvent) {
        this.message = event.getMessage()
        this.onMessageReceived(event)
    }

    /*
	 * Called automatically when someone writes a message in a Discord channel
	 */
    private fun handleMessageReceivedLate(event: DiscordGuildMessagePostProcessEvent) {
        this.message = event.getMessage()
        this.onMessageReceivedLate(event)
    }

    /**
     * 覆盖此方法，以便在有人于 Discord 频道中发消息时运行代码
     *
     * @param event
     */
    protected abstract fun onMessageReceived(event: DiscordGuildMessagePreProcessEvent)

    /**
     * 覆盖此方法，以便在有人于 Discord 频道中发消息、
     * 且消息已被 DiscordSRV 处理（替换变量等）之后运行代码。
     *
     * @param event
     */
    protected fun onMessageReceivedLate(event: DiscordGuildMessagePostProcessEvent) {
    }

    /**
     * 当有人在 Minecraft 中发送消息且 DiscordSRV 自动处理它时
     * 自动调用——如果你自己处理消息，建议在此
     * 取消该事件，以避免重复发送
     *
     * @param event
     */
    protected fun onMessageSent(event: GameChatMessagePreProcessEvent) {
    }

    /**
     * 查找玩家的便捷方法，若玩家不在线
     * 则会中止你的代码，参见 [checkBoolean]
     *
     * @param playerName
     * @param offlineMessage
     * @return
     */
    protected fun findPlayer(playerName: String, offlineMessage: String): Player {
        val player: Player? = Bukkit.getPlayer(playerName)
        this.checkBoolean(player != null, offlineMessage)
        return player!!
    }

    /**
     * 根据给定 ID 获取 [TextChannel]
     *
     * @param channelId
     * @return
     */
    protected fun findChannel(channelId: Long): TextChannel? {
        val jda: JDA = DiscordUtil.getJda()
        // JDA can be null when server is starting or connecting
        if (jda != null) return jda.getTextChannelById(channelId)
        return null
    }

    /**
     * 获取与给定名称匹配的 [TextChannel] 列表
     *
     * @param channelId
     * @return
     */
    protected fun findChannels(channelName: String): MutableList<TextChannel> {
        val jda: JDA = DiscordUtil.getJda()
        // JDA can be null when server is starting or connecting
        if (jda != null) {
            val channels: MutableList<TextChannel> = ArrayList()
            for (channel in jda.getTextChannels()) if (channel.getName().equals(channelName, ignoreCase = true)) channels.add(
                channel
            )
            return channels
        }
        return ArrayList()
    }

    /**
     * 返回所有已关联频道名称的列表
     *
     * @return
     */
    protected fun getChannelsNames(): MutableSet<String> {
        return HookManager.getDiscordChannels()
    }

    /**
     * 检查给定值是否为 true，若否，则向 Discord 发送警告
     * 消息并删除收到的消息
     *
     * 若该布尔值为 false，你后面的代码将停止执行
     *
     * @param value
     * @param warningMessage
     * @throws RemovedMessageException
     */
    @Throws(RemovedMessageException::class)
    protected fun checkBoolean(value: Boolean, warningMessage: String) {
        if (!value) this.removeAndWarn(warningMessage)
    }

    /**
     * 删除收到的消息，并由机器人发送一条警告消息，
     * 显示 2 秒后删除。
     *
     * @param warningMessage
     */
    protected fun removeAndWarn(warningMessage: String) {
        this.removeAndWarn(this.message!!, warningMessage)
    }

    /**
     * 删除给定消息，并由机器人发送一条警告消息，
     * 显示 2 秒后删除。
     *
     * @param message
     * @param warningMessage
     */
    protected fun removeAndWarn(message: Message, warningMessage: String) {
        this.removeAndWarn(message, warningMessage, 2)
    }

    /**
     * 删除给定消息，并由机器人发送一条警告消息，
     * 显示给定秒数后删除。
     *
     * @param message
     * @param warningMessage
     * @param warningDurationSeconds 警告消息的显示时长
     */
    protected fun removeAndWarn(message: Message, warningMessage: String, warningDurationSeconds: Int) {
        message.delete().complete()
        val channel: MessageChannel = message.getChannel()
        val channelWarningMessage: Message = channel.sendMessage(warningMessage).complete()
        channel.deleteMessageById(channelWarningMessage.getIdLong())
            .completeAfter(warningDurationSeconds.toLong(), TimeUnit.SECONDS)
        throw RemovedMessageException()
    }

    /**
     * 向聊天发送一条 2 秒后消失的消息，并中止你的代码
     *
     * @param message
     */
    protected fun returnHandled(message: String) {
        val notifyMessage: Message = this.message!!.getChannel().sendMessage(message).complete()
        notifyMessage.delete().completeAfter(2L, TimeUnit.SECONDS)
        throw RemovedMessageException()
    }

    /**
     * 返回给定成员是否拥有给定名称的角色，
     * 不区分大小写
     *
     * @param member
     * @param roleName
     * @return
     */
    fun hasRole(member: Member, roleName: String): Boolean {
        for (role in member.getRoles()) if (role.getName().equals(roleName, ignoreCase = true)) return true
        return false
    }

    /**
     * 以发送者身份向 Discord 频道发送消息的便捷方法
     *
     * 对玩家提供增强功能
     *
     * @param sender
     * @param channelName
     * @param message
     */
    fun sendMessage(sender: Player, channelName: String, message: String) {
        HookManager.sendDiscordMessage(sender, channelName, message)
    }

    /**
     * 向 Discord 频道发送消息的便捷方法
     *
     * @param channelName
     * @param message
     */
    fun sendMessage(channelName: String, message: String) {
        HookManager.sendDiscordMessage(channelName, message)
    }

    /**
     * 若给定发送者是有效的 Player，则以其身份发送 webhook 消息
     *
     * @param sender
     * @param channelName
     * @param message
     */
    fun sendWebhookMessage(sender: CommandSender, channelName: String, message: String) {
        val channels: MutableList<TextChannel> = this.findChannels(channelName)
        val channel: TextChannel? = if (channels.isEmpty()) null else channels.get(0)
        if (channel == null) return
        // Send the message
        Common.runAsync({
            try {
                // You can remove this if you don't want to use webhooks
                if (sender is Player) WebhookUtil.deliverMessage(channel, sender as Player, message)
                else HookManager.sendDiscordMessage(sender, channelName, message)
            } catch (ex: ErrorResponseException) {
                Debugger.debug(
                    "discord",
                    "Unable to send message to Discord channel " + channelName + ", message: " + message
                )
            }
        })
    }

    /**
     * 向给定频道发送一条显示四秒的消息
     *
     * @param channel
     * @param message
     */
    fun flashMessage(channel: TextChannel, message: String) {
        val finalMessage: String = Common.stripColors(message)
        Common.runAsync({
            val sentMessage: Message = channel.sendMessage(finalMessage).complete()
            Common.runLaterAsync(4 * 20, {
                try {
                    channel.deleteMessageById(sentMessage.getIdLong()).complete()
                } catch (ex: ErrorResponseException) {
                    // Silence if deleted already
                    if (ex.message?.contains("Unknown Message") != true) ex.printStackTrace()
                }
            })
        })
    }

    /**
     * 按 ID 删除给定消息
     *
     * @param channel
     * @param messageId
     */
    fun deleteMessageById(channel: TextChannel, messageId: Long) {
        Common.runAsync({
            // Try updating the message ID in case it has been edited
            val latestMessageId: Long = this.editedMessages.getOrDefault(messageId, messageId)
            try {
                channel.deleteMessageById(latestMessageId).complete()
            } catch (t: Throwable) {
                // ignore already deleted
                if (t !is ErrorResponseException) t.printStackTrace()
                else Debugger.debug(
                    "discord",
                    "Could not remove Discord message in channel \'" + channel.getName() + "\' id " + latestMessageId + ", it was probably deleted otherwise or this is a bug."
                )
            }
        })
    }

    /**
     * 按 ID 编辑给定消息
     *
     * @param channel
     * @param messageId
     * @param format
     */
    fun editMessageById(channel: TextChannel, messageId: Long, format: String) {
        Common.runAsync({
            try {
                val message: Message = channel.retrieveMessageById(messageId).complete()
                if (message != null) {
                    // Remove old message
                    channel.deleteMessageById(messageId).complete()
                    // Send a new one
                    val newSentMessage: Message =
                        channel.sendMessage(format.replace("{player}", message.getAuthor().getName())).complete()
                    this.editedMessages.put(messageId, newSentMessage.getIdLong())
                }
            } catch (t: Throwable) {
                if (!t.toString().contains("Unknown Message")) t.printStackTrace()
            }
        })
    }

    /**
     * 若发送者已关联账号，尝试将其名称解析为 Minecraft 名称
     *
     * @param member
     * @param author
     * @return
     */
    protected fun findPlayerName(member: Member, author: User): String {
        val discordName: String = member.getNickname() ?: author.getName()
        val linkedId: UUID = DiscordSRV.getPlugin().getAccountLinkManager().getUuid(author.getId())
        val player: Player?
        if (linkedId != null)  // You could potentially look this in offline players too
        // using an async callback to prevent lag if there's tons
        // of players saved or in case of a HTTP request
            player = Remain.getPlayerByUUID(linkedId)
        else player = Bukkit.getPlayer(discordName)
        return if (player != null && player.isOnline()) player.getName() else discordName
    }

    /**
     * 尝试将该玩家名称踢出频道
     *
     * @param discordSender
     * @param reason
     */
    fun kickMember(discordSender: DiscordSender, reason: String) {
        Common.runAsync({
            try {
                val member: Member = DiscordUtil.getMemberById(discordSender.getUser().getId())
                if (member != null) member.kick(reason).complete()
            } catch (ex: HierarchyException) {
                Common.log("Unable to kick " + discordSender.getName() + " because he appears to be Discord administrator")
            }
        })
    }


    /**
     * 用于阻止后续代码执行的内部异常
     */
    private class RemovedMessageException : RuntimeException() {
        companion object {
            private const val serialVersionUID: Long = 1L
        }
    }


    /**
     * 将收到的 Discord 消息分发给所有 [DiscordListener] 类
     */
    @Deprecated("仅供内部使用")
    class DiscordListenerImpl private constructor() : Listener {
        /**
         * 重新加载监听器
         */
        fun resubscribe() {
            DiscordSRV.api.unsubscribe(this)
            DiscordSRV.api.subscribe(this)
        }

        /**
         * 注册插件钩子
         *
         * https://github.com/kangarko/ChatControl-Red/issues/703
         */
        fun registerHook() {
            try {
                DiscordSRV.getPlugin().getPluginHooks().add(SimplePlugin::getInstance)
            } catch (err: Error) {
            }
            // Support previous Discord versions
        }

        /**
         * 将此消息平均分发给所有监听器
         *
         * @param event
         */
        @Subscribe(priority = ListenerPriority.HIGH)
        fun onMessageReceived(event: DiscordGuildMessagePreProcessEvent) {
            synchronized(SimplePlugin.getInstance()) {
                for (listener in registeredListeners) try {
                    listener.handleMessageReceived(event)
                } catch (ex: RemovedMessageException) {
                } catch (t: Throwable) {
                    Common.error(
                        t,
                        "Failed to handle DiscordSRV->Minecraft message (pre process)!",
                        "Sender: " + event.getAuthor().getName(),
                        "Channel: " + event.getChannel().getName(),
                        "Message: " + event.getMessage().getContentDisplay()
                    )
                }
            }
        }

        /**
         * 将此消息平均分发给所有监听器
         *
         * @param event
         */
        @Subscribe(priority = ListenerPriority.HIGH)
        fun onMessageReceivedLate(event: DiscordGuildMessagePostProcessEvent) {
            synchronized(SimplePlugin.getInstance()) {
                for (listener in registeredListeners) try {
                    listener.handleMessageReceivedLate(event)
                } catch (ex: RemovedMessageException) {
                } catch (t: Throwable) {
                    Common.error(
                        t,
                        "Failed to handle DiscordSRV->Minecraft message (post process)!",
                        "Sender: " + event.getAuthor().getName(),
                        "Channel: " + event.getChannel().getName(),
                        "Message: " + event.getMessage().getContentDisplay()
                    )
                }
            }
        }

        /**
         * 当 DiscordSRV 处理 Minecraft 消息并准备将其
         * 发送到 Discord 时通知
         *
         * @param event
         */
        @Subscribe(priority = ListenerPriority.HIGH)
        fun onMessageSend(event: GameChatMessagePreProcessEvent) {
            synchronized(SimplePlugin.getInstance()) {
                for (listener in registeredListeners) try {
                    listener.onMessageSent(event)
                } catch (ex: RemovedMessageException) {
                } catch (t: Throwable) {
                    Common.error(
                        t,
                        "Failed to handle Minecraft->DiscordSRV message!",
                        "Sender: " + event.getPlayer().getName(),
                        "Channel: " + event.getChannel(),
                        "Message: " + event.getMessage()
                    )
                }
            }
        }

        companion object {
            private val instance: DiscordListenerImpl =
                DiscordListenerImpl()

            @JvmStatic
            fun getInstance(): DiscordListenerImpl {
                return instance
            }
        }
    }

    /**
     * 编辑消息时使用。由于编辑消息后其 ID 会改变，
     * 此映射将旧消息 ID 对应到新 ID
     */
    protected fun getEditedMessages(): MutableMap<Long, Long> {
        return this.editedMessages
    }

    companion object {
        /**
         * 保存已注册的 Discord 监听器
         */
        private val registeredListeners: StrictSet<DiscordListener> = StrictSet()

        /**
         * 清除所有已注册的监听器
         */
        @JvmStatic
        fun clearRegisteredListeners() {
            registeredListeners.clear()
        }
    }
}
