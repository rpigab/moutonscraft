package com.example.moutonscraft;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side state of controlled sheep: one sheep per player at most, a sheep cannot be
 * controlled by two players. Handles movement input (IJKL relative to the player's camera),
 * the blue fleece swap, and the rising multicolored sparkles above the controlled sheep.
 */
@Mod.EventBusSubscriber(modid = MoutonsCraft.MODID)
public final class SheepControlManager {
    public static final byte FLAG_FORWARD = 1;
    public static final byte FLAG_BACK = 2;
    public static final byte FLAG_LEFT = 4;
    public static final byte FLAG_RIGHT = 8;
    public static final byte FLAG_RELEASE = 16;

    private static final double MOVE_TARGET_DISTANCE = 3.0;
    private static final double MOVE_SPEED_MODIFIER = 1.5;

    private static final Map<UUID, ControlledSheep> CONTROLLED = new HashMap<>();

    private static final class ControlledSheep {
        final UUID sheepId;
        final ResourceKey<Level> dimension;
        final DyeColor originalColor;
        byte inputFlags;
        boolean wasMoving;

        ControlledSheep(final UUID sheepId, final ResourceKey<Level> dimension, final DyeColor originalColor) {
            this.sheepId = sheepId;
            this.dimension = dimension;
            this.originalColor = originalColor;
        }
    }

    private SheepControlManager() {
    }

    public static void takeControl(final ServerPlayer player, final Sheep sheep) {
        if (isControlled(sheep.getUUID())) {
            return; // already under someone's spell
        }

        release(player); // a player controls a single sheep at a time
        CONTROLLED.put(player.getUUID(), new ControlledSheep(sheep.getUUID(), sheep.level().dimension(), sheep.getColor()));
        sheep.setColor(DyeColor.BLUE);
        sheep.level().playSound(null, sheep.getX(), sheep.getY(), sheep.getZ(),
            SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.5F);
    }

    public static void release(final ServerPlayer player) {
        ControlledSheep control = CONTROLLED.remove(player.getUUID());
        if (control != null) {
            Sheep sheep = findSheep(player.level().getServer(), control);
            if (sheep != null) {
                restore(sheep, control);
                sheep.level().playSound(null, sheep.getX(), sheep.getY(), sheep.getZ(),
                    SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
        }
    }

    public static void handleInput(final ServerPlayer player, final byte flags) {
        if ((flags & FLAG_RELEASE) != 0) {
            release(player);
            return;
        }

        ControlledSheep control = CONTROLLED.get(player.getUUID());
        if (control != null) {
            control.inputFlags = flags;
        }
    }

    private static boolean isControlled(final UUID sheepId) {
        return CONTROLLED.values().stream().anyMatch(control -> control.sheepId.equals(sheepId));
    }

    private static Sheep findSheep(final MinecraftServer server, final ControlledSheep control) {
        ServerLevel level = server.getLevel(control.dimension);
        return level != null && level.getEntity(control.sheepId) instanceof Sheep sheep && sheep.isAlive() ? sheep : null;
    }

    private static void restore(final Sheep sheep, final ControlledSheep control) {
        sheep.setColor(control.originalColor);
        sheep.getNavigation().stop();
    }

    @SubscribeEvent
    public static void onServerTick(final TickEvent.ServerTickEvent.Post event) {
        if (CONTROLLED.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<UUID, ControlledSheep>> iterator = CONTROLLED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ControlledSheep> entry = iterator.next();
            ControlledSheep control = entry.getValue();
            Sheep sheep = findSheep(event.server(), control);
            if (sheep == null) {
                iterator.remove();
                continue;
            }

            ServerPlayer player = event.server().getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                restore(sheep, control);
                iterator.remove();
                continue;
            }

            spawnSparkles(sheep);
            steer(sheep, player, control);
        }
    }

    // Multicolored sparkles rising from the fleece, fading just above the head
    private static void spawnSparkles(final Sheep sheep) {
        ServerLevel level = (ServerLevel) sheep.level();
        RandomSource random = level.getRandom();
        for (int i = 0; i < 2; i++) {
            int color = Mth.hsvToRgb(random.nextFloat(), 1.0F, 1.0F);
            level.sendParticles(new DustParticleOptions(color, 0.9F),
                sheep.getX() + (random.nextDouble() - 0.5) * sheep.getBbWidth(),
                sheep.getY() + sheep.getBbHeight() - 0.2 + random.nextDouble() * 0.9,
                sheep.getZ() + (random.nextDouble() - 0.5) * sheep.getBbWidth(),
                1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static void steer(final Sheep sheep, final ServerPlayer player, final ControlledSheep control) {
        int forward = ((control.inputFlags & FLAG_FORWARD) != 0 ? 1 : 0) - ((control.inputFlags & FLAG_BACK) != 0 ? 1 : 0);
        int strafe = ((control.inputFlags & FLAG_RIGHT) != 0 ? 1 : 0) - ((control.inputFlags & FLAG_LEFT) != 0 ? 1 : 0);
        if (forward == 0 && strafe == 0) {
            if (control.wasMoving) {
                sheep.getNavigation().stop();
                control.wasMoving = false;
            }
            return;
        }

        // IJKL move the sheep relative to the player's camera, like WASD
        float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 forwardDir = new Vec3(-Mth.sin(yawRad), 0.0, Mth.cos(yawRad));
        Vec3 rightDir = new Vec3(-Mth.cos(yawRad), 0.0, -Mth.sin(yawRad));
        Vec3 direction = forwardDir.scale(forward).add(rightDir.scale(strafe)).normalize();

        sheep.getNavigation().moveTo(
            sheep.getX() + direction.x * MOVE_TARGET_DISTANCE,
            sheep.getY(),
            sheep.getZ() + direction.z * MOVE_TARGET_DISTANCE,
            MOVE_SPEED_MODIFIER);
        control.wasMoving = true;
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            release(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(final ServerStoppingEvent event) {
        for (ControlledSheep control : CONTROLLED.values()) {
            Sheep sheep = findSheep(event.getServer(), control);
            if (sheep != null) {
                restore(sheep, control);
            }
        }
        CONTROLLED.clear();
    }
}
