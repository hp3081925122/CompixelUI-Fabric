package dev.compixel.forge.sync;

import dev.compixel.sync.session.CodecScope;
import dev.compixel.sync.session.ServerSyncSessions;
import dev.compixel.sync.session.SyncLog;
import dev.compixel.sync.session.SyncMessage;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** 注册菜单同步载荷类型与双端网络处理器，并由 Fabric 生命周期事件驱动服务端会话。 */
public final class MenuSyncNetworking {
    private static final ServerSyncSessions<ServerPlayer> SESSIONS = new ServerSyncSessions<>(new ServerHost());

    public static void registerCommon() {
        // 注册 C2S 与 S2C 载荷编解码器
        PayloadTypeRegistry.playC2S().register(SyncPayloads.Control.TYPE, SyncPayloads.Control.CODEC);
        PayloadTypeRegistry.playC2S().register(SyncPayloads.ActionRequest.TYPE, SyncPayloads.ActionRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(SyncPayloads.ActionFragment.TYPE, SyncPayloads.ActionFragment.CODEC);

        PayloadTypeRegistry.playS2C().register(SyncPayloads.Bootstrap.TYPE, SyncPayloads.Bootstrap.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayloads.Data.TYPE, SyncPayloads.Data.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayloads.ActionReply.TYPE, SyncPayloads.ActionReply.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayloads.ActionProgress.TYPE, SyncPayloads.ActionProgress.CODEC);

        // 注册服务端接收器
        ServerPlayNetworking.registerGlobalReceiver(
                SyncPayloads.Control.TYPE, (payload, context) -> SESSIONS.receive(context.player(), payload.message()));
        ServerPlayNetworking.registerGlobalReceiver(
                SyncPayloads.ActionRequest.TYPE,
                (payload, context) -> SESSIONS.receive(context.player(), payload.message()));
        ServerPlayNetworking.registerGlobalReceiver(
                SyncPayloads.ActionFragment.TYPE,
                (payload, context) -> SESSIONS.receive(context.player(), payload.message()));
    }

    /** 仅客户端入口调用，防止专用服务端加载 ClientPlayNetworking 与 ClientMenuSync。 */
    public static void registerClient() {
        ClientReceivers.register();
    }

    /** 玩家打开 SyncedMenu 后立即启动对应的服务端同步会话。 */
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

    private static final class ClientReceivers {
        private static void register() {
            ClientPlayNetworking.registerGlobalReceiver(
                    SyncPayloads.Bootstrap.TYPE, (payload, context) -> ClientMenuSync.receive(payload.message()));
            ClientPlayNetworking.registerGlobalReceiver(
                    SyncPayloads.Data.TYPE, (payload, context) -> ClientMenuSync.receive(payload.message()));
            ClientPlayNetworking.registerGlobalReceiver(
                    SyncPayloads.ActionReply.TYPE, (payload, context) -> ClientMenuSync.receive(payload.message()));
            ClientPlayNetworking.registerGlobalReceiver(
                    SyncPayloads.ActionProgress.TYPE, (payload, context) -> ClientMenuSync.receive(payload.message()));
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
            return ServerPlayNetworking.canSend(player, SyncPayloads.Bootstrap.TYPE)
                    && ServerPlayNetworking.canSend(player, SyncPayloads.Data.TYPE);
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
