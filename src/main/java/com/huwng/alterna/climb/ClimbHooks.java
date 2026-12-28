package com.huwng.alterna.climb;

import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Filled in by the client: climbers are moved by their own game, like all players. */
public final class ClimbHooks {
    /** True if it has moved the player, so that walking and falling are off. */
    public static @Nullable Predicate<Player> instead;
    public static @Nullable Consumer<Player> after;

    private ClimbHooks() {
    }
}
