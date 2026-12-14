package top.brmc.devlib.remain.nbt

import java.lang.annotation.ElementType.METHOD
import java.lang.annotation.RetentionPolicy.RUNTIME
import java.lang.annotation.Retention
import java.lang.annotation.Target

@Retention(RUNTIME)
@Target(METHOD)
annotation class NBTTarget(
    val value: String,
    val type: NBTTarget.Type = NBTTarget.Type.AUTOMATIC
) {
    enum class Type {
        AUTOMATIC, GET, SET, HAS
    }
}
