package top.brmc.devlib.command

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.ArrayList
import org.bukkit.Bukkit
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.TimeUtil
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization
import top.brmc.devlib.settings.YamlConfig

/**
 * 示例子命令，可自动加入你的主命令组，
 * 用于收集调试信息，玩家遇到问题时可
 * 提交给你。
 */
class DebugCommand() : SimpleSubCommand("debug") {
    /**
     * 用给定权限创建新的子命令。
     *
     * @param permission
     */
    constructor(permission: String) : this() {
        this.setPermission(permission)
    }

    init {
        this.setDescription("ZIP your settings for reporting bugs.")
    }

    protected override fun onCommand() {
        this.tell(SimpleLocalization.Commands.DEBUG_PREPARING)
        val debugFolder: File = FileUtil.getFile("debug")
        val files: MutableList<File> = this.listFilesRecursively(SimplePlugin.getData(), ArrayList())
        // Clean up the old folder if exists
        FileUtil.deleteRecursivelly(debugFolder)
        // Collect general debug information first
        this.writeDebugInformation()
        // Copy all plugin files
        this.copyFilesToDebug(files)
        // Zip the folder
        this.zipAndRemoveFolder(debugFolder)
        this.tell(SimpleLocalization.Commands.DEBUG_SUCCESS.replace("{amount}", files.size.toString()))
    }

    /*
	 * Write our own debug information
	 */
    private fun writeDebugInformation() {
        val lines: MutableList<String> = Common.toList(
            Common.consoleLine(),
            " Debug log generated " + TimeUtil.getFormattedDate(),
            Common.consoleLine(),
            "Plugin: " + SimplePlugin.getInstance().getDescription().getFullName(),
            "Server Version: " + Bukkit.getVersion(),
            "Java: " + System.getProperty("java.version") + " (" + System.getProperty("java.specification.vendor") + "/" + System.getProperty(
                "java.vm.vendor"
            ) + ")",
            "OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version"),
            "Online mode: " + Bukkit.getOnlineMode(),
            "Players Online: " + Remain.getOnlinePlayers().size,
            "Plugins: " + Common.join(
                Bukkit.getPluginManager().getPlugins(),
                ", ",
                { plugin -> plugin.getDescription().getFullName() })
        )
        lines.addAll(debugLines)
        FileUtil.write("debug/general.txt", lines)
    }

    /*
	 * Copy the given files into debug/ folder
	 */
    private fun copyFilesToDebug(files: MutableList<File>) {
        for (file in files) try {
            // Get the path in our folder
            val path: String = file.getPath().replace("\\", "/").replace("plugins/" + SimplePlugin.getNamed(), "")
            // Create a copy file
            val copy: File = FileUtil.createIfNotExists("debug/" + path)
            // Strip sensitive keys from .YML files
            if (file.getName().endsWith(".yml")) {
                val config: YamlConfig = YamlConfig.fromFile(file)
                val copyConfig: YamlConfig = YamlConfig.fromFile(copy)
                for (key in config.getKeys(true)) {
                    val value: Any? = config.getObject(key)
                    if (!key.contains("MySQL")) copyConfig.set(key, value)
                }
                copyConfig.save(copy)
            } else Files.copy(file.toPath(), copy.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (ex: Exception) {
            ex.printStackTrace()
            this.returnTell(SimpleLocalization.Commands.DEBUG_COPY_FAIL.replace("{file}", file.getName()))
        }
    }

    /*
	 * Zips the given folder and removes it afterwards
	 */
    private fun zipAndRemoveFolder(folder: File) {
        try {
            val path: String = folder.getPath()
            FileUtil.zip(path, path)
            FileUtil.deleteRecursivelly(folder)
        } catch (ex: IOException) {
            ex.printStackTrace()
            this.returnTell(SimpleLocalization.Commands.DEBUG_ZIP_FAIL)
        }
    }

    /*
	 * Load the list of files available to ZIP
	 */
    private fun listFilesRecursively(folder: File, files: MutableList<File>): MutableList<File> {
        for (file in folder.listFiles()) if (file.isDirectory()) {
            // Ignore log directory and ignore the debug directory itself
            if (!file.getName().equals("logs") && !file.getName().equals("debug")) this.listFilesRecursively(
                file,
                files
            )
        } else  // Ignore the debug zip file itself
            if (!file.getName().equals("debug.zip") && !file.getName().equals("mysql.yml")) files.add(file)
        return files
    }

    /**
     * @see top.brmc.devlib.command.SimpleCommand.tabComplete
     */
    protected override fun tabComplete(): MutableList<String> {
        return NO_COMPLETE
    }

    companion object {
        /**
         * 设置要加入调试文件的自定义调试行
         */
        private var debugLines: MutableList<String> = ArrayList()

        /**
         * 向压缩 ZIP 文件中的 general.txt 文件添加自定义调试行。
         *
         * @param lines
         */
        @JvmStatic
        fun addDebugLines(vararg lines: String) {
            for (line in lines) debugLines.add(line)
        }

        /**
         * 设置要加入调试文件的自定义调试行
         */
        @JvmStatic
        fun setDebugLines(debugLines: MutableList<String>) {
            DebugCommand.debugLines = debugLines
        }
    }
}
