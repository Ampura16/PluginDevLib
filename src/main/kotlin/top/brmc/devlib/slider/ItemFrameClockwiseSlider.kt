package top.brmc.devlib.slider

import java.util.HashMap
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial

class ItemFrameClockwiseSlider private constructor(fillerItem: ItemStack, highlightItem: ItemStack) :
    Slider<MutableMap<Int, ItemStack>> {
    /**
     * 填充物品
     */
    private val fillerItem: ItemStack

    /**
     * 选中的物品
     */
    private val highlightItem: ItemStack

    /**
     * 动画边框的尺寸（允许的值：18、27、36、45、54），请确保菜单尺寸足够大
     */
    private var frameSize: Int = 27

    /*
	 * The current head in the slider.
	 */
    private var currentPointer: Int = 0

    /**
     * 设置边框尺寸
     *
     * @param frameSize
     * @return
     */
    fun frameSize(frameSize: Int): ItemFrameClockwiseSlider {
        this.frameSize = frameSize
        return this
    }

    /**
     * @see top.brmc.devlib.slider.Slider.next
     */
    override fun next(): MutableMap<Int, ItemStack> {
        val items: MutableMap<Int, ItemStack> = HashMap()
        val rowCount: Int = this.frameSize / 9
        for (index in 0..<this.frameSize) {
            val row: Int = index / 9
            val column: Int = (index % 9) + 1
            if (row == 0 || row == rowCount - 1 || column == 1 || column == 9) items.put(index, this.fillerItem)
        }
        if (this.currentPointer < 8) this.currentPointer++
        else if (this.currentPointer == 8) this.currentPointer = 17
        else if (this.currentPointer <= this.frameSize - 1 && this.currentPointer > this.frameSize - 9) this.currentPointer--
        else if (this.currentPointer == 9) this.currentPointer = 0
        else if (rowCount >= 3) if (this.currentPointer == 17) this.currentPointer = 26
        else if (this.currentPointer == 18) this.currentPointer = 9
        else if (rowCount >= 4) if (this.currentPointer == 26) this.currentPointer = 35
        else if (this.currentPointer == 27) this.currentPointer = 18
        else if (rowCount >= 5) if (this.currentPointer == 35) this.currentPointer = 44
        else if (this.currentPointer == 36) this.currentPointer = 27
        else if (rowCount == 6) if (this.currentPointer == 44) this.currentPointer = 53
        else if (this.currentPointer == 45) this.currentPointer = 36
        items.replace(this.currentPointer, this.highlightItem)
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
        fun from(filler: CompMaterial, highlighted: CompMaterial): ItemFrameClockwiseSlider {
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
        fun from(filler: ItemCreator, highlighted: ItemCreator): ItemFrameClockwiseSlider {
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
        fun from(filler: ItemStack, highlighted: ItemStack): ItemFrameClockwiseSlider {
            return ItemFrameClockwiseSlider(filler, highlighted)
        }
    }
}
