package com.resourceful_refinement.content.buildable.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The frame model of each buildable, loaded from {@code assets/<namespace>/buildable_frames/<buildable>.json}. They are
 * exported from Blockbench by {@code tools/buildable_frames/frames.py}.
 */
public final class FrameModels extends SimpleJsonResourceReloadListener {
    public static final FrameModels INSTANCE = new FrameModels();
    /** The corners of each face, clockwise from the texture's top left. A 1 takes that axis from the end of the box. */
    private static final Map<Direction, int[][]> CORNERS = Map.of(
            Direction.NORTH, new int[][]{{1, 1, 0}, {0, 1, 0}, {0, 0, 0}, {1, 0, 0}},
            Direction.SOUTH, new int[][]{{0, 1, 1}, {1, 1, 1}, {1, 0, 1}, {0, 0, 1}},
            Direction.EAST, new int[][]{{1, 1, 1}, {1, 1, 0}, {1, 0, 0}, {1, 0, 1}},
            Direction.WEST, new int[][]{{0, 1, 0}, {0, 1, 1}, {0, 0, 1}, {0, 0, 0}},
            Direction.UP, new int[][]{{0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}},
            Direction.DOWN, new int[][]{{0, 0, 1}, {1, 0, 1}, {1, 0, 0}, {0, 0, 0}});
    private static final float SHEET_SIZE = 256;

    private Map<ResourceLocation, FrameModel> models = Map.of();

    private FrameModels() {
        super(new Gson(), "buildable_frames");
    }

    /** Null if the buildable has no frame model. Its frames are then invisible. */
    public @Nullable FrameModel get(ResourceLocation buildable) {
        return models.get(buildable);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        Map<ResourceLocation, FrameModel> loaded = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                loaded.put(id, FrameModel.read(GsonHelper.convertToJsonObject(json, "frame model")));
            } catch (RuntimeException e) {
                ResourcefulRefinementMain.LOGGER.error("[Buildables] Could not read the frame model {}: {}", id, e.getMessage());
            }
        });
        for (BuildableDefinition definition : ModBuildables.REGISTRY) {
            ResourceLocation id = ModBuildables.REGISTRY.getKey(definition);
            if (!loaded.containsKey(id)) ResourcefulRefinementMain.LOGGER.warn("[Buildables] {} has no frame model, so its frames will be invisible", id);
        }
        models = Map.copyOf(loaded);
    }

    /** Sections in order along the axis. Their boxes start at 0, with the front to the north and the controller's block at the origin. */
    public record FrameModel(BuildAxis axis, List<Section> sections) {
        private static FrameModel read(JsonObject json) {
            BuildAxis axis = BuildAxis.valueOf(GsonHelper.getAsString(json, "axis").toUpperCase(java.util.Locale.ROOT));
            List<Section> sections = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "sections")) {
                JsonObject section = element.getAsJsonObject();
                JsonObject groups = GsonHelper.getAsJsonObject(section, "groups");
                sections.add(new Section(GsonHelper.getAsBoolean(section, "repeated", false), GsonHelper.getAsFloat(section, "length") / 16,
                        Mesh.read(groups, "skeleton"), Mesh.read(groups, "ports"), List.of(Mesh.read(groups, "clad_1"), Mesh.read(groups, "clad_2"))));
            }
            return new FrameModel(axis, List.copyOf(sections));
        }

        /** Every section of a frame with the given number of repeats. */
        public List<Section> laidOut(int repeats) {
            List<Section> all = new ArrayList<>();
            for (Section section : sections) {
                for (int i = 0; i < (section.repeated() ? repeats : 1); i++) all.add(section);
            }
            return all;
        }
    }

    /** @param length in blocks */
    public record Section(boolean repeated, float length, Mesh skeleton, Mesh ports, List<Mesh> cladding) {}

    /** Four corners per face, wound for drawing. The normals array has one entry per face. */
    public record Mesh(Vector3f[] corners, float[] us, float[] vs, Vector3f[] normals) {
        private static Mesh read(JsonObject groups, String group) {
            List<Vector3f> corners = new ArrayList<>();
            List<float[]> uvs = new ArrayList<>();
            List<Vector3f> normals = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(groups, group, new JsonArray())) {
                JsonObject cube = element.getAsJsonObject();
                Vector3f[] ends = {vector(cube, "from"), vector(cube, "to")};
                Matrix4f place = new Matrix4f().scale(1 / 16f);
                if (cube.has("rotation")) {
                    Vector3f origin = vector(cube, "origin");
                    Vector3f degrees = vector(cube, "rotation");
                    place.translate(origin)
                            .rotate(new Quaternionf().rotationZYX((float) Math.toRadians(degrees.z), (float) Math.toRadians(degrees.y), (float) Math.toRadians(degrees.x)))
                            .translate(-origin.x, -origin.y, -origin.z);
                }
                for (Map.Entry<String, JsonElement> face : GsonHelper.getAsJsonObject(cube, "faces").entrySet()) {
                    Direction direction = Direction.byName(face.getKey());
                    if (direction == null) throw new IllegalArgumentException("unknown face '" + face.getKey() + "'");
                    JsonArray uv = face.getValue().getAsJsonArray();
                    float u1 = uv.get(0).getAsFloat(), v1 = uv.get(1).getAsFloat(), u2 = uv.get(2).getAsFloat(), v2 = uv.get(3).getAsFloat();
                    float[][] corner = {{u1, v1}, {u2, v1}, {u2, v2}, {u1, v2}};
                    for (int i = 3; i >= 0; i--) {  // Visible faces are drawn anticlockwise
                        int[] ending = CORNERS.get(direction)[i];
                        corners.add(place.transformPosition(new Vector3f(ends[ending[0]].x, ends[ending[1]].y, ends[ending[2]].z)));
                        uvs.add(corner[i]);
                    }
                    normals.add(place.transformDirection(direction.step()).normalize());
                }
            }
            float[] us = new float[uvs.size()], vs = new float[uvs.size()];
            for (int i = 0; i < us.length; i++) {
                us[i] = uvs.get(i)[0] / SHEET_SIZE;
                vs[i] = uvs.get(i)[1] / SHEET_SIZE;
            }
            return new Mesh(corners.toArray(Vector3f[]::new), us, vs, normals.toArray(Vector3f[]::new));
        }

        private static Vector3f vector(JsonObject json, String name) {
            JsonArray array = GsonHelper.getAsJsonArray(json, name);
            return new Vector3f(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
        }

        void draw(PoseStack.Pose pose, VertexConsumer buffer, int colour, int light) {
            Vector3f normal = new Vector3f(), corner = new Vector3f();
            for (int i = 0; i < corners.length; i++) {
                if (i % 4 == 0) pose.transformNormal(normals[i / 4], normal);
                pose.pose().transformPosition(corners[i], corner);
                buffer.addVertex(corner.x, corner.y, corner.z, colour, us[i], vs[i], OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
            }
        }
    }
}
