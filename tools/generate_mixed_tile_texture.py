"""Packs a block's small, medium and large tiles into the 3x3 sheet read by MixedTileCTBehaviour.

    python tools/generate_mixed_tile_texture.py <block_texture_name>

Reads <name>.png (small tiles) from the block texture folder, and <name>_medium.png (16x16) and
<name>_large.png (32x32, spanning 2x2 blocks) from tools/connected_textures. Writes <name>_mixed.png:

    large  large  small
    large  large  medium
    (bottom row unused)
"""
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / "tools/connected_textures"
BLOCKS = ROOT / "src/main/resources/assets/resourceful_refinement/textures/block"
TILE = 16


def main(name):
    sheet = Image.new("RGBA", (3 * TILE, 3 * TILE))
    for path, size, position in (
            (SOURCES / f"{name}_large.png", 2 * TILE, (0, 0)),
            (BLOCKS / f"{name}.png", TILE, (2 * TILE, 0)),
            (SOURCES / f"{name}_medium.png", TILE, (2 * TILE, TILE))):
        image = Image.open(path).convert("RGBA")
        if image.size != (size, size):
            raise SystemExit(f"{path}: expected {size}x{size}, got {image.size}")
        sheet.paste(image, position)
    sheet.save(BLOCKS / f"{name}_mixed.png")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    main(sys.argv[1])
