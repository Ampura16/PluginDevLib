package top.brmc.devlib.model

import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import top.brmc.devlib.Common

/**
 * 兼容 Folia 的 Bukkit Runnable 替代方案。
 */
abstract class SimpleRunnable : Runnable {
    private var task: BukkitTask? = null

    @Synchronized
    @Throws(IllegalStateException::class)
    fun cancel() {
        checkScheduled()

        task!!.cancel()
    }

    /**
     * 将此任务加入调度器，在下一刻运行。
     *
     * @param plugin 调度该任务的插件引用
     * @return [SimpleTask]
     * @throws IllegalArgumentException 如果 plugin 为 null
     * @throws IllegalStateException    如果此任务已被调度
     */
    @Synchronized
    @Throws(IllegalArgumentException::class, IllegalStateException::class)
    fun runTask(plugin: Plugin): BukkitTask? {
        checkNotYetScheduled()

        return setupTask(Common.runLater(this))
    }

    /**
     * 将此任务加入调度器，在下一刻异步运行。
     *
     * @param plugin 调度该任务的插件引用
     * @return [SimpleTask]
     * @throws IllegalArgumentException 如果 plugin 为 null
     * @throws IllegalStateException    如果此任务已被调度
     */
    @Synchronized
    @Throws(IllegalArgumentException::class, IllegalStateException::class)
    fun runTaskAsync(plugin: Plugin): BukkitTask? {
        checkNotYetScheduled()

        return setupTask(Common.runAsync(this))
    }

    /**
     * 调度此任务在指定的服务器刻数之后运行。
     *
     * @param plugin 调度该任务的插件引用
     * @param delay  运行任务前要等待的刻数
     * @return [SimpleTask]
     * @throws IllegalArgumentException 如果 plugin 为 null
     * @throws IllegalStateException    如果此任务已被调度
     */
    @Synchronized
    @Throws(IllegalArgumentException::class, IllegalStateException::class)
    fun runTaskLater(plugin: Plugin, delay: Long): BukkitTask? {
        checkNotYetScheduled()

        return setupTask(Common.runLater(delay.toInt(), this))
    }

    /**
     * 调度此任务在指定的服务器刻数之后异步运行。
     *
     * @param plugin 调度该任务的插件引用
     * @param delay  运行任务前要等待的刻数
     * @return [SimpleTask]
     * @throws IllegalArgumentException 如果 plugin 为 null
     * @throws IllegalStateException    如果此任务已被调度
     */
    @Synchronized
    @Throws(IllegalArgumentException::class, IllegalStateException::class)
    fun runTaskLaterAsynchronously(plugin: Plugin, delay: Long): BukkitTask? {
        checkNotYetScheduled()

        return setupTask(Common.runLaterAsync(delay.toInt(), this))
    }

    /**
     * 调度此任务在指定的服务器刻数之后运行。
     *
     * @param plugin 调度该任务的插件引用
     * @param delay 首次运行任务前要等待的刻数
     * @param period 再次运行任务前要等待的刻数
     *
     * @return [SimpleTask]
     * @throws IllegalArgumentException 如果 plugin 为 null
     * @throws IllegalStateException    如果此任务已被调度
     */
    @Synchronized
    @Throws(IllegalArgumentException::class, IllegalStateException::class)
    fun runTaskTimer(plugin: Plugin, delay: Long, period: Long): BukkitTask? {
        checkNotYetScheduled()

        return setupTask(Common.runTimer(delay.toInt(), period.toInt(), this))
    }

    /**
     * 调度此任务在指定的服务器刻数之后异步运行。
     *
     * @param plugin 调度该任务的插件引用
     * @param delay 首次运行任务前要等待的刻数
     * @param period 再次运行任务前要等待的刻数
     *
     * @return [SimpleTask]
     * @throws IllegalArgumentException 如果 plugin 为 null
     * @throws IllegalStateException    如果此任务已被调度
     */
    @Synchronized
    @Throws(IllegalArgumentException::class, IllegalStateException::class)
    fun runTaskTimerAsynchronously(plugin: Plugin, delay: Long, period: Long): BukkitTask? {
        checkNotYetScheduled()

        return setupTask(Common.runTimerAsync(delay.toInt(), period.toInt(), this))
    }

    private fun checkScheduled() {
        checkNotNull(task) { "Not scheduled yet" }
    }

    private fun checkNotYetScheduled() {
        check(task == null) { "Already scheduled" }
    }

    /**
     * @param task
     * @return
     */
    @Deprecated(
        """仅供内部使用
	 
	  """
    )
    fun setupTask(task: BukkitTask?): BukkitTask? {
        this.task = task

        return task
    }
}
