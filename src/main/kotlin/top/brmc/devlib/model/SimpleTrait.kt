package top.brmc.devlib.model

import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.inventory.ClickType
import top.brmc.devlib.Common
import top.brmc.devlib.Messenger
import top.brmc.devlib.collection.SerializedMap
import top.brmc.devlib.exception.EventHandledException
import net.citizensnpcs.api.event.NPCClickEvent
import net.citizensnpcs.api.event.NPCLeftClickEvent
import net.citizensnpcs.api.event.NPCRightClickEvent
import net.citizensnpcs.api.trait.Trait
import net.citizensnpcs.api.util.DataKey

/**
 * 这是一个通过 /trait killboss 命令应用到 NPC 上的特性。每个 NPC 都拥有此类的独立实例。
 * Trait 类通过受保护字段 'npc' 或 getNPC() 引用所附加的 NPC 类。
 * Trait 类还实现了 Listener，因此你可以直接在特性中添加 EventHandler。
 *
 * @author https://wiki.citizensnpcs.co/API, improved by kangarko
 */
abstract class SimpleTrait protected constructor(traitName: String) : Trait(traitName) {
    private var tickAmount: Int = 0
    private var tickThreshold: Int = 0

    /**
     * @see net.citizensnpcs.api.trait.Trait.load
     */
    override fun load(key: DataKey) {
        val map: SerializedMap = SerializedMap.fromJson(key.getString("Data") ?: "{}") ?: SerializedMap()
        this.load(map)
    }

    /**
     * 你应在此加载之前保存过的任何值（可选）。
     * 首次应用特性时不会调用此方法，只有在服务器启动时加载到已有 NPC 上时才会调用。
     *
     * 此方法在 onSpawn 之前调用，此时 npc.getEntity() 会返回 null。
     *
     * @param map
     */
    protected abstract fun load(map: SerializedMap)

    /**
     * @see net.citizensnpcs.api.trait.Trait.save
     */
    override fun save(key: DataKey) {
        val map: SerializedMap = SerializedMap()
        this.save(map)
        key.setString("Data", map.toJson())
    }

    /**
     * 保存此 NPC 的设置（可选）。这些值会被持久化到 Citizens 的存档文件中
     *
     * @param map
     */
    protected abstract fun save(map: SerializedMap)

    /**
     * 处理点击。
     *
     * @param event
     */
    @EventHandler
    fun onRightClick(event: NPCRightClickEvent) {
        this.handleClickEvent(event, ClickType.RIGHT)
    }

    /**
     * 处理点击。
     *
     * @param event
     */
    @EventHandler
    fun onLeftClick(event: NPCLeftClickEvent) {
        this.handleClickEvent(event, ClickType.LEFT)
    }

    /*
	 * A helper method for click events
	 */
    private fun handleClickEvent(event: NPCClickEvent, clickType: ClickType) {
        // Only apply this event for this particular NPC
        if (!event.getNPC().equals(this.getNPC())) return
        val player: Player = event.getClicker()
        try {
            this.onClick(player, clickType)
        } catch (ex: EventHandledException) {
            if (ex.getMessages() != null) if (Messenger.ENABLED) Messenger.error(player, *ex.getMessages())
            else Common.tell(player, *ex.getMessages())
            if (ex.isCancelled()) event.setCancelled(true)
        }
    }

    /**
     * 当此 NPC 被玩家点击时自动调用。
     * 仅支持 RIGHT 或 LEFT 点击类型。
     *
     * @param player
     * @param clickType
     *
     * @throws EventHandledException
     */
    @Throws(EventHandledException::class)
    fun onClick(player: Player, clickType: ClickType) {
    }

    /**
     * 辅助方法，可在 onX 方法（例如 [onClick] 方法）中使用，
     * 用于取消事件并可选地向玩家发送错误消息。
     *
     * @param playerMessage
     */
    protected fun cancel(vararg playerMessage: String) {
        throw EventHandledException(true, *playerMessage)
    }

    /**
     * @see net.citizensnpcs.api.trait.Trait.run
     */
    override fun run() {
        if (this.tickAmount++ % this.tickThreshold == 0) {
            this.tickAmount = 1
            this.onTick()
        }
    }

    /**
     * 每隔 [tickThreshold] 调用一次
     */
    protected abstract fun onTick()

    /**
     * NPC 生成时运行的代码。注意在调用此方法之前 npc.getEntity() 为 null。
     * 服务器启动时，此方法在 Load 之后调用。
     * @see net.citizensnpcs.api.trait.Trait.onSpawn
     */
    override fun onSpawn() {
    }

    /**
     * NPC 消失时运行的代码。此方法在实体真正消失之前调用，因此 npc.getEntity() 仍然有效。
     * @see net.citizensnpcs.api.trait.Trait.onDespawn
     */
    override fun onDespawn() {
    }

    /**
     * NPC 被移除时运行的代码。
     */
    override fun onRemove() {
    }

    protected fun getTickThreshold(): Int {
        return this.tickThreshold
    }

    protected fun setTickThreshold(tickThreshold: Int) {
        this.tickThreshold = tickThreshold
    }
}
