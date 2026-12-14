package top.brmc.devlib.remain.nbt

import java.io.InputStream

/**
 * 独立的 [NBTCompound] 实现。所有数据都只保存在
 * 此对象内部。
 *
 * @author tr7zw
 */
open class NBTContainer : NBTCompound {
    private var nbt: Any? = null
    private var closed: Boolean = false
    private var readOnly: Boolean = false

    /**
     * 创建一个空的独立 NBTCompound
     */
    @Deprecated("请使用 {@link NBT#createNBTObject()}")
    constructor() : super(null, null) {
        this.nbt = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
    }

    /**
     * 接收任意 NMS 复合标签并将其包装
     *
     * @param nbt
     */
    @Deprecated("请使用 NBT.wrapNMSTag")
    constructor(nbt: Any?) : super(null, null) {
        var nbt: Any? = nbt
        if (nbt == null) nbt = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
        if (!ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()!!
                .isAssignableFrom(nbt.javaClass)
        ) throw NbtApiException("The object '" + nbt.javaClass + "' is not a valid NBT-Object!")
        this.nbt = nbt
    }

    /**
     * 读取 NBT 输入流
     *
     * @param inputsteam
     */
    @Deprecated("请使用 NBT.readNBT")
    constructor(inputsteam: InputStream?) : super(null, null) {
        this.nbt = NBTReflectionUtil.readNBT(inputsteam)
    }

    /**
     * 将 NBT 字符串解析为独立的 [NBTCompound]。出错时可能抛出
     * [NbtApiException]。
     *
     * @param nbtString
     */
    @Deprecated("请使用 NBT.parseNBT")
    constructor(nbtString: String?) : super(null, null) {
        if (nbtString == null) throw NullPointerException("The String can't be null!")
        try {
            this.nbt = ReflectionMethod.PARSE_NBT.run(null, nbtString)
        } catch (ex: Exception) {
            throw NbtApiException("Unable to parse Malformed Json!", ex)
        }
    }

    override fun getCompound(): Any? {
        return this.nbt
    }

    override fun setCompound(tag: Any?) {
        this.nbt = tag
    }

    override fun setClosed() {
        this.closed = true
    }

    override fun isClosed(): Boolean {
        return this.closed
    }

    override fun isReadOnly(): Boolean {
        return this.readOnly
    }

    fun setReadOnly(readOnly: Boolean): NBTContainer {
        this.readOnly = true
        return this
    }
}
