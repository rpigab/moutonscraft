package com.example.moutonscraft;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.SimpleChannel;

/**
 * Client to server channel carrying the sheep control inputs (IJKL movement and O release).
 */
public final class ModNetwork {
    public static final SimpleChannel CHANNEL = ChannelBuilder
        .named(Identifier.fromNamespaceAndPath(MoutonsCraft.MODID, "main"))
        .networkProtocolVersion(1)
        .simpleChannel()
            .messageBuilder(ControlInputPacket.class)
            .decoder(ControlInputPacket::decode)
            .encoder(ControlInputPacket::encode)
            .consumerMainThread(ControlInputPacket::handle)
            .add()
        .build();

    private ModNetwork() {
    }

    // Called from the mod constructor to make sure the channel is registered early
    public static void init() {
    }

    public record ControlInputPacket(byte flags) {
        public static ControlInputPacket decode(final FriendlyByteBuf buf) {
            return new ControlInputPacket(buf.readByte());
        }

        public void encode(final FriendlyByteBuf buf) {
            buf.writeByte(this.flags);
        }

        public void handle(final CustomPayloadEvent.Context context) {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                SheepControlManager.handleInput(sender, this.flags);
            }
            context.setPacketHandled(true);
        }
    }
}
