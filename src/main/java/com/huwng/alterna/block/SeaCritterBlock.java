package com.huwng.alterna.block;

import com.huwng.alterna.block.entity.SeaCritterBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Starfish and sea urchins: blocks that sit on any side of another one and stir a little (client/fauna/SeaCritterRenderer). KIND is the coloring. */
public abstract class SeaCritterBlock extends SeaBlock implements EntityBlock {
    /** Away from what it sits on. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    protected SeaCritterBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(this.kind(), 0).setValue(WATERLOGGED, true));
    }

    /** The colorings; the last few of them glow. */
    public abstract IntegerProperty kind();

    public abstract int kinds();

    public abstract int glowing();

    public static boolean glows(BlockState state) {
        return state.getBlock() instanceof SeaCritterBlock b && state.getValue(b.kind()) >= b.kinds() - b.glowing();
    }

    /** One of every coloring for the creative tab, or false if this is something else. */
    public static boolean addAll(ItemStack stack, CreativeModeTab.Output output) {
        if (!(Block.byItem(stack.getItem()) instanceof SeaCritterBlock b)) return false;
        for (int i = 0; i < b.kinds(); i++) output.accept(b.stack(i));
        return true;
    }

    private ItemStack stack(int kind) {
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(this.kind(), kind));
        return stack;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return this.stack(state.getValue(this.kind()));
    }

    @Override
    protected Direction holder(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, this.kind());
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        // the item brings its coloring along; one without any gets whatever comes
        return this.defaultBlockState().setValue(FACING, context.getClickedFace()).setValue(this.kind(), context.getLevel().getRandom().nextInt(this.kinds())).setValue(WATERLOGGED, inWater(context));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SeaCritterBlockEntity(pos, state);
    }

    protected static VoxelShape against(BlockState state, double width, double height) {
        double a = 8.0 - width / 2.0, b = 8.0 + width / 2.0, c = 16.0 - height;
        return switch (state.getValue(FACING)) {
            case UP -> Block.box(a, 0.0, a, b, height, b);
            case DOWN -> Block.box(a, c, a, b, 16.0, b);
            case SOUTH -> Block.box(a, a, 0.0, b, b, height);
            case NORTH -> Block.box(a, a, c, b, b, 16.0);
            case EAST -> Block.box(0.0, a, a, height, b, b);
            case WEST -> Block.box(c, a, a, 16.0, b, b);
        };
    }

    public static class Starfish extends SeaCritterBlock {
        public static final MapCodec<Starfish> CODEC = simpleCodec(Starfish::new);
        public static final int KINDS = 28;
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, KINDS - 1);

        public Starfish(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        public IntegerProperty kind() {
            return KIND;
        }

        @Override
        public int kinds() {
            return KINDS;
        }

        @Override
        public int glowing() {
            return 4;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return against(state, 13.0, 3.0);
        }
    }

    public static class Urchin extends SeaCritterBlock {
        public static final MapCodec<Urchin> CODEC = simpleCodec(Urchin::new);
        public static final int KINDS = 12;
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, KINDS - 1);

        public Urchin(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        public IntegerProperty kind() {
            return KIND;
        }

        @Override
        public int kinds() {
            return KINDS;
        }

        @Override
        public int glowing() {
            return 2;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return against(state, 11.0, 9.0);
        }

        /** Pricks players who run into it. Those who sneak are careful enough. */
        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
            if (!(level instanceof ServerLevel server) || !(entity instanceof Player player) || player.isCrouching()) return;
            if (!player.getBoundingBox().intersects(this.getShape(state, level, pos, CollisionContext.empty()).bounds().move(pos))) return;
            Vec3 moved = player.isPassenger() ? Vec3.ZERO : player.getKnownMovement();
            if (moved.lengthSqr() > 9.0E-4) player.hurtServer(server, level.damageSources().cactus(), 1.0F);
        }
    }
}
