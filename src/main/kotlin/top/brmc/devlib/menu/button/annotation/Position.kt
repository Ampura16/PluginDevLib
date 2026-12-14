package top.brmc.devlib.menu.button.annotation

import java.lang.annotation.ElementType
import java.lang.annotation.Retention
import java.lang.annotation.RetentionPolicy
import java.lang.annotation.Target
import top.brmc.devlib.menu.button.StartPosition

/**
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
annotation class Position(val value: Int = 0, val start: StartPosition = StartPosition.TOP_LEFT)
