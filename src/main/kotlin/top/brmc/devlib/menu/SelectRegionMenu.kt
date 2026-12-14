package top.brmc.devlib.menu

import org.bukkit.entity.Player
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Messenger
import top.brmc.devlib.conversation.CreateRegionPrompt
import top.brmc.devlib.menu.button.Button
import top.brmc.devlib.menu.button.StartPosition
import top.brmc.devlib.menu.button.annotation.Position
import top.brmc.devlib.menu.model.InventoryDrawer
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.region.DiskRegion
import top.brmc.devlib.remain.CompColor
import top.brmc.devlib.remain.CompMaterial

/**
 * 玩家可以选择或创建区域的菜单。
 */
class SelectRegionMenu(parent: Menu?) : MenuPagged<String>(parent, DiskRegion.getRegionNames()) {
    @Position(start = StartPosition.BOTTOM_LEFT)
    private val createButton: Button

    private var colorMask: Int = CompColor.values().size

    init {
        this.setTitle("Create Or Edit Regions")

        this.createButton = Button.makeSimple(
            ItemCreator.of(
                CompMaterial.EMERALD,
                "&aCreate New",
                "",
                "Click to create",
                "a new region."
            ), { player ->
                if (SimplePlugin.getInstance().areToolsEnabled()) CreateRegionPrompt.showToOrHint(player)
                else {
                    player.closeInventory()

                    Messenger.error(player, "Enable Register_Tools in settings.yml before creating regions!")
                }
            })
    }

    /**
     * @see top.brmc.devlib.menu.MenuPagged.onPostDisplay
     */
    protected override fun onPostDisplay(drawer: InventoryDrawer) {
        this.colorMask = 0
    }

    protected override fun convertToItemStack(regionName: String): ItemStack {
        return ItemCreator.of(
            CompMaterial.WHITE_STAINED_GLASS,
            "Region " + regionName,
            "",
            "Click to open the region",
            "menu and customize it."
        )
            .color(CompColor.values()[this.colorMask++ % CompColor.values().size])
            .make()
    }

    protected override fun getInfo(): Array<String> {
        return arrayOf<String>(
            "Select a region to open its",
            "menu and customize it.",
        )
    }

    override fun newInstance(): Menu {
        return SelectRegionMenu(this.getParent())
    }

    protected override fun onPageClick(player: Player, regionName: String, click: ClickType) {
        RegionMenu.showTo(player, DiskRegion.findRegion(regionName) ?: return)
    }

    companion object {
        /* ------------------------------------------------------------------------------- */ /* Static */ /* ------------------------------------------------------------------------------- */
        @JvmStatic
        fun create(parent: Menu): Menu {
            return SelectRegionMenu(parent)
        }

        @JvmStatic
        fun create(): Menu {
            return SelectRegionMenu(null)
        }
    }
}
