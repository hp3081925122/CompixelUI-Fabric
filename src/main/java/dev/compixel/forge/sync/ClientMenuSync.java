package dev.compixel.forge.sync;

import dev.compixel.sync.action.ActionSubmission;
import dev.compixel.sync.session.ClientSyncSession;
import dev.compixel.sync.session.CodecScope;
import dev.compixel.sync.session.SyncAction;
import dev.compixel.sync.session.SyncBinding;
import dev.compixel.sync.session.SyncLog;
import dev.compixel.sync.session.SyncMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** 客户端菜单同步适配器；仅在客户端初始化与驱动。 */
public final class ClientMenuSync {
    private static final ClientSyncSession SESSION = new ClientSyncSession(new Host());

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
            return Minecraft.getInstance().getConnection() != null && MenuSyncNetworking.clientChannelsAvailable();
        }

        @Override
        public boolean controlAvailable() {
            return Minecraft.getInstance().getConnection() != null && MenuSyncNetworking.clientControlAvailable();
        }

        @Override
        public boolean onGameThread() {
            return Minecraft.getInstance().isSameThread();
        }

        @Override
        public CodecScope codecs() {
            return CodecScope.NONE;
        }

        @Override
        public void send(SyncMessage message) {
            MenuSyncNetworking.sendToServer(message);
        }

        @Override
        public SyncLog log() {
            return MenuSync.LOG;
        }
    }

    private ClientMenuSync() {}
}
