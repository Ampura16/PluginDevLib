package top.brmc.devlib.remain.nbt

interface NBTHandler<T> {
    fun fuzzyMatch(obj: Any?): Boolean {
        return false
    }

    fun set(nbt: ReadWriteNBT, key: String, value: T)

    fun get(nbt: ReadableNBT, key: String): T?
}
