package com.huwng.alterna.site.pipe;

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
import com.huwng.alterna.site.Site;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Only turns the wheel. */
public class PipeValveBlockEntity extends BlockEntity {
    private static final int TICKS = 18;
    private float run, oldRun;

    public PipeValveBlockEntity(BlockPos pos, BlockState state) {
        super(Site.PIPE_VALVE_ENTITY.get(), pos, state);
        this.run = this.oldRun = state.getValue(PipeValveBlock.OPEN) ? 1.0F : 0.0F;
    }

    /** 0 is shut, 1 open. */
    public float opened(float partial) {
        float at = Mth.lerp(partial, this.oldRun, this.run);
        return at * at * (3.0F - 2.0F * at);
    }

    static void tick(Level level, BlockPos pos, BlockState state, PipeValveBlockEntity valve) {
        valve.oldRun = valve.run;
        valve.run = Mth.approach(valve.run, state.getValue(PipeValveBlock.OPEN) ? 1.0F : 0.0F, 1.0F / TICKS);
    }
}
