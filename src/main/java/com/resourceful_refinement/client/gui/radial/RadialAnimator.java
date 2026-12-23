package com.resourceful_refinement.client.gui.radial;

import java.util.Arrays;
import java.util.function.IntPredicate;

/**
 * Where every part of a menu is at a given moment. Purely visual: selection never waits for it. Times are in
 * milliseconds from any fixed starting point, and distances are in texels, not yet snapped to screen pixels.
 */
public final class RadialAnimator {
    private static final double SLIDE_DISTANCE = 14;
    private static final double HOVER_PUSH = 3;
    private static final double ICON_RISE = 3;
    /** How much of the opening time is spent waiting for later segments to start. */
    private static final double STAGGER_SHARE = 0.4;

    /**
     * @param push      distance outwards from the segment's resting place
     * @param highlight 0 at rest, 1 when fully highlighted
     * @param flash     1 at the moment the segment is chosen, fading to 0
     * @param iconLift  distance the icon has moved up from its resting place
     */
    public record Pose(double push, double alpha, double highlight, double flash, double iconAlpha, double iconLift) {}

    /** A value that eases towards its target and can change direction part-way. */
    private static final class Tween {
        private double from, to, start;

        private double at(double now, double duration) {
            return from + (to - from) * easeOut(progress(now, start, duration));
        }

        private void aim(double target, double now, double duration) {
            if (target == to) return;
            from = at(now, duration);
            to = target;
            start = now;
        }
    }

    private final int count;
    private final RadialTimings timings;
    private final boolean reducedMotion;
    private final double openedAt;
    private final Tween[] hover;
    /** When each segment's icon was last replaced by turning the page. */
    private final double[] replacedAt;
    private int chosen = RadialMenuModel.NONE;
    private double flashedAt = Double.NEGATIVE_INFINITY;
    private double closedAt = Double.POSITIVE_INFINITY;
    private boolean confirmed;

    public RadialAnimator(RadialLayout layout, RadialTimings timings, boolean reducedMotion, double now) {
        this.count = layout.count();
        this.timings = timings;
        this.reducedMotion = reducedMotion;
        this.openedAt = now;
        this.hover = new Tween[count];
        for (int i = 0; i < count; i++) hover[i] = new Tween();
        this.replacedAt = new double[count];
        Arrays.fill(replacedAt, Double.NEGATIVE_INFINITY);
    }

    /** Highlights one segment, or none, and lets the others settle. */
    public void highlight(int segment, double now) {
        for (int i = 0; i < count; i++) hover[i].aim(i == segment ? 1 : 0, now, timings.hover());
    }

    /** Brings in a new page's icons, in the same order as when opening. The wedges stay where they are. */
    public void turnPage(IntPredicate replaced, double now) {
        for (int i = 0; i < count; i++) {
            if (replaced.test(i)) replacedAt[i] = now + (reducedMotion ? 0 : timings.open() * STAGGER_SHARE * i / (count - 1));
        }
    }

    /** Flashes a segment that was chosen in a menu that stays open. */
    public void flash(int segment, double now) {
        chosen = segment;
        flashedAt = now;
    }

    public void closeConfirmed(int segment, double now) {
        flash(segment, now);
        confirmed = true;
        closedAt = now;
    }

    public void closeCancelled(double now) {
        confirmed = false;
        closedAt = now;
    }

    public boolean isFinished(double now) {
        return closing(now) >= 1;
    }

    /** Opacity of the hub and the darkened background. */
    public double hubAlpha(double now) {
        return progress(now, openedAt, timings.open() / 2) * (1 - closing(now));
    }

    public Pose pose(int segment, double now) {
        double segmentTime = reducedMotion ? timings.open() : timings.open() * (1 - STAGGER_SHARE);
        double start = reducedMotion ? openedAt : openedAt + timings.open() * STAGGER_SHARE * segment / (count - 1);
        double opening = progress(now, start, segmentTime);
        double iconOpening = progress(now, Math.max(start + segmentTime / 2, replacedAt[segment]), timings.icon());
        double highlight = hover[segment].at(now, timings.hover());
        double flash = segment == chosen ? 1 - progress(now, flashedAt, timings.confirm()) : 0;
        double closing = closing(now);

        double push = -SLIDE_DISTANCE * (1 - easeOutBack(opening)) + HOVER_PUSH * highlight;
        double alpha = Math.min(1, opening * 2);
        if (confirmed && segment == chosen) {
            push += HOVER_PUSH * easeOut(closing);
            alpha *= Math.min(1, 2 - 2 * closing);
        } else {
            push -= SLIDE_DISTANCE * closing * closing;
            alpha *= 1 - closing;
        }
        double iconLift = highlight - ICON_RISE * (1 - easeOut(iconOpening));
        return new Pose(reducedMotion ? 0 : push, alpha, highlight, flash, iconOpening * alpha, reducedMotion ? 0 : iconLift);
    }

    private double closing(double now) {
        return progress(now, closedAt, confirmed ? timings.confirm() : timings.cancel());
    }

    private static double progress(double now, double start, double duration) {
        if (now <= start) return 0;
        return now - start >= duration ? 1 : (now - start) / duration;
    }

    private static double easeOut(double t) {
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    /** Goes slightly past the end before settling on it. */
    private static double easeOutBack(double t) {
        double overshoot = 1.7, s = t - 1;
        return 1 + (overshoot + 1) * s * s * s + overshoot * s * s;
    }
}
