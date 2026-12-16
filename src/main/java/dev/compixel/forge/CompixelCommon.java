package dev.compixel.forge;

import dev.compixel.forge.sync.MenuSyncNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** 服务端安全入口：不触碰任何 Kotlin、Compose、AWT 或 Skiko 类。 */
public final class CompixelCommon implements ModInitializer {
    @Override
    public void onInitialize() {
        MenuSyncNetworking.registerCommon();
        ServerTickEvents.END_SERVER_TICK.register(MenuSyncNetworking::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(MenuSyncNetworking::stopped);
    }
}
