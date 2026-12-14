package top.brmc.devlib.debug

import java.io.File
import java.util.ArrayList
import java.util.Arrays
import java.util.HashMap
import java.util.logging.Level
import org.bukkit.Bukkit
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.TimeUtil
import top.brmc.devlib.constants.FoConstants
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleSettings

/**
 * 用于排查问题和错误的工具类
 */
object Debugger {
    /**
     * 存放最后一次性打印的消息，
     * 键为调试段，列表包含将被拼接
     * 并打印的消息。
     */
    private val pendingMessages: MutableMap<String, ArrayList<String>> = HashMap()

    /**
     * 当插件文件夹中存在 debug.lock 文件时，会自动启用调试模式
     */
    private var debugModeEnabled: Boolean = false

    /**
     * 加载调试模式，由 [SimplePlugin] 自动调用
     */
    @JvmStatic
    fun detectDebugMode() {
        if (File(SimplePlugin.getData(), "debug.lock").exists()) {
            debugModeEnabled = true
            Bukkit.getLogger().info("Detected debug.lock file, debug features enabled!")
        } else debugModeEnabled = false
    }

    /**
     * 如果给定段正在被调试，则向控制台打印调试消息
     *
     * 你可以在 settings.yml 的 "Debug" 键中设置要调试的段，
     * 默认对应你继承 [SimpleSettings] 的类
     *
     * @param section
     * @param messages
     */
    @JvmStatic
    fun debug(section: String, vararg messages: String) {
        if (isDebugged(section)) for (message in messages) print(
            "[" + section + "] " + message
        )
    }

    /**
     * 将指定段的消息放入队列。这些消息会一直保存，直到
     * 你调用 [push]，然后拼接在一起打印。
     *
     * @param section
     * @param message
     */
    @JvmStatic
    fun put(section: String, message: String) {
        if (!isDebugged(section)) return
        val list: ArrayList<String> = pendingMessages.getOrDefault(section, ArrayList())
        list.add(message)
        pendingMessages.put(section, list)
    }

    /**
     * 将消息放到待处理消息队列的末尾，并把最终日志推送
     * 到控制台
     *
     * @param section
     * @param message
     */
    @JvmStatic
    fun push(section: String, message: String) {
        put(section, message)
        push(section)
    }

    /**
     * 清空来自 [put] 的所有待处理消息，将它们拼接在一起
     * 并打印到控制台
     *
     * @param section
     */
    @JvmStatic
    fun push(section: String) {
        if (!isDebugged(section)) return
        val parts: ArrayList<String>? = pendingMessages.remove(section)
        if (parts == null) return
        val whole: String = parts.joinToString("")
        for (message in whole.split("\n")) debug(section, message)
    }

    /**
     * 获取给定段是否正在被调试
     *
     * 你可以在 settings.yml 的 "Debug" 键中设置要调试的段，
     * 默认对应你继承 [SimpleSettings] 的类
     *
     * 如果将 Debug 设置为 ["*"]，此方法始终返回 true
     *
     * @param section
     * @return
     */
    @JvmStatic
    fun isDebugged(section: String): Boolean {
        return SimpleSettings.DEBUG_SECTIONS.contains(section) || SimpleSettings.DEBUG_SECTIONS.contains("*")
    }

    // ----------------------------------------------------------------------------------------------------
    // Saving errors to file
    // ----------------------------------------------------------------------------------------------------
    /**
     * 在控制台记录错误，并将所有细节写入 errors.log 文件
     *
     * @param t
     * @param messages
     */
    @JvmStatic
    fun saveError(t: Throwable, vararg messages: String) {
        var t: Throwable = t
        if (Bukkit.getServer() == null)  // Instance not set, e.g. when not using Bukkit
            return
        val systemInfo: String =
            "Running " + Bukkit.getName() + " " + Bukkit.getBukkitVersion() + " and Java " + System.getProperty("java.version")
        try {
            val lines: MutableList<String> = ArrayList()
            val header: String =
                SimplePlugin.getNamed() + " " + SimplePlugin.getVersion() + " encountered " + Common.article(
                    t.javaClass.getSimpleName()
                )
            // Write out header and server info
            fill(
                lines,
                "------------------------------------[ " + TimeUtil.getFormattedDate() + " ]-----------------------------------",
                header,
                systemInfo,
                "Plugins: " + Common.join(Bukkit.getPluginManager().getPlugins(), ", "),
                "----------------------------------------------------------------------------------------------"
            )
            // Write additional data
            if (messages.isNotEmpty() && messages.joinToString("").isNotEmpty()) {
                fill(lines, "\nMore Information: ")
                fill(lines, *messages)
            }
            run {
                // Write the stack trace
                var current: Throwable? = t
                while (current != null) {
                    val error = current
                    // Write the error header
                    fill(
                        lines,
                        error.javaClass.getSimpleName() + " " + Common.getOrDefault(
                            error.message,
                            Common.getOrDefault(error.getLocalizedMessage(), "(Unknown cause)")
                        )
                    )
                    var count: Int = 0
                    for (el in error.getStackTrace()) {
                        count++
                        val trace: String = el.toString()
                        if (trace.contains("sun.reflect")) continue
                        if (count > 6 && trace.startsWith("net.minecraft.server")) break
                        fill(lines, "\t at " + el.toString())
                    }
                    current = error.cause
                }
            }
            fill(
                lines,
                "----------------------------------------------------------------------------------------------",
                System.lineSeparator()
            )
            // Log to the console
            Bukkit.getLogger()
                .severe(header.toString() + "! Please check your error.log and report this issue with the information in that file. " + systemInfo)
            // Finally, save the error file
            FileUtil.write(FoConstants.File.ERRORS, lines)
        } catch (secondError: Throwable) {
            Bukkit.getLogger().log(Level.SEVERE, "Got error when saving another error! Saving error:", secondError)
            Bukkit.getLogger().log(Level.SEVERE, "Original error that is not saved:", t)
        }
    }

    private fun fill(list: MutableList<String>, vararg messages: String) {
        list.addAll(Arrays.asList(*messages))
    }

    // ----------------------------------------------------------------------------------------------------
    // Utility methods
    // ----------------------------------------------------------------------------------------------------
    /**
     * 打印你的方法是从哪里被调用的
     * 例如：YourClass > YourMainClass > MinecraftServer > Thread
     *
     * 也可以打印行号 YourClass#LineNumber
     *
     * @param trackLineNumbers
     * @return
     */
    @JvmStatic
    fun traceRoute(trackLineNumbers: Boolean): MutableList<String> {
        val exception: Exception = RuntimeException("I love horses")
        val paths: MutableList<String> = ArrayList()
        for (el in exception.getStackTrace()) {
            val classNames: Array<String> = el.getClassName().split("\\.").toTypedArray()
            val className: String = classNames[classNames.size - 1]
            val line: String = el.toString()
            if (line.contains("net.minecraft.server") || line.contains("org.bukkit.craftbukkit")) break
            if (line.contains("org.bukkit.plugin.java.JavaPluginLoader") || line.contains("org.bukkit.plugin.SimplePluginManager") || line.contains(
                    "org.bukkit.plugin.JavaPlugin"
                )
            ) continue
            if (!paths.contains(className)) paths.add(className.toString() + "#" + el.getMethodName() + (if (trackLineNumbers) "(" + el.getLineNumber() + ")" else ""))
        }
        // Remove call to self
        if (!paths.isEmpty()) paths.removeAt(0)
        return paths
    }

    /**
     * 逐行打印数组的值及其索引
     *
     * @param values
     */
    @JvmStatic
    fun printValues(values: Array<Any>) {
        if (values != null) {
            print(Common.consoleLine())
            print(
                "Enumeration of " + Common.plural(
                    values.size.toLong(),
                    values.javaClass.getSimpleName().lowercase().replace("[]", "")
                )
            )
            for (i in values.indices) print("&8[" + i + "] &7" + values[i])
        } else print("Value are null")
    }

    /**
     * 打印堆栈跟踪，直到到达原生 MC/Bukkit 为止，并附带自定义消息
     *
     * @param debugLogMessage 仅用于说明的消息，包裹在抛出的堆栈跟踪外
     */
    @JvmStatic
    fun printStackTrace(debugLogMessage: String) {
        val trace: Array<StackTraceElement> = Exception().getStackTrace()
        print("!----------------------------------------------------------------------------------------------------------!")
        print(debugLogMessage)
        print("!----------------------------------------------------------------------------------------------------------!")
        for (i in 1..<trace.size) {
            val line: String = trace[i].toString()
            if (canPrint(line)) print("\tat " + line)
        }
        print("--------------------------------------------------------------------------------------------------------end-")
    }

    /**
     * 打印 Throwable 的第一行及其堆栈跟踪。
     *
     * 忽略原生 Bukkit/Minecraft 服务器部分。
     *
     * @param throwable 要打印的 Throwable
     */
    @JvmStatic
    fun printStackTrace(throwable: Throwable) {
        if (throwable == null) {
            throw NullPointerException("throwable is marked non-null but is null")
        }
        // Load all causes
        val causes: MutableList<Throwable> = ArrayList()
        var cause: Throwable? = throwable.cause
        while (cause != null) {
            causes.add(cause)
            cause = cause.cause
        }
        if (throwable is FoException && !causes.isEmpty())  // Do not print parent exception if we are only wrapping it, saves console spam
            print(throwable.message)
        else {
            print(throwable.toString())
            printStackTraceElements(throwable)
        }
        if (!causes.isEmpty()) {
            val lastCause: Throwable = causes.get(causes.size - 1)
            print(lastCause.toString())
            printStackTraceElements(lastCause)
        }
    }

    private fun printStackTraceElements(throwable: Throwable) {
        for (element in throwable.getStackTrace()) {
            val line: String = element.toString()
            if (canPrint(line)) print("\tat " + line)
        }
    }

    /**
     * 返回某一行是否适合作为错误行打印——我们会忽略 NMS 等无用的刷屏内容
     *
     * @param message
     * @return
     */
    private fun canPrint(message: String): Boolean {
        return !message.contains("net.minecraft") && !message.contains("org.bukkit.craftbukkit") && !message.contains("org.github.paperspigot.ServerScheduler") && !message.contains(
            "nashorn"
        ) && !message.contains("javax.script") && !message.contains("org.yaml.snakeyaml") && !message.contains("sun.reflect") && !message.contains(
            "sun.misc"
        ) && !message.contains("java.lang.Thread.run") && !message.contains("java.util.concurrent.ThreadPoolExecutor")
    }

    // Print a simple console message
    private fun print(message: String) {
        if (Bukkit.getConsoleSender() != null) Bukkit.getConsoleSender().sendMessage(Common.colorize(message))
        else System.out.println(Common.stripColors(message)) // our instance may or may not be available yet to log
    }

    /**
     * 当插件文件夹中存在 debug.lock 文件时，会自动启用调试模式
     */
    @JvmStatic
    fun isDebugModeEnabled(): Boolean {
        return debugModeEnabled
    }
}
