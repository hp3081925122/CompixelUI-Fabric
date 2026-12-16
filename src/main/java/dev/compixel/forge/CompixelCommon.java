package dev.compixel.forge;

import dev.compixel.forge.sync.MenuSyncNetworking;
import net.fabricmc.api.ModInitializer;

/** 服务端安全入口：仅注册菜单同步通道与服务端生命周期监听，不触发 Kotlin/Compose/Skiko 初始化。 */
public final class CompixelCommon implements ModInitializer {
    public static final String MOD_ID = "compixel";

    @Override
    public void onInitialize() {
        MenuSyncNetworking.registerCommon();
    }
}
