/**
 * (c) 2013 - 2019 - 保留所有权利。
 *
 * 原作者: @kangarko ©mineacademy.org
 */
package top.brmc.devlib.plugin

import java.io.File
import java.util.ArrayList
import java.util.HashSet
import java.util.Objects
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.PluginCommand
import org.bukkit.configuration.InvalidConfigurationException
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.plugin.messaging.Messenger
import top.brmc.devlib.Common
import top.brmc.devlib.FileUtil
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.annotation.AutoRegister
import top.brmc.devlib.bungee.BungeeListener
import top.brmc.devlib.command.SimpleCommand
import top.brmc.devlib.command.SimpleCommandGroup
import top.brmc.devlib.command.SimpleSubCommand
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.event.SimpleListener
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.Menu
import top.brmc.devlib.menu.MenuListener
import top.brmc.devlib.menu.tool.ToolsListener
import top.brmc.devlib.metrics.Metrics
import top.brmc.devlib.model.DiscordListener
import top.brmc.devlib.model.FolderWatcher
import top.brmc.devlib.model.HookManager
import top.brmc.devlib.model.SimpleHologram
import top.brmc.devlib.model.SimpleScoreboard
import top.brmc.devlib.model.SpigotUpdater
import top.brmc.devlib.region.DiskRegion
import top.brmc.devlib.remain.CompMetadata
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.FileConfig
import top.brmc.devlib.settings.Lang
import top.brmc.devlib.settings.SimpleLocalization
import top.brmc.devlib.settings.SimpleSettings
import top.brmc.devlib.visual.BlockVisualizer
import top.brmc.devlib.BungeeUtil
import top.brmc.devlib.command.RegionCommand
import top.brmc.devlib.menu.tool.Tool

/**
 * 表示一个使用增强库功能的基础 Java 插件，
 * 同时实现了监听器以便于使用
 */
abstract class SimplePlugin : JavaPlugin(), Listener {
    // ----------------------------------------------------------------------------------------
    // Instance specific
    // ----------------------------------------------------------------------------------------
    /**
     * 为方便起见，可以在此设置事件监听器和定时任务，
     * 以便在重载时自动停止/注销它们
     */
    private val reloadables: Reloadables = Reloadables()

    /**
     * 内部标记，表示我们是否正在调用 [onReloadablesStart]
     * 代码块。在此代码块期间，我们使用 [reloadables] 进行注册
     */
    private var startingReloadables: Boolean = false

    /**
     * 内部布尔值，表示是否可以继续加载插件。
     */
    private val canLoad: Boolean = true

    /**
     * 临时主命令，由我们自动设置到
     * [setMainCommand] 中。
     */
    private var mainCommand: SimpleCommandGroup? = null

    /**
     * 临时 bungee 监听器，参见 [setBungeeCord]，
     * 由我们自动设置。
     */
    private var bungeeListener: BungeeListener? = null

    override fun onLoad() {
        MinecraftVersion.parseAndSet(Bukkit.getBukkitVersion())
        // Set the instance
        try {
            getInstance()
        } catch (ex: Throwable) {
            if (MinecraftVersion.olderThan(V.v1_7)) instance =
                this // Workaround
            else throw ex
        }
        // Cache results for best performance
        version =
            getInstance().getDescription().getVersion()
        named =
            getInstance().getDataFolder().getName()
        source =
            getInstance().getFile()
        data =
            getInstance().getDataFolder()
        this.loadLibraries()
        // Load libraries where Spigot does not do this automatically
        if (!ReflectionUtil.isClassAvailable("net.md_5.bungee.api.ChatColor") || !ReflectionUtil.isClassAvailable("com.google.gson.Gson")) {
            this.getLogger().severe("Fatal: The required Gson and BungeeCord chat libraries are missing.")
            this.getLogger().severe("Please download BungeeChatAPI and install it as a plugin from:")
            this.getLogger().severe("https://bitbucket.org/kangarko/bungeechatapi/downloads/")
            this.getLogger().severe("")
            this.getLogger().severe("The plugin is now disabled.")
            this.getServer().getPluginManager().disablePlugin(this)
            throw FoException("Missing libraries, see above for instructions.")
        }
        try {
            Player::class.java.getMethod("spigot")
        } catch (ex: NoSuchMethodException) {
            throw FoException("CraftBukkt is unsupported! Please use Spigot or Paper to run " + this.getName())
        } catch (ex: SecurityException) {
            throw FoException("CraftBukkt is unsupported! Please use Spigot or Paper to run " + this.getName())
        }
        // Call parent
        this.onPluginLoad()
    }

    /*
	 * Loads libraries from plugin.yml or from getLibraries()
	 */
    private fun loadLibraries() {
        val javaVersion: Int = getJavaVersion()
        val libraries: MutableList<Library> = ArrayList()
        // Force add md_5 bungee chat since it's needed
        if (!ReflectionUtil.isClassAvailable("net.md_5.bungee.api.ChatColor")) libraries.add(
            Library.fromMavenRepo(
                "net.md-5",
                "bungeecord-chat",
                "1.16-R0.4"
            )
        )
        if (MinecraftVersion.olderThan(V.v1_16)) {
            val pluginFile: YamlConfiguration = YamlConfiguration()
            // We have to load it using the legacy way for ancient MC versions
            try {
                val pluginYmlLines: MutableList<String>? = FileUtil.getInternalFileContent("plugin.yml")
                pluginFile.loadFromString(pluginYmlLines!!.joinToString("\n"))
            } catch (t: Throwable) {
                throw RuntimeException(t)
            }
            for (libraryPath in pluginFile.getStringList("legacy-libraries")) {
                if (javaVersion < 15 && libraryPath.contains("org.openjdk.nashorn:nashorn-core")) continue
                val library: Library = Library.fromMavenRepo(libraryPath)
                libraries.add(library)
            }
            // Load normally
            if (!libraries.isEmpty() && javaVersion >= 9) {
            } else  // Unsupported > upstream should shade libraries manually
                for (library in libraries) library.load()
        }
        // Always load user-defined libraries
        val manualLibraries: MutableList<Library> = this.getLibraries()
        // But only on Java 8 (for now)
        if (!manualLibraries.isEmpty() && javaVersion > 8) Common.warning("The getLibraries() feature only supports Java 8 for now and does not work on Java " + javaVersion + ". To load the following libraries, " + "install Java 8 or upgrade to Minecraft 16 where you use the \'libraries\' feature of plugin.yml to load. Skipping loading: " + manualLibraries)
        else methodLibraryLoader@ for (library in manualLibraries) {
            // Detect conflicts
            for (otherLibrary in libraries) if (library.getArtifactId()
                    .equals(otherLibrary.getArtifactId()) && library.getGroupId().equals(otherLibrary.getGroupId())
            ) {
                Common.warning("Detected library conflict: \'" + library.getGroupId() + "." + library.getArtifactId() + "\' is defined both in getLibraries() and plugin.yml! " + "We\'ll prefer the version from plugin.yml, if you want to use the one from getLibraries() then remove it from your plugin.yml file.")
                continue@methodLibraryLoader
            }
            library.load()
        }
    }

    /**
     * 要自动下载并加载的库列表。
     *
     * **目前需要 JAVA 8**
     *
     * @return
     */
    @Deprecated(
        """需要 Java 8，因此仅适用于安装了该 Java 版本的 Minecraft 1.16 或更低版本
	  """
    )
    protected open fun getLibraries(): MutableList<Library> {
        return ArrayList()
    }

    override fun onEnable() {
        // Disabled upstream
        if (!this.canLoad) {
            this.getLogger().severe("Not loading, the plugin is disabled (look for console errors above)")
            return
        }
        // Solve reloading issues with PlugMan
        for (element in Throwable().getStackTrace()) if (element.toString()
                .contains("com.rylinaux.plugman.util.PluginUtil.load")
        ) {
            Common.warning("Detected PlugMan reload, which is poorly designed. " + "It causes Bukkit not able to get our plugin from a static initializer." + " It may or may not run. Use our own reload command or do a clean restart!")
            break
        }
        // Check if PluginDevLib is correctly moved
        this.checkShading()
        if (!this.isEnabled()) return
        // Before all, check if necessary libraries and the minimum required MC version
        if (!this.checkServerVersions0()) {
            this.setEnabled(false)
            return
        }
        // Load debug mode early
        Debugger.detectDebugMode()
        // Print startup logo early before onPluginPreStart
        // Disable logging prefix if logo is set
        val startupLogo: Array<String>? = this.getStartupLogo()
        if (startupLogo != null) {
            val oldLogPrefix: String = Common.getLogPrefix()
            Common.setLogPrefix("")
            Common.log(*startupLogo)
            Common.setLogPrefix(oldLogPrefix)
        }
        // Load our dependency system
        try {
            HookManager.loadDependencies()
        } catch (throwable: Throwable) {
            Common.throwError(throwable, "Error while loading " + this.getDataFolder().getName() + " dependencies!")
        }
        // Return if plugin pre start indicated a fatal problem
        if (!this.isEnabled()) return
        try {
            // --------------------------------------------
            // Call the main start method
            // --------------------------------------------
            this.registerInitBungee(BungeeListener.DEFAULT_CHANNEL)
            // Hide plugin name before console messages
            val oldLogPrefix: String = Common.getLogPrefix()
            Common.setLogPrefix("")
            this.startingReloadables = true
            try {
                AutoRegisterScanner.scanAndRegister()
            } catch (t: Throwable) {
                Remain.sneaky(t)
                return
            }
            if (CompMetadata.isLegacy() && CompMetadata.ENABLE_LEGACY_FILE_STORAGE) this.registerEvents(CompMetadata.MetadataFile.getInstance())
            if (this.areRegionsEnabled()) DiskRegion.loadRegions()
            this.onReloadablesStart()
            this.startingReloadables = false
            this.onPluginStart()
            // --------------------------------------------
            if (Remain.isEnchantRegistryUnfrozen()) Remain.freezeEnchantRegistry()
            // Return if plugin start indicated a fatal problem
            if (!this.isEnabled()) return
            // Start update check
            val updateCheck: SpigotUpdater? = this.getUpdateCheck()
            if (updateCheck != null) updateCheck.run()
            // Register our listeners
            this.registerEvents(this)
            this.registerEvents(PluginDevLibListener())
            if (this.areMenusEnabled()) this.registerEvents(MenuListener())
            if (this.areToolsEnabled()) this.registerEvents(ToolsListener())
            // Register DiscordSRV listener
            if (HookManager.isDiscordSRVLoaded()) {
                val discord: DiscordListener.DiscordListenerImpl = DiscordListener.DiscordListenerImpl.getInstance()
                discord.resubscribe()
                discord.registerHook()
                this.reloadables.registerEvents(DiscordListener.DiscordListenerImpl.getInstance())
            }
            // Finish off by starting metrics (currently bStats)
            if (this.getMetricsPluginId() != -1) Metrics(this.getMetricsPluginId())
            // Set the logging and tell prefix
            Common.setTellPrefix(SimpleSettings.PLUGIN_PREFIX)
            // Finally, place plugin name before console messages after plugin has (re)loaded
            Common.runLater({ Common.setLogPrefix(oldLogPrefix) })
        } catch (t: Throwable) {
            this.displayError0(t)
        }
    }

    /**
     * 将一个简单 bungee 类注册为自定义 bungeecord 监听器。
     *
     * 如果那里只有一个带 getter 的字段，请不要使用此方法，我们已经会自动注册它；
     * 此方法用于存在多个字段、需要注册多个频道的情况。
     * 此时只需在 onReloadablesStart 方法中调用此方法并传入该字段即可。
     */
    fun registerBungeeCord(bungee: BungeeListener) {
        if (bungee == null) {
            throw NullPointerException("bungee is marked non-null but is null")
        }
        /*final String channelName = bungee.getChannel();
		final Messenger messenger = this.getServer().getMessenger();

		if (!messenger.isIncomingChannelRegistered(this, channelName))
			messenger.registerIncomingPluginChannel(this, channelName, BungeeListener.BungeeListenerImpl.getInstance());

		if (!messenger.isOutgoingChannelRegistered(this, channelName))
			messenger.registerOutgoingPluginChannel(this, channelName);*/
        this.reloadables.registerEvents(bungee)
    }

    /**
     * 检查 PluginDevLib 是否被正确 shade 的一种取巧方式
     */
    private fun checkShading() {
        try {
            throw ShadingException()
        } catch (t: Throwable) {
        }
    }


    /**
     * 用于检查 [SimplePlugin] 的实例是否因某种原因与此类的实例不匹配的异常，
     * 这很可能是由于错误的重新打包或根本没有重新打包造成的
     * （两个都使用 PluginDevLib 的插件，必须为各自的 PluginDevLib 版本
     * 使用不同的包名）。
     *
     * 也可能是 PlugMan 导致的，对此我们毫不留情。
     */
    private inner class ShadingException : Throwable() {
        init {
            if (!getNamed()
                    .equals(this@SimplePlugin.getDescription().getName())
            ) {
                Bukkit.getLogger().severe("We have a class path problem in the PluginDevLib library")
                Bukkit.getLogger()
                    .severe("preventing " + this@SimplePlugin.getDescription().getName() + " from loading correctly!")
                Bukkit.getLogger().severe("")
                Bukkit.getLogger().severe("This is likely caused by two plugins having the")
                Bukkit.getLogger().severe("same PluginDevLib library paths - make sure you")
                Bukkit.getLogger().severe("relocale the package! If you are testing using")
                Bukkit.getLogger().severe("Ant, only test one plugin at the time.")
                Bukkit.getLogger().severe("")
                Bukkit.getLogger().severe("Possible cause: " + getNamed())
                Bukkit.getLogger().severe(
                    "PluginDevLib package: " + SimplePlugin::class.java.getPackage().getName()
                )
                throw FoException("Shading exception, see above for details.")
            }
        }

        private val serialVersionUID: Long = 1L
    }

    /**
     * 检查是否安装了所需的最低 MC 版本
     *
     * @return
     */
    private fun checkServerVersions0(): Boolean {
        // Call the static block to test compatibility early
        MinecraftVersion.getCurrent()
        // Check min version
        val minimumVersion: V? = this.getMinimumVersion()
        if (minimumVersion != null && MinecraftVersion.olderThan(minimumVersion)) {
            Common.logFramed(
                false,
                this.getDataFolder().getName() + " requires Minecraft " + minimumVersion + " or newer to run.",
                "Please upgrade your server."
            )
            return false
        }
        // Check max version
        val maximumVersion: V? = this.getMaximumVersion()
        if (maximumVersion != null && MinecraftVersion.newerThan(maximumVersion)) {
            Common.logFramed(
                false,
                this.getDataFolder().getName() + " requires Minecraft " + maximumVersion + " or older to run.",
                "Please downgrade your server or",
                "wait for the new version."
            )
            return false
        }
        return true
    }

    /**
     * 处理各种启动问题
     *
     * @param throwable
     */
    protected fun displayError0(throwable: Throwable) {
        var throwable: Throwable = throwable
        Debugger.printStackTrace(throwable)
        Common.log(
            "&4    ___                  _ ",
            "&4   / _ \\  ___  _ __  ___| |",
            "&4  | | | |/ _ \\| \'_ \\/ __| |",
            "&4  | |_| | (_) | |_) \\__ \\_|",
            "&4   \\___/ \\___/| .__/|___(_)",
            "&4             |_|          ",
            "&4!-----------------------------------------------------!",
            " &cError loading " + this.getDescription().getName() + " v" + this.getDescription()
                .getVersion() + ", plugin is disabled!",
            " &cRunning on " + Bukkit.getBukkitVersion() + " & Java " + System.getProperty("java.version"),
            "&4!-----------------------------------------------------!"
        )
        if (throwable is InvalidConfigurationException) {
            Common.log(" &cSeems like your config is not a valid YAML.")
            Common.log(" &cUse online services like")
            Common.log(" &chttp://yaml-online-parser.appspot.com/")
            Common.log(" &cto check for syntax errors!")
        } else if (throwable is UnsupportedOperationException || throwable.cause != null && throwable.cause is UnsupportedOperationException) if (this.getServer()
                .getBukkitVersion().startsWith("1.2.5")
        ) Common.log(" &cSorry but Minecraft 1.2.5 is no longer supported!")
        else {
            Common.log(" &cUnable to setup reflection!")
            Common.log(" &cYour server is either too old or")
            Common.log(" &cthe plugin broke on the new version :(")
        }
        run {
            while (throwable.cause != null) throwable = throwable.cause!!
            var error: String = "Unable to get the error message, search above."
            val errorText: String? = throwable.message
            if (errorText != null && !errorText.isEmpty() && !errorText.equals("null")) error = errorText
            Common.log(" &cError: " + error)
        }
        Common.log("&4!-----------------------------------------------------!")
        this.getPluginLoader().disablePlugin(this)
    }

    // ----------------------------------------------------------------------------------------
    // Shutdown
    // ----------------------------------------------------------------------------------------
    override fun onDisable() {
        try {
            this.onPluginStop()
        } catch (t: Throwable) {
            Common.log(
                "&cPlugin might not shut down property. Got " + t.javaClass.getSimpleName() + ": " + t.message
            )
        }
        if (CompMetadata.isLegacy() && CompMetadata.ENABLE_LEGACY_FILE_STORAGE) CompMetadata.MetadataFile.getInstance()
            .save()
        this.unregisterReloadables()
        try {
            for (online in Remain.getOnlinePlayers()) SimpleScoreboard.clearBoardsFor(online)
        } catch (t: Throwable) {
            Common.log("Error clearing scoreboards for players..")
            t.printStackTrace()
        }
        try {
            for (online in Remain.getOnlinePlayers()) {
                val menu: Menu? = Menu.getMenu(online)
                if (menu != null) online.closeInventory()
            }
        } catch (t: Throwable) {
            Common.log("Error closing menu inventories for players..")
            t.printStackTrace()
        }
        if (this.areRegionsEnabled()) for (region in DiskRegion.getRegions()) try {
            region.save()
        } catch (t: Throwable) {
            Common.log("Error saving region " + region.getName() + "...")
            t.printStackTrace()
        }
        Objects.requireNonNull(
            instance,
            "Instance of " + this.getDataFolder().getName() + " already nulled!"
        )
        instance = null
    }

    // ----------------------------------------------------------------------------------------
    // Delegate methods
    // ----------------------------------------------------------------------------------------
    /**
     * 在插件启动之前调用，参见 [JavaPlugin.onLoad]
     */
    protected open fun onPluginLoad() {
    }

    /**
     * 主加载方法，在准备好加载时调用
     */
    protected abstract fun onPluginStart()

    /**
     * 即将关闭时调用的主方法
     */
    protected open fun onPluginStop() {
    }

    /**
     * 在设置重载之前调用。
     */
    protected open fun onPluginPreReload() {
    }

    /**
     * 在设置重载之后调用。
     */
    protected open fun onPluginReload() {
    }

    /**
     * 在此注册你的命令、事件、任务和文件。
     *
     * 在启动插件、执行 /reload 或调用 [reload]
     * 方法时都会调用此方法。
     */
    protected open fun onReloadablesStart() {
    }

    // ----------------------------------------------------------------------------------------
    // Reload
    // ----------------------------------------------------------------------------------------
    /**
     * 尝试重载插件
     */
    fun reload() {
        val oldLogPrefix: String = Common.getLogPrefix()
        Common.setLogPrefix("")
        reloading = true
        try {
            Debugger.detectDebugMode()
            if (CompMetadata.isLegacy() && CompMetadata.ENABLE_LEGACY_FILE_STORAGE) CompMetadata.MetadataFile.getInstance()
                .save()
            this.unregisterReloadables()
            this.registerInitBungee(BungeeListener.DEFAULT_CHANNEL)
            // Load our dependency system
            try {
                HookManager.loadDependencies()
            } catch (throwable: Throwable) {
                Common.throwError(throwable, "Error while loading " + this.getDataFolder().getName() + " dependencies!")
            }
            this.onPluginPreReload()
            this.reloadables.reload()
            SimpleHologram.onReload()
            this.startingReloadables = true
            // Register classes
            AutoRegisterScanner.scanAndRegister()
            this.onPluginReload()
            // Something went wrong in the reload pipeline
            if (!this.isEnabled()) {
                this.startingReloadables = false
                return
            }
            // Register prefix after
            Common.setTellPrefix(SimpleSettings.PLUGIN_PREFIX)
            Lang.reloadLang()
            Lang.loadPrefixes()
            if (this.areRegionsEnabled()) DiskRegion.loadRegions()
            this.onReloadablesStart()
            this.startingReloadables = false
            if (HookManager.isDiscordSRVLoaded()) {
                DiscordListener.DiscordListenerImpl.getInstance().resubscribe()
                this.reloadables.registerEvents(DiscordListener.DiscordListenerImpl.getInstance())
            }
            if (CompMetadata.isLegacy() && CompMetadata.ENABLE_LEGACY_FILE_STORAGE) this.registerEvents(CompMetadata.MetadataFile.getInstance())
        } catch (t: Throwable) {
            Common.throwError(
                t,
                "Error reloading " + this.getDataFolder()
                    .getName() + " " + getVersion()
            )
        } finally {
            Common.setLogPrefix(oldLogPrefix)
            reloading = false
        }
    }

    private fun registerInitBungee(channelName: String) {
        val messenger: Messenger = this.getServer().getMessenger()
        // Always make the main channel available
        if (!messenger.isIncomingChannelRegistered(this, channelName)) messenger.registerIncomingPluginChannel(
            this,
            channelName,
            BungeeListener.BungeeListenerImpl.getInstance()
        )
        if (!messenger.isOutgoingChannelRegistered(this, channelName)) messenger.registerOutgoingPluginChannel(
            this,
            channelName
        )
    }

    private fun unregisterReloadables() {
        SimpleSettings.resetSettingsCall()
        SimpleLocalization.resetLocalizationCall()
        BlockVisualizer.stopAll()
        FolderWatcher.stopThreads()
        FileConfig.clearLoadedSections()
        try {
            if (HookManager.isDiscordSRVLoaded()) DiscordListener.clearRegisteredListeners()
        } catch (ex: NoClassDefFoundError) {
        }
        try {
            HookManager.unloadDependencies(this)
        } catch (ex: NoClassDefFoundError) {
        }
        this.getServer().getMessenger().unregisterIncomingPluginChannel(this)
        this.getServer().getMessenger().unregisterOutgoingPluginChannel(this)
        Common.cancelTasks()
        this.mainCommand = null
    }

    // ----------------------------------------------------------------------------------------
    // Methods
    // ----------------------------------------------------------------------------------------
    /**
     * 便捷方法，快速为插件中所有继承给定类的类
     * 注册事件。
     *
     * 注意：类必须有无参构造器，否则不会被注册
     *
     * 提示：将 settings.yml 中的 Debug 键设为 ["auto-register"] 可查看注册了哪些内容。
     *
     * @param extendingClass
     */
    protected fun <T : Listener> registerAllEvents(extendingClass: Class<T>) {
        Valid.checkBoolean(
            !extendingClass.equals(Listener::class.java),
            "registerAllEvents does not support Listener.class due to conflicts, create your own middle class instead"
        )
        Valid.checkBoolean(
            !extendingClass.equals(SimpleListener::class.java),
            "registerAllEvents does not support SimpleListener.class due to conflicts, create your own middle class instead"
        )
        classLookup@ for (pluginClass in ReflectionUtil.getClasses(
            getInstance(),
            extendingClass
        )) {
            // AutoRegister means the class is already being registered
            if (pluginClass.isAnnotationPresent(AutoRegister::class.java)) continue
            for (con in pluginClass.getConstructors()) if (con.getParameterCount() === 0) {
                val instance: T = ReflectionUtil.instantiate(con) as T
                this.registerEvents(instance)
                continue@classLookup
            }
        }
    }

    /**
     * 便捷方法，快速为此插件注册事件
     *
     * @param listener
     */
    fun registerEvents(listener: Listener) {
        if (this.startingReloadables) this.reloadables.registerEvents(listener)
        else this.getServer().getPluginManager().registerEvents(listener, this)
        if (listener is DiscordListener) (listener as DiscordListener).register()
    }

    /**
     * 便捷方法，快速注册单个事件
     *
     * @param listener
     */
    fun registerEvents(listener: SimpleListener<out Event>) {
        if (this.startingReloadables) this.reloadables.registerEvents(listener)
        else listener.register()
    }

    /**
     * 便捷方法，快速注册插件中所有继承给定类的
     * 命令类。
     *
     * 注意：类必须有无参构造器，否则不会被注册
     *
     * 提示：将 settings.yml 中的 Debug 键设为 ["auto-register"] 可查看注册了哪些内容。
     *
     * @param extendingClass
     */
    protected fun <T : Command> registerAllCommands(extendingClass: Class<T>) {
        Valid.checkBoolean(
            !extendingClass.equals(Command::class.java),
            "registerAllCommands does not support Command.class due to conflicts, create your own middle class instead"
        )
        Valid.checkBoolean(
            !extendingClass.equals(SimpleCommand::class.java),
            "registerAllCommands does not support SimpleCommand.class due to conflicts, create your own middle class instead"
        )
        Valid.checkBoolean(
            !extendingClass.equals(SimpleSubCommand::class.java),
            "registerAllCommands does not support SubCommand.class"
        )
        classLookup@ for (pluginClass in ReflectionUtil.getClasses(
            getInstance(),
            extendingClass
        )) {
            // AutoRegister means the class is already being registered
            if (pluginClass.isAnnotationPresent(AutoRegister::class.java)) continue
            if (SimpleSubCommand::class.java.isAssignableFrom(pluginClass)) continue
            try {
                for (con in pluginClass.getConstructors()) if (con.getParameterCount() === 0) {
                    val instance: T = ReflectionUtil.instantiate(con) as T
                    if (instance is SimpleCommand) this.registerCommand(instance)
                    else this.registerCommand(instance)
                    continue@classLookup
                }
            } catch (ex: LinkageError) {
                Common.log("Unable to register commands in \'" + pluginClass.getSimpleName() + "\' due to error: " + ex)
            }
        }
    }

    /**
     * 注册 bukkit 命令的便捷方法
     *
     * @param command
     */
    fun registerCommand(command: Command) {
        if (command is SimpleCommand) (command as SimpleCommand).register()
        else Remain.registerCommand(command)
    }

    /**
     * 调用 [SimpleCommandGroup.register] 的快捷方式
     *
     * @param labelAndAliases
     * @param group
     */
    fun registerCommands(group: SimpleCommandGroup) {
        if (this.startingReloadables) this.reloadables.registerCommands(group)
        else group.register()
    }

    // ----------------------------------------------------------------------------------------
    // Additional features
    // ----------------------------------------------------------------------------------------
    /**
     * 启动时显示的炫酷 logo
     *
     * @return 默认为 null
     */
    protected open fun getStartupLogo(): Array<String>? {
        return null
    }

    /**
     * 运行所需的最低 MC 版本
     *
     * 如果服务器版本低于给定版本，我们会自动
     * 阻止加载
     *
     * @return
     */
    open fun getMinimumVersion(): MinecraftVersion.V? {
        return null
    }

    /**
     * 此插件可加载的最高 MC 版本
     *
     * 如果服务器版本高于给定版本，我们会自动
     * 阻止加载
     *
     * @return
     */
    open fun getMaximumVersion(): MinecraftVersion.V? {
        return null
    }

    /**
     * 如果你在带无参构造器的命令组上使用 \@AutoRegister，
     * 我们会使用 [SimpleSettings.MAIN_COMMAND_ALIASES] 中的标签和别名，
     * 并在此记录关联。
     *
     * @return
     */
    
    open fun getMainCommand(): SimpleCommandGroup? {
        return this.mainCommand
    }

    /**
     * @param group
     */
    @Deprecated(
        """请勿使用，仅供内部使用
	  """
    )
    fun setMainCommand(group: SimpleCommandGroup) {
        Valid.checkBoolean(this.mainCommand == null, "Main command has already been set to " + this.mainCommand)
        this.mainCommand = group
    }

    /**
     * 获取在 [SimpleCommandGroup] 帮助中显示的创立年份
     *
     * @return 默认为 -1，或创立年份
     */
    open fun getFoundedYear(): Int {
        return -1
    }

    /**
     * 获取自动更新检查
     *
     * @return
     */
    open fun getUpdateCheck(): SpigotUpdater? {
        return null
    }

    /**
     * 如果你想使用 bStats.org 统计系统，
     * 只需在此返回插件 ID（https://bstats.org/what-is-my-plugin-id），
     * 我们就会自动开始统计。
     *
     * 默认为 -1，表示禁用
     *
     * @return
     */
    open fun getMetricsPluginId(): Int {
        return -1
    }

    /**
     * PluginDevLib 可以自动为你过滤控制台消息，包括
     * 来自其他插件或服务器本身的消息，避免不必要的控制台刷屏。
     *
     * 你可以返回一个消息列表，这些消息会以“startsWith 或 contains”方式匹配
     * 并被过滤。
     *
     * @return
     */
    open fun getConsoleFilter(): MutableSet<String> {
        return HashSet()
    }

    /**
     * 处理正则表达式时，将执行时间限制在指定时长内。
     * 这可以防止因格式错误的正则（循环）导致服务器卡死/崩溃。
     *
     * @return 处理正则表达式的时间限制（毫秒）
     */
    open fun getRegexTimeout(): Int {
        throw FoException("Must override getRegexTimeout()")
    }

    /**
     * 用正则检查消息时，是否先去除消息中的颜色？
     *
     * @return
     */
    open fun regexStripColors(): Boolean {
        return true
    }

    /**
     * 在 [Common.compilePattern] 中编译正则表达式时，是否应用 Pattern.CASE_INSENSITIVE？
     *
     * 可能会带来轻微的性能损失，但能匹配到更多内容。
     *
     * @return
     */
    open fun regexCaseInsensitive(): Boolean {
        return true
    }

    /**
     * 在 [Common.compilePattern] 中编译正则表达式时，是否应用 Pattern.UNICODE_CASE？
     *
     * 可能会带来轻微的性能损失，但对非英语服务器很有用。
     *
     * @return
     */
    open fun regexUnicode(): Boolean {
        return true
    }

    /**
     * 匹配正则之前是否移除变音符号？
     * 默认为 true
     *
     * @return
     */
    open fun regexStripAccents(): Boolean {
        return true
    }

    /**
     * 在 ChatUtil 中检查两个字符串的相似度时，
     * 是否将带重音的字符替换为不带重音的对应字符？
     *
     * @return 默认为 true
     */
    open fun similarityStripAccents(): Boolean {
        return true
    }

    /**
     * 返回你使用的默认或“主” bungee 监听器。[BungeeUtil.sendPluginMessage] 会检查它，
     * 这样你就不必每次都传入频道名称，我们会改用此监听器的频道名称。
     *
     * @return
     */
    @Deprecated(
        """只返回找到的第一个 bungee 监听器；如果你有多个，请勿使用，顺序无法保证
	  """
    )
    open fun getBungeeCord(): BungeeListener? {
        return this.bungeeListener
    }

    /**
     * 设置第一个有效的 bungee 监听器
     *
     * @param bungeeListener
     */
    @Deprecated(
        """仅供内部使用，请勿使用！只能设置一个 bungee 监听器；如果你有多个，顺序无法保证
	  """
    )
    fun setBungeeCord(bungeeListener: BungeeListener) {
        this.bungeeListener = bungeeListener
    }

    /**
     * 是否监听 [Menu] 类的点击？
     *
     * 默认为 true。在此返回 false 会使整个 PluginDevLib 菜单
     * 系统失效，适用于你想使用自己的菜单系统的情况。
     *
     * @return
     */
    open fun areMenusEnabled(): Boolean {
        return true
    }

    /**
     * 是否在此插件中监听 [Tool] 并
     * 自动处理点击事件？如果你不使用我们的工具系统，
     * 禁用它可以提升性能。默认启用。
     *
     * @return
     */
    open fun areToolsEnabled(): Boolean {
        return true
    }

    /**
     * 是否启用区域系统？会加载 [DiskRegion.loadRegions]
     * 你仍需手动注册子命令 [RegionCommand]。
     *
     * @return
     */
    open fun areRegionsEnabled(): Boolean {
        return false
    }

    /**
     * 移除控制台聊天中误导性的 [Not Secure] 消息。
     *
     * @return
     */
    open fun filterInsecureChat(): Boolean {
        return true
    }

    /**
     * 获取插件的 jar 文件
     */
    protected override fun getFile(): File {
        return super.getFile()
    }

    /**
     * 返回 plugin.yml 中指定的命令
     */
    @Deprecated(
// TODO(j2k-postprocess): unmatched @Override before:         """仍然可用，但 PluginDevLib 为你的命令提供了 SimpleCommand，
        """仍然可用，但 PluginDevLib 为你的命令提供了 SimpleCommand，
	                 你可以使用 \@AutoRegister 自动注册命令，
	                 无需使用 plugin.yml。"""
    )
    final override fun getCommand(name: String): PluginCommand? {
        return super.getCommand(name)
    }

    companion object {
        // ----------------------------------------------------------------------------------------
        // Static
        // ----------------------------------------------------------------------------------------
        /**
         * 此插件的实例
         */
        private var instance: SimplePlugin? = null

        /**
         * getDescription().getVersion() 的快捷方式
         */
        private var version: String? = null

        /**
         * getName() 的快捷方式
         */
        private var named: String? = null

        /**
         * getFile() 的快捷方式
         */
        private var source: File? = null

        /**
         * getDataFolder() 的快捷方式
         */
        private var data: File? = null

        /**
         * 表示插件正在重载的内部标记。
         */
        private var reloading: Boolean = false

        /**
         * 返回 [SimplePlugin] 的实例。
         *
         * 建议在你自己的 [SimplePlugin] 实现中覆盖此方法，
         * 这样就能直接获得该实现的实例。
         *
         * @return 此实例
         */
        @JvmStatic
        fun getInstance(): SimplePlugin {
            if (instance == null) {
                try {
                    instance =
                        JavaPlugin.getPlugin(SimplePlugin::class.java)
                } catch (ex: IllegalStateException) {
                    if (Bukkit.getPluginManager().getPlugin("PlugMan") != null) Bukkit.getLogger()
                        .severe("Failed to get instance of the plugin, if you reloaded using PlugMan you need to do a clean restart instead.")
                    throw ex
                }
                Objects.requireNonNull(
                    instance,
                    "Cannot get a new instance! Have you reloaded?"
                )
            }
            return instance!!
        }

        /**
         * 获取整个库使用的实例是否已设置。通常
         * 总是已设置，测试时除外。
         *
         * @return 实例是否已设置。
         */
        @JvmStatic
        fun hasInstance(): Boolean {
            return instance != null
        }

        // ----------------------------------------------------------------------------------------
        // Main methods
        // ----------------------------------------------------------------------------------------
        init {
            // Add console filters early - no reload support
            PluginDevLibFilter.inject()
        }

        /**
         * 返回对应的 Java 主版本号，例如 Java 1.8 返回 8，Java 11 返回 11。
         *
         * @return
         */
        @JvmStatic
        fun getJavaVersion(): Int {
            var version: String = System.getProperty("java.version")
            if (version.startsWith("1.")) version = version.substring(2, 3)
            else {
                val dot: Int = version.indexOf(".")
                if (dot != -1) version = version.substring(0, dot)
            }
            if (version.contains("-")) version = version.split("\\-")[0]
            return Integer.parseInt(version)
        }

        /**
         * getDescription().getVersion() 的快捷方式
         */
        @JvmStatic
        fun getVersion(): String {
            return version!!
        }

        /**
         * getName() 的快捷方式
         */
        @JvmStatic
        fun getNamed(): String {
            return named!!
        }

        /**
         * getFile() 的快捷方式
         */
        @JvmStatic
        fun getSource(): File {
            return source!!
        }

        /**
         * getDataFolder() 的快捷方式
         */
        @JvmStatic
        fun getData(): File {
            return data!!
        }

        /**
         * 表示插件正在重载的内部标记。
         */
        @JvmStatic
        fun isReloading(): Boolean {
            return reloading
        }
    }
}
