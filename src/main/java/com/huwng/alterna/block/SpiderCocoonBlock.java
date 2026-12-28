package com.huwng.alterna.block;

import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.entity.spider.SilkSpider;
import com.huwng.alterna.entity.spider.SpiderlingEntity;
import com.huwng.alterna.sound.ModSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Spider Cocoon: closed, then cracking, then an empty husk. It takes about three days. The seven steps in between only make
 * that time more even; stage 1 is 0-3, stage 2 is 4-6, stage 3 is 7.
 */
public class SpiderCocoonBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SpiderCocoonBlock> CODEC = simpleCodec(SpiderCocoonBlock::new);
    public static final int CRACKED = 4, HATCHED = 7;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, HATCHED);
    /** A block is picked for a random tick about once in 1365 ticks. */
    private static final float GROW = 1365.0F * HATCHED / 72000.0F;
    private static final int CROWD = 8;
    private static final VoxelShape HUSK = Block.box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);

    public SpiderCocoonBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AGE);
    }

    /** 1 closed, 2 cracking, 3 empty. */
    public static int stage(BlockState state) {
        int age = state.getValue(AGE);
        return age == HATCHED ? 3 : age >= CRACKED ? 2 : 1;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return stage(state) == 3 ? HUSK : super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < HATCHED;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() >= GROW) return;
        int age = state.getValue(AGE);
        if (age + 1 < HATCHED) {
            level.setBlockAndUpdate(pos, state.setValue(AGE, age + 1));
            if (age + 1 == CRACKED) level.playSound(null, pos, ModSounds.COCOON_CRACK.get(), SoundSource.BLOCKS, 0.9F, 0.8F + random.nextFloat() * 0.2F);
        } else if (level.getEntitiesOfClass(SilkSpider.class, new AABB(pos).inflate(20.0, 10.0, 20.0)).size() < CROWD) {
            hatch(level, pos, state, null);
        }
    }

    public static void hatch(ServerLevel level, BlockPos pos, BlockState state, @Nullable LivingEntity prey) {
        level.setBlockAndUpdate(pos, state.setValue(AGE, HATCHED));
        level.playSound(null, pos, ModSounds.COCOON_HATCH.get(), SoundSource.BLOCKS, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.1);
        spider(level, pos, prey);
    }

    private static void spider(ServerLevel level, BlockPos pos, @Nullable LivingEntity prey) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        SpiderlingEntity s = ModEntities.SPIDERLING.get().create(level, EntitySpawnReason.TRIGGERED);
        if (s == null) return;
        s.snapTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(s);
        s.playAmbientSound();
        if (prey != null) s.setTarget(prey);
    }

    /** One about to hatch may still have a live one in it. */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean experience) {
        super.spawnAfterBreak(state, level, pos, tool, experience);
        if (stage(state) != 2 || !level.getGameRules().get(GameRules.BLOCK_DROPS) || level.getRandom().nextInt(6) != 0) return;
        if (EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) == 0) spider(level, pos, null);
    }

    /** It twitches before it opens. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (stage(state) != 2 || random.nextInt(14) != 0) return;
        for (int i = 0; i < 4; i++) level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + random.nextDouble(), pos.getY() + 1.02, pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
        level.playLocalSound(pos, ModSounds.COCOON_CRACK.get(), SoundSource.BLOCKS, 0.35F, 1.3F + random.nextFloat() * 0.3F, false);
    }
}
