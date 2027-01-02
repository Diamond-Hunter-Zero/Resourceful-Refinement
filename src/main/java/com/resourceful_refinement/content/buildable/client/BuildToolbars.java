package com.resourceful_refinement.content.buildable.client;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.gui.toolbar.HudToolbar;
import com.resourceful_refinement.client.gui.toolbar.ToolbarTheme;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement.Problem;
import com.resourceful_refinement.content.buildable.tool.BuildPreviewSession;
import com.resourceful_refinement.content.buildable.tool.BuildPreviewSession.Mode;
import com.simibubi.create.AllKeys;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The Build Tool's toolbars, which turn red while the preview can't be placed. */
final class BuildToolbars {
    private static final ResourceLocation RESIZE_ICON = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/toolbar/resize.png");

    private BuildToolbars() {}

    /** While the preview follows the crosshair. */
    static HudToolbar<?> position(BuildPreviewSession session, BuildableDefinition definition) {
        return cancel(HudToolbar.builder(session::setMode)
                .tool(Mode.POSITION, text("position"), AllIcons.I_TOOL_DEPLOY::render,
                        text("position.description", definition.displayName()), text("position.pin", use()), text("rotate.scroll", ctrl())), session);
    }

    /** While the preview is pinned. */
    static HudToolbar<?> adjust(BuildPreviewSession session) {
        HudToolbar.Builder<Mode> toolbar = HudToolbar.<Mode>builder(session::setMode)
                .tool(Mode.MOVE, text("move"), AllIcons.I_TOOL_MOVE_XZ::render, text("move.description"), text("move.scroll", ctrl()))
                .tool(Mode.ROTATE, text("rotate"), AllIcons.I_TOOL_ROTATE::render, text("rotate.description"), text("rotate.scroll", ctrl()));
        if (!session.definition().sizing().resizableAxes().isEmpty()) {
            toolbar.tool(Mode.RESIZE, text("resize"), (graphics, x, y) -> graphics.blit(RESIZE_ICON, x, y, 0, 0, 16, 16, 16, 16), () -> describeResizing(session));
        }
        return cancel(toolbar
                .tool(Mode.POSITION, text("position"), AllIcons.I_TOOL_DEPLOY::render, text("reposition.description"), text("reposition.click", use()))
                .tool(Mode.BUILD, text("build"), AllIcons.I_CONFIRM::render, text("build.description"), text("build.click", use())), session);
    }

    private static List<Component> describeResizing(BuildPreviewSession session) {
        List<Component> lines = new ArrayList<>(List.of(text("resize.description")));
        for (BuildAxis axis : BuildAxis.values()) {
            if (session.definition().sizing().resizableAxes().contains(axis)) {
                lines.add(text("size.line", SizeText.name(session.placement(), axis), SizeText.value(session.placement(), axis)));
            }
        }
        lines.add(text("resize.scroll", ctrl()));
        return lines;
    }

    /** Both toolbars end with the way out, and show the same state. */
    private static HudToolbar<?> cancel(HudToolbar.Builder<Mode> toolbar, BuildPreviewSession session) {
        return toolbar.tool(Mode.CANCEL, text("cancel"), AllIcons.I_CONFIG_DISCARD::render, text("cancel.description"), text("cancel.click", use()))
                .theme(() -> theme(session)).status(() -> status(session)).readout(() -> SizeText.readout(session.definition(), session.size())).build();
    }

    private static String use() {
        return name(Minecraft.getInstance().options.keyUse);
    }

    private static String ctrl() {
        return name(AllKeys.CTRL_MODIFIER.getKeybind());
    }

    private static ToolbarTheme theme(BuildPreviewSession session) {
        return BuildToolClientHandler.recentRefusal() != null || session.problem().isPresent() ? ToolbarTheme.REFUSED : ToolbarTheme.BLUEPRINT;
    }

    private static @Nullable Component status(BuildPreviewSession session) {
        Component refusal = BuildToolClientHandler.recentRefusal();
        if (refusal != null) return refusal;
        return session.placement() == null ? Problem.message("no_target") : session.problem().map(Problem::reason).orElse(null);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.resourceful_refinement.build_tool." + key, args);
    }

    /** In capitals, as Create writes keys. */
    private static String name(KeyMapping key) {
        return key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
    }
}
