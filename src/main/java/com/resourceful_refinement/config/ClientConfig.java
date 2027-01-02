package com.resourceful_refinement.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings that only affect the player's own display. */
public class ClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue REDUCED_MOTION;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("Interface");
        REDUCED_MOTION = builder
                .comment("Fade radial menus and toolbars in and out instead of moving them, and keep the Build Tool's hologram still")
                .define("reduced_motion", false);
        builder.pop();
        SPEC = builder.build();
    }
}
