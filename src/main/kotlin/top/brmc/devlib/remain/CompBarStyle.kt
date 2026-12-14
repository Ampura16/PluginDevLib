package top.brmc.devlib.remain

import top.brmc.devlib.Common

/**
 * Bukkit BarStyle 的包装类。
 */
enum class CompBarStyle(key: String, shortKey: String) {
    /**
     * 使 Boss 栏为实心（不分段）。
     */
    SOLID("SOLID", "SOLID"),

    /**
     * 将 Boss 栏分成 6 段。
     */
    SEGMENTED_6("SEGMENTED_6", "SEG6"),

    /**
     * 将 Boss 栏分成 10 段。
     */
    SEGMENTED_10("SEGMENTED_10", "SEG10"),

    /**
     * 将 Boss 栏分成 12 段。
     */
    SEGMENTED_12("SEGMENTED_12", "SEG12"),

    /**
     * 将 Boss 栏分成 20 段。
     */
    SEGMENTED_20("SEGMENTED_20", "SEG20");

    private val key: String
    private val shortKey: String

    override fun toString(): String {
        return this.key
    }

    init {
        this.key = key
        this.shortKey = shortKey
    }

    fun getKey(): String {
        return this.key
    }

    fun getShortKey(): String {
        return this.shortKey
    }

    companion object {
        /**
         * 尝试根据给定的键加载 CompBarStyle。
         *
         * @param key
         * @return
         */
        @JvmStatic
        fun fromKey(key: String): CompBarStyle {
            for (mode in entries) if (mode.key.equals(key, ignoreCase = true) || mode.shortKey.equals(
                    key
                , ignoreCase = true)
            ) return mode
            throw IllegalArgumentException("No such CompBarStyle: " + key + ". Available: " + Common.join(entries.toTypedArray()))
        }
    }
}
