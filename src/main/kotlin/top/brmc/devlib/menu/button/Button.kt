package top.brmc.devlib.menu.button

import java.util.ArrayList
import java.util.function.BiConsumer
import java.util.function.Consumer
import java.util.function.Supplier
import org.bukkit.conversations.ConversationContext
import org.bukkit.conversations.Prompt
import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import top.brmc.devlib.Valid
import top.brmc.devlib.conversation.SimplePrompt
import top.brmc.devlib.conversation.SimpleStringPrompt
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.model.RangedValue
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 表示菜单中可点击的按钮
 */
abstract class Button {
    /**
     * 此按钮在菜单中的槽位
     */
    private var slot: Int = -1

    /**
     * 使用给定槽位创建新按钮
     *
     * @param slot
     */
    constructor(slot: Int) {
        this.slot = slot
    }

    /**
     * 创建一个没有槽位的新按钮。
     */
    constructor()

    // ----------------------------------------------------------------
    // Button functions
    // ----------------------------------------------------------------
    /**
     * 按钮被点击时自动调用
     *
     * @param player
     * @param menu
     * @param click
     */
    abstract fun onClickedInMenu(player: Player, menu: Menu, click: ClickType)

    /**
     * 表示此按钮的物品。提示：使用 [ItemCreator] 创建。
     *
     * @return 此按钮的物品
     */
    abstract fun getItem(): ItemStack

    override fun toString(): String {
        val item: ItemStack = this.getItem()
        return this.javaClass.getSimpleName() + "{" + (if (item != null) item.getType() else "null") + "}"
    }

    // ----------------------------------------------------------------
    // Helper classes methods
    // ----------------------------------------------------------------
    /**
     * 点击时不执行任何操作的按钮。
     */
    class DummyButton internal constructor(item: ItemStack) : Button() {
        /**
         * 此按钮的图标
         */
        private val item: ItemStack

        /**
         * 点击时不执行任何操作
         */
        override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
        }

        init {
            this.item = item
        }

        override fun getItem(): ItemStack {
            return this.item
        }
    }

    /**
     * 此按钮在菜单中的槽位
     */
    fun getSlot(): Int {
        return this.slot
    }

    companion object {
        /**
         * 信息按钮的材质，参见 [makeInfo]
         */
        private var infoButtonMaterial: CompMaterial = CompMaterial.NETHER_STAR

        /**
         * 信息按钮的标题，参见 [makeInfo]
         *
         * 会自动着色。
         */
        private var infoButtonTitle: String = SimpleLocalization.Menu.TOOLTIP_INFO
        // ----------------------------------------------------------------
        // Static methods
        // ----------------------------------------------------------------
        /**
         * 创建一个新的下界之星按钮，点击时没有任何动作，
         * 纯粹用于显示说明文字。
         *
         * 每行描述默认以灰色开头，并会替换颜色代码。
         *
         * 使用 [setInfoButtonMaterial] 和 [setInfoButtonTitle] 进行自定义。
         *
         * @param description 按钮的描述
         * @return 该按钮
         */
        @JvmStatic
        fun makeInfo(vararg description: String): DummyButton {
            val lores: MutableList<String> = ArrayList()
            lores.add(" ")
            for (line in description) lores.add(line)
            return makeDummy(
                ItemCreator.of(infoButtonMaterial)
                    .name(infoButtonTitle).hideTags(true).lore(lores)
            )
        }

        /**
         * 创建一个新的空按钮（空气）
         *
         * @return 新的空气占位按钮
         */
        @JvmStatic
        fun makeEmpty(): DummyButton {
            return makeDummy(ItemCreator.of(CompMaterial.AIR))
        }

        /**
         * 创建一个点击时不执行任何操作的占位按钮
         *
         * @param material
         * @param title
         * @param lore
         * @return
         */
        @JvmStatic
        fun makeDummy(
            material: CompMaterial,
            title: String,
            vararg lore: String
        ): DummyButton {
            return makeDummy(ItemCreator.of(material).name(title).lore(*lore))
        }

        /**
         * 创建一个点击时不执行任何操作的占位按钮
         *
         * @param creator 图标创建器
         * @return 该按钮
         */
        @JvmStatic
        fun makeDummy(creator: ItemCreator): DummyButton {
            return makeDummy(creator.makeMenuTool())
        }

        /**
         * 创建一个点击时不执行任何操作的占位按钮
         *
         * @param item 物品
         * @return 该按钮
         */
        @JvmStatic
        fun makeDummy(item: ItemStack): DummyButton {
            return DummyButton(item)
        }

        /**
         * 创建一个简易按钮，带有给定的图标、标题、标签（描述第二行）以及
         * 接收点击玩家的点击函数
         *
         * 重要：调用 [Menu.restartMenu] 时更改图标不会生效，你必须
         * 创建匿名 [Button] 类才能实现。
         *
         * @param icon
         * @param title
         * @param label
         * @param onClickFunction
         * @return
         */
        @JvmStatic
        fun makeSimple(
            icon: CompMaterial,
            title: String,
            label: String,
            onClickFunction: Consumer<Player>
        ): Button {
            return object : Button() {
                override fun getItem(): ItemStack {
                    return ItemCreator.of(icon).name(title).lore("").lore(label.split("\n").toMutableList()).makeMenuTool()
                }

                override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                    onClickFunction.accept(player)
                }
            }
        }

        /**
         * 使用给定构建器和点击动作创建简易按钮
         *
         * 重要：调用 [Menu.restartMenu] 时更改图标不会生效，你必须
         * 创建匿名 [Button] 类才能实现。
         *
         * @param builder
         * @param onClickFunction
         * @return
         */
        @JvmStatic
        fun makeSimple(builder: ItemCreator, onClickFunction: Consumer<Player>): Button {
            return object : Button() {
                override fun getItem(): ItemStack {
                    return builder.makeMenuTool()
                }

                override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                    onClickFunction.accept(player)
                }
            }
        }

        /**
         * 创建一个简易按钮，带有给定的图标、标题、标签（描述第二行）以及
         * 接收玩家和点击类型的点击函数
         *
         * 重要：调用 [Menu.restartMenu] 时更改图标不会生效，你必须
         * 创建匿名 [Button] 类才能实现。
         *
         * @param icon
         * @param title
         * @param label
         * @param onClickFunction
         * @return
         */
        @JvmStatic
        fun makeSimple(
            icon: CompMaterial,
            title: String,
            label: String,
            onClickFunction: BiConsumer<Player, ClickType>
        ): Button {
            return object : Button() {
                override fun getItem(): ItemStack {
                    return ItemCreator.of(icon, title, "", label).makeMenuTool()
                }

                override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                    onClickFunction.accept(player, click)
                }
            }
        }

        /**
         * 创建一个可切换开/关状态的功能按钮，通常
         * 用于切换文件中的设置，例如 Boss 是否掉落物品等。
         *
         * @param creator
         * @param getter
         * @param setter
         * @return
         */
        @JvmStatic
        fun makeBoolean(
            creator: ItemCreator,
            getter: Supplier<Boolean>,
            setter: Consumer<Boolean>
        ): Button {
            val menuTitle: String = creator.getName()!!.lowercase()
            return object : Button() {
                override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                    val has: Boolean = getter.get()
                    setter.accept(!has)
                    val newMenu: Menu = menu.newInstance()
                    newMenu.displayTo(player)
                    newMenu.restartMenu((if (has) "&4Disabled" else "&2Enabled") + " " + menuTitle + "!")
                }

                override fun getItem(): ItemStack {
                    val has: Boolean = getter.get()
                    val item: ItemStack = creator.glow(has).make()
                    val meta: ItemMeta = item.getItemMeta()
                    meta.setLore(
                        Replacer.replaceArray(
                            meta.getLore()!!,
                            "status",
                            if (has) "&aEnabled" else "&cDisabled"
                        )
                    )
                    item.setItemMeta(meta)
                    return item
                }
            }
        }

        /**
         * 创建整数输入提示的便捷方法
         *
         * @param item
         * @param question
         * @param minMaxRange
         * @param getter
         * @param setter
         * @return
         */
        @JvmStatic
        fun makeIntegerPrompt(
            item: ItemCreator,
            question: String,
            minMaxRange: RangedValue,
            getter: Supplier<Any>,
            setter: Consumer<Int>
        ): Button {
            return makeIntegerPrompt(
                item,
                question,
                null,
                minMaxRange,
                getter,
                setter
            )
        }

        /**
         * 创建整数输入提示的便捷方法
         *
         * @param item
         * @param question
         * @param menuTitle
         * @param minMaxRange
         * @param getter
         * @param setter
         * @return
         */
        @JvmStatic
        fun makeIntegerPrompt(
            item: ItemCreator,
            question: String,
            menuTitle: String?,
            minMaxRange: RangedValue,
            getter: Supplier<Any>,
            setter: Consumer<Int>
        ): Button {
            return object : Button() {
                override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                    object : SimplePrompt() {
                        protected override fun getPrompt(ctx: ConversationContext): String {
                            return question.replace("{current}", getter.get().toString())
                        }

                        protected override fun isInputValid(context: ConversationContext, input: String): Boolean {
                            return Valid.isInteger(input) && Valid.isInRange(
                                Integer.parseInt(input).toLong(),
                                minMaxRange.getMinLong(),
                                minMaxRange.getMaxLong()
                            )
                        }

                        protected override fun getFailedValidationText(
                            context: ConversationContext,
                            invalidInput: String
                        ): String {
                            return "Invalid input \'" + invalidInput + "\'! Enter a whole number from " + minMaxRange.getMinLong() + " to " + minMaxRange.getMaxLong() + "."
                        }

                        protected override fun getMenuAnimatedTitle(): String? {
                            return if (menuTitle != null) "&9" + menuTitle.substring(0, 1)
                                .uppercase() + menuTitle.substring(1) + " set to " + getter.get() + "!" else null
                        }

                        protected override fun acceptValidatedInput(context: ConversationContext, input: String): Prompt {
                            setter.accept(Integer.parseInt(input))
                            return END_OF_CONVERSATION
                        }
                    }.show(player)
                }

                override fun getItem(): ItemStack {
                    return item.make()
                }
            }
        }

        /**
         * 创建小数输入提示的便捷方法
         *
         * @param item
         * @param question
         * @param minMaxRange
         * @param setter
         * @return
         */
        @JvmStatic
        fun makeDecimalPrompt(
            item: ItemCreator,
            question: String,
            minMaxRange: RangedValue,
            setter: Consumer<Double>
        ): Button {
            return makeDecimalPrompt(
                item,
                question,
                minMaxRange,
                null,
                setter
            )
        }

        /**
         * 创建小数输入提示的便捷方法
         *
         * @param item
         * @param question
         * @param minMaxRange
         * @param getter
         * @param setter
         * @return
         */
        @JvmStatic
        fun makeDecimalPrompt(
            item: ItemCreator,
            question: String,
            minMaxRange: RangedValue,
            getter: Supplier<Any>?,
            setter: Consumer<Double>
        ): Button {
            return makeDecimalPrompt(
                item,
                question,
                null,
                minMaxRange,
                getter,
                setter
            )
        }

        /**
         * 创建小数输入提示的便捷方法
         *
         * @param item
         * @param question
         * @param menuTitle
         * @param minMaxRange
         * @param getter
         * @param setter
         * @return
         */
        @JvmStatic
        fun makeDecimalPrompt(
            item: ItemCreator,
            question: String,
            menuTitle: String?,
            minMaxRange: RangedValue,
            getter: Supplier<Any>?,
            setter: Consumer<Double>
        ): Button {
            return object : Button() {
                override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                    object : SimplePrompt() {
                        protected override fun getPrompt(ctx: ConversationContext): String {
                            return question.replace("{current}", if (getter != null) getter.get().toString() else "")
                        }

                        protected override fun isInputValid(context: ConversationContext, input: String): Boolean {
                            return Valid.isDecimal(input) && Valid.isInRange(
                                java.lang.Double.parseDouble(input),
                                minMaxRange.getMinDouble(),
                                minMaxRange.getMaxDouble()
                            )
                        }

                        protected override fun getFailedValidationText(
                            context: ConversationContext,
                            invalidInput: String
                        ): String {
                            return "Invalid input \'" + invalidInput + "\'! Enter a whole number from " + minMaxRange.getMinDouble() + " to " + minMaxRange.getMaxDouble() + "."
                        }

                        protected override fun getMenuAnimatedTitle(): String? {
                            return if (menuTitle != null) "&9" + menuTitle.substring(0, 1)
                                .uppercase() + menuTitle.substring(1) + " set to " + getter!!.get() + "!" else null
                        }

                        protected override fun acceptValidatedInput(context: ConversationContext, input: String): Prompt {
                            setter.accept(java.lang.Double.parseDouble(input))
                            return END_OF_CONVERSATION
                        }
                    }.show(player)
                }

                override fun getItem(): ItemStack {
                    val itemstack: ItemStack = item.make()
                    val meta: ItemMeta = itemstack.getItemMeta()
                    meta.setLore(
                        Replacer.replaceArray(
                            meta.getLore()!!,
                            "current",
                            if (getter != null) getter.get().toString() else ""
                        )
                    )
                    itemstack.setItemMeta(meta)
                    return itemstack
                }
            }
        }

        /**
         * 创建字符串输入提示的便捷方法
         *
         * @param creator
         * @param question
         * @param onPromptFinish
         * @return
         */
        @JvmStatic
        fun makeStringPrompt(
            creator: ItemCreator,
            question: String,
            onPromptFinish: Consumer<String>
        ): Button {
            return makeStringPrompt(
                creator,
                question,
                null,
                onPromptFinish
            )
        }

        /**
         * 创建字符串输入提示的便捷方法
         *
         * @param creator
         * @param question
         * @param menuTitle
         * @param onPromptFinish
         * @return
         */
        @JvmStatic
        fun makeStringPrompt(
            creator: ItemCreator,
            question: String,
            menuTitle: String?,
            onPromptFinish: Consumer<String>
        ): Button {
            return object : Button() {
                override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
                    object : SimpleStringPrompt(question) {
                        protected override fun getMenuAnimatedTitle(): String? {
                            return menuTitle
                        }

                        protected override fun onValidatedInput(context: ConversationContext, input: String) {
                            onPromptFinish.accept(input)
                        }
                    }.show(player)
                }

                override fun getItem(): ItemStack {
                    return creator.make()
                }
            }
        }

        /**
         * 信息按钮的材质，参见 [makeInfo]
         */
        @JvmStatic
        fun setInfoButtonMaterial(infoButtonMaterial: CompMaterial) {
            Button.infoButtonMaterial = infoButtonMaterial
        }

        /**
         * 信息按钮的标题，参见 [makeInfo]
         *
         * 会自动着色。
         */
        @JvmStatic
        fun setInfoButtonTitle(infoButtonTitle: String) {
            Button.infoButtonTitle = infoButtonTitle
        }
    }
}
