package top.brmc.devlib.remain.nbt

import java.io.InputStream
import java.io.OutputStream
import java.lang.reflect.Method
import java.util.Arrays
import java.util.UUID
import java.util.stream.Collectors
import org.bukkit.inventory.ItemStack
import top.brmc.devlib.Common

/**
 * 此类缓存方法反射，跟踪不同版本之间方法名的变化，
 * 并允许提前检查问题
 *
 * @author tr7zw
 */
enum class ReflectionMethod(
    targetClass: ClassWrapper, args: Array<Class<*>?>, addedSince: MinecraftVersion,
    removedAfter: MinecraftVersion?, vararg methodnames: ReflectionMethod.Since
) {
    COMPOUND_SET_FLOAT(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Float::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setFloat"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putFloat(java.lang.String,float)"
        )
    ),
    COMPOUND_SET_STRING(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, String::class.java),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setString"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putString(java.lang.String,java.lang.String)"
        )
    ),
    COMPOUND_SET_INT(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Int::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setInt"),
        Since(MinecraftVersion.MC1_18_R1, "putInt(java.lang.String,int)")
    ),
    COMPOUND_SET_BYTEARRAY(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, ByteArray::class.java),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setByteArray"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putByteArray(java.lang.String,byte[])"
        )
    ),
    COMPOUND_SET_INTARRAY(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, IntArray::class.java),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setIntArray"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putIntArray(java.lang.String,int[])"
        )
    ),
    COMPOUND_SET_LONGARRAY(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java, LongArray::class.java),
        MinecraftVersion.MC1_16_R1, Since(MinecraftVersion.MC1_16_R1, "a"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putLongArray(java.lang.String,long[])"
        )
    ),
    COMPOUND_SET_LONG(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Long::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setLong"),
        Since(MinecraftVersion.MC1_18_R1, "putLong(java.lang.String,long)")
    ),
    COMPOUND_SET_SHORT(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Short::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setShort"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putShort(java.lang.String,short)"
        )
    ),
    COMPOUND_SET_BYTE(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Byte::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setByte"),
        Since(MinecraftVersion.MC1_18_R1, "putByte(java.lang.String,byte)")
    ),
    COMPOUND_SET_DOUBLE(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Double::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setDouble"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putDouble(java.lang.String,double)"
        )
    ),
    COMPOUND_SET_BOOLEAN(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Boolean::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "setBoolean"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putBoolean(java.lang.String,boolean)"
        )
    ),
    COMPOUND_SET_UUID(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, UUID::class.java),
        MinecraftVersion.MC1_16_R1,
        MinecraftVersion.MC1_21_R3,
        Since(MinecraftVersion.MC1_16_R1, "a"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "putUUID(java.lang.String,java.util.UUID)"
        )
    ),
    COMPOUND_MERGE(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_8_R3, Since(MinecraftVersion.MC1_8_R3, "a"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "merge(net.minecraft.nbt.CompoundTag)"
        )
    ),
    COMPOUND_SET(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java, ClassWrapper.NMS_NBTBASE.getClazz()),
        MinecraftVersion.MC1_7_R4, Since(MinecraftVersion.MC1_7_R4, "set"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "put(java.lang.String,net.minecraft.nbt.Tag)"
        )
    ),
    COMPOUND_GET(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "get"),
        Since(MinecraftVersion.MC1_18_R1, "get(java.lang.String)")
    ),
    COMPOUND_GET_LIST_LEGACY(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java, Int::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_21_R3,
        Since(MinecraftVersion.MC1_7_R4, "getList"),
        Since(MinecraftVersion.MC1_18_R1, "getList(java.lang.String,int)")
    ),
    COMPOUND_GET_LIST(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_21_R4,
        Since(MinecraftVersion.MC1_21_R4, "getList(java.lang.String)")
    ),

    // Only needed for 1.7.10 getType
    COMPOUND_OWN_TYPE_LEGACY(
        ClassWrapper.NMS_NBTBASE, arrayOf<Class<*>?>(), MinecraftVersion.MC1_7_R4, MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getTypeId")
    ),
    TAGTYPE_OWN_TYPE(
        ClassWrapper.NMS_NBTBASE, arrayOf<Class<*>?>(), MinecraftVersion.MC1_21_R4,
        Since(MinecraftVersion.MC1_21_R4, "getType()")
    ),
    TAGTYPE_GET_NAME(
        ClassWrapper.NMS_TAGTYPE, arrayOf<Class<*>?>(), MinecraftVersion.MC1_21_R4,
        Since(MinecraftVersion.MC1_21_R4, "getName()")
    ),

    COMPOUND_GET_FLOAT(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getFloat"),
        Since(MinecraftVersion.MC1_18_R1, "getFloat(java.lang.String)")
    ),
    COMPOUND_GET_STRING(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getString"),
        Since(MinecraftVersion.MC1_18_R1, "getString(java.lang.String)")
    ),
    COMPOUND_GET_INT(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getInt"),
        Since(MinecraftVersion.MC1_18_R1, "getInt(java.lang.String)")
    ),
    COMPOUND_GET_BYTEARRAY(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getByteArray"),
        Since(MinecraftVersion.MC1_18_R1, "getByteArray(java.lang.String)")
    ),
    COMPOUND_GET_INTARRAY(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getIntArray"),
        Since(MinecraftVersion.MC1_18_R1, "getIntArray(java.lang.String)")
    ),
    COMPOUND_GET_LONGARRAY(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_16_R1,
        Since(MinecraftVersion.MC1_16_R1, "getLongArray"),
        Since(MinecraftVersion.MC1_18_R1, "getLongArray(java.lang.String)")
    ),
    COMPOUND_GET_LONG(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getLong"),
        Since(MinecraftVersion.MC1_18_R1, "getLong(java.lang.String)")
    ),
    COMPOUND_GET_SHORT(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getShort"),
        Since(MinecraftVersion.MC1_18_R1, "getShort(java.lang.String)")
    ),
    COMPOUND_GET_BYTE(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getByte"),
        Since(MinecraftVersion.MC1_18_R1, "getByte(java.lang.String)")
    ),
    COMPOUND_GET_DOUBLE(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getDouble"),
        Since(MinecraftVersion.MC1_18_R1, "getDouble(java.lang.String)")
    ),
    COMPOUND_GET_BOOLEAN(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getBoolean"),
        Since(MinecraftVersion.MC1_18_R1, "getBoolean(java.lang.String)")
    ),
    COMPOUND_GET_UUID(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java),
        MinecraftVersion.MC1_16_R1,
        MinecraftVersion.MC1_21_R3,
        Since(MinecraftVersion.MC1_16_R1, "a"),
        Since(MinecraftVersion.MC1_18_R1, "getUUID(java.lang.String)")
    ),
    COMPOUND_GET_COMPOUND(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getCompound"),
        Since(MinecraftVersion.MC1_18_R1, "getCompound(java.lang.String)")
    ),

    NMSITEM_GETTAG(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_20_R3,
        Since(MinecraftVersion.MC1_7_R4, "getTag"),
        Since(MinecraftVersion.MC1_18_R1, "getTag()")
    ),
    NMSITEM_SAVE(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_20_R3,
        Since(MinecraftVersion.MC1_7_R4, "save"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "save(net.minecraft.nbt.CompoundTag)"
        )
    ),
    NMSITEM_CREATESTACK(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_10_R1,
        Since(MinecraftVersion.MC1_7_R4, "createStack")
    ),

    COMPOUND_REMOVE_KEY(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "remove"),
        Since(MinecraftVersion.MC1_18_R1, "remove(java.lang.String)")
    ),
    COMPOUND_HAS_KEY(
        ClassWrapper.NMS_NBTTAGCOMPOUND, arrayOf<Class<*>?>(String::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "hasKey"),
        Since(MinecraftVersion.MC1_18_R1, "contains(java.lang.String)")
    ),
    COMPOUND_GET_TYPE(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(String::class.java),
        MinecraftVersion.MC1_8_R3,
        MinecraftVersion.MC1_21_R4,
        Since(MinecraftVersion.MC1_8_R3, "b"),
        Since(MinecraftVersion.MC1_9_R1, "d"),
        Since(MinecraftVersion.MC1_15_R1, "e"),
        Since(MinecraftVersion.MC1_16_R1, "d"),
        Since(MinecraftVersion.MC1_18_R1, "getTagType(java.lang.String)")
    ),
    COMPOUND_GET_KEYS(
        ClassWrapper.NMS_NBTTAGCOMPOUND,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "c"),
        Since(MinecraftVersion.MC1_13_R1, "getKeys"),
        Since(MinecraftVersion.MC1_18_R1, "getAllKeys()"),
        Since(MinecraftVersion.MC1_21_R5, "keySet()")
    ),

    // FIXME ?!?
    //    LISTCOMPOUND_GET_KEYS(ClassWrapper.NMS_NBTTAGCOMPOUND, new Class[] {}, MinecraftVersion.MC1_7_R4,
    //            new Since(MinecraftVersion.MC1_7_R4, "c"), new Since(MinecraftVersion.MC1_13_R1, "getKeys"),
    //            new Since(MinecraftVersion.MC1_18_R1, "getAllKeys()")),
    LIST_REMOVE_KEY(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(Int::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_8_R3,
        Since(MinecraftVersion.MC1_8_R3, "a"),
        Since(MinecraftVersion.MC1_9_R1, "remove"),
        Since(MinecraftVersion.MC1_18_R1, "remove(int)")
    ),
    LIST_SIZE(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "size"),
        Since(MinecraftVersion.MC1_18_R1, "size()")
    ),
    LIST_SET(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(Int::class.javaPrimitiveType!!, ClassWrapper.NMS_NBTBASE.getClazz()),
        MinecraftVersion.MC1_8_R3,
        Since(MinecraftVersion.MC1_8_R3, "a"),
        Since(MinecraftVersion.MC1_13_R1, "set"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "setTag(int,net.minecraft.nbt.Tag)"
        )
    ),
    LEGACY_LIST_ADD(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTBASE.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_13_R2,
        Since(MinecraftVersion.MC1_7_R4, "add")
    ),
    LIST_ADD(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(Int::class.javaPrimitiveType!!, ClassWrapper.NMS_NBTBASE.getClazz()),
        MinecraftVersion.MC1_14_R1,
        Since(MinecraftVersion.MC1_14_R1, "add"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "addTag(int,net.minecraft.nbt.Tag)"
        )
    ),
    LIST_GET_STRING(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(Int::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getString"),
        Since(MinecraftVersion.MC1_18_R1, "getString(int)")
    ),
    LIST_GET_COMPOUND(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(Int::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "get"),
        Since(MinecraftVersion.MC1_18_R1, "getCompound(int)")
    ),
    LIST_GET(
        ClassWrapper.NMS_NBTTAGLIST,
        arrayOf<Class<*>?>(Int::class.javaPrimitiveType!!),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "get"),
        Since(MinecraftVersion.MC1_8_R3, "g"),
        Since(MinecraftVersion.MC1_9_R1, "h"),
        Since(MinecraftVersion.MC1_12_R1, "i"),
        Since(MinecraftVersion.MC1_13_R1, "get"),
        Since(MinecraftVersion.MC1_18_R1, "get(int)")
    ),

    ITEMSTACK_SET_TAG(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_20_R3,
        Since(MinecraftVersion.MC1_7_R4, "setTag"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "setTag(net.minecraft.nbt.CompoundTag)"
        )
    ),
    ITEMSTACK_NMSCOPY(
        ClassWrapper.CRAFT_ITEMSTACK, arrayOf<Class<*>?>(ItemStack::class.java), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "asNMSCopy")
    ),
    ITEMSTACK_BUKKITMIRROR(
        ClassWrapper.CRAFT_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_ITEMSTACK.getClazz()),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "asCraftMirror")
    ),

    CRAFT_WORLD_GET_HANDLE(
        ClassWrapper.CRAFT_WORLD, arrayOf<Class<*>?>(), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getHandle")
    ),
    NMS_WORLD_GET_TILEENTITY(
        ClassWrapper.NMS_WORLDSERVER,
        arrayOf<Class<*>?>(ClassWrapper.NMS_BLOCKPOSITION.getClazz()),
        MinecraftVersion.MC1_8_R3,
        Since(MinecraftVersion.MC1_8_R3, "getTileEntity"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "getBlockEntity(net.minecraft.core.BlockPos)"
        )
    ),
    NMS_WORLD_REMOVE_TILEENTITY(
        ClassWrapper.NMS_WORLDSERVER,
        arrayOf<Class<*>?>(ClassWrapper.NMS_BLOCKPOSITION.getClazz()),
        MinecraftVersion.MC1_8_R3,
        MinecraftVersion.MC1_17_R1,
        Since(MinecraftVersion.MC1_8_R3, "t"),
        Since(MinecraftVersion.MC1_9_R1, "s"),
        Since(MinecraftVersion.MC1_13_R1, "n"),
        Since(MinecraftVersion.MC1_14_R1, "removeTileEntity")
    ),

    NMS_WORLD_GET_TILEENTITY_1_7_10(
        ClassWrapper.NMS_WORLDSERVER,
        arrayOf<Class<*>?>(
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!
        ),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getTileEntity")
    ),
    TILEENTITY_LOAD_LEGACY191(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_MINECRAFTSERVER.getClazz(), ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_9_R1,
        MinecraftVersion.MC1_9_R1,
        Since(MinecraftVersion.MC1_9_R1, "a")
    ),
    TILEENTITY_LOAD_LEGACY183(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_8_R3,
        MinecraftVersion.MC1_9_R2,
        Since(MinecraftVersion.MC1_8_R3, "c"),
        Since(MinecraftVersion.MC1_9_R1, "a"),
        Since(MinecraftVersion.MC1_9_R2, "c")
    ),
    TILEENTITY_LOAD_LEGACY1121(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_WORLD.getClazz(), ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_10_R1,
        MinecraftVersion.MC1_12_R1,
        Since(MinecraftVersion.MC1_10_R1, "a"),
        Since(MinecraftVersion.MC1_12_R1, "create")
    ),
    TILEENTITY_LOAD_LEGACY1151(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_13_R1,
        MinecraftVersion.MC1_15_R1,
        Since(MinecraftVersion.MC1_12_R1, "create")
    ),
    TILEENTITY_LOAD(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_IBLOCKDATA.getClazz(), ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_16_R1,
        MinecraftVersion.MC1_16_R3,
        Since(MinecraftVersion.MC1_16_R1, "create")
    ),

    TILEENTITY_GET_NBT(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_17_R1,
        Since(MinecraftVersion.MC1_7_R4, "b"),
        Since(MinecraftVersion.MC1_9_R1, "save")
    ),
    TILEENTITY_GET_NBT_1181(
        ClassWrapper.NMS_TILEENTITY, arrayOf<Class<*>?>(), MinecraftVersion.MC1_18_R1, MinecraftVersion.MC1_20_R3,
        Since(MinecraftVersion.MC1_18_R1, "saveWithId()")
    ),
    TILEENTITY_SET_NBT_LEGACY1151(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()), MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_15_R1, Since(MinecraftVersion.MC1_7_R4, "a"),
        Since(MinecraftVersion.MC1_12_R1, "load")
    ),
    TILEENTITY_SET_NBT_LEGACY1161(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_IBLOCKDATA.getClazz(), ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_16_R1,
        MinecraftVersion.MC1_16_R3,
        Since(MinecraftVersion.MC1_16_R1, "load")
    ),
    TILEENTITY_SET_NBT(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_17_R1,
        MinecraftVersion.MC1_20_R4,
        Since(MinecraftVersion.MC1_16_R1, "load"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "load(net.minecraft.nbt.CompoundTag)"
        )
    ),
    TILEENTITY_GET_BLOCKDATA(
        ClassWrapper.NMS_TILEENTITY, arrayOf<Class<*>?>(), MinecraftVersion.MC1_16_R1,
        Since(MinecraftVersion.MC1_16_R1, "getBlock"),
        Since(MinecraftVersion.MC1_18_R1, "getBlockState()")
    ),

    CRAFT_ENTITY_GET_HANDLE(
        ClassWrapper.CRAFT_ENTITY, arrayOf<Class<*>?>(), MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "getHandle")
    ),
    NMS_ENTITY_SET_NBT(
        ClassWrapper.NMS_ENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_21_R4,
        Since(MinecraftVersion.MC1_7_R4, "f"),
        Since(MinecraftVersion.MC1_16_R1, "load"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "load(net.minecraft.nbt.CompoundTag)"
        )
    ),
    NMS_ENTITY_GET_NBT(
        ClassWrapper.NMS_ENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_21_R4,
        Since(MinecraftVersion.MC1_7_R4, "e"),
        Since(MinecraftVersion.MC1_12_R1, "save"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "saveWithoutId(net.minecraft.nbt.CompoundTag)"
        )
    ),
    NMS_ENTITY_GETSAVEID(
        ClassWrapper.NMS_ENTITY,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_14_R1,
        Since(MinecraftVersion.MC1_14_R1, "getSaveID"),
        Since(MinecraftVersion.MC1_18_R1, "getEncodeId()")
    ),

    NBTFILE_READ(
        ClassWrapper.NMS_NBTCOMPRESSEDSTREAMTOOLS,
        arrayOf<Class<*>?>(InputStream::class.java),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_20_R2,
        Since(MinecraftVersion.MC1_7_R4, "a"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "readCompressed(java.io.InputStream)"
        )
    ),

    NBTFILE_READV2(
        ClassWrapper.NMS_NBTCOMPRESSEDSTREAMTOOLS,
        arrayOf<Class<*>?>(InputStream::class.java, ClassWrapper.NMS_NBTACCOUNTER.getClazz()), MinecraftVersion.MC1_20_R3,
        Since(
            MinecraftVersion.MC1_20_R3,
            "readCompressed(java.io.InputStream,net.minecraft.nbt.NbtAccounter)"
        )
    ),

    NBTACCOUNTER_CREATE_UNLIMITED(
        ClassWrapper.NMS_NBTACCOUNTER,
        arrayOf<Class<*>?>(), MinecraftVersion.MC1_20_R3,
        Since(
            MinecraftVersion.MC1_20_R3,
            "unlimitedHeap()"
        )
    ),

    NBTFILE_WRITE(
        ClassWrapper.NMS_NBTCOMPRESSEDSTREAMTOOLS,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz(), OutputStream::class.java),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "a"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "writeCompressed(net.minecraft.nbt.CompoundTag,java.io.OutputStream)"
        )
    ),

    PARSE_NBT(
        ClassWrapper.NMS_MOJANGSONPARSER,
        arrayOf<Class<*>?>(String::class.java),
        MinecraftVersion.MC1_7_R4,
        Since(MinecraftVersion.MC1_7_R4, "parse"),
        Since(MinecraftVersion.MC1_18_R1, "parseTag(java.lang.String)"),
        Since(
            MinecraftVersion.MC1_21_R5,
            "parseCompoundFully(java.lang.String)"
        )
    ),
    REGISTRY_KEYSET(
        ClassWrapper.NMS_REGISTRYSIMPLE,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_11_R1,
        MinecraftVersion.MC1_13_R1,
        Since(MinecraftVersion.MC1_11_R1, "keySet")
    ),
    REGISTRY_GET(
        ClassWrapper.NMS_REGISTRYSIMPLE, arrayOf<Class<*>?>(Any::class.java), MinecraftVersion.MC1_11_R1,
        MinecraftVersion.MC1_13_R1, Since(MinecraftVersion.MC1_11_R1, "get")
    ),
    REGISTRY_SET(
        ClassWrapper.NMS_REGISTRYSIMPLE,
        arrayOf<Class<*>?>(Any::class.java, Any::class.java),
        MinecraftVersion.MC1_11_R1,
        MinecraftVersion.MC1_13_R1,
        Since(MinecraftVersion.MC1_11_R1, "a")
    ),
    REGISTRY_GET_INVERSE(
        ClassWrapper.NMS_REGISTRYMATERIALS, arrayOf<Class<*>?>(Any::class.java), MinecraftVersion.MC1_11_R1,
        MinecraftVersion.MC1_13_R1, Since(MinecraftVersion.MC1_11_R1, "b")
    ),
    REGISTRYMATERIALS_KEYSET(
        ClassWrapper.NMS_REGISTRYMATERIALS,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_13_R1,
        MinecraftVersion.MC1_17_R1,
        Since(MinecraftVersion.MC1_13_R1, "keySet")
    ),
    REGISTRYMATERIALS_GET(
        ClassWrapper.NMS_REGISTRYMATERIALS,
        arrayOf<Class<*>?>(ClassWrapper.NMS_MINECRAFTKEY.getClazz()),
        MinecraftVersion.MC1_13_R1,
        MinecraftVersion.MC1_17_R1,
        Since(MinecraftVersion.MC1_13_R1, "get")
    ),
    REGISTRYMATERIALS_GETKEY(
        ClassWrapper.NMS_REGISTRYMATERIALS,
        arrayOf<Class<*>?>(Any::class.java),
        MinecraftVersion.MC1_13_R2,
        MinecraftVersion.MC1_17_R1,
        Since(MinecraftVersion.MC1_13_R2, "getKey")
    ),

    GAMEPROFILE_DESERIALIZE(
        ClassWrapper.NMS_GAMEPROFILESERIALIZER,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_7_R4,
        MinecraftVersion.MC1_20_R3,
        Since(MinecraftVersion.MC1_7_R4, "deserialize"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "readGameProfile(net.minecraft.nbt.CompoundTag)"
        )
    ),
    GAMEPROFILE_SERIALIZE(
        ClassWrapper.NMS_GAMEPROFILESERIALIZER,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz(), ClassWrapper.GAMEPROFILE.getClazz()),
        MinecraftVersion.MC1_8_R3,
        MinecraftVersion.MC1_20_R3,
        Since(MinecraftVersion.MC1_8_R3, "serialize"),
        Since(
            MinecraftVersion.MC1_18_R1,
            "writeGameProfile(net.minecraft.nbt.CompoundTag,com.mojang.authlib.GameProfile)"
        )
    ),

    CRAFT_PERSISTENT_DATA_CONTAINER_TO_TAG(
        ClassWrapper.CRAFT_PERSISTENTDATACONTAINER,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_14_R1,
        Since(MinecraftVersion.MC1_14_R1, "toTagCompound")
    ),
    CRAFT_PERSISTENT_DATA_CONTAINER_GET_MAP(
        ClassWrapper.CRAFT_PERSISTENTDATACONTAINER,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_14_R1,
        Since(MinecraftVersion.MC1_14_R1, "getRaw")
    ),
    CRAFT_PERSISTENT_DATA_CONTAINER_PUT_ALL(
        ClassWrapper.CRAFT_PERSISTENTDATACONTAINER,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()), MinecraftVersion.MC1_14_R1,
        Since(MinecraftVersion.MC1_14_R1, "putAll")
    ),

    // 1.20.5+ Stuff
    NMSDATACOMPONENTHOLDER_GET(
        ClassWrapper.NMS_DATACOMPONENTHOLDER,
        arrayOf<Class<*>?>(ClassWrapper.NMS_DATACOMPONENTTYPE.getClazz()),
        MinecraftVersion.MC1_20_R4,
        Since(
            MinecraftVersion.MC1_20_R4,
            "get(net.minecraft.core.component.DataComponentType)"
        )
    ),
    NMSCUSTOMDATA_GETCOPY(
        ClassWrapper.NMS_CUSTOMDATA, arrayOf<Class<*>?>(), MinecraftVersion.MC1_20_R4,
        Since(MinecraftVersion.MC1_20_R4, "copyTag()")
    ),
    NMSITEM_SET(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_DATACOMPONENTTYPE.getClazz(), Any::class.java),
        MinecraftVersion.MC1_20_R4,
        Since(
            MinecraftVersion.MC1_20_R4,
            "set(net.minecraft.core.component.DataComponentType,java.lang.Object)"
        )
    ),
    NMSITEM_SAVE_MODERN(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_PROVIDER.getClazz()),
        MinecraftVersion.MC1_20_R4,
        MinecraftVersion.MC1_21_R4,
        Since(
            MinecraftVersion.MC1_20_R4,
            "save(net.minecraft.core.HolderLookup\$Provider)"
        )
    ),
    NMSITEM_LOAD(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_PROVIDER.getClazz(), ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()),
        MinecraftVersion.MC1_20_R4,
        MinecraftVersion.MC1_21_R3,
        Since(
            MinecraftVersion.MC1_20_R4,
            "parseOptional(net.minecraft.core.HolderLookup\$Provider,net.minecraft.nbt.CompoundTag)"
        )
    ),
    NMSITEM_LOAD_MODERN(
        ClassWrapper.NMS_ITEMSTACK,
        arrayOf<Class<*>?>(ClassWrapper.NMS_PROVIDER.getClazz(), ClassWrapper.NMS_NBTBASE.getClazz()),
        MinecraftVersion.MC1_21_R4,
        MinecraftVersion.MC1_21_R4,
        Since(
            MinecraftVersion.MC1_20_R4,
            "parse(net.minecraft.core.HolderLookup\$Provider,net.minecraft.nbt.Tag)"
        )
    ),
    NMSSERVER_GETREGISTRYACCESS(
        ClassWrapper.NMS_SERVER,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_20_R4,
        Since(MinecraftVersion.MC1_20_R4, "registryAccess()")
    ),
    NMSSERVER_GETSERVER(
        ClassWrapper.CRAFT_SERVER,
        arrayOf<Class<*>?>(),
        MinecraftVersion.MC1_20_R4,
        Since(MinecraftVersion.MC1_20_R4, "getServer()")
    ),
    TILEENTITY_GET_NBT_1205(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_PROVIDER.getClazz()),
        MinecraftVersion.MC1_20_R4,
        MinecraftVersion.MC1_21_R4,
        Since(
            MinecraftVersion.MC1_20_R4,
            "saveWithId(net.minecraft.core.HolderLookup\$Provider)"
        )
    ),
    TILEENTITY_SET_NBT_1205(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz(), ClassWrapper.NMS_PROVIDER.getClazz()),
        MinecraftVersion.MC1_20_R4,
        MinecraftVersion.MC1_21_R4,
        Since(
            MinecraftVersion.MC1_20_R4,
            "loadWithComponents(net.minecraft.nbt.CompoundTag,net.minecraft.core.HolderLookup\$Provider)"
        )
    ),
    GET_DATAFIXER(
        ClassWrapper.NMS_DATAFIXERS, arrayOf<Class<*>?>(), MinecraftVersion.MC1_20_R4,
        Since(MinecraftVersion.MC1_20_R4, "getDataFixer()")
    ),

    // 1.21.6 Stuff
    GET_SERIALIZATION_CONTEXT(
        ClassWrapper.NMS_PROVIDER, arrayOf<Class<*>?>(ClassWrapper.NMS_DYNAMICOPS.getClazz()), MinecraftVersion.MC1_21_R5,
        Since(
            MinecraftVersion.MC1_21_R5,
            "createSerializationContext(com.mojang.serialization.DynamicOps)"
        )
    ),
    NMS_GET_TAG_VALUE_INPUT(
        ClassWrapper.NMS_TAG_VALUE_INPUT,
        arrayOf<Class<*>?>(
            ClassWrapper.NMS_PROBLEM_REPORTER.getClazz(),
            ClassWrapper.NMS_PROVIDER.getClazz(),
            ClassWrapper.NMS_NBTTAGCOMPOUND.getClazz()
        ),
        MinecraftVersion.MC1_21_R5,
        Since(
            MinecraftVersion.MC1_21_R5,
            "create(net.minecraft.util.ProblemReporter,net.minecraft.core.HolderLookup\$Provider,net.minecraft.nbt.CompoundTag)"
        )
    ),
    NMS_GET_TAG_VALUE_OUTPUT(
        ClassWrapper.NMS_TAG_VALUE_OUTPUT,
        arrayOf<Class<*>?>(ClassWrapper.NMS_PROBLEM_REPORTER.getClazz(), ClassWrapper.NMS_PROVIDER.getClazz()),
        MinecraftVersion.MC1_21_R5,
        Since(
            MinecraftVersion.MC1_21_R5,
            "createWithContext(net.minecraft.util.ProblemReporter,net.minecraft.core.HolderLookup\$Provider)"
        )
    ),
    NMS_TAG_VALUE_OUTPUT_TO_TAG_COMPOUND(
        ClassWrapper.NMS_TAG_VALUE_OUTPUT, arrayOf<Class<*>?>(), MinecraftVersion.MC1_21_R5,
        Since(MinecraftVersion.MC1_21_R5, "buildResult()")
    ),
    NMS_ENTITY_SET_NBT_1216(
        ClassWrapper.NMS_ENTITY, arrayOf<Class<*>?>(ClassWrapper.NMS_VALUE_INPUT.getClazz()), MinecraftVersion.MC1_21_R5,
        Since(
            MinecraftVersion.MC1_21_R5,
            "load(net.minecraft.world.level.storage.ValueInput)"
        )
    ),
    NMS_ENTITY_GET_NBT_1216(
        ClassWrapper.NMS_ENTITY, arrayOf<Class<*>?>(ClassWrapper.NMS_VALUE_OUTPUT.getClazz()), MinecraftVersion.MC1_21_R5,
        Since(
            MinecraftVersion.MC1_21_R5,
            "saveWithoutId(net.minecraft.world.level.storage.ValueOutput)"
        )
    ),

    TILEENTITY_GET_NBT_1216(
        ClassWrapper.NMS_TILEENTITY,
        arrayOf<Class<*>?>(ClassWrapper.NMS_VALUE_OUTPUT.getClazz()),
        MinecraftVersion.MC1_21_R5,
        Since(
            MinecraftVersion.MC1_21_R5,
            "saveWithId(net.minecraft.world.level.storage.ValueOutput)"
        )
    ),
    TILEENTITY_SET_NBT_1216(
        ClassWrapper.NMS_TILEENTITY, arrayOf<Class<*>?>(ClassWrapper.NMS_VALUE_INPUT.getClazz()),
        MinecraftVersion.MC1_21_R5,
        Since(
            MinecraftVersion.MC1_21_R5,
            "loadWithComponents(net.minecraft.world.level.storage.ValueInput)"
        )
    ),
    ;

    private var removedAfter: MinecraftVersion?
    private var targetVersion: Since? = null
    private var method: Method? = null
    private var loaded: Boolean = false
    private var compatible: Boolean = false
    private var methodName: String? = null
    private val parentClassWrapper: ClassWrapper

    init {
        this.removedAfter = removedAfter
        this.parentClassWrapper = targetClass
        run {
        // Special Case for Modded 1.7.10
        val specialCase: Boolean = MinecraftVersion.isForgePresent() && this.name.equals("COMPOUND_MERGE")
                && MinecraftVersion.getVersion() === MinecraftVersion.MC1_7_R4 // COMPOUND_MERGE is only present on
        // Crucible, not on vanilla 1.7.10
        if (!specialCase && (!MinecraftVersion.isAtLeastVersion(addedSince)
                    || this.removedAfter != null && MinecraftVersion.isNewerThan(this.removedAfter!!))
        ) return@run
        this.compatible = true
        val server: MinecraftVersion = MinecraftVersion.getVersion()
        var target: Since = methodnames[0]
        for (s in methodnames) if (s.version.getVersionId() <= server.getVersionId()
            && target.version.getVersionId() < s.version.getVersionId()
        ) target = s
        this.targetVersion = target
        var targetMethodName: String = this.targetVersion!!.name
        try {
            if (MinecraftVersion.isForgePresent() && MinecraftVersion.getVersion() === MinecraftVersion.MC1_7_R4) targetMethodName =
                Forge1710Mappings.getMethodMapping().getOrDefault(this.name, targetMethodName)
            else if (this.targetVersion!!.version.isMojangMapping()) {
                try {
                    // check for mojang mapped method
                    val name: String = this.targetVersion!!.name.split("\\(")[0]
                    val m = targetClass.getClazz()!!.getMethod(name, *args)
                    m.setAccessible(true)
                    this.method = m
                    this.loaded = true
                    this.methodName = name
                    return@run
                } catch (ignore: NoSuchMethodException) {
                    // not mojang mapped
                }
                targetMethodName = MojangToMapping.getMapping().getOrDefault(
                    targetClass.getMojangName() + "#" + this.targetVersion!!.name, "Unmapped" + this.targetVersion!!.name
                )
            }
            val m = targetClass.getClazz()!!.getDeclaredMethod(targetMethodName, *args)
            m.setAccessible(true)
            this.method = m
            this.loaded = true
            this.methodName = this.targetVersion!!.name
        } catch (ex: NullPointerException) {
            try {
                if (this.targetVersion!!.version.isMojangMapping()) targetMethodName =
                    MojangToMapping.getMapping().getOrDefault(
                        targetClass.getMojangName() + "#" + this.targetVersion!!.name,
                        "Unmapped" + this.targetVersion!!.name
                    )
                val m = targetClass.getClazz()!!.getMethod(targetMethodName, *args)
                m.setAccessible(true)
                this.method = m
                this.loaded = true
                this.methodName = this.targetVersion!!.name
            } catch (ex2: NullPointerException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                ) // NOSONAR This gets loaded before the logger is loaded
            } catch (ex2: NoSuchMethodException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            } catch (ex2: SecurityException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            }
        } catch (ex: NoSuchMethodException) {
            try {
                if (this.targetVersion!!.version.isMojangMapping()) targetMethodName =
                    MojangToMapping.getMapping().getOrDefault(
                        targetClass.getMojangName() + "#" + this.targetVersion!!.name,
                        "Unmapped" + this.targetVersion!!.name
                    )
                val m = targetClass.getClazz()!!.getMethod(targetMethodName, *args)
                m.setAccessible(true)
                this.method = m
                this.loaded = true
                this.methodName = this.targetVersion!!.name
            } catch (ex2: NullPointerException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            } catch (ex2: NoSuchMethodException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            } catch (ex2: SecurityException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            }
        } catch (ex: SecurityException) {
            try {
                if (this.targetVersion!!.version.isMojangMapping()) targetMethodName =
                    MojangToMapping.getMapping().getOrDefault(
                        targetClass.getMojangName() + "#" + this.targetVersion!!.name,
                        "Unmapped" + this.targetVersion!!.name
                    )
                val m = targetClass.getClazz()!!.getMethod(targetMethodName, *args)
                m.setAccessible(true)
                this.method = m
                this.loaded = true
                this.methodName = this.targetVersion!!.name
            } catch (ex2: NullPointerException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            } catch (ex2: NoSuchMethodException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            } catch (ex2: SecurityException) {
                Common.error(
                    ex2,
                    "[NBTAPI] Unable to find the method '" + targetMethodName + "' in '" + (if (targetClass.getClazz() == null) targetClass.getMojangName() else targetClass.getClazz()!!.getSimpleName()) + "' Args: " + Arrays.toString(args) + " Enum: " + this
                )
            }
        }
        }
    }

    constructor(
        targetClass: ClassWrapper,
        args: Array<Class<*>?>,
        addedSince: MinecraftVersion,
        vararg methodnames: Since
    ) : this(targetClass, args, addedSince, null, *methodnames)

    /**
     * 使用给定参数在给定目标对象上运行该方法。
     *
     * @param target
     * @param args
     * @return 方法返回的值
     */
    fun run(target: Any?, vararg args: Any?): Any {
        val m = this.method ?: throw NbtApiException("Method not loaded! '" + this + "'")
        try {
            return m.invoke(target, args)
        } catch (ex: Exception) {
            throw NbtApiException(
                ("Error while calling the method '" + this.methodName + "', loaded: " + this.loaded
                        + ", Enum: " + this + ", Passed Class: " + (if (target == null) "null" else target.javaClass) + " Args: " + (if (args == null) "null" else Arrays.toString(
                    args
                )) +
                        " Classes: " + (if (args == null) "null" else Arrays.asList(args).stream()
                    .map({ a -> if (a == null) "NULL" else a.javaClass.getName() }).collect(Collectors.toList()))), ex
            )
        }
    }

    /**
     * @return 当前 Minecraft 版本中使用的方法名
     */
    fun getMethodName(): String? {
        return this.methodName
    }

    /**
     * @return 此方法是否已链接
     */
    fun isLoaded(): Boolean {
        return this.loaded
    }

    /**
     * @return 此方法在当前 Minecraft 版本中是否可用
     */
    fun isCompatible(): Boolean {
        return this.compatible
    }

    fun getSelectedVersionInfo(): Since? {
        return this.targetVersion
    }

    /**
     * @return 获取父类的包装器
     */
    fun getParentClassWrapper(): ClassWrapper {
        return this.parentClassWrapper
    }

    class Since(version: MinecraftVersion, name: String) {
        val version: MinecraftVersion
        val name: String

        init {
            this.version = version
            this.name = name
        }
    }
}
