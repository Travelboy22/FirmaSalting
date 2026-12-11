package dev.travelboy.firmasalting.recipe;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTrait;
import net.dries007.tfc.common.component.food.FoodTraits;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import dev.travelboy.firmasalting.FSConfig;
import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.registry.FSRecipes;
import dev.travelboy.firmasalting.registry.FSTraits;

/**
 * A dry-salt cure, done in a Salting Tub. JSON ({@code data/<ns>/recipe/...}):
 * <pre>{@code
 * {
 *   "type": "firmasalting:salt_curing",
 *   "ingredient": { ... any ingredient, TFC's "tfc:and" / "tfc:not_rotten" / "tfc:lacks_trait" types work ... },
 *   "salt": { "tag": "firmasalting:curing_salt" },   // optional, this is the default
 *   "items_per_salt": 2,                            // optional, default 2: one salt per this many food items
 *   "duration": 48,                                 // optional, default 48: in-game hours on TFC's calendar
 *   "trait": "firmasalting:salt_cured"              // optional, default firmasalting:salt_cured: any TFC food trait
 * }
 * }</pre>
 * The food keeps its item and everything else about it; it only gains the trait (and loses TFC's Salted trait when
 * {@code replaceSalted} is on). The first recipe whose ingredient matches a stack is used for it.
 */
public record SaltCuringRecipe(Ingredient ingredient, Ingredient salt, int itemsPerSalt, int duration, Holder<FoodTrait> trait)
    implements Recipe<SingleRecipeInput> {

    public static final int DEFAULT_ITEMS_PER_SALT = 2;
    public static final int DEFAULT_DURATION = 48;
    public static final TagKey<net.minecraft.world.item.Item> DEFAULT_SALT_TAG = TagKey.create(Registries.ITEM, FirmaSalting.id("curing_salt"));

    public static final MapCodec<SaltCuringRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(SaltCuringRecipe::ingredient),
        Ingredient.CODEC_NONEMPTY.optionalFieldOf("salt").forGetter(r -> Optional.of(r.salt())),
        Codec.intRange(1, 4096).optionalFieldOf("items_per_salt", DEFAULT_ITEMS_PER_SALT).forGetter(SaltCuringRecipe::itemsPerSalt),
        Codec.intRange(0, 1_000_000).optionalFieldOf("duration", DEFAULT_DURATION).forGetter(SaltCuringRecipe::duration),
        FoodTrait.CODEC.optionalFieldOf("trait").forGetter(r -> Optional.of(r.trait()))
    ).apply(i, (ing, salt, per, dur, trait) -> new SaltCuringRecipe(ing,
        salt.orElseGet(() -> Ingredient.of(DEFAULT_SALT_TAG)), per, dur, trait.orElse(FSTraits.SALT_CURED))));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaltCuringRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, SaltCuringRecipe::ingredient,
        Ingredient.CONTENTS_STREAM_CODEC, SaltCuringRecipe::salt,
        ByteBufCodecs.VAR_INT, SaltCuringRecipe::itemsPerSalt,
        ByteBufCodecs.VAR_INT, SaltCuringRecipe::duration,
        FoodTrait.STREAM_CODEC, SaltCuringRecipe::trait,
        SaltCuringRecipe::new);

    /** The first salt curing recipe for this stack, if any. */
    public static Optional<RecipeHolder<SaltCuringRecipe>> find(Level level, ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        return level.getRecipeManager().getRecipeFor(FSRecipes.SALT_CURING.get(), new SingleRecipeInput(stack), level);
    }

    /** Salt this many items need, with the server config's salt multiplier: rounded up, at least 1. */
    public int saltFor(int count) {
        double raw = (double) count / itemsPerSalt * FSConfig.get(FSConfig.SALT_MULTIPLIER);
        return Math.max(1, (int) Math.ceil(raw - 1e-9));
    }

    /** Cure time in hours, with the server config's duration multiplier. */
    public double hours() {
        return duration * FSConfig.get(FSConfig.DURATION_MULTIPLIER);
    }

    /** A cured copy of the stack: the trait added and, if configured, TFC's Salted removed. The input is untouched. */
    public ItemStack cure(ItemStack input) {
        ItemStack out = input.copy();
        if (FSConfig.get(FSConfig.REPLACE_SALTED)) out = FoodCapability.removeTrait(out, FoodTraits.SALTED);
        return FoodCapability.applyTrait(out, trait);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        // Only TFC food can carry a trait: a tagged item without food data (vanilla meat in a TFC world) is not curable.
        return FoodCapability.has(input.item()) && ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return cure(input.item());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FSRecipes.SALT_CURING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return FSRecipes.SALT_CURING.get();
    }

    public static final class Serializer implements RecipeSerializer<SaltCuringRecipe> {
        @Override
        public MapCodec<SaltCuringRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SaltCuringRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
