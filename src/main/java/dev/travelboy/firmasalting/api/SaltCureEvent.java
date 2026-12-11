package dev.travelboy.firmasalting.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server side) for each food stack a Salting Tub is about to cure. The output
 * can be replaced; cancel it to leave that stack uncured (it then uses no salt).
 *
 * <p>KubeJS: {@code FirmaSaltingEvents.cured(e => ...)} (see the compat.kubejs package), or NativeEvents:
 * <pre>{@code
 * NativeEvents.onEvent('dev.travelboy.firmasalting.api.SaltCureEvent', e => {
 *   if (e.getInput().id == 'tfc:food/shellfish') e.setCanceled(true)
 * })
 * }</pre>
 */
public class SaltCureEvent extends Event implements ICancellableEvent {
    private final ServerLevel level;
    private final BlockPos pos;
    private final ItemStack input;
    private ItemStack output;

    public SaltCureEvent(ServerLevel level, BlockPos pos, ItemStack input, ItemStack output) {
        this.level = level;
        this.pos = pos;
        this.input = input;
        this.output = output;
    }

    public ServerLevel getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    /** A copy of the food as it went in (without the temporary Preserved trait). Changing it does nothing. */
    public ItemStack getInput() { return input; }
    /** What the stack becomes: by default the same food with the recipe's trait. */
    public ItemStack getOutput() { return output; }
    public void setOutput(ItemStack output) { this.output = output; }
}
