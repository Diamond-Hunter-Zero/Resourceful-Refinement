package com.resourceful_refinement.content.buildable;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Which axes of a buildable can be resized, and how far. */
public final class BuildableSizing {
    public enum Mode { STATIC, HORIZONTAL, VERTICAL, VOLUME }

    public record Range(int min, int max) {
        public Range {
            if (min < 1 || max < min) throw new IllegalArgumentException("Invalid size range " + min + " to " + max);
        }
    }

    private final Mode mode;
    private final Map<BuildAxis, Range> ranges;

    private BuildableSizing(Mode mode, Map<BuildAxis, Range> ranges) {
        this.mode = mode;
        this.ranges = new EnumMap<>(BuildAxis.class);
        this.ranges.putAll(ranges);
    }

    public static BuildableSizing fixed() {
        return new BuildableSizing(Mode.STATIC, Map.of());
    }

    public static BuildableSizing horizontal(int min, int max) {
        return new BuildableSizing(Mode.HORIZONTAL, Map.of(BuildAxis.DEPTH, new Range(min, max)));
    }

    public static BuildableSizing vertical(int min, int max) {
        return new BuildableSizing(Mode.VERTICAL, Map.of(BuildAxis.HEIGHT, new Range(min, max)));
    }

    public static BuildableSizing volume(Range width, Range height, Range depth) {
        return new BuildableSizing(Mode.VOLUME, Map.of(BuildAxis.WIDTH, width, BuildAxis.HEIGHT, height, BuildAxis.DEPTH, depth));
    }

    public Mode mode() {
        return mode;
    }

    public Set<BuildAxis> resizableAxes() {
        return Set.copyOf(ranges.keySet());
    }

    /** The allowed range for an axis. Axes that can't be resized only allow 1. */
    public Range range(BuildAxis axis) {
        return ranges.getOrDefault(axis, new Range(1, 1));
    }

    public boolean allows(BuildableSize size) {
        for (BuildAxis axis : BuildAxis.values()) {
            Range range = range(axis);
            if (size.get(axis) < range.min() || size.get(axis) > range.max()) return false;
        }
        return true;
    }

    public BuildableSize clamp(BuildableSize size) {
        for (BuildAxis axis : BuildAxis.values()) {
            Range range = range(axis);
            size = size.with(axis, Mth.clamp(size.get(axis), range.min(), range.max()));
        }
        return size;
    }

    public BuildableSize min() {
        return new BuildableSize(range(BuildAxis.WIDTH).min(), range(BuildAxis.HEIGHT).min(), range(BuildAxis.DEPTH).min());
    }

    public BuildableSize max() {
        return new BuildableSize(range(BuildAxis.WIDTH).max(), range(BuildAxis.HEIGHT).max(), range(BuildAxis.DEPTH).max());
    }

    public List<BuildableSize> allSizes() {
        List<BuildableSize> sizes = new ArrayList<>();
        for (int w = min().width(); w <= max().width(); w++) {
            for (int h = min().height(); h <= max().height(); h++) {
                for (int d = min().depth(); d <= max().depth(); d++) sizes.add(new BuildableSize(w, h, d));
            }
        }
        return sizes;
    }
}
