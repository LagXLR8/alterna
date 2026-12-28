package com.huwng.alterna.entity.raptor;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;

/** Normal walking, but it has to run through a turn instead of snapping round. */
class RaptorMoveControl extends MoveControl {
    RaptorMoveControl(EmberquillEntity mob) {
        super(mob);
    }

    @Override
    public void tick() {
        float before = this.mob.getYRot();
        super.tick();
        float turn = Mth.wrapDegrees(this.mob.getYRot() - before);
        if (Math.abs(turn) > 13.0F) this.mob.setYRot(before + Math.copySign(13.0F, turn));
    }
}
