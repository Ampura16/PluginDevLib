package top.brmc.devlib.model

import java.util.ArrayList
import java.util.function.BiFunction
import org.bukkit.entity.Player
import top.brmc.devlib.Common
import top.brmc.devlib.RandomUtil
import top.brmc.devlib.Valid

/**
 * 一个相当专用的类，用于为玩家随机挑选条目，
 * 在竞技场插件中为玩家分配随机职业时使用，
 * 每个被挑中的职业都会检查玩家的权限
 *
 * @param T
 */
abstract class RandomNoRepeatPicker<T> {
    /**
     * 存放所有条目的列表
     */
    private val list: MutableList<T> = ArrayList()

    /**
     * 设置我们要从中挑选的条目
     *
     * @param list
     */
    fun setItems(list: Iterable<T>) {
        Valid.checkBoolean(list != null && list.iterator().hasNext(), "Cannot set items to an empty list!")

        this.list.clear()
        this.list.addAll(Common.toList(list))
    }

    /**
     * 返回是否已没有可挑选的条目
     *
     * @return
     */
    fun isEmpty(): Boolean {
        return this.list.isEmpty()
    }

    /**
     * 从给定列表中随机挑选 1 个条目
     * 注意：这也会装载该列表
     *
     * @param items
     * @return
     */
    fun pickFrom(items: Iterable<T>): T? {
        return this.pickFromFor(items, null)
    }

    /**
     * 使用 canObtain 方法为玩家随机挑选 1 个条目
     * 注意：这也会装载该列表
     *
     * @param items
     * @param player
     * @return
     */
    fun pickFromFor(items: Iterable<T>, player: Player?): T? {
        for (item in items) this.list.add(item)

        return this.pickRandom(player)
    }

    /**
     * 随机挑选 1 个条目并用 canObtain 方法检验，
     * 直到条目用完或找到一个玩家可以获得的条目
     *
     * @param player
     * @return
     */
    /**
     * 从列表中随机挑选并移除 1 个条目，直到
     * 条目用完
     *
     * @return
     */
    @JvmOverloads
    fun pickRandom(player: Player? = null): T? {
        if (this.list.isEmpty()) return null

        while (!this.list.isEmpty()) {
            val picked: T? = this.list.removeAt(RandomUtil.nextInt(this.list.size))

            if (picked != null && this.canObtain(player, picked)) return picked
        }

        return null
    }

    /**
     * 返回剩余的元素数量
     *
     * @return
     */
    fun remaining(): Int {
        return this.list.size
    }

    /**
     * 若玩家可以获得给定条目，应返回 true
     *
     * @param player
     * @param picked
     * @return
     */
    protected abstract fun canObtain(player: Player?, picked: T): Boolean

    companion object {
        /**
         * 为给定类类型创建一个新的随机不重复挑选器
         * 所有玩家总是可以获得
         *
         * @param T
         * @param pickedType
         * @return
         */
        @JvmStatic
        fun <T> newPicker(pickedType: Class<T>): RandomNoRepeatPicker<T> {
            return newPicker({ player, type -> true })
        }

        /**
         * 创建一个新的随机不重复挑选器，并使用函数
         * 检查玩家能否获得该职业
         *
         * @param T
         * @param canObtain
         * @return
         */
        @JvmStatic
        fun <T> newPicker(canObtain: BiFunction<Player?, T, Boolean>): RandomNoRepeatPicker<T> {
            return object : RandomNoRepeatPicker<T>() {
                override fun canObtain(player: Player?, picked: T): Boolean {
                    return canObtain.apply(player, picked)
                }
            }
        }
    }
}
