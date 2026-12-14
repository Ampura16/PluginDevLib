package top.brmc.devlib.remain.internal

import java.lang.reflect.Field
import java.lang.reflect.Method
import org.bukkit.Location
import org.bukkit.entity.EntityType
import top.brmc.devlib.ReflectionUtil

/**
 * 表示 Minecraft 1.6.x 的虚假末影龙实体
 */
internal class NMSDragon_v1_6(name: String, loc: Location) : NMSDragon(name, loc) {
    override fun getSpawnPacket(): Any? {
        val mob_class: Class<*> = ReflectionUtil.getNMSClass("Packet24MobSpawn", "N/A")
        var mobPacket: Any? = null
        try {
            mobPacket = mob_class.newInstance()

            val a: Field = ReflectionUtil.getDeclaredField(mob_class, "a")
            a.setAccessible(true)
            a.set(mobPacket, EntityID) // Entity ID

            val b: Field = ReflectionUtil.getDeclaredField(mob_class, "b")
            b.setAccessible(true)
            b.set(mobPacket, EntityType.ENDER_DRAGON.getTypeId()) // Mob type

            // (ID: 64)
            val c: Field = ReflectionUtil.getDeclaredField(mob_class, "c")
            c.setAccessible(true)
            c.set(mobPacket, this.getX()) // X position

            val d: Field = ReflectionUtil.getDeclaredField(mob_class, "d")
            d.setAccessible(true)
            d.set(mobPacket, this.getY()) // Y position

            val e: Field = ReflectionUtil.getDeclaredField(mob_class, "e")
            e.setAccessible(true)
            e.set(mobPacket, this.getZ()) // Z position

            val f: Field = ReflectionUtil.getDeclaredField(mob_class, "f")
            f.setAccessible(true)
            f.set(mobPacket, ((this.getPitch() * 256.0f / 360.0f) as Int).toByte()) // Pitch

            val g: Field = ReflectionUtil.getDeclaredField(mob_class, "g")
            g.setAccessible(true)
            g.set(mobPacket, 0.toByte()) // Head

            // Pitch
            val h: Field = ReflectionUtil.getDeclaredField(mob_class, "h")
            h.setAccessible(true)
            h.set(mobPacket, ((this.getYaw() * 256.0f / 360.0f) as Int).toByte()) // Yaw

            val i: Field = ReflectionUtil.getDeclaredField(mob_class, "i")
            i.setAccessible(true)
            i.set(mobPacket, this.getXvel()) // X velocity

            val j: Field = ReflectionUtil.getDeclaredField(mob_class, "j")
            j.setAccessible(true)
            j.set(mobPacket, this.getYvel()) // Y velocity

            val k: Field = ReflectionUtil.getDeclaredField(mob_class, "k")
            k.setAccessible(true)
            k.set(mobPacket, this.getZvel()) // Z velocity

            val watcher: Any? = this.getWatcher()
            val t: Field = ReflectionUtil.getDeclaredField(mob_class, "t")
            t.setAccessible(true)
            t.set(mobPacket, watcher)
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }

        return mobPacket
    }

    override fun getDestroyPacket(): Any? {
        val packet_class: Class<*> = ReflectionUtil.getNMSClass("Packet29DestroyEntity", "N/A")
        var packet: Any? = null

        try {
            packet = packet_class.newInstance()

            val a: Field = ReflectionUtil.getDeclaredField(packet_class, "a")
            a.setAccessible(true)
            a.set(packet, intArrayOf(EntityID))
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }

        return packet
    }

    override fun getMetaPacket(watcher: Any?): Any? {
        val packet_class: Class<*> = ReflectionUtil.getNMSClass("Packet40EntityMetadata", "N/A")
        var packet: Any? = null

        try {
            packet = packet_class.newInstance()

            val a: Field = ReflectionUtil.getDeclaredField(packet_class, "a")
            a.setAccessible(true)
            a.set(packet, EntityID)

            val watcherObj: Any = watcher ?: throw NullPointerException("watcher is null")
            val watcher_c: Method = ReflectionUtil.getMethod(watcherObj.javaClass, "c") ?: throw NullPointerException("method is null")
            val b: Field = ReflectionUtil.getDeclaredField(packet_class, "b")
            b.setAccessible(true)
            b.set(packet, watcher_c.invoke(watcherObj))
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }

        return packet
    }

    override fun getTeleportPacket(loc: Location): Any? {
        val packet_class: Class<*> = ReflectionUtil.getNMSClass("Packet34EntityTeleport", "N/A")
        var packet: Any? = null

        try {
            packet = packet_class.newInstance()

            val a: Field = ReflectionUtil.getDeclaredField(packet_class, "a")
            a.setAccessible(true)
            a.set(packet, EntityID)

            val b: Field = ReflectionUtil.getDeclaredField(packet_class, "b")
            b.setAccessible(true)
            b.set(packet, Math.floor(loc.getX() * 32.0) as Int)

            val c: Field = ReflectionUtil.getDeclaredField(packet_class, "c")
            c.setAccessible(true)
            c.set(packet, Math.floor(loc.getY() * 32.0) as Int)

            val d: Field = ReflectionUtil.getDeclaredField(packet_class, "d")
            d.setAccessible(true)
            d.set(packet, Math.floor(loc.getZ() * 32.0) as Int)

            val e: Field = ReflectionUtil.getDeclaredField(packet_class, "e")
            e.setAccessible(true)
            e.set(packet, ((loc.getYaw() * 256.0f / 360.0f) as Int).toByte())

            val f: Field = ReflectionUtil.getDeclaredField(packet_class, "f")
            f.setAccessible(true)
            f.set(packet, ((loc.getPitch() * 256.0f / 360.0f) as Int).toByte())
        } catch (e: ReflectiveOperationException) {
            e.printStackTrace()
        }
        return packet
    }

    override fun getWatcher(): Any? {
        val watcher_class: Class<*> = ReflectionUtil.getNMSClass("DataWatcher", "N/A")
        var watcher: Any? = null

        try {
            watcher = watcher_class.newInstance()

            val a: Method =
                ReflectionUtil.getMethod(watcher_class, "a", Int::class.javaPrimitiveType!!, Any::class.java) ?: throw NullPointerException("method is null")
            a.setAccessible(true)

            a.invoke(watcher, 0, if (this.isVisible()) 0.toByte() else 0x20.toByte())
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
        return null
    }

    companion object {
        private val EntityID: Int = 6000
    }
}
