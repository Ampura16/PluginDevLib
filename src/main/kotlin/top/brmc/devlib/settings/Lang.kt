package top.brmc.devlib.settings

import java.util.Arrays
import top.brmc.devlib.Common
import top.brmc.devlib.Messenger
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.SerializeUtil.Mode
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoScriptException
import top.brmc.devlib.model.JavaScriptExecutor
import top.brmc.devlib.model.SimpleComponent

/**
 * 表示新的国际化方式，最大的
 * 优点是节省开发时间。
 *
 * 缺点是加载时不会检查键，因此任何
 * 格式错误或缺失的键都会在之后才失败，且可能不被察觉。
 */
class Lang private constructor(filePath: String) : YamlConfig() {
    /*
	 * Create a new instance and load the given file
	 */
    init {
        this.loadConfiguration(filePath)
    }

    /*
	 * Return a key from our localization, failing if not exists
	 */
    private fun getStringStrict(path: String): String {
        val key: String? = this.getString(path)
        Valid.checkNotNull(key, "Missing localization key '" + path + "' from " + this.getFileName())

        return key!!
    }

    companion object {
        /**
         * 此类的实例
         */
        private var instance: Lang? = null

        /**
         * 在 onPluginPreStart 中调用此方法以使用 Lang 功能，
         * Lang 类将使用给定路径中的文件。
         *
         * 示例："localization/messages_" + SimpleSettings.LOCALE_PREFIX ".yml"
         * @param filePath
         */
        // ------------------------------------------------------------------------------------------------------------
        // Static access - loading
        // ------------------------------------------------------------------------------------------------------------
        /**
         * 在 onPluginPreStart 中调用此方法以使用 Lang 功能，
         * Lang 类将使用以下路径中的文件：
         * "localization/messages_" + SimpleSettings.LOCALE_PREFIX ".yml"
         */
        @JvmOverloads
        @JvmStatic
        fun init(filePath: String = "localization/messages_" + SimpleSettings.LOCALE_PREFIX + ".yml") {
            instance = Lang(filePath)

            loadPrefixes()
        }

        /**
         * 重新加载语言文件
         */
        @Deprecated("仅供内部使用")
        @JvmStatic
        fun reloadLang() {
            val instance: Lang? = instance
            if (instance != null) {
                instance.reload()
                instance.save()
            }
        }

        /**
         * 从语言文件重新加载前缀
         */
        @Deprecated("仅供内部使用")
        @JvmStatic
        fun loadPrefixes() {
            val instance: Lang? = instance
            if (instance != null) {
                if (instance.isSet("Prefix.Announce")) Messenger.setAnnouncePrefix(
                    of("Prefix.Announce")
                )

                if (instance.isSet("Prefix.Error")) Messenger.setErrorPrefix(
                    of(
                        "Prefix.Error"
                    )
                )

                if (instance.isSet("Prefix.Info")) Messenger.setInfoPrefix(
                    of(
                        "Prefix.Info"
                    )
                )

                if (instance.isSet("Prefix.Question")) Messenger.setQuestionPrefix(
                    of("Prefix.Question")
                )

                if (instance.isSet("Prefix.Success")) Messenger.setSuccessPrefix(
                    of("Prefix.Success")
                )

                if (instance.isSet("Prefix.Warn")) Messenger.setWarnPrefix(
                    of(
                        "Prefix.Warn"
                    )
                )

                instance.save()
            }
        }

        // ------------------------------------------------------------------------------------------------------------
        // Getters
        // ------------------------------------------------------------------------------------------------------------
        /**
         * 返回路径上的布尔值
         *
         * @param path
         * @return
         */
        @JvmStatic
        fun getOption(path: String): Boolean {
            checkInit()

            return instance!!.getBoolean(path)!!
        }

        /**
         * 从本地化文件返回组件列表，并替换 {0} {1} 等变量。
         *
         * @param path
         * @param variables
         * @return
         */
        @JvmStatic
        fun ofComponentList(path: String, vararg variables: Any): MutableList<SimpleComponent> {
            return Common.convert(
                ofList(path, *variables),
                object : Common.TypeConverter<String, SimpleComponent> {
                    override fun convert(value: String): SimpleComponent = SimpleComponent.of(value)
                }
            )
        }

        /**
         * 从本地化文件返回列表，并替换 {0} {1} 等变量。
         *
         * @param path
         * @param variables
         * @return
         */
        @JvmStatic
        fun ofList(path: String, vararg variables: Any): MutableList<String> {
            return Arrays.asList(*ofArray(path, *variables))
        }

        /**
         * 从本地化文件返回数组，并替换 {0} {1} 等变量。
         *
         * @param path
         * @param variables
         * @return
         */
        @JvmStatic
        fun ofArray(path: String, vararg variables: Any): Array<String> {
            return of(path, *variables).split("\n").toTypedArray()
        }

        /**
         * 从本地化文件返回组件，并替换 {0} {1} 等变量。
         *
         * @param path
         * @param variables
         * @return
         */
        @JvmStatic
        fun ofComponent(path: String, vararg variables: Any): SimpleComponent {
            return SimpleComponent.of(of(path, *variables))
        }

        /**
         * 根据给定数量自动返回给定键的
         * 单数或复数形式（包含数量）
         *
         * @param amount
         * @param path
         * @return
         */
        @JvmStatic
        fun ofCase(amount: Long, path: String): String {
            return amount.toString() + " " + ofCaseNoAmount(amount, path)
        }

        /**
         * 根据给定数量自动返回给定键的
         * 单数或复数形式（不含数量）
         *
         * @param amount
         * @param path
         * @return
         */
        @JvmStatic
        fun ofCaseNoAmount(amount: Long, path: String): String {
            val key: String = of(path)
            val split: Array<String> = key.split(", ").toTypedArray()

            Valid.checkBoolean(
                split.size == 1 || split.size == 2,
                ("Invalid syntax of key at '" + path + "', this key is a special one and "
                        + "it needs singular and plural form separated with , such as: second, seconds")
            )

            val singular: String = split[0]
            val plural: String = split[if (split.size == 2) 1 else 0]

            return if (amount == 0L || amount > 1) plural else singular
        }

        /**
         * 从本地化文件返回数组，替换 {0} {1} 等变量，
         * 并解析脚本变量。我们将语言键视为有效的 JavaScript
         *
         * @param path
         * @param scriptVariables
         * @param stringVariables
         * @return
         */
        @Deprecated(
            """不稳定，JavaScript 执行器可能失去同步并破坏 scriptVariables
	 
	  """
        )
        @JvmStatic
        fun ofScript(path: String, scriptVariables: SerializedMap, vararg stringVariables: Any): String {
            var script: String = of(path, *stringVariables)
            val result: Any

            // Our best guess is that the user has removed the script completely but forgot to put the entire message in '',
            // so we attempt to do so
            if (!script.contains("?") && !script.contains(":") && !script.contains("+") && !script.startsWith("'") && !script.endsWith(
                    "'"
                )
            ) script = "'" + script + "'"

            try {
                @Suppress("UNCHECKED_CAST")
                val replacements: MutableMap<String, Any>? =
                    scriptVariables.asMap() as MutableMap<String, Any>?
                result = JavaScriptExecutor.run(script, replacements)!!
            } catch (ex: FoScriptException) {
                Common.logFramed(
                    "Failed to compile localization key!",
                    "It must be a valid JavaScript code, if you modified it, check the syntax!",
                    "",
                    "Locale path: '" + path + "'",
                    "Variables: " + scriptVariables,
                    "String variables: " + Common.join(stringVariables),
                    "Script: " + script,
                    "Error: %error%"
                )

                throw ex
            }

            return result.toString()
        }

        /**
         * 从本地化文件返回键值，并替换 {0} {1} 等变量。
         *
         * @param path
         * @param variables
         * @return
         */
        @JvmStatic
        fun of(path: String, vararg variables: Any): String {
            checkInit()

            var key: String = instance!!.getStringStrict(path)

            key = Messenger.replacePrefixes(key)
            key = translate(key, *variables)

            return key
        }

        /*
	 * Replace placeholders in the message
	 */
        private fun translate(key: String, vararg variables: Any): String {
            var key: String = key
            Valid.checkNotNull(key, "Cannot translate a null key with variables " + Common.join(variables))

            if (variables != null) for (i in variables.indices) {
                var variable: Any? = variables[i]

                val serialized: Any? =
                    if (variable != null) SerializeUtil.serialize(Mode.YAML,  /* ĺocale is always .yml */variable) else null
                variable = Common.getOrDefaultStrict(
                    serialized,
                    SimpleLocalization.NONE
                )
                Valid.checkNotNull(
                    variable,
                    "Failed to replace {" + i + "} as " + variable + " (raw = " + variables[i] + ")"
                )

                key = key.replace("{" + i + "}", variable!!.toString())
            }

            return key
        }

        /*
	 * Check if this class has properly been initialized
	 */
        private fun checkInit() {
            // Automatically load when not loaded in onPluginPreStart

            if (instance == null) init()
        }
    }
}
