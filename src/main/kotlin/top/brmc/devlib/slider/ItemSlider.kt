package top.brmc.devlib.slider

import java.util.ArrayList
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial

/**
 * 一个遍历物品并高亮其中一个的示例滑块。
 */
class ItemSlider private constructor(fillerItem: ItemStack, highlightItem: ItemStack) : Slider<MutableList<ItemStack>> {
    /**
     * 填充物品
     */
    private val fillerItem: ItemStack

    /**
     * 选中的物品
     */
    private val highlightItem: ItemStack

    /**
     * 高亮物品两侧（左侧和右侧）环绕的物品数量。
     */
    private var width: Int = 1

    /*
	 * The current head in the slider.
	 */
    private var currentPointer: Int = 0

    /**
     * 设置高亮物品两侧（左侧和右侧）环绕的物品数量。
     *
     * @param width
     * @return
     */
    fun width(width: Int): ItemSlider {
        this.width = width
        return this
    }

    /**
     * @see top.brmc.devlib.slider.Slider.next
     */
    override fun next(): MutableList<ItemStack> {
        if (this.currentPointer == this.width) this.currentPointer = 0
        val items: MutableList<ItemStack> = ArrayList()
        for (i in this.width - 1 downTo this.width - this.currentPointer - 1 + 1) items.add(this.fillerItem)
        items.add(this.highlightItem)
        for (i in 0..<this.width - this.currentPointer - 1) items.add(this.fillerItem)
        this.currentPointer++
        return items
    }

    init {
        this.fillerItem = fillerItem
        this.highlightItem = highlightItem
    }

    companion object {
        /**
         * 为给定物品创建一个新的滑块。
         *
         * @param filler
         * @param highlighted
         * @return
         */
        @JvmStatic
        fun from(filler: CompMaterial, highlighted: CompMaterial): ItemSlider {
            return from(ItemCreator.of(filler), ItemCreator.of(highlighted))
        }

        /**
         * 为给定物品创建一个新的滑块。
         *
         * @param filler
         * @param highlighted
         * @return
         */
        @JvmStatic
        fun from(filler: ItemCreator, highlighted: ItemCreator): ItemSlider {
            return from(filler.make(), highlighted.make())
        }

        /**
         * 为给定物品创建一个新的滑块。
         *
         * @param filler
         * @param highlighted
         * @return
         */
        @JvmStatic
        fun from(filler: ItemStack, highlighted: ItemStack): ItemSlider {
            return ItemSlider(filler, highlighted)
        }
    }
}
