package dev.compixel.forge.drawing;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/** 驱动原生离屏绘制刷新的客户端逻辑时钟。 */
public final class NativeDrawingClock {
    private static long tick = 0L;

    private NativeDrawingClock() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(NativeDrawingClock::afterTick);
    }

    public static long tick() {
        return tick;
    }

    private static void afterTick(Minecraft client) {
        var level = client.level;
        if (level == null || level.tickRateManager().runsNormally()) {
            tick++;
        }
    }
}
