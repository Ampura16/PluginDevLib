package top.brmc.devlib.remain.nbt

import java.lang.reflect.Constructor
import top.brmc.devlib.Common

/**
 * 此枚举包装了 NMS 类的构造器
 *
 * @author tr7zw
 */
internal enum class ObjectCreator(
    from: MinecraftVersion?,
    to: MinecraftVersion?,
    clazz: Class<*>?,
    vararg args: Class<*>?
) {
    NMS_NBTTAGCOMPOUND(null, null, ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
    NMS_CUSTOMDATA(
        MinecraftVersion.MC1_20_R4,
        null,
        ClassWrapper.NMS_CUSTOMDATA.getClazz(),
        ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()
    ),
    NMS_BLOCKPOSITION(
        null,
        null,
        ClassWrapper.NMS_BLOCKPOSITION.getClazz(),
        Int::class.javaPrimitiveType!!,
        Int::class.javaPrimitiveType!!,
        Int::class.javaPrimitiveType!!
    ),
    NMS_COMPOUNDFROMITEM(
        MinecraftVersion.MC1_11_R1, MinecraftVersion.MC1_20_R3, ClassWrapper.NMS_ITEMSTACK.getClazz(),
        ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()
    ),
    ;

    private var construct: Constructor<*>? = null
    private var targetClass: Class<*>? = null

    init {
        if (clazz != null && !(from != null && MinecraftVersion.getVersion().getVersionId() < from.getVersionId())
            && !(to != null && MinecraftVersion.getVersion().getVersionId() > to.getVersionId())
        ) {
            try {
                this.targetClass = clazz
                val con = clazz.getDeclaredConstructor(*args)
                con.setAccessible(true)
                this.construct = con
            } catch (ex: Exception) {
                Common.error(ex, "Unable to find the constructor for the class '" + clazz.getName() + "'")
            }
        }
    }

    /**
     * 使用给定参数创建对象实例
     *
     * @param args
     * @return 创建的对象
     */
    fun getInstance(vararg args: Any?): Any {
        try {
            return this.construct!!.newInstance(*args)
        } catch (ex: Exception) {
            throw NbtApiException("Exception while creating a new instance of '" + this.targetClass + "'", ex)
        }
    }
}
