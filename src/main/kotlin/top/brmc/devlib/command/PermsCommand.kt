package top.brmc.devlib.command

import java.util.ArrayList
import top.brmc.devlib.Common
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.command.annotation.Permission
import top.brmc.devlib.command.annotation.PermissionGroup
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.model.ChatPaginator
import top.brmc.devlib.model.Replacer
import top.brmc.devlib.model.SimpleComponent
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.settings.SimpleLocalization.Commands

/**
 * 简单的预定义命令，用于快速列出插件使用的所有权限，
 * 前提是权限存放在某个类中。
 */
class PermsCommand(classToList: Class<*>, variables: SerializedMap) : SimpleSubCommand("permissions|perms") {
    /*
	 * Classes with permissions listed as fields
	 */
    private val classToList: Class<*>

    /*
	 * Special variables to replace in the annotation of each permission field in permissions class
	 */
    private val variables: SerializedMap

    /**
     * 使用给定类创建新的 "permisions|perms" 子命令，
     * 自动替换该类中 \@PermissionGroup 注解里的 {label}。
     *
     * 该命令的权限设为 "{yourPluginName}.command.permissions"。
     *
     * @param classToList
     */
    constructor(classToList: Class<*>) : this(classToList, SerializedMap()) {
        if (classToList == null) {
            throw NullPointerException("classToList is marked non-null but is null")
        }
    }

    /**
     * 使用给定类创建新的 "permisions|perms" 子命令，
     * 自动替换该类中 \@PermissionGroup 注解里的 {label}，
     * 以及你使用该命令的自定义权限。
     *
     * @param classToList
     * @param permission
     */
    constructor(classToList: Class<*>, permission: String) : this(classToList, SerializedMap()) {
        if (classToList == null) {
            throw NullPointerException("classToList is marked non-null but is null")
        }
        this.setPermission(permission)
    }

    /**
     * 使用给定类及给定变量创建新的 "permisions|perms" 子命令，
     * 变量用于替换该类中 \@PermissionGroup 注解里的内容。
     *
     * 我们尝试用主命令别名替换 {label}，并将该命令的权限
     * 设为 "{yourPluginName}.command.permissions"。
     *
     * @param classToList
     * @param variables
     */
    init {
        if (classToList == null) {
            throw NullPointerException("classToList is marked non-null but is null")
        }
        this.classToList = classToList
        this.variables = variables
        val mainCommand: SimpleCommandGroup? = SimplePlugin.getInstance().getMainCommand()
        if (!this.variables.containsKey("label") && mainCommand != null) this.variables.put("label", mainCommand.getLabel())
        this.setPermission(SimplePlugin.getNamed().lowercase() + ".command.permissions")
        this.setDescription(Commands.PERMS_DESCRIPTION)
        this.setUsage(Commands.PERMS_USAGE)
        // Invoke to check for errors early
        this.list()
    }

    protected override fun onCommand() {
        val phrase: String? = if (this.args.size > 0) this.joinArgs(0) else null
        ChatPaginator(15).setPluginDevLibHeader(Commands.PERMS_HEADER).setPages(this.list(phrase)).send(this.getSender())
    }

    /*
	 * Iterate through all classes and superclasses in the given classes and fill their permissions
	 */
    private fun list(): MutableList<SimpleComponent> {
        return this.list(null)
    }

    /*
	 * Iterate through all classes and superclasses in the given classes and fill their permissions
	 * that match the given phrase
	 */
    private fun list(phrase: String?): MutableList<SimpleComponent> {
        val messages: MutableList<SimpleComponent> = ArrayList()
        var iteratedClass: Class<*> = this.classToList
        try {
            do this.listIn(iteratedClass, messages, phrase)
            while (!(iteratedClass.getSuperclass().also { iteratedClass = it }).isAssignableFrom(Any::class.java))
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return messages
    }

    /*
	 * Find annotations and compile permissions list from the given class and given existing
	 * permissions that match the given phrase
	 */
    @Throws(ReflectiveOperationException::class)
    private fun listIn(clazz: Class<*>, messages: MutableList<SimpleComponent>, phrase: String?) {
        val group: PermissionGroup? = clazz.getAnnotation(PermissionGroup::class.java)
        if (!messages.isEmpty() && !clazz.isAnnotationPresent(PermissionGroup::class.java)) throw FoException("Please place @PermissionGroup over " + clazz)
        messages.add(
            SimpleComponent.of("&7- " + (if (messages.isEmpty()) Commands.PERMS_MAIN else group!!.value) + " " + Commands.PERMS_PERMISSIONS)
                .onClickOpenUrl("")
        )
        for (field in clazz.getDeclaredFields()) {
            if (!field.isAnnotationPresent(Permission::class.java)) continue
            val annotation: Permission = field.getAnnotation(Permission::class.java)
            val info: String =
                Replacer.replaceVariables(Common.split(annotation.value, 50).joinToString("\n"), this.variables)
            val def: Boolean = annotation.def
            if (info.contains("{") && info.contains("}")) throw FoException("Forgotten unreplaced variable in " + info + " for field " + field + " in " + clazz)
            val node: String = Replacer.replaceVariables(field.get(null) as String, this.variables)
            val has: Boolean = if (this.sender == null) false else this.hasPerm(node)
            if (phrase == null || node.contains(phrase)) messages.add(
                SimpleComponent.of("  " + (if (has) "&a" else "&7") + node + (if (def) " " + Commands.PERMS_TRUE_BY_DEFAULT else ""))
                    .onClickOpenUrl("").onHover(
                        Commands.PERMS_INFO + info,
                        Commands.PERMS_DEFAULT + (if (def) Commands.PERMS_YES else Commands.PERMS_NO),
                        Commands.PERMS_APPLIED + (if (has) Commands.PERMS_YES else Commands.PERMS_NO)
                    )
            )
        }
        for (inner in clazz.getDeclaredClasses()) {
            messages.add(SimpleComponent.of("&r "))
            this.listIn(inner, messages, phrase)
        }
    }

    /**
     * @see top.brmc.devlib.command.SimpleCommand.tabComplete
     */
    protected override fun tabComplete(): MutableList<String> {
        return NO_COMPLETE
    }
}
