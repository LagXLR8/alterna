package com.huwng.alterna.block;

import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.ant.HoneypotAntEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** What the mounds of the Honeypot Ants (worldgen/AntMound) are mostly made of. They fill it with honey; bottle it over a campfire's smoke, or they come out biting. */
public class HoneypotNestBlock extends Block {
    public static final MapCodec<HoneypotNestBlock> CODEC = simpleCodec(HoneypotNestBlock::new);
    public static final int MOST = 3;
    public static final IntegerProperty HONEY = IntegerProperty.create("honey", 0, MOST);

    public HoneypotNestBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HONEY, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HONEY);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.GLASS_BOTTLE) || state.getValue(HONEY) == 0) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server) {
            level.setBlockAndUpdate(pos, state.setValue(HONEY, state.getValue(HONEY) - 1));
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.HONEY_BOTTLE)));
            if (!CampfireBlock.isSmokeyPos(level, pos)) HoneypotAntEntity.defend(server, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && !player.isCreative()) HoneypotAntEntity.defend(server, pos, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Honey seeps out of the open sides. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(HONEY) == 0 || random.nextInt(24 - 5 * state.getValue(HONEY)) != 0) return;
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (!level.getBlockState(pos.relative(d)).getCollisionShape(level, pos.relative(d)).isEmpty()) return;
        double side = random.nextDouble() - 0.5;
        level.addParticle(ParticleTypes.DRIPPING_HONEY, pos.getX() + 0.5 + d.getStepX() * 0.56 + d.getStepZ() * side, pos.getY() + 0.1 + random.nextDouble() * 0.7,
                pos.getZ() + 0.5 + d.getStepZ() * 0.56 + d.getStepX() * side, 0.0, 0.0, 0.0);
    }

    /** A colony that has lost its ants slowly raises new ones. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) != 0 || level.getEntitiesOfClass(HoneypotAntEntity.class, new AABB(pos).inflate(18.0, 8.0, 18.0)).size() >= 3) return;
        for (Direction d : Direction.allShuffled(random)) {
            BlockPos at = pos.relative(d);
            if (d == Direction.DOWN || !level.getBlockState(at).getCollisionShape(level, at).isEmpty() || !level.getFluidState(at).isEmpty()) continue;
            HoneypotAntEntity ant = ModEntities.HONEYPOT_ANT.get().create(level, EntitySpawnReason.SPAWNER);
            if (ant == null) return;
            ant.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            ant.setHoney(0);
            ant.setHomeTo(pos, 20);
            level.addFreshEntity(ant);
            return;
        }
    }
}
