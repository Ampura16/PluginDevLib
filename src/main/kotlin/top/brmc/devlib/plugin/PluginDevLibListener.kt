package top.brmc.devlib.plugin

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerCommandPreprocessEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.server.ServiceRegisterEvent
import org.bukkit.metadata.FixedMetadataValue
import org.bukkit.plugin.Plugin
import top.brmc.devlib.Common
import top.brmc.devlib.MathUtil
import top.brmc.devlib.Messenger
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.model.ChatPaginator
import top.brmc.devlib.model.HookManager
import top.brmc.devlib.model.SimpleComponent
import top.brmc.devlib.model.SimpleScoreboard
import top.brmc.devlib.model.SpigotUpdater
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 监听一些我们为你自动处理的事件
 */
internal class PluginDevLibListener : Listener {
    @EventHandler(priority = EventPriority.HIGHEST)
    fun onQuit(event: PlayerQuitEvent) {
        SimpleScoreboard.clearBoardsFor(event.getPlayer())
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    fun onServiceRegister(event: ServiceRegisterEvent) {
        HookManager.updateVaultIntegration()
    }

    /**
     * [ChatPaginator] 的处理器
     *
     * @param event
     */
    @EventHandler(priority = EventPriority.LOWEST)
    fun onCommand(event: PlayerCommandPreprocessEvent) {
        val player: Player = event.getPlayer()
        val message: String = event.getMessage()

        if (!message.startsWith("/#flp")) return

        val args: MutableList<String> = message.split(" ").toMutableList()

        if (args.size != 2) {
            Common.tell(player, SimpleLocalization.Pages.NO_PAGE_NUMBER)

            event.setCancelled(true)
            return
        }

        val nbtPageTag: String = ChatPaginator.getPageNbtTag()

        if (!player.hasMetadata(nbtPageTag)) {
            event.setCancelled(true)

            return
        }

        // Prevent shading issue with multiple plugins having PluginDevLib shaded
        if (player.hasMetadata("FoPages") && !player.getMetadata("FoPages").get(0).asString()
                .equals(SimplePlugin.getNamed())
        ) return

        val numberRaw: String = args[1]
        var page: Int = -1

        try {
            page = Integer.parseInt(numberRaw) - 1
        } catch (ex: NumberFormatException) {
            Common.tell(player, SimpleLocalization.Pages.INVALID_PAGE.replace("{input}", numberRaw))

            event.setCancelled(true)
            return
        }

        val chatPages: ChatPaginator = player.getMetadata(nbtPageTag).get(0).value() as ChatPaginator
        val pages: MutableMap<Int, MutableList<SimpleComponent>> = chatPages.getPages()

        // Remove empty lines
        pages.entries.removeIf({ entry -> entry.value.isEmpty() })

        if (pages.isEmpty() || !pages.containsKey(page)) {
            val playerMessage: String =
                if (pages.isEmpty()) SimpleLocalization.Pages.NO_PAGES else SimpleLocalization.Pages.NO_PAGE

            if (Messenger.ENABLED) Messenger.error(player, playerMessage)
            else Common.tell(player, playerMessage)

            event.setCancelled(true)
            return
        }

        run {
            // Send the message body
            for (component in chatPages.getHeader()) component.send(player)

            val messagesOnPage: MutableList<SimpleComponent> = pages.get(page)!!
            var count: Int = 1

            for (comp in messagesOnPage) comp.replace("{count}", page + count++).send(player)

            var whiteLines: Int = chatPages.getLinesPerPage()

            if (whiteLines == 15 && pages.size === 1) if (messagesOnPage.size < 17) whiteLines = 7
            else whiteLines += 2

            for (i in messagesOnPage.size..<whiteLines) SimpleComponent.of("&r").send(player)
            for (component in chatPages.getFooter()) component.send(player)
        }

        // Fill in the pagination line
        if (MinecraftVersion.atLeast(V.v1_7) && pages.size > 1) {
            Common.tellNoPrefix(player, " ")

            val pagesDigits: Int = (Math.log10(pages.size.toDouble()) + 1).toInt()
            val multiply: Int = 23 - MathUtil.ceiling(pagesDigits.toDouble()).toInt()

            val pagination: SimpleComponent =
                SimpleComponent.of(chatPages.getThemeColor().toString() + "&m" + Common.duplicate("-", multiply) + "&r")

            if (page == 0) pagination.append(" &7« ")
            else pagination.append(" &6« ")
                .onHover(SimpleLocalization.Pages.GO_TO_PAGE.replace("{page}", page.toString()))
                .onClickRunCmd("/#flp " + page)

            pagination.append("&f" + (page + 1)).onHover(SimpleLocalization.Pages.GO_TO_FIRST_PAGE)
                .onClickRunCmd("/#flp 1")
            pagination.append("/").onHover(*SimpleLocalization.Pages.TOOLTIP)
            pagination.append(pages.size.toString()).onHover(SimpleLocalization.Pages.GO_TO_LAST_PAGE)
                .onClickRunCmd("/#flp " + pages.size)

            if (page + 1 >= pages.size) pagination.append(" &7» ")
            else pagination.append(" &6» ")
                .onHover(SimpleLocalization.Pages.GO_TO_PAGE.replace("{page}", (page + 2).toString()))
                .onClickRunCmd("/#flp " + (page + 2))

            pagination.append(chatPages.getThemeColor().toString() + "&m" + Common.duplicate("-", multiply))

            pagination.send(player)
        }

        // Prevent "Unknown command message"
        event.setCancelled(true)
    }

    @EventHandler(priority = EventPriority.LOWEST)
    fun onJoin(event: PlayerJoinEvent) {
        val player: Player = event.getPlayer()
        val check: SpigotUpdater? = SimplePlugin.getInstance().getUpdateCheck()

        if (check != null && check.isNewVersionAvailable() && PlayerUtil.hasPerm(
                player,
                check.getPermission().replace("{plugin_name}", SimplePlugin.getNamed().lowercase().replace(" ", "_"))
            )
        ) Common.tellLater(4 * 20, player, check.getNotifyMessage())

        // Workaround for Essentials and CMI bug where they report "vanished" metadata when
        // the /vanish command is run, but forgot to do so after reload, despite player still
        // being vanished. So we just set the metadata on join back manually.
        //
        // Saves tons of performance when we check if a player is vanished.
        if (!player.hasMetadata("vanished")) {
            val essVanished: Boolean = HookManager.isVanishedEssentials(player)
            val cmiVanished: Boolean = HookManager.isVanishedCMI(player)
            val advVanished: Boolean = HookManager.isVanishedAdvancedVanish(player)
            val premiumVanishVanished: Boolean = HookManager.isVanishedPremiumVanish(player)

            if (essVanished || cmiVanished || advVanished || premiumVanishVanished) {
                val plugin: Plugin? = Bukkit.getPluginManager()
                    .getPlugin(if (essVanished) "Essentials" else if (cmiVanished) "CMI" else if (advVanished) "AdvancedVanish" else "PremiumVanish")

                player.setMetadata("vanished", FixedMetadataValue(plugin!!, true))
            }
        }
    }
}
