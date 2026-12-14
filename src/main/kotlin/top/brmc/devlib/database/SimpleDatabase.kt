package top.brmc.devlib.database

import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.sql.Array
import java.sql.Connection
import java.sql.Date
import java.sql.DriverManager
import java.sql.Ref
import java.sql.ResultSet
import java.sql.RowId
import java.sql.SQLException
import java.sql.SQLSyntaxErrorException
import java.sql.Statement
import java.sql.Time
import java.sql.Timestamp
import java.util.ArrayList
import java.util.UUID
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.SerializeUtil.Mode
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.collection.StrictMap
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.ConfigSerializable
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain
import java.sql.PreparedStatement

/**
 * 表示一个简单的 MySQL 数据库
 *
 * 执行查询之前，请确保已调用 connect() 方法。
 *
 * 你也可以覆盖 onConnected()，在连接建立后
 * 运行你的代码。
 *
 * 要使用此类，你必须了解 MySQL 命令语法！
 */
open class SimpleDatabase {
    /**
     * 已建立的连接，没有则为 null
     */
    private var connection: Connection? = null

    /**
     * 可在 SQL 中通过 {} 语法使用的变量映射
     */
    private val sqlVariables: StrictMap<String, String> = StrictMap()

    /**
     * connect 函数最近一次使用的凭据，从未调用过则为 null
     */
    private var lastCredentials: LastCredentials? = null

    /**
     * 私有标记，表示当前正在连接数据库
     */
    private var connecting: Boolean = false

    /*
	 * Optional Hikari data source (you plugin needs to include com.zaxxer.HikariCP library in its plugin.yml (MC 1.16+ required)
	 */
    private var hikariDataSource: Any? = null

    /*
	 * Is this a SQLite connection?
	 */
    private var isSQLite: Boolean = false

    private fun requireConnection(): Connection {
        return this.connection ?: throw NullPointerException()
    }

    // --------------------------------------------------------------------
    // Connecting
    // --------------------------------------------------------------------
    /**
     * 尝试建立新的数据库连接
     *
     * @param host
     * @param port
     * @param database
     * @param user
     * @param password
     */
    fun connect(host: String?, port: Int, database: String?, user: String?, password: String?) {
        this.connect(host, port, database, user, password, null)
    }

    /**
     * 尝试建立新的数据库连接，
     * 之后可以在 SQL 中使用 {table}，它会被替换为你的表名
     *
     * @param host
     * @param port
     * @param database
     * @param user
     * @param password
     * @param table
     */
    fun connect(host: String?, port: Int, database: String?, user: String?, password: String?, table: String?) {
        this.connect(host, port, database, user, password, table, true)
    }

    /**
     * 尝试建立新的数据库连接，
     * 之后可以在 SQL 中使用 {table}，它会被替换为你的表名
     *
     * @param host
     * @param port
     * @param database
     * @param user
     * @param password
     * @param table
     * @param autoReconnect
     */
    fun connect(
        host: String?,
        port: Int,
        database: String?,
        user: String?,
        password: String?,
        table: String?,
        autoReconnect: Boolean
    ) {
        this.connect(
            "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=false&useUnicode=yes&characterEncoding=UTF-8&autoReconnect=" + autoReconnect,
            user,
            password,
            table
        )
    }

    /**
     * 连接到数据库。
     *
     * 警告：要求数据库类型既不需要用户名也不需要密码！
     *
     * @param url
     */
    fun connect(url: String) {
        this.connect(url, null, null)
    }

    /**
     * 连接到数据库
     *
     * @param url
     * @param user
     * @param password
     */
    fun connect(url: String, user: String?, password: String?) {
        this.connect(url, user, password, null)
    }

    /**
     * 连接到数据库，
     * 之后可以在 SQL 中使用 {table}，它会被替换为你的表名*
     *
     * @param url
     * @param user
     * @param password
     * @param table
     */
    fun connect(url: String, user: String?, password: String?, table: String?) {
        try {
            this.connecting = true
            val librariesWontWork: Boolean = Remain.getJavaVersion() >= 15 && MinecraftVersion.olderThan(V.v1_16)
            val prefixMessage: String =
                if (librariesWontWork) "" else " You might need to use Java 8 or update your Minecraft to 1.16 or higher because using legacy Minecraft with new Java is limited."
            if (url.startsWith("jdbc:sqlite")) {
                if (!ReflectionUtil.isClassAvailable("org.sqlite.JDBC")) throw FoException("SQLite driver is not available. Alert plugin author to add org.xerial:sqlite-jdbc onto the plugin\'s library in plugin.yml" + prefixMessage)
                Class.forName("org.sqlite.JDBC")
                val urlHeadless: String = url.replace("jdbc:sqlite://", "")
                if (urlHeadless.split("\\.").size === 2 && !urlHeadless.contains("\\") && !urlHeadless.contains("/")) {
                    val path: String = FileUtil.getFile(urlHeadless).getPath()
                    this.connection = DriverManager.getConnection("jdbc:sqlite:" + path)
                } else this.connection = DriverManager.getConnection(url)
                this.isSQLite = true
            } else if (connectUsingHikari) {
                if (!ReflectionUtil.isClassAvailable("com.zaxxer.hikari.HikariConfig")) throw FoException(
                    "Hikari driver is not available. " + (if (MinecraftVersion.olderThan(
                            V.v1_16
                        ) && Remain.getJavaVersion() >= 9
                    ) "Download LibraryHelper plugin: https://mineacademy.org/libraryhelper to use Hikari." else "Alert plugin author to add com.zaxxer:HikariCP onto the plugin\'s library in plugin.yml" + prefixMessage)
                )
                val hikariConfig: Any = ReflectionUtil.instantiate("com.zaxxer.hikari.HikariConfig")
                if (url.startsWith("jdbc:mysql://")) {
                    if (!ReflectionUtil.isClassAvailable("com.mysql.cj.jdbc.Driver") && !ReflectionUtil.isClassAvailable(
                            "com.mysql.jdbc.Driver"
                        )
                    ) throw FoException("MySQL driver is not available. Alert plugin author to add com.mysql:mysql-connector-j onto the plugin\'s library in plugin.yml" + prefixMessage)
                    try {
                        ReflectionUtil.invoke<Any>("setDriverClassName", hikariConfig, "com.mysql.cj.jdbc.Driver")
                    } catch (t: Throwable) {
                        // Fall back to legacy driver
                        ReflectionUtil.invoke<Any>("setDriverClassName", hikariConfig, "com.mysql.jdbc.Driver")
                    }
                } else if (url.startsWith("jdbc:mariadb://")) {
                    if (!ReflectionUtil.isClassAvailable("org.mariadb.jdbc.Driver")) throw FoException("MariaDB driver is not available. Alert plugin author to add org.mariadb.jdbc:mariadb-java-client onto the plugin\'s library in plugin.yml" + prefixMessage)
                    ReflectionUtil.invoke<Any>("setDriverClassName", hikariConfig, "org.mariadb.jdbc.Driver")
                } else throw FoException("Unknown database driver, expected jdbc:mysql or jdbc:mariadb, got: " + url)
                ReflectionUtil.invoke<Any>("setJdbcUrl", hikariConfig, url)
                if (user != null) ReflectionUtil.invoke<Any>("setUsername", hikariConfig, user)
                if (password != null) ReflectionUtil.invoke<Any>("setPassword", hikariConfig, password)
                val dataSourceConst: Constructor<*> =
                    ReflectionUtil.getConstructor("com.zaxxer.hikari.HikariDataSource", hikariConfig.javaClass)
                val hikariSource: Any = ReflectionUtil.instantiate(dataSourceConst, hikariConfig)
                this.hikariDataSource = hikariSource
                val getConnection: Method = hikariSource.javaClass.getDeclaredMethod("getConnection")
                try {
                    this.connection = ReflectionUtil.invoke(getConnection, hikariSource)
                } catch (t: Throwable) {
                    Common.warning("Could not get HikariCP connection, please report this with the information below to github.com/Ampura16/PluginDevLib")
                    Common.warning("Method: " + getConnection)
                    Common.warning("Arguments: " + Common.join(getConnection.getParameters()))
                    t.printStackTrace()
                }
            } else  /*
			 * Check for JDBC Drivers (MariaDB, MySQL or Legacy MySQL)
			 */ {
                if (url.startsWith("jdbc:mariadb://")) {
                    if (!ReflectionUtil.isClassAvailable("org.mariadb.jdbc.Driver")) throw FoException("MariaDB driver is not available. Alert plugin author to add org.mariadb.jdbc:mariadb-java-client onto the plugin\'s library in plugin.yml" + prefixMessage)
                    Class.forName("org.mariadb.jdbc.Driver")
                } else if (url.startsWith("jdbc:mysql://")) {
                    if (!ReflectionUtil.isClassAvailable("com.mysql.cj.jdbc.Driver") && !ReflectionUtil.isClassAvailable(
                            "com.mysql.jdbc.Driver"
                        )
                    ) throw FoException("MySQL driver is not available. Alert plugin author to add com.mysql:mysql-connector-j onto the plugin\'s library in plugin.yml" + prefixMessage)
                    try {
                        Class.forName("com.mysql.cj.jdbc.Driver")
                    } catch (ex: ClassNotFoundException) {
                        Class.forName("com.mysql.jdbc.Driver")
                    }
                }
                this.connection = if (user != null && password != null) DriverManager.getConnection(
                    url,
                    user,
                    password
                ) else DriverManager.getConnection(url)
            }
            this.lastCredentials = this.LastCredentials(url, user, password, table)
            this.onConnected()
        } catch (ex: Exception) {
            if (Common.getOrEmpty(ex.message).contains("No suitable driver found")) Common.logFramed(
                "Failed to look up database driver! If you had database disabled,",
                "then enable it and reload - this is expected.",
                "",
                "You have have access to your server machine, try installing",
                "https://mariadb.com/downloads/connectors/connectors-data-access/",
                "",
                "If this problem persists after a restart, please contact",
                "your hosting provider with the error message below."
            )
            else Common.logFramed("Failed to connect to database", "URL: " + url, "Error: " + ex.message)
            Remain.sneaky(ex)
        } finally {
            this.connecting = false
        }
    }

    /**
     * 尝试使用最近一次已知的凭据进行连接。若未提供凭据
     * （即从未调用过 connect 函数），则安全地失败
     */
    protected fun connectUsingLastCredentials() {
        val credentials = this.lastCredentials ?: return
        this.connect(credentials.url, credentials.user, credentials.password, credentials.table)
    }

    /**
     * 首次建立连接后自动调用
     */
    protected open fun onConnected() {
    }

    // --------------------------------------------------------------------
    // Disconnecting
    // --------------------------------------------------------------------
    /**
     * 尝试关闭结果集（若尚未关闭）
     *
     * @param resultSet
     */
    fun close(resultSet: ResultSet) {
        try {
            if (!resultSet.isClosed()) resultSet.close()
        } catch (e: SQLException) {
            Common.error(e, "Error closing database result set!")
        }
    }

    /**
     * 尝试关闭连接（若不为 null）
     */
    fun close() {
        try {
            this.connection?.close()
            this.hikariDataSource?.let { ReflectionUtil.invoke<Any>("close", it) }
        } catch (e: SQLException) {
            Common.error(e, "Error closing database connection!")
        }
    }

    // --------------------------------------------------------------------
    // Querying
    // --------------------------------------------------------------------
    /**
     * 创建数据库表，在 onConnected 中使用
     *
     * @param creator
     */
    protected fun createTable(creator: TableCreator) {
        synchronized(this.requireConnection()) {
            var columns: String = ""
            for (column in creator.getColumns()) {
                var dataType: String = column.getDataType()!!.lowercase()
                if (this.isSQLite) {
                    if (dataType.equals("datetime") || dataType.equals("longtext")) dataType = "text"
                    else if (dataType.startsWith("varchar")) dataType = "text"
                    else if (dataType.startsWith("bigint")) dataType = "integer"
                    else if (creator.getPrimaryColumn() != null && creator.getPrimaryColumn() == column.getName()) dataType =
                        "INTEGER PRIMARY KEY"
                }
                columns += (if (columns.isEmpty()) "" else ", ") + "`" + column.getName() + "` " + dataType
                if (column.getAutoIncrement() == true) if (this.isSQLite) columns += " AUTOINCREMENT"
                else columns += " NOT NULL AUTO_INCREMENT"
                else if (column.getNotNull() == true) columns += " NOT NULL"
                if (column.getDefaultValue() != null) columns += " DEFAULT " + column.getDefaultValue()
            }
            if (creator.getPrimaryColumn() != null && !this.isSQLite) columns += ", PRIMARY KEY (`" + creator.getPrimaryColumn() + "`)"
            try {
                this.update("CREATE TABLE IF NOT EXISTS `" + creator.getName() + "` (" + columns + ") " + (if (this.isSQLite) "" else "DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_520_ci") + ";")
            } catch (t: Throwable) {
                if (t.toString().contains("Unknown collation")) {
                    Common.log("You need to update your database driver to support utf8mb4_unicode_520_ci collation. We switched to support unicode using 4 bits length because the previous system only supported 3 bits.")
                    Common.log("Some characters such as smiley or Chinese are stored in 4 bits so they would crash the 3-bit database leading to more problems. Most hosting providers have now widely adopted the utf8mb4_unicode_520_ci encoding you seem lacking. Disable database connection or update your driver to fix this.")
                } else throw t
            }
        }
    }

    /**
     * 将给定的列-值对插入 [getTable]
     *
     * @param columsAndValues
     */
    protected fun insert(columsAndValues: SerializedMap) {
        if (columsAndValues == null) {
            throw NullPointerException("columsAndValues is marked non-null but is null")
        }
        this.insert("{table}", columsAndValues)
    }

    /**
     * 将给定的可序列化对象以列-值对形式插入给定表
     *
     * @param T
     * @param table
     * @param serializableObject
     */
    protected fun <T : ConfigSerializable> insert(table: String, serializableObject: T) {
        if (serializableObject == null) {
            throw NullPointerException("serializableObject is marked non-null but is null")
        }
        this.insert(table, serializableObject.serialize())
    }

    /**
     * 将给定的列-值对插入给定表
     *
     * @param table
     * @param columnsAndValues
     */
    protected fun insert(table: String, columnsAndValues: SerializedMap) {
        if (columnsAndValues == null) {
            throw NullPointerException("columnsAndValues is marked non-null but is null")
        }
        synchronized(this.requireConnection()) {
            val columns: String = Common.join(columnsAndValues.keySet())
            val values: String = Common.join(
                columnsAndValues.values(),
                ", ",
                { value ->
                    if (value == null || value.equals("NULL")) "NULL" else (if (value is Number) value.toString() else "\'" + value + "\'")
                })
            val duplicateUpdate: String = Common.join(
                columnsAndValues.entrySet(),
                ", ",
                { entry -> entry.getKey() + "=VALUES(" + entry.getKey() + ")" })
            this.update("INSERT INTO " + this.replaceVariables(table) + " (" + columns + ") VALUES (" + values + ")" + (if (this.isSQLite) "" else " ON DUPLICATE KEY UPDATE " + duplicateUpdate + ";"))
        }
    }

    /**
     * 将批量映射插入 [getTable]
     *
     * @param maps
     */
    protected fun insertBatch(maps: MutableList<SerializedMap>) {
        if (maps == null) {
            throw NullPointerException("maps is marked non-null but is null")
        }
        this.insertBatch("{table}", maps)
    }

    /**
     * 将批量映射插入数据库
     *
     * @param table
     * @param maps
     */
    protected fun insertBatch(table: String, maps: MutableList<SerializedMap>) {
        if (maps == null) {
            throw NullPointerException("maps is marked non-null but is null")
        }
        synchronized(this.requireConnection()) {
            val sqls: MutableList<String> = ArrayList()
            for (map in maps) try {
                val columns: String = Common.join(map.keySet())
                val values: String = Common.join(map.values(), ", ", { value: Any? -> this.parseValue(value) })
                val duplicateUpdate: String =
                    Common.join(map.entrySet(), ", ", { entry -> entry.getKey() + "=VALUES(" + entry.getKey() + ")" })
                val sql: String =
                    "INSERT INTO " + table + " (" + columns + ") VALUES (" + values + ")" + (if (this.isSQLite) "" else " ON DUPLICATE KEY UPDATE " + duplicateUpdate + ";")
                Debugger.debug("mysql", "Inserting batch SQL: " + sql)
                sqls.add(sql)
            } catch (t: Throwable) {
                Common.error(t, "Error inserting batch map: " + map)
            }
            this.batchUpdate(sqls)
        }
    }

    /*
	 * A helper method to insert compatible value to db
	 */
    private fun parseValue(value: Any?): String {
        val serialized: Any? = SerializeUtil.serialize(this.getTableMode(), value)
        return if (value == null || value.equals("NULL")) "NULL" else "\'" + serialized.toString() + "\'"
    }

    /**
     * 尝试执行新的更新查询
     *
     * 请确保先调用 connect()，否则会抛出错误
     *
     * @param sql
     */
    protected fun update(sql: String) {
        var sql: String = sql
        if (!this.connecting) Valid.checkAsync("Updating database must be done async! Call: " + sql)
        synchronized(this.requireConnection()) {
            this.checkEstablished()
            if (!this.isConnected()) this.connectUsingLastCredentials()
            sql = this.replaceVariables(sql)
            Valid.checkBoolean(
                !sql.contains("{table}"),
                "Table not set! Either use connect() method that specifies it or call addVariable(table, \'yourtablename\') in your constructor!"
            )
            Debugger.debug("mysql", "Updating database with: " + sql)
            try {
                this.requireConnection().createStatement().use { statement ->
                    statement.executeUpdate(sql)
                }
            } catch (e: SQLException) {
                this.handleError(e, "Error on updating database with: " + sql)
            }
        }
    }

    /**
     * 列出给定表中的所有行
     *
     * @param table
     * @param consumer
     */
    protected fun selectAll(table: String, consumer: ResultReader) {
        this.select(table, null as String?, consumer)
    }

    /**
     * 列出给定表中符合给定 where 子句的所有行。用法示例：
     *
     * select(table, "PlayerUid = " + player.getUniqueId(), resultSet);
     *
     * 别忘了在 consumer 中用完后关闭连接。
     *
     * @param table
     * @param where
     * @param consumer
     */
    protected fun select(
        table: String,
        where: String?,
        consumer: ResultReader
    ) {
        synchronized(this.requireConnection()) {
            if (!this.isLoaded()) return
            val tableName: String = this.replaceVariables(table)
            try {
                (this.query("SELECT * FROM " + table + (if (where == null) "" else " WHERE " + where)) ?: throw NullPointerException()).use { resultSet ->
                    while (resultSet.next()) try {
                        consumer.accept(SimpleResultSet(tableName, resultSet))
                    } catch (ex: InvalidRowException) {
                    } catch (t: Throwable) {
                        Common.log("Error reading a row from table " + tableName + " where " + (if (where == null) "all" else where) + ", aborting...")
                        t.printStackTrace()
                        break
                    }
                }
            } catch (t: Throwable) {
                Common.error(
                    t,
                    "Error selecting rows from table " + table + " where " + (if (where == null) "all" else where)
                )
            }
        }
    }

    /**
     * 列出给定表中符合给定 where 条件的所有行。用法示例：
     *
     * Map<String></String>, Object> conditions = new HashMap<>();
     *
     * conditions.put("name", "John");
     * conditions.put("age", 30);
     * conditions.put("city", "%New York%");
     *
     * 别忘了在 consumer 中用完后关闭连接。
     *
     * @param table
     * @param where
     * @param consumer
     */
    protected fun select(
        table: String,
        where: MutableMap<String, Any>?,
        consumer: ResultReader
    ) {
        synchronized(this.requireConnection()) {
            if (!this.isLoaded()) return
            val tableName: String = this.replaceVariables(table)
            try {
                (this.query(
                    "SELECT * FROM " + table + " " + buildWhere(
                        where
                    )
                ) ?: throw NullPointerException()).use { resultSet ->
                    while (resultSet.next()) try {
                        consumer.accept(SimpleResultSet(tableName, resultSet))
                    } catch (ex: InvalidRowException) {
                    } catch (t: Throwable) {
                        Common.log("Error reading a row from table " + tableName + " where " + (if (where == null) "all" else where) + ", aborting...")
                        t.printStackTrace()
                        break
                    }
                }
            } catch (t: Throwable) {
                Common.error(
                    t,
                    "Error selecting rows from table " + table + " where " + (if (where == null) "all" else where)
                )
            }
        }
    }

    /**
     * 按键-值条件返回给定表中的行数。
     *
     * 条件示例：count("MyTable", "Player", "kangarko, "Status", "PENDING")
     * 此示例会返回 Player 列等于 kangarko 且 Status 列等于 PENDING 的所有行。
     *
     * @param table
     * @param array
     * @return
     */
    protected fun count(table: String, vararg array: Any?): Int {
        return this.count(table, SerializedMap.ofArray(*array))
    }

    /**
     * 按条件返回给定表中的行数。
     *
     * 条件示例：SerializedMap.ofArray("Player", "kangarko, "Status", "PENDING")
     * 此示例会返回 Player 列等于 kangarko 且 Status 列等于 PENDING 的所有行。
     *
     * @param table
     * @param conditions
     * @return
     */
    protected fun count(table: String, conditions: SerializedMap): Int {
        synchronized(this.requireConnection()) {
            // Convert conditions into SQL syntax
            val conditionsList: MutableSet<String> = Common.convertSet(
                conditions.entrySet(),
                { entry ->
                    entry.key + " = \'" + SerializeUtil.serialize(
                        this.getTableMode(),
                        entry.getValue()
                    ) + "\'"
                })
            // Run the query
            val sql: String =
                "SELECT * FROM " + table + (if (conditionsList.isEmpty()) "" else " WHERE " + conditionsList.joinToString(" AND ")) + ";"
            try {
                (this.query(sql) ?: throw NullPointerException()).use { resultSet ->
                    var count: Int = 0
                    while (resultSet.next()) count++
                    return count
                }
            } catch (ex: SQLException) {
                Common.throwError(
                    ex,
                    "Unable to count rows!",
                    "Table: " + this.replaceVariables(table),
                    "Conditions: " + conditions,
                    "Query: " + sql
                )
            }
            return 0
        }
    }

    /**
     * 尝试执行新的查询
     *
     * 请确保先调用 connect()，否则会抛出错误
     *
     * @param sql
     * @return
     */
    protected fun query(sql: String): ResultSet? {
        var sql: String = sql
        Valid.checkAsync("Sending database query must be called async, command: " + sql)
        synchronized(this.requireConnection()) {
            this.checkEstablished()
            if (!this.isConnected()) this.connectUsingLastCredentials()
            sql = this.replaceVariables(sql)
            Debugger.debug("mysql", "Querying database with: " + sql)
            try {
                val statement: Statement = this.requireConnection().createStatement()
                val resultSet: ResultSet = statement.executeQuery(sql)
                return resultSet
            } catch (ex: SQLException) {
                val message: String? = ex.message
                if (ex is SQLSyntaxErrorException && message != null && message.startsWith("Table") && message.endsWith("doesn\'t exist")) return DummyResultSet()
                this.handleError(ex, "Error on querying database with: " + sql)
            }
            return null
        }
    }

    /**
     * 执行大批量更新
     *
     * @param sqls
     */
    protected fun batchUpdate(sqls: MutableList<String>) {
        if (sqls == null) {
            throw NullPointerException("sqls is marked non-null but is null")
        }
        if (sqls.isEmpty()) return
        synchronized(this.requireConnection()) {
            this.checkEstablished()
            if (!this.isConnected()) this.connectUsingLastCredentials()
            try {
                this.requireConnection().createStatement(
                    if (this.isSQLite) ResultSet.TYPE_FORWARD_ONLY else ResultSet.TYPE_SCROLL_SENSITIVE,
                    if (this.isSQLite) ResultSet.CONCUR_READ_ONLY else ResultSet.CONCUR_UPDATABLE
                ).use { batchStatement ->
                    val processedCount: Int = sqls.size
                    for (sql in sqls) batchStatement.addBatch(this.replaceVariables(sql))
                    if (processedCount > 10000) Common.log("Updating your database (" + processedCount + " entries)... PLEASE BE PATIENT THIS WILL TAKE " + (if (processedCount > 50000) "10-20 MINUTES" else "5-10 MINUTES") + " - If server will print a crash report, ignore it, update will proceed.")
                    // Prevent automatically sending db instructions
                    this.requireConnection().setAutoCommit(false)
                    try {
                        // Execute
                        batchStatement.executeBatch()
                        // This will block the thread
                        this.requireConnection().commit()
                    } catch (t: Throwable) {
                        val errorMessage: MutableList<String> = ArrayList()
                        errorMessage.add("Error executing a batch update with " + sqls.size + " SQLs:")
                        for (sql in sqls) errorMessage.add(sql)
                        Common.error(t, *Common.toArray(errorMessage))
                        // Cancel the task but handle the error upstream
                        throw t
                    }
                }
            } catch (t: Throwable) {
                t.printStackTrace()
            } finally {
                try {
                    this.requireConnection().setAutoCommit(true)
                } catch (ex: SQLException) {
                    ex.printStackTrace()
                }
            }
        }
    }

    /**
     * 尝试返回预编译语句
     *
     * 请确保先调用 connect()，否则会抛出错误
     *
     * @param sql
     * @return
     * @throws SQLException
     */
    @Throws(SQLException::class)
    protected fun prepareStatement(sql: String): PreparedStatement {
        var sql: String = sql
        synchronized(this.requireConnection()) {
            this.checkEstablished()
            if (!this.isConnected()) this.connectUsingLastCredentials()
            sql = this.replaceVariables(sql)
            Debugger.debug("mysql", "Preparing statement: " + sql)
            return this.requireConnection().prepareStatement(sql)
        }
    }

    /**
     * 尝试返回预编译语句
     *
     * 请确保先调用 connect()，否则会抛出错误
     *
     * @param sql
     * @param type
     * @param concurrency
     *
     * @return
     * @throws SQLException
     */
    @Throws(SQLException::class)
    protected fun prepareStatement(sql: String, type: Int, concurrency: Int): PreparedStatement {
        var sql: String = sql
        synchronized(this.requireConnection()) {
            this.checkEstablished()
            if (!this.isConnected()) this.connectUsingLastCredentials()
            sql = this.replaceVariables(sql)
            Debugger.debug("mysql", "Preparing statement: " + sql)
            return this.requireConnection().prepareStatement(sql, type, concurrency)
        }
    }

    /**
     * 连接是否已建立、处于打开状态且有效？
     * 会向数据库发起阻塞式 ping 请求
     *
     * @return 是否已设置连接驱动
     */
    protected fun isConnected(): Boolean {
        if (!this.isLoaded()) return false
        val connection: Connection = this.connection ?: return false
        try {
            if (!connection.isValid(0)) return false
        } catch (err: SQLException) {
        } catch (err: AbstractMethodError) {
        }
        // Pass through silently
        try {
            return !connection.isClosed()
        } catch (ex: SQLException) {
            return false
        }
    }

    /*
	 * Checks if there's a collation-related error and prints warning message for the user to
	 * update his database.
	 */
    private fun handleError(t: Throwable, fallbackMessage: String) {
        if (t.toString().contains("Unknown collation")) {
            Common.log("You need to update your database provider driver. We switched to support unicode using 4 bits length because the previous system only supported 3 bits.")
            Common.log("Some characters such as smiley or Chinese are stored in 4 bits so they would crash the 3-bit database leading to more problems. Most hosting providers have now widely adopted the utf8mb4_unicode_520_ci encoding you seem lacking. Disable database connection or update your driver to fix this.")
        } else if (t.toString().contains("Incorrect string value")) {
            Common.log("Attempted to save unicode letters (e.g. coors) to your database with invalid encoding, see https://stackoverflow.com/a/10959780 and adjust it. MariaDB may cause issues, use MySQL 8.0 for best results.")
            t.printStackTrace()
        } else Common.throwError(t, fallbackMessage)
    }

    // --------------------------------------------------------------------
    // Non-blocking checking
    // --------------------------------------------------------------------
    /**
     * 返回开发者是否足够早地调用了 [addVariable]，
     * 使变量得以注册
     *
     * @param key
     * @return
     */
    fun hasVariable(key: String): Boolean {
        return this.sqlVariables.containsKey(key)
    }

    /**
     * 返回最近一次连接的表，若从未连接则抛出错误
     *
     * @return
     */
    protected fun getTable(): String {
        this.checkEstablished()
        val credentials = this.lastCredentials ?: throw NullPointerException()
        return Common.getOrEmpty(credentials.table)
    }

    /**
     * 检查是否调用过 connect() 函数
     */
    private fun checkEstablished() {
        Valid.checkBoolean(
            this.isLoaded(),
            "Connection was never established, did you call connect() on " + this + "? Use isLoaded() to check."
        )
    }

    /**
     * 若调用过 connect 函数从而已加载驱动，则返回 true
     *
     * @return
     */
    fun isLoaded(): Boolean {
        return this.connection != null
    }

    // --------------------------------------------------------------------
    // Variables
    // --------------------------------------------------------------------
    /**
     * 添加一个可在查询中使用的新变量。
     * 变量名会自动加上 {} 括号。
     *
     * @param name
     * @param value
     */
    protected fun addVariable(name: String, value: String) {
        this.sqlVariables.put(name, value)
    }

    /**
     * 替换 sql 查询中的 {table} 和 [sqlVariables]
     *
     * @param sql
     * @return
     */
    protected fun replaceVariables(sql: String): String {
        var sql: String = sql
        for (entry in this.sqlVariables.entrySet()) sql = sql.replace("{" + entry.getKey() + "}", entry.getValue())
        return sql.replace("{table}", this.getTable())
    }

    /**
     * 获取默认的序列化模式
     *
     * @return
     */
    protected fun getTableMode(): Mode {
        return Mode.YAML
    }

    /**
     * 返回数据库是否为 SQLite
     *
     * @return
     */
    protected fun isSQLite(): Boolean {
        return this.isSQLite
    }

    // --------------------------------------------------------------------
    // Classes
    // --------------------------------------------------------------------
    /**
     * 帮助创建新的数据库表，避免 SQL 语法错误
     */
    class TableCreator(name: String?) {
        /**
         * 表名
         */
        private val name: String?

        /**
         * 表的列
         */
        private val columns: MutableList<TableRow> = ArrayList()

        /**
         * 主键列
         */
        private var primaryColumn: String? = null

        /**
         * 添加一个给定名称和数据类型的新列
         *
         * @param name
         * @param dataType
         * @return
         */
        fun add(name: String, dataType: String?): TableCreator {
            this.columns.add(
                TableRow.builder().name(name).dataType(dataType)
                    .build()
            )
            return this
        }

        /**
         * 添加一个给定名称和数据类型、且为 "NOT NULL" 的新列
         *
         * @param name
         * @param dataType
         * @return
         */
        fun addNotNull(name: String, dataType: String?): TableCreator {
            this.columns.add(
                TableRow.builder().name(name).dataType(dataType)
                    .notNull(true).build()
            )
            return this
        }

        /**
         * 添加一个给定名称和数据类型、且为 "NOT NULL AUTO_INCREMENT" 的新列
         *
         * @param name
         * @param dataType
         * @return
         */
        fun addAutoIncrement(name: String, dataType: String?): TableCreator {
            this.columns.add(
                TableRow.builder().name(name).dataType(dataType)
                    .autoIncrement(true).build()
            )
            return this
        }

        /**
         * 添加一个给定名称和数据类型、且带默认值的新列
         *
         * @param name
         * @param dataType
         * @param def
         * @return
         */
        fun addDefault(
            name: String,
            dataType: String?,
            def: String?
        ): TableCreator {
            this.columns.add(
                TableRow.builder().name(name).dataType(dataType)
                    .defaultValue(def).build()
            )
            return this
        }

        /**
         * 标记哪一列为主键
         *
         * @param primaryColumn
         * @return
         */
        fun setPrimaryColumn(primaryColumn: String?): TableCreator {
            this.primaryColumn = primaryColumn
            return this
        }

        /**
         * 表名
         */
        fun getName(): String? {
            return this.name
        }

        /**
         * 表的列
         */
        fun getColumns(): MutableList<TableRow> {
            return this.columns
        }

        /**
         * 主键列
         */
        fun getPrimaryColumn(): String? {
            return this.primaryColumn
        }

        init {
            this.name = name
        }

        companion object {
            /**
             * 创建新表
             *
             * @param name
             * @return
             */
            @JvmStatic
            fun of(name: String?): TableCreator {
                return TableCreator(name)
            }
        }
    }

    /*
	 * Internal helper to create table rows
	 */
    class TableRow(
        name: String?,
        dataType: String?,
        notNull: Boolean?,
        defaultValue: String?,
        autoIncrement: Boolean?
    ) {
        /**
         * 表的行名
         */
        private val name: String?

        /**
         * 数据类型
         */
        private val dataType: String?

        /**
         * 此行是否为 NOT NULL？
         */
        private val notNull: Boolean?

        /**
         * 此行是否有默认值？
         */
        private val defaultValue: String?

        /**
         * 此行是否为 NOT NULL AUTO_INCREMENT？
         */
        private val autoIncrement: Boolean?

        init {
            this.name = name
            this.dataType = dataType
            this.notNull = notNull
            this.defaultValue = defaultValue
            this.autoIncrement = autoIncrement
        }


        class TableRowBuilder internal constructor() {
            private var name: String? = null
            private var dataType: String? = null
            private var notNull: Boolean? = null
            private var defaultValue: String? = null
            private var autoIncrement: Boolean? = null

            /**
             * 表的行名
             * @return `this`.
             */
            fun name(name: String): TableRowBuilder {
                this.name = name
                return this
            }

            /**
             * 数据类型
             * @return `this`.
             */
            fun dataType(dataType: String?): TableRowBuilder {
                this.dataType = dataType
                return this
            }

            /**
             * 此行是否为 NOT NULL？
             * @return `this`.
             */
            fun notNull(notNull: Boolean?): TableRowBuilder {
                this.notNull = notNull
                return this
            }

            /**
             * 此行是否有默认值？
             * @return `this`.
             */
            fun defaultValue(defaultValue: String?): TableRowBuilder {
                this.defaultValue = defaultValue
                return this
            }

            /**
             * 此行是否为 NOT NULL AUTO_INCREMENT？
             * @return `this`.
             */
            fun autoIncrement(autoIncrement: Boolean?): TableRowBuilder {
                this.autoIncrement = autoIncrement
                return this
            }

            fun build(): TableRow {
                return TableRow(
                    this.name,
                    this.dataType,
                    this.notNull,
                    this.defaultValue,
                    this.autoIncrement
                )
            }

            public override fun toString(): String {
                return "SimpleDatabase.TableRow.TableRowBuilder(name=" + this.name + ", dataType=" + this.dataType + ", notNull=" + this.notNull + ", defaultValue=" + this.defaultValue + ", autoIncrement=" + this.autoIncrement + ")"
            }
        }

        /**
         * 表的行名
         */
        fun getName(): String? {
            return this.name
        }

        /**
         * 数据类型
         */
        fun getDataType(): String? {
            return this.dataType
        }

        /**
         * 此行是否为 NOT NULL？
         */
        fun getNotNull(): Boolean? {
            return this.notNull
        }

        /**
         * 此行是否有默认值？
         */
        fun getDefaultValue(): String? {
            return this.defaultValue
        }

        /**
         * 此行是否为 NOT NULL AUTO_INCREMENT？
         */
        fun getAutoIncrement(): Boolean? {
            return this.autoIncrement
        }

        public override fun equals(o: Any?): Boolean {
            if (o === this) return true
            if (o !is TableRow) return false
            val other: TableRow =
                o as TableRow
            val `this$notNull`: Any? = this.getNotNull()
            val `other$notNull`: Any? = other.getNotNull()
            if (if (`this$notNull` == null) `other$notNull` != null else !`this$notNull`.equals(`other$notNull`)) return false
            val `this$autoIncrement`: Any? = this.getAutoIncrement()
            val `other$autoIncrement`: Any? = other.getAutoIncrement()
            if (if (`this$autoIncrement` == null) `other$autoIncrement` != null else !`this$autoIncrement`.equals(
                    `other$autoIncrement`
                )
            ) return false
            val `this$name`: Any? = this.getName()
            val `other$name`: Any? = other.getName()
            if (if (`this$name` == null) `other$name` != null else !`this$name`.equals(`other$name`)) return false
            val `this$dataType`: Any? = this.getDataType()
            val `other$dataType`: Any? = other.getDataType()
            if (if (`this$dataType` == null) `other$dataType` != null else !`this$dataType`.equals(`other$dataType`)) return false
            val `this$defaultValue`: Any? = this.getDefaultValue()
            val `other$defaultValue`: Any? = other.getDefaultValue()
            if (if (`this$defaultValue` == null) `other$defaultValue` != null else !`this$defaultValue`.equals(
                    `other$defaultValue`
                )
            ) return false
            return true
        }

        public override fun hashCode(): Int {
            val PRIME: Int = 59
            var result: Int = 1
            val `$notNull`: Any? = this.getNotNull()
            result = result * PRIME + (if (`$notNull` == null) 43 else `$notNull`.hashCode())
            val `$autoIncrement`: Any? = this.getAutoIncrement()
            result = result * PRIME + (if (`$autoIncrement` == null) 43 else `$autoIncrement`.hashCode())
            val `$name`: Any? = this.getName()
            result = result * PRIME + (if (`$name` == null) 43 else `$name`.hashCode())
            val `$dataType`: Any? = this.getDataType()
            result = result * PRIME + (if (`$dataType` == null) 43 else `$dataType`.hashCode())
            val `$defaultValue`: Any? = this.getDefaultValue()
            result = result * PRIME + (if (`$defaultValue` == null) 43 else `$defaultValue`.hashCode())
            return result
        }

        public override fun toString(): String {
            return "SimpleDatabase.TableRow(name=" + this.getName() + ", dataType=" + this.getDataType() + ", notNull=" + this.getNotNull() + ", defaultValue=" + this.getDefaultValue() + ", autoIncrement=" + this.getAutoIncrement() + ")"
        }

        companion object {
            @JvmStatic
            fun builder(): TableRowBuilder {
                return TableRowBuilder()
            }
        }
    }


    /**
     * 用于读取结果集的辅助类。（我们不能使用简单的 Consumer，因为它不会
     * 自动捕获异常。）
     */
    protected interface ResultReader {
        /**
         * 读取并处理给定的结果集，我们会替你处理异常
         *
         * @param set
         * @throws SQLException
         */
        @Throws(SQLException::class)
        fun accept(set: SimpleResultSet?)
    }


    private class InvalidRowException : RuntimeException() {
        companion object {
            private const val serialVersionUID: Long = 1L
        }
    }


    class SimpleResultSet internal constructor(tableName: String, delegate: ResultSet) {
        private val tableName: String
        private val delegate: ResultSet

        @Throws(SQLException::class)
        fun next(): Boolean {
            return delegate.next()
        }

        @Throws(SQLException::class)
        fun close() {
            delegate.close()
        }

        @Throws(SQLException::class)
        fun getString(columnIndex: Int): String {
            return Common.getOrEmpty(delegate.getString(columnIndex))
        }

        @Throws(SQLException::class)
        fun getBoolean(columnIndex: Int): Boolean {
            return delegate.getBoolean(columnIndex)
        }

        @Throws(SQLException::class)
        fun getByte(columnIndex: Int): Byte {
            return delegate.getByte(columnIndex)
        }

        @Throws(SQLException::class)
        fun getShort(columnIndex: Int): Short {
            return delegate.getShort(columnIndex)
        }

        @Throws(SQLException::class)
        fun getInt(columnIndex: Int): Int {
            return delegate.getInt(columnIndex)
        }

        @Throws(SQLException::class)
        fun getLong(columnIndex: Int): Long {
            return delegate.getLong(columnIndex)
        }

        @Throws(SQLException::class)
        fun getFloat(columnIndex: Int): Float {
            return delegate.getFloat(columnIndex)
        }

        @Throws(SQLException::class)
        fun getDouble(columnIndex: Int): Double {
            return delegate.getDouble(columnIndex)
        }

        @Throws(SQLException::class)
        fun getDate(columnIndex: Int): Date? {
            return delegate.getDate(columnIndex)
        }

        @Throws(SQLException::class)
        fun getTime(columnIndex: Int): Time? {
            return delegate.getTime(columnIndex)
        }

        @Throws(SQLException::class)
        fun getTimestamp(columnIndex: Int): Timestamp? {
            return delegate.getTimestamp(columnIndex)
        }

        @Throws(SQLException::class)
        fun getObject(columnIndex: Int): Any? {
            return delegate.getObject(columnIndex)
        }

        @Throws(SQLException::class)
        fun <T> getObject(columnIndex: Int, type: Class<T>): T? {
            return delegate.getObject(columnIndex, type)
        }

        @Throws(SQLException::class)
        fun getString(columnLabel: String?): String {
            return Common.getOrEmpty(delegate.getString(columnLabel))
        }

        @Throws(SQLException::class)
        fun getStringStrict(columnLabel: String?): String {
            val value: String = this.getString(columnLabel)
            if (value == null || "".equals(value)) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with null/empty column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
            return value
        }

        @Throws(SQLException::class)
        fun getLocationArrayStrict(columnLabel: String?): IntArray {
            val value: String = this.getString(columnLabel)
            if (value == null || "".equals(value)) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with null/empty column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
            val split: kotlin.Array<String> = value.split(" ").toTypedArray()
            if (split.size != 3) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid location value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
            return intArrayOf(Integer.parseInt(split[0]), Integer.parseInt(split[1]), Integer.parseInt(split[2]))
        }

        @Throws(SQLException::class)
        fun getItemArray(columnLabel: String?): kotlin.Array<ItemStack>? {
            val value: String = this.getString(columnLabel)
            if (value == null || "".equals(value)) return emptyArray<ItemStack>()
            return getItemArrayStrict(columnLabel)
        }

        @Throws(SQLException::class)
        fun getItemArrayStrict(columnLabel: String?): kotlin.Array<ItemStack>? {
            val value: String = this.getString(columnLabel)
            if (value == null || "".equals(value)) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with null/empty column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
            return SerializeUtil.deserialize(Mode.JSON, kotlin.Array<ItemStack>::class.java, value)
        }

        @Throws(SQLException::class)
        fun <T : Enum<T>> getEnum(columnLabel: String?, typeOf: Class<T>): T? {
            val value: String = this.getString(columnLabel)
            if (value != null && !"".equals(value)) {
                val enumValue: T? = ReflectionUtil.lookupEnumSilent(typeOf, value)
                if (enumValue == null) {
                    Common.warning(
                        SimplePlugin.getNamed() + " found invalid row with invalid " + typeOf.getSimpleName() + " enum value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring. Valid values: " + Common.join(
                            typeOf.getEnumConstants(),
                            ", "
                        )
                    )
                    throw InvalidRowException()
                }
                return enumValue
            }
            return null
        }

        @Throws(SQLException::class)
        fun <T : Enum<T>> getEnumStrict(columnLabel: String?, typeOf: Class<T>): T {
            val value: String = this.getStringStrict(columnLabel)
            val enumValue: T? = ReflectionUtil.lookupEnumSilent(typeOf, value)
            if (enumValue == null) {
                Common.warning(
                    SimplePlugin.getNamed() + " found invalid row with invalid " + typeOf.getSimpleName() + " enum value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring. Valid values: " + Common.join(
                        typeOf.getEnumConstants(),
                        ", "
                    )
                )
                throw InvalidRowException()
            }
            return enumValue
        }

        @Throws(SQLException::class)
        fun getBoolean(columnLabel: String?): Boolean {
            return delegate.getBoolean(columnLabel)
        }

        @Throws(SQLException::class)
        fun getBooleanStrict(columnLabel: String?): Boolean {
            val value: String = this.getStringStrict(columnLabel)
            try {
                return java.lang.Boolean.parseBoolean(value)
            } catch (t: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid boolean value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getInt(columnLabel: String?): Int {
            return delegate.getInt(columnLabel)
        }

        @Throws(SQLException::class)
        fun getIntStrict(columnLabel: String?): Int {
            val value: String = this.getStringStrict(columnLabel)
            try {
                return Integer.parseInt(value)
            } catch (t: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid integer value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getLong(columnLabel: String?): Long {
            return delegate.getLong(columnLabel)
        }

        @Throws(SQLException::class)
        fun getLongStrict(columnLabel: String?): Long {
            val value: String = this.getStringStrict(columnLabel)
            try {
                return java.lang.Long.parseLong(value)
            } catch (t: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid long value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getDouble(columnLabel: String?): Double {
            return delegate.getDouble(columnLabel)
        }

        @Throws(SQLException::class)
        fun getDoubleStrict(columnLabel: String?): Double {
            val value: String = this.getStringStrict(columnLabel)
            try {
                return java.lang.Double.parseDouble(value)
            } catch (t: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid double value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getUniqueId(columnLabel: String?): UUID? {
            val value: String = this.getString(columnLabel)
            if (value == null || "".equals(value)) return null
            try {
                return UUID.fromString(value)
            } catch (ex: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid UUID value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getUniqueIdStrict(columnLabel: String?): UUID {
            val value: String = this.getStringStrict(columnLabel)
            try {
                return UUID.fromString(value)
            } catch (ex: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid UUID value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getItem(columnLabel: String?): ItemStack? {
            val value: String = this.getString(columnLabel)
            if (value == null || "".equals(value)) return null
            try {
                return SerializeUtil.deserialize(Mode.JSON, ItemStack::class.java, value)
            } catch (ex: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid item value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getItemStrict(columnLabel: String?): ItemStack {
            val value: String = this.getStringStrict(columnLabel)
            try {
                return SerializeUtil.deserialize(Mode.JSON, ItemStack::class.java, value)!!
            } catch (ex: Throwable) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with invalid item value \'" + value + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getDate(columnLabel: String?): Date? {
            return delegate.getDate(columnLabel)
        }

        @Throws(SQLException::class)
        fun getTime(columnLabel: String?): Time? {
            return delegate.getTime(columnLabel)
        }

        @Throws(SQLException::class)
        fun getTimestamp(columnLabel: String?): Long {
            val rawTimestamp: String? = delegate.getString(columnLabel)
            if (rawTimestamp == null) return 0
            try {
                return Timestamp.valueOf(rawTimestamp).getTime()
            } catch (ex: IllegalArgumentException) {
                Common.warning("Failed to parse timestamp \'" + rawTimestamp + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getTimestampStrict(columnLabel: String?): Long {
            val rawTimestamp: String? = delegate.getString(columnLabel)
            if (rawTimestamp == null) {
                Common.warning(SimplePlugin.getNamed() + " found invalid row with null/empty column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
            try {
                return Timestamp.valueOf(rawTimestamp).getTime()
            } catch (ex: IllegalArgumentException) {
                Common.warning("Failed to parse timestamp \'" + rawTimestamp + "\' in column \'" + columnLabel + "\' in table " + this.tableName + ", ignoring.")
                throw InvalidRowException()
            }
        }

        @Throws(SQLException::class)
        fun getObject(columnLabel: String?): Any? {
            return delegate.getObject(columnLabel)
        }

        @Throws(SQLException::class)
        fun <T> getObject(columnLabel: String?, type: Class<T>): T? {
            return delegate.getObject(columnLabel, type)
        }

        @Throws(SQLException::class)
        fun findColumn(columnLabel: String?): Int {
            return delegate.findColumn(columnLabel)
        }

        @Throws(SQLException::class)
        fun isFirst(): Boolean {
            return delegate.isFirst()
        }

        @Throws(SQLException::class)
        fun isLast(): Boolean {
            return delegate.isLast()
        }

        @Throws(SQLException::class)
        fun first(): Boolean {
            return delegate.first()
        }

        @Throws(SQLException::class)
        fun last(): Boolean {
            return delegate.last()
        }

        @Throws(SQLException::class)
        fun getRow(): Int {
            return delegate.getRow()
        }

        @Throws(SQLException::class)
        fun previous(): Boolean {
            return delegate.previous()
        }

        @Throws(SQLException::class)
        fun insertRow() {
            delegate.insertRow()
        }

        @Throws(SQLException::class)
        fun deleteRow() {
            delegate.deleteRow()
        }

        @Throws(SQLException::class)
        fun getObject(columnIndex: Int, map: MutableMap<String, Class<*>>?): Any? {
            return delegate.getObject(columnIndex, map)
        }

        @Throws(SQLException::class)
        fun getRef(columnIndex: Int): Ref? {
            return delegate.getRef(columnIndex)
        }

        @Throws(SQLException::class)
        fun getArray(columnIndex: Int): Array? {
            return delegate.getArray(columnIndex)
        }

        @Throws(SQLException::class)
        fun getObject(columnLabel: String?, map: MutableMap<String, Class<*>>?): Any? {
            return delegate.getObject(columnLabel, map)
        }

        @Throws(SQLException::class)
        fun getRef(columnLabel: String?): Ref? {
            return delegate.getRef(columnLabel)
        }

        @Throws(SQLException::class)
        fun getArray(columnLabel: String?): Array? {
            return delegate.getArray(columnLabel)
        }

        @Throws(SQLException::class)
        fun getRowId(columnIndex: Int): RowId? {
            return delegate.getRowId(columnIndex)
        }

        @Throws(SQLException::class)
        fun getRowId(columnLabel: String?): RowId? {
            return delegate.getRowId(columnLabel)
        }

        @Throws(SQLException::class)
        fun isClosed(): Boolean {
            return delegate.isClosed()
        }

        fun getTableName(): String {
            return this.tableName
        }

        fun getDelegate(): ResultSet {
            return this.delegate
        }

        init {
            this.tableName = tableName
            this.delegate = delegate
        }
    }


    /**
     * 存储 connect() 函数最近一次已知的凭据
     */
    private inner class LastCredentials(url: String, user: String?, password: String?, table: String?) {
        /**
         * 连接 URL，例如：
         *
         * jdbc:mysql://host:port/database
         */
        val url: String

        /**
         * 数据库用户名
         */
        val user: String?

        /**
         * 数据库密码
         */
        val password: String?

        /**
         * 表名。此类中从未使用，仅为方便你而存储
         */
        val table: String?

        init {
            this.url = url
            this.user = user
            this.password = password
            this.table = table
        }
    }

    /**
     * 已建立的连接，没有则为 null
     */
    protected fun getConnection(): Connection? {
        return this.connection
    }

    companion object {
        /**
         * 是否使用更现代的 HikariCP 连接器（如果可用）？
         */
        private var connectUsingHikari: Boolean = true
        private fun buildWhere(conditions: MutableMap<String, Any>?): String {
            if (conditions == null || conditions.isEmpty()) return ""
            val clauses: MutableList<String> = ArrayList()
            conditions.forEach({ key, value ->
                val clause: String
                if (value is String) clause = String.format("%s = \'%s\'", key, value)
                else clause = String.format("%s = %s", key, value)
                clauses.add(clause)
            })
            return "WHERE " + clauses.joinToString(" AND ")
        }

        /**
         * 是否使用更现代的 HikariCP 连接器（如果可用）？
         */
        @JvmStatic
        fun isConnectUsingHikari(): Boolean {
            return connectUsingHikari
        }

        /**
         * 是否使用更现代的 HikariCP 连接器（如果可用）？
         */
        @JvmStatic
        fun setConnectUsingHikari(connectUsingHikari: Boolean) {
            Companion.connectUsingHikari = connectUsingHikari
        }
    }
}
