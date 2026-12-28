package com.huwng.alterna.climb;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaAttachments;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Climbing on ice with two axes, ice screws and a rope. */
public final class Climb {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Alterna.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Alterna.MODID);

    /** From the eyes to where a pick can be put. */
    public static final double REACH = 2.5;
    /** All the rope one has. */
    public static final float ROPE = 48.0F;

    public static final DeferredItem<IceAxeItem> ICE_AXE = ModItems.ITEMS.registerItem("ice_axe", IceAxeItem::new, p -> p.sword(ToolMaterial.IRON, 2.0F, -2.2F).durability(900));
    public static final DeferredItem<IceScrewItem> ICE_SCREW = ModItems.ITEMS.registerItem("ice_screw", IceScrewItem::new, p -> p.stacksTo(16));
    public static final DeferredItem<ClimbingRopeItem> CLIMBING_ROPE = ModItems.ITEMS.registerItem("climbing_rope", ClimbingRopeItem::new, p -> p.stacksTo(1));

    /** Clothes against the cold. */
    public static final DeferredItem<WarmClothes> FUR_HOOD = clothes("fur_hood", ArmorType.HELMET), PARKA = clothes("parka", ArmorType.CHESTPLATE),
            PADDED_TROUSERS = clothes("padded_trousers", ArmorType.LEGGINGS), FUR_BOOTS = clothes("fur_boots", ArmorType.BOOTS);

    public static final DeferredBlock<FlagBlock> FLAG = ModBlocks.BLOCKS.registerBlock("summit_flag", FlagBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.4F).sound(SoundType.WOOD).noCollision().noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<BlockItem> FLAG_ITEM = ModItems.ITEMS.registerSimpleBlockItem(FLAG, p -> p.stacksTo(16));
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Alterna.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FlagBlockEntity>> FLAG_ENTITY = BLOCK_ENTITIES.register("summit_flag", () -> new BlockEntityType<>(FlagBlockEntity::new, FLAG.get()));

    public static final DeferredHolder<EntityType<?>, EntityType<IceScrewEntity>> SCREW = ENTITIES.register("ice_screw", () -> EntityType.Builder.<IceScrewEntity>of(IceScrewEntity::new, MobCategory.MISC)
            .sized(0.3F, 0.4F).eyeHeight(0.0F).fireImmune().clientTrackingRange(8).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, Alterna.id("ice_screw"))));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ClimbState>> STATE = AlternaAttachments.ATTACHMENT_TYPES.register("climbing",
            () -> AttachmentType.builder(() -> ClimbState.NONE).sync(ClimbState.CODEC).build());

    public static final DeferredHolder<SoundEvent, SoundEvent> HIT_HARD = sound("item.ice_axe.hit_hard"), HIT_FIRM = sound("item.ice_axe.hit_firm"), HIT_BRITTLE = sound("item.ice_axe.hit_brittle"),
            HIT_SOFT = sound("item.ice_axe.hit_soft"), HIT_FROZEN = sound("item.ice_axe.hit_frozen"), GLANCE = sound("item.ice_axe.glance"), PULL_OUT = sound("item.ice_axe.pull_out"),
            ICE_CRACK = sound("item.ice_axe.crack"), SCREW_TURN = sound("item.ice_screw.turn"), SCREW_POP = sound("item.ice_screw.pop"), CLIP = sound("item.climbing_rope.clip"),
            ROPE_CATCH = sound("item.climbing_rope.catch"), BREATH = sound("entity.player.climb_breath"), FLAG_FLAP = sound("block.summit_flag.flap");

    private static DeferredItem<WarmClothes> clothes(String name, ArmorType type) {
        return ModItems.ITEMS.registerItem(name, WarmClothes::new, p -> p.humanoidArmor(WarmClothes.MATERIAL, type));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Alterna.id(name)));
    }

    static SoundEvent hit(IceGrip grip) {
        return (switch (grip) {
            case HARD -> HIT_HARD;
            case FIRM -> HIT_FIRM;
            case BRITTLE -> HIT_BRITTLE;
            case SOFT -> HIT_SOFT;
            case FROZEN -> HIT_FROZEN;
        }).get();
    }

    /** Whether there is an ice axe in that hand. */
    public static boolean armed(Player player, HumanoidArm arm) {
        return player.getItemHeldByArm(arm).getItem() instanceof IceAxeItem;
    }

    public static boolean has(Player player, Item item) {
        return player.hasInfiniteMaterials() || player.getInventory().contains(stack -> stack.is(item));
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener(Climb::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(ClimbPayload.TYPE, ClimbPayload.CODEC, (payload, context) -> context.enqueueWork(() -> ClimbServer.handle((net.minecraft.server.level.ServerPlayer) context.player(), payload)));
    }

    private Climb() {
    }
}
