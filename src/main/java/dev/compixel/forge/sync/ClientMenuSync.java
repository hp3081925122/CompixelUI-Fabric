package dev.compixel.forge.sync;

import dev.compixel.sync.action.ActionSubmission;
import dev.compixel.sync.session.ClientSyncSession;
import dev.compixel.sync.session.CodecScope;
import dev.compixel.sync.session.SyncAction;
import dev.compixel.sync.session.SyncBinding;
import dev.compixel.sync.session.SyncLog;
import dev.compixel.sync.session.SyncMessage;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** 仅客户端使用的菜单同步适配器，服务端不会触发此类初始化。 */
public final class ClientMenuSync {
    private static final ClientSyncSession SESSION = new ClientSyncSession(new Host());

    public static void registerReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(
                SyncPayloads.Bootstrap.TYPE,
                (payload, context) -> context.client().execute(() -> receive(payload.message())));
        ClientPlayNetworking.registerGlobalReceiver(
                SyncPayloads.Data.TYPE,
                (payload, context) -> context.client().execute(() -> receive(payload.message())));
        ClientPlayNetworking.registerGlobalReceiver(
                SyncPayloads.ActionReply.TYPE,
                (payload, context) -> context.client().execute(() -> receive(payload.message())));
        ClientPlayNetworking.registerGlobalReceiver(
                SyncPayloads.ActionProgress.TYPE,
                (payload, context) -> context.client().execute(() -> receive(payload.message())));
    }

    public static void tick(Minecraft client) {
        SESSION.tick();
    }

    static void receive(SyncMessage.Bootstrap message) {
        SESSION.receive(message);
    }

    static void receive(SyncMessage.Data message) {
        SESSION.receive(message);
    }

    static void receive(SyncMessage.ActionReply message) {
        SESSION.receive(message);
    }

    static void receive(SyncMessage.ActionProgress message) {
        SESSION.receive(message);
    }

    static <M extends AbstractContainerMenu, V> ActionSubmission request(
            MenuSync<M> binding, SyncAction<? super M, ServerPlayer, V> action, V value) {
        return SESSION.request(binding, action, value);
    }

    static boolean sending(MenuSync<?> binding) {
        return SESSION.sending(binding);
    }

    private static final class Host implements ClientSyncSession.Host {
        @Override
        public Object connection() {
            return Minecraft.getInstance().getConnection();
        }

        @Override
        public Object openMenu() {
            var player = Minecraft.getInstance().player;
            return player == null ? null : player.containerMenu;
        }

        @Override
        public SyncBinding<?, ?, ?> openBinding() {
            return openMenu() instanceof SyncedMenu synced ? synced.menuSync() : null;
        }

        @Override
        public boolean channelsAvailable() {
            return Minecraft.getInstance().getConnection() != null
                    && ClientPlayNetworking.canSend(SyncPayloads.Control.TYPE)
                    && ClientPlayNetworking.canSend(SyncPayloads.ActionRequest.TYPE)
                    && ClientPlayNetworking.canSend(SyncPayloads.ActionFragment.TYPE);
        }

        @Override
        public boolean controlAvailable() {
            return Minecraft.getInstance().getConnection() != null
                    && ClientPlayNetworking.canSend(SyncPayloads.Control.TYPE);
        }

        @Override
        public boolean onGameThread() {
            return Minecraft.getInstance().isSameThread();
        }

        @Override
        public CodecScope codecs() {
            var player = Minecraft.getInstance().player;
            if (player == null) {
                throw new IllegalStateException("Menu synchronization needs a client player");
            }
            return SyncRegistries.scope(player.registryAccess());
        }

        @Override
        public void send(SyncMessage message) {
            if (Minecraft.getInstance().getConnection() != null) {
                ClientPlayNetworking.send(SyncPayloads.of(message));
            }
        }

        @Override
        public SyncLog log() {
            return MenuSync.LOG;
        }
    }

    private ClientMenuSync() {}
}
