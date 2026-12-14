package top.brmc.devlib.enchant

enum class SimpleEnchantmentRarity(weight: Int) {
    COMMON(10),
    UNCOMMON(5),
    RARE(2),
    VERY_RARE(1);

    private val weight: Int

    init {
        this.weight = weight
    }

    /**
     * 获取该稀有度的权重。
     *
     * @return 权重
     */
    fun getWeight(): Int {
        return weight
    }
}
