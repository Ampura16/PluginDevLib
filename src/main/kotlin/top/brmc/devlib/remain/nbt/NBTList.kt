package top.brmc.devlib.remain.nbt

import java.util.ArrayList
import java.util.Arrays
import java.util.NoSuchElementException
import java.util.function.Predicate

/**
 * ListCompound 的抽象 List 实现
 *
 * @author tr7zw
 *
 * @param T
 */
abstract class NBTList<T> protected constructor(owner: NBTCompound, name: String, type: NBTType, list: Any) :
    MutableList<T>, ReadWriteNBTList<T> {
    private val listName: String
    private val parent: NBTCompound
    private val type: NBTType
    @JvmField
    protected var listObject: Any

    init {
        this.parent = owner
        this.listName = name
        this.type = type
        this.listObject = list
    }

    /**
     * @return 此列表 compound 的名称
     */
    fun getName(): String {
        return this.listName
    }

    /**
     * @return 该 Compound 的父对象
     */
    fun getParent(): NBTCompound {
        return this.parent
    }

    private fun validateClosed() {
        if (this.parent.isClosed()) throw NbtApiException("Tried using closed NBT data!")
    }

    private fun validateWritable() {
        if (this.getParent().isReadOnly()) throw NbtApiException("Tried setting data in read only mode!")
    }

    fun save() {
        this.validateClosed()
        this.parent.set(this.listName, this.listObject)
    }

    protected abstract fun asTag(`object`: T): Any?

    override fun add(element: T): Boolean {
        this.validateClosed()
        this.validateWritable()
        try {
            this.parent.getWriteLock().lock()
            if (MinecraftVersion.getVersion()
                    .getVersionId() >= MinecraftVersion.MC1_14_R1.getVersionId()
            ) ReflectionMethod.LIST_ADD.run(this.listObject, this.size, this.asTag(element))
            else ReflectionMethod.LEGACY_LIST_ADD.run(this.listObject, this.asTag(element))
            this.save()
            return true
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun add(index: Int, element: T) {
        this.validateClosed()
        this.validateWritable()
        try {
            this.parent.getWriteLock().lock()
            if (MinecraftVersion.getVersion()
                    .getVersionId() >= MinecraftVersion.MC1_14_R1.getVersionId()
            ) ReflectionMethod.LIST_ADD.run(this.listObject, index, this.asTag(element))
            else ReflectionMethod.LEGACY_LIST_ADD.run(this.listObject, this.asTag(element))
            this.save()
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun set(index: Int, element: T): T {
        this.validateClosed()
        this.validateWritable()
        try {
            this.parent.getWriteLock().lock()
            val prev: T = this.get(index)
            ReflectionMethod.LIST_SET.run(this.listObject, index, this.asTag(element))
            this.save()
            return prev
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun removeAt(i: Int): T {
        this.validateClosed()
        this.validateWritable()
        try {
            this.parent.getWriteLock().lock()
            val old: T = this.get(i)
            ReflectionMethod.LIST_REMOVE_KEY.run(this.listObject, i)
            this.save()
            return old
        } catch (ex: Exception) {
            throw NbtApiException(ex)
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override val size: Int
        get() {
            this.validateClosed()
            try {
                this.parent.getReadLock().lock()
                return ReflectionMethod.LIST_SIZE.run(this.listObject) as Int
            } catch (ex: Exception) {
                throw NbtApiException(ex)
            } finally {
                this.parent.getReadLock().unlock()
            }
        }

    /**
     * @return 此列表包含的类型
     */
    override fun getType(): NBTType {
        return this.type
    }

    override fun isEmpty(): Boolean {
        return this.size == 0
    }

    override fun clear() {
        while (!this.isEmpty()) this.removeAt(0)
    }

    override fun contains(o: T): Boolean {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            for (i in 0..<this.size) if (o == this.get(i)) return true
            return false
        } finally {
            this.parent.getReadLock().unlock()
        }
    }

    override fun indexOf(o: T): Int {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            for (i in 0..<this.size) if (o == this.get(i)) return i
            return -1
        } finally {
            this.parent.getReadLock().unlock()
        }
    }

    override fun addAll(elements: Collection<T>): Boolean {
        this.validateClosed()
        try {
            this.parent.getWriteLock().lock()
            val size: Int = this.size
            for (ele in elements) this.add(ele)
            return size != this.size
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun addAll(index: Int, elements: Collection<T>): Boolean {
        var index: Int = index
        this.validateClosed()
        try {
            this.parent.getWriteLock().lock()
            val size: Int = this.size
            for (ele in elements) this.add(index++, ele)
            return size != this.size
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun containsAll(c: Collection<T>): Boolean {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            for (ele in c) if (!this.contains(ele)) return false
            return true
        } finally {
            this.parent.getReadLock().unlock()
        }
    }

    override fun lastIndexOf(o: T): Int {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            var index: Int = -1
            for (i in 0..<this.size) if (o == this.get(i)) index = i
            return index
        } finally {
            this.parent.getReadLock().unlock()
        }
    }

    override fun removeAll(elements: Collection<T>): Boolean {
        this.validateClosed()
        try {
            this.parent.getWriteLock().lock()
            val size: Int = this.size
            for (obj in elements) this.remove(obj)
            return size != this.size
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun retainAll(elements: Collection<T>): Boolean {
        this.validateClosed()
        try {
            this.parent.getWriteLock().lock()
            val size: Int = this.size
            for (obj in elements) {
                var i: Int = 0
                while (i < this.size) {
                    if (obj != this.get(i)) this.removeAt(i--)
                    i++
                }
            }
            return size != this.size
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun remove(o: T): Boolean {
        this.validateClosed()
        try {
            this.parent.getWriteLock().lock()
            val size: Int = this.size
            val id: Int = this.indexOf(o)
            if (id != -1) this.removeAt(id)
            return size != this.size
        } finally {
            this.parent.getWriteLock().unlock()
        }
    }

    override fun iterator(): MutableIterator<T> {
        return object : MutableIterator<T> {
            private var index: Int = -1

            override fun hasNext(): Boolean {
                return this@NBTList.size > this.index + 1
            }

            override fun next(): T {
                if (!this.hasNext()) throw NoSuchElementException()
                return this@NBTList.get(++this.index)
            }

            override fun remove() {
                this@NBTList.removeAt(this.index)
                this.index--
            }
        }
    }

    override fun listIterator(): MutableListIterator<T> {
        return this.listIterator(0)
    }

    override fun listIterator(startIndex: Int): MutableListIterator<T> {
        val list: NBTList<T> = this
        return object : MutableListIterator<T> {
            var index: Int = startIndex - 1

            override fun add(e: T) {
                list.add(this.index, e)
            }

            override fun hasNext(): Boolean {
                return this@NBTList.size > this.index + 1
            }

            override fun hasPrevious(): Boolean {
                return this.index >= 0 && this.index <= this@NBTList.size
            }

            override fun next(): T {
                if (!this.hasNext()) throw NoSuchElementException()
                return this@NBTList.get(++this.index)
            }

            override fun nextIndex(): Int {
                return this.index + 1
            }

            override fun previous(): T {
                if (!this.hasPrevious()) throw NoSuchElementException("Id: " + (this.index - 1))
                return this@NBTList.get(this.index--)
            }

            override fun previousIndex(): Int {
                return this.index - 1
            }

            override fun remove() {
            list.removeAt(this.index)
                this.index--
            }

            override fun set(e: T) {
                list.set(this.index, e)
            }
        }
    }

    override fun toArray(): Array<Any?> {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            val ar: Array<Any?> = arrayOfNulls<Any?>(this.size)
            for (i in 0..<this.size) ar[i] = this.get(i)
            return ar
        } finally {
            this.parent.getReadLock().unlock()
        }
    }

    override fun <E> toArray(a: Array<E>): Array<E> {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            val ar: Array<E> = Arrays.copyOf(a, this.size)
            Arrays.fill(ar, null)
            val arrayclass: Class<*> = a.javaClass.getComponentType()
            for (i in 0..<this.size) {
                val obj: T = this.get(i)
                if (arrayclass.isInstance(obj)) ar[i] = this.get(i) as E
                else throw ArrayStoreException("The array does not match the objects stored in the List.")
            }
            return ar
        } finally {
            this.parent.getReadLock().unlock()
        }
    }

    override fun subList(fromIndex: Int, toIndex: Int): MutableList<T> {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            val list: ArrayList<T> = ArrayList()
            for (i in fromIndex..<toIndex) list.add(this.get(i))
            return list
        } finally {
            this.parent.getReadLock().unlock()
        }
    }

    override fun removeIf(filter: Predicate<in T>): Boolean {
        var removed = false
        val it = this.iterator()
        while (it.hasNext()) {
            if (filter.test(it.next())) {
                it.remove()
                removed = true
            }
        }
        return removed
    }

    override fun toString(): String {
        this.validateClosed()
        try {
            this.parent.getReadLock().lock()
            return this.listObject.toString()
        } finally {
            this.parent.getReadLock().unlock()
        }
    }
}
