package top.brmc.devlib.remain.nbt

interface ReadableItemNBT : ReadableNBT {
    /**
     * 若该物品带有 NBT 数据则返回 true。
     *
     * @return 该 ItemStack 是否带有 NBTCompound。
     */
    fun hasNBTData(): Boolean
}
