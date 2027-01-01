package com.resourceful_refinement.client.gui.radial;

import org.jetbrains.annotations.Nullable;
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
 * @param centreLabel shown in the hub of large menus instead of the title while nothing is highlighted, or null to keep the title
 * @param stayOpen whether a menu that isn't being held stays open after choosing
 */
public record RadialMenuDefinition<T>(Component title, @Nullable Component centreLabel, RadialLayout layout, RadialSize size, RadialTheme theme, List<RadialEntry<T>> entries,
                                      Consumer<T> onSelect, boolean stayOpen) {
    public RadialMenuDefinition {
        entries = List.copyOf(entries);
        if (entries.size() > layout.count() && layout != RadialLayout.EIGHT) throw new IllegalArgumentException(entries.size() + " entries don't fit in layout " + layout);
    }

    /** Uses the smallest layout that fits, unless one is set. More than eight entries are split into pages. */
    public static <T> Builder<T> builder(Consumer<T> onSelect) {
        return new Builder<>(onSelect);
    }

    RadialArt art() {
        return theme.art().get(size);
    }

    int pages() {
        return RadialPaging.pages(entries.size());
    }

    int contentAt(int page, int segment) {
        return RadialPaging.contentAt(entries.size(), page, segment);
    }

    /** What a segment shows, or null if it is empty. The segments that turn the page have no value. */
    @Nullable RadialEntry<T> entry(int page, int segment) {
        int content = contentAt(page, segment);
        if (content >= 0) return entries.get(content);
        if (content == RadialPaging.EMPTY) return null;
        boolean next = content == RadialPaging.NEXT;
        Component target = Component.translatable("gui.resourceful_refinement.radial.page", RadialPaging.turn(entries.size(), page, content) + 1, pages());
        return RadialEntry.<T>of(null, Component.translatable("gui.resourceful_refinement.radial." + (next ? "next" : "previous")), RadialIcon.arrow(next, theme.ink()))
                .withDetail((graphics, font, ink) -> ink.drawCentred(graphics, font, target, 0, ink.detail()));
    }

    RadialMenuModel.Slot slot(int page, int segment) {
        RadialEntry<T> entry = entry(page, segment);
        if (entry == null) return RadialMenuModel.Slot.EMPTY;
        return entry.enabled().getAsBoolean() ? RadialMenuModel.Slot.ENABLED : RadialMenuModel.Slot.DISABLED;
    }

    /** The title, with the page number if there are several. */
    Component title(int page) {
        return pages() == 1 ? title : Component.translatable("gui.resourceful_refinement.radial.title", title, page + 1, pages());
    }

    public static final class Builder<T> {
        private final Consumer<T> onSelect;
        private final List<RadialEntry<T>> entries = new ArrayList<>();
        private Component title = CommonComponents.EMPTY;
        private @Nullable Component centreLabel;
        private RadialLayout layout;
        private RadialSize size = RadialSize.MEDIUM;
        private RadialTheme theme = RadialTheme.MINIMAL;
        private boolean stayOpen;

        private Builder(Consumer<T> onSelect) {
            this.onSelect = onSelect;
        }

        public Builder<T> title(Component title) {
            this.title = title;
            return this;
        }

        /** Replaces the title while nothing is highlighted, such as to say what letting go there does. */
        public Builder<T> centreLabel(Component centreLabel) {
            this.centreLabel = centreLabel;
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

        /** Entries fill the segments in order, on as many pages as they need. */
        public Builder<T> entry(RadialEntry<T> entry) {
            entries.add(entry);
            return this;
        }

        public RadialMenuDefinition<T> build() {
            return new RadialMenuDefinition<>(title, centreLabel, layout == null ? RadialLayout.fitting(entries.size()) : layout, size, theme, entries, onSelect, stayOpen);
        }
    }
}
