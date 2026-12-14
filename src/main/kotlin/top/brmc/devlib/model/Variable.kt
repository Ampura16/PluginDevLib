package top.brmc.devlib.model

import java.util.function.Function
import org.bukkit.command.CommandSender
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.constants.FoConstants
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.exception.FoScriptException
import top.brmc.devlib.settings.ConfigItems
import top.brmc.devlib.settings.YamlConfig

class Variable private constructor(file: String) : YamlConfig() {
    /**
     * 此变量的种类
     */
    private var type: Type? = null

    /**
     * 要查找的变量键
     */
    private var key: String? = null

    /**
     * 用于替换该键的变量值
     * JavaScript 引擎
     */
    private var value: String? = null

    /**
     * 必须返回 TRUE 才会显示此变量的 JavaScript 条件
     */
    private var senderCondition: String? = null

    /**
     * 必须返回 TRUE 才会向接收者显示此变量的 JavaScript 条件
     */
    private var receiverCondition: String? = null

    /**
     * 发送者显示此部分所需的权限
     */
    private var senderPermission: String? = null

    /**
     * 接收者看到此部分所需的权限
     */
    private var receiverPermission: String? = null

    /**
     * 悬停文本，未设置则为 null
     */
    private var hoverText: MutableList<String>? = null

    /**
     * 指向特定 [ItemStack] 的 JavaScript
     */
    private var hoverItem: String? = null

    /**
     * 点击时应打开的 URL？没有则为 null
     */
    private var openUrl: String? = null

    /**
     * 点击时应建议的命令？没有则为 null
     */
    private var suggestCommand: String? = null

    /**
     * 点击时应执行的命令？没有则为 null
     */
    private var runCommand: String? = null

    /*
	 * Create and load a new variable (automatically called)
	 */
    init {
        val prototypePath: String? = PROTOTYPE_PATH.apply(file)
        this.setHeader(*FoConstants.Header.VARIABLE_FILE)
        this.loadConfiguration(prototypePath, "variables/" + file + ".yml")
    }

    // ----------------------------------------------------------------------------------
    // Loading
    // ----------------------------------------------------------------------------------
    /**
     * @see top.brmc.devlib.settings.YamlConfig.onLoad
     */
    protected override fun onLoad() {
        this.type = this.get("Type", Type::class.java)
        this.key = this.getString("Key")
        this.value = this.getString("Value")
        this.senderCondition = this.getString("Sender_Condition")
        this.receiverCondition = this.getString("Receiver_Condition")
        this.senderPermission = this.getString("Sender_Permission")
        this.receiverPermission = this.getString("Receiver_Permission")
        // Correct common mistakes
        if (this.type == null) {
            this.type = Type.FORMAT
            this.save()
        }
        // Check for known mistakes
        val loadedKey: String? = this.key
        if (loadedKey == null || loadedKey.isEmpty()) throw NullPointerException("(DO NOT REPORT, PLEASE FIX YOURSELF) Please set \'Key\' as variable name in " + this.getFileName())
        if (this.value == null) throw NullPointerException("(DO NOT REPORT, PLEASE FIX YOURSELF) Please set \'Value\' key as what the variable shows in " + this.getFileName() + " (this can be a JavaScript code)")
        var keyValue: String = loadedKey
        if (keyValue.startsWith("{") || keyValue.startsWith("[")) {
            keyValue = keyValue.substring(1)
            this.key = keyValue
            this.save()
        }
        if (keyValue.endsWith("}") || keyValue.endsWith("]")) {
            keyValue = keyValue.substring(0, keyValue.length - 1)
            this.key = keyValue
            this.save()
        }
        if (this.type == Type.MESSAGE) {
            this.hoverText = this.getStringList("Hover")
            this.hoverItem = this.getString("Hover_Item")
            this.openUrl = this.getString("Open_Url")
            this.suggestCommand = this.getString("Suggest_Command")
            this.runCommand = this.getString("Run_Command")
        }
        // Test for key validity
        require(
            Common.regExMatch(
                "^\\w+$",
                keyValue
            )
        ) { "(DO NOT REPORT, PLEASE FIX YOURSELF) The \'Key\' variable in " + this.getFileName() + " must only contains letters, numbers or underscores. Do not write [] or {} there!" }
    }

    public override fun onSave() {
        this.set("Type", this.type)
        this.set("Key", this.key)
        this.set("Value", this.value)
        this.set("Sender_Condition", this.senderCondition)
        this.set("Receiver_Condition", this.receiverCondition)
        this.set("Hover", this.hoverText)
        this.set("Hover_Item", this.hoverItem)
        this.set("Open_Url", this.openUrl)
        this.set("Suggest_Command", this.suggestCommand)
        this.set("Run_Command", this.runCommand)
        this.set("Sender_Permission", this.senderPermission)
        this.set("Receiver_Permission", this.receiverPermission)
    }

    // ----------------------------------------------------------------------------------
    // Getters
    // ----------------------------------------------------------------------------------
    /**
     * 为给定玩家和替换项运行脚本，
     * 并返回输出
     *
     * @param sender
     * @param replacements
     * @return
     */
    fun getValue(sender: CommandSender?, replacements: MutableMap<String, Any>?): String {
        // Replace variables in script
        val script: String
        try {
            script = Variables.replace(this.value ?: "", sender, replacements, true, false)
        } catch (t: Throwable) {
            val errorHeadline: String = "Error replacing placeholders in variable!"
            Common.logFramed(
                errorHeadline,
                "",
                "Variable: " + this.value,
                "Sender: " + sender,
                "Replacements: " + replacements,
                "Error: " + t.message,
                "",
                "Please report this issue!"
            )
            if (FoException.isErrorSavedAutomatically()) Debugger.saveError(t, errorHeadline)
            return ""
        }
        var result: Any? = null
        try {
            result = JavaScriptExecutor.run(script, sender)
        } catch (ex: FoScriptException) {
            Common.logFramed(
                "Error executing JavaScript in a variable!",
                "Variable: " + this.getFileName(),
                "Line: " + ex.getErrorLine(),
                "Sender: " + sender,
                "Replacements: " + replacements,
                "Error: " + ex.message,
                "",
                "This is likely NOT our plugin bug, check Value key in " + this.getFileName(),
                "that it returns a valid JavaScript code before reporting!"
            )
            throw ex
        }
        return if (result != null) result.toString() else ""
    }

    /**
     * 构建此变量，不附加其他组件
     *
     * @param sender
     * @param replacements
     * @return
     */
    fun buildPlain(sender: CommandSender?, replacements: MutableMap<String, Any>?): String {
        val senderPermission = this.senderPermission
        if (senderPermission != null && !senderPermission.isEmpty() && (sender == null || !PlayerUtil.hasPerm(
                sender,
                senderPermission
            ))
        ) return ""
        val senderCondition = this.senderCondition
        if (senderCondition != null && !senderCondition.isEmpty()) {
            try {
                val result: Any? = JavaScriptExecutor.run(
                    Variables.replace(senderCondition, sender, replacements, true, false),
                    sender
                )
                if (result != null) {
                    Valid.checkBoolean(
                        result is Boolean,
                        "Variable \'" + this.getFileName() + "\' option Condition must return boolean not " + (if (result == null) "null" else result.javaClass)
                    )
                    if (!(result as Boolean)) return ""
                }
            } catch (ex: FoScriptException) {
                Common.logFramed(
                    "Error executing Sender_Condition in a variable!",
                    "Variable: " + this.getFileName(),
                    "Sender condition: " + this.senderCondition,
                    "Sender: " + sender,
                    "Replacements: " + replacements,
                    "Error: " + ex.message,
                    "",
                    "This is likely NOT a plugin bug,",
                    "check your JavaScript code in",
                    this.getFileName() + " in the \'Sender_Condition\' key",
                    "before reporting it to us."
                )
                throw ex
            }
        }
        val value: String = this.getValue(sender, replacements)
        return if (value == null || value.isEmpty() || "null".equals(value)) "" else value
    }

    /**
     * 创建变量并追加到现有组件中，如同由玩家发起
     *
     * @param sender
     * @param existingComponent
     * @param replacements
     * @return
     */
    fun build(
        sender: CommandSender?,
        existingComponent: SimpleComponent,
        replacements: MutableMap<String, Any>?
    ): SimpleComponent {
        val senderPermission = this.senderPermission
        if (senderPermission != null && !senderPermission.isEmpty() && (sender == null || !PlayerUtil.hasPerm(
                sender,
                senderPermission
            ))
        ) return SimpleComponent.of("")
        val senderCondition = this.senderCondition
        if (senderCondition != null && !senderCondition.isEmpty()) {
            try {
                val result: Any? = JavaScriptExecutor.run(
                    Variables.replace(senderCondition, sender, replacements, true, false),
                    sender
                )
                if (result != null) {
                    Valid.checkBoolean(
                        result is Boolean,
                        "Variable \'" + this.getFileName() + "\' option Condition must return boolean not " + (if (result == null) "null" else result.javaClass)
                    )
                    if (!(result as Boolean)) return SimpleComponent.of("")
                }
            } catch (ex: FoScriptException) {
                Common.logFramed(
                    "Error executing Sender_Condition in a variable!",
                    "Variable: " + this.getFileName(),
                    "Sender condition: " + this.senderCondition,
                    "Sender: " + sender,
                    "Replacements: " + replacements,
                    "Error: " + ex.message,
                    "",
                    "This is likely NOT a plugin bug,",
                    "check your JavaScript code in",
                    this.getFileName() + " in the \'Sender_Condition\' key",
                    "before reporting it to us."
                )
                throw ex
            }
        }
        val value: String = this.getValue(sender, replacements)
        if (value == null || value.isEmpty() || "null".equals(value)) return SimpleComponent.of("")
        val component: SimpleComponent = existingComponent.append(value).viewPermission(this.receiverPermission)
            .viewCondition(this.receiverCondition)
        val hoverText = this.hoverText
        if (hoverText != null && !hoverText.isEmpty()) {
            // Trick: Join the lines to only parse variables at once -- performance++ -- then split again
            val deliminer: String = "%FLVJ%"
            component.onHover(
                Variables.replace(
                    hoverText.joinToString(deliminer),
                    sender,
                    replacements,
                    true,
                    false
                ).split(deliminer).toMutableList()
            )
        }
        val hoverItem = this.hoverItem
        if (hoverItem != null && !hoverItem.isEmpty()) {
            try {
                val result: Any? =
                    JavaScriptExecutor.run(Variables.replace(hoverItem, sender, replacements, true, false), sender)
                Valid.checkBoolean(
                    result is ItemStack,
                    "Variable \'" + this.getFileName() + "\' option Hover_Item must return ItemStack not " + (if (result == null) "null" else result.javaClass)
                )
                component.onHover(result as ItemStack)
            } catch (ex: FoScriptException) {
                Common.logFramed(
                    "Error executing Hover_Item in a variable!",
                    "Variable: " + this.getFileName(),
                    "Hover Item: " + this.hoverItem,
                    "Sender: " + sender,
                    "Replacements: " + replacements,
                    "Error: " + ex.message,
                    "",
                    "This is likely NOT a plugin bug,",
                    "check your JavaScript code in",
                    this.getFileName() + " in the \'Hover_Item\' key",
                    "before reporting it to us."
                )
                throw ex
            }
        }
        val openUrl = this.openUrl
        if (openUrl != null && !openUrl.isEmpty()) component.onClickOpenUrl(
            Variables.replace(
                openUrl,
                sender,
                replacements,
                true,
                false
            )
        )
        val suggestCommand = this.suggestCommand
        if (suggestCommand != null && !suggestCommand.isEmpty()) component.onClickSuggestCmd(
            Variables.replace(
                suggestCommand,
                sender,
                replacements,
                true,
                false
            )
        )
        val runCommand = this.runCommand
        if (runCommand != null && !runCommand.isEmpty()) component.onClickRunCmd(
            Variables.replace(
                runCommand,
                sender,
                replacements,
                true,
                false
            )
        )
        return component
    }

    /**
     * @see top.brmc.devlib.settings.YamlConfig.equals
     */
    override fun equals(other: Any?): Boolean {
        return other is Variable && this.key == other.getKey()
    }

    // ------–------–------–------–------–------–------–------–------–------–------–------–
    // Classes
    // ------–------–------–------–------–------–------–------–------–------–------–------–
    /**
     * 表示变量类型
     */
    enum class Type(key: String) {
        /**
         * 此变量用于聊天格式和“服务器发给玩家”的消息，
         * 玩家无法使用。示例：[{channel}] {player}: {message}
         */
        FORMAT("format"),

        /**
         * 此变量可由玩家在聊天中使用，例如 "I have an [item]"
         */
        MESSAGE("message");

        /**
         * 可保存的未混淆键
         */
        private val key: String

        /**
         * 返回 [getKey]
         */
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
             * 尝试根据给定配置键加载类型
             *
             * @param key
             * @return
             */
            @JvmStatic
            fun fromKey(key: String): Type {
                for (mode in entries) if (mode.key.equals(key, ignoreCase = true)) return mode
                throw IllegalArgumentException("No such item type: " + key + ". Available: " + Common.join(entries.toTypedArray()))
            }
        }
    }

    /**
     * 此变量的种类
     */
    fun getType(): Type? {
        return this.type
    }

    /**
     * 要查找的变量键
     */
    fun getKey(): String? {
        return this.key
    }

    /**
     * 必须返回 TRUE 才会显示此变量的 JavaScript 条件
     */
    fun getSenderCondition(): String? {
        return this.senderCondition
    }

    /**
     * 必须返回 TRUE 才会向接收者显示此变量的 JavaScript 条件
     */
    fun getReceiverCondition(): String? {
        return this.receiverCondition
    }

    /**
     * 发送者显示此部分所需的权限
     */
    fun getSenderPermission(): String? {
        return this.senderPermission
    }

    /**
     * 接收者看到此部分所需的权限
     */
    fun getReceiverPermission(): String? {
        return this.receiverPermission
    }

    /**
     * 悬停文本，未设置则为 null
     */
    fun getHoverText(): MutableList<String>? {
        return this.hoverText
    }

    /**
     * 指向特定 [ItemStack] 的 JavaScript
     */
    fun getHoverItem(): String? {
        return this.hoverItem
    }

    /**
     * 点击时应打开的 URL？没有则为 null
     */
    fun getOpenUrl(): String? {
        return this.openUrl
    }

    /**
     * 点击时应建议的命令？没有则为 null
     */
    fun getSuggestCommand(): String? {
        return this.suggestCommand
    }

    /**
     * 点击时应执行的命令？没有则为 null
     */
    fun getRunCommand(): String? {
        return this.runCommand
    }

    companion object {
        /**
         * 返回给定变量字段名对应的原型文件路径
         */
        @JvmField
        var PROTOTYPE_PATH: Function<String, String?> = Function { t -> NO_DEFAULT }

        /**
         * 所有已加载变量的列表
         */
        private val loadedVariables: ConfigItems<Variable> =
            ConfigItems.fromFolder("variables", Variable::class.java)
        // ------–------–------–------–------–------–------–------–------–------–------–------–
        // Static
        // ------–------–------–------–------–------–------–------–------–------–------–------–
        /**
         * 创建新变量并加载
         *
         * @param name
         */
        @JvmStatic
        fun createVariable(name: String) {
            loadedVariables.loadOrCreateItem(name)
        }

        /**
         * 从 variables/ 文件夹加载所有变量
         */
        @JvmStatic
        fun loadVariables() {
            loadedVariables.loadItems()
        }

        /**
         * 移除给定变量（若存在）
         *
         * @param variable
         */
        @JvmStatic
        fun removeVariable(variable: Variable) {
            loadedVariables.removeItem(variable)
        }

        /**
         * 若给定键的变量已加载则返回 true
         *
         * @param name
         * @return
         */
        @JvmStatic
        fun isVariableLoaded(name: String): Boolean {
            return loadedVariables.isItemLoaded(name)
        }

        /**
         * 返回变量，未加载则返回 null
         *
         * @param name
         * @return
         */
        @JvmStatic
        fun findVariable(name: String): Variable? {
            if (name == null) {
                throw NullPointerException("name is marked non-null but is null")
            }
            for (item in getVariables()) if (item.getKey()
                    ?.equals(name, ignoreCase = true) == true
            ) return item
            return null
        }

        /**
         * 返回所有变量的列表
         *
         * @return
         */
        @JvmStatic
        fun getVariables(): MutableCollection<Variable> {
            return loadedVariables.getItems()
        }

        /**
         * 返回所有变量名称的列表
         *
         * @return
         */
        @JvmStatic
        fun getVariableNames(): MutableSet<String> {
            return loadedVariables.getItemNames()
        }
    }
}
