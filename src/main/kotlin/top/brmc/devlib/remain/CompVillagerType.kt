package top.brmc.devlib.remain

import org.bukkit.entity.Villager
import top.brmc.devlib.ReflectionUtil

/**
 * 村民类型的兼容枚举。
 */
enum class CompVillagerType(enumName: String) {
    DESERT("DESERT"), JUNGLE("JUNGLE"), PLAINS("PLAINS"), SAVANNA("SAVANNA"), SNOW("SNOW"), SWAMP("SWAMP"), TAIGA("TAIGA");

    private val enumName: String

    /**
     * 以 Bukkit 枚举形式返回村民职业
     *
     * @return
     */
    fun toBukkit(): Villager.Type? {
        return ReflectionUtil.lookupEnum(Villager.Type::class.java, this.enumName)
    }

    /**
     * 将此职业应用到给定村民
     *
     * @param villager
     */
    fun apply(villager: Villager) {
        val type: Villager.Type = this.toBukkit() ?: return
        villager.setVillagerType(type)
    }

    init {
        this.enumName = enumName
    }

    fun getEnumName(): String {
        return this.enumName
    }

    companion object {
        /**
         * 将名称转换为职业
         *
         * @param name
         * @return
         */
        @JvmStatic
        fun convertNameToBukkit(name: String): Villager.Type? {
            for (type in entries) if (type.getEnumName()
                    .equals(name, ignoreCase = true)
            ) return type.toBukkit()
            return ReflectionUtil.lookupEnum(Villager.Type::class.java, name)
        }
    }
}
