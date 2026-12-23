package com.resourceful_refinement.client.gui.radial;

import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Describes a menu. The same definition can be opened by {@link RadialMenus} or put in a screen with
 * {@link RadialMenuWidget}.
 *
 * @param title    shown in the hub of large menus, so keep it to about ten characters
 * @param stayOpen whether a menu that isn't being held stays open after choosing
 */
public record RadialMenuDefinition<T>(Component title, RadialLayout layout, RadialSize size, RadialTheme theme, List<RadialEntry<T>> entries,
                                      Consumer<T> onSelect, boolean stayOpen) {
    public RadialMenuDefinition {
        entries = List.copyOf(entries);
        if (entries.size() > layout.count()) throw new IllegalArgumentException(entries.size() + " entries don't fit in layout " + layout);
    }

    /** Uses the smallest layout that fits, unless one is set. */
    public static <T> Builder<T> builder(Consumer<T> onSelect) {
        return new Builder<>(onSelect);
    }

    RadialMenuModel.Slot slot(int segment) {
        if (segment >= entries.size()) return RadialMenuModel.Slot.EMPTY;
        return entries.get(segment).enabled().getAsBoolean() ? RadialMenuModel.Slot.ENABLED : RadialMenuModel.Slot.DISABLED;
    }

    public static final class Builder<T> {
        private final Consumer<T> onSelect;
        private final List<RadialEntry<T>> entries = new ArrayList<>();
        private Component title = CommonComponents.EMPTY;
        private RadialLayout layout;
        private RadialSize size = RadialSize.MEDIUM;
        private RadialTheme theme = RadialTheme.BRASS;
        private boolean stayOpen;

        private Builder(Consumer<T> onSelect) {
            this.onSelect = onSelect;
        }

        public Builder<T> title(Component title) {
            this.title = title;
            return this;
        }

        public Builder<T> layout(RadialLayout layout) {
            this.layout = layout;
            return this;
        }

        public Builder<T> size(RadialSize size) {
            this.size = size;
            return this;
        }

        public Builder<T> theme(RadialTheme theme) {
            this.theme = theme;
            return this;
        }

        public Builder<T> stayOpen() {
            this.stayOpen = true;
            return this;
        }

        /** Entries fill the segments in order. */
        public Builder<T> entry(RadialEntry<T> entry) {
            entries.add(entry);
            return this;
        }

        public RadialMenuDefinition<T> build() {
            return new RadialMenuDefinition<>(title, layout == null ? RadialLayout.fitting(entries.size()) : layout, size, theme, entries, onSelect, stayOpen);
        }
    }
}
