package top.brmc.devlib.remain

import top.brmc.devlib.Common

/**
 * 表示 Toast 通知中出现的不同首屏样式，
 * 可在 [Remain.sendToast] 中使用
 */
enum class CompToastStyle(key: String) {
    TASK("task"), GOAL("goal"), CHALLENGE("challenge");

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
         * 尝试根据给定的键加载 CompToastStyle
         *
         * @param key
         * @return
         */
        @JvmStatic
        fun fromKey(key: String): CompToastStyle {
            for (style in entries) if (style.key.equals(key, ignoreCase = true)) return style
            throw IllegalArgumentException("No such CompToastStyle \'" + key + "\'. Available: " + Common.join(entries.toTypedArray()))
        }
    }
}
