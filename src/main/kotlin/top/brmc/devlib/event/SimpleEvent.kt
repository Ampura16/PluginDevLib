package top.brmc.devlib.event

import org.bukkit.Bukkit
import org.bukkit.event.Event

/**
 * Bukkit 事件类的简单扩展，用于支持额外的功能，
 * 目前包括：
 *
 *  * 让事件在同步和异步场景下都能正常工作而不报错
 */
abstract class SimpleEvent : Event {
    protected constructor() : super(!Bukkit.isPrimaryThread())

    /**
     * 创建一个新事件，并指明它是否在
     * Minecraft 服务器主线程上运行
     *
     * @param async
     */
    protected constructor(async: Boolean) : super(async)
}
