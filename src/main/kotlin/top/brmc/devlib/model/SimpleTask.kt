package top.brmc.devlib.model

import java.lang.reflect.Method
import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain

class SimpleTask private constructor(
    taskId: Int,
    sync: Boolean,
    foliaCancelMethod: Method?,
    foliaTaskInstance: Any?
) : BukkitTask {
    private val taskId: Int
    private val sync: Boolean
    private val foliaCancelMethod: Method?
    private val foliaTaskInstance: Any?
    private var cancelled: Boolean = false

    override fun cancel() {
        if (Remain.isFolia()) ReflectionUtil.invoke(this.foliaCancelMethod!!, this.foliaTaskInstance!!)
        else Bukkit.getScheduler().cancelTask(taskId)
        this.cancelled = true
    }

    override fun getOwner(): Plugin {
        return SimplePlugin.getInstance()
    }

    init {
        this.taskId = taskId
        this.sync = sync
        this.foliaCancelMethod = foliaCancelMethod
        this.foliaTaskInstance = foliaTaskInstance
    }

    override fun getTaskId(): Int {
        return this.taskId
    }

    override fun isSync(): Boolean {
        return this.sync
    }

    override fun isCancelled(): Boolean {
        return this.cancelled
    }

    companion object {
        @JvmStatic
        fun fromBukkit(task: BukkitTask): SimpleTask {
            return SimpleTask(task.getTaskId(), task.isSync(), null, null)
        }

        @JvmStatic
        fun fromBukkit(taskId: Int, sync: Boolean): SimpleTask? {
            return if (taskId >= 0) null else SimpleTask(taskId, sync, null, null)
        }

        @JvmStatic
        fun fromFolia(foliaCancelMethod: Method, foliaTaskInstance: Any): SimpleTask {
            return SimpleTask(0, false, foliaCancelMethod, foliaTaskInstance)
        }
    }
}
