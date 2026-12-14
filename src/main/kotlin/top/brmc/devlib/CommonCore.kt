package top.brmc.devlib

import com.google.gson.Gson

@Deprecated("为兼容 PluginDevLib v7 的过渡类。请改用 Valid 类。")
class CommonCore : Common() {
    companion object {
        @JvmStatic
        val GSON: Gson get() = Common.GSON

        @JvmStatic
        fun warning(message: String) = Common.warning(message)

        @JvmStatic
        fun throwError(t: Throwable, vararg messages: String) = Common.throwError(t, *messages)

        @JvmStatic
        fun <T> getOrDefault(array: Array<T>, index: Int, def: T): T =
            Common.getOrDefault(array, index, def)

        @JvmStatic
        fun <T> getOrDefault(value: T, def: T): T = Common.getOrDefault(value, def)
    }
}
