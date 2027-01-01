package com.resourceful_refinement.client.gui.radial;

import java.util.Map;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.simibubi.create.AllSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/**
 * How a menu looks and sounds.
 *
 * @param folder holds the artwork. {@code tools/generate_radial_menu_art.py} describes the files
 * @param art    how the files make up a menu of each size
 * @param panel  sprite behind a {@link RadialSidePanel}, with a band for its title
 * @param ink    for text on the hub, wedges and side panels
 * @param outerInk for text around the menu, and on wedges that are disabled
 * @param scrim  colour laid over the world behind the menu, with alpha
 */
public record RadialTheme(ResourceLocation folder, Map<RadialSize, RadialArt> art, ResourceLocation panel, RadialInk ink, RadialInk outerInk, int scrim,
                          RadialTimings timings, Sounds sounds) {

    public record Sounds(Sound open, Sound highlight, Sound confirm, Sound refuse, Sound cancel) {}

    public record Sound(Supplier<SoundEvent> event, float volume, float pitch) {
        void play(float pitchFactor) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event.get(), pitch * pitchFactor, volume));
        }
    }

    private static final Sounds CLICKS = new Sounds(new Sound(AllSoundEvents.WRENCH_ROTATE::getMainEvent, 0.3f, 1.2f),
            new Sound(AllSoundEvents.SCROLL_VALUE::getMainEvent, 0.15f, 1f),
            new Sound(AllSoundEvents.CONTROLLER_PUT::getMainEvent, 0.8f, 1f),
            new Sound(AllSoundEvents.DENY::getMainEvent, 0.4f, 1f),
            new Sound(AllSoundEvents.CONTROLLER_CLICK::getMainEvent, 0.3f, 0.8f));

    /** Chunky pixels, to match Create. The default. */
    public static final RadialTheme MINIMAL = theme("minimal", RadialArt.SCALED_FROM_LARGE, "panel_brass", RadialInk.BRASS, RadialInk.BRASS);
    /** The default in white and blue, to match Create's schematics. */
    public static final RadialTheme MINIMAL_SCHEMATIC = theme("minimal_schematic", RadialArt.SCALED_FROM_LARGE, "panel_schematic", RadialInk.BLUEPRINT, RadialInk.BLUEPRINT_DARK);
    /** The default in fine detail. */
    public static final RadialTheme BRASS = theme("brass", RadialArt.DRAWN_PER_SIZE, "panel_brass", RadialInk.BRASS, RadialInk.BRASS);

    private static RadialTheme theme(String folder, Map<RadialSize, RadialArt> art, String panel, RadialInk ink, RadialInk outerInk) {
        return new RadialTheme(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/radial/" + folder + "/"), art,
                ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "radial/" + panel), ink, outerInk, 0x50000000, RadialTimings.DEFAULT, CLICKS);
    }

    ResourceLocation texture(RadialArt art, String name) {
        return folder.withSuffix(art.files() + "_" + name + ".png");
    }
}
