package top.brmc.devlib.exception

import top.brmc.devlib.debug.Debugger

/**
 * 表示我们的核心异常。所有此类异常
 * 都会自动记录到 error.log 文件中
 */
open class FoException : RuntimeException {
    /**
     * 创建一个新异常并记录它
     *
     * @param t
     */
    constructor(t: Throwable) : super(t) {
        if (errorSavedAutomatically) Debugger.saveError(t)
    }

    /**
     * 创建一个新异常并记录它
     * @param t
     * @param ignoredParam
     */
    @Deprecated(
        """这是为兼容 PluginDevLib v7 而保留的过渡方法。
	 
	  """
    )
    constructor(t: Throwable, ignoredParam: Boolean) : super(t) {
        if (errorSavedAutomatically) Debugger.saveError(t)
    }

    /**
     * 创建一个新异常并记录它
     *
     * @param message
     */
    constructor(message: String) : super(message) {
        if (errorSavedAutomatically) Debugger.saveError(this, message)
    }

    /**
     * 创建一个新异常并记录它
     *
     * @param message
     * @param ignoredParam
     */
    @Deprecated(
        """这是为兼容 PluginDevLib v7 而保留的过渡方法。
	  """
    )
    constructor(message: String, ignoredParam: Boolean) : super(message) {
        if (errorSavedAutomatically) Debugger.saveError(this, message)
    }

    /**
     * 创建一个新异常并记录它
     *
     * @param message
     * @param t
     */
    constructor(message: String, t: Throwable) : this(t, message)

    /**
     * 创建一个新异常并记录它
     *
     * @param message
     * @param t
     */
    constructor(t: Throwable, message: String) : super(message, t) {
        if (errorSavedAutomatically) Debugger.saveError(t, message)
    }

    /**
     * 创建一个新异常并记录它
     */
    constructor() {
        if (errorSavedAutomatically) Debugger.saveError(this)
    }

    override val message: String
        get() = "Report: " + super.message

    companion object {
        private const val serialVersionUID: Long = 1L

        /**
         * 抛出异常时是否自动将其保存到 error.log 文件？
         */
        private var errorSavedAutomatically: Boolean = true

        /**
         * 抛出异常时是否自动将其保存到 error.log 文件？
         */
        @JvmStatic
        fun isErrorSavedAutomatically(): Boolean {
            return errorSavedAutomatically
        }

        /**
         * 抛出异常时是否自动将其保存到 error.log 文件？
         */
        @JvmStatic
        fun setErrorSavedAutomatically(errorSavedAutomatically: Boolean) {
            FoException.errorSavedAutomatically = errorSavedAutomatically
        }
    }
}
