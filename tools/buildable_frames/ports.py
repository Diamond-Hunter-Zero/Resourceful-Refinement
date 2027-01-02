"""
The ports that show where a machine takes and gives things. They look the same on every frame and in every stage.

    item input, item output     a shutter, with a blue ring for inputs or an orange one for outputs
    fluid input, fluid output   an open copper pipe, with the same rings
    shaft                       a dark socket with the end of a shaft in it
    lux socket                  a dark plate edged with hazard stripes

In Blockbench a port is a folder inside a section, named "port: <kind>". Copy one to add a port. The box called "port" is
its middle: it has a single face, which tells the exporter which way the port points.
"""
import math

import numpy as np

from panels import BOARD, COPPER, IRON, RUBBER, STEEL, colours
from preview import rotate, translate

KINDS = ("item input", "item output", "fluid input", "fluid output", "shaft", "lux socket")
PREFIX = "port: "

# Set by kit.py, which imports this module
REGIONS, NORMALS, UV_AXES = {}, {}, {}

BLUE = colours("2a5c86", "3a7cb0", "5497c8")
ORANGE = colours("9c5522", "c8742f", "dd9350")

# Turns a port that points north
POINTING = {"north": np.eye(4), "south": rotate(0, math.pi, 0), "east": rotate(0, -math.pi / 2, 0), "west": rotate(0, math.pi / 2, 0),
            "up": rotate(math.pi / 2, 0, 0), "down": rotate(-math.pi / 2, 0, 0)}


def add(section, kind, facing, at, proud=.5):
    """
    Adds a 12x12 port to every stage of a section.

    facing: the side of the machine it is on
    at: the middle of the port, on the surface of the machine. Line it up with the block that pipes connect to
    proud: how far the port stands out, so that no cladding covers it
    """
    if kind not in KINDS:
        raise ValueError(f"{kind} is not one of {KINDS}")
    group = f"{PREFIX}{kind}#{len(section.groups)}"
    place = translate(*at) @ POINTING[facing]
    what, _, direction = kind.partition(" ")
    body = f"port_{what}"

    def box(name, low, high, depth, region, front=True, sides=(), walls=(), inset=0):
        """Depth is counted from the front of the port. Sides are its outer faces, walls the ones that lead into it."""
        low, high = (*low, depth[0] - proud), (*high, depth[1] - proud)
        # Walls stand a hair inside the port, or they would flicker against beams that end in the same place
        inner_low = np.array(low) + .02 * sum(np.minimum(NORMALS[wall], 0) for wall in walls)
        inner_high = np.array(high) + .02 * sum(np.maximum(NORMALS[wall], 0) for wall in walls)
        cube = section.box(group, inner_low, inner_high, faces=(("north",) if front else ()) + sides + walls, at=place)
        cube["name"] = name
        for face in (("north",) if front else ()) + sides + walls:
            shown, corners = _corners(face, low, high, place[:3, :3])
            cube["faces"][shown] = _uv(face, corners, region, proud, inset if face in walls else None)
        return cube

    def edge(name, inset, depth, region, outside):
        """A border one pixel wide."""
        w = 6 - inset
        for low, high, out, into in (((-w, w - 1), (w, w), ("up", "east", "west"), "down"), ((-w, -w), (w, 1 - w), ("down", "east", "west"), "up"),
                                     ((w - 1, 1 - w), (w, w - 1), ("east",), "west"), ((-w, 1 - w), (1 - w, w - 1), ("west",), "east")):
            box(name, low, high, (0, depth), region, sides=out if outside else (), walls=() if outside else (into,), inset=inset)

    # The outer edge, then the inner one, level with each other
    edge("ring" if direction in ("input", "output") else "edge", 0, 3, f"ring_{direction}" if direction in ("input", "output") else body, True)
    edge("rim", 1, 1, body, False)
    box("port", (-4, -4), (4, 4), (1, 2), body)
    section.box(group, (-6, -6, 2.5 - proud), (6, 6, 3 - proud), "liner", ("south",), place)
    if what == "shaft":
        box("shaft", (-2, -2), (2, 2), (0, 1), body, walls=("up", "down", "east", "west"), inset=4)


def _corners(face, low, high, turn):
    """The face's name once the port is turned, and the points where its texture starts and ends before that."""
    normal = NORMALS[face]
    shown = next(name for name, n in NORMALS.items() if np.allclose(n, turn @ normal, atol=1e-4))
    a, a_sign, b, b_sign = UV_AXES[shown]
    along = turn.T @ (np.eye(3)[a] * a_sign + np.eye(3)[b] * b_sign)
    middle, half = (np.array(low) + high) / 2, (np.array(high) - low) / 2
    return shown, (middle + (normal - along) * half, middle + (normal + along) * half, turn.T @ np.eye(3)[a])


def _uv(face, corners, region, proud, inset):
    """
    Finds a face on its port's picture, always in whole pixels. The picture shows the port from the front in its first
    12x12 pixels. The outer sides are the strips to its right and below, and walls repeat the pixels at their front edge.
    """
    x, y, _, _ = REGIONS[region]
    *points, across = corners
    result = []
    for point in points:
        u, v = 6 - point[0], 6 - point[1]
        if face != "north":
            depth, length = point[2] + proud + (12 if inset is None else inset), v if face in ("east", "west") else u
            u, v = (depth, length) if abs(across[2]) > .5 else (length, depth)
        result += [x + u, y + v]
    if any(abs(n - round(n)) > 1e-3 for n in result):
        raise ValueError(f"{region} has a face between pixels: {result}")
    return [int(round(n)) for n in result]


def describe(name, cubes):
    """What the exported model says about a port: its kind, the block it is on and the side it faces."""
    kind = name.removeprefix(PREFIX)
    middles = [cube for cube in cubes if cube["name"] == "port"]
    if kind not in KINDS or len(middles) != 1 or len(middles[0]["faces"]) != 1 or "rotation" in middles[0]:
        raise ValueError(f"'{name}' should be one of {[PREFIX + k for k in KINDS]} and hold one unrotated box called 'port' with a single face")
    middle, (facing,) = middles[0], middles[0]["faces"]
    inwards = POINTING[facing][:3, :3] @ (0, 0, 1)
    point = (np.array(middle["from"]) + middle["to"]) / 2 + inwards * 3
    return {"kind": kind.replace(" ", "_"), "block": [math.floor(c / 16) for c in point], "side": facing}


# ---------------------------------------------------------------------------------------------------------------------
# Texture
# ---------------------------------------------------------------------------------------------------------------------
def paint(paste):
    """Paste takes the name of a region and its pixels. Every picture is laid out as described in _uv()."""
    def draw(name, colours_at, sides=None):
        image = np.zeros((16, 16, 4), np.uint8)
        for v in range(12):
            for u in range(12):
                colour = colours_at(u, v, min(u, v, 11 - u, 11 - v))
                if colour is not None:
                    image[v, u] = (*colour, 255)
        for depth in range(3 if sides else 0):
            image[12 + depth, :12] = image[:12, 12 + depth] = (*sides[depth], 255)
        paste(name, image)

    def metal(u, v, dark, base, light):
        """Lit from the top left."""
        lit = v < 6 and v <= min(u, 11 - u) or u < 6 and u <= min(v, 11 - v)
        grain = (u * 7 + v * 3) % 11 == 0
        return (base if grain else light) if lit else dark if grain else base

    for name, ramp in (("ring_input", BLUE), ("ring_output", ORANGE)):
        draw(name, lambda u, v, edge: metal(u, v, *ramp) if edge == 0 else None, (ramp[1], ramp[1], ramp[0]))

    dark = RUBBER[2], RUBBER[3], RUBBER[5]

    def item(u, v, edge):
        """A shutter in two halves that lock together."""
        if edge < 2:
            return metal(u, v, *dark) if edge else None
        seam = 6 if (v - 2) % 4 < 2 else 5
        if u in (seam, seam - 1):
            return RUBBER[1] if u == seam else IRON[5]
        return IRON[1] if v % 2 else IRON[3] if u < seam else IRON[2]
    draw("port_item", item)

    def fluid(u, v, edge):
        if edge < 2:
            return metal(u, v, COPPER[2], COPPER[3], COPPER[5]) if edge else None
        if edge == 2:
            return COPPER[1] if u == 2 or v == 2 else COPPER[3]  # The far lip catches the light
        return RUBBER[0]
    draw("port_fluid", fluid)

    def shaft(u, v, edge):
        if edge < 2:
            return metal(u, v, *(dark if edge == 0 else (IRON[2], IRON[3], STEEL[3])))
        if edge >= 4:
            return STEEL[4] if u == 4 or v == 4 else STEEL[3]
        return RUBBER[2] if edge == 2 else RUBBER[0]
    draw("port_shaft", shaft, (RUBBER[3], RUBBER[3], RUBBER[2]))

    def lux(u, v, edge):
        """The square emblem of a Lux Socket."""
        if edge == 0:
            return metal(u, v, *dark)
        if edge == 1:
            return RUBBER[1] if (u + v) % 4 > 1 else metal(u, v, *colours("6e4a1c", "96662a", "a8783a"))
        if edge == 4 and not (v == 7 and u in (5, 6)):
            return BOARD[6]
        return BOARD[1] if edge > 4 else RUBBER[3]
    draw("port_lux", lux, (RUBBER[3], RUBBER[3], RUBBER[2]))
