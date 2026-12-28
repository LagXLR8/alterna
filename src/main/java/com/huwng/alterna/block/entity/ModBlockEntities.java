package com.huwng.alterna.block.entity;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ModBlocks;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Alterna.MODID);

    /** Smoker vents: only there so the client can let them smoke. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmokerVentBlockEntity>> SMOKER_VENT =
            BLOCK_ENTITY_TYPES.register("smoker_vent",
                    () -> new BlockEntityType<>(SmokerVentBlockEntity::new, ModBlocks.SMOKER_VENT.get()));

    /** A Rift Darter in its jar. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DarterJarBlockEntity>> DARTER_JAR =
            BLOCK_ENTITY_TYPES.register("darter_jar",
                    () -> new BlockEntityType<>(DarterJarBlockEntity::new, ModBlocks.DARTER_JAR.get()));

    /** Snails, so that they can move a little. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SnailBlockEntity>> SNAIL =
            BLOCK_ENTITY_TYPES.register("snail",
                    () -> new BlockEntityType<>(SnailBlockEntity::new, ModBlocks.SNAIL.get()));

    /** Starfish and sea urchins. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeaCritterBlockEntity>> SEA_CRITTER =
            BLOCK_ENTITY_TYPES.register("sea_critter",
                    () -> new BlockEntityType<>(SeaCritterBlockEntity::new, ModBlocks.STARFISH.get(), ModBlocks.SEA_URCHIN.get()));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }
}
