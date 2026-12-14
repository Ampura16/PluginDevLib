package top.brmc.devlib.menu

import java.util.Arrays
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.MathUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.menu.button.Button
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.menu.model.MenuQuantity
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.remain.CompMaterial

/**
 * 高级菜单概念，允许单次点击时将物品的数值改变
 * 超过 1。
 *
 * 例如：你想把生成概率从 1% 改到 100%，于是
 * 把编辑数量设为 20，这样只需点击物品 5 次，
 * 而不是 99999 次。
 *
 * 我们把它做成接口，这样你就可以扩展其他各种菜单
 */
interface MenuQuantitable {
    /* ------------------------------------------------------------------------------- */ /* Quantity */ /* ------------------------------------------------------------------------------- */
    /**
     * 获取当前的编辑数量
     *
     * @return 编辑数量
     */
    
    fun getQuantity(): MenuQuantity

    /**
     * 设置新的编辑数量
     *
     * @param newQuantity 新的数量
     */
    fun setQuantity(newQuantity: MenuQuantity)

    /**
     * 工具方法，获取每次点击改变的概率数量，
     * 并在末尾附加 % 符号进行格式化。
     *
     * @return
     */
    fun getCurrentQuantityPercent(): String {
        val percent: Double = this.getQuantity().getAmountPercent()

        return (if (this.allowDecimalQuantities()) MathUtil.formatTwoDigits(percent) else percent.toInt().toString()).toString() + (if (this.quantitiesArePercents()) "%" else "")
    }

    /**
     * @param clickType
     * @return
     */
    @Deprecated(
        """会对数量取整。你需要决定是否支持
	  小数数量：支持则使用 {@link #getNextQuantityDouble(ClickType)}，否则使用 {@link #getNextQuantityPercent(ClickType)}
	 
	  """
    )
    fun getNextQuantity(clickType: ClickType): Int {
        return Math.round(this.getNextQuantityPercent(clickType)) as Int
    }

    /**
     * 根据点击获取下一个编辑数量，范围 0.0 到 1.0
     *
     * @param clickType 点击类型
     * @return 下一个数量（根据点击变高或变低）
     */
    fun getNextQuantityDouble(clickType: ClickType): Double {
        return if (clickType === ClickType.LEFT) -this.getQuantity().getAmountDouble() else this.getQuantity()
            .getAmountDouble()
    }

    /**
     * 根据点击获取下一个编辑数量，范围 0.0 到 100.0
     *
     * @param clickType 点击类型
     * @return 下一个数量（根据点击变高或变低）
     */
    fun getNextQuantityPercent(clickType: ClickType): Double {
        return if (clickType === ClickType.LEFT) -this.getQuantity().getAmountPercent() else this.getQuantity()
            .getAmountPercent()
    }

    /**
     * @see .getQuantityButton
     * @param menu
     * @return
     */
    @Deprecated(
        """已重命名为 {@link #getQuantityButton(Menu)}
	 
	  """
    )
    fun getEditQuantityButton(menu: Menu): Button {
        return this.getQuantityButton(menu)
    }

    /**
     * 获取负责设置编辑数量的按钮
     * 默认已实现。
     *
     * @param menu 菜单
     * @return 负责设置编辑数量的按钮
     */
    fun getQuantityButton(menu: Menu): Button {
        return object : Button() {
            override fun onClickedInMenu(player: Player, clickedMenu: Menu, clickType: ClickType) {
                val nextQuantity: MenuQuantity? = if (clickType === ClickType.LEFT) this@MenuQuantitable.getQuantity()
                    .previous(this@MenuQuantitable.allowDecimalQuantities()) else this@MenuQuantitable.getQuantity()
                    .next(this@MenuQuantitable.allowDecimalQuantities())
                Valid.checkNotNull(
                    nextQuantity,
                    "Next quantity cannot be null. Current: " + this@MenuQuantitable.getQuantity() + " Click: " + clickType
                )

                this@MenuQuantitable.setQuantity(nextQuantity!!)

                menu.restartMenu("&9Editing quantity set to " + this@MenuQuantitable.getCurrentQuantityPercent())
            }

            override fun getItem(): ItemStack {
                return ItemCreator
                    .of(
                        CompMaterial.STRING,
                        "Edit Quantity: &7" + this@MenuQuantitable.getCurrentQuantityPercent(),
                        "",
                        "&8< &7Left click to decrease",
                        "&8> &7Right click to increase"
                    )
                    .make()
            }
        }
    }

    /**
     * 返回用于编辑单次点击时向容器物品添加/移除多少数量的按钮
     * 应放置的位置。默认为底部中间槽位。
     *
     * 返回 -1 表示隐藏该按钮。
     *
     * @return
     */
    fun getQuantityButtonPosition(): Int {
        return (this as Menu).getBottomCenterSlot()
    }

    /**
     * 是否允许编辑低于 1% 的数量，例如 0.5%？
     * 不要用于物品堆数量。
     *
     * @return
     */
    fun allowDecimalQuantities(): Boolean {
        return false
    }

    /**
     * 数量是否为百分比？我们只是用它在物品描述中
     * 为数量追加 %。
     *
     * @return
     */
    fun quantitiesArePercents(): Boolean {
        return false
    }

    /* ------------------------------------------------------------------------------- */ /* Level-related */ /* ------------------------------------------------------------------------------- */
    fun addLevelToItem(item: ItemStack, level: Int): ItemStack {
        return this.addLevelToItem(item, level.toString())
    }

    fun addLevelToItem(item: ItemStack, level: String): ItemStack {
        // Paint the item with the drop chance lore

        val dropChanceLore: MutableList<String> = Replacer.replaceArray(
            Arrays.asList( // Lore
                "",
                this.getLevelLoreLabel().toString() + ": &6{level}",
                "",
                "   &8(Mouse click)",
                "  &7&l< &4-{quantity}    &2+{quantity} &7&l>"
            ),  // Variables

            "level", level,
            "quantity", this.getCurrentQuantityPercent()
        )

        return ItemCreator.of(item.clone()).clearLore().lore(dropChanceLore).makeMenuTool()
    }

    fun getLevelLoreLabel(): String {
        return "Current level"
    }
}
