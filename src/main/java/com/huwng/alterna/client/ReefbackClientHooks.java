package com.huwng.alterna.client;

import com.huwng.alterna.entity.ReefbackEntity;
import com.huwng.alterna.entity.ReefbackPart;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Client-only helpers for the Reefback (never loaded on a dedicated server). */
public final class ReefbackClientHooks {
    private ReefbackClientHooks() {}

    /**
     * The local player standing on the Reefback's shell rides along when it moves (players move
     * themselves, so this has to happen on their own client).
     */
    public static void carryLocalPlayer(ReefbackEntity reef, ReefbackPart[] shells) {
        Player p = Minecraft.getInstance().player;
        if (p == null || p.isSpectator() || p.isPassenger() || p.level() != reef.level()) return;
        AABB bb = p.getBoundingBox();
        for (ReefbackPart s : shells) {
            double dx = s.getX() - s.xo, dy = s.getY() - s.yo, dz = s.getZ() - s.zo;
            AABB top = s.getBoundingBox();
            // compare against where the shell top was before this tick's move
            double was = top.maxY - dy;
            if (bb.maxX > top.minX - dx && bb.minX < top.maxX - dx && bb.maxZ > top.minZ - dz && bb.minZ < top.maxZ - dz
                    && bb.minY >= was - 0.3 && bb.minY <= was + 0.6) {
                if (dx * dx + dy * dy + dz * dz > 1.0E-8) p.setPos(p.getX() + dx, p.getY() + Math.max(dy, top.maxY - bb.minY > 0 ? top.maxY - bb.minY : dy), p.getZ() + dz);
                return;
            }
        }
    }
}
