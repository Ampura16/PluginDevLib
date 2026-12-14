package top.brmc.devlib.remain

import java.util.HashSet
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Enderman
import org.bukkit.entity.HumanEntity
import org.bukkit.entity.LivingEntity
import org.bukkit.inventory.EntityEquipment
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.exception.FoException

/**
 * 表示 EquipmentSlot
 */
enum class CompEquipmentSlot(key: String, bukkitName: String) {
    HAND("HAND", "HAND"),

    /**
     * 需要 Minecraft 1.9+
     */
    OFF_HAND("OFF_HAND", "OFF_HAND"), HEAD("HEAD", "HELMET"), CHEST("CHEST", "CHESTPLATE"), LEGS(
        "LEGS",
        "LEGGINGS"
    ),
    FEET("FEET", "BOOTS"),

    /**
     * 狼、马和羊驼的身体护甲，需要 Minecraft 1.20.5+
     */
    BODY("BODY", "BODY"),

    /**
     * 可骑乘动物的鞍，需要 Minecraft 1.21.5+
     */
    SADDLE("SADDLE", "SADDLE");

    /**
     * 可本地化的键
     */
    private val key: String

    /**
     * 备用的 Bukkit 名称。
     */
    private val bukkitName: String

    /**
     * 将给定物品应用到给定实体的此装备槽
     *
     * @param entity
     * @param itemCreator
     */
    fun applyTo(entity: LivingEntity, itemCreator: ItemCreator) {
        this.applyTo(entity, itemCreator.make(), null)
    }

    /**
     * 将给定物品应用到给定实体的此装备槽，
     * 可选掉落几率范围为 0 到 1.0
     *
     * @param entity
     * @param itemCreator
     * @param dropChance
     */
    fun applyTo(entity: LivingEntity, itemCreator: ItemCreator, dropChance: Double?) {
        this.applyTo(entity, itemCreator.make(), dropChance)
    }

    /**
     * 将给定物品应用到给定实体的此装备槽
     *
     * @param entity
     * @param material
     */
    fun applyTo(entity: LivingEntity, material: CompMaterial) {
        this.applyTo(entity, material.toItem(), null)
    }

    /**
     * 将给定物品应用到给定实体的此装备槽，
     * 可选掉落几率范围为 0 到 1.0
     *
     * @param entity
     * @param material
     * @param dropChance
     */
    fun applyTo(entity: LivingEntity, material: CompMaterial, dropChance: Double?) {
        this.applyTo(entity, material.toItem(), dropChance)
    }

    /**
     * 将给定物品应用到给定实体的此装备槽
     *
     * @param entity
     * @param material
     */
    fun applyTo(entity: LivingEntity, material: Material) {
        this.applyTo(entity, ItemStack(material), null)
    }

    /**
     * 将给定物品应用到给定实体的此装备槽，
     * 可选掉落几率范围为 0 到 1.0
     *
     * @param entity
     * @param material
     * @param dropChance
     */
    fun applyTo(entity: LivingEntity, material: Material, dropChance: Double?) {
        this.applyTo(entity, ItemStack(material), dropChance)
    }

    /**
     * 将给定物品应用到给定实体的此装备槽
     *
     * @param entity
     * @param item
     */
    fun applyTo(entity: LivingEntity, item: ItemStack) {
        this.applyTo(entity, item, null)
    }

    /**
     * 清空此装备槽。
     *
     * @param entity
     */
    fun clear(entity: LivingEntity) {
        this.applyTo(entity, null as ItemStack?, null as Double?)
    }

    /**
     * 将给定物品应用到给定实体的此装备槽，
     * 可选掉落几率范围为 0 到 1.0
     *
     * @param entity
     * @param item
     * @param dropChance
     */
    fun applyTo(entity: LivingEntity, item: ItemStack?, dropChance: Double?) {
        var item: ItemStack? = item
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        val equipment: EntityEquipment =
            (if (entity is LivingEntity) entity.getEquipment() else null)
                ?: throw FoException()
        Valid.checkNotNull(equipment)
        val lacksDropChance: Boolean =
            entity is HumanEntity || entity.getType().toString().equals("ARMOR_STAND") || entity.getType().toString()
                .equals("MANNEQUIN")
        if (MinecraftVersion.olderThan(V.v1_9) && item == null) item = ItemStack(Material.AIR)
        when (this) {
            HAND -> if (entity is Enderman) {
                val enderman: Enderman = entity as Enderman
                if (item != null && item.getType().isBlock()) try {
                    enderman.setCarriedBlock(Bukkit.createBlockData(item.getType()))
                } catch (t: Throwable) {
                    enderman.setCarriedMaterial(item.getData()!!)
                }
            } else {
                equipment.setItemInHand(item)
                if (dropChance != null && !lacksDropChance) equipment.setItemInHandDropChance(dropChance.toFloat())
            }

            OFF_HAND -> {
                Valid.checkBoolean(
                    MinecraftVersion.atLeast(V.v1_9),
                    "Setting off hand item requires Minecraft 1.9+"
                )
                equipment.setItemInOffHand(item)
                if (dropChance != null && !lacksDropChance) equipment.setItemInOffHandDropChance(dropChance.toFloat())
            }

            HEAD -> {
                equipment.setHelmet(item)
                if (dropChance != null && !lacksDropChance) equipment.setHelmetDropChance(dropChance.toFloat())
            }

            CHEST -> {
                equipment.setChestplate(item)
                if (dropChance != null && !lacksDropChance) equipment.setChestplateDropChance(dropChance.toFloat())
            }

            LEGS -> {
                equipment.setLeggings(item)
                if (dropChance != null && !lacksDropChance) equipment.setLeggingsDropChance(dropChance.toFloat())
            }

            FEET -> {
                equipment.setBoots(item)
                if (dropChance != null && !lacksDropChance) equipment.setBootsDropChance(dropChance.toFloat())
            }

            BODY, SADDLE -> this.applyToModernSlot(
                equipment,
                item,
                dropChance,
                lacksDropChance
            )
        }
    }

    /*
	 * Body armor and saddles never had a dedicated EntityEquipment setter, they are
	 * only reachable through the slot based API added in Minecraft 1.9.
	 */
    private fun applyToModernSlot(
        equipment: EntityEquipment,
        item: ItemStack?,
        dropChance: Double?,
        lacksDropChance: Boolean
    ) {
        val bukkitSlot: EquipmentSlot = ReflectionUtil.lookupEnumSilent(EquipmentSlot::class.java, this.bukkitName)
            ?: throw FoException(
                "Equipment slot " + this.name + " requires Minecraft " +
                    (if (this == BODY) "1.20.5" else "1.21.5") +
                    "+, running on " + MinecraftVersion.getFullVersion()
            )
        equipment.setItem(bukkitSlot, item)
        if (dropChance != null && !lacksDropChance) equipment.setDropChance(bukkitSlot, dropChance.toFloat())
    }

    /**
     * 返回此装备的 Bukkit 名称，
     * 找不到则抛出错误
     *
     * @return
     */
    fun getBukkitName(): String {
        Valid.checkNotNull(
            this.bukkitName,
            "CompEquipmentSlot." + this.name + " does not have a Bukkit counterpart!"
        )
        return this.bukkitName
    }

    /**
     * 返回此装备对应的 Bukkit 装备槽，
     * 找不到则抛出错误
     *
     * @return
     */
    fun toBukkit(): EquipmentSlot? {
        return ReflectionUtil.lookupEnum(EquipmentSlot::class.java, this.getBukkitName())
    }

    override fun toString(): String {
        return this.key.uppercase()
    }


    /**
     * 表示盔甲的主要材质类型，例如皮革或钻石
     */
    enum class Type {
        LEATHER, CHAINMAIL, IRON, GOLD, DIAMOND, NETHERITE;

        companion object {
            /**
             * 尝试将盔甲材质（任意头盔、胸甲、护腿或靴子）
             * 按其类型解析为材质类型（例如 iron_helmet -> iron）
             *
             * @param armorMaterial
             * @return
             */
            @JvmStatic
            fun fromArmor(armorMaterial: CompMaterial): Type {
                val n: String = armorMaterial.name
                Valid.checkBoolean(
                    n.contains("LEATHER") || n.contains("CHAINMAIL") || n.contains("IRON") || n.contains(
                        "GOLD"
                    ) || n.contains("DIAMOND") || n.contains("NETHERITE"),
                    "Only leather to netherite armors are supported, not: " + armorMaterial
                )
                return valueOf(n.split("_")[0])
            }
        }
    }

    init {
        this.key = key
        this.bukkitName = bukkitName
    }

    /**
     * 可本地化的键
     */
    fun getKey(): String {
        return this.key
    }

    companion object {
        /**
         * 尝试根据给定键解析装备槽，找不到则
         * 抛出错误
         *
         * @param key
         * @return
         */
        @JvmStatic
        fun fromKey(key: String): CompEquipmentSlot {
            var key: String = key
            key = key.uppercase().replace(" ", "_")
            for (slot in entries) if (slot.key.equals(key) || slot.bukkitName.equals(
                    key
                )
            ) return slot
            throw IllegalArgumentException("No such comp equipment slot: " + key + " Available: " + entries.toTypedArray())
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定颜色、
         * 不会掉落的皮革盔甲。
         *
         * @param entity
         * @param color
         */
        @JvmStatic
        fun applyArmor(entity: LivingEntity, color: CompColor) {
            applyArmor(entity, color, 0.0, HashSet())
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定颜色、
         * 不会掉落的皮革盔甲。
         *
         * @param entity
         * @param color
         * @param ignoredSlots
         */
        @JvmStatic
        fun applyArmor(
            entity: LivingEntity,
            color: CompColor,
            ignoredSlots: MutableSet<CompEquipmentSlot>
        ) {
            applyArmor(entity, color, 0.0, ignoredSlots)
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定颜色的皮革盔甲
         *
         * @param entity
         * @param color
         * @param dropChance
         */
        @JvmStatic
        fun applyArmor(entity: LivingEntity, color: CompColor, dropChance: Double) {
            applyArmor(entity, color, dropChance, HashSet())
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定颜色的皮革盔甲
         *
         * @param entity
         * @param color
         * @param dropChance
         * @param ignoredSlots
         */
        @JvmStatic
        fun applyArmor(
            entity: LivingEntity,
            color: CompColor,
            dropChance: Double?,
            ignoredSlots: MutableSet<CompEquipmentSlot>
        ) {
            if (!ignoredSlots.contains(HEAD)) HEAD.applyTo(
                entity,
                ItemCreator.fromMaterial(CompMaterial.LEATHER_HELMET).color(color).make(),
                dropChance
            )
            if (!ignoredSlots.contains(CHEST)) CHEST.applyTo(
                entity,
                ItemCreator.fromMaterial(CompMaterial.LEATHER_CHESTPLATE).color(color).make(),
                dropChance
            )
            if (!ignoredSlots.contains(LEGS)) LEGS.applyTo(
                entity,
                ItemCreator.fromMaterial(CompMaterial.LEATHER_LEGGINGS).color(color).make(),
                dropChance
            )
            if (!ignoredSlots.contains(FEET)) FEET.applyTo(
                entity,
                ItemCreator.fromMaterial(CompMaterial.LEATHER_BOOTS).color(color).make(),
                dropChance
            )
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定类型的盔甲，
         * 掉落几率为 0
         *
         * @param entity
         * @param type
         */
        @JvmStatic
        fun applyArmor(entity: LivingEntity, type: Type) {
            applyArmor(entity, type, 0.0, HashSet())
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定类型的盔甲，
         * 掉落几率为 0
         *
         * @param entity
         * @param type
         * @param ignoredSlots
         */
        @JvmStatic
        fun applyArmor(
            entity: LivingEntity,
            type: Type,
            ignoredSlots: MutableSet<CompEquipmentSlot>
        ) {
            applyArmor(entity, type, 0.0, ignoredSlots)
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定类型的盔甲
         *
         * @param entity
         * @param type
         * @param dropChance
         */
        @JvmStatic
        fun applyArmor(
            entity: LivingEntity,
            type: Type,
            dropChance: Double
        ) {
            applyArmor(entity, type, dropChance, HashSet())
        }

        /**
         * 便捷快捷方法，快速为实体穿上一整套给定类型的盔甲
         *
         * @param entity
         * @param type
         * @param dropChance
         * @param ignoredSlots
         */
        @JvmStatic
        fun applyArmor(
            entity: LivingEntity,
            type: Type,
            dropChance: Double?,
            ignoredSlots: MutableSet<CompEquipmentSlot>
        ) {
            // Compatibility
            var type: Type = type
            if (type == Type.NETHERITE && MinecraftVersion.olderThan(V.v1_16)) type =
                Type.DIAMOND
            val name: String =
                if (type == Type.GOLD) "GOLDEN" else type.toString()
            if (!ignoredSlots.contains(HEAD)) HEAD.applyTo(
                entity,
                CompMaterial.valueOf(name.toString() + "_HELMET").toItem(),
                dropChance
            )
            if (!ignoredSlots.contains(CHEST)) CHEST.applyTo(
                entity,
                CompMaterial.valueOf(name.toString() + "_CHESTPLATE").toItem(),
                dropChance
            )
            if (!ignoredSlots.contains(LEGS)) LEGS.applyTo(
                entity,
                CompMaterial.valueOf(name.toString() + "_LEGGINGS").toItem(),
                dropChance
            )
            if (!ignoredSlots.contains(FEET)) FEET.applyTo(
                entity,
                CompMaterial.valueOf(name.toString() + "_BOOTS").toItem(),
                dropChance
            )
        }
    }
}
