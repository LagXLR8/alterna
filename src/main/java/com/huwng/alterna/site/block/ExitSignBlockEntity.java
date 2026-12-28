package com.huwng.alterna.site.block;

import com.huwng.alterna.site.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there so that the glow round the sign can be drawn. */
public class ExitSignBlockEntity extends BlockEntity {
    public ExitSignBlockEntity(BlockPos pos, BlockState state) {
        super(Site.EXIT_SIGN_ENTITY.get(), pos, state);
    }
}
