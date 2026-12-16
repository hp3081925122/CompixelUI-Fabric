package dev.compixel.forge;

import dev.compixel.forge.drawing.NativeDrawingClock;
import dev.compixel.forge.slots.ComposeInventoryInputEvents;
import dev.compixel.forge.sync.MenuSyncNetworking;
import dev.compixel.platform.internal.ComposeRuntime;
import dev.compixel.platform.internal.KotlinRuntime;
import dev.compixel.platform.internal.SkikoNatives;
import dev.compixel.ui.ore.internal.CompixelFont;
import net.fabricmc.api.ClientModInitializer;

/** 客户端入口：校验 Kotlin/Compose 运行时，解包 Skiko 本地库与内置字体，并注册客户端事件与网络。 */
public final class CompixelClient implements ClientModInitializer {
    public static final String MOD_ID = "compixel";

    @Override
    public void onInitializeClient() {
        var kotlinIssue = KotlinRuntime.check();
        if (kotlinIssue != null) {
            throw new IllegalStateException(kotlinIssue.displayMessage(), kotlinIssue.cause());
        }
        ComposeRuntime.requireAvailable();
        SkikoNatives.install();
        CompixelFont.preload();
        MenuSyncNetworking.registerClient();
        NativeDrawingClock.register();
        ComposeInventoryInputEvents.register();
        ClientBootstrap.INSTANCE.register();
    }
}
