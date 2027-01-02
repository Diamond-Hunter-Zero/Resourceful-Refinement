package com.resourceful_refinement.content.drill_pylon;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class DrillPylonHeadGameTests {
    private DrillPylonHeadGameTests() {}

    /// A spinning head hurts entities anywhere in the 3x3 face it drills, like Create's Drill, and nothing beyond it
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void spinningHeadHurtsEntitiesInItsFace(GameTestHelper helper) {
        BlockPos head = new BlockPos(8, 3, 8);
        placeHead(helper, head);
        // The head's shaft input is on the side opposite its facing
        helper.setBlock(head.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.NORTH));
        ScrollValueBehaviour speed = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(head.south()), ScrollValueBehaviour.TYPE);
        require(speed != null, "creative motor speed behaviour missing");
        speed.setValue(256);

        Pig centre = pig(helper, head.north());
        Pig corner = pig(helper, head.north().above().east());
        Pig beyond = pig(helper, head.north(2));

        BlockPos idleHead = new BlockPos(3, 3, 8);
        placeHead(helper, idleHead);
        Pig idle = pig(helper, idleHead.north());

        helper.runAfterDelay(20, () -> {
            require(centre.getHealth() < centre.getMaxHealth(), "an entity at the face centre should be hurt");
            require(corner.getHealth() < corner.getMaxHealth(), "an entity at the face corner should be hurt");
            require(beyond.getHealth() == beyond.getMaxHealth(), "an entity beyond the face should be unharmed");
            require(idle.getHealth() == idle.getMaxHealth(), "a head that is not spinning should not hurt anything");
            helper.succeed();
        });
    }

    private static void placeHead(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.DRILL_PYLON_HEAD.get().defaultBlockState().setValue(DrillPylonHeadBlock.FACING, Direction.NORTH));
    }

    private static Pig pig(GameTestHelper helper, BlockPos cell) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, cell.getX() + 0.5f, cell.getY() + 0.1f, cell.getZ() + 0.5f);
        pig.setNoGravity(true);
        // Otherwise hurt pigs are knocked about, and can push the others into the face
        pig.setNoAi(true);
        return pig;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
