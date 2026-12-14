package top.brmc.devlib.bungee.message

import java.util.ArrayList
import java.util.UUID
import top.brmc.devlib.Valid
import top.brmc.devlib.bungee.BungeeListener
import top.brmc.devlib.bungee.BungeeMessageType
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.ConfigSerializable
import top.brmc.devlib.plugin.SimplePlugin
import com.google.common.io.ByteArrayDataOutput
import com.google.common.io.ByteStreams

/**
 * 注意：这里使用标准化的 PluginDevLib 模型，第一个
 * 字符串是服务器名，第二个字符串是
 * 按名称对应的 [BungeeMessageType]（*自动写入*）。
 */
class OutgoingMessage
/**
 * 创建新的传出消息，见本类头部
 *
 * @param listener
 * @param action
 */
    (listener: BungeeListener?, action: BungeeMessageType) : Message(listener, action) {
    /**
     * 写入消息的待处理队列
     */
    private val queue: MutableList<Any> = ArrayList()

    /**
     * 创建新的传出消息，见本类头部
     *
     * @param action
     */
    constructor(action: BungeeMessageType) : this(SimplePlugin.getInstance().getBungeeCord(), action)

    /**
     * 向消息写入兼容对象
     *
     * @param map
     */
    fun write(map: ConfigSerializable) {
        this.write(map.serialize().toJson(), String::class.java)
    }

    /**
     * 向消息写入映射
     *
     * @param map
     */
    fun writeMap(map: SerializedMap) {
        this.write(map.toJson(), String::class.java)
    }

    /**
     * 向消息写入给定字符串
     *
     * @param messages
     */
    fun writeString(vararg messages: String) {
        for (message in messages) this.write(message, String::class.java)
    }

    /**
     * 向消息写入布尔值
     *
     * @param bool
     */
    fun writeBoolean(bool: Boolean) {
        this.write(bool, Boolean::class.java)
    }

    /**
     * 向消息写入字节
     *
     * @param number
     */
    fun writeByte(number: Byte) {
        this.write(number, Byte::class.java)
    }

    /**
     * 向消息写入双精度数
     *
     * @param number
     */
    fun writeDouble(number: Double) {
        this.write(number, Double::class.java)
    }

    /**
     * 向消息写入单精度数
     *
     * @param number
     */
    fun writeFloat(number: Float) {
        this.write(number, Float::class.java)
    }

    /**
     * 向消息写入整数
     *
     * @param number
     */
    fun writeInt(number: Int) {
        this.write(number, Integer::class.java)
    }

    /**
     * 向消息写入单精度数
     *
     * @param number
     */
    fun writeLong(number: Long) {
        this.write(number, Long::class.java)
    }

    /**
     * 向消息写入短整数
     *
     * @param number
     */
    fun writeShort(number: Short) {
        this.write(number, Short::class.java)
    }

    /**
     * 向消息写入 UUID
     *
     * @param uuid
     */
    fun writeUUID(uuid: UUID) {
        this.write(uuid, UUID::class.java)
    }

    /**
     * 向消息写入给定类型的对象
     *
     * 我们移动头指针，确保写入安全，依据
     * [BungeeMessageType.getContent] 的长度和
     * 给定位置的数据类型
     *
     * @param object
     * @param typeOf
     */
    private fun write(`object`: Any, typeOf: Class<*>) {
        Valid.checkNotNull(`object`, "Added object must not be null!")

        this.moveHead(typeOf)
        this.queue.add(`object`)
    }

    /**
     * 基于队列，
     * 为字节数组数据输出委托写方法
     *
     * @param serverName
     * @return
     */
    fun getData(serverName: String): ByteArray {
        val out: ByteArrayDataOutput = ByteStreams.newDataOutput()

        // -----------------------------------------------------------------
        // We are automatically writing the first two strings assuming the
        // first is the senders server name and the second is the action
        // -----------------------------------------------------------------
        out.writeUTF(this.getListener()!!.getChannel())
        out.writeUTF(UUID.fromString("00000000-0000-0000-0000-000000000000").toString())
        out.writeUTF(serverName)
        out.writeUTF(this.getAction<BungeeMessageType>().name())

        for (`object` in this.queue) if (`object` is String) out.writeUTF(`object` as String)
        else if (`object` is Boolean) out.writeBoolean(`object` as Boolean)
        else if (`object` is Byte) out.writeByte((`object` as Byte).toInt())
        else if (`object` is Double) out.writeDouble(`object` as Double)
        else if (`object` is Float) out.writeFloat(`object` as Float)
        else if (`object` is Integer) out.writeInt((`object` as Integer).toInt())
        else if (`object` is Long) out.writeLong(`object` as Long)
        else if (`object` is Short) out.writeShort((`object` as Short).toInt())
        else if (`object` is ByteArray) out.write(`object` as ByteArray)
        else if (`object` is UUID) out.writeUTF(`object`.toString())
        else throw FoException(
            "Unsupported write of " + `object`.javaClass
                .getSimpleName() + " to channel " + this.getChannel() + " with action " + this.getAction<BungeeMessageType>().toString()
        )

        return out.toByteArray()
    }

    /**
     * @return
     */
    protected fun getChannel(): String {
        return this.getListener()!!.getChannel()
    }
}
