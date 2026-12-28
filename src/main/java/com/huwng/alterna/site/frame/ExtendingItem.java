package com.huwng.alterna.site.frame;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.item.BlockItem;

/** Put against one of its own kind, it carries on from the far end of what is there already. */
public class ExtendingItem extends BlockItem {
    private static final int FAR = 32;

    /** Something that can be carried on. */
    public interface Extending {
        /** Where the next piece goes, seen from this one; null if it is put down like any other block. */
        @Nullable BlockPos next(BlockState state, BlockPos pos, BlockPlaceContext context);
    }

    /** Whether whoever looks has something like this in hand. Then things with holes are made easy to hit. */
    static boolean building(net.minecraft.world.phys.shapes.CollisionContext context) {
        return context instanceof net.minecraft.world.phys.shapes.EntityCollisionContext body && body.getEntity() instanceof Player player && player.getMainHandItem().getItem() instanceof ExtendingItem;
    }

    public ExtendingItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Level level = context.getLevel();
        // the block that was pointed at: where this would go, if it can be replaced, or the one behind the face
        BlockPos at = context.replacingClickedOnBlock() ? context.getClickedPos() : context.getClickedPos().relative(context.getClickedFace().getOpposite());
        if (context.isSecondaryUseActive()) return context;
        BlockPos from = at;
        for (int i = 0; i < FAR; i++) {
            BlockState there = level.getBlockState(at);
            if (!(there.getBlock() instanceof Extending extending)) {
                if (at.equals(from)) return context;
                if (!level.isInWorldBounds(at) || !there.canBeReplaced(context)) return null;
                BlockPos way = at.subtract(from);
                return BlockPlaceContext.at(context, at, Direction.getApproximateNearest(way.getX(), way.getY(), way.getZ()));
            }
            BlockPos next = extending.next(there, at, context);
            if (next == null) return at.equals(from) ? context : null;
            at = next;
        }
        return null;
    }
}
