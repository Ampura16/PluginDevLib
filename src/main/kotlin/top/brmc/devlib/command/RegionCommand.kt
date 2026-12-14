package top.brmc.devlib.command

import java.util.ArrayList
import org.bukkit.ChatColor
import org.bukkit.Location
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.Common
import top.brmc.devlib.Messenger
import top.brmc.devlib.RandomUtil
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.RegionMenu
import top.brmc.devlib.menu.SelectRegionMenu
import top.brmc.devlib.menu.tool.RegionTool
import top.brmc.devlib.model.ChatPaginator
import top.brmc.devlib.model.SimpleComponent
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.region.DiskRegion
import top.brmc.devlib.settings.SimpleSettings
import top.brmc.devlib.visual.VisualizedRegion

/**
 * 管理插件领地系统的命令。
 *
 * 要使用它，先在 [SimplePlugin.areRegionsEnabled] 中启用领地，
 * 再在你继承 [SimpleCommandGroup] 的类中手动注册此子命令。
 */
open class RegionCommand : SimpleSubCommand("region|rg") {
    init {
        this.setDescription("Create regions.")
        this.setUsage("<params ...>")
        this.setMinArguments(1)
    }

    override fun showInHelp(): Boolean {
        return SimplePlugin.getInstance().areRegionsEnabled()
    }

    /**
     * @see top.brmc.devlib.command.SimpleCommand.getMultilineUsageMessage
     */
    override fun getMultilineUsageMessage(): Array<String> {
        return Param.generateUsages()
    }

    /**
     * @see top.brmc.devlib.command.SimpleCommand.onCommand
     */
    protected override fun onCommand() {
        val regionName: String? = if (this.args.size > 1) this.args[1] else null
        val region: DiskRegion? = if (regionName != null) DiskRegion.findRegion(regionName) else null
        val param: Param? =
            Param.find(this.args[0])
        this.checkNotNull(
            param,
            "No such param \'{0}\'. Available: " + Common.join(Param.entries.toTypedArray())
        )
        //
        // Commands without a region.
        //
        if (param == Param.LIST) {
            val regions: MutableCollection<DiskRegion> = DiskRegion.getRegions()
            if (regions.isEmpty()) this.returnTell("There are no regions created yet.")
            val components: MutableList<SimpleComponent> = ArrayList()
            for (otherRegion in DiskRegion.getRegions()) {
                val longestText: String = "&7Secondary: &2" + this.shortLocation(otherRegion.getSecondary())
                components.add(
                    SimpleComponent.of(" ").append("&8[&4X&8]").onHover("&7Click to remove permanently.")
                        .onClickRunCmd("/" + this.getLabel() + " " + this.getSublabel() + " " + Param.REMOVE + " " + otherRegion.getName() + " -list")
                        .append(" ").append("&8[&2?&8]").onHover("&7Click to visualize.")
                        .onClickRunCmd("/" + this.getLabel() + " " + this.getSublabel() + " " + Param.VIEW + " " + otherRegion.getName() + " -list")
                        .append(" ").append("&8[&3>&8]").onHover("&7Click to teleport to the center.")
                        .onClickRunCmd("/" + this.getLabel() + " " + this.getSublabel() + " " + Param.TELEPORT + " " + otherRegion.getName() + " -list")
                        .append(" ").append("&7" + otherRegion.getName()).onHover(
                            ChatUtil.center(
                                "&fRegion Information",
                                longestText.length * 2 + longestText.length / 3
                            ),
                            "&7Primary: &2" + this.shortLocation(otherRegion.getPrimary()),
                            longestText,
                            "&7Size: &2" + otherRegion.getBlocks().size + " blocks"
                        )
                )
            }
            ChatPaginator(ChatColor.DARK_RED).setPluginDevLibHeader(
                "Listing " + Common.plural(
                    regions.size.toLong(),
                    "Region"
                )
            ).setPages(components).send(this.getSender())
            return
        } else if (param == Param.NEW) {
            this.checkConsole()
            this.checkArgs(2, "Please specify the region name.")
            this.checkBoolean(region == null, "Region \'" + regionName + "\' already exists.")
            val createdRegion: VisualizedRegion = DiskRegion.getCreatedRegion(this.getPlayer()!!)
            if (!createdRegion.isWhole()) {
                RegionTool.getInstance().giveIfHasnt(this.getPlayer()!!)
                this.tellError("You must select a region first using the region tool which was given to you.")
                return
            }
            DiskRegion.createRegion(regionName!!, createdRegion)
            this.tellSuccess("Region \'" + regionName + "\' has been created.")
            return
        } else if (param == Param.TOOL) {
            this.checkConsole()
            RegionTool.getInstance().giveIfHasnt(this.getPlayer()!!)
            this.tellSuccess("You were given a region tool. Left click to set primary, right click to set secondary.")
            return
        } else if (param == Param.PRIMARY || param == Param.SECONDARY) {
            this.checkConsole()
            val createdRegion: VisualizedRegion = DiskRegion.getCreatedRegion(this.getPlayer()!!)
            val location: Location = this.getPlayer()!!.getLocation()
            if (param == Param.PRIMARY) createdRegion.setPrimary(location)
            else createdRegion.setSecondary(location)
            this.tellSuccess("Set the " + (if (param == Param.PRIMARY) "primary" else "secondary") + " region point." + (if (createdRegion.isWhole()) " Use /{label} {sublabel} new <name> to create the region." else ""))
            return
        } else if (param == Param.MENU) {
            this.checkConsole()
            if (this.args.size > 1) {
                this.checkNotNull(region, "&cRegion \'" + regionName + "\' doesn\'t exists.")
                RegionMenu.showTo(this.getPlayer()!!, region!!)
            } else SelectRegionMenu.create().displayTo(this.getPlayer()!!)
            return
        }
        // Require region name for all params below, except view, but when it is provided, check it
        if (param != Param.VIEW || (param == Param.VIEW && regionName != null)) {
            this.checkNotNull(regionName, "&cPlease specify the region name.")
            this.checkNotNull(region, "&cRegion \'" + regionName + "\' doesn\'t exists.")
        }
        if (param == Param.REMOVE) {
            DiskRegion.removeRegion(region!!)
            this.tellAndList(region!!, "&7Removed region named \'&2" + regionName + "&7\'")
        } else if (param == Param.VIEW) {
            this.checkConsole()
            if (region != null) {
                region.visualize(this.getPlayer()!!)
                this.tellAndList(region, "&7Region \'&2" + regionName + "&7\' is being visualized for 10 seconds.")
            } else {
                val playerLocation: Location = this.getPlayer()!!.getLocation()
                var count: Int = 0
                for (otherRegion in DiskRegion.getRegions()) if (otherRegion.getCenter()!!
                        .distance(playerLocation) < 100
                ) {
                    otherRegion.visualize(this.getPlayer()!!, RandomUtil.nextColor())
                    count++
                }
                this.tellSuccess("&7Visualized " + Common.plural(count.toLong(), "region") + " nearby for 10 seconds.")
            }
        } else if (param == Param.TELEPORT) {
            region!!.teleportToCenter(this.getPlayer()!!)
            this.tellAndList(region!!, "&7Teleported to the center of region \'&2" + regionName + "&7\'")
        } else throw FoException("Unhandled param " + param)
    }

    /*
	 * Util method to show the given region using the given message.
	 *
	 * We automatically will invoke /{label} region list before showing this message.
	 */
    private fun tellAndList(region: DiskRegion, message: String) {
        if (this.isPlayer() && this.args.size > 2 && "-list".equals(this.args[2])) this.getPlayer()!!
            .performCommand(this.getLabel() + " " + this.getSublabel() + " " + Param.LIST)
        SimpleComponent.of(Messenger.getInfoPrefix() + message).append(" Click here to open its menu.")
            .onHover("&7Click to open region menu.")
            .onClickRunCmd("/" + SimpleSettings.MAIN_COMMAND_ALIASES.get(0) + " region menu " + region.getName())
            .send(this.getSender())
    }

    /*
     * 格式化可能为 null 的位置，行为与原 Common.shortLocation(Location) 的空值处理保持一致。
     */
    private fun shortLocation(location: Location?): String {
        if (location == null) return "Location(null)"
        return Common.shortLocation(location)
    }

    public override fun tabComplete(): MutableList<String> {
        val param: Param? =
            if (this.args.size > 0) Param.find(this.args[0]) else null
        when (this.args.size) {
            1 -> return this.completeLastWord(*Param.entries.toTypedArray())
            2 -> return if (param == Param.LIST || param == Param.NEW) NO_COMPLETE else this.completeLastWord(
                DiskRegion.getRegionNames()
            )
        }
        return NO_COMPLETE
    }


    /**
     * 该命令的参数
     */
    private enum class Param(label: String, alias: String, usage: String, description: String) {
        /**
         * 创建新的领地。
         */
        NEW("new", "n", "<name>", "Create a new region."),

        /**
         * 获取领地创建工具。
         */
        TOOL("tool", "t", "", "Get the region creation tool."),

        /**
         * 移除领地。
         */
        REMOVE("remove", "rm", "<name>", "Delete a region."),

        /**
         * 在领地周围显示粒子。
         */
        VIEW("view", "v", "[name]", "Visualize region border if center is < 100 blocks from you."),

        /**
         * 传送到领地。
         */
        TELEPORT("teleport", "tp", "<name>", "Teleport to a region\'s center."),

        /**
         * 显示领地菜单。
         */
        MENU("menu", "m", "[name]", "Show region menu."),

        /**
         * 列出已安装的领地。
         */
        LIST("list", "l", "", "Browse available regions."),

        /**
         * 设置已创建领地的主位置。
         */
        PRIMARY("primary", "p", "", "Set your feet to created region\'s primary location."),

        /**
         * 设置已创建领地的副位置。
         */
        SECONDARY("secondary", "s", "", "Set your feet to to created region\'s secondary location.");

        /**
         * 该命令参数的标签。
         */
        private val label: String

        /**
         * 该命令参数的子标签。
         */
        private val alias: String

        /**
         * 参数的用法。
         */
        private val usage: String

        /**
         * 参数的描述。
         */
        private val description: String

        /**
         * @see java.lang.Enum.toString
         */
        override fun toString(): String {
            return this.label
        }

        init {
            this.label = label
            this.alias = alias
            this.usage = usage
            this.description = description
        }

        companion object {
            /**
             * 从字符串解析参数，失败返回 null。
             *
             * @param argument
             * @return
             */
            
            fun find(argument: String): Param? {
                var argument: String = argument
                argument = argument.lowercase()
                for (param in entries) {
                    if (param.label.lowercase().equals(argument)) return param
                    if (param.alias != null && param.alias.lowercase().equals(argument)) return param
                }
                return null
            }

            /**
             * 生成全部参数的用法
             *
             * @return
             */
            @JvmStatic
            fun generateUsages(): Array<String> {
                val messages: MutableList<String> = ArrayList()
                for (param in entries) {
                    // Format usage. Replace [] with &2 and <> with &6
                    var usage: String = param.usage
                    if (!usage.isEmpty()) {
                        usage = usage.replace("[", "&2[")
                        usage = usage.replace("]", "]")
                        usage = usage.replace("<", "&6<")
                        usage = usage.replace(">", ">")
                        usage = usage.toString() + " "
                    }
                    messages.add("&c /{label} {sublabel} " + param.label + " " + usage + "&c- " + param.description)
                }
                return Common.toArray(messages)
            }
        }
    }
}
