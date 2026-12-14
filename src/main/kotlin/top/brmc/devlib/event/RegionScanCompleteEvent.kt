package top.brmc.devlib.event

import org.bukkit.World
import org.bukkit.event.HandlerList
import top.brmc.devlib.model.OfflineRegionScanner

/**
 * 当 [OfflineRegionScanner] 扫描完磁盘上所有离线区域后触发
 */
class RegionScanCompleteEvent(world: World) : SimpleEvent() {
    /**
     * 该扫描器所处理的世界
     */
    private val world: World

    override fun getHandlers(): HandlerList {
        return Companion.handlers
    }

    /**
     * 该扫描器所处理的世界
     */
    fun getWorld(): World {
        return this.world
    }

    init {
        this.world = world
    }

    companion object {
        private val handlers: HandlerList = HandlerList()
        @JvmStatic
        fun getHandlerList(): HandlerList {
            return handlers
        }
    }
}
