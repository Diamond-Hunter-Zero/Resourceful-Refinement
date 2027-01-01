package com.resourceful_refinement.client.gui.radial;

import java.util.Map;
import java.util.List;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.gui.radial.RadialMenuModel.Outcome;
import com.resourceful_refinement.client.gui.radial.RadialMenuModel.Slot;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.Arrays;
import java.util.function.IntFunction;

/** These run on a dedicated server, so they can only use the parts of the framework that never touch rendering. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class RadialMenuGameTests {
    private static final double DEAD_ZONE = 20;

    private RadialMenuGameTests() {}

    private static RadialMenuModel model(RadialLayout layout, IntFunction<Slot> slots) {
        return new RadialMenuModel(layout, slots, DEAD_ZONE, Double.POSITIVE_INFINITY);
    }

    private static RadialMenuModel model(RadialLayout layout) {
        return model(layout, segment -> Slot.ENABLED);
    }

    private static void point(RadialMenuModel model, double angle, double distance) {
        model.moveCursor(RadialGeometry.xAt(angle, distance), RadialGeometry.yAt(angle, distance));
    }

    private static void requireSame(Object expected, Object actual, String what) {
        if (!expected.equals(actual)) throw new GameTestAssertException(what + ": expected " + expected + ", got " + actual);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    // -------------------------------------------------------------------------
    // Selection
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void radialDirectionsMatchTheScreen(GameTestHelper helper) {
        double[][] directions = {{0, -50}, {50, -50}, {50, 0}, {50, 50}, {0, 50}, {-50, 50}, {-50, 0}, {-50, -50}};
        for (int i = 0; i < 8; i++) {
            RadialMenuModel eight = model(RadialLayout.EIGHT);
            eight.moveCursor(directions[i][0], directions[i][1]);
            requireSame(i, eight.highlighted(), "eight segments, " + Arrays.toString(directions[i]));
            if (i % 2 == 1) continue;
            RadialMenuModel four = model(RadialLayout.FOUR);
            four.moveCursor(directions[i][0], directions[i][1]);
            requireSame(i / 2, four.highlighted(), "four segments, " + Arrays.toString(directions[i]));
        }
        for (int side : new int[]{0, 1}) {
            for (double y : new double[]{-200, -1, 0, 1, 200}) {
                RadialMenuModel two = model(RadialLayout.TWO);
                two.moveCursor(side == 0 ? -50 : 50, y);
                requireSame(side, two.highlighted(), "two segments at height " + y);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialEveryAngleSelectsTheNearestSegment(GameTestHelper helper) {
        for (RadialLayout layout : RadialLayout.values()) {
            for (double angle = 0.05; angle < 360; angle += 0.1) {
                int nearest = 0;
                for (int i = 1; i < layout.count(); i++) {
                    if (RadialGeometry.angleBetween(angle, layout.centreAngle(i)) < RadialGeometry.angleBetween(angle, layout.centreAngle(nearest))) nearest = i;
                }
                RadialMenuModel model = model(layout);
                point(model, angle, 5000);
                requireSame(nearest, model.highlighted(), layout + " at " + angle);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialDeadZoneAndOuterLimit(GameTestHelper helper) {
        RadialMenuModel model = new RadialMenuModel(RadialLayout.FOUR, segment -> Slot.ENABLED, DEAD_ZONE, 100);
        requireSame(RadialMenuModel.NONE, model.highlighted(), "before moving");
        point(model, 90, 19);
        requireSame(RadialMenuModel.NONE, model.highlighted(), "in the dead zone");
        point(model, 90, 21);
        requireSame(1, model.highlighted(), "just outside the dead zone");
        point(model, 90, 101);
        requireSame(RadialMenuModel.NONE, model.highlighted(), "past the outer limit");
        requireSame(Outcome.CANCEL, model.click(), "click past the outer limit");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialHighlightSticksNearBoundaries(GameTestHelper helper) {
        for (RadialLayout layout : RadialLayout.values()) {
            for (int from = 0; from < layout.count(); from++) {
                for (int direction : new int[]{-1, 1}) {
                    RadialMenuModel model = model(layout);
                    double boundary = layout.centreAngle(from) + direction * layout.step() / 2;
                    int neighbour = Math.floorMod(from + direction, layout.count());
                    point(model, layout.centreAngle(from), 50);
                    point(model, boundary + direction * 3, 50);
                    requireSame(from, model.highlighted(), layout + " just past a boundary");
                    point(model, boundary + direction * 5, 50);
                    requireSame(neighbour, model.highlighted(), layout + " well past a boundary");
                    point(model, boundary - direction * 3, 50);
                    requireSame(neighbour, model.highlighted(), layout + " just back over a boundary");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialReleaseOutcomes(GameTestHelper helper) {
        requireSame(Outcome.STAY_OPEN, model(RadialLayout.FOUR).release(199), "quick tap");
        requireSame(Outcome.CANCEL, model(RadialLayout.FOUR).release(200), "slow release in the centre");

        RadialMenuModel flicked = model(RadialLayout.FOUR);
        point(flicked, 180, 60);
        requireSame(Outcome.CHOOSE, flicked.release(30), "fast flick");
        point(flicked, 180, 5);
        requireSame(Outcome.CANCEL, flicked.release(100), "returned to the centre before the tap time was up");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialDisabledAndEmptySegmentsAreNeverChosen(GameTestHelper helper) {
        Slot[] slots = {Slot.ENABLED, Slot.DISABLED, Slot.EMPTY, Slot.ENABLED};
        RadialMenuModel model = model(RadialLayout.FOUR, segment -> slots[segment]);
        point(model, 90, 50);
        requireSame(1, model.highlighted(), "disabled entries can still be read");
        requireSame(Outcome.REFUSE, model.release(500), "disabled");
        point(model, 180, 50);
        requireSame(RadialMenuModel.NONE, model.highlighted(), "empty segments don't highlight");
        requireSame(Outcome.CANCEL, model.release(500), "empty");
        require(!model.highlight(2) && !model.highlight(4) && !model.highlight(-1), "number keys should ignore missing entries");
        require(model.highlight(3) && model.click() == Outcome.CHOOSE, "number keys should reach real entries");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialScrollingMovesTheHighlight(GameTestHelper helper) {
        Slot[] slots = {Slot.ENABLED, Slot.DISABLED, Slot.EMPTY, Slot.ENABLED};
        RadialMenuModel model = model(RadialLayout.FOUR, segment -> slots[segment]);
        for (int expected : new int[]{0, 1, 3, 0}) {
            model.scroll(1);
            requireSame(expected, model.highlighted(), "scrolling clockwise");
        }
        model.scroll(-1);
        requireSame(3, model.highlighted(), "scrolling back over the top");
        requireSame(270.0, model.pointerAngle(), "the pointer should follow the highlight");
        model.moveCursor(1, 1);
        requireSame(3, model.highlighted(), "a nudge shouldn't undo scrolling");
        requireSame(Outcome.CHOOSE, model.release(50), "releasing after scrolling");
        point(model, 0, 50);
        requireSame(0, model.highlighted(), "moving the cursor should take over again");

        RadialMenuModel backwards = model(RadialLayout.EIGHT);
        backwards.scroll(-1);
        requireSame(7, backwards.highlighted(), "scrolling back from nothing");
        model(RadialLayout.TWO, segment -> Slot.EMPTY).scroll(3);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialLayoutsFitTheirEntries(GameTestHelper helper) {
        RadialLayout[] expected = {null, RadialLayout.TWO, RadialLayout.TWO, RadialLayout.FOUR, RadialLayout.FOUR,
                RadialLayout.EIGHT, RadialLayout.EIGHT, RadialLayout.EIGHT, RadialLayout.EIGHT};
        for (int entries = 1; entries <= 8; entries++) {
            requireSame(expected[entries], RadialLayout.fitting(entries), entries + " entries");
            requireSame(1, RadialPaging.pages(entries), "pages for " + entries + " entries");
            for (int segment = 0; segment < 8; segment++) {
                requireSame(segment < entries ? segment : RadialPaging.EMPTY, RadialPaging.contentAt(entries, 0, segment), "segment " + segment + " of " + entries + " entries");
            }
        }
        requireSame(RadialLayout.EIGHT, RadialLayout.fitting(9), "nine entries");
        helper.succeed();
    }

    /** From nine entries on, every page keeps left and right for turning, and every entry is on exactly one page. */
    @GameTest(template = "empty")
    public static void radialPagesHoldEveryEntryOnce(GameTestHelper helper) {
        for (int entries = 9; entries <= 40; entries++) {
            int pages = RadialPaging.pages(entries), next = 0;
            requireSame((int) Math.ceil(entries / 6.0), pages, "pages for " + entries + " entries");
            for (int page = 0; page < pages; page++) {
                String where = "page " + page + " of " + entries + " entries";
                requireSame(RadialPaging.NEXT, RadialPaging.contentAt(entries, page, RadialLayout.EIGHT.segmentAt(90)), "right on " + where);
                requireSame(RadialPaging.PREVIOUS, RadialPaging.contentAt(entries, page, RadialLayout.EIGHT.segmentAt(270)), "left on " + where);
                int onPage = 0;
                for (int segment = 0; segment < 8; segment++) {
                    int content = RadialPaging.contentAt(entries, page, segment);
                    if (content < 0) continue;
                    requireSame(next++, content, "entries should run clockwise on " + where);
                    onPage++;
                }
                require(onPage > 0, where + " is empty");
                int after = RadialPaging.turn(entries, page, RadialPaging.NEXT);
                requireSame((page + 1) % pages, after, "next from " + where);
                requireSame(page, RadialPaging.turn(entries, after, RadialPaging.PREVIOUS), "back to " + where);
            }
            requireSame(entries, next, "entries shown out of " + entries);
        }
        helper.succeed();
    }

    /** Turning the page replaces the icons without moving the wedges or the segments that turn it. */
    @GameTest(template = "empty")
    public static void radialTurningThePageOnlyReplacesIcons(GameTestHelper helper) {
        RadialAnimator animator = animator(RadialLayout.EIGHT, false);
        RadialAnimator.Pose rest = animator.pose(0, 2000);
        animator.turnPage(segment -> segment % 4 != 2, 2000);
        for (int segment = 0; segment < 8; segment++) {
            RadialAnimator.Pose turned = animator.pose(segment, 2000);
            require(turned.push() == rest.push() && turned.alpha() == 1, "wedge " + segment + " moved");
            requireSame(segment % 4 == 2 ? 1.0 : 0.0, turned.iconAlpha(), "icon " + segment + " as the page turns");
            requireSame(1.0, animator.pose(segment, 2260).iconAlpha(), "icon " + segment + " once it has turned");
        }
        requireSame(1.0, animator.hubAlpha(2000), "hub as the page turns");
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Animation
    // -------------------------------------------------------------------------
    private static RadialAnimator animator(RadialLayout layout, boolean reducedMotion) {
        return new RadialAnimator(layout, RadialTimings.DEFAULT, reducedMotion, 1000);
    }

    @GameTest(template = "empty")
    public static void radialAnimationsStartAndEndAtRest(GameTestHelper helper) {
        for (RadialLayout layout : RadialLayout.values()) {
            for (boolean reduced : new boolean[]{false, true}) {
                RadialAnimator animator = animator(layout, reduced);
                for (int i = 0; i < layout.count(); i++) {
                    requireSame(0.0, animator.pose(i, 1000).alpha(), "opacity on the first frame");
                    RadialAnimator.Pose open = animator.pose(i, 1260);
                    require(Math.abs(open.push()) < 1e-9 && open.alpha() == 1 && open.iconAlpha() == 1 && Math.abs(open.iconLift()) < 1e-9, "not at rest once open: " + open);
                }
                animator.highlight(1, 2000);
                RadialAnimator.Pose hovered = animator.pose(1, 2090);
                requireSame(1.0, hovered.highlight(), "highlight");
                requireSame(reduced ? 0.0 : 3.0, hovered.push(), "push when highlighted");

                animator.closeConfirmed(1, 3000);
                requireSame(1.0, animator.pose(1, 3000).flash(), "flash");
                require(!animator.isFinished(3139) && animator.isFinished(3140), "confirming should take 140 ms");
                for (int i = 0; i < layout.count(); i++) requireSame(0.0, animator.pose(i, 3140).alpha(), "opacity once closed");
                requireSame(0.0, animator.hubAlpha(3140), "hub opacity once closed");
            }
        }
        helper.succeed();
    }

    /** Sweeping across segments keeps interrupting animations. None of them may jump. */
    @GameTest(template = "empty")
    public static void radialAnimationsNeverJump(GameTestHelper helper) {
        RadialAnimator animator = animator(RadialLayout.EIGHT, false);
        double[] previous = new double[8];
        for (int i = 0; i < 8; i++) previous[i] = animator.pose(i, 1000).push();
        for (int time = 1001; time < 3000; time++) {
            if (time % 37 == 0) animator.highlight(time / 37 % 9 - 1, time);
            if (time == 2500) animator.closeCancelled(time);
            for (int i = 0; i < 8; i++) {
                double push = animator.pose(i, time).push();
                require(Math.abs(push - previous[i]) < 1, "segment " + i + " jumped from " + previous[i] + " to " + push + " at " + time);
                previous[i] = push;
            }
        }
        require(animator.isFinished(2999), "should have closed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialMotionLandsOnWholePixels(GameTestHelper helper) {
        RadialAnimator animator = animator(RadialLayout.EIGHT, false);
        for (int scale = 1; scale <= 8; scale++) {
            for (int time = 1000; time < 1200; time++) {
                for (int i = 0; i < 8; i++) {
                    double push = animator.pose(i, time).push();
                    float snapped = RadialGeometry.snap(RadialGeometry.xAt(45 * i, push), scale);
                    require(Math.abs(snapped * scale - Math.round(snapped * scale)) < 1e-4, snapped + " texels isn't whole pixels at scale " + scale);
                    require(Math.abs(snapped - RadialGeometry.xAt(45 * i, push)) <= 0.5 / scale + 1e-4, "snapped too far");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radialMenusFitTheWindow(GameTestHelper helper) {
        int[][] expected = {{320, 240, 1}, {854, 480, 2}, {1280, 720, 2}, {1920, 1080, 3}, {1080, 1920, 3}, {2560, 1440, 4}, {3840, 2160, 7}};
        for (int[] window : expected) {
            requireSame(window[2], RadialGeometry.pixelsPerTexel(window[0], window[1]), "scale in " + window[0] + "x" + window[1]);
        }
        for (int height = RadialArt.LARGE_CANVAS; height < 4000; height++) {
            int scale = RadialGeometry.pixelsPerTexel(4000, height);
            require(scale * RadialArt.LARGE_CANVAS <= height, "a large menu doesn't fit a window " + height + " pixels tall");
        }
        for (Map<RadialSize, RadialArt> theme : List.of(RadialArt.DRAWN_PER_SIZE, RadialArt.SCALED_FROM_LARGE)) {
            requireSame(RadialArt.LARGE_CANVAS, theme.get(RadialSize.LARGE).canvas(), "canvas of a large menu");
            for (RadialSize size : RadialSize.values()) {
                RadialArt art = theme.get(size);
                for (int canvas : new int[]{art.canvas(), art.cross().canvas(), art.pointer().canvas(), art.submenu().canvas()}) requireSame(0, canvas % 2, "the centre must fall between texels, " + art);
                require(art.innerRadius() <= art.iconRadius() - art.iconSize() / 2 && art.iconRadius() + art.iconSize() / 2 <= art.outerRadius(), "icons don't fit in the wedges, " + art);
                require(size == RadialSize.LARGE || art.outerRadius() < theme.get(RadialSize.LARGE).outerRadius(), "sizes are out of order, " + art);
            }
        }
        helper.succeed();
    }
}
