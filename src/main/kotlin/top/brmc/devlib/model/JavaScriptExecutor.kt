package top.brmc.devlib.model

import java.util.Arrays
import java.util.HashMap
import java.util.regex.Matcher
import java.util.regex.Pattern
import javax.script.ScriptContext
import javax.script.ScriptEngine
import javax.script.ScriptEngineFactory
import javax.script.ScriptEngineManager
import javax.script.ScriptException
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import top.brmc.devlib.Common
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.EventHandledException
import top.brmc.devlib.exception.FoScriptException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain

/**
 * 即时编译并执行代码的引擎。
 *
 * 代码基于 JavaScript 并加入了新的 Java 方法，参见：
 * https://winterbe.com/posts/2014/04/05/java8-nashorn-tutorial/
 */
object JavaScriptExecutor {
    /**
     * 引擎单例
     */
    private var engine: ScriptEngine? = null

    // Load the engine
    init {
        Thread.currentThread().setContextClassLoader(SimplePlugin::class.java.getClassLoader())
        var engineManager: ScriptEngineManager = ScriptEngineManager()
        var scriptEngine: ScriptEngine = engineManager.getEngineByName("Nashorn")
        // Workaround for newer Minecraft releases, still unsure what the cause is
        if (scriptEngine == null) {
            engineManager = ScriptEngineManager(null)
            scriptEngine = engineManager.getEngineByName("Nashorn")
        }
        // If still fails, try to load our own library for Java 15 and up
        if (scriptEngine == null) {
            val nashorn: String = "org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory"
            if (ReflectionUtil.isClassAvailable(nashorn)) {
                val engineFactory: ScriptEngineFactory =
                    ReflectionUtil.instantiate(ReflectionUtil.lookupClass(nashorn))
                engineManager.registerEngineName("Nashorn", engineFactory)
                scriptEngine = engineManager.getEngineByName("Nashorn")
            }
        }
        engine = scriptEngine
        if (engine == null) {
            val warningMessage: MutableList<String> = Common.newList(
                "ERROR: JavaScript placeholders will not function!",
                "",
                "Your Java version/distribution lacks the",
                "Nashorn library for JavaScript placeholders."
            )
            if (Remain.getJavaVersion() >= 15) warningMessage.addAll(
                Arrays.asList(
                    "",
                    "To fix this, install the NashornPlus",
                    "plugin from mineacademy.org/nashorn"
                )
            )
            else warningMessage.addAll(
                Arrays.asList(
                    "",
                    "To fix this, install Java 11 from Oracle",
                    "or other vendor that supports Nashorn."
                )
            )
            Common.logFramed(false, *Common.toArray(warningMessage))
        }
    }

    /**
     * 编译并执行给定的 JavaScript 代码
     *
     * @param javascript
     * @return
     * @throws FoScriptException
     */
    @Throws(FoScriptException::class)
    @JvmStatic
    fun run(javascript: String): Any? {
        return run(javascript, null, null)
    }

    /**
     * 为玩家编译并执行 JavaScript 代码（"player" 变量会被放入 JS 代码中），
     * 同时也可使用 Bukkit 事件（在其中使用 "event" 变量）
     *
     * @param javascript
     * @param sender
     * @return
     * @throws FoScriptException
     */
    @Throws(FoScriptException::class)
    @JvmStatic
    fun run(javascript: String, sender: CommandSender?): Any? {
        if (javascript == null) {
            throw NullPointerException("javascript is marked non-null but is null")
        }
        return run(javascript, sender, HashMap())
    }

    /**
     * 为玩家编译并执行 JavaScript 代码（"player" 变量会被放入 JS 代码中），
     * 同时也可使用 Bukkit 事件（在其中使用 "event" 变量）
     *
     * @param javascript
     * @param sender
     * @param replacements
     * @return
     * @throws FoScriptException
     */
    @Throws(FoScriptException::class)
    @JvmStatic
    fun run(
        javascript: String,
        sender: CommandSender?,
        replacements: MutableMap<String, Any>?
    ): Any? {
        var javascript: String = javascript
        val repl: MutableMap<String, Any> = replacements ?: HashMap()
        if (javascript == null) {
            throw NullPointerException("javascript is marked non-null but is null")
        }
        // Workaround hasPermission for null senders (i.e. Discord)
        val pattern: Pattern = Pattern.compile("player\\.hasPermission\\(\"([^\"]+)\"\\)")
        val matcher: Matcher = pattern.matcher(javascript)
        while (matcher.find()) {
            val permission: String = matcher.group(1)
            val hasPermission: Boolean = if (sender == null) false else sender.hasPermission(permission)
            javascript = javascript.replace(matcher.group(), hasPermission.toString())
        }
        // Find and replace all %syntax% and {syntax} variables since they were not replaced for Discord
        if (sender is DiscordSender) {
            // Replace by line to avoid the {...} in "function() { return false; }" being replaced to "function() false"
            val copy: Array<String> = javascript.split("\n").toTypedArray()
            val replaced: Array<String> = Array<String>(copy.size) { "" }
            for (i in copy.indices) {
                var line: String = copy[i]
                line = replaceVariables(
                    line,
                    Variables.VARIABLE_PATTERN.matcher(line)
                )
                line = replaceVariables(
                    line,
                    Variables.BRACKET_VARIABLE_PATTERN.matcher(line)
                )
                replaced[i] = line
            }
            javascript = replaced.joinToString("\n")
        }
        if (sender == null && javascript.contains("player.")) {
            Common.warning("Not running JavaScript because it contains \'player\' but player was not provided. Script: " + javascript)
            return false
        }
        if (sender is DiscordSender && javascript.contains("player.")) {
            Common.warning("Not running JavaScript because it contains \'player\' but player was on Discord. Set Sender_Condition to \'{sender_is_player}\' to remove this warning next to your code. Script: " + javascript)
            return false
        }
        if (sender != null) repl.put("player", sender)
        return run(javascript, repl)
    }

    /*
	 * We do not support variables when the message sender is Discord,
	 * so just replace those that were not translated earlier with false value.
	 */
    private fun replaceVariables(javascript: String, matcher: Matcher): String {
        var javascript: String = javascript
        while (matcher.find()) javascript = javascript.replace(matcher.group(), "false")
        return javascript
    }

    /**
     * 为玩家编译并执行 JavaScript 代码（"player" 变量会被放入 JS 代码中），
     * 同时也可使用 Bukkit 事件（在其中使用 "event" 变量）
     *
     * @param javascript
     * @param replacements
     * @return
     * @throws FoScriptException
     */
    @Throws(FoScriptException::class)
    @JvmStatic
    fun run(javascript: String, replacements: MutableMap<String, Any>?): Any? {
        val repl: MutableMap<String, Any> = replacements ?: HashMap()
        if (javascript == null) {
            throw NullPointerException("javascript is marked non-null but is null")
        }
        synchronized(SimplePlugin.getInstance()) {
            // Mohist is unsupported
            if (Bukkit.getName().equals("Mohist")) return null
            // Speed up
            if (javascript.equals("true") || javascript.equals("!false") || javascript.equals("yes")) return true
            if (javascript.equals("false") || javascript.equals("!true") || javascript.equals("no")) return false
            val engine: ScriptEngine? = engine
            if (engine == null) {
                Common.warning("Not running script because JavaScript library is missing (try installing mineacademy.org/nashorn). Script: " + javascript)
                return null
            }
            // CLear past variables
            engine.getBindings(ScriptContext.ENGINE_SCOPE).clear()
            // Put new variables
            for (replacement in repl.entries) {
                val key: String = replacement.key
                Valid.checkNotNull(
                    key,
                    "Key can\'t be null in javascript variables for code " + javascript + ": " + repl
                )
                val value: Any = replacement.value
                Valid.checkNotNull(
                    value,
                    "Value can\'t be null in javascript variables for key " + key + ": " + repl
                )
                engine.put(key, value)
            }
            try {
                val result: Any? = engine.eval(javascript)
                if (result is String) {
                    var resultString: String = Common.stripColors(result as String).trim().lowercase()
                    if (resultString.startsWith("\"") || resultString.startsWith("\'")) resultString =
                        resultString.substring(1)
                    if (resultString.endsWith("\"") || resultString.endsWith("\'")) resultString =
                        resultString.substring(0, resultString.length - 1)
                    if (resultString.equals("true")) return true
                    else if (resultString.equals("false")) return false
                }
                return result
            } catch (ex: ClassCastException) {
                // Special support for throwing exceptions in the JS code so that users
                // can send messages to player directly if upstream supports that
                val cause: String = if (ex.cause != null) ex.cause.toString() else ""
                if (ex.cause != null && cause.contains("event handled")) {
                    val errorMessageSplit: Array<String> =
                        if (cause.contains("event handled: ")) cause.split("event handled\\: ").toTypedArray()
                        else emptyArray()
                    val sender: Any? = repl.get("player")
                    if (errorMessageSplit.size == 2 && sender is CommandSender) Common.tellNoPrefix(
                        sender as CommandSender,
                        errorMessageSplit[1]
                    )
                    throw EventHandledException(true)
                }
                val message: String = ex.toString()
                val errorMessage: MutableList<String> = Common.newList("Error parsing JavaScript!")
                if (message.contains("Cannot cast org.openjdk.nashorn.internal.runtime.Undefined to org.bukkit.Statistic")) errorMessage.add(
                    "Your code uses invalid Statistic enum for your MC version. Do NOT report this, check Bukkit javadocs."
                )
                if (message.contains("ReferenceError:") && message.contains("is not defined")) errorMessage.add("Invalid or unparsed variable!")
                if (ex is ScriptException) errorMessage.add("Line: " + (ex as ScriptException).getLineNumber() + ". Error: " + ex.message)
                else errorMessage.add("Error: " + ex.message)
                throw FoScriptException(
                    errorMessage.joinToString(" "),
                    javascript,
                    if (ex is ScriptException) (ex as ScriptException).getLineNumber() else -1,
                    ex
                )
            } catch (ex: ScriptException) {
                val cause: String = if (ex.cause != null) ex.cause.toString() else ""
                if (ex.cause != null && cause.contains("event handled")) {
                    val errorMessageSplit: Array<String> =
                        if (cause.contains("event handled: ")) cause.split("event handled\\: ").toTypedArray()
                        else emptyArray()
                    val sender: Any? = repl.get("player")
                    if (errorMessageSplit.size == 2 && sender is CommandSender) Common.tellNoPrefix(
                        sender as CommandSender,
                        errorMessageSplit[1]
                    )
                    throw EventHandledException(true)
                }
                val message: String = ex.toString()
                val errorMessage: MutableList<String> = Common.newList("Error parsing JavaScript!")
                if (message.contains("Cannot cast org.openjdk.nashorn.internal.runtime.Undefined to org.bukkit.Statistic")) errorMessage.add(
                    "Your code uses invalid Statistic enum for your MC version. Do NOT report this, check Bukkit javadocs."
                )
                if (message.contains("ReferenceError:") && message.contains("is not defined")) errorMessage.add("Invalid or unparsed variable!")
                if (ex is ScriptException) errorMessage.add("Line: " + (ex as ScriptException).getLineNumber() + ". Error: " + ex.message)
                else errorMessage.add("Error: " + ex.message)
                throw FoScriptException(
                    errorMessage.joinToString(" "),
                    javascript,
                    if (ex is ScriptException) (ex as ScriptException).getLineNumber() else -1,
                    ex
                )
            }
        }
    }
}
