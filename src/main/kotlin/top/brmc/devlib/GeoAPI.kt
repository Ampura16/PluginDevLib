package top.brmc.devlib

import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLConnection
import java.util.concurrent.TimeUnit
import top.brmc.devlib.collection.expiringmap.ExpiringMap

/**
 * 用于解析玩家地理信息的工具类。
 */
object GeoAPI {
    /**
     * 按 IP 地址缓存的响应，记录 1 小时后移除，防止在内存中堆积。
     */
    private val cache: ExpiringMap<String, GeoResponse> =
        ExpiringMap.builder().expiration(1, TimeUnit.HOURS).build()

    /**
     * 返回包含指定 IP 地址地理数据的 [GeoResponse]
     * 这是一个阻塞操作，应当异步执行。为保证最佳性能，
     * 若该 IP 已查询过，将直接返回缓存的响应。
     *
     * @param ip
     * @return
     */
    @JvmStatic
    fun getCountry(ip: InetSocketAddress): GeoResponse? {
        var response: GeoResponse = GeoResponse("", "", "", "")
        if (ip == null) return response
        if (ip.getHostString().equals("127.0.0.1") || ip.getHostString()
                .equals("0.0.0.0")
        ) return GeoResponse("local", "-", "local", "-")
        if (cache.containsKey(ip.toString()) || cache.containsValue(
                response
            )
        ) return cache.get(ip.toString())
        try {
            val url: URL = URL("http://ip-api.com/json/" + ip.getHostName())
            val con: URLConnection = url.openConnection()
            con.setConnectTimeout(3000)
            con.setReadTimeout(3000)
            BufferedReader(InputStreamReader(con.getInputStream())).use { r ->
                var page: String = ""
                var input: String
                while ((r.readLine().also { input = it }) != null) page += input
                response = GeoResponse(
                    getJson(page, "country"),
                    getJson(page, "countryCode"),
                    getJson(page, "regionName"),
                    getJson(page, "isp")
                )
                cache.put(ip.toString(), response)
            }
        } catch (ex: NoRouteToHostException) {
        } catch (ex: SocketTimeoutException) {
        } catch (ex: IOException) {
            ex.printStackTrace()
        }
        return response
    }

    private fun getJson(page: String, element: String): String {
        return if (page.contains("\"" + element + "\":\"")) page.split("\"" + element + "\":\"")[1].split("\",")[0] else ""
    }


    /**
     * 从外部服务器获取的响应；同一 IP 的国家不会变化（对吧？:)），因此会被缓存。
     */
    class GeoResponse(countryName: String, countryCode: String, regionName: String, isp: String) {
        private val countryName: String
        private val countryCode: String
        private val regionName: String
        private val isp: String

        init {
            this.countryName = countryName
            this.countryCode = countryCode
            this.regionName = regionName
            this.isp = isp
        }

        fun getCountryName(): String {
            return this.countryName
        }

        fun getCountryCode(): String {
            return this.countryCode
        }

        fun getRegionName(): String {
            return this.regionName
        }

        fun getIsp(): String {
            return this.isp
        }
    }
}
