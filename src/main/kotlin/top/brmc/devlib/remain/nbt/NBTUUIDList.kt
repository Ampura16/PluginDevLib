package top.brmc.devlib.remain.nbt

import java.lang.reflect.Constructor
import java.lang.reflect.InvocationTargetException
import java.util.UUID

/**
 * NBTList 的 UUID 实现
 *
 * @author tr7zw
 */
open class NBTUUIDList constructor(owner: NBTCompound, name: String, type: NBTType, list: Any) :
    NBTList<UUID?>(owner, name, type, list) {
    private val tmpContainer: NBTContainer

    init {
        this.tmpContainer = NBTContainer()
    }

    protected override fun asTag(`object`: UUID?): Any {
        try {
            val con: Constructor<*> =
                ClassWrapper.NMS_NBTTAGINTARRAY.getClazz()!!.getDeclaredConstructor(IntArray::class.java)
            con.setAccessible(true)
            return con.newInstance(uuidToIntArray(`object`!!))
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

    override fun get(index: Int): UUID? {
        try {
            val obj: Any = ReflectionMethod.LIST_GET.run(this.listObject, index)
            ReflectionMethod.COMPOUND_SET.run(this.tmpContainer.getCompound(), "tmp", obj)
            val `val`: IntArray? = this.tmpContainer.getIntArray("tmp")
            this.tmpContainer.removeKey("tmp")
            return uuidFromIntArray(`val`!!)
        } catch (nf: NumberFormatException) {
            return null
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        }
    }

    companion object {
        @JvmStatic
        fun uuidFromIntArray(`is`: IntArray): UUID {
            return UUID(
                `is`[0].toLong() shl 32 or (`is`[1].toLong() and 4294967295L),
                `is`[2].toLong() shl 32 or (`is`[3].toLong() and 4294967295L)
            )
        }

        @JvmStatic
        fun uuidToIntArray(uUID: UUID): IntArray {
            val l: Long = uUID.getMostSignificantBits()
            val m: Long = uUID.getLeastSignificantBits()
            return leastMostToIntArray(l, m)
        }

        private fun leastMostToIntArray(l: Long, m: Long): IntArray {
            return intArrayOf((l shr 32).toInt(), l.toInt(), (m shr 32).toInt(), m.toInt())
        }
    }
}
