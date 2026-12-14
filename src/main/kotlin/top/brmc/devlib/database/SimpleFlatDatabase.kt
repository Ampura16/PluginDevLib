package top.brmc.devlib.database

import java.sql.ResultSet
import java.sql.SQLException
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.Common
import top.brmc.devlib.MathUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.debug.LagCatcher
import top.brmc.devlib.settings.SimpleSettings

/**
 * 表示一个简单数据库，其中的值被扁平化并按
 * [UUID] 存储。
 *
 * 表结构如下：
 *
 * UUID varchar(64) | Name text       | Data text      | Updated bigint
 * ------------------------------------------------------------
 * 玩家的 uuid      | 最后已知名称    | {json 数据}    | 最后一次调用保存的日期
 *
 * 我们使用 JSON 将这些值扁平化，并提供 onLoad 和 onSave 便捷方法
 * 供你覆盖，让你可以轻松地向 MySQL 保存/加载数据。
 *
 * 另请参见 getExpirationDays()，默认会移除最近 90 天内
 * 未被访问的值。
 *
 * 如需限制更少的方案，请参见 [SimpleDatabase]，不过你需要
 * 自行执行查询并实现自己的表结构，这需要具备 MySQL
 * 命令语法知识。
 *
 * @param T 用于加载/保存条目的模型，例如你的玩家缓存
 */
abstract class SimpleFlatDatabase<T> : SimpleDatabase() {
    /**
     * 内部标记，用于防止死锁，使我们不会在
     * [load] 或 [save] 方法中再发起其他查询
     */
    private var isQuerying: Boolean = false

    /**
     * 若表不存在则创建
     *
     * 如需覆盖此行为，请覆盖 [onConnectFinish]
     */
    protected override fun onConnected() {
        Valid.checkBoolean(this.hasVariable("table"), "Please call addVariable in the constructor of your " + this)
        // First, see if the database exists, create it if not
        this.update("CREATE TABLE IF NOT EXISTS {table}(UUID varchar(64), Name text, Data text, Updated bigint, PRIMARY KEY (`UUID`))")
        // Remove entries that have not been updated in the last X days
        this.removeOldEntries()
        // Call any hooks
        this.onConnectFinish()
    }

    /**
     * 你可以覆盖此方法，在连接建立、
     * 表创建及清理（[removeOldEntries]）之后运行代码
     */
    protected open fun onConnectFinish() {
    }

    /*
	 * Remove entries that have not been updated (called {@link #save(Identifiable)} method) for the
	 * last given X amount of days
	 */
    private fun removeOldEntries() {
        val threshold: Long = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(this.getExpirationDays().toLong())
        this.update("DELETE FROM {table} WHERE Updated < " + threshold + "")
    }

    /**
     * 调用保存方法时，我们会把最后更新时间写入条目。
     * 插件加载时，可以移除在给定天数内未被保存/更新的
     * 条目。
     *
     * 默认：90 天
     *
     * @return
     */
    protected open fun getExpirationDays(): Int {
        return 90
    }

    /**
     * 加载给定唯一 ID 及其缓存的数据
     *
     * @param player
     * @param cache
     */
    fun load(player: Player, cache: T?) {
        this.load(player.getUniqueId(), cache, null)
    }

    /**
     * 加载给定唯一 ID 及其缓存的数据
     *
     * @param player
     * @param cache
     * @param runAfterLoad 在主线程上同步执行的回调
     */
    fun load(player: Player, cache: T?, runAfterLoad: Runnable?) {
        this.load(player.getUniqueId(), cache, runAfterLoad)
    }

    /**
     * 加载给定唯一 ID 及其缓存的数据
     *
     * @param uuid
     * @param cache
     */
    fun load(uuid: UUID?, cache: T?) {
        this.load(uuid, cache, null)
    }

    /**
     * 异步加载给定唯一 ID 及其缓存的数据。
     *
     * @param uuid
     * @param cache
     * @param runAfterLoad 在主线程上同步执行的回调
     */
    fun load(uuid: UUID?, cache: T?, runAfterLoad: Runnable?) {
        if (!this.isLoaded() || this.isQuerying) return
        LagCatcher.start("mysql")
        this.isQuerying = true
        Debugger.debug("mysql", "---------------- MySQL - Loading data for " + uuid)
        Common.runAsync({
            try {
                val resultSet: ResultSet = this.query("SELECT * FROM {table} WHERE UUID=\'" + uuid + "\'") ?: throw NullPointerException()
                val dataRaw: String = if (resultSet.next()) resultSet.getString("Data") else "{}"
                Debugger.debug("mysql", "JSON: " + dataRaw)
                Common.runLater({
                    try {
                        val data: SerializedMap? = SerializedMap.fromJson(dataRaw)
                        Debugger.debug("mysql", "Deserialized data: " + data)
                        // Call the user specified load method
                        this.onLoad(data, cache)
                        // Invoke sync callback when load finish
                        if (runAfterLoad != null) runAfterLoad.run()
                    } catch (t: Throwable) {
                        Common.error(
                            t,
                            "Failed to parse loaded data from MySQL!",
                            "UUID: " + uuid,
                            "Raw data: " + dataRaw,
                            "Error: %error"
                        )
                    }
                })
            } catch (t: Throwable) {
                Common.error(t, "Failed to load data from MySQL!", "UUID: " + uuid, "Error: %error")
            } finally {
                this.isQuerying = false
                this.logPerformance("loading")
            }
        })
    }

    /**
     * 你用于加载给定唯一 ID 及其缓存数据的方法
     *
     * @param map  由数据库中存储的 JSON 数组
     * 自动转换而来的映射
     * @param data 你要填充的数据
     */
    protected abstract fun onLoad(map: SerializedMap?, data: T?)

    /**
     * 保存给定名称、唯一 ID 及其缓存的数据
     *
     * 如果 onSave 返回空数据，我们会删除该行
     *
     * @param player
     * @param cache
     */
    fun save(player: Player, cache: T?) {
        this.save(player.getName(), player.getUniqueId(), cache)
    }

    /**
     * 保存给定名称、唯一 ID 及其缓存的数据
     *
     * 如果 onSave 返回空数据，我们会删除该行
     *
     * @param name
     * @param uuid
     * @param cache
     */
    fun save(name: String?, uuid: UUID, cache: T?) {
        this.save(name, uuid, cache, null)
    }

    /**
     * 保存给定名称、唯一 ID 及其缓存的数据
     *
     * 如果 onSave 返回空数据，我们会删除该行
     *
     * @param player
     * @param cache
     * @param runAfterSave 保存完成后执行的同步回调
     */
    fun save(player: Player, cache: T?, runAfterSave: Runnable?) {
        this.save(player.getName(), player.getUniqueId(), cache, runAfterSave)
    }

    /**
     * 异步保存给定名称、唯一 ID 及其缓存的数据。
     *
     * 如果 onSave 返回空数据，我们会删除该行
     *
     * @param name
     * @param uuid
     * @param cache
     * @param runAfterSave 保存完成后执行的同步回调
     */
    fun save(name: String?, uuid: UUID, cache: T?, runAfterSave: Runnable?) {
        if (!this.isLoaded() || this.isQuerying) return
        LagCatcher.start("mysql")
        this.isQuerying = true
        // Save using the user configured save method
        val data: SerializedMap? = this.onSave(cache)
        Debugger.debug("mysql", "---------------- MySQL - Saving data for " + uuid)
        Debugger.debug("mysql", "Raw data: " + data)
        Debugger.debug("mysql", "JSON: " + (if (data == null) "null" else data.toJson()))
        Common.runAsync({
            try {
                // Remove data if empty
                if (data == null || data.isEmpty()) {
                    this.update("DELETE FROM {table} WHERE UUID= \'" + uuid + "\';")
                    if (Debugger.isDebugged("mysql")) Debugger.debug("mysql", "Data was empty, row has been removed.")
                } else if (this.isStored(uuid)) this.update("UPDATE {table} SET Data=\'" + data.toJson() + "\', Updated=\'" + System.currentTimeMillis() + "\' WHERE UUID=\'" + uuid + "\';")
                else this.update("INSERT INTO {table}(UUID, Name, Data, Updated) VALUES (\'" + uuid + "\', \'" + name + "\', \'" + data.toJson() + "\', \'" + System.currentTimeMillis() + "\');")
                if (runAfterSave != null) Common.runLater({ runAfterSave.run() })
            } catch (ex: Throwable) {
                Common.error(ex, "Failed to save data to MySQL!", "UUID: " + uuid, "Error: %error")
            } finally {
                this.isQuerying = false
                this.logPerformance("saving")
            }
        })
    }

    /*
	 * Utility method to finish LagCatcher mysql measure and log
	 * if there was some lag, or if we detected mysql being run
	 * from the main thread.
	 *
	 * @param operation
	 */
    private fun logPerformance(operation: String) {
        val isMainThread: Boolean = Bukkit.isPrimaryThread()
        LagCatcher.end(
            "mysql",
            if (isMainThread) 10 else MathUtil.atLeast(200, SimpleSettings.LAG_THRESHOLD_MILLIS),
            ChatUtil.capitalize(operation) + " data to MySQL took {time} ms" + (if (isMainThread) " - To prevent slowing the server, " + operation + " can be made async (carefully)" else "")
        )
    }

    /*
	 * Checks if the given unique id is stored in the database
	 *
	 * @param uuid
	 * @return
	 * @throws SQLException
	 */
    @Throws(SQLException::class)
    private fun isStored(uuid: UUID): Boolean {
        if (uuid == null) {
            throw NullPointerException("uuid is marked non-null but is null")
        }
        val resultSet: ResultSet? = this.query("SELECT * FROM {table} WHERE UUID= \'" + uuid.toString() + "\'")
        if (resultSet == null) return false
        if (resultSet.next()) return resultSet.getString("UUID") != null
        return false
    }

    /**
     * 你用于保存给定唯一 ID 及其缓存数据的方法
     *
     * 返回空数据表示删除该行
     *
     * @param data
     * @return
     */
    protected abstract fun onSave(data: T?): SerializedMap?
}
