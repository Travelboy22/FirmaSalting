"""Writes data/firmasalting_showcase/function/build.mcfunction for the Firma Salting showcase world.

Usage: python -P tools/showcase_build.py <out.mcfunction> [x0 y0 z0]
x0, z0 is the north-west corner of the site and y0 the ground level players stand on.

The site is a small salting yard by the water: a limestone floor under a lean-to roof, a row of salting tubs in
different woods (one filled and ready to seal, one sealed that finishes its cure as soon as the world runs, one with
salt only, one empty), a second row of salt barrels (empty, half full, two full and ready for the cured food from
the sealed tub), a supply chest, a workbench, a TFC barrel and the field guide on a lectern, with signs.
"""
import json
import pathlib
import sys

out = pathlib.Path(sys.argv[1])
X0, Y0, Z0 = (int(v) for v in sys.argv[2:5]) if len(sys.argv) >= 5 else (0, 70, 0)

L = []


def c(cmd):
    L.append(cmd)


def P(x, y, z):
    return f"{X0 + x} {Y0 + y} {Z0 + z}"


def fill(x1, y1, z1, x2, y2, z2, block):
    c(f"fill {P(x1, y1, z1)} {P(x2, y2, z2)} {block}")


def snbt_json(text):
    j = json.dumps(text)
    return '"' + j.replace('\\', '\\\\').replace('"', '\\"') + '"'


def sign(x, z, lines):
    """A standing sign on the floor, text facing south (towards the visitor)."""
    msgs = ",".join(snbt_json(t) for t in (lines + ["", "", "", ""])[:4])
    c(f"setblock {P(x, 0, z)} tfc:wood/sign/oak[rotation=0]{{front_text:{{messages:[{msgs}]}}}}")


def items_nbt(slots):
    """slots: list of (slot, id, count)."""
    return "[" + ",".join(f'{{Slot:{s}b,id:"{i}",count:{n}}}' for s, i, n in slots) + "]"


def tub(x, z, wood, slots, sealed=False, salt_state=False):
    nbt = f"{{inventory:{{Size:7,Items:{items_nbt(slots)}}},sealed:{'1b' if sealed else '0b'},cured:0b,sealTick:0L,endTick:0L}}"
    state = f"[sealed={'true' if sealed else 'false'},salt={'true' if salt_state else 'false'}]"
    c(f"setblock {P(x, 0, z)} firmasalting:wood/salting_tub/{wood}{state}{nbt}")


def barrel(x, z, wood, salt):
    layers = 8 if salt >= 16 else min(7, salt * 8 // 16)
    c(f"setblock {P(x, 0, z)} firmasalting:wood/salt_barrel/{wood}[layers={layers},sealed=false]{{inventory:{{Size:9,Items:[]}},salt:{salt},sealed:0b}}")


# Site: a limestone podium x -1..15, z -1..8 under a lean-to, steps down on the south side.
# Players stand on y 0; the podium reaches down to y -6 so it meets the ground on a slope.
c("# Firma Salting showcase. Rebuild with /function firmasalting_showcase:build")
fill(-1, 0, -1, 15, 8, 8, "minecraft:air")
fill(5, -2, 9, 9, 8, 11, "minecraft:air")
# clearing old tubs and the lectern spills their contents: remove the dropped items
c(f"kill @e[type=minecraft:item,x={X0 - 2},y={Y0 - 2},z={Z0 - 2},dx=19,dy=12,dz=15]")
fill(-1, -6, -1, 15, -2, 8, "tfc:rock/bricks/limestone")
fill(-1, -1, -1, 15, -1, 8, "tfc:rock/smooth/limestone")
fill(0, -1, 0, 14, -1, 7, "tfc:rock/bricks/limestone")
# steps down from the middle of the south edge
for z, y in [(9, -1), (10, -2), (11, -3)]:
    fill(5, -6, z, 9, y - 1, z, "tfc:rock/bricks/limestone")
    fill(5, y, z, 9, y, z, "tfc:rock/bricks/limestone_stairs[facing=north]")

# Lean-to: oak log posts, lumber roof sloping south
for x in (0, 14):
    for z in (0, 6):
        fill(x, 0, z, x, 3 if z == 0 else 2, z, "tfc:wood/log/oak[axis=y]")
fill(0, 4, 0, 14, 4, 1, "tfc:wood/planks/oak_slab[type=bottom]")
fill(0, 3, 2, 14, 3, 4, "tfc:wood/planks/oak_slab[type=top]")
fill(0, 3, 5, 14, 3, 6, "tfc:wood/planks/oak_slab[type=bottom]")
fill(1, 3, 0, 13, 3, 0, "tfc:wood/planks/oak")

# The tubs, a row along the back wall
tub(2, 2, "oak", [(0, "tfc:food/cod", 16), (1, "tfc:food/salmon", 12), (2, "tfc:food/cod", 8), (6, "tfc:powder/salt", 32)], salt_state=True)
tub(4, 2, "spruce", [(0, "tfc:food/pork", 8), (1, "tfc:food/cod", 16), (2, "tfc:food/bluegill", 6), (6, "tfc:powder/salt", 32)],
    sealed=True, salt_state=True)
tub(6, 2, "douglas_fir", [(6, "tfc:powder/salt", 16)], salt_state=True)
tub(8, 2, "chestnut", [])
tub(10, 2, "ash", [(0, "tfc:food/lake_trout", 10), (1, "tfc:food/rainbow_trout", 10), (6, "tfc:powder/salt", 20)], salt_state=True)

# Salt barrels, a second row in front of the tubs, at odd x so the tubs stay reachable between them
barrel(3, 4, "oak", 0)
barrel(5, 4, "spruce", 8)
barrel(7, 4, "birch", 16)
barrel(9, 4, "pine", 16)

# Workbench, barrel and chest along the side
c(f"setblock {P(12, 0, 2)} tfc:wood/workbench/oak")
c(f"setblock {P(12, 0, 3)} tfc:wood/barrel/oak")
chest = [(0, "tfc:food/cod", 32), (1, "tfc:food/salmon", 32), (2, "tfc:food/pork", 16), (3, "tfc:food/beef", 16),
         (4, "tfc:food/venison", 16), (5, "tfc:food/bluegill", 16), (9, "tfc:powder/salt", 64), (10, "tfc:powder/salt", 64),
         (11, "tfc:powder/salt", 64), (18, "tfc:wood/lumber/oak", 32), (19, "tfc:wood/lumber/spruce", 32),
         (20, "tfc:wood/lumber/birch", 32), (21, "firmasalting:wood/salting_tub/birch", 2),
         (22, "firmasalting:wood/salting_tub/pine", 2), (23, "firmasalting:wood/salt_barrel/birch", 2),
         (24, "firmasalting:wood/salt_barrel/pine", 2)]
c(f"setblock {P(12, 0, 4)} minecraft:air")
c(f"setblock {P(12, 0, 4)} tfc:wood/chest/oak[facing=west]{{Items:{items_nbt(chest)}}}")

# Field guide on a lectern
book = 'patchouli:guide_book",count:1,components:{"patchouli:book":"tfc:field_guide"}'
c(f'setblock {P(1, 0, 5)} minecraft:lectern[facing=south,has_book=true]{{Book:{{id:"{book}}}}}')

# Signs behind the tubs, facing the visitor
sign(2, 1, ["Salting Tub", "Fish and salt,", "ready to seal"])
sign(4, 1, ["Sealed and", "cured.", "Open it to take", "the food out"])
sign(6, 1, ["Salt only.", "Add raw fish", "or meat, seal,", "wait two days"])
sign(8, 1, ["An empty tub"])
sign(10, 1, ["Lake fish,", "ready to seal"])
sign(3, 3, ["Salt Barrel", "Use salt on it", "to fill it"])
sign(5, 3, ["Half full.", "16 salt fills", "a barrel"])
sign(7, 3, ["Full. Put in", "Salt-Cured food", "and Seal: it keeps", "1 to 2 years"])
sign(9, 3, ["Full. Try the", "cured food from", "the spruce tub,", "then Seal"])

c(f"setworldspawn {P(7, 0, 6)}")
c(f"tp @a {P(7, 0, 6)} 180 15")

out.parent.mkdir(parents=True, exist_ok=True)
out.write_text("\n".join(L) + "\n", encoding="utf-8")
print(f"wrote {len(L)} commands to {out}")
