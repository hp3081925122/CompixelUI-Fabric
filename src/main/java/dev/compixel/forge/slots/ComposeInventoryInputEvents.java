package dev.compixel.forge.slots;

import dev.compixel.forge.ComposeInventoryScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.resources.ResourceLocation;

/** Compose 文本框拥有输入焦点时优先拦截按键，避免被 JEI/EMI 或容器快捷键抢占。 */
public final class ComposeInventoryInputEvents {
    private static final ResourceLocation PRIORITY_PHASE =
            ResourceLocation.fromNamespaceAndPath("compixel", "text_input_priority");

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof ComposeInventoryScreen<?> composeScreen) {
                var allowKeyPress = ScreenKeyboardEvents.allowKeyPress(screen);
                allowKeyPress.addPhaseOrdering(PRIORITY_PHASE, Event.DEFAULT_PHASE);
                allowKeyPress.register(PRIORITY_PHASE, (s, key, scancode, modifiers) -> {
                    if (composeScreen.getHasTextInputFocus()) {
                        return !composeScreen.keyPressed(key, scancode, modifiers);
                    }
                    return true;
                });
            }
        });
    }

    private ComposeInventoryInputEvents() {}
}
