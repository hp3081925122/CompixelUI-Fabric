package dev.compixel.forge.drawing;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** 与原版 TextureManager.tick 保持同步的客户端绘制时钟。 */
public final class NativeDrawingClock {
    private static final ResourceLocation PRIORITY_PHASE =
            ResourceLocation.fromNamespaceAndPath("compixel", "drawing_clock");
    private static long tick;

    public static long tick() {
        return tick;
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(PRIORITY_PHASE, Event.DEFAULT_PHASE);
        ClientTickEvents.END_CLIENT_TICK.register(PRIORITY_PHASE, client -> {
            var level = Minecraft.getInstance().level;
            if (level == null || level.tickRateManager().runsNormally()) tick++;
        });
    }

    private NativeDrawingClock() {}
}
