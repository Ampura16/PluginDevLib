package top.brmc.devlib.collection.expiringmap

import java.util.concurrent.TimeUnit

/**
 * 要存入 [ExpiringMap] 的值，可选控制其过期。
 *
 * @param V 所存值的类型
 */
class ExpiringValue<V> private constructor(
    private val value: V?,
    duration: Long,
    timeUnit: TimeUnit?,
    expirationPolicy: ExpirationPolicy?
) {
    private val expirationPolicy: ExpirationPolicy?
    private val duration: Long
    private val timeUnit: TimeUnit?

    /**
     * 创建要存入 [ExpiringMap] 的 ExpiringValue。将使用映射默认的
     * [expiration policy][ExpirationPolicy] 和 [ExpiringMap.getExpiration] expiration}。
     *
     * @param value 要存的值
     * @see ExpiringMap.put
     */
    constructor(value: V) : this(
        value,
        UNSET_DURATION,
        null,
        null
    )

    /**
     * 创建要存入 [ExpiringMap] 的 ExpiringValue。将使用映射默认的
     * [ExpiringMap.getExpiration] expiration}。
     *
     * @param value            要存的值
     * @param expirationPolicy 值的过期策略
     * @see ExpiringMap.put
     */
    constructor(value: V, expirationPolicy: ExpirationPolicy?) : this(
        value,
        UNSET_DURATION,
        null,
        expirationPolicy
    )

    /**
     * 创建要存入 [ExpiringMap] 的 ExpiringValue。将使用映射默认的 [ expiration policy][ExpirationPolicy]。
     *
     * @param value    要存的值
     * @param duration 条目创建后多久应被移除
     * @param timeUnit `duration` 的时间单位
     * @throws NullPointerException timeUnit 为 null 时
     * @see ExpiringMap.put
     */
    constructor(value: V, duration: Long, timeUnit: TimeUnit?) : this(value, duration, timeUnit, null) {
        if (timeUnit == null) throw NullPointerException()
    }

    /**
     * 创建要存入 [ExpiringMap] 的 ExpiringValue。
     *
     * @param value            要存的值
     * @param duration         条目创建后多久应被移除
     * @param timeUnit         `duration` 的时间单位
     * @param expirationPolicy 值的过期策略
     * @throws NullPointerException timeUnit 为 null 时
     * @see ExpiringMap.put
     */
    constructor(value: V, expirationPolicy: ExpirationPolicy?, duration: Long, timeUnit: TimeUnit?) : this(
        value,
        duration,
        timeUnit,
        expirationPolicy
    ) {
        if (timeUnit == null) throw NullPointerException()
    }

    init {
        this.expirationPolicy = expirationPolicy
        this.duration = duration
        this.timeUnit = timeUnit
    }

    fun getValue(): V? {
        return this.value
    }

    fun getExpirationPolicy(): ExpirationPolicy? {
        return this.expirationPolicy
    }

    fun getDuration(): Long {
        return this.duration
    }

    fun getTimeUnit(): TimeUnit? {
        return this.timeUnit
    }

    override fun hashCode(): Int {
        return this.value?.hashCode() ?: 0
    }

    override fun equals(o: Any?): Boolean {
        if (this === o) return true
        if (o == null || this.javaClass !== o.javaClass) return false

        val that: ExpiringValue<*> =
            o as ExpiringValue<*>
        return this.value == that.value && this.expirationPolicy === that.expirationPolicy && this.duration == that.duration && this.timeUnit === that.timeUnit
    }

    override fun toString(): String {
        return "ExpiringValue{" + "value=" + this.value + ", expirationPolicy=" + this.expirationPolicy + ", duration=" + this.duration + ", timeUnit=" + this.timeUnit + '}'
    }

    companion object {
        private val UNSET_DURATION: Long = -1L
    }
}
