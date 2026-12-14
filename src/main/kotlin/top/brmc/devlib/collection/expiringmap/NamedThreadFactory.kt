package top.brmc.devlib.collection.expiringmap

import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger

/**
 * 命名线程工厂。
 */
class NamedThreadFactory(nameFormat: String) : ThreadFactory {
    private val threadNumber: AtomicInteger = AtomicInteger(1)
    private val nameFormat: String

    /**
     * 创建按 `nameFormat` 命名线程的线程工厂，向格式提供代表线程号的
     * 单个参数。
     * @param nameFormat
     */
    init {
        this.nameFormat = nameFormat
    }

    override fun newThread(r: Runnable): Thread {
        val thread: Thread = Thread(r, String.format(this.nameFormat, this.threadNumber.getAndIncrement()))
        thread.setDaemon(true)
        return thread
    }
}
