package dev.compixel.forge.drawing;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/** 原生绘制动画时钟：与原版 1.20.1 一致，在世界已加载的每个客户端 tick 末尾递增。 */
public final class NativeDrawingClock {
    private static long tick;

    public static long tick() {
        return tick;
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Minecraft.getInstance().level != null) {
                tick++;
            }
        });
    }

    private NativeDrawingClock() {}
}
