package dev.travelboy.firmasalting.api;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server side) when a player seals a Salting Tub that passed its checks (food
 * that can cure and enough salt). The cure time, in TFC calendar ticks, can be changed. Cancel it to refuse the seal;
 * {@link #setMessage} sets what the player is told.
 */
public class TubSealEvent extends Event implements ICancellableEvent {
    private final ServerLevel level;
    private final BlockPos pos;
    private final Player player;
    private long durationTicks;
    @Nullable private Component message;

    public TubSealEvent(ServerLevel level, BlockPos pos, Player player, long durationTicks) {
        this.level = level;
        this.pos = pos;
        this.player = player;
        this.durationTicks = durationTicks;
    }

    public ServerLevel getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    public Player getPlayer() { return player; }
    /** Cure time in TFC calendar ticks (by default 1000 per in-game hour). */
    public long getDurationTicks() { return durationTicks; }
    public void setDurationTicks(long ticks) { this.durationTicks = ticks; }
    @Nullable public Component getMessage() { return message; }
    public void setMessage(@Nullable Component message) { this.message = message; }
}
