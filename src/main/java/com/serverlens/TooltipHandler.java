package com.serverlens;

import com.google.common.collect.Multimap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class TooltipHandler {

    private static final DecimalFormat FMT = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private TooltipHandler() {}

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            if (stack.isEmpty()) return;

            lines.add(Text.literal("— ServerLens —").formatted(Formatting.DARK_AQUA, Formatting.BOLD));

            // Basic info
            Identifier id = Registries.ITEM.getId(stack.getItem());
            lines.add(info("ID", id.toString()));
            lines.add(info("Rarity", stack.getRarity().name()));
            lines.add(info("Max Stack", String.valueOf(stack.getMaxCount())));

            if (stack.isDamageable()) {
                int max = stack.getMaxDamage();
                int left = max - stack.getDamage();
                lines.add(info("Durability", left + " / " + max));
            }

            if (stack.getRepairCost() > 0) {
                lines.add(info("Repair Cost", String.valueOf(stack.getRepairCost())));
            }

            // Food
            FoodComponent food = stack.getItem().getFoodComponent();
            if (food != null) {
                lines.add(info("Food", food.getHunger() + " hunger, saturation x" + FMT.format(food.getSaturationModifier())));
            }

            // Enchantments (normal + enchanted book)
            Map<Enchantment, Integer> enchants = new LinkedHashMap<>(EnchantmentHelper.get(stack));
            if (stack.getItem() instanceof EnchantedBookItem) {
                enchants.putAll(EnchantmentHelper.fromNbt(EnchantedBookItem.getEnchantmentNbt(stack)));
            }
            if (!enchants.isEmpty()) {
                lines.add(Text.literal("Enchantments:").formatted(Formatting.LIGHT_PURPLE));
                for (Map.Entry<Enchantment, Integer> e : enchants.entrySet()) {
                    Identifier eid = Registries.ENCHANTMENT.getId(e.getKey());
                    MutableText line = Text.literal(" • ").formatted(Formatting.GRAY)
                            .append(e.getKey().getName(e.getValue()))
                            .append(Text.literal(" [" + eid + " | max " + e.getKey().getMaxLevel() + "]")
                                    .formatted(Formatting.DARK_GRAY));
                    lines.add(line);
                }
            }

            // Attributes for all slots
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                Multimap<EntityAttribute, EntityAttributeModifier> mods = stack.getAttributeModifiers(slot);
                if (mods.isEmpty()) continue;

                lines.add(Text.literal("Attributes [" + slot.getName() + "]:").formatted(Formatting.BLUE));
                for (Map.Entry<EntityAttribute, EntityAttributeModifier> e : mods.entries()) {
                    EntityAttributeModifier m = e.getValue();
                    double v = m.getValue();
                    String value = switch (m.getOperation()) {
                        case ADDITION -> FMT.format(v);
                        case MULTIPLY_BASE -> FMT.format(v * 100.0) + "% (base)";
                        case MULTIPLY_TOTAL -> FMT.format(v * 100.0) + "% (total)";
                    };
                    String sign = v > 0 ? "+" : "";

                    lines.add(Text.literal(" • ").formatted(Formatting.GRAY)
                            .append(Text.literal(sign + value + " ").formatted(v >= 0 ? Formatting.GREEN : Formatting.RED))
                            .append(Text.translatable(e.getKey().getTranslationKey()).formatted(Formatting.GRAY)));
                }
            }
        });
    }

    private static MutableText info(String key, String value) {
        return Text.literal(key + ": ").formatted(Formatting.YELLOW)
                .append(Text.literal(value).formatted(Formatting.WHITE));
    }
}
