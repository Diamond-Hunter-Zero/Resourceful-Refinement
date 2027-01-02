package com.resourceful_refinement.content.buildable;

/** An axis of a buildable, relative to its front. */
public enum BuildAxis {
    /** +X in local space: the right-hand side of someone standing in the machine and facing out of its front. */
    WIDTH,
    /** +Y in local space. */
    HEIGHT,
    /** +Z in local space: runs back from the front. */
    DEPTH
}
