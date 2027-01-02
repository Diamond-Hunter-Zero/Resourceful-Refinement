package com.resourceful_refinement.content.buildable.layout;

/** What a cell of a buildable becomes. */
public enum CellKind {
    /** The machine's controller. Every layout has exactly one, at the local origin. */
    CONTROLLER,
    PROXY,
    /** A proxy that connects to shafts. */
    KINETIC,
    /** Must be free for the buildable to be placed, but never holds a block. */
    CLEARANCE;

    /** Whether frames and assemblies put a block here. */
    public boolean isSolid() {
        return this != CLEARANCE;
    }
}
