package top.brmc.devlib.model

import java.io.File
import java.nio.file.StandardOpenOption
import java.util.ArrayList
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.Valid

/**
 * 从文件中读取规则集的引擎，例如 ChatControl 中的规则。
 * @param T
 */
abstract class RuleSetReader<T : Rule>(newKeyword: String) {
    /**
     * 用于创建新规则的匹配关键字，
     * 例如 ChatControl 中 "match bitch" 操作符里的 "match"
     */
    private val newKeyword: String

    /**
     * 为决定新规则创建的匹配关键字
     * 创建一个新的规则集读取器
     *
     * @param newKeyword
     */
    init {
        this.newKeyword = newKeyword
    }

    /**
     * 加载此规则集中的所有条目
     */
    abstract fun load()

    // ------–------–------–------–------–------–------–------–------–------–------–------–
    // Classes
    // ------–------–------–------–------–------–------–------–------–------–------–------–
    /**
     * 开启/关闭给定规则
     *
     * @param rule
     * @param disabled
     */
    fun toggleMessage(rule: Rule, disabled: Boolean) {
        val file: File = rule.getFile()
        Valid.checkBoolean(file.exists(), "No such file: " + file + " Rule: " + rule)

        val lines: MutableList<String> = FileUtil.readLines(file)
        var found: Boolean = false

        for (i in 0..<lines.size) {
            val line: String = lines.get(i)

            // Found our rule
            if (line.equals(this.newKeyword.toString() + " " + rule.getUniqueName())) found = true
            else if (line.startsWith("#") || line.isEmpty() || line.startsWith("match ")) {
                if (found && i > 0 && disabled) {
                    lines.add(i, "disabled")

                    break
                }
            } else if (line.equals("disabled")) if (found && !disabled) {
                lines.removeAt(i)

                break
            }
        }

        Valid.checkBoolean(found, "Failed to disable rule " + rule)
        this.saveAndLoad(file, lines)
    }

    /**
     * 用给定的行保存给定文件并重新加载
     *
     * @param rule
     * @param lines
     */
    protected fun saveAndLoad(file: File, lines: MutableList<String>) {
        FileUtil.write(file, lines, StandardOpenOption.TRUNCATE_EXISTING)

        this.load()
    }

    /**
     * 从插件文件夹中给定的文件路径加载规则
     * 该文件会从你的 jar 中解压出来，因此它必须存在。
     *
     * @param path
     * @return
     */
    protected fun loadFromFile(path: String): MutableList<T> {
        val file: File = FileUtil.extract(path)

        return this.loadFromFile(file)
    }

    /**
     * 从给定文件加载规则
     *
     * @param file
     * @return
     */
    protected fun loadFromFile(file: File): MutableList<T> {
        val rules: MutableList<T> = ArrayList()
        val lines: MutableList<String> = FileUtil.readLines(file)

        // The temporary rule being created
        var rule: T? = null
        var match: String? = null

        for (i in 0..<lines.size) {
            val line: String = lines.get(i).trim()

            if (!line.isEmpty() && !line.startsWith("#"))  // If a line starts with matcher then assume a new rule is found and start creating it. This makes a new instance of the object.
                if (line.startsWith(this.newKeyword.toString() + " ")) {
                    // Found another match, assuming previous rule is finished creating.

                    if (rule != null) if (this.canFinish(rule)) {
                        rule.onLoadFinish()

                        rules.add(rule)
                    }

                    try {
                        match = line.replace(this.newKeyword.toString() + " ", "")
                        rule = this.createRule(file, match!!)
                    } catch (t: Throwable) {
                        Common.throwError(
                            t,
                            "Error creating rule from line (" + (i + 1) + "): " + line,
                            "File: " + file,
                            "Error: %error",
                            "Processing aborted."
                        )

                        return rules
                    }
                } else {
                    if (!this.onNoMatchLineParse(file, line)) Valid.checkNotNull(
                        match,
                        "Cannot define operator when no rule is being created! File: '" + file + "' Line (" + (i + 1) + "): '" + line + "'"
                    )

                    if (rule != null) try {
                        rule.onOperatorParse(line.split(" ").toTypedArray())
                    } catch (t: Throwable) {
                        Common.throwError(
                            t,
                            "Error parsing rule operator from line (" + (i + 1) + "): " + line,
                            "File: " + file,
                            "Error: %error"
                        )
                    }
                }

            // Reached end of the file and a rule is still being created, finish it.
            if (i + 1 == lines.size && rule != null && this.canFinish(rule)) {
                rule.onLoadFinish()

                rules.add(rule)
            }
        }

        return rules
    }

    /**
     * 当某行没有匹配 [newKeyword] 但有其他内容时调用，
     * 使你可以注入自己的自定义操作符和设置
     *
     * 如果你处理了该行则返回 true，若应抛出错误则返回 false
     *
     * @param file 当前文件
     * @param line
     * @return
     */
    protected fun onNoMatchLineParse(file: File, line: String): Boolean {
        return false
    }

    /**
     * 若可以完成给定规则的创建则返回 true
     *
     * @param rule
     * @return
     */
    protected fun canFinish(rule: T): Boolean {
        return true
    }

    /**
     * 根据 [newKeyword] 的值创建新规则，
     * 其中新关键字会从值中去掉。
     *
     * 示例：当规则以 "match one two" 开头时，值只有 "one two" 等。
     *
     * @param file
     * @param value
     *
     * @return 创建的规则；值无效时返回 null
     */
    protected abstract fun createRule(file: File, value: String): T
}
