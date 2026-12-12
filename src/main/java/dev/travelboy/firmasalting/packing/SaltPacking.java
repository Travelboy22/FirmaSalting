package dev.travelboy.firmasalting.packing;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.IFood;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import dev.travelboy.firmasalting.FSConfig;
import dev.travelboy.firmasalting.registry.FSComponents;
import dev.travelboy.firmasalting.registry.FSTraits;

/**
 * Packing Salt-Cured food in a full Salt Barrel, and taking it out again.
 *
 * <p>In: the food's share of life left, {@code f} (0 to 1, at its rate outside the barrel), sets how long it keeps in
 * the barrel: {@code minYears + f * (maxYears - minYears)} TFC years (1 to 2 by default). The food gets the
 * Salt-Packed trait and a creation date that makes TFC show and apply exactly that.
 *
 * <p>Out: the trait comes off and the food keeps the share of its barrel time that was left, applied to the life it
 * had when it went in. Taken out at once, it is as it was; left in for the whole time, it is rotten.
 */
public final class SaltPacking {
    private SaltPacking() {}

    /** Salt-Cured, not rotten, decaying normally, and not packed already. */
    public static boolean canPack(ItemStack stack) {
        if (stack.isEmpty() || stack.has(FSComponents.PACKED.get()) || !FoodCapability.has(stack)) return false;
        if (!FoodCapability.hasTrait(stack, FSTraits.SALT_CURED) || FoodCapability.isRotten(stack)) return false;
        IFood food = FoodCapability.get(stack);
        return food != null && food.getCreationDate() >= 0 && food.getRottenDate() != Long.MAX_VALUE;
    }

    public static boolean isPacked(ItemStack stack) {
        return !stack.isEmpty() && stack.has(FSComponents.PACKED.get());
    }

    /** One TFC calendar year in game ticks (the unit food dates use), following TFC's day length and month length. */
    public static long yearTicks(ICalendar cal) {
        return cal.getCalendarTicksInYear() * cal.getTicksInHour() / ICalendar.CALENDAR_TICKS_IN_HOUR;
    }

    /** How long food with this share of life left keeps in the barrel, in game ticks. */
    public static long packedTicks(double share, ICalendar cal) {
        double min = FSConfig.get(FSConfig.BARREL_MIN_YEARS);
        double max = Math.max(min, FSConfig.get(FSConfig.BARREL_MAX_YEARS));
        return (long) ((min + Mth.clamp(share, 0, 1) * (max - min)) * yearTicks(cal));
    }

    /** A packed copy, or the stack itself if it cannot be packed. */
    public static ItemStack pack(ItemStack stack, Level level) {
        if (!canPack(stack)) return stack;
        ICalendar cal = Calendars.get(level);
        long now = cal.getTicks();
        IFood food = FoodCapability.get(stack);
        long created = food.getCreationDate(), rot = food.getRottenDate();
        long life = rot - created;
        long remaining = Math.max(0, rot - now);
        double share = life > 0 ? (double) remaining / life : 0;
        long packed = packedTicks(share, cal);

        ItemStack out = FoodCapability.applyTrait(stack.copy(), FSTraits.SALT_PACKED);
        setRotDate(out, now + packed);
        out.set(FSComponents.PACKED.get(), new PackedFood(now, packed, remaining));
        return out;
    }

    /** An unpacked copy, or the stack itself if it is not packed. */
    public static ItemStack unpack(ItemStack stack, Level level) {
        PackedFood data = stack.isEmpty() ? null : stack.get(FSComponents.PACKED.get());
        if (data == null) return stack;
        ItemStack out = stack.copy();
        out.remove(FSComponents.PACKED.get());
        if (!FoodCapability.has(out)) return out;
        out = FoodCapability.removeTrait(out, FSTraits.SALT_PACKED);
        long now = Calendars.get(level).getTicks();
        long left = data.packedAt() + data.packedTicks() - now;
        if (left <= 0 || data.packedTicks() <= 0) return FoodCapability.setRotten(out);
        long remaining = (long) ((double) data.remaining() * left / data.packedTicks());
        setRotDate(out, now + remaining);
        return out;
    }

    /**
     * Moves the creation date so the food rots at {@code rot}, keeping its traits and so its lifetime. TFC reads
     * negative creation dates as flags (never decays, rotten), so the date is never set below 0: in a world younger
     * than the food's own lifetime, food taken out of a barrel can come out a little fresher than the exact share.
     */
    private static void setRotDate(ItemStack stack, long rot) {
        IFood food = FoodCapability.get(stack);
        if (food == null) return;
        long life = food.getRottenDate() - food.getCreationDate();
        FoodCapability.setCreationDate(stack, Math.max(0, rot - life));
    }
}
