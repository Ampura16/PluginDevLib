package top.brmc.devlib

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLConnection
import java.net.URLEncoder
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.jsonsimple.JSONObject
import top.brmc.devlib.jsonsimple.JSONParseException
import top.brmc.devlib.jsonsimple.JSONParser

/**
 * 网络操作工具类。
 */
object NetworkUtil {
    /**
     * 默认将 UA 伪装为 Chrome 126，你可以在请求属性中覆盖它。
     */
    @JvmField
    val HTTP_USER_AGENT: String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    /**
     * 向指定端点发起 GET 请求，并将响应作为 JSON 对象返回。
     *
     * @param endpoint 发送 GET 请求的 URL。
     * @return 包含响应的 JSONObject，若请求或解析失败则为 null。
     */
    @JvmStatic
    fun getJson(endpoint: String): JSONObject? {
        return getJson(endpoint, null)
    }

    /**
     * 用给定参数向指定端点发起 GET 请求，并将响应作为 JSON 对象返回。
     *
     * @param endpoint 发送 GET 请求的 URL。
     * @param params 请求中包含的查询参数映射。
     * @return
     */
    @JvmStatic
    fun getJson(endpoint: String, params: SerializedMap?): JSONObject? {
        return getJson(endpoint, params, null)
    }

    /**
     * 用给定参数向指定端点发起 GET 请求，并将响应作为 JSON 对象返回。
     *
     * @param endpoint 发送 GET 请求的 URL。
     * @param params   请求中包含的查询参数映射。
     * @param requestProperties 请求中包含的请求属性，为 null 则忽略。
     *
     * @return 包含响应的 JSONObject，若请求或解析失败则为 null。
     */
    @JvmStatic
    fun getJson(endpoint: String, params: SerializedMap?, requestProperties: SerializedMap?): JSONObject? {
        val response: String = get(endpoint, params, requestProperties)
        try {
            val json: Any? = JSONParser.deserialize(response)
            try {
                return json as JSONObject?
            } catch (ex: ClassCastException) {
                Common.throwError(
                    ex,
                    "Failed to cast JSON to JSONObject!",
                    "",
                    "Endpoint: " + endpoint,
                    "Params: " + params,
                    "Request Properties: " + requestProperties,
                    "Response: " + response,
                    "Raw JSON (" + json!!.javaClass.getSimpleName() + "): " + json
                )
            }
        } catch (ex: JSONParseException) {
            Common.throwError(
                ex,
                "Failed to get JSON!",
                "",
                "Endpoint: " + endpoint,
                "Params: " + params,
                "Request Properties: " + requestProperties,
                "Response: " + response
            )
        }
        return null
    }

    /**
     * 向指定端点发起 POST 请求，并将响应作为 JSON 对象返回。
     *
     * @param endpoint 发送 POST 请求的 URL。
     * @return 包含响应的 JSONObject，若请求或解析失败则为 null。
     */
    @JvmStatic
    fun postJson(endpoint: String): JSONObject? {
        return postJson(endpoint, null)
    }

    /**
     * 用给定参数向指定端点发起 POST 请求，并将响应作为 JSON 对象返回。
     *
     * @param endpoint 发送 POST 请求的 URL。
     * @param params 请求中包含的参数映射。
     * @return
     */
    @JvmStatic
    fun postJson(endpoint: String, params: SerializedMap?): JSONObject? {
        return postJson(endpoint, params, null)
    }

    /**
     * 用给定参数向指定端点发起 POST 请求，并将响应作为 JSON 对象返回。
     *
     * @param endpoint 发送 POST 请求的 URL。
     * @param params  请求中包含的参数映射。
     * @param requestProperties 请求中包含的请求属性，为 null 则忽略。
     *
     * @return 包含响应的 JSONObject，若请求或解析失败则为 null。
     */
    @JvmStatic
    fun postJson(endpoint: String, params: SerializedMap?, requestProperties: SerializedMap?): JSONObject? {
        val response: String = post(endpoint, params, requestProperties)
        try {
            val json: Any? = JSONParser.deserialize(response)
            try {
                return json as JSONObject?
            } catch (ex: ClassCastException) {
                Common.throwError(
                    ex,
                    "Failed to cast JSON to JSONObject!",
                    "",
                    "Endpoint: " + endpoint,
                    "Params: " + params,
                    "Request Properties: " + requestProperties,
                    "Response: " + response,
                    "Raw JSON (" + json!!.javaClass.getSimpleName() + "): " + json
                )
            }
        } catch (ex: JSONParseException) {
            Common.throwError(
                ex,
                "Failed to post JSON!",
                "",
                "Endpoint: " + endpoint,
                "Params: " + params,
                "Request Properties: " + requestProperties,
                "Response: " + response
            )
        }
        return null
    }

    /**
     * 向指定端点发起 GET 请求，并将响应作为字符串返回。
     *
     * @param endpoint 发送 GET 请求的 URL。
     * @return 包含响应的字符串，若请求失败则为空字符串。
     */
    @JvmStatic
    fun get(endpoint: String): String {
        return get(endpoint, null)
    }

    /**
     * 用给定参数向指定端点发起 GET 请求，并将响应作为字符串返回。
     *
     * @param endpoint 发送 GET 请求的 URL。
     * @param params 请求中包含的查询参数映射，为 null 则忽略。
     * @return
     */
    @JvmStatic
    fun get(endpoint: String, params: SerializedMap?): String {
        return get(endpoint, params, null)
    }

    /**
     * 用给定参数向指定端点发起 GET 请求，并将响应作为字符串返回。
     *
     * @param endpoint 发送 GET 请求的 URL。
     * @param params   请求中包含的查询参数映射，为 null 则忽略。
     * @param requestProperties 请求中包含的请求属性，为 null 则忽略。
     *
     * @return 包含响应的字符串，若请求失败则为空字符串。
     */
    @JvmStatic
    fun get(endpoint: String, params: SerializedMap?, requestProperties: SerializedMap?): String {
        var endpoint: String = endpoint
        val paramsMap: SerializedMap = params ?: SerializedMap()
        // Bust the cache
        paramsMap.put("t", System.currentTimeMillis())
        try {
            if (!paramsMap.isEmpty()) {
                val endpointBuilder: StringBuilder = StringBuilder(endpoint).append("?")
                for (entry in paramsMap.entrySet()) endpointBuilder.append(URLEncoder.encode(entry.getKey(), "UTF-8"))
                    .append("=").append(URLEncoder.encode(entry.getValue().toString(), "UTF-8")).append("&")
                endpoint = endpointBuilder.toString()
            }
            val url: URL = URL(endpoint)
            val connection: URLConnection = url.openConnection()
            connection.setRequestProperty("User-Agent", HTTP_USER_AGENT)
            if (requestProperties != null) for (entry in requestProperties.entrySet()) connection.setRequestProperty(
                entry.getKey(),
                entry.getValue().toString()
            )
            BufferedReader(InputStreamReader(connection.getInputStream())).use { reader ->
                val responseBuilder: StringBuilder = StringBuilder()
                var input: String
                while ((reader.readLine().also { input = it }) != null) responseBuilder.append(input)
                return responseBuilder.toString()
            }
        } catch (ex: Exception) {
            Common.throwError(ex, "Failed to read response from " + endpoint + " with params " + paramsMap)
            return ""
        }
    }

    /**
     * 向指定端点发起 POST 请求，并将响应作为字符串返回。
     *
     * @param endpoint 发送 POST 请求的 URL。
     * @return 包含响应的字符串，若请求失败则为空字符串。
     */
    @JvmStatic
    fun post(endpoint: String): String {
        return post(endpoint, null)
    }

    /**
     * 用给定参数向指定端点发起 POST 请求，并将响应作为字符串返回。
     *
     * @param endpoint 发送 POST 请求的 URL。
     * @param params 请求中包含的参数映射，为 null 则忽略。
     * @return
     */
    @JvmStatic
    fun post(endpoint: String, params: SerializedMap?): String {
        return post(endpoint, params, null)
    }

    /**
     * 用给定参数向指定端点发起 POST 请求，并将响应作为字符串返回。
     *
     * @param endpoint 发送 POST 请求的 URL。
     * @param params   请求中包含的参数映射，为 null 则忽略。
     * @param requestProperties 请求中包含的请求属性，为 null 则忽略。
     *
     * @return 包含响应的字符串，若请求失败则为空字符串。
     */
    @JvmStatic
    fun post(endpoint: String, params: SerializedMap?, requestProperties: SerializedMap?): String {
        val paramsMap: SerializedMap = params ?: SerializedMap()
        // Bust the cache
        paramsMap.put("t", System.currentTimeMillis())
        try {
            val url: URL = URL(endpoint)
            val connection: HttpURLConnection = url.openConnection() as HttpURLConnection
            connection.setRequestMethod("POST")
            connection.setDoOutput(true)
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("User-Agent", HTTP_USER_AGENT)
            if (requestProperties != null) for (entry in requestProperties.entrySet()) connection.setRequestProperty(
                entry.getKey(),
                entry.getValue().toString()
            )
            if (!paramsMap.isEmpty()) connection.getOutputStream().use { output ->
                val input: ByteArray = paramsMap.toJson().toByteArray(Charsets.UTF_8)
                output.write(input, 0, input.size)
            }
            BufferedReader(InputStreamReader(connection.getInputStream())).use { reader ->
                val responseBuilder: StringBuilder = StringBuilder()
                var input: String
                while ((reader.readLine().also { input = it }) != null) responseBuilder.append(input)
                return responseBuilder.toString()
            }
        } catch (ex: Exception) {
            Common.throwError(ex, "Failed to read response from " + endpoint + " with params " + paramsMap)
            return ""
        }
    }
}
