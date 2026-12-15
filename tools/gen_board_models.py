"""Generates the Town Hall board models: 6 block parts (x0..2, y0..1, front faces north) and the item model.
Run from the repo root: python tools/gen_board_models.py"""
import json

M = "common/src/main/resources/assets/villagers_overhaul/models/"
TEX = {"particle": "minecraft:block/oak_planks", "planks": "minecraft:block/oak_planks",
       "log": "minecraft:block/oak_log", "log_top": "minecraft:block/oak_log_top",
       "note_a": "minecraft:block/white_wool", "note_b": "minecraft:block/yellow_wool", "note_c": "minecraft:block/light_blue_wool",
       "pin": "minecraft:block/red_wool"}


def box(a, b, tex, skip=()):
    """skip: faces left out, so neighbouring parts never have coplanar faces fighting each other."""
    side = "#" + tex
    end = "#log_top" if tex == "log" else side
    faces = {"north": side, "south": side, "east": side, "west": side, "up": end, "down": end}
    return {"from": a, "to": b, "faces": {k: {"texture": v} for k, v in faces.items() if k not in skip}}


# post-it notes pinned on the front (x0, y0, w, h, texture) per part; the front faces north, so x grows to the viewer's left
NOTES = {
    (0, 0): [(2, 7, 5, 5, "note_a")], (1, 0): [(3, 8, 4, 6, "note_b"), (9, 6, 5, 5, "note_a")], (2, 0): [(5, 9, 6, 4, "note_c")],
    (0, 1): [(4, 3, 6, 6, "note_b")], (1, 1): [(1, 5, 5, 4, "note_c"), (9, 2, 5, 6, "note_a")], (2, 1): [(3, 4, 5, 6, "note_a")],
}


def part(px, py):
    """Elements of one 16x16 part. px 0 is the viewer's left, which is the +x (east) side of a north-facing model."""
    e = []
    # east (+x) joins px 1 unless px is 0; west (-x) joins px 1 unless px is 2; up/down join the other row
    joins = (["east"] if px != 0 else []) + (["west"] if px != 2 else []) + (["up"] if py == 0 else ["down"])
    e.append(box([0, 4 if py == 0 else 0, 14], [16, 16 if py == 0 else 14, 15], "planks", joins + (["up"] if py == 1 else [])))  # panel, raised on legs
    if px in (0, 2):  # two legs, outer edges, full height of both rows
        x = [13, 16] if px == 0 else [0, 3]
        e.append(box([x[0], 0, 13], [x[1], 16 if py == 0 else 14, 16], "log", ["up"] if py == 0 else ["down", "up"]))
    for (x, y, w, h, tex) in NOTES[(px, py)]:  # note + pin, just proud of the panel front (z 14)
        e.append(box([x, y, 13.6], [x + w, y + h, 14], tex))
        e.append(box([x + w // 2, y + h - 1, 13.3], [x + w // 2 + 1, y + h, 13.6], "pin"))
    if py == 1:  # top bar
        e.append(box([0, 14, 12.5], [16, 16, 16], "log", (["east"] if px != 0 else []) + (["west"] if px != 2 else [])))
    return e


def write(name, elements, display=None):
    j = {"ambientocclusion": False, "textures": TEX, "elements": elements}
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
