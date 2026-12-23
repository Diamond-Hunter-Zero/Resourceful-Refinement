"""
Builds the frame models. See "Buildable Frame Models" in the design docs.

    python tools/buildable_frames/frames.py generate [--force] [machine ...]   writes Blockbench models from the code below
    python tools/buildable_frames/frames.py export                             turns the Blockbench models into game files
    python tools/buildable_frames/frames.py texture [--force]                  paints the steel sheet

The Blockbench models and the texture may be edited by hand, so nothing overwrites them without --force.
"""
import base64
import io
import json
import math
import sys
import uuid
from pathlib import Path

from PIL import Image

sys.dont_write_bytecode = True
import ports
from kit import SHEET, SIDES, Octagon, Section, paint_sheet, turned
from preview import ASSETS, ROOT, rotate, translate

MODELS = ROOT.parents[2] / "Blockbench Models/Resourceful Refinement/Buildable Frames"
TEXTURE = ASSETS / "textures/block/buildable_frame.png"
EXPORTS = ASSETS / "buildable_frames"
GROUPS = ("skeleton", "clad_1", "clad_2")
QUARTERS = [turned(90 * i) for i in range(4)]
CORNERS = [(x, z) for x in (-1, 1) for z in (-1, 1)]


# ---------------------------------------------------------------------------------------------------------------------
# Fluid Refinery
# ---------------------------------------------------------------------------------------------------------------------
def refinery():
    centre = (8, 0, 24)

    def posts(s, ends=()):
        for x, z in CORNERS:
            s.box("skeleton", (24 * x, 0, 24 * z), (20 * x, 16, 20 * z), faces=SIDES + ends)

    base = Section("base", 16, centre)
    posts(base, ("down",))
    base.box("skeleton", (-20, 1, -20), (20, 13, 20), "liner", SIDES + ("up", "down"))
    for i, at in enumerate(QUARTERS):
        base.box("skeleton", (-20, 0, -24), (20, 3, -21), at=at)
        base.box("skeleton", (-20, 13, -24), (20, 16, -21), at=at)
        for x in (-1, 1):  # Burners fill the corners
            base.box("skeleton", (10 * x, 3, -24), (12 * x, 13, -22), at=at)
            for y in (5, 9):
                base.box("skeleton", (12 * x, y, -23), (20 * x, y + 2, -21), "strut", at=at)
            base.box("clad_2", (12 * x, 3, -23.4), (20 * x, 13, -23), "vent", ("north",), at)
        if i:
            base.strut("skeleton", (-10, 3), (10, 13), plane=-22.6, at=at)
        base.box("clad_1", (-20, 1, -21), (20, 15, -20), "lattice", ("north",), at)
        base.box("clad_2", (-20, 0, -23), (20, 16, -22), "plate", ("north",), at)
    for x in (-7, 5):  # The port
        base.box("skeleton", (x, 3, -24), (x + 2, 13, -22))
    ports.add(base, "fluid output", "north", (0, 8, -24))
    ports.add(base, "shaft", "down", (0, 0, 0), proud=.05)

    # The floor of the tank, which shows through its open sides
    base.box("clad_1", (-20, 13, -20), (20, 13.4, 20), "lattice", ("up",))
    base.box("clad_2", (-20, 13, -20), (20, 14, 20), "plate", ("up",))
    for at in QUARTERS:
        base.box("skeleton", (-6, 13, -6), (4, 15, -4), at=at)  # The mount for the shaft

    def tank(s, height, glass):
        """The open sides above the base: thin pillars first, then the edges of the glass."""
        for at in QUARTERS:
            for x in (-1, 1):
                s.box("clad_1", (6 * x, 0, -23), (8 * x, height, -21), faces=SIDES, at=at)
            for x in (-20, -6, 8):
                s.box("clad_2", (x, 0, -22.1), (x + 12, height, -22), (glass, 0, 0), ("north", "south"), at)

    middle = Section("middle", 16, centre, repeated=True)
    posts(middle)
    tank(middle, 16, "glass")

    top = Section("top", 16, centre)
    posts(top, ("up",))
    tank(top, 12, "glass_top")
    for at in QUARTERS:
        top.box("skeleton", (-20, 12, -24), (20, 16, -20), at=at)
        top.box("skeleton", (-1, 13.2, -20), (1, 15.2, -6), at=at)  # These hold the shaft
    ports.add(top, "shaft", "up", (0, 15.2, 0))
    for x in (-1, 1):  # Tanks at the back, vaults at the front
        ports.add(top, "fluid input", "up", (16 * x, 16, 16))
        ports.add(top, "item input", "east" if x > 0 else "west", (24 * x, 8, -16))
        top.box("skeleton", (10 * x, 13, -20), (12 * x, 15.5, -10))
        top.box("skeleton", (10 * x, 13, -10), (20 * x, 15.5, -8))
        top.box("clad_2", (12 * x, 14.6, -20), (20 * x, 15, -10), "vent", ("up", "down"))
    return "height", [base, middle, top]


# ---------------------------------------------------------------------------------------------------------------------
# Cyclotron
# ---------------------------------------------------------------------------------------------------------------------
def cyclotron():
    centre = (8, 8, 0)
    around = [rotate(0, 0, math.radians(90 * i)) for i in range(4)]  # Turns the top into each long side

    def cap(name, front):
        s = Section(name, 16, centre)
        flip = translate(0, 0, 16) @ rotate(0, math.pi, 0) if not front else translate(0, 0, 0)
        # Built facing the front, with the outside at 0
        s.box("skeleton", (-20, -20, 4), (20, 20, 16), "liner", SIDES[:1] + ("south", "east", "west", "up", "down"), flip)
        # The lattice leaves the electronics showing
        for x in (-1, 1):
            s.box("clad_1", (21 * x, -21, 3), (9 * x, 21, 4), "lattice", ("north",), flip)
            for y in (-1, 1) if front else ():
                s.box("clad_1", (-9, 21 * y, 3), (9, 15 * y, 4), "lattice", ("north",), flip)
        s.box("clad_2", (-23, -23, 1), (23, 23, 15), "plate", ("north", "south", "east", "west", "up", "down"), flip)
        for x in (-1, 1):
            for y in (-1, 1):
                s.box("skeleton", (24 * x, 24 * y, 0), (20 * x, 20 * y, 16), at=flip)
        for i, side in enumerate(around):
            at = flip @ side
            s.box("skeleton", (-20, 20, 0), (20, 24, 4), at=at)
            s.box("skeleton", (-20, 21, 13), (20, 24, 16), at=at)
            for x in (-1, 1):
                s.box("skeleton", (7 * x, 22, 4), (9 * x, 24, 13), at=at)
                s.box("clad_1", (21 * x, 20, 3), (8 * x, 21, 14), "lattice", ("up",), at)
            # Electronics beside every other socket
            s.box("skeleton", (9, 20, 4), (19, 21.5, 13), ("electronics", 1 + 31 * (i // 2), 34 if i // 2 else 3), ("up",), at) if i % 2 == 0 else None
        for facing, x, y in (("up", 0, 24), ("down", 0, -24), ("east", 24, 0), ("west", -24, 0)):
            ports.add(s, "lux socket", facing, (x, y, 8))
        return s, flip

    front, _ = cap("output_cap", True)
    for x in (-1, 1):  # The control panel, with a brace out to each corner
        front.box("skeleton", (10 * x, -16, 0), (8 * x, 16, 2.5))
        front.box("skeleton", (-8, 16 * x, 0), (8, 14 * x, 2.5))
        for y in (-1, 1):
            front.strut("skeleton", (10 * x, 9 * y), (21 * x, 21 * y), plane=1.4)
        front.box("skeleton", (10 * x, 7, .5), (20 * x, 9, 2.5), "strut")
        front.box("skeleton", (10 * x, -9, .5), (20 * x, -7, 2.5), "strut")
    front.box("skeleton", (-8, -14, 2.5), (8, 14, 3), ("electronics", 8, 34), ("north",))
    front.box("clad_2", (-8, -8, .6), (8, 8, 1), "hatch", ("north",))
    for y in (-1, 1):
        front.box("clad_2", (-8, 14 * y, .6), (8, 8 * y, 1), "vent", ("north",))

    ports.add(front, "item output", "north", (16, 0, 0))
    ports.add(front, "fluid output", "north", (-16, 0, 0))

    back, flip = cap("input_cap", False)
    for x in (-1, 1):  # The shaft, vaults above and tanks below
        back.box("skeleton", (10 * x, -20, 0), (8 * x, 20, 2.5), at=flip)
        for y in (-10, 8):
            back.box("skeleton", (-8, y, 0), (8, y + 2, 2.5), at=flip)
        back.box("skeleton", (10 * x, -6, .5), (20 * x, -4, 2.5), "strut", at=flip)
        back.box("skeleton", (10 * x, 5, .5), (20 * x, 7, 2.5), "strut", at=flip)
        back.box("skeleton", (10 * x, -4, 2.5), (20 * x, 5, 3), ("mechanics", 35, 41 if x > 0 else 1), ("north",), flip)
        ports.add(back, "item input", "south", (16 * x, 16, 16))
        ports.add(back, "fluid input", "south", (16 * x, -16, 16))
    ports.add(back, "shaft", "south", (0, 0, 16))
    back.box("skeleton", (-8, 10, 2.5), (8, 20, 3), ("electronics", 32, 5), ("north",), flip)
    back.box("skeleton", (-8, -20, 2.5), (8, -10, 3), ("electronics", 48, 22), ("north",), flip)

    coil = Section("coil", 16, centre, repeated=True)
    coil.box("skeleton", (-19, -19, 0), (19, 19, 16), "liner", ("east", "west", "up", "down"))
    coil.box("clad_1", (-20, -20, 0), (20, 20, 16), "lattice", ("east", "west", "up", "down"))
    coil.box("clad_2", (-22, -22, 0), (22, 22, 16), "plate", ("east", "west", "up", "down"))
    for x in (-1, 1):
        for y in (-1, 1):
            coil.box("skeleton", (23 * x, 23 * y, 0), (19 * x, 19 * y, 16), faces=("east", "west", "up", "down"))
    for at in around:
        for z in (0, 14):
            coil.box("skeleton", (-19, 20, z), (19, 23, z + 2), at=at)
        for x in (-1, 1):
            coil.strut("skeleton", (0, -2), (19 * x, -14), plane=-21.6, at=at @ rotate(math.pi / 2, 0, 0))
    return "depth", [front, coil, back]


# ---------------------------------------------------------------------------------------------------------------------
# Fracking Pylon
# ---------------------------------------------------------------------------------------------------------------------
def fracking():
    centre = (8, 0, 8)
    ring = Octagon(21, 8.7)

    def column(s, half, bottom, top, post, liner, clads, lattice=None):
        for x, z in CORNERS:
            s.box("skeleton", (half * x, bottom, half * z), ((half - post) * x, top, (half - post) * z))
        s.box("skeleton", (-liner, bottom, -liner), (liner, top, liner), "liner", SIDES)
        for low, high in lattice or ((bottom, top),):
            s.box("clad_1", (-clads[0], low, -clads[0]), (clads[0], high, clads[0]), "lattice", SIDES)
        s.box("clad_2", (-clads[1], bottom, -clads[1]), (clads[1], top, clads[1]), "plate", SIDES)

    base = Section("base", 48, centre)
    column(base, 8, 0, 48, 3, 5, (5.8, 7), ((0, 18), (30, 48)))
    for i, at in enumerate(QUARTERS):
        # Machinery in the upper two storeys. The lattice leaves the lower of them open
        base.box("skeleton", (-5, 18, -5.5), (5, 30, -5), ("mechanics", 35, 41 if i % 2 else 1), ("north",), at)
        base.box("skeleton", (-5, 33, -5.5), (5, 45, -5), ("mechanics", 35, 13 if i % 2 else 28), ("north",), at)
        for y in (0, 15, 30, 45):
            base.box("skeleton", (-5, y, -8), (5, y + 3, -5), at=at)
        for y in (18, 33):
            up = (i + y // 15) % 2
            base.strut("skeleton", (-5, y + 12 * up), (5, y + 12 - 12 * up), plane=-6.9, depth=1.5, at=at)
    base.box("skeleton", (-5, 0, -5), (5, .5, 5), "liner", ("down",))
    ports.add(base, "fluid output", "north", (0, 8, -8))
    ports.add(base, "fluid input", "south", (0, 8, 8))
    for x, side in ((8, "east"), (-8, "west")):
        ports.add(base, "shaft", side, (x, 8, 0))
    # The meter box
    for y in (21, 34):
        base.box("skeleton", (-19, y, -5), (-8, y + 2, 5))
    for z in (-5, 3):
        for x in (-19, -10):
            base.box("skeleton", (x, 23, z), (x + 2, 34, z + 2))
    base.box("skeleton", (-17, 23, -3), (-8, 34, 3), "liner", ("north", "south", "west"))
    base.box("skeleton", (-17, 23, -3.3), (-8, 34, 3.3), ("electronics", 2, 2), ("north", "south"))
    base.box("clad_1", (-17.6, 23, -3), (-8, 34, 3), "lattice", ("west",))
    base.box("clad_2", (-18.4, 23, -4.4), (-8, 34, 4.4), "plate", ("north", "south", "west"))
    # The legs, which match the finished pylon's
    for at in QUARTERS:
        leg = at @ translate(14.5, 10, -14.5) @ rotate(math.radians(-45), math.radians(-45), 0)
        base.box("skeleton", (-2.5, -3, -11), (2.5, 2, 12), at=leg)
        for z in (-7, 6):
            base.box("skeleton", (-3.5, -4, z), (3.5, 3, z + 2), at=leg)
        base.box("clad_1", (-3, -3.5, -5), (3, 2.5, 6), "lattice", at=leg)
        base.box("clad_2", (-3.4, -3.9, -5), (3.4, 2.9, 6), "plate", at=leg)
        base.box("skeleton", (16, 0, -24), (24, 4, -16), at=at)
        base.box("skeleton", (16.5, -16, -23.5), (23.5, 0, -16.5), faces=SIDES + ("down",), at=at)
        base.box("skeleton", (-10, 13, -15), (10, 15, -13), "strut", at=at)

    pole = Section("pole", 16, centre, repeated=True)
    column(pole, 7, 0, 16, 2, 5, (5.5, 6))
    for i, at in enumerate(QUARTERS):
        pole.box("skeleton", (-5, 0, -7), (5, 2, -5), at=at)
        if i % 2 == 0:
            pole.box("skeleton", (-5, 0, -5.3), (5, 16, -5), ("mechanics", 53 if i else 49, 0), ("north",), at)
        pole.strut("skeleton", (-5, 2 + 14 * (i % 2)), (5, 16 - 14 * (i % 2)), plane=-5.9, depth=1.5, at=at)

    def bevel(name, direction):
        """The sloped rim at one end of the counterweight."""
        s = Section(name, 0, centre)
        rim = Octagon(15, 6.2)
        rim.ring(s, "skeleton", *sorted((4 * direction, 6 * direction)), 2.5)
        slope = math.hypot(6, 6)
        for i, ((at, reach, flat), (_, inner, inner_flat)) in enumerate(zip(ring.sides(), rim.sides())):
            # From the wide ring at the middle of a side to the narrow one
            tilt = at @ translate(0, 0, -reach) @ rotate(math.radians(45 * direction), 0, 0)
            for group, material, sunk in (("skeleton", "liner", 3), ("clad_1", "lattice", 2), ("clad_2", "plate", .8)):
                low, high = sorted((0, slope * direction))
                s.box(group, (-flat + 1, low, sunk), (flat - 1, high, sunk + .1), material, ("north",), tilt)
            edge = at @ translate(flat, 0, -reach)
            # The ridge runs from one octagon's corner to the other's
            to = (inner_flat - flat, 6 * direction, reach - inner)
            length = math.sqrt(sum(c * c for c in to))
            yaw, pitch = math.atan2(to[0], to[2]), math.asin(to[1] / length)
            s.box("skeleton", (-1.2, -1.2, 0), (1.2, 1.2, length), at=edge @ rotate(0, yaw, 0) @ rotate(-pitch, 0, 0) @ translate(0, -direction, 0))
        inner = rim.inset(1)
        for group, material, y in (("skeleton", "liner", 3), ("clad_1", "lattice", 4), ("clad_2", "plate", 5)):
            inner.shell(s, group, *sorted((0, y * direction)), material, lid=direction > 0, floor=direction < 0)
        return s

    weight = Section("ring", 16, centre, repeated=True)
    ring.ring(weight, "skeleton", 0, 2.5, 3)
    ring.ring(weight, "skeleton", 13.5, 16, 3)
    ring.posts(weight, "skeleton", 0, 16)
    ring.inset(3).shell(weight, "skeleton", 0, 16, "liner")
    ring.inset(2.4).shell(weight, "clad_1", 0, 16, "lattice")
    ring.inset(1).shell(weight, "clad_2", 0, 16, "plate")
    for i, (at, reach, flat) in enumerate(ring.sides()):
        up = i % 2
        weight.strut("skeleton", (-flat, 2 + 12 * up), (flat, 14 - 12 * up), plane=-reach + 1.3, at=at)

    cap = Section("cap", 16, centre)
    for y in (0, 6):
        for at in QUARTERS:
            cap.box("skeleton", (-8, y, -8), (5, y + 2, -5), at=at)
    for x, z in CORNERS:
        cap.box("skeleton", (8 * x, 2, 8 * z), (5 * x, 6, 5 * z), faces=SIDES)
    cap.box("skeleton", (-5, 2, -5), (5, 6, 5), "liner", SIDES)
    cap.box("clad_1", (-6, 2, -6), (6, 6, 6), "lattice", SIDES)
    cap.box("clad_2", (-7, 2, -7), (7, 6, 7), "plate", SIDES)
    for z in (-4, 2):  # The crossbar
        for y in (6, 9):
            cap.box("skeleton", (-16, y, z), (16, y + 2, z + 2))
    for x in (-1, 1):
        cap.box("skeleton", (18 * x, 6, -4), (16 * x, 11, 4))
        cap.strut("skeleton", (16 * x, 7), (5 * x, -4.5), plane=-1)
    cap.box("skeleton", (-16, 7, -2.5), (16, 10, 2.5), "liner")
    cap.box("clad_1", (-16, 6.6, -3), (16, 10.4, 3), "lattice")
    cap.box("clad_2", (-16, 6.2, -3.6), (16, 10.7, 3.6), "plate")
    return "height", [base, pole, bevel("ring_bottom", -1), weight, bevel("ring_top", 1), cap]


# ---------------------------------------------------------------------------------------------------------------------
# Drill Pylon
# ---------------------------------------------------------------------------------------------------------------------
def drill():
    s = Section("pylon", 64, (8, 0, 8))
    body = Octagon(24, 12)

    # The housing
    body.ring(s, "skeleton", 20, 23, 3, gaps=(0,))
    body.ring(s, "skeleton", 38, 40, 2, gaps=(2, 6))
    body.ring(s, "skeleton", 56, 59, 3)
    body.posts(s, "skeleton", 20, 59)
    for group, material, inset, low, high in (("skeleton", "liner", 3, 21, 60.5), ("clad_1", "lattice", 2.3, 20.8, 61), ("clad_2", "plate", 1, 20.5, 62.5)):
        for bottom in (low, 40):
            top = 40 if bottom < 40 else 58
            body.inset(inset).shell(s, group, bottom, top, material, skip=(0, 2, 4, 6) if group == "clad_1" else ())
        Octagon(19 - inset / 2, 9.5).shell(s, group, high - 2, high, material, lid=True)
        body.inset(inset).shell(s, group, low, low + 1, material, floor=True)
    roof = Octagon(19, 9.5)
    roof.ring(s, "skeleton", 61, 63, 2.5)
    for i, ((at, reach, flat), (_, inner, inner_flat)) in enumerate(zip(body.sides(), roof.sides())):
        to = (inner_flat - flat, 4, reach - inner)
        length = math.sqrt(sum(c * c for c in to))
        s.box("skeleton", (-1.2, -1.2, 0), (1.2, 1.2, length),
              at=at @ translate(flat, 58, -reach + .8) @ rotate(0, math.atan2(to[0], to[2]), 0) @ rotate(-math.asin(4 / length), 0, 0))
        tilt = math.atan2(reach - inner, 4)
        for group, material, sunk in (("skeleton", "liner", 3), ("clad_1", "lattice", 1.8), ("clad_2", "plate", .7)):
            s.box(group, (-flat + 1, 0, sunk), (flat - 1, length, sunk + .1), material, ("north",), at @ translate(0, 59, -reach) @ rotate(tilt, 0, 0))
        up = i % 2
        if i % 2:  # Braced corners
            s.strut("skeleton", (-flat, 23), (flat, 38), plane=-reach + 1.3, at=at)
            s.strut("skeleton", (flat, 40), (-flat, 56), plane=-reach + 1.3, at=at)
        elif i in (0, 4):  # Front and back
            for x in (-1, 1):
                s.strut("skeleton", (0, 23), (12 * x, 38), plane=-reach + 1.3, at=at)
                s.strut("skeleton", (12 * x, 40), (0, 56), plane=-reach + 1.3, at=at)
        if i % 2 == 0:  # Machinery and electronics, which the lattice leaves showing
            lower, upper = (("mechanics", 4, 45), ("electronics", 0, 0)) if i in (0, 4) else (("electronics", 0, 34), ("mechanics", 4, 1))
            s.box("skeleton", (-10.5, 23, -reach + 2.5), (10.5, 38, -reach + 3), lower, ("north",), at)
            s.box("skeleton", (-10.5, 40, -reach + 2.5), (10.5, 56, -reach + 3), upper, ("north",), at)
        if i in (2, 6):  # The shaft inputs
            for x in (-1, 1):
                s.box("skeleton", (8 * x, 32, -reach), (6 * x, 48, -reach + 3), at=at)
                s.box("skeleton", (-6, 39 + 7 * x, -reach), (6, 41 + 7 * x, -reach + 3), at=at)
        s.box("clad_2", (-6, 25 if i else 31, -reach + .7), (6, 36, -reach + 1), "vent", ("north",), at) if i in (0, 4) else None
    for x, z in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s.box("skeleton", (x * 17 - abs(z), 61, z * 17 - abs(x)), (x * 8 + abs(z), 62.8, z * 8 + abs(x)))
    for at in QUARTERS:
        s.box("skeleton", (-8, 61, -8), (6, 63, -6), at=at)
    ports.add(s, "item output", "north", (0, 24, -24))
    ports.add(s, "lux socket", "up", (0, 63.3, 0))
    for x, side in ((24, "east"), (-24, "west")):
        ports.add(s, "shaft", side, (x, 40, 0))
    # The mount for the drill
    for at in QUARTERS:
        s.box("skeleton", (-10, 16, -10), (8, 18, -8), at=at)
    s.box("skeleton", (-8, 16.5, -8), (8, 20, 8), "liner", ("down",))
    # The drill bit. DrillPylonShapes has its collider
    Octagon(7, 2.9).shell(s, "skeleton", 10, 17, "liner")
    for reach, low, high in ((13, 4, 10), (9, -1, 4), (5, -6, -1)):
        tier = Octagon(reach, reach * math.tan(math.pi / 8))
        tier.shell(s, "skeleton", low, high, "beam")
        tier.shell(s, "skeleton", low, high, "plate", lid=True, floor=True, skip=range(8))
        for at, out, _ in tier.sides()[::2] if reach == 5 else tier.sides():  # Teeth
            s.box("skeleton", (-1.5, low - 2.5, -out + .5), (1.5, low, -out + 3.5), "end", at=at)
    for x, z in CORNERS:
        s.box("skeleton", (10 * x, 18, 10 * z), (8 * x, 21, 8 * z), faces=SIDES)

    # The legs, tilted like the finished pylon's
    for i in range(4):
        leg = turned(45 + 90 * i) @ translate(0, -16, -45.2548) @ rotate(math.radians(5), 0, 0)
        foot = turned(45 + 90 * i) @ translate(0, -16, -45.2548) @ turned(-45)
        s.box("skeleton", (-4.5, 0, -4.5), (4.5, 4, 4.5), at=foot)
        s.box("skeleton", (-2.5, 1, -2.5), (2.5, 32, 2.5), faces=SIDES, at=leg)
        s.box("skeleton", (-5, 32, -5), (5, 34, 5), at=leg)
        for y in (46, 77):
            s.box("skeleton", (-5, y, -5), (5, y + 3, 5), at=leg)
        for x, z in CORNERS:
            s.box("skeleton", (5 * x, 34, 5 * z), (3 * x, 78, 3 * z), faces=SIDES, at=leg)
        for group, material, half in (("skeleton", "liner", 3), ("clad_1", "lattice", 3.7), ("clad_2", "plate", 4.4)):
            s.box(group, (-half, 34, -half), (half, 46, half), material, SIDES, leg)
            s.box(group, (-half, 49, -half), (half, 77, half), material, SIDES if group != "clad_1" else ("east", "west"), leg)
        for face in (0, 180):  # The leg's ram
            s.box("skeleton", (-3, 49, -3.3), (3, 77, -3), ("mechanics", 49, 0), ("north",), leg @ turned(face))
        # The arms that hold the housing
        upper = leg @ translate(0, 72, 0) @ rotate(math.radians(5), 0, 0)
        for x, y in CORNERS:
            s.box("skeleton", (4 * x, 4 * y, 5), (2 * x, 2 * y, 24), at=upper)
        for group, material, half in (("skeleton", "liner", 2.2), ("clad_1", "lattice", 2.8), ("clad_2", "plate", 3.5)):
            s.box(group, (-half, -half, 5), (half, half, 24), material, ("east", "west", "up", "down"), upper)
        s.box("skeleton", (-2, -2, 3), (2, 2, 26), at=leg @ translate(0, 35, 0) @ rotate(math.radians(-22.5), 0, 0))
    return "height", [s]


MACHINES = {"fluid_refinery": refinery, "fracking_pump": fracking, "drill_pylon": drill, "cyclotron_forge": cyclotron}


# ---------------------------------------------------------------------------------------------------------------------
# Blockbench
# ---------------------------------------------------------------------------------------------------------------------
def identifier(*parts):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "/".join(map(str, parts))))


def blockbench(name, axis, sections):
    """A generic model with one folder per section, laid end to end, and one folder in it per group and port."""
    elements, outliner, offset = [], [], 0
    along = {"height": 1, "depth": 2}[axis]
    for section in sections:
        folders = []
        for group in (*GROUPS, *(g for g in section.groups if g.startswith(ports.PREFIX))):
            ids = []
            for i, cube in enumerate(section.groups.get(group, [])):
                shift = lambda point: [round(c + offset * (n == along), 4) for n, c in enumerate(point)]
                element = {"name": cube["name"], "box_uv": False, "rescale": False, "locked": False, "from": shift(cube["from"]), "to": shift(cube["to"]),
                           "autouv": 0, "color": GROUPS.index(group) if group in GROUPS else 7, "origin": shift(cube.get("origin", [0, 0, 0])),
                           "faces": {face: {"uv": cube["faces"][face], "texture": 0} if face in cube["faces"] else {"uv": [0, 0, 0, 0], "texture": None}
                                     for face in ("north", "east", "south", "west", "up", "down")},
                           "type": "cube", "uuid": identifier(name, section.name, group, i)}
                if "rotation" in cube:
                    element["rotation"] = cube["rotation"]
                elements.append(element)
                ids.append(element["uuid"])
            folders.append({"name": group.partition("#")[0], "origin": [0, 0, 0], "uuid": identifier(name, section.name, group), "export": True, "isOpen": False,
                            "visibility": True, "autouv": 0, "children": ids})
        label = section.name + (" (repeated)" if section.repeated else "")
        outliner.append({"name": label, "origin": [0, 0, 0], "uuid": identifier(name, section.name), "export": True, "isOpen": True,
                         "visibility": True, "autouv": 0, "children": folders})
        offset += section.length
    image = io.BytesIO()
    Image.open(TEXTURE).save(image, "PNG")
    return {
        "meta": {"format_version": "4.10", "model_format": "free", "box_uv": False},
        "name": name + "_frame", "model_identifier": "", "resolution": {"width": SHEET, "height": SHEET},
        "elements": elements, "outliner": outliner,
        "textures": [{"path": str(TEXTURE), "name": TEXTURE.name, "id": "0", "width": SHEET, "height": SHEET, "uv_width": SHEET, "uv_height": SHEET,
                      "particle": False, "render_mode": "default", "visible": True, "internal": False, "saved": True, "uuid": identifier("texture"),
                      "source": "data:image/png;base64," + base64.b64encode(image.getvalue()).decode()}],
    }


def folders(project):
    """The project's folders with their names. Since version 5, Blockbench keeps the names apart from the tree when it saves."""
    names = {group["uuid"]: group["name"] for group in project.get("groups", [])}

    def named(node):
        if isinstance(node, str):
            return node
        return {**node, "name": node.get("name") or names[node["uuid"]], "children": [named(child) for child in node["children"]]}
    return [named(node) for node in project["outliner"] if isinstance(node, dict)]


def export(name, project):
    """The parts of a Blockbench project that the game needs. Sections go back to starting at 0."""
    axis, original = MACHINES[name]()  # Blockbench drops anything it doesn't know when it saves, so this can't come from the project
    lengths = {section.name: section.length for section in original}
    along = {"height": 1, "depth": 2}[axis]
    elements = {element["uuid"]: element for element in project["elements"]}
    sections, offset = [], 0
    for folder in folders(project):
        section_name = folder["name"].removesuffix(" (repeated)")
        if section_name not in lengths:
            raise ValueError(f"{name}: '{section_name}' is not one of its sections, which are {list(lengths)}")
        section = {"name": section_name, "length": lengths[section_name], "groups": {}}
        if folder["name"].endswith(" (repeated)"):
            section["repeated"] = True
        for group in folder["children"]:
            port = group["name"].startswith(ports.PREFIX)
            if not port and group["name"] not in GROUPS:
                raise ValueError(f"{name}: '{group['name']}' in {section_name} is not a port or one of {GROUPS}")
            cubes, names = [], []
            for child in group["children"]:
                if isinstance(child, dict):
                    raise ValueError(f"{name}: folders inside '{group['name']}' aren't supported")
                element = elements[child]
                back = lambda point: [round(c - offset * (n == along), 3) for n, c in enumerate(point)]
                cube = {"from": back(element["from"]), "to": back(element["to"])}
                if any(element.get("rotation", ())):
                    cube["origin"], cube["rotation"] = back(element["origin"]), [round(a, 3) for a in element["rotation"]]
                cube["faces"] = {face: [round(n, 3) for n in data["uv"]] for face, data in element["faces"].items() if data.get("texture") is not None}
                cubes.append(cube)
                names.append(element["name"])
            if port:
                section.setdefault("ports", []).append(ports.describe(group["name"], [{**cube, "name": n} for cube, n in zip(cubes, names)]))
            section["groups"].setdefault("ports" if port else group["name"], []).extend(cubes)
        sections.append(section)
        offset += lengths[section_name]
    return {"axis": axis, "sections": sections}


def main():
    command, *arguments = sys.argv[1:] or [""]
    force = "--force" in arguments
    names = [a for a in arguments if not a.startswith("--")] or list(MACHINES)
    if command == "texture":
        if TEXTURE.exists() and not force:
            sys.exit(f"{TEXTURE} already exists. Use --force to replace it.")
        paint_sheet().save(TEXTURE)
    elif command == "generate":
        MODELS.mkdir(parents=True, exist_ok=True)
        for name in names:
            path = MODELS / f"{name}_frame.bbmodel"
            if path.exists() and not force:
                print(f"Kept {path.name}, which already exists. Use --force to replace it.")
                continue
            path.write_text(json.dumps(blockbench(name, *MACHINES[name]())), encoding="utf-8")
    elif command == "export":
        EXPORTS.mkdir(parents=True, exist_ok=True)
        for name in names:
            model = export(name, json.loads((MODELS / f"{name}_frame.bbmodel").read_text(encoding="utf-8")))
            (EXPORTS / f"{name}.json").write_text(json.dumps(model, separators=(",", ":")), encoding="utf-8")
            counts = {g: sum(len(s["groups"].get(g, [])) for s in model["sections"]) for g in GROUPS}
            uneven = sum(any(n % 1 for n in face) for s in model["sections"] for cubes in s["groups"].values() for cube in cubes for face in cube["faces"].values())
            if uneven:
                print(f"{name}: {uneven} faces have UVs between pixels, which makes them hard to paint")
            print(name, counts, sum(len(s.get("ports", [])) for s in model["sections"]), "ports")
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
