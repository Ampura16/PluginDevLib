package top.brmc.devlib.event

import java.lang.reflect.Method
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.EventException
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerEvent
import org.bukkit.plugin.EventExecutor
import top.brmc.devlib.Common
import top.brmc.devlib.Messenger
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.debug.LagCatcher
import top.brmc.devlib.exception.EventHandledException
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.Variables
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 允许插件修改事件监听优先级的简单方式
 *
 * @param T 我们监听的事件
 */
abstract class SimpleListener<T : Event>(
    eventClass: Class<T>,
    priority: EventPriority,
    ignoreCancelled: Boolean
) : Listener, EventExecutor {
    /**
     * 我们监听的事件
     */
    private val eventClass: Class<T>

    /**
     * 事件优先级
     */
    private val priority: EventPriority

    /**
     * 是否忽略处理流程中已被取消的事件？
     */
    private val ignoreCancelled: Boolean

    /**
     * 供部分辅助方法使用的可选玩家实现
     */
    
    private var player: Player? = null

    /**
     * 使用普通优先级创建新的监听器，
     * 并忽略已取消的事件
     *
     * @param event
     */
    constructor(event: Class<T>) : this(event, EventPriority.NORMAL)

    /**
     * 创建一个忽略已取消事件的新监听器
     *
     * @param event
     * @param priority
     */
    constructor(event: Class<T>, priority: EventPriority) : this(event, priority, true)

    @Throws(EventException::class)
    override fun execute(listener: Listener, event: Event) {
        if (!event.javaClass.equals(this.eventClass)) return
        val eventIgnored: Boolean = event.getEventName().equals("SimpleChatEvent")
        val logName: String = (if (listener != null) listener.javaClass
            .getSimpleName() + " listening to " else "") + event.getEventName() + " at " + this.priority + " priority"
        if (!eventIgnored) LagCatcher.start(logName)
        if (event is PlayerEvent) this.player = (event as PlayerEvent).getPlayer()
        else {
            try {
                val getPlayer: Method? = ReflectionUtil.getMethod(event.javaClass, "getPlayer")
                if (getPlayer != null) this.player = ReflectionUtil.invoke(getPlayer, event)
            } catch (ignored: Throwable) {
            }
        }
        try {
            this.execute(this.eventClass.cast(event))
        } catch (ex: EventHandledException) {
            val messages: Array<String> = ex.getMessages()
            val cancelled: Boolean = ex.isCancelled()
            val player = this.player
            if (messages != null && player != null) for (message in messages) {
                val replaced = Variables.replace(message, player)
                if (Messenger.ENABLED) Messenger.error(player, replaced)
                else Common.tell(player, "&c" + replaced)
            }
            if (cancelled && event is Cancellable) (event as Cancellable).setCancelled(true)
        } catch (t: Throwable) {
            Common.error(t, "Unhandled exception listening to " + this.eventClass.getSimpleName())
        } finally {
            if (!eventIgnored) LagCatcher.end(logName)
        }
        // Do not null the event since this breaks findPlayer for any scheduled tasks
        //this.event = null;
    }

    /**
     * 事件运行时执行
     *
     * @param event
     */
    protected abstract fun execute(event: T)

    /**
     * 在你的事件中调用此方法来设置玩家。
     *
     * @param player
     */
    protected fun setPlayer(player: Player) {
        this.player = player
    }

    /*
	 * Return a player from this event, null if none,
	 * used for messaging
	 */
    private fun findPlayer(): Player {
        return this.player
            ?: throw FoException("Call setPlayer() early in your event to set the player")
    }

    /**
     * 如果对象为 null，则停止后续代码执行，取消事件，并
     * 向玩家发送 null 时的消息（参见 [findPlayer]）
     *
     * @param toCheck
     * @param falseMessages
     */
    protected fun checkNotNull(toCheck: Any?, vararg nullMessages: String) {
        this.checkBoolean(toCheck != null, *nullMessages)
    }

    /**
     * 如果条件为 false，则停止后续代码执行，取消事件，并
     * 向玩家发送 false 时的消息（参见 [findPlayer]）
     *
     * @param condition
     * @param falseMessages
     */
    protected fun checkBoolean(condition: Boolean, vararg falseMessages: String) {
        if (!condition) throw EventHandledException(true, *falseMessages)
    }

    /**
     * 当玩家缺少给定权限时，停止代码执行并向玩家发送消息
     * （参见 [findPlayer]）
     *
     * @param permission
     */
    protected fun checkPerm(permission: String) {
        this.checkPerm(permission, SimpleLocalization.NO_PERMISSION)
    }

    /**
     * 返回 [findPlayer] 找到的玩家是否拥有给定权限；
     *
     * @param permission
     * @return
     */
    protected fun hasPerm(permission: String): Boolean {
        return PlayerUtil.hasPerm(this.findPlayer(), permission)
    }

    /**
     * 当玩家缺少给定权限时，停止代码执行并向玩家发送消息
     * （参见 [findPlayer]）
     *
     * @param permission
     * @param falseMessage
     */
    protected fun checkPerm(permission: String, falseMessage: String) {
        this.checkBoolean(this.findPlayer().hasPermission(permission), falseMessage.replace("{permission}", permission))
    }

    /**
     * 取消事件并向玩家发送消息（参见 [findPlayer]）
     *
     * @param messages
     */
    protected fun cancel(vararg messages: String) {
        throw EventHandledException(true, *messages)
    }

    /**
     * 取消此事件
     */
    protected fun cancel() {
        throw EventHandledException(true)
    }

    /**
     * 中止代码执行并发送消息
     *
     * @param messages
     */
    protected fun returnTell(vararg messages: String) {
        throw EventHandledException(false, *messages)
    }

    /**
     * 在 Bukkit 中注册此事件的快捷方式
     */
    fun register() {
        Bukkit.getPluginManager()
            .registerEvent(this.eventClass, this, this.priority, this, SimplePlugin.getInstance(), this.ignoreCancelled)
    }

    init {
        this.eventClass = eventClass
        this.priority = priority
        this.ignoreCancelled = ignoreCancelled
    }
}
