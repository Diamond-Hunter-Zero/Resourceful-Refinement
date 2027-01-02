package com.resourceful_refinement.content.lure;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModEntities;
import com.resourceful_refinement.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.List;

/** What lures do when hit, and which mobs go for them. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class LureGameTests {
    private static final BlockPos POS = new BlockPos(5, 2, 5);

    private LureGameTests() {}

    @GameTest(template = "empty")
    public static void explosiveLureDetonatesAfterConfiguredHits(GameTestHelper helper) {
        ServerConfig.EXPLOSIVE_LURE_HITS.set(3); // the only test that hits an Explosive Lure
        helper.setBlock(POS, ModBlocks.EXPLOSIVE_LURE.get());
        helper.setBlock(POS.below(), Blocks.GLASS);
        helper.setBlock(POS.east(2).below(), Blocks.GLASS);
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS.east(2));
        ItemEntity item = helper.spawnItem(Items.DIAMOND, POS.above());
        helper.startSequence().thenExecuteAfter(2, () -> {
            require(hit(helper, zombie), "the first hit should count");
            require(!hit(helper, zombie), "a second hit straight away should be ignored");
            helper.assertBlockProperty(POS, ExplosiveLureBlock.DAMAGED, true);
        }).thenExecuteAfter(LureEntity.HIT_COOLDOWN, () -> {
            require(hit(helper, zombie), "the second hit should count");
            helper.assertBlockPresent(ModBlocks.EXPLOSIVE_LURE.get(), POS);
            require(helper.getBlockEntity(POS).saveWithoutMetadata(helper.getLevel().registryAccess()).getInt("Hits") == 2, "hits should be saved");
        }).thenExecuteAfter(LureEntity.HIT_COOLDOWN, () -> {
            require(hit(helper, zombie), "the third hit should count");
            ServerConfig.EXPLOSIVE_LURE_HITS.set(ServerConfig.EXPLOSIVE_LURE_HITS.getDefault());
            helper.assertBlockPresent(Blocks.AIR, POS);
            helper.assertBlockPresent(Blocks.GLASS, POS.below());
            require(zombie.getHealth() < zombie.getMaxHealth(), "the explosion should hurt mobs");
            require(item.isAlive(), "the explosion should spare dropped items");
            helper.assertEntityNotPresent(ModEntities.LURE.get());
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void signalLurePopsPulsesAndResets(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.SIGNAL_LURE.get());
        helper.setBlock(POS.below(), Blocks.REDSTONE_LAMP);
        helper.startSequence().thenExecuteAfter(2, () -> {
            require(helper.getEntities(ModEntities.LURE.get()).get(0).hurt(
                    helper.getLevel().damageSources().thrown(helper.spawn(EntityType.SNOWBALL, POS.above(2)), null), 0), "snowballs should count");
            helper.assertBlockProperty(POS, LureBlock.INFLATED, false);
            helper.assertBlockProperty(POS.below(), RedstoneLampBlock.LIT, true);
            require(LureBlock.isPopped(drop(helper)), "a popped lure should drop popped");
        }).thenExecuteAfter(SignalLureBlock.PULSE_TICKS + 6, () -> { // lamps take 4 ticks to turn off
            helper.assertBlockProperty(POS, SignalLureBlock.POWERED, false);
            helper.assertBlockProperty(POS.below(), RedstoneLampBlock.LIT, false);
            helper.assertEntityNotPresent(ModEntities.LURE.get());
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LURE_BLADDER.get(), 2));
            helper.useBlock(POS, player);
            helper.useBlock(POS, player);
            require(player.getMainHandItem().getCount() == 1, "resetting should use exactly one bladder");
        }).thenExecuteAfter(2, () -> {
            helper.assertEntityPresent(ModEntities.LURE.get());
            require(ItemStack.isSameItemSameComponents(drop(helper), new ItemStack(ModItems.SIGNAL_LURE_ITEM.get())), "a reset lure should drop a plain one");
        }).thenSucceed();
    }

    /** One of each kind of AI, each sealed in a room with a Signal Lure that only it can pop. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void hostileMobsAttackLures(GameTestHelper helper) {
        List<EntityType<? extends Mob>> types = List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.WITCH, EntityType.SLIME, EntityType.PIGLIN);
        for (int i = 0; i < types.size(); i++) {
            BlockPos lure = room(i);
            for (BlockPos pos : BlockPos.betweenClosed(lure.offset(-3, -1, -3), lure.offset(6, 4, 3))) {
                boolean wall = pos.getX() == 2 || pos.getX() == 11 || pos.getZ() == 2 || pos.getZ() == 8 || pos.getY() == lure.getY() - 1 || pos.getY() == lure.getY() + 4;
                if (wall) helper.setBlock(pos, Blocks.STONE);
            }
            helper.setBlock(lure, ModBlocks.SIGNAL_LURE.get());
            Mob mob = helper.spawn(types.get(i), lure.east(4));
            if (mob instanceof Slime slime) slime.setSize(2, true);
            if (mob instanceof Piglin piglin) piglin.setImmuneToZombification(true);
            if (mob.getType() == EntityType.SKELETON) mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        }
        helper.succeedWhen(() -> {
            for (int i = 0; i < types.size(); i++) {
                helper.assertTrue(!helper.getBlockState(room(i)).getValue(LureBlock.INFLATED), types.get(i) + " has not popped its lure");
            }
        });
    }

    @GameTest(template = "empty")
    public static void luresOnlyDistractWillingMobs(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.SIGNAL_LURE.get());
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS.east(4));
        Mob enderman = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, POS.south(4));
        Mob near = helper.spawnWithNoFreeWill(EntityType.PIG, POS.east(5));
        Mob far = helper.spawnWithNoFreeWill(EntityType.PIG, POS.east(9));
        helper.runAfterDelay(2, () -> {
            LureEntity lure = helper.getEntities(ModEntities.LURE.get()).get(0);
            zombie.setTarget(near);
            LureTargeting.attract(helper.getLevel(), lure);
            require(zombie.getTarget() == near, "a closer target should be kept");
            zombie.setTarget(far);
            zombie.setLastHurtByMob(far);
            LureTargeting.attract(helper.getLevel(), lure);
            require(zombie.getTarget() == far, "a target that hit the mob should be kept");
            zombie.setLastHurtByMob(null);
            LureTargeting.attract(helper.getLevel(), lure);
            require(zombie.getTarget() == lure, "a lure should win over a target further away");
            require(enderman.getTarget() == null && near.getTarget() == null, "calm and passive mobs should ignore lures");
            helper.succeed();
        });
    }

    private static BlockPos room(int index) {
        return new BlockPos(5, 3 + index * 6, 5);
    }

    private static boolean hit(GameTestHelper helper, Mob attacker) {
        return helper.getEntities(ModEntities.LURE.get()).get(0).hurt(helper.getLevel().damageSources().mobAttack(attacker), 1);
    }

    private static ItemStack drop(GameTestHelper helper) {
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(POS), helper.getLevel(), helper.absolutePos(POS), null);
        require(drops.size() == 1, "expected one drop, got " + drops);
        return drops.get(0);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
