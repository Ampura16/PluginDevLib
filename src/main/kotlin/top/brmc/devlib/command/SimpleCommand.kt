package top.brmc.devlib.command

import java.lang.reflect.InvocationTargetException
import java.util.ArrayList
import java.util.Arrays
import java.util.Collections
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.function.Consumer
import java.util.function.Function
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.OfflinePlayer
import org.bukkit.World
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.PluginCommand
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitTask
import top.brmc.devlib.Common
import top.brmc.devlib.Messenger
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.TabUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.StrictList
import top.brmc.devlib.collection.expiringmap.ExpiringMap
import top.brmc.devlib.command.SimpleCommandGroup.MainCommand
import top.brmc.devlib.debug.LagCatcher
import top.brmc.devlib.exception.CommandException
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.exception.InvalidCommandArgException
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.model.SimpleComponent
import top.brmc.devlib.model.SimpleTime
import top.brmc.devlib.model.Variables
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import top.brmc.devlib.settings.SimpleLocalization

/**
 * 替代 Bukkit/Spigot 全部命令功能的简单命令，
 * 可供任何插件使用。
 */
abstract class SimpleCommand protected constructor(label: String, aliases: MutableList<String>?) : Command(label) {
    /**
     * 可设置再次执行命令前的冷却时间。该映射
     * 存储玩家 uuid 及其上次执行命令的时间。
     */
    private val cooldownMap: ExpiringMap<UUID, Long> = ExpiringMap.builder().expiration(30, TimeUnit.MINUTES).build()

    /**
     * 命令标签，例如 /boss 的 boss
     */
    private val label: String

    /**
     * 上次执行命令时使用的命令标签
     *
     * 该变量在命令运行时动态更新为
     * 最后已知的标签，例如 /boss 或 /b 会分别
     * 将其设为 boss 或 b
     */
    private var currentLabel: String? = null

    /**
     * 该命令是否已注册？
     */
    private var registered: Boolean = false

    /**
     * 仅用于在 [onCommand] 方法中发送消息的 [Common.getTellPrefix] 自定义前缀，
     * 为 null 则用 Common#getTellPrefix 的，为空则强制无前缀。
     */
    private var tellPrefix: String? = null

    /**
     * 运行该命令所需的最少参数
     */
    private var minArguments: Int = 0

    /**
     * 再次运行该命令前的冷却时间
     */
    private var cooldownSeconds: Int = 0

    /**
     * 玩家绕过该命令冷却的权限（若已设置冷却）
     */
    private var cooldownBypassPermission: String? = null

    /**
     * 玩家在 [cooldownSeconds] 内尝试运行该命令时的自定义消息。
     * 默认使用
     * [SimpleLocalization.Commands.COOLDOWN_WAIT] 中的消息
     *
     * 提示：用 {duration} 替换距离下次可运行的剩余时间
     */
    private var cooldownMessage: String? = null

    /**
     * 运行该命令的权限。设为 null 则始终允许。
     *
     * 默认为 [getDefaultPermission]
     */
    
    private var permission: String? = null

    /**
     * 当首个参数等于 "help" 或 "?" 时，
     * 是否自动发送用法消息？
     */
    private var autoHandleHelp: Boolean = true
    // ----------------------------------------------------------------------
    // Temporary variables
    // ----------------------------------------------------------------------
    /**
     * 命令发送者，不存在则为 null
     *
     * 该变量在命令运行时动态更新为
     * 最后已知的发送者
     */
    @JvmField
    var sender: CommandSender? = null

    /**
     * 命令上次执行时使用的参数
     *
     * 该变量在命令运行时动态更新为
     * 最后已知的参数
     */
    @JvmField
    protected var args: Array<String> = emptyArray()

    // ----------------------------------------------------------------------
    /**
     * 用给定标签创建新的简单命令。
     *
     * 用 | 分隔标签以区分标签和别名。
     * 示例：remove|r|rm 会创建 /remove 命令，
     * 也可用 /r 和 /rm 别名运行。
     *
     * @param label
     */
    protected constructor(label: String) : this(
        parseLabel0(label),
        parseAliases0(label)
    )

    /**
     * 从列表创建新的简单命令。列表
     * 首项为主标签，其余为别名。
     */
    protected constructor(labels: StrictList<String>) : this(
        parseLabelList0(
            labels
        ), if (labels.size() > 1) labels.subList(1, labels.size()) else null
    )

    /**
     * 创建新的简单命令
     *
     * @param label
     * @param aliases
     */
    init {
        // NOTICE:
        // Any usages of "this instanceof" is considered a poor quality code. The reason we use it
        // is that we know for certain these parent classes exist, and we need to navigate
        // developers on their proper usage. We recommend you avoid using "this instanceof" if possible.
        Valid.checkBoolean(
            this !is CommandExecutor,
            "Please do not write \'implements CommandExecutor\' for /" + super.getLabel() + " cmd, we already have a listener there"
        )
        Valid.checkBoolean(
            this !is TabCompleter,
            "Please do not write \'implements TabCompleter\' for /" + super.getLabel() + " cmd, simply override tabComplete method"
        )
        this.label = label
        this.setLabel(label)
        if (aliases != null) this.setAliases(aliases)
        // Set a default permission for this command
        this.permission = defaultPermission
    }

    /**
     * 向 Bukkit 注册此命令。
     *
     * 若命令已 [isRegistered] 则抛错。
     *
     * @param unregisterOldAliases 若已存在同标签命令，是否
     * 移除旧命令的关联别名？这解决了一个
     * ChatControl 中的问题：从 Essentials 插件注销 /tell 会连带
     * 注销 Towny 的 /t，而这是不希望发生的。
     */
    // ----------------------------------------------------------------------
    // Registration
    // ----------------------------------------------------------------------
    /**
     * 向 Bukkit 注册此命令。
     *
     * 若命令已 [isRegistered] 则抛错。
     */
    @JvmOverloads
    fun register(unregisterOldAliases: Boolean = true) {
        this.register(true, unregisterOldAliases)
    }

    /**
     * 向 Bukkit 注册此命令。
     *
     * 若命令已 [isRegistered] 则抛错。
     *
     * @param unregisterOldCommand 若存在同标签旧命令是否注销它？
     * @param unregisterOldAliases 若已存在同标签命令，是否
     * 移除旧命令的关联别名？这解决了一个
     * ChatControl 中的问题：从 Essentials 插件注销 /tell 会连带
     * 注销 Towny 的 /t，而这是不希望发生的。
     */
    fun register(unregisterOldCommand: Boolean, unregisterOldAliases: Boolean) {
        Valid.checkBoolean(this !is SimpleSubCommand, "Sub commands cannot be registered!")
        Valid.checkBoolean(!this.registered, "The command /" + this.getLabel() + " has already been registered!")
        if (!this.canRegister()) return
        val oldCommand: PluginCommand? = Bukkit.getPluginCommand(this.getLabel())
        if (oldCommand != null && unregisterOldCommand) Remain.unregisterCommand(
            oldCommand.getLabel(),
            unregisterOldAliases
        )
        Remain.registerCommand(this)
        this.registered = true
    }

    /**
     * 从 Bukkit 移除该命令。
     *
     * 若命令未 [isRegistered] 则抛错。
     */
    fun unregister() {
        Valid.checkBoolean(this !is SimpleSubCommand, "Sub commands cannot be unregistered!")
        Valid.checkBoolean(this.registered, "The command /" + this.getLabel() + " is not registered!")
        Remain.unregisterCommand(this.getLabel())
        this.registered = false
    }

    /**
     * 若该命令可通过 [register] 方法注册则返回 true。
     * 默认为 true。
     *
     * @return
     */
    protected open fun canRegister(): Boolean {
        return true
    }

    // ----------------------------------------------------------------------
    // Execution
    // ----------------------------------------------------------------------
    /**
     * 执行该命令，更新 sender、label 和 args 变量，
     * 检查权限（发送者无权限则返回），
     * 检查最少参数，最后将命令交给子类处理。
     *
     * 还包含各种错误处理场景
     */
    override fun execute(sender: CommandSender, label: String, args: Array<String>): Boolean {
        if (SimplePlugin.isReloading() || !SimplePlugin.getInstance().isEnabled()) {
            Common.tell(
                sender,
                SimpleLocalization.Commands.CANNOT_USE_WHILE_NULL.replace(
                    "{state}",
                    if (SimplePlugin.isReloading()) SimpleLocalization.Commands.RELOADING else SimpleLocalization.Commands.DISABLED
                )
            )
            return false
        }
        // Set variables to re-use later
        this.sender = sender
        this.currentLabel = label
        this.args = args
        // Optional sublabel if this is a sub command
        val sublabel: String = if (this is SimpleSubCommand) " " + (this as SimpleSubCommand).getSublabel() else ""
        // Catch "errors" that contain a message to send to the player
        // Measure performance of all commands
        val lagSection: String =
            "Command /" + this.getLabel() + sublabel + (if (args.size > 0) " " + args.joinToString(" ") else "")
        try {
            // Prevent duplication since MainCommand delegates this
            if (this !is MainCommand) LagCatcher.start(lagSection)
            // Check if sender has the proper permission
            val permission: String? = this.getPermission()
            if (permission != null) this.checkPerm(permission)
            // Check for minimum required arguments and print help
            if (args.size < this.getMinArguments() || this.autoHandleHelp && args.size == 1 && ("help".equals(args[0]) || "?".equals(
                    args[0]
                ))
            ) {
                val messages: MutableList<String> = ArrayList()
                if (this.getDescription() != null) {
                    val descriptionLabel: String = SimpleLocalization.Commands.LABEL_DESCRIPTION.trim()
                    messages.add(
                        if (descriptionLabel.contains("{description}")) descriptionLabel.replace(
                            "{description}",
                            "&c" + this.getDescription()
                        ) else descriptionLabel.toString() + " &c" + this.getDescription()
                    )
                }
                val multilineUsage: Array<String>? = this.getMultilineUsageMessage()
                if (multilineUsage != null) {
                    messages.add(SimpleLocalization.Commands.LABEL_USAGE)
                    for (usage in multilineUsage) messages.add("&c" + usage)
                } else if (this.getUsage() != null) {
                    val usage: String = this.getUsage()
                    messages.add("&c" + (if (usage.startsWith("/")) usage else "/{label} " + (if (this is SimpleSubCommand) "{sublabel} " else "") + usage))
                } else throw FoException("Either getUsage() or getMultilineUsageMessage() must be implemented for \'/" + this.getLabel() + sublabel + "\' command!")
                for (message in messages) Common.tellNoPrefix(sender, this.replacePlaceholders(message))
                return true
            }
            // Check if we can run this command in time
            if (this.cooldownSeconds > 0) this.handleCooldown()
            this.onCommand()
        } catch (ex: InvalidCommandArgException) {
            val multilineUsage: Array<String>? = this.getMultilineUsageMessage()
            if (multilineUsage == null) this.dynamicTellError(ex.message ?: SimpleLocalization.Commands.INVALID_SUB_ARGUMENT)
            else {
                this.dynamicTellError(SimpleLocalization.Commands.INVALID_ARGUMENT_MULTILINE)
                for (line in multilineUsage) this.tellNoPrefix("&c" + line)
            }
        } catch (ex: CommandException) {
            this.dynamicTellError(*ex.getMessages())
        } catch (t: Throwable) {
            this.dynamicTellError(SimpleLocalization.Commands.ERROR.replace("{error}", t.toString()))
            Common.error(t, "Failed to execute command /" + this.getLabel() + sublabel + " " + args.joinToString(" "))
        } finally {
            // Prevent duplication since MainCommand delegates this
            if (this !is MainCommand) LagCatcher.end(lagSection, 8, "{section} took {time} ms")
        }
        return true
    }

    /*
	 * If messenger is on, we send the message prefixed with Messenger.getErrorPrefix()
	 * otherwise we just send a normal message
	 */
    private fun dynamicTellError(vararg messages: String) {
        if (Messenger.ENABLED) for (message in messages) this.tellError(message)
        else this.tell(*messages)
    }

    /**
     * 检查命令冷却是否生效，若在限制时间内运行，
     * 我们会阻止并告知玩家
     */
    private fun handleCooldown() {
        if (this.isPlayer()) {
            val player: Player = this.getPlayer()!!
            if (this.cooldownBypassPermission != null && this.hasPerm(this.cooldownBypassPermission)) return
            if (!this.isCooldownApplied(player)) return
            val lastRun: Long = this.cooldownMap.getOrDefault(player.getUniqueId(), 0L)
            val difference: Long = (System.currentTimeMillis() - lastRun) / 1000
            // Check if the command was run earlier within the wait threshold
            if (lastRun != 0L) this.checkBoolean(
                difference > this.cooldownSeconds,
                Common.getOrDefault(this.cooldownMessage, SimpleLocalization.Commands.COOLDOWN_WAIT)
                    .let { it ?: SimpleLocalization.Commands.COOLDOWN_WAIT }
                    .replace("{duration}", (this.cooldownSeconds - difference + 1).toString())
            )
            // Update the last try with the current time
            this.cooldownMap.put(player.getUniqueId(), System.currentTimeMillis())
        }
    }

    /**
     * 若需自定义特定玩家是否应有该命令的冷却，
     * 请重写此方法。
     *
     * @param player
     * @return
     */
    protected open fun isCooldownApplied(player: Player): Boolean {
        return true
    }

    /**
     * 命令运行时执行。可直接获取 sender 和 args 变量，
     * 并使用简单命令类中的便捷检查。
     */
    protected abstract fun onCommand()

    /**
     * 获取自定义多行用法消息，用于替代单行用法消息
     *
     * @return 多行自定义用法消息，或 null
     */
    open fun getMultilineUsageMessage(): Array<String>? {
        return null
    }

    // ----------------------------------------------------------------------
    // Convenience checks
    //
    // Here is how they work: When you command is executed, simply call any
    // of these checks. If they fail, an error will be thrown inside of
    // which will be a message for the player.
    //
    // We catch that error and send the message to the player without any
    // harm or console errors to your plugin. That is intended and saves time.
    // ----------------------------------------------------------------------
    /**
     * 检查玩家是否为控制台，是则抛错
     *
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun checkConsole() {
        if (!this.isPlayer()) throw CommandException("&c" + SimpleLocalization.Commands.NO_CONSOLE)
    }

    /**
     * 检查当前发送者是否有给定权限
     *
     * @param perm
     * @throws CommandException
     */
    @Throws(CommandException::class)
    fun checkPerm(perm: String) {
        if (perm == null) {
            throw NullPointerException("perm is marked non-null but is null")
        }
        if (this.isPlayer() && !this.hasPerm(perm)) throw CommandException(
            this.getPermissionMessage().replace("{permission}", perm)
        )
    }

    /**
     * 检查给定发送者是否有给定权限
     *
     * @param sender
     * @param perm
     * @throws CommandException
     */
    @Throws(CommandException::class)
    fun checkPerm(sender: CommandSender, perm: String) {
        if (sender == null) {
            throw NullPointerException("sender is marked non-null but is null")
        }
        if (perm == null) {
            throw NullPointerException("perm is marked non-null but is null")
        }
        if (this.isPlayer() && !this.hasPerm(sender, perm)) throw CommandException(
            this.getPermissionMessage().replace("{permission}", perm)
        )
    }

    /**
     * 检查命令参数是否达到最小长度
     *
     * @param minimumLength
     * @param falseMessage
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun checkArgs(minimumLength: Int, falseMessage: String) {
        if (this.args.size < minimumLength) this.returnTell((if (Messenger.ENABLED) "" else "&c") + falseMessage)
    }

    /**
     * 便捷方法：条件不满足时，用 [SimpleLocalization.Commands.INVALID_ARGUMENT]
     * 消息为玩家返回命令
     */
    protected fun checkArgs(condition: Boolean) {
        this.checkBoolean(condition, SimpleLocalization.Commands.INVALID_ARGUMENT.replace("{label}", this.getLabel()))
    }

    /**
     * 检查给定布尔值是否为 true
     *
     * @param value
     * @param falseMessage
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun checkBoolean(value: Boolean, falseMessage: String) {
        if (!value) this.returnTell((if (Messenger.ENABLED) "" else "&c") + falseMessage)
    }

    /**
     * 检查给定布尔值是否为 true，否则返回 [returnInvalidArgs]
     *
     * @param value
     *
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun checkUsage(value: Boolean) {
        if (!value) this.returnInvalidArgs()
    }

    /**
     * 检查给定对象是否不为 null
     *
     * @param value
     * @param messageIfNull
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun checkNotNull(value: Any?, messageIfNull: String) {
        if (value == null) this.returnTell((if (Messenger.ENABLED) "" else "&c") + messageIfNull)
    }

    /**
     * 尝试按名称或字符串 UUID 查找离线玩家，若其从未玩过则向发送者发送错误消息，
     * 查找成功则运行指定回调。
     *
     * 离线玩家查找异步执行，回调同步执行。
     *
     * @param name 名称或字符串 UUID
     * @param syncCallback
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun findOfflinePlayer(name: String, syncCallback: Consumer<OfflinePlayer>) {
        if (name.length === 36 && name.get(8) === '-' && name.get(13) === '-' && name.get(18) === '-' && name.get(
                23
            ) === '-'
        ) {
            val uuid: UUID = try {
                UUID.fromString(name)
            } catch (ex: IllegalArgumentException) {
                this.returnTell("&cInvalid UUID \'" + name + "\'")
                return
            }
            this.findOfflinePlayer(uuid, syncCallback)
        } else this.runAsync(Runnable {
            val targetPlayer: OfflinePlayer = Bukkit.getOfflinePlayer(name)
            this.checkBoolean(
                targetPlayer != null && (targetPlayer.isOnline() || targetPlayer.hasPlayedBefore()),
                SimpleLocalization.Player.NOT_PLAYED_BEFORE.replace("{player}", name)
            )
            this.runLater(Runnable { syncCallback.accept(targetPlayer) })
        })
    }

    /**
     * 尝试按 UUID 查找离线玩家，将触发回调
     *
     * @param uniqueId
     * @param syncCallback
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun findOfflinePlayer(uniqueId: UUID, syncCallback: Consumer<OfflinePlayer>) {
        this.runAsync(Runnable {
            val foundPlayer: OfflinePlayer? = Remain.getOfflinePlayerByUUID(uniqueId)
            this.checkBoolean(
                foundPlayer != null && (foundPlayer.isOnline() || foundPlayer.hasPlayedBefore()),
                SimpleLocalization.Player.INVALID_UUID.replace("{uuid}", uniqueId.toString())
            )
            val targetPlayer: OfflinePlayer = foundPlayer!!
            this.runLater(Runnable { syncCallback.accept(targetPlayer) })
        })
    }

    /**
     * 尝试查找未隐身的在线玩家，失败时使用
     * [SimpleLocalization.Player.NOT_ONLINE] 处的消息
     *
     * @param name
     * @return
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun findPlayer(name: String): Player {
        return this.findPlayer(name, SimpleLocalization.Player.NOT_ONLINE)
    }

    /**
     * 尝试查找未隐身的在线玩家，失败时使用错误消息
     *
     * @param name
     * @param falseMessage
     * @return
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun findPlayer(name: String, falseMessage: String): Player {
        val player: Player? = this.findPlayerInternal(name)
        this.checkBoolean(
            player != null && player.isOnline() && !PlayerUtil.isVanished(player),
            falseMessage.replace("{player}", name)
        )
        return player!!
    }

    /**
     * 按给定参数索引返回玩家；参数不足时，若发送者是玩家则返回发送者。
     *
     * @param name
     * @return
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun findPlayerOrSelf(argsIndex: Int): Player {
        if (argsIndex >= this.args.size) {
            this.checkBoolean(this.isPlayer(), SimpleLocalization.Commands.CONSOLE_MISSING_PLAYER_NAME)
            return this.getPlayer()!!
        }
        val name: String = this.args[argsIndex]
        val player: Player? = this.findPlayerInternal(name)
        this.checkBoolean(
            player != null && player.isOnline(),
            SimpleLocalization.Player.NOT_ONLINE.replace("{player}", name)
        )
        return player!!
    }

    /**
     * 按给定名称返回玩家；名称为 null 时，若发送者是玩家则返回发送者。
     *
     * @param name
     * @return
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun findPlayerOrSelf(name: String): Player {
        if (name == null) {
            this.checkBoolean(this.isPlayer(), SimpleLocalization.Commands.CONSOLE_MISSING_PLAYER_NAME)
            return this.getPlayer()!!
        }
        val player: Player? = this.findPlayerInternal(name)
        this.checkBoolean(
            player != null && player.isOnline(),
            SimpleLocalization.Player.NOT_ONLINE.replace("{player}", name)
        )
        return player!!
    }

    /**
     * 对 Bukkit.getPlayer(name) 的简单调用，若你有按名称获取玩家的
     * 自定义实现可重写它。
     *
     * 用法示例：ChatControl 也可按昵称查找玩家
     *
     * @param name
     * @return
     */
    protected open fun findPlayerInternal(name: String): Player? {
        return Bukkit.getPlayer(name)
    }

    /**
     * 尝试将给定输入（如 1 hour）转换为
     * [SimpleTime] 对象
     *
     * @param raw
     * @return
     */
    protected fun findTime(raw: String): SimpleTime? {
        try {
            return SimpleTime.from(raw)
        } catch (ex: IllegalArgumentException) {
            this.returnTell(SimpleLocalization.Commands.INVALID_TIME.replace("{input}", raw))
            return null
        }
    }

    /**
     * 尝试将给定名称转换为 Bukkit 世界，
     * 若该世界不存在则发送本地化错误消息。
     *
     * @param name
     * @return
     */
    protected fun findWorld(name: String): World {
        if ("~".equals(name)) {
            this.checkBoolean(this.isPlayer(), SimpleLocalization.Commands.CANNOT_AUTODETECT_WORLD)
            return this.getPlayer()!!.getWorld()
        }
        val world: World? = Bukkit.getWorld(name)
        this.checkNotNull(
            world,
            SimpleLocalization.Commands.INVALID_WORLD.replace("{world}", name)
                .replace("{available}", Common.join(Bukkit.getWorlds()))
        )
        return world!!
    }

    /**
     * 尝试将给定名称解析为 CompMaterial，现代和旧版材质均可：
     * MONSTER_EGG 和 SHEEP_SPAWN_EGG
     *
     * 可用 {enum} 或 {item} 变量替换给定名称
     *
     * @param name
     * @param falseMessage
     * @return
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun findMaterial(name: String, falseMessage: String): CompMaterial {
        val found: CompMaterial? = CompMaterial.fromString(name)
        this.checkNotNull(found, falseMessage.replace("{enum}", name).replace("{item}", name))
        return found!!
    }

    /**
     * 查找某类型的枚举，失败则向玩家打印错误消息。
     * 可在错误消息中用 {enum} 变量表示名称参数
     *
     * @param T
     * @param enumType
     * @param enumValue
     * @param falseMessage
     * @return
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun <T : Enum<T>> findEnum(enumType: Class<T>, enumValue: String, falseMessage: String): T {
        return this.findEnum(enumType, enumValue, null, falseMessage)
    }

    /**
     * 查找某类型的枚举，失败则向玩家打印错误消息。
     * 可在错误消息中用 {enum} 变量表示名称参数
     *
     * 也可用条件过滤某些枚举，若你的函数对它们返回 false，
     * 则视作它们不存在
     *
     * @param T
     * @param enumType
     * @param enumValue
     * @param condition
     * @param falseMessage
     * @return
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun <T : Enum<T>> findEnum(
        enumType: Class<T>,
        enumValue: String,
        condition: Function<T, Boolean>?,
        falseMessage: String
    ): T {
        var found: T? = null
        try {
            found = ReflectionUtil.lookupEnum(enumType, enumValue)
            if (condition != null && !condition.apply(found!!)) found = null
        } catch (t: Throwable) {
        }
        // Not found, pass through below to error out
        this.checkNotNull(
            found,
            falseMessage.replace("{enum}", enumValue).replace("{available}", Common.join(enumType.getEnumConstants()))
        )
        return found!!
    }

    /**
     * 便捷方法：解析介于两界限之间的数字。
     * 可在消息中用 {min} 和 {max} 自动替换
     *
     * @param index
     * @param min
     * @param max
     * @param falseMessage
     * @return
     */
    protected fun findNumber(index: Int, min: Int, max: Int, falseMessage: String): Int {
        return this.findNumber(Int::class.javaObjectType, index, min, max, falseMessage)
    }

    /**
     * 便捷方法：解析给定参数索引处的数字
     *
     * @param index
     * @param falseMessage
     * @return
     */
    protected fun findNumber(index: Int, falseMessage: String): Int {
        return this.findNumber(Int::class.javaObjectType, index, falseMessage)
    }

    /**
     * 便捷方法：解析介于两界限之间的任意数字类型。
     * 数字可为支持 valueOf(String) 方法的任意类型。
     * 可在消息中用 {min} 和 {max} 自动替换
     *
     * @param T
     * @param numberType
     * @param index
     * @param min
     * @param max
     * @param falseMessage
     * @return
     */
    protected fun <T> findNumber(
        numberType: Class<T>,
        index: Int,
        min: T,
        max: T,
        falseMessage: String
    ): T where T : Number, T : Comparable<T> {
        var falseMessage: String = falseMessage
        falseMessage = falseMessage.replace("{min}", min.toString() + "").replace("{max}", max.toString() + "")
        val number: T = this.findNumber(numberType, index, falseMessage)
        this.checkBoolean(number.compareTo(min) >= 0 && number.compareTo(max) <= 0, falseMessage)
        return number
    }

    /**
     * 便捷方法：解析给定参数索引处的任意数字类型。
     * 数字可为支持 valueOf(String) 方法的任意类型
     *
     * @param T
     * @param numberType
     * @param index
     * @param falseMessage
     * @return
     */
    protected fun <T : Number> findNumber(numberType: Class<T>, index: Int, falseMessage: String): T {
        this.checkBoolean(index < this.args.size, falseMessage)
        try {
            return numberType.getMethod("valueOf", String::class.java).invoke(
                null,
                this.args[index]
            ) as T // Method valueOf is part of all main Number sub classes, eg. Short, Integer, Double, etc.
        } catch (e: IllegalAccessException) {
            e.printStackTrace()
        } catch (e: NoSuchMethodException) {
            e.printStackTrace()
        } catch (e: InvocationTargetException) {
            // Print stack trace for all exceptions, except NumberFormatException
            // NumberFormatException is expected to happen, in this case we just want to display falseMessage without stack trace
            if (e.cause !is NumberFormatException) e.printStackTrace()
        }
        throw CommandException(
            this.replacePlaceholders(
                (if (Messenger.ENABLED) "" else "&c") + falseMessage.replace(
                    "{number}",
                    this.args[index]
                )
            )
        )
    }

    /**
     * 便捷方法：解析给定参数索引处的布尔值
     *
     * @param index
     * @param invalidMessage
     * @return
     */
    protected fun findBoolean(index: Int, invalidMessage: String): Boolean {
        this.checkBoolean(index < this.args.size, invalidMessage)
        if (this.args[index].equals("true", ignoreCase = true)) return true
        else if (this.args[index].equals("false", ignoreCase = true)) return false
        throw CommandException(this.replacePlaceholders((if (Messenger.ENABLED) "" else "&c") + invalidMessage))
    }

    // ----------------------------------------------------------------------
    // Other checks
    // ----------------------------------------------------------------------
    /**
     * 便捷检查：快速判断发送者是否有
     * 给定权限。
     *
     * 提示：如需更完整的检查，请用 [checkPerm]，
     * 对方无权限时会自动返回你的命令。
     *
     * @param permission
     * @return
     */
    protected open fun hasPerm(permission: String?): Boolean {
        if (permission == null) return true
        return this.hasPerm(this.getSender(), permission)
    }

    /**
     * 便捷检查：快速判断发送者是否有
     * 给定权限。
     *
     * 提示：如需更完整的检查，请用 [checkPerm]，
     * 对方无权限时会自动返回你的命令。
     *
     * @param sender
     * @param permission
     * @return
     */
    protected open fun hasPerm(sender: CommandSender?, permission: String?): Boolean {
        return if (permission == null) true else PlayerUtil.hasPerm(
            sender ?: throw FoException("Cannot call PlayerUtil#hasPerm() for null sender!"),
            permission.replace("{label}", this.getLabel())
        )
    }

    // ----------------------------------------------------------------------
    // Messaging
    // ----------------------------------------------------------------------
    /**
     * 向玩家发送消息
     * @see Replacer.replaceArray
     *
     * @param message
     * @param replacements
     */
    protected fun tellReplaced(message: String, vararg replacements: Any) {
        this.tell(Replacer.replaceArray(message, replacements))
    }

    /**
     * 向发送者发送交互式聊天组件，不替换任何特殊
     * 变量，只是执行 [SimpleComponent.send] 方法
     * 作为快捷方式
     *
     * @param components
     */
    protected fun tell(components: MutableList<SimpleComponent>) {
        if (components != null) this.tell(*components.toTypedArray())
    }

    /**
     * 向发送者发送交互式聊天组件，不替换任何特殊
     * 变量，只是执行 [SimpleComponent.send] 方法
     * 作为快捷方式
     *
     * @param components
     */
    protected fun tell(vararg components: SimpleComponent) {
        if (components != null) for (component in components) component.send(this.getSender())
    }

    /**
     * 向玩家发送消息列表
     *
     * @param messages
     */
    protected fun tell(messages: MutableCollection<String>) {
        if (messages != null) this.tell(*messages.toTypedArray())
    }

    /**
     * 向玩家发送无插件前缀的多行消息。
     *
     * @param messages
     */
    protected fun tellNoPrefix(messages: MutableCollection<String>) {
        this.tellNoPrefix(*messages.toTypedArray())
    }

    /**
     * 向玩家发送无插件前缀的多行消息。
     *
     * @param messages
     */
    protected fun tellNoPrefix(vararg messages: String) {
        val oldLocalPrefix: String? = this.tellPrefix
        this.tellPrefix = ""
        this.tell(*messages)
        this.tellPrefix = oldLocalPrefix
    }

    /**
     * 向玩家发送多行消息，3 行及以上时省略前缀
     *
     * @param messages
     */
    protected fun tell(vararg messages: String) {
        if (messages == null) return
        val oldTellPrefix: String = Common.getTellPrefix()
        val tellPrefix: String? = this.tellPrefix
        if (tellPrefix != null) Common.setTellPrefix(tellPrefix)
        try {
            val replacedMessages: Array<String> = this.replacePlaceholders(arrayOf(*messages))
            if (replacedMessages.size > 2) Common.tellNoPrefix(this.getSender(), *replacedMessages)
            else Common.tell(this.getSender(), *replacedMessages)
        } finally {
            Common.setTellPrefix(oldTellPrefix)
        }
    }

    /**
     * 向玩家发送无前缀消息
     *
     * @param message
     */
    protected fun tellSuccess(message: String) {
        var message: String = message
        if (message != null) {
            message = this.replacePlaceholders(message)
            Messenger.success(this.getSender(), message)
        }
    }

    /**
     * 向玩家发送无前缀消息
     *
     * @param message
     */
    protected fun tellInfo(message: String) {
        var message: String = message
        if (message != null) {
            message = this.replacePlaceholders(message)
            Messenger.info(this.getSender(), message)
        }
    }

    /**
     * 向玩家发送无前缀消息
     *
     * @param message
     */
    protected fun tellWarn(message: String) {
        var message: String = message
        if (message != null) {
            message = this.replacePlaceholders(message)
            Messenger.warn(this.getSender(), message)
        }
    }

    /**
     * 向玩家发送无前缀消息
     *
     * @param message
     */
    protected fun tellError(message: String) {
        var message: String = message
        if (message != null) {
            message = this.replacePlaceholders(message)
            Messenger.error(this.getSender(), message)
        }
    }

    /**
     * 向玩家发送无前缀消息
     *
     * @param message
     */
    protected fun tellQuestion(message: String) {
        var message: String = message
        if (message != null) {
            message = this.replacePlaceholders(message)
            Messenger.question(this.getSender(), message)
        }
    }

    /**
     * 便捷方法：用 [SimpleLocalization.Commands.INVALID_ARGUMENT]
     * 消息为玩家返回命令
     */
    protected fun returnInvalidArgs() {
        this.tellError(SimpleLocalization.Commands.INVALID_ARGUMENT.replace("{label}", this.getLabel()))
        throw CommandException()
    }

    /**
     * 向玩家发送消息并抛出消息错误，阻止继续执行
     *
     * @param messages
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun returnTell(messages: MutableCollection<String>) {
        this.returnTell(*messages.toTypedArray())
    }

    /**
     * 向玩家发送消息并抛出消息错误，阻止继续执行
     *
     * @param messages
     * @throws CommandException
     */
    @Throws(CommandException::class)
    protected fun returnTell(vararg messages: String) {
        throw CommandException(*this.replacePlaceholders(arrayOf(*messages)))
    }

    /**
     * 呵呵呵，向发送者返回命令用法
     *
     * @throws InvalidCommandArgException
     */
    @Throws(InvalidCommandArgException::class)
    protected fun returnUsage() {
        throw InvalidCommandArgException()
    }

    // ----------------------------------------------------------------------
    // Placeholder
    // ----------------------------------------------------------------------
    /**
     * 替换全部消息中的占位符。
     * 要修改它们请重写 [replacePlaceholders]
     *
     * @param messages
     * @return
     */
    protected fun replacePlaceholders(messages: Array<String>): Array<String> {
        for (i in messages.indices) messages[i] =
            this.replacePlaceholders(messages[i]).replace("{prefix}", Common.getTellPrefix())
        return messages
    }

    /**
     * 替换消息中的占位符
     *
     * @param message
     * @return
     */
    protected open fun replacePlaceholders(message: String): String {
        // Replace basic labels
        var message: String = message
        message = this.replaceBasicPlaceholders0(message)
        // Replace {X} with arguments
        for (i in this.args.indices) message = message.replace("{" + i + "}", Common.getOrEmpty(this.args[i]))
        return message
    }

    /**
     * 替换 {label} 和 {sublabel} 的内部方法
     *
     * @param message
     * @return
     */
    private fun replaceBasicPlaceholders0(message: String): String {
        // First, replace label and sublabel
        var message: String = message
        message = message.replace("{label}", Common.getOrDefault(this.label, this.label))
            .replace("{current_label}", Common.getOrDefault(this.currentLabel ?: this.label, this.label)).replace(
                "{sublabel}",
                if (this is SimpleSubCommand) (this as SimpleSubCommand).getSublabels()[0] else if (this.args.size > 0) this.args[0] else super.getLabel()
            ).replace(
                "{current_sublabel}",
                if (this is SimpleSubCommand) (this as SimpleSubCommand).getSublabel() else if (this.args.size > 0) this.args[0] else super.getLabel()
            )
        // Replace hard variables
        message = Variables.replace(message, null)
        return message
    }

    /**
     * 安全更新参数的工具方法，若位置过高则扩充参数
     *
     * 用于占位符
     *
     * @param position
     * @param value
     */
    protected fun setArg(position: Int, value: String) {
        if (this.args.size <= position) this.args = Arrays.copyOf(this.args, position + 1)
        this.args[position] = value
    }

    /**
     * 返回参数中最后一个词的便捷方法
     *
     * @return
     */
    protected fun getLastArg(): String {
        return if (this.args.size > 0) this.args[this.args.size - 1] else ""
    }

    /**
     * 复制并返回 [args] 中从给定范围
     * 到末尾的参数
     *
     * @param from
     * @return
     */
    protected fun rangeArgs(from: Int): Array<String> {
        return this.rangeArgs(from, this.args.size)
    }

    /**
     * 复制并返回 [args] 中从给定范围
     * 到给定末尾的参数
     *
     * @param from
     * @param to
     * @return
     */
    protected fun rangeArgs(from: Int, to: Int): Array<String> {
        return Arrays.copyOfRange(this.args, from, to)
    }

    /**
     * 复制并返回 [args] 中从给定范围
     * 到末尾并用空格连接的参数
     *
     * @param from
     * @return
     */
    protected fun joinArgs(from: Int): String {
        return this.joinArgs(from, this.args.size)
    }

    /**
     * 复制并返回 [args] 中从给定范围
     * 到给定末尾并用空格连接的参数
     *
     * @param from
     * @param to
     * @return
     */
    protected fun joinArgs(from: Int, to: Int): String {
        var message: String = ""
        var i: Int = from
        while (i < this.args.size && i < to) {
            message += this.args[i].toString() + (if (i + 1 == this.args.size) "" else " ")
            i++
        }
        return message
    }

    // ----------------------------------------------------------------------
    // Tab completion
    // ----------------------------------------------------------------------
    /**
     * 当给定发送者用给定参数输入命令时显示 tab 补全建议。
     *
     * 仅当发送者拥有 [getPermission] 时才显示 tab 补全
     *
     * @param sender
     * @param alias
     * @param args
     * @param location
     * @return
     */
    @Deprecated("请勿使用")
    @Throws(IllegalArgumentException::class)
    override fun tabComplete(
        sender: CommandSender,
        alias: String,
        args: Array<String>,
        location: Location?
    ): MutableList<String> {
        return this.tabComplete(sender, alias, args)
    }

    /**
     * 当给定发送者用给定参数输入命令时显示 tab 补全建议。
     *
     * 仅当发送者拥有 [getPermission] 时才显示 tab 补全
     *
     * @param sender
     * @param alias
     * @param args
     * @return
     */
    @Throws(IllegalArgumentException::class)
    override fun tabComplete(sender: CommandSender, alias: String, args: Array<String>): MutableList<String> {
        this.sender = sender
        this.currentLabel = alias
        this.args = args
        if (this.hasPerm(this.getPermission())) {
            val suggestions: MutableList<String>? = this.tabComplete()
            // Return online player names when suggestions are null - simulate Bukkit behaviour
            return suggestions ?: this.completeLastWordPlayerNames()
        }
        return ArrayList()
    }

    /**
     * 重写此方法以支持命令的 tab 补全。
     *
     * 然后可照常使用 [SimpleCommand] 类中的 "sender"、"label" 或 "args" 字段，
     * 并返回 tab 补全建议列表。
     *
     * 我们已检查 [getPermission]，仅当
     * 发送者拥有权限时才调用此方法。
     *
     * 提示：为方便起见，请使用 [completeLastWord] 和
     * [getLastArg] 方法（位于 [SimpleCommand] 中）
     *
     * @return 要补全的建议列表，或 null（自动补全玩家名）
     */
    protected open fun tabComplete(): MutableList<String>? {
        return null
    }

    /**
     * 便捷方法：补全发送者可见且未隐身的全部玩家名。
     *
     * 提示：直接返回 null 效果相同
     *
     * @return
     */
    protected open fun completeLastWordPlayerNames(): MutableList<String> {
        return TabUtil.complete(
            this.getLastArg(),
            if (this.isPlayer()) Common.getPlayerNames(false) else Common.getPlayerNames()
        )
    }

    /**
     * 补全全部世界名的便捷方法
     *
     * @return
     */
    protected open fun completeLastWordWorldNames(): MutableList<String> {
        return this.completeLastWord(Common.getWorldNames())
    }

    /**
     * 便捷方法：用给定建议自动补全最后一个词。
     * 我们会排序并只选择最后一个词
     * 开头匹配的建议。
     *
     * @param T
     * @param suggestions
     * @return
     */
    @SafeVarargs
    protected fun <T> completeLastWord(vararg suggestions: T): MutableList<String> {
        return TabUtil.complete(this.getLastArg(), suggestions)
    }

    /**
     * 便捷方法：用给定建议自动补全最后一个词。
     * 我们会排序并只选择最后一个词
     * 开头匹配的建议。
     *
     * @param T
     * @param suggestions
     * @return
     */
    protected fun <T> completeLastWord(suggestions: Iterable<T>): MutableList<String> {
        val list: MutableList<T> = ArrayList()
        for (suggestion in suggestions) list.add(suggestion)
        val array: Array<Any?> = Array(list.size) { index -> list[index] }
        return TabUtil.complete(this.getLastArg(), *array)
    }

    /**
     * 便捷方法：用给定建议（先转为字符串）自动补全
     * 最后一个词。我们会排序并只选择最后一个词
     * 开头匹配的建议。
     *
     * @param T
     * @param suggestions
     * @param toString
     * @return
     */
    protected fun <T> completeLastWord(suggestions: Iterable<T>, toString: Function<T, String>): MutableList<String> {
        val list: MutableList<String> = ArrayList()
        for (suggestion in suggestions) list.add(toString.apply(suggestion))
        return TabUtil.complete(this.getLastArg(), *list.toTypedArray())
    }

    // ----------------------------------------------------------------------
    // Temporary variables and safety
    // ----------------------------------------------------------------------
    /**
     * 尝试将发送者作为玩家获取，仅当发送者确为玩家时有效，
     * 否则返回 null
     *
     * @return
     */
    protected fun getPlayer(): Player? {
        return if (this.isPlayer()) this.getSender() as Player else null
    }

    /**
     * 返回发送者是否为存活玩家
     *
     * @return
     */
    protected fun isPlayer(): Boolean {
        return this.sender is Player
    }

    /**
     * 设置该命令 tell 消息中使用的自定义前缀。
     * 这会覆盖 [Common.getTellPrefix]，但若
     * [addTellPrefix] 被禁用则无效
     *
     * @param tellPrefix
     */
    protected fun setTellPrefix(tellPrefix: String) {
        this.tellPrefix = tellPrefix
    }

    /**
     * 设置运行该命令所需的最少参数
     *
     * @param minArguments
     */
    protected fun setMinArguments(minArguments: Int) {
        Valid.checkBoolean(minArguments >= 0, "Minimum arguments must be 0 or greater")
        this.minArguments = minArguments
    }

    /**
     * 设置同一玩家再次执行该命令前的等待时间
     *
     * @param cooldown
     * @param unit
     */
    protected fun setCooldown(cooldown: Int, unit: TimeUnit) {
        Valid.checkBoolean(cooldown >= 0, "Cooldown must be >= 0 for /" + this.getLabel())
        this.cooldownSeconds = unit.toSeconds(cooldown.toLong()).toInt()
    }

    /**
     * 设置绕过冷却的权限，仅在已设置 [setCooldown] 时有效
     *
     * @param cooldownBypassPermission
     */
    protected fun setCooldownBypassPermission(cooldownBypassPermission: String) {
        this.cooldownBypassPermission = cooldownBypassPermission
    }

    /**
     * 设置自定义冷却消息，默认使用 [SimpleLocalization.Commands.COOLDOWN_WAIT] 中的消息
     *
     * 用 {duration} 动态替换剩余时间
     *
     * @param cooldownMessage
     */
    protected fun setCooldownMessage(cooldownMessage: String) {
        this.cooldownMessage = cooldownMessage
    }

    /**
     * 获取该命令的权限，你设置的或本地化中的
     */
    override fun getPermissionMessage(): String {
        return Common.getOrDefault<String>(
            super.getPermissionMessage() ?: SimpleLocalization.NO_PERMISSION,
            SimpleLocalization.NO_PERMISSION
        )
    }

    /**
     * 默认检查玩家是否有你在 setPermission 中设置的权限。
     *
     * 若为 null，我们检查以下权限：
     * {yourpluginname}.command.{label}（[SimpleCommand] 用）
     * {yourpluginname}.command.{label}.{sublabel}（[SimpleSubCommand] 用）
     *
     * 我们会自动处理缺权限的情况，玩家无权限时
     * 返回无权限消息。
     *
     * @return
     */
    override fun getPermission(): String? {
        val permission: String? = this.permission
        return if (permission == null) null else this.replaceBasicPlaceholders0(permission)
    }

    /**
     * 获取不替换变量的权限
     *
     * @return
     */
    @Deprecated("仅供内部使用")
    protected fun getRawPermission(): String? {
        return this.permission
    }

    /**
     * 设置运行该命令所需的权限。若将权限设为
     * null，我们将不要求任何权限（不安全）。
     *
     * @param permission
     */
    override fun setPermission(permission: String?) {
        // Apparently Spigot/Paper sends "Unknown" command when this is set
        //super.setPermission(permission);
        this.permission = permission
    }

    /**
     * 获取该命令的发送者
     *
     * @return
     */
    protected fun getSender(): CommandSender {
        val sender: CommandSender? = this.sender
        if (sender == null) throw FoException("Sender cannot be null")
        return sender
    }

    /**
     * 获取该命令的别名
     */
    override fun getAliases(): MutableList<String> {
        return super.getAliases()
    }

    /**
     * 获取该命令的描述
     */
    override fun getDescription(): String {
        return super.getDescription()
    }

    /**
     * 获取该命令的名称
     */
    override fun getName(): String {
        return super.getName()
    }

    /**
     * 获取该命令的用法消息
     */
    override fun getUsage(): String {
        val bukkitUsage: String = super.getUsage()
        return if (bukkitUsage.equals("/" + this.getLabel()) || bukkitUsage.equals("/" + this.getCurrentLabel())) "" else bukkitUsage
    }

    /**
     * 获取该命令最近使用的标签
     */
    override fun getLabel(): String {
        return this.label
    }

    /**
     * 更新该命令的标签
     */
    override fun setLabel(label: String): Boolean {
        this.currentLabel = label
        return super.setLabel(label)
    }

    /**
     * 获取命令创建时或最后更新时的标签
     *
     * @return
     */
    fun getCurrentLabel(): String {
        return Common.getOrDefault(this.currentLabel ?: this.label, this.label)
    }

    /**
     * 设置是否在 [getMinArguments] 中及
     * 首个参数为 "help" 或 "?" 时自动显示用法参数
     *
     * 默认为 true
     *
     * @param autoHandleHelp
     */
    protected fun setAutoHandleHelp(autoHandleHelp: Boolean) {
        this.autoHandleHelp = autoHandleHelp
    }

    // ----------------------------------------------------------------------
    // Scheduling
    // ----------------------------------------------------------------------
    /**
     * 延后运行给定任务，支持 checkX 方法，
     * 我们会自动处理向玩家发送消息
     *
     * @param runnable
     * @return
     */
    protected fun runLater(runnable: Runnable): BukkitTask? {
        return Common.runLater({ this.delegateTask(runnable) })
    }

    /**
     * 延后运行给定任务，支持 checkX 方法，
     * 我们会自动处理向玩家发送消息
     *
     * @param delayTicks
     * @param runnable
     * @return
     */
    protected fun runLater(delayTicks: Int, runnable: Runnable): BukkitTask? {
        return Common.runLater(delayTicks, { this.delegateTask(runnable) })
    }

    /**
     * 异步运行给定任务，支持 checkX 方法，
     * 我们会自动处理向玩家发送消息
     *
     * @param runnable
     * @return
     */
    protected fun runAsync(runnable: Runnable): BukkitTask? {
        return Common.runAsync({ this.delegateTask(runnable) })
    }

    /**
     * 异步运行给定任务，支持 checkX 方法，
     * 我们会自动处理向玩家发送消息
     *
     * @param delayTicks
     * @param runnable
     * @return
     */
    protected fun runAsync(delayTicks: Int, runnable: Runnable): BukkitTask? {
        return Common.runLaterAsync(delayTicks, { this.delegateTask(runnable) })
    }

    /*
	 * A helper method to catch command-related exceptions from runnables
	 */
    private fun delegateTask(runnable: Runnable) {
        try {
            runnable.run()
        } catch (ex: CommandException) {
            if (ex.getMessages() != null) for (message in ex.getMessages()) if (Messenger.ENABLED) Messenger.error(
                this.sender!!,
                message
            )
            else Common.tell(this.sender!!, message)
        } catch (t: Throwable) {
            val errorMessage: String = SimpleLocalization.Commands.ERROR.replace("{error}", t.toString())
            if (Messenger.ENABLED) Messenger.error(this.sender!!, errorMessage)
            else Common.tell(this.sender!!, errorMessage)
            throw t
        }
    }

    override fun equals(other: Any?): Boolean {
        if (other !is SimpleCommand) return false
        return other.getLabel().equals(this.getLabel()) && other.getAliases().equals(this.getAliases())
    }

    override fun toString(): String {
        return "Command{label=/" + this.label + "}"
    }

    /**
     * 运行该命令所需的最少参数
     */
    open fun getMinArguments(): Int {
        return this.minArguments
    }

    /**
     * 再次运行该命令前的冷却时间
     */
    open fun getCooldownSeconds(): Int {
        return this.cooldownSeconds
    }

    /**
     * 玩家绕过该命令冷却的权限（若已设置冷却）
     */
    open fun getCooldownBypassPermission(): String? {
        return this.cooldownBypassPermission
    }

    companion object {
        /**
         * 表示禁用 tab 补全的空列表
         */
        @JvmField
        protected val NO_COMPLETE: MutableList<String> = Collections.unmodifiableList(ArrayList())

        /**
         * 默认权限格式：{pluginName}.command.{label}
         */
        private var defaultPermission: String = SimplePlugin.getNamed().lowercase() + ".command.{label}"

        /**
         * 返回默认权限格式
         *
         * @return
         */
        @JvmStatic
        fun getDefaultPermission(): String {
            return defaultPermission
        }

        /**
         * 设置默认权限格式
         *
         * @param permission
         */
        @JvmStatic
        fun setDefaultPermission(permission: String) {
            defaultPermission = permission
        }

        /*
	 * Split the given label by | and get the first part, used as the main label
	 */
        private fun parseLabel0(label: String): String {
            Valid.checkNotNull(label, "Label must not be null!")
            return label.split("(\\||\\/)")[0]
        }

        /*
	 * Split the given label by | and use the second and further parts as aliases
	 */
        private fun parseAliases0(label: String): MutableList<String> {
            val aliases: MutableList<String> = label.split("(\\||\\/)").toMutableList()
            return if (aliases.size > 0) aliases.subList(1, aliases.size).toMutableList() else ArrayList()
        }

        /*
	 * Return the first index from the list or thrown an error if list empty
	 */
        private fun parseLabelList0(labels: StrictList<String>): String {
            Valid.checkBoolean(!labels.isEmpty(), "Command label must not be empty!")
            return labels.get(0)
        }
    }
}
