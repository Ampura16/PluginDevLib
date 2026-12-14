package top.brmc.devlib.remain.nbt

import java.util.HashMap

interface NBTProxy {
    fun init() {
    }

    fun getCasing(): Casing {
        return Casing.PascalCase
    }

    fun <T> getHandler(clazz: Class<T>): NBTHandler<T> {
        return handlers.get(clazz) as NBTHandler<T>
    }

    fun getHandlers(): MutableCollection<NBTHandler<Any>> {
        return handlers.values
    }

    fun <T> registerHandler(clazz: Class<T>, handler: NBTHandler<T>) {
        handlers.put(clazz, handler as NBTHandler<Any>)
    }

    companion object {
        @JvmField
        val handlers: MutableMap<Class<*>, NBTHandler<Any>> = HashMap()
    }
}
