"""
The mechanics and electronics textures that show inside unfinished frames, and the glass of the Refinery's tank.

Both interiors are 64x64 and tile in every direction. Each is divided into strips, so that narrow gaps between beams can
show something that fits them:

    mechanics     0-31 large gears    32-47 small gears and pipes    48-63 a ram and a toothed rack, repeating every 16 down
    electronics   0-31 circuit boards 32-47 cables and connectors    48-63 coils, fuses and cooling fins
"""
import math

import numpy as np

SIZE = 64


def colours(*codes):
    return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in codes]


# From shadow to highlight. The tints are kept dull so that frames still read as bare steel.
IRON = colours("1a1b1e", "2b2d31", "44474d", "5d6167", "777b82", "959aa0", "b4b8bc")
STEEL = colours("2b2d31", "44474d", "64686f", "82878d", "a0a5aa", "bcc0c4", "d9dcde")
COPPER = colours("241f1e", "3b312d", "57473f", "745e52", "8f7666", "a98f7d", "c2ab99")
BOARD = colours("171c1c", "1f2727", "293333", "344141", "445352", "5a6b69", "7a8b88")
RUBBER = colours("121315", "1b1c1f", "26282b", "33363a", "43474c", "565a60", "6e7278")


SMALL_GEAR = ("....###....", ".##.###.##.", ".#########.", "..#######..", "###########", "###########",
              "###########", "..#######..", ".#########.", ".##.###.##.", "....###....")


class Canvas:
    """A tile whose edges wrap around. Everything drawn is lit from the top left and casts a small shadow."""

    def __init__(self, background):
        self.pixels = np.zeros((SIZE, SIZE, 3), np.uint8)
        for v in range(SIZE):
            for u in range(SIZE):
                self.pixels[v, u] = background(u, v)

    def dot(self, x, y, colour):
        self.pixels[y % SIZE, x % SIZE] = colour

    def stamp(self, box, inside, ramp, shade=lambda x, y: 3, shadow=1, edges=True):
        """Draws the pixels of the box for which inside is true. Shade picks from the ramp, before edges are lit."""
        x1, y1, x2, y2 = box
        mask = {(x, y) for x in range(x1, x2) for y in range(y1, y2) if inside(x, y)}
        for x, y in mask:
            for i in range(1, shadow + 1):
                if (x + i, y + i) not in mask:
                    self.dot(x + i, y + i, RUBBER[0])
        for x, y in mask:
            level = shade(x, y)
            if edges:
                lit = (x, y - 1) not in mask or (x - 1, y) not in mask
                dark = (x, y + 1) not in mask or (x + 1, y) not in mask
                level += 2 * lit - 2 * dark if lit != dark else 0
            self.dot(x, y, ramp[max(0, min(6, round(level)))])

    # Shapes ----------------------------------------------------------------------------------------------------------
    def box(self, x, y, w, h, ramp=IRON, level=3, **options):
        self.stamp((x, y, x + w, y + h), lambda *_: True, ramp, lambda *_: level, **options)

    def disc(self, cx, cy, radius, ramp=IRON, level=3, **options):
        r = math.ceil(radius)
        self.stamp((int(cx) - r, int(cy) - r, int(cx) + r + 2, int(cy) + r + 2), lambda x, y: math.hypot(x - cx, y - cy) <= radius, ramp, lambda *_: level, **options)

    def gear(self, cx, cy, radius, teeth, ramp=IRON, turn=0.0, spokes=0):
        """The centre falls between pixels, so that gears are symmetrical."""
        def inside(x, y):
            dx, dy = x - cx + .5, y - cy + .5
            r = math.hypot(dx, dy)
            return r <= radius - 2 or r <= radius and math.cos(teeth * (math.atan2(dy, dx) + turn)) > -.1

        def shade(x, y):
            dx, dy = x - cx + .5, y - cy + .5
            r = math.hypot(dx, dy)
            if spokes and radius * .36 < r < radius - 4:
                return 3 if math.cos(spokes * (math.atan2(dy, dx) + turn)) > .45 else 0
            if spokes and radius - 4 <= r < radius - 3:
                return 4
            return 3
        r = math.ceil(radius)
        self.stamp((cx - r, cy - r, cx + r, cy + r), inside, ramp, shade, shadow=2)
        hub = max(2, radius * .26)
        self.disc(cx - .5, cy - .5, hub, STEEL, 3, shadow=1)
        for x, y in ((-1, -1), (0, -1), (-1, 0), (0, 0)):
            self.dot(cx + x, cy + y, IRON[0] if (x, y) != (0, 0) else IRON[1])

    def small_gear(self, x, y, ramp):
        self.stamp((x, y, x + 11, y + 11), lambda a, b: SMALL_GEAR[b - y][a - x] == "#", ramp)
        self.box(x + 4, y + 4, 3, 3, STEEL if ramp is not STEEL else IRON, 3, shadow=0)
        self.dot(x + 5, y + 5, RUBBER[0])

    def pipe(self, x, y, w, h, ramp=STEEL, standing=True):
        """Rounded, with a highlight just off its lit edge."""
        size = w if standing else h
        levels = {3: (3, 5, 2), 4: (3, 5, 3, 1), 5: (2, 5, 4, 3, 1), 6: (2, 4, 6, 4, 2, 1), 8: (1, 3, 5, 6, 4, 3, 2, 1)}[size]
        self.stamp((x, y, x + w, y + h), lambda *_: True, ramp, lambda a, b: levels[a - x if standing else b - y], edges=False)

    def flange(self, x, y, w, h, ramp=IRON):
        self.box(x, y, w, h, ramp, 4)

    def bolt(self, x, y):
        self.dot(x, y, STEEL[5])
        self.dot(x + 1, y + 1, RUBBER[0])


def mechanics():
    c = Canvas(lambda u, v: RUBBER[0] if v % 16 == 15 else RUBBER[2] if u % 8 == 7 else RUBBER[1])
    # A shaft behind the large gears, which wraps around the top and bottom
    c.pipe(13, 0, 6, 64, IRON)
    # Large gears
    c.gear(16, 15, 14, 16, IRON, spokes=5)
    c.gear(8, 38, 9, 10, STEEL, .3)
    c.gear(24, 40, 7, 8, COPPER, .1)
    # A gearbox with a belt drive below them
    c.box(1, 50, 30, 12, IRON, 2, shadow=2)
    for x in (2, 28):
        for y in (51, 59):
            c.bolt(x, y)
    c.pipe(5, 53, 22, 6, STEEL, standing=False)
    for x in (8, 15, 22):
        c.box(x, 51, 3, 10, COPPER if x == 15 else IRON, 4)

    # Small gears between two pipes, for gaps about ten pixels wide
    c.pipe(33, 0, 3, 64, STEEL)
    c.pipe(44, 0, 3, 64, COPPER)
    for y in (5, 28, 50):
        c.flange(32, y, 5, 3)
        c.flange(43, y + 6, 5, 3)
    c.small_gear(35, 1, STEEL)
    c.small_gear(35, 13, IRON)
    c.pipe(38, 27, 4, 14, STEEL)  # A valve
    c.box(36, 30, 8, 3, IRON, 4)
    c.box(37, 36, 6, 4, COPPER, 3)
    c.small_gear(35, 41, IRON)
    c.small_gear(35, 53, COPPER)

    # A ram and a rack, the same every 16 pixels so that poles of any length join up
    for y in range(0, SIZE, 16):
        c.pipe(49, y, 6, 16, STEEL)
        c.box(48, y + 11, 8, 4, IRON, 4)
        c.bolt(49, y + 12)
        c.bolt(53, y + 12)
        c.stamp((57, y, 60, y + 16), lambda *_: True, IRON, lambda *_: 3, edges=False)
        for tooth in range(0, 16, 4):
            c.box(60, y + tooth, 3, 2, IRON, 4)
            c.dot(57, y + tooth, IRON[5])
    return c.pixels


def electronics():
    c = Canvas(lambda u, v: RUBBER[0] if v % 32 == 31 else RUBBER[1])

    def board(x, y, w, h):
        c.box(x, y, w, h, BOARD, 2, shadow=1)
        for a, b in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
            c.dot(x + a, y + b, STEEL[4])

    def trace(*points):
        """Copper tracks, along the grid or diagonally."""
        for (x1, y1), (x2, y2) in zip(points, points[1:]):
            steps = max(abs(x2 - x1), abs(y2 - y1), 1)
            for i in range(steps + 1):
                c.dot(x1 + round((x2 - x1) * i / steps), y1 + round((y2 - y1) * i / steps), COPPER[4])
        for x, y in (points[0], points[-1]):
            c.dot(x, y, COPPER[6])

    def chip(x, y, w, h):
        for i in range(1, h - 1, 2):
            c.dot(x - 1, y + i, STEEL[5])
            c.dot(x + w, y + i, STEEL[4])
        c.box(x, y, w, h, RUBBER, 3)
        c.dot(x + 1, y + 1, STEEL[5])
        for i in range(2, w - 2):
            c.dot(x + i, y + h // 2, RUBBER[5])

    board(1, 1, 30, 29)
    for i in range(3):
        trace((13, 5 + 3 * i), (15, 5 + 3 * i), (17, 7 + 3 * i), (20, 7 + 3 * i))
    for i in range(4):
        trace((5 + 2 * i, 17), (5 + 2 * i, 20 - i // 2), (6 + 2 * i, 21), (6 + 2 * i, 26))
    chip(4, 4, 8, 11)
    chip(22, 6, 6, 9)
    for x in (17, 22, 27):  # Capacitors
        c.disc(x, 21, 2.3, STEEL, 4)
        c.dot(x, 21, STEEL[2])
    for x in (17, 21, 25):
        c.box(x, 26, 3, 2, COPPER, 4)

    board(1, 33, 30, 29)
    chip(10, 40, 12, 12)
    for i in range(5):
        c.dot(12 + 2 * i, 39, STEEL[5])
        c.dot(12 + 2 * i, 52, STEEL[4])
        trace((12 + 2 * i, 38), (12 + 2 * i, 36 + i % 2))
        trace((12 + 2 * i, 53), (12 + 2 * i, 55), (10 + 3 * i, 57), (10 + 3 * i, 59))
    for i in range(3):
        trace((8, 42 + 3 * i), (6, 42 + 3 * i), (4, 40 + 3 * i), (4, 39 + 3 * i))
        trace((23, 42 + 3 * i), (25, 42 + 3 * i), (27, 44 + 3 * i), (27, 45 + 3 * i))
    c.box(3, 53, 4, 6, STEEL, 4)
    c.box(25, 35, 4, 4, IRON, 4)

    # Cables, held by clips
    for x, ramp in ((33, RUBBER), (36, COPPER), (39, IRON), (42, RUBBER), (45, STEEL)):
        c.pipe(x, 0, 3, 64, ramp)
    for y in (3, 24, 45):
        c.box(32, y, 16, 3, IRON, 4)
        c.bolt(33, y + 1)
        c.bolt(45, y + 1)
    c.box(34, 10, 12, 9, IRON, 3, shadow=2)  # A connector
    for x in range(36, 44, 2):
        c.dot(x, 13, STEEL[6])
        c.dot(x, 15, COPPER[5])
    c.box(34, 32, 12, 8, RUBBER, 4, shadow=2)
    c.box(36, 34, 8, 1, STEEL, 3, edges=False, shadow=0)
    c.box(36, 37, 8, 1, STEEL, 3, edges=False, shadow=0)
    c.box(34, 53, 12, 7, IRON, 3, shadow=2)
    for x in (36, 39, 42):
        c.box(x, 55, 2, 3, COPPER, 4, shadow=0)

    # Cooling fins, a coil, fuses, and more fins
    for y in range(2, 18, 2):
        c.box(49, y, 14, 1, STEEL, 3, edges=False)
    c.box(50, 1, 2, 18, IRON, 4)
    c.box(60, 1, 2, 18, IRON, 4)
    c.box(49, 22, 14, 16, IRON, 1, shadow=0)
    for y in range(23, 37, 2):
        c.stamp((51, y, 61, y + 1), lambda *_: True, COPPER, lambda x, _: 6 - abs(x - 54) * .7, edges=False)
    for x in (49, 54, 59):
        c.box(x, 41, 4, 9, IRON, 2)
        c.box(x + 1, 43, 2, 5, STEEL, 4, shadow=0)
    c.box(49, 53, 14, 9, IRON, 3)
    for x in range(51, 62, 2):
        c.box(x, 55, 1, 5, RUBBER, 1, edges=False, shadow=0)
    return c.pixels


def glass(width, height, top=False):
    """Clear, apart from its pale edges. Clear pixels are black, or they would show when the frame glows."""
    image = np.zeros((height, width, 4), np.uint8)
    edge, soft = (232, 239, 241, 255), (196, 206, 210, 255)
    image[:, 0], image[:, -1] = edge, soft
    if top:
        image[0, :] = edge
        for u, v in ((1, 1), (2, 1), (1, 2), (-2, 1), (-3, 1), (-2, 2)):  # Corners
            image[v, u] = soft
    return image
