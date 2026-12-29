package com.resourceful_refinement.content.traffic_cone;

import com.resourceful_refinement.registry.ModEntities;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Stands a {@link TrafficConeEntity} exactly where the player clicked. */
public class TrafficConeItem extends Item {

    public TrafficConeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        EntityDimensions size = ModEntities.TRAFFIC_CONE.get().getDimensions();
        Direction face = context.getClickedFace();

        // Clear of the clicked face, so that cones can also be put against walls and under ceilings
        Vec3 pos = context.getClickLocation().add(Vec3.atLowerCornerOf(face.getNormal()).scale(size.width() / 2));
        if (face.getAxis().isVertical()) {
            pos = context.getClickLocation().subtract(0, face == Direction.DOWN ? size.height() : 0, 0);
        }

        AABB box = size.makeBoundingBox(pos).deflate(1.0E-4);
        if (!level.noCollision(null, box) || !level.getEntities(null, box).isEmpty()) return InteractionResult.FAIL;

        if (level instanceof ServerLevel) {
            TrafficConeEntity cone = new TrafficConeEntity(ModEntities.TRAFFIC_CONE.get(), level);
            cone.moveTo(pos.x, pos.y, pos.z, context.getRotation(), 0);
            cone.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
            level.addFreshEntity(cone);
            level.playSound(null, cone, SoundEvents.CANDLE_PLACE, SoundSource.BLOCKS, 1, 0.8f);
            cone.gameEvent(GameEvent.ENTITY_PLACE, context.getPlayer());
        }
        stack.shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
