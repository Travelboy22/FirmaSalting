"""Writes the per-wood JSON files (blockstates, models, recipes, loot tables, tags, item size, lang) of Firma Salting.
Run from the repo root: python -P tools/generate_assets.py. Hand-written files (curing recipe, field guide, TFC's
salting override, textures) are not touched."""
import json
import os

R = os.path.join("src", "main", "resources")
MOD = "firmasalting"

TFC = ["acacia", "ash", "aspen", "birch", "blackwood", "chestnut", "douglas_fir", "hickory", "kapok", "mangrove",
       "maple", "oak", "palm", "pine", "rosewood", "sequoia", "spruce", "sycamore", "white_cedar", "willow"]
AFC = ["araucaria", "baobab", "beech", "cypress", "eucalyptus", "fig", "ginkgo", "hevea", "ipe", "ironwood", "mahoe",
       "mahogany", "teak", "tualang"]
WOODS = [("tfc", w) for w in TFC] + [("afc", w) for w in AFC] + [("beneath", "crimson"), ("beneath", "warped")]


def write(path, data):
    p = os.path.join(R, *path.split("/"))
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def cond(mod):
    return {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": mod}]} if mod != "tfc" else {}


def faces(tex, only=None, cull=None):
    out = {}
    for d in ["north", "south", "east", "west", "up", "down"]:
        if only and d not in only:
            continue
        out[d] = {"texture": tex}
    return out


def box(frm, to, tex, only=None):
    return {"from": frm, "to": to, "faces": faces(tex, only)}


# ------------------------------------------------------------------ template models
BASE = [
    box([1, 0, 1], [15, 1, 15], "#planks"),
    box([1, 1, 1], [15, 10, 2], "#planks"),
    box([1, 1, 14], [15, 10, 15], "#planks"),
    box([1, 1, 2], [2, 10, 14], "#planks"),
    box([14, 1, 2], [15, 10, 14], "#planks"),
]
# two withy bands around the outside, each as four strips so nothing covers the inside of the tub
for y0 in (2, 7):
    y1 = y0 + 1
    BASE += [
        box([0.5, y0, 0.5], [15.5, y1, 1], "#band", ["north", "up", "down", "east", "west"]),
        box([0.5, y0, 15], [15.5, y1, 15.5], "#band", ["south", "up", "down", "east", "west"]),
        box([0.5, y0, 1], [1, y1, 15], "#band", ["west", "up", "down"]),
        box([15, y0, 1], [15.5, y1, 15], "#band", ["east", "up", "down"]),
    ]
SALT = [box([2, 1, 2], [14, 8, 14], "#salt", ["up"])]
LID = [box([1.5, 10, 1.5], [14.5, 11, 14.5], "#planks"), box([7, 11, 5], [9, 12.5, 11], "#planks")]

write(f"assets/{MOD}/models/block/salting_tub_base.json", {
    "parent": "block/block", "ambientocclusion": False,
    "textures": {"particle": "#planks", "band": f"{MOD}:block/tub_band"}, "elements": BASE})
write(f"assets/{MOD}/models/block/salting_tub_salt.json", {
    "ambientocclusion": False, "textures": {"particle": f"{MOD}:block/salt_layer", "salt": f"{MOD}:block/salt_layer"},
    "elements": SALT})
write(f"assets/{MOD}/models/block/salting_tub_lid.json", {
    "ambientocclusion": False, "textures": {"particle": "#planks"}, "elements": LID})
write(f"assets/{MOD}/models/block/salting_tub_item.json", {
    "parent": "block/block", "ambientocclusion": False,
    "textures": {"particle": "#planks", "band": f"{MOD}:block/tub_band", "salt": f"{MOD}:block/salt_layer"},
    "elements": BASE + SALT})

# ------------------------------------------------------------------ salt barrel templates
BARREL = [
    box([1, 0, 1], [15, 1, 15], "#planks"),
    box([1, 1, 1], [15, 16, 2], "#planks"),
    box([1, 1, 14], [15, 16, 15], "#planks"),
    box([1, 1, 2], [2, 16, 14], "#planks"),
    box([14, 1, 2], [15, 16, 14], "#planks"),
]
# two hoops around the outside, as on the tub
for y0 in (3, 12):
    y1 = y0 + 1
    BARREL += [
        box([0.5, y0, 0.5], [15.5, y1, 1], "#band", ["north", "up", "down", "east", "west"]),
        box([0.5, y0, 15], [15.5, y1, 15.5], "#band", ["south", "up", "down", "east", "west"]),
        box([0.5, y0, 1], [1, y1, 15], "#band", ["west", "up", "down"]),
        box([15, y0, 1], [15.5, y1, 15], "#band", ["east", "up", "down"]),
    ]


def barrel_salt(level):
    return [box([2, 1, 2], [14, 1 + level * 14 / 8, 14], "#salt", ["up"])]


write(f"assets/{MOD}/models/block/salt_barrel_base.json", {
    "parent": "block/block", "ambientocclusion": False,
    "textures": {"particle": "#planks", "band": f"{MOD}:block/tub_band"}, "elements": BARREL})
for level in range(1, 9):
    write(f"assets/{MOD}/models/block/salt_barrel_salt_{level}.json", {
        "ambientocclusion": False, "textures": {"particle": f"{MOD}:block/salt_layer", "salt": f"{MOD}:block/salt_layer"},
        "elements": barrel_salt(level)})
BARREL_LID = [box([2, 14, 2], [14, 15, 14], "#planks"), box([7, 15, 5], [9, 16, 11], "#planks")]
write(f"assets/{MOD}/models/block/salt_barrel_lid.json", {
    "ambientocclusion": False, "textures": {"particle": "#planks"}, "elements": BARREL_LID})
write(f"assets/{MOD}/models/block/salt_barrel_item.json", {
    "parent": "block/block", "ambientocclusion": False,
    "textures": {"particle": "#planks", "band": f"{MOD}:block/tub_band", "salt": f"{MOD}:block/salt_layer"},
    "elements": BARREL + barrel_salt(8)})

# ------------------------------------------------------------------ per wood
lang = {}
tub_ids = []
barrel_ids = []
for mod, wood in WOODS:
    name = f"wood/salting_tub/{wood}"
    rid = f"{MOD}:{name}"
    planks = f"{mod}:block/wood/planks/{wood}"
    tub_ids.append((mod, rid))
    write(f"assets/{MOD}/models/block/{name}_base.json", {"parent": f"{MOD}:block/salting_tub_base", "textures": {"planks": planks}})
    write(f"assets/{MOD}/models/block/{name}_lid.json", {"parent": f"{MOD}:block/salting_tub_lid", "textures": {"planks": planks}})
    write(f"assets/{MOD}/models/item/{name}.json", {"parent": f"{MOD}:block/salting_tub_item", "textures": {"planks": planks}})
    write(f"assets/{MOD}/blockstates/{name}.json", {"multipart": [
        {"apply": {"model": f"{MOD}:block/{name}_base"}},
        {"when": {"sealed": "false", "salt": "true"}, "apply": {"model": f"{MOD}:block/salting_tub_salt"}},
        {"when": {"sealed": "true"}, "apply": {"model": f"{MOD}:block/{name}_lid"}},
    ]})
    write(f"data/{MOD}/recipe/crafting/{name}.json", {**cond(mod),
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["L L", "LLL"],
        "key": {"L": {"item": f"{mod}:wood/lumber/{wood}"}},
        "result": {"id": rid, "count": 1}})
    write(f"data/{MOD}/loot_table/blocks/{name}.json", {**cond(mod),
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": rid}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    lang[f"block.{MOD}.{name.replace('/', '.')}"] = " ".join(p.capitalize() for p in wood.split("_")) + " Salting Tub"

    bname = f"wood/salt_barrel/{wood}"
    bid = f"{MOD}:{bname}"
    barrel_ids.append((mod, bid))
    write(f"assets/{MOD}/models/block/{bname}.json", {"parent": f"{MOD}:block/salt_barrel_base", "textures": {"planks": planks}})
    write(f"assets/{MOD}/models/block/{bname}_lid.json", {"parent": f"{MOD}:block/salt_barrel_lid", "textures": {"planks": planks}})
    write(f"assets/{MOD}/models/item/{bname}.json", {"parent": f"{MOD}:block/salt_barrel_item", "textures": {"planks": planks}})
    write(f"assets/{MOD}/blockstates/{bname}.json", {"multipart": [{"apply": {"model": f"{MOD}:block/{bname}"}}] + [
        {"when": {"layers": str(level), "sealed": "false"}, "apply": {"model": f"{MOD}:block/salt_barrel_salt_{level}"}} for level in range(1, 9)] + [
        {"when": {"sealed": "true"}, "apply": {"model": f"{MOD}:block/{bname}_lid"}}]})
    write(f"data/{MOD}/recipe/crafting/{bname}.json", {**cond(mod),
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["L L", "LSL", "LLL"],
        "key": {"L": {"item": f"{mod}:wood/lumber/{wood}"}, "S": {"tag": f"{MOD}:curing_salt"}},
        "result": {"id": bid, "count": 1}})
    write(f"data/{MOD}/loot_table/blocks/{bname}.json", {**cond(mod),
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": bid}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    lang[f"block.{MOD}.{bname.replace('/', '.')}"] = " ".join(p.capitalize() for p in wood.split("_")) + " Salt Barrel"


def tag_values(ids):
    return [rid if mod == "tfc" else {"id": rid, "required": False} for mod, rid in ids]


write(f"data/{MOD}/tags/item/salting_tubs.json", {"values": tag_values(tub_ids)})
write(f"data/{MOD}/tags/block/salting_tubs.json", {"values": tag_values(tub_ids)})
write(f"data/{MOD}/tags/item/salt_barrels.json", {"values": tag_values(barrel_ids)})
write(f"data/{MOD}/tags/block/salt_barrels.json", {"values": tag_values(barrel_ids)})
write("data/minecraft/tags/block/mineable/axe.json", {"values": [f"#{MOD}:salting_tubs", f"#{MOD}:salt_barrels"]})
write(f"data/{MOD}/tfc/item_size/salting_tub.json", {"ingredient": {"tag": f"{MOD}:salting_tubs"}, "size": "very_large", "weight": "very_heavy"})
write(f"data/{MOD}/tfc/item_size/salt_barrel.json", {"ingredient": {"tag": f"{MOD}:salt_barrels"}, "size": "very_large", "weight": "very_heavy"})

# ------------------------------------------------------------------ lang (static keys live in tools/lang_static.json)
with open(os.path.join("tools", "lang_static.json"), encoding="utf-8") as f:
    static = json.load(f)
write(f"assets/{MOD}/lang/en_us.json", {**static, **lang})
print("woods:", len(WOODS))
