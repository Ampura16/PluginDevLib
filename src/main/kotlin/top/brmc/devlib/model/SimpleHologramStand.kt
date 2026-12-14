package top.brmc.devlib.model

import org.bukkit.Location
import org.bukkit.entity.ArmorStand
import org.bukkit.entity.Entity
import org.bukkit.inventory.ItemStack
import org.bukkit.util.Consumer
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial

/**
 */
class SimpleHologramStand : SimpleHologram {
    /**
     * 此全息图所显示的物品或材质
     */
    private val itemOrMaterial: Any

    /**
     * 此盔甲架是否为小型？
     */
    private var small: Boolean = false

    /**
     * 此盔甲架是否发光？
     */
    private var glowing: Boolean = false

    /**
     * 使用盔甲架创建一个显示给定物品堆的简单全息图
     *
     * @param spawnLocation
     * @param item
     */
    constructor(spawnLocation: Location, item: ItemStack) : super(spawnLocation) {
        this.itemOrMaterial = item
    }

    /**
     * 使用盔甲架创建一个显示给定材质的简单全息图
     *
     * @param spawnLocation
     * @param material
     */
    constructor(spawnLocation: Location, material: CompMaterial) : super(spawnLocation) {
        this.itemOrMaterial = material
    }

    /**
     * @see top.brmc.devlib.model.SimpleHologram.createEntity
     */
    protected override fun createEntity(): Entity {
        val item: ItemCreator
        if (this.itemOrMaterial is ItemStack) item = ItemCreator.of(this.itemOrMaterial as ItemStack)
        else item = ItemCreator.of(this.itemOrMaterial as CompMaterial)
        if (MinecraftVersion.atLeast(MinecraftVersion.V.v1_11)) {
            val consumer: Consumer<ArmorStand> = Consumer { armorStand ->
                armorStand.setGravity(false)
                armorStand.setHelmet(item.glow(this.glowing).make())
                armorStand.setVisible(false)
                armorStand.setSmall(this.small)
            }
            return this.getLastTeleportLocation().getWorld()
                .spawn(this.getLastTeleportLocation(), ArmorStand::class.java, consumer)
        } else {
            val armorStand: ArmorStand =
                this.getLastTeleportLocation().getWorld().spawn(this.getLastTeleportLocation(), ArmorStand::class.java)
            armorStand.setGravity(false)
            armorStand.setHelmet(item.glow(this.glowing).make())
            armorStand.setVisible(false)
            armorStand.setSmall(this.small)
            return armorStand
        }
    }

    /**
     * @param glowing
     * @return
     */
    fun setGlowing(glowing: Boolean): SimpleHologram {
        this.glowing = glowing
        return this
    }

    /**
     * @param small 要设置的小型状态
     * @return
     */
    fun setSmall(small: Boolean): SimpleHologram {
        this.small = small
        return this
    }

    /**
     * 此全息图所显示的物品或材质
     */
    fun getItemOrMaterial(): Any {
        return this.itemOrMaterial
    }

    /**
     * 此盔甲架是否为小型？
     */
    fun isSmall(): Boolean {
        return this.small
    }

    /**
     * 此盔甲架是否发光？
     */
    fun isGlowing(): Boolean {
        return this.glowing
    }
}
