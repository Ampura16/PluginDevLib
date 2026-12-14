package top.brmc.devlib.plugin

import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.block.BlockState
import org.bukkit.block.Sign
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.MerchantRecipe
import org.bukkit.metadata.MetadataValue
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.MinecraftVersion.V
import top.brmc.devlib.constants.FoConstants
import top.brmc.devlib.enchant.SimpleEnchantment
import top.brmc.devlib.model.PacketListener
import top.brmc.devlib.remain.CompItemFlag
import top.brmc.devlib.remain.CompMaterial
import top.brmc.devlib.remain.CompMetadata
import top.brmc.devlib.remain.Remain
import com.comphenix.protocol.PacketType
import com.comphenix.protocol.events.PacketContainer
import com.comphenix.protocol.reflect.StructureModifier
import com.comphenix.protocol.wrappers.BlockPosition
import com.comphenix.protocol.wrappers.WrappedChatComponent

/**
 * 使用 PluginDevLib 内置功能监听并拦截数据包
 */
internal class PluginDevLibPacketListener private constructor() : PacketListener() {
    /**
     * 为 PluginDevLib 的一些更高级功能注册数据包监听器
     */
    override fun onRegister() {
        // To ensure, the client isn't trying to create an item with our fake enchantment lore
        // Because that would cause duplicate entries if the enchantment is upgraded/remove
        // Ex:
        //   BlackNova II (fake lore)
        //   BlackNova I  (actual lore of the item)
        this.addReceivingListener(PacketType.Play.Client.SET_CREATIVE_SLOT, { event ->
            val packet: PacketContainer = event.getPacket()
            val item: ItemStack? = packet.getItemModifier().readSafely(0)
            if (item != null && !CompMaterial.isAir(item.getType()) && !CompItemFlag.HIDE_ENCHANTS.has(item)) {
                val newItem: ItemStack? = SimpleEnchantment.removeEnchantmentLores(item)
                if (newItem != null) packet.getItemModifier().write(0, newItem)
            }
        })
        // Auto placement of our lore when items are custom enchanted
        this.addSendingListener(PacketType.Play.Server.SET_SLOT, { event ->
            val itemModifier: StructureModifier<ItemStack> = event.getPacket().getItemModifier()
            var item: ItemStack? = itemModifier.read(0)
            if (item != null && !CompMaterial.isAir(item.getType()) && !CompItemFlag.HIDE_ENCHANTS.has(item)) {
                item = SimpleEnchantment.addEnchantmentLores(item)
                // Write the item
                if (item != null) itemModifier.write(0, item)
            }
        })
        this.addSendingListener(PacketType.Play.Server.WINDOW_ITEMS, { event ->
            val packet: PacketContainer = event.getPacket()
            // for older versions, this is not needed because they use an array
            val itemListModifier: StructureModifier<MutableList<ItemStack>> = packet.getItemListModifier()
            for (i in 0..<itemListModifier.size()) {
                val itemStacks: MutableList<ItemStack> = itemListModifier.read(i)
                if (itemStacks != null) {
                    var changed: Boolean = false
                    val size: Int = itemStacks.size
                    for (j in 0..<size) {
                        var item: ItemStack? = itemStacks.get(j)
                        if (item != null && !CompMaterial.isAir(item) && !CompItemFlag.HIDE_ENCHANTS.has(item)) {
                            item = SimpleEnchantment.addEnchantmentLores(item)
                            if (item == null) continue
                            itemStacks.set(j, item)
                            changed = true
                        }
                    }
                    if (changed) itemListModifier.write(i, itemStacks)
                }
            }
            // Not needed for 1.13+ since they changed it to a list
            val itemArrayModifier: StructureModifier<Array<ItemStack>> = packet.getItemArrayModifier()
            for (i in 0..<itemArrayModifier.size()) {
                val itemStacks: Array<ItemStack> = itemArrayModifier.read(i)
                if (itemStacks != null) {
                    var changed: Boolean = false
                    for (j in itemStacks.indices) {
                        var item: ItemStack? = itemStacks[j]
                        if (item != null && !CompMaterial.isAir(item.getType()) && !CompItemFlag.HIDE_ENCHANTS.has(item)) {
                            item = SimpleEnchantment.addEnchantmentLores(item)
                            if (item == null) continue
                            itemStacks[j] = item
                            changed = true
                        }
                    }
                    if (changed) itemArrayModifier.write(i, itemStacks)
                }
            }
        })
        if (MinecraftVersion.newerThan(V.v1_8)) this.addSendingListener(
            PacketType.Play.Server.OPEN_WINDOW_MERCHANT,
            { event ->
                val packet: PacketContainer = event.getPacket()
                val merchantRecipes: MutableList<MerchantRecipe> = packet.getMerchantRecipeLists().read(0)
                var foEnchanted: Boolean = false
                for (recipeIndex in 0..<merchantRecipes.size) {
                    val recipe: MerchantRecipe = merchantRecipes.get(recipeIndex)
                    var item: ItemStack? = recipe.getResult()
                    if (item != null && !CompMaterial.isAir(item.getType()) && !CompItemFlag.HIDE_ENCHANTS.has(item)) {
                        item = SimpleEnchantment.addEnchantmentLores(item)
                        if (item == null) {
                            continue
                        }
                        val newRecipe: MerchantRecipe = MerchantRecipe(
                            item,
                            recipe.getUses(),
                            recipe.getMaxUses(),
                            recipe.hasExperienceReward(),
                            recipe.getVillagerExperience(),
                            recipe.getPriceMultiplier()
                        )
                        newRecipe.setIngredients(recipe.getIngredients())
                        merchantRecipes.set(recipeIndex, newRecipe)
                        foEnchanted = true
                    }
                }
                if (foEnchanted) packet.getMerchantRecipeLists().write(0, merchantRecipes)
            })
        // "Fix" a Folia bug preventing Conversation API from working properly
        if (Remain.isFolia()) this.addReceivingListener(PacketType.Play.Client.CHAT, { event ->
            val message: String = event.getPacket().getStrings().read(0)
            val player: Player = event.getPlayer()
            if (player.isConversing()) {
                player.acceptConversationInput(message)
                event.setCancelled(true)
            }
        })
        // Support editing signs on legacy Minecraft versions
        if (!Remain.hasPlayerOpenSignMethod()) this.addReceivingListener(PacketType.Play.Client.UPDATE_SIGN, { event ->
            val player: Player = event.getPlayer()
            val rawMetadata: MetadataValue? = CompMetadata.getTempMetadata(player, FoConstants.NBT.METADATA_OPENED_SIGN)
            if (rawMetadata == null) return@addReceivingListener
            val metadataLocation: Location = rawMetadata.value() as Location
            val position: BlockPosition = event.getPacket().getBlockPositionModifier().read(0)
            val lines: Array<WrappedChatComponent> = event.getPacket().getChatComponentArrays().read(0)
            val location: Location = position.toLocation(player.getWorld())
            if (location.equals(metadataLocation)) {
                CompMetadata.removeTempMetadata(player, FoConstants.NBT.METADATA_OPENED_SIGN)
                val block: Block = player.getWorld().getBlockAt(location)
                val state: BlockState = block.getState()
                if (state is Sign) {
                    val sign: Sign = state as Sign
                    for (line in lines.indices) {
                        val component: WrappedChatComponent = lines[line]
                        val signText: String = Remain.toLegacyText(component.getJson()).replace("§f", "")
                        sign.setLine(line, signText)
                    }
                    sign.update(true)
                }
            }
        })
    }

    companion object {
        /**
         * 此类的单例，用于自动注册。
         */
        private val instance: PacketListener = PluginDevLibPacketListener()

        /**
         * 此类的单例，用于自动注册。
         */
        @JvmStatic
        fun getInstance(): PacketListener {
            return instance
        }
    }
}
