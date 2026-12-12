package dev.travelboy.firmasalting;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config ({@code <world>/serverconfig/firmasalting-server.toml}). Read live: a changed value applies from
 * the next tub check, and the trait strength applies to every Salt-Cured food at once (TFC reads trait modifiers
 * whenever it works out a food's decay).
 */
public final class FSConfig {
    public static final ModConfigSpec SERVER_SPEC;

    public static final ModConfigSpec.DoubleValue SALT_CURED_MODIFIER;
    public static final ModConfigSpec.BooleanValue REPLACE_SALTED;
    public static final ModConfigSpec.BooleanValue PRESERVE_WHILE_SEALED;
    public static final ModConfigSpec.DoubleValue DURATION_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SALT_MULTIPLIER;
    public static final ModConfigSpec.IntValue CHECK_INTERVAL;
    public static final ModConfigSpec.BooleanValue AUTOMATION;
    public static final ModConfigSpec.IntValue BARREL_SALT;
    public static final ModConfigSpec.DoubleValue BARREL_MIN_YEARS;
    public static final ModConfigSpec.DoubleValue BARREL_MAX_YEARS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("The Salt-Cured food trait").push("trait");
        SALT_CURED_MODIFIER = b.comment("Decay modifier of the Salt-Cured trait. TFC multiplies a food's decay rate by this: 1.0 is no change, lower lasts longer. TFC's own Salted is 0.5 and Preserved is 0.5. Default 0.25. Range 0.0 to 1.0.")
            .defineInRange("saltCuredModifier", 0.25, 0.0, 1.0);
        REPLACE_SALTED = b.comment("Curing removes TFC's Salted trait from the food, so the two never stack. Default true.")
            .define("replaceSalted", true);
        b.pop();

        b.comment("The Salting Tub").push("tub");
        PRESERVE_WHILE_SEALED = b.comment("Food in a sealed tub has TFC's Preserved trait (like a sealed barrel or vessel) until the tub is opened. Default true.")
            .define("preserveWhileSealed", true);
        DURATION_MULTIPLIER = b.comment("Multiplies every curing recipe's duration. Default 1.0. Range 0.01 to 100.0.")
            .defineInRange("durationMultiplier", 1.0, 0.01, 100.0);
        SALT_MULTIPLIER = b.comment("Multiplies the salt every curing recipe needs (rounded up, at least 1 per stack). Default 1.0. Range 0.01 to 100.0.")
            .defineInRange("saltMultiplier", 1.0, 0.01, 100.0);
        CHECK_INTERVAL = b.comment("How often a sealed tub checks whether its cure is done, in ticks. Curing is measured on TFC's calendar, so this only changes how soon a finished cure shows. Default 20. Range 1 to 1200.")
            .defineInRange("checkInterval", 20, 1, 1200);
        AUTOMATION = b.comment("Hoppers and pipes can put food and salt into an open tub and take cured food out. A sealed tub always refuses them. Default true.")
            .define("automation", true);
        b.pop();

        b.comment("The Salt Barrel").push("barrel");
        BARREL_SALT = b.comment("Salt it takes to fill a Salt Barrel (it fills in 8 visible layers). Only a full barrel takes food. Default 16. Range 1 to 256.")
            .defineInRange("saltToFill", 16, 1, 256);
        BARREL_MIN_YEARS = b.comment("TFC years Salt-Cured food keeps in a full Salt Barrel when it is just about to spoil as it goes in. Default 1.0. Range 0.0 to 100.0.")
            .defineInRange("minYears", 1.0, 0.0, 100.0);
        BARREL_MAX_YEARS = b.comment("TFC years freshly Salt-Cured food keeps in a full Salt Barrel. Food in between gets a time in between, by its share of life left. Default 2.0. Range 0.0 to 100.0.")
            .defineInRange("maxYears", 2.0, 0.0, 100.0);
        b.pop();

        SERVER_SPEC = b.build();
    }

    /** The config value, or its default before the server config is loaded (for example on a client in the menu). */
    public static double saltCuredModifier() {
        return SERVER_SPEC.isLoaded() ? SALT_CURED_MODIFIER.get() : SALT_CURED_MODIFIER.getDefault();
    }

    public static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SERVER_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private FSConfig() {}
}
