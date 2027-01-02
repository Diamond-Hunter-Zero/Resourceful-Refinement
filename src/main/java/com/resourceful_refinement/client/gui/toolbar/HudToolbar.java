package com.resourceful_refinement.client.gui.toolbar;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A row of tools above the hotbar, one of them selected, in the style of Create's schematic toolbar. Create's own only
 * accepts its own tools. Show one with {@link HudToolbars#register}.
 */
public final class HudToolbar<T> {
    /** @param lines shown while focused. The first line says what the tool does, the others how to use it. */
    public record Tool<T>(T value, Component label, ToolbarIcon icon, Supplier<List<Component>> lines) {
        public List<Component> description() {
            return lines.get();
        }
    }

    private final List<Tool<T>> tools;
    private final Consumer<T> onSelect;
    private final Supplier<ToolbarTheme> theme;
    private final Supplier<@Nullable Component> status;
    private final Supplier<@Nullable ToolbarReadout> readout;
    private int selected;

    private HudToolbar(Builder<T> builder) {
        if (builder.tools.isEmpty()) throw new IllegalStateException("A toolbar needs at least one tool");
        this.tools = List.copyOf(builder.tools);
        this.onSelect = builder.onSelect;
        this.theme = builder.theme;
        this.status = builder.status;
        this.readout = builder.readout;
    }

    /** @param onSelect runs when the player changes the selection */
    public static <T> Builder<T> builder(Consumer<T> onSelect) {
        return new Builder<>(onSelect);
    }

    /** Changes the selection without telling anyone. Does nothing if there is no such tool. */
    public HudToolbar<T> select(T value) {
        for (int i = 0; i < tools.size(); i++) if (tools.get(i).value().equals(value)) selected = i;
        return this;
    }

    void cycle(int scroll) {
        selected = ToolbarLayout.cycle(selected, tools.size(), scroll);
        onSelect.accept(tools.get(selected).value());
    }

    public List<Tool<T>> tools() {
        return tools;
    }

    public int selected() {
        return selected;
    }

    ToolbarTheme theme() {
        return theme.get();
    }

    @Nullable Component status() {
        return status.get();
    }

    @Nullable ToolbarReadout readout() {
        return readout.get();
    }

    public static final class Builder<T> {
        private final List<Tool<T>> tools = new ArrayList<>();
        private final Consumer<T> onSelect;
        private Supplier<ToolbarTheme> theme = () -> ToolbarTheme.BLUEPRINT;
        private Supplier<@Nullable Component> status = () -> null;
        private Supplier<@Nullable ToolbarReadout> readout = () -> null;

        private Builder(Consumer<T> onSelect) {
            this.onSelect = onSelect;
        }

        public Builder<T> tool(T value, Component label, ToolbarIcon icon, Component... description) {
            List<Component> lines = List.of(description);
            return tool(value, label, icon, () -> lines);
        }

        /** For a description that changes. It is asked for every frame. */
        public Builder<T> tool(T value, Component label, ToolbarIcon icon, Supplier<List<Component>> description) {
            tools.add(new Tool<>(value, label, icon, description));
            return this;
        }

        /** Asked every frame, so the colours can follow the state of whatever is being controlled. */
        public Builder<T> theme(Supplier<ToolbarTheme> theme) {
            this.theme = theme;
            return this;
        }

        /** A line above the key hint, such as what is wrong. Null for none. Asked every frame. */
        public Builder<T> status(Supplier<@Nullable Component> status) {
            this.status = status;
            return this;
        }

        /** A gauge to the right of the toolbar. Null for none. Asked every frame. */
        public Builder<T> readout(Supplier<@Nullable ToolbarReadout> readout) {
            this.readout = readout;
            return this;
        }

        public HudToolbar<T> build() {
            return new HudToolbar<>(this);
        }
    }
}
