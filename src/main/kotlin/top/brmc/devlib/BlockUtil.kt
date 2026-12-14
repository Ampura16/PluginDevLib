package top.brmc.devlib

import java.util.ArrayList
import java.util.Collections
import java.util.HashSet
import java.util.function.Predicate
import java.util.regex.Pattern
import org.bukkit.Chunk
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.World.Environment
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.entity.FallingBlock
import org.bukkit.util.BlockIterator
import org.bukkit.util.Vector
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.Remain

/**
 * 用于方块操作的工具类。
 */
object BlockUtil {
    /**
     * 匹配所有 DOUBLE 或 STEP 方块名称
     */
    private val SLAB_PATTERN: Pattern = Pattern.compile("(?!DOUBLE).*STEP")

    /**
     * 向上搜索给定树木所有部分时
     * 使用的方块朝向
     */
    private val TREE_TRUNK_FACES: Array<BlockFace> =
        arrayOf<BlockFace>(BlockFace.UP, BlockFace.WEST, BlockFace.EAST, BlockFace.NORTH, BlockFace.SOUTH)

    /**
     * 树木可自然生长的安全方块列表
     */
    private val TREE_GROUND_BLOCKS: MutableSet<String> =
        Common.newSet("GRASS_BLOCK", "COARSE_DIRT", "DIRT", "MYCELIUM", "PODZOL")

    /**
     * 创建包围盒位置时的垂直间距，
     * 见 [getBoundingBox]
     */
    @JvmField
    var BOUNDING_VERTICAL_GAP: Double = 1.0

    /**
     * 创建包围盒位置时的水平间距，
     * 见 [getBoundingBox]
     */
    @JvmField
    var BOUNDING_HORIZONTAL_GAP: Double = 1.0

    // ------------------------------------------------------------------------------------------------------------
    // Cuboid region manipulation
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 若给定位置在两个向量长方体边界之内则返回 true
     *
     * @param location
     * @param primary
     * @param secondary
     * @return
     */
    @JvmStatic
    fun isWithinCuboid(location: Location, primary: Location, secondary: Location): Boolean {
        val locX: Double = location.getX()
        val locY: Double = location.getY()
        val locZ: Double = location.getZ()
        val x: Int = primary.getBlockX()
        val y: Int = primary.getBlockY()
        val z: Int = primary.getBlockZ()
        val x1: Int = secondary.getBlockX()
        val y1: Int = secondary.getBlockY()
        val z1: Int = secondary.getBlockZ()
        if (locX >= x && locX <= x1 || locX <= x && locX >= x1) if (locZ >= z && locZ <= z1 || locZ <= z && locZ >= z1) if (locY >= y && locY <= y1 || locY <= y && locY >= y1) return true
        return false
    }

    /**
     * 返回代表区块包围盒的位置，
     * 例如渲染粒子效果时使用。
     *
     * @param chunk
     * @return
     */
    @JvmStatic
    fun getBoundingBox(chunk: Chunk): MutableSet<Location> {
        if (chunk == null) {
            throw NullPointerException("chunk is marked non-null but is null")
        }
        val minX: Int = chunk.getX() shl 4
        val minY: Int = 0
        val minZ: Int = chunk.getZ() shl 4
        val maxX: Int = minX or 15
        val maxY: Int = chunk.getWorld().getMaxHeight()
        val maxZ: Int = minZ or 15
        val primary: Location = Location(chunk.getWorld(), minX.toDouble(), minY.toDouble(), minZ.toDouble())
        val secondary: Location = Location(chunk.getWorld(), maxX.toDouble(), maxY.toDouble(), maxZ.toDouble())
        return getBoundingBox(primary, secondary)
    }

    /**
     * 返回代表长方体区域包围盒的位置，
     * 渲染粒子效果时使用
     *
     * @param primary
     * @param secondary
     * @return
     */
    @JvmStatic
    fun getBoundingBox(primary: Location, secondary: Location): MutableSet<Location> {
        val shape: MutableList<VectorHelper> = ArrayList()
        val min: VectorHelper = getMinimumPoint(primary, secondary)
        val max: VectorHelper =
            getMaximumPoint(primary, secondary).add(1.0, 0.0, 1.0)
        val height: Int = getHeight(primary, secondary)
        val bottomCorners: MutableList<VectorHelper> = ArrayList()
        bottomCorners.add(VectorHelper(min.getX(), min.getY(), min.getZ()))
        bottomCorners.add(VectorHelper(max.getX(), min.getY(), min.getZ()))
        bottomCorners.add(VectorHelper(max.getX(), min.getY(), max.getZ()))
        bottomCorners.add(VectorHelper(min.getX(), min.getY(), max.getZ()))
        for (i in 0..<bottomCorners.size) {
            val p1: VectorHelper = bottomCorners.get(i)
            val p2: VectorHelper =
                if (i + 1 < bottomCorners.size) bottomCorners.get(i + 1) as VectorHelper else bottomCorners.get(
                    0
                ) as VectorHelper
            val p3: VectorHelper = p1.add(0.0, height.toDouble(), 0.0)
            val p4: VectorHelper = p2.add(0.0, height.toDouble(), 0.0)
            shape.addAll(plotLine(p1, p2))
            shape.addAll(plotLine(p3, p4))
            shape.addAll(plotLine(p1, p3))
            var offset: Double = BOUNDING_VERTICAL_GAP
            while (offset < height) {
                val p5: VectorHelper = p1.add(0.0, offset, 0.0)
                val p6: VectorHelper = p2.add(0.0, offset, 0.0)
                shape.addAll(plotLine(p5, p6))
                offset += BOUNDING_VERTICAL_GAP
            }
        }
        val locations: MutableSet<Location> = HashSet()
        for (vector in shape) locations.add(Location(primary.getWorld(), vector.getX(), vector.getY(), vector.getZ()))
        return locations
    }

    private fun plotLine(
        p1: VectorHelper,
        p2: VectorHelper
    ): MutableList<VectorHelper> {
        val ShapeVectors: MutableList<VectorHelper> = ArrayList()
        val points: Int = (p1.distance(p2) / BOUNDING_HORIZONTAL_GAP).toInt() + 1
        val length: Double = p1.distance(p2)
        val gap: Double = length / (points - 1)
        val gapShapeVector: VectorHelper = p2.subtract(p1).normalize().multiply(gap)
        for (i in 0..<points) {
            val currentPoint: VectorHelper = p1.add(gapShapeVector.multiply(i.toDouble()))
            ShapeVectors.add(currentPoint)
        }
        return ShapeVectors
    }

    /**
     * 获取该向量穿过的第一个方块
     *
     * @param start
     * @param direction
     * @return
     */
    @JvmStatic
    fun getBlockIntersectionWithVector(start: Location, direction: Vector): Block? {
        val length: Int = Math.floor(direction.length()) as Int
        if (length >= 1) {
            try {
                val blockIterator: BlockIterator =
                    BlockIterator(start.getWorld(), start.toVector(), direction, 0.0, length)
                var block: Block
                while (blockIterator.hasNext()) {
                    block = blockIterator.next()
                    if (block.getType().isSolid()) return block
                }
            } catch (exception: IllegalStateException) {
                return null
            }
        }
        return null
    }

    // ------------------------------------------------------------------------------------------------------------
    // Spherical manipulation
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 获取给定 3D 球形半径内的所有位置，可空心可实心
     *
     * 注意：调用此操作会造成性能损失（半径 30 时超过 100 毫秒！），请小心。
     *
     * @param location
     * @param radius
     * @param hollow
     * @return
     */
    @JvmStatic
    fun getSphere(location: Location, radius: Int, hollow: Boolean): MutableSet<Location> {
        val blocks: MutableSet<Location> = HashSet()
        val world: World = location.getWorld()
        val X: Int = location.getBlockX()
        val Y: Int = location.getBlockY()
        val Z: Int = location.getBlockZ()
        val radiusSquared: Int = radius * radius
        if (hollow) {
            for (x in X - radius..X + radius) for (y in Y - radius..Y + radius) for (z in Z - radius..Z + radius) if ((X - x) * (X - x) + (Y - y) * (Y - y) + (Z - z) * (Z - z) <= radiusSquared) blocks.add(
                Location(world, x.toDouble(), y.toDouble(), z.toDouble())
            )
            return makeHollow(blocks, true)
        }
        for (x in X - radius..X + radius) for (y in Y - radius..Y + radius) for (z in Z - radius..Z + radius) if ((X - x) * (X - x) + (Y - y) * (Y - y) + (Z - z) * (Z - z) <= radiusSquared) blocks.add(
            Location(world, x.toDouble(), y.toDouble(), z.toDouble())
        )
        return blocks
    }

    /**
     * 获取给定 2D 圆形半径内的所有位置，可空心圆可实心圆
     *
     * 注意：调用此操作会造成性能损失（半径 30 时超过 100 毫秒！），请小心。
     *
     * @param location
     * @param radius
     * @param hollow
     * @return
     */
    @JvmStatic
    fun getCircle(location: Location, radius: Int, hollow: Boolean): MutableSet<Location> {
        val blocks: MutableSet<Location> = HashSet()
        val world: World = location.getWorld()
        val initialX: Int = location.getBlockX()
        val initialY: Int = location.getBlockY()
        val initialZ: Int = location.getBlockZ()
        val radiusSquared: Int = radius * radius
        if (hollow) {
            for (x in initialX - radius..initialX + radius) for (z in initialZ - radius..initialZ + radius) if ((initialX - x) * (initialX - x) + (initialZ - z) * (initialZ - z) <= radiusSquared) blocks.add(
                Location(world, x.toDouble(), initialY.toDouble(), z.toDouble())
            )
            return makeHollow(blocks, false)
        }
        for (x in initialX - radius..initialX + radius) for (z in initialZ - radius..initialZ + radius) if ((initialX - x) * (initialX - x) + (initialZ - z) * (initialZ - z) <= radiusSquared) blocks.add(
            Location(world, x.toDouble(), initialY.toDouble(), z.toDouble())
        )
        return blocks
    }

    /**
     * 从所有给定点创建新的外围位置点列表
     *
     * @param blocks
     * @param sphere
     * @return
     */
    private fun makeHollow(blocks: MutableSet<Location>, sphere: Boolean): MutableSet<Location> {
        val edge: MutableSet<Location> = HashSet()
        if (!sphere) {
            for (location in blocks) {
                val world: World = location.getWorld()
                val x: Int = location.getBlockX()
                val y: Int = location.getBlockY()
                val z: Int = location.getBlockZ()
                val front: Location = Location(world, (x + 1).toDouble(), y.toDouble(), z.toDouble())
                val back: Location = Location(world, (x - 1).toDouble(), y.toDouble(), z.toDouble())
                val left: Location = Location(world, x.toDouble(), y.toDouble(), (z + 1).toDouble())
                val right: Location = Location(world, x.toDouble(), y.toDouble(), (z - 1).toDouble())
                if (!(blocks.contains(front) && blocks.contains(back) && blocks.contains(left) && blocks.contains(right))) edge.add(
                    location
                )
            }
            return edge
        }
        for (location in blocks) {
            val world: World = location.getWorld()
            val x: Int = location.getBlockX()
            val y: Int = location.getBlockY()
            val z: Int = location.getBlockZ()
            val front: Location = Location(world, (x + 1).toDouble(), y.toDouble(), z.toDouble())
            val back: Location = Location(world, (x - 1).toDouble(), y.toDouble(), z.toDouble())
            val left: Location = Location(world, x.toDouble(), y.toDouble(), (z + 1).toDouble())
            val right: Location = Location(world, x.toDouble(), y.toDouble(), (z - 1).toDouble())
            val top: Location = Location(world, x.toDouble(), (y + 1).toDouble(), z.toDouble())
            val bottom: Location = Location(world, x.toDouble(), (y - 1).toDouble(), z.toDouble())
            if (!(blocks.contains(front) && blocks.contains(back) && blocks.contains(left) && blocks.contains(right) && blocks.contains(
                    top
                ) && blocks.contains(bottom))
            ) edge.add(location)
        }
        return edge
    }

    // ------------------------------------------------------------------------------------------------------------
    // Getting blocks within a cuboid
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回两个长方体边界内的所有方块（可能耗时较久）
     *
     * @param primary
     * @param secondary
     * @return
     */
    @JvmStatic
    fun getBlocks(primary: Location, secondary: Location): MutableList<Block> {
        Valid.checkNotNull(primary, "Primary region point must be set!")
        Valid.checkNotNull(secondary, "Secondary region point must be set!")
        val blocks: MutableList<Block> = ArrayList()
        val topBlockX: Int =
            if (primary.getBlockX() < secondary.getBlockX()) secondary.getBlockX() else primary.getBlockX()
        val bottomBlockX: Int =
            if (primary.getBlockX() > secondary.getBlockX()) secondary.getBlockX() else primary.getBlockX()
        val topBlockY: Int =
            if (primary.getBlockY() < secondary.getBlockY()) secondary.getBlockY() else primary.getBlockY()
        val bottomBlockY: Int =
            if (primary.getBlockY() > secondary.getBlockY()) secondary.getBlockY() else primary.getBlockY()
        val topBlockZ: Int =
            if (primary.getBlockZ() < secondary.getBlockZ()) secondary.getBlockZ() else primary.getBlockZ()
        val bottomBlockZ: Int =
            if (primary.getBlockZ() > secondary.getBlockZ()) secondary.getBlockZ() else primary.getBlockZ()
        for (x in bottomBlockX..topBlockX) for (z in bottomBlockZ..topBlockZ) for (y in bottomBlockY..topBlockY) {
            val block: Block = primary.getWorld().getBlockAt(x, y, z)
            if (block != null) blocks.add(block)
        }
        return blocks
    }

    /**
     * 返回给定区块中的所有方块
     *
     * @param chunk
     * @return
     */
    @JvmStatic
    fun getBlocks(chunk: Chunk): MutableList<Block> {
        if (chunk == null) {
            throw NullPointerException("chunk is marked non-null but is null")
        }
        val blocks: MutableList<Block> = ArrayList()
        val minX: Int = chunk.getX() shl 4
        val minZ: Int = chunk.getZ() shl 4
        val maxX: Int = minX or 15
        val maxY: Int = chunk.getWorld().getMaxHeight()
        val maxZ: Int = minZ or 15
        for (x in minX..maxX) for (y in 0..maxY) for (z in minZ..maxZ) blocks.add(chunk.getBlock(x, y, z))
        return blocks
    }

    /**
     * 获取以传入 Location 为中心的特定区域内的所有方块
     *
     * @param loc
     * @param height
     * @param radius
     * @return
     */
    @JvmStatic
    fun getBlocks(loc: Location, height: Int, radius: Int): MutableList<Block> {
        val blocks: MutableList<Block> = ArrayList()
        for (y in 0..<height) for (x in -radius..radius) for (z in -radius..radius) {
            val checkBlock: Block = loc.getBlock().getRelative(x, y, z)
            if (checkBlock != null && checkBlock.getType() !== Material.AIR) blocks.add(checkBlock)
        }
        return blocks
    }

    /**
     * 返回给定位置周围的区块
     *
     * @param location
     * @param radius
     * @return
     */
    @JvmStatic
    fun getChunks(location: Location, radius: Int): MutableList<Chunk> {
        val addedChunks: HashSet<Chunk> = HashSet()
        val world: World = location.getWorld()
        val chunkX: Int = location.getBlockX() shr 4
        val chunkZ: Int = location.getBlockZ() shr 4
        for (x in chunkX - radius..chunkX + radius) for (z in chunkZ - radius..chunkZ + radius) if (world.isChunkLoaded(
                x,
                z
            )
        ) addedChunks.add(world.getChunkAt(x, z))
        return ArrayList(addedChunks)
    }

    /**
     * 返回区块内的所有 x-z 位置
     *
     * @param chunk
     * @return
     */
    @JvmStatic
    fun getXZLocations(chunk: Chunk): MutableList<Location> {
        val found: MutableList<Location> = ArrayList()
        val chunkX: Int = chunk.getX() shl 4
        val chunkZ: Int = chunk.getZ() shl 4
        for (x in chunkX..<chunkX + 16) for (z in chunkZ..<chunkZ + 16) found.add(Location(chunk.getWorld(), x.toDouble(), 0.0, z.toDouble()))
        return found
    }

    /**
     * 返回与给定树木方块向上相连的所有树叶/原木。
     * 各部分按 Y 坐标从低到高排序。
     *
     * @param treeBase
     * @return
     */
    @JvmStatic
    fun getTreePartsUp(treeBase: Block): MutableList<Block> {
        val baseMaterial: Material = treeBase.getState().getType()
        val logType: String = if (MinecraftVersion.atLeast(V.v1_13)) baseMaterial.toString() else "LOG"
        val leaveType: String =
            if (MinecraftVersion.atLeast(V.v1_13)) logType.replace("_LOG", "") + "_LEAVES" else "LEAVES"
        val treeParts: MutableSet<Block> = HashSet()
        val toSearch: MutableSet<Block> = HashSet()
        val searched: MutableSet<Block> = HashSet()
        toSearch.add(treeBase.getRelative(BlockFace.UP))
        searched.add(treeBase)
        var cycle: Int
        cycle = 0
        while (cycle < 1000 && !toSearch.isEmpty()) {
            val block: Block = toSearch.iterator().next()
            toSearch.remove(block)
            searched.add(block)
            if (block.getType().toString().equals(logType) || block.getType().toString().equals(leaveType)) {
                treeParts.add(block)
                for (face in TREE_TRUNK_FACES) {
                    val relative: Block = block.getRelative(face)
                    if (!searched.contains(relative)) toSearch.add(relative)
                }
            } else if (!block.getType().isTransparent()) return ArrayList()
            cycle++
        }
        return ArrayList(treeParts)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Block type checkers
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 返回给定方块是否为 "LOG" 类型，我们会向下搜索到底部相连的方块，
     * 以判断其是否立于树木地面方块上。
     *
     * @param treeBaseBlock
     * @return
     */
    @JvmStatic
    fun isLogOnGround(treeBaseBlock: Block): Boolean {
        // Validates the block passed in is actually a log
        var treeBaseBlock: Block = treeBaseBlock
        if (!(CompMaterial.isLog(treeBaseBlock.getType()))) return false
        // Reach for the bottom most tree-like block
        while (CompMaterial.isLog(treeBaseBlock.getType())) treeBaseBlock = treeBaseBlock.getRelative(BlockFace.DOWN)
        return TREE_GROUND_BLOCKS.contains(
            CompMaterial.fromMaterial(treeBaseBlock.getType()).toString()
        )
    }

    /**
     * 落在此材质上的 FallingBlock 会碎裂并掉到
     * 地上吗？
     *
     * @param material 要检查的材质
     * @return boolean
     */
    @JvmStatic
    fun isBreakingFallingBlock(material: Material): Boolean {
        return material.isTransparent() && material !== CompMaterial.NETHER_PORTAL.getMaterial() && material !== CompMaterial.END_PORTAL.getMaterial() || material === CompMaterial.COBWEB.getMaterial() || material === Material.DAYLIGHT_DETECTOR || CompMaterial.isTrapDoor(
            material
        ) || material === CompMaterial.OAK_SIGN.getMaterial() || CompMaterial.isWallSign(material) ||  // Match all slabs besides double slab
                SLAB_PATTERN.matcher(material.name).matches()
    }

    /**
     * 若给定材质是工具（例如不可堆叠）则返回 true
     *
     * @param material
     * @return
     */
    @JvmStatic
    fun isTool(material: Material): Boolean {
        // axe & pickaxe
        // water, milk, lava,..
        return material.name.endsWith("AXE") || material.name.endsWith("SPADE") || material.name
            .endsWith("SWORD") || material.name.endsWith("HOE") || material.name
            .endsWith("BUCKET") || material === CompMaterial.BOW.getMaterial() || material === CompMaterial.FISHING_ROD.getMaterial() || material === CompMaterial.CLOCK.getMaterial() || material === CompMaterial.COMPASS.getMaterial() || material === CompMaterial.FLINT_AND_STEEL.getMaterial()
    }

    /**
     * 若该材质是盔甲则返回 true
     *
     * @param material
     * @return
     */
    @JvmStatic
    fun isArmor(material: Material): Boolean {
        return material.name.endsWith("HELMET") || material.name.endsWith("CHESTPLATE") || material.name
            .endsWith("LEGGINGS") || material.name.endsWith("BOOTS")
    }

    /**
     * 若方块可安全选中则返回 true
     *
     * @param material 该材质
     * @return
     */
    @JvmStatic
    fun isForBlockSelection(material: Material): Boolean {
        if (!material.isBlock() || material === Material.AIR) return false
        try {
            if (material.isInteractable())  // Ignore chests etc.
                return false
        } catch (t: Throwable) {
        }
        try {
            if (material.hasGravity())  // Ignore falling blocks
                return false
        } catch (t: Throwable) {
        }
        return material.isSolid()
    }

    // ------------------------------------------------------------------------------------------------------------
    // Finding blocks and locations
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 从上到下扫描该位置，找到既非空气也非雪的最高 Y 坐标。
     * 这将返回雪层上方的空坐标。
     *
     * @param location
     * @return Y 坐标，若未找到则返回 -1
     */
    @JvmStatic
    fun findHighestBlockNoSnow(location: Location): Int {
        return findHighestBlockNoSnow(
            location.getWorld(),
            location.getBlockX(),
            location.getBlockZ()
        )
    }

    /**
     * 从上到下扫描该位置，找到既非空气也非雪的最高 Y 坐标。
     * 这将返回雪层上方的空坐标。
     *
     * @param world
     * @param x
     * @param z
     * @return Y 坐标，若未找到则返回 -1
     */
    @JvmStatic
    fun findHighestBlockNoSnow(world: World, x: Int, z: Int): Int {
        for (y in world.getMaxHeight() - 1 downTo 1) {
            val block: Block = world.getBlockAt(x, y, z)
            if (!CompMaterial.isAir(block) && !block.getType().toString().equals("BARRIER")) {
                if (block.getType() === CompMaterial.SNOW_BLOCK.getMaterial()) return -1
                if (block.getType() === CompMaterial.SNOW.getMaterial()) continue
                return y + 1
            }
        }
        return -1
    }

    /**
     * 从上到下扫描该位置，找到匹配
     * 给定谓词的最高 Y 非空气坐标。
     *
     * @param location
     * @param predicate
     * @return
     */
    @JvmStatic
    fun findHighestBlock(location: Location, predicate: Predicate<Material>): Int {
        return findHighestBlock(
            location.getWorld(),
            location.getBlockX(),
            location.getBlockZ(),
            predicate
        )
    }

    /**
     * 从上到下扫描该位置，找到匹配给定谓词的最高 Y 非空气坐标。
     * 对于下界世界，建议使用 [findHighestNetherAirBlock]
     *
     * @param world
     * @param x
     * @param z
     * @param predicate
     * @return Y 坐标，若未找到则返回 -1
     */
    @JvmStatic
    fun findHighestBlock(world: World, x: Int, z: Int, predicate: Predicate<Material>): Int {
        val minHeight: Int = if (MinecraftVersion.atLeast(V.v1_18)) world.getMinHeight() else 0
        for (y in world.getMaxHeight() - 1 downTo minHeight + 1) {
            val block: Block = world.getBlockAt(x, y, z)
            if (block != null && !CompMaterial.isAir(block) && predicate.test(block.getType())) return y + 1
        }
        return -1
    }

    /**
     * 扫描坐标，找到匹配给定谓词的最高 Y 非空气坐标。
     * 对于下界世界，建议使用 [findHighestNetherAirBlock]
     *
     * @param location
     * @param topDown
     * @param predicate
     * @return
     */
    @JvmStatic
    fun findAirBlock(location: Location, topDown: Boolean, predicate: Predicate<Material>): Int {
        return findAirBlock(
            location.getWorld(),
            location.getBlockX(),
            location.getBlockZ(),
            topDown,
            predicate
        )
    }

    /**
     * 扫描坐标，找到匹配给定谓词的最高 Y 非空气坐标。
     * 对于下界世界，建议使用 [findHighestNetherAirBlock]
     *
     * @param world
     * @param x
     * @param z
     * @param topDown
     * @param predicate
     * @return
     */
    @JvmStatic
    fun findAirBlock(
        world: World,
        x: Int,
        z: Int,
        topDown: Boolean,
        predicate: Predicate<Material>
    ): Int {
        val minHeight: Int = (if (MinecraftVersion.atLeast(V.v1_18)) world.getMinHeight() else 0) + 1
        if (topDown) for (y in world.getMaxHeight() - 1 downTo minHeight + 1) {
            val block: Block = world.getBlockAt(x, y, z)
            if (block != null && !CompMaterial.isAir(block) && predicate.test(block.getType())) return y + 1
        }
        else for (y in minHeight..<world.getMaxHeight() - 1) {
            val block: Block = world.getBlockAt(x, y, z)
            val blockAbove: Block = block.getRelative(BlockFace.UP)
            val blockTwoAbove: Block = blockAbove.getRelative(BlockFace.UP)
            if (block != null && CompMaterial.isAir(blockAbove) && CompMaterial.isAir(blockTwoAbove) && predicate.test(
                    block.getType()
                )
            ) return y + 1
        }
        return -1
    }

    /**
     * @see .findHighestNetherAirBlock
     * @param location
     * @return
     */
    @JvmStatic
    fun findHighestNetherAirBlock(location: Location): Int {
        if (location == null) {
            throw NullPointerException("location is marked non-null but is null")
        }
        return findHighestNetherAirBlock(
            location.getWorld(),
            location.getBlockX(),
            location.getBlockZ()
        )
    }

    /**
     * 返回第一个上方是空气、下方是实心方块的空气方块。用于从下往上寻找下界位置来生成生物
     * （不会像 [findHighestBlock] 那样生成在顶部基岩上）。
     *
     * @param world
     * @param x
     * @param z
     * @return
     */
    @JvmStatic
    fun findHighestNetherAirBlock(world: World, x: Int, z: Int): Int {
        if (world == null) {
            throw NullPointerException("world is marked non-null but is null")
        }
        Valid.checkBoolean(
            world.getEnvironment() === Environment.NETHER,
            "findHighestNetherAirBlock must be called in nether worlds, " + world.getName() + " is of type " + world.getEnvironment()
        )
        for (y in 0..<world.getMaxHeight()) {
            val block: Block = world.getBlockAt(x, y, z)
            val above: Block = block.getRelative(BlockFace.UP)
            val below: Block = block.getRelative(BlockFace.DOWN)
            if (block != null && CompMaterial.isAir(block) && CompMaterial.isAir(above) && !CompMaterial.isAir(below) && below.getType()
                    .isSolid()
            ) return y
        }
        return -1
    }

    /**
     * 返回给定位置列表中与给定位置最近的位置
     *
     * @param location
     * @param locations
     * @return
     */
    @JvmStatic
    fun findClosestLocation(location: Location, locations: MutableList<Location>): Location {
        var locations: MutableList<Location> = locations
        locations = ArrayList(locations)
        val playerLocation: Location = location
        Collections.sort(locations, { f, s -> java.lang.Double.compare(f.distance(playerLocation), s.distance(playerLocation)) })
        return locations.get(0)
    }

    // ------------------------------------------------------------------------------------------------------------
    // Shooting blocks
    // ------------------------------------------------------------------------------------------------------------
    /**
     * 以给定速度（也许是你的箭速？）将给定方块射向天空，
     * 甚至能让方块在撞击时燃烧。被射出的方块会被设为空气
     *
     * @param block
     * @param velocity
     * @return
     */
    @JvmStatic
    fun shootBlock(block: Block, velocity: Vector): FallingBlock? {
        return shootBlock(block, velocity, 0.0)
    }

    /**
     * 以给定速度（也许是你的箭速？）将给定方块射向天空，
     * 甚至能让方块在撞击时燃烧。被射出的方块会被设为空气
     *
     * 我们会用随机数微调速度以增加真实感，若你不想要这样，
     * 请使用 [spawnFallingBlock]
     *
     * @param block
     * @param velocity
     * @param burnOnFallChance 从 0.0 到 1.0
     * @return
     */
    @JvmStatic
    fun shootBlock(block: Block, velocity: Vector, burnOnFallChance: Double): FallingBlock? {
        if (!canShootBlock(block)) return null
        val falling: FallingBlock =
            Remain.spawnFallingBlock(block.getLocation().clone().add(0.5, 0.0, 0.5), block.getType())!!
        run {
            // Set velocity to reflect the given velocity but change a bit for more realism
            val x: Double = MathUtil.range(velocity.getX(), -2.0, 2.0) * 0.5
            val y: Double = Math.random()
            val z: Double = MathUtil.range(velocity.getZ(), -2.0, 2.0) * 0.5
            falling.setVelocity(Vector(x, y, z))
        }
        if (RandomUtil.chanceD(burnOnFallChance) && block.getType()
                .isBurnable()
        ) scheduleBurnOnFall(falling)
        // Prevent drop
        falling.setDropItem(false)
        // Remove the block
        block.setType(Material.AIR)
        return falling
    }

    /**
     * 仅生成掉落方块，不调整其速度
     *
     * @param block
     * @param velocity
     * @return
     */
    @JvmStatic
    fun spawnFallingBlock(block: Block, velocity: Vector): FallingBlock {
        val falling: FallingBlock =
            Remain.spawnFallingBlock(block.getLocation().clone().add(0.5, 0.0, 0.5), block.getType())!!
        // Apply velocity
        falling.setVelocity(velocity)
        // Prevent drop
        falling.setDropItem(false)
        // Remove the block
        block.setType(Material.AIR)
        return falling
    }

    /**
     * 返回发射此方块所允许的材质类型
     *
     * @param block
     * @return
     */
    private fun canShootBlock(block: Block): Boolean {
        val material: Material = block.getType()
        return !CompMaterial.isAir(material) && (material.toString().contains("STEP") || material.toString()
            .contains("SLAB") || isForBlockSelection(material))
    }

    /**
     * 安排飞行方块在撞击时着火
     *
     * @param block
     */
    private fun scheduleBurnOnFall(block: FallingBlock) {
        EntityUtil.trackFalling(block, {
            val upperBlock: Block = block.getLocation().getBlock().getRelative(BlockFace.UP)
            if (upperBlock.getType() === Material.AIR) upperBlock.setType(Material.FIRE)
        })
    }

    // ------------------------------------------------------------------------------------------------------------
    // Helper classes
    // ------------------------------------------------------------------------------------------------------------
    private fun getMinimumPoint(pos1: Location, pos2: Location): VectorHelper {
        return VectorHelper(
            Math.min(pos1.getX(), pos2.getX()),
            Math.min(pos1.getY(), pos2.getY()),
            Math.min(pos1.getZ(), pos2.getZ())
        )
    }

    private fun getMaximumPoint(pos1: Location, pos2: Location): VectorHelper {
        return VectorHelper(
            Math.max(pos1.getX(), pos2.getX()),
            Math.max(pos1.getY(), pos2.getY()),
            Math.max(pos1.getZ(), pos2.getZ())
        )
    }

    private fun getHeight(pos1: Location, pos2: Location): Int {
        val min: VectorHelper = getMinimumPoint(pos1, pos2)
        val max: VectorHelper = getMaximumPoint(pos1, pos2)
        return (max.getY() - min.getY() + 1.0).toInt()
    }


    private class VectorHelper(x: Double, y: Double, z: Double) {
        @JvmField
        protected val x: Double
        @JvmField
        protected val y: Double
        @JvmField
        protected val z: Double

        fun add(other: VectorHelper): VectorHelper {
            return this.add(other.x, other.y, other.z)
        }

        fun add(x: Double, y: Double, z: Double): VectorHelper {
            return VectorHelper(this.x + x, this.y + y, this.z + z)
        }

        fun subtract(other: VectorHelper): VectorHelper {
            return this.subtract(other.x, other.y, other.z)
        }

        fun subtract(x: Double, y: Double, z: Double): VectorHelper {
            return VectorHelper(this.x - x, this.y - y, this.z - z)
        }

        fun multiply(n: Double): VectorHelper {
            return VectorHelper(this.x * n, this.y * n, this.z * n)
        }

        fun divide(n: Double): VectorHelper {
            return VectorHelper(this.x / n, this.y / n, this.z / n)
        }

        fun length(): Double {
            return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z)
        }

        fun distance(other: VectorHelper): Double {
            return Math.sqrt(
                Math.pow(other.x - this.x, 2.0) + Math.pow(other.y - this.y, 2.0) + Math.pow(
                    other.z - this.z,
                    2.0
                )
            )
        }

        fun normalize(): VectorHelper {
            return this.divide(this.length())
        }

        override fun equals(obj: Any?): Boolean {
            if (obj !is VectorHelper) return false
            val other: VectorHelper = obj as VectorHelper
            return other.x == this.x && other.y == this.y && other.z == this.z
        }

        override fun toString(): String {
            return "(" + this.x + ", " + this.y + ", " + this.z + ")"
        }

        init {
            this.x = x
            this.y = y
            this.z = z
        }

        fun getX(): Double {
            return this.x
        }

        fun getY(): Double {
            return this.y
        }

        fun getZ(): Double {
            return this.z
        }
    }
}
