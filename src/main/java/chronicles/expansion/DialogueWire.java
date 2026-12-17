// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class DialogueWire {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation("chronicles_expansion", "dialogue"), () -> VERSION, VERSION::equals, VERSION::equals);

    enum Action { SEND, CANCEL, CLOSE }
    enum Stage { OPEN, QUEUED, STREAMING, DONE, FAILED, CANCELLED }

    record FromClient(Action action, UUID session, String message) {
        void encode(FriendlyByteBuf buf) {
            buf.m_130068_(action).m_130077_(session).m_130072_(message, 4000);
        }
        static FromClient decode(FriendlyByteBuf buf) {
            return new FromClient(buf.m_130066_(Action.class), buf.m_130259_(), buf.m_130136_(4000));
        }
    }

    record FromServer(Stage stage, UUID session, String data) {
        void encode(FriendlyByteBuf buf) {
            buf.m_130068_(stage).m_130077_(session).m_130072_(data, 32767);
        }
        static FromServer decode(FriendlyByteBuf buf) {
            return new FromServer(buf.m_130066_(Stage.class), buf.m_130259_(), buf.m_130136_(32767));
        }
    }

    static void register(NpcDialogue dialogue) {
        CHANNEL.registerMessage(0, FromClient.class, FromClient::encode, FromClient::decode,
            (packet, source) -> {
                var ctx = source.get();
                var sender = ctx.getSender();
                if (sender != null) ctx.enqueueWork(() -> dialogue.receive(sender, packet));
                ctx.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, FromServer.class, FromServer::encode, FromServer::decode,
            (packet, source) -> {
                var ctx = source.get();
                ctx.enqueueWork(() -> DialogueScreen.receive(packet));
                ctx.setPacketHandled(true);
            }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void send(ServerPlayer player, Stage stage, UUID session, String data) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new FromServer(stage, session, data));
    }

    static void send(Action action, UUID session, String message) {
        CHANNEL.sendToServer(new FromClient(action, session, message));
    }
}
