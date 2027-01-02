package com.resourceful_refinement.registry;

import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.validation.DirectoryValidator;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import java.nio.file.Path;

/**
 * Offers the datapacks in the project's {@code dev/datapacks} folder while running from Gradle. They are never shipped,
 * and worlds don't use them until they are enabled. GameTests use all of them.
 */
public final class DevDatapacks {
    /** Set by the run configurations in {@code build.gradle}. */
    private static final String FOLDER = System.getProperty("resourceful_refinement.dev_datapacks");

    private DevDatapacks() {}

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (FOLDER == null || event.getPackType() != PackType.SERVER_DATA) return;
        event.addRepositorySource(new FolderRepositorySource(Path.of(FOLDER), PackType.SERVER_DATA,
                PackSource.create(PackSource.NO_DECORATION, false), new DirectoryValidator(path -> false)));
    }
}
