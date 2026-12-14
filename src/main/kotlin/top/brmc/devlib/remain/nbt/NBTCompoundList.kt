package top.brmc.devlib.remain.nbt

/**
 * 用于 NBTList 的 [NBTListCompound] 实现
 *
 * @author tr7zw
 */
open class NBTCompoundList constructor(owner: NBTCompound, name: String, type: NBTType, list: Any) :
    NBTList<ReadWriteNBT>(owner, name, type, list), ReadWriteNBTCompoundList {
    /**
     * 在列表末尾添加一个新的 Compound 并返回它。
     *
     * @return 添加的 [NBTListCompound]
     */
    override fun addCompound(): NBTListCompound {
        return this.addCompound(null) as NBTListCompound
    }

    /**
     * 在列表末尾添加该 Compound 的副本并返回它。若传入 null，
     * 则会创建一个新的 Compound
     *
     * @param comp
     * @return
     */
    fun addCompound(comp: NBTCompound?): NBTCompound {
        if (this.getParent().isReadOnly()) throw NbtApiException("Tried setting data in read only mode!")
        try {
            val compound: Any = ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()!!.newInstance()
            if (MinecraftVersion.getVersion()
                    .getVersionId() >= MinecraftVersion.MC1_14_R1.getVersionId()
            ) ReflectionMethod.LIST_ADD.run(this.listObject, this.size, compound)
            else ReflectionMethod.LEGACY_LIST_ADD.run(this.listObject, compound)
            this.getParent().saveCompound()
            val listcomp: NBTListCompound = NBTListCompound(this, compound)
            if (comp != null) listcomp.mergeCompound(comp)
            return listcomp
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        }
    }

    override fun addCompound(comp: ReadableNBT?): ReadWriteNBT? {
        if (comp is NBTCompound) return this.addCompound(comp as NBTCompound)
        return null
    }

    /**
     * 在列表末尾添加一个新的 Compound。
     *
     * @param empty
     * @return 若成功添加 compound 则为 True
     */
    @Deprecated(
// TODO(j2k-postprocess): unmatched @Override before:         """请使用 addCompound！
        """请使用 addCompound！
	  """
    )
    override fun add(empty: ReadWriteNBT): Boolean {
        return this.addCompound(empty) != null
    }

    override fun add(index: Int, element: ReadWriteNBT) {
        if (element != null) throw NbtApiException("You need to pass null! ListCompounds from other lists won't work.")
        if (this.getParent().isReadOnly()) throw NbtApiException("Tried setting data in read only mode!")
        try {
            val compound: Any = ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()!!.newInstance()
            if (MinecraftVersion.getVersion()
                    .getVersionId() >= MinecraftVersion.MC1_14_R1.getVersionId()
            ) ReflectionMethod.LIST_ADD.run(this.listObject, index, compound)
            else ReflectionMethod.LEGACY_LIST_ADD.run(this.listObject, compound)
            super.getParent().saveCompound()
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        }
    }

    override fun get(index: Int): NBTListCompound {
        try {
            val compound: Any = ReflectionMethod.LIST_GET_COMPOUND.run(this.listObject, index)
            return NBTListCompound(this, compound)
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        }
    }

    override fun set(index: Int, element: ReadWriteNBT): NBTListCompound {
        throw NbtApiException("This method doesn't work in the ListCompound context.")
    }

    protected override fun asTag(`object`: ReadWriteNBT): Any? {
        return null
    }
}
