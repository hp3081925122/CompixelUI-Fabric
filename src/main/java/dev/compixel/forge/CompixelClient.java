package dev.compixel.forge;

import dev.compixel.forge.sync.ClientMenuSync;
import dev.compixel.platform.internal.ComposeRuntime;
import dev.compixel.platform.internal.KotlinRuntime;
import dev.compixel.platform.internal.SkikoNatives;
import dev.compixel.ui.ore.internal.CompixelFont;
import net.fabricmc.api.ClientModInitializer;

/** Fabric 26.1.2 客户端入口点，负责校验运行时、装载 Skiko 原生库并注册客户端引导逻辑。 */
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
        ClientMenuSync.registerReceivers();
        ClientBootstrap.INSTANCE.register();
    }
}
