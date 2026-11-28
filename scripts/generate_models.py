"""Генерирует plate.json и pin.json.
Запуск: python generate_models.py
Результат положите в src/main/resources/assets/<modid>/models/lockpick/ (с заменой старых).

Внутренние стенки дырок (и дно полости) используют тёмную текстуру "#1", поэтому дырки хорошо читаются.
"""
import json

DARK_TEXTURE = "minecraft:block/blackstone"   # можно заменить на deepslate_tiles, obsidian и т.д.


def span(lo, hi):
    """Отрезок UV в пределах 0..16. Длинные грани растягиваются на всю текстуру."""
    length = hi - lo
    if length >= 16:
        return 0, 16
    start = lo % 16
    if start + length > 16:
        start = 16 - length
    return start, start + length


def cube(x1, y1, z1, x2, y2, z2, tint=False, dark=()):
    def face(name, a1, a2, b1, b2):
        u1, u2 = span(a1, a2)
        v1, v2 = span(b1, b2)
        f = {"texture": "#1" if name in dark else "#0", "uv": [u1, v1, u2, v2]}
        if tint:
            f["tintindex"] = 0          # нужно для подсветки выбранной пластины
        return f

    return {
        "from": [x1, y1, z1],
        "to": [x2, y2, z2],
        "faces": {
            "north": face("north", x1, x2, y1, y2),
            "south": face("south", x1, x2, y1, y2),
            "east": face("east", z1, z2, y1, y2),
            "west": face("west", z1, z2, y1, y2),
            "up": face("up", x1, x2, z1, z2),
            "down": face("down", x1, x2, z1, z2),
        },
    }


def save(path, textures, elements):
    textures = dict(textures)
    textures["particle"] = textures["0"]
    with open(path, "w") as f:
        json.dump({"textures": textures, "elements": elements}, f, indent=2)


# --- пластина: ширина 22, высота 12, глубина 4 (z 6..10), 7 дырок 2x2 с шагом 3 ---
plate = [
    cube(0, 0, 6, 22, 12, 7, tint=True, dark=("south",)),    # передняя стенка, внутренняя сторона тёмная
    cube(0, 0, 9, 22, 12, 10, tint=True, dark=("north",)),   # задняя стенка, внутренняя сторона тёмная
    cube(0, 0, 7, 22, 1, 9, tint=True, dark=("up",)),        # дно полости
]
for k in range(8):                           # перемычки между дырками; крайние = боковые стенки
    top = 0 if k in (0, 7) else 10
    dark = []
    if k < 7:
        dark.append("east")                  # стороны, обращённые в дырку
    if k > 0:
        dark.append("west")
    if 0 < k < 7:
        dark.append("down")
    plate.append(cube(3 * k, top, 7, 3 * k + 1, 12, 9, tint=True, dark=tuple(dark)))
save("plate.json", {"0": "minecraft:block/cobblestone", "1": DARK_TEXTURE}, plate)

# --- цилиндр 2x2 в центре средней дырки (x 10..12, z 7..9), высота 9 ---
save("pin.json", {"0": "minecraft:block/iron_block"}, [cube(10, 0, 7, 12, 9, 9)])

print("OK: plate.json, pin.json")
