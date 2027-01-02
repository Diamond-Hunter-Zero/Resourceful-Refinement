/**
 * Conveyor Belts and Rotators, which move whole blocks.
 * <p>
 * Each conveyor has a {@link com.resourceful_refinement.content.conveyor.ConveyorSpot} for every space above it, and moves blocks
 * through {@link com.resourceful_refinement.content.conveyor.ConveyorBlockMover}. A block on the move is a
 * {@link com.resourceful_refinement.content.conveyor.ConveyorTransitBlock}. Machines along the line stop and change blocks through
 * {@link com.resourceful_refinement.api.assembly.Assembly}.
 */
package com.resourceful_refinement.content.conveyor;
