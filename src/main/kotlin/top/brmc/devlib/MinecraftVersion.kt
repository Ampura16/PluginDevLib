package top.brmc.devlib

import top.brmc.devlib.exception.FoException

/**
 * 代表插件所加载的当前 Minecraft 版本。
 */
object MinecraftVersion {
    /**
     * 版本的包装表示。
     */
    private var current: V? = null

    /**
     * 子版本，例如 1.8.8 中的 8 或 26.1.2 中的 1。
     */
    private var subversion: Int = -1

    /**
     * 当前 Minecraft 版本是否等于给定版本？
     *
     * @param version
     * @return
     */
    @JvmStatic
    fun equals(version: V): Boolean {
        return compareWith(version) == 0
    }

    /**
     * 当前 Minecraft 版本是否早于给定版本？
     *
     * @param version
     * @return
     */
    @JvmStatic
    fun olderThan(version: V): Boolean {
        return compareWith(version) < 0
    }

    /**
     * 当前 Minecraft 版本是否新于给定版本？
     *
     * @param version
     * @return
     */
    @JvmStatic
    fun newerThan(version: V): Boolean {
        return compareWith(version) > 0
    }

    /**
     * 当前 Minecraft 版本是否等于或新于给定版本？
     *
     * @param version
     * @return
     */
    @JvmStatic
    fun atLeast(version: V): Boolean {
        return equals(version) || newerThan(version)
    }

    /*
	 * Compares two versions by the number
	 */
    private fun compareWith(version: V): Int {
        try {
            return getCurrent().versionNumber - version.versionNumber
        } catch (t: Throwable) {
            t.printStackTrace()

            return 0
        }
    }

    /**
     * 返回完整版本，例如 1.20.6 或 26.1.1。
     *
     * @return
     */
    @JvmStatic
    fun getFullVersion(): String {
        return getCurrent().toString()
            .toString() + (if (getSubversion() > 0) "." + getSubversion() else "")
    }

    /**
     * 返回当前 Minecraft 版本。
     *
     * @return
     */
    @JvmStatic
    fun getCurrent(): V {
        Valid.checkBoolean(
            current != null,
            "Call MinecraftVersion.setVersion() first before calling getCurrent() - or unsupported on this platform (Velocity doesnt support this)"
        )

        return current!!
    }

    /**
     * 返回当前 Minecraft 子版本。
     *
     * @return
     */
    @JvmStatic
    fun getSubversion(): Int {
        Valid.checkBoolean(
            subversion != -1,
            "Call MinecraftVersion.setVersion() first before calling getSubversion() - or unsupported on this platform (Velocity doesnt support this)"
        )

        return subversion
    }

    /**
     * 若本服务器支持上报 Minecraft 版本则返回 true。
     *
     * Bukkit = true，包含子版本
     * Bungee = true，不包含子版本
     * Velocity = false
     *
     * @return
     */
    @JvmStatic
    fun hasVersion(): Boolean {
        return current != null
    }

    /**
     * 解析原始版本字符串（例如 "1.21.1-R0.1-SNAPSHOT" 或 "26.1.1.build.29-alpha"）
     * 并设置当前版本。
     *
     * @param rawVersionString
     */
    @Deprecated(
        """仅内部使用
	  """
    )
    @JvmStatic
    fun parseAndSet(rawVersionString: String) {
        val afterDash: String = rawVersionString.split(Regex("\\-"))[0]
        val allParts: Array<String> = afterDash.split(Regex("\\.")).toTypedArray()

        var numericCount: Int = 0

        for (part in allParts) try {
            Integer.parseInt(part)
            numericCount++
        } catch (e: NumberFormatException) {
            break
        }

        Valid.checkBoolean(
            numericCount == 2 || numericCount == 3,
            "Cannot read version '" + rawVersionString + "', expected 2-3 numeric version parts"
        )

        val major: Int = Integer.parseInt(allParts[0])
        val minor: Int = Integer.parseInt(allParts[1])
        val versionNumber: Int = major * 100 + minor

        val resolved: V =
            if (versionNumber <= V.v1_3_AND_BELOW.versionNumber) V.v1_3_AND_BELOW else V.parse(
                versionNumber
            )
        val sub: Int = if (numericCount == 3) Integer.parseInt(allParts[2]) else 0

        setVersion(resolved, sub)
    }

    /**
     * 设置当前 Minecraft 版本。
     *
     * @param current
     * @param subversion
     */
    @Deprecated(
        """仅内部使用
	  """
    )
    @JvmStatic
    fun setVersion(current: V, subversion: Int) {
        if (MinecraftVersion.current != null) throw FoException("Version already set to " + MinecraftVersion.current + " (avoid using plugin managers to reload this plugin as they are known to cause issues)")

        if (MinecraftVersion.subversion != -1) throw FoException("Subversion already set to " + MinecraftVersion.subversion + " (avoid using plugin managers to reload this plugin as they are known to cause issues)")

        MinecraftVersion.current = current
        MinecraftVersion.subversion = subversion
    }

    /**
     * 版本包装器。
     *
     * 所有条目使用统一编码：major * 100 + minor。
     * 例如：1.21 = 121，1.8 = 108，26.1 = 2601。
     */
    enum class V(version: Int) {
        v26_2(2602),
        v26_1(2601),
        v1_21(121),
        v1_20(120),
        v1_19(119),
        v1_18(118),
        v1_17(117),
        v1_16(116),
        v1_15(115),
        v1_14(114),
        v1_13(113),
        v1_12(112),
        v1_11(111),
        v1_10(110),
        v1_9(109),
        v1_8(108),
        v1_7(107),
        v1_6(106),
        v1_5(105),
        v1_4(104),
        v1_3_AND_BELOW(103);

        internal val versionNumber: Int

        init {
            this.versionNumber = version
        }

        override fun toString(): String {
            return (this.versionNumber / 100).toString() + "." + this.versionNumber % 100
        }

        companion object {
            /**
             * 尝试从编码版本号（major * 100 + minor）获取版本。
             *
             * @param number
             * @return
             * @throws RuntimeException 若数字未找到
             */
            @Deprecated(
                """仅内部使用
		  """
            )
            @JvmStatic
            fun parse(number: Int): V {
                for (v in entries) if (v.versionNumber == number) return v

                if (number > entries[0].versionNumber) return entries[0]

                throw FoException("Invalid version number: " + number)
            }
        }
    }
}
