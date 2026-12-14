package top.brmc.devlib.model

import java.util.ArrayList
import java.util.Arrays
import java.util.Collections
import java.util.HashMap
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.metadata.FixedMetadataValue
import org.bukkit.plugin.Plugin
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.command.PermsCommand
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 用于将聊天消息分页的草案 API。
 *
 * 早期实现参见 [PermsCommand]。
 */
class ChatPaginator @JvmOverloads constructor(
    linesPerPage: Int = ChatPaginator.PLUGIN_DEV_LIB_HEIGHT,
    themeColor: ChatColor = SimpleLocalization.Commands.HEADER_COLOR
) {
    /**
     * 每页多少行？屏幕上最多 20 行，需减去页眉和页脚。
     */
    private val linesPerPage: Int

    /**
     * 页眉和页脚使用的颜色
     */
    private val themeColor: ChatColor

    /**
     * 每页都包含的页眉。
     */
    private val header: MutableList<SimpleComponent> = ArrayList()

    /**
     * 各页及其内容。
     */
    private val pages: MutableMap<Int, MutableList<SimpleComponent>> = HashMap()

    /**
     * 每页都包含的页脚。
     */
    private val footer: MutableList<SimpleComponent> = ArrayList()

    /**
     * 在使用 [setPluginDevLibHeader] 且没有页脚的前提下，
     * 构建占满聊天栏最大化时整个可见区域的聊天分页。高度使用 [PLUGIN_DEV_LIB_HEIGHT]。
     *
     * @param themeColor
     */
    constructor(themeColor: ChatColor) : this(
        PLUGIN_DEV_LIB_HEIGHT,
        themeColor
    )

    /**
     * 设置各插件通用的标准 PluginDevLib 页眉。
     * ----------------
     * \\>title
     * ---------------
     *
     * @param title
     * @return
     */
    fun setPluginDevLibHeader(title: String): ChatPaginator {
        val format: String =
            SimpleLocalization.Commands.HEADER_FORMAT.replace("{theme_color}", this.themeColor.toString())
                .replace("{title}", title)
        for (message in format.split("\n")) {
            // Support centering inside the message itself
            var message: String = message
            val centeredParts: Array<String> = message.split("\\<center\\>").toTypedArray()
            if (centeredParts.size > 1) {
                Valid.checkBoolean(centeredParts.size == 2, "Cannot use <center> more than once in: " + title)
                message = centeredParts[0] + ChatUtil.center(
                    centeredParts[1],
                    SimpleLocalization.Commands.HEADER_CENTER_LETTER.get(0),
                    SimpleLocalization.Commands.HEADER_CENTER_PADDING.toInt()
                )
            }
            this.header.add(SimpleComponent.of(message))
        }
        return this
    }

    /**
     * 设置内容
     *
     * @param components
     * @return
     */
    fun setHeader(vararg components: SimpleComponent): ChatPaginator {
        Collections.addAll(this.header, *components)
        return this
    }

    /**
     * 设置内容
     *
     * @param messages
     * @return
     */
    fun setHeader(vararg messages: String): ChatPaginator {
        for (message in messages) this.header.add(SimpleComponent.of(message))
        return this
    }

    /**
     * 设置内容
     *
     * @param components
     * @return
     */
    fun setPages(vararg components: SimpleComponent): ChatPaginator {
        this.pages.clear()
        this.pages.putAll(Common.fillPages(this.linesPerPage, Arrays.asList(*components)))
        return this
    }

    /**
     * 设置内容
     *
     * @param messages
     * @return
     */
    fun setPages(vararg messages: String): ChatPaginator {
        val pages: MutableList<SimpleComponent> = ArrayList()
        for (message in messages) pages.add(SimpleComponent.of(message))
        return this.setPages(pages)
    }

    /**
     * 设置内容
     *
     * @param components
     * @return
     */
    fun setPages(components: MutableCollection<SimpleComponent>): ChatPaginator {
        this.pages.clear()
        this.pages.putAll(Common.fillPages(this.linesPerPage, components))
        return this
    }

    /**
     * 设置内容
     *
     * @param components
     * @return
     */
    fun setFooter(vararg components: SimpleComponent): ChatPaginator {
        Collections.addAll(this.footer, *components)
        return this
    }

    /**
     * 设置内容
     *
     * @param messages
     * @return
     */
    fun setFooter(vararg messages: String): ChatPaginator {
        for (message in messages) this.footer.add(SimpleComponent.of(message))
        return this
    }

    /**
     * 开始向发送者显示第一页
     *
     * @param sender
     */
    fun send(sender: CommandSender) {
        this.send(sender, 1)
    }

    /**
     * 向发送者显示给定页；若发送者是控制台，则不分页、完整输出
     *
     * @param sender
     * @param page
     */
    fun send(sender: CommandSender, page: Int) {
        if (Bukkit.isPrimaryThread()) this.send0(sender, page)
        else Common.runLater({ this.send0(sender, page) })
    }

    private fun send0(sender: CommandSender, page: Int) {
        if (sender is Player) {
            val player: Player = sender as Player
            // Remove old FoPages to prevent conflicts when two or more plugins use PluginDevLib shaded
            if (player.hasMetadata("FoPages")) {
                val owningPlugin: Plugin? = player.getMetadata("FoPages").get(0).getOwningPlugin()
                if (owningPlugin != null) player.removeMetadata("FoPages", owningPlugin)
            }
            player.setMetadata("FoPages", FixedMetadataValue(SimplePlugin.getInstance(), SimplePlugin.getNamed()))
            player.setMetadata(
                getPageNbtTag(),
                FixedMetadataValue(SimplePlugin.getInstance(), this)
            )
            player.chat("/#flp " + page)
        } else {
            for (component in this.header) component.send(sender)
            var amount: Int = 1
            for (components in this.pages.values) for (component in components) component.replace("{count}", amount++)
                .send(sender)
            for (component in this.footer) component.send(sender)
        }
    }

    /**
     * 每页多少行？屏幕上最多 20 行，需减去页眉和页脚。
     */
    fun getLinesPerPage(): Int {
        return this.linesPerPage
    }

    /**
     * 页眉和页脚使用的颜色
     */
    fun getThemeColor(): ChatColor {
        return this.themeColor
    }

    /**
     * 每页都包含的页眉。
     */
    fun getHeader(): MutableList<SimpleComponent> {
        return this.header
    }

    /**
     * 各页及其内容。
     */
    fun getPages(): MutableMap<Int, MutableList<SimpleComponent>> {
        return this.pages
    }

    /**
     * 每页都包含的页脚。
     */
    fun getFooter(): MutableList<SimpleComponent> {
        return this.footer
    }

    /**
     * 在使用 [setPluginDevLibHeader] 且没有页脚的前提下，
     * 构建占满聊天栏最大化时整个可见区域的聊天分页。
     * 高度使用 [PLUGIN_DEV_LIB_HEIGHT]，
     * 颜色使用 [top.brmc.devlib.settings.SimpleLocalization.Commands.HEADER_COLOR]。
     */
    init {
        this.linesPerPage = linesPerPage
        this.themeColor = themeColor
    }

    companion object {
        /**
         * 使用 [setPluginDevLibHeader] 时，
         * 可以填满所有聊天行（20 行）的高度。
         *
         * 之所以是 17，是因为我们的页眉占 3 行。
         */
        const val PLUGIN_DEV_LIB_HEIGHT: Int = 15
        @JvmStatic
        fun getPageNbtTag(): String {
            return "FoPages_" + SimplePlugin.getNamed()
        }
    }
}
