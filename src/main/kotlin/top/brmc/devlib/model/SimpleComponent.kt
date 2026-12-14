package top.brmc.devlib.model

import java.util.ArrayList
import java.util.regex.Pattern
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.ChatUtil
import top.brmc.devlib.Common
import top.brmc.devlib.PlayerUtil
import top.brmc.devlib.SerializeUtil
import top.brmc.devlib.SerializeUtil.Mode
import top.brmc.devlib.Valid
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.debug.Debugger
import top.brmc.devlib.event.SimpleComponentSendEvent
import top.brmc.devlib.exception.FoScriptException
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain
import net.md_5.bungee.api.ChatColor
import net.md_5.bungee.api.chat.BaseComponent
import net.md_5.bungee.api.chat.ClickEvent
import net.md_5.bungee.api.chat.ClickEvent.Action
import net.md_5.bungee.api.chat.HoverEvent
import net.md_5.bungee.api.chat.TextComponent

/**
 * 发送交互式聊天消息的一种非常简单的方式
 */
class SimpleComponent : ConfigSerializable {
    /**
     * 之前的组件
     */
    private val pastComponents: MutableList<Part> = ArrayList()

    /**
     * 当前正在创建的组件
     */
    private lateinit var currentComponent: Part

    /**
     * 此组件是否每次都调用 [SimpleComponentSendEvent]？默认为 false
     */
    private var firingEvent: Boolean = false

    /**
     * 此组件是否忽略空组件？默认为 false
     */
    private var ignoreEmpty: Boolean = false

    /**
     * 创建新的交互式聊天组件
     *
     * @param text
     */
    private constructor(text: String) {
        // Inject the center element here already
        var text: String = text
        if (Common.stripColors(text).startsWith("<center>")) text = ChatUtil.center(text.replace("<center>", "").trim())
        this.currentComponent = Part(text)
    }

    /**
     * 反序列化时使用的私有构造器
     */
    private constructor()

    // --------------------------------------------------------------------
    // Events
    // --------------------------------------------------------------------
    /**
     * 添加显示文本事件
     *
     * @param texts
     * @return
     */
    fun onHover(texts: MutableCollection<String>): SimpleComponent {
        return this.onHover(*Common.toArray(texts))
    }

    /**
     * 添加显示文本的悬停事件
     *
     * @param lines
     * @return
     */
    fun onHover(vararg lines: String): SimpleComponent {
        // I don't know why we have to wrap this inside new text component but we do this
        // to properly reset bold and other decoration colors
        val joined: String = Common.colorize(lines.joinToString("\n"))
        this.currentComponent.hoverEvent =
            SimpleHover(HoverEvent.Action.SHOW_TEXT, joined)
        return this
    }

    /**
     * 若物品不是空气，则在悬停时显示该物品。
     *
     * 注意：由于 Minecraft/Spigot 的 bug，描述中的部分颜色可能会丢失。
     *
     * @param item
     * @return
     */
    fun onHover(item: ItemStack): SimpleComponent {
        if (item == null) {
            throw NullPointerException("item is marked non-null but is null")
        }
        if (CompMaterial.isAir(item.getType())) return this.onHover("Air")
        this.currentComponent.hoverEvent =
            SimpleHover(HoverEvent.Action.SHOW_ITEM, Remain.toJson(item))
        return this
    }

    /**
     * 为最后一个组件部分设置查看权限
     *
     * @param viewPermission
     * @return
     */
    fun viewPermission(viewPermission: String?): SimpleComponent {
        this.currentComponent.viewPermission = viewPermission
        return this
    }

    /**
     * 为最后一个组件部分设置查看条件
     *
     * @param viewCondition
     * @return
     */
    fun viewCondition(viewCondition: String?): SimpleComponent {
        this.currentComponent.viewCondition = viewCondition
        return this
    }

    /**
     * 添加执行命令事件
     *
     * @param text
     * @return
     */
    fun onClickRunCmd(text: String): SimpleComponent {
        return this.onClick(Action.RUN_COMMAND, text)
    }

    /**
     * 添加建议命令事件
     *
     * @param text
     * @return
     */
    fun onClickSuggestCmd(text: String): SimpleComponent {
        return this.onClick(Action.SUGGEST_COMMAND, text)
    }

    /**
     * 打开给定 URL
     *
     * @param url
     * @return
     */
    fun onClickOpenUrl(url: String): SimpleComponent {
        return this.onClick(Action.OPEN_URL, url)
    }

    /**
     * 添加命令事件
     *
     * @param action
     * @param text
     * @return
     */
    fun onClick(action: Action, text: String): SimpleComponent {
        this.currentComponent.clickEvent = SimpleClick(action, text)
        return this
    }

    /**
     * 调用 [TextComponent.setInsertion]
     *
     * @param insertion
     * @return
     */
    fun onClickInsert(insertion: String): SimpleComponent {
        this.currentComponent.insertion = insertion
        return this
    }

    // --------------------------------------------------------------------
    // Building
    // --------------------------------------------------------------------
    /**
     * 在所有组件的开头追加新组件
     *
     * @param component
     * @return
     */
    fun appendFirst(component: SimpleComponent): SimpleComponent {
        this.pastComponents.add(0, component.currentComponent)
        this.pastComponents.addAll(0, component.pastComponents)
        return this
    }

    /**
     * 向此简单组件追加文本
     *
     * @param text
     * @return
     */
    fun append(text: String): SimpleComponent {
        return this.append(text, true)
    }

    /**
     * 向此简单组件追加文本
     *
     * @param text
     * @param colorize
     * @return
     */
    fun append(text: String, colorize: Boolean): SimpleComponent {
        return this.append(text, null, colorize)
    }

    /**
     * 创建另一个组件。当前组件会被放入之前组件的列表中，
     * 这样下次使用 onClick 或 onHover 时，事件会添加到此处
     * 指定的新组件上
     *
     * @param text
     * @param inheritFormatting
     * @return
     */
    fun append(text: String, inheritFormatting: BaseComponent?): SimpleComponent {
        return this.append(text, inheritFormatting, true)
    }

    /**
     * 创建另一个组件。当前组件会被放入之前组件的列表中，
     * 这样下次使用 onClick 或 onHover 时，事件会添加到此处
     * 指定的新组件上
     *
     * @param text
     * @param inheritFormatting
     * @param colorize
     * @return
     */
    fun append(
        text: String,
        inheritFormatting: BaseComponent?,
        colorize: Boolean
    ): SimpleComponent {
        // Get the last extra
        var text: String = text
        var inherit: BaseComponent? =
            if (inheritFormatting != null) inheritFormatting else this.currentComponent.toTextComponent(false, null)
        if (inherit != null && inherit.getExtra() != null && !inherit.getExtra().isEmpty()) inherit =
            inherit.getExtra().get(inherit.getExtra().size - 1)
        // Center text for each line separately if replacing colors
        if (colorize) {
            val formatContents: MutableList<String> = text.split("\n").toMutableList()
            for (i in 0..<formatContents.size) {
                val line: String = formatContents.get(i)
                if (Common.stripColors(line).startsWith("<center>")) formatContents.set(
                    i,
                    ChatUtil.center(line.replace("<center>", ""))
                )
            }
            text = formatContents.joinToString("\n")
            text = Common.colorize(text)
        }
        this.pastComponents.add(this.currentComponent)
        this.currentComponent = Part(text)
        this.currentComponent.inheritFormatting = inherit
        return this
    }

    /**
     * 在此组件末尾追加新组件
     *
     * @param component
     * @return
     */
    fun append(component: SimpleComponent): SimpleComponent {
        this.pastComponents.add(this.currentComponent)
        this.pastComponents.addAll(component.pastComponents)
        // Get the last extra
        var inherit: BaseComponent? = Common.getOrDefault(
            component.currentComponent.inheritFormatting,
            this.currentComponent.toTextComponent(false, null)
        )
        if (inherit != null && inherit.getExtra() != null && !inherit.getExtra().isEmpty()) inherit =
            inherit.getExtra().get(inherit.getExtra().size - 1)
        this.currentComponent = component.currentComponent
        this.currentComponent.inheritFormatting = inherit
        return this
    }

    /**
     * 返回将所有组件合并后的纯着色消息，
     * 不含点击/悬停事件
     *
     * @return
     */
    fun getPlainMessage(): String {
        return this.build(null).toLegacyText()
    }

    /**
     * 将此组件及其之前的组件构建为 [TextComponent]
     *
     * @return
     */
    fun getTextComponent(): TextComponent {
        return this.build(null)
    }

    /**
     * 将此组件及其之前的组件构建为 [TextComponent]
     *
     * @param receiver
     * @return
     */
    fun build(receiver: CommandSender?): TextComponent {
        var preparedComponent: TextComponent? = null
        for (part in this.pastComponents) {
            val component: TextComponent = part.toTextComponent(true, receiver) ?: continue
            if (preparedComponent == null) preparedComponent = component
            else this.addExtra(preparedComponent, component)
        }
        val currentComponent: TextComponent? = this.currentComponent.toTextComponent(true, receiver)
        if (currentComponent != null) if (preparedComponent == null) preparedComponent = currentComponent
        else this.addExtra(preparedComponent, currentComponent)
        return Common.getOrDefault(preparedComponent, TextComponent("")) ?: TextComponent("")
    }

    /*
	 * Mostly resolving some ancient MC version incompatibility: "UnsupportedOperationException"
	 */
    private fun addExtra(component: BaseComponent, extra: BaseComponent) {
        try {
            component.addExtra(extra)
        } catch (t: Throwable) {
            val safeList: MutableList<BaseComponent> = ArrayList()
            if (component.getExtra() != null) safeList.addAll(component.getExtra())
            safeList.add(extra)
            component.setExtra(safeList)
        }
    }

    /**
     * 快速替换此组件所有部分中的某个对象
     *
     * @param variable 实际的变量——你必须自己加上括号
     * @param value
     * @return
     */
    fun replace(variable: String, value: Any): SimpleComponent {
        val serialized: String = SerializeUtil.serialize(Mode.YAML, value).toString()
        for (part in this.pastComponents) {
            Valid.checkNotNull(part.text)
            part.replace(variable, serialized)
        }
        Valid.checkNotNull(this.currentComponent.text)
        this.currentComponent.replace(variable, serialized)
        return this
    }

    // --------------------------------------------------------------------
    // Sending
    // --------------------------------------------------------------------
    /**
     * 尝试将完整的 [SimpleComponent] 发送给给定的
     * 命令发送者。如果是玩家，会发送交互元素。
     *
     * 如果是控制台，则收到纯文本消息。
     * @param receivers
     * @param T
     */
    fun <T : CommandSender> send(vararg receivers: T) {
        this.send(receivers.asList())
    }

    /**
     * 尝试将完整的 [SimpleComponent] 发送给给定的
     * 命令发送者。如果是玩家，会发送交互元素。
     *
     * 如果是控制台，则收到纯文本消息。
     *
     * @param T
     * @param receivers
     */
    fun <T : CommandSender> send(receivers: Iterable<T>) {
        this.sendAs<CommandSender>(null, receivers)
    }

    /**
     * 尝试将完整的 [SimpleComponent] 发送给给定的
     * 命令发送者。如果是玩家，会发送交互元素。
     *
     * 如果是控制台，则收到纯文本消息。
     *
     * 如果设置了发送者且其为玩家，我们还会替换关系占位符。
     *
     * @param T
     * @param sender
     * @param receivers
     */
    fun <T : CommandSender> sendAs(sender: CommandSender?, receivers: Iterable<T>) {
        for (receiver in receivers) {
            var component: TextComponent = this.build(receiver)
            if (receiver is Player && sender is Player) this.setRelationPlaceholders(
                component,
                receiver as Player,
                sender as Player
            )
            if (this.firingEvent) {
                val event: SimpleComponentSendEvent = SimpleComponentSendEvent(sender, receiver, component)
                if (!Common.callEvent(event)) continue
                component = event.getComponent() ?: component
            }
            val legacy: String = Common.colorize(component.toLegacyText())
            if (Common.stripColors(legacy).trim().isEmpty() && this.ignoreEmpty) {
                Debugger.debug("component", "Message is empty, skipping.")
                continue
            }
            // Prevent clients being kicked out, so we just send plain message instead
            if (STRIP_OVERSIZED_COMPONENTS && Remain.toJson(component)
                    .length + 1 >= Short.MAX_VALUE
            ) {
                if (legacy.length + 1 >= Short.MAX_VALUE) Common.warning("JSON Message to " + receiver.getName() + " was too large and could not be sent: \'" + legacy + "\'")
                else {
                    val oversize: Int = Remain.toJson(component).length + 1 - Short.MAX_VALUE
                    Common.warning("JSON Message to " + receiver.getName() + " was " + oversize + " bytes oversize, removing interactive elements to avoid kick. Sending plain: \'" + legacy + "\'")
                    receiver.sendMessage(legacy)
                }
            } else Remain.sendComponent(receiver, component)
        }
    }

    /*
	 * Replace relationship placeholders in the full component and all of its extras
	 */
    private fun setRelationPlaceholders(component: TextComponent, receiver: Player, sender: Player) {
        // Set the main text
        component.setText(HookManager.replaceRelationPlaceholders(sender, receiver, component.getText()))
        if (component.getExtra() == null) return
        for (extra in component.getExtra()) if (extra is TextComponent) {
            val text: TextComponent = extra as TextComponent
            val clickEvent: ClickEvent = text.getClickEvent()
            val hoverEvent: HoverEvent = text.getHoverEvent()
            // Replace for the text itself
            //text.setText(HookManager.replaceRelationPlaceholders(sender, receiver, text.getText()));
            // And for the click event
            if (clickEvent != null) text.setClickEvent(
                ClickEvent(
                    clickEvent.getAction(),
                    HookManager.replaceRelationPlaceholders(sender, receiver, clickEvent.getValue())
                )
            )
            // And for the hover event
            if (hoverEvent != null) for (hoverBaseComponent in hoverEvent.getValue()) if (hoverBaseComponent is TextComponent) {
                val hoverTextComponent: TextComponent = hoverBaseComponent as TextComponent
                hoverTextComponent.setText(
                    HookManager.replaceRelationPlaceholders(
                        sender,
                        receiver,
                        hoverTextComponent.getText()
                    )
                )
            }
            // Then repeat for the extra parts in the text itself
            this.setRelationPlaceholders(text, receiver, sender)
        }
    }

    /**
     * 设置此组件是否应调用 [SimpleComponentSendEvent]？默认为 false 以避免过载
     *
     * @param firingEvent
     * @return
     */
    fun setFiringEvent(firingEvent: Boolean): SimpleComponent {
        this.firingEvent = firingEvent
        return this
    }

    /**
     * 设置此组件是否应忽略空组件？默认为 false
     *
     * @param ignoreEmpty
     * @return
     */
    fun setIgnoreEmpty(ignoreEmpty: Boolean): SimpleComponent {
        this.ignoreEmpty = ignoreEmpty
        return this
    }

    /**
     * @see java.lang.Object.toString
     */
    override fun toString(): String {
        return this.serialize().toStringFormatted()
    }

    // --------------------------------------------------------------------
    // Serialize
    // --------------------------------------------------------------------
    /**
     * @see top.brmc.devlib.model.ConfigSerializable.serialize
     */
    override fun serialize(): SerializedMap {
        val map: SerializedMap = SerializedMap()
        map.putIf("Current_Component", this.currentComponent)
        map.put("Past_Components", this.pastComponents)
        return map
    }

    // --------------------------------------------------------------------
    // Classes
    // --------------------------------------------------------------------
    /**
     * 正在创建的部分
     */
    internal class Part(text: String) : ConfigSerializable {
        /**
         * 文本
         */
        internal var text: String

        /**
         * 查看权限
         */
        internal var viewPermission: String? = null

        /**
         * 查看条件（JS）
         */
        internal var viewCondition: String? = null

        /**
         * 悬停事件
         */
        internal var hoverEvent: SimpleHover? = null

        /**
         * 点击事件
         */
        internal var clickEvent: SimpleClick? = null

        /**
         * 插入文本
         */
        internal var insertion: String? = null

        /**
         * 从哪个组件继承颜色/装饰？
         */
        internal var inheritFormatting: BaseComponent? = null

        /*
		 * Create a new part
		 */
        init {
            Valid.checkNotNull(text, "Part text cannot be null")
            this.text = text
        }

        /**
         * @see top.brmc.devlib.model.ConfigSerializable.serialize
         */
        override fun serialize(): SerializedMap {
            val map: SerializedMap = SerializedMap()
            map.put("Text", this.text)
            map.putIf("View_Permission", this.viewPermission)
            map.putIf("View_Condition", this.viewCondition)
            map.putIf("Hover_Event", this.hoverEvent)
            map.putIf("Click_Event", this.clickEvent)
            map.putIf("Insertion", this.insertion)
            map.putIf("Inherit_Formatting", this.inheritFormatting)
            return map
        }

        /**
         * 用给定值替换给定变量
         */
        internal fun replace(variable: String, value: String) {
            this.text = this.text.replace(variable, value)
            val hoverEvent = this.hoverEvent
            if (hoverEvent != null) hoverEvent.value = hoverEvent.value.replace(variable, value)
            val clickEvent = this.clickEvent
            if (clickEvent != null) clickEvent.value = clickEvent.value.replace(variable, value)
        }

        /**
         * 为给定接收者将组件的这一部分转换为
         * [TextComponent]
         *
         * @param checkForReceiver
         * @param receiver
         * @return
         */
        internal fun toTextComponent(checkForReceiver: Boolean, receiver: CommandSender?): TextComponent? {
            if (checkForReceiver && !this.canSendTo(receiver) || this.isEmpty()) return null
            val base: MutableList<BaseComponent> = toComponent(
                this.text,
                this.inheritFormatting
            )[0].getExtra()
            val hoverEvent = this.hoverEvent
            val clickEvent = this.clickEvent
            for (part in base) {
                if (hoverEvent != null) {
                    if (hoverEvent.getAction() === HoverEvent.Action.SHOW_TEXT) part.setHoverEvent(
                        HoverEvent(
                            hoverEvent.getAction(),
                            arrayOf<BaseComponent>(TextComponent(*TextComponent.fromLegacyText(hoverEvent.getValue())))
                        )
                    )
                    else if (hoverEvent.getAction() === HoverEvent.Action.SHOW_ITEM) part.setHoverEvent(
                        HoverEvent(
                            hoverEvent.getAction(),
                            arrayOf<BaseComponent>(TextComponent(hoverEvent.getValue()))
                        )
                    )
                    else throw IllegalStateException("Not implemented hover event action: " + hoverEvent.getAction() + " to show " + hoverEvent.getValue())
                }
                if (clickEvent != null) part.setClickEvent(
                    ClickEvent(
                        clickEvent.getAction(),
                        clickEvent.getValue()
                    )
                )
                if (this.insertion != null) try {
                    part.setInsertion(this.insertion)
                } catch (t: Throwable) {
                }
                // Unsupported MC version
            }
            return TextComponent(*base.toTypedArray())
        }

        /*
		 * Return if we're dealing with an empty format
		 */
        private fun isEmpty(): Boolean {
            return this.text.isEmpty() && this.hoverEvent == null && this.clickEvent == null && this.insertion == null
        }

        /*
		 * Can this component be shown to the given sender?
		 */
        private fun canSendTo(receiver: CommandSender?): Boolean {
            val viewPermission = this.viewPermission
            if (viewPermission != null && !viewPermission.isEmpty() && (receiver == null || !PlayerUtil.hasPerm(
                    receiver,
                    viewPermission
                ))
            ) return false
            val viewCondition = this.viewCondition
            if (viewCondition != null && !viewCondition.isEmpty()) {
                if (receiver == null) return false
                val result: Any?
                try {
                    result = JavaScriptExecutor.run(Variables.replace(viewCondition, receiver), receiver)
                } catch (ex: FoScriptException) {
                    Common.logFramed(
                        "Failed parsing View_Condition for component!",
                        "",
                        "The View_Condition must be a JavaScript code that returns a boolean!",
                        "Component: " + this,
                        "Line: " + ex.getErrorLine(),
                        "Error: " + ex.message
                    )
                    throw ex
                }
                if (result != null) {
                    Valid.checkBoolean(
                        result is Boolean,
                        "View condition must return Boolean not " + (if (result == null) "null" else result.javaClass) + " for component: " + this
                    )
                    if (!(result as Boolean)) return false
                }
            }
            return true
        }

        /**
         * @see java.lang.Object.toString
         */
        override fun toString(): String {
            return this.serialize().toStringFormatted()
        }

        companion object {
            /**
             * 根据给定的 serializedMap 创建 Part
             *
             * @param map
             * @return
             */
            @JvmStatic
            fun deserialize(map: SerializedMap): Part {
                val part: Part =
                    Part(map.getString("Text")!!)
                part.viewPermission = map.getString("View_Permission")
                part.viewCondition = map.getString("View_Condition")
                part.hoverEvent = map.get("Hover_Event", SimpleHover::class.java)
                part.clickEvent = map.get("Click_Event", SimpleClick::class.java)
                part.insertion = map.getString("Insertion")
                part.inheritFormatting = map.get("Inherit_Formatting", BaseComponent::class.java)
                return part
            }
        }
    }


    class SimpleHover(action: HoverEvent.Action, value: String) : ConfigSerializable {
        private var action: HoverEvent.Action
        internal var value: String

        override fun serialize(): SerializedMap {
            val map: SerializedMap = SerializedMap()
            map.put("Action", action)
            map.put("Value", value)
            return map
        }

        fun getAction(): HoverEvent.Action {
            return this.action
        }

        fun getValue(): String {
            return this.value
        }

        fun setAction(action: HoverEvent.Action) {
            this.action = action
        }

        fun setValue(value: String) {
            this.value = value
        }

        public override fun equals(other: Any?): Boolean {
            if (other === this) return true
            if (other !is SimpleHover) return false
            val o: SimpleHover =
                other as SimpleHover
            if (!o.canEqual(this as Any)) return false
            val `this$action`: Any = this.getAction()
            val `other$action`: Any = o.getAction()
            if (if (`this$action` == null) `other$action` != null else !`this$action`.equals(`other$action`)) return false
            val `this$value`: Any = this.getValue()
            val `other$value`: Any = o.getValue()
            if (if (`this$value` == null) `other$value` != null else !`this$value`.equals(`other$value`)) return false
            return true
        }

        protected fun canEqual(other: Any?): Boolean {
            return other is SimpleHover
        }

        public override fun hashCode(): Int {
            val PRIME: Int = 59
            var result: Int = 1
            val `$action`: Any = this.getAction()
            result = result * PRIME + (if (`$action` == null) 43 else `$action`.hashCode())
            val `$value`: Any = this.getValue()
            result = result * PRIME + (if (`$value` == null) 43 else `$value`.hashCode())
            return result
        }

        public override fun toString(): String {
            return "SimpleComponent.SimpleHover(action=" + this.getAction() + ", value=" + this.getValue() + ")"
        }

        init {
            this.action = action
            this.value = value
        }

        companion object {
            @JvmStatic
            fun deserialize(map: SerializedMap): SimpleHover {
                val action: HoverEvent.Action = map.get("Action", HoverEvent.Action::class.java)!!
                val value: String = map.getString("Value")!!
                return SimpleHover(action, value)
            }
        }
    }


    class SimpleClick(action: ClickEvent.Action, value: String) : ConfigSerializable {
        private var action: ClickEvent.Action
        internal var value: String

        override fun serialize(): SerializedMap {
            val map: SerializedMap = SerializedMap()
            map.put("Action", action)
            map.put("Value", value)
            return map
        }

        fun getAction(): ClickEvent.Action {
            return this.action
        }

        fun getValue(): String {
            return this.value
        }

        fun setAction(action: ClickEvent.Action) {
            this.action = action
        }

        fun setValue(value: String) {
            this.value = value
        }

        public override fun equals(other: Any?): Boolean {
            if (other === this) return true
            if (other !is SimpleClick) return false
            val o: SimpleClick =
                other as SimpleClick
            if (!o.canEqual(this as Any)) return false
            val `this$action`: Any = this.getAction()
            val `other$action`: Any = o.getAction()
            if (if (`this$action` == null) `other$action` != null else !`this$action`.equals(`other$action`)) return false
            val `this$value`: Any = this.getValue()
            val `other$value`: Any = o.getValue()
            if (if (`this$value` == null) `other$value` != null else !`this$value`.equals(`other$value`)) return false
            return true
        }

        protected fun canEqual(other: Any?): Boolean {
            return other is SimpleClick
        }

        public override fun hashCode(): Int {
            val PRIME: Int = 59
            var result: Int = 1
            val `$action`: Any = this.getAction()
            result = result * PRIME + (if (`$action` == null) 43 else `$action`.hashCode())
            val `$value`: Any = this.getValue()
            result = result * PRIME + (if (`$value` == null) 43 else `$value`.hashCode())
            return result
        }

        public override fun toString(): String {
            return "SimpleComponent.SimpleClick(action=" + this.getAction() + ", value=" + this.getValue() + ")"
        }

        init {
            this.action = action
            this.value = value
        }

        companion object {
            @JvmStatic
            fun deserialize(map: SerializedMap): SimpleClick {
                val action: ClickEvent.Action = map.get("Action", ClickEvent.Action::class.java)!!
                val value: String = map.getString("Value")!!
                return SimpleClick(action, value)
            }
        }
    }

    /**
     * 此组件是否每次都调用 [SimpleComponentSendEvent]？默认为 false
     */
    fun isFiringEvent(): Boolean {
        return this.firingEvent
    }

    companion object {
        /**
         * 是否通过移除交互元素，防止过大的 JSON 导致玩家被踢出？
         */
        @JvmField
        var STRIP_OVERSIZED_COMPONENTS: Boolean = true

        /**
         * 是否自动让聊天中的网址可点击？
         */
        @JvmField
        var AUTO_CREATE_LINKS: Boolean = true

        /**
         * 解析文本时用于匹配 URL 地址的模式
         */
        private val URL_PATTERN: Pattern =
            Pattern.compile("^(https?:\\/\\/|)(www\\.|)[\\w-:.\\d]{1,256}\\.[\\w()]{1,12}\\b([\\w-@:%.,+~#=?!&$/\\d]*)$")

        /**
         * 根据序列化映射创建 [SimpleComponent]
         *
         * @param map
         * @return
         */
        @JvmStatic
        fun deserialize(map: SerializedMap): SimpleComponent {
            val component: SimpleComponent = SimpleComponent()
            val currentComponent =
                map.get("Current_Component", Part::class.java)
            if (currentComponent != null) component.currentComponent = currentComponent
            component.pastComponents.addAll(
                map.getList(
                    "Past_Components",
                    Part::class.java
                )
            )
            return component
        }

        // --------------------------------------------------------------------
        // Static
        // --------------------------------------------------------------------
        /**
         * 将消息编译为组件，每当消息出现新的 & 颜色/格式时
         * 都创建一个新的 [PermissibleComponent]，并保留
         * 最后的颜色
         *
         * @param message
         * @param inheritFormatting
         * @param viewPermission
         * @return
         */
        private fun toComponent(
            message: String,
            inheritFormatting: BaseComponent?
        ): Array<TextComponent> {
            var message: String = message
            if (message == null) {
                throw NullPointerException("message is marked non-null but is null")
            }
            val components: MutableList<TextComponent> = ArrayList()
            // Plot the previous formatting manually before the message to retain it
            if (inheritFormatting != null) {
                if (inheritFormatting.isBold()) message = ChatColor.BOLD.toString() + message
                if (inheritFormatting.isItalic()) message = ChatColor.ITALIC.toString() + message
                if (inheritFormatting.isObfuscated()) message = ChatColor.MAGIC.toString() + message
                if (inheritFormatting.isStrikethrough()) message = ChatColor.STRIKETHROUGH.toString() + message
                if (inheritFormatting.isUnderlined()) message = ChatColor.UNDERLINE.toString() + message
                message = inheritFormatting.getColor().toString() + message
            }
            var builder: StringBuilder = StringBuilder()
            var component: TextComponent = TextComponent()
            var index: Int = 0
            while (index < message.length) {
                var letter: Char = message.get(index)
                if (letter == ChatColor.COLOR_CHAR) {
                    if (++index >= message.length) break
                    letter = message.get(index)
                    if (letter >= 'A' && letter <= 'Z') letter += 32.toChar().code
                    var format: ChatColor?
                    if (letter == 'x' && index + 12 < message.length) {
                        val hex: StringBuilder = StringBuilder("#")
                        for (j in 0..5) hex.append(message.get(index + 2 + j * 2))
                        try {
                            format = ChatColor.of(hex.toString())
                        } catch (ex: NoSuchMethodError) {
                            format = null
                        } catch (ex: IllegalArgumentException) {
                            format = null
                        }
                        index += 12
                    } else format = ChatColor.getByChar(letter)
                    if (format == null) {
                        index++
                        continue
                    }
                    if (builder.length > 0) {
                        val old: TextComponent = component
                        component = TextComponent(old)
                        old.setText(builder.toString())
                        builder = StringBuilder()
                        components.add(old)
                    }
                    if (format === ChatColor.BOLD) component.setBold(true)
                    else if (format === ChatColor.ITALIC) component.setItalic(true)
                    else if (format === ChatColor.UNDERLINE) component.setUnderlined(true)
                    else if (format === ChatColor.STRIKETHROUGH) component.setStrikethrough(true)
                    else if (format === ChatColor.MAGIC) component.setObfuscated(true)
                    else if (format === ChatColor.RESET) {
                        format = ChatColor.WHITE
                        component = TextComponent()
                        component.setColor(format)
                    } else  /*component.setBold(false);
					component.setItalic(false);
					component.setStrikethrough(false);
					component.setUnderlined(false);*/ {
                        component = TextComponent()
                        component.setColor(format)
                    }
                    index++
                    continue
                }
                var pos: Int = message.indexOf(' ', index)
                if (pos == -1) pos = message.length
                // Web link handling
                if (URL_PATTERN.matcher(message).region(index, pos)
                        .find()
                ) {
                    if (builder.length > 0) {
                        val old: TextComponent = component
                        component = TextComponent(old)
                        old.setText(builder.toString())
                        builder = StringBuilder()
                        components.add(old)
                    }
                    val old: TextComponent = component
                    component = TextComponent(old)
                    var urlString: String = message.substring(index, pos)
                    component.setText(urlString)
                    if (urlString.endsWith(",") || urlString.endsWith(".") || urlString.endsWith(":") || urlString.endsWith(
                            "?"
                        ) || urlString.endsWith("!")
                    ) urlString = urlString.substring(0, urlString.length - 1)
                    if (AUTO_CREATE_LINKS) component.setClickEvent(
                        ClickEvent(
                            ClickEvent.Action.OPEN_URL,
                            if (urlString.startsWith("http")) urlString else "http://" + urlString
                        )
                    )
                    components.add(component)
                    index += pos - index - 1
                    component = old
                    index++
                    continue
                }
                builder.append(letter)
                index++
            }
            component.setText(builder.toString())
            components.add(component)
            //return components.toArray(new TextComponent[components.size()]);
            return arrayOf<TextComponent>(TextComponent(*components.toTypedArray()))
        }

        /**
         * 创建新的交互式聊天组件
         * 之后可以在文本基础上添加交互元素
         *
         * @return
         */
        @JvmStatic
        fun empty(): SimpleComponent {
            return Companion.of(true, "")
        }

        /**
         * 创建新的交互式聊天组件
         * 之后可以在文本基础上添加交互元素
         *
         * @param text
         * @return
         */
        @JvmStatic
        fun of(text: String): SimpleComponent {
            return Companion.of(true, text)
        }

        /**
         * 创建新的交互式聊天组件
         * 之后可以在文本基础上添加交互元素
         *
         * @param colorize
         * @param text
         * @return
         */
        @JvmStatic
        fun of(colorize: Boolean, text: String): SimpleComponent {
            return SimpleComponent(if (colorize) Common.colorize(text) else text)
        }
    }
}
