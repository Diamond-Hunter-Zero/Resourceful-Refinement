"""The steel texture sheet, and the pieces that frames are built from. See "Buildable Frame Models" in the design docs."""
import math
import random

import numpy as np
from PIL import Image

import panels
import ports
from preview import FACES, rotate, translate

SHEET = 256
# Cool, neutral greys. Only interiors and ports use any other colour.
D0, D1, D2, M0, M1, M2, L0, L1, L2, W = [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in (
    "222327", "303237", "3f4146", "4c4e54", "64676d", "7c7f85", "94979c", "acafb3", "c5c8cb", "dfe1e2")]
RAMP = [D0, D1, D2, M0, M1, M2, L0, L1, L2, W]

BEAM_LENGTH = 64
# Name: (x, y, width, height). Beams exist lying down and standing up, so that light always falls from the top left.
REGIONS = {
    "beam2_h": (0, 0, 64, 2), "beam3_h": (0, 2, 64, 3), "beam4_h": (0, 5, 64, 4), "beam8_h": (0, 9, 64, 8), "strut_h": (0, 17, 64, 2),
    "beam2_v": (64, 0, 2, 64), "beam3_v": (66, 0, 3, 64), "beam4_v": (69, 0, 4, 64), "beam8_v": (73, 0, 8, 64), "strut_v": (81, 0, 2, 64),
    "end": (84, 0, 8, 8),
    "hatch": (96, 0, 16, 16), "vent": (112, 0, 16, 16),
    "liner": (0, 64, 48, 48), "lattice": (48, 64, 48, 48), "plate": (96, 64, 48, 48),
    "mechanics": (0, 112, 64, 64), "electronics": (64, 112, 64, 64),
    "glass": (144, 64, 12, 16), "glass_top": (156, 64, 12, 16),
    **{name: (128 + 16 * i, 112, 16, 16) for i, name in enumerate(("ring_input", "ring_output", "port_item", "port_fluid", "port_shaft", "port_lux"))},
}
WIDTHS = (2, 3, 4, 8)


# ---------------------------------------------------------------------------------------------------------------------
# Texture
# ---------------------------------------------------------------------------------------------------------------------
def paint_sheet():
    image = np.zeros((SHEET, SHEET, 4), np.uint8)
    noise = random.Random(5)

    def fill(name, shade):
        """Shade returns a position on the ramp. Fractions are rounded at random, which gives the metal its grain."""
        x, y, w, h = REGIONS[name]
        for v in range(h):
            for u in range(w):
                value = shade(u, v)
                step = int(value) + (noise.random() < value % 1)
                image[y + v, x + u] = (*RAMP[max(0, min(9, step))], 255)

    # Across a beam: a bright edge, a flat face, then a shaded edge
    across = {"beam2": (8, 5), "beam3": (8, 6.1, 4), "beam4": (8, 7, 6, 4), "beam8": (8, 7, 6.1, 6, 6, 5.9, 5, 4), "strut": (6, 4)}
    for name, rows in across.items():
        def beam(along, row, rows=rows, wide=len(rows)):
            value = rows[row]
            at = along % 16
            if wide == 4 and row == 2 and at in (2, 13):  # Bolts
                return 9
            if wide == 8 and row in (2, 5) and at in (2, 13):
                return 9
            if wide > 3 and at == 15 and 0 < row < wide - 1:  # A weld seam
                return value - 1
            return value
        fill(name + "_h", beam)
        fill(name + "_v", lambda u, v: beam(v, u))
    fill("end", lambda u, v: 8 if u == 0 or v == 0 else 4 if u == 7 or v == 7 else 6.2)

    # The dark inside of an unclad frame: ribbed sheet that fades towards the bottom of each block
    def liner(u, v):
        rib = u % 8
        return 0 if v % 16 == 15 else 2 if rib == 3 else 0 if rib == 4 else 1.06
    fill("liner", liner)

    # Half clad: a riveted grid with dark openings
    def lattice(u, v):
        a, b = u % 8, v % 8
        if a in (0, 7) and b in (0, 7):
            return 7 if a == 0 and b == 0 else 4
        if a == 0 or b == 0:
            return 6
        if a == 7 or b == 7:
            return 4
        if a == 1 or b == 1:
            return 1
        return 2 + (a + b == 8) * 1
    fill("lattice", lattice)

    # Clad: one plate per block with Create's diagonal sheen
    def plate(u, v):
        a, b = u % 16, v % 16
        if a == 15 or b == 15:
            return 3
        if a == 0 or b == 0:
            return 8
        if (a, b) in ((2, 2), (13, 2), (2, 13), (13, 13)):
            return 9
        if a == 14 or b == 14:
            return 5
        return 7 if 13 <= a + b <= 16 or a + b == 19 else 6.04
    fill("plate", plate)

    def hatch(u, v):
        edge = min(u, v, 15 - u, 15 - v)
        if edge == 0:
            return 3
        if edge == 1:
            return 8 if u == 1 or v == 1 else 5
        if edge == 2:
            return 9 if (u, v) in ((2, 2), (13, 2), (2, 13), (13, 13)) else 6
        if edge == 3:
            return 3 if u == 3 or v == 3 else 7
        return 6 if 14 <= u + v <= 16 else 5.2
    fill("hatch", hatch)

    def vent(u, v):
        if min(u, v, 15 - u, 15 - v) == 0:
            return 7.5 if u == 0 or v == 0 else 4
        return {0: 7, 1: 5.2, 2: 1, 3: 2}[(v + 3) % 4] if 1 < u < 14 else 6
    fill("vent", vent)

    def paste(name, pixels):
        x, y, w, h = REGIONS[name]
        image[y:y + h, x:x + w, :pixels.shape[2]] = pixels
        if pixels.shape[2] == 3:
            image[y:y + h, x:x + w, 3] = 255
    paste("mechanics", panels.mechanics())
    paste("electronics", panels.electronics())
    paste("glass", panels.glass(12, 16))
    paste("glass_top", panels.glass(12, 16, top=True))
    ports.paint(paste)
    return Image.fromarray(image)


# ---------------------------------------------------------------------------------------------------------------------
# Geometry
# ---------------------------------------------------------------------------------------------------------------------
# The axes that u and v run along on each face, and whether they run backwards
UV_AXES = {"north": (0, -1, 1, -1), "south": (0, 1, 1, -1), "east": (2, -1, 1, -1), "west": (2, 1, 1, -1), "up": (0, 1, 2, 1), "down": (0, 1, 2, -1)}
NORMALS = {name: np.array(normal) for name, (normal, _) in FACES.items()}
SIDES = ("north", "south", "east", "west")


def euler(matrix):
    """The inverse of preview.rotate, in degrees."""
    y = math.asin(max(-1, min(1, -matrix[2, 0])))
    if abs(matrix[2, 0]) > .999999:
        return [math.degrees(math.atan2(-matrix[1, 2], matrix[1, 1])), math.degrees(y), 0.0]
    return [math.degrees(math.atan2(matrix[2, 1], matrix[2, 2])), math.degrees(y), math.degrees(math.atan2(matrix[1, 0], matrix[0, 0]))]


def turned(degrees, about=(0, 0)):
    return translate(about[0], 0, about[1]) @ rotate(0, math.radians(degrees), 0) @ translate(-about[0], 0, -about[1])


ports.REGIONS, ports.NORMALS, ports.UV_AXES = REGIONS, NORMALS, UV_AXES


class Section:
    """A stretch of a machine. Boxes are given relative to a centre line and start at 0 along the machine's length."""

    def __init__(self, name, length, centre, repeated=False):
        self.name, self.length, self.repeated = name, length, repeated
        self.centre = np.array(centre, float)
        self.groups = {}

    def box(self, group, low, high, material="beam", faces=None, at=None):
        """
        Adds a cuboid. Beams choose the strip that fits each face, other materials are regions of the sheet. A region can
        also be given as (name, u, v), which shows the part of it that starts there.

        at: an optional matrix that moves the box, still relative to the centre line
        faces: the faces to keep, named as they are before moving. Defaults to all six
        """
        low, high = np.minimum(low, high).astype(float), np.maximum(low, high).astype(float)
        faces = faces or tuple(FACES)
        matrix = np.eye(4) if at is None else at
        turn = matrix[:3, :3]
        middle = turn @ ((low + high) / 2) + matrix[:3, 3]
        cube = {"name": material if isinstance(material, str) else material[0]}
        if np.allclose(np.abs(turn), np.round(np.abs(turn)), atol=1e-5):
            half = np.abs(turn @ ((high - low) / 2))
            faces = [next(name for name, normal in NORMALS.items() if np.allclose(normal, turn @ NORMALS[face], atol=1e-4)) for face in faces]
            low, high = middle - half, middle + half
        else:
            half = (high - low) / 2
            low, high = middle - half, middle + half
            cube["origin"], cube["rotation"] = (middle + self.centre).round(4).tolist(), [round(a, 4) for a in euler(turn)]
        cube["from"], cube["to"] = (low + self.centre).round(4).tolist(), (high + self.centre).round(4).tolist()
        cube["faces"] = {face: uv(face, low, high, material, "rotation" in cube) for face in FACES if face in faces}
        self.groups.setdefault(group, []).append(cube)
        return cube

    def strut(self, group, start, end, side="north", plane=0, depth=2, width=2, material="strut", at=None):
        """A brace between two (across, up) points on the plane of a north face. Plane is its outer z."""
        (x1, y1), (x2, y2) = start, end
        length = math.hypot(x2 - x1, y2 - y1)
        matrix = translate((x1 + x2) / 2, (y1 + y2) / 2, plane + depth / 2) @ rotate(0, 0, math.atan2(y2 - y1, x2 - x1))
        self.box(group, (-length / 2, -width / 2, -depth / 2), (length / 2, width / 2, depth / 2), material, at=matrix if at is None else at @ matrix)


def uv(face, low, high, material, loose):
    """
    Pixels line up with the machine's own grid, so neighbouring pieces continue each other's pattern. The result is always
    whole pixels, or the sheet couldn't be painted. Faces with odd sizes stretch by less than a pixel instead.
    """
    whole = lambda n: math.floor(n + .5 + 1e-6)
    a, a_sign, b, b_sign = UV_AXES[face]
    wide, tall = max(1, whole(high[a] - low[a])), max(1, whole(high[b] - low[b]))
    # Where the face starts, counted the way the texture runs
    start_a = 0 if loose else whole(low[a] if a_sign > 0 else -high[a])
    start_b = 0 if loose else whole(low[b] if b_sign > 0 else -high[b])
    if material in ("beam", "strut"):
        if max(wide, tall) <= 8 and abs(wide - tall) < 2.5:
            x, y, _, _ = REGIONS["end"]
            return [x, y, x + round(wide, 3), y + round(tall, 3)]
        lying = wide >= tall
        across, along, start = (tall, wide, start_a) if lying else (wide, tall, start_b)
        fitting = next((w for w in WIDTHS if w >= across - .01), 8)
        x, y, _, _ = REGIONS[("strut" if material == "strut" and across <= 2 else f"beam{fitting}") + ("_h" if lying else "_v")]
        offset = start % 16
        if offset + along > BEAM_LENGTH:
            offset = 0
        if lying:
            return [x + offset, y, x + offset + along, y + min(across, fitting)]
        return [x, y + offset, x + min(across, fitting), y + offset + along]
    if not isinstance(material, str):
        name, u, v = material
        x, y, w, h = REGIONS[name]
        if u + wide > w + .01 or v + tall > h + .01:
            raise ValueError(f"a {wide} by {tall} face at {u}, {v} doesn't fit on {name}")
        return [round(n, 4) for n in (x + u, y + v, x + u + wide, y + v + tall)]
    x, y, w, h = REGIONS[material]
    wide, tall = min(wide, w), min(tall, h)
    if w == 16:  # Details are always centred
        u, v = x + (w - wide) // 2, y + (h - tall) // 2
        return [u, v, u + wide, v + tall]
    u = x + w // 2 + (start_a if not loose else -(wide // 2))
    # Tops are centred, sides follow the height
    v = y + (h // 2 + (start_b if not loose else -(tall // 2)) if face in ("up", "down") else start_b % 16)
    u, v = max(x, min(u, x + w - wide)), max(y, min(v, y + h - tall))
    return [round(n, 4) for n in (u, v, u + wide, v + tall)]


# ---------------------------------------------------------------------------------------------------------------------
# Shapes made of several boxes
# ---------------------------------------------------------------------------------------------------------------------
class Octagon:
    """An eight-sided column. The four square sides are `flat` wide on each side of the middle and `reach` out."""

    def __init__(self, reach, flat):
        self.reach, self.flat = reach, flat
        self.diagonal_reach = (reach + flat) / math.sqrt(2)
        self.diagonal_flat = (reach - flat) / math.sqrt(2)

    def inset(self, amount):
        return Octagon(self.reach - amount, self.flat - amount * math.tan(math.pi / 8))

    def sides(self):
        """The matrix, reach and half width of each side. The matrix turns a north side into place."""
        return [(turned(45 * i), *((self.diagonal_reach, self.diagonal_flat) if i % 2 else (self.reach, self.flat))) for i in range(8)]

    def shell(self, section, group, bottom, top, material, lid=False, floor=False, skip=()):
        for i, (at, reach, flat) in enumerate(self.sides()):
            if i in skip:
                continue
            section.box(group, (-flat, bottom, -reach), (flat, top, -reach + 1), material, ("north",), at)
        for shown, y, face in ((lid, top, "up"), (floor, bottom, "down")):
            if not shown:
                continue
            # The corners sit a hair lower than the middle, so that overlapping lids never flicker
            for i, turn in enumerate((0, 45)):
                reach, flat = (self.reach, self.flat) if i == 0 else (self.diagonal_reach, self.diagonal_flat)
                for j, (x, z) in enumerate(((flat, reach), (reach, flat))):
                    lower = (.03 * i + .015 * j) * (1 if face == "up" else -1)
                    section.box(group, (-x, y - lower, -z), (x, y - lower, z), material, (face,), turned(turn))

    def ring(self, section, group, bottom, top, thick, material="beam", gaps=()):
        """Gaps are the sides that make room for a port."""
        for i, (at, reach, flat) in enumerate(self.sides()):
            # Long enough to meet at the outer corner, and shaved slightly on every other side so tops don't flicker
            shave = .02 if i % 2 else 0
            for left, right in ((-flat, -6), (6, flat)) if i in gaps else ((-flat, flat),):
                section.box(group, (left, bottom + shave, -reach), (right, top - shave, -reach + thick), material, ("north", "south", "up", "down"), at)

    def posts(self, section, group, bottom, top, size=3):
        for i in range(8):
            at = turned(45 * i) @ translate(self.flat if i % 2 == 0 else self.diagonal_flat, 0, -(self.reach if i % 2 == 0 else self.diagonal_reach)) \
                 @ rotate(0, math.radians(-22.5), 0)
            section.box(group, (-size / 2, bottom, -.15), (size / 2, top, size), "beam", ("north", "south", "east", "west"), at)
