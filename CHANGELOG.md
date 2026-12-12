# Firma Salting 1.1.0 (NeoForge 1.21.1)

## New

- **Salt Barrel** (`firmasalting:wood/salt_barrel/<wood>`), one for every wood that has a tub. Crafted from seven lumber and one salt (`L L`, `LSL`, `LLL`). Fill it with salt like a composter (16 salt, shown in 8 layers; sneak to pour in a whole stack). Once full it opens as a 9-slot inventory for Salt-Cured food, with a Seal / Open button (sneak-use with an empty hand also seals and opens it).
- Only while the barrel is sealed does its food get the **Salt-Packed** trait (`firmasalting:salt_packed`) and keep 1 to 2 TFC years, by its share of life left when sealed. Opened, the food spoils at its Salt-Cured rate again, keeping the share of its life it had left. The salt is never used up.
- Hoppers and pipes can fill a barrel with salt, put cured food into an open full one and take food out of an open one; a sealed barrel refuses them. Comparator output 0 to 8 for the salt, 9 to 15 for the food in a full barrel.
- Server config section `barrel`: `saltToFill`, `minYears`, `maxYears`.
- Field guide page for the Salt Barrel.

## Compatibility

- Tested with Firmalife 3.0.16: smoking brined Salt-Cured food, salt-curing smoked meat and cellar food shelves all work, and the traits stack.

# Firma Salting 1.0.1 (NeoForge 1.21.1)

## Fixed

- The tub no longer takes items that are in the curable tag but have no TFC food data, such as vanilla raw cod. Before, they could be sealed in, used up salt and came out unchanged. Salt curing recipes now only match TFC food.

# Firma Salting 1.0.0 (NeoForge 1.21.1)

First release.

## New

- **Salting Tub** (`firmasalting:wood/salting_tub/<wood>`), one for each of TFC's 20 woods, plus the 14 ArborFirmaCraft woods and Beneath's crimson and warped when those mods are installed. Crafted from five lumber of one wood (`L L` over `LLL`). Six food slots, one salt slot, a Seal / Open button; sneak-use with an empty hand also seals and opens it.
- **Salt-Cured food trait** (`firmasalting:salt_cured`), registered in TFC's food trait registry. Decay modifier 0.25 (TFC's Salted is 0.5). Replaces TFC's Salted trait.
- Curing is timed on TFC's calendar (default 48 in-game hours), so unloaded, slept or skipped time counts. Food in a sealed tub has TFC's Preserved trait until the tub is opened. Salt is used when the cure finishes: one per two items, rounded up per stack. Opening early cancels the cure and keeps the salt. Rotten food is skipped and uses no salt.
- Hoppers and pipes can fill an open tub and take out cured food; a sealed tub refuses them. Comparator output 0 to 3 (empty, food, curing, cured).
- TFC field guide category "Salting" with entries for the tub and for Salt-Cured food.

## For modpack makers

- Recipe type `firmasalting:salt_curing` with `ingredient`, optional `salt` (default `#firmasalting:curing_salt`), `items_per_salt` (default 2), `duration` in hours (default 48) and `trait` (default `firmasalting:salt_cured`, any TFC food trait). Default recipe `firmasalting:salt_curing/meat_and_fish` takes `#firmasalting:curable` (default `#c:foods/raw_meat`, which in TFC includes every raw fish), not rotten and not already Salt-Cured.
- Tags: `#firmasalting:curable`, `#firmasalting:curing_salt`, `#firmasalting:salting_tubs` (item and block).
- TFC data: `firmasalting:tfc/item_size/salting_tub` (very large, very heavy).
- Overrides TFC's `tfc:crafting/salting` with the same recipe plus `tfc:lacks_trait firmasalting:salt_cured`, so Salt-Cured food cannot also be Salted.
- Server config `firmasalting-server.toml`: `trait.saltCuredModifier`, `trait.replaceSalted`, `tub.preserveWhileSealed`, `tub.durationMultiplier`, `tub.saltMultiplier`, `tub.checkInterval`, `tub.automation`.
- Java events on the NeoForge bus: `SaltCureEvent` (change the output or cancel per stack) and `TubSealEvent` (change the cure time or refuse the seal).
- KubeJS 2101.7 (optional): recipe schema `event.recipes.firmasalting.salt_curing(ingredient, salt?, itemsPerSalt?, duration?, trait?)`, events `FirmaSaltingEvents.cured` and `FirmaSaltingEvents.sealed`, binding `FirmaSalting` (`isSaltCured`, `saltCure`, `modifier`).

## Requirements

TerraFirmaCraft 4.2.16 or newer and Patchouli. NeoForge 21.1 for Minecraft 1.21.1 only (TFC 4.2 has no 1.20.1 version).
