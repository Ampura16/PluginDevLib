package top.brmc.devlib.model

/**
 * 用于存放三个值的简单容器
 *
 * @param A
 * @param B
 * @param C
 */
class Triple<A, B, C>(
    /**
     * 存放的第一个值
     */
    private val first: A,
    /**
     * 存放的第二个值
     */
    private val second: B,
    /**
     * 存放的第三个值
     */
    private val third: C
) {
    /**
     * 存放的第一个值
     */
    fun getFirst(): A {
        return this.first
    }

    /**
     * 存放的第二个值
     */
    fun getSecond(): B {
        return this.second
    }

    /**
     * 存放的第三个值
     */
    fun getThird(): C {
        return this.third
    }

    public override fun equals(other: Any?): Boolean {
        if (other === this) return true
        if (other !is top.brmc.devlib.model.Triple<*, *, *>) return false
        val o: top.brmc.devlib.model.Triple<*, *, *> = other as top.brmc.devlib.model.Triple<*, *, *>
        val `this$first`: Any? = this.getFirst()
        val `other$first`: Any? = o.getFirst()
        if (if (`this$first` == null) `other$first` != null else !`this$first`.equals(`other$first`)) return false
        val `this$second`: Any? = this.getSecond()
        val `other$second`: Any? = o.getSecond()
        if (if (`this$second` == null) `other$second` != null else !`this$second`.equals(`other$second`)) return false
        val `this$third`: Any? = this.getThird()
        val `other$third`: Any? = o.getThird()
        if (if (`this$third` == null) `other$third` != null else !`this$third`.equals(`other$third`)) return false
        return true
    }

    public override fun hashCode(): Int {
        val PRIME: Int = 59
        var result: Int = 1
        val `$first`: Any? = this.getFirst()
        result = result * PRIME + (if (`$first` == null) 43 else `$first`.hashCode())
        val `$second`: Any? = this.getSecond()
        result = result * PRIME + (if (`$second` == null) 43 else `$second`.hashCode())
        val `$third`: Any? = this.getThird()
        result = result * PRIME + (if (`$third` == null) 43 else `$third`.hashCode())
        return result
    }

    public override fun toString(): String {
        return "Triple(first=" + this.getFirst() + ", second=" + this.getSecond() + ", third=" + this.getThird() + ")"
    }
}
