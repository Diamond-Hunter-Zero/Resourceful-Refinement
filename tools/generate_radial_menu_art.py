"""Draws the artwork for the brass theme of radial menus. Needs Pillow and numpy. Run from the repository root:

    python tools/generate_radial_menu_art.py

Every cell is a full canvas with the menu's centre in the middle, so artwork is drawn exactly where it appears.

    <size>_<count>.png          columns: normal, highlighted, disabled, empty
                                rows: segment pointing up, segment pointing up-right (8 segments only)
                                The game makes the other directions with quarter turns.
    <size>_<count>_shading.png  light and shadow for each segment, 4 to a row. Never turned, so light always comes from
                                the top left.
    <size>_hub.png              hub, then the cross shown while nothing is highlighted
    <size>_pointer.png          small: a cog turned by 0, 11.25, 22.5 and 33.75 degrees
                                others: an arrow pointing 0, 22.5, 45 and 67.5 degrees clockwise from up
    <size>_submenu.png          mark on entries that open another menu: pointing up, pointing up-right

Sizes must match RadialArt.DRAWN_PER_SIZE.
"""
import os

import numpy as np
from PIL import Image

OUT = "src/main/resources/assets/resourceful_refinement/textures/gui/radial/brass"
SIZES = {"small": (104, 20, 44), "medium": (152, 36, 70), "large": (224, 56, 104)}  # canvas, inner radius, outer radius
FIRST_ANGLE = {2: 270, 4: 0, 8: 0}

OUTLINE = (12, 12, 14, 255)
BRASS_DARK, BRASS, BRASS_LIGHT, CREAM = (94, 50, 1), (191, 154, 68), (242, 193, 109), (255, 236, 190)
#            fill                   rim along the outer edge   outline
STATES = [((31, 32, 37, 226), (*BRASS, 255), OUTLINE),
          ((*BRASS, 255), (*CREAM, 255), (52, 28, 4, 255)),
          ((26, 26, 28, 196), (74, 74, 78, 255), OUTLINE),
          ((18, 18, 20, 112), None, (12, 12, 14, 130))]


def grid(canvas):
    axis = np.arange(canvas) + 0.5 - canvas / 2
    x, y = np.meshgrid(axis, axis)
    return x, y, np.hypot(x, y)


def disc(radius):
    axis = np.arange(-radius, radius + 1)
    return [(dx, dy) for dx in axis for dy in axis if dx * dx + dy * dy <= radius * radius + 0.5]


def shift(mask, dx, dy):
    return np.roll(np.roll(mask, dx, 1), dy, 0)


def erode(mask, radius=1):
    return np.logical_and.reduce([shift(mask, *d) for d in disc(radius)])


def rounded(mask, radius):
    small = erode(mask, radius)
    return np.logical_or.reduce([shift(small, *d) for d in disc(radius)])


def steps(radius):
    """Lengths of the flat runs along an eighth of a circle, starting at the top."""
    runs, y = [], None
    for x in np.arange(0.5, radius):
        top = np.floor(np.sqrt(radius * radius - x * x) - 0.5)
        if top < x:
            break
        runs, y = (runs[:-1] + [runs[-1] + 1], y) if top == y else (runs + [1], top)
    return runs[:-1]


def neat(radius):
    """The radius within half a texel whose edge steps down most evenly. A run longer than the one before looks jagged."""
    def unevenness(offset):
        runs = steps(radius + offset)
        return sum(max(0, b - a) for a, b in zip(runs, runs[1:])), abs(offset)
    return radius + min(np.arange(-48, 49) / 100, key=unevenness)


def along(x, y, angle):
    """Distances forwards and sideways from the centre, facing an angle clockwise from up."""
    a = np.radians(angle)
    return x * np.sin(a) - y * np.cos(a), x * np.cos(a) + y * np.sin(a)


def wedge(size, count, angle):
    canvas, inner, outer = SIZES[size]
    x, y, r = grid(canvas)
    forward, side = along(x, y, angle)
    half = np.pi / count
    # Distance from the segment's two straight edges, which gives gaps of an even width
    edge = forward * np.sin(half) - np.abs(side) * np.cos(half)
    gap = 1 if size == "small" else 1.5
    return rounded((r >= neat(inner)) & (r <= neat(outer)) & (edge >= gap), 1 if size == "small" else 3)


def paint(image, mask, colour):
    image[mask] = colour


def draw_wedge(size, count, angle, state):
    canvas, inner, outer = SIZES[size]
    fill, rim, outline = STATES[state]
    r = grid(canvas)[2]
    mask = wedge(size, count, angle)
    body = erode(mask)
    image = np.zeros((canvas, canvas, 4), np.uint8)
    paint(image, mask, outline)
    paint(image, body, fill)
    if rim:
        paint(image, body & (r > neat(outer - (3 if size == "small" else 4))), rim)
    return image


def draw_shading(size, count, angle):
    mask = wedge(size, count, angle)
    body = erode(mask)
    image = np.zeros((*mask.shape, 4), np.uint8)
    paint(image, body & ~(shift(body, -1, 0) & shift(body, 0, -1)), (0, 0, 0, 80))
    paint(image, body & ~(shift(body, 1, 0) & shift(body, 0, 1)), (255, 255, 255, 60))
    return image


def draw_hub(size):
    canvas, inner, _ = SIZES[size]
    x, y, r = grid(canvas)
    radius = inner - (2 if size == "small" else 3)
    thickness = 2 if size == "small" else 3
    image = np.zeros((canvas, canvas, 4), np.uint8)
    paint(image, r <= neat(radius), OUTLINE)
    ring = r <= neat(radius - 1)
    paint(image, ring, (*BRASS_LIGHT, 255))
    paint(image, ring & (x + y > radius * 0.5), (*BRASS, 255))
    paint(image, r <= neat(radius - thickness), OUTLINE)
    paint(image, r <= neat(radius - thickness - 1), (24, 25, 29, 236))
    return image


def draw_cross(size):
    canvas = SIZES[size][0]
    x, y, _ = grid(canvas)
    image = np.zeros((canvas, canvas, 4), np.uint8)
    # The small one is in the middle of the cog, which is already dark, so it needs no outline
    reach, thick = {"small": (4, 1), "medium": (5, 1.5), "large": (7, 2)}[size]
    cross = (np.maximum(np.abs(x), np.abs(y)) <= reach) & (np.minimum(np.abs(x - y), np.abs(x + y)) <= thick)
    if size != "small":
        paint(image, np.logical_or.reduce([shift(cross, *d) for d in disc(1)]), OUTLINE)
    paint(image, cross, (*CREAM, 255))
    return image


def draw_cog(turn):
    canvas = SIZES["small"][0]
    # Sampled finely, so that every tooth comes out the same size whichever way it points
    fine = 8
    axis = (np.arange(canvas * fine) + 0.5) / fine - canvas / 2
    x, y = np.meshgrid(axis, axis)
    r = np.hypot(x, y)
    angle = (np.degrees(np.arctan2(x, -y)) - turn) % 45
    tooth = np.minimum(angle, 45 - angle) * np.pi / 180 * r <= 1.75
    body = ((r <= 8.2) | ((r <= 12.4) & tooth)).reshape(canvas, fine, canvas, fine).mean((1, 3)) >= 0.5
    r = grid(canvas)[2]
    image = np.zeros((canvas, canvas, 4), np.uint8)
    paint(image, np.logical_or.reduce([shift(body, *d) for d in disc(1)]), (*BRASS_DARK, 255))
    paint(image, body, (*BRASS, 255))
    paint(image, body & ~(shift(body, 1, 0) & shift(body, 0, 1)), (*BRASS_LIGHT, 255))
    paint(image, r <= 6.2, (*BRASS_DARK, 255))
    paint(image, r <= 5.2, (24, 25, 29, 255))
    return image


def draw_arrow(size, angle):
    """Two arms of even thickness that meet at a right angle. Built from whole steps, as turning one shape leaves kinks."""
    canvas, inner, _ = SIZES[size]
    tip, rows, leg, turns = (inner - 8, 7, 9, 4) if size == "large" else (inner - 7, 5, 7, 3)
    centre = canvas // 2
    mask = np.zeros((canvas, canvas), bool)
    if angle == 0:
        for row in range(rows):
            for column in range(max(0, row - 2), row + 1):
                mask[centre - tip + row, [centre + column, centre - 1 - column]] = True
    elif angle == 45:
        corner = round(tip / np.sqrt(2))
        top, right = centre - corner, centre + corner
        mask[top:top + 2, right - leg:right] = True
        mask[top:top + leg, right - 2:right] = True
    elif angle == 22.5:
        top, right = centre - round(tip * np.cos(np.pi / 8)), centre + round(tip * np.sin(np.pi / 8))
        for step in range(turns):
            mask[top + step:top + step + 2, right - 2 * step - 2:right - 2 * step] = True
            mask[top + 2 * step:top + 2 * step + 2, right + step - 2:right + step] = True
    else:
        return np.rot90(np.transpose(draw_arrow(size, 90 - angle), (1, 0, 2)), 2)
    image = np.zeros((canvas, canvas, 4), np.uint8)
    paint(image, mask, (*CREAM, 255))
    return image


def draw_submenu_mark(size, angle):
    canvas, _, outer = SIZES[size]
    x, y, _ = grid(canvas)
    forward, side = along(x, y, angle)
    height = 3 if size == "small" else 5
    behind = outer + 1 - forward
    mark = (behind >= 0) & (behind <= height) & (np.abs(side) <= behind * 0.9)
    image = np.zeros((canvas, canvas, 4), np.uint8)
    paint(image, np.logical_or.reduce([shift(mark, *d) for d in disc(1)]), OUTLINE)
    paint(image, mark, (*CREAM, 255))
    return image


def save(name, rows):
    sheet = np.vstack([np.hstack(row) for row in rows])
    Image.fromarray(sheet, "RGBA").save(os.path.join(OUT, name + ".png"), optimize=True)


def main():
    os.makedirs(OUT, exist_ok=True)
    for size in SIZES:
        for count, first in FIRST_ANGLE.items():
            save(f"{size}_{count}", [[draw_wedge(size, count, angle, state) for state in range(4)]
                                     for angle in ((0, 45) if count == 8 else (0,))])
            shading = [draw_shading(size, count, first + i * 360 / count) for i in range(count)]
            save(f"{size}_{count}_shading", [shading[i:i + 4] for i in range(0, count, 4)])
        save(f"{size}_hub", [[draw_hub(size), draw_cross(size)]])
        save(f"{size}_pointer", [[draw_cog(i * 11.25) if size == "small" else draw_arrow(size, i * 22.5) for i in range(4)]])
        save(f"{size}_submenu", [[draw_submenu_mark(size, 0), draw_submenu_mark(size, 45)]])


if __name__ == "__main__":
    main()
