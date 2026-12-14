package top.brmc.devlib.remain.nbt

import org.bukkit.inventory.ItemStack

object NBTHandlers {
    @JvmField
    val ITEM_STACK: NBTHandler<ItemStack?> = object : NBTHandler<ItemStack?> {
        override fun fuzzyMatch(obj: Any?): Boolean {
            return obj is ItemStack
        }

        override fun set(nbt: ReadWriteNBT, key: String, value: ItemStack?) {
            nbt.removeKey(key)
            val tag: ReadWriteNBT = nbt.getOrCreateCompound(key)
            tag.mergeCompound(NBT.itemStackToNBT(value))
        }

        override fun get(nbt: ReadableNBT, key: String): ItemStack? {
            val tag: ReadableNBT? = nbt.getCompound(key)
            if (tag != null) return NBT.itemStackFromNBT(tag)
            return null
        }
    }

    @JvmField
    val STORE_READABLE_TAG: NBTHandler<ReadableNBT?> = object : NBTHandler<ReadableNBT?> {
        override fun fuzzyMatch(obj: Any?): Boolean {
            return obj is ReadableNBT
        }

        override fun set(nbt: ReadWriteNBT, key: String, value: ReadableNBT?) {
            nbt.removeKey(key)
            nbt.getOrCreateCompound(key).mergeCompound(value)
        }

        override fun get(nbt: ReadableNBT, key: String): ReadableNBT? {
            val tag: ReadableNBT? = nbt.getCompound(key)
            if (tag != null) {
                val value: ReadWriteNBT = NBT.createNBTObject()
                value.mergeCompound(tag)
                return value
            }
            return null
        }
    }

    @JvmField
    val STORE_READWRITE_TAG: NBTHandler<ReadWriteNBT?> = object : NBTHandler<ReadWriteNBT?> {
        override fun fuzzyMatch(obj: Any?): Boolean {
            return obj is ReadWriteNBT
        }

        override fun set(nbt: ReadWriteNBT, key: String, value: ReadWriteNBT?) {
            nbt.removeKey(key)
            nbt.getOrCreateCompound(key).mergeCompound(value)
        }

        override fun get(nbt: ReadableNBT, key: String): ReadWriteNBT? {
            val tag: ReadableNBT? = nbt.getCompound(key)
            if (tag != null) {
                val value: ReadWriteNBT = NBT.createNBTObject()
                value.mergeCompound(tag)
                return value
            }
            return null
        }
    }
}
