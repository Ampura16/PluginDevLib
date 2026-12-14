package top.brmc.devlib.remain.nbt

import java.lang.reflect.Constructor
import java.lang.reflect.InvocationTargetException

/**
 * NBTList 的 Integer 实现
 *
 * @author tr7zw
 */
open class NBTIntArrayList constructor(owner: NBTCompound, name: String, type: NBTType, list: Any) :
    NBTList<IntArray?>(owner, name, type, list) {
    private val tmpContainer: NBTContainer

    init {
        this.tmpContainer = NBTContainer()
    }

    protected override fun asTag(`object`: IntArray?): Any {
        try {
            val con: Constructor<*> =
                ClassWrapper.NMS_NBTTAGINTARRAY.getClazz()!!.getDeclaredConstructor(IntArray::class.java)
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

    override fun get(index: Int): IntArray? {
        try {
            val obj: Any = ReflectionMethod.LIST_GET.run(this.listObject, index)
            ReflectionMethod.COMPOUND_SET.run(this.tmpContainer.getCompound(), "tmp", obj)
            val `val`: IntArray? = this.tmpContainer.getIntArray("tmp")
            this.tmpContainer.removeKey("tmp")
            return `val`
        } catch (nf: NumberFormatException) {
            return null
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        }
    }
}
