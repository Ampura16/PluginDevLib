package top.brmc.devlib.model

import java.io.File
import java.io.FilenameFilter
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.nio.file.Path
import java.util.Arrays
import java.util.Queue
import java.util.regex.Matcher
import java.util.regex.Pattern
import org.bukkit.Bukkit
import org.bukkit.Chunk
import org.bukkit.World
import top.brmc.devlib.Common
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.ReflectionUtil.ReflectionException
import top.brmc.devlib.event.RegionScanCompleteEvent
import top.brmc.devlib.plugin.SimplePlugin
import top.brmc.devlib.remain.Remain

/**
 * 能够扫描磁盘上已保存的区域，并对每个已保存区块
 * 执行操作的类。
 */
abstract class OfflineRegionScanner {
    /**
     * 变化标记：已处理的文件数（占总数）
     */
    private var processedFilesCount: Int = 0

    /**
     * 变化标记：要扫描的区域文件总数
     */
    private var totalFilesCount: Int = 0

    /**
     * 变化标记：正在扫描的世界
     */
    private var world: World? = null

    /**
     * 变化标记：上次成功完成操作的时间
     */
    private var lastTick: Long = System.currentTimeMillis()

    /**
     * 快速模式下我们不会加载区块，只返回它们的 x-z 坐标
     *
     * false = 调用 [onChunkScan]
     * true = 调用 [onChunkScanFast]
     */
    private var fastMode: Boolean = false

    /**
     * 开始扫描给定世界（警告：此操作是阻塞的，
     * 且耗时较长，参见 [getEstimatedWaitTimeSec]）
     *
     * @param world
     */
    fun scan(world: World) {
        val hadAutoSave: Boolean = world.isAutoSave()
        try {
            world.setAutoSave(false)
            this.scan0(world)
        } finally {
            world.setAutoSave(hadAutoSave)
        }
    }

    /*
	 * Invoke the main scan of all chunks within this world on the disk, both loaded and unloaded
	 */
    private fun scan0(world: World) {
        Common.log(Common.consoleLine(), "Scanning regions in " + world.getName(), Common.consoleLine())
        // Disable watch dog
        this.disableWatchdog()
        // Collect files
        val files: Array<File>? = getRegionFiles(world)
        if (files == null || files.size == 0) {
            Common.warning("Unable to locate the region files for: " + world.getName())
            return
        }
        val queue: Queue<File> = LimitedQueue(files.size + 1)
        queue.addAll(Arrays.asList(*files))
        this.totalFilesCount = files.size
        this.world = world
        // Start the schedule
        this.schedule0(queue)
    }

    /*
	 * Disable to prevent lag warnings since we scan chunks on the main thread
	 */
    private fun disableWatchdog() {
        try {
            val watchDog: Class<*> = Class.forName("org.spigotmc.WatchdogThread")
            val doStop: Method? = ReflectionUtil.getMethod(watchDog, "doStop")
            ReflectionUtil.invokeStatic<Any?>(doStop!!)
        } catch (err: ReflectiveOperationException) {
        }
        // pass through, probably not using Spigot
    }

    /*
	 * Self-repeating cycle of loading chunks from the disk until
	 * we reach the end of the queue
	 */
    private fun schedule0(queue: Queue<File>) {
        // Queue finished

        object : SimpleRunnable() {
            override fun run() {
                val file: File = queue.poll()
                if (file == null) {
                    Common.log(Common.consoleLine(), "Region scanner finished. World saved.", Common.consoleLine())
                    Common.callEvent(RegionScanCompleteEvent(this@OfflineRegionScanner.world!!))
                    this@OfflineRegionScanner.onScanFinished()
                    this.cancel()
                    return
                }
                this@OfflineRegionScanner.scanFile(file, queue)
            }
        }.runTask(SimplePlugin.getInstance())
    }

    /*
	 * Scans the given region file
	 */
    private fun scanFile(file: File, queue: Queue<File>) {
        val matcher: Matcher = FILE_PATTERN.matcher(file.getName())
        if (!matcher.matches()) return
        val regionX: Int = Integer.parseInt(matcher.group(1))
        val regionZ: Int = Integer.parseInt(matcher.group(2))
        System.out.print("[" + Math.round((this.processedFilesCount++).toDouble() / this.totalFilesCount.toDouble() * 100) + "%] Processing " + file)
        // Calculate time, collect memory and increase pauses in between if running out of memory
        if (System.currentTimeMillis() - this.lastTick > 4000) {
            val free: Long = Runtime.getRuntime().freeMemory() / 1000000
            if (free < 200) {
                System.out.print(" [Low memory (" + free + "Mb)! Running GC and increasing delay between operations ..]")
                WAIT_TIME_BETWEEN_SCAN_SECONDS = +2
                System.gc()
                Common.sleep(5000)
            } else System.out.print(" [free memory = " + free + " mb]")
            this.lastTick = System.currentTimeMillis()
        }
        System.out.println()
        // Load the file
        val region: Any = RegionAccessor.getRegionFile(this.world!!.getName(), file)
        // Load each chunk within that file
        scan@ for (x in 0..31) for (z in 0..31) {
            val chunkX: Int = x + (regionX shl 5)
            val chunkZ: Int = z + (regionZ shl 5)
            if (RegionAccessor.isChunkSaved(
                    region,
                    x,
                    z
                )
            ) if (this.fastMode) this.onChunkScanFast(chunkX, chunkZ)
            else {
                val chunk: Chunk = this.world!!.getChunkAt(chunkX, chunkZ)
                try {
                    this.onChunkScan(chunk)
                } catch (t: Throwable) {
                    Common.error(t, "Failed to scan chunk " + chunk + ", aborting for safety")
                    break@scan
                }
            }
        }
        // Save
        try {
            RegionAccessor.save(region)
        } catch (t: Throwable) {
            Common.log("Failed to save region " + file + ", operation stopped.")
            Remain.sneaky(t)
        }
        if (this.fastMode) this.schedule0(queue)
        else Common.runLater(
            WAIT_TIME_BETWEEN_SCAN_SECONDS,
            { this.schedule0(queue) })
    }

    /**
     * 在区块被扫描并加载时调用
     * 仅在未启用快速模式时调用（默认情况）
     * 否则我们会调用你需要覆盖的 [onChunkScanFast] 方法
     *
     * @param chunk
     */
    protected abstract fun onChunkScan(chunk: Chunk)

    /**
     * 在区块被扫描并加载时调用
     * 仅在启用快速模式时调用
     *
     * @param chunkX
     * @param chunkZ
     */
    protected fun onChunkScanFast(chunkX: Int, chunkZ: Int) {
    }

    /**
     * 扫描完成时调用，在 [RegionScanCompleteEvent] 之后
     */
    protected fun onScanFinished() {
    }

    /**
     * 变化标记：正在扫描的世界
     */
    fun getWorld(): World? {
        return this.world
    }

    /**
     * 快速模式下我们不会加载区块，只返回它们的 x-z 坐标
     *
     * false = 调用 [onChunkScan]
     * true = 调用 [onChunkScanFast]
     */
    fun setFastMode(fastMode: Boolean) {
        this.fastMode = fastMode
    }

    companion object {
        /**
         * 将被扫描的文件夹
         */
        private val FOLDERS: Array<String> = arrayOf<String>("region", "DIM-1/region", "DIM1/region")

        /**
         * 有效的文件名模式
         */
        private val FILE_PATTERN: Pattern = Pattern.compile("r\\.(.+)\\.(.+)\\.mca")

        /**
         * 每次文件处理操作之间间隔的秒数。
         */
        private var WAIT_TIME_BETWEEN_SCAN_SECONDS: Int = 1
        // ------------------------------------------------------------------------------------------------------------
        // Static
        // ------------------------------------------------------------------------------------------------------------
        /**
         * 返回磁盘上为给定世界存储的所有区域文件
         *
         * @param world
         * @return
         */
        @JvmStatic
        fun getRegionFiles(world: World): Array<File>? {
            val regionDir: File? = getRegionDirectory(world)
            return if (regionDir == null) null else regionDir.listFiles(FilenameFilter { dir, name ->
                name.lowercase().endsWith(".mca")
            } as FilenameFilter)
        }

        /**
         * 返回给定世界的区域目录
         *
         * @param world
         * @return
         */
        private fun getRegionDirectory(world: World): File? {
            for (folder in FOLDERS) {
                val file: File = File(world.getWorldFolder(), folder)
                if (file.isDirectory()) return file
            }
            return null
        }

        /**
         * 根据给定世界的区域文件数量，
         * 获取扫描所需的时长
         *
         * @param world
         * @return
         */
        @JvmStatic
        fun getEstimatedWaitTimeSec(world: World): Int {
            val files: Array<File> = getRegionFiles(world)!!
            return (Math.round(WAIT_TIME_BETWEEN_SCAN_SECONDS * 1.5) * files.size).toInt()
        }
    }
}

/**
 * 用于访问区域文件的反射辅助类
 */
internal object RegionAccessor {
    private var regionFileConstructor: Constructor<*>? = null
    private var isChunkSaved: Method? = null
    private val atleast1_13: Boolean = MinecraftVersion.atLeast(V.v1_13)
    private val atleast1_14: Boolean = MinecraftVersion.atLeast(V.v1_14)
    private val atleast1_15: Boolean = MinecraftVersion.atLeast(V.v1_15)
    private val atleast1_16: Boolean = MinecraftVersion.atLeast(V.v1_16)
    private val atleast1_18: Boolean = MinecraftVersion.atLeast(V.v1_18)
    private val saveMethodName: String = if (this.atleast1_13) "close" else "c"

    init {
        try {
            val regionFileClass: Class<*> =
                ReflectionUtil.getNMSClass("RegionFile", "net.minecraft.world.level.chunk.storage.RegionFile")
            this.regionFileConstructor =
                if (this.atleast1_18) regionFileClass.getConstructor(
                    Path::class.java,
                    Path::class.java,
                    Boolean::class.javaPrimitiveType!!
                ) else if (this.atleast1_16) regionFileClass.getConstructor(
                    File::class.java,
                    File::class.java,
                    Boolean::class.javaPrimitiveType!!
                ) else if (this.atleast1_15) regionFileClass.getConstructor(
                    File::class.java,
                    File::class.java
                ) else regionFileClass.getConstructor(File::class.java)
            this.isChunkSaved =
                if (this.atleast1_14) regionFileClass.getMethod(
                    "b",
                    ReflectionUtil.getNMSClass("ChunkCoordIntPair", "net.minecraft.world.level.ChunkCoordIntPair")
                ) else regionFileClass.getMethod(
                    if (this.atleast1_13) "b" else "c",
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!
                )
        } catch (ex: ReflectiveOperationException) {
            Remain.sneaky(ex)
        }
    }

    @JvmStatic
    fun getRegionFile(worldName: String, file: File): Any {
        try {
            val container: File = File(Bukkit.getWorldContainer(), worldName)
            val constructor: Constructor<*> = this.regionFileConstructor!!
            return if (this.atleast1_18) constructor.newInstance(
                file.toPath(),
                container.toPath(),
                false
            ) else if (this.atleast1_16) constructor.newInstance(
                file,
                container,
                false
            ) else if (this.atleast1_15) constructor.newInstance(
                file,
                container
            ) else constructor.newInstance(file)
        } catch (ex: Throwable) {
            throw RuntimeException("Could not create region file from " + file, ex)
        }
    }

    @JvmStatic
    fun isChunkSaved(region: Any, x: Int, z: Int): Boolean {
        try {
            val method: Method = this.isChunkSaved!!
            if (MinecraftVersion.newerThan(V.v1_13)) {
                val chunkCoordinates: Any =
                    ReflectionUtil.getNMSClass("ChunkCoordIntPair", "net.minecraft.world.level.ChunkCoordIntPair")
                        .getConstructor(Int::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!)
                        .newInstance(x, z)
                return method.invoke(
                    region,
                    chunkCoordinates
                ) as Boolean
            }
            return method.invoke(region, x, z) as Boolean
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(ex, "Could not find if region file " + region + " has chunk at " + x + " " + z)
        }
    }

    @JvmStatic
    fun save(region: Any) {
        try {
            region.javaClass.getDeclaredMethod(this.saveMethodName).invoke(region)
        } catch (ex: ReflectiveOperationException) {
            throw ReflectionException(ex, "Error saving region " + region)
        }
    }
}
