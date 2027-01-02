"""Draws buildable frames and the finished machines without starting the game.

    python tools/buildable_frames/preview.py out.png refinery:2:0 refinery:2:1 refinery:2:2 refinery:2:finished

Each view is <machine>:<size>:<stage>. Stages are 0, 1 and 2, or "finished" for the machine itself, whose geometry is
read from the mod's own model classes. Needs Pillow and NumPy.
"""
import json
import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/resourceful_refinement/content"
ASSETS = ROOT / "src/main/resources/assets/resourceful_refinement"
BACKGROUND = (92, 104, 120)

# Corners of each face in (u, v) order: top left, top right, bottom right, bottom left, seen from outside.
# Each corner picks from/to (0/1) on x, y, z.
FACES = {
    "north": ((0, 0, -1), [(1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)]),
    "south": ((0, 0, 1), [(0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)]),
    "east": ((1, 0, 0), [(1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)]),
    "west": ((-1, 0, 0), [(0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)]),
    "up": ((0, 1, 0), [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)]),
    "down": ((0, -1, 0), [(0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)]),
}


def translate(x, y, z):
    m = np.eye(4)
    m[:3, 3] = x, y, z
    return m


def scale(x, y, z):
    return np.diag([x, y, z, 1.0])


def rotate(x, y, z):
    """Radians, in the order that both Minecraft model parts and Blockbench cubes use: x first, then y, then z."""
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    m = np.eye(4)
    m[:3, :3] = (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
                 @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))
    return m


class Scene:
    """Quads in pixels, each with a texture and a tint."""

    def __init__(self):
        self.quads = []

    def quad(self, corners, uvs, texture, tint=(1, 1, 1), glow=0.0):
        self.quads.append((np.array(corners, float), np.array(uvs, float), texture, tint, glow))

    def bounds(self):
        points = np.concatenate([q[0] for q in self.quads])
        return points.min(0), points.max(0)


# ---------------------------------------------------------------------------------------------------------------------
# Finished machines
# ---------------------------------------------------------------------------------------------------------------------
_layers = {}


def layer(path):
    """Boxes of a Java entity model as (matrix, origin, size, texture offset, mirrored)."""
    if path in _layers:
        return _layers[path]
    source = (JAVA / (path + ".java")).read_text(encoding="utf-8")
    source = source[source.index("createBodyLayer"):]
    source = re.sub(r"/\*.*?\*/|//[^\n]*", "", source[:source.index("return LayerDefinition")], flags=re.S)
    source = re.sub(r"(\d)F", r"\1", source)
    number = r"\s*(-?[\d.]+)\s*"
    parts, boxes = {"partdefinition": np.eye(4)}, []
    for statement in source.split(";"):
        found = re.search(r'(?:PartDefinition\s+)?(\w+)?\s*=?\s*(\w+)\.addOrReplaceChild\("', statement)
        if not found:
            continue
        name, parent = found.groups()
        numbers = [float(n) for n in re.findall(r"-?\d+\.?\d*", statement[statement.rindex("PartPose."):].split("(", 1)[1])]
        pose = translate(*numbers[:3]) if numbers else np.eye(4)
        if "offsetAndRotation" in statement:
            pose = pose @ rotate(*numbers[3:6])
        matrix = parts[parent] @ pose
        if name:
            parts[name] = matrix
        offset, mirrored = (0, 0), False
        for call in re.finditer(r"\.(texOffs|mirror|addBox)\(([^()]*)", statement):
            kind, arguments = call.groups()
            if kind == "texOffs":
                offset = tuple(int(a) for a in arguments.split(","))
            elif kind == "mirror":
                mirrored = "false" not in arguments
            else:
                values = [float(v) for v in re.findall(number, arguments.replace(", new CubeDeformation", ""))][:6]
                boxes.append((matrix, values[:3], values[3:], offset, mirrored))
    _layers[path] = boxes
    return boxes


def add_layer(scene, path, matrix, texture, tint=(1, 1, 1)):
    """The matrix maps blocks to blocks. Model space is y-down, sixteen to a block."""
    size = Image.open(ASSETS / "textures/block" / texture).size
    for local, origin, (w, h, d), (u, v), mirrored in layer(path):
        full = matrix @ scale(1 / 16, 1 / 16, 1 / 16) @ local
        x, y, z = origin
        x2, y2, z2 = x + w, y + h, z + d
        if mirrored:
            x, x2 = x2, x
        p = lambda a, b, c: (full @ np.array([a, b, c, 1.0]))[:3] * 16
        rectangles = [
            ([(x, y, z), (x2, y, z), (x2, y2, z), (x, y2, z)], (u + d, v + d, w, h)),
            ([(x2, y, z2), (x, y, z2), (x, y2, z2), (x2, y2, z2)], (u + d + w + d, v + d, w, h)),
            ([(x2, y, z), (x2, y, z2), (x2, y2, z2), (x2, y2, z)], (u + d + w, v + d, d, h)),
            ([(x, y, z2), (x, y, z), (x, y2, z), (x, y2, z2)], (u, v + d, d, h)),
            ([(x, y, z2), (x2, y, z2), (x2, y, z), (x, y, z)], (u + d, v, w, d)),
            ([(x, y2, z), (x2, y2, z), (x2, y2, z2), (x, y2, z2)], (u + d + w, v + d, w, -d)),
        ]
        for corners, (a, b, dw, dh) in rectangles:
            if not dw or not dh:
                continue
            if mirrored:
                corners = [corners[i] for i in (1, 0, 3, 2)]
                a, dw = a + dw, -dw
            uv = [(a, b), (a + dw, b), (a + dw, b + dh), (a, b + dh)]
            scene.quad([p(*c) for c in corners], [(s / size[0], t / size[1]) for s, t in uv], ASSETS / "textures/block" / texture, tint)


def finished(machine, size):
    scene = Scene()
    if machine == "refinery":
        base = translate(.5, 0, 1.5) @ scale(-1, -1, 1) @ translate(0, -1.5, 0)
        at = lambda y: base @ translate(0, -y, 0)
        add_layer(scene, "refinery/rendering/RefineryBaseModel", at(0), "fluid_refinery.png")
        for i in range(size):
            add_layer(scene, "refinery/rendering/RefineryMiddleModel", at(i + 1), "fluid_refinery.png")
            add_layer(scene, "refinery/rendering/RefineryBlenderModel", at(i + 1), "fluid_refinery.png")
        add_layer(scene, "refinery/rendering/RefineryTopModel", at(size + 1), "fluid_refinery.png")
    elif machine == "fracking":
        base = translate(.5, 1.5, .5) @ scale(1, -1, -1)
        add_layer(scene, "fracking_pump/FrackingPumpBaseModel", base, "fracking_pump.png")
        for i in range(size * 2):
            add_layer(scene, "fracking_pump/FrackingPumpShaftModel", base @ translate(0, -3 - i, 0), "fracking_pump.png")
        top = base @ translate(0, -3 - size * 2, 0)
        add_layer(scene, "fracking_pump/FrackingPumpTopModel", top, "fracking_pump.png")
        for i in range(size):
            add_layer(scene, "fracking_pump/FrackingPumpCounterweightModel", top @ translate(0, i + 1, 0), "fracking_pump.png")
    elif machine == "cyclotron":
        base = translate(.5, .5, .5) @ scale(1, -1, -1) @ rotate(0, math.pi, 0)
        add_layer(scene, "cyclotron_forge/CyclotronFrontModel", base, "cyclotron/cyclotron_forge.png")
        for i in range(size):
            add_layer(scene, "cyclotron_forge/CyclotronCoilModel", base @ translate(0, 0, i + 1),
                      "cyclotron/cyclotron_coil.png" if i % 2 else "cyclotron/cyclotron_coil_window.png")
        add_layer(scene, "cyclotron_forge/CyclotronBackModel", base @ translate(0, 0, size + 1), "cyclotron/cyclotron_forge.png")
    elif machine == "drill":
        add_layer(scene, "drill_pylon/DrillPylonModel", translate(.5, .5, .5) @ scale(1, -1, -1) @ rotate(0, math.pi, 0), "drill_pylon.png")
    return scene


# ---------------------------------------------------------------------------------------------------------------------
# Frames
# ---------------------------------------------------------------------------------------------------------------------
STAGE_GROUPS = [["skeleton", "ports"], ["skeleton", "ports", "clad_1"], ["skeleton", "ports", "clad_1", "clad_2"]]


def frame(model, texture, size, groups, tints=None):
    """Draws an exported frame model. Tints maps a group to (colour, glow)."""
    scene = Scene()
    offset = 0
    axis = {"height": 1, "depth": 2}[model["axis"]]
    for section in model["sections"]:
        for _ in range(size if section.get("repeated") else 1):
            shift = np.zeros(3)
            shift[axis] = offset
            for group in groups:
                tint, glow = (tints or {}).get(group, ((1, 1, 1), 0))
                for cube in section["groups"].get(group, []):
                    add_cube(scene, cube, shift, texture, tint, glow)
            offset += section["length"]
    return scene


def add_cube(scene, cube, shift, texture, tint, glow):
    ends = np.array([cube["from"], cube["to"]], float)
    matrix = np.eye(4)
    if "rotation" in cube:
        pivot = cube["origin"]
        matrix = translate(*pivot) @ rotate(*(math.radians(a) for a in cube["rotation"])) @ translate(*(-p for p in pivot))
    for face, (u1, v1, u2, v2) in cube["faces"].items():
        corners = [matrix[:3, :3] @ np.array([ends[c[i]][i] for i in range(3)]) + matrix[:3, 3] + shift for c in FACES[face][1]]
        scene.quad(corners, [(u / 256, v / 256) for u, v in [(u1, v1), (u2, v1), (u2, v2), (u1, v2)]], texture, tint, glow)


# ---------------------------------------------------------------------------------------------------------------------
# Drawing
# ---------------------------------------------------------------------------------------------------------------------
_textures = {}


def pixels(path):
    if path not in _textures:
        _textures[path] = np.asarray(Image.open(path).convert("RGBA"), float) / 255
    return _textures[path]


def draw(scene, width, height, yaw=35, pitch=22, box=None, two_sided=False, samples=2):
    """Perspective view from the front right (yaw 35). The box, if given, is what the camera frames."""
    w, h = width * samples, height * samples
    low, high = box or scene.bounds()
    centre, radius = (low + high) / 2, np.linalg.norm(high - low) / 2
    a, b = math.radians(yaw), math.radians(pitch)
    forward = np.array([-math.sin(a) * math.cos(b), -math.sin(b), math.cos(a) * math.cos(b)])
    right = np.cross(forward, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, forward)
    distance, focal = radius * 3.6, 3.55 * min(w, h) / 2 / 1.02
    eye = centre - forward * distance
    colour = np.empty((h, w, 3))
    colour[:] = np.array(BACKGROUND) / 255 * (1.12 - .3 * np.linspace(0, 1, h))[:, None, None]
    depth = np.full((h, w), np.inf)

    for corners, uvs, texture, tint, glow in scene.quads:
        relative = corners - eye
        view = np.stack([relative @ right, relative @ up, relative @ forward], 1)
        if (view[:, 2] < 1).any():
            continue
        screen = np.stack([w / 2 + view[:, 0] / view[:, 2] * focal, h / 2 - view[:, 1] / view[:, 2] * focal], 1)
        normal = np.cross(corners[1] - corners[0], corners[3] - corners[0])
        length = np.linalg.norm(normal)
        if length < 1e-6:
            continue
        normal = -normal / length
        area = np.cross(screen[1] - screen[0], screen[2] - screen[0])
        if abs(area) < 1e-6:
            continue
        # About what the game gives block models: tops brightest, then north and south, then east and west
        shade = normal[0] ** 2 * .62 + normal[2] ** 2 * .8 + normal[1] ** 2 * (1 if normal[1] > 0 else .5)
        image = pixels(texture)
        for i, j, k in ((0, 1, 2), (0, 2, 3)):
            p, q, r = screen[i], screen[j], screen[k]
            total = (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0])
            if abs(total) < 1e-9 or (total < 0 and not two_sided):
                continue
            x1, x2 = max(0, int(min(p[0], q[0], r[0]))), min(w, int(max(p[0], q[0], r[0])) + 2)
            y1, y2 = max(0, int(min(p[1], q[1], r[1]))), min(h, int(max(p[1], q[1], r[1])) + 2)
            if x1 >= x2 or y1 >= y2:
                continue
            xs, ys = np.meshgrid(np.arange(x1, x2) + .5, np.arange(y1, y2) + .5)
            wq = ((xs - p[0]) * (r[1] - p[1]) - (ys - p[1]) * (r[0] - p[0])) / total
            wr = ((q[0] - p[0]) * (ys - p[1]) - (q[1] - p[1]) * (xs - p[0])) / total
            wp = 1 - wq - wr
            inside = (wp >= -1e-6) & (wq >= -1e-6) & (wr >= -1e-6)
            if not inside.any():
                continue
            inverse = wp / view[i, 2] + wq / view[j, 2] + wr / view[k, 2]
            z = 1 / inverse
            u, v = ((wp * uvs[i, n] / view[i, 2] + wq * uvs[j, n] / view[j, 2] + wr * uvs[k, n] / view[k, 2]) * z for n in (0, 1))
            texel = image[np.clip((v * image.shape[0]).astype(int), 0, image.shape[0] - 1), np.clip((u * image.shape[1]).astype(int), 0, image.shape[1] - 1)]
            visible = inside & (texel[..., 3] > .1) & (z < depth[y1:y2, x1:x2])
            lit = texel[..., :3] * np.array(tint) * (shade + (1 - shade) * glow) + np.array(tint) * glow * .25
            colour[y1:y2, x1:x2][visible] = np.clip(lit[visible], 0, 1)
            depth[y1:y2, x1:x2][visible] = z[visible]
    image = Image.fromarray((colour * 255).astype(np.uint8))
    return image.resize((width, height), Image.Resampling.BOX)


def sheet(images, labels, columns, path):
    w, h = images[0].size
    rows = -(-len(images) // columns)
    result = Image.new("RGB", (w * columns, h * rows))
    pen = ImageDraw.Draw(result)
    for i, image in enumerate(images):
        x, y = i % columns * w, i // columns * h
        result.paste(image, (x, y))
        pen.text((x + 8, y + 6), labels[i], fill="white")
    result.save(path)


def main():
    output, views = sys.argv[1], sys.argv[2:]
    images, labels = [], []
    texture = ASSETS / "textures/block/buildable_frame.png"
    names = {"refinery": "fluid_refinery", "fracking": "fracking_pump", "cyclotron": "cyclotron_forge", "drill": "drill_pylon"}
    for view in views:
        machine, size, stage = view.split(":")[:3]
        whole = finished(machine, int(size))
        if stage == "finished":
            scene = whole
        else:
            model = json.loads((ASSETS / "buildable_frames" / (names[machine] + ".json")).read_text())
            scene = frame(model, texture, int(size), STAGE_GROUPS[int(stage)])
        images.append(draw(scene, 480, 480, box=whole.bounds()))
        labels.append(view)
    sheet(images, labels, min(4, len(images)), output)


if __name__ == "__main__":
    main()
