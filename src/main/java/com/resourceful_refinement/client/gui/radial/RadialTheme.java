package com.resourceful_refinement.client.gui.radial;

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
 * @param scrim  colour laid over the world behind the menu, with alpha
 */
public record RadialTheme(ResourceLocation folder, int labelColour, int titleColour, int disabledColour, int lineColour, int scrim,
                          RadialTimings timings, Sounds sounds) {

    public record Sounds(Sound open, Sound highlight, Sound confirm, Sound refuse, Sound cancel) {}

    public record Sound(Supplier<SoundEvent> event, float volume, float pitch) {
        void play(float pitchFactor) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event.get(), pitch * pitchFactor, volume));
        }
    }

    public static final RadialTheme BRASS = new RadialTheme(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/radial/brass/"),
            0xFFFFFF, 0xF2C16D, 0x8B8B8B, 0xBF9A44, 0x50000000, RadialTimings.DEFAULT,
            new Sounds(new Sound(AllSoundEvents.WRENCH_ROTATE::getMainEvent, 0.3f, 1.2f),
                    new Sound(AllSoundEvents.SCROLL_VALUE::getMainEvent, 0.15f, 1f),
                    new Sound(AllSoundEvents.CONTROLLER_PUT::getMainEvent, 0.8f, 1f),
                    new Sound(AllSoundEvents.DENY::getMainEvent, 0.4f, 1f),
                    new Sound(AllSoundEvents.CONTROLLER_CLICK::getMainEvent, 0.3f, 0.8f)));

    ResourceLocation texture(RadialSize size, String name) {
        return folder.withSuffix(size.id() + "_" + name + ".png");
    }
}
