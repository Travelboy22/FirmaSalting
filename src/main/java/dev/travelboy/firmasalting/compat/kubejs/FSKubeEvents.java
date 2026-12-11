package dev.travelboy.firmasalting.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;

import dev.travelboy.firmasalting.api.SaltCureEvent;
import dev.travelboy.firmasalting.api.TubSealEvent;

/**
 * The {@code FirmaSaltingEvents} group (server scripts), forwarded from the NeoForge events:
 * <ul>
 *   <li>{@code FirmaSaltingEvents.cured(e => ...)}: one food stack is about to be cured; {@code e.output} can be
 *       replaced with {@code e.setOutput(item)}, {@code e.cancel()} leaves it uncured.</li>
 *   <li>{@code FirmaSaltingEvents.sealed(e => ...)}: a player seals a tub; {@code e.setHours(n)} changes the cure
 *       time, {@code e.setMessage('...')} then {@code e.cancel()} refuses it.</li>
 * </ul>
 */
public final class FSKubeEvents {
    public static final EventGroup GROUP = EventGroup.of("FirmaSaltingEvents");
    public static final EventHandler CURED = GROUP.server("cured", () -> CuredKubeEvent.class).hasResult();
    public static final EventHandler SEALED = GROUP.server("sealed", () -> SealedKubeEvent.class).hasResult();

    private FSKubeEvents() {}

    static void onCured(SaltCureEvent e) {
        if (!CURED.hasListeners()) return;
        EventResult r = CURED.post(ScriptType.SERVER, new CuredKubeEvent(e));
        if (r.interruptFalse()) e.setCanceled(true);
    }

    static void onSealed(TubSealEvent e) {
        if (!SEALED.hasListeners()) return;
        EventResult r = SEALED.post(ScriptType.SERVER, new SealedKubeEvent(e));
        if (r.interruptFalse()) e.setCanceled(true);
    }
}
