package com.huwng.alterna.site.block;

import com.huwng.alterna.site.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TubeLightBlockEntity extends BlockEntity {
    public TubeLightBlockEntity(BlockPos pos, BlockState state) {
        super(Site.TUBE_LIGHT_ENTITY.get(), pos, state);
    }
}
