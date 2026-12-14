package top.brmc.devlib.menu.button

import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Valid
import top.brmc.devlib.conversation.SimpleConversation
import top.brmc.devlib.conversation.SimplePrompt
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.remain.CompMaterial

/**
 * 运行服务器对话的按钮
 */
class ButtonConversation private constructor(
    conversation: SimpleConversation?,
    prompt: SimplePrompt?,
    item: ItemStack
) : Button() {
    /**
     * 要启动的服务器对话；若设置了 [SimplePrompt] 则为 null
     */
    private val conversation: SimpleConversation?

    /**
     * 要显示的提示；若设置了 [conversation] 则为 null
     */
    private val prompt: SimplePrompt?

    /**
     * 代表此按钮的物品
     */
    private val item: ItemStack

    /**
     * [ItemCreator.of] 的便捷快捷方式
     *
     * @param convo
     * @param material
     * @param title
     * @param lore
     */
    constructor(convo: SimpleConversation, material: CompMaterial, title: String, vararg lore: String) : this(
        convo,
        ItemCreator.of(material, title, *lore)
    )

    /**
     * 创建一个点击时启动服务器对话的新按钮
     *
     * @param convo
     * @param item
     */
    constructor(convo: SimpleConversation, item: ItemCreator) : this(convo, null, item.make())

    /**
     * [ItemCreator.of] 的便捷快捷方式
     *
     * @param prompt
     * @param material
     * @param title
     * @param lore
     */
    constructor(prompt: SimplePrompt, material: CompMaterial, title: String, vararg lore: String) : this(
        prompt,
        ItemCreator.of(material, title, *lore)
    )

    /**
     * 根据单个提示创建一个新对话
     *
     * @param prompt
     * @param item
     */
    constructor(prompt: SimplePrompt, item: ItemCreator) : this(null, prompt, item.hideTags(true).make())

    init {
        this.conversation = conversation
        this.prompt = prompt
        this.item = item
    }

    override fun onClickedInMenu(player: Player, menu: Menu, click: ClickType) {
        Valid.checkBoolean(this.conversation != null || this.prompt != null, "Conversation and prompt cannot be null!")
        val convo: SimpleConversation? = this.conversation
        val prompt: SimplePrompt? = this.prompt
        if (convo != null) {
            convo.setMenuToReturnTo(menu)
            convo.start(player)
        } else prompt!!.show(player)
    }

    /**
     * 代表此按钮的物品
     */
    override fun getItem(): ItemStack {
        return this.item
    }
}
