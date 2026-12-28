package com.huwng.alterna.climb;

import com.huwng.alterna.Alterna;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Hood, parka, trousers and boots against the cold. Every piece counts for a quarter; leather for half as much. */
public class WarmClothes extends Item {
    private static final TagKey<Item> WARM = TagKey.create(Registries.ITEM, Alterna.id("warm_clothes"));
    private static final List<EquipmentSlot> WORN = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    static final ArmorMaterial MATERIAL = new ArmorMaterial(12, new EnumMap<>(Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 2, ArmorType.CHESTPLATE, 4, ArmorType.HELMET, 2, ArmorType.BODY, 4)),
            12, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F, ItemTags.WOOL, ResourceKey.create(EquipmentAssets.ROOT_ID, Alterna.id("expedition")));

    public WarmClothes(Properties properties) {
        super(properties);
    }

    /** How well someone is wrapped up: 0 not at all, 1 for the whole set. */
    public static float warmth(LivingEntity entity) {
        float sum = 0.0F;
        for (EquipmentSlot slot : WORN) {
            ItemStack stack = entity.getItemBySlot(slot);
            sum += stack.is(WARM) ? 0.25F : stack.is(ItemTags.FREEZE_IMMUNE_WEARABLES) ? 0.125F : 0.0F;
        }
        return sum;
    }

    /** Broad soles, like those of leather boots. */
    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return stack.is(Climb.FUR_BOOTS.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 2; i++) lines.accept(Component.translatable("item.alterna.warm_clothes.tip" + i).withStyle(ChatFormatting.GRAY));
    }
}
