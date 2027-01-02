package com.resourceful_refinement.api.research;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * The outcome of granting or revoking a node.
 *
 * @param changedNodes every node that changed, which is more than the requested one when cascading
 */
public record UnlockResult(Status status, ResourceLocation requestedNode, List<ResourceLocation> changedNodes) {
    public boolean changed() {
        return status == Status.CHANGED;
    }

    public enum Status { DISABLED, UNKNOWN_NODE, UNCHANGED, CHANGED }
}
