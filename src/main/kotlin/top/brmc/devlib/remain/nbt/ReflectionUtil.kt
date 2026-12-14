package top.brmc.devlib.remain.nbt

import java.lang.reflect.Field

internal object ReflectionUtil {
    @JvmStatic
    fun getMappedField(clazz: Class<*>, mapping: String): Field {
        val mojmapName: String = mapping.split("#")[1]
        try {
            return clazz.getField(mojmapName)
        } catch (e: NoSuchFieldException) {
            // not Mojamp, try remapped
        } catch (e: SecurityException) {
        }
        try {
            return clazz.getDeclaredField(MojangToMapping.getMapping().get(mapping))
        } catch (e: Exception) {
            throw NbtApiException("Unable to find field " + mapping + " in class " + clazz.getName(), e)
        }
    }
}