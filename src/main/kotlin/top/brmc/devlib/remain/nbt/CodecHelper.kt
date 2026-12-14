package top.brmc.devlib.remain.nbt

import java.util.Objects
import java.util.Optional

internal object CodecHelper {
    @JvmStatic
    fun convertItemStackToNbt(itemStack: Any?): Any {
        var result: Any? = null
        try {
            // FIXME caching, this has 0 exception handling
            result = NBTReflectionUtil.itemstack_codec!!.encodeStart(NBTReflectionUtil.nbtRegistryOps!!, itemStack)
            Objects.requireNonNull(result)
            return (result!!.javaClass.getMethod("result").invoke(result) as Optional<Any>).get()
        } catch (e: Exception) {
            throw NbtApiException("Failed to convert ItemStack to NBT. " + result + " " + itemStack, e)
        }
    }

    @JvmStatic
    fun convertNbtToItemStack(nbt: Any?): Any {
        var result: Any? = null
        try {
            // FIXME caching, this has 0 exception handling
            result = NBTReflectionUtil.itemstack_codec!!.parse(NBTReflectionUtil.nbtRegistryOps!!, nbt)
            Objects.requireNonNull(result)
            return (result!!.javaClass.getMethod("result").invoke(result) as Optional<Any>).get()
        } catch (e: Exception) {
            throw NbtApiException("Failed to convert NBT to ItemStack. " + result + " " + nbt, e)
        }
    }
}
