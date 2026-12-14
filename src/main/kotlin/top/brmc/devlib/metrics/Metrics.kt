package top.brmc.devlib.metrics

import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Arrays
import java.util.HashSet
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.function.BiConsumer
import java.util.function.Consumer
import java.util.function.Supplier
import java.util.stream.Collectors
import java.util.zip.GZIPOutputStream
import javax.net.ssl.HttpsURLConnection
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import top.brmc.devlib.Common
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain

/**
 * bStats 为插件作者收集一些数据。
 *
 * 访问 https://bStats.org/ 了解更多关于 bStats 的信息！
 *
 * ** 重要 **
 * 请勿修改此类的任何部分
 * 这完全不受支持，并可能导致你的 bStats
 * 账户被封禁
 *
 * ** 法律声明 **
 * 以下类是 Bastian Opperman 的作品，出于善意收录于此，
 * 旨在帮助推广他出色的服务，
 * 让更多人使用 bStats。
 *
 * 更多信息见：https://bstats.org/getting-started/include-metrics
 */
class Metrics(serviceId: Int) {
    private val metricsBase: MetricsBase

    /**
     * 创建一个新的 Metrics 实例。
     *
     * @param serviceId 服务的 id。可在 [What is my plugin id?](https://bstats.org/what-is-my-plugin-id) 找到
     */
    init {
        // Get the config file

        val bStatsFolder: File = File(SimplePlugin.getData().getParentFile(), "bStats")
        val configFile: File = File(bStatsFolder, "config.yml")
        val config: YamlConfiguration = YamlConfiguration.loadConfiguration(configFile)
        if (!config.isSet("serverUuid")) {
            config.addDefault("enabled", true)
            config.addDefault("serverUuid", UUID.randomUUID().toString())
            config.addDefault("logFailedRequests", false)
            config.addDefault("logSentData", false)
            config.addDefault("logResponseStatusText", false)
            // Inform the server owners about bStats
            config
                .options()
                .header(
                    ("bStats (https://bStats.org) collects some basic information for plugin authors, like how\n"
                            + "many people use their plugin and their total player count. It's recommended to keep bStats\n"
                            + "enabled, but if you're not comfortable with this, you can turn this setting off. There is no\n"
                            + "performance penalty associated with having metrics enabled, and data sent to bStats is fully\n"
                            + "anonymous.")
                )
                .copyDefaults(true)
            try {
                config.save(configFile)
            } catch (ignored: IOException) {
            }
        }
        // Load the data
        val enabled: Boolean = config.getBoolean("enabled", true)
        val serverUUID: String? = config.getString("serverUuid")
        val logErrors: Boolean = config.getBoolean("logFailedRequests", false)
        val logSentData: Boolean = config.getBoolean("logSentData", false)
        val logResponseStatusText: Boolean = config.getBoolean("logResponseStatusText", false)
        this.metricsBase = MetricsBase(
            "bukkit",
            serverUUID,
            serviceId,
            enabled,
            Consumer { builder: JsonObjectBuilder -> this.appendPlatformData(builder) },
            Consumer { builder: JsonObjectBuilder -> this.appendServiceData(builder) },
            Common::runLater,
            Supplier { true },
            BiConsumer { message, error -> Common.error(error, message) },
            Common::log,
            logErrors,
            logSentData,
            logResponseStatusText
        )
    }

    /**
     * 添加一个自定义图表。
     *
     * @param chart 要添加的图表。
     */
    fun addCustomChart(chart: CustomChart) {
        this.metricsBase.addCustomChart(chart)
    }

    private fun appendPlatformData(builder: JsonObjectBuilder) {
        builder.appendField("playerAmount", Remain.getOnlinePlayers().size)
        builder.appendField("onlineMode", if (Bukkit.getOnlineMode()) 1 else 0)
        builder.appendField("bukkitVersion", Bukkit.getVersion())
        builder.appendField("bukkitName", Bukkit.getName())
        builder.appendField("javaVersion", System.getProperty("java.version"))
        builder.appendField("osName", System.getProperty("os.name"))
        builder.appendField("osArch", System.getProperty("os.arch"))
        builder.appendField("osVersion", System.getProperty("os.version"))
        builder.appendField("coreCount", Runtime.getRuntime().availableProcessors())
    }

    private fun appendServiceData(builder: JsonObjectBuilder) {
        builder.appendField("pluginVersion", SimplePlugin.getVersion())
    }

    class MetricsBase(
        platform: String,
        serverUuid: String?,
        serviceId: Int,
        enabled: Boolean,
        appendPlatformDataConsumer: Consumer<JsonObjectBuilder>,
        appendServiceDataConsumer: Consumer<JsonObjectBuilder>,
        submitTaskConsumer: Consumer<Runnable>,
        checkServiceEnabledSupplier: Supplier<Boolean>,
        errorLogger: BiConsumer<String, Throwable>,
        infoLogger: Consumer<String>,
        logErrors: Boolean,
        logSentData: Boolean,
        logResponseStatusText: Boolean
    ) {
        private val platform: String

        private val serverUuid: String?

        private val serviceId: Int

        private val appendPlatformDataConsumer: Consumer<JsonObjectBuilder>

        private val appendServiceDataConsumer: Consumer<JsonObjectBuilder>

        private val submitTaskConsumer: Consumer<Runnable>

        private val checkServiceEnabledSupplier: Supplier<Boolean>

        private val errorLogger: BiConsumer<String, Throwable>

        private val infoLogger: Consumer<String>

        private val logErrors: Boolean

        private val logSentData: Boolean

        private val logResponseStatusText: Boolean

        private val customCharts: MutableSet<CustomChart> = HashSet()

        private val enabled: Boolean

        /**
         * 创建一个新的 MetricsBase 类实例。
         *
         * @param platform 服务所在的平台。
         * @param serviceId 服务的 id。
         * @param serverUuid 服务器 uuid。
         * @param enabled 是否启用数据发送。
         * @param appendPlatformDataConsumer 接收 `JsonObjectBuilder` 并
         * 追加所有平台相关数据的 Consumer。
         * @param appendServiceDataConsumer 接收 `JsonObjectBuilder` 并
         * 追加所有服务相关数据的 Consumer。
         * @param submitTaskConsumer 接收提交任务 Runnable 的 Consumer。可用于
         * 将数据收集委托给另一个线程，以避免并发导致的错误。
         * 可以为 `null`。
         * @param checkServiceEnabledSupplier 用于检查服务是否仍处于启用状态的 Supplier。
         * @param errorLogger 接收日志消息和错误的 Consumer。
         * @param infoLogger 接收信息日志消息的 Consumer。
         * @param logErrors 是否记录错误日志。
         * @param logSentData 是否记录已发送的数据。
         * @param logResponseStatusText 是否记录响应状态文本。
         */
        init {
            this.platform = platform
            this.serverUuid = serverUuid
            this.serviceId = serviceId
            this.enabled = enabled
            this.appendPlatformDataConsumer = appendPlatformDataConsumer
            this.appendServiceDataConsumer = appendServiceDataConsumer
            this.submitTaskConsumer = submitTaskConsumer
            this.checkServiceEnabledSupplier = checkServiceEnabledSupplier
            this.errorLogger = errorLogger
            this.infoLogger = infoLogger
            this.logErrors = logErrors
            this.logSentData = logSentData
            this.logResponseStatusText = logResponseStatusText
            this.checkRelocation()
            if (enabled)  // WARNING: Removing the option to opt-out will get your plugin banned from bStats
                this.startSubmitting()
        }

        fun addCustomChart(chart: CustomChart) {
            this.customCharts.add(chart)
        }

        private fun startSubmitting() {
            val submitTask: Runnable = Runnable {
                if (!this.enabled || !this.checkServiceEnabledSupplier.get()) {
                    // Submitting data or service is disabled
                    scheduler.shutdown()
                    return@Runnable
                }
                if (this.submitTaskConsumer != null) this.submitTaskConsumer.accept({ this.submitData() })
                else this.submitData()
            }
            // Many servers tend to restart at a fixed time at xx:00 which causes an uneven distribution
            // of requests on the
            // bStats backend. To circumvent this problem, we introduce some randomness into the initial
            // and second delay.
            // WARNING: You must not modify and part of this Metrics class, including the submit delay or
            // frequency!
            // WARNING: Modifying this code will get your plugin banned on bStats. Just don't do it!
            val initialDelay: Long = (1000 * 60 * (3 + Math.random() * 3)).toLong()
            val secondDelay: Long = (1000 * 60 * (Math.random() * 30)).toLong()
            scheduler.schedule(
                submitTask,
                initialDelay,
                TimeUnit.MILLISECONDS
            )
            scheduler.scheduleAtFixedRate(
                submitTask, initialDelay + secondDelay, 1000 * 60 * 30, TimeUnit.MILLISECONDS
            )
        }

        private fun submitData() {
            val baseJsonBuilder: JsonObjectBuilder =
                JsonObjectBuilder()
            this.appendPlatformDataConsumer.accept(baseJsonBuilder)
            val serviceJsonBuilder: JsonObjectBuilder =
                JsonObjectBuilder()
            this.appendServiceDataConsumer.accept(serviceJsonBuilder)
            val chartData: Array<JsonObjectBuilder.JsonObject> =
                this.customCharts.map { customChart ->
                    customChart.getRequestJsonObject(this.errorLogger, this.logErrors)
                }.filterNotNull().toTypedArray()
            serviceJsonBuilder.appendField("id", this.serviceId)
            serviceJsonBuilder.appendField("customCharts", chartData)
            baseJsonBuilder.appendField("service", serviceJsonBuilder.build())
            baseJsonBuilder.appendField("serverUUID", this.serverUuid)
            baseJsonBuilder.appendField(
                "metricsVersion",
                METRICS_VERSION
            )
            val data: JsonObjectBuilder.JsonObject = baseJsonBuilder.build()
            scheduler.execute(
                {
                    try {
                        // Send the data
                        this.sendData(data)
                    } catch (e: Exception) {
                        // Something went wrong! :(
                        if (this.logErrors) this.errorLogger.accept("Could not submit bStats metrics data", e)
                    }
                })
        }

        @Throws(Exception::class)
        private fun sendData(data: JsonObjectBuilder.JsonObject) {
            if (this.logSentData) this.infoLogger.accept("Sent bStats metrics data: " + data.toString())
            val url: String =
                String.format(REPORT_URL, this.platform)
            val connection: HttpsURLConnection = URL(url).openConnection() as HttpsURLConnection
            // Compress the data to save bandwidth
            val compressedData: ByteArray =
                compress(data.toString())
            connection.setRequestMethod("POST")
            connection.addRequestProperty("Accept", "application/json")
            connection.addRequestProperty("Connection", "close")
            connection.addRequestProperty("Content-Encoding", "gzip")
            connection.addRequestProperty("Content-Length", compressedData.size.toString())
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("User-Agent", "Metrics-Service/1")
            connection.setDoOutput(true)
            DataOutputStream(connection.getOutputStream()).use { outputStream ->
                outputStream.write(compressedData)
            }
            val builder: StringBuilder = StringBuilder()
            BufferedReader(InputStreamReader(connection.getInputStream())).use { bufferedReader ->
                var line: String
                while ((bufferedReader.readLine().also { line = it }) != null) builder.append(line)
            }
            if (this.logResponseStatusText) this.infoLogger.accept("Sent data to bStats and received response: " + builder)
        }

        /**检查该类是否已被正确重定位（relocate）。*/
        private fun checkRelocation() {
            // You can use the property to disable the check in your test environment
            if (System.getProperty("bstats.relocatecheck") == null
                || !System.getProperty("bstats.relocatecheck").equals("false")
            ) {
                // Maven's Relocate is clever and changes strings, too. So we have to use this little
                // "trick" ... :D
                val defaultPackage: String = "org.bstats"
                val examplePackage: String = "your.package"
                // We want to make sure no one just copy & pastes the example and uses the wrong package
                // names
                check(
                    !(MetricsBase::class.java.getPackage().getName()
                        .startsWith(defaultPackage)
                            || MetricsBase::class.java.getPackage().getName()
                        .startsWith(examplePackage))
                ) { "bStats Metrics class has not been relocated correctly!" }
            }
        }

        companion object {
            /**Metrics 类的版本。*/
            @JvmField
            val METRICS_VERSION: String = "3.0.0"

            private val scheduler: ScheduledExecutorService =
                Executors.newScheduledThreadPool(1, { task -> Thread(task, "bStats-Metrics") })

            private val REPORT_URL: String = "https://bStats.org/api/v2/data/%s"

            /**
             * 对给定字符串进行 gzip 压缩。
             *
             * @param str 要压缩的字符串。
             * @return 压缩后的字符串。
             */
            @Throws(IOException::class)
            private fun compress(str: String): ByteArray {
                val outputStream: ByteArrayOutputStream = ByteArrayOutputStream()
                val gzip: GZIPOutputStream = GZIPOutputStream(outputStream)
                gzip.use { stream ->
                    stream.write(str.toByteArray(StandardCharsets.UTF_8))
                }
                return outputStream.toByteArray()
            }
        }
    }

    class DrilldownPie(chartId: String, callable: Callable<MutableMap<String, MutableMap<String, Integer>>>) :
        CustomChart(chartId) {
        private val callable: Callable<MutableMap<String, MutableMap<String, Integer>>>

        /**
         * 类构造器。
         *
         * @param chartId 图表的 id。
         * @param callable 用于请求图表数据的 Callable。
         */
        init {
            this.callable = callable
        }

        @Throws(Exception::class)
        public override fun getChartData(): JsonObjectBuilder.JsonObject? {
            val valuesBuilder: JsonObjectBuilder =
                JsonObjectBuilder()
            val map: MutableMap<String, MutableMap<String, Integer>>? = this.callable.call()
            if (map == null || map.isEmpty())  // Null = skip the chart
                return null
            var reallyAllSkipped: Boolean = true
            for (entryValues in map.entries) {
                val valueBuilder: JsonObjectBuilder =
                    JsonObjectBuilder()
                var allSkipped: Boolean = true
                for (valueEntry in entryValues.value.entries) {
                    valueBuilder.appendField(valueEntry.key, valueEntry.value.toInt())
                    allSkipped = false
                }
                if (!allSkipped) {
                    reallyAllSkipped = false
                    valuesBuilder.appendField(entryValues.key, valueBuilder.build())
                }
            }
            if (reallyAllSkipped)  // Null = skip the chart
                return null
            return JsonObjectBuilder().appendField("values", valuesBuilder.build())
                .build()
        }
    }

    class AdvancedPie(chartId: String, callable: Callable<MutableMap<String, Integer>>) :
        CustomChart(chartId) {
        private val callable: Callable<MutableMap<String, Integer>>

        /**
         * 类构造器。
         *
         * @param chartId 图表的 id。
         * @param callable 用于请求图表数据的 Callable。
         */
        init {
            this.callable = callable
        }

        @Throws(Exception::class)
        override fun getChartData(): JsonObjectBuilder.JsonObject? {
            val valuesBuilder: JsonObjectBuilder =
                JsonObjectBuilder()
            val map: MutableMap<String, Integer>? = this.callable.call()
            if (map == null || map.isEmpty())  // Null = skip the chart
                return null
            var allSkipped: Boolean = true
            for (entry in map.entries) {
                if (entry.value == 0)  // Skip this invalid
                    continue
                allSkipped = false
                valuesBuilder.appendField(entry.key, entry.value.toInt())
            }
            if (allSkipped)  // Null = skip the chart
                return null
            return JsonObjectBuilder().appendField("values", valuesBuilder.build())
                .build()
        }
    }

    class MultiLineChart(chartId: String, callable: Callable<MutableMap<String, Integer>>) :
        CustomChart(chartId) {
        private val callable: Callable<MutableMap<String, Integer>>

        /**
         * 类构造器。
         *
         * @param chartId 图表的 id。
         * @param callable 用于请求图表数据的 Callable。
         */
        init {
            this.callable = callable
        }

        @Throws(Exception::class)
        override fun getChartData(): JsonObjectBuilder.JsonObject? {
            val valuesBuilder: JsonObjectBuilder =
                JsonObjectBuilder()
            val map: MutableMap<String, Integer>? = this.callable.call()
            if (map == null || map.isEmpty())  // Null = skip the chart
                return null
            var allSkipped: Boolean = true
            for (entry in map.entries) {
                if (entry.value == 0)  // Skip this invalid
                    continue
                allSkipped = false
                valuesBuilder.appendField(entry.key, entry.value.toInt())
            }
            if (allSkipped)  // Null = skip the chart
                return null
            return JsonObjectBuilder().appendField("values", valuesBuilder.build())
                .build()
        }
    }

    class SimpleBarChart(chartId: String, callable: Callable<MutableMap<String, Integer>>) :
        CustomChart(chartId) {
        private val callable: Callable<MutableMap<String, Integer>>

        /**
         * 类构造器。
         *
         * @param chartId 图表的 id。
         * @param callable 用于请求图表数据的 Callable。
         */
        init {
            this.callable = callable
        }

        @Throws(Exception::class)
        override fun getChartData(): JsonObjectBuilder.JsonObject? {
            val valuesBuilder: JsonObjectBuilder =
                JsonObjectBuilder()
            val map: MutableMap<String, Integer>? = this.callable.call()
            if (map == null || map.isEmpty())  // Null = skip the chart
                return null
            for (entry in map.entries) valuesBuilder.appendField(entry.key, intArrayOf(entry.value.toInt()))
            return JsonObjectBuilder().appendField("values", valuesBuilder.build())
                .build()
        }
    }

    abstract class CustomChart protected constructor(chartId: String) {
        private val chartId: String

        init {
            requireNotNull(chartId) { "chartId must not be null" }
            this.chartId = chartId
        }

        fun getRequestJsonObject(
            errorLogger: BiConsumer<String, Throwable>, logErrors: Boolean
        ): JsonObjectBuilder.JsonObject? {
            val builder: JsonObjectBuilder =
                JsonObjectBuilder()
            builder.appendField("chartId", this.chartId)
            try {
                val data: JsonObjectBuilder.JsonObject? = this.getChartData()
                if (data == null)  // If the data is null we don't send the chart.
                    return null
                builder.appendField("data", data)
            } catch (t: Throwable) {
                if (logErrors) errorLogger.accept("Failed to get data for custom chart with id " + this.chartId, t)
                return null
            }
            return builder.build()
        }

        @Throws(Exception::class)
        protected abstract fun getChartData(): JsonObjectBuilder.JsonObject?
    }

    class SimplePie(chartId: String, callable: Callable<String>) :
        CustomChart(chartId) {
        private val callable: Callable<String>

        /**
         * 类构造器。
         *
         * @param chartId 图表的 id。
         * @param callable 用于请求图表数据的 Callable。
         */
        init {
            this.callable = callable
        }

        @Throws(Exception::class)
        override fun getChartData(): JsonObjectBuilder.JsonObject? {
            val value: String? = this.callable.call()
            if (value == null || value.isEmpty())  // Null = skip the chart
                return null
            return JsonObjectBuilder().appendField("value", value).build()
        }
    }

    class AdvancedBarChart(chartId: String, callable: Callable<MutableMap<String, IntArray>>) :
        CustomChart(chartId) {
        private val callable: Callable<MutableMap<String, IntArray>>

        /**
         * 类构造器。
         *
         * @param chartId 图表的 id。
         * @param callable 用于请求图表数据的 Callable。
         */
        init {
            this.callable = callable
        }

        @Throws(Exception::class)
        override fun getChartData(): JsonObjectBuilder.JsonObject? {
            val valuesBuilder: JsonObjectBuilder =
                JsonObjectBuilder()
            val map: MutableMap<String, IntArray>? = this.callable.call()
            if (map == null || map.isEmpty())  // Null = skip the chart
                return null
            var allSkipped: Boolean = true
            for (entry in map.entries) {
                if (entry.value.size == 0)  // Skip this invalid
                    continue
                allSkipped = false
                valuesBuilder.appendField(entry.key, entry.value)
            }
            if (allSkipped)  // Null = skip the chart
                return null
            return JsonObjectBuilder().appendField("values", valuesBuilder.build())
                .build()
        }
    }

    class SingleLineChart(chartId: String, callable: Callable<Integer>) :
        CustomChart(chartId) {
        private val callable: Callable<Integer>

        /**
         * 类构造器。
         *
         * @param chartId 图表的 id。
         * @param callable 用于请求图表数据的 Callable。
         */
        init {
            this.callable = callable
        }

        @Throws(Exception::class)
        override fun getChartData(): JsonObjectBuilder.JsonObject? {
            val value: Int = this.callable.call().toInt()
            if (value == 0)  // Null = skip the chart
                return null
            return JsonObjectBuilder().appendField("value", value).build()
        }
    }

    /**
     * 一个极其简单的 JSON 构建器。
     *
     * 虽然此类功能不多，性能也不是最好的，但对于它的用途来说
     * 已经足够。
     */
    class JsonObjectBuilder {
        private var builder: StringBuilder? = StringBuilder("{")

        private var hasAtLeastOneField: Boolean = false

        /**
         * 向 JSON 追加一个 null 字段。
         *
         * @param key 字段的键。
         * @return 对当前对象的引用。
         */
        fun appendNull(key: String): JsonObjectBuilder {
            this.appendFieldUnescaped(key, "null")
            return this
        }

        /**
         * 向 JSON 追加一个字符串字段。
         *
         * @param key 字段的键。
         * @param value 字段的值。
         * @return 对当前对象的引用。
         */
        fun appendField(key: String, value: String?): JsonObjectBuilder {
            val nonNullValue = requireNotNull(value) { "JSON value must not be null" }
            this.appendFieldUnescaped(
                key,
                "\"" + escape(nonNullValue) + "\""
            )
            return this
        }

        /**
         * 向 JSON 追加一个整数字段。
         *
         * @param key 字段的键。
         * @param value 字段的值。
         * @return 对当前对象的引用。
         */
        fun appendField(key: String, value: Int): JsonObjectBuilder {
            this.appendFieldUnescaped(key, value.toString())
            return this
        }

        /**
         * 向 JSON 追加一个对象。
         *
         * @param key 字段的键。
         * @param object 对象。
         * @return 对当前对象的引用。
         */
        fun appendField(
            key: String,
            `object`: JsonObject?
        ): JsonObjectBuilder {
            val nonNullObject = requireNotNull(`object`) { "JSON object must not be null" }
            this.appendFieldUnescaped(key, nonNullObject.toString())
            return this
        }

        /**
         * 向 JSON 追加一个字符串数组。
         *
         * @param key 字段的键。
         * @param values 字符串数组。
         * @return 对当前对象的引用。
         */
        fun appendField(key: String, values: Array<String>?): JsonObjectBuilder {
            val nonNullValues = requireNotNull(values) { "JSON values must not be null" }
            val escapedValues: String = Arrays.stream(nonNullValues)
                .map({ value -> "\"" + escape(value) + "\"" })
                .collect(Collectors.joining(","))
            this.appendFieldUnescaped(key, "[" + escapedValues + "]")
            return this
        }

        /**
         * 向 JSON 追加一个整数数组。
         *
         * @param key 字段的键。
         * @param values 整数数组。
         * @return 对当前对象的引用。
         */
        fun appendField(key: String, values: IntArray?): JsonObjectBuilder {
            val nonNullValues = requireNotNull(values) { "JSON values must not be null" }
            val escapedValues: String = nonNullValues.joinToString(",")
            this.appendFieldUnescaped(key, "[" + escapedValues + "]")
            return this
        }

        /**
         * 向 JSON 追加一个对象数组。
         *
         * @param key 字段的键。
         * @param values 对象数组。
         * @return 对当前对象的引用。
         */
        fun appendField(
            key: String,
            values: Array<JsonObject>?
        ): JsonObjectBuilder {
            val nonNullValues = requireNotNull(values) { "JSON values must not be null" }
            val escapedValues: String = Arrays.stream(nonNullValues)
                .map({ obj: JsonObject -> obj.toString() })
                .collect(Collectors.joining(","))
            this.appendFieldUnescaped(key, "[" + escapedValues + "]")
            return this
        }

        /**
         * 向对象追加一个字段。
         *
         * @param key 字段的键。
         * @param escapedValue 字段已转义的值。
         */
        private fun appendFieldUnescaped(key: String, escapedValue: String) {
            val builder = this.builder ?: throw IllegalStateException("JSON has already been built")
            requireNotNull(key) { "JSON key must not be null" }
            if (this.hasAtLeastOneField) builder.append(",")
            builder.append("\"").append(escape(key))
                .append("\":").append(escapedValue)
            this.hasAtLeastOneField = true
        }

        /**
         * 构建 JSON 字符串，并使此构建器失效。
         *
         * @return 构建出的 JSON 字符串。
         */
        fun build(): JsonObject {
            val builder = this.builder ?: throw IllegalStateException("JSON has already been built")
            val `object`: JsonObject =
                JsonObject(builder.append("}").toString())
            this.builder = null
            return `object`
        }

        /**
         * JSON 对象的一个极简表示。
         *
         * 此类仅用于让 [JsonObjectBuilder] 的方法类型安全，
         * 不允许像 [JsonObjectBuilder.appendField] 这样的方法接收原始字符串输入。
         */
        class JsonObject internal constructor(value: String) {
            private val value: String

            init {
                this.value = value
            }

            override fun toString(): String {
                return this.value
            }
        }

        companion object {
            /**
             * 按照 https://www.ietf.org/rfc/rfc4627.txt 中的规定对给定字符串进行转义。
             *
             * 此方法只转义必要的字符 '"'、'\' 以及 '\u0000' - '\u001F'。
             * 不使用紧凑转义（例如 '\n' 会被转义为 "\u000a" 而不是 "\n"）。
             *
             * @param value 要转义的值。
             * @return 转义后的值。
             */
            private fun escape(value: String): String {
                val builder: StringBuilder = StringBuilder()
                for (i in 0..<value.length) {
                    val c: Char = value.get(i)
                    if (c == '"') builder.append("\\\"")
                    else if (c == '\\') builder.append("\\\\")
                    else if (c <= '\u000F') builder.append("\\u000").append(Integer.toHexString(c.code))
                    else if (c <= '\u001F') builder.append("\\u00").append(Integer.toHexString(c.code))
                    else builder.append(c)
                }
                return builder.toString()
            }
        }
    }
}
