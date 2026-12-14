package top.brmc.devlib.menu.model

import java.util.ArrayList
import top.brmc.devlib.Common
import top.brmc.devlib.menu.MenuQuantitable

/**
 * 表示在菜单中点击物品时应将
 * ItemStack 的数量改变多少。
 *
 * 用法示例参见 [MenuQuantitable]
 */
enum class MenuQuantity(amountPercent: Double) {
    /**
     * 将掉落概率改变 0.1%
     */
    ONE_TENTH(0.1),

    /**
     * 将掉落概率改变 0.5%
     */
    HALF(0.5),

    /**
     * 将掉落概率改变 1%
     */
    ONE(1.0),

    /**
     * 将掉落概率改变 2%
     */
    TWO(2.0),

    /**
     * 将掉落概率改变 5%
     */
    FIVE(5.0),

    /**
     * 将掉落概率改变 10%
     */
    TEN(10.0),

    /**
     * 将掉落概率改变 20%
     */
    TWENTY(20.0);

    /**
     * 要改变的数量
     */
    private val amountPercent: Double

    /**
     * @return
     */
    @Deprecated(
        """会对数量取整。你需要决定是否支持
	  小数数量：支持则使用 {@link #getAmountDouble()}，否则使用 {@link #getAmountPercent()}
	 
	  """
    )
    fun getAmount(): Int {
        return Math.round(this.getAmountPercent()) as Int
    }

    /**
     * 获取数量，范围 0.00 到 1.00
     *
     * @return
     */
    fun getAmountDouble(): Double {
        return this.amountPercent / 100.0
    }

    /**
     * 获取数量，范围 0.00% 到 100.0%
     *
     * @return
     */
    fun getAmountPercent(): Double {
        return this.amountPercent
    }

    /**
     * 向后轮换枚举
     * @param allowDecimals
     *
     * @return 上一个枚举序号；越界时返回最后一个
     */
    fun previous(allowDecimals: Boolean): MenuQuantity? {
        return Common.getNext(this, this.compileQuantities(allowDecimals), false)
    }

    /**
     * 向前轮换枚举
     * @param allowDecimals
     *
     * @return 下一个枚举序号；越界时返回第一个
     */
    fun next(allowDecimals: Boolean): MenuQuantity? {
        return Common.getNext(this, this.compileQuantities(allowDecimals), true)
    }

    /*
	 * Helper to compile quantities including below 1%
	 */
    private fun compileQuantities(includeDecimals: Boolean): MutableList<MenuQuantity> {
        val available: MutableList<MenuQuantity> = ArrayList()
        for (quantity in entries) if (includeDecimals || quantity.getAmountPercent() >= 1.0) available.add(
            quantity
        )
        return available
    }

    init {
        this.amountPercent = amountPercent
    }
}
