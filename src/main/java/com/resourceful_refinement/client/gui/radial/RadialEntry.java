package com.resourceful_refinement.client.gui.radial;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * One choice in a menu.
 *
 * @param value   passed to the menu's selection callback
 * @param detail    shown with the label, see {@link RadialDetail}
 * @param sidePanel see {@link #withSidePanel}
 * @param enabled checked every frame. A disabled entry can be read but not chosen
 * @param submenu if set, choosing this entry opens another menu in place of this one, and the callback isn't called
 */
public record RadialEntry<T>(T value, Component label, RadialIcon icon, @Nullable RadialDetail detail, @Nullable RadialDetail sidePanel,
                             BooleanSupplier enabled, @Nullable Supplier<RadialMenuDefinition<?>> submenu) {

    public static <T> RadialEntry<T> of(T value, Component label, RadialIcon icon) {
        return new RadialEntry<>(value, label, icon, null, null, () -> true, null);
    }

    public RadialEntry<T> withDetail(RadialDetail detail) {
        return new RadialEntry<>(value, label, icon, detail, sidePanel, enabled, submenu);
    }

    /** Draws beside the menu while this entry is highlighted. The origin is on the left of the free space, level with the hub. */
    public RadialEntry<T> withSidePanel(RadialDetail sidePanel) {
        return new RadialEntry<>(value, label, icon, detail, sidePanel, enabled, submenu);
    }

    public RadialEntry<T> enabledWhen(BooleanSupplier enabled) {
        return new RadialEntry<>(value, label, icon, detail, sidePanel, enabled, submenu);
    }

    public RadialEntry<T> opening(Supplier<RadialMenuDefinition<?>> submenu) {
        return new RadialEntry<>(value, label, icon, detail, sidePanel, enabled, submenu);
    }
}
