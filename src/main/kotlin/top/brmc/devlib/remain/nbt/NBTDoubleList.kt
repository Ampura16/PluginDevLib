package top.brmc.devlib.remain.nbt

import java.lang.reflect.Constructor
import java.lang.reflect.InvocationTargetException

/**
 * NBTList 的 Double 实现
 *
 * @author tr7zw
 */
open class NBTDoubleList constructor(owner: NBTCompound, name: String, type: NBTType, list: Any) :
    NBTList<Double?>(owner, name, type, list) {
    protected override fun asTag(`object`: Double?): Any {
        try {
            val con: Constructor<*> =
                ClassWrapper.NMS_NBTTAGDOUBLE.getClazz()!!.getDeclaredConstructor(Double::class.javaPrimitiveType!!)
            con.setAccessible(true)
            return con.newInstance(`object`)
        } catch (e: InstantiationException) {
            throw NbtApiException("Error while wrapping the Object " + `object` + " to it's NMS object!", e)
        } catch (e: IllegalAccessException) {
            throw NbtApiException("Error while wrapping the Object " + `object` + " to it's NMS object!", e)
        } catch (e: IllegalArgumentException) {
            throw NbtApiException("Error while wrapping the Object " + `object` + " to it's NMS object!", e)
        } catch (e: InvocationTargetException) {
            throw NbtApiException("Error while wrapping the Object " + `object` + " to it's NMS object!", e)
        } catch (e: NoSuchMethodException) {
            throw NbtApiException("Error while wrapping the Object " + `object` + " to it's NMS object!", e)
        } catch (e: SecurityException) {
            throw NbtApiException("Error while wrapping the Object " + `object` + " to it's NMS object!", e)
        }
    }

    override fun get(index: Int): Double {
        try {
            val obj: Any = ReflectionMethod.LIST_GET.run(this.listObject, index)
            return obj.toString().toDouble()
        } catch (nf: NumberFormatException) {
            return 0.0
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        }
    }
}
