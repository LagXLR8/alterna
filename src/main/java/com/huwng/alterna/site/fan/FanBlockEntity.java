package com.huwng.alterna.site.fan;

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
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Keeps the blades turning, in the game of whoever sees them. */
public class FanBlockEntity extends BlockEntity {
    /** Called each tick for a fan that turns; the sound is started there. */
    public static Consumer<FanBlockEntity> whirring = fan -> {
    };
    private float angle, oldAngle, speed;
    public @Nullable Object sound;

    public FanBlockEntity(BlockPos pos, BlockState state) {
        super(Site.FAN_ENTITY.get(), pos, state);
        this.angle = this.oldAngle = Math.floorMod(pos.asLong() * 37L, 360);
        this.speed = state.getValue(FanBlock.ON) ? this.full() : 0.0F;
    }

    public int size() {
        return ((FanBlock) this.getBlockState().getBlock()).size;
    }

    /** Degrees per tick; the big ones take their time. */
    private float full() {
        return switch (this.size()) {
            case 1 -> 38.0F;
            case 2 -> 26.0F;
            default -> 17.0F;
        };
    }

    public float angle(float partial) {
        return Mth.lerp(partial, this.oldAngle, this.angle);
    }

    /** 0 stands still, 1 is as fast as it gets. */
    public float speed() {
        return this.speed / this.full();
    }

    static void tick(Level level, BlockPos pos, BlockState state, FanBlockEntity fan) {
        float full = fan.full();
        fan.speed = Mth.approach(fan.speed, state.getValue(FanBlock.ON) ? full : 0.0F, full / (state.getValue(FanBlock.ON) ? 40.0F : 80.0F));
        fan.oldAngle = fan.angle;
        fan.angle += fan.speed;
        if (fan.angle > 3600.0F) {
            fan.angle -= 3600.0F;
            fan.oldAngle -= 3600.0F;
        }
        if (fan.speed > 0.0F) whirring.accept(fan);
    }
}
