package top.brmc.devlib.slider

import java.util.HashMap
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial

/**
 * 一个遍历物品并高亮其中一个的示例滑块。
 */
class ItemFrameBounceSlider private constructor(
    fillerItem: ItemStack,
    highlightItem: ItemStack,
    sideItem: ItemStack,
    cornerItem: ItemStack
) : Slider<MutableMap<Int, ItemStack>> {
    /**
     * 填充物品
     */
    private val fillerItem: ItemStack

    /**
     * 选中的物品
     */
    private val highlightItem: ItemStack

    /**
     * 位于边框每条边上的物品
     */
    private val sideItem: ItemStack

    /**
     * 位于边框每个角上的物品
     */
    private val cornerItem: ItemStack

    /**
     * 动画边框的尺寸（允许的值：18、27、36、45、54），请确保菜单尺寸足够大
     */
    private var frameSize: Int = 27

    /*
	 * The first head in the slider.
	 */
    private var topPointer: Int = 0

    /*
	 * The second head in the slider.
	 */
    private var bottomPointer: Int = 44

    /*
	 * Check if the top pointer is decreasing
	 */
    var topDecreasing: Boolean = false

    /*
	 * Check if the bottom pointer is decreasing
	 */
    var bottomDecreasing: Boolean = true

    /**
     * 设置边框尺寸
     *
     * @param frameSize
     * @return
     */
    fun frameSize(frameSize: Int): ItemFrameBounceSlider {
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
            if (row == 0 || row == rowCount - 1) items.put(index, this.fillerItem)
            if (column == 1 || column == 9) items.put(index, this.sideItem)
        }
        if (this.topDecreasing) this.topPointer--
        else this.topPointer++
        if (this.topPointer == 0) this.topDecreasing = false
        else if (this.topPointer == 8) this.topDecreasing = true
        if (this.bottomDecreasing) this.bottomPointer--
        else this.bottomPointer++
        if (this.bottomPointer == this.frameSize - 9) this.bottomDecreasing = false
        else if (this.bottomPointer == this.frameSize - 1) this.bottomDecreasing = true
        items.replace(this.topPointer, this.highlightItem)
        items.replace(this.bottomPointer, this.highlightItem)
        if (this.topPointer == 0 || this.topPointer == 8) items.replace(this.topPointer, this.cornerItem)
        if (this.bottomPointer == this.frameSize - 9 || this.bottomPointer == this.frameSize - 1) items.replace(
            this.bottomPointer,
            this.cornerItem
        )
        return items
    }

    init {
        this.fillerItem = fillerItem
        this.highlightItem = highlightItem
        this.sideItem = sideItem
        this.cornerItem = cornerItem
    }

    companion object {
        /**
         * 为给定物品创建一个新的滑块。
         *
         * @param filler
         * @param highlighted
         * @param side
         * @param corner
         * @return
         */
        @JvmStatic
        fun from(
            filler: CompMaterial,
            highlighted: CompMaterial,
            side: CompMaterial,
            corner: CompMaterial
        ): ItemFrameBounceSlider {
            return from(
                ItemCreator.of(filler),
                ItemCreator.of(highlighted),
                ItemCreator.of(side),
                ItemCreator.of(corner)
            )
        }

        /**
         * 为给定物品创建一个新的滑块。
         *
         * @param filler
         * @param highlighted
         * @param side
         * @param corner
         * @return
         */
        @JvmStatic
        fun from(
            filler: ItemCreator,
            highlighted: ItemCreator,
            side: ItemCreator,
            corner: ItemCreator
        ): ItemFrameBounceSlider {
            return from(filler.make(), highlighted.make(), side.make(), corner.make())
        }

        /**
         * 为给定物品创建一个新的滑块。
         *
         * @param filler
         * @param highlighted
         * @param side
         * @param corner
         * @return
         */
        @JvmStatic
        fun from(
            filler: ItemStack,
            highlighted: ItemStack,
            side: ItemStack,
            corner: ItemStack
        ): ItemFrameBounceSlider {
            return ItemFrameBounceSlider(filler, highlighted, side, corner)
        }
    }
}
