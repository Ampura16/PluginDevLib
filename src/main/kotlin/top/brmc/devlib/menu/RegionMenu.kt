package top.brmc.devlib.menu

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common
import top.brmc.devlib.menu.button.Button
import top.brmc.devlib.menu.button.ButtonRemove
import top.brmc.devlib.menu.model.ItemCreator
import top.brmc.devlib.region.DiskRegion
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.settings.SimpleSettings

/**
 * 控制区域的菜单。
 */
class RegionMenu private constructor(region: DiskRegion) : Menu(SelectRegionMenu.create(), true) {
    private val teleportButton: Button
    private val viewButton: Button
    private val removeButton: Button

    init {
        if (region == null) {
            throw NullPointerException("region is marked non-null but is null")
        }
        val regionName: String = region.getName()!!
        this.setTitle("Region " + regionName)
        this.setSize(9 * 4)
        this.teleportButton = Button.makeSimple(
            ItemCreator.of(
                CompMaterial.ENDER_PEARL,
                "Teleport",
                "",
                "Click to teleport",
                "to region center."
            ), { player ->
                player.chat("/" + SimpleSettings.MAIN_COMMAND_ALIASES.get(0) + " region tp " + regionName)
            })
        this.viewButton = Button.makeSimple(
            ItemCreator.of(
                CompMaterial.GLASS,
                "Visualize",
                "",
                "Click to visualize",
                "region borders."
            ), { player ->
                player.closeInventory()
                player.chat("/" + SimpleSettings.MAIN_COMMAND_ALIASES.get(0) + " region view " + regionName)
            })
        this.removeButton = ButtonRemove(this, "region", regionName, {
            // Remove the boss from disk
            DiskRegion.removeRegion(region)
            // Show parent menu for convenience
            val nextMenu: Menu = SelectRegionMenu.create()
            nextMenu.displayTo(this.getViewer()!!)
            Common.runLater(2, { nextMenu.animateTitle("&4Removed Region " + regionName) })
        })
    }

    override fun getItemAt(slot: Int): ItemStack? {
        if (slot == 9 * 1 + 2) return this.teleportButton.getItem()
        if (slot == 9 * 1 + 4) return this.viewButton.getItem()
        if (slot == 9 * 1 + 6) return this.removeButton.getItem()
        return NO_ITEM
    }

    protected override fun getInfo(): Array<String> {
        return arrayOf<String>(
            "This the main region menu. Edit region",
            "options here or via /" + SimpleSettings.MAIN_COMMAND_ALIASES.get(0) + " region command."
        )
    }

    companion object {
        /* ------------------------------------------------------------------------------- */ /* Static */ /* ------------------------------------------------------------------------------- */
        @JvmStatic
        fun showTo(player: Player, region: DiskRegion) {
            RegionMenu(region).displayTo(player)
        }
    }
}
