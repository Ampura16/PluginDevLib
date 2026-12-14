package top.brmc.devlib.model

import java.io.File
import top.brmc.devlib.Common

interface Rule {
    /**
     * 返回唯一标识此规则的表达式
     *
     * @return
     */
    fun getUniqueName(): String

    /**
     * 返回此规则所在的文件
     *
     * @return
     */
    fun getFile(): File

    /**
     * 尝试为正在创建的规则解析来自 [RuleSetReader] 的给定行，该行包含一个操作符，例如
     * "then warn Do not spam please." 等：
     * 此时 args 为 "then" "warn" "Do" "not" "spam" "please."
     *
     * 你可以使用 [Common.joinRange] 将消息拼接起来。
     *
     * @param rule
     * @param args
     *
     * @return 若操作符解析成功则返回 true
     */
    fun onOperatorParse(args: Array<String>): Boolean

    /**
     * 在所有操作符解析完成后调用
     */
    fun onLoadFinish() {
    }
}
