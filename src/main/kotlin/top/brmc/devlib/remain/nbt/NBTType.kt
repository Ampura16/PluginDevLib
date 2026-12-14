package top.brmc.devlib.remain.nbt

/**
 * Minecraft 中所有 NBT 类型的枚举
 *
 * @author tr7zw
 */
enum class NBTType(i: Int, name: String) {
    NBTTagEnd(0, ""),
    NBTTagByte(1, "BYTE"),
    NBTTagShort(2, "SHORT"),
    NBTTagInt(3, "INT"),
    NBTTagLong(4, "LONG"),
    NBTTagFloat(5, "FLOAT"),
    NBTTagDouble(6, "DOUBLE"),
    NBTTagByteArray(7, "BYTE[]"),
    NBTTagString(8, "STRING"),
    NBTTagList(9, "LIST"),
    NBTTagCompound(10, "COMPOUND"),
    NBTTagIntArray(11, "INT[]"),
    NBTTagLongArray(12, "LONG[]");

    private val id: Int
    private val typeName: String

    init {
        this.id = i
        this.typeName = name
    }

    /**
     * @return Minecraft 内部使用的 Id
     */
    fun getId(): Int {
        return this.id
    }

    /**
     * @return NBTType 的名称
     */
    fun getName(): String {
        return this.typeName
    }

    companion object {
        /**
         * @param id Minecraft 内部 id
         * @return 表示该 id 的枚举，无效 id 返回 NBTTagEnd
         */
        @JvmStatic
        fun valueOf(id: Int): NBTType {
            for (t in entries) if (t.getId() == id) return t
            return NBTTagEnd
        }

        @JvmStatic
        fun fromName(name: String?): NBTType {
            for (t in entries) if (t.getName().equals(name)) return t
            return NBTTagEnd
        }
    }
}
