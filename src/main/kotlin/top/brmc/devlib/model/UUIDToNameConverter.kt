package top.brmc.devlib.model

import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Callable
import com.google.gson.Gson
import com.google.gson.JsonObject

/**
 * 连接 Mojang 服务器、根据给定 UUID 获取玩家名称的
 * 工具类
 */
class UUIDToNameConverter(uuid: UUID) : Callable<String> {
    /**
     * JSON 解析库
     */
    private val gson: Gson = Gson()

    /**
     * 要转换为名称的 UUID
     */
    private val uuid: UUID

    /**
     * 尝试连接 Mojang 服务器，根据玩家的唯一 ID
     * 获取其当前用户名
     *
     * 在主线程上运行
     */
    @Throws(Exception::class)
    override fun call(): String {
        val connection: HttpURLConnection = URL(
            PROFILE_URL + this.uuid.toString().replace("-", "")
        ).openConnection() as HttpURLConnection
        val response: JsonObject =
            this.gson.fromJson(InputStreamReader(connection.getInputStream()), JsonObject::class.java)
        val name: String = response.get("name").getAsString()
        if (name == null) return ""
        val cause: String = response.get("cause").getAsString()
        val errorMessage: String = response.get("errorMessage").getAsString()
        if (cause != null && cause.length > 0) throw IllegalStateException(errorMessage)
        return name
    }

    init {
        this.uuid = uuid
    }

    companion object {
        /**
         * 要连接的 URL
         */
        private val PROFILE_URL: String = "https://sessionserver.mojang.com/session/minecraft/profile/"
    }
}
