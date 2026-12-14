package top.brmc.devlib.model

import java.util.ArrayDeque
import java.util.Queue
import com.google.common.collect.ForwardingQueue

/**
 * 表示一个只存放少量条目的简单有限队列
 *
 * @param E
 */
class LimitedQueue<E>(capacity: Int) : ForwardingQueue<E>() {
    /**
     * 被委托的队列
     */
    private val delegate: Queue<E>

    /**
     * 队列最大容量
     */
    private val capacity: Int

    /**
     * 以给定容量创建一个新的有限队列
     *
     * @param capacity
     */
    init {
        this.delegate = ArrayDeque(capacity)
        this.capacity = capacity
    }

    protected override fun delegate(): Queue<E> {
        return this.delegate
    }

    /**
     * 参见 [Queue.add]，不过如果队列已满，会先调用 [Queue.poll] 再添加
     */
    override fun add(element: E): Boolean {
        if (this.size >= this.capacity) this.delegate.poll()

        return this.delegate.add(element)
    }

    /**
     * 参见 [Queue.addAll]
     */
    override fun addAll(elements: Collection<E>): Boolean {
        return this.standardAddAll(elements)
    }

    /**
     * 参见 [Queue.offer]
     */
    override fun offer(o: E): Boolean {
        return this.standardOffer(o)
    }
}
