package top.brmc.devlib.remain.nbt

import java.io.File
import java.io.IOException

interface NBTFileHandle : ReadWriteNBT {
    /**
     * 将数据保存到文件
     *
     * @throws IOException
     */
    @Throws(IOException::class)
    fun save()

    /**
     * @return 用于存储数据的 File
     */
    fun getFile(): File
}