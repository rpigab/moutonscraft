package com.example.moutonscraft;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The sheep control spell: flies straight like an arrow (no gravity), leaves a trail of
 * multicolored sparkles, and only collides with sheep. On hit, the shooter takes control.
 */
public class SheepControlSpellEntity extends ThrowableProjectile {
    public static final float SHOOT_POWER = 3.0F;
    private static final int MAX_LIFETIME_TICKS = 60;

    public SheepControlSpellEntity(final EntityType<? extends SheepControlSpellEntity> type, final Level level) {
        super(type, level);
    }

    public SheepControlSpellEntity(final Level level, final LivingEntity owner, final ItemStack itemStack) {
        super(MoutonsCraft.SHEEP_CONTROL_SPELL.get(), owner.getX(), owner.getEyeY() - 0.1, owner.getZ(), level);
        this.setOwner(owner);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
    }

    // Straight flight, no drop
    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            for (int i = 0; i < 4; i++) {
                int color = Mth.hsvToRgb(this.random.nextFloat(), 1.0F, 1.0F);
                this.level().addParticle(new DustParticleOptions(color, 0.8F),
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.3,
                    this.getY() + (this.random.nextDouble() - 0.5) * 0.3,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.3,
                    0.0, 0.0, 0.0);
            }
        } else if (this.tickCount > MAX_LIFETIME_TICKS) {
            this.discard();
        }
    }

    // The spell passes through everything except sheep
    @Override
    protected boolean canHitEntity(final Entity entity) {
        return super.canHitEntity(entity) && entity instanceof Sheep;
    }

    @Override
    protected void onHitEntity(final EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (this.level() instanceof ServerLevel
                && hitResult.getEntity() instanceof Sheep sheep
                && this.getOwner() instanceof ServerPlayer player) {
            SheepControlManager.takeControl(player, sheep);
        }
    }

    @Override
    protected void onHit(final HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide()) {
            this.discard();
        }
    }
}
