package com.resourceful_refinement.content.glare.remote;

import com.resourceful_refinement.content.glare.GlareSavedData;
import com.resourceful_refinement.content.glare.GlareService;
import com.resourceful_refinement.content.glare.DimensionalNodePos;
import com.resourceful_refinement.utilities.heating.HeatUtilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RemoteEntanglementUtil {
    private RemoteEntanglementUtil() {}

    public static boolean isChilled(ServerLevel level, BlockPos... machineParts) {
        for (BlockPos part : machineParts) {
            for (Direction direction : Direction.values()) {
                if (HeatUtilities.GetExtendedHeatLevel(level, part.relative(direction)) <= -3) return true;
            }
        }
        return false;
    }

    public static boolean isOperational(ServerLevel level, DimensionalNodePos pos) {
        GlareSavedData.NodeRecord node = GlareService.getNode(level, pos).orElse(null);
        if (node == null || node.networkId == null) return false;
        GlareSavedData.NetworkRecord network = GlareService.getNetwork(level, node.networkId).orElse(null);
        return network != null && node.status == com.resourceful_refinement.content.glare.GlareOperationStatus.ONLINE
                && !network.overloaded && network.luxAllocated <= network.luxCapacity;
    }

    public static UUID networkId(ServerLevel level, DimensionalNodePos pos) {
        return GlareService.getNode(level, pos).map(node -> node.networkId).orElse(null);
    }

    /**
     * Easter egg: cats in the sending space ride along with a successful entanglement. Call only after the
     * player or item has actually been moved. Cats riding or carrying something are left behind, as is any cat
     * that would not fit at the arrival point.
     *
     * @return the number of cats moved
     */
    public static int teleportCats(ServerLevel sourceLevel, AABB sourceSpace, ServerLevel destinationLevel, Vec3 arrival) {
        List<Cat> cats = sourceLevel.getEntitiesOfClass(Cat.class, sourceSpace,
                cat -> cat.isAlive() && !cat.isPassenger() && !cat.isVehicle());
        int moved = 0;
        for (Cat cat : cats) {
            AABB arrivalBounds = cat.getBoundingBox().move(arrival.subtract(cat.position()));
            if (!destinationLevel.noCollision(cat, arrivalBounds)) continue;
            if (cat.teleportTo(destinationLevel, arrival.x, arrival.y, arrival.z, Set.of(), cat.getYRot(), cat.getXRot()))
                moved++;
        }
        return moved;
    }
}
