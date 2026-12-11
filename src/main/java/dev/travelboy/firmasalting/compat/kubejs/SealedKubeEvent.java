package dev.travelboy.firmasalting.compat.kubejs;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import dev.travelboy.firmasalting.api.TubSealEvent;

/**
 * {@code FirmaSaltingEvents.sealed(e => ...)}:
 * <pre>{@code
 * FirmaSaltingEvents.sealed(e => {
 *   if (e.level.dimension == 'minecraft:the_nether') { e.setMessage('Too hot to cure meat here'); e.cancel() }
 *   e.setHours(e.hours * 2)
 * })
 * }</pre>
 */
public class SealedKubeEvent implements KubeEvent {
    private final TubSealEvent event;

    public SealedKubeEvent(TubSealEvent event) {
        this.event = event;
    }

    public Level getLevel() { return event.getLevel(); }
    public BlockPos getPos() { return event.getPos(); }
    public Player getPlayer() { return event.getPlayer(); }
    /** Cure time in in-game hours. */
    public double getHours() { return (double) event.getDurationTicks() / Calendars.get(event.getLevel()).getTicksInHour(); }
    public void setHours(double hours) { event.setDurationTicks(Math.max(0, Math.round(hours * Calendars.get(event.getLevel()).getTicksInHour()))); }
    public long getTicks() { return event.getDurationTicks(); }
    public void setTicks(long ticks) { event.setDurationTicks(Math.max(0, ticks)); }
    public void setMessage(String message) { event.setMessage(Component.literal(message)); }
}
