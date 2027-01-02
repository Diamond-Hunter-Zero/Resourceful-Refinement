package com.resourceful_refinement.client.gui.toolbar;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** These run on a dedicated server, so they can only use the parts of the framework that never touch rendering. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class HudToolbarGameTests {
    private HudToolbarGameTests() {}

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    @GameTest(template = "empty")
    public static void toolbarScrollingWrapsRound(GameTestHelper helper) {
        for (int tools = 1; tools <= 6; tools++) {
            int selected = 0;
            for (int i = 1; i <= tools; i++) {
                selected = ToolbarLayout.cycle(selected, tools, -1);
                require(selected == i % tools, "scrolling down " + i + " times through " + tools + " tools gave " + selected);
            }
            require(ToolbarLayout.cycle(0, tools, 1) == tools - 1, "scrolling up from the first of " + tools + " tools");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolbarsFitOnTheScreen(GameTestHelper helper) {
        // The smallest GUI the game allows, the default window and 1080p at GUI scale 2
        for (int[] screen : new int[][]{{320, 240}, {427, 240}, {960, 540}}) {
            for (int tools = 1; tools <= 6; tools++) {
                for (int label : new int[]{20, 90}) {
                    for (int line : new int[]{50, 300, 700}) {
                        for (int lines = 0; lines <= 6; lines++) check(screen[0], screen[1], tools, label, line, lines);
                    }
                }
            }
        }
        helper.succeed();
    }

    private static void check(int screenWidth, int screenHeight, int tools, int label, int line, int lines) {
        String what = tools + " tools with labels " + label + " wide and " + lines + " lines " + line + " wide, on " + screenWidth + "x" + screenHeight;
        int width = ToolbarLayout.width(screenWidth, tools, label, line);
        ToolbarLayout layout = ToolbarLayout.of(screenWidth, screenHeight, width, tools, label, lines);
        require(layout.left() >= 8 && layout.left() + width <= screenWidth - 8, "off the side: " + what);
        require(width == screenWidth - 16 || width >= line + 2 * ToolbarLayout.TEXT_MARGIN, "wraps with room to spare: " + what);
        for (int i = 0; i < tools; i++) {
            require(layout.columnCentre(i) - 8 >= layout.left() && layout.columnCentre(i) + 8 <= layout.left() + width, "icon " + i + " outside: " + what);
        }
        require(tools == 1 || layout.columnCentre(1) - layout.columnCentre(0) >= 16, "icons overlap: " + what);
        require(Math.abs(layout.columnCentre(0) + layout.columnCentre(tools - 1) - screenWidth) <= 2, "not centred: " + what);
        require(layout.descriptionTop() + layout.descriptionHeight() - layout.lift() <= screenHeight - 30, "covers the hotbar: " + what);
        require(layout.top() - layout.lift() >= 0, "off the top: " + what);
        for (int readout : new int[]{60, 100}) {
            int left = layout.readoutLeft(screenWidth, readout), top = layout.readoutTop(screenWidth, readout);
            boolean beside = left >= layout.left() + width, above = top + ToolbarLayout.READOUT_HEIGHT <= layout.top() - 20;
            require(left >= 0 && left + readout <= screenWidth && top - layout.lift() >= 0, "readout off the screen: " + what);
            require(beside || above, "readout covers the bar or its text: " + what);
        }
    }
}
