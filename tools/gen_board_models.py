"""Generates the Town Hall board models: 6 block parts (x0..2, y0..1, front faces north) and the item model.
Run from the repo root: python tools/gen_board_models.py"""
import json

M = "common/src/main/resources/assets/villagers_overhaul/models/"
TEX = {"particle": "minecraft:block/oak_planks", "planks": "minecraft:block/oak_planks",
       "log": "minecraft:block/oak_log", "log_top": "minecraft:block/oak_log_top"}


def box(a, b, tex):
    side = "#" + tex
    end = "#log_top" if tex == "log" else side
    return {"from": a, "to": b, "faces": {"north": {"texture": side}, "south": {"texture": side}, "east": {"texture": side},
            "west": {"texture": side}, "up": {"texture": end}, "down": {"texture": end}}}


def part(px, py):
    """Elements of one 16x16 part. px 0 is the viewer's left, which is the +x (east) side of a north-facing model."""
    e = []
    e.append(box([0, 4 if py == 0 else 0, 14], [16, 16 if py == 0 else 14, 15], "planks"))  # panel, raised on legs
    if px in (0, 2):  # two legs, outer edges, full height of both rows
        x = [13, 16] if px == 0 else [0, 3]
        e.append(box([x[0], 0, 13], [x[1], 16 if py == 0 else 14, 16], "log"))
    if py == 1:  # top bar
        e.append(box([0, 14, 12.5], [16, 16, 16], "log"))
    return e


def write(name, elements, display=None):
    j = {"textures": TEX, "elements": elements}
    if display:
        j["display"] = display
    json.dump(j, open(M + name, "w"), indent=1)


for px in range(3):
    for py in range(2):
        write(f"block/town_hall_board_x{px}_y{py}.json", part(px, py))

# item: whole board (48x32x16) shrunk by 3 into one 16-cube
items = []
for px in range(3):
    for py in range(2):
        for el in part(px, py):
            ox, oy = (2 - px) * 16, py * 16  # px 0 is on the +x side
            f, t = el["from"], el["to"]
            z = lambda v: round((v - 12.5) / 3 + 6.5, 3)  # centre the depth in the cube
            el = dict(el, **{"from": [round((ox + f[0]) / 3, 3), round((oy + f[1]) / 3, 3), z(f[2])],
                             "to": [round((ox + t[0]) / 3, 3), round((oy + t[1]) / 3, 3), z(t[2])]})
            items.append(el)
write("item/town_hall_board.json", items, {
    "gui": {"rotation": [20, 205, 0], "translation": [0, 0, 0], "scale": [0.95, 0.95, 0.95]},
    "ground": {"scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0], "scale": [0.9, 0.9, 0.9]},
    "thirdperson_righthand": {"rotation": [0, 180, 0], "translation": [0, 3, 1], "scale": [0.45, 0.45, 0.45]},
    "firstperson_righthand": {"rotation": [0, 180, 0], "translation": [-2, 3, 0], "scale": [0.5, 0.5, 0.5]},
})
