package com.resourceful_refinement.api.assembly;

/**
 * A block's answer to an {@link AssemblyOperation}.
 *
 * @param items how many of the offered items to use up
 * @param fluid how much of the offered fluid to use up, in mB
 * @param charges how many times Tesla Coils should strike the block
 */
public record AssemblyResponse(Type type, int items, int fluid, int charges) {
    /** The block has no use for this operation, and moves on. */
    public static final AssemblyResponse PASS = new AssemblyResponse(Type.PASS, 0, 0, 0);
    /** The block needs this machine, and waits until it has what it needs. */
    public static final AssemblyResponse WAIT = new AssemblyResponse(Type.WAIT, 0, 0, 0);
    public static final AssemblyResponse ACCEPT = new AssemblyResponse(Type.ACCEPT, 0, 0, 0);

    public static AssemblyResponse useItems(int items) {
        return new AssemblyResponse(Type.ACCEPT, items, 0, 0);
    }

    public static AssemblyResponse useFluid(int fluid) {
        return new AssemblyResponse(Type.ACCEPT, 0, fluid, 0);
    }

    public static AssemblyResponse charge(int charges) {
        return new AssemblyResponse(Type.ACCEPT, 0, 0, charges);
    }

    public enum Type { PASS, WAIT, ACCEPT }
}
