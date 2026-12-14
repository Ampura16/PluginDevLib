package top.brmc.devlib.remain

import java.io.File
import java.util.HashMap
import java.util.HashSet
import java.util.UUID
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.block.BlockState
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.metadata.FixedMetadataValue
import org.bukkit.metadata.MetadataValue
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataHolder
import org.bukkit.persistence.PersistentDataType
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.model.ConfigSerializable
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.nbt.NBT
import top.brmc.devlib.remain.nbt.ReadableNBT
import top.brmc.devlib.settings.YamlConfig
import org.bukkit.block.CreatureSpawner
import top.brmc.devlib.model.ChatPaginator

/**
 * 用于操作持久化元数据的工具类
 *
 * 在支持的情况下，我们使用计分板标签来确保元数据永久存储，
 * 否则重载后会丢失
 */
object CompMetadata {
    /**
     * 在旧版 Minecraft 上是否使用文件存储元数据？
     */
    @JvmField
    var ENABLE_LEGACY_FILE_STORAGE: Boolean = true

    /**
     * 在旧版 Minecraft 上，玩家打开告示牌时获得的内部元数据标签。
     *
     * 我们在告示牌更新数据包监听器中使用它来处理告示牌更新。
     */
    @JvmField
    val TAG_OPENED_SIGN: String = SimplePlugin.getNamed() + "_OpenedSign"

    /**
     * 使用 [ChatPaginator] 时玩家获得的内部元数据标签
     */
    @JvmField
    val TAG_PAGINATION: String = SimplePlugin.getNamed() + "_Pages"

    /**
     * 标签分隔符
     */
    private val DELIMITER: String = "%-%"

    /**
     * Minecraft 1.14+ 支持持久化元数据，这意味着实体/方块实体可以轻松拥有自定义标签
     */
    private val hasPersistentMetadata: Boolean = MinecraftVersion.atLeast(V.v1_14)

    /**
     * 出于性能考虑缓存 [NamespacedKey]
     */
    private val namespacedCache: MutableMap<String, Any> = HashMap()

    // ----------------------------------------------------------------------------------------
    // Setting metadata
    // ----------------------------------------------------------------------------------------
    /**
     * 为物品设置键值对标签的快捷方法。将值设为 null 即可移除
     *
     * &nbsp;
     *
     * 注意：当前会克隆物品的行为将来可能会改变。此改动旨在
     * 提升性能和行为一致性，因为从方法本身看不出它会克隆
     * 物品。你仍然可以自行克隆物品；返回值不会被
     * 移除，只会调整为返回你传入的物品。
     *
     * @param item
     * @param key
     * @param value
     * @return
     */
    @JvmStatic
    fun setMetadata(item: ItemStack, key: String, value: String?): ItemStack {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        val clone: ItemStack = ItemStack(item)
        return NBT.modify<ItemStack>(clone, { tag ->
            if (value == null || value.isEmpty()) {
                if (tag.hasTag(key)) tag.removeKey(key)
            } else tag.setString(key, value)
            clone
        })
    }

    /**
     * 尝试为实体设置带值的持久化元数据标签
     *
     * @param entity
     * @param key
     * @param value
     */
    @JvmStatic
    fun setMetadata(entity: Entity, key: String, value: String?) {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        if (hasPersistentMetadata) setPersistentMetadata(
            entity,
            key,
            value
        )
        else setFileMetadata(entity.getUniqueId(), key, value)
    }

    /**
     * 尝试使用文件存储（metadata.yml）为实体设置带值的持久化元数据标签
     *
     * @param entityUid
     * @param key
     * @param value
     */
    @JvmStatic
    fun setFileMetadata(entityUid: UUID, key: String, value: String?) {
        if (entityUid == null) {
            throw NullPointerException("entityUid is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        MetadataFile.getInstance().setMetadata(entityUid, key, value)
    }

    /**
     * 设置持久化的方块实体元数据，将值设为 null 即可移除
     *
     * @param entity
     * @param key
     * @param value
     */
    @JvmStatic
    fun setMetadata(entity: BlockState, key: String, value: String?) {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        if (hasPersistentMetadata) {
            setPersistentMetadata(entity, key, value)
            entity.update(true)
        } else MetadataFile.getInstance().setMetadata(entity, key, value)
    }

    // ----------------------------------------------------------------------------------------
    // Getting metadata
    // ----------------------------------------------------------------------------------------
    /**
     * 若给定物品堆拥有给定键则返回 true
     *
     * @param item
     * @param key
     * @return
     */
    @JvmStatic
    fun hasMetadata(item: ItemStack, key: String): Boolean {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        val metadata: String? = getMetadata(item, key)
        return metadata != null && !metadata.isEmpty()
    }

    /**
     * 返回实体是否拥有给定键的标签，先检查计分板标签，
     * 再检查 bukkit 元数据
     *
     * @param entity
     * @param key
     * @return
     */
    @JvmStatic
    fun hasMetadata(entity: Entity, key: String): Boolean {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        val metadata: String? = getMetadata(entity, key)
        return metadata != null && !metadata.isEmpty()
    }

    /**
     * 若给定的方块实体（例如 [CreatureSpawner]）拥有
     * 给定键则返回 true
     *
     * @param entity
     * @param key
     * @return
     */
    @JvmStatic
    fun hasMetadata(entity: BlockState, key: String): Boolean {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        val metadata: String? = getMetadata(entity, key)
        return metadata != null && !metadata.isEmpty()
    }

    /**
     * 从物品的给定复合标签中读取某个键的快捷方法
     *
     * @param item
     * @param key
     * @return
     */
    @JvmStatic
    fun getMetadata(item: ItemStack, key: String): String? {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        return if (CompMaterial.isAir(item.getType())) null else NBT.get<String?>(item, { nbt ->
            var value: String? = Common.getOrNull(nbt.getString(key))
            if (value == null) {
                val compound: ReadableNBT? = nbt.getCompound(SimplePlugin.getInstance().getName() + "_NbtTag")
                if (compound != null && compound.hasTag(key)) value = Common.getOrNull(compound.getString(key))
            }
            value
        })
    }

    /**
     * 尝试获取实体的元数据，先从计分板标签获取，
     * 再从 Bukkit 元数据获取
     *
     * @param entity
     * @param key
     * @return 标签，或 null
     */
    @JvmStatic
    fun getMetadata(entity: Entity, key: String): String? {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        // PENDING REMOVAL
        if (Remain.hasScoreboardTags()) for (line in entity.getScoreboardTags()) {
            val value: String? = getTag(line, key)
            if (value != null && !value.isEmpty()) {
                setMetadata(entity, key, value) // Set the metadata the new way
                return value
            }
        }
        if (hasPersistentMetadata) {
            return getPersistentMetadata(entity, key)
        } else return getFileMetadata(entity.getUniqueId(), key)
    }

    /**
     * 尝试从 metadata.yml 文件获取实体的元数据
     *
     * @param entityUid
     * @param key
     * @return 标签，或 null
     */
    @JvmStatic
    fun getFileMetadata(entityUid: UUID, key: String): String? {
        if (entityUid == null) {
            throw NullPointerException("entityUid is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        return MetadataFile.getInstance().getMetadata(entityUid, key)
    }

    /**
     * 返回已保存的方块实体元数据，没有则为 null
     *
     * @param entity
     * @param key       没有则为 null
     * @return
     */
    @JvmStatic
    fun getMetadata(entity: BlockState, key: String): String? {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        if (key == null) {
            throw NullPointerException("key is marked non-null but is null")
        }
        if (hasPersistentMetadata) {
            return getPersistentMetadata(entity, key)
        } else return MetadataFile.getInstance().getMetadata(entity, key)
    }

    // ----------------------------------------------------------------------------------------
    // Temporary metadata
    // ----------------------------------------------------------------------------------------
    /**
     * 为实体设置临时元数据。此元数据不是持久化的，
     * 会在服务器停止、重启或重载时移除。
     *
     * @param entity
     * @param tag
     */
    @JvmStatic
    fun setTempMetadata(entity: Entity, tag: String) {
        entity.setMetadata(tag, FixedMetadataValue(SimplePlugin.getInstance(), tag))
    }

    /**
     * 为实体设置临时元数据。此元数据不是持久化的，
     * 会在服务器停止、重启或重载时移除。
     *
     * @param entity
     * @param tag
     * @param key
     */
    @JvmStatic
    fun setTempMetadata(entity: Entity, tag: String, key: Any) {
        entity.setMetadata(tag, FixedMetadataValue(SimplePlugin.getInstance(), key))
    }

    /**
     * 返回实体元数据值，没有则为 null
     *
     * 仅当你使用带 key 参数的 [setTempMetadata] 设置时才可用，
     * 否则标签与我们返回的值相同
     *
     * @param entity
     * @param key
     * @return
     */
    @JvmStatic
    fun getTempMetadata(entity: Entity, key: String): MetadataValue? {
        return if (entity.hasMetadata(key)) entity.getMetadata(key).get(0) else null
    }

    /**
     * 若玩家拥有给定的临时元数据则返回 true
     *
     * @param player
     * @param tag
     * @return
     */
    @JvmStatic
    fun hasTempMetadata(player: Entity, tag: String): Boolean {
        return player.hasMetadata(tag)
    }

    /**
     * 从实体移除临时元数据
     *
     * @param player
     * @param key
     */
    @JvmStatic
    fun removeTempMetadata(player: Entity, key: String) {
        player.removeMetadata(key, SimplePlugin.getInstance())
    }

    // ----------------------------------------------------------------------------------------
    // Utility methods
    // ----------------------------------------------------------------------------------------
    /**
     * 返回是否使用文件存储元数据（MC 低于 1.14）。
     *
     * @return
     */
    @JvmStatic
    fun isLegacy(): Boolean {
        return !hasPersistentMetadata
    }

    /*
	 * Helper method to get a tag from a raw string
	 */
    private fun getTag(raw: String, key: String): String? {
        val parts: List<String> = raw.split(DELIMITER)
        return if (parts.size == 3 && parts[0].equals(
                SimplePlugin.getInstance().getName()
            ) && parts[1].equals(key)
        ) parts[2] else null
    }

    /*
	 * Helper method to format a tag
	 */
    private fun formatTag(key: String, value: String): String {
        return SimplePlugin.getInstance()
            .getName() + DELIMITER + key + DELIMITER + value
    }

    /*
	 * Returns persistent metadata with our plugin assigned as namedspaced key for MC 1.14+
	 */
    private fun getPersistentMetadata(entity: Any, key: String): String? {
        Valid.checkBoolean(
            entity is PersistentDataHolder,
            "Can only use CompMetadata#setMetadata(" + key + ") for persistent data holders, got " + entity.javaClass
        )
        val data: PersistentDataContainer =
            (entity as PersistentDataHolder).getPersistentDataContainer() // Prevents no class def error on legacy MC
        val namespacedKey: NamespacedKey = getOrCacheKey(key) as NamespacedKey
        return Common.getOrNull(data.get(namespacedKey, PersistentDataType.STRING))
    }

    /*
	 * Sets persistent metadata with our plugin assigned as namedspaced key for MC 1.14+
	 */
    private fun setPersistentMetadata(entity: Any, key: String, value: String?) {
        Valid.checkBoolean(
            entity is PersistentDataHolder,
            "Can only use CompMetadata#setMetadata(" + key + ") for persistent data holders, got " + entity.javaClass
        )
        val data: PersistentDataContainer =
            (entity as PersistentDataHolder).getPersistentDataContainer() // Prevents no class def error on legacy MC
        val namespacedKey: NamespacedKey = getOrCacheKey(key) as NamespacedKey
        if (value == null || value.isEmpty()) data.remove(namespacedKey)
        else data.set(namespacedKey, PersistentDataType.STRING, value)
    }

    private fun getOrCacheKey(key: String): Any {
        return namespacedCache.computeIfAbsent(
            key,
            { k -> NamespacedKey(SimplePlugin.getInstance(), key) })
    }


    /**
     * 由于 Minecraft 1.14.x 之前没有持久化元数据实现，
     * 我们手动存储它们。
     */
    class MetadataFile private constructor() : YamlConfig(), Listener {
        /**
         * 按 UUID 存储实体元数据
         */
        private val entityMetadata: MutableMap<UUID, MutableMap<String, String>> = HashMap()

        /**
         * 按位置存储方块实体元数据
         */
        private val blockMetadata: MutableMap<Location, BlockCache> =
            HashMap()
        private var loaded: Boolean = false

        init {
            this.migrateOldFile()
            this.setPathPrefix("Metadata")
            this.setHeader(
                Common.configLine(),
                " DO NOT EDIT - THIS FILE IS MACHINE-GENERATED",
                " ",
                " Stores plugin-related metadata for entities and blocks.",
                Common.configLine()
            )
        }

        private fun migrateOldFile() {
            val legacyFile: File = FileUtil.getFile("legacy-metadata.yml")
            if (legacyFile.exists()) {
                val newFile: File = FileUtil.getFile("metadata.yml")
                if (newFile.exists()) legacyFile.delete()
                else legacyFile.renameTo(newFile)
            }
        }

        private fun loadIfHasnt() {
            if (!this.loaded) {
                // Avoid file creation unless actually used in the set method below
                val file: File = FileUtil.getFile("metadata.yml")
                if (file.exists()) this.load(file)
                else this.setFile(file)
                this.loaded = true
            }
        }

        protected override fun onLoad() {
            this.loadEntities()
            this.loadBlockStates()
        }

        protected override fun canSaveFile(): Boolean {
            return this.getBoolean("Initialized", false) ?: false
        }

        protected override fun onSave() {
            this.set("Entity", if (this.entityMetadata.isEmpty()) null else this.entityMetadata)
            this.set("Block", if (this.blockMetadata.isEmpty()) null else this.blockMetadata)
            if (this.entityMetadata.isEmpty() && this.blockMetadata.isEmpty()) this.set("Initialized", null)
        }

        protected override fun skipSaveIfNoFile(): Boolean {
            return true
        }

        @EventHandler
        fun onEntityDeath(event: EntityDeathEvent) {
            val entity: Entity = event.getEntity()
            if (entity !is Player) {
                val uniqueId: UUID = entity.getUniqueId()
                this.entityMetadata.remove(uniqueId)
            }
            //this.save(); -> handled in onPluginStop()
        }

        private fun loadEntities() {
            this.entityMetadata.clear()
            for (uuidString in this.getMap("Entity").keySet()) {
                val uuid: UUID = UUID.fromString(uuidString)
                val raw: Any? = this.getObject("Entity." + uuidString)
                if (raw is List<*>) {
                    val metadata: MutableList<String> = raw as MutableList<String>
                    if (!metadata.isEmpty()) {
                        val converted: MutableMap<String, String> = HashMap()
                        for (meta in metadata) {
                            val parts: List<String> = meta.split(DELIMITER)
                            if (parts.size == 3 && parts[0].equals(SimplePlugin.getInstance().getName())) converted.put(
                                parts[1],
                                parts[2]
                            )
                        }
                        this.entityMetadata.put(uuid, converted)
                    }
                } else {
                    val data: SerializedMap =
                        SerializedMap.of(raw ?: throw NullPointerException("object is marked non-null but is null"))
                    if (!data.isEmpty()) {
                        val converted: MutableMap<String, String> = HashMap()
                        for (entry in data.entrySet()) {
                            val entryKey: String = entry.getKey() ?: continue
                            converted.put(entryKey, entry.getValue().toString())
                        }
                        this.entityMetadata.put(uuid, converted)
                    }
                }
            }
            Common.runLater(4, {
                val iterator: MutableIterator<UUID> = this.entityMetadata.keys.iterator()
                while (iterator.hasNext()) {
                    val uniqueId: UUID = iterator.next()
                    val entity: Entity? = Remain.getEntity(uniqueId)
                    if (entity == null) {
                        if (Remain.getOfflinePlayerByUUID(uniqueId)?.hasPlayedBefore() == true) {
                            continue
                        }
                        iterator.remove()
                    }
                }
                if (!this.entityMetadata.isEmpty()) this.set("Initialized", true)
            })
        }

        private fun loadBlockStates() {
            this.blockMetadata.clear()
            for (locationString in this.getMap("Block").keySet()) {
                val blockKey: String = locationString ?: continue
                val location: Location =
                    SerializeUtil.deserialize(SerializeUtil.Mode.YAML, Location::class.java, blockKey) ?: continue
                val block: Block = location.getBlock()
                val blockCache: BlockCache? = this.get(
                    "Block." + blockKey,
                    BlockCache::class.java
                )
                // Check if the block remained the same
                if (block != null && blockCache != null && CompMaterial.fromBlock(block) === blockCache.getType()) this.blockMetadata.put(
                    location,
                    blockCache
                )
            }
            if (!this.blockMetadata.isEmpty()) this.set("Initialized", true)
        }

        fun getMetadata(entityUid: UUID, key: String): String? {
            if (key == null) {
                throw NullPointerException("key is marked non-null but is null")
            }
            this.loadIfHasnt()
            val metadata: MutableMap<String, String>? = this.entityMetadata.get(entityUid)
            if (metadata != null) {
                val value: String? = metadata.get(key)
                return if (value != null && !value.isEmpty()) value else null
            }
            return null
        }

        fun setMetadata(entityUid: UUID, key: String, value: String?) {
            if (key == null) {
                throw NullPointerException("key is marked non-null but is null")
            }
            this.loadIfHasnt()
            this.set("Initialized", true)
            val metadata: MutableMap<String, String> = this.entityMetadata.getOrDefault(entityUid, HashMap())
            if (value == null || value.isEmpty()) metadata.remove(key)
            else metadata.put(key, value)
            if (metadata.isEmpty()) this.entityMetadata.remove(entityUid)
            else this.entityMetadata.put(entityUid, metadata)
            //this.save("Entity", this.entityMetadata); -> handled in onPluginStop()
        }

        fun getMetadata(entity: BlockState, key: String): String? {
            if (key == null) {
                throw NullPointerException("key is marked non-null but is null")
            }
            this.loadIfHasnt()
            val location: Location = entity.getLocation()
            val blockCache: BlockCache? =
                this.blockMetadata.get(location)
            if (blockCache == null) return null
            val hasSinceChanged: Boolean = CompMaterial.fromBlock(location.getBlock()) !== blockCache.getType()
            val iterator: MutableIterator<String> = blockCache.getMetadata().iterator()
            while (iterator.hasNext()) {
                val meta: String = iterator.next()
                val value: String? = getTag(meta, key)
                if (value != null && !value.isEmpty()) {
                    if (hasSinceChanged) iterator.remove()
                    else return value
                }
            }
            return null
        }

        fun setMetadata(entity: BlockState, key: String, value: String?) {
            this.loadIfHasnt()
            this.set("Initialized", true)
            val location: Location = entity.getLocation()
            var blockCache: BlockCache? =
                this.blockMetadata.get(location)
            val remove: Boolean = value == null || "".equals(value)
            // Remove the old value
            if (blockCache != null) {
                val iterator: MutableIterator<String> = blockCache.getMetadata().iterator()
                while (iterator.hasNext()) {
                    val meta: String = iterator.next()
                    if (getTag(meta, key) != null) iterator.remove()
                }
            }
            if (!remove) {
                val formatted: String = formatTag(key, value)
                val cache: BlockCache = blockCache
                    ?: BlockCache.create(
                        CompMaterial.fromBlock(entity.getBlock())
                            ?: throw NullPointerException("Unsupported material for block: " + entity.getBlock())
                    )
                cache.getMetadata().add(formatted)
                blockCache = cache
                this.blockMetadata.put(location, cache)
            }
            val existing: BlockCache? = blockCache
            if (existing != null && existing.getMetadata().isEmpty()) this.blockMetadata.remove(location)
            //this.save("Block", this.blockMetadata); -> handled in onPluginStop()
        }


        class BlockCache(type: CompMaterial?, metadata: MutableSet<String>) : ConfigSerializable {
            private val type: CompMaterial?
            private val metadata: MutableSet<String>

            override fun serialize(): SerializedMap {
                val map: SerializedMap = SerializedMap()
                map.put("Type", this.type.toString())
                map.put("Metadata", this.metadata)
                return map
            }

            fun getType(): CompMaterial? {
                return this.type
            }

            fun getMetadata(): MutableSet<String> {
                return this.metadata
            }

            init {
                this.type = type
                this.metadata = metadata
            }

            companion object {
                @JvmStatic
                fun deserialize(map: SerializedMap): BlockCache {
                    val type: CompMaterial? = map.get("Type", CompMaterial::class.java)
                    val metadata: MutableSet<String> = map.getSet("Metadata", String::class.java)
                    return BlockCache(type, metadata)
                }

                @JvmStatic
                fun create(type: CompMaterial): BlockCache {
                    return BlockCache(type, HashSet())
                }
            }
        }

        fun getEntityMetadata(): MutableMap<UUID, MutableMap<String, String>> {
            return this.entityMetadata
        }

        fun getBlockMetadata(): MutableMap<Location, BlockCache> {
            return this.blockMetadata
        }

        fun isLoaded(): Boolean {
            return this.loaded
        }

        companion object {
            private val instance: MetadataFile =
                MetadataFile()

            @JvmStatic
            fun getInstance(): MetadataFile {
                return instance
            }
        }
    }
}
