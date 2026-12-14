package top.brmc.devlib.menu.model

import java.util.ArrayList
import java.util.Arrays
import java.util.HashMap
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BookMeta
import org.bukkit.inventory.meta.EnchantmentStorageMeta
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.inventory.meta.LeatherArmorMeta
import org.bukkit.inventory.meta.SkullMeta
import org.bukkit.material.MaterialData
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.Valid
import top.brmc.devlib.enchant.SimpleEnchantment
import top.brmc.devlib.remain.CompColor
import top.brmc.devlib.remain.CompEnchantment
import top.brmc.devlib.remain.CompItemFlag
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.CompMetadata
import top.brmc.devlib.remain.CompMonsterEgg
import top.brmc.devlib.remain.CompProperty
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.remain.nbt.NBTItem
import com.google.common.collect.MultimapBuilder
import org.bukkit.inventory.meta.Damageable

/**
 * ItemCreator 让你可以轻松创建高度自定义的 [ItemStack]：
 * 只需调用静态的 "of" 方法，自定义你的物品，然后
 * 调用 [make] 将其转换为 Bukkit ItemStack。
 */
class ItemCreator private constructor() {
    /**
     * 用于开始构建的 [ItemStack]（如果有）。此项与 [material] 必须设置其一。
     */
    
    private var item: ItemStack? = null

    /**
     * 用于开始构建的物品元数据（如果有）。上面的参数
     * 会覆盖此项。
     */
    
    private var meta: ItemMeta? = null

    /**
     * 用于开始构建的 [CompMaterial]（如果有）。此项与 [item] 必须设置其一。
     */
    
    private var material: CompMaterial? = null

    /**
     * 物品数量。
     */
    private var amount: Int = -1

    /**
     * 物品损伤值。
     */
    private var damage: Int = -1

    /**
     * 物品名称（& 颜色代码会自动替换）。
     */
    private var name: String? = null

    /**
     * 此物品的描述（& 颜色代码会自动替换）。
     */
    private val lores: MutableList<String> = ArrayList()

    /**
     * 应用到物品上的附魔。
     */
    private val enchants: MutableMap<Enchantment, Int> = HashMap()

    /**
     * [CompItemFlag]。
     */
    private val flags: MutableList<CompItemFlag> = ArrayList()

    /**
     * 物品是否不可破坏？
     */
    private var unbreakable: Boolean = false

    /**
     * 颜色，适用于你的物品为 [LeatherArmorMeta]，
     * 或属于染色玻璃、羊毛等选定的兼容物品列表的情况。
     */
    
    private var color: CompColor? = null

    /**
     * 是否隐藏物品的所有标签（附魔、属性等）？
     */
    private var hideTags: Boolean = false

    /**
     * 物品的自定义模型数据
     */
    
    private var modelData: Int? = null

    /**
     * 是否为物品添加发光效果？（添加一个假附魔并使用 [ItemFlag]
     * 隐藏它）。在旧版 MC 上该附魔是可见的。
     */
    private var glow: Boolean = false

    /**
     * 头颅主人，适用于物品为头颅的情况。
     */
    
    private var skullOwner: String? = null

    /**
     * 头颅 URL，适用于物品为头颅的情况。
     */
    
    private var skullUrl: String? = null

    /**
     * 注入到物品中的自定义隐藏数据列表。
     */
    private val tags: MutableMap<String, String> = HashMap()

    /**
     * 如果这是一本书，可以在此设置其新页面。
     */
    
    private var bookPages: MutableList<String>? = null

    /**
     * 如果这是一本书，可以在此设置其作者。
     */
    
    private var bookAuthor: String? = null

    /**
     * 如果这是一本书，可以在此设置其标题。
     */
    
    private var bookTitle: String? = null

    // ----------------------------------------------------------------------------------------
    // Builder methods
    // ----------------------------------------------------------------------------------------
    /**
     * 设置此物品的 ItemStack。我们会在此 ItemStack 上重新应用其他所有属性，
     * 请确保它们兼容（例如 skullOwner 需要头颅 ItemStack 等）
     *
     * @param item
     * @return
     */
    fun item(item: ItemStack): ItemCreator {
        this.item = item
        return this
    }

    /**
     * 设置用于开始构建的 ItemMeta。此类中的其他所有属性
     * 都会基于此元数据构建，并具有更高优先级。
     *
     * @param meta
     * @return
     */
    fun meta(meta: ItemMeta): ItemCreator {
        this.meta = meta
        return this
    }

    /**
     * 设置物品的材质。如果已经设置了物品堆，
     * 此材质具有更高优先级。
     *
     * @param material
     * @return
     */
    fun material(material: CompMaterial): ItemCreator {
        this.material = material
        return this
    }

    /**
     * 设置要创建的 ItemStack 数量。
     *
     * @param amount
     * @return
     */
    fun amount(amount: Int): ItemCreator {
        this.amount = amount
        return this
    }

    /**
     * 设置 ItemStack 的损伤值。注意这只对
     * 某些物品（例如工具）有效。
     *
     * 参见 Damageable#setDamage(int)
     *
     * @param damage
     * @return
     */
    fun damage(damage: Int): ItemCreator {
        this.damage = damage
        return this
    }

    /**
     * 为物品设置自定义名称（& 颜色代码会自动替换）。
     *
     * @param name
     * @return
     */
    fun name(name: String): ItemCreator {
        this.name = name
        return this
    }

    /**
     * 移除物品之前的所有描述。如果你用 ItemStack 初始化了此类
     * 或已经设置了物品堆，可用它清除旧描述。
     *
     * @return
     */
    fun clearLore(): ItemCreator {
        this.lores.clear()
        return this
    }

    /**
     * 将给定描述追加到现有物品描述的末尾。
     *
     * @param lore
     * @return
     */
    fun lore(vararg lore: String): ItemCreator {
        return this.lore(Arrays.asList(*lore))
    }

    /**
     * 将给定描述追加到现有物品描述的末尾。
     *
     * @param lore
     * @return
     */
    fun lore(lore: MutableList<String>): ItemCreator {
        this.lores.addAll(lore)
        return this
    }

    /**
     * 为物品添加给定附魔。
     *
     * @param enchantment
     * @return
     */
    fun enchant(enchantment: SimpleEnchantment): ItemCreator {
        val bukkit: Enchantment = enchantment.toBukkit() ?: return this
        return this.enchant(bukkit, 1)
    }

    /**
     * 为物品添加给定附魔。
     *
     * @param enchantment
     * @return
     */
    fun enchant(enchantment: Enchantment): ItemCreator {
        return this.enchant(enchantment, 1)
    }

    /**
     * 为物品添加给定附魔。
     *
     * @param enchantment
     * @param level
     * @return
     */
    fun enchant(enchantment: SimpleEnchantment, level: Int): ItemCreator {
        val bukkit: Enchantment = enchantment.toBukkit() ?: return this
        this.enchants.put(bukkit, level)
        return this
    }

    /**
     * 为物品添加给定附魔。使用 [CompEnchantment] 可获得
     * 熟悉的名称。
     *
     * @param enchantment
     * @param level
     * @return
     */
    fun enchant(enchantment: Enchantment, level: Int): ItemCreator {
        this.enchants.put(enchantment, level)
        return this
    }

    /**
     * @see .flags
     * @param flags
     * @return
     */
    @Deprecated(
        """请改为调用 {@link #flags(CompItemFlag...)}
	  """
    )
    fun flag(vararg flags: CompItemFlag): ItemCreator {
        return this.flags(*flags)
    }

    /**
     * 为物品添加给定标志。
     *
     * @param flags
     * @return
     */
    fun flags(vararg flags: CompItemFlag): ItemCreator {
        this.flags.addAll(Arrays.asList(*flags))
        return this
    }

    /**
     * 设置物品为不可破坏。
     *
     * @param unbreakable
     * @return
     */
    fun unbreakable(unbreakable: Boolean): ItemCreator {
        this.unbreakable = unbreakable
        return this
    }

    /**
     * 设置染色或染料颜色，适用于你的物品为 [LeatherArmorMeta]，
     * 或属于染色玻璃、羊毛等选定的兼容物品列表的情况。
     *
     * @param color
     * @return
     */
    fun color(color: CompColor): ItemCreator {
        this.color = color
        return this
    }

    /**
     * 移除附加在物品描述末尾的所有附魔、属性及其他标签，
     * 这些标签通常显示为蓝色。
     *
     * @param hideTags
     * @return
     */
    fun hideTags(hideTags: Boolean): ItemCreator {
        this.hideTags = hideTags
        return this
    }

    /**
     * 设置此物品的自定义模型数据，兼容 MC 1.14+
     *
     * @param modelData
     * @return
     */
    fun modelData(modelData: Int): ItemCreator {
        this.modelData = modelData
        return this
    }

    /**
     * 使此物品发光。若已有附魔则忽略。如需隐藏附魔描述，
     * 请改为调用 [hideTags]。
     *
     * @param glow
     * @return
     */
    fun glow(glow: Boolean): ItemCreator {
        this.glow = glow
        return this
    }

    /**
     * 设置此物品的头颅主人，仅当物品为头颅时有效。
     *
     * 参见 [SkullCreator]
     *
     * @param skullOwner
     * @return
     */
    fun skullOwner(skullOwner: String): ItemCreator {
        this.skullOwner = skullOwner
        return this
    }

    /**
     * 设置此物品的头颅皮肤 URL，仅当物品为头颅时有效。
     *
     * 参见 [SkullCreator]
     *
     * @param skullUrl
     * @return
     */
    fun skullUrl(skullUrl: String): ItemCreator {
        this.skullUrl = skullUrl
        return this
    }

    /**
     * 为物品添加不可见的自定义标签，在大多数服务器上
     * 它会在保存/重启后保留（为安全起见请自行检查）。
     *
     * 要获取该标签，请使用 CompMetadata#getMetadata
     *
     * @param key
     * @param value
     * @return
     */
    fun tag(key: String, value: String): ItemCreator {
        this.tags.put(key, value)
        return this
    }

    /**
     * 如果这是一本书，设置其页面。
     *
     * @param pages
     * @return
     */
    fun bookPages(vararg pages: String): ItemCreator {
        return this.bookPages(Arrays.asList(*pages))
    }

    /**
     * 如果这是一本书，设置其页面。
     *
     * @param pages
     * @return
     */
    fun bookPages(pages: MutableList<String>): ItemCreator {
        if (this.bookPages == null) this.bookPages = ArrayList()
        this.bookPages!!.addAll(pages)
        return this
    }

    /**
     * 如果这是一本书，设置其作者。
     *
     * @param bookAuthor
     * @return
     */
    fun bookAuthor(bookAuthor: String): ItemCreator {
        this.bookAuthor = bookAuthor
        return this
    }

    /**
     * 如果这是一本书，设置其标题。
     *
     * @param bookTitle
     * @return
     */
    fun bookTitle(bookTitle: String): ItemCreator {
        this.bookTitle = bookTitle
        return this
    }

    // ----------------------------------------------------------------------------------------
    // Convenience give methods
    // ----------------------------------------------------------------------------------------
    /**
     * 便捷方法，快速将此物品添加到玩家背包
     *
     * @param player
     */
    fun give(player: Player) {
        player.getInventory().addItem(this.make())
    }

    /**
     * 便捷方法，在给定位置掉落此物品
     *
     * @param location
     */
    fun drop(location: Location) {
        location.getWorld().dropItem(location, this.make())
    }

    // ----------------------------------------------------------------------------------------
    // Constructing items
    // ----------------------------------------------------------------------------------------
    /**
     * @return
     */
    @Deprecated(
        """已不再需要，只会返回自身。不要再调用 "built().make()"，现在直接调用 "make()" 即可
	  """
    )
    fun build(): ItemCreator {
        return this
    }

    /**
     * @return
     */
    @Deprecated(
        """现在只是返回 {@link #make()}，请直接调用它
	  """
    )
    fun makeSurvival(): ItemStack {
        return this.make()
    }

    /**
     * 创建一个隐藏所有属性的不可破坏物品，适合在菜单中使用。
     *
     * @return 隐藏所有属性的新菜单工具
     */
    fun makeMenuTool(): ItemStack {
        this.hideTags = true
        return this.make()
    }

    /**
     * 根据此类的所有参数构造有效的 [ItemStack]。
     *
     * @return 构建完成的物品
     */
    fun make(): ItemStack {
        // First, make sure the ItemStack is not null (it can be null if you create this class only using material)
        Valid.checkBoolean(this.material != null || this.item != null, "Material or item must be set!")
        val baseItem: ItemStack? = this.item
        val baseMaterial: CompMaterial? = this.material
        var compiledItem: ItemStack = if (baseItem != null) baseItem.clone()!! else baseMaterial!!.toItem()!!
        var compiledMeta: Any? =
            if (Remain.hasItemMeta()) (if (this.meta != null) this.meta!!.clone() else compiledItem.getItemMeta()) else null
        // Override with given material
        if (this.material != null) {
            val material: CompMaterial = this.material!!
            compiledItem.setType(material.getMaterial())
            if (MinecraftVersion.olderThan(V.v1_13)) compiledItem.setData(
                MaterialData(
                    material.getMaterial(),
                    material.getData()
                )
            )
        }
        // Skip if air
        if (CompMaterial.isAir(compiledItem.getType())) return compiledItem
        // Apply specific material color if possible
        val color: CompColor? = this.color
        if (color != null) if (compiledItem.getType().toString().contains("LEATHER")) {
            if (MinecraftVersion.atLeast(V.v1_4)) {
                Valid.checkBoolean(
                    compiledMeta is LeatherArmorMeta,
                    "Expected a leather item, cannot apply color to " + compiledItem
                )
                (compiledMeta as LeatherArmorMeta).setColor(color.getColor())
            }
        } else  // Hack: If you put WHITE_WOOL and a color, we automatically will change the material to the colorized version
            if (MinecraftVersion.atLeast(V.v1_13)) {
                val dye: String = color.getDye()!!.toString()
                val colorableMaterials: MutableList<String> = Arrays.asList(
                    "BANNER",
                    "BED",
                    "CARPET",
                    "CONCRETE",
                    "GLAZED_TERRACOTTA",
                    "SHULKER_BOX",
                    "STAINED_GLASS",
                    "STAINED_GLASS_PANE",
                    "TERRACOTTA",
                    "WALL_BANNER",
                    "WOOL"
                )
                for (material in colorableMaterials) {
                    val suffix: String = "_" + material
                    if (compiledItem.getType().toString().endsWith(suffix)) {
                        compiledItem.setType(Material.valueOf(dye + suffix))
                        break
                    }
                }
            } else try {
                val dataValue: Byte = color.getDye()!!.getWoolData()
                compiledItem.setData(MaterialData(compiledItem.getType(), dataValue))
                compiledItem.setDurability(dataValue.toShort())
            } catch (err: NoSuchMethodError) {
            }
        // Ancient MC, ignore
        // Fix monster eggs
        if (compiledItem.getType().toString().endsWith("SPAWN_EGG") || compiledItem.getType().toString()
                .equals("MONSTER_EGG")
        ) {
            var entity: EntityType? = null
            if (MinecraftVersion.olderThan(V.v1_13)) {
                // Try to find it if already exists
                val pre: EntityType? = CompMonsterEgg.getEntity(compiledItem)
                if (pre != null && pre !== EntityType.UNKNOWN) entity = pre
            }
            if (entity == null) {
                val itemName: String = compiledItem.getType().toString()
                var entityRaw: String = itemName.replace("_SPAWN_EGG", "")
                if (entityRaw.equals("MONSTER_EGG") && this.material != null && this.material.toString()
                        .endsWith("SPAWN_EGG")
                ) entityRaw = this.material.toString().replace("_SPAWN_EGG", "")
                if ("MOOSHROOM".equals(entityRaw)) entityRaw = "MUSHROOM_COW"
                else if ("ZOMBIE_PIGMAN".equals(entityRaw)) entityRaw = "PIG_ZOMBIE"
                try {
                    entity = EntityType.valueOf(entityRaw)
                } catch (t: Throwable) {
                    // Probably version incompatible
                    Common.log("The following item could not be transformed into " + entityRaw + " egg, item: " + compiledItem)
                }
            }
            if (entity != null) compiledMeta = CompMonsterEgg.setEntity(compiledItem, entity).getItemMeta()
        }
        if (this.damage != -1) {
            try {
                compiledItem.setDurability(this.damage.toShort())
            } catch (t: Throwable) {
            }
            try {
                if (compiledMeta is Damageable) (compiledMeta as Damageable).setDamage(
                    this.damage
                )
            } catch (t: Throwable) {
            }
        }
        if (compiledMeta is SkullMeta) {
            val skullOwner: String? = this.skullOwner
            if (skullOwner != null) (compiledMeta as SkullMeta).setOwner(skullOwner)
            val skullUrl: String? = this.skullUrl
            if (skullUrl != null) compiledMeta =
                SkullCreator.metaWithUrl(compiledMeta as SkullMeta, skullUrl)
        }
        if (compiledMeta is BookMeta) {
            val bookMeta: BookMeta = compiledMeta as BookMeta
            val bookPages: MutableList<String>? = this.bookPages
            if (bookPages != null) bookMeta.setPages(Common.colorize(bookPages))
            val bookAuthor: String? = this.bookAuthor
            if (bookAuthor != null) bookMeta.setAuthor(Common.getOrEmpty(bookAuthor))
            val bookTitle: String? = this.bookTitle
            if (bookTitle != null) bookMeta.setTitle(Common.getOrEmpty(bookTitle))
            // Fix "Corrupted NBT tag" error when any of these fields are not set
            if (bookMeta.getPages() == null) bookMeta.setPages(Arrays.asList(""))
            if (bookMeta.getAuthor() == null) bookMeta.setAuthor("Anonymous")
            if (bookMeta.getTitle() == null) bookMeta.setTitle("Book")
        }
        if (compiledMeta is ItemMeta) {
            if (this.glow && this.enchants.isEmpty()) {
                (compiledMeta as ItemMeta).addEnchant(CompEnchantment.DURABILITY!!, 1, true)
                this.flags.add(CompItemFlag.HIDE_ENCHANTS)
            }
            for (entry in this.enchants.entries) {
                val enchant: Enchantment = entry.key
                val level: Int = entry.value
                if (compiledMeta is EnchantmentStorageMeta) (compiledMeta as EnchantmentStorageMeta).addStoredEnchant(
                    enchant,
                    level,
                    true
                )
                else (compiledMeta as ItemMeta).addEnchant(enchant, level, true)
            }
            val name: String? = this.name
            if (name != null && !"".equals(name)) (compiledMeta as ItemMeta).setDisplayName(Common.colorize("&r&f" + name))
            if (!this.lores.isEmpty()) {
                val coloredLores: MutableList<String> = ArrayList()
                for (lore in this.lores) if (lore != null) for (subLore in lore.split("\n")) coloredLores.add(
                    Common.colorize(
                        (if (lorePrefix != null) lorePrefix else "") + subLore
                    )
                )
                (compiledMeta as ItemMeta).setLore(coloredLores)
            }
        }
        if (this.unbreakable) {
            this.flags.add(CompItemFlag.HIDE_ATTRIBUTES)
            this.flags.add(CompItemFlag.HIDE_UNBREAKABLE)
            CompProperty.UNBREAKABLE.apply(compiledMeta!!, true)
        }
        if (this.hideTags) for (f in CompItemFlag.values()) if (!this.flags.contains(f)) this.flags.add(f)
        if (this.hideTags || this.flags.contains(CompItemFlag.HIDE_ATTRIBUTES)) try {
            (compiledMeta as ItemMeta).setAttributeModifiers(MultimapBuilder.hashKeys().hashSetValues().build())
        } catch (t: Throwable) {
        }
        // ignore
        for (flag in this.flags) try {
            (compiledMeta as ItemMeta).addItemFlags(ItemFlag.valueOf(flag.toString()))
        } catch (t: Throwable) {
        }
        // Set custom model data
        val modelData: Int? = this.modelData
        if (modelData != null && MinecraftVersion.atLeast(V.v1_14)) try {
            (compiledMeta as ItemMeta).setCustomModelData(modelData)
        } catch (t: Throwable) {
        }
        // Override with custom amount if set
        if (this.amount != -1) compiledItem.setAmount(this.amount)
        // Apply Bukkit metadata
        if (compiledMeta is ItemMeta) compiledItem.setItemMeta(compiledMeta as ItemMeta)
        //
        // From now on we have to re-set the item
        //
        // 1.7.10 hack to add glow, requires no enchants
        if (this.glow && MinecraftVersion.equals(V.v1_7) && (this.enchants == null || this.enchants.isEmpty())) {
            val nbtItem: NBTItem = NBTItem(compiledItem)
            nbtItem.removeKey("ench")
            nbtItem.addCompound("ench")
            compiledItem = nbtItem.getItem()
        }
        // Apply NBT tags
        if (MinecraftVersion.atLeast(V.v1_7)) for (entry in this.tags.entries) compiledItem =
            CompMetadata.setMetadata(compiledItem, entry.key, entry.value)
        else if (!this.tags.isEmpty() && this.item != null) Common.log("Item had unsupported tags " + this.tags + " that are not supported on MC " + MinecraftVersion.getFullVersion() + " Item: " + compiledItem)
        return compiledItem
    }

    /**
     * 物品名称（& 颜色代码会自动替换）。
     */
    fun getName(): String? {
        return this.name
    }

    companion object {
        /**
         * 自动插入在每行描述前的描述前缀。
         * 默认为 "&7"，使描述显示为灰色，而不是原版的粉色斜体。
         */
        
        private var lorePrefix: String? = "&7"
        // ----------------------------------------------------------------------------------------
        // Static access
        // ----------------------------------------------------------------------------------------
        /**
         * 便捷方法，获取已设置材质、名称和描述的新物品创建器
         *
         * @param material
         * @param name
         * @param lore
         * @return
         */
        @JvmStatic
        fun of(
            material: CompMaterial,
            name: String,
            lore: MutableCollection<String>
        ): ItemCreator {
            if (lore == null) {
                throw NullPointerException("lore is marked non-null but is null")
            }
            return of(material, name, *Common.toArray(lore))
        }

        /**
         * 便捷方法，获取已设置材质、名称和描述的新物品创建器
         *
         * @param material
         * @param name
         * @param lore
         * @return 新的物品创建器
         */
        @JvmStatic
        fun of(
            material: CompMaterial,
            name: String,
            vararg lore: String
        ): ItemCreator {
            if (lore == null) {
                throw NullPointerException("lore is marked non-null but is null")
            }
            return ItemCreator().material(material).name(name).lore(*lore).hideTags(true)
        }

        /**
         * 便捷方法，获取羊毛
         *
         * @param color 羊毛颜色
         * @return 新的物品创建器
         */
        @JvmStatic
        fun ofWool(color: CompColor): ItemCreator {
            return of(CompMaterial.makeWool(color, 1)).color(color)
        }

        /**
         * 便捷方法，获取刷怪蛋
         *
         * @param entityType
         * @return
         */
        @JvmStatic
        fun ofEgg(entityType: EntityType): ItemCreator {
            return of(CompMonsterEgg.makeEgg(entityType))
        }

        /**
         * 便捷方法，获取刷怪蛋
         *
         * @param entityType
         * @param name
         * @param lore
         * @return
         */
        @JvmStatic
        fun ofEgg(
            entityType: EntityType,
            name: String,
            vararg lore: String
        ): ItemCreator {
            return of(CompMonsterEgg.makeEgg(entityType)).name(name).lore(*lore)
        }

        /**
         * 便捷方法，创建药水
         *
         * @param potionEffect
         * @return
         */
        @JvmStatic
        fun ofPotion(potionEffect: PotionEffectType): ItemCreator {
            return ofPotion(potionEffect, 1)
        }

        /**
         * 便捷方法，创建药水
         *
         * @param potionEffect
         * @param durationTicks
         * @param level
         * @return
         */
        @JvmStatic
        fun ofPotion(
            potionEffect: PotionEffectType,
            durationTicks: Int,
            level: Int
        ): ItemCreator {
            return ofPotion(potionEffect, durationTicks, level, null)
        }

        /**
         * 便捷方法，创建药水
         *
         * @param potionEffect
         * @param level
         * @return
         */
        @JvmStatic
        fun ofPotion(potionEffect: PotionEffectType, level: Int): ItemCreator {
            return ofPotion(potionEffect, Integer.MAX_VALUE, level, null)
        }

        /**
         * 便捷方法，创建药水
         *
         * @param potionEffect
         * @param name
         * @param lore
         * @return
         */
        @JvmStatic
        fun ofPotion(
            potionEffect: PotionEffectType,
            name: String,
            vararg lore: String
        ): ItemCreator {
            return ofPotion(potionEffect, Integer.MAX_VALUE, 1, name, *lore)
        }

        /**
         * 便捷方法，创建药水
         *
         * @param effect
         * @param name
         * @param lore
         * @return
         */
        @JvmStatic
        fun ofPotion(
            effect: PotionEffect,
            name: String,
            vararg lore: String
        ): ItemCreator {
            return ofPotion(effect.getType(), Integer.MAX_VALUE, effect.getAmplifier() + 1, name, *lore)
        }

        /**
         * 便捷方法，创建药水
         *
         * @param potionEffect
         * @param durationTicks
         * @param level
         * @param name
         * @param lore
         * @return
         */
        @JvmStatic
        fun ofPotion(
            potionEffect: PotionEffectType,
            durationTicks: Int,
            level: Int,
            name: String?,
            vararg lore: String
        ): ItemCreator {
            val noLevel: Boolean = level == 0
            val item: ItemStack =
                ItemStack(if (level == 0) CompMaterial.GLASS_BOTTLE.getMaterial() else CompMaterial.POTION.getMaterial())
            if (!noLevel) Remain.setPotion(item, potionEffect, durationTicks, level)
            val builder: ItemCreator =
                Companion.of(item)
            if (name != null) builder.name(name)
            if (lore != null) builder.lore(*lore)
            return builder
        }

        /**
         * 便捷方法，获取现有物品堆的创建器
         *
         * @param item 现有物品堆
         * @return 新的物品创建器
         */
        @JvmStatic
        fun of(item: ItemStack): ItemCreator {
            val builder: ItemCreator = ItemCreator()
            val meta: ItemMeta? = item.getItemMeta()
            if (meta != null) {
                val lore: MutableList<String>? = meta.getLore()
                if (lore != null) builder.lore(lore)
            }
            return builder.item(item)
        }

        /**
         * 根据材质获取新的物品创建器
         * @param mat 现有材质
         * @return 新的物品创建器
         */
        @Deprecated(
            """为了即将到来的 PluginDevLib v7 迁移，请改为调用 {@link #of(CompMaterial)}。
	 
	  """
        )
        @JvmStatic
        fun fromMaterial(mat: CompMaterial): ItemCreator {
            return Companion.of(mat)
        }

        /**
         * 根据材质获取新的物品创建器
         *
         * @param mat 现有材质
         * @return 新的物品创建器
         */
        @JvmStatic
        fun of(mat: CompMaterial): ItemCreator {
            Valid.checkNotNull(mat, "Material cannot be null!")
            return ItemCreator().material(mat)
        }

        /**
         * 自动插入在每行描述前的描述前缀。
         * 默认为 "&7"，使描述显示为灰色，而不是原版的粉色斜体。
         */
        @JvmStatic
        fun setLorePrefix(lorePrefix: String) {
            Companion.lorePrefix = lorePrefix
        }

        /**
         * 自动插入在每行描述前的描述前缀。
         * 默认为 "&7"，使描述显示为灰色，而不是原版的粉色斜体。
         */
        
        @JvmStatic
        fun getLorePrefix(): String? {
            return lorePrefix
        }
    }
}
