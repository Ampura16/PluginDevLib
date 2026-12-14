package top.brmc.devlib.menu.model

import java.lang.reflect.Field
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.net.URI
import java.net.URISyntaxException
import java.util.Base64
import java.util.UUID
import org.bukkit.Material
import org.bukkit.OfflinePlayer
import org.bukkit.SkullType
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.block.Skull
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.remain.Remain

/**
 * 一个基于 Bukkit API 的库，可根据名称、base64 字符串
 * 和材质 URL 创建玩家头颅。
 *
 * 不使用任何 NMS 代码，应能兼容所有版本。
 *
 * @author Dean B on 12/28/2016.
 */
object SkullCreator {
    // some reflection stuff to be used when setting a skull's profile
    private var blockProfileField: Field? = null
    private var metaSetProfileMethod: Method? = null
    private var metaProfileField: Field? = null

    /**
     * 创建玩家头颅，应同时兼容旧版和新版 Bukkit API。
     *
     * @return
     */
    @JvmStatic
    fun createSkull(): ItemStack {
        try {
            return ItemStack(Material.valueOf("PLAYER_HEAD"))
        } catch (e: IllegalArgumentException) {
            return ItemStack(Material.valueOf("SKULL_ITEM"), 1, 3.toShort())
        }
    }

    /**
     * 根据玩家名称创建带有对应皮肤的玩家头颅物品。
     *
     * @param name 玩家名称。
     * @return 该玩家的头颅。
     */
    @JvmStatic
    fun itemFromName(name: String): ItemStack {
        return itemWithName(
            createSkull(),
            name
        )
    }

    /**
     * 根据玩家 UUID 创建带有对应皮肤的玩家头颅物品。
     *
     * @param id 玩家 UUID。
     * @return 该玩家的头颅。
     */
    @JvmStatic
    fun itemFromUuid(id: UUID): ItemStack {
        return itemWithUuid(
            createSkull(),
            id
        )
    }

    /**
     * 创建使用 Mojang URL 所指皮肤的玩家头颅物品。
     *
     * @param url Mojang URL。
     * @return 该玩家的头颅。
     */
    @JvmStatic
    fun itemFromUrl(url: String): ItemStack? {
        return itemWithUrl(
            createSkull(),
            url
        )
    }

    /**
     * 根据 base64 字符串创建带有对应皮肤的玩家头颅物品。
     *
     * @param base64 Mojang URL。
     * @return 该玩家的头颅。
     */
    @JvmStatic
    fun itemFromBase64(base64: String): ItemStack? {
        return itemWithBase64(
            createSkull(),
            base64
        )
    }

    /**
     * 修改头颅，使其使用给定名称玩家的皮肤。
     *
     * @param item 要应用名称的物品，必须是玩家头颅。
     * @param name 玩家名称。
     * @return 该玩家的头颅。
     */
    @JvmStatic
    fun itemWithName(item: ItemStack, name: String): ItemStack {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (name == null) {
            throw NullPointerException("name is marked non-null but is null")
        }
        val meta: SkullMeta = item.getItemMeta() as SkullMeta
        meta.setOwner(name)
        item.setItemMeta(meta)
        return item
    }

    /**
     * 修改头颅，使其使用给定 UUID 玩家的皮肤。
     *
     * @param item 要应用名称的物品，必须是玩家头颅。
     * @param id   玩家 UUID。
     * @return 该玩家的头颅。
     */
    @JvmStatic
    fun itemWithUuid(item: ItemStack, id: UUID): ItemStack {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (id == null) {
            throw NullPointerException("id is marked non-null but is null")
        }
        val meta: SkullMeta = item.getItemMeta() as SkullMeta
        val owningPlayer: OfflinePlayer? = Remain.getOfflinePlayerByUUID(id)
        try {
            meta.setOwningPlayer(owningPlayer!!)
        } catch (t: Throwable) {
            meta.setOwner(owningPlayer?.getName())
        }
        item.setItemMeta(meta)
        return item
    }

    /**
     * 修改头颅，使其使用给定 Mojang URL 的皮肤。
     *
     * @param item 要应用皮肤的物品，必须是玩家头颅。
     * @param url  Mojang 皮肤的 URL。
     * @return 与该 URL 关联的头颅。
     */
    @JvmStatic
    fun itemWithUrl(item: ItemStack, url: String): ItemStack? {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (url == null) {
            throw NullPointerException("url is marked non-null but is null")
        }
        return itemWithBase64(
            item,
            urlToBase64(url)
        )
    }

    /**
     * 修改头颅，使其使用给定 base64 字符串对应的皮肤。
     *
     * @param item   要写入 base64 的 ItemStack，必须是玩家头颅。
     * @param base64 包含材质的 base64 字符串。
     * @return 带有自定义材质的头颅。
     */
    @JvmStatic
    fun itemWithBase64(item: ItemStack, base64: String): ItemStack? {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (base64 == null) {
            throw NullPointerException("base64 is marked non-null but is null")
        }
        if (item.getItemMeta() !is SkullMeta) return null
        val meta: SkullMeta = item.getItemMeta() as SkullMeta
        mutateItemMeta(meta, base64)
        item.setItemMeta(meta)
        return item
    }

    /**
     * 修改头颅元数据，使其使用给定 Mojang URL 的皮肤。
     *
     * @param meta
     * @param url  Mojang 皮肤的 URL。
     * @return
     */
    @JvmStatic
    fun metaWithUrl(meta: SkullMeta, url: String): SkullMeta {
        if (meta == null) {
            throw NullPointerException("meta is marked non-null but is null")
        }
        if (url == null) {
            throw NullPointerException("url is marked non-null but is null")
        }
        val base64: String = urlToBase64(url)
        mutateItemMeta(meta, base64)
        return meta
    }

    /**
     * 将方块设置为给定 UUID 对应的头颅。
     *
     * @param block 要设置的方块。
     * @param id    要设置成的玩家。
     */
    @JvmStatic
    fun blockWithUuid(block: Block, id: UUID) {
        if (block == null) {
            throw NullPointerException("block is marked non-null but is null")
        }
        if (id == null) {
            throw NullPointerException("id is marked non-null but is null")
        }
        setToSkull(block)
        val state: Skull = block.getState() as Skull
        state.setRawData(1.toByte())
        val owningPlayer: OfflinePlayer? = Remain.getOfflinePlayerByUUID(id)
        try {
            state.setOwningPlayer(owningPlayer!!)
        } catch (t: Throwable) {
            state.setOwner(owningPlayer?.getName())
        }
        state.update(false, false)
    }

    /**
     * 将方块设置为使用给定 Mojang URL 皮肤的头颅。
     *
     * @param block 要设置的方块。
     * @param url   要使用的 Mojang URL。
     */
    @JvmStatic
    fun blockWithUrl(block: Block, url: String) {
        if (block == null) {
            throw NullPointerException("block is marked non-null but is null")
        }
        if (url == null) {
            throw NullPointerException("url is marked non-null but is null")
        }
        blockWithBase64(
            block,
            urlToBase64(url)
        )
    }

    /**
     * 将方块设置为使用给定 base64 字符串皮肤的头颅。
     *
     * @param block  要设置的方块。
     * @param base64 要使用的 base64。
     */
    @JvmStatic
    fun blockWithBase64(block: Block, base64: String) {
        if (block == null) {
            throw NullPointerException("block is marked non-null but is null")
        }
        if (base64 == null) {
            throw NullPointerException("base64 is marked non-null but is null")
        }
        setToSkull(block)
        val state: Skull = block.getState() as Skull
        mutateBlockState(state, base64)
        state.update(false, false)
    }

    private fun setToSkull(block: Block) {
        try {
            block.setType(Material.valueOf("PLAYER_HEAD"), false)
        } catch (e: IllegalArgumentException) {
            block.setType(Material.valueOf("SKULL"), false)
            val state: Skull = block.getState() as Skull
            state.setSkullType(SkullType.PLAYER)
            state.setRawData(1.toByte())
            state.update(false, false)
        }
    }

    private fun urlToBase64(url: String): String {
        Valid.checkBoolean(
            url.startsWith("http://") || url.startsWith("https://"),
            "URL for skull must start with http:// or https://, given: " + url
        )
        val actualUrl: URI
        try {
            actualUrl = URI(url)
        } catch (e: URISyntaxException) {
            throw RuntimeException(e)
        }
        val toEncode: String = "{\"textures\":{\"SKIN\":{\"url\":\"" + actualUrl.toString() + "\"}}}"
        return Base64.getEncoder().encodeToString(toEncode.toByteArray())
    }

    private fun makeProfile(b64: String): Any? {
        // random uuid based on the b64 string
        val id: UUID = UUID(b64.substring(b64.length - 20).hashCode().toLong(), b64.substring(b64.length - 10).hashCode().toLong())
        try {
            val gameProfileClass: Class<*> = ReflectionUtil.lookupClass<Any>("com.mojang.authlib.GameProfile")
            val propertyClass: Class<*> = ReflectionUtil.lookupClass<Any>("com.mojang.authlib.properties.Property")
            val fakeProfileInstance: Any =
                gameProfileClass.getConstructor(UUID::class.java, String::class.java).newInstance(id, "aaaaa")
            val propertyInstance: Any =
                propertyClass.getConstructor(String::class.java, String::class.java).newInstance("textures", b64)
            val getProperties: Method = fakeProfileInstance.javaClass.getMethod("getProperties")
            val propertyMap: Any = getProperties.invoke(fakeProfileInstance)
            val putMethod: Method = propertyMap.javaClass.getMethod("put", Any::class.java, Any::class.java)
            putMethod.invoke(propertyMap, "textures", propertyInstance)
            if (MinecraftVersion.atLeast(MinecraftVersion.V.v1_21) && MinecraftVersion.getSubversion() >= 1) {
                // For Minecraft 1.21.1 and later, create a ResolvableProfile
                val resolvableProfileClass: Class<*> =
                    ReflectionUtil.lookupClass<Any>("net.minecraft.world.item.component.ResolvableProfile")
                val fakeResolvableProfileInstance: Any =
                    resolvableProfileClass.getConstructor(gameProfileClass).newInstance(fakeProfileInstance)
                return fakeResolvableProfileInstance
            } else {
                // For 1.21 and older versions, return the GameProfile instance
                return fakeProfileInstance
            }
        } catch (ex: ReflectiveOperationException) {
            Common.throwError(ex)
            return null
        }
    }

    /**
     * 修改头颅方块
     *
     * @param block
     * @param b64
     */
    @JvmStatic
    fun mutateBlockState(block: Skull, b64: String) {
        try {
            if (blockProfileField == null) {
                blockProfileField = block.javaClass.getDeclaredField("profile")
                blockProfileField!!.setAccessible(true)
            }
            blockProfileField!!.set(
                block,
                makeProfile(b64)
            )
        } catch (e: NoSuchFieldException) {
            e.printStackTrace()
        } catch (e: IllegalAccessException) {
            e.printStackTrace()
        }
    }

    private fun mutateItemMeta(meta: SkullMeta, b64: String) {
        try {
            if (metaSetProfileMethod == null) {
                metaSetProfileMethod = meta.javaClass
                    .getDeclaredMethod("setProfile", ReflectionUtil.lookupClass<Any>("com.mojang.authlib.GameProfile"))
                metaSetProfileMethod!!.setAccessible(true)
            }
            metaSetProfileMethod!!.invoke(
                meta,
                makeProfile(b64)
            )
        } catch (ex: NoSuchMethodException) {
            // if in an older API where there is no setProfile method,
            // we set the profile field directly.
            try {
                if (metaProfileField == null) {
                    metaProfileField =
                        meta.javaClass.getDeclaredField("profile")
                    metaProfileField!!.setAccessible(true)
                }
                metaProfileField!!.set(
                    meta,
                    makeProfile(b64)
                )
            } catch (ex2: NoSuchFieldException) {
                ex2.printStackTrace()
            } catch (ex2: IllegalAccessException) {
                ex2.printStackTrace()
            }
        } catch (ex: IllegalAccessException) {
            try {
                if (metaProfileField == null) {
                    metaProfileField =
                        meta.javaClass.getDeclaredField("profile")
                    metaProfileField!!.setAccessible(true)
                }
                metaProfileField!!.set(
                    meta,
                    makeProfile(b64)
                )
            } catch (ex2: NoSuchFieldException) {
                ex2.printStackTrace()
            } catch (ex2: IllegalAccessException) {
                ex2.printStackTrace()
            }
        } catch (ex: InvocationTargetException) {
            try {
                if (metaProfileField == null) {
                    metaProfileField =
                        meta.javaClass.getDeclaredField("profile")
                    metaProfileField!!.setAccessible(true)
                }
                metaProfileField!!.set(
                    meta,
                    makeProfile(b64)
                )
            } catch (ex2: NoSuchFieldException) {
                ex2.printStackTrace()
            } catch (ex2: IllegalAccessException) {
                ex2.printStackTrace()
            }
        }
    }

    /**
     * 将头颅旋转到指定的方块朝向
     *
     * @param skull
     * @param blockFace
     */
    @JvmStatic
    fun rotateSkull(skull: Skull, blockFace: BlockFace) {
        skull.setRotation(blockFace)
        skull.update(true)
    }
}
