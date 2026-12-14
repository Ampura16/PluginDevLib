package top.brmc.devlib.remain.internal

import java.lang.reflect.Field
import java.lang.reflect.Method
import org.bukkit.Location
import top.brmc.devlib.ReflectionUtil

/**
 * 表示 Minecraft 1.8 协议 hack 的虚假末影龙实体
 */
internal class NMSDragon_v1_8Hack(name: String, loc: Location) : NMSDragon(name, loc) {
    private var dragon: Any? = null
    private var id: Int = 0

    override fun getSpawnPacket(): Any? {
        val Entity: Class<*> = ReflectionUtil.getNMSClass("Entity", "N/A")
        val EntityLiving: Class<*> = ReflectionUtil.getNMSClass("EntityLiving", "N/A")
        val EntityEnderDragon: Class<*> = ReflectionUtil.getNMSClass("EntityEnderDragon", "N/A")
        var packet: Any? = null
        try {
            this.dragon = EntityEnderDragon.getConstructor(ReflectionUtil.getNMSClass("World", "N/A"))
                .newInstance(this.getWorld())

            val setLocation: Method = ReflectionUtil.getMethod(
                EntityEnderDragon,
                "setLocation",
                Double::class.javaPrimitiveType!!,
                Double::class.javaPrimitiveType!!,
                Double::class.javaPrimitiveType!!,
                Float::class.javaPrimitiveType!!,
                Float::class.javaPrimitiveType!!
            ) ?: throw NullPointerException("method is null")
            setLocation.invoke(this.dragon, this.getX(), this.getY(), this.getZ(), this.getPitch(), this.getYaw())

            val setInvisible: Method =
                ReflectionUtil.getMethod(EntityEnderDragon, "setInvisible", Boolean::class.javaPrimitiveType!!) ?: throw NullPointerException("method is null")
            setInvisible.invoke(this.dragon, true)

            val setCustomName: Method = ReflectionUtil.getMethod(EntityEnderDragon, "setCustomName", String::class.java) ?: throw NullPointerException("method is null")
            setCustomName.invoke(this.dragon, this.getName())

            val setHealth: Method =
                ReflectionUtil.getMethod(EntityEnderDragon, "setHealth", Float::class.javaPrimitiveType!!) ?: throw NullPointerException("method is null")
            setHealth.invoke(this.dragon, this.getHealth())

            val motX: Field = ReflectionUtil.getDeclaredField(Entity, "motX")
            motX.set(this.dragon, this.getXvel())

            val motY: Field = ReflectionUtil.getDeclaredField(Entity, "motY")
            motY.set(this.dragon, this.getYvel())

            val motZ: Field = ReflectionUtil.getDeclaredField(Entity, "motZ")
            motZ.set(this.dragon, this.getZvel())

            val getId: Method = ReflectionUtil.getMethod(EntityEnderDragon, "getId") ?: throw NullPointerException("method is null")
            this.id = (getId.invoke(this.dragon) as Number).toInt()

            val PacketPlayOutSpawnEntityLiving: Class<*> =
                ReflectionUtil.getNMSClass("PacketPlayOutSpawnEntityLiving", "N/A")

            packet = PacketPlayOutSpawnEntityLiving.getConstructor(EntityLiving).newInstance(this.dragon)
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }

        return packet
    }

    override fun getDestroyPacket(): Any? {
        val PacketPlayOutEntityDestroy: Class<*> = ReflectionUtil.getNMSClass("PacketPlayOutEntityDestroy", "N/A")

        var packet: Any? = null
        try {
            packet = PacketPlayOutEntityDestroy.newInstance()
            val a: Field = PacketPlayOutEntityDestroy.getDeclaredField("a")
            a.setAccessible(true)
            a.set(packet, intArrayOf(this.id))
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }

        return packet
    }

    override fun getMetaPacket(watcher: Any?): Any? {
        val DataWatcher: Class<*> = ReflectionUtil.getNMSClass("DataWatcher", "N/A")

        val PacketPlayOutEntityMetadata: Class<*> = ReflectionUtil.getNMSClass("PacketPlayOutEntityMetadata", "N/A")

        var packet: Any? = null
        try {
            packet = PacketPlayOutEntityMetadata.getConstructor(
                Int::class.javaPrimitiveType!!,
                DataWatcher,
                Boolean::class.javaPrimitiveType!!
            ).newInstance(this.id, watcher, true)
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }
        return packet
    }

    override fun getTeleportPacket(loc: Location): Any? {
        val PacketPlayOutEntityTeleport: Class<*> = ReflectionUtil.getNMSClass("PacketPlayOutEntityTeleport", "N/A")
        var packet: Any? = null

        try {
            packet = PacketPlayOutEntityTeleport.getConstructor(
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Byte::class.javaPrimitiveType!!,
                Byte::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!
            ).newInstance(
                this.id,
                loc.getBlockX() * 32,
                loc.getBlockY() * 32,
                loc.getBlockZ() * 32,
                (loc.getYaw() as Int * 256 / 360).toByte(),
                (loc.getPitch() as Int * 256 / 360).toByte(),
                false,
                false
            )
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }
        return packet
    }

    override fun getWatcher(): Any? {
        val Entity: Class<*> = ReflectionUtil.getNMSClass("Entity", "N/A")
        val DataWatcher: Class<*> = ReflectionUtil.getNMSClass("DataWatcher", "N/A")

        var watcher: Any? = null
        try {
            watcher = DataWatcher.getConstructor(Entity).newInstance(this.dragon)
            val a: Method =
                ReflectionUtil.getMethod(DataWatcher, "a", Int::class.javaPrimitiveType!!, Any::class.java) ?: throw NullPointerException("method is null")

            a.invoke(watcher, 5, if (this.isVisible()) 0.toByte() else 0x20.toByte())
            a.invoke(watcher, 6, this.getHealth())
            a.invoke(watcher, 7, 0)
            a.invoke(watcher, 8, 0.toByte())
            a.invoke(watcher, 10, this.getName())
            a.invoke(watcher, 11, 1.toByte())
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }

        return watcher
    }

    override fun getNMSEntity(): Any? {
        return this.dragon
    }
}
