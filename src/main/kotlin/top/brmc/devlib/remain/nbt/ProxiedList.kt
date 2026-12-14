package top.brmc.devlib.remain.nbt

import java.util.ConcurrentModificationException
import java.util.NoSuchElementException

internal class ProxiedList<E : NBTProxy>(nbt: ReadWriteNBTCompoundList, proxyClass: Class<E>) : ProxyList<E> {
    private val nbt: ReadWriteNBTCompoundList
    private val proxy: Class<E>

    init {
        this.nbt = nbt
        this.proxy = proxyClass
    }

    override fun get(index: Int): E {
        val tag: ReadWriteNBT = this.nbt.get(index)
        return ProxyBuilder(tag, this.proxy).build()
    }

    override fun size(): Int {
        return this.nbt.size
    }

    override fun remove(index: Int) {
        this.nbt.removeAt(index)
    }

    override fun iterator(): Iterator<E> {
        return Itr()
    }

    override fun addCompound(): E {
        val tag: ReadWriteNBT = this.nbt.addCompound()
        return ProxyBuilder(tag, this.proxy).build()
    }

    override fun isEmpty(): Boolean {
        return this.nbt.isEmpty()
    }

    private inner class Itr : MutableIterator<E> {
        /**
         * 后续调用 next 时将返回的元素的索引。
         */
        var cursor: Int = 0

        /**
         * 最近一次调用 next 或 previous 所返回元素的索引。
         * 若该元素被 remove 调用删除，
         * 则重置为 -1。
         */
        var lastRet: Int = -1

        override fun hasNext(): Boolean {
            return this.cursor != this@ProxiedList.size()
        }

        override fun next(): E {
            try {
                val i: Int = this.cursor
                val next: E = this@ProxiedList.get(i)
                this.lastRet = i
                this.cursor = i + 1
                return next
            } catch (e: IndexOutOfBoundsException) {
                throw NoSuchElementException()
            }
        }

        override fun remove() {
            check(this.lastRet >= 0)

            try {
                this@ProxiedList.remove(this.lastRet)
                if (this.lastRet < this.cursor) this.cursor--
                this.lastRet = -1
            } catch (e: IndexOutOfBoundsException) {
                throw ConcurrentModificationException()
            }
        }
    }
}
