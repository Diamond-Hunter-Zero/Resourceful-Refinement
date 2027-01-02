package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ResourcefulRefinementMain.MOD_ID);

    /**
     * On the controller of a machine that was welded: what it was built from. Always check {@code hasData} first, since
     * there is no meaningful default. Not synced to clients.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BuildableInstance>> BUILDABLE = ATTACHMENT_TYPES.register("buildable",
            () -> AttachmentType.<BuildableInstance>builder(() -> {
                throw new IllegalStateException("This block entity was not built as a buildable");
            }).serialize(new BuildableInstance.AttachmentSerializer()).build());
}
