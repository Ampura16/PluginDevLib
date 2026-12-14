package top.brmc.devlib.remain

import java.util.ArrayList
import org.bukkit.Color
import org.bukkit.DyeColor
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.exception.FoException

/**
 * 一个工具类，可以轻松地在 [DyeColor] 与 [CompChatColor] 之间转换
 */
class CompColor private constructor(name: String?, dye: DyeColor?, chatColor: CompChatColor?, legacyName: String?) {
    /**
     * toString 表示
     */
    private val name: String?

    /**
     * [DyeColor] 表示
     */
    private val dye: DyeColor?

    /**
     * [CompChatColor] 表示
     */
    private val chatColor: CompChatColor

    /**
     * 旧版染料/聊天颜色名称，没有则为 null
     */
    private val legacyName: String

    /**
     * 关联的 HEX 颜色，未设置则为 null
     */
    private var color: Color? = null

    private constructor(color: Color) : this(null, null, null) {
        this.color = color
    }

    private constructor(name: String?, dye: DyeColor?) : this(name, dye, null)

    private constructor(name: String?, dye: DyeColor?, chatColor: CompChatColor?) : this(name, dye, chatColor, null)

    init {
        this.name = name
        this.dye = dye
        this.chatColor =
            if (chatColor == null) if (name != null) CompChatColor.of(name) else CompChatColor.WHITE else chatColor
        this.legacyName = if (legacyName == null) "" else Common.getOrEmpty(legacyName)
        values.add(this)
    }

    /**
     * 获取 bukkit 颜色
     *
     * @return
     */
    fun getColor(): Color {
        return this.color ?: this.dye!!.getColor()
    }

    /**
     * 转换为羊毛材质
     *
     * @return
     */
    fun getWool(): CompMaterial {
        return toWool(this.chatColor)
    }

    override fun toString(): String {
        return this.name ?: ""
    }

    /**
     * toString 表示
     */
    fun getName(): String? {
        return this.name
    }

    /**
     * [DyeColor] 表示
     */
    fun getDye(): DyeColor? {
        return this.dye
    }

    /**
     * [CompChatColor] 表示
     */
    fun getChatColor(): CompChatColor {
        return this.chatColor
    }

    companion object {
        /**
         * 所有原生值的列表
         */
        private val values: MutableList<CompColor> = ArrayList()

        /**
         * 蓝色
         */
        @JvmField
        val BLUE: CompColor = CompColor("BLUE", DyeColor.BLUE)

        /**
         * 黑色
         */
        @JvmField
        val BLACK: CompColor = CompColor("BLACK", DyeColor.BLACK)

        /**
         * 深青色（青色）
         */
        @JvmField
        val DARK_AQUA: CompColor = CompColor("DARK_AQUA", DyeColor.CYAN)

        /**
         * 深蓝色，在染料颜色中称为 BLUE
         */
        @JvmField
        val DARK_BLUE: CompColor = CompColor("DARK_BLUE", DyeColor.BLUE)

        /**
         * 青色（在染料颜色中称为淡蓝色）
         */
        @JvmField
        val AQUA: CompColor = CompColor("AQUA", DyeColor.LIGHT_BLUE)

        /**
         * 淡灰色，以前称为 silver（兼容所有 MC 版本）
         */
        @JvmField
        val GRAY: CompColor = CompColor(
            "GRAY",
            getEnum("LIGHT_GRAY", "SILVER", DyeColor::class.java),
            null,
            "SILVER"
        )

        /**
         * 深灰色，在染料颜色中称为 gray
         */
        @JvmField
        val DARK_GRAY: CompColor = CompColor("DARK_GRAY", DyeColor.GRAY)

        /**
         * 深绿色，在染料颜色中称为 green
         */
        @JvmField
        val DARK_GREEN: CompColor =
            CompColor("DARK_GREEN", DyeColor.GREEN)

        /**
         * 绿色，在染料颜色中称为 lime
         */
        @JvmField
        val GREEN: CompColor = CompColor("GREEN", DyeColor.LIME)

        /**
         * 金色，在染料颜色中称为 orange
         */
        @JvmField
        val GOLD: CompColor = CompColor("GOLD", DyeColor.ORANGE)

        /**
         * 棕色
         *
         * 注意：此颜色没有对应的 [CompChatColor]，
         * 因此会使用 GOLD 聊天颜色代替
         */
        @JvmField
        val BROWN: CompColor =
            CompColor("BROWN", DyeColor.BROWN, CompChatColor.GOLD)

        /**
         * 深红色，在染料颜色中称为 red
         */
        @JvmField
        val DARK_RED: CompColor = CompColor("DARK_RED", DyeColor.RED)

        /**
         * 红色
         */
        @JvmField
        val RED: CompColor = CompColor("RED", DyeColor.RED)

        /**
         * 白色
         */
        @JvmField
        val WHITE: CompColor = CompColor("WHITE", DyeColor.WHITE)

        /**
         * 黄色
         */
        @JvmField
        val YELLOW: CompColor = CompColor("YELLOW", DyeColor.YELLOW)

        /**
         * 深紫色，在染料颜色中称为 purple
         */
        @JvmField
        val DARK_PURPLE: CompColor =
            CompColor("DARK_PURPLE", DyeColor.PURPLE)

        /**
         * 淡紫色，在染料颜色中称为 magenta
         */
        @JvmField
        val LIGHT_PURPLE: CompColor =
            CompColor("LIGHT_PURPLE", DyeColor.MAGENTA)

        /**
         * 粉红色
         *
         * 注意：此颜色没有对应的 [CompChatColor]，
         * 因此会使用 LIGHT_PURPLE 聊天颜色代替
         */
        @JvmField
        val PINK: CompColor =
            CompColor("PINK", DyeColor.PINK, CompChatColor.LIGHT_PURPLE)
        // ----------------------------------------------------------------------------------------------------
        // Static access
        // ----------------------------------------------------------------------------------------------------
        /**
         * 尝试按主名称查找枚举，失败则按次名称查找，
         * 仍失败则返回 null
         *
         * @param newName
         * @param oldName
         * @param clazz
         * @return
         */
        private fun <T : Enum<T>> getEnum(newName: String, oldName: String, clazz: Class<T>): T? {
            var en: T? = ReflectionUtil.lookupEnumSilent(clazz, newName)
            if (en == null) en = ReflectionUtil.lookupEnumSilent(clazz, oldName)
            return en
        }

        /**
         * 根据羊毛数据值创建新的兼容染料
         *
         * @param data
         * @return
         */
        @JvmStatic
        fun fromWoolData(data: Byte): CompColor {
            return fromDye(DyeColor.getByWoolData(data))
        }

        /**
         * 根据名称创建新的兼容染料
         *
         * @param color
         * @return
         */
        @JvmStatic
        fun fromColor(color: Color): CompColor {
            return fromName(
                "#" + Integer.toHexString(color.asRGB()).substring(2)
            )
        }

        /**
         * 根据名称创建新的兼容染料。名称也可以是有效的
         * RGB：#123456
         *
         * @param name
         * @return
         */
        @JvmStatic
        fun fromName(name: String): CompColor {
            // Support HEX colors
            var name: String = name
            if (name.startsWith("#") && name.length === 7) return CompColor(
                Color.fromRGB(
                    Integer.parseInt(name.substring(1, 3), 16),
                    Integer.parseInt(name.substring(3, 5), 16),
                    Integer.parseInt(name.substring(5, 7), 16)
                )
            )
            name = name.uppercase()
            for (comp in values()) if (comp.chatColor.toString()
                    .equals(name) || comp.dye.toString().equals(name) || comp.legacyName.equals(name)
            ) return comp
            throw IllegalArgumentException("Could not get CompColor from name: " + name)
        }

        /**
         * 根据 bukkit 染料创建新的兼容染料
         *
         * @param dye
         * @return
         */
        @JvmStatic
        fun fromDye(dye: DyeColor?): CompColor {
            for (comp in values()) if (comp.dye === dye || comp.legacyName.equals(
                    dye.toString()
                )
            ) return comp
            throw IllegalArgumentException("Could not get CompColor from DyeColor." + dye.toString())
        }

        /**
         * 根据给定聊天颜色返回 [CompColor]
         *
         * @param color
         * @return
         */
        @JvmStatic
        fun fromChatColor(color: CompChatColor): CompColor {
            for (comp in values()) if (comp.chatColor === color || comp.legacyName.equals(
                    color.toString()
                , ignoreCase = true)
            ) return comp
            throw FoException("Could not get CompColor from ChatColor." + color.getName())
        }

        // ----------------------------------------------------------------------------------------------------
        // Converters
        // ----------------------------------------------------------------------------------------------------
        /**
         * 将聊天颜色转换为染料颜色
         *
         * @param color
         * @return
         */
        @JvmStatic
        fun toDye(color: CompChatColor): DyeColor {
            val c: CompColor =
                fromName(color.getName())
            return c.getDye() ?: DyeColor.WHITE
        }

        /**
         * 将染料颜色转换为聊天颜色
         *
         * @param dye
         * @return
         */
        @JvmStatic
        fun toColor(dye: DyeColor): CompChatColor {
            for (color in values()) if (color.getDye() === dye) return color.getChatColor()
            return CompChatColor.WHITE
        }

        /**
         * 返回彩色混凝土（若当前 MC 版本不支持则返回羊毛）
         *
         * @param color
         * @return
         */
        @JvmStatic
        fun toConcrete(color: CompChatColor): CompMaterial? {
            val wool: CompMaterial = toWool(color)
            return CompMaterial.fromString(
                wool.toString()
                    .replace("_WOOL", if (MinecraftVersion.olderThan(V.v1_12)) "_STAINED_GLASS" else "_CONCRETE")
            )
        }

        /**
         * 根据给定聊天颜色创建彩色羊毛
         *
         * @param color
         * @return
         */
        @JvmStatic
        fun toWool(color: CompChatColor): CompMaterial {
            val comp: CompColor = fromChatColor(color)
            if (comp == AQUA) return CompMaterial.LIGHT_BLUE_WOOL
            if (comp == BLACK) return CompMaterial.BLACK_WOOL
            if (comp == BLUE) return CompMaterial.BLUE_WOOL
            if (comp == BROWN) return CompMaterial.BROWN_WOOL
            if (comp == DARK_AQUA) return CompMaterial.CYAN_WOOL
            if (comp == DARK_BLUE) return CompMaterial.BLUE_WOOL
            if (comp == DARK_GRAY) return CompMaterial.GRAY_WOOL
            if (comp == DARK_GREEN) return CompMaterial.GREEN_WOOL
            if (comp == DARK_PURPLE) return CompMaterial.PURPLE_WOOL
            if (comp == DARK_RED) return CompMaterial.RED_WOOL
            if (comp == GOLD) return CompMaterial.ORANGE_WOOL
            if (comp == GRAY) return CompMaterial.LIGHT_GRAY_WOOL
            if (comp == GREEN) return CompMaterial.LIME_WOOL
            if (comp == LIGHT_PURPLE) return CompMaterial.MAGENTA_WOOL
            if (comp == PINK) return CompMaterial.PINK_WOOL
            if (comp == RED) return CompMaterial.RED_WOOL
            if (comp == WHITE) return CompMaterial.WHITE_WOOL
            if (comp == YELLOW) return CompMaterial.YELLOW_WOOL
            return CompMaterial.WHITE_WOOL
        }

        // ----------------------------------------------------------------------------------------------------
        // Leftovers from when this class was an enum
        // ----------------------------------------------------------------------------------------------------
        /**
         * 返回所有预定义颜色
         *
         * @return
         */
        @JvmStatic
        fun values(): Array<CompColor> {
            return values.toTypedArray()
        }
    }
}
