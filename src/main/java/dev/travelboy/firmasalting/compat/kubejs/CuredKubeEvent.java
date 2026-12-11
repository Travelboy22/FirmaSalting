package dev.travelboy.firmasalting.compat.kubejs;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import dev.travelboy.firmasalting.api.SaltCureEvent;

/**
 * {@code FirmaSaltingEvents.cured(e => ...)}:
 * <pre>{@code
 * FirmaSaltingEvents.cured(e => {
 *   if (e.input.id == 'tfc:food/shellfish') e.cancel()          // shellfish does not salt-cure in this pack
 * })
 * }</pre>
 */
public class CuredKubeEvent implements KubeEvent {
    private final SaltCureEvent event;

    public CuredKubeEvent(SaltCureEvent event) {
        this.event = event;
    }

    public Level getLevel() { return event.getLevel(); }
    public BlockPos getPos() { return event.getPos(); }
    public ItemStack getInput() { return event.getInput(); }
    public ItemStack getOutput() { return event.getOutput(); }
    public void setOutput(ItemStack output) { event.setOutput(output); }
}
