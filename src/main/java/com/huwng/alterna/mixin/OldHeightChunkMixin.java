package com.huwng.alterna.mixin;

import com.huwng.alterna.worldgen.OldHeightChunks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets worlds made before the Overworld was cut from 4064 to 1024 blocks tall load cleanly. */
@Mixin(SerializableChunkData.class)
public class OldHeightChunkMixin {

    @Inject(method = "parse", at = @At("HEAD"))
    private static void alterna$fixOldHeight(LevelHeightAccessor levelHeight, PalettedContainerFactory containerFactory,
            CompoundTag chunkData, CallbackInfoReturnable<SerializableChunkData> cir) {
        OldHeightChunks.upgrade(levelHeight, chunkData);
    }
}
