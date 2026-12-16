package dev.compixel.forge.sync;

import com.mojang.logging.LogUtils;
import dev.compixel.sync.action.ActionSubmission;
import dev.compixel.sync.session.SyncAction;
import dev.compixel.sync.session.SyncBinding;
import dev.compixel.sync.session.SyncLog;
import dev.compixel.sync.state.SyncSchema;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** 绑定单个原生容器菜单的同步会话。 */
public final class MenuSync<M extends AbstractContainerMenu> extends SyncBinding<M, ServerPlayer, MenuSync<M>> {
    static final SyncLog LOG = (message, error) -> LogUtils.getLogger().warn(message, error);

    private MenuSync(M menu, SyncSchema<M> schema) {
        super(menu, schema, LOG);
    }

    public static <M extends AbstractContainerMenu> MenuSync<M> bind(M menu, SyncSchema<M> schema) {
        return new MenuSync<>(menu, schema);
    }

    /** 在客户端主线程向服务端提交菜单操作请求。 */
    public <V> ActionSubmission request(SyncAction<? super M, ServerPlayer, V> action, V value) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            throw new IllegalStateException("Menu actions must be submitted on the client");
        }
        return ClientMenuSync.request(this, action, value);
    }

    /** 返回当前菜单是否仍有待发送或执行中的操作，服务端恒为 false。 */
    public boolean isSendingAction() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && ClientMenuSync.sending(this);
    }

    @Override
    protected int menuId() {
        return menu().containerId;
    }
}
