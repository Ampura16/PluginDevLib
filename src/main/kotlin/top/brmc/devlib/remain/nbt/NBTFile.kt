package top.brmc.devlib.remain.nbt

import java.io.File
import java.io.IOException
import java.nio.file.Files

/**
 * 由 [File] 支持的 [NBTCompound] 实现
 *
 * @author tr7zw
 */
open class NBTFile @Deprecated("请使用 NBT.getFileHandle(file)") @Throws(IOException::class) constructor(file: File) :
    NBTCompound(null, null), NBTFileHandle {
    private val file: File
    private var nbt: Any? = null

    /**
     * 创建一个使用 file 参数存储数据的 NBTFile。如果该文件
     * 已存在，则会加载其中的数据。
     *
     * @param file
     * @throws IOException
     */
    init {
        if (file == null) throw NullPointerException("File can't be null!")
        this.file = file
        if (file.exists()) this.nbt = NBTReflectionUtil.readNBT(Files.newInputStream(file.toPath()))
        else {
            this.nbt = ObjectCreator.NMS_NBTTAGCOMPOUND.getInstance()
            this.save()
        }
    }

    /**
     * 将数据保存到文件
     *
     * @throws IOException
     */
    @Throws(IOException::class)
    override fun save() {
        try {
            this.getWriteLock().lock()
            saveTo(this.file, this)
        } finally {
            this.getWriteLock().unlock()
        }
    }

    /**
     * @return 用于存储数据的 File
     */
    override fun getFile(): File {
        return this.file
    }

    override fun getCompound(): Any? {
        return this.nbt
    }

    override fun setCompound(compound: Any?) {
        this.nbt = compound
    }

    companion object {
        /**
         * 从给定文件读取 NBT 数据。
         *
         * 文件不存在时返回空的 NBTContainer。
         *
         * @param file 要读取的文件
         * @return 保存文件 nbt 数据的 NBTCompound
         * @throws IOException 异常
         */
        @Deprecated("请使用 NBT.readFile(file)")
        @Throws(IOException::class)
        @JvmStatic
        fun readFrom(file: File): NBTCompound {
            if (!file.exists()) return NBTContainer()
            return NBTContainer(NBTReflectionUtil.readNBT(Files.newInputStream(file.toPath())))
        }

        /**
         * 将 NBT 数据保存到给定文件。
         *
         * 如果文件已存在，将被完全覆盖。
         *
         * @param file 文件
         * @param nbt  NBT 数据
         * @throws IOException 异常
         */
        @Deprecated("请使用 NBT.writeFile(file, nbt)")
        @Throws(IOException::class)
        @JvmStatic
        fun saveTo(file: File, nbt: NBTCompound) {
            if (!file.exists()) {
                file.getParentFile().mkdirs()
                if (!file.createNewFile()) throw IOException("Unable to create file at " + file.getAbsolutePath())
            }
            nbt.writeCompound(Files.newOutputStream(file.toPath()))
        }
    }
}
