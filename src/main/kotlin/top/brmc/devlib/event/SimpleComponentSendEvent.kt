package top.brmc.devlib.event

import org.bukkit.command.CommandSender
import org.bukkit.event.HandlerList
import net.md_5.bungee.api.chat.TextComponent
import top.brmc.devlib.model.SimpleComponent

/**
 * 当使用 [SimpleComponent] 类中的任意 send() 或 sendAs() 方法时触发。
 *
 * 你可以用它为每个接收者单独修改消息，
 * 为每个玩家发送不同的消息。
 *
 * ** 必须使用 [SimpleComponent.setFiringEvent] 设置为 true，此事件才会被调用 **
 */
class SimpleComponentSendEvent(sender: CommandSender?, receiver: CommandSender?, component: TextComponent?) :
    SimpleCancellableEvent() {
    /**
     * 发送者，未知时为 null
     */
    
    private val sender: CommandSender?

    /**
     * 该组件的接收者
     */
    private val receiver: CommandSender?

    /**
     * 可供你修改的组件化消息
     */
    private var component: TextComponent?

    override fun getHandlers(): HandlerList {
        return Companion.handlers
    }

    /**
     * 发送者，未知时为 null
     */
    
    fun getSender(): CommandSender? {
        return this.sender
    }

    /**
     * 该组件的接收者
     */
    fun getReceiver(): CommandSender? {
        return this.receiver
    }

    /**
     * 可供你修改的组件化消息
     */
    fun getComponent(): TextComponent? {
        return this.component
    }

    /**
     * 可供你修改的组件化消息
     */
    fun setComponent(component: TextComponent?) {
        this.component = component
    }

    init {
        this.sender = sender
        this.receiver = receiver
        this.component = component
    }

    companion object {
        private val handlers: HandlerList = HandlerList()
        @JvmStatic
        fun getHandlerList(): HandlerList {
            return handlers
        }
    }
}
