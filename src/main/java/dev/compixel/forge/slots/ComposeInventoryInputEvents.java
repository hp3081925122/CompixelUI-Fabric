package dev.compixel.forge.slots;

import dev.compixel.forge.ComposeInventoryScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;

/** 当 Compose 文本输入框聚焦时，先于配方查询器或容器快捷键接管键盘输入。 */
public final class ComposeInventoryInputEvents {
    private ComposeInventoryInputEvents() {}

    public static void register() {
        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof ComposeInventoryScreen<?> composeScreen) {
                ScreenKeyboardEvents.allowKeyPress(screen).register((currentScreen, keyEvent) -> {
                    if (composeScreen.getHasTextInputFocus()) {
                        return !composeScreen.keyPressed(keyEvent);
                    }
                    return true;
                });
            }
        });
    }
}
