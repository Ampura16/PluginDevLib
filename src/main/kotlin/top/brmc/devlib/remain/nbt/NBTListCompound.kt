package top.brmc.devlib.remain.nbt

/**
 * 用于 [NBTCompoundList] 内部的 [NBTCompound] 精简版。
 * 此复合标签实现不支持进一步的子复合标签和列表。
 * 此类将来可能会发生变化
 *
 * @author tr7zw
 */
open class NBTListCompound constructor(parent: NBTList<*>, obj: Any) : NBTCompound(null, null) {
    private val owner: NBTList<*>
    private var compound: Any?

    init {
        this.owner = parent
        this.compound = obj
    }

    fun getListParent(): NBTList<*> {
        return this.owner
    }

    override fun isClosed(): Boolean {
        return this.owner.getParent().isClosed()
    }

    override fun isReadOnly(): Boolean {
        return this.owner.getParent().isReadOnly()
    }

    override fun getCompound(): Any? {
        if (this.isClosed()) throw NbtApiException("Tried using closed NBT data!")
        return this.compound
    }

    override fun setCompound(compound: Any?) {
        if (this.isClosed()) throw NbtApiException("Tried using closed NBT data!")
        if (this.isReadOnly()) throw NbtApiException("Tried setting data in read only mode!")
        this.compound = compound
    }

    override fun saveCompound() {
        this.owner.save()
    }
}
