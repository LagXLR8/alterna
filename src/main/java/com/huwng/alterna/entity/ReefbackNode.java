package com.huwng.alterna.entity;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * What grows on a Reefback's back. Each node is drawn with the vanilla block model and broken by
 * hitting its own little hitbox (it is not a real block). Ores need a pickaxe.
 */
public enum ReefbackNode {
    EMPTY(0, () -> Blocks.AIR.defaultBlockState(), false, 1.0F, null, 0, 0),
    TUBE_CORAL(14, () -> Blocks.TUBE_CORAL.defaultBlockState().setValue(net.minecraft.world.level.block.BaseCoralPlantTypeBlock.WATERLOGGED, false), false, 1.0F, () -> Items.TUBE_CORAL, 1, 2),
    BRAIN_CORAL(14, () -> Blocks.BRAIN_CORAL.defaultBlockState().setValue(net.minecraft.world.level.block.BaseCoralPlantTypeBlock.WATERLOGGED, false), false, 1.0F, () -> Items.BRAIN_CORAL, 1, 2),
    BUBBLE_CORAL(12, () -> Blocks.BUBBLE_CORAL.defaultBlockState().setValue(net.minecraft.world.level.block.BaseCoralPlantTypeBlock.WATERLOGGED, false), false, 1.0F, () -> Items.BUBBLE_CORAL, 1, 2),
    FIRE_CORAL(14, () -> Blocks.FIRE_CORAL.defaultBlockState().setValue(net.minecraft.world.level.block.BaseCoralPlantTypeBlock.WATERLOGGED, false), false, 1.0F, () -> Items.FIRE_CORAL, 1, 2),
    HORN_CORAL(12, () -> Blocks.HORN_CORAL.defaultBlockState().setValue(net.minecraft.world.level.block.BaseCoralPlantTypeBlock.WATERLOGGED, false), false, 1.0F, () -> Items.HORN_CORAL, 1, 2),
    SEA_PICKLES(8, () -> Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 4).setValue(SeaPickleBlock.WATERLOGGED, false), false, 1.0F, () -> Items.SEA_PICKLE, 2, 4),
    FERN(8, () -> Blocks.FERN.defaultBlockState(), false, 1.0F, () -> Items.FERN, 1, 1),
    COPPER(9, () -> Blocks.COPPER_ORE.defaultBlockState(), true, 0.75F, () -> Items.RAW_COPPER, 3, 6),
    PRISMARINE(7, () -> Blocks.PRISMARINE.defaultBlockState(), true, 0.7F, () -> Items.PRISMARINE_SHARD, 2, 4),
    AMETHYST(6, () -> Blocks.AMETHYST_CLUSTER.defaultBlockState(), true, 1.0F, () -> Items.AMETHYST_SHARD, 2, 4),
    GOLD(4, () -> Blocks.GOLD_ORE.defaultBlockState(), true, 0.7F, () -> Items.RAW_GOLD, 1, 3),
    EMERALD(2, () -> Blocks.EMERALD_ORE.defaultBlockState(), true, 0.65F, () -> Items.EMERALD, 1, 2);

    private static final ReefbackNode[] VALUES = values();
    public final int weight;
    private final Supplier<BlockState> state;
    public final boolean ore;
    /** Render scale of the block model (ore lumps are drawn smaller and half sunk into the shell). */
    public final float scale;
    private final Supplier<Item> drop;
    private final int min, max;

    ReefbackNode(int weight, Supplier<BlockState> state, boolean ore, float scale, Supplier<Item> drop, int min, int max) {
        this.weight = weight;
        this.state = state;
        this.ore = ore;
        this.scale = scale;
        this.drop = drop;
        this.min = min;
        this.max = max;
    }

    public BlockState blockState() {
        return this.state.get();
    }

    public List<ItemStack> drops(RandomSource random) {
        List<ItemStack> out = new ArrayList<>();
        if (this.drop == null) return out;
        out.add(new ItemStack(this.drop.get(), this.min + random.nextInt(this.max - this.min + 1)));
        // a coral node sometimes breaks off with a chunk of its block
        Block extra = switch (this) {
            case TUBE_CORAL -> Blocks.TUBE_CORAL_BLOCK;
            case BRAIN_CORAL -> Blocks.BRAIN_CORAL_BLOCK;
            case BUBBLE_CORAL -> Blocks.BUBBLE_CORAL_BLOCK;
            case FIRE_CORAL -> Blocks.FIRE_CORAL_BLOCK;
            case HORN_CORAL -> Blocks.HORN_CORAL_BLOCK;
            case PRISMARINE -> Blocks.SEA_LANTERN;
            default -> null;
        };
        if (extra != null && random.nextFloat() < (this == PRISMARINE ? 0.15F : 0.35F)) out.add(new ItemStack(extra));
        return out;
    }

    public static ReefbackNode byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : EMPTY;
    }

    /** A random node by weight (never EMPTY). */
    public static ReefbackNode random(RandomSource random) {
        int total = 0;
        for (ReefbackNode n : VALUES) total += n.weight;
        int k = random.nextInt(total);
        for (ReefbackNode n : VALUES) {
            k -= n.weight;
            if (k < 0) return n;
        }
        return TUBE_CORAL;
    }
}
