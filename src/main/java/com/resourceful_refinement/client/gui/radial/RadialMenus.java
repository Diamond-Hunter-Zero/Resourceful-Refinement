package com.resourceful_refinement.client.gui.radial;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Opens radial menus. */
public final class RadialMenus {
    private RadialMenus() {}

    /**
     * Opens a menu that lasts as long as a key or mouse button is held, and chooses when it is released. Call this when
     * the press happens. A quick tap leaves the menu open to be clicked instead.
     */
    public static void openHeld(RadialMenuDefinition<?> menu, KeyMapping key) {
        Minecraft.getInstance().setScreen(new RadialMenuScreen(menu, key, null));
    }

    /** Opens a menu to be clicked. If another screen is open, it returns when the menu closes. */
    public static void openFixed(RadialMenuDefinition<?> menu) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new RadialMenuScreen(menu, null, minecraft.screen));
    }
}
