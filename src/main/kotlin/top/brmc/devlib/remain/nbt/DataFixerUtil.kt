package top.brmc.devlib.remain.nbt

import com.mojang.datafixers.DSL.TypeReference
import com.mojang.datafixers.DataFixer
import com.mojang.serialization.Dynamic
import com.mojang.serialization.DynamicOps

internal object DataFixerUtil {
    // https://minecraft.wiki/w/Data_version
    const val VERSION1_12R1: Int = 1343
    const val VERSION1_16R1: Int = 2586
    const val VERSION1_17R1: Int = 2730
    const val VERSION1_18R1: Int = 2975
    const val VERSION1_19R1: Int = 3120
    const val VERSION1_19R3: Int = 3337
    const val VERSION1_20R1: Int = 3465
    const val VERSION1_20R2: Int = 3578
    const val VERSION1_20R3: Int = 3700
    const val VERSION1_20R4: Int = 3837
    const val VERSION1_21R1: Int = 3953
    const val VERSION1_21R2: Int = 4080
    const val VERSION1_21R3: Int = 4189
    const val VERSION1_21R4: Int = 4323
    const val VERSION1_21R5: Int = 4435
    const val VERSION1_21R6: Int = 4554
    const val VERSION1_21R7: Int = 4671
    const val VERSION_26_1: Int = 4786
    const val VERSION_26_2: Int = 4903

    // There was a mixup between version numbers and revisions, kept for compatibility, use the above revision numbers
    @Deprecated("Deprecated in Java")
    const val VERSION1_12_2: Int = 1343

    @Deprecated("Deprecated in Java")
    const val VERSION1_16_5: Int = 2586

    @Deprecated("Deprecated in Java")
    const val VERSION1_17_1: Int = 2730

    @Deprecated("Deprecated in Java")
    const val VERSION1_18_2: Int = 2975

    @Deprecated("Deprecated in Java")
    const val VERSION1_19_2: Int = 3120

    @Deprecated("Deprecated in Java")
    const val VERSION1_19_4: Int = 3337

    @Deprecated("Deprecated in Java")
    const val VERSION1_20_1: Int = 3465

    @Deprecated("Deprecated in Java")
    const val VERSION1_20_2: Int = 3578

    @Deprecated("Deprecated in Java")
    const val VERSION1_20_4: Int = 3700

    @Deprecated("Deprecated in Java")
    const val VERSION1_20_5: Int = 3837

    // the 1.21 versions use Revision instead of patch versions, unlike the other above. kept for compatibility
    @Deprecated("Deprecated in Java")
    const val VERSION1_21: Int = 3953

    @Deprecated("Deprecated in Java")
    const val VERSION1_21_2: Int = 4080

    @Deprecated("Deprecated in Java")
    const val VERSION1_21_3: Int = 4189

    @Deprecated("Deprecated in Java")
    const val VERSION1_21_4: Int = 4323

    @Deprecated("Deprecated in Java")
    const val VERSION1_21_5: Int = 4435

    @Throws(
        NoSuchFieldException::class,
        SecurityException::class,
        IllegalArgumentException::class,
        IllegalAccessException::class
    )
    @JvmStatic
    fun fixUpRawItemData(nbt: Any?, fromVersion: Int, toVersion: Int): Any {
        val dataFixer: DataFixer = ReflectionMethod.GET_DATAFIXER.run(null) as DataFixer
        val itemStackReference: TypeReference = ReflectionUtil.getMappedField(
            ClassWrapper.NMS_REFERENCES.getClazz()!!,
            "net.minecraft.util.datafix.fixes.References#ITEM_STACK"
        ).get(null) as TypeReference
        val nbtOps: DynamicOps<Any> =
            ReflectionUtil.getMappedField(ClassWrapper.NMS_NBTOPS.getClazz()!!, "net.minecraft.nbt.NbtOps#INSTANCE")
                .get(null) as DynamicOps<Any>
        val fixed: Dynamic<Any> = dataFixer.update(
            itemStackReference, Dynamic(nbtOps, nbt), fromVersion,
            toVersion
        )
        return fixed.getValue()
    }

    @Throws(
        NoSuchFieldException::class,
        SecurityException::class,
        IllegalArgumentException::class,
        IllegalAccessException::class
    )
    @JvmStatic
    fun fixUpItemData(nbt: ReadWriteNBT, fromVersion: Int, toVersion: Int): ReadWriteNBT {
        val tag: ReadWriteNBT = NBT.wrapNMSTag(
            fixUpRawItemData(
                NBTReflectionUtil.getToCompount((nbt as NBTCompound).getCompound(), nbt as NBTCompound), fromVersion,
                toVersion
            )
        )
        tag.setInteger("DataVersion", toVersion)
        return tag
    }

    @Throws(
        NoSuchFieldException::class,
        SecurityException::class,
        IllegalArgumentException::class,
        IllegalAccessException::class
    )
    @JvmStatic
    fun fixUpItemData(nbt: ReadWriteNBT, fromVersion: Int): ReadWriteNBT {
        return fixUpItemData(
            nbt,
            fromVersion,
            getCurrentVersion()
        )
    }

    /**
     * 此方法返回与当前服务器最接近或完全相同的版本号。
     * 只包含人们合理会使用的版本；当目标版本早于 1.12.2 时，
     * 会以异常失败。（假设没有人会将 1.8 的物品更新到 1.11；
     * 如果有，请直接将版本号提供给转换
     * 方法）
     *
     * @return
     */
    @JvmStatic
    fun getCurrentVersion(): Int {
        if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC26_2)) return VERSION_26_2
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC26_1)) return VERSION_26_1
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R7)) return VERSION1_21R7
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R6)) return VERSION1_21R6
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R5)) return VERSION1_21R5
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R4)) return VERSION1_21R4
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R3)) return VERSION1_21R3
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R2)) return VERSION1_21R2
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_21_R1)) return VERSION1_21R1
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R4)) return VERSION1_20R4
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R3)) return VERSION1_20R3
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_20_R1)) return VERSION1_20R1
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_19_R3)) return VERSION1_19R3
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_19_R1)) return VERSION1_19R1
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_18_R1)) return VERSION1_18R1
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_17_R1)) return VERSION1_17R1
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_16_R1)) return VERSION1_16R1
        else if (MinecraftVersion.isAtLeastVersion(MinecraftVersion.MC1_12_R1)) return VERSION1_12R1
        throw NbtApiException(
            "Trying to update data *to* a version before 1.12.2? Something is probably going wrong, contact the plugin author."
        )
    }
}
