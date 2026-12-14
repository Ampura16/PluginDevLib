package top.brmc.devlib.remain.nbt

import java.lang.reflect.Constructor
import java.lang.reflect.InvocationTargetException
import java.util.Optional

/**
 * NBTList 的 String 实现
 *
 * @author tr7zw
 */
open class NBTStringList constructor(owner: NBTCompound, name: String, type: NBTType, list: Any) :
    NBTList<String?>(owner, name, type, list) {
    override fun get(index: Int): String? {
        try {
            val ret: Any? = ReflectionMethod.LIST_GET_STRING.run(this.listObject, index)
            if (ret is Optional<*>) return (ret as Optional<String?>).orElse("")
            return ret as String?
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        }
    }

    protected override fun asTag(`object`: String?): Any {
        try {
            val con: Constructor<*> =
                ClassWrapper.NMS_NBTTAGSTRING.getClazz()!!.getDeclaredConstructor(String::class.java)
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
}
