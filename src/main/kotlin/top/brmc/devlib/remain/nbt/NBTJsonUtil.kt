package top.brmc.devlib.remain.nbt

import java.util.Optional
import org.bukkit.inventory.ItemStack
import com.google.gson.JsonElement
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.JsonOps

object NBTJsonUtil {
    /**
     * 仅适用于 1.20.3-1.21.4。用于将物品转换为 Json，供聊天悬停组件使用。
     *
     * @param itemStack
     * @return
     * @throws NbtApiException
     */
    @JvmStatic
    fun itemStackToJson(itemStack: ItemStack?): JsonElement {
        try {
            val itemStackCodec: Codec<Any> = ClassWrapper.NMS_ITEMSTACK.getClazz()!!
                .getField(MojangToMapping.getMapping().get("net.minecraft.world.item.ItemStack#CODEC"))
                .get(null) as Codec<Any>
            val stack: Any? = ReflectionMethod.ITEMSTACK_NMSCOPY.run(null, itemStack)
            val result: DataResult<JsonElement> = itemStackCodec.encode(
                stack, JsonOps.INSTANCE,
                JsonOps.INSTANCE.emptyMap()
            )
            val opt: Optional<JsonElement> =
                result.javaClass.getMethod("result").invoke(result) as Optional<JsonElement>
            return opt.orElse(null)
        } catch (ex: Exception) {
            throw NbtApiException("Error trying to get Json of an ItemStack.", ex)
        }
    }
}
