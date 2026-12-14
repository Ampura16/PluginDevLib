package top.brmc.devlib.plugin

import java.io.IOException
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.ArrayList
import java.util.Enumeration
import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.regex.Pattern
import org.bukkit.Bukkit
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import top.brmc.devlib.Common
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.annotation.AutoRegister
import top.brmc.devlib.bungee.BungeeListener
import top.brmc.devlib.command.SimpleCommand
import top.brmc.devlib.command.SimpleCommandGroup
import top.brmc.devlib.command.SimpleSubCommand
import top.brmc.devlib.enchant.SimpleEnchantment
import top.brmc.devlib.event.SimpleListener
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.menu.tool.RegionTool
import top.brmc.devlib.menu.tool.Tool
import top.brmc.devlib.model.DiscordListener
import top.brmc.devlib.model.HookManager
import top.brmc.devlib.model.PacketListener
import top.brmc.devlib.model.SimpleExpansion
import top.brmc.devlib.model.Tuple
import top.brmc.devlib.model.Variables
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization
import top.brmc.devlib.settings.SimpleSettings
import top.brmc.devlib.settings.YamlConfig
import top.brmc.devlib.settings.YamlStaticConfig

/**
 * 利用 \@AutoRegister 注解，为命令、事件等添加自动注册支持。
 */
internal object AutoRegisterScanner {
    /**
     * 防止重复注册我们的 [PluginDevLibPacketListener]
     */
    private var enchantListenersRegistered: Boolean = false

    /**
     * 防止在存在多个 [BungeeListener] 时相互覆盖
     */
    private var bungeeListenerRegistered: Boolean = false

    /**
     * 如果代码中只有一个主命令组，则自动注册它
     */
    private val registeredCommandGroups: MutableList<SimpleCommandGroup> = ArrayList()

    /**
     * 扫描你的插件：如果你的 [Tool] 或 [SimpleEnchantment] 类实现了 [Listener]，
     * 并且有作为单例的 "instance" 方法，你的事件会在那里自动注册
     *
     * 否则，我们只会调用实例构造器，以防其中有底层的注册逻辑
     */
    @JvmStatic
    fun scanAndRegister() {
        val instance: SimplePlugin = SimplePlugin.getInstance()

        // Reset
        enchantListenersRegistered = false
        bungeeListenerRegistered = false
        registeredCommandGroups.clear()

        // Find all plugin classes that can be autoregistered
        val classes: MutableList<Class<*>> = findValidClasses()

        // Register settings early to be used later
        registerSettings(classes)

        for (clazz in classes) try {
            // Prevent beginner programmer mistake of forgetting to implement listener

            try {
                for (method in clazz.getMethods()) if (method.isAnnotationPresent(EventHandler::class.java)) Valid.checkBoolean(
                    Listener::class.java.isAssignableFrom(clazz),
                    "Detected @EventHandler in " + clazz + ", make this class 'implements Listener' before using events there"
                )
            } catch (err: Error) {
                // Ignore, likely caused by missing plugins
            }

            // Handled above
            if (YamlStaticConfig::class.java.isAssignableFrom(clazz)) continue

            // Auto register classes
            val autoRegister: AutoRegister = clazz.getAnnotation(AutoRegister::class.java)

            if (clazz === RegionTool::class.java && (!instance.areRegionsEnabled() || !instance.areToolsEnabled())) continue

            // Require our annotation to be used, or support legacy classes from PluginDevLib 5
            if (autoRegister != null || Tool::class.java.isAssignableFrom(clazz)
                || SimpleEnchantment::class.java.isAssignableFrom(clazz)
                || BungeeListener::class.java.isAssignableFrom(clazz)
                || SimpleExpansion::class.java.isAssignableFrom(clazz)
                || PacketListener::class.java.isAssignableFrom(clazz)
                || DiscordListener::class.java.isAssignableFrom(clazz)
            ) {
                Valid.checkBoolean(
                    !SimpleSubCommand::class.java.isAssignableFrom(clazz),
                    ("@AutoRegister cannot be used on sub command class: " + clazz + "! Rather write registerSubcommand(Class) in registerSubcommands()"
                            + " method where Class is your own middle-men abstract class extending SimpleSubCommand that all of your subcommands extend.")
                )

                Valid.checkBoolean(
                    Modifier.isFinal(clazz.getModifiers()),
                    "Please make " + clazz + " final for it to be registered automatically (or via @AutoRegister)"
                )

                try {
                    autoRegister(
                        clazz,
                        autoRegister == null || !autoRegister.hideIncompatibilityWarnings
                    )
                } catch (ex: NoClassDefFoundError) {
                    Bukkit.getLogger()
                        .warning("Failed to auto register " + clazz + " due to it requesting missing fields/classes: " + ex.message)
                } catch (ex: NoSuchFieldError) {
                    Bukkit.getLogger()
                        .warning("Failed to auto register " + clazz + " due to it requesting missing fields/classes: " + ex.message)
                } catch (t: Throwable) {
                    val error: String = Common.getOrEmpty(t.message ?: "")

                    if (t is NoClassDefFoundError && error.contains("org/bukkit/entity")) {
                        Bukkit.getLogger().warning("**** WARNING ****")

                        if (error.contains("DragonFireball")) Bukkit.getLogger()
                            .warning("Your Minecraft version does not have DragonFireball class, we suggest replacing it with a Fireball instead in: " + clazz)
                        else Bukkit.getLogger()
                            .warning("Your Minecraft version does not have " + error + " class you call in: " + clazz)
                    } else Common.error(t, "Failed to auto register class " + clazz)
                }
            }
        } catch (t: Throwable) {
            // Ignore exception in other class we loaded

            if (t is VerifyError) continue

            Common.error(t, "Failed to scan class '" + clazz + "' using PluginDevLib!")
        }

        // Register command groups later
        registerCommandGroups()
    }

    /*
	 * Registers settings and localization classes, either automatically if
	 * a class is detected, or forced if settings/localization files are found
	 */
    private fun registerSettings(classes: MutableList<Class<*>>) {
        val staticSettingsFound: MutableList<Class<*>> = ArrayList()
        val staticLocalizations: MutableList<Class<*>> = ArrayList()
        val staticCustom: MutableList<Class<*>> = ArrayList()

        for (clazz in classes) {
            var load: Boolean = false

            if (clazz === SimpleLocalization::class.java || clazz === SimpleSettings::class.java || clazz === YamlStaticConfig::class.java) continue

            if (SimpleSettings::class.java.isAssignableFrom(clazz)) {
                staticSettingsFound.add(clazz)

                load = true
            }

            if (SimpleLocalization::class.java.isAssignableFrom(clazz)) {
                staticLocalizations.add(clazz)

                load = true
            }

            if (load || !load && YamlStaticConfig::class.java.isAssignableFrom(clazz)) staticCustom.add(clazz)
        }

        var staticSettingsFileExist: Boolean = false
        var staticLocalizationFileExist: Boolean = false

        try {
            JarFile(SimplePlugin.getSource()).use { jarFile ->
                val it: Enumeration<JarEntry> = jarFile.entries()
                while (it.hasMoreElements()) {
                    val type: JarEntry = it.nextElement()
                    val name: String = type.getName()

                    if (name.matches(Regex("settings\\.yml"))) staticSettingsFileExist = true
                    else if (name.matches(Regex("localization\\/messages\\_(.*)\\.yml"))) staticLocalizationFileExist = true
                }
            }
        } catch (ex: IOException) {
        }

        Valid.checkBoolean(
            staticSettingsFound.size < 2,
            "Cannot have more than one class extend SimpleSettings: " + staticSettingsFound
        )
        Valid.checkBoolean(
            staticLocalizations.size < 2,
            "Cannot have more than one class extend SimpleLocalization: " + staticLocalizations
        )

        if (staticSettingsFound.isEmpty() && staticSettingsFileExist) YamlStaticConfig.load(SimpleSettings::class.java)

        // A dirty solution to prioritize loading settings and then localization
        val delayedLoading: MutableList<Class<*>> = ArrayList()

        for (customSettings in staticCustom) if (SimpleSettings::class.java.isAssignableFrom(customSettings)) YamlStaticConfig.load(
            customSettings as Class<out YamlStaticConfig>
        )
        else delayedLoading.add(customSettings)

        for (delayedSettings in delayedLoading) YamlStaticConfig.load(delayedSettings as Class<out YamlStaticConfig>)

        if (staticLocalizations.isEmpty() && staticLocalizationFileExist) YamlStaticConfig.load(SimpleLocalization::class.java)
    }

    /*
	 * Registers command groups, automatically assuming the main command group from the main command label
	 */
    private fun registerCommandGroups() {
        var mainCommandGroupFound: Boolean = false

        for (group in registeredCommandGroups) {
            // Register if main command or there is only one command group, then assume main

            if (group.getLabel()
                    .equals(SimpleSettings.MAIN_COMMAND_ALIASES.first()) || registeredCommandGroups.size === 1
            ) {
                Valid.checkBoolean(
                    !mainCommandGroupFound,
                    ("Found 2 or more command groups that do not specify label in their constructor."
                            + " (We can only automatically use one of such groups as the main one using Command_Aliases as command label(s)"
                            + " from settings.yml but not more.")
                )

                SimplePlugin.getInstance().setMainCommand(group)
                mainCommandGroupFound = true
            }

            SimplePlugin.getInstance().registerCommands(group)
        }
    }

    /*
	 * Automatically registers the given class, printing console warnings
	 */
    private fun autoRegister(clazz: Class<*>, printWarnings: Boolean) {
        if (DiscordListener::class.java.isAssignableFrom(clazz) && !HookManager.isDiscordSRVLoaded()) {
            if (printWarnings) {
                Bukkit.getLogger().warning("**** WARNING ****")
                Bukkit.getLogger().warning(
                    ("The following class requires DiscordSRV and won't be registered: " + clazz.getSimpleName()
                            + ". To hide this message, put @AutoRegister(hideIncompatibilityWarnings=true) over the class.")
                )
            }

            return
        }

        if (PacketListener::class.java.isAssignableFrom(clazz) && !HookManager.isProtocolLibLoaded()) {
            if (printWarnings && !clazz.equals(PluginDevLibPacketListener::class.java)) {
                Bukkit.getLogger().warning("**** WARNING ****")
                Bukkit.getLogger().warning(
                    ("The following class requires ProtocolLib and won't be registered: " + clazz.getSimpleName()
                            + ". To hide this message, put @AutoRegister(hideIncompatibilityWarnings=true) over the class.")
                )
            }

            return
        }

        if (SimpleEnchantment::class.java.isAssignableFrom(clazz) && SimpleEnchantment.getHandleClass() == null) {
            if (printWarnings && !clazz.equals(SimpleEnchantment::class.java)) {
                Bukkit.getLogger().warning("**** WARNING ****")
                Bukkit.getLogger().warning(
                    ("The following class requires SimpleEnchantment#registerEnchantmentHandle to be implemented and won't be registered: " + clazz.getSimpleName()
                            + ". See https://www.youtube.com/watch?v=1_W0ISi5ZbM for a sample tutorial."
                            + " To hide this message, put @AutoRegister(hideIncompatibilityWarnings=true) over the class.")
                )
            }

            return
        }

        val plugin: SimplePlugin = SimplePlugin.getInstance()
        val tuple: Tuple<FindInstance, Any> =
            findInstance(clazz)

        val mode: FindInstance = tuple.getKey()
        val instance: Any = tuple.getValue()

        var eventsRegistered: Boolean = false

        if (SimpleListener::class.java.isAssignableFrom(clazz)) {
            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )

            plugin.registerEvents(instance as SimpleListener<*>)
            eventsRegistered = true
        } else if (BungeeListener::class.java.isAssignableFrom(clazz)) {
            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )

            if (!bungeeListenerRegistered) {
                bungeeListenerRegistered = true

                plugin.setBungeeCord(instance as BungeeListener)
            }

            plugin.registerBungeeCord(instance as BungeeListener)
            eventsRegistered = true
        } else if (SimpleCommand::class.java.isAssignableFrom(clazz)) plugin.registerCommand(instance as SimpleCommand)
        else if (SimpleCommandGroup::class.java.isAssignableFrom(clazz)) {
            val group: SimpleCommandGroup = instance as SimpleCommandGroup

            // Special case, do it at the end
            registeredCommandGroups.add(group)
        } else if (SimpleExpansion::class.java.isAssignableFrom(clazz)) {
            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )

            Variables.addExpansion(instance as SimpleExpansion)
        } else if (YamlConfig::class.java.isAssignableFrom(clazz)) {
            // Automatically called onLoadFinish when getting instance

            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )

            if (SimplePlugin.isReloading()) {
                (instance as YamlConfig).save()
                (instance as YamlConfig).reload()
            }
        } else if (PacketListener::class.java.isAssignableFrom(clazz)) {
            // Automatically registered by means of adding packet adapters

            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )

            (instance as PacketListener).onRegister()
        } else if (DiscordListener::class.java.isAssignableFrom(clazz))  // Automatically registered in its constructor
            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )
        else if (SimpleEnchantment::class.java.isAssignableFrom(clazz)) {
            // Automatically registered in its constructor

            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )

            if (!enchantListenersRegistered) {
                enchantListenersRegistered = true

                plugin.registerEvents(SimpleEnchantment.Listener.getInstance())

                if (Bukkit.getPluginManager().getPlugin("ProtocolLib") != null) PluginDevLibPacketListener.getInstance()
                    .onRegister()
                else Common.warning("Custom enchantments require ProtocolLib for lore to be added properly.")
            }
        } else if (Tool::class.java.isAssignableFrom(clazz))  // Automatically registered in its constructor that is called when we find instance
            enforceModeFor(
                clazz,
                mode,
                FindInstance.SINGLETON
            )
        else if (instance is Listener) {
            // Pass-through to register events later
        } else throw FoException("@AutoRegister cannot be used on " + clazz)

        // Register events if needed
        if (!eventsRegistered && instance is Listener) plugin.registerEvents(instance as Listener)
    }

    /*
	 * Compiles valid classes from our plugin that can be autoregistered
	 */
    private fun findValidClasses(): MutableList<Class<*>> {
        val classes: MutableList<Class<*>> = ArrayList()

        // Ignore anonymous inner classes
        val anonymousClassPattern: Pattern = Pattern.compile("\\w+\\$[0-9]$")

        try {
            JarFile(SimplePlugin.getSource()).use { file ->
                val entry: Enumeration<JarEntry> = file.entries()
                while (entry.hasMoreElements()) {
                    val jar: JarEntry = entry.nextElement()
                    val name: String = jar.getName().replace("/", ".")

                    // Ignore files such as settings.yml
                    if (!name.endsWith(".class")) {
                        continue
                    }

                    val className: String = name.substring(0, name.length - 6)
                    var clazz: Class<*>? = null

                    // Look up the Java class, silently ignore if failing
                    try {
                        clazz = SimplePlugin::class.java.getClassLoader().loadClass(className)
                    } catch (error: ClassFormatError) {
                        continue
                    } catch (error: VerifyError) {
                        continue
                    } catch (error: NoClassDefFoundError) {
                        continue
                    } catch (error: ClassNotFoundException) {
                        continue
                    } catch (error: IncompatibleClassChangeError) {
                        continue
                    }

                    // Ignore abstract or anonymous classes
                    if (clazz != null && !Modifier.isAbstract(clazz.getModifiers()) && !anonymousClassPattern.matcher(className)
                            .find()
                    ) classes.add(clazz)
                }
            }
        } catch (t: Throwable) {
            Remain.sneaky(t)
        }

        return classes
    }

    /*
	 * Tries to return instance of the given class, either by returning its singleon
	 * or creating a new instance from constructor if valid
	 */
    private fun findInstance(clazz: Class<*>): Tuple<FindInstance, Any> {
        val constructors: Array<Constructor<*>> = clazz.getDeclaredConstructors()

        var instance: Any? = null
        var mode: FindInstance? = null

        // Strictly limit the class to one no args constructor
        if (constructors.size == 1) {
            val constructor: Constructor<*> = constructors[0]

            if (constructor.getParameterCount() === 0) {
                val modifiers: Int = constructor.getModifiers()

                // Case 1: Public constructor
                if (Modifier.isPublic(modifiers)) {
                    instance = ReflectionUtil.instantiate(constructor)
                    mode = FindInstance.NEW_FROM_CONSTRUCTOR
                } else if (Modifier.isPrivate(modifiers)) {
                    var instanceField: Field? = null

                    for (field in clazz.getDeclaredFields()) {
                        val fieldMods: Int = field.getModifiers()

                        if (!field.getType().isAssignableFrom(clazz) || field.getType() === Any::class.java) continue

                        if (Modifier.isPrivate(fieldMods) && Modifier.isStatic(fieldMods) && (Modifier.isFinal(fieldMods) || Modifier.isVolatile(
                                fieldMods
                            ))
                        ) instanceField = field
                    }

                    if (instanceField != null) {
                        instanceField.setAccessible(true)
                        instance = instanceField.get(null)
                        mode = FindInstance.SINGLETON
                    }
                }
            }
        }

        Valid.checkBoolean(
            instance !is Boolean,
            "Used " + mode + " to find instance of " + clazz.getSimpleName() + " but got a boolean instead!"
        )

        if (instance == null) throw FoException(
            "Your class " + clazz + " using @AutoRegister must EITHER have 1) one public no arguments constructor,"
                + " OR 2) one private no arguments constructor plus a 'private static final " + clazz.getSimpleName() + " instance' instance field."
        )

        return Tuple(mode!!, instance)
    }

    /*
	 * Checks if the way the given class can be made a new instance of, correspond with the required way
	 */
    private fun enforceModeFor(
        clazz: Class<*>,
        actual: FindInstance,
        required: FindInstance
    ) {
        Valid.checkBoolean(
            required == actual,
            clazz.toString() + " using @AutoRegister must have " + (if (required == FindInstance.NEW_FROM_CONSTRUCTOR)
                "a single public no args constructor"
            else
                "one private no args constructor plus a 'private static final " + clazz.getSimpleName() + " instance' field to be a singleton'")
        )
    }

    /*
	 * How a new instance can be made to autoregister
	 */
    internal enum class FindInstance {
        NEW_FROM_CONSTRUCTOR,
        SINGLETON
    }
}
