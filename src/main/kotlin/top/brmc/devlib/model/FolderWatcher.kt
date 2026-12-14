package top.brmc.devlib.model

import java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY
import java.io.File
import java.nio.file.FileSystem
import java.nio.file.Path
import java.nio.file.WatchEvent.Kind
import java.nio.file.WatchKey
import java.util.HashMap
import java.util.HashSet
import org.bukkit.scheduler.BukkitTask
import top.brmc.devlib.Common
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import top.brmc.devlib.plugin.SimplePlugin

abstract class FolderWatcher(folder: File) : Thread() {
    /**
     * 解决循环中出现重复值的变通方案
     */
    private val scheduledUpdates: MutableMap<String, BukkitTask?> = HashMap()

    /**
     * 正在被监视的文件夹
     */
    private val folder: Path

    /**
     * 单向标记，用于停止线程的 while 循环死锁
     */
    private var watching: Boolean = true

    /**
     * 启动一个新的文件监视器，开始监视给定文件夹
     *
     * @param folder
     */
    init {
        Valid.checkBoolean(folder.exists(), folder.toString() + " does not exists!")
        Valid.checkBoolean(folder.isDirectory(), folder.toString() + " must be a directory!")
        this.folder = folder.toPath()
        this.start()
        for (other in activeThreads)  //Valid.checkBoolean(other.folder.toString().equals(this.folder.toString()), "Tried to add a duplicate file watcher for " + this.folder);
            if (other.folder.toString()
                    .equals(this.folder.toString())
            ) Common.warning("A duplicate file watcher for \'" + folder.getPath() + "\' was added. This is untested and may causes fatal issues!")
        activeThreads.add(this)
    }

    /**
     * 开始监视给定文件夹并报告变更
     */
    override fun run() {
        val fileSystem: FileSystem = this.folder.getFileSystem()
        try {
            fileSystem.newWatchService().use { service ->
                val registration: WatchKey = this.folder.register(service, ENTRY_MODIFY)
                while (this.watching) try {
                    val watchKey: WatchKey = service.take()
                    for (watchEvent in watchKey.pollEvents()) {
                        val kind: Kind<*> = watchEvent.kind()
                        if (kind === ENTRY_MODIFY) {
                            val watchEventPath: Path = watchEvent.context() as Path
                            val fileModified: File = File(SimplePlugin.getData(), watchEventPath.toFile().getName())
                            val path: String = fileModified.getAbsolutePath()
                            val pendingTask: BukkitTask? = this.scheduledUpdates.remove(path)
                            // Cancel the old task and reschedule
                            if (pendingTask != null) pendingTask.cancel()
                            // Force run sync -- reschedule five seconds later to ensure no further edits take place
                            this.scheduledUpdates.put(path, Common.runLater(10, {
                                if (!this.watching) return@runLater
                                try {
                                    this.onModified(fileModified)
                                    this.scheduledUpdates.remove(path)
                                } catch (t: Throwable) {
                                    Common.error(
                                        t,
                                        "Error in calling onModified when watching changed file " + fileModified
                                    )
                                }
                            }))
                            break
                        }
                    }
                    if (!watchKey.reset()) Common.error(FoException("Failed to reset watch key! Restarting sync engine.."))
                } catch (t: Throwable) {
                    Common.error(t, "Error in handling watching thread loop for folder " + this.getFolder())
                }
                registration.cancel()
            }
        } catch (t: Throwable) {
            Common.error(t, "Error in initializing watching thread loop for folder " + this.getFolder())
        }
    }

    /**
     * 文件被修改时自动调用
     *
     * @param file
     */
    protected abstract fun onModified(file: File)

    /**
     * 停止监听文件夹变更
     */
    fun stopWatching() {
        Valid.checkBoolean(this.watching, "The folder watcher for folder " + this.folder + " is no longer watching!")
        this.watching = false
        for (task in this.scheduledUpdates.values) try {
            task?.cancel()
        } catch (ex: Exception) {
        }
        // ignore
    }

    override fun equals(other: Any?): Boolean {
        val obj = other
        return obj is FolderWatcher && (obj as FolderWatcher).folder.toString()
            .equals(this.folder.toString())
    }

    /**
     * 解决循环中出现重复值的变通方案
     */
    protected fun getScheduledUpdates(): MutableMap<String, BukkitTask?> {
        return this.scheduledUpdates
    }

    /**
     * 正在被监视的文件夹
     */
    protected fun getFolder(): Path {
        return this.folder
    }

    /**
     * 单向标记，用于停止线程的 while 循环死锁
     */
    fun isWatching(): Boolean {
        return this.watching
    }

    companion object {
        /**
         * 帮助 PluginDevLib 在重载时停止线程的列表
         */
        private val activeThreads: MutableSet<FolderWatcher> = HashSet()

        /**
         * 停止所有活动线程
         */
        @JvmStatic
        fun stopThreads() {
            for (thread in activeThreads) thread.stopWatching()
            activeThreads.clear()
        }
    }
}
