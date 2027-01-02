"""Builds a bevelled 8x8 connected-texture sheet (Create's OMNIDIRECTIONAL layout) from a 16x16 base texture.

    python tools/generate_connected_texture.py <flat_base.png> <block_texture_name>

Writes <name>.png (the unconnected tile, used by the block and item models) and <name>_connected.png (the
sheet) to the block texture folder. The flat base is tiled over every used region of
tools/connected_textures/bevel_template.png, whose marker colours then select a shade for each pixel:

    blue    base texture        red     lightened edge        yellow  darkened edge
    green   exterior corner (midtone between the two edges)   purple  interior corner (darkened)

The template is checked against Create's tile selection first, so a mispainted tile fails instead of shipping.
"""
import argparse
from itertools import product
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
TEMPLATE = ROOT / "tools/connected_textures/bevel_template.png"
OUTPUT = ROOT / "src/main/resources/assets/resourceful_refinement/textures/block"
TILE = 16
SHEET = 8 * TILE

BASE, LIGHT, DARK, MID, INNER = "base", "light", "dark", "mid", "inner"
MARKERS = {
    (59, 146, 234): BASE,
    (244, 54, 54): LIGHT,
    (244, 184, 54): DARK,
    (92, 244, 54): MID,
    (180, 32, 244): INNER,
}
# Overlay colour and opacity per marker.
OVERLAYS = {
    LIGHT: ((255, 255, 255), 0.35),
    DARK: ((0, 0, 0), 0.35),
    MID: ((128, 128, 128), 0.35),
    INNER: ((0, 0, 0), 0.25),
}


def tile_index(up, down, left, right, tl, tr, bl, br):
    """Port of Create's AllCTTypes.OMNIDIRECTIONAL.getTextureIndex, returning (column, row)."""
    x, y = up + 2 * down, left + 2 * right
    borders = 4 - (up + down + left + right)
    if borders == 0:
        x += tr + 2 * tl
        y += 2 * br + bl
    elif borders == 1:
        if not right and (tl or bl):
            x, y = -1 + bl + 2 * tl, 4
        if not left and (tr or br):
            x, y = -1 + br + 2 * tr, 5
        if not down and (tl or tr):
            x, y = -1 + tl + 2 * tr, 6
        if not up and (bl or br):
            x, y = -1 + bl + 2 * br, 7
    elif borders == 2 and (up and left and tl or down and left and bl or up and right and tr or down and right and br):
        x += 3
    return x, y


def expected_marker(px, py, up, down, left, right, tl, tr, bl, br):
    last = TILE - 1
    light = (py == 0 and not up) or (px == 0 and not left)
    dark = (py == last and not down) or (px == last and not right)
    if light or dark:
        return MID if light and dark else LIGHT if light else DARK
    corners = {(0, 0): tl, (last, 0): tr, (0, last): bl, (last, last): br}
    return INNER if not corners.get((px, py), True) else BASE


def read_template(path):
    image = Image.open(path).convert("RGBA")
    if image.size != (SHEET, SHEET):
        raise SystemExit(f"{path}: expected {SHEET}x{SHEET}, got {image.size}")
    markers = {}
    for x, y in product(range(SHEET), repeat=2):
        *rgb, alpha = image.getpixel((x, y))
        if alpha:
            if tuple(rgb) not in MARKERS:
                raise SystemExit(f"{path}: unknown marker colour {tuple(rgb)} at {x},{y}")
            markers[x, y] = MARKERS[tuple(rgb)]
    return markers


def template_errors(markers):
    errors = set()
    for context in product((0, 1), repeat=8):
        column, row = tile_index(*context)
        for px, py in product(range(TILE), repeat=2):
            want = expected_marker(px, py, *context)
            got = markers.get((column * TILE + px, row * TILE + py))
            if want != got:
                errors.add((row, column, px, py, want, got))
    return sorted(errors, key=str)


def shade(rgba, marker):
    if marker == BASE:
        return rgba
    overlay, opacity = OVERLAYS[marker]
    return tuple(round(c + (o - c) * opacity) for c, o in zip(rgba, overlay)) + (rgba[3],)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("base", type=Path, help="flat 16x16 texture without a bevel")
    parser.add_argument("name", help="block texture name, e.g. embossed_metal_block")
    parser.add_argument("--template", type=Path, default=TEMPLATE)
    args = parser.parse_args()

    base = Image.open(args.base).convert("RGBA")
    if base.size != (TILE, TILE):
        raise SystemExit(f"{args.base}: expected {TILE}x{TILE}, got {base.size}")
    markers = read_template(args.template)
    errors = template_errors(markers)
    if errors:
        lines = [f"  tile row {r} column {c}, pixel {x},{y}: expected {want}, found {got}"
                 for r, c, x, y, want, got in errors]
        raise SystemExit(f"{args.template} does not match Create's layout:\n" + "\n".join(lines))

    sheet = Image.new("RGBA", (SHEET, SHEET))
    for (x, y), marker in markers.items():
        sheet.putpixel((x, y), shade(base.getpixel((x % TILE, y % TILE)), marker))
    sheet.save(OUTPUT / f"{args.name}_connected.png")
    sheet.crop((0, 0, TILE, TILE)).save(OUTPUT / f"{args.name}.png")


if __name__ == "__main__":
    main()
