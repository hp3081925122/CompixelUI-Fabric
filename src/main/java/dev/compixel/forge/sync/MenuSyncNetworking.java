package dev.compixel.forge.sync;

import dev.compixel.sync.session.CodecScope;
import dev.compixel.sync.session.ServerSyncSessions;
import dev.compixel.sync.session.SyncLog;
import dev.compixel.sync.session.SyncMessage;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** 注册菜单同步协议载荷，并接入 Fabric 服务端生命周期与网络接收器。 */
public final class MenuSyncNetworking {
    private static final ServerSyncSessions<ServerPlayer> SESSIONS = new ServerSyncSessions<>(new ServerHost());

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(SyncPayloads.Control.TYPE, SyncPayloads.Control.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncPayloads.Bootstrap.TYPE, SyncPayloads.Bootstrap.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncPayloads.Data.TYPE, SyncPayloads.Data.CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(SyncPayloads.ActionRequest.TYPE, SyncPayloads.ActionRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(SyncPayloads.ActionFragment.TYPE, SyncPayloads.ActionFragment.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SyncPayloads.ActionReply.TYPE, SyncPayloads.ActionReply.CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(SyncPayloads.ActionProgress.TYPE, SyncPayloads.ActionProgress.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SyncPayloads.Control.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> SESSIONS.receive(player, payload.message()));
        });
        ServerPlayNetworking.registerGlobalReceiver(SyncPayloads.ActionRequest.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> SESSIONS.receive(player, payload.message()));
        });
        ServerPlayNetworking.registerGlobalReceiver(SyncPayloads.ActionFragment.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> SESSIONS.receive(player, payload.message()));
        });
    }

    /** 在玩家打开同步菜单时立即启动对应的服务端同步会话。 */
    public static void opened(ServerPlayer player, AbstractContainerMenu menu) {
        if (menu instanceof SyncedMenu synced) {
            SESSIONS.opened(player, menu, synced.menuSync());
        }
    }

    public static void tick(MinecraftServer server) {
        SESSIONS.tick(server);
    }

    public static void stopped(MinecraftServer server) {
        SESSIONS.stopped(server);
    }

    private static final class ServerHost implements ServerSyncSessions.Host<ServerPlayer> {
        @Override
        public UUID id(ServerPlayer player) {
            return player.getUUID();
        }

        @Override
        public Object server(ServerPlayer player) {
            return player.level().getServer();
        }

        @Override
        public long tick(ServerPlayer player) {
            return player.level().getServer().getTickCount();
        }

        @Override
        public boolean current(ServerPlayer player) {
            return player.level().getServer().getPlayerList().getPlayer(player.getUUID()) == player;
        }

        @Override
        public boolean channelsAvailable(ServerPlayer player) {
            return ServerPlayNetworking.canSend(player, SyncPayloads.Bootstrap.TYPE)
                    && ServerPlayNetworking.canSend(player, SyncPayloads.Data.TYPE)
                    && ServerPlayNetworking.canSend(player, SyncPayloads.ActionReply.TYPE)
                    && ServerPlayNetworking.canSend(player, SyncPayloads.ActionProgress.TYPE);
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
            return SyncRegistries.scope(player.registryAccess());
        }

        @Override
        public void send(ServerPlayer player, SyncMessage message) {
            ServerPlayNetworking.send(player, SyncPayloads.of(message));
        }

        @Override
        public SyncLog log() {
            return MenuSync.LOG;
        }
    }

    private MenuSyncNetworking() {}
}
