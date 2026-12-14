package top.brmc.devlib.remain

import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.util.ArrayList
import java.util.Arrays
import java.util.Optional
import org.bukkit.Bukkit
import org.bukkit.Color
import org.bukkit.DyeColor
import org.bukkit.FireworkEffect
import org.bukkit.block.banner.Pattern
import org.bukkit.block.banner.PatternType
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.BannerMeta
import org.bukkit.inventory.meta.BookMeta
import org.bukkit.inventory.meta.EnchantmentStorageMeta
import org.bukkit.inventory.meta.FireworkEffectMeta
import org.bukkit.inventory.meta.FireworkMeta
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.inventory.meta.LeatherArmorMeta
import org.bukkit.inventory.meta.MapMeta
import org.bukkit.inventory.meta.PotionMeta
import org.bukkit.inventory.meta.SkullMeta
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import org.bukkit.potion.PotionType
import top.brmc.devlib.Common
import top.brmc.devlib.ReflectionUtil
import top.brmc.devlib.Valid
import top.brmc.devlib.exception.FoException
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive

/**
 * 将 [ItemStack] 解析为 JSON
 *
 * @author DevSrSouza (https://github.com/DevSrSouza)
 */
object JsonItemStack {
    private val BYPASS_CLASS: Array<String> = arrayOf<String>(
        "CraftMetaBlockState",  //"CraftMetaItem",
        "GlowMetaItem" // Glowstone Support
    )

    /**
     * 将 [ItemStack] 解析为 JSON
     *
     * @param itemStack [ItemStack] 实例
     *
     * @return JSON 字符串
     */
    @JvmStatic
    fun toJson(itemStack: ItemStack): String {
        return Common.GSON.toJson(toJsonObject(itemStack))
    }

    /**
     * 将 [ItemStack] 解析为 JSON。
     *
     * @param item
     * @return
     */
    @JvmStatic
    fun toJsonObject(item: ItemStack): JsonObject? {
        if (item == null || CompMaterial.isAir(item)) return null

        // First, try native Paper approach = supports custom components
        try {
            return Bukkit.getUnsafe().serializeItemAsJson(item)
        } catch (err: NoSuchMethodError) {
            // Unsupported, use our own method
        } catch (err: IllegalStateException) {
        }

        val json: JsonObject = JsonObject()

        json.addProperty("type", ReflectionUtil.getEnumName(item.getType()))

        if (item.getDurability() > 0) json.addProperty("durability", item.getDurability())

        if (item.getAmount() !== 1) json.addProperty("amount", item.getAmount())

        if (item.hasItemMeta()) {
            val metaJson: JsonObject = JsonObject()
            val meta: ItemMeta = item.getItemMeta()

            if (meta.hasDisplayName()) metaJson.addProperty("displayname", meta.getDisplayName())

            if (meta.hasLore()) {
                val lore: JsonArray = JsonArray()

                meta.getLore()?.forEach({ line -> lore.add(JsonPrimitive(line)) })
                metaJson.add("lore", lore)
            }

            if (meta.hasEnchants()) {
                val enchants: JsonArray = JsonArray()

                meta.getEnchants().forEach({ enchantment, integer ->
                    enchants.add(JsonPrimitive(enchantment.getName() + ":" + integer))
                })

                metaJson.add("enchants", enchants)
            }

            try {
                if (!meta.getItemFlags().isEmpty()) {
                    val flags: JsonArray = JsonArray()

                    meta.getItemFlags().stream().map(ItemFlag::name).forEach({ flag -> flags.add(JsonPrimitive(flag)) })
                    metaJson.add("flags", flags)
                }
            } catch (err: NoSuchMethodError) {
                // MC incompatible
            }

            for (clazz in BYPASS_CLASS) if (meta.javaClass.getSimpleName()
                    .equals(clazz)
            ) {
                json.add("item-meta", metaJson)

                return json
            }

            if (meta is SkullMeta) {
                val skullMeta: SkullMeta = meta as SkullMeta

                if (skullMeta.hasOwner()) {
                    val extraMeta: JsonObject = JsonObject()

                    extraMeta.addProperty("owner", skullMeta.getOwner())
                    metaJson.add("extra-meta", extraMeta)
                }
            } else if (meta is EnchantmentStorageMeta) {
                val esmeta: EnchantmentStorageMeta = meta as EnchantmentStorageMeta

                if (esmeta.hasStoredEnchants()) {
                    val extraMeta: JsonObject = JsonObject()
                    val storedEnchants: JsonArray = JsonArray()

                    esmeta.getStoredEnchants().forEach({ enchantment, integer ->
                        storedEnchants.add(JsonPrimitive(enchantment.getName() + ":" + integer))
                    })

                    extraMeta.add("stored-enchants", storedEnchants)
                    metaJson.add("extra-meta", extraMeta)
                }
            } else if (meta is LeatherArmorMeta) {
                val lameta: LeatherArmorMeta = meta as LeatherArmorMeta
                val extraMeta: JsonObject = JsonObject()

                extraMeta.addProperty("color", Integer.toHexString(lameta.getColor().asRGB()))
                metaJson.add("extra-meta", extraMeta)
            } else if (meta is BookMeta) {
                val bmeta: BookMeta = meta as BookMeta

                if (bmeta.hasAuthor() || bmeta.hasPages() || bmeta.hasTitle()) {
                    val extraMeta: JsonObject = JsonObject()

                    if (bmeta.hasTitle()) extraMeta.addProperty("title", bmeta.getTitle())

                    if (bmeta.hasAuthor()) extraMeta.addProperty("author", bmeta.getAuthor())

                    if (bmeta.hasPages()) {
                        val pages: JsonArray = JsonArray()

                        bmeta.getPages().forEach({ str -> pages.add(JsonPrimitive(str)) })
                        extraMeta.add("pages", pages)
                    }

                    metaJson.add("extra-meta", extraMeta)
                }
            } else if (meta is PotionMeta) {
                val pmeta: PotionMeta = meta as PotionMeta

                val extraMeta: JsonObject = JsonObject()

                if (pmeta.hasCustomEffects()) {
                    val customEffects: JsonArray = JsonArray()

                    pmeta.getCustomEffects().forEach({ potionEffect ->
                        customEffects.add(
                            JsonPrimitive(
                                (potionEffect.getType().getName()
                                        + ":" + potionEffect.getAmplifier()
                                        + ":" + potionEffect.getDuration() / 20)
                            )
                        )
                    })

                    extraMeta.add("custom-effects", customEffects)
                } else {
                    var potionDataClass: Class<*>? = null

                    try {
                        potionDataClass = ReflectionUtil.lookupClass<Any>("org.bukkit.potion.PotionData")
                    } catch (e: Exception) {
                    }

                    if (potionDataClass != null) {
                        val potionData: Any = ReflectionUtil.invoke("getBasePotionData", pmeta)

                        if (potionData != null) {
                            val type: PotionType = ReflectionUtil.invoke("getType", potionData)
                            val isExtended: Boolean = ReflectionUtil.invoke("isExtended", potionData)
                            val isUpgraded: Boolean = ReflectionUtil.invoke("isUpgraded", potionData)

                            if (type != null) {
                                val baseEffect: JsonObject = JsonObject()

                                baseEffect.addProperty("type", type.name)
                                baseEffect.addProperty("isExtended", isExtended)
                                baseEffect.addProperty("isUpgraded", isUpgraded)
                                extraMeta.add("base-effect", baseEffect)
                            }
                        }
                    }
                }

                metaJson.add("extra-meta", extraMeta)
            } else if (meta is FireworkEffectMeta) {
                val femeta: FireworkEffectMeta = meta as FireworkEffectMeta

                if (femeta.hasEffect()) {
                    val effect: FireworkEffect = femeta.getEffect()!!
                    val extraMeta: JsonObject = JsonObject()

                    extraMeta.addProperty("type", ReflectionUtil.getEnumName(effect.getType()))
                    if (effect.hasFlicker()) extraMeta.addProperty("flicker", true)
                    if (effect.hasTrail()) extraMeta.addProperty("trail", true)

                    if (!effect.getColors().isEmpty()) {
                        val colors: JsonArray = JsonArray()
                        effect.getColors()
                            .forEach({ color -> colors.add(JsonPrimitive(Integer.toHexString(color.asRGB()))) })
                        extraMeta.add("colors", colors)
                    }

                    if (!effect.getFadeColors().isEmpty()) {
                        val fadeColors: JsonArray = JsonArray()

                        effect.getFadeColors()
                            .forEach({ color -> fadeColors.add(JsonPrimitive(Integer.toHexString(color.asRGB()))) })
                        extraMeta.add("fade-colors", fadeColors)
                    }

                    metaJson.add("extra-meta", extraMeta)
                }
            } else if (meta is FireworkMeta) {
                val fmeta: FireworkMeta = meta as FireworkMeta
                val extraMeta: JsonObject = JsonObject()

                extraMeta.addProperty("power", fmeta.getPower())

                if (fmeta.hasEffects()) {
                    val effects: JsonArray = JsonArray()

                    fmeta.getEffects().forEach({ effect ->
                        val jsonObject: JsonObject = JsonObject()
                        jsonObject.addProperty("type", ReflectionUtil.getEnumName(effect.getType()))

                        if (effect.hasFlicker()) jsonObject.addProperty("flicker", true)

                        if (effect.hasTrail()) jsonObject.addProperty("trail", true)

                        if (!effect.getColors().isEmpty()) {
                            val colors: JsonArray = JsonArray()
                            effect.getColors()
                                .forEach({ color -> colors.add(JsonPrimitive(Integer.toHexString(color.asRGB()))) })
                            jsonObject.add("colors", colors)
                        }

                        if (!effect.getFadeColors().isEmpty()) {
                            val fadeColors: JsonArray = JsonArray()

                            effect.getFadeColors()
                                .forEach({ color -> fadeColors.add(JsonPrimitive(Integer.toHexString(color.asRGB()))) })
                            jsonObject.add("fade-colors", fadeColors)
                        }
                        effects.add(jsonObject)
                    })

                    extraMeta.add("effects", effects)
                }
                metaJson.add("extra-meta", extraMeta)
            } else if (meta is MapMeta) {
                val mmeta: MapMeta = meta as MapMeta
                val extraMeta: JsonObject = JsonObject()

                try {
                    if (mmeta.hasLocationName()) extraMeta.addProperty("location-name", mmeta.getLocationName())

                    if (mmeta.hasColor()) extraMeta.addProperty("color", Integer.toHexString(mmeta.getColor()!!.asRGB()))
                } catch (err: NoSuchMethodError) {
                    // Unsupported
                }

                extraMeta.addProperty("scaling", mmeta.isScaling())

                metaJson.add("extra-meta", extraMeta)
            }

            try {
                if (meta.hasCustomModelData()) metaJson.addProperty("custom-model-data", meta.getCustomModelData())
            } catch (t: Throwable) {
                // Bug in API
            }

            try {
                if (meta is BannerMeta) {
                    val bannerMeta: BannerMeta = meta as BannerMeta
                    val extraMeta: JsonObject = JsonObject()

                    val getBaseColor: Method? = ReflectionUtil.getMethod(bannerMeta.javaClass, "getBaseColor")

                    if (getBaseColor != null) {
                        val baseColor: DyeColor? =
                            ReflectionUtil.invoke<Any?>(getBaseColor, bannerMeta) as DyeColor?

                        if (baseColor != null) {
                            val baseColorName: String = ReflectionUtil.getEnumName(baseColor)

                            extraMeta.addProperty("base-color", baseColorName)
                        }
                    }

                    if (bannerMeta.numberOfPatterns() > 0) {
                        val patterns: JsonArray = JsonArray()

                        bannerMeta.getPatterns()
                            .stream()
                            .map({ pattern ->
                                val color: String = ReflectionUtil.getEnumName(pattern.getColor())
                                val identifier: String = ReflectionUtil.invoke("getIdentifier", pattern.getPattern())
                                color.toString() + ":" + identifier
                            })
                            .forEach({ str -> patterns.add(JsonPrimitive(str)) })

                        extraMeta.add("patterns", patterns)
                    }

                    metaJson.add("extra-meta", extraMeta)
                }
            } catch (err: NoClassDefFoundError) {
                // Legacy MC
            }

            json.add("item-meta", metaJson)
        }

        return json
    }

    /**
     * 将 JSON 解析为 [ItemStack]
     *
     * @param string JSON 字符串
     *
     * @return 解析得到的 [ItemStack]，失败时返回 null
     */
    @JvmStatic
    fun fromJson(string: String): ItemStack? {
        if (string == null || string.isEmpty() || "{}".equals(string) || "null".equals(string)) return null

        val itemJson: JsonObject = Common.GSON.fromJson(string, JsonObject::class.java)

        if (itemJson.has("id")) try {
            return Bukkit.getUnsafe().deserializeItemFromJson(itemJson)
        } catch (err: NoSuchMethodError) {
            throw FoException(
                ("Found Paper-serialized item but your server does not support its deserialization back to ItemStack. "
                        + "Items stores as JSON might only be turned into ItemStacks on Paper servers with version equals or greater than the server which serialized it. Got: " + itemJson),
                false
            )
        } catch (ex: IllegalArgumentException) {
            if (ex.message?.contains("Failed to get") == true) Common.warning(
                ("Failed to convert JSON into ItemStack using native method, falling back to legacy. Custom stuff will be removed. "
                        + "This is because the ItemStack is no longer valid (this is NOT issue in our plugin, "
                        + "rather the itemstack contained custom data which got corrupted or you deleted your resourcepack or other plugin)! JSON: " + string)
            )
            else if (ex.message?.contains("Not a number") == true) {
                val sanitized: String =
                    string.replace("\"Infinity\"", "1.0E10").replace("\"-Infinity\"", "-1.0E10").replace("\"NaN\"", "0")

                try {
                    return Bukkit.getUnsafe()
                        .deserializeItemFromJson(Common.GSON.fromJson(sanitized, JsonObject::class.java))
                } catch (retryEx: IllegalArgumentException) {
                    Common.warning("Failed to deserialize item even after sanitizing Infinity/NaN values: " + retryEx.message)
                }
            } else throw ex
        }

        // Fail-safe (manual attempt at loading)
        Valid.checkBoolean(itemJson.has("type"), "Missing 'type' in JSON item: " + string)

        val type: String = itemJson.get("type").getAsString()
        val durability: Int? = if (itemJson.has("durability")) itemJson.get("durability").getAsInt() else null
        val amount: Int? = if (itemJson.has("amount")) itemJson.get("amount").getAsInt() else null

        val compMaterial: CompMaterial = CompMaterial.fromString(type)
            ?: throw NullPointerException("Unknown material in JSON item: " + type)
        val item: ItemStack = ItemStack(compMaterial.getMaterial())

        if (durability != null) item.setDurability(durability.toShort())

        if (amount != null) item.setAmount(amount)

        val metaJson: JsonObject? = if (itemJson.has("item-meta")) itemJson.get("item-meta").getAsJsonObject() else null

        if (metaJson == null) return item

        val meta: ItemMeta = item.getItemMeta()

        val displayName: String? = if (metaJson.has("displayname")) metaJson.get("displayname").getAsString() else null
        val lore: JsonArray? = if (metaJson.has("lore")) metaJson.get("lore").getAsJsonArray() else null
        val enchants: JsonArray? = if (metaJson.has("enchants")) metaJson.get("enchants").getAsJsonArray() else null
        val flags: JsonArray? = if (metaJson.has("flags")) metaJson.get("flags").getAsJsonArray() else null

        if (displayName != null) meta.setDisplayName(displayName)

        if (lore != null) {
            val loreList: MutableList<String> = ArrayList()

            for (loreElement in lore) loreList.add(loreElement.getAsString())

            meta.setLore(loreList)
        }

        if (enchants != null) for (enchantElement in enchants) {
            val enchant: String = enchantElement.getAsString()
            Valid.checkBoolean(
                enchant.contains(":"),
                "Expected : when parsing enchants from JSON item, got: " + enchants + ". Full item: " + itemJson
            )

            try {
                val split: List<String> = enchant.split(":")
                val enchantment: Enchantment? = Enchantment.getByName(split[0])
                val level: Int = Integer.parseInt(split[1])

                if (enchantment != null && level > 0) meta.addEnchant(enchantment, level, true)
            } catch (ignored: NumberFormatException) {
            }
        }

        if (flags != null) try {
            for (jsonFlag in flags) {
                val flag: ItemFlag? = ReflectionUtil.lookupEnumSilent(ItemFlag::class.java, jsonFlag.getAsString())

                if (flag != null) meta.addItemFlags(flag)
            }
        } catch (err: Error) {
            // Minecraft version too old
        }

        for (clazz in BYPASS_CLASS) if (meta.javaClass.getSimpleName()
                .equals(clazz)
        ) return item

        val extraJson: JsonObject? =
            if (metaJson.has("extra-meta")) metaJson.get("extra-meta").getAsJsonObject() else null

        if (extraJson != null) {
            if (meta is SkullMeta) try {
                val owner: String? = if (extraJson.has("owner")) extraJson.get("owner").getAsString() else null

                if (owner != null) (meta as SkullMeta).setOwner(owner)
            } catch (ex: UnsupportedOperationException) {
                // Silence
            }
            else if (meta is BannerMeta) {
                val bmeta: BannerMeta = meta as BannerMeta
                val baseColor: String? =
                    if (extraJson.has("base-color")) extraJson.get("base-color").getAsString() else null
                val patterns: JsonArray? =
                    if (extraJson.has("patterns")) extraJson.get("patterns").getAsJsonArray() else null

                if (baseColor != null) try {
                    val color: Optional<DyeColor> = Arrays.stream(ReflectionUtil.getEnumValues(DyeColor::class.java))
                        .filter({ dyeColor -> ReflectionUtil.getEnumName(dyeColor).equals(baseColor, ignoreCase = true) })
                        .findFirst()

                    if (color.isPresent()) {
                        val setBaseColor: Method? =
                            ReflectionUtil.getMethod(bmeta.javaClass, "setBaseColor", DyeColor::class.java)

                        if (setBaseColor != null) ReflectionUtil.invoke<Any?>(setBaseColor, bmeta, color.get())
                    }
                } catch (ignored: NumberFormatException) {
                }

                if (patterns != null) {
                    val bukkitPatterns: MutableList<Pattern> = ArrayList()

                    for (patternJson in patterns) {
                        val pattern: String = patternJson.getAsString()
                        Valid.checkBoolean(
                            pattern.contains(":"),
                            "Expected : when parsing banner patterns from JSON item, got: " + pattern + ". Full item: " + itemJson
                        )

                        if (pattern.contains(":")) {
                            val splitPattern: List<String> = pattern.split(":")
                            val color: Optional<DyeColor> =
                                Arrays.stream(ReflectionUtil.getEnumValues(DyeColor::class.java))
                                    .filter({ dyeColor ->
                                        ReflectionUtil.getEnumName(dyeColor).equals(splitPattern[0], ignoreCase = true)
                                    })
                                    .findFirst()

                            val getByIdentifier: Method =
                                ReflectionUtil.getMethod(PatternType::class.java, "getByIdentifier", String::class.java)
                                    ?: throw NullPointerException("getByIdentifier is null")
                            val patternType: PatternType? =
                                ReflectionUtil.invokeStatic(getByIdentifier, splitPattern[1])

                            if (color.isPresent() && patternType != null) bukkitPatterns.add(
                                Pattern(
                                    color.get(),
                                    patternType
                                )
                            )
                        }
                    }

                    if (patterns.size() !== 0) bmeta.setPatterns(bukkitPatterns)
                }
            } else if (meta is EnchantmentStorageMeta) {
                val storedEnchants: JsonArray? =
                    if (extraJson.has("stored-enchants")) extraJson.get("stored-enchants").getAsJsonArray() else null

                if (storedEnchants != null) {
                    val esmeta: EnchantmentStorageMeta = meta as EnchantmentStorageMeta

                    for (enchantElement in storedEnchants) {
                        val enchant: String = enchantElement.getAsString()
                        Valid.checkBoolean(
                            enchant.contains(":"),
                            "Expected : when parsing enchants from JSON item, got: " + enchants + ". Full item: " + itemJson
                        )

                        try {
                            val splitEnchant: List<String> = enchant.split(":")
                            val enchantment: Enchantment? = Enchantment.getByName(splitEnchant[0])
                            val level: Int = Integer.parseInt(splitEnchant[1])

                            if (enchantment != null && level > 0) esmeta.addStoredEnchant(enchantment, level, true)
                        } catch (ignored: NumberFormatException) {
                        }
                    }
                }
            } else if (meta is LeatherArmorMeta) {
                val color: String? = if (extraJson.has("color")) extraJson.get("color").getAsString() else null

                if (color != null) try {
                    (meta as LeatherArmorMeta).setColor(Color.fromRGB(Integer.parseInt(color, 16)))
                } catch (ignored: NumberFormatException) {
                }
            } else if (meta is BookMeta) {
                val bmeta: BookMeta = meta as BookMeta

                val title: String? = if (extraJson.has("title")) extraJson.get("title").getAsString() else null
                val author: String? = if (extraJson.has("author")) extraJson.get("author").getAsString() else null
                val pages: JsonArray? = if (extraJson.has("pages")) extraJson.get("pages").getAsJsonArray() else null

                if (title != null) bmeta.setTitle(title)

                if (author != null) bmeta.setAuthor(author)

                if (pages != null) {
                    val bookPagesList: MutableList<String> = ArrayList()

                    for (pageElement in pages) bookPagesList.add(pageElement.getAsString())

                    bmeta.setPages(bookPagesList)
                }
            } else if (meta is PotionMeta) {
                val effects: JsonArray? =
                    if (extraJson.has("custom-effects")) extraJson.get("custom-effects").getAsJsonArray() else null
                val pmeta: PotionMeta = meta as PotionMeta

                if (effects != null) for (effectElement in effects) {
                    val effect: String = effectElement.getAsString()
                    Valid.checkBoolean(
                        effect.contains(":"),
                        "Expected : when parsing effects from JSON item, got: " + effects + ". Full item: " + itemJson
                    )

                    try {
                        val splitPotions: List<String> = effect.split(":")
                        val potionType: PotionEffectType? = CompPotionEffectType.getByName(splitPotions[0])
                        val amplifier: Int = Integer.parseInt(splitPotions[1])
                        val duration: Int = Integer.parseInt(splitPotions[2]) * 20

                        if (potionType != null) pmeta.addCustomEffect(
                            PotionEffect(potionType, amplifier, duration),
                            true
                        )
                    } catch (ignored: NumberFormatException) {
                    }
                }
                else {
                    val basePotion: JsonObject? =
                        if (extraJson.has("base-effect")) extraJson.get("base-effect").getAsJsonObject() else null

                    if (basePotion != null) {
                        val potionType: PotionType? = if (basePotion.has("type")) ReflectionUtil.lookupEnumSilent(
                            PotionType::class.java,
                            basePotion.get("type").getAsString()
                        ) else null
                        val isExtended: Boolean =
                            if (basePotion.has("isExtended")) basePotion.get("isExtended").getAsBoolean() else false
                        val isUpgraded: Boolean =
                            if (basePotion.has("isUpgraded")) basePotion.get("isUpgraded").getAsBoolean() else false

                        var potionDataClass: Class<*>? = null

                        try {
                            potionDataClass = ReflectionUtil.lookupClass<Any>("org.bukkit.potion.PotionData")
                        } catch (e: Exception) {
                        }

                        if (potionDataClass != null && potionType != null) {
                            val potionConst: Constructor<*> = ReflectionUtil.getConstructor(
                                potionDataClass,
                                PotionType::class.java,
                                Boolean::class.javaPrimitiveType!!,
                                Boolean::class.javaPrimitiveType!!
                            ) ?: throw NullPointerException("potionConst is null")
                            val potionData: Any =
                                ReflectionUtil.instantiate(potionConst, potionType, isExtended, isUpgraded)
                            val setBasePotionData: Method =
                                ReflectionUtil.getMethod(pmeta.javaClass, "setBasePotionData", potionDataClass)
                                    ?: throw NullPointerException("setBasePotionData is null")

                            ReflectionUtil.invoke<Any?>(setBasePotionData, pmeta, potionData)
                        }
                    }
                }
            } else if (meta is FireworkEffectMeta) {
                val effectTypeName: String? = if (extraJson.has("type")) extraJson.get("type").getAsString() else null
                val flicker: Boolean =
                    if (extraJson.has("flicker")) extraJson.get("flicker").getAsBoolean() else false
                val trail: Boolean = if (extraJson.has("trail")) extraJson.get("trail").getAsBoolean() else false
                val colorsElement: JsonArray? =
                    if (extraJson.has("colors")) extraJson.get("colors").getAsJsonArray() else null
                val fadeColorsElement: JsonArray? =
                    if (extraJson.has("fade-colors")) extraJson.get("fade-colors").getAsJsonArray() else null

                if (effectTypeName != null) {
                    val femeta: FireworkEffectMeta = meta as FireworkEffectMeta
                    val effectType: FireworkEffect.Type? =
                        ReflectionUtil.lookupEnumSilent(FireworkEffect.Type::class.java, effectTypeName)

                    if (effectType != null) {
                        val colors: MutableList<Color> = ArrayList()

                        if (colorsElement != null) colorsElement.forEach({ colorElement ->
                            colors.add(Color.fromRGB(Integer.parseInt(colorElement.getAsString(), 16)))
                        })

                        val fadeColors: MutableList<Color> = ArrayList()

                        if (fadeColorsElement != null) fadeColorsElement.forEach({ colorElement ->
                            fadeColors.add(Color.fromRGB(Integer.parseInt(colorElement.getAsString(), 16)))
                        })

                        val builder: FireworkEffect.Builder = FireworkEffect.builder().with(effectType)

                        builder.flicker(flicker)
                        builder.trail(trail)

                        if (!colors.isEmpty()) builder.withColor(colors)

                        if (!fadeColors.isEmpty()) builder.withFade(fadeColors)

                        femeta.setEffect(builder.build())
                    }
                }
            } else if (meta is FireworkMeta) {
                val fmeta: FireworkMeta = meta as FireworkMeta

                val effectArrayElement: JsonArray? =
                    if (extraJson.has("effects")) extraJson.get("effects").getAsJsonArray() else null
                val powerElement: Int? = if (extraJson.has("power")) extraJson.get("power").getAsInt() else null

                if (powerElement != null) fmeta.setPower(powerElement)

                if (effectArrayElement != null) for (jsonObjectRaw in effectArrayElement) {
                    val jsonObject: JsonObject = jsonObjectRaw.getAsJsonObject()

                    val effectTypeElement: String? =
                        if (jsonObject.has("type")) jsonObject.get("type").getAsString() else null
                    val flicker: Boolean =
                        if (jsonObject.has("flicker")) jsonObject.get("flicker").getAsBoolean() else false
                    val trail: Boolean =
                        if (jsonObject.has("trail")) jsonObject.get("trail").getAsBoolean() else false
                    val colorsElement: JsonArray? =
                        if (jsonObject.has("colors")) jsonObject.get("colors").getAsJsonArray() else null
                    val fadeColorsElement: JsonArray? =
                        if (jsonObject.has("fade-colors")) jsonObject.get("fade-colors").getAsJsonArray() else null

                    if (effectTypeElement != null) {
                        val effectType: FireworkEffect.Type? =
                            ReflectionUtil.lookupEnumSilent(FireworkEffect.Type::class.java, effectTypeElement)

                        if (effectType != null) {
                            val colors: MutableList<Color> = ArrayList()

                            if (colorsElement != null) colorsElement.forEach({ colorElement ->
                                colors.add(Color.fromRGB(Integer.parseInt(colorElement.getAsString(), 16)))
                            })

                            val fadeColors: MutableList<Color> = ArrayList()

                            if (fadeColorsElement != null) fadeColorsElement.forEach({ colorElement ->
                                fadeColors.add(Color.fromRGB(Integer.parseInt(colorElement.getAsString(), 16)))
                            })

                            val builder: FireworkEffect.Builder = FireworkEffect.builder().with(effectType)

                            builder.flicker(flicker)
                            builder.trail(trail)

                            if (!colors.isEmpty()) builder.withColor(colors)

                            if (!fadeColors.isEmpty()) builder.withFade(fadeColors)

                            fmeta.addEffect(builder.build())
                        }
                    }
                }
            } else if (meta is MapMeta) {
                val mmeta: MapMeta = meta as MapMeta
                val scaling: Boolean? = if (extraJson.has("scaling")) extraJson.get("scaling").getAsBoolean() else null

                if (scaling != null) mmeta.setScaling(scaling)
            }

            if (extraJson.has("custom-model-data")) try {
                meta.setCustomModelData(extraJson.get("custom-model-data").getAsInt())
            } catch (t: Throwable) {
                // Bug in API
            }
        }

        item.setItemMeta(meta)

        return item
    }
}
