package top.brmc.devlib.command

import java.io.File
import java.util.ArrayList
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleLocalization
import top.brmc.devlib.settings.SimpleLocalization.Commands
import top.brmc.devlib.settings.YamlConfig

/**
 * 简单的预定义子命令，用 /{label} reload|rl 快速重载插件
 */
class ReloadCommand() : SimpleSubCommand("reload|rl") {
    /**
     * 用给定权限创建新的重载子命令。
     *
     * @param permission
     */
    constructor(permission: String) : this() {
        this.setPermission(permission)
    }

    /**
     * 创建新的重载子命令
     */
    init {
        this.setDescription(Commands.RELOAD_DESCRIPTION)
    }

    protected override fun onCommand() {
        try {
            this.tell(Commands.RELOAD_STARTED)

            // Syntax check YML files before loading
            var syntaxParsed: Boolean = true

            val yamlFiles: MutableList<File> = ArrayList()

            this.collectYamlFiles(SimplePlugin.getData(), yamlFiles)

            for (file in yamlFiles) try {
                YamlConfig.fromFile(file)
            } catch (t: Throwable) {
                t.printStackTrace()

                syntaxParsed = false
            }

            if (!syntaxParsed) {
                this.tell(SimpleLocalization.Commands.RELOAD_FILE_LOAD_ERROR)

                return
            }

            SimplePlugin.getInstance().reload()
            this.tell(SimpleLocalization.Commands.RELOAD_SUCCESS)
        } catch (t: Throwable) {
            this.tell(
                SimpleLocalization.Commands.RELOAD_FAIL.replace(
                    "{error}",
                    t.message ?: "unknown"
                )
            )

            t.printStackTrace()
        }
    }

    /*
	 * Get a list of all files ending with "yml" in the given directory
	 * and its subdirectories
	 */
    private fun collectYamlFiles(directory: File, list: MutableList<File>): MutableList<File> {
        if (directory.exists()) for (file in directory.listFiles()) {
            if (file.getName().endsWith("yml")) list.add(file)

            if (file.isDirectory()) this.collectYamlFiles(file, list)
        }

        return list
    }

    /**
     * @see top.brmc.devlib.command.SimpleCommand.tabComplete
     */
    protected override fun tabComplete(): MutableList<String> {
        return NO_COMPLETE
    }
}
