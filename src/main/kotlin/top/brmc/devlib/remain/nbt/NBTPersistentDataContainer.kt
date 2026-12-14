package top.brmc.devlib.remain.nbt

import org.bukkit.persistence.PersistentDataContainer

open class NBTPersistentDataContainer constructor(container: PersistentDataContainer, readOnly: Boolean) :
    NBTCompound(null, null, readOnly) {
    private val container: PersistentDataContainer

    constructor(container: PersistentDataContainer) : this(container, false)

    init {
        this.container = container
    }

    override fun getCompound(): Any? {
        return ReflectionMethod.CRAFT_PERSISTENT_DATA_CONTAINER_TO_TAG.run(this.container)
    }

    override fun setCompound(compound: Any?) {
        val map: MutableMap<Any, Any> = ReflectionMethod.CRAFT_PERSISTENT_DATA_CONTAINER_GET_MAP
            .run(this.container) as MutableMap<Any, Any>
        map.clear()
        ReflectionMethod.CRAFT_PERSISTENT_DATA_CONTAINER_PUT_ALL.run(this.container, compound)
    }
}
