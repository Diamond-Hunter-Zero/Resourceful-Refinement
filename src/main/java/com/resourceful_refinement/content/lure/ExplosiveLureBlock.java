package com.resourceful_refinement.content.lure;

import com.resourceful_refinement.config.ServerConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Smokes once it has been hit, and explodes after {@link #hitsToDetonate()} hits without breaking any blocks but itself. */
public class ExplosiveLureBlock extends LureBlock {
    public static final BooleanProperty DAMAGED = BooleanProperty.create("damaged");
    /** The same as TNT. */
    public static final float EXPLOSION_POWER = 4.0F;

    /** Leaves dropped items, item frames and other scenery alone. */
    private static final ExplosionDamageCalculator ONLY_LIVING = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return entity instanceof LivingEntity;
        }
    };

    public ExplosiveLureBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DAMAGED, false));
    }

    public static int hitsToDetonate() {
        return ServerConfig.getOrDefault(ServerConfig.EXPLOSIVE_LURE_HITS);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DAMAGED);
    }

    @Override
    protected void onBladderHit(ServerLevel level, BlockPos pos, BlockState state, LureEntity lure, DamageSource source) {
        if (level.getBlockEntity(pos) instanceof LureBlockEntity be && be.addHit() < hitsToDetonate()) {
            level.setBlock(pos, state.setValue(DAMAGED, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CREEPER_PRIMED, SoundSource.BLOCKS, 1.0F, 1.2F);
            return;
        }
        Vec3 centre = lure.getBoundingBox().getCenter();
        // Kills are only credited to players. Crediting a mob would turn the survivors against it.
        Player player = source.getEntity() instanceof Player attacker ? attacker : null;
        level.removeBlock(pos, false);
        level.explode(lure, level.damageSources().explosion(lure, player), ONLY_LIVING, centre, EXPLOSION_POWER, false, Level.ExplosionInteraction.NONE);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.resourceful_refinement.lure.hits", hitsToDetonate()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(DAMAGED) && state.getValue(INFLATED)) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.0,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.03, 0);
        }
    }
}
