package top.brmc.devlib.menu.button

import java.util.Arrays
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.remain.CompColor
import top.brmc.devlib.remain.CompItemFlag
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 表示一个标准化的删除按钮，点击后打开删除确认对话框。
 *
 * 通常用于删除竞技场、职业、升级等。
 */
class ButtonRemove(parentMenu: Menu, toRemoveType: String, toRemoveName: String, removeAction: Runnable) : Button() {
    /**
     * 父菜单
     */
    private val parentMenu: Menu

    /**
     * 要删除的对象类型，例如职业、升级、竞技场
     */
    private val toRemoveType: String

    /**
     * 要删除的对象名称，例如职业的 "Warrior"
     */
    private val toRemoveName: String

    /**
     * 对象被删除时触发的操作
     */
    private val removeAction: Runnable

    /**
     * 此按钮的图标
     */
    override fun getItem(): ItemStack {
        return ItemCreator.of(CompMaterial.LAVA_BUCKET)
            .name(title.replace("{name}", this.toRemoveName)).lore(
                Replacer.replaceArray(
                    lore,
                    "name",
                    this.toRemoveName,
                    "type",
                    this.toRemoveType
                )
            ).flags(CompItemFlag.HIDE_ATTRIBUTES).make()
    }

    /**
     * 确认删除的图标
     *
     * @return
     */
    fun getRemoveConfirmItem(): ItemStack {
        return ItemCreator.ofWool(CompColor.RED).name("&6&lRemove " + this.toRemoveName).lore(
            Arrays.asList(
                "&r",
                "&7Confirm that this " + this.toRemoveType + " will",
                "&7be removed permanently.",
                "&cCannot be undone."
            )
        ).flags(CompItemFlag.HIDE_ATTRIBUTES).make()
    }

    fun getMenuTitle(): String {
        return "&0Confirm removal"
    }

    /**
     * 点击时打开确认对话框
     */
    override fun onClickedInMenu(pl: Player, menu: Menu, click: ClickType) {
        MenuDialogRemove(
            this.parentMenu,
            RemoveConfirmButton()
        ).displayTo(pl)
    }


    /**
     * 点击后真正删除对象的按钮
     */
    internal inner class RemoveConfirmButton() : Button() {
        override fun getItem(): ItemStack {
            return this@ButtonRemove.getRemoveConfirmItem()
        }

        /**
         * 使用 [ButtonRemove.removeAction] 删除对象
         */
        override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
            player.closeInventory()
            this@ButtonRemove.removeAction.run()
            Common.tell(
                player,
                SimpleLocalization.Menu.ITEM_DELETED.replace(
                    "{item}",
                    (if (!this@ButtonRemove.toRemoveType.isEmpty()) this@ButtonRemove.toRemoveType.toString() + " " else "") + this@ButtonRemove.toRemoveName
                )
            )
        }
    }


    /**
     * 预先准备好的菜单，用于实现带确认步骤的两步删除
     */
    internal inner class MenuDialogRemove(
        parentMenu: Menu,
        confirmButton: RemoveConfirmButton
    ) : Menu(parentMenu) {
        /**
         * 触发删除的确认按钮
         */
        private val confirmButton: Button

        /**
         * 返回按钮
         */
        private val returnButton: Button

        /**
         * 创建一个新的删除确认对话框
         *
         * @param parentMenu    父菜单
         * @param confirmButton 删除按钮
         */
        init {
            this.confirmButton = confirmButton
            this.returnButton = ButtonReturnBack(parentMenu)
            this.setSize(9 * 3)
            this.setTitle(this@ButtonRemove.getMenuTitle())
        }

        /**
         * 返回正确槽位上的对应物品
         *
         * @param slot 槽位
         * @return 物品，或 null
         */
        override fun getItemAt(slot: Int): ItemStack? {
            if (slot == 9 + 3) return this.confirmButton.getItem()
            if (slot == 9 + 5) return this.returnButton.getItem()
            return NO_ITEM
        }

        /**
         * 不要重复添加返回按钮
         * @see top.brmc.devlib.menu.Menu.addReturnButton
         */
        protected override fun addReturnButton(): Boolean {
            return false
        }

        protected override fun getInfo(): Array<String>? {
            return null
        }
    }

    init {
        this.parentMenu = parentMenu
        this.toRemoveType = toRemoveType
        this.toRemoveName = toRemoveName
        this.removeAction = removeAction
    }

    companion object {
        /**
         * 删除按钮的物品名称
         */
        private var title: String = "&4&lRemove {name}"

        /**
         * 删除按钮的物品描述（lore）
         */
        private var lore: MutableList<String> =
            Arrays.asList("&r", "&7The selected {type} will", "&7be removed permanently.")

        /**
         * 删除按钮的物品名称
         */
        @JvmStatic
        fun getTitle(): String {
            return title
        }

        /**
         * 删除按钮的物品名称
         */
        @JvmStatic
        fun setTitle(title: String) {
            ButtonRemove.title = title
        }

        /**
         * 删除按钮的物品描述（lore）
         */
        @JvmStatic
        fun getLore(): MutableList<String> {
            return lore
        }

        /**
         * 删除按钮的物品描述（lore）
         */
        @JvmStatic
        fun setLore(lore: MutableList<String>) {
            ButtonRemove.lore = lore
        }
    }
}
