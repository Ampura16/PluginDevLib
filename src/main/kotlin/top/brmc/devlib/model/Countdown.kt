package top.brmc.devlib.model

import top.brmc.devlib.Common
import top.brmc.devlib.Valid

/**
 * 表示一个倒数到 0 后停止的可运行定时任务
 */
abstract class Countdown protected constructor(countdownSeconds: Int) : Runnable {
    /**
     * 倒计时的起始秒数
     */
    private val countdownSeconds: Int

    /**
     * 从开始到现在已过去多少秒？
     */
    private var secondsSinceStart: Int = 0

    /**
     * 此倒计时当前是否已暂停？
     */
    private var paused: Boolean = false

    /**
     * 与此倒计时关联的 Bukkit 内部任务
     */
    private var task: SimpleTask? = null

    /**
     * 根据给定时间创建新的倒计时
     *
     * @param time
     */
    protected constructor(time: SimpleTime) : this(time.getTimeSeconds().toInt())

    /**
     * 创建新的倒计时
     *
     * @param countdownSeconds
     */
    init {
        this.countdownSeconds = countdownSeconds
    }

    override fun run() {
        this.secondsSinceStart++
        if (this.secondsSinceStart < this.countdownSeconds) try {
            this.onTick()
        } catch (t: Throwable) {
            try {
                this.onTickError(t)
            } catch (tt: Throwable) {
                Common.log("Unable to handle onTickError, got " + t + ": " + tt.message)
            }
            Common.error(
                t,
                "Error in countdown!",
                "Seconds since start: " + this.secondsSinceStart,
                "Counting till: " + this.countdownSeconds,
                "%error"
            )
        }
        else {
            this.cancel()
            this.onEnd()
        }
    }

    /**
     * 此倒计时启动时调用
     */
    protected fun onStart() {
    }

    /**
     * 每次计时（默认每秒）时调用，直到倒数到 0
     */
    protected abstract fun onTick()

    /**
     * 计时到达最终的 0 并停止时调用。
     */
    protected abstract fun onEnd()

    /**
     * 当 [onTick] 方法抛出错误时调用（错误已被记录）
     *
     * @param t
     */
    protected fun onTickError(t: Throwable) {
    }

    /**
     * 返回剩余时间（秒）
     *
     * @return
     */
    fun getTimeLeft(): Int {
        return this.countdownSeconds - this.secondsSinceStart
    }

    /**
     * 返回从开始到现在已过去的时间（秒）
     *
     * @return
     */
    fun getElapsedTime(): Int {
        return this.secondsSinceStart
    }

    /**
     * 设置此倒计时已经过去的时间。
     *
     * @param time
     */
    fun setElapsedTime(time: SimpleTime) {
        this.setElapsedTime(time.getTimeSeconds().toInt())
    }

    /**
     * 设置此倒计时已经过去的时间。
     *
     * @param secondsElapsed 以秒为单位的时间
     */
    fun setElapsedTime(secondsElapsed: Int) {
        this.secondsSinceStart = secondsElapsed
    }

    /**
     * 启动此倒计时；若已在运行则失败
     */
    fun launch() {
        Valid.checkBoolean(!this.isRunning(), "Task " + this + " already scheduled!")
        Valid.checkBoolean(!this.paused, "You cannot launch a countdown that is paused!")
        this.task = Common.runTimer(
            START_DELAY,
            TICK_PERIOD,
            this
        )
        this.onStart()
    }

    /**
     * 暂停此倒计时；若未被调度则失败
     */
    fun pause() {
        Valid.checkBoolean(this.isRunning(), "Countdown must be scheduled in order to pause it!")
        this.task!!.cancel()
        this.task = null
        this.paused = true
    }

    /**
     * 恢复此倒计时；若并未暂停则失败（可用 [isPaused] 判断）
     */
    fun resume() {
        Valid.checkBoolean(this.paused, "Countdown must be paused in order to resume it!")
        this.task = Common.runTimer(
            START_DELAY,
            TICK_PERIOD,
            this
        )
        this.paused = false
    }

    /**
     * 取消此倒计时；若未被调度则失败（可用 [isRunning] 判断）
     */
    fun cancel() {
        this.task!!.cancel()
        this.task = null
        this.secondsSinceStart = 0
    }

    /**
     * 若此倒计时正在运行则返回 true
     *
     * @return
     */
    fun isRunning(): Boolean {
        return this.task != null
    }

    /**
     * 返回此倒计时是否已暂停。
     *
     * @return
     */
    fun isPaused(): Boolean {
        return this.paused
    }

    override fun toString(): String {
        return this.javaClass
            .getSimpleName() + "{" + this.countdownSeconds + ", taskId=" + (if (this.isRunning()) this.task!!.getTaskId() else "not running") + "}"
    }

    /**
     * 倒计时的起始秒数
     */
    fun getCountdownSeconds(): Int {
        return this.countdownSeconds
    }

    /**
     * 从开始到现在已过去多少秒？
     */
    protected fun getSecondsSinceStart(): Int {
        return this.secondsSinceStart
    }

    companion object {
        /**
         * 开始倒计时前要等待多久（刻）？
         *
         * 设为 1 秒。
         */
        private const val START_DELAY: Int = 20

        /**
         * 每次计数之间要等待多久（刻）？
         *
         * 设为 1 秒。
         */
        private const val TICK_PERIOD: Int = 20
    }
}
