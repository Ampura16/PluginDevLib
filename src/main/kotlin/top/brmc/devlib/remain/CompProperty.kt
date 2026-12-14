package top.brmc.devlib.remain

import java.lang.reflect.Method
import java.util.HashMap
import org.bukkit.Bukkit
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.inventory.meta.ItemMeta
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.remain.nbt.NBTEntity

/**
 * 用于为某些 Bukkit 类（如物品或实体）
 * 应用“属性”的便捷类
 *
 * 它本质上是调用那些并非所有 MC 版本都提供的方法，
 * 从而避免你的插件出错。
 *
 * 如果这些方法不可用，则不会应用任何内容。
 */
enum class CompProperty(requiredClass: Class<*>, setterMethodType: Class<*>) {
    // ItemMeta
    /**
     * ItemMeta 的不可破坏属性
     */
    UNBREAKABLE(ItemMeta::class.java, Boolean::class.javaPrimitiveType!!),  // Entity

    /**
     * 实体发光属性，目前仅支持白色
     */
    GLOWING(Entity::class.java, Boolean::class.javaPrimitiveType!!),

    /**
     * 实体 AI 寻路属性
     */
    AI(Entity::class.java, Boolean::class.javaPrimitiveType!!),

    /**
     * 实体重力属性
     */
    GRAVITY(Entity::class.java, Boolean::class.javaPrimitiveType!!),

    /**
     * 静音实体属性，控制实体是否发出声音
     */
    SILENT(Entity::class.java, Boolean::class.javaPrimitiveType!!),

    /**
     * 实体无敌模式属性
     */
    INVULNERABLE(Entity::class.java, Boolean::class.javaPrimitiveType!!),

    /**
     * 设置此实体是否会与其他实体发生碰撞。
     */
    COLLIDABLE(LivingEntity::class.java, Boolean::class.javaPrimitiveType!!);

    /**
     * 此枚举适用的类，例如 [Entity]
     */
    private val requiredClass: Class<*>

    /**
     * “setter”字段的类型，例如 setSilent 方法接受 boolean
     */
    private val setterMethodType: Class<*>
    private val isAvailable: MutableMap<Class<*>, Boolean> = HashMap()
    private val cachedMethods: MutableMap<Class<*>, Method> = HashMap()

    /**
     * 将该属性应用到实体。类必须与此属性的 [getRequiredClass] 兼容。
     *
     * 示例：SILENT.apply(myZombieEntity, true)
     *
     * @param instance
     * @param key
     */
    fun apply(instance: Any, key: Any) {
        Valid.checkNotNull(instance, "instance is null!")
        Valid.checkBoolean(
            this.requiredClass.isAssignableFrom(instance.javaClass),
            this.toString() + " accepts " + this.requiredClass.getSimpleName() + ", not " + instance.javaClass
                .getSimpleName()
        )
        val method: Method? = this.getMethod(instance.javaClass)
        if (method == null) this.applyLegacy(instance, key)
        else try {
            ReflectionUtil.invoke(method, instance, key)
        } catch (t: Throwable) {
            if (MinecraftVersion.olderThan(V.values()[0])) this.applyLegacy(instance, key)
            else  // Print error when on latest MC version
                t.printStackTrace()
        }
    }

    private fun applyLegacy(instance: Any, key: Any) {
        if (instance == null) {
            throw NullPointerException("instance is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        Valid.checkBoolean(
            Bukkit.isPrimaryThread(),
            "Cannot call CompProperty." + this + ".applyLegacy(" + instance.javaClass
                .getSimpleName() + ") async on " + instance
        )
        if (instance is Entity) {
            val nbtEntity: NBTEntity = NBTEntity(instance as Entity)
            val has: Boolean = java.lang.Boolean.parseBoolean(key.toString())
            if (this == INVULNERABLE) nbtEntity.setInteger(
                "Invulnerable",
                if (has) 1 else 0
            )
            else if (this == AI) nbtEntity.setInteger(
                "NoAI",
                if (has) 0 else 1
            )
            else if (this == GRAVITY) nbtEntity.setInteger(
                "NoGravity",
                if (has) 0 else 1
            )
        }
        if (instance is ItemMeta) if (this == UNBREAKABLE) try {
            val has: Boolean = java.lang.Boolean.parseBoolean(key.toString())
            val spigotMethod: Method = instance.javaClass.getMethod("spigot")
            spigotMethod.setAccessible(true)
            val spigot: Any = spigotMethod.invoke(instance)
            val setUnbreakable: Method =
                spigot.javaClass.getMethod("setUnbreakable", Boolean::class.javaPrimitiveType!!)
            setUnbreakable.setAccessible(true)
            setUnbreakable.invoke(spigot, has)
        } catch (t: Throwable) {
            if (MinecraftVersion.atLeast(V.v1_8)) t.printStackTrace()
        }
    }

    /**
     * 此属性能否在本服务器上用于给定类？类必须与 [getRequiredClass] 兼容
     *
     * 例如类为 [Entity]
     *
     * @param clazz
     * @return
     */
    fun isAvailable(clazz: Class<*>): Boolean {
        return this.isAvailable[clazz] ?: (this.getMethod(clazz) != null)
    }

    // Automatically returns the correct getter or setter method for class
    private fun getMethod(clazz: Class<*>): Method? {
        if (this.isAvailable[clazz] == false) return null
        val cached: Method? = this.cachedMethods.get(clazz)
        if (cached != null) return cached
        return try {
            val method: Method = clazz.getMethod(
                "set" + (if (this.toString().equals("AI")) "AI" else ChatUtil.capitalize(
                    this.toString().lowercase()
                )), this.setterMethodType
            )
            method.setAccessible(true)
            this.isAvailable.put(clazz, true)
            this.cachedMethods.put(clazz, method)
            method
        } catch (t: Throwable) {
            this.isAvailable.put(clazz, false)
            null
        }
    }

    init {
        this.requiredClass = requiredClass
        this.setterMethodType = setterMethodType
    }

    /**
     * 此枚举适用的类，例如 [Entity]
     */
    fun getRequiredClass(): Class<*> {
        return this.requiredClass
    }
}
