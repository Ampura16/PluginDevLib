package top.brmc.devlib.command

import java.util.Arrays
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin

/**
 * 归属于 [SimpleCommandGroup] 的简单子命令
 */
abstract class SimpleSubCommand protected constructor(parent: SimpleCommandGroup, sublabel: String) :
    SimpleCommand(parent.getLabel()) {
    /**
     * 该子命令可拥有的全部已注册子标签
     */
    private val sublabels: Array<String>

    /**
     * 子命令运行时使用的最新子标签，
     * 每次执行都会更新
     */
    private var sublabel: String

    /**
     * 创建新的子命令，要求主插件实例定义了主命令组
     *
     * @param sublabel
     */
    protected constructor(sublabel: String) : this(
        getMainCommandGroup0(),
        sublabel
    )

    /**
     * 创建归属于命令组的新子命令
     *
     * @param parent
     * @param sublabel
     */
    init {
        this.sublabels = sublabel.split("(\\||\\/)").toTypedArray()
        Valid.checkBoolean(this.sublabels.size > 0, "Please set at least 1 sublabel")
        this.sublabel = this.sublabels[0]
        // If the default perm was not changed, improve it
        val rawPermission: String? = this.getRawPermission()
        if (rawPermission != null && rawPermission == getDefaultPermission()) {
            val mainCommand: SimpleCommandGroup? = SimplePlugin.getInstance().getMainCommand()
            if (mainCommand != null && mainCommand.getLabel().equals(this.getLabel()))
                this.setPermission(rawPermission.replace("{label}", "{sublabel}")) // simply replace label with sublabel
            else this.setPermission(rawPermission + ".{sublabel}") // append the sublabel at the end since this is not our main command
        }
    }

    /**
     * 命令组会自动在 /{label} help|? 菜单中显示全部子命令。
     * 该子命令是否显示在此菜单中？
     *
     * @return
     */
    open fun showInHelp(): Boolean {
        return true
    }

    /**
     * 为该子命令替换额外的 {sublabel} 占位符。
     * 见 [SimpleCommand.replacePlaceholders]
     */
    protected override fun replacePlaceholders(message: String): String {
        return super.replacePlaceholders(message).replace("{sublabel}", this.getSublabel())
    }

    override fun toString(): String {
        return "SubCommand{parent=/" + this.getLabel() + ", label=" + this.getSublabel() + "}"
    }

    final override fun equals(other: Any?): Boolean {
        return if (other is SimpleSubCommand) Arrays.equals(
            other.sublabels,
            this.sublabels
        ) else false
    }

    /**
     * 该子命令可拥有的全部已注册子标签
     */
    open fun getSublabels(): Array<String> {
        return this.sublabels
    }

    /**
     * 子命令运行时使用的最新子标签，
     * 每次执行都会更新
     */
    open fun setSublabel(sublabel: String) {
        this.sublabel = sublabel
    }

    /**
     * 子命令运行时使用的最新子标签，
     * 每次执行都会更新
     */
    open fun getSublabel(): String {
        return this.sublabel
    }

    companion object {
        /*
	 * Attempts to get the main command group, failing with an error if not defined
	 */
        private fun getMainCommandGroup0(): SimpleCommandGroup {
            val main: SimpleCommandGroup? = SimplePlugin.getInstance().getMainCommand()
            if (main == null) throw FoException(
                SimplePlugin.getNamed() + " does not define a main command group!" + " You need to put @AutoRegister over your class extending a SimpleCommandGroup that has a no args constructor to register it automatically"
            )
            return main
        }
    }
}
