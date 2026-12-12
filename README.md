# Firma Salting

Dry-salt curing for TerraFirmaCraft on NeoForge 1.21.1.

Pack raw meat and fish in salt in a wooden Salting Tub, seal it, and after two in-game days the food comes out **Salt-Cured**. Salt-Cured food spoils at a quarter of the normal rate, slower than food that was only Salted in a crafting grid. It is the salt fish and salt pork of the ancient world: food put by in autumn to last the winter.

For the long haul, pack Salt-Cured food in a full **Salt Barrel**, where it keeps for one to two years, as ships and armies kept their salt meat.

## How it works

1. Craft a **Salting Tub** from five lumber of one wood (`L L` over `LLL`). Every TFC wood has its own tub, and so do the ArborFirmaCraft and Beneath woods when those mods are installed.
2. Use the tub to open it. Put raw meat or fish in the six food slots and salt (`tfc:powder/salt`) in the salt slot. The tub shows how much salt it needs (one per two pieces of food, rounded up per stack) and how long the cure takes.
3. Press **Seal**, or sneak-use the tub with an empty hand. The lid goes on. While sealed, the food has TFC's Preserved trait, as in a sealed barrel, and nothing can be put in or taken out.
4. After 48 in-game hours on TFC's calendar the food gains the Salt-Cured trait and the salt is used up. Time while the chunk is unloaded, slept through or skipped with commands counts in full.
5. Open the tub (Open button, or sneak-use again) and take the food out. The Preserved trait comes off.

Opening the tub before the cure is done cancels it: no salt is used, and the food comes out as it went in. Rotten food never cures and uses no salt.

## The Salt Barrel

1. Craft a **Salt Barrel** from seven lumber of one wood and one salt (`L L`, `LSL`, `LLL`). Every wood that has a tub has a barrel.
2. Fill it like a composter: use salt on it to pour one in, or sneak-use to pour in the whole stack. It takes 16 salt (configurable); the salt rises in 8 layers. Using it before it is full shows how much salt it has.
3. Once full, use it to open it: nine slots that take only **Salt-Cured** food that is not rotten. Open, it is only storage.
4. Press **Seal**, or sneak-use the barrel with an empty hand, like TFC's barrel. The lid goes on and nothing can go in or out. Only now does the food get the **Salt-Packed** trait and keep 1 to 2 TFC years: 2 when freshly cured, 1 when about to spoil, in between by its share of life left. A TFC year follows TFC's month length and day length.
5. Open the barrel (Open button, or sneak-use again) to take food out. Opening, or breaking the barrel, takes Salt-Packed off every stack: the food spoils at its Salt-Cured rate again, keeping the share of its life it had left. Opened at once, it is as it was; left sealed for its whole time, it is rotten.

The salt is never used up. Breaking the barrel drops the salt, the food (unpacked) and the barrel.

## The Salt-Cured trait

- Id `firmasalting:salt_cured`, registered in TFC's food trait registry, so TFC handles it like its own traits: it shows in the food tooltip, it is part of TFC's decay maths, and only food with the same traits stacks.
- Decay modifier 0.25 by default (TFC's Salted is 0.5, Preserved 0.5). Configurable.
- Curing removes TFC's Salted trait (configurable), so the two never stack. Salt-Cured food cannot be salted in a crafting grid (see "TFC recipe override" below).
- The trait stays through cooking (TFC's cooking recipes copy the food's traits), and stacks with other ways of keeping food such as sealed vessels.

## Blocks and items

| Block | Id | Notes |
|---|---|---|
| Salting Tub (one per wood) | `firmasalting:wood/salting_tub/<wood>` | Very large, very heavy (TFC size). Breaks with an axe. Drops its contents when broken. |
| Salt Barrel (one per wood) | `firmasalting:wood/salt_barrel/<wood>` | Very large, very heavy. Breaks with an axe. Drops its salt and food when broken. |

There are no other items: curing only adds a trait to TFC's own food.

Hoppers and pipes can put food and salt into an open tub and take out cured food (configurable). A sealed tub refuses them. Comparators read 0 for an empty tub, 1 with food in it, 2 while curing and 3 when cured.

Hoppers and pipes can fill a Salt Barrel with salt, put Salt-Cured food into a full open one and take food out of an open one. A sealed barrel refuses them. Comparators read the salt layers (0 to 8), then 9 to 15 as a full barrel fills with food.

## Field guide

The mod adds a **Salting** category to TFC's field guide with pages on the tub, the barrel and Salt-Cured food.

## For modpack makers

### Server config (`<world>/serverconfig/firmasalting-server.toml`)

| Option | Default | Range | What it does |
|---|---|---|---|
| `trait.saltCuredModifier` | 0.25 | 0.0 to 1.0 | Decay modifier of Salt-Cured. Lower lasts longer. Applies to all Salt-Cured food at once. |
| `trait.replaceSalted` | true | | Curing removes TFC's Salted trait. |
| `tub.preserveWhileSealed` | true | | Food in a sealed tub has TFC's Preserved trait. |
| `tub.durationMultiplier` | 1.0 | 0.01 to 100.0 | Multiplies every curing recipe's duration. |
| `tub.saltMultiplier` | 1.0 | 0.01 to 100.0 | Multiplies the salt every curing recipe needs (rounded up, at least 1 per stack). |
| `tub.checkInterval` | 20 | 1 to 1200 | Ticks between a sealed tub's checks. Curing is timed on TFC's calendar, so this only changes how soon a finished cure shows. |
| `tub.automation` | true | | Hoppers and pipes can use an open tub and a barrel. |
| `barrel.saltToFill` | 16 | 1 to 256 | Salt that fills a Salt Barrel. |
| `barrel.minYears` | 1.0 | 0.0 to 100.0 | TFC years food about to spoil keeps in a full barrel. |
| `barrel.maxYears` | 2.0 | 0.0 to 100.0 | TFC years freshly cured food keeps in a full barrel. |

### Recipes: `firmasalting:salt_curing`

What can be cured, with what salt, how much and how long, is data. The default recipe is `data/firmasalting/recipe/salt_curing/meat_and_fish.json`:

```json
{
  "type": "firmasalting:salt_curing",
  "ingredient": {
    "type": "tfc:and",
    "children": [
      {"tag": "firmasalting:curable"},
      {"type": "tfc:not_rotten"},
      {"type": "tfc:lacks_trait", "trait": "firmasalting:salt_cured"}
    ]
  },
  "salt": {"tag": "firmasalting:curing_salt"},
  "items_per_salt": 2,
  "duration": 48,
  "trait": "firmasalting:salt_cured"
}
```

- `ingredient`: any ingredient. TFC's ingredient types (`tfc:and`, `tfc:not_rotten`, `tfc:lacks_trait`, `tfc:has_trait`) work. Keep `tfc:lacks_trait` for the recipe's own trait, or cured food can go back in.
- `salt` (optional, default the tag `firmasalting:curing_salt`): what the salt slot takes for this recipe.
- `items_per_salt` (optional, default 2): one salt per this many food items.
- `duration` (optional, default 48): in-game hours on TFC's calendar. The tub takes the longest duration among its stacks.
- `trait` (optional, default `firmasalting:salt_cured`): any TFC food trait, so a recipe can give, say, `tfc:salted` instead.

The first recipe whose ingredient matches a stack is used for it. Only stacks with a recipe fit in the food slots.

### Tags

| Tag | Default | Used for |
|---|---|---|
| `#firmasalting:curable` (item) | `#c:foods/raw_meat` (TFC puts every raw fish in it too) | The default curing recipe. |
| `#firmasalting:curing_salt` (item) | `tfc:powder/salt` | The default salt, the barrel's salt and its recipe. |
| `#firmasalting:salting_tubs` (item and block) | every tub | TFC item size, axe mining. |
| `#firmasalting:salt_barrels` (item and block) | every barrel | TFC item size, axe mining. |

### TFC data

- `data/firmasalting/tfc/item_size/salting_tub.json` and `salt_barrel.json`: tubs and barrels are very large and very heavy.
- Food in a sealed barrel carries the trait `firmasalting:salt_packed` (a marker, modifier 1.0) and the item component `firmasalting:packed` (when it went in, how long it keeps, how long it had left), which the barrel uses to give it back its normal life.
- **TFC recipe override:** `data/tfc/recipe/crafting/salting.json` replaces TFC's crafting-grid salting recipe with the same recipe plus `"tfc:lacks_trait": "firmasalting:salt_cured"`, so Salt-Cured food cannot also be Salted. A pack that edits TFC's salting recipe should keep that condition.

### Java events (NeoForge event bus, server side)

- `dev.travelboy.firmasalting.api.SaltCureEvent`: one food stack is about to be cured. `getInput()`, `getOutput()`, `setOutput(stack)`, cancel to leave it uncured (it then uses no salt).
- `dev.travelboy.firmasalting.api.TubSealEvent`: a player seals a tub that passed its checks. `getDurationTicks()` / `setDurationTicks(ticks)` (TFC calendar ticks), `setMessage(component)`, cancel to refuse.

### KubeJS (optional)

KubeJS is never required. With KubeJS 2101.7 installed:

```js
// server_scripts/salting.js
ServerEvents.recipes(event => {
  // ingredient, salt?, itemsPerSalt?, duration?, trait?
  event.recipes.firmasalting.salt_curing('tfc:food/cooked_cod')
  event.recipes.firmasalting.salt_curing('#c:foods/raw_fish', '#firmasalting:curing_salt', 3, 72)
  event.remove({ type: 'firmasalting:salt_curing' })
})

FirmaSaltingEvents.cured(e => {
  if (e.input.id == 'tfc:food/shellfish') e.cancel()        // leave this stack uncured
})

FirmaSaltingEvents.sealed(e => {
  if (e.level.dimension == 'minecraft:the_nether') { e.setMessage('Too hot to cure meat here'); e.cancel() }
  e.setHours(e.hours * 2)                                     // or e.setTicks(n)
})

// Binding
FirmaSalting.isSaltCured(item)   // true if the food has Salt-Cured
FirmaSalting.saltCure(item)      // a copy with Salt-Cured added (and Salted removed if replaceSalted is on)
FirmaSalting.modifier()          // the current Salt-Cured decay modifier
```

Without KubeJS the same hooks are there as the Java events above, which KubeJS can also reach through `NativeEvents`.

## Compatibility

- **TerraFirmaCraft 4.2.16 or newer** (required).
- **Patchouli** (needed by TFC for the field guide).
- **ArborFirmaCraft** and **Beneath**: their woods get tubs and barrels when installed.
- **Firmalife** (tested with 3.0.16): Salt-Cured food that is also Brined can be smoked, and Smoked raw meat can be salt-cured; cellar food shelves add their trait to Salt-Cured food. All these traits stack, and the barrel keeps them.

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1 |
| Required | TerraFirmaCraft 4.2.16+, Patchouli |
| Optional | KubeJS 2101.7, ArborFirmaCraft, Beneath |

## Building from source

```
gradlew build              # the mod jar in build/libs
gradlew runClient          # dev client (-PwithKubeJS adds KubeJS, -PwithAddons adds ArborFirmaCraft and Beneath)
gradlew runGameTestServer  # the GameTests (dev only, never in the jar)
```

The per-wood files (blockstates, models, recipes, loot tables, tags, lang) are written by `tools/generate_assets.py`; textures by `tools/generate_textures.py`; the logo by `tools/draw_logo.py`.

## Branches

- `1.21.1`: NeoForge 1.21.1. This is the only branch: TerraFirmaCraft 4.2, which this mod is built on, exists only for 1.21.1.

## License and credit

MIT. Made by Travelboy22.
