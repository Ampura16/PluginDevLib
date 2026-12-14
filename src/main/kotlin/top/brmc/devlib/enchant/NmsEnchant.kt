package top.brmc.devlib.enchant

import org.bukkit.enchantments.Enchantment

/**
 * 表示在注册自定义附魔时 PluginDevLib 与服务器之间的桥梁。
 */
interface NmsEnchant {
    /**
     * 将该附魔注册到服务器中。
     *
     * 注意：部分版本（如 1.20+）要求你先在插件加载时解冻注册表！
     * （完成后请务必在 onEnable 末尾将其重新冻结）。
     *
     * 注意：对于所有继承 [SimpleEnchantment] 的类，PluginDevLib 会自动调用此方法
     */
    fun register()

    /**
     * 返回此自定义附魔对应的 Bukkit Enchantment 类。
     *
     * @return
     */
    fun toBukkit(): Enchantment
}
