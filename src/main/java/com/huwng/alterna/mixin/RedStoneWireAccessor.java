package com.huwng.alterna.mixin;

import net.minecraft.world.level.block.RedStoneWireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RedStoneWireBlock.class)
public interface RedStoneWireAccessor {
    @Accessor("shouldSignal")
    void alterna$setShouldSignal(boolean shouldSignal);
}
