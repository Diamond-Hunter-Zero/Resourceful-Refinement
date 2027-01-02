package com.resourceful_refinement.api.assembly;

/**
 * Implemented by block entities that machines can work on. Conveyors can move these blocks, along with their saved data,
 * and stop them wherever a machine has work to do. Machines reach them through {@link Assembly}.
 */
public interface AssemblyTarget {
    /** Whether the block wants an operation, and what it would use up. Must not change anything. */
    AssemblyResponse test(AssemblyOperation operation);

    /** Carries out an operation that {@link #test} accepted. May replace the block. */
    void apply(AssemblyOperation operation);

    /** Keep one in a field. It doesn't need saving. */
    AssemblyStop assemblyStop();
}
