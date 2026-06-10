package com.example.moutonscraft.client;

import com.example.moutonscraft.ModNetwork;
import com.example.moutonscraft.MoutonsCraft;
import com.example.moutonscraft.SheepControlManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side key bindings for sheep control: IJKL to move, O to release.
 * Inputs are sent to the server only when they change; the server keeps applying
 * the last received input to the controlled sheep.
 */
@Mod.EventBusSubscriber(modid = MoutonsCraft.MODID, value = Dist.CLIENT)
public final class ClientControls {
    public static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MoutonsCraft.MODID, "controls"));

    public static final KeyMapping SHEEP_FORWARD = new KeyMapping("key.moutonscraft.sheep_forward", GLFW.GLFW_KEY_I, CATEGORY);
    public static final KeyMapping SHEEP_LEFT = new KeyMapping("key.moutonscraft.sheep_left", GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyMapping SHEEP_BACK = new KeyMapping("key.moutonscraft.sheep_back", GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyMapping SHEEP_RIGHT = new KeyMapping("key.moutonscraft.sheep_right", GLFW.GLFW_KEY_L, CATEGORY);
    public static final KeyMapping SHEEP_RELEASE = new KeyMapping("key.moutonscraft.sheep_release", GLFW.GLFW_KEY_O, CATEGORY);

    private static byte lastSentFlags = 0;

    private ClientControls() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(final RegisterKeyMappingsEvent event) {
        event.register(SHEEP_FORWARD);
        event.register(SHEEP_LEFT);
        event.register(SHEEP_BACK);
        event.register(SHEEP_RIGHT);
        event.register(SHEEP_RELEASE);
    }

    @SubscribeEvent
    public static void onClientTick(final TickEvent.ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            return;
        }

        byte flags = 0;
        if (SHEEP_FORWARD.isDown()) flags |= SheepControlManager.FLAG_FORWARD;
        if (SHEEP_BACK.isDown()) flags |= SheepControlManager.FLAG_BACK;
        if (SHEEP_LEFT.isDown()) flags |= SheepControlManager.FLAG_LEFT;
        if (SHEEP_RIGHT.isDown()) flags |= SheepControlManager.FLAG_RIGHT;
        while (SHEEP_RELEASE.consumeClick()) {
            flags |= SheepControlManager.FLAG_RELEASE;
        }

        if (flags != lastSentFlags) {
            ModNetwork.CHANNEL.send(new ModNetwork.ControlInputPacket(flags), PacketDistributor.SERVER.noArg());
            lastSentFlags = (byte) (flags & ~SheepControlManager.FLAG_RELEASE);
        }
    }
}
