package top.brmc.devlib.model

import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.util.ArrayList
import java.util.HashMap
import java.util.HashSet
import java.util.NoSuchElementException
import java.util.Optional
import java.util.UUID
import java.util.function.Function
import java.util.regex.Matcher
import java.util.stream.Collectors
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.command.CommandSender
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import org.bukkit.permissions.Permissible
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.RegisteredServiceProvider
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictSet
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.region.Region
import top.brmc.devlib.remain.Remain
import org.mvplugins.multiverse.core.MultiverseCoreApi
import org.mvplugins.multiverse.core.world.MultiverseWorld
import org.mvplugins.multiverse.external.vavr.control.Option
import com.Zrips.CMI.CMI
import com.Zrips.CMI.Containers.CMIUser
import com.Zrips.CMI.Modules.TabList.TabListManager
import com.bekvon.bukkit.residence.Residence
import com.bekvon.bukkit.residence.protection.ClaimedResidence
import com.comphenix.protocol.ProtocolLibrary
import com.comphenix.protocol.ProtocolManager
import com.comphenix.protocol.events.PacketContainer
import com.comphenix.protocol.events.PacketListener
import com.earth2me.essentials.CommandSource
import com.earth2me.essentials.Essentials
import com.earth2me.essentials.IUser
import com.earth2me.essentials.User
import com.earth2me.essentials.UserMap
import com.gmail.nossr50.datatypes.chat.ChatChannel
import com.gmail.nossr50.datatypes.party.Party
import com.gmail.nossr50.datatypes.player.McMMOPlayer
import com.gmail.nossr50.util.player.UserManager
import com.massivecraft.factions.Rel
import com.massivecraft.factions.entity.BoardColl
import com.massivecraft.factions.entity.Faction
import com.massivecraft.factions.entity.MPlayer
import com.massivecraft.massivecore.ps.PS
import com.palmergames.bukkit.towny.TownyUniverse
import com.palmergames.bukkit.towny.`object`.Nation
import com.palmergames.bukkit.towny.`object`.Resident
import com.palmergames.bukkit.towny.`object`.Town
import com.palmergames.bukkit.towny.`object`.TownBlock
import com.palmergames.bukkit.towny.`object`.WorldCoord
import com.sk89q.worldguard.protection.regions.ProtectedRegion
import dev.kitteh.factions.FLocation
import dev.kitteh.factions.permissible.Relation
import fr.xephi.authme.api.v3.AuthMeApi
import github.scarsz.discordsrv.DiscordSRV
import github.scarsz.discordsrv.dependencies.jda.api.entities.TextChannel
import github.scarsz.discordsrv.util.DiscordUtil
import io.lumine.mythic.api.MythicProvider
import io.lumine.mythic.api.mobs.MobManager
import me.clip.placeholderapi.PlaceholderAPI
import me.clip.placeholderapi.PlaceholderAPIPlugin
import me.clip.placeholderapi.PlaceholderHook
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import me.clip.placeholderapi.expansion.Relational
import net.citizensnpcs.api.CitizensAPI
import net.citizensnpcs.api.ai.EntityTarget
import net.citizensnpcs.api.npc.NPC
import net.citizensnpcs.api.npc.NPCRegistry
import net.milkbowl.vault.chat.Chat
import net.milkbowl.vault.economy.Economy
import net.milkbowl.vault.permission.Permission
import world.bentobox.bentobox.BentoBox
import world.bentobox.bentobox.database.objects.Island
import world.bentobox.bentobox.managers.IslandsManager
import world.bentobox.bentobox.managers.RanksManager
import com.massivecraft.factions.entity.FactionColl
import com.sk89q.worldguard.protection.managers.RegionManager
import dev.kitteh.factions.Board
import dev.kitteh.factions.FPlayer
import com.comphenix.protocol.events.PacketAdapter

/**
 * 我们用于挂钩各种插件的主类，让你可以
 * 方便地访问它们的方法。
 */
object HookManager {
    // ------------------------------------------------------------------------------------------------------------
    // Store hook classes separately below, avoiding no such method/field errors
    // ------------------------------------------------------------------------------------------------------------
    private var advancedVanishHook: AdvancedVanishHook? = null
    private var authMeHook: AuthMeHook? = null
    private var banManagerHook: BanManagerHook? = null
    private var bentoBoxHook: BentoBoxHook? = null
    private var bossHook: BossHook? = null
    private var citizensHook: CitizensHook? = null
    private var CMIHook: CMIHook? = null
    private var discordSRVHook: DiscordSRVHook? = null
    private var essentialsHook: EssentialsHook? = null
    private var factionsHook: FactionsHook? = null
    private var itemsAdderHook: ItemsAdderHook? = null
    private var landsHook: LandsHook? = null
    private var liteBansHook: LiteBansHook? = null
    private var locketteProHook: LocketteProHook? = null
    private var lwcHook: LWCHook? = null
    private var mcmmoHook: McMMOHook? = null
    private var multiverseHook: MultiverseHook? = null
    private var MVdWPlaceholderHook: MVdWPlaceholderHook? = null
    private var mythicMobsHook: MythicMobsHook? = null
    private var nickyHook: NickyHook? = null
    private var placeholderAPIHook: PlaceholderAPIHook? = null
    private var plotSquaredHook: PlotSquaredHook? = null
    private var premiumVanishHook: PremiumVanishHook? = null
    private var protocolLibHook: ProtocolLibHook? = null
    private var residenceHook: ResidenceHook? = null
    private var townyHook: TownyHook? = null
    private var vaultHook: VaultHook? = null
    private var worldeditHook: WorldEditHook? = null
    private var worldguardHook: WorldGuardHook? = null
    private var nbtAPIDummyHook: Boolean = false
    private var nuVotifierDummyHook: Boolean = false
    private var townyChatDummyHook: Boolean = false

    // ------------------------------------------------------------------------------------------------------------
    // Main loading method
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 检测各种插件，并将它们的方法加载到本库中，以便你之后使用。
     */
    @JvmStatic
    fun loadDependencies() {
        if (Common.doesPluginExist("AdvancedVanish")) advancedVanishHook =
            AdvancedVanishHook()
        if (Common.doesPluginExist("AuthMe")) authMeHook =
            AuthMeHook()
        if (Common.doesPluginExist("BanManager")) banManagerHook =
            BanManagerHook()
        if (Common.doesPluginExist("BentoBox")) bentoBoxHook =
            BentoBoxHook()
        if (Common.doesPluginExist("Boss")) bossHook =
            BossHook()
        if (Common.doesPluginExist("Citizens")) citizensHook =
            CitizensHook()
        if (Common.doesPluginExist("CMI")) CMIHook = CMIHook()
        if (Common.doesPluginExist("DiscordSRV")) try {
            Class.forName("github.scarsz.discordsrv.dependencies.jda.api.entities.TextChannel")
            discordSRVHook = DiscordSRVHook()
        } catch (ex: ClassNotFoundException) {
            Common.error(
                ex,
                "&c" + SimplePlugin.getNamed() + " failed to hook into DiscordSRV because the plugin is outdated (1.18.x is supported)!"
            )
        }
        if (Common.doesPluginExist("Essentials")) essentialsHook =
            EssentialsHook()
        // Various kinds of Faction plugins.
        val factions: Plugin? = Bukkit.getPluginManager().getPlugin("Factions")
        if (Common.doesPluginExist("FactionsX") && factions == null) Common.log("Note: If you want FactionX integration, install FactionsUUIDAPIProxy.")
        else if (factions != null) {
            val ver: String = factions.getDescription().getVersion()
            val main: String = factions.getDescription().getMain()
            if (ver.startsWith("1.6") || main.contains("FactionsUUIDAPIProxy")) factionsHook =
                FactionsUUID()
            else if (ver.startsWith("2.")) {
                var mplayer: Class<*>? = null
                try {
                    mplayer =
                        Class.forName("com.massivecraft.factions.entity.MPlayer") // only support the free version of the plugin
                } catch (ex: ClassNotFoundException) {
                }
                if (mplayer != null) factionsHook =
                    FactionsMassive()
                else Common.warning("Recognized MCore Factions, but it isn\'t hooked! Check if you have the latest version!")
            }
        }
        if (Common.doesPluginExist("ItemsAdder")) itemsAdderHook =
            ItemsAdderHook()
        if (Common.doesPluginExist("Lands")) landsHook =
            LandsHook()
        if (Common.doesPluginExist("LiteBans")) liteBansHook =
            LiteBansHook()
        if (Common.doesPluginExist("Lockette")) locketteProHook =
            LocketteProHook()
        if (Common.doesPluginExist("LWC")) lwcHook = LWCHook()
        if (Common.doesPluginExist("mcMMO")) {
            val ver: String = Bukkit.getPluginManager().getPlugin("mcMMO")!!.getDescription().getVersion()
            if (ver.startsWith("2.")) mcmmoHook = McMMOHook()
            else Common.warning("Could not hook into mcMMO. Version 2.x is required, you have " + ver)
        }
        if (Common.doesPluginExist("Multiverse-Core")) multiverseHook =
            MultiverseHook()
        if (Common.doesPluginExist("MVdWPlaceholderAPI")) MVdWPlaceholderHook =
            MVdWPlaceholderHook()
        if (Common.doesPluginExist("MythicMobs")) mythicMobsHook =
            MythicMobsHook()
        if (Common.doesPluginExist("Nicky")) nickyHook =
            NickyHook()
        if (Common.doesPluginExist("PlaceholderAPI")) placeholderAPIHook =
            PlaceholderAPIHook()
        if (Common.doesPluginExist("PlotSquared")) {
            val ver: String = Bukkit.getPluginManager().getPlugin("PlotSquared")!!.getDescription().getVersion()
            if (ver.startsWith("7.") || ver.startsWith("6.") || ver.startsWith("5.") || ver.startsWith("3.")) plotSquaredHook =
                PlotSquaredHook()
            else Common.warning("Could not hook into PlotSquared. Version 3.x, 5.x or 6.x required, you have " + ver)
        }
        if (Common.doesPluginExist("PremiumVanish")) premiumVanishHook =
            PremiumVanishHook()
        if (Common.doesPluginExist("ProtocolLib")) {
            // Also check if the library is loaded properly.
            try {
                protocolLibHook = ProtocolLibHook()
                if (MinecraftVersion.newerThan(V.v1_6)) Class.forName("com.comphenix.protocol.wrappers.WrappedChatComponent")
            } catch (t: Throwable) {
                protocolLibHook = null
                Common.error(
                    t,
                    "You are running an old and unsupported version of ProtocolLib, please update it. The plugin will continue to function without hooking into it."
                )
            }
        }
        if (Common.doesPluginExist("Residence")) residenceHook =
            ResidenceHook()
        if (Common.doesPluginExist("Towny")) townyHook =
            TownyHook()
        if (Common.doesPluginExist("Vault")) vaultHook =
            VaultHook()
        if (Common.doesPluginExist("WorldEdit") || Common.doesPluginExist("FastAsyncWorldEdit")) worldeditHook =
            WorldEditHook()
        if (Common.doesPluginExist("WorldGuard")) worldguardHook =
            WorldGuardHook(worldeditHook)
        // Dummy hooks.
        if (Common.doesPluginExist("NBTAPI")) nbtAPIDummyHook = true
        if (Common.doesPluginExist("Votifier")) nuVotifierDummyHook = true
        if (Common.doesPluginExist("TownyChat")) townyChatDummyHook = true
    }

    /**
     * 为某个插件移除 ProtocolLib 中的数据包监听器。
     *
     * @param plugin 要使用的插件。
     */
    @Deprecated("仅供内部使用，请勿调用。")
    @JvmStatic
    fun unloadDependencies(plugin: Plugin) {
        if (isProtocolLibLoaded()) protocolLibHook!!.removePacketListeners(
            plugin
        )
        if (isPlaceholderAPILoaded()) placeholderAPIHook!!.unregister()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Methods for determining which plugins were loaded after you call the load method
    // ------------------------------------------------------------------------------------------------------------
    /**
     * AdvancedVanish 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isAdvancedVanishLoaded(): Boolean {
        return advancedVanishHook != null
    }

    /**
     * AuthMe Reloaded 是否已加载？我们只支持最新版本
     *
     * @return
     */
    @JvmStatic
    fun isAuthMeLoaded(): Boolean {
        return authMeHook != null
    }

    /**
     * BanManager 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isBanManagerLoaded(): Boolean {
        return banManagerHook != null
    }

    /**
     * BentoBox 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isBentoBoxLoaded(): Boolean {
        return bentoBoxHook != null
    }

    /**
     * Boss 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isBossLoaded(): Boolean {
        return bossHook != null
    }

    /**
     * CMI 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isCMILoaded(): Boolean {
        return CMIHook != null
    }

    /**
     * Citizens 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isCitizensLoaded(): Boolean {
        return citizensHook != null
    }

    /**
     * DiscordSRV 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isDiscordSRVLoaded(): Boolean {
        return discordSRVHook != null
    }

    /**
     * EssentialsX 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isEssentialsLoaded(): Boolean {
        return essentialsHook != null
    }

    /**
     * 是否加载了任何派系（Faction）插件？
     * 我们支持 FactionsUUID 和免费版 Factions。
     *
     * @return
     */
    @JvmStatic
    fun isFactionsLoaded(): Boolean {
        return factionsHook != null
    }

    /**
     * FastAsyncWorldEdit 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isFAWELoaded(): Boolean {
        // Check for FastAsyncWorldEdit directly.
        val fawe: Plugin? = Bukkit.getPluginManager().getPlugin("FastAsyncWorldEdit")
        if (fawe != null && fawe.isEnabled()) return true
        // Check for legacy FastAsyncWorldEdit installations.
        val worldEdit: Plugin? = Bukkit.getPluginManager().getPlugin("WorldEdit")
        if (worldEdit != null && worldEdit.isEnabled() && "Fast Async WorldEdit plugin".equals(
                worldEdit.getDescription().getDescription()
            )
        ) return true
        return false
    }

    /**
     * ItemsAdder 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isItemsAdderLoaded(): Boolean {
        return itemsAdderHook != null
    }

    /**
     * Lands 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isLandsLoaded(): Boolean {
        return landsHook != null
    }

    /**
     * LiteBans 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isLiteBansLoaded(): Boolean {
        return liteBansHook != null
    }

    /**
     * Lockette Pro 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isLocketteProLoaded(): Boolean {
        return locketteProHook != null
    }

    /**
     * LWC 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isLWCLoaded(): Boolean {
        return lwcHook != null
    }

    /**
     * mcMMO 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isMcMMOLoaded(): Boolean {
        return mcmmoHook != null
    }

    /**
     * Multiverse-Core 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isMultiverseCoreLoaded(): Boolean {
        return multiverseHook != null
    }

    /**
     * MVdWPlaceholderAPI 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isMVdWPlaceholderAPILoaded(): Boolean {
        return MVdWPlaceholderHook != null
    }

    /**
     * MythicMobs 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isMythicMobsLoaded(): Boolean {
        return mythicMobsHook != null
    }

    /**
     * NBTAPI 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isNbtAPILoaded(): Boolean {
        return nbtAPIDummyHook
    }

    /**
     * Nicky 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isNickyLoaded(): Boolean {
        return nickyHook != null
    }

    /**
     * nuVotifier 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isNuVotifierLoaded(): Boolean {
        return nuVotifierDummyHook
    }

    /**
     * PlaceholderAPI 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isPlaceholderAPILoaded(): Boolean {
        return placeholderAPIHook != null
    }

    /**
     * PlotSquared 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isPlotSquaredLoaded(): Boolean {
        return plotSquaredHook != null
    }

    /**
     * PremiumVanish 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isPremiumVanishLoaded(): Boolean {
        return premiumVanishHook != null
    }

    /**
     * ProtocolLib 是否已加载？
     *
     * 这不仅会检查插件是否在 plugins 文件夹中，还会检查
     * 它是否已正确加载并正常工作。（插件过时时应能检测到
     * 其故障。）
     *
     * @return
     */
    @JvmStatic
    fun isProtocolLibLoaded(): Boolean {
        return protocolLibHook != null
    }

    /**
     * Residence 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isResidenceLoaded(): Boolean {
        return residenceHook != null
    }

    /**
     * Towny 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isTownyLoaded(): Boolean {
        return townyHook != null
    }

    /**
     * TownyChat 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isTownyChatLoaded(): Boolean {
        return townyHook != null && townyChatDummyHook
    }

    /**
     * Vault 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isVaultLoaded(): Boolean {
        return vaultHook != null
    }

    /**
     * WorldEdit 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isWorldEditLoaded(): Boolean {
        return worldeditHook != null || isFAWELoaded()
    }

    /**
     * WorldGuard 是否已加载？
     *
     * @return
     */
    @JvmStatic
    fun isWorldGuardLoaded(): Boolean {
        return worldguardHook != null
    }

    // ------------------------------------------------------------------------------------------------------------
    //
    //
    // Delegate methods for use from other plugins
    //
    //
    // ------------------------------------------------------------------------------------------------------------
    // ------------------------------------------------------------------------------------------------------------
    // AuthMe
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若玩家已通过 AuthMe 登录则返回 true；若未安装 AuthMe 也返回 true。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun isLogged(player: Player): Boolean {
        return !isAuthMeLoaded() || authMeHook!!.isLogged(
            player
        )
    }

    // ------------------------------------------------------------------------------------------------------------
    // Boss and MythicMobs.
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 如果安装了 Boss 且给定实体是 Boss，则返回该实体的 Boss 名称，
     * 否则返回 null。
     *
     * @param entity 要检查的实体。
     * @return
     */
    @JvmStatic
    fun getBossName(entity: Entity): String? {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        return if (isBossLoaded()) bossHook!!.getBossName(
            entity
        ) else null
    }

    /**
     * 如果安装了 MythicMobs 且给定实体是 MythicMob，则返回该实体的名称，
     * 否则返回 null。
     *
     * @param entity 要检查的实体。
     * @return
     */
    @JvmStatic
    fun getMythicMobName(entity: Entity): String? {
        if (entity == null) {
            throw NullPointerException("entity is marked non-null but is null")
        }
        return if (isMythicMobsLoaded()) mythicMobsHook!!.getBossName(
            entity
        ) else null
    }

    // ------------------------------------------------------------------------------------------------------------
    // BentoBox
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回指定玩家岛屿的访客；若为 null 则返回空
     * 集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxVisitors(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandVisitors(
            player
        ) else HashSet()
    }

    /**
     * 返回指定玩家岛屿的合作者；若为 null 则返回空集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxCoops(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandCoops(
            player
        ) else HashSet()
    }

    /**
     * 返回指定玩家岛屿的受信任者；若为 null 则返回空
     * 集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxTrustees(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandTrustees(
            player
        ) else HashSet()
    }

    /**
     * 返回指定玩家岛屿的成员；若为 null 则返回空
     * 集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxMembers(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandMembers(
            player
        ) else HashSet()
    }

    /**
     * 返回指定玩家岛屿的副岛主；若为 null 则返回空
     * 集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxSubOwners(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandSubOwners(
            player
        ) else HashSet()
    }

    /**
     * 返回指定玩家岛屿的岛主；若为 null 则返回空集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxOwners(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandOwners(
            player
        ) else HashSet()
    }

    /**
     * 返回指定玩家岛屿的协管员；若为 null 则返回空
     * 集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxMods(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandMods(
            player
        ) else HashSet()
    }

    /**
     * 返回指定玩家岛屿的管理员；若为 null 则返回空集合。
     *
     * @param player 要检查其岛屿的玩家。
     * @return
     */
    @JvmStatic
    fun getBentoBoxAdmins(player: Player): MutableSet<UUID> {
        return if (isBentoBoxLoaded()) bentoBoxHook!!.getIslandAdmins(
            player
        ) else HashSet()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Lands
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回玩家领地中的玩家；若为 null 则返回空
     * 列表。
     *
     * @param player 要检查其领地的玩家。
     * @return
     */
    @JvmStatic
    fun getLandPlayers(player: Player): MutableCollection<Player> {
        return if (isLandsLoaded()) landsHook!!.getLandPlayers(
            player
        ) else ArrayList()
    }

    // ------------------------------------------------------------------------------------------------------------
    // AdvancedVanish, CMI and EssentialsX
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若给定玩家在 EssentialsX 或 CMI 中处于挂机状态则返回 true；若两个插件
     * 都不存在则返回 false。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun isAfk(player: Player): Boolean {
        val essAFK: Boolean =
            isEssentialsLoaded() && essentialsHook!!.isAfk(
                player.getName()
            )
        val cmiAFK: Boolean =
            isCMILoaded() && CMIHook!!.isAfk(player)
        return essAFK || cmiAFK
    }

    /**
     * 若给定玩家在 EssentialsX 中处于隐身状态则返回 true。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @Deprecated(
        """这不会对大多数插件进行元数据检查，
	              也不会进行 NMS 检查。参见 {@link PlayerUtil#isVanished(Player)}。
	  """
    )
    @JvmStatic
    fun isVanishedEssentials(player: Player): Boolean {
        return isEssentialsLoaded() && essentialsHook!!.isVanished(
            player.getName()
        )
    }

    /**
     * 若给定玩家在 CMI 中处于隐身状态则返回 true。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @Deprecated(
        """这不会对大多数插件进行元数据检查，
	              也不会进行 NMS 检查。参见 {@link PlayerUtil#isVanished(Player)}。
	  """
    )
    @JvmStatic
    fun isVanishedCMI(player: Player): Boolean {
        return isCMILoaded() && CMIHook!!.isVanished(
            player
        )
    }

    /**
     * 若给定玩家在 AdvancedVanish 中处于隐身状态则返回 true。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @Deprecated(
        """这不会对大多数插件进行元数据检查，
	              也不会进行 NMS 检查。参见 {@link PlayerUtil#isVanished(Player)}。
	  """
    )
    @JvmStatic
    fun isVanishedAdvancedVanish(player: Player): Boolean {
        return isAdvancedVanishLoaded() && advancedVanishHook!!.isVanished(
            player
        )
    }

    /**
     * 若给定玩家在 PremiumVanish 中处于隐身状态则返回 true。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @Deprecated(
        """这不会对大多数插件进行元数据检查，
	              也不会进行 NMS 检查。参见 {@link PlayerUtil#isVanished(Player)}。
	  """
    )
    @JvmStatic
    fun isVanishedPremiumVanish(player: Player): Boolean {
        return isPremiumVanishLoaded() && premiumVanishHook!!.isVanished(
            player
        )
    }

    /**
     * 返回玩家是否在 AdvancedVanish、CMI、
     * PremiumVanish 和 EssentialsX 插件中处于隐身状态。
     *
     * @param player
     * @return
     */
    @JvmStatic
    fun isVanished(player: Player): Boolean {
        if (isVanishedPremiumVanish(player)) return true
        if (isVanishedAdvancedVanish(player)) return true
        if (isVanishedCMI(player)) return true
        if (isVanishedEssentials(player)) return true
        return false
    }

    /**
     * 在 AdvancedVanish、CMI、PremiumVanish 和 EssentialsX 中
     * 设置玩家的隐身状态。
     *
     * @param player   要设置其隐身状态的玩家。
     * @param vanished 要为玩家设置的隐身状态。
     */
    @Deprecated(
        """这不会移除隐身元数据和 NMS
	  隐身效果。如需如此，请使用 {@link PlayerUtil#setVanished(Player, boolean)}
	  。
	  """
    )
    @JvmStatic
    fun setVanished(player: Player, vanished: Boolean) {
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        if (isEssentialsLoaded()) essentialsHook!!.setVanished(
            player.getName(),
            vanished
        )
        if (isCMILoaded()) CMIHook!!.setVanished(
            player,
            vanished
        )
        if (isAdvancedVanishLoaded()) advancedVanishHook!!.setVanished(
            player,
            vanished
        )
        if (isPremiumVanishLoaded()) premiumVanishHook!!.setVanished(
            player,
            vanished
        )
    }

    /**
     * 若玩家在 BanManager、CMI、EssentialsX 或 LiteBans 中被禁言则返回 true；
     * 若这些插件都不存在则返回 false。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun isMuted(player: Player): Boolean {
        if (isEssentialsLoaded() && essentialsHook!!.isMuted(
                player.getName()
            )
        ) return true
        if (isCMILoaded() && CMIHook!!.isMuted(player)) return true
        if (isBanManagerLoaded() && banManagerHook!!.isMuted(
                player
            )
        ) return true
        if (isLiteBansLoaded() && liteBansHook!!.isMuted(
                player
            )
        ) return true
        return false
    }

    /**
     * 如果安装了 LiteBans，则禁言给定玩家。这要求你
     * 拥有 /lmute 命令！
     *
     * @param targetPlayerName  要禁言的玩家。
     * @param durationTokenized 禁言时长。
     * @param reason            禁言原因。
     */
    @JvmStatic
    fun setLiteBansMute(targetPlayerName: String, durationTokenized: String, reason: String) {
        if (isLiteBansLoaded()) Common.dispatchCommand(
            Bukkit.getConsoleSender(),
            "lmute " + targetPlayerName + " " + durationTokenized + (if (reason == null || reason.isEmpty()) "" else " " + reason)
        )
    }

    /**
     * 如果安装了 LiteBans，则解除给定玩家的禁言。这要求你
     * 拥有 /lunmute 命令！
     *
     * @param targetPlayerName 要解除禁言的玩家。
     */
    @JvmStatic
    fun setLiteBansUnmute(targetPlayerName: String) {
        if (isLiteBansLoaded()) Common.dispatchCommand(
            Bukkit.getConsoleSender(),
            "lunmute " + targetPlayerName
        )
    }

    /**
     * 若给定玩家在 EssentialsX 或 CMI 中开启了上帝模式则返回 true；
     * 若两个插件都不存在则返回 false。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun hasGodMode(player: Player): Boolean {
        val essGodMode: Boolean =
            isEssentialsLoaded() && essentialsHook!!.hasGodMode(
                player
            )
        val cmiGodMode: Boolean =
            isCMILoaded() && CMIHook!!.hasGodMode(
                player
            )
        return essGodMode || cmiGodMode
    }

    /**
     * 在 CMI 和 EssentialsX 中设置玩家的上帝模式状态。
     *
     * @param player  要设置其上帝模式状态的玩家。
     * @param godMode 要为玩家设置的上帝模式状态。
     */
    @JvmStatic
    fun setGodMode(player: Player, godMode: Boolean) {
        if (isEssentialsLoaded()) essentialsHook!!.setGodMode(
            player,
            godMode
        )
        if (isCMILoaded()) CMIHook!!.setGodMode(
            player,
            godMode
        )
    }

    /**
     * 在 CMI 和 EssentialsX 中设置玩家最后的 /back 位置。
     *
     * @param player   要设置其 /back 位置的玩家。
     * @param location 要设为玩家 /back 位置的位置。
     */
    @JvmStatic
    fun setBackLocation(player: Player, location: Location) {
        if (isEssentialsLoaded()) essentialsHook!!.setBackLocation(
            player.getName(),
            location
        )
        if (isCMILoaded()) CMIHook!!.setLastTeleportLocation(
            player,
            location
        )
    }

    /**
     * 在 CMI 和 EssentialsX 中设置玩家对给定目标的屏蔽状态
     *
     * @param player 要设置其屏蔽状态的玩家。
     * @param who    希望该玩家屏蔽的目标玩家。
     * @param ignore 要为玩家设置的屏蔽状态。
     */
    @JvmStatic
    fun setIgnore(player: UUID, who: UUID, ignore: Boolean) {
        if (isEssentialsLoaded()) essentialsHook!!.setIgnore(
            player,
            who,
            ignore
        )
        if (isCMILoaded()) CMIHook!!.setIgnore(
            player,
            who,
            ignore
        )
    }

    /**
     * 若玩家在 CMI 或 EssentialsX 中屏蔽了另一名玩家则返回 true；
     * 若两个插件都不存在则返回 false。
     *
     * @param player 要检查的玩家。
     * @param who    要检查的目标玩家。
     * @return
     */
    @JvmStatic
    fun isIgnoring(player: UUID, who: UUID): Boolean {
        Valid.checkBoolean(player != null, "Player to check ignore from cannot be null/empty")
        Valid.checkBoolean(who != null, "Player to check ignore to cannot be null/empty")
        return if (isEssentialsLoaded()) essentialsHook!!.isIgnoring(
            player,
            who
        ) else if (isCMILoaded()) CMIHook!!.isIgnoring(
            player,
            who
        ) else false
    }

    /**
     * 从 CMI、EssentialsX 或 Nicky 返回给定接收者带颜色的昵称；
     * 若是控制台，则返回其名称。
     *
     * @param sender 要获取其昵称的玩家。
     * @return
     */
    @JvmStatic
    fun getNickColored(sender: CommandSender): String {
        return getNick(sender, false)
    }

    /**
     * 从 CMI、EssentialsX 或 Nicky 返回给定接收者去除颜色后的昵称；
     * 若是控制台，则返回其名称。
     *
     * @param sender 要获取其昵称的玩家。
     * @return
     */
    @JvmStatic
    fun getNickColorless(sender: CommandSender): String {
        return getNick(sender, true)
    }

    /**
     * 从 CMI、EssentialsX 或 Nicky 返回给定接收者的昵称；
     * 若是控制台，则返回其名称。
     *
     * @param sender      要获取其昵称的玩家。
     * @param stripColors 是否去除昵称中的颜色？
     *
     * @return
     */
    private fun getNick(sender: CommandSender, stripColors: Boolean): String {
        val player: Player? = if (sender is Player) sender as Player else null
        if (player != null && isNPC(player)) {
            Common.log(
                "&eWarn: Called getNick for NPC " + player.getName() + "! Notify the developers to add an ignore check at " + Debugger.traceRoute(
                    true
                )
            )
            return player.getName()
        }
        if (player == null) return sender.getName()
        val nickyNick: String? =
            if (isNickyLoaded()) nickyHook!!.getNick(
                player
            ) else null
        val essNick: String? =
            if (isEssentialsLoaded()) essentialsHook!!.getNick(
                player.getName()
            ) else null
        val cmiNick: String? =
            if (isCMILoaded()) CMIHook!!.getNick(
                player
            ) else null
        val nick: String =
            if (nickyNick != null) nickyNick else if (cmiNick != null) cmiNick else if (essNick != null) essNick else sender.getName()
        return if (stripColors) Common.stripColors(
            Common.revertColorizing(nick).replace(ChatColor.COLOR_CHAR + "x", "")
        ) else nick
    }

    /**
     * 尝试根据给定玩家名查找昵称；若为 null 则默认使用
     * 给定的名称。我们只支持 CMI 和 EssentialsX。
     *
     * @param playerName 要使用的玩家名。
     * @return
     */
    @JvmStatic
    fun getNickFromName(playerName: String): String {
        val essNick: String? =
            if (isEssentialsLoaded()) essentialsHook!!.getNick(
                playerName
            ) else null
        val cmiNick: String? =
            if (isCMILoaded()) CMIHook!!.getNick(
                playerName
            ) else null
        return if (cmiNick != null) cmiNick else if (essNick != null) essNick else playerName
    }

    /**
     * 在 CMI 和 EssentialsX 中设置给定玩家的昵称。
     *
     * @param playerId 要设置其昵称的玩家。
     * @param nick     要设置的昵称。
     */
    @JvmStatic
    fun setNick(playerId: UUID, nick: String) {
        if (playerId == null) {
            throw NullPointerException("playerId is marked non-null but is null")
        }
        if (isEssentialsLoaded()) essentialsHook!!.setNick(
            playerId,
            nick
        )
        if (isCMILoaded()) CMIHook!!.setNick(
            playerId,
            nick
        )
    }

    /**
     * 尝试根据昵称反查玩家名。
     * 仅支持 CMI 和 EssentialsX。
     *
     * @param nick 要使用的昵称。
     * @return
     */
    @JvmStatic
    fun getNameFromNick(nick: String): String {
        if (nick == null) {
            throw NullPointerException("nick is marked non-null but is null")
        }
        val essNick: String =
            if (isEssentialsLoaded()) essentialsHook!!.getNameFromNick(
                nick
            ) else nick
        val cmiNick: String =
            if (isCMILoaded()) CMIHook!!.getNameFromNick(
                nick
            ) else nick
        return if (!essNick.equals(nick) && !"".equals(essNick)) essNick else if (!cmiNick.equals(nick) && !"".equals(
                cmiNick
            )
        ) cmiNick else nick
    }

    // ------------------------------------------------------------------------------------------------------------
    // EssentialsX
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定玩家的回复对象；若不存在则返回
     * null。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun getReplyTo(player: Player): Player? {
        return if (isEssentialsLoaded()) essentialsHook!!.getReplyTo(
            player.getName()
        ) else null
    }

    // ------------------------------------------------------------------------------------------------------------
    // ItemsAdder
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 使用 ItemsAdder 替换消息中的字体图像。
     *
     * @param message 消息。
     * @return
     */
    @JvmStatic
    fun replaceFontImages(message: String): String {
        return replaceFontImages(null, message)
    }

    /**
     * 根据玩家权限，使用 ItemsAdder 替换消息中的字体图像
     *
     * @param player  要使用的玩家。
     * @param message 消息。
     * @return
     */
    @JvmStatic
    fun replaceFontImages(player: Player?, message: String): String {
        return if (isItemsAdderLoaded()) itemsAdderHook!!.replaceFontImagesLegacy(
            player,
            message
        ) else message
    }

    // ------------------------------------------------------------------------------------------------------------
    // Multiverse-Core
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回 Multiverse-Core 中该世界名称的别名。
     *
     * @param world 要使用的世界。
     * @return
     */
    @JvmStatic
    fun getWorldAlias(world: World): String {
        return if (isMultiverseCoreLoaded()) multiverseHook!!.getWorldAlias(
            world.getName()
        ) else world.getName()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Towny
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回玩家在 Towny 中的国家；若未加载则返回 null。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun getNation(player: Player): String? {
        return if (isTownyLoaded()) townyHook!!.getNationName(
            player
        ) else null
    }

    /**
     * 返回玩家在 Towny 中的城镇名称；若没有则返回 null。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun getTownName(player: Player): String? {
        return if (isTownyLoaded()) townyHook!!.getTownName(
            player
        ) else null
    }

    /**
     * 返回玩家所在城镇的在线居民，或空列表。
     *
     * @param player 要检查其城镇的玩家。
     * @return
     */
    @JvmStatic
    fun getTownResidentsOnline(player: Player): MutableCollection<out Player> {
        return if (isTownyLoaded()) townyHook!!.getTownResidentsOnline(
            player
        ) else ArrayList()
    }

    /**
     * 返回玩家所在国家的在线国民，或空
     * 列表。
     *
     * @param player 要检查其国家的玩家。
     * @return
     */
    @JvmStatic
    fun getNationPlayersOnline(player: Player): MutableCollection<out Player> {
        return if (isTownyLoaded()) townyHook!!.getNationPlayersOnline(
            player
        ) else ArrayList()
    }

    /**
     * 返回玩家盟国中的在线国民，或空列表。
     *
     * @param player 要检查其盟国的玩家。
     * @return
     */
    @JvmStatic
    fun getAllyPlayersOnline(player: Player): MutableCollection<out Player> {
        return if (isTownyLoaded()) townyHook!!.getAllyPlayersOnline(
            player
        ) else ArrayList()
    }

    /**
     * 返回给定位置处城镇的所有者名称；若没有则返回 null。
     *
     * @param location 要检查的位置。
     * @return
     */
    @JvmStatic
    fun getTownOwner(location: Location): String? {
        return if (isTownyLoaded()) townyHook!!.getTownOwner(
            location
        ) else null
    }

    /**
     * 返回给定位置处的城镇名称；若没有则返回 null。
     *
     * @param location 要检查的位置。
     * @return
     */
    @JvmStatic
    fun getTown(location: Location): String? {
        return if (isTownyLoaded()) townyHook!!.getTownName(
            location
        ) else null
    }

    /**
     * 返回所有已加载城镇的列表；若没有则返回空列表。
     *
     * @return
     */
    @JvmStatic
    fun getTowns(): MutableList<String> {
        return if (isTownyLoaded()) townyHook!!.getTowns() else ArrayList()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Vault
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回玩家的前缀；若没有则返回空字符串。
     *
     * @param player 要获取其前缀的玩家。
     * @return
     */
    @JvmStatic
    fun getPlayerPrefix(player: Player): String {
        return if (isVaultLoaded()) vaultHook!!.getPlayerPrefix(
            player
        ) else ""
    }

    /**
     * 返回玩家的后缀；若没有则返回空字符串。
     *
     * @param player 要获取其后缀的玩家。
     * @return
     */
    @JvmStatic
    fun getPlayerSuffix(player: Player): String {
        return if (isVaultLoaded()) vaultHook!!.getPlayerSuffix(
            player
        ) else ""
    }

    /**
     * 返回玩家的权限组；若没有则返回空
     * 字符串。
     *
     * @param player 要获取其权限组的玩家。
     * @return
     */
    @JvmStatic
    fun getPlayerPermissionGroup(player: Player): String {
        return if (isVaultLoaded()) vaultHook!!.getPlayerGroup(
            player
        ) else ""
    }

    /**
     * 从 Vault 返回玩家的余额（挂钩到你的经济插件）。
     *
     * @param player 要获取其余额的玩家。
     * @return
     */
    @JvmStatic
    fun getBalance(player: Player): Double {
        return if (isVaultLoaded()) vaultHook!!.getBalance(
            player
        ) else 0.0
    }

    /**
     * 返回货币的单数名称；若 Vault 未加载则为空。
     *
     * @return
     */
    @JvmStatic
    fun getCurrencySingular(): String {
        return if (isVaultLoaded()) vaultHook!!.getCurrencyNameSG() else ""
    }

    /**
     * 返回货币的复数名称；若 Vault 未加载则为空。
     *
     * @return
     */
    @JvmStatic
    fun getCurrencyPlural(): String {
        return if (isVaultLoaded()) vaultHook!!.getCurrencyNamePL() else ""
    }

    /**
     * 如果安装了 Vault，则从玩家处扣除给定数量的金钱。
     *
     * @param player 要扣钱的玩家。
     * @param amount 要扣除的金额。
     */
    @JvmStatic
    fun withdraw(player: Player, amount: Double) {
        if (isVaultLoaded()) vaultHook!!.withdraw(
            player,
            amount
        )
    }

    /**
     * 如果安装了 Vault，则给予玩家给定数量的金钱。
     *
     * @param player 要给钱的玩家。
     * @param amount 要给予的金额。
     */
    @JvmStatic
    fun deposit(player: Player, amount: Double) {
        if (isVaultLoaded()) vaultHook!!.deposit(
            player,
            amount
        )
    }

    /**
     * 检查给定玩家是否拥有给定权限。对于玩家可能是
     * 来自 ProtocolLib 的临时玩家的情况，这也可以安全使用，
     * 此时我们会使用 Vault 检查该
     * 玩家的权限。
     *
     * @param player 要检查的玩家。
     * @param perm   要检查的权限。
     * @return
     */
    @JvmStatic
    fun hasProtocolLibPermission(player: Player, perm: String): Boolean {
        if (isProtocolLibLoaded() && protocolLibHook!!.isTemporaryPlayer(
                player
            )
        ) return hasVaultPermission(player, perm)
        return PlayerUtil.hasPerm(player, perm)
    }

    /**
     * 使用 Vault 检查给定玩家名是否拥有某个权限；
     * 若 Vault 不存在则抛出错误。
     *
     * @param offlinePlayer 要检查的玩家。
     * @param perm          要检查的权限。
     *
     * @return
     */
    @JvmStatic
    fun hasVaultPermission(offlinePlayer: OfflinePlayer, perm: String): Boolean {
        Valid.checkBoolean(
            isVaultLoaded(),
            "hasVaultPermission called - Please install Vault to enable this functionality!"
        )
        return vaultHook!!.hasPerm(offlinePlayer, perm)!!
    }

    /**
     * 检查给定命令发送者是否拥有给定权限。
     *
     * 建议你事先完成以下检查，
     * 为了获得最高性能，此方法不包含这些检查：
     *
     * **发送者和权限不能为 NULL**
     * **必须安装 VAULT**
     *
     * 若 Vault 无法连接到兼容的权限插件，返回 NULL。
     * 根据 Vault 检查的结果返回 TRUE 或 FALSE。
     * 发生异常时返回 FALSE，并通过将错误打印到控制台静默失败。
     *
     * @param player
     * @param permission
     * @return
     */
    @JvmStatic
    fun hasVaultPermissionFast(player: Player, permission: String): Boolean? {
        return vaultHook!!.hasPerm(player, permission)
    }

    /**
     * 使用 Vault 返回玩家的主权限组；若没有则返回空
     * 字符串。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun getPlayerPrimaryGroup(player: Player): String {
        return if (isVaultLoaded()) vaultHook!!.getPrimaryGroup(
            player
        ) else ""
    }

    /**
     * 若 Vault 找到了可挂钩的合适聊天插件
     * 则返回 true。
     *
     * @return
     */
    @JvmStatic
    fun isChatIntegrated(): Boolean {
        return if (isVaultLoaded()) vaultHook!!.isChatIntegrated() else false
    }

    /**
     * 若 Vault 找到了可挂钩的合适经济插件
     * 则返回 true。
     *
     * @return
     */
    @JvmStatic
    fun isEconomyIntegrated(): Boolean {
        return if (isVaultLoaded()) vaultHook!!.isEconomyIntegrated() else false
    }

    /**
     * 更新 Vault 服务提供者。
     */
    @Deprecated("仅供内部使用。")
    @JvmStatic
    fun updateVaultIntegration() {
        if (isVaultLoaded()) vaultHook!!.setIntegration()
    }

    // ------------------------------------------------------------------------------------------------------------
    // PlaceholderAPI and MVdWPlaceholderAPI
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 使用 PlaceholderAPI 和 MVdWPlaceholderAPI 替换消息中的
     * 占位符。
     *
     * @param player  用于解析占位符的玩家。
     * @param message 要在其中解析占位符的消息。
     * @return
     */
    @JvmStatic
    fun replacePlaceholders(player: OfflinePlayer, message: String): String {
        var message: String = message
        if (message == null || "".equals(message.trim())) return message
        message =
            if (isPlaceholderAPILoaded()) placeholderAPIHook!!.replacePlaceholders(
                player,
                message
            ) else message
        message =
            if (isMVdWPlaceholderAPILoaded()) MVdWPlaceholderHook!!.replacePlaceholders(
                player,
                message
            ) else message
        return message
    }

    /**
     * 使用 PlaceholderAPI 替换消息中的关系型占位符。
     *
     * @param one     要比较的第一个玩家。
     * @param two     要比较的第二个玩家。
     * @param message 要在其中解析占位符的消息。
     * @return
     */
    @JvmStatic
    fun replaceRelationPlaceholders(one: Player, two: Player, message: String): String {
        if (message == null || "".equals(message.trim())) return message
        return if (isPlaceholderAPILoaded()) placeholderAPIHook!!.replaceRelationPlaceholders(
            one,
            two,
            message
        ) else message
    }

    /**
     * 如果已加载 PlaceholderAPI，此方法会在其中以给定的变量和值
     * 注册一个新占位符。
     *
     * 变量前会自动加上你的插件名称（小写）+ _，
     * 例如 chatcontrol_ 或 boss_ + 你的变量。
     *
     * 示例：如果变量是 ChatControl 中的玩家生命值："chatcontrol_health"。
     *
     * 该值会针对给定玩家进行计算。
     *
     * * 注意：我们现在有了新的系统，你可以改为通过
     * [Variables.addExpansion] 注册变量。
     * 它为你提供了更好的灵活性，并且像
     * PlaceholderAPI 一样，你可以动态替换
     * 不同的变量。
     *
     * @param variable 要添加的变量。
     * @param value    变量的值。
     */
    @JvmStatic
    fun addPlaceholder(variable: String, value: Function<Player, String>) {
        Variables.addExpansion(object : SimpleExpansion() {
            protected override fun onReplace(sender: CommandSender, identifier: String): String? {
                if (sender == null) {
                    throw NullPointerException("sender is marked non-null but is null")
                }
                return if (variable.equals(identifier, ignoreCase = true) && sender is Player) value.apply(sender as Player) else null
            }
        })
    }

    // ------------------------------------------------------------------------------------------------------------
    // Factions
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 获取所有已加载的派系；若没有则返回 null。
     *
     * @return
     */
    @JvmStatic
    fun getFactions(): MutableCollection<String>? {
        return if (isFactionsLoaded()) factionsHook!!.getFactions() else null
    }

    /**
     * 返回玩家所属的派系；若没有则返回 null。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun getFaction(player: Player): String? {
        return if (isFactionsLoaded()) factionsHook!!.getFaction(
            player
        ) else null
    }

    /**
     * 返回玩家所属派系中的玩家；若没有则为空。
     *
     * @param player 要检查其派系的玩家。
     * @return
     */
    @JvmStatic
    fun getOnlineFactionPlayers(player: Player): MutableCollection<out Player> {
        return if (isFactionsLoaded()) factionsHook!!.getSameFactionPlayers(
            player
        ) else ArrayList()
    }

    /**
     * 返回给定位置处的派系名称；若没有则返回 null。
     *
     * @param location 要检查的位置。
     * @return
     */
    @JvmStatic
    fun getFaction(location: Location): String? {
        return if (isFactionsLoaded()) factionsHook!!.getFaction(
            location
        ) else null
    }

    /**
     * 返回给定位置处派系所有者的名称；若没有
     * 则返回 null。
     *
     * @param location 要检查的位置。
     * @return
     */
    @JvmStatic
    fun getFactionOwner(location: Location): String? {
        return if (isFactionsLoaded()) factionsHook!!.getFactionOwner(
            location
        ) else null
    }

    // ------------------------------------------------------------------------------------------------------------
    // ProtocolLib
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 向 ProtocolLib 添加 [PacketAdapter] 数据包监听器。
     *
     * 如果缺少该插件，会抛出错误。
     *
     * @param adapter 要添加的适配器。
     */
    @JvmStatic
    fun addPacketListener(adapter: Any) {
        Valid.checkBoolean(
            isProtocolLibLoaded(),
            "Cannot add packet listeners if ProtocolLib isn\'t installed"
        )
        protocolLibHook!!.addPacketListener(adapter)
    }

    /**
     * 从 ProtocolLib 移除 [PacketAdapter] 数据包监听器。
     *
     * 如果缺少该插件，或监听器尚未注册，会抛出错误
     *
     * @param adapter 要移除的适配器。
     */
    @JvmStatic
    fun removePacketListener(adapter: Any) {
        Valid.checkBoolean(
            isProtocolLibLoaded(),
            "Cannot remove packet listeners if ProtocolLib isn\'t installed"
        )
        protocolLibHook!!.removePacketListener(adapter)
    }

    /**
     * 向给定玩家发送 [PacketContainer]。
     *
     * @param player          要向其发送数据包容器的玩家。
     * @param packetContainer 要发送的数据包容器。
     */
    @JvmStatic
    fun sendPacket(player: Player, packetContainer: Any) {
        Valid.checkBoolean(
            isProtocolLibLoaded(),
            "Sending packets requires ProtocolLib to be installed and loaded"
        )
        protocolLibHook!!.sendPacket(player, packetContainer)
    }

    // ------------------------------------------------------------------------------------------------------------
    // LWC
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回 LWC 中给定方块的所有者；若没有则返回 null。
     *
     * @param block 要检查的方块。
     * @return
     */
    @JvmStatic
    fun getLWCOwner(block: Block): String? {
        return if (isLWCLoaded()) lwcHook!!.getOwner(
            block
        ) else null
    }

    // ------------------------------------------------------------------------------------------------------------
    // Lockette Pro
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定玩家在 Lockette Pro 中是否拥有给定方块。
     *
     * @param block  要检查的方块。
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun isLocketteOwner(block: Block, player: Player): Boolean {
        return if (isLocketteProLoaded()) locketteProHook!!.isOwner(
            block,
            player
        ) else false
    }

    // ------------------------------------------------------------------------------------------------------------
    // Residence
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回 Residence 领地列表；若没有则返回空列表。
     *
     * @return
     */
    @JvmStatic
    fun getResidences(): MutableCollection<String> {
        return if (isResidenceLoaded()) residenceHook!!.getResidences() else ArrayList()
    }

    /**
     * 获取给定位置处的 Residence 领地名称；若没有则返回 null。
     *
     * @param location 要检查的位置。
     * @return
     */
    @JvmStatic
    fun getResidence(location: Location): String? {
        return if (isResidenceLoaded()) residenceHook!!.getResidence(
            location
        ) else null
    }

    /**
     * 获取给定位置处的 Residence 领地所有者；若没有则返回 null。
     *
     * @param location 要检查的位置。
     * @return
     */
    @JvmStatic
    fun getResidenceOwner(location: Location): String? {
        return if (isResidenceLoaded()) residenceHook!!.getResidenceOwner(
            location
        ) else null
    }

    // ------------------------------------------------------------------------------------------------------------
    // WorldGuard
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定位置处的区域列表；若没有
     * 则返回空列表。
     *
     * @param loc 要检查的位置。
     * @return
     */
    @JvmStatic
    fun getRegions(loc: Location): MutableList<String> {
        return if (isWorldGuardLoaded()) worldguardHook!!.getRegionsAt(
            loc
        ) else ArrayList()
    }

    /**
     * 返回已加载区域的列表；若没有则返回空列表。
     *
     * @return
     */
    @JvmStatic
    fun getRegions(): MutableList<String> {
        return if (isWorldGuardLoaded()) worldguardHook!!.getAllRegions() else ArrayList()
    }

    /**
     * 按名称获取我们对 WorldGuard 区域的表示；若没有
     * 则返回 null。
     *
     * @param name 要使用的名称。
     * @return
     */
    @JvmStatic
    fun getRegion(name: String): Region? {
        return if (isWorldGuardLoaded()) worldguardHook!!.getRegion(
            name
        ) else null
    }

    // ------------------------------------------------------------------------------------------------------------
    // PlotSquared
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 获取地皮内的玩家列表；若插件未加载则为空。
     *
     * @param players 用于检查其所在位置玩家的玩家。
     * @return
     */
    @JvmStatic
    fun getPlotPlayers(players: Player): MutableCollection<out Player> {
        return if (isPlotSquaredLoaded()) plotSquaredHook!!.getPlotPlayers(
            players
        ) else ArrayList()
    }

    // ------------------------------------------------------------------------------------------------------------
    // mcMMO
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回当前激活的 mcMMO 队伍聊天。
     *
     * @param player 要检查的玩家。
     * @return
     */
    @JvmStatic
    fun getActivePartyChat(player: Player): String? {
        return if (isMcMMOLoaded()) mcmmoHook!!.getActivePartyChat(
            player
        ) else null
    }

    /**
     * 返回玩家所在队伍的在线成员；若没有
     * 则返回空列表。
     *
     * @param player 要检查其队伍的玩家。
     * @return
     */
    @JvmStatic
    fun getMcMMOPartyRecipients(player: Player): MutableList<Player> {
        return if (isMcMMOLoaded()) mcmmoHook!!.getPartyRecipients(
            player
        ) else ArrayList()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Citizens
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若该实体是 Citizens NPC 则返回 true。
     *
     * @param entity 要检查的实体。
     * @return
     */
    @JvmStatic
    fun isNPC(entity: Entity): Boolean {
        return if (isCitizensLoaded()) citizensHook!!.isNPC(
            entity
        ) else false
    }

    /**
     * 返回该实体的目标。
     *
     * @param entity 要检查的实体。
     * @return
     */
    @JvmStatic
    fun getNPCTarget(entity: Entity): Entity? {
        return if (isCitizensLoaded()) citizensHook!!.getNPCTarget(
            entity
        ) else null
    }

    // ------------------------------------------------------------------------------------------------------------
    // DiscordSRV
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回所有已关联的 Discord 频道。你可以在 DiscordSRV 的 config.yml
     * 中关联它们。
     *
     * @return 已关联的频道；若 DiscordSRV 未加载则为空集合。
     */
    @JvmStatic
    fun getDiscordChannels(): MutableSet<String> {
        return if (isDiscordSRVLoaded()) discordSRVHook!!.getChannels() else HashSet()
    }

    /**
     * 使用 DiscordSRV，以给定发送者的身份向 Discord 上的某个频道
     * 发送消息。
     *
     * 如果发送者是玩家，可使用增强功能。
     *
     * @param sender  发送消息的发送者。
     * @param channel 发送消息的频道。
     * @param message 要发送的消息。
     */
    @JvmStatic
    fun sendDiscordMessage(sender: CommandSender, channel: String, message: String) {
        if (message == null) {
            throw NullPointerException("message is marked non-null but is null")
        }
        if (isDiscordSRVLoaded() && !Common.stripColors(message)
                .isEmpty()
        ) discordSRVHook!!.sendMessage(sender, channel, message)
    }

    /**
     * 如果安装了 DiscordSRV，向 Discord 频道发送消息。
     *
     * @param channel 发送消息的频道。
     * @param message 要发送的消息。
     */
    @JvmStatic
    fun sendDiscordMessage(channel: String, message: String) {
        if (message == null) {
            throw NullPointerException("message is marked non-null but is null")
        }
        if (isDiscordSRVLoaded() && !Common.stripColors(message)
                .isEmpty()
        ) discordSRVHook!!.sendMessage(channel, message)
    }
}

// ------------------------------------------------------------------------------------------------------------
//
// Below are the individual classes responsible for hooking into third party plugins
// and getting data from them. Due to often changes we do not keep these documented.
//
// ------------------------------------------------------------------------------------------------------------
internal class AdvancedVanishHook {
    fun isVanished(player: Player): Boolean {
        val clazz: Class<*> = ReflectionUtil.lookupClass<Any>("me.quantiom.advancedvanish.util.AdvancedVanishAPI")
        val instance: Any = ReflectionUtil.getStaticFieldContent(clazz, "INSTANCE")
        val isPlayerVanished: Method = ReflectionUtil.getMethod(clazz, "isPlayerVanished", Player::class.java)
            ?: throw FoException("Failed to look up AdvancedVanishAPI#isPlayerVanished")
        return ReflectionUtil.invoke(isPlayerVanished, instance, player)
    }

    fun setVanished(player: Player, vanished: Boolean) {
        val clazz: Class<*> = ReflectionUtil.lookupClass<Any>("me.quantiom.advancedvanish.util.AdvancedVanishAPI")
        val instance: Any = ReflectionUtil.getStaticFieldContent(clazz, "INSTANCE")
        if (vanished) {
            if (!this.isVanished(player)) {
                val vanishPlayer: Method = ReflectionUtil.getMethod(
                    clazz,
                    "vanishPlayer",
                    Player::class.java,
                    Boolean::class.javaPrimitiveType!!
                ) ?: throw FoException("Failed to look up AdvancedVanishAPI#vanishPlayer")
                ReflectionUtil.invoke<Any?>(vanishPlayer, instance, player, false)
            }
        } else if (this.isVanished(player)) {
            val unVanishPlayer: Method = ReflectionUtil.getMethod(
                clazz,
                "unVanishPlayer",
                Player::class.java,
                Boolean::class.javaPrimitiveType!!
            ) ?: throw FoException("Failed to look up AdvancedVanishAPI#unVanishPlayer")
            ReflectionUtil.invoke<Any?>(unVanishPlayer, instance, player, false)
        }
    }
}

internal class AuthMeHook {
    fun isLogged(player: Player): Boolean {
        try {
            val instance: AuthMeApi = AuthMeApi.getInstance()
            return instance.isAuthenticated(player)
        } catch (t: Throwable) {
            return false
        }
    }
}

internal class EssentialsHook {
    private val ess: Essentials

    init {
        this.ess = Bukkit.getPluginManager().getPlugin("Essentials") as Essentials
    }

    fun hasGodMode(player: Player): Boolean {
        val user: User? = this.getUser(player.getName())
        return if (user != null) user.isGodModeEnabled() else false
    }

    fun setGodMode(player: Player, godMode: Boolean) {
        val user: User? = this.getUser(player.getName())
        if (user != null) user.setGodModeEnabled(godMode)
    }

    fun setIgnore(player: UUID, toIgnore: UUID, ignore: Boolean) {
        try {
            val user: User = this.ess.getUser(player)
            val toIgnoreUser: User = this.ess.getUser(toIgnore)
            if (toIgnoreUser != null) user.setIgnoredPlayer(toIgnoreUser, ignore)
        } catch (t: Throwable) {
        }
    }

    fun isIgnoring(player: UUID, ignoringPlayer: UUID): Boolean {
        try {
            val user: User = this.ess.getUser(player)
            val ignored: User = this.ess.getUser(ignoringPlayer)
            return user != null && ignored != null && user.isIgnoredPlayer(ignored)
        } catch (t: Throwable) {
            return false
        }
    }

    fun isAfk(pl: String): Boolean {
        val user: IUser? = this.getUser(pl)
        return if (user != null) user.isAfk() else false
    }

    fun isVanished(pl: String): Boolean {
        val user: IUser? = this.getUser(pl)
        return if (user != null) user.isVanished() else false
    }

    fun setVanished(playerName: String, vanished: Boolean) {
        val user: IUser? = this.getUser(playerName)
        if (user != null && user.isVanished() !== vanished) user.setVanished(false)
    }

    fun isMuted(pl: String): Boolean {
        val user: User? = this.getUser(pl)
        return if (user != null) user.isMuted() else false
    }

    fun getReplyTo(recipient: String): Player? {
        val user: User? = this.getUser(recipient)
        if (user == null) return null
        var replyPlayer: String? = null
        try {
            replyPlayer = user.getReplyRecipient().getName()
        } catch (ex: Throwable) {
            try {
                val getReplyTo: Method? = ReflectionUtil.getMethod(user.javaClass, "getReplyTo")
                if (getReplyTo != null) {
                    val commandSource: CommandSource = ReflectionUtil.invoke(getReplyTo, user)
                    replyPlayer = if (commandSource == null) null else commandSource.getPlayer().getName()
                }
            } catch (t: Throwable) {
                replyPlayer = null
            }
        }
        val bukkitPlayer: Player? = if (replyPlayer == null) null else Bukkit.getPlayer(replyPlayer)
        if (bukkitPlayer != null && bukkitPlayer.isOnline()) return bukkitPlayer
        return null
    }

    fun getNick(player: String): String? {
        val user: User? = this.getUser(player)
        if (user == null) return player
        val essNick: String = Common.getOrEmpty(user.getNickname())
        return if ("".equals(essNick)) null else essNick
    }

    fun setNick(uniqueId: UUID, nick: String) {
        val user: User? = this.getUser(uniqueId)
        if (user != null) {
            val isEmpty: Boolean = nick == null || Common.stripColors(nick).replace(" ", "").isEmpty()
            user.setNickname(if (isEmpty) null else Common.colorize(nick))
        }
    }

    fun getNameFromNick(maybeNick: String): String {
        val users: UserMap = this.ess.getUserMap()
        if (users != null) for (userId in users.getAllUniqueUsers()) {
            val user: User? = users.getUser(userId)
            if (user != null && user.getNickname() != null && Valid.colorlessEquals(
                    user.getNickname(),
                    maybeNick
                )
            ) return Common.getOrDefault(user.getName(), maybeNick)
        }
        return maybeNick
    }

    fun setBackLocation(player: String, loc: Location) {
        val user: User? = this.getUser(player)
        if (user != null) try {
            user.setLastLocation(loc)
        } catch (t: Throwable) {
        }
    }

    private fun getUser(name: String): User? {
        var user: User? = null
        try {
            user = this.ess.getUser(name)
        } catch (t: Throwable) {
        }
        if (user != null) return user
        if (this.ess.getUserMap() == null) return null
        try {
            user = this.ess.getUserMap().getUser(name)
        } catch (t: Throwable) {
        }
        if (user != null) return user
        try {
            val getUserFromBukkit: Method? =
                ReflectionUtil.getMethod(this.ess.getUserMap().javaClass, "getUserFromBukkit", String::class.java)
            if (getUserFromBukkit == null) user = this.ess.getUser(name)
            else user = ReflectionUtil.invoke(getUserFromBukkit, this.ess.getUserMap(), name)
        } catch (ex: Throwable) {
        }
        return user
    }

    private fun getUser(uniqueId: UUID): User? {
        if (this.ess.getUserMap() == null) return null
        var user: User? = null
        try {
            user = this.ess.getUserMap().getUser(uniqueId)
        } catch (t: Throwable) {
        }
        if (user == null) try {
            user = this.ess.getUser(uniqueId)
        } catch (ex: Throwable) {
        }
        return user
    }
}

internal class MultiverseHook {
    private var legacyWorldManager: Any? = null
    private var legacyGetMVWorld: Method? = null
    private var legacyGetColoredWorldString: Method? = null

    init {
        val plugin: Plugin? = Bukkit.getPluginManager().getPlugin("Multiverse-Core")
        // Also support generations 2, 3, 4 give the api there didnt change much
        if (plugin != null && !plugin.getDescription().getVersion().startsWith("5")) {
            try {
                this.legacyWorldManager = plugin.javaClass.getMethod("getMVWorldManager").invoke(plugin)
                this.legacyGetMVWorld = this.legacyWorldManager!!.javaClass.getMethod("getMVWorld", String::class.java)
                val mvWorld: Class<*> = Class.forName("com.onarandombox.MultiverseCore.api.MultiverseWorld")
                this.legacyGetColoredWorldString = mvWorld.getMethod("getColoredWorldString")
            } catch (ex: ReflectiveOperationException) {
                Common.error(
                    ex,
                    "Unable to hook into legacy Multiverse-Core 4. The plugin will continue normally, but world aliases will default to world names."
                )
            }
        }
    }

    fun getWorldAlias(worldName: String): String {
        val legacyWorldManager = this.legacyWorldManager
        if (legacyWorldManager != null) {
            try {
                val mvWorld: Any? = this.legacyGetMVWorld!!.invoke(legacyWorldManager, worldName)
                if (mvWorld != null) return this.legacyGetColoredWorldString!!.invoke(mvWorld) as String
            } catch (ex: ReflectiveOperationException) {
                Common.error(
                    ex,
                    "Unable to get world alias for \'" + worldName + "\' from legacy Multiverse-Core 4, returning world name."
                )
            }
            return worldName
        }
        val api: MultiverseCoreApi = MultiverseCoreApi.get()
        val worldOption: Option<MultiverseWorld> = api.getWorldManager().getWorld(worldName)
        if (!worldOption.isEmpty()) {
            val world: MultiverseWorld = worldOption.get()
            return world.getAliasOrName()
        }
        return worldName
    }
}

internal class TownyHook {
    fun getTownResidentsOnline(pl: Player): MutableCollection<out Player> {
        val recipients: MutableList<Player> = ArrayList()
        val playersTown: String = this.getTownName(pl)
        if (!playersTown.isEmpty()) for (online in Remain.getOnlinePlayers()) if (playersTown.equals(
                this.getTownName(
                    online
                )
            )
        ) recipients.add(online)
        return recipients
    }

    fun getNationPlayersOnline(pl: Player): MutableCollection<out Player> {
        val recipients: MutableList<Player> = ArrayList()
        val playerNation: String = this.getNationName(pl)
        if (!playerNation.isEmpty()) for (online in Remain.getOnlinePlayers()) if (playerNation.equals(
                this.getNationName(
                    online
                )
            )
        ) recipients.add(online)
        return recipients
    }

    fun getAllyPlayersOnline(pl: Player): MutableCollection<out Player> {
        val recipients: MutableList<Player> = ArrayList()
        val resident: Resident? = this.getResident(pl)
        if (resident != null) for (online in Remain.getOnlinePlayers()) {
            val otherResident: Resident? = this.getResident(online)
            if (otherResident != null && otherResident.isAlliedWith(resident)) recipients.add(online)
        }
        return recipients
    }

    fun getTownName(pl: Player): String {
        val t: Town? = this.getTown(pl)
        return if (t != null) t.getName() else ""
    }

    fun getNationName(pl: Player): String {
        val n: Nation? = this.getNation(pl)
        return if (n != null) n.getName() else ""
    }

    fun getTowns(): MutableList<String> {
        try {
            //import com.palmergames.bukkit.towny.object.TownyUniverse;
            return TownyUniverse.getInstance().getTowns().mapTo(ArrayList<String>()) { town -> town.getName() }
        } catch (e: Throwable) {
            return ArrayList()
        }
    }

    fun getTownName(loc: Location): String? {
        val town: Town? = this.getTown(loc)
        return if (town != null) town.getName() else null
    }

    private fun getTown(loc: Location): Town? {
        try {
            val worldCoord: WorldCoord = WorldCoord.parseWorldCoord(loc)
            val townBlock: TownBlock = TownyUniverse.getInstance().getTownBlock(worldCoord)
            return if (townBlock != null) townBlock.getTown() else null
        } catch (e: Throwable) {
            return null
        }
    }

    fun getTownOwner(loc: Location): String? {
        try {
            val town: Town? = this.getTown(loc)
            return if (town != null) town.getMayor().getName() else null
        } catch (e: Throwable) {
            return null
        }
    }

    private fun getNation(pl: Player): Nation? {
        val town: Town? = this.getTown(pl)
        try {
            return town?.getNation()
        } catch (ex: Throwable) {
            return null
        }
    }

    private fun getTown(pl: Player): Town? {
        val res: Resident? = this.getResident(pl)
        try {
            return res?.getTown()
        } catch (ex: Throwable) {
            return null
        }
    }

    private fun getResident(player: Player): Resident? {
        try {
            return TownyUniverse.getInstance().getResident(player.getName())
        } catch (e: Throwable) {
            return null
        }
    }
}

internal class ProtocolLibHook {
    private val manager: ProtocolManager
    private val registeredListeners: StrictSet<Any> = StrictSet()

    init {
        this.manager = ProtocolLibrary.getProtocolManager()
        if (this.manager == null) Common.warning("Unable to get protocol manager. Ensure ProtocolLib threw no errors in your startup log and is compatible with your server version. " + "If you\'re a developer, place ProtocolLib to softDepend in plugin.yml. Packet features won\'t function.")
    }

    fun addPacketListener(listener: Any) {
        Valid.checkBoolean(
            listener is PacketListener,
            "Listener must extend or implements PacketListener or PacketAdapter"
        )
        if (this.manager != null) {
            try {
                this.manager.addPacketListener(listener as PacketListener)
            } catch (t: Throwable) {
                Common.error(
                    t,
                    "Failed to register ProtocolLib packet listener! Ensure you have the latest ProtocolLib. If you reloaded, try a fresh startup (some ProtocolLib esp. for 1.8.8 fails on reload)."
                )
                return
            }
            this.registeredListeners.add(listener)
        }
    }

    fun removePacketListener(listener: Any) {
        Valid.checkBoolean(
            listener is PacketListener,
            "Listener must extend or implements PacketListener or PacketAdapter"
        )
        if (this.manager != null) {
            Valid.checkBoolean(
                this.registeredListeners.contains(listener),
                "Listener must already be registered with ProtocolLib."
            )
            try {
                this.manager.removePacketListener(listener as PacketListener)
            } catch (t: Throwable) {
                Common.error(t, "Failed to unregister ProtocolLib packet listener!")
                return
            }
            this.registeredListeners.remove(listener)
        }
    }

    fun removePacketListeners(plugin: Plugin) {
        if (this.manager != null) {
            try {
                this.manager.removePacketListeners(plugin)
            } catch (t: Throwable) {
            }
            this.registeredListeners.clear()
        }
    }

    fun sendPacket(packet: PacketContainer) {
        for (player in Remain.getOnlinePlayers()) this.sendPacket(player, packet)
    }

    fun sendPacket(player: Player, packet: Any) {
        Valid.checkNotNull(player)
        Valid.checkBoolean(packet is PacketContainer, "Packet must be instance of PacketContainer from ProtocolLib")
        if (this.manager != null) try {
            this.manager.sendServerPacket(player, packet as PacketContainer)
        } catch (e: Exception) {
            Common.error(
                e,
                "Failed to send " + (packet as PacketContainer).getType() + " packet to " + player.getName()
            )
        }
    }

    fun isTemporaryPlayer(player: Player): Boolean {
        try {
            return player != null && player.javaClass.getSimpleName()
                .contains("TemporaryPlayer") // Solves compatibiltiy issues
        } catch (err: NoClassDefFoundError) {
            return false
        }
    }
}

internal class VaultHook {
    private var chat: Chat? = null
    private var economy: Economy? = null
    private var permissions: Permission? = null

    init {
        this.setIntegration()
    }

    fun setIntegration() {
        val economyProvider: RegisteredServiceProvider<Economy>? =
            Bukkit.getServicesManager().getRegistration(Economy::class.java)
        val chatProvider: RegisteredServiceProvider<Chat>? =
            Bukkit.getServicesManager().getRegistration(Chat::class.java)
        val permProvider: RegisteredServiceProvider<Permission>? =
            Bukkit.getServicesManager().getRegistration(Permission::class.java)
        if (economyProvider != null) this.economy = economyProvider.getProvider()
        if (chatProvider != null) this.chat = chatProvider.getProvider()
        if (permProvider != null) this.permissions = permProvider.getProvider()
    }

    fun isChatIntegrated(): Boolean {
        return this.chat != null
    }

    fun isEconomyIntegrated(): Boolean {
        return this.economy != null
    }

    // ------------------------------------------------------------------------------
    // Economy
    // ------------------------------------------------------------------------------
    fun getCurrencyNameSG(): String {
        val economy = this.economy
        return if (economy != null) Common.getOrEmpty(economy.currencyNameSingular()) else "Money"
    }

    fun getCurrencyNamePL(): String {
        val economy = this.economy
        return if (economy != null) Common.getOrEmpty(economy.currencyNamePlural()) else "Money"
    }

    fun getBalance(player: Player): Double {
        val economy = this.economy
        return if (economy != null) economy.getBalance(player) else -1.0
    }

    fun withdraw(player: Player, amount: Double) {
        val economy = this.economy
        if (economy != null) economy.withdrawPlayer(player.getName(), amount)
    }

    fun deposit(player: Player, amount: Double) {
        val economy = this.economy
        if (economy != null) economy.depositPlayer(player.getName(), amount)
    }

    // ------------------------------------------------------------------------------
    // Permissions
    // ------------------------------------------------------------------------------
    
    fun hasPerm(player: Player, permission: String): Boolean? {
        if (this.permissions == null) return null
        try {
            return this.permissions!!.playerHas(null as World, player.getName(), permission)
        } catch (t: Throwable) {
            Common.logTimed(
                900,
                "SEVERE: Unable to ask Vault plugin if " + player.getName() + " has \'" + permission + "\' permission, returning false. " + "This error only shows every 15 minutes. " + "Run /vault-info and check if your permissions plugin is running correctly."
            )
            return false
        }
    }

    fun hasPerm(player: OfflinePlayer, perm: String): Boolean? {
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        try {
            val permissions = this.permissions
            return if (permissions != null) permissions.playerHas(null as String, player, perm) else null
        } catch (t: Throwable) {
            Common.logTimed(
                900,
                "SEVERE: Unable to ask Vault plugin if " + player.getName() + " has " + perm + " permission, returning false. " + "This error only shows every 15 minutes. " + "Run /vault-info and check if your permissions plugin is running correctly."
            )
            return false
        }
    }

    fun hasPerm(player: String, perm: String): Boolean? {
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        try {
            val permissions = this.permissions
            return if (permissions != null) permissions.has(null as String, player, perm) else null
        } catch (t: UnsupportedOperationException) {
            return false // No supported plugin installed.
        }
    }

    fun hasPerm(world: String, player: String, perm: String): Boolean? {
        if (world == null) {
            throw NullPointerException("world is marked non-null but is null")
        }
        if (player == null) {
            throw NullPointerException("player is marked non-null but is null")
        }
        try {
            val permissions = this.permissions
            return if (permissions != null) permissions.has(world, player, perm) else null
        } catch (t: UnsupportedOperationException) {
            return false // No supported plugin installed.
        }
    }

    fun getPrimaryGroup(player: Player): String {
        try {
            val permissions = this.permissions
            return if (permissions != null) permissions.getPrimaryGroup(player) else ""
        } catch (t: UnsupportedOperationException) {
            return "" // No supported plugin installed.
        }
    }

    // ------------------------------------------------------------------------------
    // Prefix / Suffix
    // ------------------------------------------------------------------------------
    fun getPlayerPrefix(player: Player): String {
        try {
            return this.lookupVault(player, VaultPart.PREFIX)
        } catch (t: UnsupportedOperationException) {
            return "" // No supported plugin installed.
        }
    }

    fun getPlayerSuffix(player: Player): String {
        try {
            return this.lookupVault(player, VaultPart.SUFFIX)
        } catch (t: UnsupportedOperationException) {
            return "" // No supported plugin installed.
        }
    }

    fun getPlayerGroup(player: Player): String {
        try {
            return this.lookupVault(player, VaultPart.GROUP)
        } catch (t: UnsupportedOperationException) {
            return "" // No supported plugin installed.
        }
    }

    private fun lookupVault(player: Player, vaultPart: VaultPart): String {
        val chat = this.chat ?: return ""
        val groups: Array<String> = chat.getPlayerGroups(player)
        var fallback: String =
            if (vaultPart == VaultPart.PREFIX) chat.getPlayerPrefix(player) else if (vaultPart == VaultPart.SUFFIX) chat.getPlayerSuffix(
                player
            ) else if (groups != null && groups.size > 0) groups[0] else ""
        if (fallback == null) fallback = ""
        if ( /*&& !SimplePlugin.getInstance().vaultMultiPrefix()*/vaultPart == VaultPart.PREFIX || vaultPart == VaultPart.SUFFIX /*&& !SimplePlugin.getInstance().vaultMultiSuffix()*/) return fallback
        val list: MutableList<String> = ArrayList()
        if (!fallback.isEmpty()) list.add(fallback)
        if (groups != null) for (group in groups) {
            val part: String =
                if (vaultPart == VaultPart.PREFIX) chat.getGroupPrefix(
                    player.getWorld(),
                    group
                ) else if (vaultPart == VaultPart.SUFFIX) chat.getGroupSuffix(
                    player.getWorld(),
                    group
                ) else group
            if (part != null && !part.isEmpty() && !list.contains(part)) list.add(part)
        }
        return Common.join(list, if (vaultPart == VaultPart.GROUP) ", " else "")
    }


    internal enum class VaultPart {
        PREFIX, SUFFIX, GROUP
    }
}

internal class PlaceholderAPIHook {
    private val injector: VariablesInjector

    init {
        injector = this.VariablesInjector()
        try {
            injector.register()
        } catch (throwable: Throwable) {
            Common.error(throwable, "Failed to inject our variables into PlaceholderAPI!")
        }
    }

    fun unregister() {
        if (injector != null) try {
            injector.unregister()
        } catch (t: Throwable) {
        }
        // Silence, the plugin probably got removed in the meantime.
    }

    fun replacePlaceholders(player: OfflinePlayer, msg: String): String {
        try {
            return this.setPlaceholders(player, msg)
        } catch (t: Throwable) {
            Common.error(
                t,
                "PlaceholderAPI failed to replace variables!",
                "Player: " + (if (player == null) "none" else player.getName()),
                "Message: " + msg,
                "Error: %error"
            )
            return msg
        }
    }

    private fun setPlaceholders(player: OfflinePlayer, text: String): String {
        var text: String = text
        val oldText: String = text
        val hooks: MutableMap<String, PlaceholderExpansion> = HashMap()
        // brmc edit: Case insensitive
        for (expansion in PlaceholderAPIPlugin.getInstance().getLocalExpansionManager().getExpansions()) hooks.put(
            expansion.getIdentifier().lowercase(),
            expansion
        )
        if (hooks.isEmpty()) return text
        text = this.setPlaceholders(player, oldText, text, hooks, Variables.VARIABLE_PATTERN.matcher(text))
        text = this.setPlaceholders(player, oldText, text, hooks, Variables.BRACKET_VARIABLE_PATTERN.matcher(text))
        return text
    }

    private fun setPlaceholders(
        player: OfflinePlayer,
        oldText: String,
        text: String,
        hooks: MutableMap<String, PlaceholderExpansion>,
        matcher: Matcher
    ): String {
        var text: String = text
        while (matcher.find()) {
            var format: String = matcher.group(1)
            var frontSpace: Boolean = false
            var backSpace: Boolean = false
            if (format.startsWith("+")) {
                frontSpace = true
                format = format.substring(1)
            }
            if (format.endsWith("+")) {
                backSpace = true
                format = format.substring(0, format.length - 1)
            }
            val index: Int = format.indexOf("_")
            if (index <= 0 || index >= format.length) continue
            val identifier: String = format.substring(0, index).lowercase()
            val params: String = format.substring(index + 1)
            val finalFormat: String = format
            if (hooks.containsKey(identifier)) {
                // Wait 0.5 seconds then kill the thread to prevent server
                // crashing on PlaceholderAPI variables hanging up on the main thread
                val currentThread: Thread = Thread.currentThread()
                val main: Boolean = Bukkit.isPrimaryThread()
                val watchDog: BukkitTask? = Common.runLater(if (main) 30 else 80, {
                    Common.logFramed(
                        "IMPORTANT: PREVENTED SERVER CRASH FROM PLACEHOLDERAPI",
                        "",
                        "Replacing PlaceholderAPI variable took over " + (if (main) "1.5" else "4") + " sec",
                        "and was interrupted to prevent hanging the server.",
                        "",
                        "This is typically caused when a variable sends a",
                        "blocking HTTP request, such as checking stuff on",
                        "the Internet or resolving offline player names.",
                        "This is NOT an error in " + SimplePlugin.getNamed() + ", you need",
                        "to contact the placeholder expansion\'s author instead.",
                        "",
                        "Variable: " + finalFormat,
                        "Text: " + oldText,
                        "Player: " + (if (player == null) "none" else player.getName())
                    )
                    currentThread.stop()
                })
                val expansion = hooks.get(identifier)
                var value: String? = expansion?.onRequest(player, params)
                // Indicate we no longer have to kill the thread.
                watchDog?.cancel()
                if (value != null) {
                    value = Matcher.quoteReplacement(Common.colorize(value))
                    text = text.replace(
                        matcher.group(),
                        if (value.isEmpty()) "" else (if (frontSpace) " " else "") + value + (if (backSpace) " " else "")
                    )
                }
            }
        }
        return text
    }

    fun replaceRelationPlaceholders(one: Player, two: Player, message: String): String {
        try {
            return this.setRelationalPlaceholders(one, two, message)
        } catch (t: Throwable) {
            Common.error(
                t,
                "PlaceholderAPI failed to replace relation variables!",
                "Player one: " + one,
                "Player two: " + two,
                "Message: " + message,
                "Error: %error"
            )
            return message
        }
    }

    private fun setRelationalPlaceholders(one: Player, two: Player, text: String): String {
        var text: String = text
        val hooks: MutableMap<String, PlaceholderHook> = PlaceholderAPI.getPlaceholders()
        if (hooks.isEmpty()) return text
        text = this.setRelationalPlaceholders(one, two, text, hooks, Variables.REL_VARIABLE_PATTERN.matcher(text))
        text =
            this.setRelationalPlaceholders(one, two, text, hooks, Variables.BRACKET_REL_VARIABLE_PATTERN.matcher(text))
        return text
    }

    private fun setRelationalPlaceholders(
        one: Player,
        two: Player,
        text: String,
        hooks: MutableMap<String, PlaceholderHook>,
        matcher: Matcher
    ): String {
        var text: String = text
        while (matcher.find()) {
            val format: String = matcher.group(2)
            val index: Int = format.indexOf("_")
            if (index <= 0 || index >= format.length) continue
            val identifier: String = format.substring(0, index)
            val params: String = format.substring(index + 1)
            if (hooks.containsKey(identifier)) {
                if (hooks.get(identifier) !is Relational) continue
                val rel: Relational = hooks.get(identifier) as Relational
                val value: String = if (one != null && two != null) rel.onPlaceholderRequest(one, two, params) else ""
                if (value != null) text = text.replace(matcher.group(), Common.colorize(value))
            }
        }
        return text
    }


    private inner class VariablesInjector : PlaceholderExpansion() {
        /**
         * 由于这是一个内部类，
         * 你必须重写此方法，告诉 PlaceholderAPI 在其重载时
         * 不要注销你的扩展类。
         *
         * @return true 表示在重载后保留。
         */
        override fun persist(): Boolean {
            return true
        }

        /**
         * 由于这是一个内部类，不需要此检查，
         * 我们直接返回 true 即可。
         *
         * @return 始终为 true，因为这是内部类。
         */
        override fun canRegister(): Boolean {
            return true
        }

        /**
         * 这里应填写创建此扩展的作者名称。
         *
         * </br>为方便起见，我们返回 plugin.yml 中的作者。
         *
         * @return 作者名称，String 类型。
         */
        override fun getAuthor(): String {
            return SimplePlugin.getInstance().getDescription().getAuthors().toString()
        }

        /**
         * 这里应填写占位符标识符。
         *
         * </br>当占位符以我们的标识符开头时，PlaceholderAPI 会据此调用我们的 onRequest
         * 方法来获取值。
         *
         * </br>它必须唯一，且不能包含 % 或 _。
         *
         * @return `%<identifier>_<value>%` 中的标识符，String 类型。
         */
        override fun getIdentifier(): String {
            return SimplePlugin.getNamed().lowercase().replace("%", "").replace(" ", "").replace("_", "")
        }

        /**
         * 这是扩展的版本。
         *
         * </br>由于它被设置为 String，你不必使用数字。
         *
         * 为方便起见，我们返回 plugin.yml 中的版本。
         *
         * @return 版本，String 类型。
         */
        override fun getVersion(): String {
            return SimplePlugin.getInstance().getDescription().getVersion()
        }

        override fun onRequest(offlinePlayer: OfflinePlayer, identifier: String): String? {
            var identifier: String = identifier
            if (identifier == null) {
                throw NullPointerException("identifier is marked non-null but is null")
            }
            val player: Player? = if (offlinePlayer != null) offlinePlayer.getPlayer() else null
            if (player == null || !player.isOnline()) return null
            val frontSpace: Boolean = identifier.startsWith("+")
            val backSpace: Boolean = identifier.endsWith("+")
            identifier = if (frontSpace) identifier.substring(1) else identifier
            identifier = if (backSpace) identifier.substring(0, identifier.length - 1) else identifier
            val variable: Function<CommandSender, String>? = Variables.getVariable(identifier)
            try {
                if (variable != null) {
                    val value: String = variable.apply(player)
                    if (value != null) return value
                }
                for (expansion in Variables.getExpansions()) {
                    val value: String? = expansion.replacePlaceholders(player, identifier)
                    if (value != null) {
                        val emptyColorless: Boolean = Common.stripColors(value).isEmpty()
                        return (if (!value.isEmpty() && frontSpace && !emptyColorless) " " else "") + value + (if (!value.isEmpty() && backSpace && !emptyColorless) " " else "")
                    }
                }
            } catch (ex: Exception) {
                Common.error(
                    ex,
                    "Error replacing PlaceholderAPI variables",
                    "Identifier: " + identifier,
                    "Player: " + player.getName()
                )
            }
            return null
        }
    }
}

/**
 * 替换 PluginDevLib 变量，但会加上我们的插件名称作为
 * 前缀。
 *
 * 如果提供了无效的占位符（例如 %ourplugin_nonexistingplaceholder%），
 * 我们返回 null。
 */
internal class NickyHook {
    fun getNick(player: Player): String? {
        val nickConstructor: Constructor<*> = ReflectionUtil.getConstructor("io.loyloy.nicky.Nick", Player::class.java)
        val nick: Any = ReflectionUtil.instantiate(nickConstructor, player)
        var nickname: String? = ReflectionUtil.invoke("get", nick)
        if (nickname != null) {
            val formatMethod: Method? = ReflectionUtil.getMethod(nick.javaClass, "format", String::class.java)
            if (formatMethod != null) nickname = ReflectionUtil.invoke(formatMethod, nick, nickname)
        }
        return if (nickname != null && !nickname.isEmpty()) nickname else null
    }
}

internal class MVdWPlaceholderHook {
    fun replacePlaceholders(player: OfflinePlayer, message: String): String {
        if (player == null) return message
        try {
            val placeholderAPI: Class<*> = ReflectionUtil.lookupClass<Any>("be.maximvdw.placeholderapi.PlaceholderAPI")
            Valid.checkNotNull(placeholderAPI, "Failed to look up class be.maximvdw.placeholderapi.PlaceholderAPI")
            val replacePlaceholders: Method = ReflectionUtil.getMethod(
                placeholderAPI,
                "replacePlaceholders",
                OfflinePlayer::class.java,
                String::class.java
            ) ?: throw FoException("Failed to look up method PlaceholderAPI#replacePlaceholders(Player, String)")
            val replaced: String? = ReflectionUtil.invokeStatic<String?>(replacePlaceholders, player, message)
            return if (replaced == null) "" else replaced
        } catch (ex: IllegalArgumentException) {
            if (!Common.getOrEmpty(ex.message).contains("Illegal group reference")) ex.printStackTrace()
        } catch (t: Throwable) {
            Common.error(
                t,
                "MvdWPlaceholderAPI placeholders failed!",
                "Player: " + player.getName(),
                "Message: \'" + message + "\'",
                "Consider writing to the developer of that library",
                "first as this may be a bug we cannot handle!",
                "",
                "Your chat message will appear without replacements."
            )
        }
        return message
    }
}

internal class PremiumVanishHook {
    private val isInvisible: Method?
    private val hidePlayer: Method?
    private val showPlayer: Method?

    init {
        val clazz: Class<*> = ReflectionUtil.lookupClass<Any>("de.myzelyam.api.vanish.VanishAPI")
        this.isInvisible = ReflectionUtil.getMethod(clazz, "isInvisible", Player::class.java)
        this.hidePlayer = ReflectionUtil.getMethod(
            clazz,
            "hidePlayer",
            Player::class.java,
            Boolean::class.javaPrimitiveType!!,
            Boolean::class.javaPrimitiveType!!
        )
        this.showPlayer =
            ReflectionUtil.getMethod(clazz, "showPlayer", Player::class.java, Boolean::class.javaPrimitiveType!!)
    }

    fun isVanished(player: Player): Boolean {
        return ReflectionUtil.invokeStatic<Boolean>(this.isInvisible!!, player)
    }

    fun setVanished(player: Player, vanished: Boolean) {
        if (vanished) {
            if (!this.isVanished(player)) ReflectionUtil.invokeStatic<Any?>(this.hidePlayer!!, player, true, false)
        } else {
            if (this.isVanished(player)) ReflectionUtil.invokeStatic<Any?>(this.showPlayer!!, player, true)
        }
    }
}

internal class LWCHook {
    private val mainClass: Class<*>
    private val enabled: Boolean
    private val instance: Any
    private val findProtection: Method?

    init {
        this.mainClass = ReflectionUtil.lookupClass<Any>("com.griefcraft.lwc.LWC")
        this.enabled = ReflectionUtil.getStaticFieldContent(this.mainClass, "ENABLED") as Boolean
        this.instance = ReflectionUtil.invokeStatic(this.mainClass, "getInstance")
        this.findProtection = ReflectionUtil.getMethod(this.mainClass, "findProtection", Block::class.java)
    }

    fun getOwner(block: Block): String? {
        if (!this.enabled) return null
        val protection: Any? = ReflectionUtil.invoke(this.findProtection!!, this.instance, block)
        if (protection != null) {
            val ownerUid: Any? = ReflectionUtil.invoke("getOwner", protection)
            if (ownerUid != null) {
                val offlinePlayer: OfflinePlayer? = Remain.getOfflinePlayerByUUID(UUID.fromString(ownerUid.toString()))
                if (offlinePlayer != null) return offlinePlayer.getName()
            }
        }
        return null
    }
}

internal class LocketteProHook {
    fun isOwner(block: Block, player: Player): Boolean {
        val locketteProAPI: Class<*> = ReflectionUtil.lookupClass<Any>("me.crafter.mc.lockettepro.LocketteProAPI")
        val isProtected: Method = ReflectionUtil.getMethod(locketteProAPI, "isProtected", Block::class.java)
            ?: throw FoException("Failed to look up LocketteProAPI#isProtected")
        val isOwner: Method =
            ReflectionUtil.getMethod(locketteProAPI, "isOwner", Block::class.java, Player::class.java)
                ?: throw FoException("Failed to look up LocketteProAPI#isOwner")
        val protectedBlock: Boolean = ReflectionUtil.invokeStatic<Boolean>(isProtected, block)
        return if (protectedBlock) ReflectionUtil.invokeStatic<Boolean>(isOwner, block, player) else false
    }
}

internal class ResidenceHook {
    fun getResidences(): MutableCollection<String> {
        return Residence.getInstance().getResidenceManager().getResidences().keys
    }

    fun getResidence(loc: Location): String? {
        val res: ClaimedResidence? = Residence.getInstance().getResidenceManager().getByLoc(loc)
        if (res != null) return res.getName()
        return null
    }

    fun getResidenceOwner(loc: Location): String? {
        val res: ClaimedResidence? = Residence.getInstance().getResidenceManager().getByLoc(loc)
        if (res != null) return res.getOwner()
        return null
    }
}

internal class WorldEditHook {
    val legacy: Boolean

    init {
        var ok: Boolean = false
        try {
            Class.forName("com.sk89q.worldedit.world.World")
            ok = true
        } catch (e: ClassNotFoundException) {
        }
        this.legacy = !ok
    }
}

internal class WorldGuardHook(we: WorldEditHook?) {
    private val legacy: Boolean

    init {
        val wg: Plugin = Bukkit.getPluginManager().getPlugin("WorldGuard")!!
        this.legacy = !wg.getDescription().getVersion().startsWith("7") || we != null && we.legacy
    }

    fun getRegionsAt(location: Location): MutableList<String> {
        val list: MutableList<String> = ArrayList()
        this.getApplicableRegions(location).forEach({ region ->
            val name: String = Common.stripColors(region.getId())
            if (!name.startsWith("__")) list.add(name)
        })
        return list
    }

    fun getRegion(name: String): Region? {
        for (w in Bukkit.getWorlds()) {
            val rm: Any = this.getRegionManager(w)
            if (this.legacy) try {
                val regionMap: MutableMap<*, *> = rm.javaClass.getMethod("getRegions").invoke(rm) as MutableMap<*, *>
                for (regObj in regionMap.values) {
                    if (regObj == null) continue
                    if (Common.stripColors((regObj as ProtectedRegion).getId()).equals(name)) {
                        val clazz: Class<*> = regObj.javaClass
                        val getMax: Method = clazz.getMethod("getMaximumPoint")
                        val getMin: Method = clazz.getMethod("getMinimumPoint")
                        val regMax: Any = getMax.invoke(regObj)
                        val regMin: Any = getMin.invoke(regObj)
                        val vectorClass: Class<*> = Class.forName("com.sk89q.worldedit.BlockVector")
                        val getX: Method = vectorClass.getMethod("getX")
                        val getY: Method = vectorClass.getMethod("getY")
                        val getZ: Method = vectorClass.getMethod("getZ")
                        val locMax: Location
                        val locMin: Location
                        locMax = Location(
                            w,
                            getX.invoke(regMax) as Double,
                            getY.invoke(regMax) as Double,
                            getZ.invoke(regMax) as Double
                        )
                        locMin = Location(
                            w,
                            getX.invoke(regMin) as Double,
                            getY.invoke(regMin) as Double,
                            getZ.invoke(regMin) as Double
                        )
                        return Region(name, locMin, locMax)
                    }
                }
            } catch (t: Throwable) {
                t.printStackTrace()
                throw FoException("Failed WorldEdit 6 legacy hook, see above and report")
            }
            else for (reg in (rm as RegionManager).getRegions()
                .values) if (reg != null && reg.getId() != null && Common.stripColors(reg.getId()).equals(name)) {
                //if(reg instanceof com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion) {
                // just going to pretend that everything is a cuboid..
                val locMax: Location
                val locMin: Location
                val regMax: Any? = reg.javaClass.getMethod("getMaximumPoint").invoke(reg)
                val regMin: Any? = reg.javaClass.getMethod("getMinimumPoint").invoke(reg)
                if (regMax != null && regMin != null) {
                    val vectorClass: Class<*> = regMax.javaClass
                    val getX: Method = vectorClass.getMethod("getX")
                    val getY: Method = vectorClass.getMethod("getY")
                    val getZ: Method = vectorClass.getMethod("getZ")
                    locMax = Location(
                        w,
                        (getX.invoke(regMax) as Int).toDouble(),
                        (getY.invoke(regMax) as Int).toDouble(),
                        (getZ.invoke(regMax) as Int).toDouble()
                    )
                    locMin = Location(
                        w,
                        (getX.invoke(regMin) as Int).toDouble(),
                        (getY.invoke(regMin) as Int).toDouble(),
                        (getZ.invoke(regMin) as Int).toDouble()
                    )
                    return Region(name, locMin, locMax)
                }
            }
        }
        return null
    }

    fun getAllRegions(): MutableList<String> {
        val list: MutableList<String> = ArrayList()
        for (w in Bukkit.getWorlds()) {
            val rm: Any = this.getRegionManager(w)
            if (this.legacy) try {
                val regionMap: MutableMap<*, *> = rm.javaClass.getMethod("getRegions").invoke(rm) as MutableMap<*, *>
                var getId: Method? = null
                for (regObj in regionMap.values) {
                    if (regObj == null) continue
                    if (getId == null) getId = regObj.javaClass.getMethod("getId")
                    val name: String = Common.stripColors(getId!!.invoke(regObj).toString())
                    if (!name.startsWith("__")) list.add(name)
                }
            } catch (t: Throwable) {
                t.printStackTrace()
                throw FoException("Failed WorldEdit 6 legacy hook, see above and report")
            }
            else (rm as RegionManager).getRegions().values.forEach({ reg ->
                if (reg == null || reg.getId() == null) return@forEach
                val name: String = Common.stripColors(reg.getId())
                if (!name.startsWith("__")) list.add(name)
            })
        }
        return list
    }

    private fun getApplicableRegions(loc: Location): Iterable<ProtectedRegion> {
        val rm: Any = this.getRegionManager(loc.getWorld())
        if (this.legacy) try {
            return rm.javaClass.getMethod("getApplicableRegions", Location::class.java)
                .invoke(rm, loc) as Iterable<ProtectedRegion>
        } catch (t: Throwable) {
            t.printStackTrace()
            throw FoException("Failed WorldEdit 6 legacy hook, see above and report")
        }
        val vectorClass: Class<*> = Class.forName("com.sk89q.worldedit.math.BlockVector3")
        val vector: Any? = vectorClass.getMethod(
            "at",
            Double::class.javaPrimitiveType,
            Double::class.javaPrimitiveType,
            Double::class.javaPrimitiveType
        ).invoke(null, loc.getX(), loc.getY(), loc.getZ())
        val rmClass: Class<*> = Class.forName("com.sk89q.worldguard.protection.managers.RegionManager")
        return rmClass.getMethod("getApplicableRegions", vectorClass).invoke(rm, vector) as Iterable<ProtectedRegion>
    }

    private fun getRegionManager(w: World): Any {
        if (this.legacy) try {
            return Class.forName("com.sk89q.worldguard.bukkit.WGBukkit")
                .getMethod("getRegionManager", World::class.java).invoke(null, w)
        } catch (t: Throwable) {
            t.printStackTrace()
            throw FoException("Failed WorldGuard 6 legacy hook, see above and report")
        }
        // Causes class errors.
        //return com.sk89q.worldguard.WorldGuard.getInstance().getPlatform().getRegionContainer().get(new com.sk89q.worldedit.bukkit.BukkitWorld(w));
        // Dynamically load modern WorldEdit.
        try {
            val bwClass: Class<*> = Class.forName("com.sk89q.worldedit.bukkit.BukkitWorld")
            val bwClassNew: Constructor<*> = bwClass.getConstructor(World::class.java)
            var t: Any = Class.forName("com.sk89q.worldguard.WorldGuard").getMethod("getInstance").invoke(null)
            t = t.javaClass.getMethod("getPlatform").invoke(t)
            t = t.javaClass.getMethod("getRegionContainer").invoke(t)
            return t.javaClass.getMethod("get", Class.forName("com.sk89q.worldedit.world.World"))
                .invoke(t, bwClassNew.newInstance(w))
        } catch (t: Throwable) {
            t.printStackTrace()
            throw FoException("Failed WorldGuard hook, see above and report")
        }
    }
}

internal abstract class FactionsHook {
    /**
     * 获取所有已加载的派系。
     */
    abstract fun getFactions(): MutableCollection<String>

    /**
     * 获取玩家所属的派系。
     */
    abstract fun getFaction(player: Player): String?

    /**
     * 获取玩家所属派系的 ID。
     */
    abstract fun getFactionId(player: Player): String?

    /**
     * 获取给定位置处的派系
     */
    abstract fun getFaction(location: Location): String?

    /**
     * 获取给定位置处的派系所有者。
     */
    abstract fun getFactionOwner(location: Location): String?

    /**
     * 获取与该玩家派系结盟的所有派系
     */
    abstract fun getFactionRelationIDs(player: Player, relation: String): MutableList<String>

    /**
     * 获取同一派系中的所有玩家，用于队伍聊天。
     */
    fun getSameFactionPlayers(player: Player): MutableCollection<out Player> {
        val recipients: MutableList<Player> = ArrayList()
        val playerFaction: String? = this.getFaction(player)
        if (playerFaction != null && !playerFaction.isEmpty()) for (online in Remain.getOnlinePlayers()) {
            val onlineFaction: String? = this.getFaction(online)
            if (playerFaction.equals(onlineFaction)) recipients.add(online)
        }
        return recipients
    }

    /**
     * 获取所有结盟派系中的玩家，用于队伍聊天。
     */
    fun getRelatedFactionPlayers(player: Player, relation: String): MutableCollection<out Player> {
        val recipients: MutableList<Player> = ArrayList()
        val factionId: String? = this.getFactionId(player)
        val relatedFactions: MutableList<String> = this.getFactionRelationIDs(player, relation)
        if (relatedFactions != null && !relatedFactions.isEmpty()) for (online in Remain.getOnlinePlayers()) {
            if (online.equals(player)) continue
            val onlineFactionId: String? = this.getFactionId(online)
            val onlineRelatedFactions: MutableList<String> = this.getFactionRelationIDs(online, relation)
            if (onlineFactionId != null && factionId != null && relatedFactions.contains(onlineFactionId) && onlineRelatedFactions.contains(
                    factionId
                )
            ) recipients.add(online)
        }
        return recipients
    }
}

internal class FactionsMassive : FactionsHook() {
    public override fun getFactions(): MutableCollection<String> {
        return FactionColl.get().getAll().mapTo(ArrayList<String>()) { `object` ->
            Common.stripColors(`object`.getName())
        }
    }

    public override fun getFaction(player: Player): String? {
        try {
            return MPlayer.get(player.getUniqueId()).getFactionName()
        } catch (ex: Exception) {
            return null
        }
    }

    override fun getFactionId(player: Player): String? {
        try {
            return MPlayer.get(player.getUniqueId()).getFaction().getId()
        } catch (ex: Exception) {
            return null
        }
    }

    public override fun getFaction(location: Location): String? {
        val faction: Faction = BoardColl.get().getFactionAt(PS.valueOf(location))
        if (faction != null) return faction.getName()
        return null
    }

    public override fun getFactionOwner(location: Location): String? {
        val faction: Faction = BoardColl.get().getFactionAt(PS.valueOf(location))
        if (faction != null) return if (faction.getLeader() != null) faction.getLeader().getName() else null
        return null
    }

    override fun getFactionRelationIDs(player: Player, relation: String): MutableList<String> {
        val relations: MutableList<String> = ArrayList()
        val mPlayer: MPlayer = MPlayer.get(player.getUniqueId())
        if (mPlayer == null) return relations
        val faction: Faction = mPlayer.getFaction()
        if (faction == null) return relations
        val relationWishes: MutableMap<String, Rel> = faction.getRelationWishes()
        if (relationWishes == null) return relations
        for (entry in relationWishes.entries) {
            val factionName: String = entry.key
            val factionRelation: Rel = entry.value
            if (factionName != null && factionRelation != null && factionRelation.name
                    .equals(relation, ignoreCase = true)
            ) relations.add(factionName)
        }
        return relations
    }
}

internal class FactionsUUID : FactionsHook() {
    private fun getFactionObjects(): MutableCollection<dev.kitteh.factions.Faction>? {
        try {
            val instance: Any = this.factionsInstance()
            val facs: MutableList<dev.kitteh.factions.Faction> =
                instance.javaClass.getMethod("all").invoke(instance) as MutableList<dev.kitteh.factions.Faction>
            return facs
        } catch (t: Throwable) {
            t.printStackTrace()
            return null
        }
    }

    public override fun getFactions(): MutableCollection<String> {
        val factionObjects: MutableCollection<dev.kitteh.factions.Faction>? = this.getFactionObjects()
        if (factionObjects == null) {
            return ArrayList()
        }
        return factionObjects.stream().map(dev.kitteh.factions.Faction::tag).collect(Collectors.toList())
    }

    private fun getFactionById(tag: String?): dev.kitteh.factions.Faction? {
        val factionObjects: MutableCollection<dev.kitteh.factions.Faction>? = this.getFactionObjects()
        if (factionObjects == null) return null
        for (f in factionObjects) {
            if (f.tag().equals(tag)) return f
        }
        return null
    }

    public override fun getFaction(player: Player): String? {
        try {
            val factionPlayers: Any = this.fPlayers()
            val factionPlayer: Any = factionPlayers.javaClass.getMethod("get", UUID::class.java)
                .invoke(factionPlayers, player.getUniqueId())
            val faction: Any? =
                if (factionPlayer != null) factionPlayer.javaClass.getMethod("faction").invoke(factionPlayer) else null
            val factionName: Any? =
                if (faction != null) faction.javaClass.getMethod("tag").invoke(faction) else null
            return if (factionName != null) factionName.toString() else null
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    override fun getFactionId(player: Player): String? {
        try {
            val factionPlayers: Any = this.fPlayers()
            val factionPlayer: Any = factionPlayers.javaClass.getMethod("get", UUID::class.java)
                .invoke(factionPlayers, player.getUniqueId())
            val faction: Any? =
                if (factionPlayer != null) factionPlayer.javaClass.getMethod("faction").invoke(factionPlayer) else null
            val factionId: Any? = if (faction != null) faction.javaClass.getMethod("id").invoke(faction) else null
            return if (factionId != null) factionId.toString() else null
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    public override fun getFaction(location: Location): String? {
        val faction: Any? = this.findFaction(location)
        try {
            return if (faction != null) faction.javaClass.getMethod("tag").invoke(faction).toString() else null
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    public override fun getFactionOwner(location: Location): String? {
        val faction: Any? = this.findFaction(location)
        try {
            return if (faction != null) (faction.javaClass.getMethod("admin")
                .invoke(faction) as FPlayer).name() else null
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    override fun getFactionRelationIDs(player: Player, relation: String): MutableList<String> {
        val relationList: MutableList<String> = ArrayList()
        val playerFaction: dev.kitteh.factions.Faction? = this.getFactionById(this.getFaction(player))
        if (playerFaction == null) return relationList
        val factionObjects: MutableCollection<dev.kitteh.factions.Faction>? = this.getFactionObjects()
        if (factionObjects == null) return relationList
        for (faction in factionObjects) {
            if (faction.tag().equals(playerFaction.tag())) continue
            val rel: Relation = playerFaction.relationWish(faction)
            if (rel.name.equals(relation, ignoreCase = true)) relationList.add(faction.id().toString())
        }
        return relationList
    }

    private fun findFaction(location: Location): Any? {
        val factionBoard: Class<Board> = Board::class.java
        try {
            return factionBoard.getMethod("factionAt", FLocation::class.java)
                .invoke(factionBoard.getMethod("board").invoke(null), FLocation(location))
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            return null
        }
    }

    private fun factionsInstance(): Any {
        try {
            return Class.forName("dev.kitteh.factions.Factions").getDeclaredMethod("factions").invoke(null)
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            throw FoException(ex)
        }
    }

    private fun fPlayers(): Any {
        try {
            return Class.forName("dev.kitteh.factions.FPlayers").getDeclaredMethod("fPlayers").invoke(null)
        } catch (ex: ReflectiveOperationException) {
            ex.printStackTrace()
            throw FoException(ex)
        }
    }
}

internal class McMMOHook {
    // Only display error once
    private var errorLogged: Boolean = false

    fun getActivePartyChat(player: Player): String? {
        try {
            val mcplayer: McMMOPlayer? = UserManager.getPlayer(player)
            if (mcplayer != null) {
                val party: Party? = mcplayer.getParty()
                val channelType: ChatChannel = mcplayer.getChatChannel()
                return if ((channelType === ChatChannel.PARTY || channelType === ChatChannel.PARTY_OFFICER) && party != null) party.getName() else null
            }
        } catch (throwable: Throwable) {
            if (!this.errorLogged) {
                Common.warning("Failed getting mcMMO party chat for " + player.getName() + " due to an error. Returning null." + " Ensure you have the latest mcMMO version. If so, contact the plugin authors to update the integration. Error was: " + throwable)
                this.errorLogged = true
            }
        }
        return null
    }

    fun getPartyRecipients(bukkitPlayer: Player): MutableList<Player> {
        try {
            val mcplayer: McMMOPlayer? = UserManager.getPlayer(bukkitPlayer)
            if (mcplayer != null) {
                val party: Party? = mcplayer.getParty()
                if (party != null) return party.getOnlineMembers()
            }
        } catch (throwable: Throwable) {
            if (!this.errorLogged) {
                Common.warning("Failed getting mcMMO party recipients for " + bukkitPlayer.getName() + " due to an error. Returning null." + " Ensure you have the latest mcMMO version. If so, contact the plugin authors to update the integration. Error was: " + throwable)
                this.errorLogged = true
            }
        }
        return ArrayList()
    }
}

internal class PlotSquaredHook {
    private val legacy: Boolean

    /**
     */
    init {
        val plugin: Plugin = Bukkit.getPluginManager().getPlugin("PlotSquared")
            ?: throw FoException("PlotSquared not hooked yet!")
        this.legacy = plugin.getDescription().getVersion().startsWith("3")
    }

    fun getPlotPlayers(player: Player): MutableList<Player> {
        val players: MutableList<Player> = ArrayList()
        val plotPlayerClass: Class<*> =
            ReflectionUtil.lookupClass<Any>((if (this.legacy) "com.intellectualcrafters.plot.object" else "com.plotsquared.core.player") + ".PlotPlayer")
        var wrap: Method
        try {
            wrap = plotPlayerClass.getMethod("from", Any::class.java)
        } catch (ex3: ReflectiveOperationException) {
            try {
                wrap = plotPlayerClass.getMethod("wrap", Any::class.java)
            } catch (ex2: ReflectiveOperationException) {
                try {
                    wrap = plotPlayerClass.getMethod("wrap", Player::class.java)
                } catch (ex: ReflectiveOperationException) {
                    throw FoException(
                        ex3,
                        "PlotSquared could not convert " + player.getName() + " into PlotPlayer! Is the integration outdated?"
                    )
                }
            }
        }
        val plotPlayer: Any = ReflectionUtil.invokeStatic(wrap, player)
        Valid.checkNotNull(plotPlayer, "Failed to convert player " + player.getName() + " to PlotPlayer!")
        val currentPlot: Any = ReflectionUtil.invoke("getCurrentPlot", plotPlayer)
        if (currentPlot != null) for (rawPlayerInPlot in ReflectionUtil.invoke(
            "getPlayersInPlot",
            currentPlot
        ) as Iterable<*>) {
            val playerInPlot: Any = rawPlayerInPlot ?: continue
            val id: UUID = ReflectionUtil.invoke("getUUID", playerInPlot)
            val online: Player? = Bukkit.getPlayer(id)
            if (online != null && online.isOnline()) players.add(online)
        }
        return players
    }
}

internal class CMIHook {
    fun isVanished(player: Player): Boolean {
        val user: CMIUser = this.getUser(player)
        return user != null && user.isVanished()
    }

    fun setVanished(player: Player, vanished: Boolean) {
        val user: CMIUser = this.getUser(player)
        if (user != null && user.isVanished() !== vanished) user.setVanished(false)
    }

    fun isAfk(player: Player): Boolean {
        val user: CMIUser = this.getUser(player)
        return user != null && user.isAfk()
    }

    fun isMuted(player: Player): Boolean {
        val user: CMIUser = this.getUser(player)
        try {
            return user != null && user.getMutedUntil() != 0L && user.getMutedUntil() != null && user.getMutedUntil() > System.currentTimeMillis()
        } catch (ex: Exception) {
            return false
        }
    }

    fun hasGodMode(player: Player): Boolean {
        val user: CMIUser = this.getUser(player)
        return if (user != null) user.isGod() else false
    }

    fun setGodMode(player: Player, godMode: Boolean) {
        val user: CMIUser = this.getUser(player)
        if (user != null) try {
            CMI.getInstance().getNMS().changeGodMode(player, godMode)
        } catch (tt: Throwable) {
            try {
                val setGod: Method = CMIUser::class.java.getMethod("setGod", Boolean::class.java)
                setGod.invoke(user, godMode)
            } catch (t: Throwable) {
            }
        }
        // unavailable
    }

    fun setLastTeleportLocation(player: Player, location: Location) {
        val user: CMIUser = this.getUser(player)
        try {
            user.javaClass.getMethod("setLastTeleportLocation", Location::class.java).invoke(user, location)
        } catch (t: Throwable) {
        }
        // Silently fail.
    }

    fun setIgnore(player: UUID, who: UUID, ignore: Boolean) {
        val user: CMIUser = CMI.getInstance().getPlayerManager().getUser(player)
        if (ignore) user.addIgnore(who, true /* Save now. */)
        else user.removeIgnore(who)
    }

    fun isIgnoring(player: UUID, who: UUID): Boolean {
        try {
            val user: CMIUser = CMI.getInstance().getPlayerManager().getUser(player)
            return user.isIgnoring(who)
        } catch (ex: NullPointerException) {
            return false
        }
    }

    fun getNick(player: Player): String? {
        val user: CMIUser = this.getUser(player)
        val nick: String? = if (user == null) null else user.getNickName()
        return if (nick == null || "".equals(nick)) null else nick
    }

    fun getNick(playerName: String): String? {
        val user: CMIUser = this.getUser(playerName)
        val nick: String? = if (user == null) null else user.getNickName()
        return if (nick == null || "".equals(nick)) null else nick
    }

    fun setNick(uniqueId: UUID, nick: String) {
        val user: CMIUser = this.getUser(uniqueId)
        val tabManager: TabListManager = CMI.getInstance().getTabListManager()
        if (user != null) {
            val isEmpty: Boolean = nick == null || Common.stripColors(nick).replace(" ", "").isEmpty()
            user.setNickName(if (isEmpty) null else Common.colorize(nick), true)
            user.updateDisplayName()
            if (tabManager.isUpdatesOnNickChange()) tabManager.updateTabList(3)
        }
    }

    fun getNameFromNick(nick: String): String {
        for (user in CMI.getInstance().getPlayerManager().getAllUsers()
            .values) if (user != null && user.getNickName() != null && Valid.colorlessEquals(
                user.getNickName(),
                nick
            )
        ) return Common.getOrDefault(user.getName(), nick)
        return nick
    }

    private fun getUser(player: Player): CMIUser {
        return CMI.getInstance().getPlayerManager().getUser(player)
    }

    private fun getUser(uniqueId: UUID): CMIUser {
        return CMI.getInstance().getPlayerManager().getUser(uniqueId)
    }

    private fun getUser(name: String): CMIUser {
        return CMI.getInstance().getPlayerManager().getUser(name)
    }
}

internal class CitizensHook {
    fun isNPC(entity: Entity): Boolean {
        try {
            val reg: NPCRegistry = CitizensAPI.getNPCRegistry()
            return if (reg != null) reg.isNPC(entity) else false
        } catch (err: NoClassDefFoundError) {
            Common.logTimed(
                60 * 30,
                "Unable to check if " + entity + " is Citizens NPC, got " + err + ". This error only shows once per 30min."
            )
            return false
        }
    }

    fun getNPCTarget(entity: Entity): Entity? {
        val npc: NPC = CitizensAPI.getNPCRegistry().getNPC(entity)
        if (npc != null) {
            val target: EntityTarget = npc.getNavigator().getEntityTarget()
            if (target != null) return target.getTarget()
        }
        return null
    }
}

internal class DiscordSRVHook {
    fun getChannels(): MutableSet<String> {
        return DiscordSRV.getPlugin().getChannels().keys
    }

    fun sendMessage(channel: String, message: String): Boolean {
        return this.sendMessage(null, channel, message)
    }

    fun sendMessage(sender: CommandSender?, channel: String, message: String): Boolean {
        val textChannel: TextChannel = DiscordSRV.getPlugin().getDestinationTextChannelForGameChannelName(channel)
        // The channel is not configured in the config.yml of Discord,
        // so we can ignore it.
        if (textChannel == null) {
            Debugger.debug(
                "discord",
                "[MC->Discord] Could not find Discord channel \'" + channel + "\'. Available: " + this.getChannels()
                    .joinToString(", ") + ". Not sending: " + message
            )
            return false
        }
        if (sender is Player) {
            Debugger.debug(
                "discord",
                "[MC->Discord] " + sender.getName() + " send message to \'" + channel + "\' channel. Message: \'" + message + "\'"
            )
            val instance: DiscordSRV = JavaPlugin.getPlugin(DiscordSRV::class.java)
            // Dirty: We have to temporarily set a configuration value in
            // DiscordSRV to enable the processChatMessage method to function.
            val key: String = "DiscordChatChannelMinecraftToDiscord"
            val runtimeValues: MutableMap<String, Any> =
                ReflectionUtil.getFieldContent(DiscordSRV.config(), "runtimeValues")
            val oldValue: Any? = runtimeValues.get(key)
            runtimeValues.put(key, true)
            try {
                instance.processChatMessage(sender as Player, message, channel, false)
            } finally {
                if (oldValue == null) runtimeValues.remove(key)
                else runtimeValues.put(key, oldValue)
            }
        } else {
            Debugger.debug(
                "discord",
                "[MC->Discord] " + (if (sender == null) "No sender " else sender.getName() + " (generic)") + "sent message to \'" + channel + "\' channel. Message: \'" + message + "\'"
            )
            DiscordUtil.sendMessage(textChannel, message)
        }
        return true
    }
}

internal class BanManagerHook {
    /*
	 * Return true if the given player is muted.
	 */
    fun isMuted(player: Player): Boolean {
        try {
            val api: Class<*> = ReflectionUtil.lookupClass<Any>("me.confuser.banmanager.common.api.BmAPI")
            val isMuted: Method? = ReflectionUtil.getMethod(api, "isMuted", UUID::class.java)
            return ReflectionUtil.invokeStatic<Boolean>(isMuted!!, player.getUniqueId())
        } catch (t: Throwable) {
            if (!t.toString()
                    .contains("Could not find class")
            ) Common.log("Unable to check if " + player.getName() + " is muted at BanManager. Is the API hook outdated? Got: " + t)
            return false
        }
    }
}

internal class BentoBoxHook {
    fun getIslandVisitors(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.VISITOR_RANK)
    }

    fun getIslandCoops(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.COOP_RANK)
    }

    fun getIslandTrustees(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.TRUSTED_RANK)
    }

    fun getIslandMembers(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.MEMBER_RANK)
    }

    fun getIslandSubOwners(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.SUB_OWNER_RANK)
    }

    fun getIslandOwners(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.OWNER_RANK)
    }

    fun getIslandMods(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.MOD_RANK)
    }

    fun getIslandAdmins(player: Player): MutableSet<UUID> {
        return this.getIslandUsers(player, RanksManager.ADMIN_RANK)
    }

    private fun getIslandUsers(player: Player, rank: Int): MutableSet<UUID> {
        val manager: IslandsManager = BentoBox.getInstance().getIslands()
        val maybeIsland: Optional<Island> = manager.getIslandAt(player.getLocation())
        if (maybeIsland.isPresent()) {
            val island: Island = maybeIsland.get()
            return island.getMemberSet(rank)
        } else {
            val uniqueId: UUID = player.getUniqueId()
            for (world in Bukkit.getWorlds()) {
                try {
                    val island: Island? = manager.getIsland(world, uniqueId)
                    if (island != null) return island.getMemberSet(rank)
                } catch (t: Throwable) {
                }
            }
        }
        return HashSet()
    }
}

internal class BossHook {
    /*
	 * Return the Boss name if the given player is a Boss or null
	 */
    fun getBossName(entity: Entity): String? {
        try {
            val api: Class<*> = ReflectionUtil.lookupClass<Any>("org.mineacademy.boss.api.BossAPI")
            val getBoss: Method = ReflectionUtil.getMethod(api, "getBoss", Entity::class.java)
                ?: throw FoException("Failed to look up BossAPI#getBoss")
            val boss: Any? = ReflectionUtil.invokeStatic<Any?>(getBoss, entity)
            if (boss != null) {
                val getName: Method = ReflectionUtil.getMethod(boss.javaClass, "getName")
                    ?: throw FoException("Failed to look up Boss#getName")
                return ReflectionUtil.invoke(getName, boss)
            }
        } catch (t: Throwable) {
            Common.log("Unable to check if " + entity + " is a Boss. Is the API hook outdated? Got: " + t)
        }
        return null
    }
}

internal class MythicMobsHook {
    private var legacyVersion: Boolean? = null

    init {
        val mythicMobs: Plugin = Bukkit.getPluginManager().getPlugin("MythicMobs")!!
        val version: String = mythicMobs.getDescription().getVersion()
        if (version.startsWith("4.")) this.legacyVersion = true
        else if (version.startsWith("5.")) this.legacyVersion = false
        else Common.warning("Skipping hooking into unsupported MythicMob version " + version + "! Only 4.X.X and 5.X.X are supported.")
    }

    /*
	 * Attempt to return a MythicMob name from the given entity,
	 * or null if the entity is not a MythicMob.
	 */
    fun getBossName(entity: Entity): String? {
        val legacyVersion = this.legacyVersion ?: return null
        if (legacyVersion) return this.getBossNameV4(entity)
        return this.getBossNameV5Direct(entity)
    }

    private fun getBossNameV4(entity: Entity): String {
        try {
            val mythicMobs: Class<*> = ReflectionUtil.lookupClass<Any>("io.lumine.xikage.mythicmobs.MythicMobs")
            val instance: Any = ReflectionUtil.invokeStatic(mythicMobs, "inst")
            val mobManager: Any = ReflectionUtil.invoke("getMobManager", instance)
            val getActiveMob: Method = ReflectionUtil.getMethod(mobManager.javaClass, "getActiveMob", UUID::class.java)
                ?: throw FoException("Failed to look up MobManager#getActiveMob")
            val activeMob: Optional<Any>? = ReflectionUtil.invoke(
                getActiveMob,
                mobManager,
                entity.getUniqueId()
            )
            val mob: Any? = if (activeMob != null && activeMob.isPresent()) activeMob.get() else null
            if (mob != null) {
                val mythicEntity: Any = ReflectionUtil.invoke("getEntity", mob)
                if (mythicEntity != null) return ReflectionUtil.invoke("getName", mythicEntity) as String
            }
        } catch (ex: NoSuchElementException) {
        }
        return Remain.getName(entity)
    }

    private fun getBossNameV5Direct(entity: Entity): String {
        val ourUniqueId: UUID = entity.getUniqueId()
        val mobManager: MobManager = MythicProvider.get().getMobManager()
        for (mob in mobManager.getActiveMobs()) {
            if (ourUniqueId.equals(mob.getUniqueId())) return mob.getName()
        }
        /*try {
			final Object mythicPlugin = ReflectionUtil.invokeStatic(ReflectionUtil.lookupClass("io.lumine.mythic.api.MythicProvider"), "get");
			final Object mobManager = ReflectionUtil.invoke("getMobManager", mythicPlugin);
		
			final Method getActiveMobsMethod = ReflectionUtil.getMethod(mobManager.javaClass, "getActiveMobs");
			final Collection<?> activeMobs = ReflectionUtil.invoke(getActiveMobsMethod, mobManager);
		
			for (final Object mob : activeMobs) {
				final UUID uniqueId = ReflectionUtil.invoke("getUniqueId", mob);
		
				if (uniqueId.equals(entity.getUniqueId()))
					return ReflectionUtil.invoke("getName", mob);
			}
		
		} catch (Throwable t) {
			Common.error(t, "MythicMobs integration failed getting mob name, contact plugin developer to update the integration!");
		}*/
        return Remain.getName(entity)
    }
}

internal class LandsHook {
    private val landsClass: Any
    private val getArea: Method?
    private val getLand: Method?
    private val getName: Method?

    init {
        val lands: Class<*> = ReflectionUtil.lookupClass<Any>("me.angeschossen.lands.api.LandsIntegration")
        val area: Class<*> = ReflectionUtil.lookupClass<Any>("me.angeschossen.lands.api.land.Area")
        val land: Class<*> = ReflectionUtil.lookupClass<Any>("me.angeschossen.lands.api.land.Land")
        val of: Method? = ReflectionUtil.getMethod(lands, "of", Plugin::class.java)
        this.landsClass = ReflectionUtil.invokeStatic<Any>(of!!, SimplePlugin.getInstance())
        this.getArea = ReflectionUtil.getMethod(lands, "getArea", Location::class.java)
        this.getLand = ReflectionUtil.getMethod(area, "getLand")
        this.getName = ReflectionUtil.getMethod(land, "getName")
    }

    fun getLandPlayers(sender: Player): MutableCollection<Player> {
        val playersAtLocation: MutableList<Player> = ArrayList()
        val senderArea: Any = ReflectionUtil.invoke(this.getArea!!, this.landsClass, sender.getLocation())
        val senderLand: Any? = if (senderArea != null) ReflectionUtil.invoke(this.getLand!!, senderArea) else null
        val senderInWilderness: Boolean = senderLand == null
        val senderLandName: String =
            if (senderLand == null) "" else ReflectionUtil.invoke(this.getName!!, senderLand)
        for (recipient in Remain.getOnlinePlayers()) {
            val recipientArea: Any = ReflectionUtil.invoke(this.getArea!!, this.landsClass, recipient.getLocation())
            val recipientLand: Any? =
                if (recipientArea != null) ReflectionUtil.invoke(this.getLand!!, recipientArea) else null
            val recipientInWilderness: Boolean = recipientLand == null
            // Both in wilderness
            if (recipientInWilderness && senderInWilderness) playersAtLocation.add(recipient)
            // Other player in land
            if (senderLand == null) continue
            if (recipientLand != null) {
                val recipientLandName: Any? = ReflectionUtil.invoke(this.getName!!, recipientLand)
                if (recipientLandName != null && recipientLandName.equals(senderLandName)) playersAtLocation.add(recipient)
            }
        }
        return playersAtLocation
    }
}

internal class LiteBansHook {
    /*
	 * Return true if the given player is muted.
	 */
    fun isMuted(player: Player): Boolean {
        return false // Problematic, we're investigating this.
        /*try {
			final Class<?> api = ReflectionUtil.lookupClass("litebans.api.Database");
			final Object instance = ReflectionUtil.invokeStatic(api, "get");
		
			return ReflectionUtil.invoke("isPlayerMuted", instance, player.getUniqueId());
		
		} catch (final Throwable t) {
			if (!t.toString().contains("Could not find class")) {
				Common.log("Unable to check if " + player.getName() + " is muted at LiteBans. Is the API hook outdated? See console error:");
		
				t.printStackTrace();
			}
		
			return false;
		}*/
    }
}

internal class ItemsAdderHook {
    private var itemsAdder: Class<*>? = null
    private var replaceFontImagesString: Method? = null
    private var replaceFontImagesStringNoPlayer: Method? = null
    private var failed: Boolean = false

    fun replaceFontImagesLegacy(player: Player?, messageOrComponent: String): String {
        if (this.replaceFontImagesString == null && !this.failed) {
            try {
                this.itemsAdder = ReflectionUtil.lookupClass<Any>("dev.lone.itemsadder.api.FontImages.FontImageWrapper")
                this.replaceFontImagesString = ReflectionUtil.getMethod(
                    this.itemsAdder!!,
                    "replaceFontImages",
                    Permissible::class.java,
                    String::class.java
                )
                this.replaceFontImagesStringNoPlayer =
                    ReflectionUtil.getMethod(this.itemsAdder!!, "replaceFontImages", String::class.java)
            } catch (original: Throwable) {
                try {
                    this.replaceFontImagesString = ReflectionUtil.getMethod(
                        this.itemsAdder!!,
                        "replaceFontImages",
                        Player::class.java,
                        String::class.java
                    )
                    this.replaceFontImagesStringNoPlayer =
                        ReflectionUtil.getMethod(this.itemsAdder!!, "replaceFontImages", String::class.java)
                } catch (tt: Throwable) {
                    Common.warning("Unable to resolve ItemsAdder API. The plugin will continue to function, but no font images will be replaced. Is the integration outdated?")
                    original.printStackTrace()
                    this.failed = true
                }
            }
        }
        if (this.failed) return messageOrComponent
        if (player == null) {
            val method = this.replaceFontImagesStringNoPlayer
            if (method != null) {
                val message: String = messageOrComponent
                val result: String =
                    ReflectionUtil.invokeStatic<Any?>(method, message) as String
                return result
            }
        } else {
            val method = this.replaceFontImagesString
            if (method != null) {
                val message: String = messageOrComponent
                val result: String =
                    ReflectionUtil.invokeStatic<Any?>(method, player, message) as String
                return result
            }
        }
        // Fallback to original message or component if replacement fails
        return messageOrComponent
    }
}
