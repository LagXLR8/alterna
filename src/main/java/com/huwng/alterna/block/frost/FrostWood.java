package com.huwng.alterna.block.frost;

import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.item.ModItems;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Everything that is made of the wood of one of the two trees, apart from its log. */
public final class FrostWood {
    public final DeferredBlock<RotatedPillarBlock> wood, strippedLog, strippedWood;
    public final DeferredBlock<Block> planks;

    FrostWood(String name, WoodType type, BlockSetType set, MapColor color) {
        this.wood = FrostFlora.block(name + "_wood", RotatedPillarBlock::new, like(Blocks.SPRUCE_WOOD, color));
        this.strippedLog = FrostFlora.block("stripped_" + name + "_log", RotatedPillarBlock::new, like(Blocks.STRIPPED_SPRUCE_WOOD, color));
        this.strippedWood = FrostFlora.block("stripped_" + name + "_wood", RotatedPillarBlock::new, like(Blocks.STRIPPED_SPRUCE_WOOD, color));
        this.planks = FrostFlora.block(name + "_planks", Block::new, like(Blocks.SPRUCE_PLANKS, color));
        DeferredBlock<Block> planks = this.planks;
        FrostFlora.block(name + "_stairs", p -> new StairBlock(planks.get().defaultBlockState(), p), like(Blocks.SPRUCE_STAIRS, color));
        FrostFlora.block(name + "_slab", SlabBlock::new, like(Blocks.SPRUCE_SLAB, color));
        FrostFlora.block(name + "_fence", FenceBlock::new, like(Blocks.SPRUCE_FENCE, color));
        FrostFlora.block(name + "_fence_gate", p -> new FenceGateBlock(type, p), like(Blocks.SPRUCE_FENCE_GATE, color));
        DeferredBlock<DoorBlock> door = ModBlocks.BLOCKS.registerBlock(name + "_door", p -> new DoorBlock(set, p), () -> like(Blocks.SPRUCE_DOOR, color));
        ModItems.ITEMS.registerItem(name + "_door", p -> new DoubleHighBlockItem(door.get(), p.useBlockDescriptionPrefix()));
        FrostFlora.block(name + "_trapdoor", p -> new TrapDoorBlock(set, p), like(Blocks.SPRUCE_TRAPDOOR, color));
        FrostFlora.block(name + "_pressure_plate", p -> new PressurePlateBlock(set, p), like(Blocks.SPRUCE_PRESSURE_PLATE, color));
        FrostFlora.block(name + "_button", p -> new ButtonBlock(set, 30, p), like(Blocks.SPRUCE_BUTTON, color));
    }

    private static BlockBehaviour.Properties like(Block block, MapColor color) {
        return BlockBehaviour.Properties.ofFullCopy(block).mapColor(color);
    }
}
