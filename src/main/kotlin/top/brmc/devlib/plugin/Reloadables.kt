package top.brmc.devlib.plugin

import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import org.bukkit.event.Listener
import top.brmc.devlib.Common
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.command.SimpleCommandGroup
import top.brmc.devlib.event.SimpleListener

/**
 * 一种注册事件及其他内容的简单方式，
 * 这些内容会在插件重载时自动取消。
 */
internal class Reloadables {
    /**
     * 当前已启用的事件监听器列表
     */
    private val listeners: StrictList<Listener> = StrictList()

    /**
     * 已注册的命令组列表
     */
    private val commandGroups: StrictList<SimpleCommandGroup> = StrictList()

    // -------------------------------------------------------------------------------------------
    // Main
    // -------------------------------------------------------------------------------------------
    /**
     * 移除所有监听器并取消所有正在运行的任务
     */
    fun reload() {
        for (listener in this.listeners) HandlerList.unregisterAll(listener)

        this.listeners.clear()

        for (commandGroup in this.commandGroups) commandGroup.unregister()

        this.commandGroups.clear()
    }

    // -------------------------------------------------------------------------------------------
    // Events / Listeners
    // -------------------------------------------------------------------------------------------
    /**
     * 向 Bukkit 注册事件
     *
     * @param listener
     */
    fun registerEvents(listener: Listener) {
        Common.registerEvents(listener)

        this.listeners.add(listener)
    }

    /**
     * 使用我们的监听器向 Bukkit 注册事件
     *
     * @param T
     * @param listener
     */
    fun <T : Event> registerEvents(listener: SimpleListener<T>) {
        listener.register()

        this.listeners.add(listener)
    }

    // -------------------------------------------------------------------------------------------
    // Command groups
    // -------------------------------------------------------------------------------------------
    /**
     * 注册给定的命令组
     *
     * @param label
     * @param aliases
     * @param group
     */
    fun registerCommands(group: SimpleCommandGroup) {
        group.register()

        this.commandGroups.add(group)
    }
}
