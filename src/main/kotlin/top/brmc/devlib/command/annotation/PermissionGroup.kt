package top.brmc.devlib.command.annotation

import java.lang.annotation.ElementType.TYPE
import java.lang.annotation.RetentionPolicy.RUNTIME
import java.lang.annotation.Retention
import java.lang.annotation.Target
import top.brmc.devlib.command.PermsCommand

/**
 * 用于 [PermsCommand] 命令的注解，用法示例见
 * https://github.com/kangarko/PluginTemplate/blob/main/src/main/java/org/mineacademy/template/model/Permissions.java
 */
@Retention(RUNTIME)
@Target(TYPE)
annotation class PermissionGroup(val value: String = "")
