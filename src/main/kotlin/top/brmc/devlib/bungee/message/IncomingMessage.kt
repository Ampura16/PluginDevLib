package top.brmc.devlib.bungee.message

import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.UUID
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.bungee.BungeeListener
import top.brmc.devlib.bungee.BungeeMessageType
import top.brmc.devlib.collection.SerializedMap
import com.google.common.io.ByteArrayDataInput

/**
 * 代表传入的插件消息。
 *
 * 注意：这里使用标准化的 PluginDevLib 模型，第一个
 * 字符串是服务器名，第二个字符串是
 * 按名称对应的 [BungeeMessageType]（*自动读取*）。
 */
class IncomingMessage(
    listener: BungeeListener,
    senderUid: UUID,
    serverName: String,
    type: BungeeMessageType,
    data: ByteArray,
    input: ByteArrayDataInput,
    stream: ByteArrayInputStream
) : Message(listener, type) {
    /**
     * 要读取的原始字节数组
     */
    private val data: ByteArray

    /**
     * 发送者 UUID
     */
    private val senderUid: UUID

    /**
     * 服务器名
     */
    private val serverName: String

    /**
     * 我们读取数据数组用的输入
     */
    private val input: ByteArrayDataInput

    /**
     * 内部流
     */
    private val stream: ByteArrayInputStream

    /**
     * 从给定数组创建新的传入消息
     *
     * 注意：这里使用标准化的 PluginDevLib 头：
     *
     * 1. 频道名（字符串）（因为我们在 BungeeCord 频道上广播）
     * 2. 发送者 UUID（字符串）
     * 3. 服务器名（字符串）
     * 4. 动作（String 转为 [BungeeMessageType] 枚举）
     *
     * @param listener
     * @param senderUid
     * @param serverName
     * @param type
     * @param data
     * @param input
     * @param stream
     */
    init {
        this.data = data
        this.senderUid = senderUid
        this.serverName = serverName
        this.input = input
        this.stream = stream
    }

    /**
     * 从数据中读取字符串
     *
     * @return
     */
    fun readString(): String {
        this.moveHead(String::class.java)
        return this.input.readUTF()
    }

    /**
     * 从字符串数据中读取 UUID
     *
     * @return
     */
    fun readUUID(): UUID {
        this.moveHead(UUID::class.java)
        return UUID.fromString(this.input.readUTF())
    }

    /**
     * 若为 json 则从字符串数据中读取映射
     *
     * @return
     */
    fun readMap(): SerializedMap? {
        this.moveHead(String::class.java)
        return SerializedMap.fromJson(this.input.readUTF())
    }

    /**
     * 从给定字符串数据中读取枚举值
     *
     * @param T
     * @param typeOf
     * @return
     */
    fun <T : Enum<T>> readEnum(typeOf: Class<T>): T? {
        this.moveHead(typeOf)
        return ReflectionUtil.lookupEnum(typeOf, this.input.readUTF())
    }

    /**
     * 从数据中读取布尔值
     *
     * @return
     */
    fun readBoolean(): Boolean {
        this.moveHead(Boolean::class.java)
        return this.input.readBoolean()
    }

    /**
     * 从数据中读取字节
     *
     * @return
     */
    fun readByte(): Byte {
        this.moveHead(Byte::class.java)
        return this.input.readByte()
    }

    /**
     * 读取剩余字节
     *
     * @return
     */
    fun readBytes(): ByteArray {
        this.moveHead(ByteArray::class.java)
        val array: ByteArray = ByteArray(this.stream.available())
        try {
            this.stream.read(array)
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return array
    }

    /**
     * 从数据中读取双精度数
     *
     * @return
     */
    fun readDouble(): Double {
        this.moveHead(Double::class.java)
        return this.input.readDouble()
    }

    /**
     * 从数据中读取单精度数
     *
     * @return
     */
    fun readFloat(): Float {
        this.moveHead(Float::class.java)
        return this.input.readFloat()
    }

    /**
     * 从数据中读取整数
     *
     * @return
     */
    fun readInt(): Int {
        this.moveHead(Integer::class.java)
        return this.input.readInt()
    }

    /**
     * 从数据中读取长整数
     *
     * @return
     */
    fun readLong(): Long {
        this.moveHead(Long::class.java)
        return this.input.readLong()
    }

    /**
     * 从数据中读取短整数
     *
     * @return
     */
    fun readShort(): Short {
        this.moveHead(Short::class.java)
        return this.input.readShort()
    }

    /**
     * @return
     */
    fun getChannel(): String {
        return this.getListener()!!.getChannel()
    }

    /**
     * 要读取的原始字节数组
     */
    fun getData(): ByteArray {
        return this.data
    }

    /**
     * 发送者 UUID
     */
    fun getSenderUid(): UUID {
        return this.senderUid
    }

    /**
     * 服务器名
     */
    fun getServerName(): String {
        return this.serverName
    }
}
