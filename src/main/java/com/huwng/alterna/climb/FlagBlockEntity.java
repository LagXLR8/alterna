package com.huwng.alterna.climb;

import com.huwng.alterna.block.frost.Blizzard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Who planted the flag and when; and, on the client, what the wind does to it. */
public class FlagBlockEntity extends BlockEntity {
    private String by = "", name = "";
    private long day;

    /** Client only: how hard it blows, 0..1, and how far the ripples have run. */
    public float force = -1.0F, forceO, ripple, rippleO;
    private float air;

    public FlagBlockEntity(BlockPos pos, BlockState state) {
        super(Climb.FLAG_ENTITY.get(), pos, state);
    }

    void planted(String by, String name) {
        this.by = by;
        this.name = name;
        this.day = this.level.getOverworldClockTime() / 24000L + 1L;
        this.setChanged();
    }

    Component story() {
        Component who = Component.literal(this.by.isEmpty() ? "?" : this.by);
        int y = this.getBlockPos().getY();
        return this.name.isEmpty() ? Component.translatable("message.alterna.flag", who, y, this.day) : Component.translatable("message.alterna.flag.named", this.name, who, y, this.day);
    }

    /** The wind here, without gusts: a breath of air underground, more under the open sky, a storm on the ice mountain. */
    private static float air(Level level, BlockPos pos) {
        if (Blizzard.inside(level, pos)) return Blizzard.covered(level, pos.above(2)) ? 0.06F : 0.22F + 0.78F * Blizzard.strength(pos.getY());
        if (!level.canSeeSky(pos.above(2))) return 0.06F;
        return Math.min(1.0F, 0.34F + 0.22F * level.getRainLevel(1.0F) + 0.25F * level.getThunderLevel(1.0F) + 0.16F * Mth.clamp((pos.getY() - 90) / 120.0F, 0.0F, 1.0F));
    }

    static void blow(Level level, BlockPos pos, BlockState state, FlagBlockEntity flag) {
        long time = level.getGameTime();
        if (flag.force < 0.0F || (time + pos.asLong()) % 20L == 0L) flag.air = air(level, pos);
        float want = Math.min(1.0F, flag.air * (0.8F + 0.5F * Blizzard.gust(time, 0.0F)));
        if (flag.force < 0.0F) flag.force = want;
        flag.forceO = flag.force;
        flag.force += (want - flag.force) * 0.07F;
        flag.rippleO = flag.ripple;
        flag.ripple += 0.05F + 0.62F * flag.force;
        // a whole number of waves, so that nothing jumps
        if (flag.ripple > Mth.TWO_PI * 100.0F) {
            flag.ripple -= Mth.TWO_PI * 100.0F;
            flag.rippleO -= Mth.TWO_PI * 100.0F;
        }
        if (flag.force > 0.3F && level.getRandom().nextFloat() < 0.02F + 0.09F * flag.force)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 2.4, pos.getZ() + 0.5, Climb.FLAG_FLAP.get(), SoundSource.BLOCKS, 0.15F + 0.5F * flag.force, 0.85F + 0.3F * level.getRandom().nextFloat(), false);
    }

    /** Which way the cloth points. */
    public Vec3 downwind(float partial) {
        return Blizzard.wind(this.level.getGameTime(), partial);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.by = input.getStringOr("By", "");
        this.name = input.getStringOr("Name", "");
        this.day = input.getLongOr("Day", 1L);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("By", this.by);
        output.putString("Name", this.name);
        output.putLong("Day", this.day);
    }
}
