package com.huwng.alterna.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there so that the client can draw the animal in the jar. */
public class DarterJarBlockEntity extends BlockEntity {
    public DarterJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DARTER_JAR.get(), pos, state);
    }
}
