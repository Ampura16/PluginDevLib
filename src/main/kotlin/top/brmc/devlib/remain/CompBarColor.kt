package top.brmc.devlib.remain

import top.brmc.devlib.Common

/**
 * Bukkit BarColor 的包装类
 */
enum class CompBarColor(key: String) {
    PINK("PINK"), BLUE("BLUE"), RED("RED"), GREEN("GREEN"), YELLOW("YELLOW"), PURPLE("PURPLE"), WHITE("WHITE");

    private val key: String

    override fun toString(): String {
        return this.key
    }

    init {
        this.key = key
    }

    fun getKey(): String {
        return this.key
    }

    companion object {
        /**
         * 尝试根据给定的键加载 CompBarColor
         *
         * @param key
         * @return
         */
        @JvmStatic
        fun fromKey(key: String): CompBarColor {
            for (mode in entries) if (mode.key.equals(key, ignoreCase = true)) return mode
            throw IllegalArgumentException("No such CompBarColor: " + key + ". Available: " + Common.join(entries.toTypedArray()))
        }
    }
}
