package top.brmc.devlib.model

import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import java.nio.channels.Channels
import java.nio.channels.ReadableByteChannel
import org.bukkit.Bukkit
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 对 Spigot 免费和付费资源执行更新检查的简单类
 */
class SpigotUpdater @JvmOverloads constructor(resourceId: Int, download: Boolean = false) :
    SimpleRunnable() {
    /**
     * 你的插件在 Spigot 上的资源 ID
     */
    private val resourceId: Int

    /**
     * 是否自动将新版本下载到 [Bukkit.getUpdateFolder]？
     */
    private val download: Boolean

    /**
     * 是否发现有可用的新版本？
     */
    private var newVersionAvailable: Boolean = false

    /**
     * 新版本号
     */
    private var newVersion: String = ""

    /**
     * 进服时接收“有新版本”提醒所需的权限。
     */
    private var permission: String = "{plugin_name}.notify.update"

    /**
     * 初始化一个新实例。
     *
     * @param resourceId 插件在 Spigot 页面上的 id。
     * @param download   是否尝试自动下载新版本？
     * 请注意：只能从 Spigot 下载免费资源，不能下载付费资源
     */
    /**
     * 初始化新实例，只检查更新而不下载
     *
     * @param resourceId 插件在 Spigot 页面上的 id
     */
    init {
        this.resourceId = resourceId
        this.download = download
    }

    /**
     * 执行更新检查的主方法。
     */
    override fun run() {
        if (this.resourceId == -1) return
        val currentVersion: String = SimplePlugin.getVersion()
        if (!this.canUpdateFrom(currentVersion)) return
        try {
            var connection: HttpURLConnection =
                URL("https://api.spigotmc.org/legacy/update.php?resource=" + this.resourceId).openConnection() as HttpURLConnection
            connection.setRequestMethod("GET")
            BufferedReader(InputStreamReader(connection.getInputStream())).use { reader ->
                val line: String = reader.readLine() ?: ""
                this.newVersion = line
            }
            if (this.newVersion.isEmpty()) return
            if (this.isNewerVersion(currentVersion, this.newVersion) && this.canUpdateTo(this.newVersion)) {
                this.newVersionAvailable = true
                if (this.download) {
                    val channel: ReadableByteChannel
                    connection =
                        URL("https://api.spiget.org/v2/resources/" + this.resourceId + "/download").openConnection() as HttpURLConnection
                    connection.setRequestProperty("User-Agent", SimplePlugin.getNamed())
                    Valid.checkBoolean(
                        connection.getResponseCode() === 200,
                        "Downloading update for " + SimplePlugin.getNamed() + " returned " + connection.getResponseCode() + ", aborting."
                    )
                    channel = Channels.newChannel(connection.getInputStream())
                    val updateFolder: File = Bukkit.getUpdateFolderFile()
                    FileUtil.createIfNotExists(updateFolder)
                    val destination: File = File(updateFolder, SimplePlugin.getNamed() + "-" + this.newVersion + ".jar")
                    val output: FileOutputStream = FileOutputStream(destination)
                    output.getChannel().transferFrom(channel, 0, Long.MAX_VALUE)
                    output.flush()
                    output.close()
                    Common.log(this.getDownloadMessage())
                } else Common.log(this.getNotifyMessage())
            }
        } catch (ex: UnknownHostException) {
            Common.log("Could not check for update from " + ex.message + ".")
        } catch (ex: IOException) {
            if (ex.message?.startsWith("Server returned HTTP response code: 403") == true) {
            } else  // no permission
                if (ex.message?.startsWith("Server returned HTTP response code:") == true)
                    Common.log("Could not check for update, SpigotMC site appears to be down (or unaccessible): " + ex.message)
                else Common.error(
                    ex,
                    "IOException performing update from SpigotMC.org check for " + SimplePlugin.getNamed()
                )
        } catch (ex: Exception) {
            Common.error(ex, "Unknown error performing update from SpigotMC.org check for " + SimplePlugin.getNamed())
        }
    }

    /**
     * 返回当前版本是否适合作为升级的起点。
     *
     * 默认情况下，如果版本号包含 SNAPSHOT 或 DEV 则不更新。
     *
     * @param currentVersion
     * @return
     */
    protected fun canUpdateFrom(currentVersion: String): Boolean {
        return !currentVersion.contains("SNAPSHOT") && !currentVersion.contains("DEV")
    }

    /**
     * 返回新版本是否适合升级到。
     *
     * 默认情况下，如果版本号包含 SNAPSHOT 或 DEV 则不更新。
     *
     * @param newVersion
     * @return
     */
    protected fun canUpdateTo(newVersion: String): Boolean {
        return !newVersion.contains("SNAPSHOT") && !newVersion.contains("DEV")
    }

    /**
     * 若远程版本高于当前版本则返回 true
     *
     * @param current
     * @param remote
     * @return
     */
    private fun isNewerVersion(current: String, remote: String): Boolean {
        if (remote.contains("-LEGACY")) return false
        var currParts: Array<String> = this.removeTagsInNumber(current).split("\\.").toTypedArray()
        var remoteParts: Array<String> = this.removeTagsInNumber(remote).split("\\.").toTypedArray()
        if (currParts.size != remoteParts.size) {
            val olderIsLonger: Boolean = currParts.size > remoteParts.size
            val modifiedParts: Array<String> =
                Array<String>(if (olderIsLonger) currParts.size else remoteParts.size) { "" }
            for (i in 0..<(if (olderIsLonger) currParts.size else remoteParts.size)) modifiedParts[i] =
                if (olderIsLonger) if (remoteParts.size > i) remoteParts[i] else "0" else if (currParts.size > i) currParts[i] else "0"
            if (olderIsLonger) remoteParts = modifiedParts
            else currParts = modifiedParts
        }
        for (i in currParts.indices) {
            if (Integer.parseInt(currParts[i]) > Integer.parseInt(remoteParts[i])) return false
            if (Integer.parseInt(remoteParts[i]) > Integer.parseInt(currParts[i])) return true
        }
        return false
    }

    /**
     * 去除当前/新版本号中的某些标签（如 -BETA）：按 "-" 拆分版本号，
     * 然后返回第一部分
     *
     * @param raw
     * @return
     */
    protected fun removeTagsInNumber(raw: String): String {
        return raw.split("\\-")[0]
    }

    /**
     * 返回更新提示消息，默认为 [top.brmc.devlib.settings.SimpleLocalization.Update.AVAILABLE]
     *
     * 如需修改此消息，请修改你的本地化文件，并参考 replaceVariables 方法
     *
     * @return
     */
    fun getNotifyMessage(): String {
        return this.replaceVariables(SimpleLocalization.Update.AVAILABLE)
    }

    /**
     * 返回下载成功消息，默认为 [top.brmc.devlib.settings.SimpleLocalization.Update.DOWNLOADED]
     *
     * 如需修改此消息，请修改你的本地化文件，并参考 replaceVariables 方法
     *
     * @return
     */
    fun getDownloadMessage(): String {
        return this.replaceVariables(SimpleLocalization.Update.DOWNLOADED)
    }

    /**
     * 用于替换更新日志/通知/下载完成消息中的变量，
     * 例如 {new}、{current} 和 {plugin_name}
     *
     * @param message
     * @return
     */
    protected fun replaceVariables(message: String): String {
        return message.replace("{resource_id}", this.resourceId.toString() + "")
            .replace("{plugin_name}", SimplePlugin.getNamed()).replace("{new}", this.newVersion)
            .replace("{current}", SimplePlugin.getVersion()).replace("{user_id}", "%%__USER__%%")
    }

    /**
     * 你的插件在 Spigot 上的资源 ID
     */
    fun getResourceId(): Int {
        return this.resourceId
    }

    /**
     * 是否发现有可用的新版本？
     */
    fun isNewVersionAvailable(): Boolean {
        return this.newVersionAvailable
    }

    /**
     * 新版本号
     */
    fun getNewVersion(): String {
        return this.newVersion
    }

    /**
     * 进服时接收“有新版本”提醒所需的权限。
     */
    fun getPermission(): String {
        return this.permission
    }

    /**
     * 进服时接收“有新版本”提醒所需的权限。
     */
    fun setPermission(permission: String) {
        this.permission = permission
    }
}
