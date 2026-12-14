package top.brmc.devlib

import java.util.ArrayList
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.potion.PotionEffectType
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.SerializeUtil.EnchantmentWrapper
import top.brmc.devlib.SerializeUtil.PotionWrapper
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompChatColor
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.remain.nbt.NBTItem

/**
 * 管理物品的工具类。
 */
object ItemUtil {
    // Is Minecraft older than 1.13? Storing here for best performance.
    private val LEGACY_MATERIALS: Boolean = MinecraftVersion.olderThan(V.v1_13)

    // ----------------------------------------------------------------------------------------------------
    // Enumeration - fancy names
    // ----------------------------------------------------------------------------------------------------
    /**
     * 见 [bountifyCapitalized]
     *
     * @param type
     * @return
     */
    @JvmStatic
    fun bountifyCapitalized(type: PotionEffectType): String {
        if (type == null) {
            throw NullPointerException("type is marked non-null but is null")
        }
        return PotionWrapper.getLocalizedName(type.getName())
    }

    /**
     * 见 [bountifyCapitalized]
     *
     * @param color
     * @return
     */
    @JvmStatic
    fun bountifyCapitalized(color: CompChatColor): String {
        if (color == null) {
            throw NullPointerException("color is marked non-null but is null")
        }
        return bountifyCapitalized(color.getName())
    }

    /**
     * 去掉枚举中的 _，全部转小写，最后首字母大写
     *
     * @param enumeration
     * @return
     */
    @JvmStatic
    fun bountifyCapitalized(enumeration: Enum<*>): String {
        if (enumeration == null) {
            throw NullPointerException("enumeration is marked non-null but is null")
        }
        return ChatUtil.capitalizeFully(bountify(enumeration.toString().lowercase()))
    }

    /**
     * 去掉名称中的 _，全部转小写，最后首字母大写
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun bountifyCapitalized(name: String): String {
        return ChatUtil.capitalizeFully(bountify(name))
    }

    /**
     * 将给定枚举转小写，并把 _ 替换为空格
     *
     * @param enumeration
     * @return
     */
    @JvmStatic
    fun bountify(enumeration: Enum<*>): String {
        if (enumeration == null) {
            throw NullPointerException("enumeration is marked non-null but is null")
        }
        return bountify(enumeration.toString())
    }

    /**
     * 将给定名称转小写，并把 _ 替换为空格
     *
     * @param name
     * @return
     */
    @JvmStatic
    fun bountify(name: String): String {
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        return name.lowercase().replace("_", " ")
    }

    /**
     * 返回人类可读的美化药水效果类型
     *
     * @param type
     * @return
     */
    @JvmStatic
    fun bountify(type: PotionEffectType): String {
        if (type == null) {
            throw NullPointerException("type is marked non-null but is null")
        }
        return PotionWrapper.getLocalizedName(type.getName()).lowercase()
    }

    /**
     * 返回美化的附魔名称
     *
     * @param enchant
     * @return
     */
    @JvmStatic
    fun bountify(enchant: Enchantment): String {
        if (enchant == null) {
            throw NullPointerException("enchant is marked non-null but is null")
        }
        return EnchantmentWrapper.toMinecraft(enchant.getName())
    }

    // ----------------------------------------------------------------------------------------------------
    // Comparing items
    // ----------------------------------------------------------------------------------------------------
    /**
     * 比较两个物品。若相似则返回 true。
     *
     * 两个物品在都不为 null，且类型、数据、名称和 Lore 都相同时视为相似。
     * 耐久、数量、物品旗标、附魔及其他属性会被忽略。
     *
     * @param first
     * @param second
     * @return 若物品相似则返回 true（见上文）
     */
    @JvmStatic
    fun isSimilar(first: ItemStack, second: ItemStack): Boolean {
        if (first == null || second == null) return false
        val firstAir: Boolean = CompMaterial.isAir(first.getType())
        val secondAir: Boolean = CompMaterial.isAir(second.getType())
        if ((firstAir && !secondAir) || (!firstAir && secondAir)) return false
        if (firstAir && secondAir) return true
        val idMatch: Boolean = first.getType() === second.getType()
        val isSkull: Boolean = CompMaterial.isSkull(first.getType()) && CompMaterial.isSkull(second.getType())
        var dataMatch: Boolean =
            !LEGACY_MATERIALS || isSkull || first.getData()!!.getData() === second.getData()!!
                .getData()
        val metaMatch: Boolean = Remain.hasItemMeta() && first.hasItemMeta() === second.hasItemMeta()
        if (!idMatch || !metaMatch || !(dataMatch || ((first.getType() === Material.BOW).also {
                dataMatch = it
            }))) return false
        // ItemMeta
        run {
            val f: ItemMeta = first.getItemMeta()
            val s: ItemMeta = second.getItemMeta()
            if ((f == null && s != null) || (s == null && f != null)) return false
            if (f != null && s != null) {
                val fName: String = Common.stripColors(f.getDisplayName())
                val sName: String = Common.stripColors(s.getDisplayName())
                if ((fName != null && !fName.equals(sName)) || !listMatch(
                        f.getLore(),
                        s.getLore()
                    )
                ) return false
            }
        }
        if (MinecraftVersion.atLeast(V.v1_7)) {
            val firstNbt: NBTItem = NBTItem(first)
            val secondNbt: NBTItem = NBTItem(second)
            return matchNbt(
                SimplePlugin.getNamed(),
                firstNbt,
                secondNbt
            ) && matchNbt(SimplePlugin.getNamed() + "_Item", firstNbt, secondNbt)
        }
        return true
    }

    private fun listMatch(first: MutableList<String>?, second: MutableList<String>?): Boolean {
        val f: MutableList<String> = first ?: ArrayList()
        val s: MutableList<String> = second ?: ArrayList()
        if (f.isEmpty() && s.isEmpty()) return true
        if (f.size !== s.size) return false
        for (i in 0..<f.size) {
            val firstString: String = f.get(i)
            val secondString: String = s.get(i)
            if (!Common.stripColors(firstString).equals(Common.stripColors(secondString))) return false
        }
        return true
    }

    // Compares the NBT string tag of two items
    private fun matchNbt(key: String, firstNbt: NBTItem, secondNbt: NBTItem): Boolean {
        val firstHas: Boolean = firstNbt.hasTag(key)
        val secondHas: Boolean = secondNbt.hasTag(key)
        if (!firstHas && !secondHas) return true // nothing has, essentially same
        else if (firstHas && !secondHas || !firstHas && secondHas) return false // one has but another hasn't, cannot be same

        return firstNbt.getString(key).equals(secondNbt.getString(key))
    }
}
