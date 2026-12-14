package top.brmc.devlib.model

import java.util.UUID
import java.util.concurrent.TimeUnit
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.Server
import org.bukkit.command.CommandSender
import org.bukkit.permissions.Permission
import org.bukkit.permissions.PermissionAttachment
import org.bukkit.permissions.PermissionAttachmentInfo
import org.bukkit.plugin.Plugin
import org.jetbrains.annotations.NotNull
import top.brmc.devlib.Common
import top.brmc.devlib.exception.FoException
import github.scarsz.discordsrv.dependencies.jda.api.entities.Message
import github.scarsz.discordsrv.dependencies.jda.api.entities.MessageChannel
import github.scarsz.discordsrv.dependencies.jda.api.entities.User
import net.kyori.adventure.text.Component

/**
 * 表示用于 Discord 集成的 Discord 命令发送者
 */
class DiscordSender(
    name: String,
    uniqueId: UUID,
    cache: Any,
    offlinePlayer: OfflinePlayer,
    user: User,
    channel: MessageChannel,
    message: Message
) : CommandSender {
    private val name: String
    private val uniqueId: UUID

    @Deprecated(
        """此字段存储任意的玩家缓存值，供上游插件（如
	  chatcontrol）存放数据，例如某玩家是否屏蔽了此玩家等。"""
    )
    private val cache: Any

    
    private val offlinePlayer: OfflinePlayer
    private val user: User
    private val channel: MessageChannel
    private val message: Message

    override fun isPermissionSet(permission: String): Boolean {
        throw this.unsupported("isPermissionSet")
    }

    override fun isPermissionSet(permission: Permission): Boolean {
        throw this.unsupported("isPermissionSet")
    }

    override fun hasPermission(perm: String): Boolean {
        return false
    }

    override fun hasPermission(perm: Permission): Boolean {
        return false
    }

    override fun addAttachment(plugin: Plugin, name: String, value: Boolean): PermissionAttachment {
        throw this.unsupported("addAttachment")
    }

    override fun addAttachment(plugin: Plugin): PermissionAttachment {
        throw this.unsupported("addAttachment")
    }

    override fun addAttachment(plugin: Plugin, name: String, value: Boolean, ticks: Int): PermissionAttachment {
        throw this.unsupported("addAttachment")
    }

    override fun addAttachment(plugin: Plugin, ticks: Int): PermissionAttachment {
        throw this.unsupported("addAttachment")
    }

    override fun removeAttachment(attachment: PermissionAttachment) {
        throw this.unsupported("removeAttachment")
    }

    override fun recalculatePermissions() {
        throw this.unsupported("recalculatePermissions")
    }

    override fun getEffectivePermissions(): MutableSet<PermissionAttachmentInfo> {
        throw this.unsupported("getEffectivePermissions")
    }

    override fun isOp(): Boolean {
        throw this.unsupported("isOp")
    }

    override fun setOp(op: Boolean) {
        throw this.unsupported("setOp")
    }

    override fun sendMessage(vararg messages: String) {
        for (message in messages) this.sendMessage(message)
    }

    override fun sendMessage(message: String) {
        val finalMessage: String = Common.stripColors(message)
        Common.runAsync({
            val sentMessage: Message = this.channel.sendMessage(finalMessage).complete()
            try {
                // Automatically remove after a short while
                this.channel.deleteMessageById(sentMessage.getIdLong()).completeAfter(4, TimeUnit.SECONDS)
            } catch (t: Throwable) {
                // Ignore already deleted messages
                if (!t.toString().contains("Unknown Message")) t.printStackTrace()
            }
        })
    }

    override fun getName(): String {
        return this.name
    }

    override fun getServer(): Server {
        return Bukkit.getServer()
    }

    override fun spigot(): CommandSender.Spigot {
        throw this.unsupported("spigot")
    }

    private fun unsupported(method: String): FoException {
        return FoException("DiscordSender cannot invoke " + method + "()")
    }

    /**
     * @see org.bukkit.command.CommandSender.sendMessage
     */
    override fun sendMessage(uuid: UUID?, message: String) {
        this.sendMessage(message)
    }

    /**
     * @see org.bukkit.command.CommandSender.sendMessage
     */
    override fun sendMessage(uuid: UUID?, vararg messages: String) {
        this.sendMessage(*messages)
    }

    @NotNull
    override fun name(): Component {
        return Component.text(this.name)
    }

    fun getUniqueId(): UUID {
        return this.uniqueId
    }

    @Deprecated(
        """此字段存储任意的玩家缓存值，供上游插件（如
	  chatcontrol）存放数据，例如某玩家是否屏蔽了此玩家等。"""
    )
    fun getCache(): Any {
        return this.cache
    }

    
    fun getOfflinePlayer(): OfflinePlayer {
        return this.offlinePlayer
    }

    fun getUser(): User {
        return this.user
    }

    fun getChannel(): MessageChannel {
        return this.channel
    }

    fun getMessage(): Message {
        return this.message
    }

    init {
        this.name = name
        this.uniqueId = uniqueId
        this.cache = cache
        this.offlinePlayer = offlinePlayer
        this.user = user
        this.channel = channel
        this.message = message
    }
}
