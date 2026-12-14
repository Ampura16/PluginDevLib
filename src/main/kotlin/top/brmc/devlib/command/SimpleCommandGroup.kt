package top.brmc.devlib.command

import java.lang.reflect.Modifier
import java.util.ArrayList
import java.util.Arrays
import java.util.Calendar
import java.util.Collections
import java.util.Comparator
import org.bukkit.ChatColor
import org.bukkit.command.CommandSender
import top.brmc.devlib.Common
import top.brmc.devlib.MathUtil
import top.brmc.devlib.Messenger
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.RandomUtil
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.ChatPaginator
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.model.SimpleComponent
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleLocalization
import top.brmc.devlib.settings.SimpleSettings

/**
 * 命令组包含与主命令关联的一组不同子命令，
 * 例如：/arena join、/arena leave 等。
 */
abstract class SimpleCommandGroup {
    /**
     * 归属于此命令树的子命令列表，例如
     * /boss 命令拥有子命令 /boss region、/boss menu 等。
     */
    private val subcommands: StrictList<SimpleSubCommand> = StrictList()

    /**
     * 已注册的主命令（如果有）
     */
    private var mainCommand: SimpleCommand? = null

    /**
     * 执行本组子命令的标签，例如：ChatControl 是 /chatcontrol
     */
    private var label: String

    /**
     * 还有哪些命令会触发此命令组？例如：ChatControl 是 /chc 和 /chatc
     */
    private var aliases: MutableList<String>

    /**
     * 当前即将看到该命令组的临时发送者，主要用于
     * 拼装信息消息，如 [getNoParamsHeader]
     */
    
    @JvmField
    protected var sender: CommandSender? = null

    /**
     * 用给定标签和打包在列表中的别名创建新的简单命令组
     */
    /**
     * 使用 [SimpleSettings.MAIN_COMMAND_ALIASES] 创建新的简单命令组
     */
    protected constructor() : this(findMainCommandAliases())

    /**
     * 用给定标签和打包在列表中的别名创建新的简单命令组
     */
    protected constructor(labelAndAliases: StrictList<String>) : this(
        labelAndAliases.get(0),
        (if (labelAndAliases.size() > 1) labelAndAliases.range(1) else StrictList<String>()).getSource()
    )

    /**
     * 用给定标签和别名创建新的简单命令组
     */
    protected constructor(label: String, aliases: MutableList<String>) {
        this.label = label
        this.aliases = aliases
    }

    /**
     * 用给定标签和别名创建新的简单命令组，别名
     * 用 | 或 / 自动分隔
     *
     * 示例：channel|ch 会创建 /channel 命令组，也可用 /ch 调用
     */
    protected constructor(labelAndAliases: String) {
        val split: MutableList<String> = labelAndAliases.split("(\\||\\/)").toMutableList()
        this.label = split[0]
        this.aliases = if (split.size > 0) split.subList(1, split.size).toMutableList() else ArrayList()
    }

    // ----------------------------------------------------------------------
    // Main functions
    // ----------------------------------------------------------------------
    /**
     * 向 Bukkit 注册此命令组并开始使用
     */
    fun register() {
        Valid.checkBoolean(!this.isRegistered(), "Command group already registered as: " + this.mainCommand)
        val main: SimpleCommand = MainCommand(this.label)
        this.mainCommand = main
        if (this.aliases != null) main.setAliases(this.aliases)
        main.register()
        this.registerSubcommands()
        // Sort A-Z
        Collections.sort(this.subcommands.getSource(), Comparator.comparing(SimpleSubCommand::getSublabel))
        // Check for collision
        this.checkSubCommandAliasesCollision()
    }

    /*
	 * Enforce non-overlapping aliases for subcommands
	 */
    private fun checkSubCommandAliasesCollision() {
        val aliases: MutableList<String> = ArrayList()
        for (subCommand in this.subcommands) for (alias in subCommand.getSublabels()) {
            Valid.checkBoolean(
                !aliases.contains(alias),
                "Subcommand \'/" + this.getLabel() + " " + subCommand.getSublabel() + "\' has alias \'" + alias + "\' that is already in use by another subcommand!"
            )
            aliases.add(alias)
        }
    }

    /**
     * 从 Bukkit 移除此命令组。游戏中即时生效。
     */
    fun unregister() {
        Valid.checkBoolean(this.isRegistered(), "Main command not registered!")
        val main: SimpleCommand? = this.mainCommand
        if (main == null) throw FoException("Main command not registered!")
        main.unregister()
        this.mainCommand = null
    }

    /**
     * 命令组是否已注册？
     *
     * @return
     */
    fun isRegistered(): Boolean {
        return this.mainCommand != null
    }

    /**
     * 用于注册子命令的扩展方法，在其中为你的命令组调用
     * [registerSubcommand] 和 [registerHelpLine]
     * 。
     */
    protected abstract fun registerSubcommands()

    /**
     * 为本组注册新的子命令
     *
     * @param command
     */
    protected fun registerSubcommand(command: SimpleSubCommand) {
        if (this.mainCommand == null) throw FoException("Cannot add subcommands when main command is missing! Call register()")
        // Fixes reloading issue where all subcommands are cleared
        if (this.subcommands.contains(command)) this.subcommands.remove(command)
        this.subcommands.add(command)
    }

    /**
     * 自动将给定父类的全部子类注册到此命令组。
     * 我们会自动忽略抽象类。请务必将子类声明为 FINAL。
     *
     * @param parentClass
     */
    protected fun registerSubcommand(parentClass: Class<out SimpleSubCommand>) {
        for (clazz in ReflectionUtil.getClasses(SimplePlugin.getInstance(), parentClass)) {
            if (Modifier.isAbstract(clazz.getModifiers())) continue
            Valid.checkBoolean(
                Modifier.isFinal(clazz.getModifiers()),
                "Make child of " + parentClass.getSimpleName() + " class " + clazz.getSimpleName() + " final to auto register it!"
            )
            this.registerSubcommand(ReflectionUtil.instantiate(clazz))
        }
    }

    /**
     * 为本组注册简单的帮助消息，用于 /{label} help|?，
     * 因为我们会自动为全部子命令添加帮助
     *
     * @param menuHelp
     */
    protected fun registerHelpLine(vararg menuHelp: String) {
        if (this.mainCommand == null) throw FoException("Cannot add subcommands when main command is missing! Call register()")
        this.subcommands.add(FillerSubCommand(this, *menuHelp))
    }

    // ----------------------------------------------------------------------
    // Setters
    // ----------------------------------------------------------------------
    /**
     * 更新命令标签，仅在命令未注册时有效
     *
     * @param label 要设置的标签
     */
    open fun setLabel(label: String) {
        Valid.checkBoolean(
            !this.isRegistered(),
            "Cannot use setLabel(" + label + ") for already registered command /" + this.getLabel()
        )
        this.label = label
    }

    /**
     * 更新命令别名，仅在命令未注册时有效
     *
     * @param aliases 要设置的别名
     */
    open fun setAliases(aliases: MutableList<String>) {
        Valid.checkBoolean(
            !this.isRegistered(),
            "Cannot use setAliases(" + aliases + ") for already registered command /" + this.getLabel()
        )
        this.aliases = aliases
    }

    // ----------------------------------------------------------------------
    // Functions
    // ----------------------------------------------------------------------
    /**
     * 返回未给参数时显示的消息，
     * 默认显示致谢
     *
     * 若在 plugin.yml 中指定了 "author"，我们会显示作者信息
     * 若重写了 [SimplePlugin.getFoundedYear]，我们会显示版权信息
     *
     * @param sender 请求显示此消息的命令发送者
     * 可为 null
     * @return
     */
    protected open fun getNoParamsHeader(): MutableList<SimpleComponent> {
        val foundedYear: Int = SimplePlugin.getInstance().getFoundedYear()
        val yearNow: Int = Calendar.getInstance().get(Calendar.YEAR)
        val messages: MutableList<String> = ArrayList()
        messages.add("&8" + Common.chatLineSmooth())
        messages.add(
            this.getHeaderPrefix()
                .toString() + "  " + SimplePlugin.getNamed() + this.getTrademark() + " &7" + SimplePlugin.getVersion()
        )
        messages.add(" ")
        run {
            val authors: String = SimplePlugin.getInstance().getDescription().getAuthors().joinToString(", ")
            if (!authors.isEmpty()) messages.add("   &7" + SimpleLocalization.Commands.LABEL_AUTHORS + " &f" + authors + (if (foundedYear != -1) " &7© " + foundedYear + (if (yearNow != foundedYear) " - " + yearNow else "") else ""))
        }
        run {
            val credits: String = this.getCredits()
            if (credits != null && !credits.isEmpty()) messages.add("   " + credits)
        }
        messages.add("&8" + Common.chatLineSmooth())
        return Common.convert(messages, object : Common.TypeConverter<String, SimpleComponent> {
            override fun convert(value: String): SimpleComponent {
                return SimpleComponent.of(value)
            }
        })
    }

    /**
     * 是否发送命令帮助而非无参数头？
     *
     * @return
     */
    protected open fun sendHelpIfNoArgs(): Boolean {
        return false
    }

    private fun getTrademark(): String {
        return if (SimplePlugin.getInstance().getDescription().getAuthors().contains("kangarko")) this.getHeaderPrefix()
            .toString() + "&8™" else ""
    }

    /**
     * 获取 [getNoParamsHeader] 的一部分，通常显示
     * 你的网站，用户可在那里找到关于此命令
     * 或插件整体的更多信息
     *
     * @return
     */
    protected open fun getCredits(): String {
        return "&7访问 &fhttps://mcziya.com/blockland &7了解更多信息."
    }

    /**
     * 返回哪些子命令应触发自动帮助菜单，
     * 该菜单显示发送者有权限的全部子命令。
     *
     * 另见 [getHelpHeader]
     *
     * 默认：help 和 ?
     *
     * @return
     */
    protected open fun getHelpLabel(): MutableList<String> {
        return Arrays.asList("help", "?")
    }

    /**
     * 返回 /{label} help|? 中使用的头消息，通常
     * 用于列出此命令组的全部可用子命令
     *
     * @return
     */
    protected open fun getHelpHeader(): Array<String> {
        return arrayOf<String>(
            "&8",
            "&8" + Common.chatLineSmooth(),
            this.getHeaderPrefix()
                .toString() + "  " + SimplePlugin.getNamed() + this.getTrademark() + " &7" + SimplePlugin.getVersion(),
            " ",
            "&2  [] &f= " + SimpleLocalization.Commands.LABEL_OPTIONAL_ARGS,
            this.getTheme().toString() + "  <> &f= " + SimpleLocalization.Commands.LABEL_REQUIRED_ARGS,
            " "
        )
    }

    /**
     * 用 "help" 或 "?" 子命令列出全部命令时返回子命令描述
     * @return
     */
    protected open fun getSubcommandDescription(): String {
        return SimpleLocalization.Commands.LABEL_SUBCOMMAND_DESCRIPTION
    }

    /**
     * 返回 [getHelpHeader] 中的默认颜色，
     * 默认为 GOLD + BOLD
     *
     * @return
     */
    protected open fun getHeaderPrefix(): String {
        return this.getTheme().toString() + "" + ChatColor.BOLD
    }

    /**
     * 返回自动生成的命令帮助中某些位置使用的颜色
     *
     * @return
     */
    protected open fun getTheme(): ChatColor {
        return ChatColor.GOLD
    }

    /**
     * 默认每页显示多少条命令？
     *
     * 默认为 12
     */
    protected open fun getCommandsPerPage(): Int {
        return 12
    }

    // ----------------------------------------------------------------------
    // Execution
    // ----------------------------------------------------------------------
    /**
     * 处理此命令组的主命令
     */
    inner class MainCommand internal constructor(label: String) : SimpleCommand(label) {
        /**
         * 用给定标签创建新的主命令
         *
         * @param label
         */
        init {
            // Let everyone view credits of this command when they run it without any sublabels
            this.setPermission(null)
            // We handle help ourselves
            this.setAutoHandleHelp(false)
        }

        /**
         * 处理此命令组：无参数时打印特殊消息，执行子命令，
         * 处理 help 或 ? 参数等。
         */
        protected override fun onCommand() {
            // Pass through sender to the command group itself
            this@SimpleCommandGroup.sender = this.sender
            // Print a special message on no arguments
            if (this.args.size === 0) {
                if (this@SimpleCommandGroup.sendHelpIfNoArgs()) this.tellSubcommandsHelp()
                else this.tell(this@SimpleCommandGroup.getNoParamsHeader())
                return
            }
            val argument: String = this.args[0]
            val command: SimpleSubCommand? = this.findSubcommand(argument)
            // Handle subcommands
            if (command != null) {
                val oldSublabel: String = command.getSublabel()
                try {
                    // Simulate our main label
                    command.setSublabel(argument)
                    // Run the command
                    command.execute(
                        this.getSender(),
                        this.getCurrentLabel(),
                        if (this.args.size === 1) arrayOf<String>() else Arrays.copyOfRange(
                            this.args,
                            1,
                            this.args.size
                        )
                    )
                } finally {
                    // Restore old sublabel after the command has been run
                    command.setSublabel(oldSublabel)
                }
            } else  // Handle help argument
                if (!this@SimpleCommandGroup.getHelpLabel().isEmpty() && Valid.isInList(
                        argument,
                        this@SimpleCommandGroup.getHelpLabel()
                    )
                ) this.tellSubcommandsHelp()
                else this.returnInvalidArgs()
        }

        /**
         * 自动告知全部子命令的全部帮助
         */
        protected open fun tellSubcommandsHelp() {
            // Building help can be heavy so do it off of the main thread
            Common.runAsync({
                if (this@SimpleCommandGroup.subcommands.isEmpty()) {
                    if (Messenger.ENABLED) this.tellError(SimpleLocalization.Commands.HEADER_NO_SUBCOMMANDS)
                    else Common.tell(this.getSender(), SimpleLocalization.Commands.HEADER_NO_SUBCOMMANDS)
                    return@runAsync
                }
                val lines: MutableList<SimpleComponent> = ArrayList()
                val atLeast17: Boolean = MinecraftVersion.atLeast(V.v1_7)
                val atLeast13: Boolean = MinecraftVersion.atLeast(V.v1_13)
                for (subcommand in this@SimpleCommandGroup.subcommands) if (subcommand.showInHelp() && this.hasPerm(
                        subcommand.getPermission()
                    )
                ) {
                    // Simulate the sender to enable permission checks in getMultilineHelp for ex.
                    subcommand.sender = this.sender
                    if (subcommand is FillerSubCommand) {
                        this.tellNoPrefix(*(subcommand as FillerSubCommand).getHelpMessages())
                        continue
                    }
                    val usage: String = this.colorizeUsage(subcommand.getUsage())
                    val desc: String = Common.getOrEmpty(subcommand.getDescription())
                    val plainMessage: String = Replacer.replaceArray(
                        this@SimpleCommandGroup.getSubcommandDescription(),
                        "label",
                        this.getLabel(),
                        "sublabel",
                        (if (atLeast17) "&n" else "") + subcommand.getSublabel() + (if (atLeast17) "&r" else ""),
                        "usage",
                        usage,
                        "description",
                        if (!desc.isEmpty() && !atLeast17) desc else "",
                        "dash",
                        if (!desc.isEmpty() && !atLeast17) "&e-" else ""
                    )
                    val line: SimpleComponent = SimpleComponent.of(plainMessage)
                    if (!desc.isEmpty() && atLeast17) {
                        val command: String = Common.stripColors(plainMessage).substring(1)
                        val hover: MutableList<String> = ArrayList()
                        hover.add(SimpleLocalization.Commands.HELP_TOOLTIP_DESCRIPTION.replace("{description}", desc))
                        val subcommandPermission: String? = subcommand.getPermission()
                        if (subcommandPermission != null) hover.add(
                            SimpleLocalization.Commands.HELP_TOOLTIP_PERMISSION.replace(
                                "{permission}",
                                subcommandPermission
                            )
                        )
                        val multilineUsage: Array<String>? = subcommand.getMultilineUsageMessage()
                        if (multilineUsage != null && multilineUsage.size > 0) {
                            hover.add(SimpleLocalization.Commands.HELP_TOOLTIP_USAGE)
                            for (usageLine in multilineUsage) hover.add(
                                "&f" + this.replacePlaceholders(
                                    this.colorizeUsage(usageLine.replace("{sublabel}", subcommand.getSublabel()))
                                )
                            )
                        } else hover.add(this.replacePlaceholders(SimpleLocalization.Commands.HELP_TOOLTIP_USAGE + (if (usage.isEmpty()) command else usage)))
                        val hoverShortened: MutableList<String> = ArrayList()
                        for (hoverLine in hover) for (hoverLineSplit in Common.split(
                            hoverLine,
                            if (atLeast13) 100 else 55
                        )) hoverShortened.add(hoverLineSplit)
                        line.onHover(hoverShortened)
                        line.onClickSuggestCmd("/" + this.getLabel() + " " + subcommand.getSublabel())
                    }
                    lines.add(line)
                }
                if (!lines.isEmpty()) {
                    val pages: ChatPaginator = ChatPaginator(
                        MathUtil.range(0, lines.size, this@SimpleCommandGroup.getCommandsPerPage()),
                        ChatColor.DARK_GRAY
                    )
                    if (this@SimpleCommandGroup.getHelpHeader() != null) pages.setHeader(*this@SimpleCommandGroup.getHelpHeader())
                    pages.setPages(lines)
                    // Allow "? <page>" page parameter
                    val page: Int =
                        (if (this.args.size > 1 && Valid.isInteger(this.args[1])) Integer.parseInt(this.args[1]) else 1)
                    // Send the component on the main thread
                    Common.runLater({ pages.send(this.getSender(), page) })
                } else if (Messenger.ENABLED) this.tellError(SimpleLocalization.Commands.HEADER_NO_SUBCOMMANDS_PERMISSION)
                else Common.tell(this.getSender(), SimpleLocalization.Commands.HEADER_NO_SUBCOMMANDS_PERMISSION)
            })
        }

        /**
         * 将 <> 或 [] 等用法参数替换为带颜色的括号
         *
         * @param message
         * @return
         */
        private fun colorizeUsage(message: String): String {
            return if (message == null) "" else message.replace("<", "&6<").replace(">", "&6>&f").replace("[", "&2[")
                .replace("]", "&2]&f").replace(Regex(" \\-([a-zA-Z])"), " &3-$1")
        }

        /**
         * 按标签查找子命令
         *
         * @param label
         * @return
         */
        private fun findSubcommand(label: String): SimpleSubCommand? {
            for (command in this@SimpleCommandGroup.subcommands) {
                if (command is FillerSubCommand) continue
                for (alias in command.getSublabels()) if (alias.equals(label, ignoreCase = true)) return command
            }
            return null
        }

        /**
         * 处理子命令及其子命令的 tab 补全
         */
        public override fun tabComplete(): MutableList<String>? {
            if (this.args.size === 1) return this.tabCompleteSubcommands(this.getSender(), this.args[0])
            if (this.args.size > 1) {
                val cmd: SimpleSubCommand? = this.findSubcommand(this.args[0])
                if (cmd != null) return cmd.tabComplete(
                    this.getSender(),
                    this.getLabel(),
                    Arrays.copyOfRange(this.args, 1, this.args.size)
                )
            }
            return null
        }

        /**
         * 自动补全子命令
         *
         * @param sender
         * @param param
         * @return
         */
        private fun tabCompleteSubcommands(sender: CommandSender, param: String): MutableList<String> {
            var param: String = param
            param = param.lowercase()
            val tab: MutableList<String> = ArrayList()
            for (subcommand in this@SimpleCommandGroup.subcommands) if (subcommand.showInHelp() && (subcommand !is FillerSubCommand) && this.hasPerm(
                    subcommand.getPermission()
                )
            ) for (label in subcommand.getSublabels()) if (!label.trim().isEmpty() && label.startsWith(param)) tab.add(
                label
            )
            return tab
        }
    }

    // ----------------------------------------------------------------------
    // Helper
    // ----------------------------------------------------------------------
    /**
     * 在 /{label} help|? 中显示纯文本消息的辅助类
     */
    private inner class FillerSubCommand(
        parent: SimpleCommandGroup,
        vararg menuHelp: String
    ) : SimpleSubCommand(parent, "_" + RandomUtil.nextBetween(1, Short.MAX_VALUE.toInt())) {
        private val helpMessages: Array<String>

        init {
            this.helpMessages = arrayOf(*menuHelp)
        }

        protected override fun onCommand() {
            throw FoException("Filler space command cannot be run!")
        }

        fun getHelpMessages(): Array<String> {
            return this.helpMessages
        }
    }

    /**
     * 执行本组子命令的标签，例如：ChatControl 是 /chatcontrol
     */
    open fun getLabel(): String {
        return this.label
    }

    /**
     * 还有哪些命令会触发此命令组？例如：ChatControl 是 /chc 和 /chatc
     */
    open fun getAliases(): MutableList<String> {
        return this.aliases
    }

    /**
     * 当前即将看到该命令组的临时发送者，主要用于
     * 拼装信息消息，如 [getNoParamsHeader]
     */
    
    open fun getSender(): CommandSender? {
        return this.sender
    }

    companion object {
        /*
	 * A helper method to aid developers implement this command properly.
	 */
        private fun findMainCommandAliases(): StrictList<String> {
            val aliases: StrictList<String> = SimpleSettings.MAIN_COMMAND_ALIASES
            Valid.checkBoolean(
                !aliases.isEmpty(),
                "Called SimpleCommandGroup with no args constructor which uses SimpleSettings\' MAIN_COMMAND_ALIASES field WHICH WAS EMPTY." + " To make this work, make a settings class extending SimpleSettings and write \'Command_Aliases: [/yourmaincommand]\' key-value pair with a list of aliases to your settings.yml file."
            )
            return aliases
        }
    }
}
