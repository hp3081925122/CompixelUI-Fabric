package dev.compixel.forge.sync;

import dev.compixel.sync.session.CodecScope;
import dev.compixel.sync.session.ServerSyncSessions;
import dev.compixel.sync.session.SyncLog;
import dev.compixel.sync.session.SyncMessage;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Fabric 1.20.1 菜单同步网络通道：注册 7 条 C2S/S2C 独立通道并驱动服务端同步会话。 */
public final class MenuSyncNetworking {
    private static final ServerSyncSessions<ServerPlayer> SESSIONS = new ServerSyncSessions<>(new ServerHost());

    static final ResourceLocation CH_CONTROL = new ResourceLocation("compixel", "menu_sync_control");
    static final ResourceLocation CH_BOOTSTRAP = new ResourceLocation("compixel", "menu_sync_bootstrap");
    static final ResourceLocation CH_DATA = new ResourceLocation("compixel", "menu_sync_data");
    static final ResourceLocation CH_ACTION_REQUEST = new ResourceLocation("compixel", "menu_sync_action_request");
    static final ResourceLocation CH_ACTION_FRAGMENT = new ResourceLocation("compixel", "menu_sync_action_fragment");
    static final ResourceLocation CH_ACTION_REPLY = new ResourceLocation("compixel", "menu_sync_action_reply");
    static final ResourceLocation CH_ACTION_PROGRESS = new ResourceLocation("compixel", "menu_sync_action_progress");

    public static void registerCommon() {
        ServerPlayNetworking.registerGlobalReceiver(CH_CONTROL, (server, player, handler, buf, sender) -> {
            SyncPayloads.Control payload = SyncPayloads.Control.CODEC.decode(buf);
            server.execute(() -> SESSIONS.receive(player, payload.message()));
        });
        ServerPlayNetworking.registerGlobalReceiver(CH_ACTION_REQUEST, (server, player, handler, buf, sender) -> {
            SyncPayloads.ActionRequest payload = SyncPayloads.ActionRequest.CODEC.decode(buf);
            server.execute(() -> SESSIONS.receive(player, payload.message()));
        });
        ServerPlayNetworking.registerGlobalReceiver(CH_ACTION_FRAGMENT, (server, player, handler, buf, sender) -> {
            SyncPayloads.ActionFragment payload = SyncPayloads.ActionFragment.CODEC.decode(buf);
            server.execute(() -> SESSIONS.receive(player, payload.message()));
        });

        ServerTickEvents.END_SERVER_TICK.register(SESSIONS::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(SESSIONS::stopped);
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(CH_BOOTSTRAP, (client, handler, buf, sender) -> {
            SyncPayloads.Bootstrap payload = SyncPayloads.Bootstrap.CODEC.decode(buf);
            client.execute(() -> ClientMenuSync.receive(payload.message()));
        });
        ClientPlayNetworking.registerGlobalReceiver(CH_DATA, (client, handler, buf, sender) -> {
            SyncPayloads.Data payload = SyncPayloads.Data.CODEC.decode(buf);
            client.execute(() -> ClientMenuSync.receive(payload.message()));
        });
        ClientPlayNetworking.registerGlobalReceiver(CH_ACTION_REPLY, (client, handler, buf, sender) -> {
            SyncPayloads.ActionReply payload = SyncPayloads.ActionReply.CODEC.decode(buf);
            client.execute(() -> ClientMenuSync.receive(payload.message()));
        });
        ClientPlayNetworking.registerGlobalReceiver(CH_ACTION_PROGRESS, (client, handler, buf, sender) -> {
            SyncPayloads.ActionProgress payload = SyncPayloads.ActionProgress.CODEC.decode(buf);
            client.execute(() -> ClientMenuSync.receive(payload.message()));
        });
    }

    static boolean clientControlAvailable() {
        return ClientPlayNetworking.canSend(CH_CONTROL);
    }

    static boolean clientChannelsAvailable() {
        return ClientPlayNetworking.canSend(CH_CONTROL)
                && ClientPlayNetworking.canSend(CH_ACTION_REQUEST)
                && ClientPlayNetworking.canSend(CH_ACTION_FRAGMENT);
    }

    static boolean serverChannelsAvailable(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, CH_BOOTSTRAP)
                && ServerPlayNetworking.canSend(player, CH_DATA)
                && ServerPlayNetworking.canSend(player, CH_ACTION_REPLY)
                && ServerPlayNetworking.canSend(player, CH_ACTION_PROGRESS);
    }

    static void sendToServer(SyncMessage message) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        if (message instanceof SyncMessage.Control control) {
            SyncPayloads.Control.CODEC.encode(buf, new SyncPayloads.Control(control));
            ClientPlayNetworking.send(CH_CONTROL, buf);
        } else if (message instanceof SyncMessage.ActionRequest request) {
            SyncPayloads.ActionRequest.CODEC.encode(buf, new SyncPayloads.ActionRequest(request));
            ClientPlayNetworking.send(CH_ACTION_REQUEST, buf);
        } else if (message instanceof SyncMessage.ActionFragment fragment) {
            SyncPayloads.ActionFragment.CODEC.encode(buf, new SyncPayloads.ActionFragment(fragment));
            ClientPlayNetworking.send(CH_ACTION_FRAGMENT, buf);
        } else {
            throw new IllegalArgumentException("Unsupported client-to-server sync message: " + message);
        }
    }

    private static void sendToClient(ServerPlayer player, SyncMessage message) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        if (message instanceof SyncMessage.Bootstrap bootstrap) {
            SyncPayloads.Bootstrap.CODEC.encode(buf, new SyncPayloads.Bootstrap(bootstrap));
            ServerPlayNetworking.send(player, CH_BOOTSTRAP, buf);
        } else if (message instanceof SyncMessage.Data data) {
            SyncPayloads.Data.CODEC.encode(buf, new SyncPayloads.Data(data));
            ServerPlayNetworking.send(player, CH_DATA, buf);
        } else if (message instanceof SyncMessage.ActionReply reply) {
            SyncPayloads.ActionReply.CODEC.encode(buf, new SyncPayloads.ActionReply(reply));
            ServerPlayNetworking.send(player, CH_ACTION_REPLY, buf);
        } else if (message instanceof SyncMessage.ActionProgress progress) {
            SyncPayloads.ActionProgress.CODEC.encode(buf, new SyncPayloads.ActionProgress(progress));
            ServerPlayNetworking.send(player, CH_ACTION_PROGRESS, buf);
        } else {
            throw new IllegalArgumentException("Unsupported server-to-client sync message: " + message);
        }
    }

    /** 玩家打开同步菜单时立即启动同步会话（由 ServerPlayerOpenMenuMixin 调用）。 */
    public static void opened(ServerPlayer player, AbstractContainerMenu menu) {
        if (menu instanceof SyncedMenu synced) {
            SESSIONS.opened(player, menu, synced.menuSync());
        }
    }

    private static final class ServerHost implements ServerSyncSessions.Host<ServerPlayer> {
        @Override
        public UUID id(ServerPlayer player) {
            return player.getUUID();
        }

        @Override
        public Object server(ServerPlayer player) {
            return player.server;
        }

        @Override
        public long tick(ServerPlayer player) {
            return player.server.getTickCount();
        }

        @Override
        public boolean current(ServerPlayer player) {
            return player.server.getPlayerList().getPlayer(player.getUUID()) == player;
        }

        @Override
        public boolean channelsAvailable(ServerPlayer player) {
            return serverChannelsAvailable(player);
        }

        @Override
        public Object openMenu(ServerPlayer player) {
            return player.containerMenu;
        }

        @Override
        public boolean mayAct(ServerPlayer player) {
            return player.isAlive() && !player.isSpectator() && player.containerMenu.stillValid(player);
        }

        @Override
        public CodecScope codecs(ServerPlayer player) {
            return CodecScope.NONE;
        }

        @Override
        public void send(ServerPlayer player, SyncMessage message) {
            sendToClient(player, message);
        }

        @Override
        public SyncLog log() {
            return MenuSync.LOG;
        }
    }

    private MenuSyncNetworking() {}
}
