package com.example.moutonscraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The shepherd's magic wand: right-click to cast the sheep control spell.
 */
public class ShepherdWandItem extends Item {
    private static final int COOLDOWN_TICKS = 10;

    public ShepherdWandItem(final Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.4F);
        if (level instanceof ServerLevel serverLevel) {
            Projectile.spawnProjectileFromRotation(SheepControlSpellEntity::new, serverLevel, itemStack, player,
                0.0F, SheepControlSpellEntity.SHOOT_POWER, 0.0F);
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        player.getCooldowns().addCooldown(itemStack, COOLDOWN_TICKS);
        return InteractionResult.SUCCESS;
    }
}
