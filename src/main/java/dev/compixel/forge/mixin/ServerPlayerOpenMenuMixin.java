package dev.compixel.forge.mixin;

import dev.compixel.forge.sync.MenuSyncNetworking;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 监听服务端玩家打开容器菜单，启动对应 SyncedMenu 的菜单同步会话。 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerOpenMenuMixin {
    @Inject(method = "openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;", at = @At("RETURN"))
    private void compixel$onOpenMenu(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir) {
        if (cir.getReturnValue().isPresent()) {
            ServerPlayer self = (ServerPlayer) (Object) this;
            MenuSyncNetworking.opened(self, self.containerMenu);
        }
    }
}
